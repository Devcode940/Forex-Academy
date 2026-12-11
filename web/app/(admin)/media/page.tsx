import MediaLibraryClient from './media-library-client'
import { getMediaAssets } from '@/lib/data/media'

export const dynamic = 'force-dynamic'

export default async function MediaLibraryPage() {
  let items: Awaited<ReturnType<typeof getMediaAssets>>['items'] = []
  let error: string | null = null

  try {
    const result = await getMediaAssets()
    items = result.items
    error = result.error
  } catch (err) {
    error = err instanceof Error ? err.message : 'Failed to load media assets.'
  }

  return (
    <div className="space-y-6">
      {error && (
        <div role="alert" className="bg-amber-500/10 border border-amber-500/30 rounded-lg p-4 text-amber-200 text-sm">
          <p className="font-semibold mb-1">Media data is not fully available</p>
          <p>{error}</p>
        </div>
      )}
      <MediaLibraryClient initialItems={items} />
    </div>
  )
}
