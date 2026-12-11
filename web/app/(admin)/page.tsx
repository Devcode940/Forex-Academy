import DashboardChart from './dashboard-chart'
import { getDashboardData } from '@/lib/data/dashboard'

export const dynamic = 'force-dynamic'

function StatCard({
  label,
  value,
  sublabel,
}: {
  label: string
  value: number | null
  sublabel: string
}) {
  return (
    <div className="bg-surfaceNavy p-6 rounded-xl border border-cardNavy">
      <p className="text-slate-400 text-xs uppercase font-semibold">{label}</p>
      <p className="text-3xl font-bold text-primaryGold mt-2">{value === null ? '—' : value}</p>
      <p className="text-xs text-slate-400 mt-1">{sublabel}</p>
    </div>
  )
}

function statusClasses(status: string): string {
  const s = status.toLowerCase()
  if (s.includes('publish') || s.includes('complet') || s.includes('approved')) {
    return 'bg-emerald-500/20 text-emerald-400'
  }
  if (s.includes('fail') || s.includes('reject')) {
    return 'bg-red-500/20 text-red-400'
  }
  return 'bg-amber-500/20 text-amber-400'
}

export default async function AdminDashboardPage() {
  let data
  let loadError: string | null = null

  try {
    data = await getDashboardData()
  } catch (err) {
    loadError = err instanceof Error ? err.message : 'Failed to load dashboard data.'
  }

  const stats = data?.stats
  const recent = data?.recentMedia ?? []
  const completionSeries = data?.completionSeries ?? []
  const error = loadError ?? data?.error ?? null

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-bold text-primaryGold">CMS Dashboard Overview</h2>
        <p className="text-slate-400 text-sm mt-1">Live data from Supabase (courses, media assets, profiles, lesson progress).</p>
      </div>

      {error && (
        <div role="alert" className="bg-amber-500/10 border border-amber-500/30 rounded-lg p-4 text-amber-200 text-sm">
          <p className="font-semibold mb-1">Dashboard data is not fully available</p>
          <p>{error}</p>
        </div>
      )}

      <div className="grid grid-cols-1 md:grid-cols-4 gap-6">
        <StatCard
          label="Total Courses"
          value={stats?.coursesTotal ?? null}
          sublabel={`${stats?.coursesPublished ?? '—'} Published`}
        />
        <StatCard
          label="Media Assets"
          value={stats?.mediaAssetsTotal ?? null}
          sublabel={`${stats?.mediaAssetsAnalyzed ?? '—'} Analyzed/approved`}
        />
        <StatCard
          label="Pending Approvals"
          value={stats?.pendingApprovals ?? null}
          sublabel="Awaiting review or processing"
        />
        <StatCard
          label="Registered Students"
          value={stats?.activeStudents ?? null}
          sublabel="Profiles with role=student"
        />
      </div>

      <div className="bg-surfaceNavy p-6 rounded-xl border border-cardNavy">
        <h3 className="text-lg font-semibold text-white mb-1">Lesson completions (last 14 days)</h3>
        <p className="text-xs text-slate-400 mb-4">Real data from <code>lesson_progress</code> (completed records by day). No simulated values.</p>
        <DashboardChart data={completionSeries} />
      </div>

      <div className="bg-surfaceNavy p-6 rounded-xl border border-cardNavy">
        <h3 className="text-lg font-semibold text-white mb-4">Recent Media Activity</h3>
        {recent.length === 0 ? (
          <p className="text-sm text-slate-400">No media assets found yet. Uploaded assets will appear here.</p>
        ) : (
          <div className="space-y-3">
            {recent.map((item) => (
              <div key={item.id} className="flex justify-between items-center p-3 bg-cardNavy rounded-lg gap-4">
                <div>
                  <p className="text-sm font-medium text-white">{item.title}</p>
                  <p className="text-xs text-slate-400">{item.detail}</p>
                </div>
                <span className={`px-3 py-1 text-xs rounded-full font-semibold whitespace-nowrap ${statusClasses(item.status)}`}>
                  {item.status}
                </span>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  )
}
