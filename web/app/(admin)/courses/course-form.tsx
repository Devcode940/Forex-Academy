'use client'

import { useRouter } from 'next/navigation'
import { useState } from 'react'

const LEVELS = ['Beginner', 'Intermediate', 'Advanced'] as const

export type CourseFormValues = {
  id?: string
  title: string
  description: string
  level: string
  category: string
  durationHours: number
  isPublished: boolean
}

export default function CourseForm({ initial }: { initial?: CourseFormValues }) {
  const router = useRouter()
  const editing = Boolean(initial?.id)

  const [title, setTitle] = useState(initial?.title ?? '')
  const [description, setDescription] = useState(initial?.description ?? '')
  const [level, setLevel] = useState(initial?.level ?? 'Beginner')
  const [category, setCategory] = useState(initial?.category ?? '')
  const [durationHours, setDurationHours] = useState(String(initial?.durationHours ?? 10))
  const [isPublished, setIsPublished] = useState(initial?.isPublished ?? false)
  const [error, setError] = useState<string | null>(null)
  const [message, setMessage] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  async function onSubmit(event: React.FormEvent) {
    event.preventDefault()
    setError(null)
    setMessage(null)

    if (!title.trim()) return setError('Title is required.')
    if (!description.trim()) return setError('Description is required.')
    if (!category.trim()) return setError('Category is required.')
    const hours = Number(durationHours)
    if (!Number.isFinite(hours) || hours < 0 || hours > 10000) {
      return setError('Duration must be between 0 and 10000 hours.')
    }

    setBusy(true)
    try {
      const response = await fetch(editing ? `/api/courses/${initial?.id}` : '/api/courses', {
        method: editing ? 'PATCH' : 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          title: title.trim(),
          description: description.trim(),
          level,
          category: category.trim(),
          durationHours: hours,
          isPublished,
        }),
      })
      const payload = await response.json().catch(() => ({}))
      if (!response.ok) {
        setError(payload.error ?? `Request failed (${response.status}).`)
        return
      }
      if (editing) {
        setMessage('Course saved.')
        router.refresh()
      } else {
        const id = payload.course?.id
        router.push(id ? `/courses/${id}` : '/courses')
        router.refresh()
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Network error.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <form onSubmit={onSubmit} className="space-y-5 rounded-xl border border-cardNavy bg-surfaceNavy p-6">
      {error && (
        <div role="alert" className="rounded-lg border border-red-500/30 bg-red-500/10 p-3 text-sm text-red-200">
          {error}
        </div>
      )}
      {message && (
        <div role="status" className="rounded-lg border border-emerald-500/30 bg-emerald-500/10 p-3 text-sm text-emerald-200">
          {message}
        </div>
      )}

      <div>
        <label htmlFor="course-title" className="mb-1 block text-sm font-medium text-slate-200">
          Title
        </label>
        <input
          id="course-title"
          value={title}
          onChange={(event) => setTitle(event.target.value)}
          maxLength={160}
          required
          className="w-full rounded-lg border border-cardNavy bg-darkNavy px-3 py-2 text-sm text-white focus:border-primaryGold focus:outline-none"
        />
      </div>

      <div>
        <label htmlFor="course-description" className="mb-1 block text-sm font-medium text-slate-200">
          Description
        </label>
        <textarea
          id="course-description"
          value={description}
          onChange={(event) => setDescription(event.target.value)}
          maxLength={2000}
          rows={5}
          required
          className="w-full rounded-lg border border-cardNavy bg-darkNavy px-3 py-2 text-sm text-white focus:border-primaryGold focus:outline-none"
        />
        <p className="mt-1 text-xs text-slate-500">{description.length}/2000 characters</p>
      </div>

      <div className="grid gap-4 sm:grid-cols-3">
        <div>
          <label htmlFor="course-level" className="mb-1 block text-sm font-medium text-slate-200">
            Level
          </label>
          <select
            id="course-level"
            value={level}
            onChange={(event) => setLevel(event.target.value)}
            className="w-full rounded-lg border border-cardNavy bg-darkNavy px-3 py-2 text-sm text-white focus:border-primaryGold focus:outline-none"
          >
            {LEVELS.map((option) => (
              <option key={option} value={option}>
                {option}
              </option>
            ))}
          </select>
        </div>

        <div>
          <label htmlFor="course-category" className="mb-1 block text-sm font-medium text-slate-200">
            Category
          </label>
          <input
            id="course-category"
            value={category}
            onChange={(event) => setCategory(event.target.value)}
            maxLength={80}
            required
            className="w-full rounded-lg border border-cardNavy bg-darkNavy px-3 py-2 text-sm text-white focus:border-primaryGold focus:outline-none"
          />
        </div>

        <div>
          <label htmlFor="course-hours" className="mb-1 block text-sm font-medium text-slate-200">
            Duration (hours)
          </label>
          <input
            id="course-hours"
            type="number"
            min={0}
            max={10000}
            step={1}
            value={durationHours}
            onChange={(event) => setDurationHours(event.target.value)}
            className="w-full rounded-lg border border-cardNavy bg-darkNavy px-3 py-2 text-sm text-white focus:border-primaryGold focus:outline-none"
          />
        </div>
      </div>

      <label className="flex items-center gap-3 text-sm text-slate-200">
        <input
          type="checkbox"
          checked={isPublished}
          onChange={(event) => setIsPublished(event.target.checked)}
          className="h-4 w-4 rounded border-cardNavy bg-darkNavy"
        />
        Publish this course so learners can see it
      </label>

      <button
        type="submit"
        disabled={busy}
        className="rounded-lg bg-primaryGold px-4 py-2 text-sm font-semibold text-darkNavy disabled:opacity-60"
      >
        {busy ? 'Saving…' : editing ? 'Save changes' : 'Create course'}
      </button>
    </form>
  )
}
