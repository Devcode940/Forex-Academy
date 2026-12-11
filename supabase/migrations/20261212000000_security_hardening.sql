-- ============================================================================
-- FOREX ACADEMY - SECURITY HARDENING MIGRATION
-- Addresses findings from the security review:
--   1. Missing RLS on subscription_plans, quizzes, ai_processing_jobs
--   2. Self-privilege-escalation via profiles.role updates
--   3. No admin-scoped policies (content managed only client-side)
--   4. Paid lesson content exposed to everyone ("Anyone can view lessons")
--   5. Progress/subscriptions writable without WITH CHECK constraints
--   6. Unconstrained status text columns, missing indexes / FK cleanup
--   7. Fix: define has_active_subscription() before policies that reference it
--   8. Fix: make preview views SECURITY DEFINER (safe-column projection only)
--   9. Fix: bootstrap profiles on auth.users insert (missing INSERT path)
-- ============================================================================

-- ----------------------------------------------------------------------------
-- Helper: is the current caller an admin (SECURITY DEFINER avoids recursive
-- RLS evaluation on public.profiles).
-- ----------------------------------------------------------------------------
create or replace function public.is_admin()
returns boolean
language sql
stable
security definer
set search_path = public
as $$
    select exists (
        select 1 from public.profiles p
        where p.id = auth.uid() and p.role in ('admin', 'super_admin')
    );
$$;

revoke execute on function public.is_admin() from anon, public;
grant execute on function public.is_admin() to authenticated;

-- ----------------------------------------------------------------------------
-- Active-subscription predicate (SECURITY DEFINER to avoid RLS recursion).
-- MUST be defined before any policy that references it.
-- ----------------------------------------------------------------------------
create or replace function public.has_active_subscription(p_user uuid)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
    select exists (
        select 1 from public.subscriptions s
        where s.user_id = p_user
          and s.status in ('active', 'trialing')
          and s.current_period_end > now()
    );
$$;

revoke execute on function public.has_active_subscription(uuid) from anon, public;
grant execute on function public.has_active_subscription(uuid) to authenticated;

-- ----------------------------------------------------------------------------
-- 1. Auto-update updated_at columns
-- ----------------------------------------------------------------------------
create or replace function public.set_updated_at()
returns trigger
language plpgsql
as $$
begin
    new.updated_at := timezone('utc'::text, now());
    return new;
end;
$$;

drop trigger if exists trg_profiles_updated_at on public.profiles;
create trigger trg_profiles_updated_at
    before update on public.profiles
    for each row execute function public.set_updated_at();

drop trigger if exists trg_progress_updated_at on public.lesson_progress;
create trigger trg_progress_updated_at
    before update on public.lesson_progress
    for each row execute function public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 2. Prevent privilege escalation: role changes require super_admin.
--    Runs BEFORE the row is written; raises unless the caller is a
--    super_admin (or the role is unchanged, e.g. normal profile edits).
-- ----------------------------------------------------------------------------
create or replace function public.protect_profile_role()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
    caller_id uuid := auth.uid();
    caller_role user_role;
begin
    if new.role is distinct from old.role then
        if caller_id is null then
            raise exception 'role changes require an authenticated super_admin';
        end if;
        select role into caller_role from public.profiles where id = caller_id;
        if caller_role is distinct from 'super_admin'::user_role then
            raise exception 'only super_admin may change user roles';
        end if;
    end if;
    -- Users may never demote/delete the last super_admin implicitly.
    return new;
end;
$$;

drop trigger if exists trg_profiles_protect_role on public.profiles;
create trigger trg_profiles_protect_role
    before update on public.profiles
    for each row execute function public.protect_profile_role();

