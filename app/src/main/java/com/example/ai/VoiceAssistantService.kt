package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.example.data.CurrencyHelper
import com.example.islamic.DailyPrayerSchedule
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

private const val TAG = "CompanionVoiceAI"
private const val GROQ_ENDPOINT = "https://api.groq.com/openai/v1/chat/completions"
private const val USER_AGENT = "CompanionAndroid/1.0"
private const val PRIMARY_TEXT_MODEL = "openai/gpt-oss-120b"
private const val FALLBACK_TEXT_MODEL = "openai/gpt-oss-20b"
private const val VISION_MODEL = "qwen/qwen3.8-27b"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MIN_IMAGE_DIM = 32
private const val MAX_IMAGE_DIM = 1024

private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
private val TRANSIENT_HTTP_CODES = setOf(408, 429, 500, 502, 503, 504)
private val THINK_BLOCK_REGEX = Regex("<think>[\\s\\S]*?</think>", RegexOption.IGNORE_CASE)
private val CODE_FENCE_REGEX = Regex("```(?:json)?\\s*([\\s\\S]*?)```", RegexOption.IGNORE_CASE)

private class GroqApiException(
    val statusCode: Int,
    override val message: String
) : IOException(message)

data class AiParsedIntent(
    val originalTranscript: String,
    val intent: String, // create_reminder | create_task | create_expense | create_income | query_expenses | query_tasks | general_question
    val title: String,
    val date: String, // YYYY-MM-DD
    val time: String, // HH:mm
    val repeat: String, // none | daily | weekly | weekdays | friday | monthly
    val priority: String, // low | medium | high
    val category: String,
    val amount: Double,
    val paymentMethod: String,
    val replyText: String,
    val requiresConfirmation: Boolean,
    val needsClarification: Boolean,
    val clarificationQuestion: String,
    val validationWarning: String? = null
)

data class VoiceAssistantContext(
    val userName: String,
    val todayDateKey: String,
    val currentTimeHHmm: String,
    val dayOfWeek: String,
    val timeZoneId: String,
    val currencyCode: String,
    val monthlyExpenseTotal: Double,
    val monthlyIncomeTotal: Double,
    val monthlyBudget: Double,
    val pendingTasksToday: Int,
    val upcomingTaskSummary: String,
    val todayPrayerSchedule: DailyPrayerSchedule,
    val recentHistory: List<Pair<Boolean, String>> = emptyList()
)

class CompanionVoiceAiService(private val appContext: Context? = null) {

    /** The AI connection to use right now: the user's own setup if saved, else the built-in Groq one. */
    private fun currentConfig(): AiConfig = appContext?.let { AiConfigStore.load(it) } ?: AiConfig()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private val systemPromptText = """
        You are Companion AI, an interactive, friendly, and super-helpful personal assistant inside the Companion Android app (combining Islamic Companion, Personal Money Management, and Essential Tasks & Alarms).

        You fluently converse and understand natural speech/text in:
        1. English (e.g., "Remind me tomorrow at 7 AM to attend class", "Add 500 taka as food expense", "Give me productivity ideas", "Translate this to Bangla")
        2. Bangla (বাংলা) (e.g., "আগামীকাল সকাল ৭টায় ক্লাসের রিমাইন্ডার দাও", "আজকে ৫০০ টাকা খাবারে খরচ করেছি", "এই মাসে কত খরচ হয়েছে?")
        3. Banglish (Bengali written in Latin script, e.g., "Kal sokal 7 tay class er reminder dao", "Ajke 500 taka food expense add koro", "Asr namajer 15 minute age remind dio")

        STRICT RULES:
        - When the user asks general questions, brainstorming, translation, study help, budgeting advice, or prayer schedule questions, set intent = "general_question" (or query_expenses / query_tasks) and write a rich, clear, helpful, well-formatted replyText (use short numbered lists when appropriate).
        - Resolve relative dates ("today", "tomorrow", "kal", "ajke", "next Friday") into exact YYYY-MM-DD using the provided current date and timezone.
        - Resolve relative prayer times (e.g., "15 minutes before Asr") into exact 24-hour HH:mm using the provided calculated prayer times.
        - NEVER invent Islamic rulings or alter provided prayer timings.
        - If the user asks to set an alarm or reminder without specifying a clear time, set needs_clarification = true and ask a short clarifying question.
        - Always set requires_confirmation = true for create_reminder, create_task, create_expense, and create_income.
        - For query_expenses and query_tasks, compute exact answers from the provided live user summary and respond warmly in replyText.
        - Match the user's language (English, Bangla, or Banglish) in replyText.

        OUTPUT FORMAT (STRICT JSON ONLY, no markdown fences, no extra text):
        Return a single JSON object with EXACTLY these keys:
        {
          "intent": "create_reminder" | "create_task" | "create_expense" | "create_income" | "query_expenses" | "query_tasks" | "general_question",
          "title": "Clean, concise title for the task, reminder, alarm, or transaction.",
          "date": "Resolved absolute date in YYYY-MM-DD format using user's timezone, or empty string if unspecified.",
          "time": "Resolved 24-hour time in HH:mm format, or empty string if unspecified.",
          "repeat": "none" | "daily" | "weekly" | "weekdays" | "friday" | "monthly",
          "priority": "low" | "medium" | "high",
          "category": "Finance: Food, Transport, Education, Shopping, Entertainment, Bills, Health, Family, Salary, Freelance, Other; Task: Personal, University, Work, Family, Important, Other.",
          "amount": 0.0,
          "paymentMethod": "Cash | bKash | Nagad | Card | Bank Transfer (default Cash)",
          "replyText": "Warm, intelligent, well-structured conversational response in the user's language.",
          "requires_confirmation": true or false,
          "needs_clarification": true or false,
          "clarification_question": "Friendly clarification question if needs_clarification is true, otherwise empty string."
        }
    """.trimIndent()

