'use client'

import { FormEvent, Suspense, useEffect, useMemo, useState } from 'react'
import { useRouter, useSearchParams } from 'next/navigation'
import { createClient, hasSupabaseBrowserEnv } from '@/lib/supabase/client'

type Mode = 'signin' | 'signup'

function LoginForm() {
  const router = useRouter()
  const searchParams = useSearchParams()
  const nextPath = searchParams.get('next') || '/'
  const urlError = searchParams.get('error')

  const [mode, setMode] = useState<Mode>('signin')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [fullName, setFullName] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [message, setMessage] = useState<string | null>(null)
  const [loading, setLoading] = useState(false)

  const configError = useMemo(() => {
    if (urlError === 'supabase_not_configured') {
      return 'Supabase is not configured. Set NEXT_PUBLIC_SUPABASE_URL and NEXT_PUBLIC_SUPABASE_ANON_KEY.'
    }
    if (!hasSupabaseBrowserEnv()) {
      return 'Supabase is not configured. Set NEXT_PUBLIC_SUPABASE_URL and NEXT_PUBLIC_SUPABASE_ANON_KEY.'
    }
    return null
  }, [urlError])

  // A session that exists in the browser but is silently dropped by the server
  // looks exactly like a wrong password, so surface it explicitly.
  const loopWarning = useMemo(() => {
    if (urlError !== 'session_unverified') return null
    return 'You signed in, but the server could not verify your session because it cannot reach Supabase Auth. Your session was kept — this is a connectivity problem, not a wrong password.'
  }, [urlError])

  const [sessionInBrowser, setSessionInBrowser] = useState(false)
  useEffect(() => {
    // If a session is already stored in this browser, the redirect loop is
    // almost certainly a server-side reachability problem. Detect it so the
    // page can say so instead of just re-prompting for a password.
    if (urlError !== 'session_unverified' || typeof window === 'undefined') return
    let active = true
    ;(async () => {
      try {
        const { createClient } = await import('@/lib/supabase/client')
        const { data } = await createClient().auth.getSession()
        if (active) setSessionInBrowser(Boolean(data.session))
      } catch {
        /* ignore: the warning below already explains the situation */
      }
    })()
    return () => {
      active = false
    }
  }, [urlError])

  async function onSubmit(e: FormEvent) {
    e.preventDefault()
    setLoading(true)
    setError(null)
    setMessage(null)

    try {
      if (configError) {
        setError(configError)
        return
      }

      const supabase = createClient()

      if (mode === 'signup') {
        const siteUrl = window.location.origin
        const { data, error: signUpError } = await supabase.auth.signUp({
          email,
          password,
          options: {
            data: { full_name: fullName.trim() || undefined },
            emailRedirectTo: `${siteUrl}/auth/callback?next=${encodeURIComponent(nextPath)}`,
          },
        })

        if (signUpError) {
          setError(signUpError.message)
          return
        }

        // If email confirmation is required, there is no session yet.
        if (!data.session) {
          setMessage('Account created. Check your email to confirm your account, then sign in.')
          setMode('signin')
          return
        }

        router.replace(nextPath)
        router.refresh()
        return
      }

      const { error: signInError } = await supabase.auth.signInWithPassword({
        email,
        password,
      })

      if (signInError) {
        setError(signInError.message)
        return
      }

      router.replace(nextPath)
      router.refresh()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Authentication failed.')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="min-h-screen bg-darkNavy flex items-center justify-center p-6">
      <div className="w-full max-w-md bg-surfaceNavy border border-cardNavy rounded-2xl p-8 space-y-6">
        <div>
          <p className="text-primaryGold text-xs font-semibold uppercase tracking-wider">Forex Academy</p>
          <h1 className="text-2xl font-bold text-white mt-2">
            {mode === 'signin' ? 'Admin sign-in' : 'Create account'}
          </h1>
          <p className="text-slate-400 text-sm mt-2">
            {mode === 'signin'
              ? 'Sign in with your authorized administrator account.'
              : 'Create an account. Admin access is granted only to authorized roles.'}
          </p>
        </div>

        <form onSubmit={onSubmit} className="space-y-4">
          {mode === 'signup' && (
            <div>
              <label htmlFor="fullName" className="block text-xs font-semibold uppercase text-primaryGold mb-1">
                Full name
              </label>
              <input
                id="fullName"
                name="fullName"
                type="text"
                autoComplete="name"
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                className="w-full bg-cardNavy border border-cardNavy rounded-lg p-3 text-white text-sm focus:border-primaryGold focus:outline-none"
                placeholder="Your name"
              />
            </div>
          )}

          <div>
            <label htmlFor="email" className="block text-xs font-semibold uppercase text-primaryGold mb-1">
              Email
            </label>
            <input
              id="email"
              name="email"
              type="email"
              autoComplete="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              className="w-full bg-cardNavy border border-cardNavy rounded-lg p-3 text-white text-sm focus:border-primaryGold focus:outline-none"
              placeholder="you@example.com"
            />
          </div>

          <div>
            <label htmlFor="password" className="block text-xs font-semibold uppercase text-primaryGold mb-1">
              Password
            </label>
            <input
              id="password"
              name="password"
              type="password"
              autoComplete={mode === 'signin' ? 'current-password' : 'new-password'}
              required
              minLength={8}
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              className="w-full bg-cardNavy border border-cardNavy rounded-lg p-3 text-white text-sm focus:border-primaryGold focus:outline-none"
              placeholder="••••••••"
            />
          </div>

          {loopWarning && !configError && !error && (
            <div role="alert" className="bg-amber-500/10 border border-amber-500/40 rounded-lg p-3 text-amber-200 text-sm space-y-1">
              <p>{loopWarning}</p>
              {sessionInBrowser && (
                <p className="text-amber-200/80 text-xs">
                  A valid session is still stored in this browser, so signing in again will not help.
                </p>
              )}
            </div>
          )}

          {(configError || error) && (
            <div role="alert" className="bg-red-500/10 border border-red-500/40 rounded-lg p-3 text-red-300 text-sm">
              {configError || error}
            </div>
          )}

          {message && (
            <div className="bg-emerald-500/10 border border-emerald-500/40 rounded-lg p-3 text-emerald-300 text-sm">
              {message}
            </div>
          )}

          <button
            type="submit"
            disabled={loading}
            className="w-full bg-primaryGold text-darkNavy font-bold px-6 py-2.5 rounded-lg hover:bg-goldLight transition text-sm disabled:opacity-60"
          >
            {loading ? 'Please wait…' : mode === 'signin' ? 'Sign in' : 'Create account'}
          </button>
        </form>

        <div className="text-sm text-slate-400">
          {mode === 'signin' ? (
            <button
              type="button"
              className="text-primaryGold hover:underline"
              onClick={() => {
                setMode('signup')
                setError(null)
                setMessage(null)
              }}
            >
              Need an account? Create one
            </button>
          ) : (
            <button
              type="button"
              className="text-primaryGold hover:underline"
              onClick={() => {
                setMode('signin')
                setError(null)
                setMessage(null)
              }}
            >
              Already have an account? Sign in
            </button>
          )}
        </div>
      </div>
    </div>
  )
}

// The fallback is server-rendered (and is what crawlers / no-JS clients see),
// so it carries the real page heading and form affordance instead of a bare
// spinner. LoginForm replaces it as soon as hydration completes.
function LoginFallback() {
  return (
    <div className="min-h-screen bg-darkNavy flex items-center justify-center p-6">
      <div className="w-full max-w-md bg-surfaceNavy border border-cardNavy rounded-2xl p-8 space-y-4">
        <div>
          <p className="text-primaryGold text-xs font-semibold uppercase tracking-wider">Forex Academy</p>
          <h1 className="text-2xl font-bold text-white mt-2">Admin sign-in</h1>
          <p className="text-slate-400 text-sm mt-2">Loading the sign-in form…</p>
        </div>
        <noscript>
          <div className="bg-amber-500/10 border border-amber-500/40 rounded-lg p-3 text-amber-200 text-sm">
            JavaScript is required to sign in. Enable it and reload this page.
          </div>
        </noscript>
        <div className="space-y-3" aria-hidden="true">
          <div className="h-11 rounded-lg bg-cardNavy" />
          <div className="h-11 rounded-lg bg-cardNavy" />
          <div className="h-11 rounded-lg bg-primaryGold/40" />
        </div>
      </div>
    </div>
  )
}

export default function AdminLoginPage() {
  return (
    <Suspense fallback={<LoginFallback />}>
      <LoginForm />
    </Suspense>
  )
}
