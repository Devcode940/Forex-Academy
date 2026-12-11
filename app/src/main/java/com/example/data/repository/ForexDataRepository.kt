package com.example.data.repository

import com.example.data.ChatMessage
import com.example.data.Course
import com.example.data.ForexRepository
import com.example.data.Lesson
import com.example.data.MediaAsset
import com.example.data.Module
import com.example.data.QuizQuestion
import com.example.data.SubscriptionPlan
import com.example.data.UserSession
import com.example.data.local.ForexDao
import com.example.data.local.CourseEntity
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.remote.SupabaseCourseDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/**
 * Local-first repository backed by Room.
 *
 * Bundled curriculum/media seed data is inserted only when the DB is empty.
 * User state (progress, chat, uploads, session) is persisted locally.
 * This keeps the app functional offline while providing a clear seam for
 * remote sync (Supabase/Firebase) later.
 */
class ForexDataRepository(private val dao: ForexDao) {

    fun observeCourses(): Flow<List<Course>> = dao.observeCourses().map { list -> list.map { it.toDomain() } }

    fun observeModules(): Flow<List<Module>> {
        return combine(dao.observeModules(), dao.observeLessons()) { modules, lessons ->
            val lessonsByModule = lessons.map { it.toDomain() }.groupBy { it.moduleId }
            modules.map { module ->
                module.toDomain(lessonsByModule[module.id].orEmpty())
            }
        }
    }

    fun observeQuizQuestions(): Flow<List<QuizQuestion>> = dao.observeQuizQuestions().map { list -> list.map { it.toDomain() } }

    fun observeMediaAssets(): Flow<List<MediaAsset>> = dao.observeMediaAssets().map { list -> list.map { it.toDomain() } }

    fun observeChatMessages(): Flow<List<ChatMessage>> = dao.observeChatMessages().map { list -> list.map { it.toDomain() } }

    fun observeSubscriptionPlans(): Flow<List<SubscriptionPlan>> = dao.observeSubscriptionPlans().map { list -> list.map { it.toDomain() } }

    fun observeSession(): Flow<UserSession> = dao.observeSession().map { it?.toDomain() ?: UserSession() }

    suspend fun ensureSeeded() {
        if (dao.countCourses() == 0) {
            dao.upsertCourses(ForexRepository.sampleCourses.map { it.toEntity() })
            dao.upsertModules(ForexRepository.sampleModules.map { it.toEntity() })
            val lessonEntities = ForexRepository.sampleModules.flatMap { module ->
                module.lessons.mapIndexed { index, lesson -> lesson.toEntity(orderIndex = index) }
            }
            dao.upsertLessons(lessonEntities)
        }

        if (dao.countQuizQuestions() == 0) {
            dao.upsertQuizQuestions(ForexRepository.sampleQuiz.map { it.toEntity() })
        }

        if (dao.countMediaAssets() == 0) {
            dao.upsertMediaAssets(ForexRepository.sampleMediaAssets.mapIndexed { idx, item ->
                item.toEntity(createdAt = System.currentTimeMillis() - (idx * 60_000L))
            })
        }

        if (dao.countSubscriptionPlans() == 0) {
            dao.upsertSubscriptionPlans(ForexRepository.subscriptionPlans.map { it.toEntity() })
        }

        if (dao.getSession() == null) {
            dao.upsertSession(UserSession().toEntity(activePlanId = null))
        }

        if (dao.countChatMessages() == 0) {
            dao.insertChatMessage(
                ChatMessage(
                    id = "msg_init",
                    sender = "tutor",
                    text = "Hello! I am your AI Forex Tutor powered by Forex Academy. Ask me anything about currency pairs, candlesticks, market structure, or risk management!"
                ).toEntity()
            )
        }
    }

    suspend fun markLessonCompletedAndSyncProgress(lessonId: String, modules: List<Module>) {
        dao.setLessonCompleted(lessonId, completed = true)
        val updatedModules = modules.map { mod ->
            mod.copy(lessons = mod.lessons.map { les -> if (les.id == lessonId) les.copy(isCompleted = true) else les })
        }
        val byCourse = updatedModules.groupBy { it.courseId }
        for ((courseId, courseModules) in byCourse) {
            val lessons = courseModules.flatMap { it.lessons }
            if (lessons.isEmpty()) continue
            val completed = lessons.count { it.isCompleted }
            val progress = completed.toFloat() / lessons.size.toFloat()
            dao.updateCourseProgress(courseId, progress = progress, isEnrolled = completed > 0)
        }
    }

    suspend fun addChatMessage(message: ChatMessage) {
        dao.insertChatMessage(message.toEntity())
        dao.trimChatMessages(keep = 200)
    }

    suspend fun saveSession(session: UserSession) {
        dao.upsertSession(session.toEntity())
    }

    suspend fun getSession(): UserSession? = dao.getSession()?.toDomain()

    suspend fun upsertMediaAsset(asset: MediaAsset) {
        dao.upsertMediaAsset(asset.toEntity(createdAt = System.currentTimeMillis()))
    }

    suspend fun updateMediaAssetStatus(assetId: String, status: String, summary: String) {
        dao.updateMediaAssetStatus(assetId, status, summary)
    }

    suspend fun approveMediaAsset(assetId: String) {
        dao.updateMediaAssetStatusOnly(assetId, "Published")
    }

    /**
     * Sync published courses from Supabase into local Room.
     * Preserves local progress/enrollment fields.
     */
    suspend fun syncPublishedCoursesFromRemote(dtos: List<SupabaseCourseDto>) {
        if (dtos.isEmpty()) return
        val existingById = dao.getCourses().associateBy { it.id }
        val entities = dtos.map { dto ->
            val existing = existingById[dto.id]
            CourseEntity(
                id = dto.id,
                title = dto.title,
                description = dto.description.orEmpty(),
                level = dto.level ?: "Beginner",
                category = dto.category ?: "General",
                modulesCount = existing?.modulesCount ?: 0,
                durationHours = dto.durationHours ?: 0,
                progress = existing?.progress ?: 0f,
                isEnrolled = existing?.isEnrolled ?: false,
                imageUrl = existing?.imageUrl ?: ""
            )
        }
        dao.upsertCourses(entities)
    }
}