-- ----------------------------------------------------------------------------
-- 2b. Bootstrap a profile row when a new auth user is created.
--     Without this (and with RLS enabled, no INSERT policy in migration 1),
--     signups cannot create a profile row.
-- ----------------------------------------------------------------------------
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
    insert into public.profiles (id, email, full_name, role)
    values (
        new.id,
        coalesce(new.email, ''),
        coalesce(new.raw_user_meta_data ->> 'full_name', new.raw_user_meta_data ->> 'name', ''),
        'student'::public.user_role
    )
    on conflict (id) do update
        set email = excluded.email,
            full_name = case
                when public.profiles.full_name is null or public.profiles.full_name = ''
                    then excluded.full_name
                else public.profiles.full_name
            end,
            updated_at = timezone('utc'::text, now());
    return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
    after insert on auth.users
    for each row execute function public.handle_new_user();

-- ----------------------------------------------------------------------------
-- 3. Constrain free-text status columns + add missing FK actions & uniqueness
-- ----------------------------------------------------------------------------
alter table public.subscriptions
    drop constraint if exists subscriptions_status_check;
alter table public.subscriptions
    add constraint subscriptions_status_check
    check (status in ('active', 'canceled', 'past_due', 'trialing'));

alter table public.media_assets
    drop constraint if exists media_assets_processing_status_check;
alter table public.media_assets
    add constraint media_assets_processing_status_check
    check (processing_status in ('Uploaded', 'Processing', 'Analysis Completed', 'Validation Failed', 'Approved', 'Published', 'Rejected'));

alter table public.ai_processing_jobs
    drop constraint if exists ai_processing_jobs_status_check;
alter table public.ai_processing_jobs
    add constraint ai_processing_jobs_status_check
    check (job_status in ('Pending', 'Running', 'Completed', 'Failed'));

alter table public.subscriptions
    drop constraint if exists subscriptions_plan_id_fkey;
alter table public.subscriptions
    add constraint subscriptions_plan_id_fkey
    foreign key (plan_id) references public.subscription_plans(id) on delete restrict;

create unique index if not exists uq_modules_course_order
    on public.modules(course_id, order_index);
create unique index if not exists uq_lessons_module_order
    on public.lessons(module_id, order_index);
create unique index if not exists uq_subscriptions_one_per_user_plan
    on public.subscriptions(user_id, plan_id);

create index if not exists idx_subscriptions_user on public.subscriptions(user_id);
create index if not exists idx_subscriptions_status on public.subscriptions(status);
create index if not exists idx_media_uploader on public.media_assets(uploader_id);
create index if not exists idx_quizzes_lesson on public.quizzes(lesson_id);
create index if not exists idx_ai_jobs_asset on public.ai_processing_jobs(media_asset_id);
create index if not exists idx_progress_lesson on public.lesson_progress(lesson_id);

-- ----------------------------------------------------------------------------
-- 4. Enable RLS on the tables that were left unprotected
-- ----------------------------------------------------------------------------
alter table public.subscription_plans enable row level security;
alter table public.quizzes enable row level security;
alter table public.ai_processing_jobs enable row level security;

-- ----------------------------------------------------------------------------
-- 5. Replace / add policies
-- ----------------------------------------------------------------------------

-- Drop the overly-permissive legacy policies being tightened here.
drop policy if exists "Users can view own profile" on public.profiles;
drop policy if exists "Users can update own profile" on public.profiles;
drop policy if exists "Anyone can view modules" on public.modules;
drop policy if exists "Anyone can view lessons" on public.lessons;
drop policy if exists "Users manage own progress" on public.lesson_progress;
drop policy if exists "Users view own subscriptions" on public.subscriptions;

-- Profiles: users can read their own row; admins can read all.
create policy "Users can view own profile"
    on public.profiles for select
    using (auth.uid() = id or public.is_admin());

-- Profiles: allow the authenticated user to insert their own row as a
-- fallback (the auth.users trigger is the primary bootstrap path).
create policy "Users can insert own profile"
    on public.profiles for insert
    with check (auth.uid() = id and role = 'student'::public.user_role);

-- Profiles: own-row updates require WITH CHECK so a user cannot insert
-- another identity; role column itself guarded by trigger above.
create policy "Users can update own profile"
    on public.profiles for update
    using (auth.uid() = id)
    with check (auth.uid() = id);

