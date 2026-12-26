-- Run this once in Supabase Dashboard -> SQL Editor.
create table if not exists public.studio_projects (
  user_id uuid primary key references auth.users(id) on delete cascade,
  project jsonb not null default '{}'::jsonb,
  updated_at timestamptz not null default now()
);

alter table public.studio_projects enable row level security;

drop policy if exists "Users can read their own studio project" on public.studio_projects;
create policy "Users can read their own studio project"
  on public.studio_projects for select
  to authenticated
  using (auth.uid() = user_id);

drop policy if exists "Users can insert their own studio project" on public.studio_projects;
create policy "Users can insert their own studio project"
  on public.studio_projects for insert
  to authenticated
  with check (auth.uid() = user_id);

drop policy if exists "Users can update their own studio project" on public.studio_projects;
create policy "Users can update their own studio project"
  on public.studio_projects for update
  to authenticated
  using (auth.uid() = user_id)
  with check (auth.uid() = user_id);

grant select, insert, update on public.studio_projects to authenticated;


-- Song prereleases: public catalog exposes only title/status; share links expose lyrics/audio.
create table if not exists public.song_prereleases (
  id text primary key,
  user_id uuid not null references auth.users(id) on delete cascade,
  title text not null,
  status text not null default 'В создании',
  visibility text not null check (visibility in ('link','public')),
  share_token text unique,
  lyrics text,
  audio_path text,
  owner_name text not null default 'Автор',
  updated_at timestamptz not null default now()
);
alter table public.song_prereleases enable row level security;
drop policy if exists "Owners manage their prereleases" on public.song_prereleases;
create policy "Owners manage their prereleases" on public.song_prereleases
  for all to authenticated using (auth.uid() = user_id) with check (auth.uid() = user_id);
grant select, insert, update, delete on public.song_prereleases to authenticated;

create or replace function public.list_public_song_prereleases()
returns table(title text, status text, owner_name text)
language sql security definer set search_path = public
as $$
  select p.title, p.status, p.owner_name
  from public.song_prereleases p
  where p.visibility = 'public'
  order by p.updated_at desc;
$$;
grant execute on function public.list_public_song_prereleases() to anon, authenticated;

create or replace function public.get_song_prerelease_by_token(p_token text)
returns table(title text, status text, lyrics text, audio_path text, owner_name text)
language sql security definer set search_path = public
as $$
  select p.title, p.status, p.lyrics, p.audio_path, p.owner_name
  from public.song_prereleases p
  where p.visibility = 'link' and p.share_token = p_token;
$$;
grant execute on function public.get_song_prerelease_by_token(text) to anon, authenticated;

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('prerelease-audio', 'prerelease-audio', true, 52428800, array['audio/mpeg','audio/mp3','audio/wav','audio/x-wav','audio/mp4','audio/aac','audio/ogg','audio/webm','audio/flac'])
on conflict (id) do update set public = true;

drop policy if exists "Owners upload prerelease audio" on storage.objects;
create policy "Owners upload prerelease audio" on storage.objects
  for insert to authenticated with check (bucket_id = 'prerelease-audio' and (storage.foldername(name))[1] = auth.uid()::text);
drop policy if exists "Owners update prerelease audio" on storage.objects;
create policy "Owners update prerelease audio" on storage.objects
  for update to authenticated using (bucket_id = 'prerelease-audio' and (storage.foldername(name))[1] = auth.uid()::text);
drop policy if exists "Owners delete prerelease audio" on storage.objects;
create policy "Owners delete prerelease audio" on storage.objects
  for delete to authenticated using (bucket_id = 'prerelease-audio' and (storage.foldername(name))[1] = auth.uid()::text);
