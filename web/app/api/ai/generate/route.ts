import { NextResponse } from 'next/server'
import { requireAdminApi } from '@/lib/api-auth'
import { createClient } from '@/lib/supabase/server'
import { normalizeText } from '@/lib/validation'

export const runtime = 'nodejs'

type AiConfigRow = {
  model_name: string
  system_prompt: string
  temperature: number
  safety_enabled: boolean
}

async function generateWithGemini(config: AiConfigRow, prompt: string): Promise<string> {
  const apiKey = process.env.GEMINI_API_KEY?.trim()
  if (!apiKey) {
    throw new Error('GEMINI_API_KEY is not configured on the server.')
  }
  const model = config.model_name.startsWith('gemini') ? config.model_name : 'gemini-2.5-flash'
  const url = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent?key=${encodeURIComponent(apiKey)}`
  const res = await fetch(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      systemInstruction: { parts: [{ text: config.system_prompt }] },
      contents: [{ role: 'user', parts: [{ text: prompt }] }],
      generationConfig: { temperature: config.temperature },
    }),
    cache: 'no-store',
  })
  const data = (await res.json().catch(() => null)) as any
  if (!res.ok) {
    const msg = data?.error?.message || `Gemini request failed (${res.status})`
    throw new Error(msg)
  }
  const text =
    data?.candidates?.[0]?.content?.parts?.map((p: any) => p?.text || '').join('')?.trim() || ''
  if (!text) throw new Error('Gemini returned an empty response.')
  return text
}

async function generateWithOpenAI(config: AiConfigRow, prompt: string): Promise<string> {
  const apiKey = process.env.OPENAI_API_KEY?.trim()
  if (!apiKey) {
    throw new Error('OPENAI_API_KEY is not configured on the server.')
  }
  const model = config.model_name.startsWith('gpt') ? config.model_name : 'gpt-4o-mini'
  const res = await fetch('https://api.openai.com/v1/chat/completions', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${apiKey}`,
    },
    body: JSON.stringify({
      model,
      temperature: config.temperature,
      messages: [
        { role: 'system', content: config.system_prompt },
        { role: 'user', content: prompt },
      ],
    }),
    cache: 'no-store',
  })
  const data = (await res.json().catch(() => null)) as any
  if (!res.ok) {
    const msg = data?.error?.message || `OpenAI request failed (${res.status})`
    throw new Error(msg)
  }
  const text = data?.choices?.[0]?.message?.content?.trim?.() || ''
  if (!text) throw new Error('OpenAI returned an empty response.')
  return text
}

export async function POST(request: Request) {
  const guard = await requireAdminApi()
  if (!guard.ok) return guard.response

  const body = (await request.json().catch(() => null)) as { prompt?: unknown } | null
  const prompt = normalizeText(String(body?.prompt ?? ''), 4000)
  if (!prompt) {
    return NextResponse.json({ error: 'A prompt is required.' }, { status: 400 })
  }

  const supabase = await createClient()
  const cfgRes = await supabase
    .from('ai_studio_configs')
    .select('model_name, system_prompt, temperature, safety_enabled')
    .eq('key', 'default')
    .maybeSingle()

  if (cfgRes.error) {
    return NextResponse.json({ error: `Failed to load AI config: ${cfgRes.error.message}` }, { status: 400 })
  }

  const config: AiConfigRow = {
    model_name: cfgRes.data?.model_name ?? 'gemini-2.5-flash',
    system_prompt: cfgRes.data?.system_prompt ?? 'You are an expert Forex tutor.',
    temperature: Number(cfgRes.data?.temperature ?? 0.2),
    safety_enabled: cfgRes.data?.safety_enabled ?? true,
  }

  const hasGemini = Boolean(process.env.GEMINI_API_KEY?.trim())
  const hasOpenAI = Boolean(process.env.OPENAI_API_KEY?.trim())
  if (!hasGemini && !hasOpenAI) {
    return NextResponse.json(
      {
        error:
          'No AI provider is configured on the server. Set GEMINI_API_KEY or OPENAI_API_KEY to enable generation.',
      },
      { status: 503 }
    )
  }

  try {
    const text = config.model_name.startsWith('gpt')
      ? await generateWithOpenAI(config, prompt)
      : hasGemini
        ? await generateWithGemini(config, prompt)
        : await generateWithOpenAI(config, prompt)

    return NextResponse.json({ text, model: config.model_name })
  } catch (err) {
    const message = err instanceof Error ? err.message : 'AI generation failed.'
    return NextResponse.json({ error: message }, { status: 502 })
  }
}
