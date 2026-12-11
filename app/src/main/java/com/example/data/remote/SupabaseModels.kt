package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SupabaseAuthRequest(
    val email: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class SupabaseUser(
    val id: String,
    val email: String? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseSession(
    @Json(name = "access_token") val accessToken: String,
    @Json(name = "refresh_token") val refreshToken: String? = null,
    @Json(name = "token_type") val tokenType: String? = null,
    @Json(name = "expires_in") val expiresIn: Long? = null,
    val user: SupabaseUser? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseAuthResponse(
    @Json(name = "access_token") val accessToken: String? = null,
    @Json(name = "refresh_token") val refreshToken: String? = null,
    @Json(name = "token_type") val tokenType: String? = null,
    @Json(name = "expires_in") val expiresIn: Long? = null,
    val user: SupabaseUser? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseProfileDto(
    val id: String,
    val email: String? = null,
    @Json(name = "full_name") val fullName: String? = null,
    val role: String? = null,
    @Json(name = "avatar_url") val avatarUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseCourseDto(
    val id: String,
    val title: String,
    val description: String? = null,
    val level: String? = null,
    val category: String? = null,
    @Json(name = "duration_hours") val durationHours: Int? = null,
    @Json(name = "is_published") val isPublished: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseLessonProgressDto(
    @Json(name = "lesson_id") val lessonId: String,
    @Json(name = "is_completed") val isCompleted: Boolean = false
)

@JsonClass(generateAdapter = true)
data class SupabaseMediaAssetDto(
    val id: String,
    @Json(name = "file_name") val fileName: String,
    @Json(name = "file_type") val fileType: String? = null,
    @Json(name = "file_size") val fileSize: String? = null,
    @Json(name = "storage_url") val storageUrl: String? = null,
    @Json(name = "processing_status") val processingStatus: String? = null,
    @Json(name = "ai_summary") val aiSummary: String? = null,
    @Json(name = "created_at") val createdAt: String? = null
)
