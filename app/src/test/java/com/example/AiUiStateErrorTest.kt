package com.example

import com.example.viewmodel.AiUiStateError
import kotlinx.coroutines.TimeoutCancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class AiUiStateErrorTest {

    @Test
    fun timeoutMapsToUserSafeMessage() {
        val msg = AiUiStateError.messageFor(TimeoutCancellationException("slow"))
        assertEquals("The AI tutor took too long to respond. Please try again.", msg)
        assertFalse(msg.contains("slow"))
    }

    @Test
    fun unknownExceptionMapsToGenericMessage() {
        val msg = AiUiStateError.messageFor(RuntimeException("secret /v1/projects/key=abc"))
        assertEquals("AI Tutor is temporarily unavailable. Please try again shortly.", msg)
        assertFalse(msg.contains("secret"))
        assertFalse(msg.contains("key="))
    }
}
