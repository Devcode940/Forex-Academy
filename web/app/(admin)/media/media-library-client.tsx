'use client'

import { ChangeEvent, DragEvent, useRef, useState } from 'react'
import { useRouter } from 'next/navigation'
import { Upload, X, FileText } from 'lucide-react'
import {
  ACCEPTED_UPLOAD_EXTENSIONS_LABEL,
  ALLOWED_UPLOAD_EXTENSIONS,
  MAX_UPLOAD_BATCH_FILES,
  MAX_UPLOAD_SIZE_BYTES,
  formatUploadSize,
  isAllowedUploadFileName,
} from '@/lib/validation'
import type { MediaAssetRow } from '@/lib/data/media'

type UploadItem = {
  id: string
  file: File
  status: 'queued' | 'uploading' | 'uploaded' | 'error'
  error: string | null
}

const ACCEPT_ATTR = ALLOWED_UPLOAD_EXTENSIONS.map((ext) => `.${ext}`).join(',')

const MEDIA_TYPES = ['Video', 'PDF', 'Image', 'Strategy', 'Document'] as const

function inferMediaType(fileName: string, mimeType: string): (typeof MEDIA_TYPES)[number] {
  const ext = fileName.split('.').pop()?.toLowerCase() ?? ''
  if (mimeType.startsWith('video/') || ['mp4', 'mov', 'webm'].includes(ext)) return 'Video'
  if (mimeType === 'application/pdf' || ext === 'pdf') return 'PDF'
  if (mimeType.startsWith('image/') || ['png', 'jpg', 'jpeg'].includes(ext)) return 'Image'
  if (ext === 'csv') return 'Strategy'
  return 'Document'
}

function validateFile(file: File): string | null {
  if (!isAllowedUploadFileName(file.name)) {
    return `"${file.name}": unsupported file type or invalid name. Allowed: ${ACCEPTED_UPLOAD_EXTENSIONS_LABEL}.`
  }
  if (file.size > MAX_UPLOAD_SIZE_BYTES) {
    return `"${file.name}": file is too large (${formatUploadSize(file.size)}). Max ${formatUploadSize(MAX_UPLOAD_SIZE_BYTES)}.`
  }
  if (file.size === 0) {
    return `"${file.name}": file is empty.`
  }
  return null
}

function statusClasses(status: string): string {
  const s = status.toLowerCase()
  if (s.includes('publish') || s.includes('complet') || s.includes('approved')) return 'bg-emerald-500/20 text-emerald-400'
  if (s.includes('fail') || s.includes('reject')) return 'bg-red-500/20 text-red-400'
  return 'bg-amber-500/20 text-amber-400'
}

