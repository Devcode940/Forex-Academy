import AdminShell from './admin-shell'
import { getCurrentUser, isAdminRole } from '@/lib/auth'
import { getSupabaseEnv } from '@/lib/supabase/env'

export const dynamic = 'force-dynamic'

export default async function AdminLayout({
  children,
}: {
  children: React.ReactNode
}) {
  const env = getSupabaseEnv()
  if (!env) {
    return (
      <div className="min-h-screen bg-darkNavy text-white flex items-center justify-center p-6">
        <div className="max-w-lg bg-surfaceNavy border border-cardNavy rounded-xl p-6 space-y-3">
          <h1 className="text-xl font-bold text-primaryGold">Supabase not configured</h1>
          <p className="text-sm text-slate-300">
            Set <code>NEXT_PUBLIC_SUPABASE_URL</code> and <code>NEXT_PUBLIC_SUPABASE_ANON_KEY</code> to enable the real admin CMS.
          </p>
        </div>
      </div>
    )
  }

  const user = await getCurrentUser()
  if (!user) {
    // Middleware should normally redirect, but defend in depth.
    return (
      <div className="min-h-screen bg-darkNavy text-white flex items-center justify-center p-6">
        <div className="max-w-lg bg-surfaceNavy border border-cardNavy rounded-xl p-6 space-y-3">
          <h1 className="text-xl font-bold text-primaryGold">Sign-in required</h1>
          <p className="text-sm text-slate-300">Please sign in to access the admin CMS.</p>
          <a className="text-primaryGold underline text-sm" href="/login">Go to sign in</a>
        </div>
      </div>
    )
  }

  if (!isAdminRole(user.role)) {
    return (
      <div className="min-h-screen bg-darkNavy text-white flex items-center justify-center p-6">
        <div className="max-w-lg bg-surfaceNavy border border-cardNavy rounded-xl p-6 space-y-3">
          <h1 className="text-xl font-bold text-primaryGold">Administrator access required</h1>
          <p className="text-sm text-slate-300">
            Signed in as <span className="text-white">{user.email ?? user.id}</span>, but this account does not have an admin role.
          </p>
          <p className="text-xs text-slate-400">
            An existing super admin must assign the <code>admin</code> or <code>super_admin</code> role in the <code>profiles</code> table.
          </p>
          <form action="/auth/signout" method="post">
            <button
              type="submit"
              className="mt-2 text-sm font-semibold text-darkNavy bg-primaryGold hover:bg-primaryGold/90 px-4 py-2 rounded-lg"
            >
              Sign out and use a different account
            </button>
          </form>
        </div>
      </div>
    )
  }

  return <AdminShell user={user}>{children}</AdminShell>
}
