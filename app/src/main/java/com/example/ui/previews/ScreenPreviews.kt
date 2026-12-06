package com.example.ui.previews

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.data.ai.WebSourceChip
import com.example.data.ai.WellnessLookupOutcome
import com.example.data.ai.WellnessMatchType
import com.example.data.explore.ExploreCategory
import com.example.data.explore.NearbyPlace
import com.example.data.local.ChatMessageEntity
import com.example.data.local.LocalUserEntity
import com.example.data.local.MoodCheckInEntity
import com.example.data.local.StorageCounts
import com.example.data.local.WorkoutLogEntity
import com.example.data.prefs.AppLanguage
import com.example.data.prefs.UserPreferences
import com.example.data.wellness.PoseSpecValidator
import com.example.data.wellness.WellnessCatalog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.MascotLoadingCard
import com.example.ui.mascot.MascotExpression
import com.example.ui.mascot.MascotKind
import com.example.ui.mascot.MascotPose
import com.example.ui.screens.AmbientSymbol
import com.example.ui.screens.ExplorePlacesState
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.GuideChatFollowUp
import com.example.ui.screens.GuideChatState
import com.example.ui.screens.HomePlaygroundState
import com.example.ui.screens.HomeReplyState
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PlayScreen
import com.example.ui.screens.PlaygroundActivity
import com.example.ui.screens.ScanMode
import com.example.ui.screens.ScanResult
import com.example.ui.screens.ScanScreen
import com.example.ui.screens.ScanUiState
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SignInScreen
import com.example.ui.screens.SplashScreenContent
import com.example.ui.screens.TimerPhase
import com.example.ui.screens.WellnessCheerState
import com.example.ui.screens.WellnessDiscoveryState
import com.example.ui.screens.WellnessPeriod
import com.example.ui.screens.WellnessScreen
import com.example.ui.theme.KuyogLiveTheme
import com.example.ui.theme.ThemeMode

private val sampleMoods = listOf(
    MoodCheckInEntity(id = 1, ownerUserId = "preview", emotion = "Calm", note = "Focused morning study")
)

private val samplePlaces = listOf(
    NearbyPlace(
        osmId = "n1",
        name = "City Botanical Park",
        category = ExploreCategory.PARKS,
        latitude = 7.068,
        longitude = 125.611,
        distanceMeters = 450,
        etaLabel = "450 m • Estimated 6 min walk",
        hours = "06:00 – 20:00",
        knowBeforeYouGo = "Shaded benches near the north pavilion.",
        directions = listOf("Walk north along Roxas Ave.", "Turn right into the park entrance.")
    )
)

private val sampleWellnessOutcome: WellnessDiscoveryState.Ready = run {
    val ex = WellnessCatalog.byId.getValue("bodyweight_squat")
    WellnessDiscoveryState.Ready(
        outcome = WellnessLookupOutcome.ExerciseFound(
            typedRequest = "squat",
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
        ),
        followUpChips = WellnessCatalog.followUpSuggestionsFor(ex)
    )
}

private val sampleAiVerifiedOutcome: WellnessDiscoveryState.Ready = run {
    val ex = WellnessCatalog.byId.getValue("thoracic_opener")
    WellnessDiscoveryState.Ready(
        outcome = WellnessLookupOutcome.ExerciseFound(
            typedRequest = "tight shoulders",
            routineTitle = "SHOULDER MOBILITY",
            matchType = WellnessMatchType.AI_SUGGESTED,
            exercise = ex,
            sets = 1,
            isTimed = true,
            durationOrReps = 35,
            timerSeconds = 35,
            restSeconds = 15,
            paceTip = ex.formTip,
            webVerified = true,
            sources = listOf(WebSourceChip("ACE Fitness", "acefitness.org", "https://www.acefitness.org")),
            isDemo = false,
            poseValid = PoseSpecValidator.isValid(ex.poseSpec)
        ),
        followUpChips = WellnessCatalog.followUpSuggestionsFor(ex)
    )
}

