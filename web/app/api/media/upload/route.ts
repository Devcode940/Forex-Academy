import { NextResponse } from 'next/server'
import { requireAdminApi } from '@/lib/api-auth'
import { createClient } from '@/lib/supabase/server'
import { MAX_UPLOAD_SIZE_BYTES, mediaValidationError, normalizeText } from '@/lib/validation'

export const runtime = 'nodejs'
const ALLOWED_EXTENSIONS = new Set(['mp4', 'mov', 'webm', 'pdf', 'pptx', 'docx', 'csv', 'png', 'jpg', 'jpeg'])
const ALLOWED_MIME = new Set([
  'video/mp4',
  'video/webm',
  'video/quicktime',
  'application/pdf',
  'image/png',
  'image/jpeg',
  'image/webp',
  'text/csv',
  'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
  'application/vnd.openxmlformats-officedocument.presentationml.presentation',
])

function safeExt(name: string): string {
  const ext = name.trim().split('.').pop()?.toLowerCase() ?? ''
  return ext
}

function formatBytes(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`
  const kb = bytes / 1024
  if (kb < 1024) return `${kb.toFixed(1)} KB`
  const mb = kb / 1024
  if (mb < 1024) return `${mb.toFixed(1)} MB`
  return `${(mb / 1024).toFixed(2)} GB`
}

export async function POST(request: Request) {
  const guard = await requireAdminApi()
  if (!guard.ok) return guard.response

  const form = await request.formData().catch(() => null)
  if (!form) {
    return NextResponse.json({ error: 'Invalid multipart form data.' }, { status: 400 })
  }

  const file = form.get('file')
  const mediaType = normalizeText(String(form.get('mediaType') ?? ''), 40)
  if (!(file instanceof File)) {
    return NextResponse.json({ error: 'A file is required.' }, { status: 400 })
  }

  const fileName = normalizeText(file.name, 255)
  const validationError = mediaValidationError(fileName, mediaType)
  if (validationError) {
    return NextResponse.json({ error: validationError }, { status: 400 })
  }

  const ext = safeExt(fileName)
  if (!ALLOWED_EXTENSIONS.has(ext)) {
    return NextResponse.json({ error: 'File extension is not allowed.' }, { status: 400 })
  }
  if (file.size <= 0) {
    return NextResponse.json({ error: 'File is empty.' }, { status: 400 })
  }
  if (file.size > MAX_UPLOAD_SIZE_BYTES) {
    return NextResponse.json({ error: 'File exceeds 250 MB limit.' }, { status: 400 })
  }
  if (file.type && !ALLOWED_MIME.has(file.type)) {
    return NextResponse.json({ error: `MIME type not allowed: ${file.type}` }, { status: 400 })
  }

  const supabase = await createClient()
  const objectPath = `${guard.user.id}/${Date.now()}-${crypto.randomUUID()}.${ext}`

  const upload = await supabase.storage
    .from('course-media')
    .upload(objectPath, file, {
      contentType: file.type || undefined,
      upsert: false,
      cacheControl: '3600',
    })

  if (upload.error) {
    return NextResponse.json(
      { error: `Storage upload failed: ${upload.error.message}. Ensure migrations/storage bucket are applied.` },
      { status: 400 }
    )
  }

  const insert = await supabase
    .from('media_assets')
    .insert({
      file_name: fileName,
      file_type: mediaType,
      file_size: formatBytes(file.size),
      storage_url: upload.data.path,
      uploader_id: guard.user.id,
      processing_status: 'Uploaded',
      ai_summary: null,
    })
    .select('id, file_name, file_type, file_size, storage_url, processing_status, ai_summary, created_at')
    .single()

  if (insert.error) {
    // Best-effort cleanup of orphaned storage object.
    await supabase.storage.from('course-media').remove([upload.data.path])
    return NextResponse.json(
      { error: `Media record save failed: ${insert.error.message}` },
      { status: 400 }
    )
  }

  return NextResponse.json({ asset: insert.data }, { status: 201 })
}