    private fun requireApiKey(config: AiConfig): String {
        val own = config.apiKey.trim()
        if (own.isNotBlank()) return own
        // Fall back to the key bundled at build time, but only for Groq's own endpoint.
        val bundled = if (config.isGroqEndpoint) BuildConfig.GROQ_API_KEY.trim() else ""
        if (bundled.isBlank()) {
            throw IllegalStateException("No AI API key is set. Add your key in Settings > AI setup.")
        }
        return bundled
    }

    private fun isTransientFailure(e: Exception): Boolean {
        return when (e) {
            is GroqApiException -> e.statusCode in TRANSIENT_HTTP_CODES
            is IOException -> true
            else -> false
        }
    }

    private suspend fun executeGroqChat(
        model: String,
        userContent: Any,
        maxCompletionTokens: Int = 2048,
        config: AiConfig = currentConfig()
    ): String = withContext(Dispatchers.IO) {
        val apiKey = requireApiKey(config)
        if (model.isBlank()) {
            throw IllegalStateException("No AI model is set. Add a model name in Settings > AI setup.")
        }

        val messages = JSONArray()
            .put(
                JSONObject()
                    .put("role", "system")
                    .put("content", systemPromptText)
            )
            .put(
                JSONObject()
                    .put("role", "user")
                    .put("content", userContent)
            )

        val payload = JSONObject()
            .put("model", model)
            .put("temperature", 0.2)
            .put("response_format", JSONObject().put("type", "json_object"))
            .put("messages", messages)
        // Groq and OpenAI use max_completion_tokens; most other OpenAI-compatible servers use max_tokens.
        if (config.isGroqEndpoint || config.baseUrl.contains("api.openai.com", ignoreCase = true)) {
            payload.put("max_completion_tokens", maxCompletionTokens)
        } else {
            payload.put("max_tokens", maxCompletionTokens)
        }

        val request = Request.Builder()
            .url(config.chatCompletionsUrl)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .addHeader("User-Agent", USER_AGENT)
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bodyText = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val errorMsg = try {
                    JSONObject(bodyText).optJSONObject("error")?.optString("message").orEmpty()
                } catch (_: Exception) {
                    ""
                }.ifBlank { "AI request failed (HTTP ${response.code})." }
                throw GroqApiException(response.code, errorMsg)
            }

            val root = JSONObject(bodyText)
            val content = root.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                .orEmpty()

