import test from 'node:test'
import assert from 'node:assert/strict'

import {
  ALLOWED_SUMMARY_LENGTHS,
  MAX_SYSTEM_PROMPT_LENGTH,
  isAllowedUploadFileName,
  sanitizeInput,
  validateAiStudioConfig,
} from './validation.ts'

test('isAllowedUploadFileName accepts allowed extensions and rejects bad names', () => {
  assert.equal(isAllowedUploadFileName('lesson.mp4'), true)
  assert.equal(isAllowedUploadFileName('notes.PDF'), true)
  assert.equal(isAllowedUploadFileName('chart.jpeg'), true)

  assert.equal(isAllowedUploadFileName('script.exe'), false)
  assert.equal(isAllowedUploadFileName('archive.zip'), false)
  assert.equal(isAllowedUploadFileName('../secrets.pdf'), false)
  assert.equal(isAllowedUploadFileName('..\\secrets.pdf'), false)
  assert.equal(isAllowedUploadFileName('/etc/passwd.pdf'), false)
  assert.equal(isAllowedUploadFileName(''), false)
  assert.equal(isAllowedUploadFileName('no-extension'), false)
  assert.equal(isAllowedUploadFileName('a'.repeat(260) + '.pdf'), false)
})

test('sanitizeInput strips control chars/tags and enforces length', () => {
  const dirty = '  Hello\u0000<script>alert(1)</script>   world  '
  const clean = sanitizeInput(dirty, 100)
  assert.equal(clean.includes('\u0000'), false)
  assert.equal(clean.includes('<script>'), false)
  assert.equal(clean.includes('Hello'), true)
  assert.equal(clean.includes('world'), true)

  const capped = sanitizeInput('abcdef', 3)
  assert.equal(capped, 'abc')
})

test('validateAiStudioConfig accepts a valid config and sanitizes prompt', () => {
  const result = validateAiStudioConfig({
    systemPrompt: '  Teach <b>risk</b> management  ',
    temperature: '0.3',
    maxTokens: '4096',
    summaryLength: 'Detailed',
    quizCount: '5',
  })
  assert.equal(result.ok, true)
  if (result.ok) {
    assert.equal(result.value.temperature, 0.3)
    assert.equal(result.value.maxTokens, 4096)
    assert.equal(result.value.quizCount, 5)
    assert.equal(result.value.summaryLength, 'Detailed')
    assert.equal(result.value.systemPrompt.includes('<b>'), false)
    assert.match(result.value.systemPrompt, /Teach.*risk.*management/)
  }
})

test('validateAiStudioConfig rejects invalid values', () => {
  const result = validateAiStudioConfig({
    systemPrompt: '   ',
    temperature: '9',
    maxTokens: '1.5',
    summaryLength: 'Extreme',
    quizCount: '0',
  })
  assert.equal(result.ok, false)
  if (!result.ok) {
    assert.ok(result.errors.some((e) => e.toLowerCase().includes('prompt')))
    assert.ok(result.errors.some((e) => e.toLowerCase().includes('temperature')))
    assert.ok(result.errors.some((e) => e.toLowerCase().includes('max tokens')))
    assert.ok(result.errors.some((e) => e.toLowerCase().includes('summary depth')))
    assert.ok(result.errors.some((e) => e.toLowerCase().includes('quiz count')))
  }
})

test('validateAiStudioConfig enforces prompt max length', () => {
  const tooLong = 'a'.repeat(MAX_SYSTEM_PROMPT_LENGTH + 50)
  const result = validateAiStudioConfig({
    systemPrompt: tooLong,
    temperature: 0.2,
    maxTokens: 100,
    summaryLength: ALLOWED_SUMMARY_LENGTHS[0],
    quizCount: 1,
  })
  // Current sanitizer trims to MAX_SYSTEM_PROMPT_LENGTH; a non-empty trimmed prompt is accepted.
  assert.equal(result.ok, true)
  if (result.ok) {
    assert.equal(result.value.systemPrompt.length, MAX_SYSTEM_PROMPT_LENGTH)
  }
})