export default function MediaLibraryClient({ initialItems }: { initialItems: MediaAssetRow[] }) {
  const router = useRouter()
  const [isModalOpen, setIsModalOpen] = useState(false)
  const [isDragging, setIsDragging] = useState(false)
  const [uploads, setUploads] = useState<UploadItem[]>([])
  const [validationErrors, setValidationErrors] = useState<string[]>([])
  const [notice, setNotice] = useState<string | null>(null)
  const [isUploading, setIsUploading] = useState(false)
  const inputRef = useRef<HTMLInputElement | null>(null)

  const uploadFiles = async (items: UploadItem[]) => {
    setIsUploading(true)
    let successCount = 0
    for (const item of items) {
      setUploads((prev) => prev.map((u) => (u.id === item.id ? { ...u, status: 'uploading', error: null } : u)))
      try {
        const form = new FormData()
        form.append('file', item.file)
        form.append('mediaType', inferMediaType(item.file.name, item.file.type))
        const res = await fetch('/api/media/upload', { method: 'POST', body: form })
        const payload = (await res.json().catch(() => null)) as { error?: string } | null
        if (!res.ok) {
          const message = payload?.error || `Upload failed (${res.status})`
          setUploads((prev) => prev.map((u) => (u.id === item.id ? { ...u, status: 'error', error: message } : u)))
          continue
        }
        successCount += 1
        setUploads((prev) => prev.map((u) => (u.id === item.id ? { ...u, status: 'uploaded', error: null } : u)))
      } catch (err) {
        const message = err instanceof Error ? err.message : 'Upload failed.'
        setUploads((prev) => prev.map((u) => (u.id === item.id ? { ...u, status: 'error', error: message } : u)))
      }
    }
    setIsUploading(false)
    if (successCount > 0) {
      setNotice(`${successCount} file(s) uploaded to Supabase Storage and registered in media_assets.`)
      router.refresh()
    }
  }

  const handleFiles = (fileList: FileList | File[]) => {
    const files = Array.from(fileList)
    if (files.length === 0) return

    const errors: string[] = []
    const accepted: UploadItem[] = []
    const remainingSlots = Math.max(0, MAX_UPLOAD_BATCH_FILES - uploads.length)

    if (files.length > remainingSlots) {
      errors.push(`You can upload up to ${MAX_UPLOAD_BATCH_FILES} files at a time. ${files.length - remainingSlots} file(s) were not added.`)
    }

    const candidates = files.slice(0, remainingSlots)
    for (const file of candidates) {
      const err = validateFile(file)
      if (err) {
        errors.push(err)
        continue
      }
      accepted.push({
        id: `${file.name}-${file.size}-${file.lastModified}-${Math.random().toString(36).slice(2)}`,
        file,
        status: 'queued',
        error: null,
      })
    }

    setValidationErrors(errors)
    if (accepted.length > 0) {
      setUploads((prev) => [...accepted, ...prev])
      setNotice(null)
      void uploadFiles(accepted)
    } else if (errors.length > 0) {
      setNotice(null)
    }
  }

  const onInputChange = (e: ChangeEvent<HTMLInputElement>) => {
    if (e.target.files) handleFiles(e.target.files)
    e.target.value = ''
  }

  const onDrop = (e: DragEvent<HTMLDivElement>) => {
    e.preventDefault()
    setIsDragging(false)
    if (e.dataTransfer.files?.length) handleFiles(e.dataTransfer.files)
  }

  const openModal = () => {
    setValidationErrors([])
    setNotice(null)
    setIsModalOpen(true)
  }

  const closeModal = () => {
    if (isUploading) return
    setIsModalOpen(false)
  }

  return (
    <>
      <div className="flex justify-between items-center mb-6">
        <div>
          <h2 className="text-xl font-semibold">Media Library</h2>
          <p className="text-gray-400 text-sm mt-1">Uploaded files are stored in Supabase Storage and registered in the database.</p>
        </div>
        <button
          onClick={openModal}
          className="flex items-center space-x-2 bg-[#D4AF37] text-[#0A0E1A] px-4 py-2 rounded-lg font-bold hover:bg-[#C19A2E] transition-colors"
        >
          <Upload size={18} />
          <span>Upload File</span>
        </button>
      </div>

      {initialItems.length === 0 ? (
        <div className="bg-[#121826] border border-gray-800 rounded-xl p-8 text-center">
          <p className="text-white font-medium">No media assets found.</p>
          <p className="text-gray-400 text-sm mt-2">Uploads will appear here after files are stored in Supabase Storage and recorded in the <code>media_assets</code> table.</p>
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-6">
          {initialItems.map((file) => (
            <div key={file.id} className="bg-[#121826] p-4 rounded-xl border border-gray-800 hover:border-[#D4AF37]/50 transition-colors group">
              <div className="h-32 bg-[#1A2235] rounded-lg mb-4 flex items-center justify-center relative overflow-hidden">
                <span className="text-gray-500 font-medium">{file.fileType}</span>
                <div className="absolute inset-0 bg-black/50 opacity-0 group-hover:opacity-100 transition-opacity flex items-center justify-center">
                  <span className="text-xs text-white px-2 py-1 border border-white/30 rounded">Stored</span>
                </div>
              </div>
              <h3 className="font-medium text-sm mb-1 truncate" title={file.fileName}>{file.fileName}</h3>
              <p className="text-xs text-gray-500 mb-3 truncate" title={file.storageUrl}>{file.storageUrl || 'No storage path'}</p>
              <div className="flex justify-between items-center">
                <span className="text-xs text-gray-400">{file.fileSize}</span>
                <span className={`text-xs px-2 py-1 rounded-full ${statusClasses(file.processingStatus)}`}>
                  {file.processingStatus}
                </span>
              </div>
            </div>
          ))}
        </div>
      )}

      {isModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 backdrop-blur-sm">
          <div className="bg-[#121826] rounded-xl border border-gray-800 w-full max-w-lg p-6 shadow-2xl">
            <div className="flex justify-between items-center mb-6">
              <div>
                <h3 className="text-lg font-bold">Upload Media</h3>
                <p className="text-xs text-gray-400 mt-1">Files are uploaded to the Supabase <code>course-media</code> bucket.</p>
              </div>
              <button onClick={closeModal} disabled={isUploading} className="text-gray-400 hover:text-white disabled:opacity-50">
                <X size={20} />
              </button>
            </div>

            <div
              className={`border-2 border-dashed rounded-xl p-8 text-center transition-colors cursor-pointer ${
                isDragging ? 'border-[#D4AF37] bg-[#D4AF37]/10' : 'border-gray-700 hover:border-gray-500 bg-[#0A0E1A]'
              }`}
              onDragOver={(e) => {
                e.preventDefault()
                setIsDragging(true)
              }}
              onDragLeave={() => setIsDragging(false)}
              onDrop={onDrop}
              onClick={() => inputRef.current?.click()}
            >
              <input ref={inputRef} type="file" multiple accept={ACCEPT_ATTR} className="hidden" onChange={onInputChange} />
              <div className="w-12 h-12 bg-[#1A2235] rounded-full flex items-center justify-center mx-auto mb-4">
                <Upload className="text-[#D4AF37]" size={24} />
              </div>
              <p className="text-sm font-medium mb-1">
                <span className="text-[#D4AF37]">Click to upload</span> or drag and drop
              </p>
              <p className="text-xs text-gray-500">Allowed: {ACCEPTED_UPLOAD_EXTENSIONS_LABEL}. Max {formatUploadSize(MAX_UPLOAD_SIZE_BYTES)} per file, up to {MAX_UPLOAD_BATCH_FILES} files.</p>
            </div>

            {notice && (
              <div className="mt-4 rounded-lg border border-emerald-500/30 bg-emerald-500/10 px-3 py-2 text-xs text-emerald-300">
                {notice}
              </div>
            )}

            {validationErrors.length > 0 && (
              <div className="mt-4 rounded-lg border border-red-500/30 bg-red-500/10 px-3 py-2">
                <p className="text-xs font-semibold text-red-300 mb-1">Some files were not uploaded:</p>
                <ul className="space-y-1">
                  {validationErrors.map((err) => (
                    <li key={err} className="text-xs text-red-200">{err}</li>
                  ))}
                </ul>
              </div>
            )}

            {uploads.length > 0 && (
              <div className="mt-6 space-y-3 max-h-48 overflow-y-auto pr-2">
                {uploads.map((item) => (
                  <div key={item.id} className="bg-[#0A0E1A] p-3 rounded-lg border border-gray-800">
                    <div className="flex justify-between items-center mb-1 gap-3">
                      <div className="flex items-center space-x-2 overflow-hidden">
                        <FileText size={14} className="text-gray-400 flex-shrink-0" />
                        <span className="text-sm truncate" title={item.file.name}>{item.file.name}</span>
                      </div>
                      <span className="text-xs text-gray-400 flex-shrink-0">
                        {item.status === 'uploaded' ? 'Uploaded' : item.status === 'uploading' ? 'Uploading…' : item.status === 'error' ? 'Failed' : 'Queued'}
                      </span>
                    </div>
                    <p className="text-[11px] text-gray-500">{formatUploadSize(item.file.size)}</p>
                    {item.error && <p className="mt-2 text-xs text-red-300">{item.error}</p>}
                  </div>
                ))}
              </div>
            )}

            <div className="mt-6 flex justify-end space-x-3">
              <button onClick={closeModal} disabled={isUploading} className="px-4 py-2 text-sm font-medium text-gray-400 hover:text-white transition-colors disabled:opacity-50">
                {isUploading ? 'Uploading…' : 'Close'}
              </button>
            </div>
          </div>
        </div>
      )}
    </>
  )
}
