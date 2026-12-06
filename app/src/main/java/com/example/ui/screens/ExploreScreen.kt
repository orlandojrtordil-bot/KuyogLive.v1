package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.explore.ExploreCategory
import com.example.data.explore.NearbyPlace
import com.example.data.local.ChatMessageEntity
import com.example.data.local.PlaceBookmarkEntity
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.ExploreMapCard
import com.example.ui.components.KuyogCard
import com.example.ui.components.MascotLoadingCard
import com.example.ui.components.OverlineLabel
import com.example.ui.components.PillPrimaryButton
import com.example.ui.components.PillSearchInput
import com.example.ui.components.PillSecondaryButton
import com.example.ui.components.SpeakStopIconButton
import com.example.ui.mascot.MascotKind
import com.example.ui.mascot.MascotPose
import com.example.ui.theme.LocalKuyogColors
import com.example.ui.theme.TabularNumberTextStyle
import com.google.android.gms.common.api.ResolvableApiException
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    mascot: MascotKind,
    reduceMotion: Boolean,
    demoMode: Boolean,
    selectedCategory: ExploreCategory,
    radiusMeters: Int,
    userLatLon: Pair<Double, Double>,
    accuracyMeters: Float?,
    hasGpsFix: Boolean,
    isSearchingGps: Boolean,
    isImprovingAccuracy: Boolean,
    isLastKnownLocation: Boolean,
    locationGranted: Boolean,
    gpsResolution: ResolvableApiException?,
    gpsSettingsDisabled: Boolean,
    userPannedAway: Boolean,
    recenterToken: Int,
    placesState: ExplorePlacesState,
    selectedPlace: NearbyPlace?,
    pinnedPlaceIds: Set<String>,
    bookmarks: List<PlaceBookmarkEntity>,
    guideChats: List<ChatMessageEntity>,
    guideState: GuideChatState,
    guideFollowUp: GuideChatFollowUp,
    isSpeaking: Boolean,
    onPermissionResult: (Boolean) -> Unit,
    onScreenResumedChange: (Boolean) -> Unit,
    onGpsResolutionResult: (Boolean) -> Unit,
    onSelectCategory: (ExploreCategory) -> Unit,
    onSelectRadius: (Int) -> Unit,
    onWidenRadius: () -> Unit,
    onResetFilters: () -> Unit,
    onUserPannedMap: () -> Unit,
    onRecenter: () -> Unit,
    onRetryPlaces: () -> Unit,
    onSelectPlace: (NearbyPlace?) -> Unit,
    onToggleBookmark: (NearbyPlace) -> Unit,
    onAskGuide: (String) -> Unit,
    onRetryGuide: () -> Unit,
    onSpeak: (String) -> Unit,
    onStopSpeak: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val ext = LocalKuyogColors.current
    var guideQuery by remember { mutableStateOf("") }
    var permissionRequestedOnce by rememberSaveable { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        permissionRequestedOnce = true
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        onPermissionResult(granted)
    }

    val gpsSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        onGpsResolutionResult(result.resultCode == Activity.RESULT_OK)
    }

    // Lifecycle observer for starting/stopping continuous location updates strictly on RESUMED/PAUSE
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                        PackageManager.PERMISSION_GRANTED
                    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                        PackageManager.PERMISSION_GRANTED
                    onPermissionResult(coarse || fine)
                    onScreenResumedChange(true)
                }
                Lifecycle.Event.ON_PAUSE -> onScreenResumedChange(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            onScreenResumedChange(false)
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (coarse || fine) {
            onPermissionResult(true)
        } else {
            val activity = context.findActivity()
            val showRationale = activity != null && (
                ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.ACCESS_FINE_LOCATION) ||
                    ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.ACCESS_COARSE_LOCATION)
                )
            if (!showRationale && !permissionRequestedOnce) {
                permissionRequestedOnce = true
                permLauncher.launch(
                    arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
                )
            } else {
                onPermissionResult(false)
            }
        }
    }

    val populatedPlaces = (placesState as? ExplorePlacesState.Populated)?.places.orEmpty()
    val activity = remember(context) { context.findActivity() }
    val showRationale = activity != null && (
        ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.ACCESS_FINE_LOCATION) ||
            ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.ACCESS_COARSE_LOCATION)
        )
    val permanentlyDenied = !locationGranted && permissionRequestedOnce && !showRationale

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
            .testTag("explore_screen")
    ) {
        if (demoMode) {
            item { DemoModeBanner() }
        }

        item {
            Column {
                OverlineLabel(text = "EXPLORE NEARBY")
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Local Places & Guide",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Permission Denied Rationale / Settings Card
        if (!locationGranted) {
            item {
                KuyogCard(modifier = Modifier.testTag("explore_permission_card")) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Precise location needed for nearby discovery",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (permanentlyDenied) {
                                    "Location access was denied. Enable Location for KuyogLive in Android Settings so your live pin and distances are accurate."
                                } else {
                                    "KuyogLive uses high-accuracy GPS while Explore is open to pin your exact position and calculate walking distances."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            if (permanentlyDenied) {
                                PillPrimaryButton(
                                    text = "Open Settings",
                                    onClick = {
                                        val intent = Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.fromParts("package", context.packageName, null)
                                        )
                                        context.startActivity(intent)
                                    },
                                    showArrow = false,
                                    testTag = "explore_open_settings_button"
                                )
                            } else {
                                PillPrimaryButton(
                                    text = "Grant Location Access",
                                    onClick = {
                                        permissionRequestedOnce = true
                                        permLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_COARSE_LOCATION,
                                                Manifest.permission.ACCESS_FINE_LOCATION
                                            )
                                        )
                                    },
                                    showArrow = false,
                                    testTag = "explore_grant_location_button"
                                )
                            }
                        }
                    }
                }
            }
        }

        // GPS Disabled Prompt Card
        if (locationGranted && gpsSettingsDisabled) {
            item {
                KuyogCard(modifier = Modifier.testTag("explore_gps_off_card")) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "GPS is turned off",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Turn on high-accuracy device location for live updates.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        PillSecondaryButton(
                            text = "Turn On GPS",
                            onClick = {
                                val res = gpsResolution
                                if (res != null) {
                                    gpsSettingsLauncher.launch(
                                        IntentSenderRequest.Builder(res.resolution).build()
                                    )
                                } else {
                                    context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                }
                            },
                            leadingIcon = Icons.Rounded.Settings,
                            testTag = "explore_turn_on_gps_button"
                        )
                    }
                }
            }
        }

        // Category Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ExploreCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { onSelectCategory(cat) },
                        label = { Text(cat.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("explore_cat_${cat.name.lowercase()}")
                    )
                }
            }
        }

        // Radius Chips
        item {
            val radii = listOf(1000 to "1 km", 3000 to "3 km", 5000 to "5 km", 10000 to "10 km")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(radii) { (meters, label) ->
                    FilterChip(
                        selected = radiusMeters == meters,
                        onClick = { onSelectRadius(meters) },
                        label = { Text(label, style = TabularNumberTextStyle) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }
        }

        // Map Card (Google Maps Compose with osmdroid fallback)
        item {
            ExploreMapCard(
                userLatLon = userLatLon,
                accuracyMeters = accuracyMeters,
                hasGpsFix = hasGpsFix,
                isLastKnownLocation = isLastKnownLocation,
                isImprovingAccuracy = isImprovingAccuracy,
                locationGranted = locationGranted,
                userPannedAway = userPannedAway,
                recenterToken = recenterToken,
                places = populatedPlaces,
                selectedPlace = selectedPlace,
                pinnedPlaceIds = pinnedPlaceIds,
                onUserPanned = onUserPannedMap,
                onRecenterClick = {
                    if (!locationGranted) {
                        permissionRequestedOnce = true
                        permLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            )
                        )
                    } else {
                        onRecenter()
                    }
                },
                onSelectPlace = { onSelectPlace(it) }
            )
        }

        // Acquiring initial GPS fix state
        if (locationGranted && !hasGpsFix && isSearchingGps) {
            item {
                MascotLoadingCard(
                    kind = mascot,
                    message = "Searching for accurate GPS signal...",
                    reduceMotion = reduceMotion,
                    pose = MascotPose.POINT
                )
            }
        } else if (locationGranted && !hasGpsFix && !isSearchingGps) {
            item {
                ErrorStateCard(
                    message = "No GPS fix received yet. Step near a window or open area and tap Retry.",
                    onRetry = onRecenter
                )
            }
        }

        // Places List / Loading / Empty / Error
        when (placesState) {
            ExplorePlacesState.Idle, ExplorePlacesState.Loading -> {
                item {
                    MascotLoadingCard(
                        kind = mascot,
                        message = "Searching nearby ${selectedCategory.label.lowercase()}...",
                        reduceMotion = reduceMotion,
                        pose = MascotPose.POINT
                    )
                }
            }
            ExplorePlacesState.Empty -> {
                item {
                    EmptyStateCard(
                        title = "No matching results",
                        subtitle = "No ${selectedCategory.label.lowercase()} found within ${radiusMeters / 1000} km.",
                        resetLabel = "Reset Filters",
                        onReset = onResetFilters
                    )
                }
            }
            is ExplorePlacesState.Error -> {
                item {
                    ErrorStateCard(
                        message = placesState.message,
                        onRetry = onRetryPlaces
                    )
                }
            }
            is ExplorePlacesState.Populated -> {
                item {
                    OverlineLabel(text = "NEARBY RESULTS (${placesState.places.size})")
                }
                items(placesState.places.take(8), key = { it.osmId }) { place ->
                    val isBookmarked = bookmarks.any { it.osmId == place.osmId }
                    val isPinnedByGuide = pinnedPlaceIds.contains(place.osmId)
                    KuyogCard(onClick = { onSelectPlace(place) }) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = place.name,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isPinnedByGuide) {
                                        Spacer(Modifier.width(8.dp))
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = "Guide Match",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = place.etaLabel,
                                    style = MaterialTheme.typography.bodySmall.merge(TabularNumberTextStyle),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = place.hours,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onToggleBookmark(place) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = if (isBookmarked) "Remove bookmark" else "Save bookmark",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Compact Guide Chat Card synced with the Map
        item {
            val quickPrompts = listOf(
                "Nearest ${selectedCategory.label.lowercase()}",
                "Food near me",
                "Best time to visit?",
                "Local etiquette"
            )
            KuyogCard {
                OverlineLabel(text = "GUIDE CHAT")
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Ask About Nearby Places",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickPrompts) { qp ->
                        AssistChip(
                            onClick = { onAskGuide(qp) },
                            label = { Text(qp) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                PillSearchInput(
                    value = guideQuery,
                    onValueChange = { guideQuery = it },
                    placeholder = "Ask about nearby spots, hours, or routes...",
                    leadingIcon = Icons.AutoMirrored.Rounded.Chat,
                    onSubmit = {
                        val q = guideQuery.trim()
                        if (q.isNotEmpty()) {
                            onAskGuide(q)
                            guideQuery = ""
                        }
                    },
                    onClearClick = {
                        onStopSpeak()
                        guideQuery = ""
                    },
                    testTag = "explore_guide_input"
                )

                when (guideState) {
                    GuideChatState.Idle -> Unit
                    GuideChatState.Loading -> {
                        Spacer(Modifier.height(12.dp))
                        MascotLoadingCard(
                            kind = mascot,
                            message = "Checking nearby places...",
                            reduceMotion = reduceMotion,
                            pose = MascotPose.THINK
                        )
                    }
                    is GuideChatState.Error -> {
                        Spacer(Modifier.height(12.dp))
                        ErrorStateCard(message = guideState.message, onRetry = onRetryGuide)
                    }
                }

                val latestModel = guideChats.lastOrNull { it.role == "MODEL" }
                if (latestModel != null) {
                    val savedListItems = remember(latestModel.id, latestModel.structuredJson) {
                        extractGuideListItems(latestModel.structuredJson)
                    }
                    val activeListItems = if (guideFollowUp.listItems.isNotEmpty()) guideFollowUp.listItems else savedListItems
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ext.subtleSurface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = latestModel.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                SpeakStopIconButton(
                                    isSpeaking = isSpeaking,
                                    onSpeak = {
                                        val speakPayload = buildString {
                                            append(latestModel.text)
                                            if (activeListItems.isNotEmpty()) {
                                                append(" ")
                                                append(activeListItems.joinToString(". "))
                                            }
                                        }
                                        onSpeak(speakPayload)
                                    },
                                    onStop = onStopSpeak
                                )
                            }

                            if (activeListItems.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    activeListItems.forEachIndexed { idx, rowText ->
                                        Row(
                                            verticalAlignment = Alignment.Top,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    MaterialTheme.colorScheme.surface,
                                                    RoundedCornerShape(12.dp)
                                                )
                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = "${idx + 1}.",
                                                style = MaterialTheme.typography.labelMedium.merge(TabularNumberTextStyle),
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = rowText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            if (!guideFollowUp.clarifyingQuestion.isNullOrBlank()) {
                                Text(
                                    text = guideFollowUp.clarifyingQuestion,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (guideFollowUp.suggestionChips.isNotEmpty()) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(guideFollowUp.suggestionChips) { chip ->
                                            AssistChip(
                                                onClick = { onAskGuide(chip) },
                                                label = { Text(chip) },
                                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (guideFollowUp.offerWidenRadius && radiusMeters < 10000) {
                                PillSecondaryButton(
                                    text = "Widen search radius",
                                    onClick = onWidenRadius,
                                    leadingIcon = Icons.Rounded.MyLocation,
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "explore_widen_radius_button"
                                )
                            }
                        }
                    }
                }
            }
        }

        // Saved Bookmarks summary
        if (bookmarks.isNotEmpty()) {
            item {
                KuyogCard {
                    OverlineLabel(text = "SAVED BOOKMARKS (${bookmarks.size})")
                    Spacer(Modifier.height(8.dp))
                    bookmarks.take(4).forEach { bm ->
                        Text(
                            text = "• ${bm.name} (${bm.category})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }

    // Place Detail Bottom Sheet
    if (selectedPlace != null) {
        BackHandler { onSelectPlace(null) }
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val isBookmarked = bookmarks.any { it.osmId == selectedPlace.osmId }
        ModalBottomSheet(
            onDismissRequest = { onSelectPlace(null) },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        OverlineLabel(text = selectedPlace.category.label)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = selectedPlace.name,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = { onToggleBookmark(selectedPlace) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = "Toggle bookmark",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Distance & Estimated ETA pill
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = selectedPlace.etaLabel,
                        style = MaterialTheme.typography.labelLarge.merge(TabularNumberTextStyle),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = selectedPlace.hours,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ext.subtleSurface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        OverlineLabel(text = "KNOW BEFORE YOU GO")
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = selectedPlace.knowBeforeYouGo,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Directions, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        OverlineLabel(text = "DIRECTIONS")
                    }
                    selectedPlace.directions.forEachIndexed { i, step ->
                        Text(
                            text = "${i + 1}. $step",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                PillPrimaryButton(
                    text = "Open in Google Maps",
                    onClick = {
                        val uri = Uri.parse(
                            "geo:${selectedPlace.latitude},${selectedPlace.longitude}?q=${Uri.encode(selectedPlace.name)}"
                        )
                        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                            setPackage("com.google.android.apps.maps")
                        }
                        runCatching { context.startActivity(intent) }.onFailure {
                            val fallback = Intent(Intent.ACTION_VIEW, uri)
                            runCatching { context.startActivity(fallback) }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "open_google_maps_button"
                )
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

private fun extractGuideListItems(structuredJson: String?): List<String> {
    if (structuredJson.isNullOrBlank()) return emptyList()
    return runCatching {
        val arr = JSONObject(structuredJson).optJSONArray("listItems") ?: return emptyList()
        (0 until arr.length()).mapNotNull { i ->
            arr.optString(i).trim().takeIf { it.isNotBlank() }
        }.take(3)
    }.getOrDefault(emptyList())
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
