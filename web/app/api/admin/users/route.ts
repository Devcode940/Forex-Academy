import { NextResponse } from 'next/server'
import { requireAdminApi } from '@/lib/api-auth'
import { createClient } from '@/lib/supabase/server'
import { createAdminClient } from '@/lib/supabase/admin'

export const runtime = 'nodejs'

const UUID_RE = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i
const ROLES = ['student', 'admin', 'super_admin'] as const
type Role = (typeof ROLES)[number]

function isRole(value: unknown): value is Role {
  return typeof value === 'string' && (ROLES as readonly string[]).includes(value)
}

/**
 * GET /api/admin/users
 * Lists learner/admin accounts. Auth emails come from auth.users via the
 * service-role client only when it is configured; otherwise the profiles table
 * (which stores email) is used, so the page still works with the anon key.
 */
export async function GET() {
  const guard = await requireAdminApi()
  if (!guard.ok) return guard.response

  const supabase = await createClient()
  const { data, error } = await supabase
    .from('profiles')
    .select('id, email, full_name, role, created_at')
    .order('created_at', { ascending: false })
    .limit(500)

  if (error) return NextResponse.json({ error: error.message }, { status: 400 })

  const users = (data ?? []).map((row) => {
    const profile = row as {
      id: string
      email: string | null
      full_name: string | null
      role: string
      created_at: string | null
    }
    return {
      id: profile.id,
      email: profile.email,
      fullName: profile.full_name,
      role: profile.role,
      createdAt: profile.created_at,
    }
  })

  return NextResponse.json({
    users,
    // The audit trail is admin-readable through RLS.
    canManage: guard.user.role === 'super_admin',
    currentUserId: guard.user.id,
  })
}

/**
 * POST /api/admin/users
 * Invites a new user by email. Requires the service-role key because creating
 * an auth user is a privileged operation; without it the endpoint says so
 * rather than pretending to have invited anyone.
 */
export async function POST(request: Request) {
  const guard = await requireAdminApi()
  if (!guard.ok) return guard.response

  if (guard.user.role !== 'super_admin') {
    return NextResponse.json(
      { error: 'Only a super_admin may invite users.' },
      { status: 403 }
    )
  }

  let admin
  try {
    admin = createAdminClient()
  } catch {
    return NextResponse.json(
      {
        error:
          'SUPABASE_SERVICE_ROLE_KEY is not configured, so users cannot be invited from the dashboard. Add it to the deployment environment.',
      },
      { status: 503 }
    )
  }

  const body = (await request.json().catch(() => null)) as Record<string, unknown> | null
  if (!body) return NextResponse.json({ error: 'Invalid JSON body.' }, { status: 400 })

  const email = String(body.email ?? '').trim().toLowerCase()
  const fullName = String(body.fullName ?? '').trim()
  const role = body.role ?? 'student'

  if (!/^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/.test(email) || email.length > 254) {
    return NextResponse.json({ error: 'A valid email address is required.' }, { status: 400 })
  }
  if (fullName.length > 160) {
    return NextResponse.json({ error: 'Name must be at most 160 characters.' }, { status: 400 })
  }
  if (!isRole(role)) {
    return NextResponse.json({ error: 'Role must be student, admin, or super_admin.' }, { status: 400 })
  }

  const { data: invited, error: inviteError } = await admin.auth.admin.inviteUserByEmail(email, {
    data: { full_name: fullName },
  })

  if (inviteError) {
    const message = /already/i.test(inviteError.message)
      ? 'That email is already registered.'
      : inviteError.message
    return NextResponse.json({ error: message }, { status: 400 })
  }

  const invitedId = invited?.user?.id
  if (!invitedId) {
    return NextResponse.json({ error: 'Invite was created without a user id.' }, { status: 500 })
  }

  // The bootstrap trigger creates the profile as student/super_admin; apply the
  // requested role explicitly when it differs.
  if (role !== 'student') {
    const { error: roleError } = await admin
      .from('profiles')
      .update({ role })
      .eq('id', invitedId)
    if (roleError) {
      return NextResponse.json(
        { error: `User invited, but the role could not be set: ${roleError.message}` },
        { status: 500 }
      )
    }
  }

  return NextResponse.json({ invited: true, userId: invitedId, email }, { status: 201 })
}

/**
 * PATCH /api/admin/users
 * Changes another user's role. The database trigger still enforces
 * super_admin authorisation and writes the audit row; this handler only
 * forwards the intent.
 */
export async function PATCH(request: Request) {
  const guard = await requireAdminApi()
  if (!guard.ok) return guard.response

  const body = (await request.json().catch(() => null)) as Record<string, unknown> | null
  if (!body) return NextResponse.json({ error: 'Invalid JSON body.' }, { status: 400 })

  const userId = String(body.userId ?? '')
  const role = body.role

  if (!UUID_RE.test(userId)) {
    return NextResponse.json({ error: 'userId must be a valid UUID.' }, { status: 400 })
  }
  if (!isRole(role)) {
    return NextResponse.json({ error: 'Role must be student, admin, or super_admin.' }, { status: 400 })
  }
  if (userId === guard.user.id) {
    return NextResponse.json(
      { error: 'You cannot change your own role. Ask another super_admin to do it.' },
      { status: 409 }
    )
  }
  if (guard.user.role !== 'super_admin') {
    return NextResponse.json({ error: 'Only a super_admin may change roles.' }, { status: 403 })
  }

  const supabase = await createClient()
  const { data, error } = await supabase
    .from('profiles')
    .update({ role })
    .eq('id', userId)
    .select('id, email, role')
    .maybeSingle()

  if (error) {
    // The trigger raises 42501 for unauthorised role changes.
    const status = error.code === '42501' ? 403 : 400
    return NextResponse.json({ error: error.message }, { status })
  }
  if (!data) return NextResponse.json({ error: 'User not found.' }, { status: 404 })

  return NextResponse.json({ user: data })
}
