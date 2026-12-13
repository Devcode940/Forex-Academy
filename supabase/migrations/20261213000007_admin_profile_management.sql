-- ============================================================================
-- FOREX ACADEMY - ADMIN PROFILE MANAGEMENT
--
-- Found by behavioural testing: an existing super_admin could not promote
-- another user at all. The only UPDATE policy on public.profiles was
-- `using (auth.uid() = id)` (own row), so an admin's statement matched zero
-- rows and the role silently stayed unchanged - a silent failure, which is
-- worse than a visible error.
--
-- Fix: add an explicit admin policy. protect_profile_role() still governs
-- changes to the role column, and the self-service policy still pins the role
-- via role_is_unchanged() so ordinary users cannot promote themselves.
-- ============================================================================

drop policy if exists "Admins can update any profile" on public.profiles;
create policy "Admins can update any profile"
    on public.profiles for update
    using (public.is_admin())
    with check (public.is_admin());

-- Admins may provision a profile row for an auth user whose bootstrap trigger
-- did not run (e.g. accounts created before this migration).
drop policy if exists "Admins can insert profiles" on public.profiles;
create policy "Admins can insert profiles"
    on public.profiles for insert
    with check (public.is_admin());
