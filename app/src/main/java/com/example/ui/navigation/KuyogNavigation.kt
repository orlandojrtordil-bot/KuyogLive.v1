package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.AppViewModel
import com.example.KuyogAppContainer
import com.example.LaunchDestination
import com.example.ui.components.FloatingPillBottomBar
import com.example.ui.components.MainNavTab
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.ExploreViewModel
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HomeViewModel
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PlayScreen
import com.example.ui.screens.ScanMode
import com.example.ui.screens.ScanScreen
import com.example.ui.screens.ScanViewModel
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SignInScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.WellnessScreen
import com.example.ui.screens.WellnessViewModel
import kotlinx.serialization.Serializable

@Serializable
data object SplashRoute

@Serializable
data class OnboardingRoute(val fromSettings: Boolean = false)

@Serializable
data object SignInRoute

@Serializable
data object MainTabsRoute

@Serializable
data object PlayRoute

@Serializable
data object SettingsRoute

@Composable
fun KuyogAppNavigation(
    container: KuyogAppContainer,
    appViewModel: AppViewModel
) {
    val navController = rememberNavController()
    val prefs by appViewModel.preferences.collectAsStateWithLifecycle()
    val currentUser by appViewModel.currentUser.collectAsStateWithLifecycle()
    val authError by appViewModel.authError.collectAsStateWithLifecycle()
    val authBusy by appViewModel.authBusy.collectAsStateWithLifecycle()
    val preloadProgress by appViewModel.preloadProgress.collectAsStateWithLifecycle()
    val launchDestination by appViewModel.launchDestination.collectAsStateWithLifecycle()
    val isSpeaking by appViewModel.isSpeaking.collectAsStateWithLifecycle()
    val storageCounts by appViewModel.storageCounts.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = SplashRoute
    ) {
        composable<SplashRoute> {
            SplashScreen(
                preloadProgress = preloadProgress,
                destination = launchDestination,
                reduceMotion = prefs.reduceMotion,
                soundMuted = prefs.soundMuted,
                onStartPreload = { appViewModel.runSplashPreload() },
                onFinished = { dest ->
                    val targetRoute: Any = when (dest) {
                        LaunchDestination.ONBOARDING -> OnboardingRoute(fromSettings = false)
                        LaunchDestination.SIGN_IN -> SignInRoute
                        LaunchDestination.HOME -> MainTabsRoute
                    }
                    navController.navigate(targetRoute) {
                        popUpTo(SplashRoute) { inclusive = true }
                    }
                }
            )
        }

        composable<OnboardingRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<OnboardingRoute>()
            OnboardingScreen(
                initialMascot = prefs.selectedMascot,
                reduceMotion = prefs.reduceMotion,
                onFinish = { selectedMascot ->
                    appViewModel.completeOnboarding(selectedMascot) { hasSession ->
                        if (route.fromSettings) {
                            navController.popBackStack()
                        } else {
                            val next: Any = if (hasSession) MainTabsRoute else SignInRoute
                            navController.navigate(next) {
                                popUpTo<OnboardingRoute> { inclusive = true }
                            }
                        }
                    }
                }
            )
        }

        composable<SignInRoute> {
            SignInScreen(
                selectedMascot = prefs.selectedMascot,
                reduceMotion = prefs.reduceMotion,
                isBusy = authBusy,
                errorMessage = authError,
                onClearError = { appViewModel.clearAuthError() },
                onSignIn = { login, password, remember ->
                    appViewModel.signIn(login, password, remember) {
                        navController.navigate(MainTabsRoute) {
                            popUpTo<SignInRoute> { inclusive = true }
                        }
                    }
                },
                onRegister = { login, displayName, password, remember ->
                    appViewModel.register(login, displayName, password, remember) {
                        navController.navigate(MainTabsRoute) {
                            popUpTo<SignInRoute> { inclusive = true }
                        }
                    }
                },
                onContinueAsGuest = {
                    appViewModel.continueAsGuest {
                        navController.navigate(MainTabsRoute) {
                            popUpTo<SignInRoute> { inclusive = true }
                        }
                    }
                }
            )
        }

        composable<MainTabsRoute> {
            val ownerId = appViewModel.activeOwnerId()
            MainTabsShell(
                container = container,
                appViewModel = appViewModel,
                ownerId = ownerId,
                displayName = currentUser?.displayName ?: "Guest",
                isSpeaking = isSpeaking,
                onOpenSettings = { navController.navigate(SettingsRoute) },
                onOpenPlay = { navController.navigate(PlayRoute) }
            )
        }

        composable<PlayRoute> {
            PlayScreen(
                mascot = prefs.selectedMascot,
                reduceMotion = prefs.reduceMotion,
                soundMuted = prefs.soundMuted,
                demoMode = prefs.demoMode,
                onClose = { navController.popBackStack() }
            )
        }

        composable<SettingsRoute> {
            SettingsScreen(
                user = currentUser,
                preferences = prefs,
                storageCounts = storageCounts,
                onBack = { navController.popBackStack() },
                onSetThemeMode = appViewModel::setThemeMode,
                onSetReduceMotion = appViewModel::setReduceMotion,
                onSetAppLanguage = appViewModel::setAppLanguage,
                onSetSearchScope = appViewModel::setDefaultSearchScope,
                onSetMascot = appViewModel::setMascot,
                onSetVoiceGender = appViewModel::setVoiceGender,
                onSetAutoSpeak = appViewModel::setAutoSpeak,
                onSetSoundMuted = appViewModel::setSoundMuted,
                onSetDemoMode = appViewModel::setDemoMode,
                onSaveApiKey = appViewModel::saveOptionalApiKey,
                onUpdateProfileAndGoals = appViewModel::updateProfileAndGoals,
                onClearHistory = appViewModel::clearHistory,
                onReplayOnboarding = {
                    navController.navigate(OnboardingRoute(fromSettings = true))
                },
                onOpenPlay = { navController.navigate(PlayRoute) },
                onLogOut = {
                    appViewModel.logOut {
                        navController.navigate(SignInRoute) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                },
                onDeleteAllData = {
                    appViewModel.deleteAllUserData {
                        navController.navigate(OnboardingRoute(fromSettings = false)) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun MainTabsShell(
    container: KuyogAppContainer,
    appViewModel: AppViewModel,
    ownerId: String,
    displayName: String,
    isSpeaking: Boolean,
    onOpenSettings: () -> Unit,
    onOpenPlay: () -> Unit
) {
    val context = LocalContext.current
    val prefs by appViewModel.preferences.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableStateOf(MainNavTab.HOME) }

    BackHandler(enabled = selectedTab != MainNavTab.HOME) {
        selectedTab = MainNavTab.HOME
    }

    val homeVm: HomeViewModel = viewModel(
        key = "home_$ownerId",
        factory = HomeViewModel.factory(container) { ownerId }
    )
    val exploreVm: ExploreViewModel = viewModel(
        key = "explore_$ownerId",
        factory = ExploreViewModel.factory(container) { ownerId }
    )
    val wellnessVm: WellnessViewModel = viewModel(
        key = "wellness_$ownerId",
        factory = WellnessViewModel.factory(container) { ownerId }
    )
    val scanVm: ScanViewModel = viewModel(
        key = "scan_$ownerId",
        factory = ScanViewModel.factory(container) { ownerId }
    )

    Scaffold(
        contentWindowInsets = WindowInsets.statusBars,
        bottomBar = {
            FloatingPillBottomBar(
                selectedTab = selectedTab,
                onSelectTab = { tab ->
                    appViewModel.stopSpeaking()
                    selectedTab = tab
                }
            )
        }
    ) { innerPadding ->
        val topOnlyPadding = PaddingValues(
            top = innerPadding.calculateTopPadding()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(topOnlyPadding)
        ) {
            when (selectedTab) {
                MainNavTab.HOME -> {
                    val playgroundState by homeVm.playgroundState.collectAsStateWithLifecycle()
                    val bubble by homeVm.bubbleText.collectAsStateWithLifecycle()
                    val squash by homeVm.squashPulse.collectAsStateWithLifecycle()
                    val replyState by homeVm.replyState.collectAsStateWithLifecycle()
                    val recentMoods by homeVm.recentMoods.collectAsStateWithLifecycle()

                    androidx.compose.runtime.LaunchedEffect(isSpeaking) {
                        homeVm.updateTtsSpeaking(isSpeaking)
                    }

                    HomeScreen(
                        displayName = displayName,
                        mascot = prefs.selectedMascot,
                        playgroundState = playgroundState,
                        bubbleText = bubble,
                        squashPulse = squash,
                        replyState = replyState,
                        recentMoods = recentMoods,
                        reduceMotion = prefs.reduceMotion,
                        soundMuted = prefs.soundMuted,
                        demoMode = prefs.demoMode,
                        isSpeaking = isSpeaking,
                        onToggleMute = { appViewModel.setSoundMuted(!prefs.soundMuted) },
                        onOpenSettings = onOpenSettings,
                        onTouchReaction = { homeVm.onTouchReaction(it, prefs.soundMuted) },
                        onTypingOrImeChange = homeVm::updateInputPauseState,
                        onScreenResumedChange = homeVm::updateScreenResumed,
                        onSubmitPrompt = { rawPrompt ->
                            if (com.example.data.wellness.WellnessCatalog.looksLikeExerciseRequest(rawPrompt)) {
                                appViewModel.stopSpeaking()
                                selectedTab = MainNavTab.WELLNESS
                                wellnessVm.searchExercise(rawPrompt)
                            } else {
                                homeVm.sendCompanionMessage(rawPrompt, prefs.selectedMascot, prefs.autoSpeak)
                            }
                        },
                        onRetryPrompt = { homeVm.retryLastMessage(prefs.selectedMascot, prefs.autoSpeak) },
                        onSpeak = appViewModel::speak,
                        onStopSpeak = appViewModel::stopSpeaking,
                        onSaveCheckIn = homeVm::saveCalmCheckIn,
                        onOpenExplore = { selectedTab = MainNavTab.EXPLORE },
                        onOpenWellness = { selectedTab = MainNavTab.WELLNESS },
                        onOpenScanCook = {
                            scanVm.selectMode(ScanMode.COOK)
                            selectedTab = MainNavTab.SCAN
                        },
                        onOpenPlay = onOpenPlay
                    )
                }

                MainNavTab.EXPLORE -> {
                    val cat by exploreVm.selectedCategory.collectAsStateWithLifecycle()
                    val radius by exploreVm.radiusMeters.collectAsStateWithLifecycle()
                    val latLon by exploreVm.userLatLon.collectAsStateWithLifecycle()
                    val accuracyMeters by exploreVm.accuracyMeters.collectAsStateWithLifecycle()
                    val hasGps by exploreVm.hasGpsFix.collectAsStateWithLifecycle()
                    val isSearchingGps by exploreVm.isSearchingGps.collectAsStateWithLifecycle()
                    val isImprovingAccuracy by exploreVm.isImprovingAccuracy.collectAsStateWithLifecycle()
                    val isLastKnown by exploreVm.isLastKnownLocation.collectAsStateWithLifecycle()
                    val locGranted by exploreVm.locationPermissionGranted.collectAsStateWithLifecycle()
                    val gpsResolution by exploreVm.gpsResolution.collectAsStateWithLifecycle()
                    val gpsDisabled by exploreVm.gpsSettingsDisabled.collectAsStateWithLifecycle()
                    val userPanned by exploreVm.userPannedAway.collectAsStateWithLifecycle()
                    val recenterToken by exploreVm.recenterToken.collectAsStateWithLifecycle()
                    val placesState by exploreVm.placesState.collectAsStateWithLifecycle()
                    val selectedPlace by exploreVm.selectedPlace.collectAsStateWithLifecycle()
                    val pinnedPlaceIds by exploreVm.pinnedPlaceIds.collectAsStateWithLifecycle()
                    val bookmarks by exploreVm.bookmarks.collectAsStateWithLifecycle()
                    val guideChats by exploreVm.guideChats.collectAsStateWithLifecycle()
                    val guideState by exploreVm.guideState.collectAsStateWithLifecycle()
                    val guideFollowUp by exploreVm.guideFollowUp.collectAsStateWithLifecycle()

                    ExploreScreen(
                        mascot = prefs.selectedMascot,
                        reduceMotion = prefs.reduceMotion,
                        demoMode = prefs.demoMode,
                        selectedCategory = cat,
                        radiusMeters = radius,
                        userLatLon = latLon,
                        accuracyMeters = accuracyMeters,
                        hasGpsFix = hasGps,
                        isSearchingGps = isSearchingGps,
                        isImprovingAccuracy = isImprovingAccuracy,
                        isLastKnownLocation = isLastKnown,
                        locationGranted = locGranted,
                        gpsResolution = gpsResolution,
                        gpsSettingsDisabled = gpsDisabled,
                        userPannedAway = userPanned,
                        recenterToken = recenterToken,
                        placesState = placesState,
                        selectedPlace = selectedPlace,
                        pinnedPlaceIds = pinnedPlaceIds,
                        bookmarks = bookmarks,
                        guideChats = guideChats,
                        guideState = guideState,
                        guideFollowUp = guideFollowUp,
                        isSpeaking = isSpeaking,
                        onPermissionResult = exploreVm::onPermissionUpdated,
                        onScreenResumedChange = exploreVm::onScreenResumed,
                        onGpsResolutionResult = exploreVm::onGpsResolutionResult,
                        onSelectCategory = exploreVm::selectCategory,
                        onSelectRadius = exploreVm::selectRadius,
                        onWidenRadius = exploreVm::widenRadiusFromGuide,
                        onResetFilters = exploreVm::resetFilters,
                        onUserPannedMap = exploreVm::onUserPannedMap,
                        onRecenter = exploreVm::recenterAndSearch,
                        onRetryPlaces = exploreVm::refreshPlaces,
                        onSelectPlace = exploreVm::selectPlace,
                        onToggleBookmark = exploreVm::toggleBookmark,
                        onAskGuide = { exploreVm.askGuide(it, prefs.autoSpeak) },
                        onRetryGuide = { exploreVm.retryGuide(prefs.autoSpeak) },
                        onSpeak = appViewModel::speak,
                        onStopSpeak = appViewModel::stopSpeaking
                    )
                }

                MainNavTab.SCAN -> {
                    val mode by scanVm.mode.collectAsStateWithLifecycle()
                    val uiState by scanVm.uiState.collectAsStateWithLifecycle()
                    val previewBitmap by scanVm.previewBitmap.collectAsStateWithLifecycle()
                    val scanHistory by scanVm.scanHistory.collectAsStateWithLifecycle()

                    ScanScreen(
                        mascot = prefs.selectedMascot,
                        reduceMotion = prefs.reduceMotion,
                        demoMode = prefs.demoMode,
                        dailyCalorieGoal = prefs.dailyCalorieGoal,
                        mode = mode,
                        uiState = uiState,
                        previewBitmap = previewBitmap,
                        scanHistory = scanHistory,
                        isSpeaking = isSpeaking,
                        onSelectMode = scanVm::selectMode,
                        onGalleryUri = { uri -> scanVm.analyzeGalleryUri(context, uri, prefs.autoSpeak) },
                        onCaptureFile = { file -> scanVm.analyzeCapturedFile(context, file, prefs.autoSpeak) },
                        onRecheckDiagnose = { checks -> scanVm.recheckDiagnoseWithChecks(checks, null, prefs.autoSpeak) },
                        onAnswerFollowUp = { chip -> scanVm.answerFollowUp(chip, prefs.autoSpeak) },
                        onSaveToHistory = scanVm::saveCurrentToHistory,
                        onClearForRetake = scanVm::clearForRetake,
                        onRetry = scanVm::retryLast,
                        onSpeak = appViewModel::speak,
                        onStopSpeak = appViewModel::stopSpeaking
                    )
                }

                MainNavTab.WELLNESS -> {
                    val period by wellnessVm.period.collectAsStateWithLifecycle()
                    val searchQuery by wellnessVm.searchQuery.collectAsStateWithLifecycle()
                    val discoveryState by wellnessVm.discoveryState.collectAsStateWithLifecycle()
                    val timerPhase by wellnessVm.timerPhase.collectAsStateWithLifecycle()
                    val countdown by wellnessVm.countdownValue.collectAsStateWithLifecycle()
                    val remaining by wellnessVm.remainingSeconds.collectAsStateWithLifecycle()
                    val totalStep by wellnessVm.totalStepSeconds.collectAsStateWithLifecycle()
                    val restLeft by wellnessVm.restSecondsLeft.collectAsStateWithLifecycle()
                    val cheerState by wellnessVm.cheerState.collectAsStateWithLifecycle()
                    val logs by wellnessVm.workoutLogs.collectAsStateWithLifecycle()

                    WellnessScreen(
                        mascot = prefs.selectedMascot,
                        reduceMotion = prefs.reduceMotion,
                        demoMode = prefs.demoMode,
                        hydrationGoalMl = prefs.dailyHydrationMlGoal,
                        period = period,
                        searchQuery = searchQuery,
                        discoveryState = discoveryState,
                        timerPhase = timerPhase,
                        countdownValue = countdown,
                        remainingSeconds = remaining,
                        totalStepSeconds = totalStep,
                        restSecondsLeft = restLeft,
                        cheerState = cheerState,
                        workoutLogs = logs,
                        isSpeaking = isSpeaking,
                        onSelectPeriod = wellnessVm::selectPeriod,
                        onSearchQueryChange = wellnessVm::updateSearchQuery,
                        onSubmitSearch = wellnessVm::searchExercise,
                        onRetrySearch = wellnessVm::retryLastSearch,
                        onReadyStart = wellnessVm::startReadyCountdown,
                        onPause = wellnessVm::pauseTimer,
                        onResume = wellnessVm::resumeTimer,
                        onResetTimer = wellnessVm::resetTimer,
                        onStopEarly = wellnessVm::requestStopEarly,
                        onRest30Seconds = wellnessVm::startRest30Seconds,
                        onEndWorkoutEarly = wellnessVm::endWorkoutEarly,
                        onLogHydration = { wellnessVm.logHydration(250) },
                        onLogRest = { wellnessVm.logCalmRest(5) },
                        onSpeak = appViewModel::speak,
                        onStopSpeak = appViewModel::stopSpeaking
                    )
                }
            }
        }
    }
}
