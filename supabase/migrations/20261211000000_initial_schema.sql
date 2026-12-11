-- ============================================================================
-- FOREX ACADEMY - SUPABASE / POSTGRESQL INITIAL DATABASE MIGRATION
-- ============================================================================

-- Enable UUID extension
create extension if not exists "uuid-ossp";

-- 1. ROLES & PROFILES
create type user_role as enum ('student', 'admin', 'super_admin');

create table public.profiles (
    id uuid references auth.users on delete cascade primary key,
    email text unique not null,
    full_name text,
    role user_role default 'student'::user_role not null,
    avatar_url text,
    created_at timestamp with time zone default timezone('utc'::text, now()) not null,
    updated_at timestamp with time zone default timezone('utc'::text, now()) not null
);

-- 2. SUBSCRIPTION PLANS & SUBSCRIPTIONS
create table public.subscription_plans (
    id uuid default uuid_generate_v4() primary key,
    name text not null,
    price numeric(10,2) not null,
    interval text not null, -- 'monthly', 'annually'
    features jsonb not null default '[]'::jsonb,
    is_active boolean default true,
    created_at timestamp with time zone default timezone('utc'::text, now()) not null
);

create table public.subscriptions (
    id uuid default uuid_generate_v4() primary key,
    user_id uuid references public.profiles(id) on delete cascade not null,
    plan_id uuid references public.subscription_plans(id) not null,
    status text not null, -- 'active', 'canceled', 'past_due'
    current_period_start timestamp with time zone not null,
    current_period_end timestamp with time zone not null,
    created_at timestamp with time zone default timezone('utc'::text, now()) not null
);

-- 3. COURSES, MODULES, LESSONS
create table public.courses (
    id uuid default uuid_generate_v4() primary key,
    title text not null,
    description text not null,
    level text not null, -- 'Beginner', 'Intermediate', 'Advanced'
    category text not null,
    duration_hours int not null default 10,
    is_published boolean default false,
    created_at timestamp with time zone default timezone('utc'::text, now()) not null
);

create table public.modules (
    id uuid default uuid_generate_v4() primary key,
    course_id uuid references public.courses(id) on delete cascade not null,
    title text not null,
    order_index int not null,
    created_at timestamp with time zone default timezone('utc'::text, now()) not null
);

create table public.lessons (
    id uuid default uuid_generate_v4() primary key,
    module_id uuid references public.modules(id) on delete cascade not null,
    title text not null,
    duration_minutes int not null default 15,
    video_url text,
    content_text text,
    pdf_resource_name text,
    learning_objectives jsonb default '[]'::jsonb,
    key_terminology jsonb default '{}'::jsonb,
    order_index int not null,
    created_at timestamp with time zone default timezone('utc'::text, now()) not null
);

-- 4. MEDIA ASSETS & AI PROCESSING JOBS
create table public.media_assets (
    id uuid default uuid_generate_v4() primary key,
    file_name text not null,
    file_type text not null,
    file_size text not null,
    storage_url text not null,
    uploader_id uuid references public.profiles(id) not null,
    processing_status text default 'Uploaded' not null,
    ai_summary text,
    created_at timestamp with time zone default timezone('utc'::text, now()) not null
);

create table public.ai_processing_jobs (
    id uuid default uuid_generate_v4() primary key,
    media_asset_id uuid references public.media_assets(id) on delete cascade not null,
    job_status text default 'Pending' not null,
    extracted_data jsonb,
    error_message text,
    created_at timestamp with time zone default timezone('utc'::text, now()) not null
);

-- 5. QUIZZES & PROGRESS
create table public.quizzes (
    id uuid default uuid_generate_v4() primary key,
    lesson_id uuid references public.lessons(id) on delete cascade not null,
    question text not null,
    options jsonb not null,
    correct_answer_index int not null,
    explanation text not null
);

create table public.lesson_progress (
    id uuid default uuid_generate_v4() primary key,
    user_id uuid references public.profiles(id) on delete cascade not null,
    lesson_id uuid references public.lessons(id) on delete cascade not null,
    is_completed boolean default false,
    updated_at timestamp with time zone default timezone('utc'::text, now()) not null,
    unique(user_id, lesson_id)
);

-- ============================================================================
-- ROW LEVEL SECURITY (RLS) POLICIES
-- ============================================================================

alter table public.profiles enable row level security;
alter table public.courses enable row level security;
alter table public.modules enable row level security;
alter table public.lessons enable row level security;
alter table public.media_assets enable row level security;
alter table public.subscriptions enable row level security;
alter table public.lesson_progress enable row level security;

-- Profiles: Users can view/edit their own profile
create policy "Users can view own profile" on public.profiles for select using (auth.uid() = id);
create policy "Users can update own profile" on public.profiles for update using (auth.uid() = id);

-- Courses/Modules/Lessons: Anyone can view published courses
create policy "Anyone can view published courses" on public.courses for select using (is_published = true);
create policy "Anyone can view modules" on public.modules for select using (true);
create policy "Anyone can view lessons" on public.lessons for select using (true);

-- Lesson Progress: Users manage their own progress
create policy "Users manage own progress" on public.lesson_progress for all using (auth.uid() = user_id);

-- Subscriptions: Users view own subscription
create policy "Users view own subscriptions" on public.subscriptions for select using (auth.uid() = user_id);

-- Indexes for performance
create index idx_courses_published on public.courses(is_published);
create index idx_modules_course on public.modules(course_id);
create index idx_lessons_module on public.lessons(module_id);
create index idx_progress_user on public.lesson_progress(user_id);
