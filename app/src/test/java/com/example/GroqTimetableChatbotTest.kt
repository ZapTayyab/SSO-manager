package com.example

import com.example.data.ai.GroqTimetableChatbotRepository
import com.example.domain.ChatActionType
import com.example.domain.ChatbotResult
import com.example.domain.FacultyMember
import com.example.domain.OptimizationGoal
import com.example.domain.Semester
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GroqTimetableChatbotTest {

    private val sampleFaculty = FacultyMember(
        id = "fac_1",
        ssoId = "evance",
        fullName = "Dr. Eleanor Vance",
        email = "evance@university.edu",
        department = "Computer Science",
        academicTitle = "Associate Professor",
        maxWeeklyHours = 12,
        preferredStartHour = 9,
        preferredEndHour = 17,
        avoidBackToBackBuildings = true,
        preferMorningLectures = true
    )

    private val sampleSemester = Semester(
        id = "sem_2026_fa",
        name = "Fall 2026",
        code = "FA26",
        status = "ACTIVE",
        dateRangeLabel = "Sep – Dec 2026",
        totalWeeks = 15,
        sortOrder = 1
    )

    @Test
    fun `placeholder or blank api key reports not configured and returns MissingApiKey`() = runBlocking {
        val repoPlaceholder = GroqTimetableChatbotRepository(apiKeyProvider = { "MY_GROQ_API_KEY" })
        assertFalse(repoPlaceholder.isConfigured())

        val result = repoPlaceholder.sendInstruction(
            userInstruction = "Remove all clashes",
            conversationHistory = emptyList(),
            faculty = sampleFaculty,
            semester = sampleSemester,
            facultySessions = emptyList(),
            allSemesterSessions = emptyList(),
            conflicts = emptyList()
        )
        assertEquals(ChatbotResult.MissingApiKey, result)

        val repoConfigured = GroqTimetableChatbotRepository(apiKeyProvider = { "gsk_test_example" })
        assertTrue(repoConfigured.isConfigured())
    }

    @Test
    fun `parses REPLACE_TIMETABLE json plan with sessions accurately`() {
        val raw = """
            ```json
            {
              "reply": "Created a conflict-free 2-course starter timetable.",
              "action": "REPLACE_TIMETABLE",
              "summaryTitle": "Created Starter Timetable",
              "optimizationGoal": "BALANCE_WORKLOAD",
              "sessions": [
                {
                  "courseCode": "cs-320",
                  "courseTitle": "Machine Learning",
                  "section": "Sec A",
                  "sessionType": "LECTURE",
                  "dayOfWeek": 1,
                  "startMinuteOfDay": 570,
                  "durationMinutes": 90,
                  "roomCode": "Turing 204",
                  "enrolledStudents": 48,
                  "isLocked": false
                },
                {
                  "courseCode": "CS-410",
                  "courseTitle": "Deep Learning Lab",
                  "sessionType": "LAB",
                  "dayOfWeek": 3,
                  "startTime": "2:00 PM",
                  "durationMinutes": 120,
                  "roomCode": "Ada Lab 104",
                  "enrolledStudents": 30
                }
              ]
            }
            ```
        """.trimIndent()

        val plan = GroqTimetableChatbotRepository.parseGroqResponseJson(raw)
        assertNotNull(plan)
        plan!!
        assertEquals(ChatActionType.REPLACE_TIMETABLE, plan.action)
        assertEquals(OptimizationGoal.BALANCE_WORKLOAD, plan.optimizationGoal)
        assertEquals("Created Starter Timetable", plan.summaryTitle)
        assertEquals(2, plan.sessions.size)

        val first = plan.sessions[0]
        assertEquals("CS-320", first.courseCode)
        assertEquals("Engineering West", first.building)
        assertEquals(570, first.startMinuteOfDay)

        val second = plan.sessions[1]
        assertEquals("CS-410", second.courseCode)
        assertEquals("Science Commons", second.building)
        assertEquals(14 * 60, second.startMinuteOfDay)
        assertEquals("LAB", second.sessionType)
    }

    @Test
    fun `parses AUTO_RESOLVE_CONFLICTS json plan`() {
        val raw = """
            {
              "reply": "I have resolved all overlapping classes and double-booked rooms.",
              "action": "AUTO_RESOLVE_CONFLICTS",
              "summaryTitle": "Removed All Clashes",
              "optimizationGoal": "MINIMIZE_CONFLICTS",
              "sessions": []
            }
        """.trimIndent()

        val plan = GroqTimetableChatbotRepository.parseGroqResponseJson(raw)
        assertNotNull(plan)
        assertEquals(ChatActionType.AUTO_RESOLVE_CONFLICTS, plan?.action)
        assertEquals(OptimizationGoal.MINIMIZE_CONFLICTS, plan?.optimizationGoal)
        assertEquals("Removed All Clashes", plan?.summaryTitle)
    }

    @Test
    fun `builds valid OpenAI-compatible Groq payload with json_object format`() {
        val payload = GroqTimetableChatbotRepository.buildRequestPayload(
            modelId = GroqTimetableChatbotRepository.DEFAULT_GROQ_MODEL,
            userInstruction = "Remove all clashes",
            conversationHistory = emptyList(),
            faculty = sampleFaculty,
            semester = sampleSemester,
            facultySessions = emptyList(),
            allSemesterSessions = emptyList(),
            conflicts = emptyList()
        )
        assertEquals("llama-3.3-70b-versatile", payload.getString("model"))
        assertEquals("json_object", payload.getJSONObject("response_format").getString("type"))
        val messages = payload.getJSONArray("messages")
        assertEquals(2, messages.length())
        assertEquals("system", messages.getJSONObject(0).getString("role"))
        assertEquals("user", messages.getJSONObject(1).getString("role"))
        assertEquals("Remove all clashes", messages.getJSONObject(1).getString("content"))
    }
}
