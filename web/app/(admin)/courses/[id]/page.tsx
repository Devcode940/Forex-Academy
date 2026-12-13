import Link from 'next/link'
import { notFound } from 'next/navigation'
import { createClient } from '@/lib/supabase/server'
import { getCourseTree } from '@/lib/data/curriculum'
import CourseForm from '../course-form'
import CurriculumEditor from './curriculum-editor'
import DeleteCourseButton from './delete-course-button'

export const dynamic = 'force-dynamic'

const UUID_RE = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i

type Params = { params: Promise<{ id: string }> }

export default async function CourseDetailPage({ params }: Params) {
  const { id } = await params
  if (!UUID_RE.test(id)) notFound()

  const supabase = await createClient()
  const { data, error } = await supabase
    .from('courses')
    .select('id, title, description, level, category, duration_hours, is_published')
    .eq('id', id)
    .maybeSingle()

  if (error) {
    return (
      <div className="space-y-4">
        <Link href="/courses" className="text-sm text-primaryGold hover:underline">
          ← Back to courses
        </Link>
        <div role="alert" className="rounded-lg border border-red-500/30 bg-red-500/10 p-4 text-sm text-red-200">
          <p className="font-semibold">Could not load this course</p>
          <p>{error.message}</p>
        </div>
      </div>
    )
  }

  if (!data) notFound()

  const course = data as {
    id: string
    title: string
    description: string
    level: string
    category: string
    duration_hours: number
    is_published: boolean
  }

  const modules = await getCourseTree(course.id)

  return (
    <div className="space-y-8">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <Link href="/courses" className="text-sm text-primaryGold hover:underline">
            ← Back to courses
          </Link>
          <h2 className="mt-2 text-2xl font-bold text-primaryGold">{course.title}</h2>
          <p className="mt-1 text-sm text-slate-400">
            {course.level} · {course.category} · {course.duration_hours} hours ·{' '}
            {course.is_published ? 'Published' : 'Draft'}
          </p>
        </div>
        <DeleteCourseButton courseId={course.id} title={course.title} />
      </div>

      <section aria-labelledby="course-details-heading" className="space-y-3">
        <h3 id="course-details-heading" className="text-lg font-semibold text-white">
          Course details
        </h3>
        <CourseForm
          initial={{
            id: course.id,
            title: course.title,
            description: course.description,
            level: course.level,
            category: course.category,
            durationHours: course.duration_hours,
            isPublished: course.is_published,
          }}
        />
      </section>

      <section aria-labelledby="curriculum-heading" className="space-y-3">
        <h3 id="curriculum-heading" className="text-lg font-semibold text-white">
          Modules &amp; lessons
        </h3>
        <CurriculumEditor courseId={course.id} modules={modules} />
      </section>
    </div>
  )
}
