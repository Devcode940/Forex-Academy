import { createServerClient } from '@supabase/ssr'
import { NextResponse, type NextRequest } from 'next/server'
import { getSupabaseEnv } from './env'

const PUBLIC_PATHS = ['/login', '/auth/callback', '/auth/auth-code-error', '/auth/signout', '/auth/unreachable']

/**
 * The page rendered when the app has a session cookie but cannot verify it
 * because Supabase Auth is unreachable (network egress blocked, DNS failure,
 * outage). Rendering this instead of redirecting to /login is what stops the
 * "sign in, get bounced back to sign in" loop: a redirect would discard the
 * session cookie and silently look like a wrong password.
 */
const UNREACHABLE_PATH = '/auth/unreachable'

/**
 * Optional access gate for the sign-in page.
 *
 * When CMS_LOGIN_KEY is set, /login answers 404 unless the request carries
 * `?key=<CMS_LOGIN_KEY>`. Visitors therefore see nothing at all rather than a
 * sign-in form, while the owner keeps a fully working CMS.
 *
 * Fail-safe by design: if the variable is missing the gate is OFF and the CMS
 * behaves exactly as before. A gate that locked everyone out on a
 * misconfiguration would be worse than the thing it protects.
 */
const LOGIN_GATE_KEY = process.env.CMS_LOGIN_KEY?.trim() ?? ''

/** Remembers that this browser already presented the key, so the form renders. */
const GATE_COOKIE = 'fa_login_gate'
const GATE_TTL_SECONDS = 60 * 60 * 12

function loginGateEnabled() {
  return LOGIN_GATE_KEY.length > 0
}

/** Constant-time-ish comparison so the key is not guessable by timing. */
function keyMatches(candidate: string | null) {
  if (!candidate) return false
  if (candidate.length !== LOGIN_GATE_KEY.length) return false
  let diff = 0
  for (let i = 0; i < LOGIN_GATE_KEY.length; i++) {
    diff |= candidate.charCodeAt(i) ^ LOGIN_GATE_KEY.charCodeAt(i)
  }
  return diff === 0
}

function notFoundResponse() {
  // A deliberately dull 404: no hint that a login page exists here.
  return new NextResponse('Not Found', {
    status: 404,
    headers: { 'content-type': 'text/plain; charset=utf-8' },
  })
}

function isGateExempt(pathname: string) {
  // Auth plumbing must keep working once someone is inside: the callback
  // verifies links, signout clears the session, and the unreachable page
  // explains a network failure. None of them reveal a sign-in form.
  return (
    pathname === '/auth/callback' ||
    pathname.startsWith('/auth/callback/') ||
    pathname === '/auth/signout' ||
    pathname === '/auth/auth-code-error' ||
    pathname === UNREACHABLE_PATH
  )
}

function isPublicPath(pathname: string) {
  return PUBLIC_PATHS.some((p) => pathname === p || pathname.startsWith(`${p}/`))
}

function looksLikeNetworkFailure(error: unknown): boolean {
  if (!error) return false
  const message = String(
    (error as { message?: string }).message ?? error
  ).toLowerCase()

  // supabase-js surfaces fetch failures in a few shapes depending on runtime:
  //   "TypeError: fetch failed", "fetch failed", "NetworkError when attempting
  //   to fetch resource.", "connect ECONNREFUSED", ETIMEDOUT, socket hang up,
  //   ENOTFOUND / EAI_AGAIN from DNS.
  return (
    message.includes('fetch failed') ||
    message.includes('networkerror') ||
    message.includes('network error') ||
    message.includes('failed to fetch') ||
    message.includes('econnrefused') ||
    message.includes('econnreset') ||
    message.includes('etimedout') ||
    message.includes('enotfound') ||
    message.includes('eai_again') ||
    message.includes('socket hang up') ||
    message.includes('und_err') ||
    message.includes('timeout')
  )
}

/** True when request carries a Supabase auth cookie at all. */
function hasAuthCookie(request: NextRequest) {
  return request.cookies.getAll().some((c) => c.name.startsWith('sb-') && c.name.includes('auth-token'))
}