-- Modules: readable for published courses (metadata), admin-managed writes.
create policy "Anyone can view modules of published courses"
    on public.modules for select
    using (exists (
        select 1 from public.courses c
        where c.id = modules.course_id and c.is_published = true
    ));

create policy "Admins manage modules"
    on public.modules for all
    using (public.is_admin())
    with check (public.is_admin());

-- Lessons: full rows (including video/content/pdf) are restricted to
-- entitled users and admins. Public metadata preview is exposed ONLY via
-- the lesson_previews view below (SECURITY DEFINER, safe columns only).
create policy "Admins manage lessons"
    on public.lessons for all
    using (public.is_admin())
    with check (public.is_admin());

create policy "Subscribers can view lessons"
    on public.lessons for select
    using (
        public.is_admin()
        or public.has_active_subscription(auth.uid())
    );

-- Public preview of lesson metadata only (no video_url/content_text/pdf).
-- SECURITY DEFINER (security_invoker=false) so anon/authenticated can read
-- the preview without granting direct SELECT on full lesson rows.
create or replace view public.lesson_previews
with (security_invoker = false)
as
select l.id, l.module_id, l.title, l.duration_minutes, l.order_index,
       l.learning_objectives, l.key_terminology
from public.lessons l
join public.modules m on m.id = l.module_id
join public.courses c on c.id = m.course_id
where c.is_published = true;

grant select on public.lesson_previews to anon, authenticated;

-- Quizzes: raw table contains correct_answer_index, so no student/anon
-- SELECT policy is granted. Admins get full access. Public/student reads go
-- through quiz_questions_public view (SECURITY DEFINER, safe columns only).
create policy "Admins manage quizzes"
    on public.quizzes for all
    using (public.is_admin())
    with check (public.is_admin());

create or replace view public.quiz_questions_public
with (security_invoker = false)
as
select q.id, q.lesson_id, q.question, q.options, q.explanation
from public.quizzes q
join public.lessons l on l.id = q.lesson_id
join public.modules m on m.id = l.module_id
join public.courses c on c.id = m.course_id
where c.is_published = true;

grant select on public.quiz_questions_public to anon, authenticated;

-- Subscription plans: read-only catalog for clients, admin-managed writes.
create policy "Anyone can view active plans"
    on public.subscription_plans for select
    using (is_active = true);

create policy "Admins manage plans"
    on public.subscription_plans for all
    using (public.is_admin())
    with check (public.is_admin());

-- Subscriptions: reads remain self-service; ALL writes go through the
-- admin/service-role path only (Stripe webhook uses service_role which
-- bypasses RLS). Clients must never mutate entitlement state directly.
create policy "Users view own subscriptions"
    on public.subscriptions for select
    using (auth.uid() = user_id or public.is_admin());

create policy "Admins manage subscriptions"
    on public.subscriptions for all
    using (public.is_admin())
    with check (public.is_admin());

-- Lesson progress: self-service with WITH CHECK enforced.
create policy "Users manage own progress"
    on public.lesson_progress for all
    using (auth.uid() = user_id)
    with check (auth.uid() = user_id);

-- Media assets: uploader can insert/view own rows; admins manage everything.
create policy "Uploaders view own media"
    on public.media_assets for select
    using (uploader_id = auth.uid() or public.is_admin());

create policy "Authenticated users upload media"
    on public.media_assets for insert
    with check (uploader_id = auth.uid());

create policy "Admins manage media"
    on public.media_assets for update
    using (public.is_admin())
    with check (public.is_admin());

create policy "Admins delete media"
    on public.media_assets for delete
    using (public.is_admin());

-- AI processing jobs: admin-only (populated server-side by workers).
create policy "Admins manage ai jobs"
    on public.ai_processing_jobs for all
    using (public.is_admin())
    with check (public.is_admin());

-- Courses: admin write path (read policy already exists).
create policy "Admins manage courses"
    on public.courses for all
    using (public.is_admin())
    with check (public.is_admin());
