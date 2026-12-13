'use client'

import { useState } from 'react'
import { Save, AlertCircle, CheckCircle2 } from 'lucide-react'
import { ALLOWED_AI_MODELS, validateAiConfigInput, type AiConfigRecord } from '@/lib/validation'

type Props = {
  initialConfig: AiConfigRecord | null
  loadError: string | null
}

export default function AiStudioClient({ initialConfig, loadError }: Props) {
  const [modelName, setModelName] = useState(initialConfig?.model_name ?? 'gemini-2.5-pro')
  const [temperature, setTemperature] = useState<number>(initialConfig?.temperature ?? 0.2)
  const [safetyEnabled, setSafetyEnabled] = useState(initialConfig?.safety_enabled ?? true)
  const [systemPrompt, setSystemPrompt] = useState(
    initialConfig?.system_prompt ??
      'You are an expert Forex tutor. Use only verified course materials. Never guarantee profits. Be transparent about uncertainty and risk.'
  )
  const [errors, setErrors] = useState<string[]>([])
  const [notice, setNotice] = useState<string | null>(null)
  const [saving, setSaving] = useState(false)
  const [lastSavedAt, setLastSavedAt] = useState<string | null>(initialConfig?.updated_at ?? null)
  const [testPrompt, setTestPrompt] = useState('Explain risk management for a beginner forex trader in 3 bullet points.')
  const [testResult, setTestResult] = useState<string | null>(null)
  const [testError, setTestError] = useState<string | null>(null)
  const [testing, setTesting] = useState(false)

  const handleSave = async () => {
    const result = validateAiConfigInput({ modelName, systemPrompt, temperature, safetyEnabled })
    if (!result.ok) {
      setErrors(result.errors)
      setNotice(null)
      return
    }

    setSaving(true)
    setErrors([])
    setNotice(null)
    try {
      const res = await fetch('/api/ai-config', {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(result.value),
      })
      const payload = (await res.json().catch(() => null)) as { error?: string; config?: AiConfigRecord } | null
      if (!res.ok) {
        setErrors([payload?.error || `Save failed (${res.status}).`])
        return
      }
      setLastSavedAt(payload?.config?.updated_at ?? new Date().toISOString())
      setNotice('Configuration saved to the database.')
    } catch (err) {
      setErrors([err instanceof Error ? err.message : 'Save failed.'])
    } finally {
      setSaving(false)
    }
  }

  const handleTest = async () => {
    setTesting(true)
    setTestError(null)
    setTestResult(null)
    try {
      const res = await fetch('/api/ai/generate', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ prompt: testPrompt }),
      })
      const payload = (await res.json().catch(() => null)) as { error?: string; text?: string; model?: string } | null
      if (!res.ok) {
        setTestError(payload?.error || `Generation failed (${res.status}).`)
        return
      }
      setTestResult(payload?.text || '(No text returned)')
    } catch (err) {
      setTestError(err instanceof Error ? err.message : 'Generation failed.')
    } finally {
      setTesting(false)
    }
  }

  return (
    <div className="max-w-4xl mx-auto space-y-6">
      <div>
        <h2 className="text-xl font-semibold">AI Content Studio</h2>
        <p className="text-gray-400 text-sm mt-1">
          Configure the AI tutor settings stored in Supabase. Generation endpoints must be configured separately before live AI responses are enabled.
        </p>
      </div>

      {loadError && (
        <div className="bg-red-500/10 border border-red-500/30 rounded-lg px-4 py-3 text-sm text-red-200 flex items-start gap-2">
          <AlertCircle size={16} className="mt-0.5 flex-shrink-0" />
          <div>
            <p className="font-medium">Could not load saved configuration</p>
            <p className="mt-1 text-red-200/90">{loadError}</p>
            <p className="mt-1 text-red-200/80">Ensure Supabase is configured and the <code>ai_studio_configs</code> migration is applied.</p>
          </div>
        </div>
      )}

      <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
        <div className="md:col-span-2 space-y-6">
          <div className="bg-[#121826] p-6 rounded-xl border border-gray-800">
            <label className="block text-sm font-medium mb-2">System Prompt</label>
            <textarea
              className="w-full bg-[#0A0E1A] border border-gray-700 rounded-lg p-4 text-sm focus:outline-none focus:border-[#D4AF37] min-h-[200px]"
              value={systemPrompt}
              onChange={(e) => setSystemPrompt(e.target.value)}
              maxLength={4000}
            />
            <div className="mt-2 flex justify-between text-xs text-gray-500">
              <span>Used by AI tutor/generation services when wired.</span>
              <span>{systemPrompt.length}/4000</span>
            </div>
          </div>

          <div className="bg-[#121826] p-6 rounded-xl border border-gray-800">
            <h3 className="font-medium mb-4">Generation Settings</h3>
            <div className="space-y-4">
              <div>
                <div className="flex justify-between mb-1">
                  <label className="text-sm text-gray-400">Temperature</label>
                  <span className="text-sm text-[#D4AF37]">{Number(temperature).toFixed(2)}</span>
                </div>
                <input
                  type="range"
                  min="0"
                  max="2"
                  step="0.1"
                  value={temperature}
                  onChange={(e) => setTemperature(Number(e.target.value))}
                  className="w-full accent-[#D4AF37]"
                />
              </div>
            </div>
          </div>
        </div>

        <div className="space-y-6">
          <div className="bg-[#121826] p-6 rounded-xl border border-gray-800">
            <h3 className="font-medium mb-4">Model Selection</h3>
            <select
              value={modelName}
              onChange={(e) => setModelName(e.target.value)}
              className="w-full bg-[#0A0E1A] border border-gray-700 rounded-lg p-3 text-sm focus:outline-none focus:border-[#D4AF37]"
            >
              {ALLOWED_AI_MODELS.map((m) => (
                <option key={m} value={m}>
                  {m}
                </option>
              ))}
            </select>
            <p className="mt-2 text-xs text-gray-500">Model availability depends on the configured provider/key.</p>
          </div>

          <div className="bg-[#121826] p-6 rounded-xl border border-gray-800">
            <h3 className="font-medium mb-4">Safety & Guardrails</h3>
            <div className="flex items-center justify-between mb-4">
              <span className="text-sm">PII Redaction</span>
              <div className="w-10 h-5 bg-[#D4AF37] rounded-full relative cursor-not-allowed opacity-70" title="Configured by platform policy">
                <div className="absolute right-1 top-1 w-3 h-3 bg-white rounded-full" />
              </div>
            </div>
            <div className="flex items-center justify-between">
              <span className="text-sm">Financial Advice Filter</span>
              <button
                type="button"
                onClick={() => setSafetyEnabled((v) => !v)}
                className={`w-10 h-5 rounded-full relative transition-colors ${safetyEnabled ? 'bg-[#D4AF37]' : 'bg-gray-700'}`}
                aria-label="Toggle financial advice filter"
                aria-pressed={safetyEnabled}
              >
                <div className={`absolute top-1 w-3 h-3 bg-white rounded-full transition-all ${safetyEnabled ? 'right-1' : 'left-1'}`} />
              </button>
            </div>
          </div>

          {errors.length > 0 && (
            <div className="rounded-lg border border-red-500/30 bg-red-500/10 px-4 py-3">
              <div className="flex items-center gap-2 text-red-300 text-sm font-medium mb-1">
                <AlertCircle size={14} />
                <span>Cannot save configuration</span>
              </div>
              <ul className="space-y-1">
                {errors.map((e) => (
                  <li key={e} className="text-xs text-red-200">{e}</li>
                ))}
              </ul>
            </div>
          )}

          {notice && (
            <div className="rounded-lg border border-emerald-500/30 bg-emerald-500/10 px-4 py-3 text-sm text-emerald-200 flex items-center gap-2">
              <CheckCircle2 size={16} />
              <span>{notice}</span>
            </div>
          )}

          {lastSavedAt && (
            <p className="text-xs text-gray-500">Last saved: {new Date(lastSavedAt).toLocaleString()}</p>
          )}

          <button
            onClick={handleSave}
            disabled={saving}
            className="w-full flex items-center justify-center space-x-2 bg-[#D4AF37] text-[#0A0E1A] px-4 py-3 rounded-lg font-bold hover:bg-[#C19A2E] transition-colors disabled:opacity-60"
          >
            <Save size={18} />
            <span>{saving ? 'Saving...' : 'Save Configuration'}</span>
          </button>
        </div>
      </div>

      <div className="bg-[#121826] p-6 rounded-xl border border-gray-800">
        <h3 className="font-medium mb-2">Test Generation (server-side)</h3>
        <p className="text-xs text-gray-500 mb-4">
          Runs the saved config through the configured server AI provider. Requires <code>GEMINI_API_KEY</code> or <code>OPENAI_API_KEY</code> on the server.
        </p>
        <textarea
          className="w-full bg-[#0A0E1A] border border-gray-700 rounded-lg p-4 text-sm focus:outline-none focus:border-[#D4AF37] min-h-[100px]"
          value={testPrompt}
          onChange={(e) => setTestPrompt(e.target.value)}
          maxLength={4000}
        />
        <div className="mt-3 flex items-center gap-3">
          <button
            onClick={handleTest}
            disabled={testing || !testPrompt.trim()}
            className="px-4 py-2 rounded-lg bg-[#1A2235] border border-gray-700 text-sm font-medium hover:border-[#D4AF37] disabled:opacity-60"
          >
            {testing ? 'Running...' : 'Run test'}
          </button>
          <span className="text-xs text-gray-500">Uses the saved DB config.</span>
        </div>
        {testError && (
          <div className="mt-4 rounded-lg border border-red-500/30 bg-red-500/10 px-4 py-3 text-sm text-red-200">
            {testError}
          </div>
        )}
        {testResult && (
          <div className="mt-4 rounded-lg border border-emerald-500/30 bg-emerald-500/10 px-4 py-3 text-sm text-emerald-100 whitespace-pre-wrap">
            {testResult}
          </div>
        )}
      </div>
    </div>
  )
}
