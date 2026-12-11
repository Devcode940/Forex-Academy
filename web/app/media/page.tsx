'use client'

import { useState } from 'react'
import { Upload, X, FileText, CheckCircle, Loader2 } from 'lucide-react'
import { isAllowedUploadFileName } from '@/lib/validation'

export default function MediaLibraryPage() {
  const [isModalOpen, setIsModalOpen] = useState(false)
  const [isDragging, setIsDragging] = useState(false)
  const [uploadProgress, setUploadProgress] = useState<{ [key: string]: number }>({})
  const [uploadFiles, setUploadFiles] = useState<string[]>([])
  const [validationErrors, setValidationErrors] = useState<string[]>([])

  const handleSimulateUpload = () => {
    const newFiles = ['Market_Structure_Masterclass_Part2.mp4', 'Supply_Demand_Zones_Handbook.pdf']
    setUploadFiles(newFiles)
    const progressMap: { [key: string]: number } = {}
    newFiles.forEach(f => progressMap[f] = 0)
    setUploadProgress(progressMap)

    newFiles.forEach((file, index) => {
      let current = 0
      const interval = setInterval(() => {
        current += 20
        setUploadProgress(prev => ({ ...prev, [file]: Math.min(current, 100) }))
        if (current >= 100) {
          clearInterval(interval)
        }
      }, 300 + index * 100)
    })
  }

  return (
    <div className="space-y-6">
      <div className="flex justify-between items-center">
        <div>
          <h2 className="text-2xl font-bold text-primaryGold">Media Library & Uploads</h2>
          <p className="text-slate-400 text-sm mt-1">Upload tutorial videos, PDFs, and charts for AI analysis.</p>
        </div>
        <button
          onClick={() => { setIsModalOpen(true); handleSimulateUpload(); }}
          className="bg-primaryGold text-darkNavy font-bold px-4 py-2.5 rounded-lg hover:bg-goldLight transition flex items-center gap-2"
        >
          <Upload size={18} /> Batch Upload Files
        </button>
      </div>

      <div className="bg-surfaceNavy p-6 rounded-xl border border-cardNavy">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm text-slate-300">
            <thead className="border-b border-cardNavy text-xs uppercase text-primaryGold">
              <tr>
                <th className="py-3 px-4">Filename</th>
                <th className="py-3 px-4">Type</th>
                <th className="py-3 px-4">Size</th>
                <th className="py-3 px-4">Upload Date</th>
                <th className="py-3 px-4">AI Status</th>
                <th className="py-3 px-4">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-cardNavy">
              <tr>
                <td className="py-4 px-4 font-medium text-white">Advanced_Order_Block_Strategy.mp4</td>
                <td className="py-4 px-4">Video</td>
                <td className="py-4 px-4">142 MB</td>
                <td className="py-4 px-4">2026-12-10</td>
                <td className="py-4 px-4">
                  <span className="px-2.5 py-1 bg-emerald-500/20 text-emerald-400 text-xs rounded-full font-semibold">Published</span>
                </td>
                <td className="py-4 px-4">
                  <button className="text-primaryGold hover:underline text-xs font-semibold">View AI Summary</button>
                </td>
              </tr>
              <tr>
                <td className="py-4 px-4 font-medium text-white">Liquidity_Sweep_CheatSheet.pdf</td>
                <td className="py-4 px-4">PDF</td>
                <td className="py-4 px-4">4.2 MB</td>
                <td className="py-4 px-4">2026-12-09</td>
                <td className="py-4 px-4">
                  <span className="px-2.5 py-1 bg-amber-500/20 text-amber-400 text-xs rounded-full font-semibold">Approved</span>
                </td>
                <td className="py-4 px-4">
                  <button className="text-primaryGold hover:underline text-xs font-semibold">Publish Lesson</button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      {/* Batch Upload Modal Dialog with Drag-and-Drop & Progress Bars */}
      {isModalOpen && (
        <div className="fixed inset-0 bg-black/70 flex items-center justify-center z-50 p-4">
          <div className="bg-surfaceNavy border border-cardNavy rounded-2xl w-full max-w-lg p-6 space-y-6 relative">
            <button
              onClick={() => setIsModalOpen(false)}
              className="absolute top-4 right-4 text-slate-400 hover:text-white"
            >
              <X size={20} />
            </button>
            <div>
              <h3 className="text-xl font-bold text-primaryGold">Batch Media Upload Center</h3>
              <p className="text-slate-400 text-xs mt-1">Drag and drop MP4 videos, PDFs, or charts for automated AI processing.</p>
            </div>

            {/* Drag and Drop Zone */}
            <div
              onDragOver={(e) => { e.preventDefault(); setIsDragging(true); }}
              onDragLeave={() => setIsDragging(false)}
              onDrop={(e) => {
                e.preventDefault()
                setIsDragging(false)
                // SECURITY: validate dropped file names against the allowlist
                // before they are ever sent to storage APIs. Server-side
                // re-validation is still required when wired up.
                const dropped = Array.from(e.dataTransfer.files ?? []).map((f) => f.name)
                if (dropped.length > 0) {
                  const rejected = dropped.filter((name) => !isAllowedUploadFileName(name))
                  if (rejected.length > 0) {
                    setValidationErrors(rejected.map((n) => `Rejected file "${n}": extension not allowed or name invalid.`))
                  }
                  const accepted = dropped.filter((name) => isAllowedUploadFileName(name))
                  if (accepted.length > 0) {
                    setUploadFiles(accepted)
                    const progressMap: { [key: string]: number } = {}
                    accepted.forEach((f) => (progressMap[f] = 0))
                    setUploadProgress(progressMap)
                  }
                }
              }}
              className={`border-2 border-dashed rounded-xl p-8 text-center transition ${
                isDragging ? 'border-primaryGold bg-primaryGold/10' : 'border-cardNavy bg-cardNavy/50'
              }`}
            >
              <Upload className="mx-auto text-primaryGold mb-2" size={36} />
              <p className="text-sm font-medium text-white">Drag & drop files here, or click to browse</p>
              <p className="text-xs text-slate-400 mt-1">Supports MP4, PDF, PNG, DOCX up to 500MB</p>
            </div>

            {/* Upload Progress List */}
            {uploadFiles.length > 0 && (
              <div className="space-y-3">
                <p className="text-xs font-semibold uppercase text-primaryGold">Active Uploads & Processing</p>
                {uploadFiles.map((file) => {
                  const progress = uploadProgress[file] || 0
                  return (
                    <div key={file} className="bg-cardNavy p-3 rounded-lg space-y-2">
                      <div className="flex justify-between items-center text-xs">
                        <span className="text-white font-medium flex items-center gap-2">
                          <FileText size={14} className="text-primaryGold" /> {file}
                        </span>
                        <span className="text-slate-400">{progress}%</span>
                      </div>
                      <div className="w-full bg-darkNavy h-2 rounded-full overflow-hidden">
                        <div
                          className="bg-primaryGold h-full transition-all duration-300"
                          style={{ width: `${progress}%` }}
                        />
                      </div>
                    </div>
                  )
                })}
              </div>
            )}

            <div className="flex justify-end gap-3 pt-2">
              <button
                onClick={() => setIsModalOpen(false)}
                className="bg-cardNavy text-white font-bold px-4 py-2 rounded-lg hover:bg-slate-700 text-sm"
              >
                Close
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}
