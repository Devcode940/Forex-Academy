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
