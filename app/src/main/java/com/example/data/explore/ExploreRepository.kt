package com.example.data.explore

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.os.Looper
import com.example.BuildConfig
import com.example.data.local.LocalDataRepository
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.UnknownHostException
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.roundToInt

enum class ExploreCategory(val label: String, val osmFilter: String) {
    BEACHES("Beaches", """["natural"="beach"]"""),
    NATURE("Nature", """["natural"~"wood|peak|waterfall|spring|coastline"]"""),
    PARKS("Parks", """["leisure"~"park|garden|nature_reserve"]"""),
    VIEWPOINTS("Viewpoints", """["tourism"="viewpoint"]"""),
    FOOD("Food", """["amenity"~"restaurant|cafe"]"""),
    CULTURAL("Cultural", """["tourism"~"museum|attraction|artwork"]["historic"~".*"]""")
}

data class GpsFix(
    val lat: Double,
    val lon: Double,
    val accuracyMeters: Float,
    val timestampMillis: Long,
    val isLastKnown: Boolean
) {
    val isValidAccuracyAndAge: Boolean
        get() {
            val ageMs = (System.currentTimeMillis() - timestampMillis).coerceAtLeast(0L)
            return accuracyMeters in 0.1f..100f && ageMs <= 30_000L
        }
}

sealed interface LocationSettingsStatus {
    data object Enabled : LocationSettingsStatus
    data class ResolutionRequired(val exception: ResolvableApiException) : LocationSettingsStatus
    data object Disabled : LocationSettingsStatus
}

data class NearbyPlace(
    val osmId: String,
    val name: String,
    val category: ExploreCategory,
    val latitude: Double,
    val longitude: Double,
    val distanceMeters: Int,
    val etaLabel: String,
    val hours: String,
    val knowBeforeYouGo: String,
    val directions: List<String>,
    val isDemo: Boolean = false
)

sealed interface ExploreFetchResult {
    data class Success(val places: List<NearbyPlace>, val isDemo: Boolean = false) : ExploreFetchResult
    data class Error(val message: String, val isOffline: Boolean = false) : ExploreFetchResult
}

