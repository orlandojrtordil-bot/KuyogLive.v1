package com.example.ui.screens

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.KuyogAppContainer
import com.example.data.ai.AiCallResult
import com.example.data.ai.WellnessLookupOutcome
import com.example.data.ai.WellnessMatchType
import com.example.data.local.WorkoutLogEntity
import com.example.data.wellness.PoseSpecValidator
import com.example.data.wellness.WellnessCatalog
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class WellnessPeriod(val label: String, val days: Int) {
    TODAY("Today", 1),
    WEEK("Week", 7),
    MONTH("Month", 30)
}

sealed interface WellnessDiscoveryState {
    data object Loading : WellnessDiscoveryState
    data class Ready(
        val outcome: WellnessLookupOutcome.ExerciseFound,
        val followUpChips: List<String>
    ) : WellnessDiscoveryState
    data class NeedsClarification(
        val data: WellnessLookupOutcome.NeedsClarification
    ) : WellnessDiscoveryState
    data class Error(
        val message: String,
        val failedQuery: String
    ) : WellnessDiscoveryState
}

enum class TimerPhase {
    READY_PREVIEW,
    COUNTDOWN_321,
    RUNNING,
    PAUSED,
    TIRED_PROMPT,
    REST_30S,
    COMPLETED
}

data class WellnessCheerState(
    val message: String? = null,
    val isCheerJump: Boolean = false
)

