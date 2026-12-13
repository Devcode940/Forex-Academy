package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "courses")
data class CourseEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val level: String,
    val category: String,
    val modulesCount: Int,
    val durationHours: Int,
    val progress: Float,
    val isEnrolled: Boolean,
    val imageUrl: String = ""
)

@Entity(
    tableName = "modules",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("courseId"), Index(value = ["courseId", "orderIndex"], unique = true)]
)
data class ModuleEntity(
    @PrimaryKey val id: String,
    val courseId: String,
    val title: String,
    val orderIndex: Int
)

@Entity(
    tableName = "lessons",
    foreignKeys = [
        ForeignKey(
            entity = ModuleEntity::class,
            parentColumns = ["id"],
            childColumns = ["moduleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("moduleId"), Index(value = ["moduleId", "orderIndex"], unique = true)]
)
data class LessonEntity(
    @PrimaryKey val id: String,
    val moduleId: String,
    val title: String,
    val durationMinutes: Int,
    val videoUrl: String,
    val contentText: String,
    val pdfResourceName: String,
    val isCompleted: Boolean,
    val learningObjectivesJson: String,
    val keyTerminologyJson: String,
    val orderIndex: Int
)

@Entity(tableName = "quiz_questions")
data class QuizQuestionEntity(
    @PrimaryKey val id: String,
    val lessonId: String?,
    val question: String,
    val optionsJson: String,
    val correctAnswerIndex: Int,
    val explanation: String
)

@Entity(tableName = "media_assets")
data class MediaAssetEntity(
    @PrimaryKey val id: String,
    val fileName: String,
    val fileType: String,
    val fileSize: String,
    val uploadDate: String,
    val processingStatus: String,
    val aiSummary: String,
    val sourceUri: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val sender: String,
    val text: String,
    val timestamp: Long,
    val sourcesJson: String
)

@Entity(tableName = "subscription_plans")
data class SubscriptionPlanEntity(
    @PrimaryKey val id: String,
    val name: String,
    val price: String,
    val interval: String,
    val featuresJson: String,
    val isPopular: Boolean
)

@Entity(tableName = "user_session")
data class UserSessionEntity(
    @PrimaryKey val id: Int = 1,
    val userId: String?,
    val displayName: String,
    val email: String?,
    val role: String,
    val isAuthenticated: Boolean,
    val activePlanId: String?
)