export async function updateSession(request: NextRequest) {
  let response = NextResponse.next({ request })

  const env = getSupabaseEnv()
  if (!env) {
    // Default-deny when not configured. Allow login page so it can show a
    // clear configuration error instead of a broken redirect loop.
    if (isPublicPath(request.nextUrl.pathname) || request.nextUrl.pathname.startsWith('/_next')) {
      return response
    }
    if (request.nextUrl.pathname.startsWith('/api/')) {
      return NextResponse.json(
        { error: 'Supabase is not configured. Set NEXT_PUBLIC_SUPABASE_URL and NEXT_PUBLIC_SUPABASE_ANON_KEY.' },
        { status: 503 }
      )
    }
    const url = request.nextUrl.clone()
    url.pathname = '/login'
    url.searchParams.set('error', 'supabase_not_configured')
    url.searchParams.set('next', request.nextUrl.pathname)
    return NextResponse.redirect(url)
  }

  const supabase = createServerClient(env.url, env.anonKey, {
    cookies: {
      getAll() {
        return request.cookies.getAll()
      },
      setAll(cookiesToSet) {
        cookiesToSet.forEach(({ name, value }) => request.cookies.set(name, value))
        response = NextResponse.next({ request })
        cookiesToSet.forEach(({ name, value, options }) => {
          response.cookies.set(name, value, options)
        })
      },
    },
  })

  // Refresh session (important for Server Components). Do not use getSession()
  // for authorization decisions; getUser() validates with Supabase Auth.
  const { data, error } = await supabase.auth.getUser()
  const user = data?.user ?? null
  const authUnreachable = !user && looksLikeNetworkFailure(error)

  const pathname = request.nextUrl.pathname
  const isPublic = isPublicPath(pathname) || pathname.startsWith('/_next') || pathname === '/favicon.ico'
  const isApiRoute = pathname.startsWith('/api/')

  // Sign-in gate. Enforced before any auth lookup so a stranger never reaches
  // the form, and so probing it does not depend on Supabase.
  if (loginGateEnabled() && !isGateExempt(pathname)) {
    const presented = request.nextUrl.searchParams.get('key')

    if (pathname === '/login') {
      const alreadyUnlocked = request.cookies.get(GATE_COOKIE)?.value === '1'
      if (!keyMatches(presented) && !alreadyUnlocked) return notFoundResponse()

      // The key unlocks the form; it is not a session. Strip it from the
      // address bar so it does not linger in history or get pasted around, and
      // remember the unlock in a short-lived cookie so the very next request
      // (without the key) still renders the form.
      if (presented !== null) {
        const clean = request.nextUrl.clone()
        clean.searchParams.delete('key')
        const redirected = NextResponse.redirect(clean)
        redirected.cookies.set(GATE_COOKIE, '1', {
          httpOnly: true,
          sameSite: 'lax',
          secure: request.nextUrl.protocol === 'https:',
          path: '/',
          maxAge: GATE_TTL_SECONDS,
        })
        return redirected
      }
    }
  }

  // Auth server could not be reached. This is an infrastructure failure, not a
  // sign-out: keep the session cookie and say so plainly instead of redirecting
  // to /login (which would present as an endless sign-in loop).
  if (authUnreachable) {
    if (isApiRoute) {
      return NextResponse.json(
        {
          error:
            'Authentication service is unreachable from the server. The session was kept; retry once connectivity is restored.',
          code: 'auth_unreachable',
        },
        { status: 503 }
      )
    }
    if (pathname !== UNREACHABLE_PATH && !isPublicPath(pathname)) {
      const url = request.nextUrl.clone()
      url.pathname = UNREACHABLE_PATH
      url.search = ''
      url.searchParams.set('next', pathname)
      if (hasAuthCookie(request)) url.searchParams.set('stale', '1')
      return NextResponse.redirect(url)
    }
    return response
  }

  if (!user && !isPublic && !isApiRoute) {
    const url = request.nextUrl.clone()
    url.pathname = '/login'
    url.searchParams.set('next', pathname)
    // The browser holds a session but verification failed for a reason that is
    // not a network error we recognised. Flag it so /login explains the loop
    // instead of silently re-prompting, which reads as a wrong password.
    if (hasAuthCookie(request)) {
      url.searchParams.set('error', 'session_unverified')
    }
    return NextResponse.redirect(url)
  }

  if (!user && isApiRoute) {
    // Let the route handler return a JSON 401/403; still return response so refreshed cookies are preserved.
    return response
  }

  if (user && pathname === '/login') {
    const url = request.nextUrl.clone()
    const next = request.nextUrl.searchParams.get('next')
    url.pathname = next && next.startsWith('/') && !next.startsWith('//') ? next : '/'
    url.search = ''
    return NextResponse.redirect(url)
  }

  return response
}

export { UNREACHABLE_PATH }
