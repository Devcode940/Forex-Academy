import { NextResponse } from 'next/server'
import { requireAdminApi } from '@/lib/api-auth'
import { createClient } from '@/lib/supabase/server'

export const runtime = 'nodejs'

const UUID_RE = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i

type Table = 'modules' | 'lessons' | 'quizzes'

const TABLES: Record<string, Table> = {
  modules: 'modules',
  lessons: 'lessons',
  quizzes: 'quizzes',
}

type Params = { params: Promise<{ table: string }> }

function badRequest(message: string) {
  return NextResponse.json({ error: message }, { status: 400 })
}

/** Validate and normalise a payload for the given table. */
function buildRow(
  table: Table,
  body: Record<string, unknown>,
  mode: 'create' | 'update'
): { row?: Record<string, unknown>; error?: string } {
  const row: Record<string, unknown> = {}

  if (table === 'modules') {
    if (mode === 'create' || body.courseId !== undefined) {
      const courseId = String(body.courseId ?? '')
      if (!UUID_RE.test(courseId)) return { error: 'courseId must be a valid UUID.' }
      row.course_id = courseId
    }
    if (mode === 'create' || body.title !== undefined) {
      const title = String(body.title ?? '').trim()
      if (!title || title.length > 200) return { error: 'Module title must be 1-200 characters.' }
      row.title = title
    }
    if (mode === 'create' || body.orderIndex !== undefined) {
      const order = Number(body.orderIndex)
      if (!Number.isInteger(order) || order < 1 || order > 1000) {
        return { error: 'orderIndex must be an integer between 1 and 1000.' }
      }
      row.order_index = order
    }
    return { row }
  }

  if (table === 'lessons') {
    if (mode === 'create' || body.moduleId !== undefined) {
      const moduleId = String(body.moduleId ?? '')
      if (!UUID_RE.test(moduleId)) return { error: 'moduleId must be a valid UUID.' }
      row.module_id = moduleId
    }
    if (mode === 'create' || body.title !== undefined) {
      const title = String(body.title ?? '').trim()
      if (!title || title.length > 200) return { error: 'Lesson title must be 1-200 characters.' }
      row.title = title
    }
    if (mode === 'create' || body.durationMinutes !== undefined) {
      const minutes = Number(body.durationMinutes)
      if (!Number.isFinite(minutes) || minutes < 1 || minutes > 600) {
        return { error: 'durationMinutes must be between 1 and 600.' }
      }
      row.duration_minutes = Math.round(minutes)
    }
    if (mode === 'create' || body.orderIndex !== undefined) {
      const order = Number(body.orderIndex)
      if (!Number.isInteger(order) || order < 1 || order > 1000) {
        return { error: 'orderIndex must be an integer between 1 and 1000.' }
      }
      row.order_index = order
    }
    if (mode === 'create' || body.contentText !== undefined) {
      const content = String(body.contentText ?? '').trim()
      if (content.length > 20000) return { error: 'Lesson content must be at most 20,000 characters.' }
      row.content_text = content || null
    }
    if (mode === 'create' || body.videoUrl !== undefined) {
      const videoUrl = String(body.videoUrl ?? '').trim()
      if (videoUrl && !/^https:\/\//i.test(videoUrl)) {
        return { error: 'videoUrl must be an https URL.' }
      }
      row.video_url = videoUrl || null
    }
    if (body.learningObjectives !== undefined) {
      const objectives = Array.isArray(body.learningObjectives)
        ? body.learningObjectives
            .map((item) => String(item).trim())
            .filter((item) => item.length > 0 && item.length <= 300)
        : []
      row.learning_objectives = objectives
    }
    return { row }
  }

  // quizzes
  if (mode === 'create' || body.lessonId !== undefined) {
    const lessonId = String(body.lessonId ?? '')
    if (!UUID_RE.test(lessonId)) return { error: 'lessonId must be a valid UUID.' }
    row.lesson_id = lessonId
  }
  if (mode === 'create' || body.question !== undefined) {
    const question = String(body.question ?? '').trim()
    if (!question || question.length > 500) return { error: 'Question must be 1-500 characters.' }
    row.question = question
  }
  if (mode === 'create' || body.options !== undefined) {
    const options = Array.isArray(body.options)
      ? body.options.map((item) => String(item).trim()).filter((item) => item.length > 0)
      : []
    if (options.length < 2 || options.length > 8) {
      return { error: 'A quiz needs between 2 and 8 options.' }
    }
    if (options.some((option) => option.length > 300)) {
      return { error: 'Each option must be at most 300 characters.' }
    }
    row.options = options
  }
  if (mode === 'create' || body.correctAnswerIndex !== undefined) {
    const index = Number(body.correctAnswerIndex)
    if (!Number.isInteger(index) || index < 0) {
      return { error: 'correctAnswerIndex must be a non-negative integer.' }
    }
    row.correct_answer_index = index
  }
  if (mode === 'create' || body.explanation !== undefined) {
    const explanation = String(body.explanation ?? '').trim()
    if (!explanation || explanation.length > 2000) {
      return { error: 'Explanation must be 1-2000 characters.' }
    }
    row.explanation = explanation
  }
  return { row }
}

