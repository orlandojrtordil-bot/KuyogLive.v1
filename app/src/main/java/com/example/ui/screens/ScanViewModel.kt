package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.KuyogAppContainer
import com.example.data.ai.AiCallResult
import com.example.data.local.ScanHistoryEntity
import com.example.data.media.MediaUtils
import com.google.firebase.ai.type.Schema
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class ScanMode(val label: String) {
    IDENTIFY("Identify"),
    DIAGNOSE("Diagnose"),
    COOK("Cook")
}

sealed interface ScanResult {
    val title: String
    val summary: String
    val followUpQuestion: String?
    val followUpChips: List<String>

    data class Identify(
        override val title: String,
        override val summary: String,
        val confidence: String,
        val details: List<String>,
        val related: List<String>,
        override val followUpQuestion: String? = null,
        override val followUpChips: List<String> = emptyList()
    ) : ScanResult

    data class Diagnose(
        override val title: String,
        override val summary: String,
        val severity: String,
        val checks: List<String>,
        val remedySteps: List<String>,
        val safetyNote: String,
        val whenToSeekHelp: String,
        override val followUpQuestion: String? = null,
        override val followUpChips: List<String> = emptyList()
    ) : ScanResult

    data class Cook(
        override val title: String,
        override val summary: String,
        val ingredients: List<String>,
        val steps: List<String>,
        val calories: Int,
        val protein: Int,
        val carbs: Int,
        val fat: Int,
        val portionNote: String,
        override val followUpQuestion: String? = null,
        override val followUpChips: List<String> = emptyList()
    ) : ScanResult
}

sealed interface ScanUiState {
    data object Idle : ScanUiState
    data class Loading(val message: String) : ScanUiState
    data class Ready(val result: ScanResult, val savedToRoom: Boolean = false) : ScanUiState
    data class Unclear(
        val reason: String,
        val tips: List<String>
    ) : ScanUiState
    data class Error(val message: String) : ScanUiState
}

