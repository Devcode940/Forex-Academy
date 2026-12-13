package com.example.data.remote

import android.util.Log
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.util.concurrent.TimeUnit

private const val TAG = "SupabaseRemote"

class SupabaseRemoteDataSource(
    private val config: SupabaseConfig = SupabaseConfig
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val moshi: Moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val jsonMedia = "application/json".toMediaType()

    private val authAdapter = moshi.adapter(SupabaseAuthResponse::class.java)
    private val authReqAdapter = moshi.adapter(SupabaseAuthRequest::class.java)
    private val profileAdapter = moshi.adapter(SupabaseProfileDto::class.java)
    private val profileListType = Types.newParameterizedType(List::class.java, SupabaseProfileDto::class.java)
    private val profileListAdapter = moshi.adapter<List<SupabaseProfileDto>>(profileListType)
    private val courseListType = Types.newParameterizedType(List::class.java, SupabaseCourseDto::class.java)
    private val courseListAdapter = moshi.adapter<List<SupabaseCourseDto>>(courseListType)
    private val mediaListType = Types.newParameterizedType(List::class.java, SupabaseMediaAssetDto::class.java)
    private val mediaListAdapter = moshi.adapter<List<SupabaseMediaAssetDto>>(mediaListType)
    private val mapType = Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
    private val objectMapAdapter = moshi.adapter<Map<String, Any>>(mapType)
    private val rowListType = Types.newParameterizedType(List::class.java, Map::class.java)
    private val rowListAdapter = moshi.adapter<List<Map<String, Any>>>(rowListType)
    private val stringAdapter = moshi.adapter(String::class.java)

    fun isConfigured(): Boolean = config.isConfigured

    init {
        // Make "remote sync disabled" observable instead of silent. A missing
        // BuildConfig value used to degrade this class to local-first mode with
        // no diagnostic anywhere in logcat.
        config.disabledReason?.let { reason ->
            Log.w(TAG, "Remote backend disabled: $reason")
        }
    }

    suspend fun signIn(email: String, password: String): Result<SupabaseAuthResponse> = withContext(Dispatchers.IO) {
        runCatching {
            requireConfigured()
            val body = authReqAdapter.toJson(SupabaseAuthRequest(email = email.trim(), password = password))
                .toRequestBody(jsonMedia)
            val req = Request.Builder()
                .url("${config.url}/auth/v1/token?grant_type=password")
                .post(body)
                .header("apikey", config.anonKey)
                .header("Content-Type", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error(parseError(raw, "Sign-in failed (${resp.code})"))
                authAdapter.fromJson(raw) ?: error("Empty auth response")
            }
        }
    }

    suspend fun signUp(email: String, password: String): Result<SupabaseAuthResponse> = withContext(Dispatchers.IO) {
        runCatching {
            requireConfigured()
            val body = authReqAdapter.toJson(SupabaseAuthRequest(email = email.trim(), password = password))
                .toRequestBody(jsonMedia)
            val req = Request.Builder()
                .url("${config.url}/auth/v1/signup")
                .post(body)
                .header("apikey", config.anonKey)
                .header("Content-Type", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error(parseError(raw, "Sign-up failed (${resp.code})"))
                authAdapter.fromJson(raw) ?: error("Empty auth response")
            }
        }
    }

    suspend fun fetchProfile(accessToken: String, userId: String): Result<SupabaseProfileDto?> = withContext(Dispatchers.IO) {
        runCatching {
            requireConfigured()
            val req = Request.Builder()
                .url("${config.url}/rest/v1/profiles?id=eq.${encode(userId)}&select=id,email,full_name,role,avatar_url&limit=1")
                .get()
                .header("apikey", config.anonKey)
                .header("Authorization", "Bearer $accessToken")
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error(parseError(raw, "Profile lookup failed (${resp.code})"))
                val list = profileListAdapter.fromJson(raw).orEmpty()
                list.firstOrNull()
            }
        }
    }

    suspend fun fetchPublishedCourses(accessToken: String? = null): Result<List<SupabaseCourseDto>> = withContext(Dispatchers.IO) {
        runCatching {
            requireConfigured()
            val builder = Request.Builder()
                .url("${config.url}/rest/v1/courses?is_published=eq.true&select=id,title,description,level,category,duration_hours,is_published&order=created_at.desc")
                .get()
                .header("apikey", config.anonKey)
                .header("Accept", "application/json")
            if (!accessToken.isNullOrBlank()) {
                builder.header("Authorization", "Bearer $accessToken")
            }
            client.newCall(builder.build()).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error(parseError(raw, "Courses fetch failed (${resp.code})"))
                courseListAdapter.fromJson(raw).orEmpty()
            }
        }
    }

    /**
     * Refresh an expired access token using the stored refresh token.
     * Supabase rotates refresh tokens, so the returned pair must replace the
     * previous one immediately.
     */
    suspend fun refreshSession(refreshToken: String): Result<SupabaseAuthResponse> = withContext(Dispatchers.IO) {
        runCatching {
            requireConfigured()
            val body = "{\"refresh_token\":${stringAdapter.toJson(refreshToken)}}".toRequestBody(jsonMedia)
            val req = Request.Builder()
                .url("${config.url}/auth/v1/token?grant_type=refresh_token")
                .post(body)
                .header("apikey", config.anonKey)
                .header("Content-Type", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error(parseError(raw, "Session refresh failed (${resp.code})"))
                authAdapter.fromJson(raw) ?: error("Empty refresh response")
            }
        }
    }

    /**
     * Upload an educational asset to the `course-media` bucket and register it
     * in `media_assets`. Both steps use the caller's access token so Storage
     * policies and RLS evaluate the real user; nothing is written with elevated
     * privileges.
     *
     * @param sourceUri content:// URI returned by the Storage Access Framework.
     * @return the created media_assets row id.
     */
    suspend fun uploadMediaAsset(
        context: android.content.Context,
        sourceUri: android.net.Uri,
        fileName: String,
        mimeType: String,
        fileSizeLabel: String,
        accessToken: String,
        userId: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            requireConfigured()
            val resolver = context.contentResolver
            val tempFile = File.createTempFile("upload_", ".tmp", context.cacheDir)
            try {
                resolver.openInputStream(sourceUri)?.use { input ->
                    tempFile.outputStream().use { output -> input.copyTo(output) }
                } ?: error("Could not read the selected file.")

                if (tempFile.length() <= 0L) error("Selected file is empty.")

                val ext = fileName.substringAfterLast('.', "").lowercase()
                val objectPath = "$userId/${System.currentTimeMillis()}-${java.util.UUID.randomUUID()}.$ext"
                val requestBody = tempFile.asRequestBody(mimeType.toMediaTypeOrNull())

                val uploadReq = Request.Builder()
                    .url("${config.url}/storage/v1/object/course-media/$objectPath")
                    .post(requestBody)
                    .header("apikey", config.anonKey)
                    .header("Authorization", "Bearer $accessToken")
                    .header("x-upsert", "false")
                    .header("cache-control", "max-age=3600")
                    .build()

                client.newCall(uploadReq).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) error(parseError(raw, "Upload failed (${resp.code})"))
                }

                // Insert the catalogue row. RLS requires uploader_id = auth.uid().
                val payload = objectMapAdapter.toJson(
                    mapOf(
                        "file_name" to fileName,
                        "file_type" to mimeType.substringBefore('/').ifBlank { "application" },
                        "file_size" to fileSizeLabel,
                        "storage_url" to objectPath,
                        "uploader_id" to userId,
                        "processing_status" to "Uploaded"
                    )
                )
                val rowReq = Request.Builder()
                    .url("${config.url}/rest/v1/media_assets?select=id")
                    .post(payload.toRequestBody(jsonMedia))
                    .header("apikey", config.anonKey)
                    .header("Authorization", "Bearer $accessToken")
                    .header("Content-Type", "application/json")
                    .header("Prefer", "return=representation")
                    .build()

                client.newCall(rowReq).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        // Roll back the orphaned object so Storage and the catalogue stay consistent.
                        deleteStorageObject(objectPath, accessToken)
                        error(parseError(raw, "Could not register media asset (${resp.code})"))
                    }
                    val rows = rowListAdapter.fromJson(raw).orEmpty()
                    rows.firstOrNull()?.get("id")?.toString()
                        ?: error("Media asset was created but no id was returned.")
                }
            } finally {
                tempFile.delete()
            }
        }
    }

    /** Best-effort removal of a storage object, used to undo a partial upload. */
    suspend fun deleteStorageObject(objectPath: String, accessToken: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            requireConfigured()
            val payload = objectMapAdapter.toJson(mapOf("prefixes" to listOf(objectPath)))
            val req = Request.Builder()
                .url("${config.url}/storage/v1/object/course-media")
                .delete(payload.toRequestBody(jsonMedia))
                .header("apikey", config.anonKey)
                .header("Authorization", "Bearer $accessToken")
                .header("Content-Type", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val raw = resp.body?.string().orEmpty()
                    error(parseError(raw, "Delete failed (${resp.code})"))
                }
            }
        }
    }

    /** Resolve a storage object path into a short-lived signed URL. */
    suspend fun createSignedUrl(objectPath: String, accessToken: String, expiresInSeconds: Int = 3600): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            requireConfigured()
            val payload = objectMapAdapter.toJson(mapOf("expiresIn" to expiresInSeconds))
            val req = Request.Builder()
                .url("${config.url}/storage/v1/object/sign/course-media/$objectPath")
                .post(payload.toRequestBody(jsonMedia))
                .header("apikey", config.anonKey)
                .header("Authorization", "Bearer $accessToken")
                .header("Content-Type", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error(parseError(raw, "Signed URL failed (${resp.code})"))
                val mapType = Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
                val map = moshi.adapter<Map<String, Any>>(mapType).fromJson(raw)
                val signed = map?.get("signedURL")?.toString() ?: error("No signed URL returned.")
                if (signed.startsWith("http")) signed else "${config.url}/storage/v1$signed"
            }
        }
    }

    /**
     * Update an existing media_assets row after AI analysis. The caller's JWT
     * is used so the RLS "Admins manage media" policy decides authorisation;
     * the client never asserts its own privilege.
     */
    suspend fun updateMediaAnalysis(
        assetId: String,
        summary: String,
        status: String,
        accessToken: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            requireConfigured()
            val payload = objectMapAdapter.toJson(
                mapOf("ai_summary" to summary, "processing_status" to status)
            )
            val req = Request.Builder()
                .url("${config.url}/rest/v1/media_assets?id=eq.${encode(assetId)}")
                .patch(payload.toRequestBody(jsonMedia))
                .header("apikey", config.anonKey)
                .header("Authorization", "Bearer $accessToken")
                .header("Content-Type", "application/json")
                .header("Prefer", "return=minimal")
                .build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error(parseError(raw, "Status update failed (${resp.code})"))
            }
        }
    }

    /** Read the media library (RLS: admins see all, uploaders see their own). */
    suspend fun fetchMediaAssets(accessToken: String): Result<List<SupabaseMediaAssetDto>> = withContext(Dispatchers.IO) {
        runCatching {
            requireConfigured()
            val req = Request.Builder()
                .url("${config.url}/rest/v1/media_assets?select=id,file_name,file_type,file_size,storage_url,processing_status,ai_summary,created_at&order=created_at.desc&limit=100")
                .get()
                .header("apikey", config.anonKey)
                .header("Authorization", "Bearer $accessToken")
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error(parseError(raw, "Media fetch failed (${resp.code})"))
                mediaListAdapter.fromJson(raw).orEmpty()
            }
        }
    }

    suspend fun signOut(accessToken: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            requireConfigured()
            val req = Request.Builder()
                .url("${config.url}/auth/v1/logout")
                .post("".toRequestBody(jsonMedia))
                .header("apikey", config.anonKey)
                .header("Authorization", "Bearer $accessToken")
                .header("Content-Type", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 401) {
                    val raw = resp.body?.string().orEmpty()
                    Log.w(TAG, "Supabase sign-out failed: ${resp.code} $raw")
                }
            }
            Unit
        }
    }

    private fun requireConfigured() {
        check(config.isConfigured) {
            "Supabase is not configured. Set SUPABASE_URL and SUPABASE_ANON_KEY in .env."
        }
    }

    private fun encode(value: String): String = java.net.URLEncoder.encode(value, Charsets.UTF_8.name())

    private fun parseError(raw: String, fallback: String): String {
        return runCatching {
            val mapType = Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
            val adapter = moshi.adapter<Map<String, Any>>(mapType)
            val map = adapter.fromJson(raw)
            val msg = (map?.get("msg") ?: map?.get("message") ?: map?.get("error_description") ?: map?.get("error"))?.toString()
            msg?.takeIf { it.isNotBlank() } ?: fallback
        }.getOrDefault(fallback)
    }
}
