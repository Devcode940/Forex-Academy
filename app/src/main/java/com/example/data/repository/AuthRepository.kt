package com.example.data.repository

import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.tasks.await

data class AuthResult(
    val userId: String,
    val email: String?,
    val displayName: String
)

class AuthRepository {

    private fun authOrNull(): FirebaseAuth? {
        return runCatching {
            // Will throw if FirebaseApp is not initialized / not configured.
            FirebaseAuth.getInstance()
        }.getOrNull()
    }

    fun isConfigured(): Boolean {
        return runCatching { FirebaseApp.getInstance(); true }.getOrDefault(false) && authOrNull() != null
    }

    fun currentUser(): FirebaseUser? = authOrNull()?.currentUser

    suspend fun signIn(email: String, password: String): Result<AuthResult> {
        val auth = authOrNull() ?: return Result.failure(
            IllegalStateException("Firebase Auth is not configured. Add google-services.json and Firebase project settings.")
        )
        return runCatching {
            val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
            val user = result.user ?: error("Authentication succeeded but no user was returned.")
            user.toAuthResult()
        }
    }

    suspend fun signUp(email: String, password: String): Result<AuthResult> {
        val auth = authOrNull() ?: return Result.failure(
            IllegalStateException("Firebase Auth is not configured. Add google-services.json and Firebase project settings.")
        )
        return runCatching {
            val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
            val user = result.user ?: error("Account creation succeeded but no user was returned.")
            user.toAuthResult()
        }
    }

    fun signOut() {
        authOrNull()?.signOut()
    }

    fun addAuthStateListener(listener: FirebaseAuth.AuthStateListener): (() -> Unit) {
        val auth = authOrNull() ?: return {}
        auth.addAuthStateListener(listener)
        return { runCatching { auth.removeAuthStateListener(listener) } }
    }

    private fun FirebaseUser.toAuthResult(): AuthResult {
        val safeEmail = email?.trim().orEmpty()
        val name = displayName?.takeIf { it.isNotBlank() }
            ?: safeEmail.substringBefore('@').ifBlank { "Forex Academy User" }
        return AuthResult(userId = uid, email = email, displayName = name)
    }
}
