package com.example.security

/**
 * Input-validation helpers for AI-tutor prompts and user-supplied metadata.
 *
 * SECURITY: These guard against prompt-injection amplification, quota/DoS
 * abuse of the Gemini backend, and HTML/script smuggling into rendered
 * model output. Keep this file free of Android dependencies so it is fully
 * unit-testable on the JVM.
 */
object PromptSanitizer {

    /** Hard cap on a single student prompt (characters). */
    const val MAX_PROMPT_LENGTH = 2_000

    /** Hard cap on rendered assistant replies kept in chat history. */
    const val MAX_REPLY_LENGTH = 16_000

    /** Cap on user-controlled file metadata interpolated into AI prompts. */
    const val MAX_METADATA_LENGTH = 120

    private val CONTROL_CHARS = Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F\\u007F]")
    private val TAG_LIKE = Regex("<[^>]{0,256}>?")

    /**
     * Returns a sanitized copy of [input] safe to embed in an LLM prompt:
     * control characters stripped, angle-bracket tag syntax defanged,
     * whitespace normalized and length capped at [MAX_PROMPT_LENGTH].
     */
    fun sanitize(input: String): String {
        val cleaned = input
            .replace(CONTROL_CHARS, "")
            .replace(TAG_LIKE, " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return cleaned.take(MAX_PROMPT_LENGTH)
    }

    /** True when the raw input exceeds the allowed budget before truncation. */
    fun isTooLong(input: String): Boolean = input.length > MAX_PROMPT_LENGTH

    /** Defangs arbitrary short user metadata (file names etc.) for prompts. */
    fun sanitizeMetadata(input: String): String =
        input.replace(CONTROL_CHARS, "").replace(TAG_LIKE, " ").trim().take(MAX_METADATA_LENGTH)

    /** Truncates model output defensively before display/storage. */
    fun clampReply(text: String): String = text.take(MAX_REPLY_LENGTH)
}
