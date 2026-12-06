package com.example.ui.screens

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.KuyogAppContainer
import com.example.data.ai.AiCallResult
import com.example.data.local.MoodCheckInEntity
import com.example.data.voice.ChimeHelper
import com.example.ui.mascot.MascotExpression
import com.example.ui.mascot.MascotKind
import com.example.ui.mascot.MascotPose
import com.example.ui.mascot.MascotTouchReaction
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.random.Random

sealed interface HomeReplyState {
    data object Idle : HomeReplyState
    data object Loading : HomeReplyState
    data class Ready(val text: String, val isDemo: Boolean) : HomeReplyState
    data class Error(val message: String) : HomeReplyState
}

enum class PlaygroundActivity {
    SPRINT,
    WALK_LOOK,
    HOP,
    CHEER,
    CHASE_STAR,
    CHASE_BALL,
    CHASE_BALLOON,
    TWIRL,
    DANCE,
    WAVE,
    PEEK_LEDGE,
    STRETCH,
    PLAY_BALL,
    SIT_BREATHE,
    NAP
}

enum class AmbientSymbol {
    NONE,
    SPARKLES,
    HEART,
    MUSIC_NOTES,
    ZZZ
}

data class HomePlaygroundState(
    val activity: PlaygroundActivity = PlaygroundActivity.WAVE,
    val pose: MascotPose = MascotPose.WAVE,
    val emotion: MascotExpression = MascotExpression.HAPPY,
    val targetXFraction: Float = 0.50f,
    val facingRight: Boolean = true,
    val ambientSymbol: AmbientSymbol = AmbientSymbol.SPARKLES,
    val ballTargetXFraction: Float = 0.72f,
    val starTargetXFraction: Float = 0.24f,
    val balloonTargetXFraction: Float = 0.76f,
    val isTouchOverride: Boolean = false,
    val isPausedForInput: Boolean = false,
    val activityToken: Long = 0L
)

