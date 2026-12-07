package com.example.domain

import androidx.compose.runtime.Immutable

enum class ChatRole {
    USER,
    ASSISTANT
}

enum class ChatActionType {
    NONE,
    REPLACE_TIMETABLE,
    UPSERT_SESSIONS,
    DELETE_SESSIONS,
    AUTO_RESOLVE_CONFLICTS;

    companion object {
        fun fromString(value: String?): ChatActionType =
            entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) } ?: NONE
    }
}

@Immutable
data class ChatAppliedChange(
    val actionType: ChatActionType,
    val summaryTitle: String,
    val affectedSessionCount: Int,
    val conflictsBefore: Int,
    val conflictsAfter: Int,
    val canUndo: Boolean = true
)

@Immutable
data class ChatMessage(
    val id: String,
    val role: ChatRole,
    val text: String,
    val timestampMillis: Long,
    val appliedChange: ChatAppliedChange? = null,
    val isError: Boolean = false
)

@Immutable
data class ParsedSessionDraft(
    val existingId: String?,
    val courseCode: String,
    val courseTitle: String,
    val section: String,
    val sessionType: String,
    val dayOfWeek: Int,
    val startMinuteOfDay: Int,
    val durationMinutes: Int,
    val roomCode: String,
    val building: String,
    val enrolledStudents: Int,
    val isLocked: Boolean,
    val teacherName: String? = null
)

@Immutable
data class ChatCommandPlan(
    val reply: String,
    val action: ChatActionType,
    val summaryTitle: String,
    val optimizationGoal: OptimizationGoal,
    val sessions: List<ParsedSessionDraft> = emptyList(),
    val deleteSessionIds: List<String> = emptyList()
)

sealed class ChatbotResult {
    data class Success(val plan: ChatCommandPlan) : ChatbotResult()
    data object MissingApiKey : ChatbotResult()
    data class Error(val message: String) : ChatbotResult()
}
