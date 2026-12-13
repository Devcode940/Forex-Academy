import { createClient } from '@/lib/supabase/server'
import { relativeRedirect } from '@/lib/redirect'

export const dynamic = 'force-dynamic'

export async function GET(request: Request) {
  const { searchParams } = new URL(request.url)
  const code = searchParams.get('code')
  const next = searchParams.get('next') ?? '/'
  const safeNext = next.startsWith('/') && !next.startsWith('//') ? next : '/'

  if (code) {
    const supabase = await createClient()
    const { error } = await supabase.auth.exchangeCodeForSession(code)
    if (!error) {
      // Relative Location so the browser stays on the public host it used,
      // not the internal bind address the handler sees behind a proxy.
      return relativeRedirect(safeNext, 303)
    }
  }

  return relativeRedirect('/login?error=auth_callback_failed', 303)
}
