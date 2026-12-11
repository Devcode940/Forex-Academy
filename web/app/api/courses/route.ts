import { NextResponse } from 'next/server'
import { requireAdminApi } from '@/lib/api-auth'
import { createClient } from '@/lib/supabase/server'
import { normalizeText } from '@/lib/validation'

export const runtime = 'nodejs'

export async function GET() {
  const guard = await requireAdminApi()
  if (!guard.ok) return guard.response

  const supabase = await createClient()
  const res = await supabase
    .from('courses')
    .select('id, title, description, level, category, duration_hours, is_published, created_at')
    .order('created_at', { ascending: false })
    .limit(200)

  if (res.error) return NextResponse.json({ error: res.error.message }, { status: 400 })
  return NextResponse.json({ courses: res.data ?? [] })
}

export async function POST(request: Request) {
  const guard = await requireAdminApi()
  if (!guard.ok) return guard.response

  const body = (await request.json().catch(() => null)) as Record<string, unknown> | null
  if (!body) return NextResponse.json({ error: 'Invalid JSON body.' }, { status: 400 })

  const title = normalizeText(String(body.title ?? ''), 160)
  const description = normalizeText(String(body.description ?? ''), 2000)
  const level = normalizeText(String(body.level ?? ''), 40)
  const category = normalizeText(String(body.category ?? ''), 80)
  const durationHours = Number(body.durationHours ?? 0)
  const isPublished = Boolean(body.isPublished)

  const errors: string[] = []
  if (!title) errors.push('Title is required.')
  if (!description) errors.push('Description is required.')
  if (!['Beginner', 'Intermediate', 'Advanced'].includes(level)) errors.push('Level must be Beginner, Intermediate, or Advanced.')
  if (!category) errors.push('Category is required.')
  if (!Number.isFinite(durationHours) || durationHours < 0 || durationHours > 10000) errors.push('Duration hours must be between 0 and 10000.')
  if (errors.length > 0) return NextResponse.json({ error: errors.join(' ') }, { status: 400 })

  const supabase = await createClient()
  const res = await supabase
    .from('courses')
    .insert({
      title,
      description,
      level,
      category,
      duration_hours: Math.round(durationHours),
      is_published: isPublished,
    })
    .select('id, title, description, level, category, duration_hours, is_published, created_at')
    .single()

  if (res.error) return NextResponse.json({ error: res.error.message }, { status: 400 })
  return NextResponse.json({ course: res.data }, { status: 201 })
}
