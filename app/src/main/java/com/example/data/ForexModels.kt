package com.example.data

data class Course(
    val id: String,
    val title: String,
    val description: String,
    val level: String, // Beginner, Intermediate, Advanced
    val category: String,
    val modulesCount: Int,
    val durationHours: Int,
    val progress: Float, // 0.0 to 1.0
    val isEnrolled: Boolean,
    val imageUrl: String = ""
)

data class Module(
    val id: String,
    val courseId: String,
    val title: String,
    val orderIndex: Int,
    val lessons: List<Lesson>
)

data class Lesson(
    val id: String,
    val moduleId: String,
    val title: String,
    val durationMinutes: Int,
    val videoUrl: String,
    val contentText: String,
    val pdfResourceName: String,
    val isCompleted: Boolean,
    val learningObjectives: List<String>,
    val keyTerminology: Map<String, String>
)

data class QuizQuestion(
    val id: String,
    val question: String,
    val options: List<String>,
    val correctAnswerIndex: Int,
    val explanation: String
)

data class MediaAsset(
    val id: String,
    val fileName: String,
    val fileType: String, // Video, PDF, Image, Strategy
    val fileSize: String,
    val uploadDate: String,
    val processingStatus: String, // Uploaded, Processing, Analysis Completed, Approved, Published
    val aiSummary: String,
    val sourceUri: String = ""
)

data class SubscriptionPlan(
    val id: String,
    val name: String,
    val price: String,
    val interval: String, // Monthly, Annually
    val features: List<String>,
    val isPopular: Boolean = false
)

data class ChatMessage(
    val id: String,
    val sender: String, // "user" or "tutor"
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val sources: List<String> = emptyList()
)

enum class UserRole {
    STUDENT,
    ADMIN,
    SUPER_ADMIN;

    val canAccessAdminCms: Boolean
        get() = this == ADMIN || this == SUPER_ADMIN
}

data class UserSession(
    val userId: String? = null,
    val displayName: String = "Guest",
    val email: String? = null,
    val role: UserRole = UserRole.STUDENT,
    val isAuthenticated: Boolean = false,
    val activePlanId: String? = null
)
