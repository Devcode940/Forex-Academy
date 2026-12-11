import { getAiStudioConfig } from '@/lib/data/ai-config'

export const dynamic = 'force-dynamic'
import AiStudioClient from './ai-studio-client'

export default async function AiStudio() {
  const { config, error } = await getAiStudioConfig()
  return <AiStudioClient initialConfig={config} loadError={error} />
}
