import { createClient } from '@/lib/supabase/server'
import { type AiConfigRecord } from '@/lib/validation'

export type AiConfigResult = {
  config: AiConfigRecord | null
  error: string | null
}

export async function getAiStudioConfig(): Promise<AiConfigResult> {
  try {
    const supabase = await createClient()
    const res = await supabase
      .from('ai_studio_configs')
      .select('key, model_name, system_prompt, temperature, safety_enabled, updated_at')
      .eq('key', 'default')
      .maybeSingle()

    if (res.error) return { config: null, error: res.error.message }
    return { config: (res.data as AiConfigRecord | null) ?? null, error: null }
  } catch (err) {
    const message = err instanceof Error ? err.message : 'Unknown error'
    return { config: null, error: message }
  }
}
