'use client'

import { useRouter } from 'next/navigation'
import { useState } from 'react'
import type { ModuleRow } from '@/lib/data/curriculum'

type Props = {
  courseId: string
  modules: ModuleRow[]
}

async function callApi(
  path: string,
  method: 'POST' | 'PATCH' | 'DELETE',
  body?: Record<string, unknown>
): Promise<{ ok: boolean; error?: string; item?: Record<string, unknown> }> {
  const response = await fetch(path, {
    method,
    headers: body ? { 'Content-Type': 'application/json' } : undefined,
    body: body ? JSON.stringify(body) : undefined,
  })
  const payload = await response.json().catch(() => ({}))
  if (!response.ok) {
    return { ok: false, error: payload.error ?? `Request failed (${response.status}).` }
  }
  return { ok: true, item: payload.item }
}

export default function CurriculumEditor({ courseId, modules }: Props) {
  const router = useRouter()
  const [busy, setBusy] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)

  const [moduleTitle, setModuleTitle] = useState('')
  const [moduleOrder, setModuleOrder] = useState(
    String((modules.at(-1)?.orderIndex ?? 0) + 1)
  )

  const [lessonDraftFor, setLessonDraftFor] = useState<string | null>(null)
  const [lessonTitle, setLessonTitle] = useState('')
  const [lessonMinutes, setLessonMinutes] = useState('20')
  const [lessonOrder, setLessonOrder] = useState('1')
  const [lessonContent, setLessonContent] = useState('')
  const [lessonVideo, setLessonVideo] = useState('')

  async function addModule(event: React.FormEvent) {
    event.preventDefault()
    setError(null)
    if (!moduleTitle.trim()) {
      setError('Module title is required.')
      return
    }
    setBusy('module')
    const result = await callApi('/api/curriculum/modules', 'POST', {
      courseId,
      title: moduleTitle.trim(),
      orderIndex: Number(moduleOrder),
    })
    setBusy(null)
    if (!result.ok) {
      setError(result.error ?? 'Could not create module.')
      return
    }
    setModuleTitle('')
    setModuleOrder(String(Number(moduleOrder) + 1))
    router.refresh()
  }

  async function addLesson(event: React.FormEvent) {
    event.preventDefault()
    if (!lessonDraftFor) return
    setError(null)
    if (!lessonTitle.trim()) {
      setError('Lesson title is required.')
      return
    }
    setBusy(`lesson-${lessonDraftFor}`)
    const result = await callApi('/api/curriculum/lessons', 'POST', {
      moduleId: lessonDraftFor,
      title: lessonTitle.trim(),
      durationMinutes: Number(lessonMinutes),
      orderIndex: Number(lessonOrder),
      contentText: lessonContent,
      videoUrl: lessonVideo,
    })
    setBusy(null)
    if (!result.ok) {
      setError(result.error ?? 'Could not create lesson.')
      return
    }
    setLessonDraftFor(null)
    setLessonTitle('')
    setLessonContent('')
    setLessonVideo('')
    setLessonOrder('1')
    router.refresh()
  }

  async function remove(kind: 'modules' | 'lessons' | 'quizzes', id: string, label: string) {
    setError(null)
    const confirmed = window.confirm(`Delete ${label}? This cannot be undone.`)
    if (!confirmed) return
    setBusy(`delete-${id}`)
    const result = await callApi(`/api/curriculum/${kind}?id=${id}`, 'DELETE')
    setBusy(null)
    if (!result.ok) {
      setError(result.error ?? 'Could not delete.')
      return
    }
    router.refresh()
  }

  return (
    <div className="space-y-6">
      {error && (
        <div role="alert" className="rounded-lg border border-red-500/30 bg-red-500/10 p-3 text-sm text-red-200">
          {error}
        </div>
      )}

      {modules.length === 0 && (
        <p className="rounded-lg border border-cardNavy bg-surfaceNavy p-4 text-sm text-slate-300">
          This course has no modules yet. Add the first module below.
        </p>
      )}

      <ul className="space-y-4">
        {modules.map((module) => (
          <li key={module.id} className="rounded-xl border border-cardNavy bg-surfaceNavy p-5">
            <div className="flex flex-wrap items-start justify-between gap-3">
              <div>
                <h3 className="text-base font-semibold text-white">
                  {module.orderIndex}. {module.title}
                </h3>
                <p className="text-xs text-slate-400">
                  {module.lessons.length} lesson{module.lessons.length === 1 ? '' : 's'}
                </p>
              </div>
              <div className="flex gap-3">
                <button
                  type="button"
                  onClick={() => {
                    setLessonDraftFor(module.id)
                    setLessonOrder(String((module.lessons.at(-1)?.orderIndex ?? 0) + 1))
                  }}
                  className="rounded-lg border border-primaryGold/40 px-3 py-1.5 text-xs font-semibold text-primaryGold hover:bg-primaryGold/10"
                >
                  Add lesson
                </button>
                <button
                  type="button"
                  disabled={busy === `delete-${module.id}`}
                  onClick={() => remove('modules', module.id, `module "${module.title}"`)}
                  className="rounded-lg border border-red-500/40 px-3 py-1.5 text-xs font-semibold text-red-300 hover:bg-red-500/10 disabled:opacity-60"
                >
                  Delete
                </button>
              </div>
            </div>

            {module.lessons.length > 0 && (
              <ul className="mt-4 divide-y divide-cardNavy border-t border-cardNavy">
                {module.lessons.map((lesson) => (
                  <li key={lesson.id} className="flex flex-wrap items-center justify-between gap-3 py-3">
                    <div>
                      <p className="text-sm text-slate-100">
                        <span className="text-slate-500">{lesson.orderIndex}.</span> {lesson.title}
                      </p>
                      <p className="mt-0.5 text-xs text-slate-400">
                        {lesson.durationMinutes} min · {lesson.quizCount} quiz question
                        {lesson.quizCount === 1 ? '' : 's'} ·{' '}
                        {lesson.hasContent ? 'content written' : 'no content yet'}
                        {lesson.videoUrl ? ' · video linked' : ''}
                      </p>
                    </div>
                    <button
                      type="button"
                      disabled={busy === `delete-${lesson.id}`}
                      onClick={() => remove('lessons', lesson.id, `lesson "${lesson.title}"`)}
                      className="text-xs font-semibold text-red-300 hover:underline disabled:opacity-60"
                    >
                      Delete
                    </button>
                  </li>
                ))}
              </ul>
            )}

            {lessonDraftFor === module.id && (
              <form
                onSubmit={addLesson}
                className="mt-4 space-y-3 rounded-lg border border-primaryGold/30 bg-darkNavy/60 p-4"
              >
                <h4 className="text-sm font-semibold text-primaryGold">New lesson</h4>
                <div>
                  <label htmlFor={`lesson-title-${module.id}`} className="mb-1 block text-xs text-slate-300">
                    Title
                  </label>
                  <input
                    id={`lesson-title-${module.id}`}
                    value={lessonTitle}
                    onChange={(event) => setLessonTitle(event.target.value)}
                    maxLength={200}
                    required
                    className="w-full rounded-lg border border-cardNavy bg-darkNavy px-3 py-2 text-sm text-white focus:border-primaryGold focus:outline-none"
                  />
                </div>
                <div className="grid gap-3 sm:grid-cols-2">
                  <div>
                    <label htmlFor={`lesson-minutes-${module.id}`} className="mb-1 block text-xs text-slate-300">
                      Duration (minutes)
                    </label>
                    <input
                      id={`lesson-minutes-${module.id}`}
                      type="number"
                      min={1}
                      max={600}
                      value={lessonMinutes}
                      onChange={(event) => setLessonMinutes(event.target.value)}
                      className="w-full rounded-lg border border-cardNavy bg-darkNavy px-3 py-2 text-sm text-white focus:border-primaryGold focus:outline-none"
                    />
                  </div>
                  <div>
                    <label htmlFor={`lesson-order-${module.id}`} className="mb-1 block text-xs text-slate-300">
                      Order
                    </label>
                    <input
                      id={`lesson-order-${module.id}`}
                      type="number"
                      min={1}
                      max={1000}
                      value={lessonOrder}
                      onChange={(event) => setLessonOrder(event.target.value)}
                      className="w-full rounded-lg border border-cardNavy bg-darkNavy px-3 py-2 text-sm text-white focus:border-primaryGold focus:outline-none"
                    />
                  </div>
                </div>
                <div>
                  <label htmlFor={`lesson-content-${module.id}`} className="mb-1 block text-xs text-slate-300">
                    Lesson content
                  </label>
                  <textarea
                    id={`lesson-content-${module.id}`}
                    value={lessonContent}
                    onChange={(event) => setLessonContent(event.target.value)}
                    rows={4}
                    maxLength={20000}
                    className="w-full rounded-lg border border-cardNavy bg-darkNavy px-3 py-2 text-sm text-white focus:border-primaryGold focus:outline-none"
                  />
                </div>
                <div>
                  <label htmlFor={`lesson-video-${module.id}`} className="mb-1 block text-xs text-slate-300">
                    Video URL (https, optional)
                  </label>
                  <input
                    id={`lesson-video-${module.id}`}
                    value={lessonVideo}
                    onChange={(event) => setLessonVideo(event.target.value)}
                    placeholder="https://…"
                    className="w-full rounded-lg border border-cardNavy bg-darkNavy px-3 py-2 text-sm text-white focus:border-primaryGold focus:outline-none"
                  />
                </div>
                <div className="flex gap-3">
                  <button
                    type="submit"
                    disabled={busy === `lesson-${module.id}`}
                    className="rounded-lg bg-primaryGold px-3 py-1.5 text-xs font-semibold text-darkNavy disabled:opacity-60"
                  >
                    {busy === `lesson-${module.id}` ? 'Saving…' : 'Create lesson'}
                  </button>
                  <button
                    type="button"
                    onClick={() => setLessonDraftFor(null)}
                    className="rounded-lg border border-cardNavy px-3 py-1.5 text-xs text-slate-300"
                  >
                    Cancel
                  </button>
                </div>
              </form>
            )}
          </li>
        ))}
      </ul>

      <form onSubmit={addModule} className="space-y-3 rounded-xl border border-cardNavy bg-surfaceNavy p-5">
        <h3 className="text-sm font-semibold text-primaryGold">Add a module</h3>
        <div className="grid gap-3 sm:grid-cols-[2fr_1fr_auto] sm:items-end">
          <div>
            <label htmlFor="module-title" className="mb-1 block text-xs text-slate-300">
              Module title
            </label>
            <input
              id="module-title"
              value={moduleTitle}
              onChange={(event) => setModuleTitle(event.target.value)}
              maxLength={200}
              required
              className="w-full rounded-lg border border-cardNavy bg-darkNavy px-3 py-2 text-sm text-white focus:border-primaryGold focus:outline-none"
            />
          </div>
          <div>
            <label htmlFor="module-order" className="mb-1 block text-xs text-slate-300">
              Order
            </label>
            <input
              id="module-order"
              type="number"
              min={1}
              max={1000}
              value={moduleOrder}
              onChange={(event) => setModuleOrder(event.target.value)}
              className="w-full rounded-lg border border-cardNavy bg-darkNavy px-3 py-2 text-sm text-white focus:border-primaryGold focus:outline-none"
            />
          </div>
          <button
            type="submit"
            disabled={busy === 'module'}
            className="rounded-lg bg-primaryGold px-4 py-2 text-sm font-semibold text-darkNavy disabled:opacity-60"
          >
            {busy === 'module' ? 'Adding…' : 'Add module'}
          </button>
        </div>
      </form>
    </div>
  )
}
