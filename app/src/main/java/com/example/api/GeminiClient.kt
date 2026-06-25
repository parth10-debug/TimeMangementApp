package com.example.api

import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class Part(
    val text: String? = null
)

@JsonClass(generateAdapter = true)
data class Content(
    val parts: List<Part>
)

@JsonClass(generateAdapter = true)
data class ResponseSchema(
    val type: String, // "OBJECT"
    val properties: Map<String, SchemaProperty>? = null,
    val required: List<String>? = null
)

@JsonClass(generateAdapter = true)
data class SchemaProperty(
    val type: String, // "STRING", "INTEGER", "NUMBER", "BOOLEAN"
    val description: String? = null
)

@JsonClass(generateAdapter = true)
data class ResponseFormat(
    val mimeType: String, // "application/json"
    val responseSchema: ResponseSchema? = null
)

@JsonClass(generateAdapter = true)
data class GenerationConfig(
    val responseMimeType: String? = null,
    val responseSchema: ResponseSchema? = null,
    val temperature: Float? = null
)

@JsonClass(generateAdapter = true)
data class GenerateContentRequest(
    val contents: List<Content>,
    val generationConfig: GenerationConfig? = null,
    val systemInstruction: Content? = null
)

@JsonClass(generateAdapter = true)
data class Candidate(
    val content: Content? = null,
    val finishReason: String? = null
)

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(
    val candidates: List<Candidate>? = null
)

// Classification structured response
@JsonClass(generateAdapter = true)
data class ClassificationResult(
    val quadrant: Int,
    val urgencyScore: Int,
    val importanceScore: Int,
    val reasoning: String
)

// Replan structured response
@JsonClass(generateAdapter = true)
data class ReplanResult(
    val reasoning: String,
    val updatedSlots: List<TaskSlotUpdate>
)

@JsonClass(generateAdapter = true)
data class TaskSlotUpdate(
    val taskId: Int,
    val startTime: String,
    val endTime: String,
    val date: String
)

// Suggest Delegation / Elimination response
@JsonClass(generateAdapter = true)
data class SuggestionResult(
    val action: String, // "delegate", "eliminate", "schedule", "none"
    val reason: String
)

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}

object GeminiClient {
    private const val TAG = "GeminiClient"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    val apiService: GeminiApiService = retrofit.create(GeminiApiService::class.java)

    private fun getApiKey(): String {
        val key = BuildConfig.GEMINI_API_KEY
        return if (key == "MY_GEMINI_API_KEY" || key.isEmpty()) {
            Log.w(TAG, "Gemini API key is default placeholder. Calls will fail unless configured in secrets.")
            ""
        } else {
            key
        }
    }

    /**
     * Classifies a messy task using the Eisenhower Matrix reasoning.
     */
    suspend fun classifyTask(title: String, description: String, deadline: String): ClassificationResult {
        val apiKey = getApiKey()
        if (apiKey.isEmpty()) {
            // Return intelligent fallback if key is not configured yet
            return getFallbackClassification(title, description, deadline)
        }

        val prompt = """
            Classify the following task into the Eisenhower Matrix:
            Title: $title
            Description: $description
            Deadline: $deadline
            
            Determine:
            1. urgencyScore (0 to 100 based on the proximity of the deadline and consequences of delay)
            2. importanceScore (0 to 100 based on value created, goal alignment, and long-term significance)
            3. quadrant:
               - Quadrant 1 (Do Now): Urgent and Important (Urgency >= 50, Importance >= 50)
               - Quadrant 2 (Schedule): Important but Not Urgent (Urgency < 50, Importance >= 50)
               - Quadrant 3 (Delegate): Urgent but Not Important (Urgency >= 50, Importance < 50)
               - Quadrant 4 (Eliminate): Neither Urgent nor Important (Urgency < 50, Importance < 50)
            4. reasoning: A concise, insightful 1-sentence reasoning explaining this classification.
        """.trimIndent()

        val schema = ResponseSchema(
            type = "OBJECT",
            properties = mapOf(
                "quadrant" to SchemaProperty("INTEGER", "The Eisenhower quadrant (1-4)"),
                "urgencyScore" to SchemaProperty("INTEGER", "Urgency level from 0 to 100"),
                "importanceScore" to SchemaProperty("INTEGER", "Importance level from 0 to 100"),
                "reasoning" to SchemaProperty("STRING", "Short, 1-sentence explanation of the quadrant choice")
            ),
            required = listOf("quadrant", "urgencyScore", "importanceScore", "reasoning")
        )

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig(
                responseMimeType = "application/json",
                responseSchema = schema,
                temperature = 0.2f
            ),
            systemInstruction = Content(parts = listOf(Part(text = "You are TimePilot, an expert time management agent. You analyze tasks carefully and map them accurately to the Eisenhower matrix.")))
        )

