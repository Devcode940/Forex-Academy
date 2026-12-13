-- ============================================================================
-- FOREX ACADEMY - CRITICAL: ROLE ESCALATION FIX
--
-- Found by adversarial testing against the live database:
--
--   Acting as the student account, this statement SUCCEEDED and left the
--   student with role = 'super_admin':
--
--       update public.profiles set role = 'super_admin' where id = auth.uid();
--
-- Root cause: protect_profile_role() treated `session_user` as proof of a
-- trusted server context. `session_user` is the *login* role and does not
-- change when a session runs `set role`, so any connection logged in as
-- `postgres` (SQL console, migrations, psql) bypassed the guard even after
-- switching to `authenticated`. The RLS update policy legitimately allows a
-- user to update their own row, so this trigger was the only defence - and it
-- was bypassable.
--
-- Fix: trust ONLY the effective role (`current_setting('role')`), i.e. the role
-- the statement actually executes as. A request arriving through PostgREST as
-- `authenticated` can never satisfy that check, while genuine server contexts
-- still can.
-- ============================================================================

create or replace function public.protect_profile_role()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
    caller_id uuid := auth.uid();
    caller_role public.user_role;
    -- `true` keeps the lookup from raising when the GUC is unset.
    eff_role text := coalesce(nullif(current_setting('role', true), ''), current_user);
begin
    if new.role is distinct from old.role then
        -- Trusted server-side contexts only. Deliberately excludes session_user.
        if eff_role in ('postgres', 'supabase_admin', 'service_role', 'supabase_auth_admin') then
            return new;
        end if;

        if caller_id is null then
            raise exception 'role changes require an authenticated super_admin'
                using errcode = '42501';
        end if;

        select role into caller_role from public.profiles where id = caller_id;
        if caller_role is distinct from 'super_admin'::public.user_role then
            raise exception 'only super_admin may change user roles'
                using errcode = '42501';
        end if;
    end if;

    return new;
end;
$$;

-- ----------------------------------------------------------------------------
-- Defence in depth: even if a role value slipped past the trigger, the RLS
-- update policy must not permit an ordinary user to write a privileged role.
-- A WITH CHECK expression cannot reference OLD, so the comparison happens in a
-- SECURITY DEFINER helper.
-- ----------------------------------------------------------------------------
create or replace function public.role_is_unchanged(p_id uuid, p_new_role public.user_role)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
    select exists (
        select 1 from public.profiles p
        where p.id = p_id and p.role = p_new_role
    );
$$;

revoke execute on function public.role_is_unchanged(uuid, public.user_role) from public;
grant execute on function public.role_is_unchanged(uuid, public.user_role) to authenticated, anon;

drop policy if exists "Users can update own profile" on public.profiles;
create policy "Users can update own profile"
    on public.profiles for update
    using (auth.uid() = id)
    with check (
        auth.uid() = id
        and (
            public.is_admin()
            or public.role_is_unchanged(id, role)
        )
    );
