import { createClient } from '@/lib/supabase/server'

export type AppRole = 'student' | 'admin' | 'super_admin'

export type CurrentUser = {
  id: string
  email: string | null
  fullName: string | null
  role: AppRole
}

export async function getCurrentUser(): Promise<CurrentUser | null> {
  const supabase = await createClient()
  const {
    data: { user },
    error: userError,
  } = await supabase.auth.getUser()

  if (userError || !user) return null

  const { data: profile } = await supabase
    .from('profiles')
    .select('id, email, full_name, role')
    .eq('id', user.id)
    .maybeSingle()

  const role = (profile?.role as AppRole | undefined) ?? 'student'

  return {
    id: user.id,
    email: profile?.email ?? user.email ?? null,
    fullName: profile?.full_name ?? (user.user_metadata?.full_name as string | undefined) ?? null,
    role,
  }
}

export function isAdminRole(role: AppRole): boolean {
  return role === 'admin' || role === 'super_admin'
}
