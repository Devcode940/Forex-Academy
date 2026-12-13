package com.example.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptSanitizerTest {

    @Test
    fun sanitize_stripsControlCharsAndTagsAndNormalizesWhitespace() {
        val dirty = "  Hello\u0000<script>alert(1)</script>\n\nworld  "
        val clean = PromptSanitizer.sanitize(dirty)

        assertFalse(clean.contains("\u0000"))
        assertFalse(clean.contains("<script>"))
        assertTrue(clean.contains("Hello"))
        assertTrue(clean.contains("world"))
        assertFalse(clean.startsWith(" "))
        assertFalse(clean.endsWith(" "))
    }

    @Test
    fun sanitize_capsLength() {
        val long = "a".repeat(PromptSanitizer.MAX_PROMPT_LENGTH + 100)
        val clean = PromptSanitizer.sanitize(long)
        assertEquals(PromptSanitizer.MAX_PROMPT_LENGTH, clean.length)
    }

    @Test
    fun sanitizeMetadata_capsAndDefangs() {
        val clean = PromptSanitizer.sanitizeMetadata("  my<bad>file\u0007name.pdf  ")
        assertFalse(clean.contains("<bad>"))
        assertFalse(clean.contains("\u0007"))
        assertTrue(clean.contains("my"))
        assertTrue(clean.contains("file"))
    }

    @Test
    fun isTooLong_detectsOverBudget() {
        assertFalse(PromptSanitizer.isTooLong("short"))
        assertTrue(PromptSanitizer.isTooLong("x".repeat(PromptSanitizer.MAX_PROMPT_LENGTH + 1)))
    }

    @Test
    fun clampReply_limitsOutput() {
        val long = "r".repeat(PromptSanitizer.MAX_REPLY_LENGTH + 50)
        val clamped = PromptSanitizer.clampReply(long)
        assertEquals(PromptSanitizer.MAX_REPLY_LENGTH, clamped.length)
    }
}
