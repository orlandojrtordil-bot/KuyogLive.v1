package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.MoodCheckInEntity
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.KuyogCard
import com.example.ui.components.MascotLoadingCard
import com.example.ui.components.OverlineLabel
import com.example.ui.components.PillPrimaryButton
import com.example.ui.components.PillSearchInput
import com.example.ui.components.SpeakStopIconButton
import com.example.ui.mascot.HomePlaygroundStage
import com.example.ui.mascot.MascotKind
import com.example.ui.mascot.MascotPose
import com.example.ui.mascot.MascotTouchReaction
import com.example.ui.theme.LocalKuyogColors
import java.util.Calendar

@Composable
fun HomeScreen(
    displayName: String,
    mascot: MascotKind,
    playgroundState: HomePlaygroundState = HomePlaygroundState(),
    bubbleText: String?,
    squashPulse: Float,
    replyState: HomeReplyState,
    recentMoods: List<MoodCheckInEntity>,
    reduceMotion: Boolean,
    soundMuted: Boolean,
    demoMode: Boolean,
    isSpeaking: Boolean,
    onToggleMute: () -> Unit,
    onOpenSettings: () -> Unit,
    onTouchReaction: (MascotTouchReaction) -> Unit,
    onTypingOrImeChange: (Boolean) -> Unit = {},
    onScreenResumedChange: (Boolean) -> Unit = {},
    onSubmitPrompt: (String) -> Unit,
    onRetryPrompt: () -> Unit,
    onSpeak: (String) -> Unit,
    onStopSpeak: () -> Unit,
    onSaveCheckIn: (String, String) -> Unit,
    onOpenExplore: () -> Unit,
    onOpenWellness: () -> Unit,
    onOpenScanCook: () -> Unit,
    onOpenPlay: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val ext = LocalKuyogColors.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    var promptText by remember { mutableStateOf("") }
    var talkFieldFocused by remember { mutableStateOf(false) }
    var selectedMood by remember { mutableStateOf("Calm") }
    var checkInNote by remember { mutableStateOf("") }

    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val isTypingOrKeyboard = talkFieldFocused || promptText.isNotEmpty() || isImeVisible

    LaunchedEffect(isTypingOrKeyboard) {
        onTypingOrImeChange(isTypingOrKeyboard)
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                promptText = spoken
                onSubmitPrompt(spoken)
            }
        }
    }

    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good Morning"
            hour < 17 -> "Good Afternoon"
            else -> "Good Evening"
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val stageHeight = (maxHeight * 0.45f).coerceIn(320.dp, 420.dp)

        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = contentPadding.calculateBottomPadding() + navBarBottom + 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .testTag("home_screen")
        ) {
        if (demoMode) {
            item { DemoModeBanner() }
        }

        // Top Bar: Greeting + Mute + Profile Avatar (Settings)
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    OverlineLabel(text = "KUYOGLIVE WORKSPACE")
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "$greeting, $displayName",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleMute,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_mute_button")
                    ) {
                        Icon(
                            imageVector = if (soundMuted) Icons.Rounded.NotificationsOff else Icons.Rounded.NotificationsActive,
                            contentDescription = if (soundMuted) "Unmute chimes" else "Mute chimes",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Surface(
                        onClick = onOpenSettings,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_profile_avatar")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = displayName.firstOrNull()?.uppercase() ?: "K",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }
        }

        // Live Autonomous Mascot Playground Stage (45% of screen height, 320..420dp)
        item {
            HomePlaygroundStage(
                kind = mascot,
                state = playgroundState,
                bubbleText = bubbleText,
                squashPulse = squashPulse,
                isLoadingReply = replyState is HomeReplyState.Loading,
                reduceMotion = reduceMotion,
                stageHeight = stageHeight,
                onScreenResumedChange = onScreenResumedChange,
                onTouchReaction = { reaction ->
                    if (!soundMuted) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTouchReaction(reaction)
                }
            )
        }

        // Pill input "Talk to Kuyo/Yogi" (mic & X stop TTS immediately; typing/IME pauses playground loop)
        item {
            PillSearchInput(
                value = promptText,
                onValueChange = { promptText = it },
                placeholder = "Talk to ${mascot.displayName}...",
                leadingIcon = Icons.AutoMirrored.Rounded.Chat,
                onSubmit = {
                    val toSend = promptText.trim()
                    if (toSend.isNotEmpty()) {
                        onSubmitPrompt(toSend)
                        promptText = ""
                        focusManager.clearFocus()
                    }
                },
                onClearClick = {
                    onStopSpeak()
                    promptText = ""
                    focusManager.clearFocus()
                },
                onMicClick = {
                    onStopSpeak()
                    runCatching {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to ${mascot.displayName}")
                        }
                        speechLauncher.launch(intent)
                    }
                },
                modifier = Modifier.onFocusChanged { talkFieldFocused = it.hasFocus },
                testTag = "home_talk_input"
            )
        }

        // Companion Reply Area
        item {
            when (replyState) {
                HomeReplyState.Idle -> Unit
                HomeReplyState.Loading -> MascotLoadingCard(
                    kind = mascot,
                    message = "${mascot.displayName} is composing a thoughtful reply...",
                    reduceMotion = reduceMotion,
                    pose = MascotPose.THINK
                )
                is HomeReplyState.Error -> ErrorStateCard(
                    message = replyState.message,
                    onRetry = onRetryPrompt
                )
                is HomeReplyState.Ready -> KuyogCard {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            OverlineLabel(
                                text = if (replyState.isDemo) "${mascot.displayName.uppercase()} • DEMO" else mascot.displayName.uppercase()
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = replyState.text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        SpeakStopIconButton(
                            isSpeaking = isSpeaking,
                            onSpeak = { onSpeak(replyState.text) },
                            onStop = onStopSpeak
                        )
                    }
                }
            }
        }

        // 2-Column Grid of Quick Cards
        item {
            OverlineLabel(text = "QUICK ACCESS")
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    QuickActionCard(
                        title = "Explore Nearby",
                        subtitle = "GPS & local guide",
                        icon = Icons.Rounded.Explore,
                        onClick = onOpenExplore,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionCard(
                        title = "Today's Routine",
                        subtitle = "Guided movement",
                        icon = Icons.Rounded.FitnessCenter,
                        onClick = onOpenWellness,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    QuickActionCard(
                        title = "Camera Cook",
                        subtitle = "Identify & recipes",
                        icon = Icons.Rounded.Restaurant,
                        onClick = onOpenScanCook,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionCard(
                        title = "Play Time",
                        subtitle = "Companion stage & faces",
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = onOpenPlay,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Calm Check-In Card (persisted in Room)
        item {
            val moods = listOf("Calm", "Happy", "Sleepy", "Worried")
            KuyogCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.SelfImprovement,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    OverlineLabel(text = "CALM CHECK-IN")
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "How are you feeling right now?",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(moods) { mood ->
                        FilterChip(
                            selected = selectedMood == mood,
                            onClick = { selectedMood = mood },
                            label = { Text(mood) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = checkInNote,
                    onValueChange = { checkInNote = it },
                    placeholder = { Text("Brief reflection note (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = ext.cardBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                PillPrimaryButton(
                    text = "Save Check-In",
                    onClick = {
                        onSaveCheckIn(selectedMood, checkInNote)
                        checkInNote = ""
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "home_save_checkin"
                )
                if (recentMoods.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = ext.success,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Latest: ${recentMoods.first().emotion}" +
                                if (recentMoods.first().note.isNotBlank()) " — ${recentMoods.first().note}" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalKuyogColors.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, ext.cardBorder),
        modifier = modifier
            .defaultMinSize(minHeight = 96.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .testTag("quick_card_${title.lowercase().replace(" ", "_")}")
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(16.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
