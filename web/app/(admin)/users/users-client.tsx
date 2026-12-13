'use client'

import { useCallback, useEffect, useState } from 'react'

type AppUser = {
  id: string
  email: string | null
  fullName: string | null
  role: string
  createdAt: string | null
}

const ROLES = ['student', 'admin', 'super_admin'] as const

export default function UsersClient({
  serviceRoleConfigured,
}: {
  serviceRoleConfigured: boolean
}) {
  const [users, setUsers] = useState<AppUser[]>([])
  const [canManage, setCanManage] = useState(false)
  const [currentUserId, setCurrentUserId] = useState<string | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [notice, setNotice] = useState<string | null>(null)
  const [busyId, setBusyId] = useState<string | null>(null)

  const [inviteEmail, setInviteEmail] = useState('')
  const [inviteName, setInviteName] = useState('')
  const [inviteRole, setInviteRole] = useState<string>('student')
  const [inviting, setInviting] = useState(false)

  const load = useCallback(async () => {
    setLoading(true)
    setError(null)
    try {
      const response = await fetch('/api/admin/users', { cache: 'no-store' })
      const payload = await response.json().catch(() => ({}))
      if (!response.ok) {
        setError(payload.error ?? `Could not load users (${response.status}).`)
        return
      }
      setUsers(payload.users ?? [])
      setCanManage(Boolean(payload.canManage))
      setCurrentUserId(payload.currentUserId ?? null)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Network error.')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    void load()
  }, [load])

  async function changeRole(user: AppUser, role: string) {
    if (role === user.role) return
    setError(null)
    setNotice(null)
    setBusyId(user.id)
    try {
      const response = await fetch('/api/admin/users', {
        method: 'PATCH',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ userId: user.id, role }),
      })
      const payload = await response.json().catch(() => ({}))
      if (!response.ok) {
        setError(payload.error ?? `Could not update role (${response.status}).`)
        return
      }
      setNotice(`${user.email ?? user.id} is now ${role}.`)
      await load()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Network error.')
    } finally {
      setBusyId(null)
    }
  }

  async function invite(event: React.FormEvent) {
    event.preventDefault()
    setError(null)
    setNotice(null)
    setInviting(true)
    try {
      const response = await fetch('/api/admin/users', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email: inviteEmail, fullName: inviteName, role: inviteRole }),
      })
      const payload = await response.json().catch(() => ({}))
      if (!response.ok) {
        setError(payload.error ?? `Could not invite (${response.status}).`)
        return
      }
      setNotice(`Invite sent to ${inviteEmail}.`)
      setInviteEmail('')
      setInviteName('')
      setInviteRole('student')
      await load()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Network error.')
    } finally {
      setInviting(false)
    }
  }

  return (
    <div className="space-y-6">
      {error && (
        <div role="alert" className="rounded-lg border border-red-500/30 bg-red-500/10 p-3 text-sm text-red-200">
          {error}
        </div>
      )}
      {notice && (
        <div role="status" className="rounded-lg border border-emerald-500/30 bg-emerald-500/10 p-3 text-sm text-emerald-200">
          {notice}
        </div>
      )}

      <div className="overflow-x-auto rounded-xl border border-cardNavy">
        <table className="w-full min-w-[720px] text-left text-sm">
          <caption className="sr-only">Accounts and their roles</caption>
          <thead className="bg-surfaceNavy text-xs uppercase tracking-wide text-slate-400">
            <tr>
              <th scope="col" className="px-4 py-3">Account</th>
              <th scope="col" className="px-4 py-3">Role</th>
              <th scope="col" className="px-4 py-3">Joined</th>
              <th scope="col" className="px-4 py-3">
                <span className="sr-only">Change role</span>
              </th>
            </tr>
          </thead>
          <tbody className="divide-y divide-cardNavy">
            {loading && (
              <tr>
                <td colSpan={4} className="px-4 py-6 text-center text-slate-400">
                  Loading accounts…
                </td>
              </tr>
            )}

            {!loading && users.length === 0 && (
              <tr>
                <td colSpan={4} className="px-4 py-6 text-center text-slate-400">
                  No accounts yet. Sign up on the login page to create the first super_admin.
                </td>
              </tr>
            )}

            {users.map((user) => {
              const isSelf = user.id === currentUserId
              return (
                <tr key={user.id} className="bg-darkNavy/40">
                  <td className="px-4 py-3">
                    <p className="text-slate-100">{user.fullName || '—'}</p>
                    <p className="text-xs text-slate-400">{user.email ?? user.id}</p>
                  </td>
                  <td className="px-4 py-3">
                    <span
                      className={`inline-flex rounded-full px-2 py-1 text-xs font-medium ${
                        user.role === 'super_admin'
                          ? 'bg-primaryGold/20 text-primaryGold'
                          : user.role === 'admin'
                            ? 'bg-emerald-500/20 text-emerald-300'
                            : 'bg-slate-500/20 text-slate-300'
                      }`}
                    >
                      {user.role}
                    </span>
                  </td>
                  <td className="px-4 py-3 text-xs text-slate-400">
                    {user.createdAt ? new Date(user.createdAt).toLocaleDateString() : '—'}
                  </td>
                  <td className="px-4 py-3">
                    {isSelf ? (
                      <span className="text-xs text-slate-500">your account</span>
                    ) : canManage ? (
                      <label className="sr-only" htmlFor={`role-${user.id}`}>
                        Role for {user.email ?? user.id}
                      </label>
                    ) : null}
                    {!isSelf && canManage && (
                      <select
                        id={`role-${user.id}`}
                        value={user.role}
                        disabled={busyId === user.id}
                        onChange={(event) => void changeRole(user, event.target.value)}
                        className="rounded-lg border border-cardNavy bg-darkNavy px-2 py-1 text-xs text-white focus:border-primaryGold focus:outline-none disabled:opacity-60"
                      >
                        {ROLES.map((role) => (
                          <option key={role} value={role}>
                            {role}
                          </option>
                        ))}
                      </select>
                    )}
                  </td>
                </tr>
              )
            })}
          </tbody>
        </table>
      </div>

      <form onSubmit={invite} className="space-y-3 rounded-xl border border-cardNavy bg-surfaceNavy p-5">
        <h3 className="text-sm font-semibold text-primaryGold">Invite a user</h3>

        {!serviceRoleConfigured && (
          <p className="rounded-lg border border-amber-500/30 bg-amber-500/10 p-3 text-xs text-amber-200">
            <code>SUPABASE_SERVICE_ROLE_KEY</code> is not set on this deployment, so inviting users
            is unavailable. Users can still self-register on the login page and be promoted here.
          </p>
        )}

        <div className="grid gap-3 sm:grid-cols-[2fr_2fr_1fr_auto] sm:items-end">
          <div>
            <label htmlFor="invite-email" className="mb-1 block text-xs text-slate-300">
              Email
            </label>
            <input
              id="invite-email"
              type="email"
              value={inviteEmail}
              onChange={(event) => setInviteEmail(event.target.value)}
              required
              maxLength={254}
              className="w-full rounded-lg border border-cardNavy bg-darkNavy px-3 py-2 text-sm text-white focus:border-primaryGold focus:outline-none"
            />
          </div>
          <div>
            <label htmlFor="invite-name" className="mb-1 block text-xs text-slate-300">
              Full name
            </label>
            <input
              id="invite-name"
              value={inviteName}
              onChange={(event) => setInviteName(event.target.value)}
              maxLength={160}
              className="w-full rounded-lg border border-cardNavy bg-darkNavy px-3 py-2 text-sm text-white focus:border-primaryGold focus:outline-none"
            />
          </div>
          <div>
            <label htmlFor="invite-role" className="mb-1 block text-xs text-slate-300">
              Role
            </label>
            <select
              id="invite-role"
              value={inviteRole}
              onChange={(event) => setInviteRole(event.target.value)}
              className="w-full rounded-lg border border-cardNavy bg-darkNavy px-3 py-2 text-sm text-white focus:border-primaryGold focus:outline-none"
            >
              {ROLES.map((role) => (
                <option key={role} value={role}>
                  {role}
                </option>
              ))}
            </select>
          </div>
          <button
            type="submit"
            disabled={inviting || !serviceRoleConfigured || !canManage}
            className="rounded-lg bg-primaryGold px-4 py-2 text-sm font-semibold text-darkNavy disabled:opacity-50"
          >
            {inviting ? 'Inviting…' : 'Invite'}
          </button>
        </div>
        {!canManage && (
          <p className="text-xs text-slate-500">
            Only a super_admin can invite users or change roles.
          </p>
        )}
      </form>
    </div>
  )
}
