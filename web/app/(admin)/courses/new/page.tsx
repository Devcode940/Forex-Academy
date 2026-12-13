import Link from 'next/link'
import CourseForm from '../course-form'

export const dynamic = 'force-dynamic'

export default function NewCoursePage() {
  return (
    <div className="space-y-6">
      <div>
        <Link href="/courses" className="text-sm text-primaryGold hover:underline">
          ← Back to courses
        </Link>
        <h2 className="mt-2 text-2xl font-bold text-primaryGold">Create a course</h2>
        <p className="mt-1 text-sm text-slate-400">
          Courses start as drafts. Publish only when the modules, lessons and quizzes are ready.
        </p>
      </div>
      <CourseForm />
    </div>
  )
}
