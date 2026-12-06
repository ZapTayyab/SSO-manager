package com.example.data.ai

import com.example.BuildConfig
import com.example.domain.ChatActionType
import com.example.domain.ChatCommandPlan
import com.example.domain.ChatMessage
import com.example.domain.ChatRole
import com.example.domain.ChatbotResult
import com.example.domain.CourseSession
import com.example.domain.FacultyMember
import com.example.domain.OptimizationGoal
import com.example.domain.ParsedSessionDraft
import com.example.domain.ScheduleConflict
import com.example.domain.Semester
import com.example.domain.SessionType
import com.example.domain.TimetableFormatters
import com.example.domain.repository.TimetableChatbotRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class GroqTimetableChatbotRepository(
    private val apiKeyProvider: () -> String = { BuildConfig.GROQ_API_KEY },
    private val endpointUrl: String = GROQ_CHAT_COMPLETIONS_URL,
    private val modelId: String = DEFAULT_GROQ_MODEL,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val httpClient: OkHttpClient = defaultClient()
) : TimetableChatbotRepository {

    override fun isConfigured(): Boolean {
        val key = apiKeyProvider().trim()
        return key.isNotEmpty() && !key.equals(PLACEHOLDER_KEY, ignoreCase = true)
    }

    override suspend fun sendInstruction(
        userInstruction: String,
        conversationHistory: List<ChatMessage>,
        faculty: FacultyMember,
        semester: Semester,
        facultySessions: List<CourseSession>,
        allSemesterSessions: List<CourseSession>,
        conflicts: List<ScheduleConflict>
    ): ChatbotResult = withContext(dispatcher) {
        val apiKey = apiKeyProvider().trim()
        if (apiKey.isEmpty() || apiKey.equals(PLACEHOLDER_KEY, ignoreCase = true)) {
            return@withContext ChatbotResult.MissingApiKey
        }

        val payload = buildRequestPayload(
            modelId = modelId,
            userInstruction = userInstruction,
            conversationHistory = conversationHistory,
            faculty = faculty,
            semester = semester,
            facultySessions = facultySessions,
            allSemesterSessions = allSemesterSessions,
            conflicts = conflicts
        )

        val request = Request.Builder()
            .url(endpointUrl)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        try {
            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val apiError = extractErrorMessage(rawBody)
                    val readable = when (response.code) {
                        401 -> "Groq API key was rejected (401). Please check GROQ_API_KEY in the Secrets panel in AI Studio."
                        429 -> "Groq API rate limit reached (429). Wait a few seconds and try again."
                        else -> "Groq API error (${response.code})${if (apiError.isNotBlank()) ": $apiError" else "."}"
                    }
                    return@withContext ChatbotResult.Error(readable)
                }

                val root = JSONObject(rawBody)
                val choices = root.optJSONArray("choices")
                val content = choices
                    ?.optJSONObject(0)
                    ?.optJSONObject("message")
                    ?.optString("content")
                    ?.trim()
                    .orEmpty()

                if (content.isBlank()) {
                    return@withContext ChatbotResult.Error("Groq returned an empty response. Please try rephrasing your instruction.")
                }

                val plan = parseGroqResponseJson(content)
                    ?: return@withContext ChatbotResult.Error("Could not parse the timetable action from Groq's reply. Please try again.")

                ChatbotResult.Success(plan)
            }
        } catch (e: IOException) {
            ChatbotResult.Error("Network error contacting Groq API: ${e.message ?: "check your internet connection"}.")
        } catch (e: Exception) {
            ChatbotResult.Error("Unexpected error while talking to Groq API: ${e.message ?: "unknown error"}.")
        }
    }

    companion object {
        const val GROQ_CHAT_COMPLETIONS_URL = "https://api.groq.com/openai/v1/chat/completions"
        const val DEFAULT_GROQ_MODEL = "llama-3.3-70b-versatile"
        const val PLACEHOLDER_KEY = "MY_GROQ_API_KEY"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        private val ROOM_TO_BUILDING = mapOf(
            "Turing 204" to "Engineering West",
            "Turing 301" to "Engineering West",
            "Ada Lab 102" to "Engineering West",
            "Ada Lab 104" to "Science Commons",
            "Euler 101" to "Science Commons",
            "Hub 215" to "Humanities Hall"
        )

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()

        internal fun buildRequestPayload(
            modelId: String,
            userInstruction: String,
            conversationHistory: List<ChatMessage>,
            faculty: FacultyMember,
            semester: Semester,
            facultySessions: List<CourseSession>,
            allSemesterSessions: List<CourseSession>,
            conflicts: List<ScheduleConflict>
        ): JSONObject {
            val systemPrompt = buildSystemPrompt(
                faculty = faculty,
                semester = semester,
                facultySessions = facultySessions,
                allSemesterSessions = allSemesterSessions,
                conflicts = conflicts
            )

            val messages = JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", systemPrompt))
                // Include recent non-error conversation turns for multi-turn refinement
                conversationHistory
                    .filterNot { it.isError }
                    .takeLast(8)
                    .forEach { msg ->
                        val roleStr = if (msg.role == ChatRole.USER) "user" else "assistant"
                        put(JSONObject().put("role", roleStr).put("content", msg.text))
                    }
                put(JSONObject().put("role", "user").put("content", userInstruction.trim()))
            }

            return JSONObject()
                .put("model", modelId)
                .put("temperature", 0.2)
                .put("max_tokens", 2048)
                .put("response_format", JSONObject().put("type", "json_object"))
                .put("messages", messages)
        }

        internal fun buildSystemPrompt(
            faculty: FacultyMember,
            semester: Semester,
            facultySessions: List<CourseSession>,
            allSemesterSessions: List<CourseSession>,
            conflicts: List<ScheduleConflict>
        ): String {
            val mySessionsText = if (facultySessions.isEmpty()) {
                "  (none scheduled yet)"
            } else {
                facultySessions.joinToString("\n") { s ->
                    "  - id=${s.id} | ${s.courseCode} (${s.courseTitle}) | ${s.section} | ${s.sessionType} | " +
                        "day=${s.dayOfWeek} (${TimetableFormatters.dayShort(s.dayOfWeek)}) | " +
                        "startMin=${s.startMinuteOfDay} (${TimetableFormatters.formatMinuteOfDay(s.startMinuteOfDay)}) | " +
                        "dur=${s.durationMinutes}m | room=${s.roomCode} (${s.building}) | " +
                        "enrolled=${s.enrolledStudents} | locked=${s.isLocked}"
                }
            }

            val otherBookings = allSemesterSessions.filter { it.facultyId != faculty.id }
            val otherRoomsText = if (otherBookings.isEmpty()) {
                "  (none)"
            } else {
                otherBookings.joinToString("\n") { s ->
                    "  - ${TimetableFormatters.dayShort(s.dayOfWeek)} (day=${s.dayOfWeek}) " +
                        "startMin=${s.startMinuteOfDay}-${s.endMinuteOfDay()} | room=${s.roomCode} (${s.building}) | ${s.courseCode}"
                }
            }

            val conflictsText = if (conflicts.isEmpty()) {
                "  (zero conflicts detected)"
            } else {
                conflicts.joinToString("\n") { c ->
                    "  - [${c.type.name}] ${c.title}: ${c.description} (primaryId=${c.primarySessionId}, secondaryId=${c.secondarySessionId ?: "none"})"
                }
            }

            return """
You are the Institutional SSO Timetable Copilot for ${faculty.fullName} (${faculty.academicTitle}, ${faculty.department}).
You MUST respond with ONLY a single valid JSON object (no markdown fences, no commentary outside JSON).

ACTIVE CONTEXT:
- Semester: ${semester.name} (id=${semester.id}, status=${semester.status})
- Preferences: maxWeeklyHours=${faculty.maxWeeklyHours}h, preferredWindow=${faculty.preferredStartHour}:00-${faculty.preferredEndHour}:00, avoidBackToBackBuildings=${faculty.avoidBackToBackBuildings}, preferMorningLectures=${faculty.preferMorningLectures}
- Available campus rooms & buildings:
  Turing 204 (Engineering West), Turing 301 (Engineering West), Ada Lab 102 (Engineering West),
  Ada Lab 104 (Science Commons), Euler 101 (Science Commons), Hub 215 (Humanities Hall)

CURRENT FACULTY TIMETABLE:
$mySessionsText

OTHER FACULTY ROOM BOOKINGS (NEVER double-book these room+time slots):
$otherRoomsText

ACTIVE DETECTED CONFLICTS:
$conflictsText

JSON RESPONSE SCHEMA:
{
  "reply": "Clear, concise plain-text explanation of the answer or changes applied (no markdown asterisks).",
  "action": "NONE | REPLACE_TIMETABLE | UPSERT_SESSIONS | DELETE_SESSIONS | AUTO_RESOLVE_CONFLICTS",
  "summaryTitle": "Short title for the change badge, e.g. 'Created 5-Course Timetable' or 'Removed All Clashes'",
  "optimizationGoal": "MINIMIZE_CONFLICTS | BALANCE_WORKLOAD | MORNING_PRIORITY",
  "sessions": [
    {
      "id": "optional existing session id when modifying an existing session",
      "courseCode": "CS-320",
      "courseTitle": "Machine Learning",
      "section": "Sec A",
      "sessionType": "LECTURE | LAB | SEMINAR | OFFICE_HOURS",
      "dayOfWeek": 1,
      "startMinuteOfDay": 570,
      "durationMinutes": 90,
      "roomCode": "Turing 204",
      "building": "Engineering West",
      "enrolledStudents": 45,
      "isLocked": false
    }
  ],
  "deleteSessionIds": ["optional existing session ids to delete"]
}

RULES:
1. dayOfWeek MUST be an integer: 1=Monday, 2=Tuesday, 3=Wednesday, 4=Thursday, 5=Friday.
2. startMinuteOfDay is minutes since midnight (e.g., 8:30 AM = 510, 9:00 AM = 540, 9:30 AM = 570, 10:30 AM = 630, 11:30 AM = 690, 1:00 PM = 780, 2:00 PM = 840, 3:30 PM = 930).
3. durationMinutes is typically 60, 90, or 120.
4. When asked to CREATE / BUILD / GENERATE a new full timetable, use "action": "REPLACE_TIMETABLE" and output the complete conflict-free list in "sessions". Never overlap two sessions on the same day or book an occupied room.
5. When asked to REMOVE CLASHES / FIX CONFLICTS / RESOLVE OVERLAPS in the current timetable, use "action": "AUTO_RESOLVE_CONFLICTS" (and set "optimizationGoal" appropriately). You may also optionally keep "sessions" empty so the deterministic conflict engine cleanly resolves all unlocked clashes while preserving locked sessions.
6. When asked to ADD, MOVE, or EDIT specific classes, use "action": "UPSERT_SESSIONS" with only the new/updated sessions (include the existing "id" when moving/editing an existing session).
7. When asked to REMOVE or DELETE specific classes, use "action": "DELETE_SESSIONS" with their exact existing "id" values in "deleteSessionIds".
8. When asked a question that needs no timetable changes, use "action": "NONE".
            """.trimIndent()
        }

        internal fun parseGroqResponseJson(rawContent: String): ChatCommandPlan? {
            val cleaned = stripMarkdownFences(rawContent)
            val json = try {
                JSONObject(cleaned)
            } catch (_: Exception) {
                // Attempt extracting the first JSON object block if wrapped in prose
                val start = cleaned.indexOf('{')
                val end = cleaned.lastIndexOf('}')
                if (start >= 0 && end > start) {
                    try {
                        JSONObject(cleaned.substring(start, end + 1))
                    } catch (_: Exception) {
                        return null
                    }
                } else {
                    return null
                }
            }

            val reply = json.optString("reply").trim()
                .ifBlank { "I processed your timetable instruction." }
            val action = ChatActionType.fromString(json.optString("action"))
            val summaryTitle = json.optString("summaryTitle").trim()
                .ifBlank {
                    when (action) {
                        ChatActionType.REPLACE_TIMETABLE -> "Created AI Timetable"
                        ChatActionType.UPSERT_SESSIONS -> "Updated Timetable Sessions"
                        ChatActionType.DELETE_SESSIONS -> "Removed Sessions"
                        ChatActionType.AUTO_RESOLVE_CONFLICTS -> "Resolved Schedule Clashes"
                        ChatActionType.NONE -> ""
                    }
                }
            val goalStr = json.optString("optimizationGoal").trim()
            val goal = OptimizationGoal.entries.firstOrNull {
                it.name.equals(goalStr, ignoreCase = true)
            } ?: OptimizationGoal.MINIMIZE_CONFLICTS

            val parsedSessions = mutableListOf<ParsedSessionDraft>()
            val sessionsArray = json.optJSONArray("sessions")
            if (sessionsArray != null) {
                for (i in 0 until sessionsArray.length()) {
                    val obj = sessionsArray.optJSONObject(i) ?: continue
                    val code = obj.optString("courseCode").trim().uppercase()
                    val title = obj.optString("courseTitle").trim()
                    if (code.isBlank() && title.isBlank()) continue

                    val room = obj.optString("roomCode").trim().ifBlank { "Turing 204" }
                    val building = obj.optString("building").trim()
                        .ifBlank { ROOM_TO_BUILDING[room] ?: "Engineering West" }
                    val rawId = obj.optString("id").trim().takeIf {
                        it.isNotBlank() && !it.equals("null", ignoreCase = true)
                    }
                    val startMin = parseStartMinute(obj)
                    val duration = obj.optInt("durationMinutes", 90).coerceIn(30, 240)
                    val day = obj.optInt("dayOfWeek", 1).coerceIn(1, 5)
                    val type = SessionType.fromString(obj.optString("sessionType", "LECTURE")).name

                    parsedSessions += ParsedSessionDraft(
                        existingId = rawId,
                        courseCode = code.ifBlank { "CS-101" },
                        courseTitle = title.ifBlank { code.ifBlank { "Scheduled Course" } },
                        section = obj.optString("section").trim().ifBlank { "Sec A" },
                        sessionType = type,
                        dayOfWeek = day,
                        startMinuteOfDay = startMin,
                        durationMinutes = duration,
                        roomCode = room,
                        building = building,
                        enrolledStudents = obj.optInt("enrolledStudents", 40).coerceIn(1, 300),
                        isLocked = obj.optBoolean("isLocked", false)
                    )
                }
            }

            val deleteIds = mutableListOf<String>()
            val deleteArray = json.optJSONArray("deleteSessionIds")
            if (deleteArray != null) {
                for (i in 0 until deleteArray.length()) {
                    val id = deleteArray.optString(i).trim()
                    if (id.isNotBlank() && !id.equals("null", ignoreCase = true)) {
                        deleteIds += id
                    }
                }
            }

            return ChatCommandPlan(
                reply = reply,
                action = action,
                summaryTitle = summaryTitle,
                optimizationGoal = goal,
                sessions = parsedSessions,
                deleteSessionIds = deleteIds
            )
        }

        private fun parseStartMinute(obj: JSONObject): Int {
            val raw = obj.optInt("startMinuteOfDay", -1)
            if (raw in 0..1439) {
                return raw.coerceIn(7 * 60, 20 * 60)
            }
            val startStr = obj.optString("startTime").trim()
            val match = Regex("""(\d{1,2}):(\d{2})""").find(startStr)
            if (match != null) {
                var hour = match.groupValues[1].toIntOrNull() ?: 9
                val min = match.groupValues[2].toIntOrNull() ?: 0
                if (startStr.contains("PM", ignoreCase = true) && hour < 12) hour += 12
                if (startStr.contains("AM", ignoreCase = true) && hour == 12) hour = 0
                return (hour * 60 + min).coerceIn(7 * 60, 20 * 60)
            }
            return 9 * 60 + 30
        }

        private fun stripMarkdownFences(text: String): String {
            var trimmed = text.trim()
            if (trimmed.startsWith("```")) {
                val firstNewline = trimmed.indexOf('\n')
                if (firstNewline > 0) {
                    trimmed = trimmed.substring(firstNewline + 1)
                }
                if (trimmed.endsWith("```")) {
                    trimmed = trimmed.dropLast(3)
                }
            }
            return trimmed.trim()
        }

        private fun extractErrorMessage(rawBody: String): String {
            return try {
                JSONObject(rawBody).optJSONObject("error")?.optString("message").orEmpty().trim()
            } catch (_: Exception) {
                ""
            }
        }
    }
}
