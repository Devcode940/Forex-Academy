import { createClient } from '@/lib/supabase/server'

export type DashboardStats = {
  coursesTotal: number | null
  coursesPublished: number | null
  mediaAssetsTotal: number | null
  mediaAssetsAnalyzed: number | null
  pendingApprovals: number | null
  activeStudents: number | null
}

export type RecentActivity = {
  id: string
  title: string
  detail: string
  status: string
  createdAt: string | null
}

export type EngagementPoint = { day: string; completions: number }

export type DashboardData = {
  stats: DashboardStats
  recentMedia: RecentActivity[]
  completionSeries: EngagementPoint[]
  error: string | null
}

async function count(
  supabase: Awaited<ReturnType<typeof createClient>>,
  table: string,
  filters?: (q: any) => any
): Promise<number | null> {
  let query = supabase.from(table).select('*', { count: 'exact', head: true })
  if (filters) query = filters(query)
  const { count: c, error } = await query
  if (error) return null
  return c ?? 0
}

function dayLabel(d: Date): string {
  return d.toLocaleDateString('en-US', { month: 'short', day: 'numeric' })
}

function toDayKey(d: Date): string {
  return d.toISOString().slice(0, 10)
}

export async function getDashboardData(): Promise<DashboardData> {
  const supabase = await createClient()

  const since = new Date()
  since.setDate(since.getDate() - 13)
  since.setHours(0, 0, 0, 0)

  const [coursesTotal, coursesPublished, mediaAssetsTotal, mediaAssetsAnalyzed, pendingApprovals, activeStudentsResult, recentMediaResult, completionsResult] =
    await Promise.all([
      count(supabase, 'courses'),
      count(supabase, 'courses', (q) => q.eq('is_published', true)),
      count(supabase, 'media_assets'),
      count(supabase, 'media_assets', (q) => q.in('processing_status', ['Analysis Completed', 'Approved', 'Published'])),
      count(supabase, 'media_assets', (q) => q.in('processing_status', ['Uploaded', 'Processing', 'Analysis Completed'])),
      (async () => {
        const { count: c, error } = await supabase
          .from('profiles')
          .select('*', { count: 'exact', head: true })
          .eq('role', 'student')
        if (error) return { value: null as number | null, error: error.message }
        return { value: c ?? 0, error: null as string | null }
      })(),
      supabase
        .from('media_assets')
        .select('id, file_name, processing_status, ai_summary, created_at')
        .order('created_at', { ascending: false })
        .limit(5),
      supabase
        .from('lesson_progress')
        .select('updated_at')
        .eq('is_completed', true)
        .gte('updated_at', since.toISOString())
        .order('updated_at', { ascending: true })
        .limit(1000),
    ])

  const recentMedia: RecentActivity[] = (recentMediaResult.data ?? []).map((row: any) => ({
    id: String(row.id),
    title: row.file_name ?? 'Untitled asset',
    detail: row.ai_summary ?? 'No AI summary yet.',
    status: row.processing_status ?? 'Unknown',
    createdAt: row.created_at ?? null,
  }))

  // Build a real 14-day completion series (no fake data).
  const countsByDay = new Map<string, number>()
  for (let i = 0; i < 14; i++) {
    const d = new Date(since)
    d.setDate(since.getDate() + i)
    countsByDay.set(toDayKey(d), 0)
  }
  for (const row of completionsResult.data ?? []) {
    const raw = (row as any).updated_at as string | null
    if (!raw) continue
    const d = new Date(raw)
    if (Number.isNaN(d.getTime())) continue
    const key = toDayKey(d)
    if (countsByDay.has(key)) countsByDay.set(key, (countsByDay.get(key) ?? 0) + 1)
  }
  const completionSeries: EngagementPoint[] = Array.from(countsByDay.entries()).map(([key, completions]) => {
    const d = new Date(`${key}T00:00:00Z`)
    return { day: dayLabel(d), completions }
  })
  const hasAnyCompletion = completionSeries.some((p) => p.completions > 0)
  const completionSeriesOrEmpty = hasAnyCompletion ? completionSeries : []

  const anyStat = [coursesTotal, coursesPublished, mediaAssetsTotal, mediaAssetsAnalyzed, pendingApprovals, activeStudentsResult.value]
  const allNull = anyStat.every((v) => v === null)
  const error = allNull
    ? (recentMediaResult.error?.message ?? activeStudentsResult.error ?? 'Could not load dashboard data. Ensure Supabase migrations are applied and you are signed in as an admin.')
    : (recentMediaResult.error?.message ?? null)

  return {
    stats: {
      coursesTotal,
      coursesPublished,
      mediaAssetsTotal,
      mediaAssetsAnalyzed,
      pendingApprovals,
      activeStudents: activeStudentsResult.value,
    },
    recentMedia,
    completionSeries: completionSeriesOrEmpty,
    error,
  }
}
