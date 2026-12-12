import Link from 'next/link'

export const dynamic = 'force-dynamic'

export const metadata = {
  title: 'Cannot reach authentication service — Forex Academy',
}

/**
 * Shown when the server has a session cookie but cannot verify it because
 * Supabase Auth is unreachable from the server (network egress blocked,
 * DNS failure, or an outage).
 *
 * Deliberately does NOT sign the user out: their session is still valid, and
 * discarding it would make an infrastructure problem look like a bad password.
 */
export default async function AuthUnreachablePage({
  searchParams,
}: {
  searchParams: Promise<{ next?: string; stale?: string }>
}) {
  const { next, stale } = await searchParams
  const hadSession = stale === '1'
  const retryHref = next && next.startsWith('/') && !next.startsWith('//') ? next : '/'

  return (
    <div className="min-h-screen bg-darkNavy flex items-center justify-center p-6">
      <div className="w-full max-w-lg bg-surfaceNavy border border-cardNavy rounded-2xl p-8 space-y-4">
        <div>
          <p className="text-primaryGold text-xs font-semibold uppercase tracking-wider">Forex Academy</p>
          <h1 className="text-2xl font-bold text-white mt-2">Cannot reach the authentication service</h1>
        </div>

        <p className="text-sm text-slate-300">
          {hadSession
            ? 'You are signed in, but this server could not verify your session because it cannot reach Supabase Auth.'
            : 'This server could not reach Supabase Auth, so it cannot check whether you are signed in.'}
        </p>

        <div className="bg-amber-500/10 border border-amber-500/40 rounded-lg p-3 text-amber-200 text-sm space-y-2">
          <p className="font-semibold">Your session has been kept.</p>
          <p className="text-amber-200/80">
            This is a connectivity problem, not a wrong password. Signing out is not required and will not help.
          </p>
        </div>

        <div className="text-xs text-slate-400 space-y-1">
          <p className="font-semibold text-slate-300">What likely happened</p>
          <p>
            The device or network this app runs on blocks outbound HTTPS to the Supabase project
            (<code className="text-slate-300">*.supabase.co</code>). Sandboxed and locked-down networks
            allow only a small allow-list of hosts.
          </p>
        </div>

        <div className="flex flex-wrap gap-3 pt-2">
          <Link
            href={retryHref}
            className="bg-primaryGold text-darkNavy font-bold px-4 py-2 rounded-lg hover:bg-goldLight transition text-sm"
          >
            Try again
          </Link>
          <form action="/auth/signout" method="post">
            <button
              type="submit"
              className="border border-cardNavy text-slate-300 hover:text-white px-4 py-2 rounded-lg text-sm"
            >
              Sign out instead
            </button>
          </form>
        </div>
      </div>
    </div>
  )
}
