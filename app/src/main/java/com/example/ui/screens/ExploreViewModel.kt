package com.example.ui.screens

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.KuyogAppContainer
import com.example.data.ai.AiCallResult
import com.example.data.explore.ExploreCategory
import com.example.data.explore.ExploreFetchResult
import com.example.data.explore.GpsFix
import com.example.data.explore.LocationSettingsStatus
import com.example.data.explore.NearbyPlace
import com.example.data.local.ChatMessageEntity
import com.example.data.local.PlaceBookmarkEntity
import com.example.data.prefs.SearchScope
import com.google.android.gms.common.api.ResolvableApiException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.roundToInt

sealed interface ExplorePlacesState {
    data object Idle : ExplorePlacesState
    data object Loading : ExplorePlacesState
    data class Populated(val places: List<NearbyPlace>, val isDemo: Boolean) : ExplorePlacesState
    data object Empty : ExplorePlacesState
    data class Error(val message: String, val isOffline: Boolean = false) : ExplorePlacesState
}

sealed interface GuideChatState {
    data object Idle : GuideChatState
    data object Loading : GuideChatState
    data class Error(val message: String) : GuideChatState
}

data class GuideChatFollowUp(
    val listItems: List<String> = emptyList(),
    val clarifyingQuestion: String? = null,
    val suggestionChips: List<String> = emptyList(),
    val offerWidenRadius: Boolean = false
)