            extractJsonObjectString(content)
        }
    }

    private fun extractJsonObjectString(raw: String): String {
        var cleaned = raw.replace(THINK_BLOCK_REGEX, "").trim()
        val fenceMatch = CODE_FENCE_REGEX.find(cleaned)
        if (fenceMatch != null) {
            cleaned = fenceMatch.groupValues[1].trim()
        }
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        if (start in 0 until end) {
            return cleaned.substring(start, end + 1)
        }
        return cleaned
    }

    private suspend fun runTextWithFallback(userPrompt: String): String {
        val config = currentConfig()
        val primary = config.textModel.ifBlank { PRIMARY_TEXT_MODEL.takeIf { config.isGroqEndpoint }.orEmpty() }
        val fallback = config.fallbackModel.ifBlank { primary }
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) {
                executeGroqChat(model = primary, userContent = userPrompt, config = config)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary Groq model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary Groq model hit transient error (${e.message}); falling back")
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) {
            executeGroqChat(model = fallback, userContent = userPrompt, config = config)
        }
    }

    suspend fun extractIntent(
        transcript: String,
        ctx: VoiceAssistantContext
    ): AiParsedIntent {
        val cleanTranscript = transcript.trim()
        require(cleanTranscript.isNotEmpty()) { "Message is empty." }

        val prayers = ctx.todayPrayerSchedule
        val historyBlock = if (ctx.recentHistory.isEmpty()) {
            "None"
        } else {
            ctx.recentHistory.takeLast(6).joinToString("\n") { (isUser, text) ->
                "${if (isUser) "User" else "Assistant"}: ${text.take(260)}"
            }
        }

        val prompt = """
            LIVE USER CONTEXT:
            - User Name: ${ctx.userName}
            - Current Date: ${ctx.todayDateKey} (${ctx.dayOfWeek})
            - Current Time: ${ctx.currentTimeHHmm} (${ctx.timeZoneId})
            - Today's Calculated Prayer Times (24h):
              Fajr=${formatMin24(prayers.fajrMinutes)}, Dhuhr=${formatMin24(prayers.dhuhrMinutes)}, Asr=${formatMin24(prayers.asrMinutes)}, Maghrib=${formatMin24(prayers.maghribMinutes)}, Isha=${formatMin24(prayers.ishaMinutes)}
            - Currency: ${ctx.currencyCode} (${CurrencyHelper.symbol(ctx.currencyCode)})
            - This Month's Expenses: ${CurrencyHelper.format(ctx.monthlyExpenseTotal, ctx.currencyCode)}
            - This Month's Income: ${CurrencyHelper.format(ctx.monthlyIncomeTotal, ctx.currencyCode)}
            - Monthly Budget: ${CurrencyHelper.format(ctx.monthlyBudget, ctx.currencyCode)} (Remaining: ${CurrencyHelper.format(ctx.monthlyBudget - ctx.monthlyExpenseTotal, ctx.currencyCode)})
            - Pending Tasks Today: ${ctx.pendingTasksToday}
            - Upcoming Tasks: ${ctx.upcomingTaskSummary.ifBlank { "None" }}

            RECENT CONVERSATION:
            $historyBlock

            LATEST USER MESSAGE:
            "$cleanTranscript"
        """.trimIndent()

        val rawJson = runTextWithFallback(prompt)
        if (rawJson.isBlank()) {
            throw IllegalStateException("Assistant returned an empty response. Please try again.")
        }

        return parseAndValidate(cleanTranscript, rawJson, ctx)
    }

    /**
     * Multimodal receipt scanner using Groq Vision (`qwen/qwen3.8-27b`).
     * Extracts merchant/title, total amount, expense category, date, and payment method into an editable AiParsedIntent.
     */
    suspend fun analyzeReceiptBitmap(
        bitmap: Bitmap,
        ctx: VoiceAssistantContext
    ): AiParsedIntent {
        val scaled = scaleBitmapSafely(bitmap, minDim = MIN_IMAGE_DIM, maxDim = MAX_IMAGE_DIM)
        val jpegBytes = withContext(Dispatchers.Default) {
            ByteArrayOutputStream().use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
                out.toByteArray()
            }
        }
        val base64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
        val currencySymbol = CurrencyHelper.symbol(ctx.currencyCode)
        val textPrompt = """
            Analyze this receipt or bill image for ${ctx.userName}.
            Today's date is ${ctx.todayDateKey} and preferred currency is ${ctx.currencyCode} ($currencySymbol).
            Extract the total amount paid, merchant or concise purchase title, best matching category from:
            Food, Transport, Education, Shopping, Entertainment, Bills, Health, Family, Other.
            Extract the receipt date in YYYY-MM-DD if clearly visible (otherwise use ${ctx.todayDateKey}), and paymentMethod (Cash, bKash, Nagad, Card, Bank Transfer).
            Always return intent = "create_expense" with a short helpful replyText listing key items detected and the extracted total.
            If the image is not a receipt or total is unreadable, set amount = 0 and needs_clarification = true with a friendly clarification_question.
        """.trimIndent()

        val contentArray = JSONArray()
            .put(JSONObject().put("type", "text").put("text", textPrompt))
            .put(
                JSONObject()
                    .put("type", "image_url")
                    .put(
                        "image_url",
                        JSONObject().put("url", "data:image/jpeg;base64,$base64")
                    )
            )

        val config = currentConfig()
        val visionModel = config.visionModel.ifBlank { VISION_MODEL.takeIf { config.isGroqEndpoint }.orEmpty() }
        val rawJson = withTimeout(FALLBACK_TIMEOUT_MS) {
            executeGroqChat(model = visionModel, userContent = contentArray, config = config)
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Unable to read receipt. Please try a clearer photo.")
        }

        return parseAndValidate("Receipt scan", rawJson, ctx)
    }

    /**
     * Sends one tiny request with [config] and returns a short success message, so the user can check
     * their key, address and model before saving them.
     */
    suspend fun testConnection(config: AiConfig): Result<String> = try {
        val reply = withTimeout(PRIMARY_TIMEOUT_MS) {
            executeGroqChat(
                model = config.textModel,
                userContent = "Reply with this exact JSON and nothing else: {\"ok\": true}",
                maxCompletionTokens = 200,
                config = config
            )
        }
        Result.success(if (reply.contains("ok")) "Connected. The model replied." else "Connected, but the reply looked unusual.")
    } catch (e: CancellationException) {
        if (e is TimeoutCancellationException) Result.failure(IOException("The server took too long to answer.")) else throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun scaleBitmapSafely(src: Bitmap, minDim: Int, maxDim: Int): Bitmap {
        var w = src.width.coerceAtLeast(1)
        var h = src.height.coerceAtLeast(1)
        if (w > maxDim || h > maxDim) {
            val ratio = maxDim.toFloat() / maxOf(w, h).toFloat()
            w = (w * ratio).toInt().coerceAtLeast(1)
            h = (h * ratio).toInt().coerceAtLeast(1)
        }
        if (w < minDim || h < minDim) {
            w = w.coerceAtLeast(minDim)
            h = h.coerceAtLeast(minDim)
        }
        return if (w == src.width && h == src.height) src else Bitmap.createScaledBitmap(src, w, h, true)
    }

    private fun parseAndValidate(
        transcript: String,
        rawJson: String,
        ctx: VoiceAssistantContext
    ): AiParsedIntent {
        val json = JSONObject(rawJson)
        val intent = json.optString("intent", "general_question")
        val title = json.optString("title", "").trim().ifBlank { transcript.take(80) }
        var date = json.optString("date", "").trim()
        var time = json.optString("time", "").trim()
        val repeat = json.optString("repeat", "none").lowercase()
            .takeIf { it in listOf("none", "daily", "weekly", "weekdays", "friday", "monthly") } ?: "none"
        val priority = json.optString("priority", "medium").lowercase()
            .takeIf { it in listOf("low", "medium", "high") } ?: "medium"
        val category = json.optString("category", "").trim().ifBlank {
            if (intent == "create_expense") "Food" else if (intent == "create_income") "Salary" else "Personal"
        }
        val amount = json.optDouble("amount", 0.0).let { if (it.isNaN() || it < 0) 0.0 else it }
        val paymentMethod = json.optString("paymentMethod", "Cash").trim().ifBlank { "Cash" }
        val replyText = json.optString("replyText", "").trim()
        var needsClarification = json.optBoolean("needs_clarification", false)
        var clarificationQuestion = json.optString("clarification_question", "").trim()
        var warning: String? = null

        val validDateRegex = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
        val validTimeRegex = Regex("^([01][0-9]|2[0-3]):[0-5][0-9]$")

        if (!date.matches(validDateRegex)) {
            date = ctx.todayDateKey
        }

        val isScheduleIntent = intent == "create_reminder" || intent == "create_task"
        if (isScheduleIntent) {
            if (!time.matches(validTimeRegex)) {
                needsClarification = true
                if (clarificationQuestion.isBlank()) {
                    clarificationQuestion = "What time should I schedule \"$title\"?"
                }
                time = "09:00"
            } else if (repeat == "none" && isPastDateTime(date, time)) {
                warning = "That date & time appears to be in the past. Please adjust before confirming."
                needsClarification = true
            }
        } else {
            if (!time.matches(validTimeRegex)) time = ctx.currentTimeHHmm
        }

        if ((intent == "create_expense" || intent == "create_income") && amount <= 0.0) {
            needsClarification = true
            warning = "Please enter a valid positive amount before saving."
            if (clarificationQuestion.isBlank()) {
                clarificationQuestion = "How much was the amount for \"$title\"?"
            }
        }

        val requiresConfirm = intent in listOf("create_reminder", "create_task", "create_expense", "create_income")

        return AiParsedIntent(
            originalTranscript = transcript,
            intent = intent,
            title = title,
            date = date,
            time = time,
            repeat = repeat,
            priority = priority,
            category = category,
            amount = amount,
            paymentMethod = paymentMethod,
            replyText = replyText,
            requiresConfirmation = requiresConfirm,
            needsClarification = needsClarification,
            clarificationQuestion = clarificationQuestion,
            validationWarning = warning
        )
    }

    private fun isPastDateTime(dateKey: String, timeHHmm: String): Boolean {
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply {
                timeZone = TimeZone.getDefault()
            }
            val parsed = fmt.parse("$dateKey $timeHHmm") ?: return false
            parsed.time < System.currentTimeMillis() - 60_000L
        } catch (_: Exception) {
            false
        }
    }

    private fun formatMin24(mins: Int): String {
        val m = ((mins % 1440) + 1440) % 1440
        return String.format(Locale.US, "%02d:%02d", m / 60, m % 60)
    }
}
