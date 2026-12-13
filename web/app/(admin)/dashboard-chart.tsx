'use client'

import { AreaChart, Area, XAxis, YAxis, Tooltip, ResponsiveContainer, CartesianGrid } from 'recharts'

export type EngagementPoint = { day: string; completions: number }

export default function DashboardChart({ data }: { data: EngagementPoint[] }) {
  if (data.length === 0) {
    return (
      <div className="h-72 w-full flex items-center justify-center rounded-lg border border-cardNavy bg-darkNavy/40">
        <p className="text-sm text-slate-400">No lesson-completion activity yet. This chart will populate from real `lesson_progress` data.</p>
      </div>
    )
  }

  return (
    <div className="h-72 w-full">
      <ResponsiveContainer width="100%" height="100%">
        <AreaChart data={data}>
          <CartesianGrid strokeDasharray="3 3" stroke="#24305E" />
          <XAxis dataKey="day" stroke="#8D99AE" />
          <YAxis stroke="#8D99AE" allowDecimals={false} />
          <Tooltip contentStyle={{ backgroundColor: '#1C2541', borderColor: '#24305E', color: '#FFF' }} />
          <Area type="monotone" dataKey="completions" stroke="#D4AF37" fill="#D4AF37" fillOpacity={0.2} />
        </AreaChart>
      </ResponsiveContainer>
    </div>
  )
}