class ExploreViewModel(
    private val container: KuyogAppContainer,
    private val ownerIdProvider: () -> String,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle()
) : ViewModel() {

    private val _selectedCategory = MutableStateFlow(
        savedStateHandle.get<String>(KEY_CATEGORY)
            ?.let { runCatching { ExploreCategory.valueOf(it) }.getOrNull() }
            ?: ExploreCategory.PARKS
    )
    val selectedCategory: StateFlow<ExploreCategory> = _selectedCategory.asStateFlow()

    private val _selectedScope = MutableStateFlow(
        savedStateHandle.get<String>(KEY_SCOPE)
            ?.let { runCatching { SearchScope.valueOf(it) }.getOrNull() }
            ?: SearchScope.CITY
    )
    val selectedScope: StateFlow<SearchScope> = _selectedScope.asStateFlow()

    private val _radiusMeters = MutableStateFlow(
        savedStateHandle.get<Int>(KEY_RADIUS) ?: _selectedScope.value.safetyCapMeters
    )
    val radiusMeters: StateFlow<Int> = _radiusMeters.asStateFlow()

    init {
        viewModelScope.launch {
            val prefs = container.prefsRepo.preferences.first()
            if (savedStateHandle.get<String>(KEY_SCOPE) == null) {
                _selectedScope.value = prefs.defaultSearchScope
                _radiusMeters.value = prefs.defaultSearchScope.safetyCapMeters
            }
        }
    }

    private val _userLatLon = MutableStateFlow(
        Pair(
            savedStateHandle.get<Double>(KEY_LAST_LAT) ?: 7.0644,
            savedStateHandle.get<Double>(KEY_LAST_LON) ?: 125.6079
        )
    )
    val userLatLon: StateFlow<Pair<Double, Double>> = _userLatLon.asStateFlow()

    private val _accuracyMeters = MutableStateFlow<Float?>(null)
    val accuracyMeters: StateFlow<Float?> = _accuracyMeters.asStateFlow()

    private val _hasGpsFix = MutableStateFlow(false)
    val hasGpsFix: StateFlow<Boolean> = _hasGpsFix.asStateFlow()

    private val _isSearchingGps = MutableStateFlow(false)
    val isSearchingGps: StateFlow<Boolean> = _isSearchingGps.asStateFlow()

    private val _isImprovingAccuracy = MutableStateFlow(false)
    val isImprovingAccuracy: StateFlow<Boolean> = _isImprovingAccuracy.asStateFlow()

    private val _isLastKnownLocation = MutableStateFlow(false)
    val isLastKnownLocation: StateFlow<Boolean> = _isLastKnownLocation.asStateFlow()

    private val _locationPermissionGranted = MutableStateFlow(false)
    val locationPermissionGranted: StateFlow<Boolean> = _locationPermissionGranted.asStateFlow()

    private val _gpsResolution = MutableStateFlow<ResolvableApiException?>(null)
    val gpsResolution: StateFlow<ResolvableApiException?> = _gpsResolution.asStateFlow()

    private val _gpsSettingsDisabled = MutableStateFlow(false)
    val gpsSettingsDisabled: StateFlow<Boolean> = _gpsSettingsDisabled.asStateFlow()

    private val _userPannedAway = MutableStateFlow(false)
    val userPannedAway: StateFlow<Boolean> = _userPannedAway.asStateFlow()

    private val _recenterToken = MutableStateFlow(0)
    val recenterToken: StateFlow<Int> = _recenterToken.asStateFlow()

    private val _placesState = MutableStateFlow<ExplorePlacesState>(ExplorePlacesState.Idle)
    val placesState: StateFlow<ExplorePlacesState> = _placesState.asStateFlow()

    private val _selectedPlace = MutableStateFlow<NearbyPlace?>(null)
    val selectedPlace: StateFlow<NearbyPlace?> = _selectedPlace.asStateFlow()

    private val _pinnedPlaceIds = MutableStateFlow<Set<String>>(emptySet())
    val pinnedPlaceIds: StateFlow<Set<String>> = _pinnedPlaceIds.asStateFlow()

    private val _guideState = MutableStateFlow<GuideChatState>(GuideChatState.Idle)
    val guideState: StateFlow<GuideChatState> = _guideState.asStateFlow()

    private val _guideFollowUp = MutableStateFlow(GuideChatFollowUp())
    val guideFollowUp: StateFlow<GuideChatFollowUp> = _guideFollowUp.asStateFlow()

    val bookmarks: StateFlow<List<PlaceBookmarkEntity>> = container.localRepo
        .observeBookmarks(ownerIdProvider())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val guideChats: StateFlow<List<ChatMessageEntity>> = container.localRepo
        .observeChats(ownerIdProvider(), "EXPLORE")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var lastGuideQuestion: String = ""
    private var locationUpdatesJob: Job? = null
    private var isScreenResumed = false
    private var pendingPinnedPlaceNames: List<String> = emptyList()

    fun onPermissionUpdated(granted: Boolean) {
        _locationPermissionGranted.value = granted
        if (granted) {
            checkSettingsAndStartGps()
        } else {
            locationUpdatesJob?.cancel()
            locationUpdatesJob = null
            if (_placesState.value is ExplorePlacesState.Idle) {
                refreshPlaces()
            }
        }
    }

    fun onScreenResumed(resumed: Boolean) {
        isScreenResumed = resumed
        if (resumed && _locationPermissionGranted.value) {
            startContinuousLocationUpdates()
        } else if (!resumed) {
            locationUpdatesJob?.cancel()
            locationUpdatesJob = null
        }
    }

    fun onGpsResolutionResult(enabled: Boolean) {
        _gpsResolution.value = null
        if (enabled) {
            _gpsSettingsDisabled.value = false
            recenterAndSearch()
            startContinuousLocationUpdates()
        } else {
            checkSettingsOnly()
        }
    }

    fun checkSettingsOnly() {
        viewModelScope.launch {
            when (val status = container.exploreRepo.checkLocationSettings()) {
                LocationSettingsStatus.Enabled -> {
                    _gpsResolution.value = null
                    _gpsSettingsDisabled.value = false
                }
                is LocationSettingsStatus.ResolutionRequired -> {
                    _gpsResolution.value = status.exception
                    _gpsSettingsDisabled.value = true
                }
                LocationSettingsStatus.Disabled -> {
                    _gpsResolution.value = null
                    _gpsSettingsDisabled.value = true
                }
            }
        }
    }

    private fun checkSettingsAndStartGps() {
        viewModelScope.launch {
            when (val status = container.exploreRepo.checkLocationSettings()) {
                LocationSettingsStatus.Enabled -> {
                    _gpsResolution.value = null
                    _gpsSettingsDisabled.value = false
                    recenterAndSearch()
                    if (isScreenResumed) startContinuousLocationUpdates()
                }
                is LocationSettingsStatus.ResolutionRequired -> {
                    _gpsResolution.value = status.exception
                    _gpsSettingsDisabled.value = true
                    recenterAndSearch()
                }
                LocationSettingsStatus.Disabled -> {
                    _gpsResolution.value = null
                    _gpsSettingsDisabled.value = true
                    if (_placesState.value is ExplorePlacesState.Idle) refreshPlaces()
                }
            }
        }
    }

    private fun startContinuousLocationUpdates() {
        if (!_locationPermissionGranted.value) return
        locationUpdatesJob?.cancel()
        locationUpdatesJob = viewModelScope.launch {
            container.exploreRepo.observeLocationUpdates()
                .catch { /* keep last known */ }
                .collect { fix ->
                    applyGpsFix(fix, triggerRefreshIfFirst = !_hasGpsFix.value)
                }
        }
    }

    private fun applyGpsFix(fix: GpsFix, triggerRefreshIfFirst: Boolean) {
        _accuracyMeters.value = fix.accuracyMeters
        _isLastKnownLocation.value = fix.isLastKnown
        val valid = fix.isValidAccuracyAndAge
        _isImprovingAccuracy.value = !valid

        // Update map coordinates on very first fix or when accuracy/freshness meets <=100m & <=30s
        if (!_hasGpsFix.value || valid) {
            _userLatLon.value = Pair(fix.lat, fix.lon)
            savedStateHandle[KEY_LAST_LAT] = fix.lat
            savedStateHandle[KEY_LAST_LON] = fix.lon
            val wasFirst = !_hasGpsFix.value
            _hasGpsFix.value = true
            _isSearchingGps.value = false
            if (wasFirst && triggerRefreshIfFirst) {
                refreshPlaces()
            }
        }
    }

    fun onUserPannedMap() {
        _userPannedAway.value = true
    }

    private var filterDebounceJob: Job? = null

    fun selectCategory(category: ExploreCategory) {
        if (_selectedCategory.value == category) return
        _selectedCategory.value = category
        savedStateHandle[KEY_CATEGORY] = category.name
        _selectedPlace.value = null
        _pinnedPlaceIds.value = emptySet()
        filterDebounceJob?.cancel()
        filterDebounceJob = viewModelScope.launch {
            delay(500L)
            refreshPlaces()
        }
    }

    fun selectScope(scope: SearchScope) {
        if (_selectedScope.value == scope) return
        _selectedScope.value = scope
        savedStateHandle[KEY_SCOPE] = scope.name
        _radiusMeters.value = scope.safetyCapMeters
        savedStateHandle[KEY_RADIUS] = scope.safetyCapMeters
        _selectedPlace.value = null
        _guideFollowUp.value = _guideFollowUp.value.copy(offerWidenRadius = false)
        filterDebounceJob?.cancel()
        filterDebounceJob = viewModelScope.launch {
            delay(300L)
            refreshPlaces()
        }
    }

    fun selectRadius(meters: Int) {
        if (_radiusMeters.value == meters) return
        _radiusMeters.value = meters
        savedStateHandle[KEY_RADIUS] = meters
        _selectedPlace.value = null
        _guideFollowUp.value = _guideFollowUp.value.copy(offerWidenRadius = false)
        filterDebounceJob?.cancel()
        filterDebounceJob = viewModelScope.launch {
            delay(300L)
            refreshPlaces()
        }
    }

    fun expandSearchScope() {
        val next = when (_selectedScope.value) {
            SearchScope.CITY -> SearchScope.PROVINCE
            SearchScope.PROVINCE -> SearchScope.REGION
            SearchScope.REGION -> SearchScope.REGION
        }
        selectScope(next)
    }

    fun widenRadiusFromGuide() {
        val next = when {
            _radiusMeters.value < 3000 -> 3000
            _radiusMeters.value < 5000 -> 5000
            else -> 10000
        }
        selectRadius(next)
    }

    fun resetFilters() {
        _selectedCategory.value = ExploreCategory.PARKS
        _radiusMeters.value = 5000
        savedStateHandle[KEY_CATEGORY] = ExploreCategory.PARKS.name
        savedStateHandle[KEY_RADIUS] = 5000
        _selectedPlace.value = null
        _pinnedPlaceIds.value = emptySet()
        refreshPlaces()
    }

    fun recenterAndSearch() {
        viewModelScope.launch {
            _userPannedAway.value = false
            _recenterToken.value += 1
            if (_locationPermissionGranted.value) {
                if (!_hasGpsFix.value) _isSearchingGps.value = true
                val fix = container.exploreRepo.fetchCurrentLocation()
                _isSearchingGps.value = false
                if (fix != null) {
                    applyGpsFix(fix, triggerRefreshIfFirst = false)
                }
            }
            refreshPlaces()
        }
    }

    fun refreshPlaces() {
        viewModelScope.launch {
            _placesState.value = ExplorePlacesState.Loading
            val prefs = container.prefsRepo.preferences.first()
            val (lat, lon) = _userLatLon.value
            when (
                val res = container.exploreRepo.fetchNearbyPlaces(
                    lat = lat,
                    lon = lon,
                    category = _selectedCategory.value,
                    radiusMeters = _radiusMeters.value,
                    demoMode = prefs.demoMode
                )
            ) {
                is ExploreFetchResult.Success -> {
                    if (res.places.isEmpty()) {
                        _placesState.value = ExplorePlacesState.Empty
                        _pinnedPlaceIds.value = emptySet()
                    } else {
                        _placesState.value = ExplorePlacesState.Populated(res.places, res.isDemo)
                        applyPendingPins(res.places)
                    }
                }
                is ExploreFetchResult.Error -> {
                    _placesState.value = ExplorePlacesState.Error(res.message, res.isOffline)
                }
            }
        }
    }

    private fun applyPendingPins(places: List<NearbyPlace>) {
        if (pendingPinnedPlaceNames.isEmpty()) return
        val matchedIds = places.filter { p ->
            pendingPinnedPlaceNames.any { needle ->
                p.name.contains(needle, ignoreCase = true) || needle.contains(p.name, ignoreCase = true)
            }
        }.map { it.osmId }.toSet()
        _pinnedPlaceIds.value = matchedIds
        pendingPinnedPlaceNames = emptyList()
    }

    fun selectPlace(place: NearbyPlace?) {
        _selectedPlace.value = place
    }

    fun toggleBookmark(place: NearbyPlace) {
        viewModelScope.launch {
            val ownerId = ownerIdProvider()
            val already = bookmarks.value.any { it.osmId == place.osmId }
            if (already) {
                container.localRepo.removeBookmark(ownerId, place.osmId)
            } else {
                val dirsJson = JSONArray(place.directions).toString()
                container.localRepo.saveBookmark(
                    PlaceBookmarkEntity(
                        ownerUserId = ownerId,
                        osmId = place.osmId,
                        name = place.name,
                        category = place.category.label,
                        latitude = place.latitude,
                        longitude = place.longitude,
                        distanceMeters = place.distanceMeters,
                        hours = place.hours,
                        knowBeforeYouGo = place.knowBeforeYouGo,
                        directionsJson = dirsJson
                    )
                )
            }
        }
    }

    fun askGuide(question: String, autoSpeak: Boolean) {
        val clean = question.trim()
        if (clean.isEmpty()) return
        lastGuideQuestion = clean
        viewModelScope.launch {
            val ownerId = ownerIdProvider()
            val prefs = container.prefsRepo.preferences.first()
            _guideState.value = GuideChatState.Loading
            container.localRepo.addChatMessage(ownerId, "EXPLORE", "USER", clean)

            val (lat, lon) = _userLatLon.value
            val accLabel = _accuracyMeters.value?.let { "${it.roundToInt()} m" } ?: "Acquiring"
            val placesList = (_placesState.value as? ExplorePlacesState.Populated)?.places.orEmpty()
            val placesBlock = if (placesList.isEmpty()) {
                "Fetched nearby places (${_selectedCategory.value.label}): None found within ${_radiusMeters.value} m."
            } else {
                placesList.take(8).joinToString("\n") { p ->
                    "- ${p.name} | ${p.etaLabel} | Hours: ${p.hours}"
                }
            }
            val contextBlock = """
                Live location: ${String.format(Locale.US, "%.5f, %.5f", lat, lon)} (Accuracy: $accLabel${if (_isLastKnownLocation.value) ", Last known" else ""})
                Selected category: ${_selectedCategory.value.label}
                Search radius: ${_radiusMeters.value} meters
                Nearby places:
                $placesBlock
            """.trimIndent()

            when (
                val res = container.aiRepo.chatExploreGuideStructured(
                    question = clean,
                    contextBlock = contextBlock,
                    demoMode = prefs.demoMode,
                    optionalApiKey = prefs.optionalGeminiApiKey
                )
            ) {
                is AiCallResult.Success -> {
                    val resp = res.value
                    val structured = JSONObject().apply {
                        put("listItems", JSONArray(resp.listItems))
                    }.toString()
                    container.localRepo.addChatMessage(
                        ownerId = ownerId,
                        scope = "EXPLORE",
                        role = "MODEL",
                        text = resp.replyText,
                        structuredJson = structured
                    )
                    _guideFollowUp.value = GuideChatFollowUp(
                        listItems = resp.listItems,
                        clarifyingQuestion = resp.clarifyingQuestion,
                        suggestionChips = resp.suggestionChips,
                        offerWidenRadius = resp.offerWidenRadius || placesList.isEmpty()
                    )
                    _guideState.value = GuideChatState.Idle

                    // Synchronize map & filters with Guide reply
                    val targetCat = resp.matchedCategory
                    if (targetCat != null && targetCat != _selectedCategory.value) {
                        pendingPinnedPlaceNames = resp.pinnedPlaceNames
                        _selectedCategory.value = targetCat
                        savedStateHandle[KEY_CATEGORY] = targetCat.name
                        _selectedPlace.value = null
                        refreshPlaces()
                    } else if (resp.pinnedPlaceNames.isNotEmpty() && placesList.isNotEmpty()) {
                        pendingPinnedPlaceNames = resp.pinnedPlaceNames
                        applyPendingPins(placesList)
                    }

                    if (autoSpeak) container.voiceController.speak(resp.replyText)
                }
                is AiCallResult.Error -> {
                    _guideState.value = GuideChatState.Error(res.message)
                }
            }
        }
    }

    fun retryGuide(autoSpeak: Boolean) {
        if (lastGuideQuestion.isNotBlank()) askGuide(lastGuideQuestion, autoSpeak)
    }

    override fun onCleared() {
        locationUpdatesJob?.cancel()
        super.onCleared()
    }

    companion object {
        private const val KEY_CATEGORY = "explore_category"
        private const val KEY_RADIUS = "explore_radius"
        private const val KEY_SCOPE = "explore_scope"
        private const val KEY_LAST_LAT = "explore_last_lat"
        private const val KEY_LAST_LON = "explore_last_lon"

        fun factory(container: KuyogAppContainer, ownerIdProvider: () -> String): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                    return ExploreViewModel(container, ownerIdProvider, extras.createSavedStateHandle()) as T
                }

                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ExploreViewModel(container, ownerIdProvider) as T
                }
            }
    }
}