class HomeViewModel(
    private val container: KuyogAppContainer,
    private val ownerIdProvider: () -> String,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle()
) : ViewModel() {

    private val _expression = MutableStateFlow(MascotExpression.HAPPY)
    val expression: StateFlow<MascotExpression> = _expression.asStateFlow()

    private val _pose = MutableStateFlow(MascotPose.WAVE)
    val pose: StateFlow<MascotPose> = _pose.asStateFlow()

    private val _bubbleText = MutableStateFlow<String?>(null)
    val bubbleText: StateFlow<String?> = _bubbleText.asStateFlow()

    private val _squashPulse = MutableStateFlow(0f)
    val squashPulse: StateFlow<Float> = _squashPulse.asStateFlow()

    private val _replyState = MutableStateFlow<HomeReplyState>(HomeReplyState.Idle)
    val replyState: StateFlow<HomeReplyState> = _replyState.asStateFlow()

    private val _lastSavedMood = MutableStateFlow<String?>(null)
    val lastSavedMood: StateFlow<String?> = _lastSavedMood.asStateFlow()

    private val _playgroundState = MutableStateFlow(HomePlaygroundState())
    val playgroundState: StateFlow<HomePlaygroundState> = _playgroundState.asStateFlow()

    val recentMoods: StateFlow<List<MoodCheckInEntity>> = container.localRepo
        .observeMoodCheckIns(ownerIdProvider())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var reactionJob: Job? = null
    private var behaviorJob: Job? = null
    private var lastSubmittedPrompt: String = ""

    private var isTypingOrImeOpen = false
    private var isScreenResumed = true
    private var isTtsSpeaking = false

    init {
        startBehaviorController()
    }

    private fun startBehaviorController() {
        behaviorJob?.cancel()
        behaviorJob = viewModelScope.launch {
            while (true) {
                val durationMs = Random.nextLong(2200L, 5800L)
                delay(durationMs)

                val cur = _playgroundState.value
                val loading = _replyState.value is HomeReplyState.Loading
                if (!isScreenResumed || isTypingOrImeOpen || isTtsSpeaking || loading || cur.isTouchOverride) {
                    continue
                }

                val nextActivity = pickNextWeightedActivity(cur.activity)
                applyAutonomousActivity(nextActivity)
            }
        }
    }

    private fun pickNextWeightedActivity(previous: PlaygroundActivity): PlaygroundActivity {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val isEvening = hour >= 18 || hour < 6

        val weights: List<Pair<PlaygroundActivity, Int>> = if (isEvening) {
            listOf(
                PlaygroundActivity.WALK_LOOK to 16,
                PlaygroundActivity.SIT_BREATHE to 16,
                PlaygroundActivity.STRETCH to 14,
                PlaygroundActivity.WAVE to 12,
                PlaygroundActivity.PLAY_BALL to 10,
                PlaygroundActivity.PEEK_LEDGE to 10,
                PlaygroundActivity.NAP to 10,
                PlaygroundActivity.CHASE_STAR to 8,
                PlaygroundActivity.CHASE_BALLOON to 7,
                PlaygroundActivity.DANCE to 6,
                PlaygroundActivity.TWIRL to 6,
                PlaygroundActivity.HOP to 6,
                PlaygroundActivity.CHEER to 5,
                PlaygroundActivity.CHASE_BALL to 5,
                PlaygroundActivity.SPRINT to 3
            )
        } else {
            listOf(
                PlaygroundActivity.SPRINT to 14,
                PlaygroundActivity.HOP to 13,
                PlaygroundActivity.CHEER to 12,
                PlaygroundActivity.CHASE_BALL to 13,
                PlaygroundActivity.CHASE_BALLOON to 12,
                PlaygroundActivity.CHASE_STAR to 12,
                PlaygroundActivity.WALK_LOOK to 12,
                PlaygroundActivity.DANCE to 11,
                PlaygroundActivity.TWIRL to 10,
                PlaygroundActivity.PLAY_BALL to 11,
                PlaygroundActivity.WAVE to 10,
                PlaygroundActivity.PEEK_LEDGE to 10,
                PlaygroundActivity.STRETCH to 8,
                PlaygroundActivity.SIT_BREATHE to 4,
                PlaygroundActivity.NAP to 1
            )
        }.filter { it.first != previous }

        val total = weights.sumOf { it.second }.coerceAtLeast(1)
        var roll = Random.nextInt(total)
        for ((activity, w) in weights) {
            if (roll < w) return activity
            roll -= w
        }
        return weights.first().first
    }

    private fun applyAutonomousActivity(activity: PlaygroundActivity) {
        val cur = _playgroundState.value
        val clampedMin = 0.04f
        val clampedMax = 0.96f

        fun randomClampedX(): Float =
            (clampedMin + Random.nextFloat() * (clampedMax - clampedMin)).coerceIn(clampedMin, clampedMax)

        var newStarX = cur.starTargetXFraction
        var newBallX = cur.ballTargetXFraction
        var newBalloonX = cur.balloonTargetXFraction

        val targetX: Float
        val pose: MascotPose
        val emotion: MascotExpression
        val symbol: AmbientSymbol

        when (activity) {
            PlaygroundActivity.SPRINT -> {
                targetX = if (cur.targetXFraction < 0.5f) {
                    (0.76f + Random.nextFloat() * 0.20f).coerceIn(clampedMin, clampedMax)
                } else {
                    (0.04f + Random.nextFloat() * 0.20f).coerceIn(clampedMin, clampedMax)
                }
                pose = MascotPose.SPRINT
                emotion = if (Random.nextBoolean()) MascotExpression.PLAYFUL else MascotExpression.HAPPY
                symbol = AmbientSymbol.SPARKLES
            }
            PlaygroundActivity.WALK_LOOK -> {
                targetX = randomClampedX()
                pose = MascotPose.WALK
                emotion = if (Random.nextFloat() < 0.35f) MascotExpression.WINK else MascotExpression.HAPPY
                symbol = AmbientSymbol.NONE
            }
            PlaygroundActivity.HOP -> {
                targetX = (cur.targetXFraction + (Random.nextFloat() * 0.28f - 0.14f)).coerceIn(clampedMin, clampedMax)
                pose = MascotPose.WALK
                emotion = MascotExpression.PLAYFUL
                symbol = AmbientSymbol.SPARKLES
            }
            PlaygroundActivity.CHEER -> {
                targetX = cur.targetXFraction.coerceIn(clampedMin, clampedMax)
                pose = MascotPose.CHEER
                emotion = MascotExpression.JOY
                symbol = AmbientSymbol.SPARKLES
            }
            PlaygroundActivity.CHASE_STAR -> {
                newStarX = randomClampedX()
                targetX = (newStarX + (if (cur.targetXFraction < newStarX) -0.08f else 0.08f)).coerceIn(clampedMin, clampedMax)
                pose = MascotPose.SPRINT
                emotion = MascotExpression.STARRY
                symbol = AmbientSymbol.SPARKLES
            }
            PlaygroundActivity.CHASE_BALL -> {
                newBallX = if (cur.ballTargetXFraction < 0.5f) 0.78f else 0.22f
                targetX = (newBallX + (if (newBallX > 0.5f) -0.10f else 0.10f)).coerceIn(clampedMin, clampedMax)
                pose = MascotPose.SPRINT
                emotion = MascotExpression.PLAYFUL
                symbol = AmbientSymbol.NONE
            }
            PlaygroundActivity.CHASE_BALLOON -> {
                newBalloonX = randomClampedX()
                targetX = newBalloonX
                pose = MascotPose.CHEER
                emotion = MascotExpression.JOY
                symbol = AmbientSymbol.HEART
            }
            PlaygroundActivity.TWIRL -> {
                targetX = randomClampedX()
                pose = MascotPose.CHEER
                emotion = MascotExpression.STARRY
                symbol = AmbientSymbol.SPARKLES
            }
            PlaygroundActivity.DANCE -> {
                targetX = (0.36f + Random.nextFloat() * 0.28f).coerceIn(clampedMin, clampedMax)
                pose = MascotPose.WAVE
                emotion = if (Random.nextBoolean()) MascotExpression.JOY else MascotExpression.PLAYFUL
                symbol = AmbientSymbol.MUSIC_NOTES
            }
            PlaygroundActivity.WAVE -> {
                targetX = (0.35f + Random.nextFloat() * 0.30f).coerceIn(clampedMin, clampedMax)
                pose = MascotPose.WAVE
                emotion = if (Random.nextFloat() < 0.3f) MascotExpression.WINK else MascotExpression.HAPPY
                symbol = AmbientSymbol.HEART
            }
            PlaygroundActivity.PEEK_LEDGE -> {
                targetX = 0.16f // small ledge anchored left-center in playground
                pose = MascotPose.PEEK
                emotion = MascotExpression.PLAYFUL
                symbol = AmbientSymbol.NONE
            }
            PlaygroundActivity.STRETCH -> {
                targetX = (0.40f + Random.nextFloat() * 0.20f).coerceIn(clampedMin, clampedMax)
                pose = MascotPose.IDLE
                emotion = MascotExpression.CALM
                symbol = AmbientSymbol.SPARKLES
            }
            PlaygroundActivity.PLAY_BALL -> {
                newBallX = (cur.targetXFraction + (if (cur.facingRight) 0.13f else -0.13f)).coerceIn(0.18f, 0.82f)
                targetX = (newBallX + (if (cur.targetXFraction < newBallX) -0.09f else 0.09f)).coerceIn(clampedMin, clampedMax)
                pose = MascotPose.WALK
                emotion = MascotExpression.HAPPY
                symbol = AmbientSymbol.HEART
            }
            PlaygroundActivity.SIT_BREATHE -> {
                targetX = 0.50f
                pose = MascotPose.IDLE
                emotion = MascotExpression.CALM
                symbol = AmbientSymbol.NONE
            }
            PlaygroundActivity.NAP -> {
                targetX = 0.50f
                pose = MascotPose.IDLE
                emotion = MascotExpression.SLEEPY
                symbol = AmbientSymbol.ZZZ
            }
        }

        val facingRight = when {
            targetX > cur.targetXFraction + 0.02f -> true
            targetX < cur.targetXFraction - 0.02f -> false
            else -> cur.facingRight
        }

        _pose.value = pose
        _expression.value = emotion
        _playgroundState.update {
            it.copy(
                activity = activity,
                pose = pose,
                emotion = emotion,
                targetXFraction = targetX,
                facingRight = facingRight,
                ambientSymbol = symbol,
                ballTargetXFraction = newBallX,
                starTargetXFraction = newStarX,
                balloonTargetXFraction = newBalloonX,
                isPausedForInput = false,
                activityToken = it.activityToken + 1L
            )
        }
    }

    fun updateInputPauseState(typingOrImeOpen: Boolean) {
        if (isTypingOrImeOpen == typingOrImeOpen) return
        isTypingOrImeOpen = typingOrImeOpen
        if (typingOrImeOpen) {
            _pose.value = MascotPose.THINK
            _expression.value = MascotExpression.HAPPY
            _playgroundState.update {
                it.copy(
                    pose = MascotPose.THINK,
                    emotion = MascotExpression.HAPPY,
                    ambientSymbol = AmbientSymbol.NONE,
                    isPausedForInput = true
                )
            }
        } else if (_replyState.value !is HomeReplyState.Loading && !_playgroundState.value.isTouchOverride) {
            _playgroundState.update { it.copy(isPausedForInput = false) }
            applyAutonomousActivity(PlaygroundActivity.WAVE)
        }
    }

    fun updateScreenResumed(resumed: Boolean) {
        isScreenResumed = resumed
    }

    fun updateTtsSpeaking(speaking: Boolean) {
        if (isTtsSpeaking == speaking) return
        isTtsSpeaking = speaking
        if (speaking) {
            _pose.value = MascotPose.WAVE
            _expression.value = MascotExpression.HAPPY
            _playgroundState.update {
                it.copy(
                    activity = PlaygroundActivity.WAVE,
                    pose = MascotPose.WAVE,
                    emotion = MascotExpression.HAPPY,
                    targetXFraction = 0.50f,
                    ambientSymbol = AmbientSymbol.MUSIC_NOTES,
                    isPausedForInput = false,
                    activityToken = it.activityToken + 1L
                )
            }
        } else if (!isTypingOrImeOpen && _replyState.value !is HomeReplyState.Loading && !_playgroundState.value.isTouchOverride) {
            applyAutonomousActivity(pickNextWeightedActivity(_playgroundState.value.activity))
        }
    }

    fun onTouchReaction(reaction: MascotTouchReaction, muted: Boolean) {
        reactionJob?.cancel()
        ChimeHelper.playCalmChime(muted)
        reactionJob = viewModelScope.launch {
            _squashPulse.value = 1f
            val curX = _playgroundState.value.targetXFraction
            var nextX = curX
            var nextFacing = _playgroundState.value.facingRight
            var nextSymbol = AmbientSymbol.SPARKLES

            when (reaction) {
                MascotTouchReaction.TAP -> {
                    _pose.value = MascotPose.WAVE
                    _expression.value = MascotExpression.HAPPY
                    _bubbleText.value = "Good day. How may I help you?"
                    nextSymbol = AmbientSymbol.HEART
                }
                MascotTouchReaction.DOUBLE_TAP -> {
                    _pose.value = MascotPose.CHEER
                    _expression.value = MascotExpression.JOY
                    _bubbleText.value = "Hello. Ready when you are."
                    nextSymbol = AmbientSymbol.SPARKLES
                }
                MascotTouchReaction.LONG_PRESS -> {
                    _pose.value = MascotPose.IDLE
                    _expression.value = MascotExpression.CALM
                    _bubbleText.value = "Taking a calm moment."
                    nextSymbol = AmbientSymbol.NONE
                }
                MascotTouchReaction.SWIPE_HORIZONTAL -> {
                    _pose.value = MascotPose.WALK
                    _expression.value = MascotExpression.PLAYFUL
                    _bubbleText.value = "Moving smoothly."
                    if (curX < 0.5f) {
                        nextX = (curX + 0.24f).coerceIn(0.16f, 0.84f)
                        nextFacing = true
                    } else {
                        nextX = (curX - 0.24f).coerceIn(0.16f, 0.84f)
                        nextFacing = false
                    }
                    nextSymbol = AmbientSymbol.NONE
                }
                MascotTouchReaction.SWIPE_UP -> {
                    _pose.value = MascotPose.CHEER
                    _expression.value = MascotExpression.BRAVE
                    _bubbleText.value = "Let's proceed."
                    nextSymbol = AmbientSymbol.SPARKLES
                }
                MascotTouchReaction.ACCESSORY_TAP -> {
                    _pose.value = MascotPose.IDLE
                    _expression.value = MascotExpression.SHY
                    _bubbleText.value = "Pardon the tap."
                    nextSymbol = AmbientSymbol.HEART
                }
            }

            _playgroundState.update {
                it.copy(
                    pose = _pose.value,
                    emotion = _expression.value,
                    targetXFraction = nextX,
                    facingRight = nextFacing,
                    ambientSymbol = nextSymbol,
                    isTouchOverride = true,
                    activityToken = it.activityToken + 1L
                )
            }

            delay(260L)
            _squashPulse.value = 0f
            delay(2000L)
            _bubbleText.value = null
            _playgroundState.update { it.copy(isTouchOverride = false) }
            if (!isTypingOrImeOpen && _replyState.value !is HomeReplyState.Loading) {
                applyAutonomousActivity(pickNextWeightedActivity(_playgroundState.value.activity))
            }
        }
    }

    fun sendCompanionMessage(
        prompt: String,
        mascot: MascotKind,
        autoSpeak: Boolean
    ) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        lastSubmittedPrompt = clean
        viewModelScope.launch {
            val ownerId = ownerIdProvider()
            val prefs = container.prefsRepo.preferences.first()
            _replyState.value = HomeReplyState.Loading
            _pose.value = MascotPose.THINK
            _expression.value = MascotExpression.BRAVE
            _playgroundState.update {
                it.copy(
                    pose = MascotPose.THINK,
                    emotion = MascotExpression.BRAVE,
                    targetXFraction = 0.50f,
                    ambientSymbol = AmbientSymbol.NONE,
                    isPausedForInput = false,
                    activityToken = it.activityToken + 1L
                )
            }

            container.localRepo.addChatMessage(ownerId, "HOME", "USER", clean)
            val history = emptyList<Pair<String, String>>()

            when (
                val res = container.aiRepo.chatCompanion(
                    mascot = mascot,
                    historyPairs = history,
                    userMessage = clean,
                    language = prefs.studyLanguage,
                    demoMode = prefs.demoMode,
                    optionalApiKey = prefs.optionalGeminiApiKey
                )
            ) {
                is AiCallResult.Success -> {
                    container.localRepo.addChatMessage(ownerId, "HOME", "MODEL", res.value)
                    _replyState.value = HomeReplyState.Ready(res.value, res.isDemo)
                    _pose.value = MascotPose.WAVE
                    _expression.value = MascotExpression.HAPPY
                    _playgroundState.update {
                        it.copy(
                            pose = MascotPose.WAVE,
                            emotion = MascotExpression.HAPPY,
                            targetXFraction = 0.50f,
                            ambientSymbol = AmbientSymbol.SPARKLES,
                            activityToken = it.activityToken + 1L
                        )
                    }
                    if (autoSpeak) container.voiceController.speak(res.value)
                }
                is AiCallResult.Error -> {
                    _replyState.value = HomeReplyState.Error(res.message)
                    _pose.value = MascotPose.SHRUG
                    _expression.value = MascotExpression.WORRIED
                    _playgroundState.update {
                        it.copy(
                            pose = MascotPose.SHRUG,
                            emotion = MascotExpression.WORRIED,
                            targetXFraction = 0.50f,
                            ambientSymbol = AmbientSymbol.NONE,
                            activityToken = it.activityToken + 1L
                        )
                    }
                }
            }
        }
    }

    fun retryLastMessage(mascot: MascotKind, autoSpeak: Boolean) {
        if (lastSubmittedPrompt.isNotBlank()) {
            sendCompanionMessage(lastSubmittedPrompt, mascot, autoSpeak)
        }
    }

    fun saveCalmCheckIn(emotionLabel: String, note: String) {
        viewModelScope.launch {
            val ownerId = ownerIdProvider()
            container.localRepo.addMoodCheckIn(ownerId, emotionLabel, note.trim())
            _lastSavedMood.value = emotionLabel
            val expr = when (emotionLabel) {
                "Happy" -> MascotExpression.JOY
                "Sleepy" -> MascotExpression.SLEEPY
                "Worried" -> MascotExpression.BRAVE
                else -> MascotExpression.CALM
            }
            _expression.value = expr
            _playgroundState.update {
                it.copy(
                    emotion = expr,
                    ambientSymbol = AmbientSymbol.HEART,
                    isTouchOverride = true
                )
            }
            _bubbleText.value = "Check-in saved. Thank you for reflecting."
            delay(2200L)
            _bubbleText.value = null
            _playgroundState.update { it.copy(isTouchOverride = false) }
        }
    }

    companion object {
        fun factory(container: KuyogAppContainer, ownerIdProvider: () -> String): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                    return HomeViewModel(container, ownerIdProvider, extras.createSavedStateHandle()) as T
                }

                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HomeViewModel(container, ownerIdProvider) as T
                }
            }
    }
}
