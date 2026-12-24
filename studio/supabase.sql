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
