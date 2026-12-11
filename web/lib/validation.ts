/**
 * Central input-validation rules for the web admin dashboard.
 *
 * SECURITY: These bounds were previously only "visual" — the AI Studio page
 * accepted arbitrary text/numbers with no validation and silently discarded
 * config. Import these constants wherever the forms get wired to real APIs,
 * and mirror them in server-side route handlers (client checks are UX only).
 */
export const MAX_SYSTEM_PROMPT_LENGTH = 4000;
export const MAX_MODEL_NAME_LENGTH = 128;
export const MIN_MAX_TOKENS = 1;
export const MAX_MAX_TOKENS = 32768;
export const MIN_TEMPERATURE = 0;
export const MAX_TEMPERATURE = 2;
export const MIN_QUIZ_COUNT = 1;
export const MAX_QUIZ_COUNT = 50;
export const MAX_FILE_NAME_LENGTH = 255;

/** Allowed file extensions for media uploads (defense-in-depth; validate server-side too). */
export const ALLOWED_UPLOAD_EXTENSIONS = [
  "mp4", "mov", "webm", "pdf", "pptx", "docx", "csv", "png", "jpg", "jpeg",
] as const;

/** Strip control characters and angle-bracket tag syntax from user text. */
export function sanitizeInput(input: string, maxLength: number): string {
  // eslint-disable-next-line no-control-regex
  return input
    .replace(/[\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F]/g, "")
    .replace(/<[^>]{0,256}>?/g, " ")
    .replace(/\s+/g, " ")
    .trim()
    .slice(0, maxLength);
}

export interface AiStudioConfig {
  systemPrompt: string;
  temperature: number;
  maxTokens: number;
  quizCount: number;
}

export type ConfigValidationResult = { ok: true; value: AiStudioConfig } | { ok: false; errors: string[] };

/** Validates an AI-studio config payload; returns sanitized values or errors. */
export function validateAiStudioConfig(raw: {
  systemPrompt?: unknown;
  temperature?: unknown;
  maxTokens?: unknown;
  quizCount?: unknown;
}): ConfigValidationResult {
  const errors: string[] = [];

  const systemPrompt = typeof raw.systemPrompt === "string" ? sanitizeInput(raw.systemPrompt, MAX_SYSTEM_PROMPT_LENGTH) : "";
  if (systemPrompt.length === 0) errors.push("System prompt is required.");

  const temperature = Number(raw.temperature);
  if (!Number.isFinite(temperature) || temperature < MIN_TEMPERATURE || temperature > MAX_TEMPERATURE) {
    errors.push(`Temperature must be between ${MIN_TEMPERATURE} and ${MAX_TEMPERATURE}.`);
  }

  const maxTokens = Number(raw.maxTokens);
  if (!Number.isInteger(maxTokens) || maxTokens < MIN_MAX_TOKENS || maxTokens > MAX_MAX_TOKENS) {
    errors.push(`Max tokens must be an integer between ${MIN_MAX_TOKENS} and ${MAX_MAX_TOKENS}.`);
  }

  const quizCount = Number(raw.quizCount);
  if (!Number.isInteger(quizCount) || quizCount < MIN_QUIZ_COUNT || quizCount > MAX_QUIZ_COUNT) {
    errors.push(`Quiz count must be an integer between ${MIN_QUIZ_COUNT} and ${MAX_QUIZ_COUNT}.`);
  }

  if (errors.length > 0) return { ok: false, errors };
  return { ok: true, value: { systemPrompt, temperature, maxTokens, quizCount } };
}

/** True when a file name has an allowed extension and sane length. */
export function isAllowedUploadFileName(fileName: string): boolean {
  if (!fileName || fileName.length > MAX_FILE_NAME_LENGTH) return false;
  if (/[\\/]|\.\./.test(fileName)) return false; // path traversal / separators
  const ext = fileName.split(".").pop()?.toLowerCase() ?? "";
  return (ALLOWED_UPLOAD_EXTENSIONS as readonly string[]).includes(ext);
}