export async function POST(request: Request, { params }: Params) {
  const guard = await requireAdminApi()
  if (!guard.ok) return guard.response

  const { table: rawTable } = await params
  const table = TABLES[rawTable]
  if (!table) return badRequest('Unknown resource.')

  const body = (await request.json().catch(() => null)) as Record<string, unknown> | null
  if (!body) return badRequest('Invalid JSON body.')

  const { row, error } = buildRow(table, body, 'create')
  if (error || !row) return badRequest(error ?? 'Invalid payload.')

  if (table === 'quizzes') {
    const options = row.options as string[]
    if ((row.correct_answer_index as number) >= options.length) {
      return badRequest('correctAnswerIndex is outside the options array.')
    }
  }

  const select =
    table === 'modules'
      ? 'id, course_id, title, order_index'
      : table === 'lessons'
        ? 'id, module_id, title, duration_minutes, order_index, video_url, content_text'
        : 'id, lesson_id, question, options, correct_answer_index, explanation'

  const supabase = await createClient()
  const { data, error: insertError } = await supabase.from(table).insert(row).select(select).single()

  if (insertError) {
    // Unique (course_id, order_index) / (module_id, order_index) collisions
    // surface as 23505; report them as a conflict rather than a generic error.
    if (insertError.code === '23505') {
      return NextResponse.json(
        { error: 'That order position is already used. Choose a different order index.' },
        { status: 409 }
      )
    }
    return badRequest(insertError.message)
  }

  return NextResponse.json({ item: data }, { status: 201 })
}

export async function PATCH(request: Request, { params }: Params) {
  const guard = await requireAdminApi()
  if (!guard.ok) return guard.response

  const { table: rawTable } = await params
  const table = TABLES[rawTable]
  if (!table) return badRequest('Unknown resource.')

  const body = (await request.json().catch(() => null)) as Record<string, unknown> | null
  if (!body) return badRequest('Invalid JSON body.')

  const id = String(body.id ?? '')
  if (!UUID_RE.test(id)) return badRequest('id must be a valid UUID.')

  const { row, error } = buildRow(table, body, 'update')
  if (error || !row) return badRequest(error ?? 'Invalid payload.')
  if (Object.keys(row).length === 0) return badRequest('No updatable fields supplied.')

  const supabase = await createClient()
  const { data, error: updateError } = await supabase
    .from(table)
    .update(row)
    .eq('id', id)
    .select('id')
    .maybeSingle()

  if (updateError) {
    if (updateError.code === '23505') {
      return NextResponse.json(
        { error: 'That order position is already used. Choose a different order index.' },
        { status: 409 }
      )
    }
    return badRequest(updateError.message)
  }
  if (!data) return NextResponse.json({ error: 'Not found.' }, { status: 404 })

  return NextResponse.json({ updated: true })
}

export async function DELETE(request: Request, { params }: Params) {
  const guard = await requireAdminApi()
  if (!guard.ok) return guard.response

  const { table: rawTable } = await params
  const table = TABLES[rawTable]
  if (!table) return badRequest('Unknown resource.')

  const id = new URL(request.url).searchParams.get('id') ?? ''
  if (!UUID_RE.test(id)) return badRequest('id must be a valid UUID.')

  const supabase = await createClient()

  // Refuse to delete content that learners have already completed so their
  // progress history is never silently destroyed.
  if (table === 'lessons') {
    const { data: progress, error: progressError } = await supabase
      .from('lesson_progress')
      .select('id')
      .eq('lesson_id', id)
      .limit(1)
    if (progressError) return badRequest(progressError.message)
    if (progress && progress.length > 0) {
      return NextResponse.json(
        { error: 'This lesson has learner progress and cannot be deleted.' },
        { status: 409 }
      )
    }
  }

  const { error } = await supabase.from(table).delete().eq('id', id)
  if (error) return badRequest(error.message)
  return NextResponse.json({ deleted: true })
}
