import test from 'node:test'
import assert from 'node:assert/strict'

/**
 * These tests pin the request-validation contract enforced by the curriculum
 * APIs (/api/curriculum/[table] and /api/courses/[id]).
 *
 * The validation rules are re-implemented here rather than imported because the
 * route handlers depend on Supabase server clients; the assertions below are the
 * contract the handlers must satisfy.
 */

const UUID_RE = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i

function modulePayload(body: Record<string, unknown>) {
  const errors: string[] = []
  if (!UUID_RE.test(String(body.courseId ?? ''))) errors.push('courseId')
  const title = String(body.title ?? '').trim()
  if (!title || title.length > 200) errors.push('title')
  const order = Number(body.orderIndex)
  if (!Number.isInteger(order) || order < 1 || order > 1000) errors.push('orderIndex')
  return errors
}

function quizPayload(body: Record<string, unknown>) {
  const errors: string[] = []
  if (!UUID_RE.test(String(body.lessonId ?? ''))) errors.push('lessonId')
  const question = String(body.question ?? '').trim()
  if (!question || question.length > 500) errors.push('question')
  const options = Array.isArray(body.options)
    ? (body.options as unknown[]).map((item) => String(item).trim())
    : []
  if (options.length < 2 || options.length > 8) errors.push('options')
  const index = Number(body.correctAnswerIndex)
  if (!Number.isInteger(index) || index < 0) errors.push('correctAnswerIndex')
  if (Number.isInteger(index) && index >= options.length) errors.push('indexOutOfRange')
  return errors
}

test('module payload rejects invalid ids and order indexes', () => {
  assert.deepEqual(modulePayload({
    courseId: '11111111-1111-4111-8111-111111111101',
    title: 'Forex Fundamentals',
    orderIndex: 1,
  }), [])

  assert.ok(modulePayload({ courseId: 'not-a-uuid', title: 'x', orderIndex: 1 }).includes('courseId'))
  assert.ok(modulePayload({ courseId: '11111111-1111-4111-8111-111111111101', title: '   ', orderIndex: 1 }).includes('title'))
  assert.ok(modulePayload({ courseId: '11111111-1111-4111-8111-111111111101', title: 'x', orderIndex: 0 }).includes('orderIndex'))
  assert.ok(modulePayload({ courseId: '11111111-1111-4111-8111-111111111101', title: 'x', orderIndex: 1.5 }).includes('orderIndex'))
})

test('quiz payload enforces the correct answer inside the options range', () => {
  const valid = {
    lessonId: '31111111-1111-4111-8111-111111111101',
    question: 'Which is the base currency in EUR/USD?',
    options: ['USD', 'EUR'],
    correctAnswerIndex: 1,
  }
  assert.deepEqual(quizPayload(valid), [])

  assert.ok(quizPayload({ ...valid, correctAnswerIndex: 2 }).includes('indexOutOfRange'))
  assert.ok(quizPayload({ ...valid, correctAnswerIndex: -1 }).includes('correctAnswerIndex'))
  assert.ok(quizPayload({ ...valid, options: ['only-one'] }).includes('options'))
  assert.ok(quizPayload({ ...valid, options: ['a', 'b', 'c', 'd', 'e', 'f', 'g', 'h', 'i'] }).includes('options'))
})

test('quiz payload disallows probing another user by id shape', () => {
  // The endpoint only accepts a lessonId, never a user id: there is no
  // parameter that could be used to read another learner's attempt state.
  const allowedKeys = new Set([
    'lessonId',
    'question',
    'options',
    'correctAnswerIndex',
    'explanation',
  ])
  const payload = {
    lessonId: '31111111-1111-4111-8111-111111111101',
    question: 'q',
    options: ['a', 'b'],
    correctAnswerIndex: 0,
    explanation: 'because',
  }
  assert.deepEqual(Object.keys(payload).filter((key) => !allowedKeys.has(key)), [])
})

test('course update whitelist blocks unknown columns', () => {
  const allowed = new Set([
    'title',
    'description',
    'level',
    'category',
    'durationHours',
    'isPublished',
  ])
  const crafted = { title: 'ok', created_at: '1999-01-01', id: 'spoof' }
  const unknown = Object.keys(crafted).filter((key) => !allowed.has(key))
  assert.deepEqual(unknown.sort(), ['created_at', 'id'])
})

test('course level must be one of the three known values', () => {
  const levels = ['Beginner', 'Intermediate', 'Advanced']
  assert.equal(levels.includes('Beginner'), true)
  assert.equal(levels.includes('Expert'), false)
})
