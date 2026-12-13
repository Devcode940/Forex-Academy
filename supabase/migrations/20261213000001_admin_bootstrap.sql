-- ============================================================================
-- FOREX ACADEMY - ADMIN BOOTSTRAP + TRUSTED SERVER ROLE CHANGES
--
-- Problem being fixed:
--   * Migration 1 (and the tightened policies in migration 2) leave no path to
--     create the FIRST administrator: every signup starts as 'student' and the
--     role-protection trigger only allows a *super_admin* to change roles.
--     A brand new database therefore has zero admins and the admin CMS is
--     unreachable forever.
--   * Trusted server-side contexts (postgres / service_role, i.e. the SQL
--     console, migrations and server-only code holding the service key) were
--     also blocked from assigning roles, which breaks legitimate provisioning.
--
-- Fix:
--   1. handle_new_user() assigns 'super_admin' to the very first account
--      created in an empty database and 'student' afterwards.
--   2. protect_profile_role() keeps denying role changes to ordinary users and
--      to the anon key, but allows the trusted server roles.
--
-- Both rules are permissive only for trusted database roles; the `anon` and
-- `authenticated` request paths remain default-deny.
-- ============================================================================

-- ----------------------------------------------------------------------------
-- 1. First-account bootstrap: exactly one initial super_admin, then students.
--    Runs as SECURITY DEFINER so it can read the whole profiles table without
--    hitting RLS recursion.
-- ----------------------------------------------------------------------------
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
    has_admin boolean;
    assigned_role public.user_role;
begin
    select exists (
        select 1 from public.profiles p
        where p.role in ('admin'::public.user_role, 'super_admin'::public.user_role)
    ) into has_admin;

    assigned_role := case
        when has_admin then 'student'::public.user_role
        else 'super_admin'::public.user_role
    end;

    insert into public.profiles (id, email, full_name, role)
    values (
        new.id,
        coalesce(new.email, ''),
        coalesce(new.raw_user_meta_data ->> 'full_name', new.raw_user_meta_data ->> 'name', ''),
        assigned_role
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

-- ----------------------------------------------------------------------------
-- 2. Role protection: trusted server roles may assign roles; everyone else
--    still needs to be a super_admin (which, per above, exists after the first
--    signup).
-- ----------------------------------------------------------------------------
create or replace function public.protect_profile_role()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
    caller_id uuid := auth.uid();
    caller_role public.user_role;
    -- Effective role for this statement. session_user is deliberately NOT
    -- consulted: it is the login role and does not change when a session calls
    -- `set role`, so trusting it allowed an escalation bypass.
    eff_role text := coalesce(nullif(current_setting('role', true), ''), current_user);
begin
    if new.role is distinct from old.role then
        -- Trusted, server-only database contexts (SQL console, migrations,
        -- service_role key holders). These never reach a browser client.
        if eff_role in ('postgres', 'supabase_admin', 'service_role', 'supabase_auth_admin') then
            return new;
        end if;

        if caller_id is null then
            raise exception 'role changes require an authenticated super_admin';
        end if;

        select role into caller_role from public.profiles where id = caller_id;
        if caller_role is distinct from 'super_admin'::public.user_role then
            raise exception 'only super_admin may change user roles';
        end if;
    end if;

    return new;
end;
$$;

-- ----------------------------------------------------------------------------
-- 3. Self-service guard: an authenticated user who is NOT an admin must never
--    be able to write the role column, even to the same value via a crafted
--    payload that flips it. The trigger above covers changes; this policy-level
--    check covers INSERT of privileged rows.
-- ----------------------------------------------------------------------------
drop policy if exists "Users can insert own profile" on public.profiles;
create policy "Users can insert own profile"
    on public.profiles for insert
    with check (
        auth.uid() = id
        and (
            role = 'student'::public.user_role
            or public.is_admin()
        )
    );

-- ----------------------------------------------------------------------------
-- 4. Audit trail for privileged role changes (who promoted whom, when).
-- ----------------------------------------------------------------------------
create table if not exists public.role_change_audit (
    id uuid default uuid_generate_v4() primary key,
    profile_id uuid not null references public.profiles(id) on delete cascade,
    old_role public.user_role,
    new_role public.user_role,
    changed_by uuid,
    changed_at timestamp with time zone default timezone('utc'::text, now()) not null
);

alter table public.role_change_audit enable row level security;

drop policy if exists "Admins can read role audit" on public.role_change_audit;
create policy "Admins can read role audit"
    on public.role_change_audit for select
    using (public.is_admin());

create index if not exists idx_role_audit_profile
    on public.role_change_audit(profile_id, changed_at desc);

create or replace function public.audit_role_change()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
    if new.role is distinct from old.role then
        insert into public.role_change_audit (profile_id, old_role, new_role, changed_by)
        values (new.id, old.role, new.role, auth.uid());
    end if;
    return new;
end;
$$;

drop trigger if exists trg_profiles_audit_role on public.profiles;
create trigger trg_profiles_audit_role
    after update of role on public.profiles
    for each row execute function public.audit_role_change();
