'use client'

import { useState } from 'react'
import { validateAiStudioConfig, MAX_SYSTEM_PROMPT_LENGTH } from '@/lib/validation'

export default function AiStudioPage() {
  const [systemPrompt, setSystemPrompt] = useState('You are an expert AI Forex curriculum analyst. Extract structured lessons, learning objectives, and quiz questions from uploaded educational assets.')
  const [temperature, setTemperature] = useState('0.3')
  const [maxTokens, setMaxTokens] = useState('4096')
  const [summaryLength, setSummaryLength] = useState('Detailed')
  const [quizCount, setQuizCount] = useState('5')
  const [savedMessage, setSavedMessage] = useState(false)
  const [validationErrors, setValidationErrors] = useState<string[]>([])

  const handleSaveConfig = (e: React.FormEvent) => {
    e.preventDefault()
    // SECURITY: validate + sanitize before persisting; never trust raw form
    // input (quota-burn / injection vectors when wired to the backend).
    const result = validateAiStudioConfig({
      systemPrompt,
      temperature,
      maxTokens,
      quizCount,
    })
    if (!result.ok) {
      setValidationErrors(result.errors)
      setSavedMessage(false)
      return
    }
    setValidationErrors([])
    // TODO: POST result.value to an authenticated admin API route once the
    // Supabase backend config table exists. Persisting only in component
    // state previously gave a false sense that guardrails were active.
    console.info('Validated AI studio config', JSON.stringify(result.value))
    setSavedMessage(true)
    setTimeout(() => setSavedMessage(false), 3000)
  }

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-bold text-primaryGold">AI Content Studio & Lesson Review</h2>
        <p className="text-slate-400 text-sm mt-1">Configure Gemini AI extraction parameters and review generated curriculum assets.</p>
      </div>

      {/* AI Prompt Configuration Panel */}
      <div className="bg-surfaceNavy p-6 rounded-xl border border-cardNavy">
        <h3 className="text-lg font-bold text-white mb-4">Gemini AI Prompt & Extraction Configuration</h3>
        <form onSubmit={handleSaveConfig} className="space-y-4">
          <div>
            <label className="block text-xs font-semibold uppercase text-primaryGold mb-1">System Prompt Instruction</label>
            <textarea
              value={systemPrompt}
              onChange={(e) => setSystemPrompt(e.target.value)}
              rows={3}
              maxLength={MAX_SYSTEM_PROMPT_LENGTH}
              className="w-full bg-cardNavy border border-cardNavy rounded-lg p-3 text-white text-sm focus:border-primaryGold focus:outline-none"
            />
          </div>
          <div className="grid grid-cols-1 md:grid-cols-4 gap-4">
            <div>
              <label className="block text-xs font-semibold uppercase text-primaryGold mb-1">Temperature</label>
              <select
                value={temperature}
                onChange={(e) => setTemperature(e.target.value)}
                className="w-full bg-cardNavy border border-cardNavy rounded-lg p-2.5 text-white text-sm focus:border-primaryGold focus:outline-none"
              >
                <option value="0.1">0.1 (Precise)</option>
                <option value="0.3">0.3 (Balanced)</option>
                <option value="0.7">0.7 (Creative)</option>
              </select>
            </div>
            <div>
              <label className="block text-xs font-semibold uppercase text-primaryGold mb-1">Max Output Tokens</label>
              <input
                type="number"
                value={maxTokens}
                onChange={(e) => setMaxTokens(e.target.value)}
                min={1}
                max={32768}
                step={1}
                className="w-full bg-cardNavy border border-cardNavy rounded-lg p-2.5 text-white text-sm focus:border-primaryGold focus:outline-none"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold uppercase text-primaryGold mb-1">Summary Depth</label>
              <select
                value={summaryLength}
                onChange={(e) => setSummaryLength(e.target.value)}
                className="w-full bg-cardNavy border border-cardNavy rounded-lg p-2.5 text-white text-sm focus:border-primaryGold focus:outline-none"
              >
                <option value="Concise">Concise</option>
                <option value="Detailed">Detailed</option>
                <option value="Masterclass">Masterclass</option>
              </select>
            </div>
            <div>
              <label className="block text-xs font-semibold uppercase text-primaryGold mb-1">Quiz Questions Count</label>
              <input
                type="number"
                value={quizCount}
                onChange={(e) => setQuizCount(e.target.value)}
                min={1}
                max={50}
                step={1}
                className="w-full bg-cardNavy border border-cardNavy rounded-lg p-2.5 text-white text-sm focus:border-primaryGold focus:outline-none"
              />
            </div>
          </div>
          <div className="flex items-center gap-4 pt-2">
            <button
              type="submit"
              className="bg-primaryGold text-darkNavy font-bold px-6 py-2.5 rounded-lg hover:bg-goldLight transition text-sm"
            >
              Save AI Parameters
            </button>
            {savedMessage && <span className="text-emerald-400 text-sm font-semibold">Configuration saved successfully!</span>}
          </div>
          {validationErrors.length > 0 && (
            <div role="alert" className="bg-red-500/10 border border-red-500/40 rounded-lg p-3">
              <p className="text-red-400 text-sm font-semibold mb-1">Please fix the following:</p>
              <ul className="text-red-300 text-xs list-disc list-inside space-y-0.5">
                {validationErrors.map((err) => (
                  <li key={err}>{err}</li>
                ))}
              </ul>
            </div>
          )}
        </form>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        <div className="bg-surfaceNavy p-6 rounded-xl border border-cardNavy space-y-4">
          <div className="flex justify-between items-center">
            <h3 className="text-lg font-bold text-white">Generated Lesson: Order Blocks</h3>
            <span className="px-3 py-1 bg-amber-500/20 text-amber-400 text-xs rounded-full font-semibold">Awaiting Review</span>
          </div>
          <p className="text-sm text-slate-300">
            <strong>AI Summary:</strong> This lesson covers institutional order blocks, mitigation blocks, and premium vs. discount pricing arrays derived from uploaded video transcript.
          </p>
          <div className="bg-cardNavy p-4 rounded-lg space-y-2">
            <p className="text-xs font-semibold text-primaryGold uppercase">Learning Objectives</p>
            <ul className="text-xs text-slate-300 list-disc list-inside space-y-1">
              <li>Identify institutional order block zones</li>
              <li>Understand mitigation and retest mechanics</li>
              <li>Apply strict risk-to-reward ratios</li>
            </ul>
          </div>
          <div className="flex gap-4 pt-2">
            <button className="flex-1 bg-primaryGold text-darkNavy font-bold py-2 rounded-lg hover:bg-goldLight transition">
              Approve & Publish
            </button>
            <button className="flex-1 bg-cardNavy text-white font-bold py-2 rounded-lg hover:bg-slate-700 transition">
              Request Edits
            </button>
          </div>
        </div>

        <div className="bg-surfaceNavy p-6 rounded-xl border border-cardNavy space-y-4">
          <div className="flex justify-between items-center">
            <h3 className="text-lg font-bold text-white">Generated Quiz Assessment</h3>
            <span className="px-3 py-1 bg-emerald-500/20 text-emerald-400 text-xs rounded-full font-semibold">Ready</span>
          </div>
          <p className="text-sm text-slate-300">
            <strong>Question:</strong> What does an institutional order block represent on higher timeframes?
          </p>
          <div className="space-y-2 text-xs">
            <div className="p-3 bg-cardNavy rounded border border-primaryGold text-white">A) The last opposing candle before a strong impulsive displacement (Correct)</div>
            <div className="p-3 bg-cardNavy rounded text-slate-400">B) A retail support trendline</div>
            <div className="p-3 bg-cardNavy rounded text-slate-400">C) Average daily trading spread</div>
          </div>
          <button className="w-full bg-cardNavy text-primaryGold font-bold py-2 rounded-lg hover:bg-slate-700 transition mt-4">
            Edit Quiz Questions
          </button>
        </div>
      </div>
    </div>
  )
}