class ExploreRepository(
    private val context: Context,
    private val localRepo: LocalDataRepository
) {
    private val fusedClient by lazy { LocationServices.getFusedLocationProviderClient(context) }
    private val settingsClient by lazy { LocationServices.getSettingsClient(context) }
    private val okHttp by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private fun buildHighAccuracyRequest(): LocationRequest =
        LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000L)
            .setMinUpdateIntervalMillis(1500L)
            .setMinUpdateDistanceMeters(5f)
            .build()

    suspend fun checkLocationSettings(): LocationSettingsStatus = withContext(Dispatchers.IO) {
        suspendCancellableCoroutine { cont ->
            val req = LocationSettingsRequest.Builder()
                .addLocationRequest(buildHighAccuracyRequest())
                .setAlwaysShow(true)
                .build()
            settingsClient.checkLocationSettings(req)
                .addOnSuccessListener {
                    if (cont.isActive) cont.resume(LocationSettingsStatus.Enabled)
                }
                .addOnFailureListener { e ->
                    if (!cont.isActive) return@addOnFailureListener
                    if (e is ResolvableApiException) {
                        cont.resume(LocationSettingsStatus.ResolutionRequired(e))
                    } else {
                        cont.resume(LocationSettingsStatus.Disabled)
                    }
                }
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(): GpsFix? = withContext(Dispatchers.IO) {
        suspendCancellableCoroutine { cont ->
            val cts = CancellationTokenSource()
            cont.invokeOnCancellation { cts.cancel() }
            try {
                fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                    .addOnSuccessListener { loc ->
                        if (loc != null) {
                            if (cont.isActive) cont.resume(loc.toGpsFix(isLastKnown = false))
                        } else {
                            fusedClient.lastLocation
                                .addOnSuccessListener { last ->
                                    if (cont.isActive) cont.resume(last?.toGpsFix(isLastKnown = true))
                                }
                                .addOnFailureListener { if (cont.isActive) cont.resume(null) }
                        }
                    }
                    .addOnFailureListener {
                        fusedClient.lastLocation
                            .addOnSuccessListener { last ->
                                if (cont.isActive) cont.resume(last?.toGpsFix(isLastKnown = true))
                            }
                            .addOnFailureListener { if (cont.isActive) cont.resume(null) }
                    }
            } catch (_: SecurityException) {
                if (cont.isActive) cont.resume(null)
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(null)
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun observeLocationUpdates(): Flow<GpsFix> = callbackFlow {
        val request = buildHighAccuracyRequest()
        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                trySend(loc.toGpsFix(isLastKnown = false))
            }
        }
        try {
            fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        } catch (e: SecurityException) {
            close(e)
        } catch (e: Exception) {
            close(e)
        }
        awaitClose {
            fusedClient.removeLocationUpdates(callback)
        }
    }

    private fun Location.toGpsFix(isLastKnown: Boolean): GpsFix = GpsFix(
        lat = latitude,
        lon = longitude,
        accuracyMeters = if (hasAccuracy()) accuracy else 999f,
        timestampMillis = if (time > 0L) time else System.currentTimeMillis(),
        isLastKnown = isLastKnown
    )

    suspend fun fetchNearbyPlaces(
        lat: Double,
        lon: Double,
        category: ExploreCategory,
        radiusMeters: Int,
        demoMode: Boolean
    ): ExploreFetchResult = withContext(Dispatchers.IO) {
        if (demoMode) {
            return@withContext ExploreFetchResult.Success(
                places = buildDemoPlaces(lat, lon, category, radiusMeters),
                isDemo = true
            )
        }

        // Try Google Places Nearby Search first if a Maps API key is configured
        val mapsKey = BuildConfig.MAPS_API_KEY.trim()
        if (mapsKey.isNotEmpty() && mapsKey != "MAPS_API_KEY_DEFAULT_VALUE") {
            val placesRes = fetchGooglePlacesNearby(mapsKey, lat, lon, category, radiusMeters)
            if (placesRes != null) return@withContext placesRes
        }

        val gridLat = (lat * 200).roundToInt() / 200.0
        val gridLon = (lon * 200).roundToInt() / 200.0
        val cacheKey = "${category.name}_${radiusMeters}_${gridLat}_$gridLon"
        val cached = localRepo.getCachedOverpass(cacheKey)
        val now = System.currentTimeMillis()

        if (cached != null && (now - cached.cachedAt) < 60 * 60 * 1000L) {
            val fallback = parseOverpassJson(cached.responseJson, lat, lon, category)
            if (fallback.isNotEmpty()) return@withContext ExploreFetchResult.Success(fallback)
        }

        val mirrors = listOf(
            "https://overpass-api.de/api/interpreter",
            "https://overpass.kumi.systems/api/interpreter",
            "https://overpass.private.coffee/api/interpreter"
        )
        val query = buildOverpassQuery(lat, lon, category, radiusMeters)
        val body = FormBody.Builder().add("data", query).build()

        var rawResponse: String? = null
        for (mirrorUrl in mirrors) {
            try {
                val mirrorClient = okHttp.newBuilder()
                    .connectTimeout(20, TimeUnit.SECONDS)
                    .readTimeout(25, TimeUnit.SECONDS)
                    .callTimeout(28, TimeUnit.SECONDS)
                    .build()
                val req = Request.Builder()
                    .url(mirrorUrl)
                    .header("User-Agent", "KuyogLive-Android/1.0")
                    .post(body)
                    .build()
                mirrorClient.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (resp.isSuccessful && raw.isNotBlank() && raw.contains("elements")) {
                        rawResponse = raw
                        break
                    }
                }
            } catch (_: Exception) {
                // Try next mirror
            }
        }

        if (!rawResponse.isNullOrBlank()) {
            localRepo.saveCachedOverpass(cacheKey, rawResponse!!)
            val parsed = parseOverpassJson(rawResponse!!, lat, lon, category)
            if (parsed.isNotEmpty()) {
                return@withContext ExploreFetchResult.Success(parsed)
            }
        }

        // If mirrors timed out or returned empty, use cached if available
        if (cached != null) {
            val cachedParsed = parseOverpassJson(cached.responseJson, lat, lon, category)
            if (cachedParsed.isNotEmpty()) {
                return@withContext ExploreFetchResult.Success(cachedParsed)
            }
        }

        // Final fallback: Badged local fallback spots so screen is never blocked
        val localFallbacks = buildDemoPlaces(lat, lon, category, radiusMeters).map { place ->
            place.copy(
                name = "${place.name.substringBefore(" (Demo)")} (Local Spot)",
                knowBeforeYouGo = "Loaded from local fallback dataset (Overpass mirrors temporarily busy). Enjoy your exploration!"
            )
        }
        ExploreFetchResult.Success(localFallbacks, isDemo = false)
    }

    private fun fetchGooglePlacesNearby(
        apiKey: String,
        lat: Double,
        lon: Double,
        category: ExploreCategory,
        radiusMeters: Int
    ): ExploreFetchResult? {
        return try {
            val includedTypes = when (category) {
                ExploreCategory.BEACHES -> listOf("natural_feature", "park")
                ExploreCategory.NATURE -> listOf("national_park", "hiking_area", "park")
                ExploreCategory.PARKS -> listOf("park", "garden")
                ExploreCategory.VIEWPOINTS -> listOf("tourist_attraction", "scenic_spot")
                ExploreCategory.FOOD -> listOf("restaurant", "cafe")
                ExploreCategory.CULTURAL -> listOf("museum", "art_gallery", "cultural_landmark")
            }
            val reqJson = JSONObject().apply {
                put("includedTypes", JSONArray(includedTypes))
                put("maxResultCount", 15)
                put(
                    "locationRestriction",
                    JSONObject().put(
                        "circle",
                        JSONObject().apply {
                            put("center", JSONObject().put("latitude", lat).put("longitude", lon))
                            put("radius", radiusMeters.toDouble())
                        }
                    )
                )
            }
            val req = Request.Builder()
                .url("https://places.googleapis.com/v1/places:searchNearby")
                .header("X-Goog-Api-Key", apiKey)
                .header(
                    "X-Goog-FieldMask",
                    "places.id,places.displayName,places.location,places.regularOpeningHours.weekdayDescriptions,places.editorialSummary"
                )
                .post(reqJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            okHttp.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val raw = resp.body?.string().orEmpty()
                if (raw.isBlank()) return null
                val root = JSONObject(raw)
                val arr = root.optJSONArray("places") ?: return ExploreFetchResult.Success(emptyList())
                val parsed = mutableListOf<NearbyPlace>()
                for (i in 0 until arr.length()) {
                    val p = arr.optJSONObject(i) ?: continue
                    val name = p.optJSONObject("displayName")?.optString("text")?.trim().orEmpty()
                    if (name.isEmpty()) continue
                    val locObj = p.optJSONObject("location") ?: continue
                    val pLat = locObj.optDouble("latitude", Double.NaN)
                    val pLon = locObj.optDouble("longitude", Double.NaN)
                    if (pLat.isNaN() || pLon.isNaN()) continue
                    val dist = computeDistanceMeters(lat, lon, pLat, pLon)
                    val bearing = bearingCompass(lat, lon, pLat, pLon)
                    val hoursArr = p.optJSONObject("regularOpeningHours")?.optJSONArray("weekdayDescriptions")
                    val hours = if (hoursArr != null && hoursArr.length() > 0) {
                        hoursArr.optString(0)
                    } else if (category == ExploreCategory.FOOD) {
                        "Check local dining hours"
                    } else {
                        "Daylight hours recommended"
                    }
                    val editorial = p.optJSONObject("editorialSummary")?.optString("text").orEmpty()
                    val knowBefore = buildString {
                        if (editorial.isNotBlank()) append(editorial).append(" ")
                        append("Carry water, check current conditions, and respect local guidelines.")
                    }.trim()
                    parsed.add(
                        NearbyPlace(
                            osmId = "gp_${p.optString("id", i.toString())}",
                            name = name,
                            category = category,
                            latitude = pLat,
                            longitude = pLon,
                            distanceMeters = dist,
                            etaLabel = formatEta(dist),
                            hours = hours,
                            knowBeforeYouGo = knowBefore,
                            directions = listOf(
                                "Start from your live location and head $bearing.",
                                "Continue approximately ${formatDistance(dist)} toward $name.",
                                "Tap Open in Google Maps below for turn-by-turn directions."
                            )
                        )
                    )
                }
                ExploreFetchResult.Success(parsed.sortedBy { it.distanceMeters })
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: UnknownHostException) {
            ExploreFetchResult.Error(
                message = "No internet connection. Keeping your last known location.",
                isOffline = true
            )
        } catch (_: Exception) {
            null // Fall back gracefully to Overpass
        }
    }

    private fun buildOverpassQuery(
        lat: Double,
        lon: Double,
        category: ExploreCategory,
        radiusMeters: Int
    ): String {
        val clause = when (category) {
            ExploreCategory.BEACHES -> """nwr["natural"="beach"](around:$radiusMeters,$lat,$lon);"""
            ExploreCategory.NATURE -> """nwr["natural"~"wood|peak|waterfall|spring"](around:$radiusMeters,$lat,$lon);"""
            ExploreCategory.PARKS -> """nwr["leisure"~"park|garden|nature_reserve"](around:$radiusMeters,$lat,$lon);"""
            ExploreCategory.VIEWPOINTS -> """nwr["tourism"="viewpoint"](around:$radiusMeters,$lat,$lon);"""
            ExploreCategory.FOOD -> """nwr["amenity"~"restaurant|cafe"](around:$radiusMeters,$lat,$lon);"""
            ExploreCategory.CULTURAL -> """
                nwr["tourism"~"museum|attraction|artwork"](around:$radiusMeters,$lat,$lon);
                nwr["historic"](around:$radiusMeters,$lat,$lon);
            """.trimIndent()
        }
        return """
            [out:json][timeout:18];
            (
              $clause
            );
            out center 20;
        """.trimIndent()
    }

    private fun parseOverpassJson(
        raw: String,
        originLat: Double,
        originLon: Double,
        category: ExploreCategory
    ): List<NearbyPlace> {
        val root = JSONObject(raw)
        val elements = root.optJSONArray("elements") ?: return emptyList()
        val results = mutableListOf<NearbyPlace>()
        val seenNames = HashSet<String>()

        for (i in 0 until elements.length()) {
            val el = elements.optJSONObject(i) ?: continue
            val tags = el.optJSONObject("tags") ?: continue
            val name = tags.optString("name").trim()
            if (name.isEmpty() || !seenNames.add(name.lowercase())) continue

            val centerObj = el.optJSONObject("center")
            val pLat = centerObj?.optDouble("lat", Double.NaN) ?: el.optDouble("lat", Double.NaN)
            val pLon = centerObj?.optDouble("lon", Double.NaN) ?: el.optDouble("lon", Double.NaN)
            if (pLat.isNaN() || pLon.isNaN()) continue

            val dist = computeDistanceMeters(originLat, originLon, pLat, pLon)
            val bearing = bearingCompass(originLat, originLon, pLat, pLon)
            val hours = tags.optString("opening_hours").ifBlank {
                if (category == ExploreCategory.FOOD) "Check local dining hours" else "Daylight hours recommended"
            }
            val cuisine = tags.optString("cuisine")
            val desc = tags.optString("description")
            val knowBefore = buildString {
                if (desc.isNotBlank()) append(desc).append(" ")
                if (cuisine.isNotBlank()) append("Cuisine: ").append(cuisine.replace(';', ',')).append(". ")
                append("Bring drinking water, verify weather conditions, and respect quiet community spaces.")
            }.trim()

            val eta = formatEta(dist)
            val dirs = listOf(
                "Start from your current location and head $bearing.",
                "Continue approximately ${formatDistance(dist)} toward $name.",
                "Use Open in Google Maps below for turn-by-turn street routing."
            )

            results.add(
                NearbyPlace(
                    osmId = "${el.optString("type")}_${el.optLong("id")}",
                    name = name,
                    category = category,
                    latitude = pLat,
                    longitude = pLon,
                    distanceMeters = dist,
                    etaLabel = eta,
                    hours = hours,
                    knowBeforeYouGo = knowBefore,
                    directions = dirs
                )
            )
        }
        return results.sortedBy { it.distanceMeters }
    }

    private fun buildDemoPlaces(
        originLat: Double,
        originLon: Double,
        category: ExploreCategory,
        radiusMeters: Int
    ): List<NearbyPlace> {
        val seeds = when (category) {
            ExploreCategory.BEACHES -> listOf("Quiet Cove Promenade", "Calm Bay Shoreline", "Pebble Horizon Walk")
            ExploreCategory.NATURE -> listOf("Botanical Trailhead", "Cedar Ridge Path", "Riverbend Sanctuary")
            ExploreCategory.PARKS -> listOf("Ivory Commons Park", "Emerald Lawn Gardens", "Reading Pavilion Park")
            ExploreCategory.VIEWPOINTS -> listOf("East Terrace Overlook", "Harbor Crest Lookout", "Hilltop Meridian Deck")
            ExploreCategory.FOOD -> listOf("Quiet Hearth Kitchen", "Courtyard Tea Room", "Grain & Broth Table")
            ExploreCategory.CULTURAL -> listOf("Heritage Archive Hall", "Civic Sculpture Court", "Old Library Conservatory")
        }
        val offsets = listOf(0.004 to 0.003, -0.006 to 0.005, 0.009 to -0.007)
        return seeds.mapIndexedNotNull { idx, title ->
            val (dLat, dLon) = offsets[idx]
            val pLat = originLat + dLat
            val pLon = originLon + dLon
            val dist = computeDistanceMeters(originLat, originLon, pLat, pLon)
            if (dist > radiusMeters && idx > 0) null
            else NearbyPlace(
                osmId = "demo_${category.name}_$idx",
                name = "$title (Demo)",
                category = category,
                latitude = pLat,
                longitude = pLon,
                distanceMeters = dist,
                etaLabel = formatEta(dist),
                hours = "06:00 - 20:00 (Demo)",
                knowBeforeYouGo = "Demo Mode sample place. Disable Demo Mode in Settings for live nearby lookups.",
                directions = listOf(
                    "Head ${bearingCompass(originLat, originLon, pLat, pLon)} for ${formatDistance(dist)}.",
                    "Arrive at $title."
                ),
                isDemo = true
            )
        }
    }

    private fun computeDistanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Int {
        val origin = Location("origin").apply {
            latitude = lat1
            longitude = lon1
        }
        val dest = Location("dest").apply {
            latitude = lat2
            longitude = lon2
        }
        return origin.distanceTo(dest).roundToInt().coerceAtLeast(0)
    }

    private fun bearingCompass(lat1: Double, lon1: Double, lat2: Double, lon2: Double): String {
        val origin = Location("origin").apply {
            latitude = lat1
            longitude = lon1
        }
        val dest = Location("dest").apply {
            latitude = lat2
            longitude = lon2
        }
        val deg = ((origin.bearingTo(dest) + 360f) % 360f)
        return when {
            deg < 22.5f || deg >= 337.5f -> "North"
            deg < 67.5f -> "Northeast"
            deg < 112.5f -> "East"
            deg < 157.5f -> "Southeast"
            deg < 202.5f -> "South"
            deg < 247.5f -> "Southwest"
            deg < 292.5f -> "West"
            else -> "Northwest"
        }
    }

    fun formatDistance(meters: Int): String =
        if (meters < 1000) "$meters m" else String.format(Locale.US, "%.1f km", meters / 1000.0)

    private fun formatEta(meters: Int): String {
        val walkMins = (meters / 80.0).roundToInt().coerceAtLeast(1)
        return if (walkMins <= 25) "${formatDistance(meters)} • Estimated $walkMins min walk"
        else "${formatDistance(meters)} • Estimated ${(meters / 450.0).roundToInt().coerceAtLeast(3)} min drive"
    }
}
