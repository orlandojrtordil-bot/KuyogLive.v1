package com.example.data.ai

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.example.data.explore.ExploreCategory
import com.example.data.prefs.AppLanguage
import com.example.ui.mascot.MascotKind
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

private const val TAG = "AiRepository"

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|500|502|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

sealed interface AiCallResult<out T> {
    data class Success<T>(val value: T, val isDemo: Boolean = false) : AiCallResult<T>
    data class Error(val message: String) : AiCallResult<Nothing>
}

data class ExploreGuideResponse(
    val replyType: String, // ANSWER | CLARIFY | EMPTY_RADIUS
    val replyText: String,
    val listItems: List<String>,
    val matchedCategory: ExploreCategory?,
    val pinnedPlaceNames: List<String>,
    val clarifyingQuestion: String?,
    val suggestionChips: List<String>,
    val offerWidenRadius: Boolean
)

class AiRepository {

    private val wellnessResolver by lazy { WellnessAiResolver(this) }

    internal val okHttp by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .callTimeout(35, TimeUnit.SECONDS)
            .build()
    }

    private val responseCache = object : LinkedHashMap<String, String>(48, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean {
            return size > 48
        }
    }
    private val lastRequestTimestampByScope = ConcurrentHashMap<String, Long>()

    internal fun isRateLimited(scope: String): Boolean {
        val now = System.currentTimeMillis()
        val prev = lastRequestTimestampByScope[scope] ?: 0L
        if (now - prev < AiConfig.RATE_LIMIT_MIN_INTERVAL_MS) return true
        lastRequestTimestampByScope[scope] = now
        return false
    }

    internal fun getCached(key: String): String? = synchronized(responseCache) { responseCache[key] }

    internal fun putCached(key: String, value: String) {
        synchronized(responseCache) { responseCache[key] = value }
    }

    internal fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException || e is SocketTimeoutException) return true
        if (e is ServerException || e is IllegalStateException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    internal fun friendlyErrorMessage(e: Throwable, fallbackMsg: String = "Unable to complete AI request. Please retry."): String {
        val msg = e.message.orEmpty().lowercase()
        return when {
            e is UnknownHostException || "unable to resolve host" in msg || "failed to connect" in msg || "network" in msg ->
                "You appear to be offline. Reconnect to the internet and tap Retry."
            e is TimeoutCancellationException || e is SocketTimeoutException || e is RequestTimeoutException ->
                "Request timed out after 30 seconds. Please tap Retry."
            e is QuotaExceededException || "429" in msg || "quota" in msg || "rate limit" in msg ->
                "Too many requests right now. Please wait a moment and tap Retry."
            "403" in msg || "app check" in msg ->
                "AI verification is temporarily unavailable. Check your connection or optional API key in Settings."
            "500" in msg || "502" in msg || "503" in msg || "504" in msg || "unavailable" in msg ->
                "The AI service is temporarily busy. Please tap Retry."
            else -> e.localizedMessage?.takeIf { it.isNotBlank() } ?: fallbackMsg
        }
    }

    internal suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        var lastTransient: Exception? = null
        for (attempt in 0 until AiConfig.MAX_RETRY_ATTEMPTS) {
            try {
                return withTimeout(AiConfig.REQUEST_TIMEOUT_MS) { block(primary) }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                lastTransient = e
                Log.w(TAG, "Primary model timed out (attempt ${attempt + 1}); failing over", e)
                break
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransientAiFailure(e)) throw e
                lastTransient = e
                Log.w(TAG, "Primary model hit transient error (attempt ${attempt + 1})", e)
                if (attempt + 1 < AiConfig.MAX_RETRY_ATTEMPTS) {
                    val backoffMs = 2000L * (1L shl attempt) // 2000ms, 4000ms
                    delay(backoffMs)
                }
            }
        }
        Log.w(TAG, "Failing over to ${AiConfig.FALLBACK_MODEL}", lastTransient)
        return withTimeout(AiConfig.FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    internal fun buildTextModels(
        systemPrompt: String,
        useSearchGrounding: Boolean = false
    ): Pair<GenerativeModel, GenerativeModel> {
        val sys = content { text(systemPrompt) }
        val tools = if (useSearchGrounding) listOf(Tool.googleSearch()) else null
        val primary = Firebase.ai.generativeModel(
            modelName = AiConfig.PRIMARY_MODEL,
            tools = tools,
            systemInstruction = sys,
            generationConfig = generationConfig {
                maxOutputTokens = 3072
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
        val fallback = Firebase.ai.generativeModel(
            modelName = AiConfig.FALLBACK_MODEL,
            tools = tools,
            systemInstruction = sys,
            generationConfig = generationConfig {
                maxOutputTokens = 3072
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
        return primary to fallback
    }

    internal fun buildJsonModels(
        systemPrompt: String,
        schema: Schema,
        maxTokens: Int = 4096
    ): Pair<GenerativeModel, GenerativeModel> {
        val sys = content { text(systemPrompt) }
        val primary = Firebase.ai.generativeModel(
            modelName = AiConfig.PRIMARY_MODEL,
            systemInstruction = sys,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = maxTokens
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
        val fallback = Firebase.ai.generativeModel(
            modelName = AiConfig.FALLBACK_MODEL,
            systemInstruction = sys,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = maxTokens
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
        return primary to fallback
    }

    suspend fun findWellnessExercise(
        query: String,
        language: AppLanguage,
        demoMode: Boolean,
        optionalApiKey: String
    ): AiCallResult<WellnessLookupOutcome> = wellnessResolver.resolveExercise(
        query = query,
        language = language,
        demoMode = demoMode,
        optionalApiKey = optionalApiKey
    )

    suspend fun chatCompanion(
        mascot: MascotKind,
        historyPairs: List<Pair<String, String>>,
        userMessage: String,
        language: AppLanguage,
        demoMode: Boolean,
        optionalApiKey: String
    ): AiCallResult<String> {
        if (demoMode) {
            return AiCallResult.Error("Demo Mode is active. Turn off Demo Mode in Settings for live companion chat.")
        }
        val cacheKey = "home_${mascot.name}_${language.name}_${userMessage.trim()}"
        getCached(cacheKey)?.let { return AiCallResult.Success(it) }
        if (isRateLimited("home_chat")) {
            return AiCallResult.Error("Please wait a moment before sending another request.")
        }

        val systemInstruction = """
            You are ${mascot.displayName}, a calm, polite, formal wellness and exploration companion in KuyogLive.
            Respond in the user's language (default ${language.label}).
            Keep answers concise (2 to 4 sentences), supportive, formal, without emojis, without markdown hashtags (#), and without slang.
        """.trimIndent()

        if (optionalApiKey.isNotBlank()) {
            return callDirectRestWithRetry(
                apiKey = optionalApiKey,
                systemPrompt = systemInstruction,
                userPrompt = buildHistoryPrompt(historyPairs, userMessage),
                bitmap = null,
                jsonMode = false
            ).also { res -> if (res is AiCallResult.Success) putCached(cacheKey, res.value) }
        }

        return try {
            val (primary, fallback) = buildTextModels(systemInstruction)
            val historyContents = historyPairs.takeLast(8).map { (role, text) ->
                content(role = if (role == "USER") "user" else "model") { text(text) }
            }
            val replyText = runWithFallback(primary, fallback) { model ->
                val chat = model.startChat(history = historyContents)
                val sb = StringBuilder()
                chat.sendMessageStream(userMessage).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) sb.append(delta)
                }
                sb.toString()
            }.trim()
            if (replyText.isBlank()) {
                AiCallResult.Error("No response was returned. Please retry.")
            } else {
                putCached(cacheKey, replyText)
                AiCallResult.Success(replyText)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Companion chat failed", e)
            AiCallResult.Error(friendlyErrorMessage(e, "Unable to reach AI companion."))
        }
    }

    suspend fun chatExploreGuideStructured(
        question: String,
        contextBlock: String,
        demoMode: Boolean,
        optionalApiKey: String
    ): AiCallResult<ExploreGuideResponse> {
        if (demoMode) {
            return AiCallResult.Error("Demo Mode is active. Turn off Demo Mode in Settings for live Guide replies; GPS and map pins remain active.")
        }
        val cacheKey = "explore_struct_${question.trim()}_${contextBlock.hashCode()}"
        getCached(cacheKey)?.let { cachedJson ->
            parseExploreGuideJson(cachedJson)?.let { return AiCallResult.Success(it) }
        }
        if (isRateLimited("explore_chat")) {
            return AiCallResult.Error("Please wait a moment before asking the guide again.")
        }

        val schema = Schema.obj(
            properties = mapOf(
                "replyType" to Schema.enumeration(listOf("ANSWER", "CLARIFY", "EMPTY_RADIUS")),
                "replyText" to Schema.string("2 to 4 concise formal sentences without # or * symbols"),
                "listItems" to Schema.array(
                    Schema.string("Format: Place name — distance — one concise reason (max 3 items)"),
                    "At most 3 recommended places from context"
                ),
                "matchedCategory" to Schema.enumeration(
                    listOf("NONE", "BEACHES", "NATURE", "PARKS", "VIEWPOINTS", "FOOD", "CULTURAL"),
                    "Set if user asked for a category like beaches, food, parks, viewpoints, nature, or cultural spots"
                ),
                "pinnedPlaceNames" to Schema.array(
                    Schema.string("Exact place name from context to pin/highlight on the map"),
                    "Matching place names from fetched context"
                ),
                "clarifyingQuestion" to Schema.string("One short clarifying question if request is vague", nullable = true),
                "suggestionChips" to Schema.array(Schema.string(), "2 to 3 tappable short chips when clarifying"),
                "offerWidenRadius" to Schema.boolean("True if no matching places exist in the current radius")
            ),
            optionalProperties = listOf("clarifyingQuestion")
        )

        val systemInstruction = """
            You are KuyogLive's formal tourism and local exploration guide.
            You MUST answer strictly from the provided live GPS coordinates, accuracy, category, radius, and fetched nearby places list.
            Never invent place names, coordinates, opening hours, or distances.
            Keep replies short and formal (2 to 4 sentences) and at most 3 listItems formatted cleanly with ZERO '#' or '*' characters and zero slang or emojis.
            If the user asks for a place type (e.g. nearest beach, food near me, parks), set matchedCategory accordingly and list matching names in pinnedPlaceNames.
            If the request is vague or unclear, set replyType="CLARIFY", provide 1 short clarifyingQuestion and 2 to 3 suggestionChips.
            If no matching places are available in the radius, set replyType="EMPTY_RADIUS" and offerWidenRadius=true.
            If unrelated to exploration, navigation, weather readiness, hours, or etiquette, politely redirect to local exploration.
        """.trimIndent()
        val prompt = "$contextBlock\n\nVisitor question: $question"

        val rawResult = if (optionalApiKey.isNotBlank()) {
            callDirectRestWithRetry(optionalApiKey, systemInstruction, prompt, null, jsonMode = true)
        } else {
            try {
                val (primary, fallback) = buildJsonModels(systemInstruction, schema, maxTokens = 2048)
                val json = runWithFallback(primary, fallback) { model ->
                    val sb = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        chunk.text?.let { sb.append(it) }
                    }
                    sb.toString()
                }.trim()
                if (json.isBlank()) AiCallResult.Error("Guide returned an empty response.")
                else AiCallResult.Success(json)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Explore guide failed", e)
                AiCallResult.Error(friendlyErrorMessage(e, "Guide request failed."))
            }
        }

        return when (rawResult) {
            is AiCallResult.Error -> rawResult
            is AiCallResult.Success -> {
                val parsed = parseExploreGuideJson(rawResult.value)
                if (parsed == null) {
                    AiCallResult.Error("Unable to parse guide response. Please retry.")
                } else {
                    putCached(cacheKey, rawResult.value)
                    AiCallResult.Success(parsed)
                }
            }
        }
    }

    private fun parseExploreGuideJson(raw: String): ExploreGuideResponse? {
        return try {
            val obj = JSONObject(raw)
            val replyType = obj.optString("replyType", "ANSWER")
            val replyText = sanitizeNoMarkdownSymbols(obj.optString("replyText"))
            val itemsArr = obj.optJSONArray("listItems") ?: JSONArray()
            val listItems = (0 until itemsArr.length())
                .mapNotNull { sanitizeNoMarkdownSymbols(itemsArr.optString(it)).takeIf(String::isNotBlank) }
                .take(3)
            val catRaw = obj.optString("matchedCategory", "NONE").uppercase()
            val matchedCat = ExploreCategory.entries.firstOrNull { it.name == catRaw }
            val pinnedArr = obj.optJSONArray("pinnedPlaceNames") ?: JSONArray()
            val pinnedNames = (0 until pinnedArr.length())
                .mapNotNull { pinnedArr.optString(it).trim().takeIf(String::isNotBlank) }
            val clarifyQ = obj.optString("clarifyingQuestion").takeIf { it.isNotBlank() && it != "null" }
                ?.let(::sanitizeNoMarkdownSymbols)
            val chipsArr = obj.optJSONArray("suggestionChips") ?: JSONArray()
            val chips = (0 until chipsArr.length())
                .mapNotNull { sanitizeNoMarkdownSymbols(chipsArr.optString(it)).takeIf(String::isNotBlank) }
                .take(3)
            val offerWiden = obj.optBoolean("offerWidenRadius", false)
            ExploreGuideResponse(
                replyType = replyType,
                replyText = replyText,
                listItems = listItems,
                matchedCategory = matchedCat,
                pinnedPlaceNames = pinnedNames,
                clarifyingQuestion = clarifyQ,
                suggestionChips = chips,
                offerWidenRadius = offerWiden
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun generateStructuredJson(
        scope: String,
        systemPrompt: String,
        userPrompt: String,
        schema: Schema,
        bitmap: Bitmap? = null,
        demoMode: Boolean,
        optionalApiKey: String,
        maxTokens: Int = 4096
    ): AiCallResult<String> {
        if (demoMode) {
            return AiCallResult.Error("Demo Mode is active. Turn off Demo Mode in Settings for live AI generation.")
        }
        val cacheKey = if (bitmap == null) "${scope}_${userPrompt.hashCode()}" else null
        if (cacheKey != null) {
            getCached(cacheKey)?.let { return AiCallResult.Success(it) }
        }
        if (isRateLimited(scope)) {
            return AiCallResult.Error("Please wait a brief moment before retrying.")
        }

        if (optionalApiKey.isNotBlank()) {
            return callDirectRestWithRetry(
                apiKey = optionalApiKey,
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                bitmap = bitmap,
                jsonMode = true
            ).also { res ->
                if (res is AiCallResult.Success && cacheKey != null) putCached(cacheKey, res.value)
            }
        }

        return try {
            val (primary, fallback) = buildJsonModels(systemPrompt, schema, maxTokens)
            val inputContent: Content = content {
                if (bitmap != null) image(bitmap)
                text(userPrompt)
            }
            val json = runWithFallback(primary, fallback) { model ->
                val sb = StringBuilder()
                model.generateContentStream(inputContent).collect { chunk ->
                    chunk.text?.let { sb.append(it) }
                }
                sb.toString()
            }.trim()
            if (json.isBlank()) {
                AiCallResult.Error("Structured response was empty. Please retry.")
            } else {
                if (cacheKey != null) putCached(cacheKey, json)
                AiCallResult.Success(json)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Structured JSON failed ($scope)", e)
            AiCallResult.Error(friendlyErrorMessage(e, "AI request failed."))
        }
    }

    private fun sanitizeNoMarkdownSymbols(input: String): String =
        input.replace("#", "").replace("*", "").trim()

    private fun buildHistoryPrompt(history: List<Pair<String, String>>, userMessage: String): String {
        if (history.isEmpty()) return userMessage
        val sb = StringBuilder("Recent conversation:\n")
        history.takeLast(8).forEach { (role, text) ->
            sb.append(role).append(": ").append(text).append("\n")
        }
        sb.append("USER: ").append(userMessage)
        return sb.toString()
    }

    private suspend fun callDirectRestWithRetry(
        apiKey: String,
        systemPrompt: String,
        userPrompt: String,
        bitmap: Bitmap?,
        jsonMode: Boolean
    ): AiCallResult<String> {
        var lastError: AiCallResult.Error? = null
        for (attempt in 0 until AiConfig.MAX_RETRY_ATTEMPTS) {
            val res = callDirectRest(apiKey, systemPrompt, userPrompt, bitmap, jsonMode)
            if (res is AiCallResult.Success) return res
            lastError = res as AiCallResult.Error
            val lower = res.message.lowercase()
            val transient = "429" in lower || "500" in lower || "502" in lower || "503" in lower || "504" in lower || "timed out" in lower
            if (!transient) return res
            if (attempt + 1 < AiConfig.MAX_RETRY_ATTEMPTS) delay(650L * (attempt + 1))
        }
        return lastError ?: AiCallResult.Error("Custom API key request failed.")
    }

    private suspend fun callDirectRest(
        apiKey: String,
        systemPrompt: String,
        userPrompt: String,
        bitmap: Bitmap?,
        jsonMode: Boolean
    ): AiCallResult<String> = withContext(Dispatchers.IO) {
        try {
            val parts = JSONArray().apply {
                if (bitmap != null) {
                    val bos = ByteArrayOutputStream()
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 80, bos)
                    val b64 = Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP)
                    put(
                        JSONObject().put(
                            "inline_data",
                            JSONObject().put("mime_type", "image/jpeg").put("data", b64)
                        )
                    )
                }
                put(JSONObject().put("text", userPrompt))
            }
            val bodyJson = JSONObject().apply {
                put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))))
                put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", parts)))
                if (jsonMode) {
                    put("generationConfig", JSONObject().put("responseMimeType", "application/json"))
                }
            }
            val url = "https://generativelanguage.googleapis.com/v1beta/models/${AiConfig.FALLBACK_MODEL}:generateContent?key=${apiKey.trim()}"
            val req = Request.Builder()
                .url(url)
                .post(bodyJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            okHttp.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext AiCallResult.Error("Custom API key request failed (HTTP ${resp.code}).")
                }
                val parsed = JSONObject(raw)
                val text = parsed.optJSONArray("candidates")
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?.optJSONObject(0)
                    ?.optString("text")
                    .orEmpty()
                if (text.isBlank()) AiCallResult.Error("Custom API key returned an empty response.")
                else AiCallResult.Success(text)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Custom API key REST call failed", e)
            AiCallResult.Error(friendlyErrorMessage(e, "Custom API key request failed."))
        }
    }
}

