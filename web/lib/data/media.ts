import { createClient } from '@/lib/supabase/server'

export type MediaAssetRow = {
  id: string
  fileName: string
  fileType: string
  fileSize: string
  uploadDate: string
  processingStatus: string
  aiSummary: string
  storageUrl: string
}

export async function getMediaAssets(): Promise<{ items: MediaAssetRow[]; error: string | null }> {
  try {
    const supabase = await createClient()
    const { data, error } = await supabase
      .from('media_assets')
      .select('id, file_name, file_type, file_size, processing_status, ai_summary, storage_url, created_at')
      .order('created_at', { ascending: false })
      .limit(100)

    if (error) {
      return { items: [], error: error.message }
    }

    const items: MediaAssetRow[] = (data ?? []).map((row: any) => ({
      id: String(row.id),
      fileName: row.file_name ?? 'Untitled',
      fileType: row.file_type ?? 'Unknown',
      fileSize: row.file_size ?? '—',
      uploadDate: row.created_at ? new Date(row.created_at).toISOString().slice(0, 10) : '—',
      processingStatus: row.processing_status ?? 'Unknown',
      aiSummary: row.ai_summary ?? '',
      storageUrl: row.storage_url ?? '',
    }))

    return { items, error: null }
  } catch (err) {
    const message = err instanceof Error ? err.message : 'Unknown error'
    return { items: [], error: message }
  }
}
