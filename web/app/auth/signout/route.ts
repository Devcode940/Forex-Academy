import { NextResponse } from 'next/server'
import { createClient } from '@/lib/supabase/server'

export const dynamic = 'force-dynamic'

async function signOutAndRedirect(request: Request) {
  const { origin } = new URL(request.url)
  const url = new URL('/login', origin)

  try {
    const supabase = await createClient()
    // Clears the auth cookies via the server client's cookie adapter.
    await supabase.auth.signOut()
  } catch {
    // If the session was already invalid or Supabase is unreachable there is
    // nothing left to revoke server-side; middleware will still refuse access
    // once the browser drops the cookies below.
  }

  // 303 (not 307): the browser must follow up with GET /login, not re-POST to it.
  const response = NextResponse.redirect(url, 303)
  response.headers.set('Cache-Control', 'no-store')
  return response
}

// POST only. A GET sign-out endpoint would let any third-party page log the
// admin out by embedding an <img src="/auth/signout"> (logout CSRF). The CMS
// uses a real form submit, which works without JavaScript.
export async function POST(request: Request) {
  return signOutAndRedirect(request)
}
