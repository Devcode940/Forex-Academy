package com.example.data.local

import com.example.data.ChatMessage
import com.example.data.Course
import com.example.data.Lesson
import com.example.data.MediaAsset
import com.example.data.Module
import com.example.data.QuizQuestion
import com.example.data.SubscriptionPlan
import com.example.data.UserRole
import com.example.data.UserSession
import org.json.JSONArray
import org.json.JSONObject

fun CourseEntity.toDomain(): Course = Course(
    id = id,
    title = title,
    description = description,
    level = level,
    category = category,
    modulesCount = modulesCount,
    durationHours = durationHours,
    progress = progress,
    isEnrolled = isEnrolled,
    imageUrl = imageUrl
)

fun Course.toEntity(): CourseEntity = CourseEntity(
    id = id,
    title = title,
    description = description,
    level = level,
    category = category,
    modulesCount = modulesCount,
    durationHours = durationHours,
    progress = progress,
    isEnrolled = isEnrolled,
    imageUrl = imageUrl
)

fun ModuleEntity.toDomain(lessons: List<Lesson>): Module = Module(
    id = id,
    courseId = courseId,
    title = title,
    orderIndex = orderIndex,
    lessons = lessons
)

fun Module.toEntity(): ModuleEntity = ModuleEntity(
    id = id,
    courseId = courseId,
    title = title,
    orderIndex = orderIndex
)

fun LessonEntity.toDomain(): Lesson = Lesson(
    id = id,
    moduleId = moduleId,
    title = title,
    durationMinutes = durationMinutes,
    videoUrl = videoUrl,
    contentText = contentText,
    pdfResourceName = pdfResourceName,
    isCompleted = isCompleted,
    learningObjectives = jsonToStringList(learningObjectivesJson),
    keyTerminology = jsonToStringMap(keyTerminologyJson)
)

fun Lesson.toEntity(orderIndex: Int): LessonEntity = LessonEntity(
    id = id,
    moduleId = moduleId,
    title = title,
    durationMinutes = durationMinutes,
    videoUrl = videoUrl,
    contentText = contentText,
    pdfResourceName = pdfResourceName,
    isCompleted = isCompleted,
    learningObjectivesJson = stringListToJson(learningObjectives),
    keyTerminologyJson = stringMapToJson(keyTerminology),
    orderIndex = orderIndex
)

fun QuizQuestionEntity.toDomain(): QuizQuestion = QuizQuestion(
    id = id,
    question = question,
    options = jsonToStringList(optionsJson),
    correctAnswerIndex = correctAnswerIndex,
    explanation = explanation
)

fun QuizQuestion.toEntity(lessonId: String? = null): QuizQuestionEntity = QuizQuestionEntity(
    id = id,
    lessonId = lessonId,
    question = question,
    optionsJson = stringListToJson(options),
    correctAnswerIndex = correctAnswerIndex,
    explanation = explanation
)

fun MediaAssetEntity.toDomain(): MediaAsset = MediaAsset(
    id = id,
    fileName = fileName,
    fileType = fileType,
    fileSize = fileSize,
    uploadDate = uploadDate,
    processingStatus = processingStatus,
    aiSummary = aiSummary,
    sourceUri = sourceUri
)

fun MediaAsset.toEntity(createdAt: Long = System.currentTimeMillis()): MediaAssetEntity = MediaAssetEntity(
    id = id,
    fileName = fileName,
    fileType = fileType,
    fileSize = fileSize,
    uploadDate = uploadDate,
    processingStatus = processingStatus,
    aiSummary = aiSummary,
    sourceUri = sourceUri,
    createdAt = createdAt
)

fun ChatMessageEntity.toDomain(): ChatMessage = ChatMessage(
    id = id,
    sender = sender,
    text = text,
    timestamp = timestamp,
    sources = jsonToStringList(sourcesJson)
)

fun ChatMessage.toEntity(): ChatMessageEntity = ChatMessageEntity(
    id = id,
    sender = sender,
    text = text,
    timestamp = timestamp,
    sourcesJson = stringListToJson(sources)
)

fun SubscriptionPlanEntity.toDomain(): SubscriptionPlan = SubscriptionPlan(
    id = id,
    name = name,
    price = price,
    interval = interval,
    features = jsonToStringList(featuresJson),
    isPopular = isPopular
)

fun SubscriptionPlan.toEntity(): SubscriptionPlanEntity = SubscriptionPlanEntity(
    id = id,
    name = name,
    price = price,
    interval = interval,
    featuresJson = stringListToJson(features),
    isPopular = isPopular
)

fun UserSessionEntity.toDomain(): UserSession = UserSession(
    userId = userId,
    displayName = displayName,
    email = email,
    role = runCatching { UserRole.valueOf(role) }.getOrDefault(UserRole.STUDENT),
    isAuthenticated = isAuthenticated,
    activePlanId = activePlanId
)

fun UserSession.toEntity(activePlanId: String? = this.activePlanId): UserSessionEntity = UserSessionEntity(
    id = 1,
    userId = userId,
    displayName = displayName,
    email = email,
    role = role.name,
    isAuthenticated = isAuthenticated,
    activePlanId = activePlanId
)

private fun stringListToJson(list: List<String>): String = JSONArray(list).toString()

private fun jsonToStringList(raw: String): List<String> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { i -> arr.optString(i) }
    }.getOrDefault(emptyList())
}

private fun stringMapToJson(map: Map<String, String>): String = JSONObject(map).toString()

private fun jsonToStringMap(raw: String): Map<String, String> {
    if (raw.isBlank()) return emptyMap()
    return runCatching {
        val obj = JSONObject(raw)
        val out = linkedMapOf<String, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            out[key] = obj.optString(key)
        }
        out
    }.getOrDefault(emptyMap())
}