@Preview(name = "Splash Light", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun PreviewSplashLight() = KuyogLiveTheme(ThemeMode.LIGHT) {
    SplashScreenContent(phase = 2, slideFraction = 0f, bannerScale = 1f, preloadProgress = 0.85f, reduceMotion = true)
}

@Preview(name = "Splash Dark", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun PreviewSplashDark() = KuyogLiveTheme(ThemeMode.DARK) {
    SplashScreenContent(phase = 2, slideFraction = 0f, bannerScale = 1f, preloadProgress = 0.85f, reduceMotion = true)
}

@Preview(name = "Onboarding Light", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun PreviewOnboardingLight() = KuyogLiveTheme(ThemeMode.LIGHT) {
    OnboardingScreen(initialMascot = MascotKind.KUYO, reduceMotion = true, onFinish = {})
}

@Preview(name = "Onboarding Dark", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun PreviewOnboardingDark() = KuyogLiveTheme(ThemeMode.DARK) {
    OnboardingScreen(initialMascot = MascotKind.YOGI, reduceMotion = true, onFinish = {})
}

@Preview(name = "SignIn Light", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun PreviewSignInLight() = KuyogLiveTheme(ThemeMode.LIGHT) {
    SignInScreen(
        selectedMascot = MascotKind.KUYO, reduceMotion = true, isBusy = false, errorMessage = null,
        onClearError = {}, onSignIn = { _, _, _ -> }, onRegister = { _, _, _, _ -> }, onContinueAsGuest = {}
    )
}

@Preview(name = "SignIn Dark", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun PreviewSignInDark() = KuyogLiveTheme(ThemeMode.DARK) {
    SignInScreen(
        selectedMascot = MascotKind.YOGI, reduceMotion = true, isBusy = false, errorMessage = null,
        onClearError = {}, onSignIn = { _, _, _ -> }, onRegister = { _, _, _, _ -> }, onContinueAsGuest = {}
    )
}

@Preview(name = "Home Light", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun PreviewHomeLight() = KuyogLiveTheme(ThemeMode.LIGHT) {
    HomeScreen(
        displayName = "Elena",
        mascot = MascotKind.KUYO,
        playgroundState = HomePlaygroundState(
            activity = PlaygroundActivity.WAVE,
            pose = MascotPose.WAVE,
            emotion = MascotExpression.HAPPY,
            ambientSymbol = AmbientSymbol.SPARKLES
        ),
        bubbleText = null,
        squashPulse = 0f,
        replyState = HomeReplyState.Ready("Start with 15 minutes of active recall, followed by a brief stretch.", false),
        recentMoods = sampleMoods,
        reduceMotion = true,
        soundMuted = false,
        demoMode = false,
        isSpeaking = false,
        onToggleMute = {},
        onOpenSettings = {},
        onTouchReaction = {},
        onSubmitPrompt = {},
        onRetryPrompt = {},
        onSpeak = {},
        onStopSpeak = {},
        onSaveCheckIn = { _, _ -> },
        onOpenExplore = {},
        onOpenWellness = {},
        onOpenScanCook = {},
        onOpenPlay = {}
    )
}

@Preview(name = "Home Dark", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun PreviewHomeDark() = KuyogLiveTheme(ThemeMode.DARK) {
    HomeScreen(
        displayName = "Elena",
        mascot = MascotKind.YOGI,
        playgroundState = HomePlaygroundState(
            activity = PlaygroundActivity.SIT_BREATHE,
            pose = MascotPose.IDLE,
            emotion = MascotExpression.CALM,
            ambientSymbol = AmbientSymbol.NONE
        ),
        bubbleText = null,
        squashPulse = 0f,
        replyState = HomeReplyState.Idle,
        recentMoods = sampleMoods,
        reduceMotion = true,
        soundMuted = false,
        demoMode = true,
        isSpeaking = false,
        onToggleMute = {},
        onOpenSettings = {},
        onTouchReaction = {},
        onSubmitPrompt = {},
        onRetryPrompt = {},
        onSpeak = {},
        onStopSpeak = {},
        onSaveCheckIn = { _, _ -> },
        onOpenExplore = {},
        onOpenWellness = {},
        onOpenScanCook = {},
        onOpenPlay = {}
    )
}

@Preview(name = "Explore Light", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun PreviewExploreLight() = KuyogLiveTheme(ThemeMode.LIGHT) {
    ExploreScreen(
        mascot = MascotKind.KUYO, reduceMotion = true, demoMode = false,
        selectedCategory = ExploreCategory.PARKS, radiusMeters = 3000, userLatLon = 7.0644 to 125.6079,
        accuracyMeters = 14f, hasGpsFix = true, isSearchingGps = false, isImprovingAccuracy = false,
        isLastKnownLocation = false, locationGranted = true, gpsResolution = null, gpsSettingsDisabled = false,
        userPannedAway = false, recenterToken = 0, placesState = ExplorePlacesState.Populated(samplePlaces, false),
        selectedPlace = null, pinnedPlaceIds = emptySet(), bookmarks = emptyList(),
        guideChats = listOf(ChatMessageEntity(ownerUserId = "p", scope = "EXPLORE", role = "MODEL", text = "Morning hours offer cooler shade.")),
        guideState = GuideChatState.Idle, guideFollowUp = GuideChatFollowUp(listItems = listOf("City Botanical Park — 450 m — Shaded pavilion.")),
        isSpeaking = false, onPermissionResult = {}, onScreenResumedChange = {}, onGpsResolutionResult = {},
        onSelectCategory = {}, onSelectRadius = {}, onWidenRadius = {}, onResetFilters = {},
        onUserPannedMap = {}, onRecenter = {}, onRetryPlaces = {}, onSelectPlace = {}, onToggleBookmark = {},
        onAskGuide = {}, onRetryGuide = {}, onSpeak = {}, onStopSpeak = {}
    )
}

@Preview(name = "Explore Dark", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun PreviewExploreDark() = KuyogLiveTheme(ThemeMode.DARK) {
    ExploreScreen(
        mascot = MascotKind.YOGI, reduceMotion = true, demoMode = true,
        selectedCategory = ExploreCategory.FOOD, radiusMeters = 3000, userLatLon = 7.0644 to 125.6079,
        accuracyMeters = 28f, hasGpsFix = true, isSearchingGps = false, isImprovingAccuracy = false,
        isLastKnownLocation = true, locationGranted = true, gpsResolution = null, gpsSettingsDisabled = false,
        userPannedAway = true, recenterToken = 0, placesState = ExplorePlacesState.Populated(samplePlaces, true),
        selectedPlace = null, pinnedPlaceIds = emptySet(), bookmarks = emptyList(), guideChats = emptyList(),
        guideState = GuideChatState.Idle, guideFollowUp = GuideChatFollowUp(), isSpeaking = false,
        onPermissionResult = {}, onScreenResumedChange = {}, onGpsResolutionResult = {},
        onSelectCategory = {}, onSelectRadius = {}, onWidenRadius = {}, onResetFilters = {},
        onUserPannedMap = {}, onRecenter = {}, onRetryPlaces = {}, onSelectPlace = {}, onToggleBookmark = {},
        onAskGuide = {}, onRetryGuide = {}, onSpeak = {}, onStopSpeak = {}
    )
}

@Preview(name = "Wellness Light", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun PreviewWellnessLight() = KuyogLiveTheme(ThemeMode.LIGHT) {
    WellnessScreen(
        mascot = MascotKind.KUYO, reduceMotion = true, demoMode = false, hydrationGoalMl = 2000,
        period = WellnessPeriod.TODAY, searchQuery = "squat", discoveryState = sampleWellnessOutcome,
        timerPhase = TimerPhase.RUNNING, countdownValue = 3, remainingSeconds = 32,
        totalStepSeconds = 40, restSecondsLeft = 30,
        cheerState = WellnessCheerState(message = "Halfway there. Steady pace.", isCheerJump = false),
        workoutLogs = listOf(WorkoutLogEntity(ownerUserId = "p", routineTitle = "LOWER BODY", exercisesSummary = "Bodyweight Squat", targetSeconds = 40, completedSeconds = 40, status = "COMPLETED", caloriesBurned = 24, hydrationMlAdded = 750, restMinutes = 5, typedRequest = "squat", exerciseName = "Bodyweight Squat")),
        isSpeaking = false, onSelectPeriod = {}, onSearchQueryChange = {}, onSubmitSearch = {}, onRetrySearch = {},
        onReadyStart = {}, onPause = {}, onResume = {}, onResetTimer = {}, onStopEarly = {},
        onRest30Seconds = {}, onEndWorkoutEarly = {}, onLogHydration = {}, onLogRest = {},
        onSpeak = {}, onStopSpeak = {}
    )
}

@Preview(name = "Wellness Dark", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun PreviewWellnessDark() = KuyogLiveTheme(ThemeMode.DARK) {
    WellnessScreen(
        mascot = MascotKind.YOGI, reduceMotion = true, demoMode = false, hydrationGoalMl = 2000,
        period = WellnessPeriod.WEEK, searchQuery = "tight shoulders", discoveryState = sampleAiVerifiedOutcome,
        timerPhase = TimerPhase.TIRED_PROMPT, countdownValue = 3, remainingSeconds = 20,
        totalStepSeconds = 35, restSecondsLeft = 30, cheerState = WellnessCheerState(), workoutLogs = emptyList(), isSpeaking = false,
        onSelectPeriod = {}, onSearchQueryChange = {}, onSubmitSearch = {}, onRetrySearch = {},
        onReadyStart = {}, onPause = {}, onResume = {}, onResetTimer = {}, onStopEarly = {},
        onRest30Seconds = {}, onEndWorkoutEarly = {}, onLogHydration = {}, onLogRest = {},
        onSpeak = {}, onStopSpeak = {}
    )
}

@Preview(name = "Scan Light", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun PreviewScanLight() = KuyogLiveTheme(ThemeMode.LIGHT) {
    ScanScreen(
        mascot = MascotKind.KUYO, reduceMotion = true, demoMode = false, dailyCalorieGoal = 2000,
        mode = ScanMode.COOK,
        uiState = ScanUiState.Ready(
            ScanResult.Cook(
                title = "Steamed Vegetables & Rice",
                summary = "Wash and slice fresh produce evenly for tender-crisp steaming.",
                ingredients = listOf("Steamed rice", "Mixed greens"),
                steps = listOf("Warm pan calmly.", "Fold in greens."),
                calories = 420, protein = 22, carbs = 52, fat = 10,
                portionNote = "One standard bowl."
            )
        ),
        previewBitmap = null, scanHistory = emptyList(), isSpeaking = false,
        onSelectMode = {}, onGalleryUri = {}, onCaptureFile = {}, onRecheckDiagnose = {},
        onAnswerFollowUp = {}, onSaveToHistory = {}, onClearForRetake = {},
        onRetry = {}, onSpeak = {}, onStopSpeak = {}
    )
}

@Preview(name = "Scan Dark", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun PreviewScanDark() = KuyogLiveTheme(ThemeMode.DARK) {
    ScanScreen(
        mascot = MascotKind.YOGI, reduceMotion = true, demoMode = true, dailyCalorieGoal = 2000,
        mode = ScanMode.IDENTIFY,
        uiState = ScanUiState.Unclear(
            reason = "The image appears too dark to confirm fine details.",
            tips = listOf("Move closer", "Increase room light", "Hold camera steady")
        ),
        previewBitmap = null, scanHistory = emptyList(),
        isSpeaking = false, onSelectMode = {}, onGalleryUri = {}, onCaptureFile = {},
        onRecheckDiagnose = {}, onAnswerFollowUp = {}, onSaveToHistory = {}, onClearForRetake = {},
        onRetry = {}, onSpeak = {}, onStopSpeak = {}
    )
}

@Preview(name = "Play Light", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun PreviewPlayLight() = KuyogLiveTheme(ThemeMode.LIGHT) {
    PlayScreen(mascot = MascotKind.KUYO, reduceMotion = true, soundMuted = false, demoMode = false, onClose = {})
}

@Preview(name = "Play Dark", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun PreviewPlayDark() = KuyogLiveTheme(ThemeMode.DARK) {
    PlayScreen(mascot = MascotKind.YOGI, reduceMotion = true, soundMuted = false, demoMode = false, onClose = {})
}

@Preview(name = "Settings Light", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun PreviewSettingsLight() = KuyogLiveTheme(ThemeMode.LIGHT) {
    SettingsScreen(
        user = LocalUserEntity("u1", "elena@kuyog.local", "Elena", "", ""),
        preferences = UserPreferences(),
        storageCounts = StorageCounts(chats = 4, workouts = 3, scans = 2, bookmarks = 1),
        onBack = {}, onSetThemeMode = {}, onSetReduceMotion = {}, onSetAppLanguage = {},
        onSetMascot = {}, onSetVoiceGender = {}, onSetAutoSpeak = {}, onSetSoundMuted = {},
        onSetDemoMode = {}, onSaveApiKey = {}, onUpdateProfileAndGoals = { _, _, _, _ -> },
        onClearHistory = {}, onReplayOnboarding = {}, onOpenPlay = {}, onLogOut = {}, onDeleteAllData = {}
    )
}

@Preview(name = "Settings Dark", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun PreviewSettingsDark() = KuyogLiveTheme(ThemeMode.DARK) {
    SettingsScreen(
        user = LocalUserEntity("u1", "elena@kuyog.local", "Elena", "", ""),
        preferences = UserPreferences(themeMode = ThemeMode.DARK, demoMode = true),
        storageCounts = StorageCounts(chats = 4, workouts = 3, scans = 2, bookmarks = 1),
        onBack = {}, onSetThemeMode = {}, onSetReduceMotion = {}, onSetAppLanguage = {},
        onSetMascot = {}, onSetVoiceGender = {}, onSetAutoSpeak = {}, onSetSoundMuted = {},
        onSetDemoMode = {}, onSaveApiKey = {}, onUpdateProfileAndGoals = { _, _, _, _ -> },
        onClearHistory = {}, onReplayOnboarding = {}, onOpenPlay = {}, onLogOut = {}, onDeleteAllData = {}
    )
}

@Preview(name = "Standard States Light", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun PreviewStatesLight() = KuyogLiveTheme(ThemeMode.LIGHT) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp)
        ) {
            EmptyStateCard(onReset = {})
            ErrorStateCard(message = "Unable to reach the service right now.", onRetry = {})
            MascotLoadingCard(kind = MascotKind.KUYO, message = "Preparing companion response...", reduceMotion = true)
        }
    }
}

@Preview(name = "Standard States Dark", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun PreviewStatesDark() = KuyogLiveTheme(ThemeMode.DARK) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp)
        ) {
            EmptyStateCard(onReset = {})
            ErrorStateCard(message = "Unable to reach the service right now.", onRetry = {})
            MascotLoadingCard(kind = MascotKind.YOGI, message = "Preparing companion response...", reduceMotion = true)
        }
    }
}
