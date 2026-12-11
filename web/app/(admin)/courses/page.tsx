import Link from 'next/link'
import { getCurriculum } from '@/lib/data/curriculum'

export const dynamic = 'force-dynamic'

export default async function CoursesPage() {
  let data
  try {
    data = await getCurriculum()
  } catch (error) {
    data = {
      courses: [],
      error: error instanceof Error ? error.message : 'Could not load courses.',
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <h2 className="text-2xl font-bold text-primaryGold">Courses &amp; Curriculum</h2>
          <p className="text-sm text-slate-400 mt-1">
            Live course catalogue from the database. Modules, lessons and quizzes are managed per
            course.
          </p>
        </div>
        <Link
          href="/courses/new"
          className="rounded-lg bg-primaryGold px-4 py-2 text-sm font-semibold text-darkNavy hover:opacity-90"
        >
          New course
        </Link>
      </div>

      {data.error && (
        <div role="alert" className="rounded-lg border border-red-500/30 bg-red-500/10 p-4 text-sm text-red-200">
          <p className="font-semibold mb-1">Could not load the curriculum</p>
          <p>{data.error}</p>
        </div>
      )}

      {!data.error && data.courses.length === 0 && (
        <div className="rounded-lg border border-cardNavy bg-surfaceNavy p-6 text-sm text-slate-300">
          <p className="font-semibold text-white">No courses yet</p>
          <p className="mt-1">
            Create the first course to start building the curriculum. Learners only see courses
            that are published.
          </p>
        </div>
      )}

      <div className="overflow-x-auto rounded-xl border border-cardNavy">
        <table className="w-full min-w-[900px] text-left text-sm">
          <caption className="sr-only">Course catalogue with module and lesson counts</caption>
          <thead className="bg-surfaceNavy text-xs uppercase tracking-wide text-slate-400">
            <tr>
              <th scope="col" className="px-4 py-3">Course</th>
              <th scope="col" className="px-4 py-3">Level</th>
              <th scope="col" className="px-4 py-3">Category</th>
              <th scope="col" className="px-4 py-3">Modules</th>
              <th scope="col" className="px-4 py-3">Lessons</th>
              <th scope="col" className="px-4 py-3">Hours</th>
              <th scope="col" className="px-4 py-3">Status</th>
              <th scope="col" className="px-4 py-3"><span className="sr-only">Actions</span></th>
            </tr>
          </thead>
          <tbody className="divide-y divide-cardNavy">
            {data.courses.map((course) => (
              <tr key={course.id} className="bg-darkNavy/40">
                <td className="px-4 py-3">
                  <p className="font-medium text-white">{course.title}</p>
                  <p className="mt-1 line-clamp-2 max-w-md text-xs text-slate-400">
                    {course.description}
                  </p>
                </td>
                <td className="px-4 py-3 text-slate-300">{course.level}</td>
                <td className="px-4 py-3 text-slate-300">{course.category}</td>
                <td className="px-4 py-3 text-slate-300">{course.moduleCount}</td>
                <td className="px-4 py-3 text-slate-300">{course.lessonCount}</td>
                <td className="px-4 py-3 text-slate-300">{course.durationHours}</td>
                <td className="px-4 py-3">
                  <span
                    className={`inline-flex rounded-full px-2 py-1 text-xs font-medium ${
                      course.isPublished
                        ? 'bg-emerald-500/20 text-emerald-300'
                        : 'bg-amber-500/20 text-amber-300'
                    }`}
                  >
                    {course.isPublished ? 'Published' : 'Draft'}
                  </span>
                </td>
                <td className="px-4 py-3">
                  <Link
                    href={`/courses/${course.id}`}
                    className="text-primaryGold hover:underline"
                  >
                    Manage
                  </Link>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  )
}
