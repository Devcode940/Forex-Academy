import { createClient } from '@supabase/supabase-js'
import { requireSupabaseEnv, getSupabaseServiceRoleKey } from './env'

export function createAdminClient() {
  const env = requireSupabaseEnv()
  const serviceRoleKey = getSupabaseServiceRoleKey()
  if (!serviceRoleKey) {
    throw new Error('SUPABASE_SERVICE_ROLE_KEY is not configured (server-only).')
  }

  return createClient(env.url, serviceRoleKey, {
    auth: {
      autoRefreshToken: false,
      persistSession: false,
    },
  })
}
