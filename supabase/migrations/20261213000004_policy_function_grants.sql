-- ============================================================================
-- FOREX ACADEMY - POLICY FUNCTION EXECUTION FIX
--
-- Bug found by behavioural testing against the live database:
--   `select ... from public.courses` executed as the `anon` role failed with
--   "permission denied for function is_admin". RLS policies are evaluated with
--   the privileges of the invoking role, so every policy that references a
--   helper function requires that role to hold EXECUTE on it. Revoking EXECUTE
--   from `anon` in the hardening migration therefore broke public catalogue
--   reads entirely.
--
-- Fix:
--   * `is_admin()` takes no arguments and derives the caller from auth.uid(),
--     so granting EXECUTE to `anon` leaks nothing: for anon it is always false.
--   * Subscriber checks in policies move to `is_subscriber()`, also argument
--     free. The argument-taking `has_active_subscription(uuid)` stays
--     server-side only, because with an argument any caller could probe whether
--     an arbitrary user id is a paying subscriber.
-- ============================================================================

-- ----------------------------------------------------------------------------
-- 1. Argument-free subscriber predicate for RLS (no id probing possible).
-- ----------------------------------------------------------------------------
create or replace function public.is_subscriber()
returns boolean
language sql
stable
security definer
set search_path = public
as $$
    select exists (
        select 1 from public.subscriptions s
        where s.user_id = auth.uid()
          and s.status in ('active', 'trialing')
          and s.current_period_end > now()
    );
$$;

revoke execute on function public.is_subscriber() from public;
grant execute on function public.is_subscriber() to anon, authenticated;

-- ----------------------------------------------------------------------------
-- 2. Policies must be evaluable by anon, so grant EXECUTE on the no-argument
--    admin predicate as well (always false without a session).
-- ----------------------------------------------------------------------------
grant execute on function public.is_admin() to anon;

-- ----------------------------------------------------------------------------
-- 3. Argument-taking predicate: authenticated only (server-side checks), never
--    anon, so a caller cannot probe other users' entitlement.
-- ----------------------------------------------------------------------------
revoke execute on function public.has_active_subscription(uuid) from anon, public;
grant execute on function public.has_active_subscription(uuid) to authenticated;

-- ----------------------------------------------------------------------------
-- 4. Rewrite the lesson read policy to use the argument-free predicate.
-- ----------------------------------------------------------------------------
drop policy if exists "Subscribers can view lessons" on public.lessons;
create policy "Subscribers can view lessons"
    on public.lessons for select
    using (public.is_admin() or public.is_subscriber());

-- ----------------------------------------------------------------------------
-- 5. Same treatment for storage: the storage policies call is_admin() and are
--    scoped to `authenticated`, so `anon` needs no grant there. Keep explicit.
-- ----------------------------------------------------------------------------
revoke execute on function public.is_admin() from public;
grant execute on function public.is_admin() to anon, authenticated;
