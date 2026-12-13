import { NextResponse } from 'next/server'
import { requireAdminApi } from '@/lib/api-auth'
import { createClient } from '@/lib/supabase/server'

export const runtime = 'nodejs'

type Params = { params: Promise<{ id: string }> }

const UUID_RE = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i

export async function GET(_request: Request, { params }: Params) {
  const guard = await requireAdminApi()
  if (!guard.ok) return guard.response

  const { id } = await params
  if (!UUID_RE.test(id)) {
    return NextResponse.json({ error: 'Invalid course id.' }, { status: 400 })
  }

  const supabase = await createClient()
  const { data, error } = await supabase
    .from('courses')
    .select('id, title, description, level, category, duration_hours, is_published, created_at')
    .eq('id', id)
    .maybeSingle()

  if (error) return NextResponse.json({ error: error.message }, { status: 400 })
  if (!data) return NextResponse.json({ error: 'Course not found.' }, { status: 404 })
  return NextResponse.json({ course: data })
}

export async function PATCH(request: Request, { params }: Params) {
  const guard = await requireAdminApi()
  if (!guard.ok) return guard.response

  const { id } = await params
  if (!UUID_RE.test(id)) {
    return NextResponse.json({ error: 'Invalid course id.' }, { status: 400 })
  }

  const body = (await request.json().catch(() => null)) as Record<string, unknown> | null
  if (!body) return NextResponse.json({ error: 'Invalid JSON body.' }, { status: 400 })

  // Only whitelisted columns may be written; unknown keys are rejected so a
  // crafted payload cannot touch created_at or any future column.
  const allowed = new Set(['title', 'description', 'level', 'category', 'durationHours', 'isPublished'])
  const unknown = Object.keys(body).filter((key) => !allowed.has(key))
  if (unknown.length > 0) {
    return NextResponse.json({ error: `Unsupported fields: ${unknown.join(', ')}` }, { status: 400 })
  }

  const update: Record<string, unknown> = {}

  if (body.title !== undefined) {
    const title = String(body.title).trim()
    if (!title || title.length > 160) {
      return NextResponse.json({ error: 'Title must be 1-160 characters.' }, { status: 400 })
    }
    update.title = title
  }
  if (body.description !== undefined) {
    const description = String(body.description).trim()
    if (!description || description.length > 2000) {
      return NextResponse.json({ error: 'Description must be 1-2000 characters.' }, { status: 400 })
    }
    update.description = description
  }
  if (body.level !== undefined) {
    const level = String(body.level).trim()
    if (!['Beginner', 'Intermediate', 'Advanced'].includes(level)) {
      return NextResponse.json(
        { error: 'Level must be Beginner, Intermediate, or Advanced.' },
        { status: 400 }
      )
    }
    update.level = level
  }
  if (body.category !== undefined) {
    const category = String(body.category).trim()
    if (!category || category.length > 80) {
      return NextResponse.json({ error: 'Category must be 1-80 characters.' }, { status: 400 })
    }
    update.category = category
  }
  if (body.durationHours !== undefined) {
    const hours = Number(body.durationHours)
    if (!Number.isFinite(hours) || hours < 0 || hours > 10000) {
      return NextResponse.json({ error: 'Duration hours must be between 0 and 10000.' }, { status: 400 })
    }
    update.duration_hours = Math.round(hours)
  }
  if (body.isPublished !== undefined) {
    if (typeof body.isPublished !== 'boolean') {
      return NextResponse.json({ error: 'isPublished must be a boolean.' }, { status: 400 })
    }
    update.is_published = body.isPublished
  }

  if (Object.keys(update).length === 0) {
    return NextResponse.json({ error: 'No updatable fields supplied.' }, { status: 400 })
  }

  const supabase = await createClient()
  const { data, error } = await supabase
    .from('courses')
    .update(update)
    .eq('id', id)
    .select('id, title, description, level, category, duration_hours, is_published, created_at')
    .maybeSingle()

  if (error) return NextResponse.json({ error: error.message }, { status: 400 })
  if (!data) return NextResponse.json({ error: 'Course not found.' }, { status: 404 })
  return NextResponse.json({ course: data })
}

export async function DELETE(_request: Request, { params }: Params) {
  const guard = await requireAdminApi()
  if (!guard.ok) return guard.response

  const { id } = await params
  if (!UUID_RE.test(id)) {
    return NextResponse.json({ error: 'Invalid course id.' }, { status: 400 })
  }

  const supabase = await createClient()

  // Deleting a course cascades to modules -> lessons -> quizzes (FK ON DELETE
  // CASCADE), but lesson_progress would be orphaned, so refuse to delete a
  // course that learners have already started. Archive instead.
  const { data: progress, error: progressError } = await supabase
    .from('lesson_progress')
    .select('id, lessons!inner(modules!inner(course_id))')
    .eq('lessons.modules.course_id', id)
    .limit(1)

  if (progressError) {
    return NextResponse.json(
      { error: `Could not verify learner progress: ${progressError.message}` },
      { status: 400 }
    )
  }
  if (progress && progress.length > 0) {
    return NextResponse.json(
      {
        error:
          'This course has learner progress and cannot be deleted. Unpublish it instead to keep learner history intact.',
      },
      { status: 409 }
    )
  }

  const { error } = await supabase.from('courses').delete().eq('id', id)
  if (error) return NextResponse.json({ error: error.message }, { status: 400 })
  return NextResponse.json({ deleted: true })
}
