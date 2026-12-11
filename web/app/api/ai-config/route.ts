import { NextResponse } from 'next/server'
import { requireAdminApi } from '@/lib/api-auth'
import { createClient } from '@/lib/supabase/server'
import { validateAiConfigInput } from '@/lib/validation'

export const runtime = 'nodejs'

export async function GET() {
  const guard = await requireAdminApi()
  if (!guard.ok) return guard.response

  const supabase = await createClient()
  const res = await supabase
    .from('ai_studio_configs')
    .select('key, model_name, system_prompt, temperature, safety_enabled, updated_at')
    .eq('key', 'default')
    .maybeSingle()

  if (res.error) {
    return NextResponse.json({ error: res.error.message }, { status: 400 })
  }

  return NextResponse.json({ config: res.data })
}

export async function PUT(request: Request) {
  const guard = await requireAdminApi()
  if (!guard.ok) return guard.response

  const body = await request.json().catch(() => null) as Record<string, unknown> | null
  if (!body) {
    return NextResponse.json({ error: 'Invalid JSON body.' }, { status: 400 })
  }

  const parsed = validateAiConfigInput({
    modelName: body.modelName,
    systemPrompt: body.systemPrompt,
    temperature: body.temperature,
    safetyEnabled: body.safetyEnabled,
  })

  if (!parsed.ok) {
    return NextResponse.json({ error: parsed.errors.join(' ') }, { status: 400 })
  }

  const supabase = await createClient()
  const res = await supabase
    .from('ai_studio_configs')
    .upsert(
      {
        key: 'default',
        model_name: parsed.value.modelName,
        system_prompt: parsed.value.systemPrompt,
        temperature: parsed.value.temperature,
        safety_enabled: parsed.value.safetyEnabled,
        updated_by: guard.user.id,
      },
      { onConflict: 'key' }
    )
    .select('key, model_name, system_prompt, temperature, safety_enabled, updated_at')
    .single()

  if (res.error) {
    return NextResponse.json({ error: res.error.message }, { status: 400 })
  }

  return NextResponse.json({ config: res.data })
}
