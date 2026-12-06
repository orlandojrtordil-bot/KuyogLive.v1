package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ai.WellnessLookupOutcome
import com.example.data.ai.WellnessMatchType
import com.example.data.local.WorkoutLogEntity
import com.example.data.wellness.WellnessCatalog
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.KuyogCard
import com.example.ui.components.MascotLoadingCard
import com.example.ui.components.OverlineLabel
import com.example.ui.components.PillPrimaryButton
import com.example.ui.components.PillSearchInput
import com.example.ui.components.PillSecondaryButton
import com.example.ui.components.SpeakStopIconButton
import com.example.ui.mascot.MascotCanvas
import com.example.ui.mascot.MascotExpression
import com.example.ui.mascot.MascotKind
import com.example.ui.mascot.MascotPose
import com.example.ui.mascot.shouldReduceMotion
import com.example.ui.theme.LocalKuyogColors
import com.example.ui.theme.TabularNumberTextStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WellnessScreen(
    mascot: MascotKind,
    reduceMotion: Boolean,
    demoMode: Boolean,
    hydrationGoalMl: Int,
    period: WellnessPeriod,
    searchQuery: String,
    discoveryState: WellnessDiscoveryState,
    timerPhase: TimerPhase,
    countdownValue: Int,
    remainingSeconds: Int,
    totalStepSeconds: Int,
    restSecondsLeft: Int,
    cheerState: WellnessCheerState = WellnessCheerState(),
    workoutLogs: List<WorkoutLogEntity>,
    isSpeaking: Boolean,
    onSelectPeriod: (WellnessPeriod) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onRetrySearch: () -> Unit,
    onReadyStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onResetTimer: () -> Unit,
    onStopEarly: () -> Unit,
    onRest30Seconds: () -> Unit,
    onEndWorkoutEarly: () -> Unit,
    onLogHydration: () -> Unit,
    onLogRest: () -> Unit,
    onSpeak: (String) -> Unit,
    onStopSpeak: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val ext = LocalKuyogColors.current
    val effectiveReduce = shouldReduceMotion(reduceMotion)
    val uriHandler = LocalUriHandler.current

    val cutoffMillis = System.currentTimeMillis() - period.days * 86_400_000L
    val filteredLogs = workoutLogs.filter { it.timestamp >= cutoffMillis }
    val totalHydration = filteredLogs.sumOf { it.hydrationMlAdded }
    val totalMoveMin = (filteredLogs.sumOf { it.completedSeconds } / 60.0).toInt()
    val totalRestMin = filteredLogs.sumOf { it.restMinutes }
    val totalCalories = filteredLogs.sumOf { it.caloriesBurned }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                onSearchQueryChange(spoken)
                onSubmitSearch(spoken)
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 92.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
            .testTag("wellness_screen")
    ) {
        if (demoMode) {
            item { DemoModeBanner() }
        }

        item {
            Column {
                OverlineLabel(text = "BODYWEIGHT WELLNESS")
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Guided Movement",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Segmented Tabs: Today / Week / Month
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ext.subtleSurface, CircleShape)
                    .padding(4.dp)
            ) {
                WellnessPeriod.entries.forEach { p ->
                    val active = p == period
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) MaterialTheme.colorScheme.primary else Color.Transparent
                            )
                            .clickable { onSelectPeriod(p) }
                    ) {
                        Text(
                            text = p.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Today / Period Tracking Card (hydration, movement, rest, calories)
        item {
            val targetHydration = hydrationGoalMl * period.days
            val hydProgress = (totalHydration.toFloat() / targetHydration.coerceAtLeast(1)).coerceIn(0f, 1f)
            KuyogCard {
                OverlineLabel(text = "${period.label.uppercase()} TRACKING")
                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MetricStat("Hydration", "$totalHydration ml")
                    MetricStat("Movement", "$totalMoveMin min")
                    MetricStat("Rest", "$totalRestMin min")
                    MetricStat("Calories", "$totalCalories kcal")
                }
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { hydProgress },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = ext.subtleSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillSecondaryButton(
                        text = "+250 ml Water",
                        onClick = onLogHydration,
                        leadingIcon = Icons.Rounded.LocalDrink,
                        modifier = Modifier.weight(1f)
                    )
                    PillSecondaryButton(
                        text = "+5 min Rest",
                        onClick = onLogRest,
                        leadingIcon = Icons.Rounded.SelfImprovement,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Free-Text Pill Search Input & Quick-Prompt Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PillSearchInput(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = "Type any exercise or goal",
                    leadingIcon = Icons.Rounded.Search,
                    onSubmit = {
                        if (searchQuery.isNotBlank()) onSubmitSearch(searchQuery)
                    },
                    onClearClick = {
                        onStopSpeak()
                        onSearchQueryChange("")
                    },
                    onMicClick = {
                        onStopSpeak()
                        runCatching {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Say an exercise or goal")
                            }
                            speechLauncher.launch(intent)
                        }
                    },
                    testTag = "wellness_search_input"
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(WellnessCatalog.quickPromptChips) { chip ->
                        AssistChip(
                            onClick = { onSubmitSearch(chip) },
                            label = { Text(chip, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                labelColor = MaterialTheme.colorScheme.onSurface
                            ),
                            border = BorderStroke(1.dp, ext.cardBorder),
                            shape = CircleShape,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }
            }
        }

        // Exercise Resolution & Focused Card Area
        when (discoveryState) {
            WellnessDiscoveryState.Loading -> {
                item {
                    MascotLoadingCard(
                        kind = mascot,
                        message = "Finding your exercise...",
                        reduceMotion = reduceMotion,
                        pose = MascotPose.THINK
                    )
                }
            }

            is WellnessDiscoveryState.Error -> {
                item {
                    ErrorStateCard(
                        message = discoveryState.message,
                        onRetry = onRetrySearch
                    )
                }
            }

            is WellnessDiscoveryState.NeedsClarification -> {
                val clarify = discoveryState.data
                item {
                    KuyogCard(modifier = Modifier.testTag("wellness_clarify_card")) {
                        OverlineLabel(text = if (clarify.isDemo) "CLARIFY REQUEST • DEMO" else "QUICK CLARIFICATION")
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = clarify.question,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            clarify.suggestionChips.forEach { chip ->
                                Surface(
                                    onClick = { onSubmitSearch(chip) },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                    ) {
                                        Text(text = chip, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            is WellnessDiscoveryState.Ready -> {
                val found = discoveryState.outcome
                val ex = found.exercise

                item {
                    ExerciseResultCard(
                        found = found,
                        mascot = mascot,
                        reduceMotion = reduceMotion,
                        effectiveReduce = effectiveReduce,
                        demoMode = demoMode,
                        timerPhase = timerPhase,
                        countdownValue = countdownValue,
                        remainingSeconds = remainingSeconds,
                        totalStepSeconds = totalStepSeconds,
                        restSecondsLeft = restSecondsLeft,
                        cheerState = cheerState,
                        isSpeaking = isSpeaking,
                        onReadyStart = onReadyStart,
                        onPause = onPause,
                        onResume = onResume,
                        onResetTimer = onResetTimer,
                        onStopEarly = onStopEarly,
                        onRest30Seconds = onRest30Seconds,
                        onEndWorkoutEarly = onEndWorkoutEarly,
                        onSpeak = onSpeak,
                        onStopSpeak = onStopSpeak,
                        onOpenSourceUri = { uri -> runCatching { uriHandler.openUri(uri) } }
                    )
                }

                if (discoveryState.followUpChips.isNotEmpty()) {
                    item {
                        OverlineLabel(text = "OPTIONAL FOLLOW-UPS")
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(discoveryState.followUpChips) { chip ->
                                AssistChip(
                                    onClick = { onSubmitSearch(chip) },
                                    label = { Text(chip, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = ext.subtleSurface,
                                        labelColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    border = BorderStroke(1.dp, ext.cardBorder),
                                    shape = CircleShape,
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseResultCard(
    found: WellnessLookupOutcome.ExerciseFound,
    mascot: MascotKind,
    reduceMotion: Boolean,
    effectiveReduce: Boolean,
    demoMode: Boolean,
    timerPhase: TimerPhase,
    countdownValue: Int,
    remainingSeconds: Int,
    totalStepSeconds: Int,
    restSecondsLeft: Int,
    cheerState: WellnessCheerState,
    isSpeaking: Boolean,
    onReadyStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onResetTimer: () -> Unit,
    onStopEarly: () -> Unit,
    onRest30Seconds: () -> Unit,
    onEndWorkoutEarly: () -> Unit,
    onSpeak: (String) -> Unit,
    onStopSpeak: () -> Unit,
    onOpenSourceUri: (String) -> Unit
) {
    val ext = LocalKuyogColors.current
    val ex = found.exercise

    // Single synchronized phase driving Form Guide illustration and Mascot poseSpec together
    val validPoseSpec = ex.poseSpec?.takeIf { found.poseValid }
    val syncedPhase = if (validPoseSpec != null && !effectiveReduce) {
        val transition = rememberInfiniteTransition(label = "wellness_pose_sync")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = validPoseSpec.cycleDurationMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "phase"
        )
        p
    } else 0f

    val overrideNonExercisePose = timerPhase == TimerPhase.TIRED_PROMPT ||
        timerPhase == TimerPhase.COMPLETED ||
        timerPhase == TimerPhase.REST_30S ||
        cheerState.isCheerJump

    val mascotPose = when {
        timerPhase == TimerPhase.TIRED_PROMPT -> MascotPose.TIRED
        timerPhase == TimerPhase.COMPLETED || cheerState.isCheerJump -> MascotPose.CHEER
        timerPhase == TimerPhase.REST_30S -> MascotPose.IDLE
        found.poseValid -> ex.mascotPose
        else -> MascotPose.IDLE
    }
    val mascotExpr = when {
        timerPhase == TimerPhase.TIRED_PROMPT -> MascotExpression.SAD
        timerPhase == TimerPhase.COMPLETED || cheerState.isCheerJump -> MascotExpression.JOY
        timerPhase == TimerPhase.RUNNING -> MascotExpression.BRAVE
        else -> MascotExpression.HAPPY
    }

    KuyogCard(modifier = Modifier.testTag("wellness_exercise_card")) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                OverlineLabel(text = ex.targetArea)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = ex.name,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            SpeakStopIconButton(
                isSpeaking = isSpeaking,
                onSpeak = {
                    val unitLabel = if (found.isTimed) "${found.durationOrReps} seconds" else "${found.durationOrReps} repetitions"
                    onSpeak(
                        "${ex.name}. $unitLabel. " +
                            ex.steps.joinToString(" ") + " Form tip: ${found.paceTip}"
                    )
                },
                onStop = onStopSpeak
            )
        }

        Spacer(Modifier.height(10.dp))

        // Badges: Reps/Duration + Difficulty + Source/Catalog Attribution
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                val badgeText = if (found.isTimed) {
                    "${found.durationOrReps}s • ${found.sets} set"
                } else {
                    "${found.durationOrReps} reps • ${found.sets} set"
                }
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelMedium.merge(TabularNumberTextStyle),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            Surface(shape = CircleShape, color = ext.subtleSurface) {
                Text(
                    text = ex.difficulty,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            if (found.matchType == WellnessMatchType.AI_SUGGESTED) {
                Surface(
                    shape = CircleShape,
                    color = ext.demoBadgeContainer,
                    border = BorderStroke(1.dp, ext.cardBorder)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = ext.demoBadgeContent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "AI-suggested, not in verified catalog",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.demoBadgeContent
                        )
                    }
                }
            }
            if (found.webVerified && !demoMode && found.sources.isNotEmpty()) {
                Surface(
                    shape = CircleShape,
                    color = ext.success.copy(alpha = 0.14f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = ext.success,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Verified from web search",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.success
                        )
                    }
                }
            }
        }

        if (found.webVerified && !demoMode && found.sources.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                found.sources.forEach { src ->
                    Surface(
                        onClick = { onOpenSourceUri(src.uri) },
                        shape = RoundedCornerShape(10.dp),
                        color = ext.subtleSurface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = src.domain.ifBlank { src.title },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.OpenInNew,
                                contentDescription = "Open source ${src.title}",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Synchronized Stage Card: Form Guide Figure beside Mascot
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ext.stageBackground,
            border = BorderStroke(1.dp, ext.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp, horizontal = 10.dp)
            ) {
                if (!cheerState.message.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                            .testTag("wellness_encouragement_bubble")
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            OverlineLabel(text = "ENCOURAGEMENT")
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = cheerState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        ExerciseIllustrationCanvas(
                            type = ex.illustration,
                            poseSpec = ex.poseSpec,
                            poseValid = found.poseValid,
                            externalPhase = if (validPoseSpec != null && !effectiveReduce) syncedPhase else null,
                            reduceMotion = reduceMotion,
                            exerciseName = ex.name,
                            size = 104.dp
                        )
                        Text(
                            text = ex.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                    MascotCanvas(
                        kind = mascot,
                        expression = mascotExpr,
                        pose = mascotPose,
                        reduceMotion = reduceMotion,
                        poseSpec = if (overrideNonExercisePose) null else validPoseSpec,
                        externalPhase = if (!overrideNonExercisePose && validPoseSpec != null && !effectiveReduce) syncedPhase else null,
                        size = 116.dp
                    )
                }
                if (!found.poseValid) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Pose preview unavailable",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Timer / Countdown / Tired Flow
        when (timerPhase) {
            TimerPhase.READY_PREVIEW -> {
                PillPrimaryButton(
                    text = "I'm Ready",
                    onClick = onReadyStart,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "wellness_ready_button"
                )
            }
            TimerPhase.COUNTDOWN_321 -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OverlineLabel(text = "STARTING IN")
                    Text(
                        text = countdownValue.toString(),
                        style = MaterialTheme.typography.displayLarge.merge(TabularNumberTextStyle)
                            .copy(fontSize = 48.sp),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            TimerPhase.RUNNING, TimerPhase.PAUSED -> {
                val frac = remainingSeconds.toFloat() / totalStepSeconds.coerceAtLeast(1)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { frac.coerceIn(0f, 1f) },
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = ext.subtleSurface,
                            strokeWidth = 8.dp,
                            modifier = Modifier.size(116.dp)
                        )
                        Text(
                            text = "${remainingSeconds}s",
                            style = MaterialTheme.typography.displayMedium.merge(TabularNumberTextStyle),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        PillSecondaryButton(
                            text = if (timerPhase == TimerPhase.RUNNING) "Pause" else "Resume",
                            onClick = if (timerPhase == TimerPhase.RUNNING) onPause else onResume,
                            leadingIcon = if (timerPhase == TimerPhase.RUNNING) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            modifier = Modifier.weight(1f)
                        )
                        PillSecondaryButton(
                            text = "Reset",
                            onClick = onResetTimer,
                            leadingIcon = Icons.Rounded.Refresh,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    PillSecondaryButton(
                        text = "Stop Early",
                        onClick = onStopEarly,
                        leadingIcon = Icons.Rounded.Stop,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "wellness_stop_early"
                    )
                }
            }
            TimerPhase.TIRED_PROMPT -> {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ext.subtleSurface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Text(
                            text = "Are you tired?",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Listening to your body keeps movement sustainable.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(12.dp))
                        PillPrimaryButton(
                            text = "Rest 30 seconds",
                            onClick = onRest30Seconds,
                            showArrow = false,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            PillSecondaryButton(
                                text = "Continue",
                                onClick = onResume,
                                modifier = Modifier.weight(1f)
                            )
                            PillSecondaryButton(
                                text = "End workout",
                                onClick = onEndWorkoutEarly,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
            TimerPhase.REST_30S -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OverlineLabel(text = "RESTING CALMLY")
                    Text(
                        text = "${restSecondsLeft}s",
                        style = MaterialTheme.typography.displayMedium.merge(TabularNumberTextStyle),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(8.dp))
                    PillSecondaryButton(
                        text = "Resume Now",
                        onClick = onResume,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            TimerPhase.COMPLETED -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = ext.success,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Exercise Completed",
                            style = MaterialTheme.typography.titleLarge,
                            color = ext.success
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    PillPrimaryButton(
                        text = "Do Another Set",
                        onClick = onResetTimer,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        OverlineLabel(text = "NUMBERED STEPS")
        Spacer(Modifier.height(6.dp))
        ex.steps.forEachIndexed { i, stepText ->
            Text(
                text = "${i + 1}. $stepText",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(vertical = 2.dp)
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Form Tip: ${found.paceTip}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Safety Note: ${ex.safetyNote}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun MetricStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.merge(TabularNumberTextStyle),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
