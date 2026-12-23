-- Smerch AI: initial Supabase schema
-- Apply this file in Supabase Dashboard -> SQL Editor.
-- Uses Supabase Auth; no phone-number login is required by this schema.
-- Configure email/password auth in Supabase Auth settings if desired.

create extension if not exists pgcrypto;

create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  username text unique,
  display_name text,
  created_at timestamptz not null default now()
);

create table if not exists public.chats (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  title text not null default 'Новый чат',
  is_archived boolean not null default false,
  is_pinned boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.messages (
  id uuid primary key default gen_random_uuid(),
  chat_id uuid not null references public.chats(id) on delete cascade,
  user_id uuid not null references auth.users(id) on delete cascade,
  role text not null check (role in ('user', 'assistant', 'system')),
  content text not null,
  created_at timestamptz not null default now()
);

create table if not exists public.assistants (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  name text not null,
  job_title text not null,
  personality text not null default 'friendly',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.chat_themes (
  chat_id uuid primary key references public.chats(id) on delete cascade,
  user_id uuid not null references auth.users(id) on delete cascade,
  theme_id text not null default 'smerch-dark',
  background_uri text,
  font_uri text,
  updated_at timestamptz not null default now()
);

create table if not exists public.rooms (
  id uuid primary key default gen_random_uuid(),
  owner_id uuid not null references auth.users(id) on delete cascade,
  name text not null,
  password_hash text not null,
  mode text not null check (mode in ('open', 'closed')),
  created_at timestamptz not null default now(),
  unique (name)
);

create table if not exists public.room_members (
  room_id uuid not null references public.rooms(id) on delete cascade,
  user_id uuid not null references auth.users(id) on delete cascade,
  joined_at timestamptz not null default now(),
  primary key (room_id, user_id)
);

create table if not exists public.room_messages (
  id uuid primary key default gen_random_uuid(),
  room_id uuid not null references public.rooms(id) on delete cascade,
  user_id uuid not null references auth.users(id) on delete cascade,
  content text not null,
  created_at timestamptz not null default now()
);

create index if not exists chats_user_updated_idx on public.chats(user_id, updated_at desc);
create index if not exists messages_chat_created_idx on public.messages(chat_id, created_at);
create index if not exists room_messages_room_created_idx on public.room_messages(room_id, created_at);
create index if not exists room_members_user_idx on public.room_members(user_id);

-- Keep a basic profile row for every new authenticated account.
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  insert into public.profiles (id, username, display_name)
  values (
    new.id,
    nullif(new.raw_user_meta_data ->> 'username', ''),
    nullif(new.raw_user_meta_data ->> 'display_name', '')
  )
  on conflict (id) do nothing;
  return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
after insert on auth.users
for each row execute procedure public.handle_new_user();

-- Room creation and joining are RPCs so room passwords are never returned
-- by normal table reads and are stored only as bcrypt hashes.
create or replace function public.create_room(
  p_name text,
  p_password text,
  p_mode text default 'open'
)
returns uuid
language plpgsql
security definer
set search_path = ''
as $$
declare
  new_room_id uuid;
begin
  if auth.uid() is null then
    raise exception 'Authentication required';
  end if;
  if length(trim(coalesce(p_name, ''))) < 3 or length(p_name) > 60 then
    raise exception 'Room name must be between 3 and 60 characters';
  end if;
  if length(coalesce(p_password, '')) < 4 then
    raise exception 'Room password must contain at least 4 characters';
  end if;
  if p_mode not in ('open', 'closed') then
    raise exception 'Invalid room mode';
  end if;

  insert into public.rooms (owner_id, name, password_hash, mode)
  values (auth.uid(), trim(p_name), extensions.crypt(p_password, extensions.gen_salt('bf')), p_mode)
  returning id into new_room_id;

  insert into public.room_members (room_id, user_id)
  values (new_room_id, auth.uid());

  return new_room_id;
end;
$$;

create or replace function public.join_room(
  p_name text,
  p_password text
)
returns uuid
language plpgsql
security definer
set search_path = ''
as $$
declare
  found_room public.rooms%rowtype;
begin
  if auth.uid() is null then
    raise exception 'Authentication required';
  end if;

  select * into found_room
  from public.rooms
  where name = trim(p_name)
    and password_hash = extensions.crypt(p_password, password_hash)
  limit 1;

  if not found then
    raise exception 'Room not found or incorrect password';
  end if;

  insert into public.room_members (room_id, user_id)
  values (found_room.id, auth.uid())
  on conflict (room_id, user_id) do nothing;

  return found_room.id;
end;
$$;

alter table public.profiles enable row level security;
alter table public.chats enable row level security;
alter table public.messages enable row level security;
alter table public.assistants enable row level security;
alter table public.chat_themes enable row level security;
alter table public.rooms enable row level security;
alter table public.room_members enable row level security;
alter table public.room_messages enable row level security;

create policy "Profiles are readable by authenticated users"
on public.profiles for select to authenticated using (true);
create policy "Users update their own profile"
on public.profiles for update to authenticated using (id = auth.uid()) with check (id = auth.uid());

create policy "Users manage their own chats"
on public.chats for all to authenticated
using (user_id = auth.uid()) with check (user_id = auth.uid());

create policy "Users manage messages in their own chats"
on public.messages for all to authenticated
using (
  user_id = auth.uid()
  and exists (select 1 from public.chats c where c.id = chat_id and c.user_id = auth.uid())
)
with check (
  user_id = auth.uid()
  and exists (select 1 from public.chats c where c.id = chat_id and c.user_id = auth.uid())
);

create policy "Users manage their own assistants"
on public.assistants for all to authenticated
using (user_id = auth.uid()) with check (user_id = auth.uid());

create policy "Users manage themes for their own chats"
on public.chat_themes for all to authenticated
using (
  user_id = auth.uid()
  and exists (select 1 from public.chats c where c.id = chat_id and c.user_id = auth.uid())
)
with check (
  user_id = auth.uid()
  and exists (select 1 from public.chats c where c.id = chat_id and c.user_id = auth.uid())
);

create policy "Room members can read room details"
on public.rooms for select to authenticated
using (
  owner_id = auth.uid()
  or exists (
    select 1 from public.room_members rm
    where rm.room_id = id and rm.user_id = auth.uid()
  )
);

create policy "Members can read room membership"
on public.room_members for select to authenticated
using (
  user_id = auth.uid()
  or exists (
    select 1 from public.rooms r
    where r.id = room_id and r.owner_id = auth.uid()
  )
);

create policy "Room members can read room messages"
on public.room_messages for select to authenticated
using (
  exists (
    select 1 from public.room_members rm
    where rm.room_id = room_id and rm.user_id = auth.uid()
  )
);

create policy "Room members can write only in open rooms; owner can always write"
on public.room_messages for insert to authenticated
with check (
  user_id = auth.uid()
  and exists (
    select 1 from public.rooms r
    join public.room_members rm on rm.room_id = r.id
    where r.id = room_id
      and rm.user_id = auth.uid()
      and (r.mode = 'open' or r.owner_id = auth.uid())
  )
);

revoke all on function public.create_room(text, text, text) from public;
revoke all on function public.join_room(text, text) from public;
grant execute on function public.create_room(text, text, text) to authenticated;
grant execute on function public.join_room(text, text) to authenticated;

-- Enable Realtime for room messages in Supabase Dashboard if it is not already enabled.
