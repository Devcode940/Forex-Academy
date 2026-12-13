import UsersClient from './users-client'
import { getSupabaseEnv } from '@/lib/supabase/env'

export const dynamic = 'force-dynamic'

export default function UsersPage() {
  const env = getSupabaseEnv()

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-bold text-primaryGold">Users &amp; Roles</h2>
        <p className="mt-1 text-sm text-slate-400">
          Accounts come from Supabase Auth. Roles are stored in <code>profiles</code> and every
          change is recorded in <code>role_change_audit</code>.
        </p>
      </div>

      {!env && (
        <div role="alert" className="rounded-lg border border-amber-500/30 bg-amber-500/10 p-4 text-sm text-amber-200">
          Supabase is not configured, so users cannot be loaded.
        </div>
      )}

      {env && (
        <>
          <div className="rounded-lg border border-cardNavy bg-surfaceNavy p-4 text-sm text-slate-300">
            <p className="font-semibold text-white">How the first administrator works</p>
            <p className="mt-1">
              On an empty database the first account to complete signup becomes{' '}
              <span className="text-primaryGold">super_admin</span> automatically. Later signups are
              students. Only a super_admin can promote or demote other users.
            </p>
          </div>

          <UsersClient serviceRoleConfigured={Boolean(process.env.SUPABASE_SERVICE_ROLE_KEY)} />
        </>
      )}
    </div>
  )
}
