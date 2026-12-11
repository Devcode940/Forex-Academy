import { NextResponse } from 'next/server'
import { isAdminRole, getCurrentUser, type CurrentUser } from '@/lib/auth'
import { getSupabaseEnv } from '@/lib/supabase/env'

export type AdminApiGuard =
  | { ok: true; user: CurrentUser }
  | { ok: false; response: NextResponse }

export async function requireAdminApi(): Promise<AdminApiGuard> {
  const env = getSupabaseEnv()
  if (!env) {
    return {
      ok: false,
      response: NextResponse.json(
        { error: 'Supabase is not configured. Set NEXT_PUBLIC_SUPABASE_URL and NEXT_PUBLIC_SUPABASE_ANON_KEY.' },
        { status: 503 }
      ),
    }
  }

  const user = await getCurrentUser()
  if (!user) {
    return { ok: false, response: NextResponse.json({ error: 'Authentication required.' }, { status: 401 }) }
  }
  if (!isAdminRole(user.role)) {
    return { ok: false, response: NextResponse.json({ error: 'Admin role required.' }, { status: 403 }) }
  }

  return { ok: true, user }
}
