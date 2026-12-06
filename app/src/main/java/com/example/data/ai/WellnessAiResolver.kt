package com.example.data.ai

import android.util.Log
import com.example.data.prefs.AppLanguage
import com.example.data.wellness.ExerciseIllustrationType
import com.example.data.wellness.PoseKeyframe
import com.example.data.wellness.PoseSpec
import com.example.data.wellness.PoseSpecValidator
import com.example.data.wellness.PoseView
import com.example.data.wellness.SafetyAndEquipmentFilter
import com.example.data.wellness.WellnessCatalog
import com.example.data.wellness.WellnessExercise
import com.example.ui.mascot.MascotPose
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "WellnessAiResolver"

private data class UnderstandResult(
    val status: String, // MATCH | CLARIFY
    val matchedCatalogId: String?,
    val normalizedExerciseQuery: String,
    val clarifyingQuestion: String?,
    val suggestionChips: List<String>
)

private data class GroundedVerification(
    val verifiedText: String,
    val sources: List<WebSourceChip>
)

internal class WellnessAiResolver(private val repo: AiRepository) {

    private val outcomeCache = object : LinkedHashMap<String, WellnessLookupOutcome>(36, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, WellnessLookupOutcome>?): Boolean {
            return size > 36
        }
    }

    private fun getCachedOutcome(key: String): WellnessLookupOutcome? =
        synchronized(outcomeCache) { outcomeCache[key] }

    private fun putCachedOutcome(key: String, value: WellnessLookupOutcome) {
        synchronized(outcomeCache) { outcomeCache[key] = value }
    }

    suspend fun resolveExercise(
        query: String,
        language: AppLanguage,
        demoMode: Boolean,
        optionalApiKey: String
    ): AiCallResult<WellnessLookupOutcome> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            return AiCallResult.Error("Enter an exercise name, body area, or goal.")
        }

        val cacheKey = "${demoMode}_${language.name}_${trimmed.lowercase()}"
        getCachedOutcome(cacheKey)?.let { cached ->
            return AiCallResult.Success(cached, isDemo = demoMode)
        }

        // 1. Catalog first: deterministic match (EN / Tagalog / Bisaya tags, synonyms, typo tolerance)
        WellnessCatalog.findDirectMatch(trimmed)?.let { catalogHit ->
            val outcome = buildCatalogOutcome(
                typedRequest = trimmed,
                exercise = catalogHit,
                sets = 1,
                isTimed = catalogHit.isTimed,
                durationOrReps = catalogHit.defaultValue,
                timerSeconds = catalogHit.timerSeconds,
                restSeconds = catalogHit.restSeconds,
                paceTip = catalogHit.formTip,
                isDemo = demoMode
            )
            putCachedOutcome(cacheKey, outcome)
            return AiCallResult.Success(outcome, isDemo = demoMode)
        }

        // 2. Honest Demo Mode path (never fakes web search verification)
        if (demoMode) {
            val lower = trimmed.lowercase()
            val vagueWords = setOf("help", "tired", "sakit", "pain", "hurt", "workout", "exercise", "stretch", "anything", "something")
            if (lower in vagueWords || (trimmed.split(" ").size == 1 && trimmed.length <= 4)) {
                val clarify = WellnessLookupOutcome.NeedsClarification(
                    question = "Which body area or goal would you like to focus on?",
                    suggestionChips = listOf("Lower back relief", "Desk stretch", "Legs", "Cardio, no jumping"),
                    originalQuery = trimmed,
                    isDemo = true
                )
                return AiCallResult.Success(clarify, isDemo = true)
            }
            val demoExercise = when {
                "back" in lower || "likod" in lower || "spine" in lower -> WellnessCatalog.byId.getValue("cat_cow")
                "neck" in lower || "leeg" in lower || "liog" in lower -> WellnessCatalog.byId.getValue("neck_side_release")
                "shoulder" in lower || "balikat" in lower || "abaga" in lower -> WellnessCatalog.byId.getValue("thoracic_opener")
                "cardio" in lower || "sweat" in lower || "pawis" in lower -> WellnessCatalog.byId.getValue("high_knee_march")
                "core" in lower || "abs" in lower || "tiyan" in lower -> WellnessCatalog.byId.getValue("dead_bug")
                "leg" in lower || "knee" in lower || "paa" in lower || "tuhod" in lower -> WellnessCatalog.byId.getValue("bodyweight_squat")
                else -> WellnessCatalog.byId.getValue("thoracic_opener")
            }
            val outcome = buildCatalogOutcome(
                typedRequest = trimmed,
                exercise = demoExercise,
                sets = 1,
                isTimed = demoExercise.isTimed,
                durationOrReps = demoExercise.defaultValue,
                timerSeconds = demoExercise.timerSeconds,
                restSeconds = demoExercise.restSeconds,
                paceTip = demoExercise.formTip,
                isDemo = true
            )
            putCachedOutcome(cacheKey, outcome)
            return AiCallResult.Success(outcome, isDemo = true)
        }

        if (repo.isRateLimited("wellness_search")) {
            return AiCallResult.Error("Please wait a brief moment before searching again.")
        }

        // 3. Live 3-Step Grounded Pipeline
        return try {
            // Step 1: Understand (EN / Tagalog / Bisaya, typos, clarification or catalog mapping)
            val understood = understandRequest(
                query = trimmed,
                language = language,
                optionalApiKey = optionalApiKey
            )

            if (understood.status.equals("CLARIFY", ignoreCase = true) && !understood.clarifyingQuestion.isNullOrBlank()) {
                val chips = understood.suggestionChips.ifEmpty {
                    listOf("Lower back relief", "Desk stretch", "Legs", "Cardio, no jumping")
                }
                val clarify = WellnessLookupOutcome.NeedsClarification(
                    question = understood.clarifyingQuestion,
                    suggestionChips = chips.take(4),
                    originalQuery = trimmed,
                    isDemo = false
                )
                return AiCallResult.Success(clarify, isDemo = false)
            }

            // Re-check catalog if Step 1 mapped request to a catalog exerciseId or normalized name
            val matchedCatalog = understood.matchedCatalogId
                ?.let { WellnessCatalog.byId[it.trim()] }
                ?: WellnessCatalog.findDirectMatch(understood.normalizedExerciseQuery)

            if (matchedCatalog != null) {
                val outcome = buildCatalogOutcome(
                    typedRequest = trimmed,
                    exercise = matchedCatalog,
                    sets = 1,
                    isTimed = matchedCatalog.isTimed,
                    durationOrReps = matchedCatalog.defaultValue,
                    timerSeconds = matchedCatalog.timerSeconds,
                    restSeconds = matchedCatalog.restSeconds,
                    paceTip = matchedCatalog.formTip,
                    isDemo = false
                )
                putCachedOutcome(cacheKey, outcome)
                return AiCallResult.Success(outcome, isDemo = false)
            }

            // Step 2 & 3 (with up to 1 safety/equipment retry)
            val candidateQuery = understood.normalizedExerciseQuery.ifBlank { trimmed }
            var attemptOutcome = verifyAndStructureExercise(
                typedRequest = trimmed,
                candidateQuery = candidateQuery,
                language = language,
                optionalApiKey = optionalApiKey,
                strictRetryNote = null
            )

            if (attemptOutcome == null) {
                attemptOutcome = verifyAndStructureExercise(
                    typedRequest = trimmed,
                    candidateQuery = candidateQuery,
                    language = language,
                    optionalApiKey = optionalApiKey,
                    strictRetryNote = "STRICT SAFETY RETRY: Recommend ONLY an equipment-free, zero-gear, low-risk bodyweight exercise (never dumbbells, bands, machines, bars, or balls)."
                )
            }

            if (attemptOutcome == null) {
                AiCallResult.Error("No safe equipment-free exercise could be verified for \"$trimmed\". Please refine your request or tap Retry.")
            } else {
                putCachedOutcome(cacheKey, attemptOutcome)
                AiCallResult.Success(attemptOutcome, isDemo = false)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Wellness exercise lookup timed out", e)
            AiCallResult.Error("Exercise lookup timed out. Please retry.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Wellness exercise lookup failed", e)
            AiCallResult.Error(e.localizedMessage ?: "Unable to verify exercise right now. Please retry.")
        }
    }

    private suspend fun understandRequest(
        query: String,
        language: AppLanguage,
        optionalApiKey: String
    ): UnderstandResult {
        val schema = Schema.obj(
            properties = mapOf(
                "status" to Schema.enumeration(listOf("MATCH", "CLARIFY"), "MATCH if clear exercise/goal, CLARIFY if ambiguous"),
                "matchedCatalogId" to Schema.string("Exact catalog exerciseId if matched, else empty string"),
                "normalizedExerciseQuery" to Schema.string("Clean standardized bodyweight exercise name in English"),
                "clarifyingQuestion" to Schema.string("One short polite clarifying question if status is CLARIFY, else empty string"),
                "suggestionChips" to Schema.array(
                    items = Schema.string(),
                    description = "3 to 4 short quick-tap refinement chips if status is CLARIFY"
                )
            ),
            optionalProperties = listOf("matchedCatalogId", "clarifyingQuestion", "suggestionChips")
        )

        val systemPrompt = """
            You are KuyogLive's calm movement intake assistant.
            The user may write in English, Tagalog, or Bisaya with typos or describe a symptom/goal (e.g., "tight shoulders", "sentadilla", "sakit ang likod").
            Decide if the request maps cleanly to our equipment-free catalog below OR to a clear safe bodyweight exercise:
            ${WellnessCatalog.catalogPromptSummary()}
            If the input is too vague to safely pick an exercise (for example only "pain", "hurt", "tired", "something"), return status="CLARIFY" with ONE concise polite question in ${language.label} and 3-4 short suggestionChips.
            Otherwise return status="MATCH", matchedCatalogId (exact ID if it matches a catalog item, else ""), and normalizedExerciseQuery in English.
        """.trimIndent()

        val rawJson = if (optionalApiKey.isNotBlank()) {
            callDirectApiRest(optionalApiKey, systemPrompt, query, jsonMode = true, useSearchGrounding = false).first
        } else {
            val (primary, fallback) = repo.buildJsonModels(systemPrompt, schema, maxTokens = 1024)
            repo.runWithFallback(primary, fallback) { model ->
                val sb = StringBuilder()
                model.generateContentStream(query).collect { chunk -> chunk.text?.let { sb.append(it) } }
                sb.toString()
            }
        }

        val obj = JSONObject(rawJson)
        val status = obj.optString("status", "MATCH")
        val matchedId = obj.optString("matchedCatalogId").takeIf { it.isNotBlank() }
        val normalized = obj.optString("normalizedExerciseQuery").ifBlank { query }
        val question = obj.optString("clarifyingQuestion").takeIf { it.isNotBlank() }
        val chipsArr = obj.optJSONArray("suggestionChips")
        val chips = if (chipsArr != null) {
            (0 until chipsArr.length()).mapNotNull { chipsArr.optString(it).takeIf(String::isNotBlank) }
        } else emptyList()

        return UnderstandResult(status, matchedId, normalized, question, chips)
    }

    private suspend fun verifyAndStructureExercise(
        typedRequest: String,
        candidateQuery: String,
        language: AppLanguage,
        optionalApiKey: String,
        strictRetryNote: String?
    ): WellnessLookupOutcome.ExerciseFound? {
        // Step 2: Search and verify using Google Search Grounding (text only, no JSON mime type)
        val groundingPrompt = buildString {
            append("Verify the real exercise name, target muscle/joint area, safe standard form steps, form tip, and safety precautions for a strictly equipment-free bodyweight exercise matching: \"")
            append(candidateQuery)
            append("\" (original user request: \"").append(typedRequest).append("\").\n")
            append("Must require ZERO equipment (no dumbbells, bands, barbells, machines, pull-up bars, or balls) and avoid extreme or high-injury moves.\n")
            if (strictRetryNote != null) append(strictRetryNote).append('\n')
            append("Provide factual verified details in plain text.")
        }

        val grounded = searchAndVerifyTextOnly(groundingPrompt, optionalApiKey)
        if (grounded.verifiedText.isBlank()) return null

        // Step 3: Structure the grounded text into strict JSON (separate call, no Search tool)
        val keyframeSchema = Schema.obj(
            properties = mapOf(
                "headDeg" to Schema.double("Head tilt -45 to 45"),
                "neckDeg" to Schema.double("Neck tilt -30 to 30"),
                "torsoTiltDeg" to Schema.double("Torso lean -95 to 95 (0 upright, 75 plank, -80 supine)"),
                "bodyOffsetY" to Schema.double("Vertical shift -0.45 to 0.45"),
                "shoulderLeftDeg" to Schema.double("Left arm angle -180 to 180"),
                "shoulderRightDeg" to Schema.double("Right arm angle -180 to 180"),
                "elbowLeftDeg" to Schema.double("Left elbow bend -165 to 165"),
                "elbowRightDeg" to Schema.double("Right elbow bend -165 to 165"),
                "wristLeftDeg" to Schema.double("Left wrist bend -75 to 75"),
                "wristRightDeg" to Schema.double("Right wrist bend -75 to 75"),
                "hipLeftDeg" to Schema.double("Left hip angle -175 to 175"),
                "hipRightDeg" to Schema.double("Right hip angle -175 to 175"),
                "kneeLeftDeg" to Schema.double("Left knee bend -160 to 160"),
                "kneeRightDeg" to Schema.double("Right knee bend -160 to 160"),
                "ankleLeftDeg" to Schema.double("Left ankle pitch -65 to 65"),
                "ankleRightDeg" to Schema.double("Right ankle pitch -65 to 65")
            )
        )

        val responseSchema = Schema.obj(
            properties = mapOf(
                "routineTitle" to Schema.string("Short formal title"),
                "matchType" to Schema.enumeration(listOf("catalog", "ai_suggested")),
                "exercises" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "exerciseId" to Schema.string("Catalog ID if matched, else null/empty", nullable = true),
                            "name" to Schema.string("Verified exercise name"),
                            "targetArea" to Schema.string("Concise uppercase target area"),
                            "difficulty" to Schema.enumeration(listOf("Beginner", "Intermediate")),
                            "sets" to Schema.integer("1 to 3"),
                            "isTimed" to Schema.boolean("true if held for seconds, false if reps"),
                            "value" to Schema.integer("Seconds (20..60) if isTimed, else reps (6..20)"),
                            "restSeconds" to Schema.integer("15 to 45"),
                            "steps" to Schema.array(Schema.string(), "3 clear numbered form steps in ${language.label} without numbering prefix"),
                            "formTip" to Schema.string("One calm form cue"),
                            "safetyNote" to Schema.string("One safety precaution"),
                            "poseSpec" to Schema.obj(
                                properties = mapOf(
                                    "view" to Schema.enumeration(
                                        listOf("front", "side"),
                                        "Use side when knee/hip/back angle matters (squat, lunge, plank, pushup, bridge, hinge), else front"
                                    ),
                                    "cycleDurationMs" to Schema.integer("1000 to 4000"),
                                    "keyframes" to Schema.array(keyframeSchema, "2 to 4 keyframes of exact joint angles")
                                )
                            )
                        ),
                        optionalProperties = listOf("exerciseId")
                    )
                )
            )
        )

        val structSystem = """
            You convert verified bodyweight exercise instructions into KuyogLive's strict JSON schema.
            Write steps, formTip, and safetyNote in ${language.label}, formal and clear, without emojis or slang.
            If the exercise uses ANY equipment, set safetyNote="EQUIPMENT_REJECTED".
            Catalog IDs available (use exact catalog ID only if identical exercise): ${WellnessCatalog.byId.keys.joinToString(", ")}.
        """.trimIndent()

        val structUserPrompt = "Verified search summary:\n${grounded.verifiedText}\n\nProduce 1 safe exercise entry matching \"$candidateQuery\"."

        val structuredJson = if (optionalApiKey.isNotBlank()) {
            callDirectApiRest(optionalApiKey, structSystem, structUserPrompt, jsonMode = true, useSearchGrounding = false).first
        } else {
            val (primary, fallback) = repo.buildJsonModels(structSystem, responseSchema, maxTokens = 4096)
            repo.runWithFallback(primary, fallback) { model ->
                val sb = StringBuilder()
                model.generateContentStream(structUserPrompt).collect { chunk -> chunk.text?.let { sb.append(it) } }
                sb.toString()
            }
        }

        val root = JSONObject(structuredJson)
        val arr = root.optJSONArray("exercises") ?: return null
        val item = arr.optJSONObject(0) ?: return null
        val routineTitle = root.optString("routineTitle").ifBlank { "Verified Movement Guide" }

        val rawId = item.optString("exerciseId").takeIf { it.isNotBlank() && it != "null" }
        val catalogHit = rawId?.let { WellnessCatalog.byId[it] }
            ?: WellnessCatalog.findDirectMatch(item.optString("name"))

        if (catalogHit != null) {
            return buildCatalogOutcome(
                typedRequest = typedRequest,
                exercise = catalogHit,
                sets = item.optInt("sets", 1).coerceIn(1, 3),
                isTimed = catalogHit.isTimed,
                durationOrReps = catalogHit.defaultValue,
                timerSeconds = catalogHit.timerSeconds,
                restSeconds = item.optInt("restSeconds", catalogHit.restSeconds).coerceIn(10, 60),
                paceTip = catalogHit.formTip,
                isDemo = false
            )
        }

        val name = item.optString("name").trim()
        val targetArea = item.optString("targetArea", "FULL BODY MOBILITY").uppercase().trim()
        val difficulty = item.optString("difficulty", "Beginner").ifBlank { "Beginner" }
        val sets = item.optInt("sets", 1).coerceIn(1, 3)
        val isTimed = item.optBoolean("isTimed", true)
        val value = item.optInt("value", if (isTimed) 35 else 10).coerceIn(if (isTimed) 15 else 5, 90)
        val restSeconds = item.optInt("restSeconds", 20).coerceIn(10, 60)
        val stepsArr = item.optJSONArray("steps") ?: JSONArray()
        val steps = (0 until stepsArr.length()).mapNotNull { stepsArr.optString(it).trim().takeIf(String::isNotBlank) }
        val formTip = item.optString("formTip", "Move slowly and breathe evenly.").trim()
        val safetyNote = item.optString("safetyNote", "Stop immediately if any joint feels sharp discomfort.").trim()
        if (safetyNote.contains("EQUIPMENT_REJECTED", ignoreCase = true)) return null

        val parsedSpec = parsePoseSpec(item.optJSONObject("poseSpec"))
        val poseValid = PoseSpecValidator.isValid(parsedSpec)

        val aiExercise = WellnessExercise(
            exerciseId = "ai_${name.lowercase().replace("[^a-z0-9]+".toRegex(), "_")}",
            name = name,
            targetArea = targetArea,
            difficulty = difficulty,
            isTimed = isTimed,
            defaultValue = value,
            timerSeconds = if (isTimed) value else (value * 3).coerceIn(25, 60),
            restSeconds = restSeconds,
            estimatedCaloriesPerSet = 10,
            mascotPose = MascotPose.IDLE,
            illustration = inferIllustrationType(name, targetArea),
            steps = steps,
            formTip = formTip,
            safetyNote = safetyNote,
            poseSpec = if (poseValid) parsedSpec else null
        )

        if (!SafetyAndEquipmentFilter.isSafeEquipmentFree(aiExercise, typedRequest)) {
            Log.w(TAG, "AI exercise rejected by safety/equipment filter: $name")
            return null
        }

        val realWebVerified = grounded.sources.isNotEmpty()
        return WellnessLookupOutcome.ExerciseFound(
            typedRequest = typedRequest,
            routineTitle = routineTitle,
            matchType = WellnessMatchType.AI_SUGGESTED,
            exercise = aiExercise,
            sets = sets,
            isTimed = isTimed,
            durationOrReps = value,
            timerSeconds = aiExercise.timerSeconds,
            restSeconds = restSeconds,
            paceTip = formTip,
            webVerified = realWebVerified,
            sources = if (realWebVerified) grounded.sources else emptyList(),
            isDemo = false,
            poseValid = poseValid
        )
    }

    private suspend fun searchAndVerifyTextOnly(
        prompt: String,
        optionalApiKey: String
    ): GroundedVerification {
        if (optionalApiKey.isNotBlank()) {
            val (text, sources) = callDirectApiRest(
                apiKey = optionalApiKey,
                systemPrompt = "Verify exercise form and safety strictly for equipment-free bodyweight movement.",
                userPrompt = prompt,
                jsonMode = false,
                useSearchGrounding = true
            )
            return GroundedVerification(text, sources)
        }

        val sys = content {
            text("Verify accurate bodyweight exercise form, target area, and safety tips using web search. Recommend zero equipment only.")
        }
        val primary: GenerativeModel = Firebase.ai.generativeModel(
            modelName = AiConfig.PRIMARY_MODEL,
            tools = listOf(Tool.googleSearch()),
            systemInstruction = sys,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
        val fallback: GenerativeModel = Firebase.ai.generativeModel(
            modelName = AiConfig.FALLBACK_MODEL,
            tools = listOf(Tool.googleSearch()),
            systemInstruction = sys,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )

        val response = repo.runWithFallback(primary, fallback) { model ->
            model.generateContent(prompt)
        }
        val text = response.text.orEmpty().trim()
        val groundingMeta = response.candidates.firstOrNull()?.groundingMetadata
        val sources = groundingMeta?.groundingChunks
            ?.mapNotNull { it.web }
            ?.filter { !it.uri.isNullOrBlank() }
            ?.map { web ->
                WebSourceChip(
                    title = web.title?.ifBlank { web.domain ?: "Web source" } ?: "Web source",
                    domain = web.domain.orEmpty(),
                    uri = web.uri.orEmpty()
                )
            }
            ?.distinctBy { it.uri }
            ?.take(4)
            .orEmpty()

        return GroundedVerification(text, sources)
    }

    private suspend fun callDirectApiRest(
        apiKey: String,
        systemPrompt: String,
        userPrompt: String,
        jsonMode: Boolean,
        useSearchGrounding: Boolean
    ): Pair<String, List<WebSourceChip>> = withContext(Dispatchers.IO) {
        val parts = JSONArray().put(JSONObject().put("text", userPrompt))
        val body = JSONObject().apply {
            put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))))
            put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", parts)))
            if (useSearchGrounding) {
                put("tools", JSONArray().put(JSONObject().put("google_search", JSONObject())))
            }
            if (jsonMode) {
                put("generationConfig", JSONObject().put("responseMimeType", "application/json"))
            }
        }
        val url = "https://generativelanguage.googleapis.com/v1beta/models/${AiConfig.FALLBACK_MODEL}:generateContent?key=${apiKey.trim()}"
        val req = Request.Builder()
            .url(url)
            .post(body.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        repo.okHttp.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("Custom API key request failed (HTTP ${resp.code}).")
            }
            val parsed = JSONObject(raw)
            val candidate0 = parsed.optJSONArray("candidates")?.optJSONObject(0)
            val text = candidate0
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text")
                .orEmpty()
                .trim()

            val chunksArr = candidate0?.optJSONObject("groundingMetadata")?.optJSONArray("groundingChunks")
            val sources = if (chunksArr != null) {
                (0 until chunksArr.length()).mapNotNull { i ->
                    val web = chunksArr.optJSONObject(i)?.optJSONObject("web") ?: return@mapNotNull null
                    val uri = web.optString("uri").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val title = web.optString("title").ifBlank { uri.substringAfter("://").substringBefore("/") }
                    WebSourceChip(title = title, domain = uri.substringAfter("://").substringBefore("/"), uri = uri)
                }.distinctBy { it.uri }.take(4)
            } else emptyList()

            text to sources
        }
    }

    private fun parsePoseSpec(obj: JSONObject?): PoseSpec? {
        if (obj == null) return null
        val cycleMs = obj.optInt("cycleDurationMs", 1800)
        val view = if (obj.optString("view", "front").equals("side", ignoreCase = true)) {
            PoseView.SIDE
        } else {
            PoseView.FRONT
        }
        val arr = obj.optJSONArray("keyframes") ?: return null
        val frames = mutableListOf<PoseKeyframe>()
        for (i in 0 until arr.length()) {
            val k = arr.optJSONObject(i) ?: continue
            frames.add(
                PoseKeyframe(
                    headDeg = k.optDouble("headDeg", 0.0).toFloat(),
                    torsoTiltDeg = k.optDouble("torsoTiltDeg", 0.0).toFloat(),
                    bodyOffsetY = k.optDouble("bodyOffsetY", 0.0).toFloat(),
                    shoulderLeftDeg = k.optDouble("shoulderLeftDeg", 18.0).toFloat(),
                    shoulderRightDeg = k.optDouble("shoulderRightDeg", -18.0).toFloat(),
                    elbowLeftDeg = k.optDouble("elbowLeftDeg", 10.0).toFloat(),
                    elbowRightDeg = k.optDouble("elbowRightDeg", -10.0).toFloat(),
                    hipLeftDeg = k.optDouble("hipLeftDeg", 0.0).toFloat(),
                    hipRightDeg = k.optDouble("hipRightDeg", 0.0).toFloat(),
                    kneeLeftDeg = k.optDouble("kneeLeftDeg", 0.0).toFloat(),
                    kneeRightDeg = k.optDouble("kneeRightDeg", 0.0).toFloat(),
                    ankleLeftDeg = k.optDouble("ankleLeftDeg", 0.0).toFloat(),
                    ankleRightDeg = k.optDouble("ankleRightDeg", 0.0).toFloat(),
                    neckDeg = k.optDouble("neckDeg", 0.0).toFloat(),
                    wristLeftDeg = k.optDouble("wristLeftDeg", 0.0).toFloat(),
                    wristRightDeg = k.optDouble("wristRightDeg", 0.0).toFloat()
                )
            )
        }
        return PoseSpec(keyframes = frames, cycleDurationMs = cycleMs, view = view)
    }

    private fun buildCatalogOutcome(
        typedRequest: String,
        exercise: WellnessExercise,
        sets: Int,
        isTimed: Boolean,
        durationOrReps: Int,
        timerSeconds: Int,
        restSeconds: Int,
        paceTip: String,
        isDemo: Boolean
    ): WellnessLookupOutcome.ExerciseFound = WellnessLookupOutcome.ExerciseFound(
        typedRequest = typedRequest,
        routineTitle = exercise.targetArea,
        matchType = WellnessMatchType.CATALOG,
        exercise = exercise,
        sets = sets,
        isTimed = isTimed,
        durationOrReps = durationOrReps,
        timerSeconds = timerSeconds,
        restSeconds = restSeconds,
        paceTip = paceTip,
        webVerified = false, // Catalog hits never fabricate web search claims
        sources = emptyList(),
        isDemo = isDemo,
        poseValid = PoseSpecValidator.isValid(exercise.poseSpec)
    )

    private fun inferIllustrationType(name: String, target: String): ExerciseIllustrationType {
        val text = "$name $target".lowercase()
        return when {
            "squat" in text -> ExerciseIllustrationType.SQUAT
            "lunge" in text -> ExerciseIllustrationType.LUNGE
            "push" in text -> ExerciseIllustrationType.PUSHUP
            "plank" in text -> ExerciseIllustrationType.PLANK
            "bridge" in text || "supine" in text -> ExerciseIllustrationType.BRIDGE
            "calf" in text || "ankle" in text || "heel" in text -> ExerciseIllustrationType.CALF_RAISE
            "march" in text || "cardio" in text || "step" in text -> ExerciseIllustrationType.MARCH
            "breath" in text || "calm" in text -> ExerciseIllustrationType.BREATH
            else -> ExerciseIllustrationType.STRETCH
        }
    }
}
