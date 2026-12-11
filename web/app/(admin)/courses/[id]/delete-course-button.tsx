'use client'

import { useRouter } from 'next/navigation'
import { useState } from 'react'

export default function DeleteCourseButton({ courseId, title }: { courseId: string; title: string }) {
  const router = useRouter()
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)

  async function onDelete() {
    const confirmed = window.confirm(
      `Delete "${title}"? Modules, lessons and quizzes in it are removed. Courses with learner progress cannot be deleted.`
    )
    if (!confirmed) return

    setBusy(true)
    setError(null)
    try {
      const response = await fetch(`/api/courses/${courseId}`, { method: 'DELETE' })
      const payload = await response.json().catch(() => ({}))
      if (!response.ok) {
        setError(payload.error ?? `Delete failed (${response.status}).`)
        return
      }
      router.push('/courses')
      router.refresh()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Network error.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="text-right">
      <button
        type="button"
        onClick={onDelete}
        disabled={busy}
        className="rounded-lg border border-red-500/40 px-3 py-1.5 text-xs font-semibold text-red-300 hover:bg-red-500/10 disabled:opacity-60"
      >
        {busy ? 'Deleting…' : 'Delete course'}
      </button>
      {error && (
        <p role="alert" className="mt-2 max-w-xs text-xs text-red-300">
          {error}
        </p>
      )}
    </div>
  )
}
