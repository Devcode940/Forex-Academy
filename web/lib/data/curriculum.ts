import { createClient } from '@/lib/supabase/server'

export type CourseRow = {
  id: string
  title: string
  description: string
  level: string
  category: string
  durationHours: number
  isPublished: boolean
  createdAt: string | null
  moduleCount: number
  lessonCount: number
}

export type ModuleRow = {
  id: string
  courseId: string
  title: string
  orderIndex: number
  lessons: LessonRow[]
}

export type LessonRow = {
  id: string
  moduleId: string
  title: string
  durationMinutes: number
  orderIndex: number
  videoUrl: string | null
  hasContent: boolean
  quizCount: number
}

export type QuizRow = {
  id: string
  lessonId: string
  question: string
  options: string[]
  correctAnswerIndex: number
  explanation: string
}

export type CurriculumData = {
  courses: CourseRow[]
  error: string | null
}

function asStringArray(value: unknown): string[] {
  if (!Array.isArray(value)) return []
  return value.filter((item): item is string => typeof item === 'string')
}

export async function getCurriculum(): Promise<CurriculumData> {
  const supabase = await createClient()

  const { data: courseRows, error: courseError } = await supabase
    .from('courses')
    .select('id, title, description, level, category, duration_hours, is_published, created_at')
    .order('created_at', { ascending: true })
    .limit(200)

  if (courseError) {
    return { courses: [], error: courseError.message }
  }

  // Modules and lessons are fetched once and grouped in memory: two queries
  // instead of N+1, and the admin's RLS role can read unpublished rows.
  const [{ data: moduleRows, error: moduleError }, { data: lessonRows, error: lessonError }] =
    await Promise.all([
      supabase
        .from('modules')
        .select('id, course_id, title, order_index')
        .order('order_index', { ascending: true })
        .limit(1000),
      supabase
        .from('lessons')
        .select('id, module_id, title, duration_minutes, order_index, video_url, content_text')
        .order('order_index', { ascending: true })
        .limit(3000),
    ])

  if (moduleError || lessonError) {
    return {
      courses: [],
      error: moduleError?.message ?? lessonError?.message ?? 'Could not load curriculum.',
    }
  }

  const { data: quizRows } = await supabase
    .from('quizzes')
    .select('id, lesson_id')
    .limit(3000)

  const quizzesByLesson = new Map<string, number>()
  for (const row of quizRows ?? []) {
    const key = String((row as { lesson_id: string }).lesson_id)
    quizzesByLesson.set(key, (quizzesByLesson.get(key) ?? 0) + 1)
  }

  const lessonsByModule = new Map<string, LessonRow[]>()
  for (const row of lessonRows ?? []) {
    const lesson = row as {
      id: string
      module_id: string
      title: string
      duration_minutes: number
      order_index: number
      video_url: string | null
      content_text: string | null
    }
    const list = lessonsByModule.get(lesson.module_id) ?? []
    list.push({
      id: lesson.id,
      moduleId: lesson.module_id,
      title: lesson.title,
      durationMinutes: lesson.duration_minutes,
      orderIndex: lesson.order_index,
      videoUrl: lesson.video_url,
      hasContent: Boolean(lesson.content_text && lesson.content_text.trim().length > 0),
      quizCount: quizzesByLesson.get(lesson.id) ?? 0,
    })
    lessonsByModule.set(lesson.module_id, list)
  }

  const modulesByCourse = new Map<string, ModuleRow[]>()
  for (const row of moduleRows ?? []) {
    const mod = row as {
      id: string
      course_id: string
      title: string
      order_index: number
    }
    const list = modulesByCourse.get(mod.course_id) ?? []
    list.push({
      id: mod.id,
      courseId: mod.course_id,
      title: mod.title,
      orderIndex: mod.order_index,
      lessons: lessonsByModule.get(mod.id) ?? [],
    })
    modulesByCourse.set(mod.course_id, list)
  }

  const courses: CourseRow[] = (courseRows ?? []).map((row) => {
    const course = row as {
      id: string
      title: string
      description: string
      level: string
      category: string
      duration_hours: number
      is_published: boolean
      created_at: string | null
    }
    const mods = modulesByCourse.get(course.id) ?? []
    return {
      id: course.id,
      title: course.title,
      description: course.description,
      level: course.level,
      category: course.category,
      durationHours: course.duration_hours,
      isPublished: course.is_published,
      createdAt: course.created_at,
      moduleCount: mods.length,
      lessonCount: mods.reduce((sum, mod) => sum + mod.lessons.length, 0),
    }
  })

  return { courses, error: null }
}

export async function getCourseTree(courseId: string): Promise<ModuleRow[]> {
  const supabase = await createClient()

  const { data: moduleRows, error } = await supabase
    .from('modules')
    .select('id, course_id, title, order_index')
    .eq('course_id', courseId)
    .order('order_index', { ascending: true })

  if (error || !moduleRows?.length) return []

  const moduleIds = moduleRows.map((m) => (m as { id: string }).id)

  const { data: lessonRows } = await supabase
    .from('lessons')
    .select('id, module_id, title, duration_minutes, order_index, video_url, content_text')
    .in('module_id', moduleIds)
    .order('order_index', { ascending: true })

  const { data: quizRows } = await supabase
    .from('quizzes')
    .select('id, lesson_id')
    .in(
      'lesson_id',
      (lessonRows ?? []).map((l) => (l as { id: string }).id)
    )

  const quizCounts = new Map<string, number>()
  for (const row of quizRows ?? []) {
    const key = String((row as { lesson_id: string }).lesson_id)
    quizCounts.set(key, (quizCounts.get(key) ?? 0) + 1)
  }

  const lessons = (lessonRows ?? []).map((row) => {
    const lesson = row as {
      id: string
      module_id: string
      title: string
      duration_minutes: number
      order_index: number
      video_url: string | null
      content_text: string | null
    }
    return {
      id: lesson.id,
      moduleId: lesson.module_id,
      title: lesson.title,
      durationMinutes: lesson.duration_minutes,
      orderIndex: lesson.order_index,
      videoUrl: lesson.video_url,
      hasContent: Boolean(lesson.content_text && lesson.content_text.trim()),
      quizCount: quizCounts.get(lesson.id) ?? 0,
    }
  })

  return moduleRows.map((row) => {
    const mod = row as { id: string; course_id: string; title: string; order_index: number }
    return {
      id: mod.id,
      courseId: mod.course_id,
      title: mod.title,
      orderIndex: mod.order_index,
      lessons: lessons.filter((lesson) => lesson.moduleId === mod.id),
    }
  })
}

export async function getLessonQuiz(lessonId: string): Promise<QuizRow[]> {
  const supabase = await createClient()
  const { data } = await supabase
    .from('quizzes')
    .select('id, lesson_id, question, options, correct_answer_index, explanation')
    .eq('lesson_id', lessonId)
    .order('id', { ascending: true })

  return (data ?? []).map((row) => {
    const quiz = row as {
      id: string
      lesson_id: string
      question: string
      options: unknown
      correct_answer_index: number
      explanation: string
    }
    return {
      id: quiz.id,
      lessonId: quiz.lesson_id,
      question: quiz.question,
      options: asStringArray(quiz.options),
      correctAnswerIndex: quiz.correct_answer_index,
      explanation: quiz.explanation,
    }
  })
}
