-- ALAA AI VIDEO MAKER: private per-user cloud storage
-- Run this once in Supabase SQL Editor for the project tidworlcgnqsvvfduiws.
create extension if not exists pgcrypto;

create table if not exists public.user_characters (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  name text not null,
  look text not null default '',
  clothes text not null default '',
  voice text not null default '',
  updated_at timestamptz not null default now()
);

create index if not exists user_characters_user_id_idx on public.user_characters(user_id);

alter table public.user_characters enable row level security;

drop policy if exists "Users can read their own characters" on public.user_characters;
create policy "Users can read their own characters"
on public.user_characters for select to authenticated
using (auth.uid() = user_id);

drop policy if exists "Users can add their own characters" on public.user_characters;
create policy "Users can add their own characters"
on public.user_characters for insert to authenticated
with check (auth.uid() = user_id);

drop policy if exists "Users can update their own characters" on public.user_characters;
create policy "Users can update their own characters"
on public.user_characters for update to authenticated
using (auth.uid() = user_id)
with check (auth.uid() = user_id);

drop policy if exists "Users can delete their own characters" on public.user_characters;
create policy "Users can delete their own characters"
on public.user_characters for delete to authenticated
using (auth.uid() = user_id);

create table if not exists public.video_projects (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  title text not null default 'مشروع جديد',
  prompt text not null default '',
  project_type text not null default 'موشن جرافيك 2D',
  aspect_ratio text not null default '9:16',
  updated_at timestamptz not null default now()
);

create index if not exists video_projects_user_id_idx on public.video_projects(user_id);

alter table public.video_projects enable row level security;

drop policy if exists "Users can read their own projects" on public.video_projects;
create policy "Users can read their own projects"
on public.video_projects for select to authenticated
using (auth.uid() = user_id);

drop policy if exists "Users can add their own projects" on public.video_projects;
create policy "Users can add their own projects"
on public.video_projects for insert to authenticated
with check (auth.uid() = user_id);

drop policy if exists "Users can update their own projects" on public.video_projects;
create policy "Users can update their own projects"
on public.video_projects for update to authenticated
using (auth.uid() = user_id)
with check (auth.uid() = user_id);

drop policy if exists "Users can delete their own projects" on public.video_projects;
create policy "Users can delete their own projects"
on public.video_projects for delete to authenticated
using (auth.uid() = user_id);
