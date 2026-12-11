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
export const MAX_UPLOAD_SIZE_BYTES = 250 * 1024 * 1024; // 250 MB
export const MAX_UPLOAD_BATCH_FILES = 20;

/** Allowed file extensions for media uploads (defense-in-depth; validate server-side too). */
export const ALLOWED_UPLOAD_EXTENSIONS = [
  "mp4", "mov", "webm", "pdf", "pptx", "docx", "csv", "png", "jpg", "jpeg",
] as const;

export const ACCEPTED_UPLOAD_EXTENSIONS_LABEL = ALLOWED_UPLOAD_EXTENSIONS
  .map((ext) => ext.toUpperCase())
  .join(", ");

export function formatUploadSize(bytes: number): string {
  if (!Number.isFinite(bytes) || bytes < 0) return "unknown size";
  if (bytes < 1024) return `${bytes} B`;
  const mb = bytes / (1024 * 1024);
  if (mb >= 1) return `${mb.toFixed(mb >= 10 ? 0 : 1)} MB`;
  return `${(bytes / 1024).toFixed(0)} KB`;
}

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

export const ALLOWED_SUMMARY_LENGTHS = ["Concise", "Detailed", "Masterclass"] as const;
export type SummaryLength = (typeof ALLOWED_SUMMARY_LENGTHS)[number];

export const AI_STUDIO_CONFIG_STORAGE_KEY = "forexAcademy.aiStudioConfig.v1";

export interface AiStudioConfig {
  systemPrompt: string;
  temperature: number;
  maxTokens: number;
  summaryLength: SummaryLength;
  quizCount: number;
}

export type ConfigValidationResult = { ok: true; value: AiStudioConfig } | { ok: false; errors: string[] };

/** Validates an AI-studio config payload; returns sanitized values or errors. */
export function validateAiStudioConfig(raw: {
  systemPrompt?: unknown;
  temperature?: unknown;
  maxTokens?: unknown;
  summaryLength?: unknown;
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

  const summaryLength = typeof raw.summaryLength === "string" ? raw.summaryLength.trim() : "";
  if (!ALLOWED_SUMMARY_LENGTHS.includes(summaryLength as SummaryLength)) {
    errors.push(`Summary depth must be one of: ${ALLOWED_SUMMARY_LENGTHS.join(", ")}.`);
  }

  const quizCount = Number(raw.quizCount);
  if (!Number.isInteger(quizCount) || quizCount < MIN_QUIZ_COUNT || quizCount > MAX_QUIZ_COUNT) {
    errors.push(`Quiz count must be an integer between ${MIN_QUIZ_COUNT} and ${MAX_QUIZ_COUNT}.`);
  }

  if (errors.length > 0) return { ok: false, errors };
  return {
    ok: true,
    value: {
      systemPrompt,
      temperature,
      maxTokens,
      summaryLength: summaryLength as SummaryLength,
      quizCount,
    },
  };
}

/** True when a file name has an allowed extension and sane length. */
export function isAllowedUploadFileName(fileName: string): boolean {
  if (!fileName || fileName.length > MAX_FILE_NAME_LENGTH) return false;
  if (/[\\/]|\.\./.test(fileName)) return false; // path traversal / separators
  const ext = fileName.split(".").pop()?.toLowerCase() ?? "";
  return (ALLOWED_UPLOAD_EXTENSIONS as readonly string[]).includes(ext);
}

export function normalizeText(input: string, maxLength: number): string {
  return sanitizeInput(input, maxLength);
}

export const ALLOWED_MEDIA_TYPES = ["Video", "PDF", "Image", "Strategy", "Document"] as const;
export type MediaType = (typeof ALLOWED_MEDIA_TYPES)[number];

export function mediaValidationError(fileName: string, mediaType: string): string | null {
  const name = normalizeText(fileName, MAX_FILE_NAME_LENGTH);
  if (!name) return "File name is required.";
  if (!isAllowedUploadFileName(name)) {
    return `Unsupported or invalid file name. Allowed extensions: ${ACCEPTED_UPLOAD_EXTENSIONS_LABEL}.`;
  }
  const type = normalizeText(mediaType, 40);
  if (!type) return "Media type is required.";
  if (!(ALLOWED_MEDIA_TYPES as readonly string[]).includes(type)) {
    return `Invalid media type. Allowed: ${ALLOWED_MEDIA_TYPES.join(", ")}.`;
  }
  return null;
}

export const ALLOWED_AI_MODELS = [
  "gemini-2.5-pro",
  "gemini-2.5-flash",
  "gpt-4o",
  "gpt-4o-mini",
] as const;

export type AiConfigRecord = {
  key: string;
  model_name: string;
  system_prompt: string;
  temperature: number;
  safety_enabled: boolean;
  updated_at?: string | null;
};

export type AiConfigValidationResult =
  | { ok: true; value: { modelName: string; systemPrompt: string; temperature: number; safetyEnabled: boolean } }
  | { ok: false; errors: string[] };

export function validateAiConfigInput(raw: {
  modelName?: unknown;
  systemPrompt?: unknown;
  temperature?: unknown;
  safetyEnabled?: unknown;
}): AiConfigValidationResult {
  const errors: string[] = [];
  const modelName = typeof raw.modelName === "string" ? raw.modelName.trim() : "";
  if (!modelName) errors.push("Model name is required.");
  if (modelName.length > MAX_MODEL_NAME_LENGTH) errors.push(`Model name must be ${MAX_MODEL_NAME_LENGTH} characters or fewer.`);
  if (modelName && !(ALLOWED_AI_MODELS as readonly string[]).includes(modelName)) {
    // Allow non-listed model names but keep them bounded; admins may configure a custom model.
    // No error - just accept bounded text.
  }

  const systemPrompt = typeof raw.systemPrompt === "string" ? sanitizeInput(raw.systemPrompt, MAX_SYSTEM_PROMPT_LENGTH) : "";
  if (!systemPrompt) errors.push("System prompt is required.");

  const temperature = Number(raw.temperature);
  if (!Number.isFinite(temperature) || temperature < MIN_TEMPERATURE || temperature > MAX_TEMPERATURE) {
    errors.push(`Temperature must be between ${MIN_TEMPERATURE} and ${MAX_TEMPERATURE}.`);
  }

  const safetyEnabled = typeof raw.safetyEnabled === "boolean" ? raw.safetyEnabled : null;
  if (safetyEnabled === null) errors.push("Safety filter value is required.");

  if (errors.length > 0 || safetyEnabled === null) return { ok: false, errors: errors.length ? errors : ["Invalid config."] };
  return {
    ok: true,
    value: { modelName, systemPrompt, temperature: Math.round(temperature * 100) / 100, safetyEnabled },
  };
}