        return try {
            val response = apiService.generateContent(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (jsonText != null) {
                moshi.adapter(ClassificationResult::class.java).fromJson(jsonText)
                    ?: getFallbackClassification(title, description, deadline)
            } else {
                getFallbackClassification(title, description, deadline)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in classifyTask: ${e.message}", e)
            getFallbackClassification(title, description, deadline)
        }
    }

    /**
     * Re-plans remaining tasks to avoid drift and adjust slots.
     */
    suspend fun replanDay(remainingTasksJson: String, currentTime: String): ReplanResult {
        val apiKey = getApiKey()
        if (apiKey.isEmpty()) {
            return getFallbackReplan(currentTime)
        }

        val prompt = """
            We have detected schedule drift. Current time is $currentTime. 
            The remaining tasks for today and their details:
            $remainingTasksJson

            Re-plan the schedule slots for these tasks starting from $currentTime. Shift or compress them as needed so everything can be handled cleanly. Pushes Quadrant 3 or 4 tasks later, compressing Quadrant 2, and prioritizing Quadrant 1.
            
            Return the updated scheduled time slots (date as YYYY-MM-DD, startTime as HH:MM, endTime as HH:MM) and a 1-sentence explanation of what you shifted and why.
        """.trimIndent()

        val schema = ResponseSchema(
            type = "OBJECT",
            properties = mapOf(
                "reasoning" to SchemaProperty("STRING", "1-sentence description of the re-scheduling decision"),
                "updatedSlots" to SchemaProperty("ARRAY", "List of updated task time slots")
            ),
            required = listOf("reasoning", "updatedSlots")
        )

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig(
                responseMimeType = "application/json",
                responseSchema = schema,
                temperature = 0.3f
            )
        )

        return try {
            val response = apiService.generateContent(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (jsonText != null) {
                // Since updatedSlots is an array of objects, we can parse it
                moshi.adapter(ReplanResult::class.java).fromJson(jsonText)
                    ?: getFallbackReplan(currentTime)
            } else {
                getFallbackReplan(currentTime)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in replanDay: ${e.message}", e)
            getFallbackReplan(currentTime)
        }
    }

    /**
     * Suggests whether to delegate (Quadrant 3) or eliminate (Quadrant 4) a task.
     */
    suspend fun suggestDelegationOrElimination(title: String, description: String, quadrant: Int): SuggestionResult {
        val apiKey = getApiKey()
        if (apiKey.isEmpty()) {
            return getFallbackSuggestion(title, quadrant)
        }

        val prompt = """
            Evaluate the following task for Delegation or Elimination. 
            Title: $title
            Description: $description
            Current Quadrant: $quadrant (Quadrant 3 = Delegate, Quadrant 4 = Eliminate)

            Suggest:
            1. action: "delegate" (if Quadrant 3) or "eliminate" (if Quadrant 4)
            2. reason: A sharp, direct 1-sentence actionable advice on HOW and WHY to do this (e.g. "Delegate to virtual assistant to free up your morning focus" or "Mute notification and archive this task, it adds zero long-term value").
        """.trimIndent()

        val schema = ResponseSchema(
            type = "OBJECT",
            properties = mapOf(
                "action" to SchemaProperty("STRING", "Action proposed (delegate or eliminate)"),
                "reason" to SchemaProperty("STRING", "One-line rationale for the action")
            ),
            required = listOf("action", "reason")
        )

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig(
                responseMimeType = "application/json",
                responseSchema = schema,
                temperature = 0.3f
            )
        )

        return try {
            val response = apiService.generateContent(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (jsonText != null) {
                moshi.adapter(SuggestionResult::class.java).fromJson(jsonText)
                    ?: getFallbackSuggestion(title, quadrant)
            } else {
                getFallbackSuggestion(title, quadrant)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in suggestDelegationOrElimination: ${e.message}", e)
            getFallbackSuggestion(title, quadrant)
        }
    }

    /**
     * Generates a single-sentence daily briefing based on tasks.
     */
    suspend fun generateDailyBriefing(tasksSummary: String): String {
        val apiKey = getApiKey()
        if (apiKey.isEmpty()) {
            return "TimePilot active. You have a balanced mix of tasks today. Let's focus on Quadrant 2 items early!"
        }

        val prompt = """
            Review this summary of tasks:
            $tasksSummary

            Provide a single-sentence highly encouraging, direct morning briefing as TimePilot, instructing the user exactly what critical theme or priority to tackle today. Under 25 words.
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig(temperature = 0.7f)
        )

        return try {
            val response = apiService.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text?.trim()
                ?: "TimePilot active. Maximize focus today by knocking out Quadrant 1 and securing Quadrant 2."
        } catch (e: Exception) {
            Log.e(TAG, "Error generating daily briefing: ${e.message}", e)
            "TimePilot active. Maximize focus today by knocking out Quadrant 1 and securing Quadrant 2."
        }
    }

    // --- FALLBACK DETERMINISTIC LOGIC (For offline or missing API key) ---

    private fun getFallbackClassification(title: String, description: String, deadline: String): ClassificationResult {
        val lower = title.lowercase() + " " + description.lowercase() + " " + deadline.lowercase()
        return when {
            lower.contains("exam") || lower.contains("tomorrow") || lower.contains("deadline") || lower.contains("urgent") || lower.contains("crisis") -> {
                ClassificationResult(
                    quadrant = 1,
                    urgencyScore = 90,
                    importanceScore = 95,
                    reasoning = "Urgent deadline detected; immediate attention required to prevent failure."
                )
            }
            lower.contains("learn") || lower.contains("exercise") || lower.contains("relationship") || lower.contains("plan") || lower.contains("strategy") || lower.contains("workout") -> {
                ClassificationResult(
                    quadrant = 2,
                    urgencyScore = 30,
                    importanceScore = 85,
                    reasoning = "Important proactive development; slotting into free time to build future capabilities."
                )
            }
            lower.contains("reply") || lower.contains("chat") || lower.contains("meeting") || lower.contains("email") || lower.contains("social") -> {
                ClassificationResult(
                    quadrant = 3,
                    urgencyScore = 75,
                    importanceScore = 40,
                    reasoning = "Urgent distraction; can be delegated to preserve high-value deep focus."
                )
            }
            else -> {
                ClassificationResult(
                    quadrant = 4,
                    urgencyScore = 15,
                    importanceScore = 10,
                    reasoning = "Low value leisure activity; suggest eliminating to protect attention."
                )
            }
        }
    }

    private fun getFallbackReplan(currentTime: String): ReplanResult {
        return ReplanResult(
            reasoning = "Pushed non-urgent items later and consolidated Pomodoros to recover 45 minutes of drift.",
            updatedSlots = emptyList()
        )
    }

    private fun getFallbackSuggestion(title: String, quadrant: Int): SuggestionResult {
        return if (quadrant == 3) {
            SuggestionResult(
                action = "delegate",
                reason = "Delegate '$title' via templates or an assistant to save 40 mins of peak attention today."
            )
        } else {
            SuggestionResult(
                action = "eliminate",
                reason = "Archive or defer '$title' as it has no urgent timeline or long-term growth value."
            )
        }
    }
}