class WellnessViewModel(
    private val container: KuyogAppContainer,
    private val ownerIdProvider: () -> String,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle()
) : ViewModel() {

    private val _period = MutableStateFlow(
        savedStateHandle.get<String>(KEY_PERIOD)
            ?.let { runCatching { WellnessPeriod.valueOf(it) }.getOrNull() }
            ?: WellnessPeriod.TODAY
    )
    val period: StateFlow<WellnessPeriod> = _period.asStateFlow()

    private val _searchQuery = MutableStateFlow(savedStateHandle.get<String>(KEY_LAST_QUERY).orEmpty())
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _discoveryState = MutableStateFlow<WellnessDiscoveryState>(
        defaultReadyState()
    )
    val discoveryState: StateFlow<WellnessDiscoveryState> = _discoveryState.asStateFlow()

    private val _timerPhase = MutableStateFlow(TimerPhase.READY_PREVIEW)
    val timerPhase: StateFlow<TimerPhase> = _timerPhase.asStateFlow()

    private val _countdownValue = MutableStateFlow(3)
    val countdownValue: StateFlow<Int> = _countdownValue.asStateFlow()

    private val _remainingSeconds = MutableStateFlow(40)
    val remainingSeconds: StateFlow<Int> = _remainingSeconds.asStateFlow()

    private val _totalStepSeconds = MutableStateFlow(40)
    val totalStepSeconds: StateFlow<Int> = _totalStepSeconds.asStateFlow()

    private val _restSecondsLeft = MutableStateFlow(30)
    val restSecondsLeft: StateFlow<Int> = _restSecondsLeft.asStateFlow()

    private val _cheerState = MutableStateFlow(WellnessCheerState())
    val cheerState: StateFlow<WellnessCheerState> = _cheerState.asStateFlow()

    private var elapsedInCurrentWorkout = 0
    private var timerJob: Job? = null
    private var searchJob: Job? = null
    private var cheerClearJob: Job? = null
    private var lastSearchedQuery: String = savedStateHandle.get<String>(KEY_LAST_QUERY) ?: "Bodyweight Squat"

    val workoutLogs: StateFlow<List<WorkoutLogEntity>> = container.localRepo
        .observeWorkouts(ownerIdProvider())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectPeriod(p: WellnessPeriod) {
        _period.value = p
        savedStateHandle[KEY_PERIOD] = p.name
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        savedStateHandle[KEY_LAST_QUERY] = query
    }

    fun searchExercise(rawQuery: String) {
        val clean = rawQuery.trim()
        if (clean.isEmpty()) return
        lastSearchedQuery = clean
        _searchQuery.value = clean
        savedStateHandle[KEY_LAST_QUERY] = clean
        timerJob?.cancel()
        searchJob?.cancel()
        _cheerState.value = WellnessCheerState()
        _timerPhase.value = TimerPhase.READY_PREVIEW

        searchJob = viewModelScope.launch {
            _discoveryState.value = WellnessDiscoveryState.Loading
            val prefs = container.prefsRepo.preferences.first()
            when (
                val res = container.aiRepo.findWellnessExercise(
                    query = clean,
                    language = prefs.studyLanguage,
                    demoMode = prefs.demoMode,
                    optionalApiKey = prefs.optionalGeminiApiKey
                )
            ) {
                is AiCallResult.Error -> {
                    _discoveryState.value = WellnessDiscoveryState.Error(res.message, clean)
                }
                is AiCallResult.Success -> {
                    when (val outcome = res.value) {
                        is WellnessLookupOutcome.NeedsClarification -> {
                            _discoveryState.value = WellnessDiscoveryState.NeedsClarification(outcome)
                        }
                        is WellnessLookupOutcome.ExerciseFound -> {
                            _totalStepSeconds.value = outcome.timerSeconds
                            _remainingSeconds.value = outcome.timerSeconds
                            _timerPhase.value = TimerPhase.READY_PREVIEW
                            _discoveryState.value = WellnessDiscoveryState.Ready(
                                outcome = outcome,
                                followUpChips = WellnessCatalog.followUpSuggestionsFor(outcome.exercise)
                            )
                        }
                    }
                }
            }
        }
    }

    fun retryLastSearch() {
        searchExercise(lastSearchedQuery)
    }

    fun startReadyCountdown() {
        val ready = _discoveryState.value as? WellnessDiscoveryState.Ready ?: return
        val outcome = ready.outcome
        timerJob?.cancel()
        elapsedInCurrentWorkout = 0
        _totalStepSeconds.value = outcome.timerSeconds
        _remainingSeconds.value = outcome.timerSeconds

        timerJob = viewModelScope.launch {
            _timerPhase.value = TimerPhase.COUNTDOWN_321
            for (c in 3 downTo 1) {
                _countdownValue.value = c
                delay(1000L)
            }
            runExerciseTimer()
        }
    }

    private suspend fun runExerciseTimer() {
        _timerPhase.value = TimerPhase.RUNNING
        val total = _totalStepSeconds.value
        val halfway = total / 2
        if (_remainingSeconds.value == total) {
            emitCheer("Let's begin.", cheerJump = false, speakWhenAuto = true)
        }
        while (_remainingSeconds.value > 0) {
            delay(1000L)
            val next = _remainingSeconds.value - 1
            _remainingSeconds.value = next
            elapsedInCurrentWorkout += 1

            when {
                total >= 12 && next == halfway ->
                    emitCheer("Halfway there. Steady pace.", cheerJump = false, speakWhenAuto = true)
                total >= 16 && next == 10 ->
                    emitCheer("10 seconds left. Stay strong.", cheerJump = false, speakWhenAuto = true)
            }
        }
        onTimerFinished()
    }

    private fun emitCheer(message: String, cheerJump: Boolean, speakWhenAuto: Boolean) {
        cheerClearJob?.cancel()
        _cheerState.value = WellnessCheerState(message = message, isCheerJump = cheerJump)
        cheerClearJob = viewModelScope.launch {
            if (speakWhenAuto) {
                val prefs = container.prefsRepo.preferences.first()
                if (prefs.autoSpeak && !prefs.soundMuted) {
                    container.voiceController.speak(message)
                }
            }
            delay(3200L)
            _cheerState.value = WellnessCheerState()
        }
    }

    fun pauseTimer() {
        if (_timerPhase.value == TimerPhase.RUNNING) {
            timerJob?.cancel()
            _timerPhase.value = TimerPhase.PAUSED
        }
    }

    fun resumeTimer() {
        if (_timerPhase.value == TimerPhase.PAUSED || _timerPhase.value == TimerPhase.TIRED_PROMPT || _timerPhase.value == TimerPhase.REST_30S) {
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                runExerciseTimer()
            }
        }
    }

    fun resetTimer() {
        val ready = _discoveryState.value as? WellnessDiscoveryState.Ready ?: return
        timerJob?.cancel()
        cheerClearJob?.cancel()
        _cheerState.value = WellnessCheerState()
        elapsedInCurrentWorkout = 0
        _totalStepSeconds.value = ready.outcome.timerSeconds
        _remainingSeconds.value = ready.outcome.timerSeconds
        _timerPhase.value = TimerPhase.READY_PREVIEW
    }

    fun requestStopEarly() {
        timerJob?.cancel()
        cheerClearJob?.cancel()
        _cheerState.value = WellnessCheerState()
        _timerPhase.value = TimerPhase.TIRED_PROMPT
    }

    fun startRest30Seconds() {
        timerJob?.cancel()
        _restSecondsLeft.value = 30
        timerJob = viewModelScope.launch {
            _timerPhase.value = TimerPhase.REST_30S
            while (_restSecondsLeft.value > 0) {
                delay(1000L)
                _restSecondsLeft.value -= 1
            }
            runExerciseTimer()
        }
    }

    fun endWorkoutEarly() {
        timerJob?.cancel()
        val ready = _discoveryState.value as? WellnessDiscoveryState.Ready
        val outcome = ready?.outcome
        viewModelScope.launch {
            if (outcome != null) {
                val cals = (outcome.exercise.estimatedCaloriesPerSet *
                    (elapsedInCurrentWorkout.toFloat() / outcome.timerSeconds.coerceAtLeast(1))).toInt().coerceAtLeast(1)
                container.localRepo.logWorkout(
                    WorkoutLogEntity(
                        ownerUserId = ownerIdProvider(),
                        routineTitle = outcome.routineTitle,
                        exercisesSummary = outcome.exercise.name,
                        targetSeconds = outcome.timerSeconds,
                        completedSeconds = elapsedInCurrentWorkout,
                        status = "STOPPED_EARLY",
                        caloriesBurned = cals,
                        hydrationMlAdded = 0,
                        restMinutes = 1,
                        typedRequest = outcome.typedRequest.ifBlank { outcome.exercise.name },
                        exerciseName = outcome.exercise.name
                    )
                )
            }
            resetTimer()
        }
    }

    private suspend fun onTimerFinished() {
        val ready = _discoveryState.value as? WellnessDiscoveryState.Ready ?: return
        val outcome = ready.outcome
        container.localRepo.logWorkout(
            WorkoutLogEntity(
                ownerUserId = ownerIdProvider(),
                routineTitle = outcome.routineTitle,
                exercisesSummary = outcome.exercise.name,
                targetSeconds = outcome.timerSeconds,
                completedSeconds = outcome.timerSeconds,
                status = "COMPLETED",
                caloriesBurned = outcome.exercise.estimatedCaloriesPerSet * outcome.sets,
                hydrationMlAdded = 0,
                restMinutes = 0,
                typedRequest = outcome.typedRequest.ifBlank { outcome.exercise.name },
                exerciseName = outcome.exercise.name
            )
        )
        _timerPhase.value = TimerPhase.COMPLETED
        emitCheer("Great work. Set complete.", cheerJump = true, speakWhenAuto = false)
        val prefs = container.prefsRepo.preferences.first()
        if (prefs.autoSpeak && !prefs.soundMuted) {
            container.voiceController.speak("Well done. You completed ${outcome.exercise.name}.")
        }
    }

    fun logHydration(ml: Int = 250) {
        viewModelScope.launch {
            container.localRepo.logWorkout(
                WorkoutLogEntity(
                    ownerUserId = ownerIdProvider(),
                    routineTitle = "Hydration Log",
                    exercisesSummary = "Water intake",
                    targetSeconds = 0,
                    completedSeconds = 0,
                    status = "COMPLETED",
                    caloriesBurned = 0,
                    hydrationMlAdded = ml,
                    restMinutes = 0,
                    typedRequest = "Hydration",
                    exerciseName = "Water intake"
                )
            )
        }
    }

    fun logCalmRest(minutes: Int = 5) {
        viewModelScope.launch {
            container.localRepo.logWorkout(
                WorkoutLogEntity(
                    ownerUserId = ownerIdProvider(),
                    routineTitle = "Calm Rest Break",
                    exercisesSummary = "Mindful pause",
                    targetSeconds = minutes * 60,
                    completedSeconds = minutes * 60,
                    status = "COMPLETED",
                    caloriesBurned = 0,
                    hydrationMlAdded = 0,
                    restMinutes = minutes,
                    typedRequest = "Rest break",
                    exerciseName = "Mindful pause"
                )
            )
        }
    }

    private fun defaultReadyState(): WellnessDiscoveryState.Ready {
        val ex = WellnessCatalog.byId.getValue("bodyweight_squat")
        val found = WellnessLookupOutcome.ExerciseFound(
            typedRequest = "",
            routineTitle = ex.targetArea,
            matchType = WellnessMatchType.CATALOG,
            exercise = ex,
            sets = 1,
            isTimed = ex.isTimed,
            durationOrReps = ex.defaultValue,
            timerSeconds = ex.timerSeconds,
            restSeconds = ex.restSeconds,
            paceTip = ex.formTip,
            webVerified = false,
            sources = emptyList(),
            isDemo = false,
            poseValid = PoseSpecValidator.isValid(ex.poseSpec)
        )
        return WellnessDiscoveryState.Ready(
            outcome = found,
            followUpChips = WellnessCatalog.followUpSuggestionsFor(ex)
        )
    }

    override fun onCleared() {
        timerJob?.cancel()
        searchJob?.cancel()
        cheerClearJob?.cancel()
        super.onCleared()
    }

    companion object {
        private const val KEY_PERIOD = "wellness_period"
        private const val KEY_LAST_QUERY = "wellness_last_query"

        fun factory(container: KuyogAppContainer, ownerIdProvider: () -> String): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                    return WellnessViewModel(container, ownerIdProvider, extras.createSavedStateHandle()) as T
                }

                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return WellnessViewModel(container, ownerIdProvider) as T
                }
            }
    }
}
