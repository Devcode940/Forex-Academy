import { createClient } from '@/lib/supabase/server'
import { relativeRedirect } from '@/lib/redirect'

export const dynamic = 'force-dynamic'

async function signOutAndRedirect() {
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
  // Relative Location: the request origin is the internal bind address behind
  // a proxy (see lib/redirect.ts).
  return relativeRedirect('/login', 303)
}

// POST only. A GET sign-out endpoint would let any third-party page log the
// admin out by embedding an <img src="/auth/signout"> (logout CSRF). The CMS
// uses a real form submit, which works without JavaScript.
export async function POST() {
  return signOutAndRedirect()
}
