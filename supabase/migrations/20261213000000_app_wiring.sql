-- ============================================================================
-- FOREX ACADEMY - APP WIRING MIGRATION
-- Adds AI studio config storage and Supabase Storage bucket/policies for media.
-- ============================================================================

-- ----------------------------------------------------------------------------
-- AI studio configuration (admin-managed, single active row by key)
-- ----------------------------------------------------------------------------
create table if not exists public.ai_studio_configs (
    id uuid default uuid_generate_v4() primary key,
    key text not null unique default 'default',
    model_name text not null default 'gemini-2.5-pro',
    system_prompt text not null default 'You are an expert Forex tutor. Use only verified course materials and be transparent about limitations.',
    temperature numeric(3,2) not null default 0.20 check (temperature >= 0 and temperature <= 2),
    safety_enabled boolean not null default true,
    updated_by uuid references public.profiles(id) on delete set null,
    created_at timestamp with time zone default timezone('utc'::text, now()) not null,
    updated_at timestamp with time zone default timezone('utc'::text, now()) not null
);

alter table public.ai_studio_configs enable row level security;

drop policy if exists "Admins manage ai studio config" on public.ai_studio_configs;
create policy "Admins manage ai studio config"
    on public.ai_studio_configs for all
    using (public.is_admin())
    with check (public.is_admin());

drop trigger if exists trg_ai_studio_configs_updated_at on public.ai_studio_configs;
create trigger trg_ai_studio_configs_updated_at
    before update on public.ai_studio_configs
    for each row execute function public.set_updated_at();

insert into public.ai_studio_configs (key)
values ('default')
on conflict (key) do nothing;

-- ----------------------------------------------------------------------------
-- Media storage bucket
-- ----------------------------------------------------------------------------
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values (
    'course-media',
    'course-media',
    false,
    262144000, -- 250 MB
    array[
        'video/mp4', 'video/webm', 'video/quicktime',
        'application/pdf',
        'image/png', 'image/jpeg', 'image/webp',
        'text/csv',
        'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
        'application/vnd.openxmlformats-officedocument.presentationml.presentation'
    ]
)
on conflict (id) do update set
    public = excluded.public,
    file_size_limit = excluded.file_size_limit,
    allowed_mime_types = excluded.allowed_mime_types;

-- Storage policies for course-media bucket.
-- Admins can upload/read/delete; authenticated users can read (signed URLs also work).
drop policy if exists "Admins can upload course media" on storage.objects;
create policy "Admins can upload course media"
    on storage.objects for insert
    to authenticated
    with check (bucket_id = 'course-media' and public.is_admin());

drop policy if exists "Admins can update course media" on storage.objects;
create policy "Admins can update course media"
    on storage.objects for update
    to authenticated
    using (bucket_id = 'course-media' and public.is_admin())
    with check (bucket_id = 'course-media' and public.is_admin());

drop policy if exists "Admins can delete course media" on storage.objects;
create policy "Admins can delete course media"
    on storage.objects for delete
    to authenticated
    using (bucket_id = 'course-media' and public.is_admin());

drop policy if exists "Admins can read course media" on storage.objects;
create policy "Admins can read course media"
    on storage.objects for select
    to authenticated
    using (bucket_id = 'course-media' and public.is_admin());
