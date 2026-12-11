'use client'

import { AreaChart, Area, XAxis, YAxis, Tooltip, ResponsiveContainer, CartesianGrid } from 'recharts'

const engagementData = [
  { day: 'Day 1', activeStudents: 850 },
  { day: 'Day 5', activeStudents: 920 },
  { day: 'Day 10', activeStudents: 1050 },
  { day: 'Day 15', activeStudents: 1100 },
  { day: 'Day 20', activeStudents: 1180 },
  { day: 'Day 25', activeStudents: 1210 },
  { day: 'Day 30', activeStudents: 1240 },
]

export default function AdminDashboardPage() {
  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-bold text-primaryGold">CMS Dashboard Overview</h2>
        <p className="text-slate-400 text-sm mt-1">Monitor uploads, AI processing jobs, and student engagement analytics.</p>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-4 gap-6">
        <div className="bg-surfaceNavy p-6 rounded-xl border border-cardNavy">
          <p className="text-slate-400 text-xs uppercase font-semibold">Total Courses</p>
          <p className="text-3xl font-bold text-primaryGold mt-2">12</p>
          <p className="text-xs text-emerald-400 mt-1">10 Published</p>
        </div>
        <div className="bg-surfaceNavy p-6 rounded-xl border border-cardNavy">
          <p className="text-slate-400 text-xs uppercase font-semibold">Media Assets</p>
          <p className="text-3xl font-bold text-primaryGold mt-2">48</p>
          <p className="text-xs text-emerald-400 mt-1">45 Analyzed by AI</p>
        </div>
        <div className="bg-surfaceNavy p-6 rounded-xl border border-cardNavy">
          <p className="text-slate-400 text-xs uppercase font-semibold">Pending Approvals</p>
          <p className="text-3xl font-bold text-primaryGold mt-2">3</p>
          <p className="text-xs text-amber-400 mt-1">Awaiting Review</p>
        </div>
        <div className="bg-surfaceNavy p-6 rounded-xl border border-cardNavy">
          <p className="text-slate-400 text-xs uppercase font-semibold">Active Students</p>
          <p className="text-3xl font-bold text-primaryGold mt-2">1,240</p>
          <p className="text-xs text-emerald-400 mt-1">+18% this month</p>
        </div>
      </div>

      {/* Recharts Analytics Chart */}
      <div className="bg-surfaceNavy p-6 rounded-xl border border-cardNavy">
        <h3 className="text-lg font-semibold text-white mb-4">Daily Active Student Engagement (Past Month)</h3>
        <div className="h-72 w-full">
          <ResponsiveContainer width="100%" height="100%">
            <AreaChart data={engagementData}>
              <CartesianGrid strokeDasharray="3 3" stroke="#24305E" />
              <XAxis dataKey="day" stroke="#8D99AE" />
              <YAxis stroke="#8D99AE" />
              <Tooltip contentStyle={{ backgroundColor: '#1C2541', borderColor: '#24305E', color: '#FFF' }} />
              <Area type="monotone" dataKey="activeStudents" stroke="#D4AF37" fill="#D4AF37" fillOpacity={0.2} />
            </AreaChart>
          </ResponsiveContainer>
        </div>
      </div>

      <div className="bg-surfaceNavy p-6 rounded-xl border border-cardNavy">
        <h3 className="text-lg font-semibold text-white mb-4">Recent System & AI Activity</h3>
        <div className="space-y-3">
          <div className="flex justify-between items-center p-3 bg-cardNavy rounded-lg">
            <div>
              <p className="text-sm font-medium text-white">Advanced_Order_Block_Strategy.mp4 analyzed</p>
              <p className="text-xs text-slate-400">Gemini AI pipeline successfully generated lesson summary and timestamps.</p>
            </div>
            <span className="px-3 py-1 bg-emerald-500/20 text-emerald-400 text-xs rounded-full font-semibold">Completed</span>
          </div>
          <div className="flex justify-between items-center p-3 bg-cardNavy rounded-lg">
            <div>
              <p className="text-sm font-medium text-white">Liquidity_Sweep_CheatSheet.pdf uploaded</p>
              <p className="text-xs text-slate-400">Queued for multimodal content extraction.</p>
            </div>
            <span className="px-3 py-1 bg-amber-500/20 text-amber-400 text-xs rounded-full font-semibold">Processing</span>
          </div>
        </div>
      </div>
    </div>
  )
}