class ScanViewModel(
    private val container: KuyogAppContainer,
    private val ownerIdProvider: () -> String,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle()
) : ViewModel() {

    private val _mode = MutableStateFlow(
        savedStateHandle.get<String>(KEY_MODE)?.let {
            runCatching { ScanMode.valueOf(it) }.getOrNull()
        } ?: ScanMode.IDENTIFY
    )
    val mode: StateFlow<ScanMode> = _mode.asStateFlow()

    private val _uiState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val uiState: StateFlow<ScanUiState> = _uiState.asStateFlow()

    private val _previewBitmap = MutableStateFlow<Bitmap?>(null)
    val previewBitmap: StateFlow<Bitmap?> = _previewBitmap.asStateFlow()

    val scanHistory: StateFlow<List<ScanHistoryEntity>> = container.localRepo
        .observeScans(ownerIdProvider())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var lastAnalyzeAction: (() -> Unit)? = null
    private var lastRawJsonForSave: String = ""

    fun selectMode(newMode: ScanMode) {
        _mode.value = newMode
        savedStateHandle[KEY_MODE] = newMode.name
        _uiState.value = ScanUiState.Idle
    }

    fun clearForRetake() {
        _previewBitmap.value = null
        _uiState.value = ScanUiState.Idle
    }

    fun analyzeGalleryUri(context: Context, uri: Uri, autoSpeak: Boolean) {
        lastAnalyzeAction = { analyzeGalleryUri(context, uri, autoSpeak) }
        viewModelScope.launch {
            _uiState.value = ScanUiState.Loading("Preparing image safely...")
            try {
                val processed = MediaUtils.prepareUriForAi(context, uri)
                _previewBitmap.value = processed.bitmap
                runAnalysis(processed.bitmap, autoSpeak)
            } catch (e: Exception) {
                _uiState.value = ScanUiState.Error(e.localizedMessage ?: "Unable to read image.")
            }
        }
    }

    fun analyzeCapturedFile(context: Context, file: File, autoSpeak: Boolean) {
        lastAnalyzeAction = { analyzeCapturedFile(context, file, autoSpeak) }
        viewModelScope.launch {
            _uiState.value = ScanUiState.Loading("Analyzing captured frame...")
            try {
                val processed = MediaUtils.prepareFileForAi(context, file)
                _previewBitmap.value = processed.bitmap
                runAnalysis(processed.bitmap, autoSpeak)
            } catch (e: Exception) {
                _uiState.value = ScanUiState.Error(e.localizedMessage ?: "Unable to analyze capture.")
            }
        }
    }

    fun recheckDiagnoseWithChecks(selectedChecks: List<String>, followUpAnswer: String?, autoSpeak: Boolean) {
        val bmp = _previewBitmap.value ?: return
        viewModelScope.launch {
            _uiState.value = ScanUiState.Loading("Refining analysis with your answers...")
            runAnalysis(bmp, autoSpeak, extraChecks = selectedChecks, followUpAnswer = followUpAnswer)
        }
    }

    fun answerFollowUp(chipText: String, autoSpeak: Boolean) {
        val bmp = _previewBitmap.value ?: return
        viewModelScope.launch {
            _uiState.value = ScanUiState.Loading("Refining result...")
            runAnalysis(bmp, autoSpeak, followUpAnswer = chipText)
        }
    }

    fun saveCurrentToHistory() {
        val ready = _uiState.value as? ScanUiState.Ready ?: return
        if (ready.savedToRoom) return
        viewModelScope.launch {
            val ownerId = ownerIdProvider()
            val result = ready.result
            container.localRepo.addScan(
                when (result) {
                    is ScanResult.Identify -> ScanHistoryEntity(
                        ownerUserId = ownerId,
                        mode = "IDENTIFY",
                        title = result.title,
                        summaryJson = lastRawJsonForSave
                    )
                    is ScanResult.Diagnose -> ScanHistoryEntity(
                        ownerUserId = ownerId,
                        mode = "DIAGNOSE",
                        title = result.title,
                        summaryJson = lastRawJsonForSave
                    )
                    is ScanResult.Cook -> ScanHistoryEntity(
                        ownerUserId = ownerId,
                        mode = "COOK",
                        title = result.title,
                        summaryJson = lastRawJsonForSave,
                        totalCalories = result.calories,
                        proteinGrams = result.protein,
                        carbsGrams = result.carbs,
                        fatGrams = result.fat
                    )
                }
            )
            _uiState.value = ready.copy(savedToRoom = true)
        }
    }

    fun retryLast() {
        lastAnalyzeAction?.invoke()
    }

    private suspend fun runAnalysis(
        bitmap: Bitmap,
        autoSpeak: Boolean,
        extraChecks: List<String> = emptyList(),
        followUpAnswer: String? = null
    ) {
        val currentMode = _mode.value
        val prefs = container.prefsRepo.preferences.first()
        val extraContext = buildString {
            if (extraChecks.isNotEmpty()) append("\nConfirmed yes/no checks: ").append(extraChecks.joinToString(", "))
            if (!followUpAnswer.isNullOrBlank()) append("\nUser follow-up detail: ").append(followUpAnswer)
        }

        when (currentMode) {
            ScanMode.IDENTIFY -> {
                val schema = Schema.obj(
                    properties = mapOf(
                        "isClear" to Schema.boolean("False if blurry, too dark, obstructed, or unrecognizable"),
                        "retakeTips" to Schema.array(Schema.string(), "Tips when unclear, e.g. Move closer, Add light"),
                        "title" to Schema.string("Formal subject name"),
                        "summary" to Schema.string("One concise, formal sentence summarizing the subject"),
                        "confidence" to Schema.string("High, Moderate, or Low"),
                        "details" to Schema.array(Schema.string(), "3 to 6 short formal bullet items without markdown symbols"),
                        "related" to Schema.array(Schema.string(), "2 to 3 closely related subjects or concepts"),
                        "followUpQuestion" to Schema.string("One short clarifying question only if more context is needed", nullable = true),
                        "followUpChips" to Schema.array(Schema.string(), "2 to 3 quick answer chips if followUpQuestion is non-empty")
                    ),
                    optionalProperties = listOf("followUpQuestion")
                )
                val res = container.aiRepo.generateStructuredJson(
                    scope = "scan_identify",
                    systemPrompt = "You are KuyogLive's formal visual identifier. Never guess on unclear, dark, or unrecognizable photos: set isClear=false and give retakeTips. Use short formal sentences, no slang, no emojis, no # or * characters.",
                    userPrompt = "Identify the subject in this photo.$extraContext",
                    schema = schema,
                    bitmap = bitmap,
                    demoMode = prefs.demoMode,
                    optionalApiKey = prefs.optionalGeminiApiKey
                )
                when (res) {
                    is AiCallResult.Error -> _uiState.value = ScanUiState.Error(res.message)
                    is AiCallResult.Success -> {
                        val obj = runCatching { JSONObject(res.value) }.getOrNull()
                        if (obj == null) {
                            _uiState.value = ScanUiState.Error("Unable to parse visual result. Please retry.")
                            return
                        }
                        if (!obj.optBoolean("isClear", true)) {
                            val tips = obj.optStringList("retakeTips").ifEmpty {
                                listOf("Move closer to the subject", "Add bright even lighting", "Hold steady before capturing")
                            }
                            _uiState.value = ScanUiState.Unclear(
                                reason = obj.optString("summary").ifBlank {
                                    "The photo is too dark, blurry, or unclear to identify reliably."
                                },
                                tips = tips
                            )
                            return
                        }
                        lastRawJsonForSave = res.value
                        val parsed = ScanResult.Identify(
                            title = cleanText(obj.optString("title", "Identified Subject")),
                            summary = cleanText(obj.optString("summary")),
                            confidence = cleanText(obj.optString("confidence", "Moderate")),
                            details = obj.optStringList("details").take(6),
                            related = obj.optStringList("related").take(4),
                            followUpQuestion = obj.optNullableCleanString("followUpQuestion"),
                            followUpChips = obj.optStringList("followUpChips").take(3)
                        )
                        _uiState.value = ScanUiState.Ready(parsed, savedToRoom = false)
                        if (autoSpeak) container.voiceController.speak("${parsed.title}. ${parsed.summary}")
                    }
                }
            }

            ScanMode.DIAGNOSE -> {
                val schema = Schema.obj(
                    properties = mapOf(
                        "isClear" to Schema.boolean("False if blurry, too dark, obstructed, or unrecognizable"),
                        "retakeTips" to Schema.array(Schema.string(), "Tips when unclear"),
                        "subject" to Schema.string("Formal subject name"),
                        "issue" to Schema.string("One concise formal sentence describing the visible issue"),
                        "severity" to Schema.string("Mild, Moderate, or High"),
                        "checks" to Schema.array(Schema.string(), "3 short yes/no inspection questions"),
                        "remedySteps" to Schema.array(Schema.string(), "3 to 5 concise numbered action steps without numbering prefix"),
                        "safetyNote" to Schema.string("Clear formal safety precaution"),
                        "whenToSeekHelp" to Schema.string("When to consult a qualified specialist or professional"),
                        "followUpQuestion" to Schema.string("One short clarifying question if more detail helps", nullable = true),
                        "followUpChips" to Schema.array(Schema.string(), "2 to 3 quick chips if followUpQuestion is present")
                    ),
                    optionalProperties = listOf("followUpQuestion")
                )
                val res = container.aiRepo.generateStructuredJson(
                    scope = "scan_diagnose",
                    systemPrompt = "You are KuyogLive's careful diagnostic assistant. Never guess on blurry or dark photos: set isClear=false. Return formal short sentences without slang, emojis, or #/* characters.",
                    userPrompt = "Inspect the visible condition in this image.$extraContext",
                    schema = schema,
                    bitmap = bitmap,
                    demoMode = prefs.demoMode,
                    optionalApiKey = prefs.optionalGeminiApiKey
                )
                when (res) {
                    is AiCallResult.Error -> _uiState.value = ScanUiState.Error(res.message)
                    is AiCallResult.Success -> {
                        val obj = runCatching { JSONObject(res.value) }.getOrNull()
                        if (obj == null) {
                            _uiState.value = ScanUiState.Error("Unable to parse diagnosis. Please retry.")
                            return
                        }
                        if (!obj.optBoolean("isClear", true)) {
                            val tips = obj.optStringList("retakeTips").ifEmpty {
                                listOf("Move closer to the affected area", "Increase lighting", "Keep the subject centered")
                            }
                            _uiState.value = ScanUiState.Unclear(
                                reason = obj.optString("issue").ifBlank {
                                    "The photo is unclear or poorly lit. Please retake for an accurate inspection."
                                },
                                tips = tips
                            )
                            return
                        }
                        lastRawJsonForSave = res.value
                        val parsed = ScanResult.Diagnose(
                            title = cleanText(obj.optString("subject", "Inspected Subject")),
                            summary = cleanText(obj.optString("issue")),
                            severity = cleanText(obj.optString("severity", "Moderate")),
                            checks = obj.optStringList("checks").take(4),
                            remedySteps = obj.optStringList("remedySteps").take(5),
                            safetyNote = cleanText(obj.optString("safetyNote", "Follow standard safety precautions.")),
                            whenToSeekHelp = cleanText(obj.optString("whenToSeekHelp", "Seek a qualified professional if symptoms persist.")),
                            followUpQuestion = obj.optNullableCleanString("followUpQuestion"),
                            followUpChips = obj.optStringList("followUpChips").take(3)
                        )
                        _uiState.value = ScanUiState.Ready(parsed, savedToRoom = false)
                        if (autoSpeak) container.voiceController.speak("${parsed.title}. ${parsed.summary}")
                    }
                }
            }

            ScanMode.COOK -> {
                val schema = Schema.obj(
                    properties = mapOf(
                        "isClear" to Schema.boolean("False if blurry, too dark, or no food/ingredients are recognizable"),
                        "retakeTips" to Schema.array(Schema.string(), "Tips when unclear"),
                        "dish" to Schema.string("Formal dish or meal title"),
                        "summary" to Schema.string("One concise sentence summarizing preparation or nutrition"),
                        "ingredients" to Schema.array(Schema.string(), "Visible ingredients list"),
                        "steps" to Schema.array(Schema.string(), "4 concise steps covering prep, timing, and doneness cue"),
                        "calories" to Schema.integer("Estimated kcal"),
                        "protein" to Schema.integer("Protein grams"),
                        "carbs" to Schema.integer("Carbohydrates grams"),
                        "fat" to Schema.integer("Fat grams"),
                        "portionNote" to Schema.string("Concise portion note"),
                        "followUpQuestion" to Schema.string("One clarifying question if preparation details are missing", nullable = true),
                        "followUpChips" to Schema.array(Schema.string(), "2 to 3 quick chips")
                    ),
                    optionalProperties = listOf("followUpQuestion")
                )
                val res = container.aiRepo.generateStructuredJson(
                    scope = "scan_cook",
                    systemPrompt = "You are KuyogLive's formal culinary and nutrition assistant. Never guess if no food is visible or image is too blurry/dark: set isClear=false. Return formal short sentences without slang, emojis, or #/* characters.",
                    userPrompt = "Analyze the meal or ingredients shown for cooking steps and nutrition.$extraContext",
                    schema = schema,
                    bitmap = bitmap,
                    demoMode = prefs.demoMode,
                    optionalApiKey = prefs.optionalGeminiApiKey,
                    maxTokens = 6144
                )
                when (res) {
                    is AiCallResult.Error -> _uiState.value = ScanUiState.Error(res.message)
                    is AiCallResult.Success -> {
                        val obj = runCatching { JSONObject(res.value) }.getOrNull()
                        if (obj == null) {
                            _uiState.value = ScanUiState.Error("Unable to parse recipe analysis. Please retry.")
                            return
                        }
                        if (!obj.optBoolean("isClear", true)) {
                            val tips = obj.optStringList("retakeTips").ifEmpty {
                                listOf("Place ingredients under clear light", "Frame the whole plate or dish", "Hold steady to avoid blur")
                            }
                            _uiState.value = ScanUiState.Unclear(
                                reason = obj.optString("summary").ifBlank {
                                    "Could not recognize food or ingredients clearly in this image."
                                },
                                tips = tips
                            )
                            return
                        }
                        lastRawJsonForSave = res.value
                        val parsed = ScanResult.Cook(
                            title = cleanText(obj.optString("dish", "Meal Guide")),
                            summary = cleanText(obj.optString("summary")),
                            ingredients = obj.optStringList("ingredients").take(8),
                            steps = obj.optStringList("steps").take(6),
                            calories = obj.optInt("calories", 0).coerceAtLeast(0),
                            protein = obj.optInt("protein", 0).coerceAtLeast(0),
                            carbs = obj.optInt("carbs", 0).coerceAtLeast(0),
                            fat = obj.optInt("fat", 0).coerceAtLeast(0),
                            portionNote = cleanText(obj.optString("portionNote")),
                            followUpQuestion = obj.optNullableCleanString("followUpQuestion"),
                            followUpChips = obj.optStringList("followUpChips").take(3)
                        )
                        _uiState.value = ScanUiState.Ready(parsed, savedToRoom = false)
                        if (autoSpeak) container.voiceController.speak("${parsed.title}. ${parsed.summary}")
                    }
                }
            }
        }
    }

    private fun cleanText(raw: String): String =
        raw.replace("#", "").replace("*", "").trim()

    private fun JSONObject.optStringList(key: String): List<String> {
        val arr = optJSONArray(key) ?: JSONArray()
        return (0 until arr.length()).mapNotNull { i ->
            cleanText(arr.optString(i)).takeIf { it.isNotBlank() }
        }
    }

    private fun JSONObject.optNullableCleanString(key: String): String? {
        val v = optString(key).takeIf { it.isNotBlank() && it != "null" } ?: return null
        return cleanText(v).takeIf { it.isNotBlank() }
    }

    companion object {
        private const val KEY_MODE = "scan_mode"

        fun factory(container: KuyogAppContainer, ownerIdProvider: () -> String): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                    return ScanViewModel(container, ownerIdProvider, extras.createSavedStateHandle()) as T
                }

                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ScanViewModel(container, ownerIdProvider) as T
                }
            }
    }
}
