import { NextResponse } from 'next/server'

/**
 * Redirect to a same-origin path using a *relative* Location header.
 *
 * `NextResponse.redirect()` demands an absolute URL, and the only origin a
 * Route Handler can see is `request.url` — which behind a reverse proxy is the
 * internal bind address (`http://0.0.0.0:3000`) rather than the public host the
 * browser used. Redirecting there strands the user on an unreachable host.
 *
 * Emitting a relative Location lets the browser resolve it against the origin
 * it actually requested, so this works on localhost, a Vercel alias, and a
 * preview proxy without any trusted-header guessing.
 */
export function relativeRedirect(path: string, status = 307): NextResponse {
  // A leading "//" would be parsed as a protocol-relative absolute URL.
  const safePath = path.startsWith('/') && !path.startsWith('//') ? path : '/'

  const response = new NextResponse(null, { status })
  response.headers.set('location', safePath)
  response.headers.set('Cache-Control', 'no-store')
  return response
}
