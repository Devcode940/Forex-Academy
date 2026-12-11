package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ForexDao {

    // Courses
    @Query("SELECT * FROM courses ORDER BY title ASC")
    fun observeCourses(): Flow<List<CourseEntity>>

    @Query("SELECT * FROM courses")
    suspend fun getCourses(): List<CourseEntity>

    @Query("SELECT * FROM courses WHERE id = :id LIMIT 1")
    suspend fun getCourseById(id: String): CourseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCourses(items: List<CourseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCourse(item: CourseEntity)

    @Query("UPDATE courses SET progress = :progress, isEnrolled = :isEnrolled WHERE id = :courseId")
    suspend fun updateCourseProgress(courseId: String, progress: Float, isEnrolled: Boolean)

    @Query("SELECT COUNT(*) FROM courses")
    suspend fun countCourses(): Int

    // Modules
    @Query("SELECT * FROM modules ORDER BY courseId ASC, orderIndex ASC")
    fun observeModules(): Flow<List<ModuleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertModules(items: List<ModuleEntity>)

    // Lessons
    @Query("SELECT * FROM lessons ORDER BY moduleId ASC, orderIndex ASC")
    fun observeLessons(): Flow<List<LessonEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLessons(items: List<LessonEntity>)

    @Query("UPDATE lessons SET isCompleted = :completed WHERE id = :lessonId")
    suspend fun setLessonCompleted(lessonId: String, completed: Boolean)

    @Query("SELECT * FROM lessons WHERE moduleId = :moduleId ORDER BY orderIndex ASC")
    suspend fun getLessonsForModule(moduleId: String): List<LessonEntity>

    // Quiz
    @Query("SELECT * FROM quiz_questions ORDER BY id ASC")
    fun observeQuizQuestions(): Flow<List<QuizQuestionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuizQuestions(items: List<QuizQuestionEntity>)

    @Query("SELECT COUNT(*) FROM quiz_questions")
    suspend fun countQuizQuestions(): Int

    // Media assets
    @Query("SELECT * FROM media_assets ORDER BY createdAt DESC")
    fun observeMediaAssets(): Flow<List<MediaAssetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMediaAsset(item: MediaAssetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMediaAssets(items: List<MediaAssetEntity>)

    @Query("UPDATE media_assets SET processingStatus = :status, aiSummary = :summary WHERE id = :assetId")
    suspend fun updateMediaAssetStatus(assetId: String, status: String, summary: String)

    @Query("UPDATE media_assets SET processingStatus = :status WHERE id = :assetId")
    suspend fun updateMediaAssetStatusOnly(assetId: String, status: String)

    @Query("SELECT COUNT(*) FROM media_assets")
    suspend fun countMediaAssets(): Int

    // Chat
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun observeChatMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages WHERE id NOT IN (SELECT id FROM chat_messages ORDER BY timestamp DESC LIMIT :keep)")
    suspend fun trimChatMessages(keep: Int)

    @Query("SELECT COUNT(*) FROM chat_messages")
    suspend fun countChatMessages(): Int

    // Subscription plans
    @Query("SELECT * FROM subscription_plans ORDER BY id ASC")
    fun observeSubscriptionPlans(): Flow<List<SubscriptionPlanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubscriptionPlans(items: List<SubscriptionPlanEntity>)

    @Query("SELECT COUNT(*) FROM subscription_plans")
    suspend fun countSubscriptionPlans(): Int

    // Session
    @Query("SELECT * FROM user_session WHERE id = 1 LIMIT 1")
    fun observeSession(): Flow<UserSessionEntity?>

    @Query("SELECT * FROM user_session WHERE id = 1 LIMIT 1")
    suspend fun getSession(): UserSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: UserSessionEntity)
}
