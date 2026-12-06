package com.example.ui.components

import android.graphics.Color as AndroidColor
import android.graphics.drawable.GradientDrawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.data.explore.NearbyPlace
import com.example.ui.theme.LocalKuyogColors
import com.example.ui.theme.MascotMapPinCoral
import com.example.ui.theme.TabularNumberTextStyle
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.CameraMoveStartedReason
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Polygon
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt
import org.osmdroid.views.overlay.Marker as OsmMarker

@Composable
fun ExploreMapCard(
    userLatLon: Pair<Double, Double>,
    accuracyMeters: Float?,
    hasGpsFix: Boolean,
    isLastKnownLocation: Boolean,
    isImprovingAccuracy: Boolean,
    locationGranted: Boolean,
    userPannedAway: Boolean,
    recenterToken: Int,
    places: List<NearbyPlace>,
    selectedPlace: NearbyPlace?,
    pinnedPlaceIds: Set<String>,
    onUserPanned: () -> Unit,
    onRecenterClick: () -> Unit,
    onSelectPlace: (NearbyPlace) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalKuyogColors.current
    val hasMapsKey = remember {
        val raw = BuildConfig.MAPS_API_KEY.trim()
        raw.isNotEmpty() && raw != "MAPS_API_KEY_DEFAULT_VALUE"
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 3.dp,
        border = BorderStroke(1.dp, ext.cardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(ext.subtleSurface)
            ) {
                if (hasMapsKey) {
                    GoogleExploreMapContent(
                        userLatLon = userLatLon,
                        accuracyMeters = accuracyMeters ?: 35f,
                        hasGpsFix = hasGpsFix,
                        userPannedAway = userPannedAway,
                        recenterToken = recenterToken,
                        places = places,
                        selectedPlace = selectedPlace,
                        pinnedPlaceIds = pinnedPlaceIds,
                        onUserPanned = onUserPanned,
                        onSelectPlace = onSelectPlace,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    OsmExploreMapContent(
                        userLatLon = userLatLon,
                        accuracyMeters = accuracyMeters ?: 35f,
                        hasGpsFix = hasGpsFix,
                        userPannedAway = userPannedAway,
                        recenterToken = recenterToken,
                        places = places,
                        selectedPlace = selectedPlace,
                        pinnedPlaceIds = pinnedPlaceIds,
                        onUserPanned = onUserPanned,
                        onSelectPlace = onSelectPlace,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Live GPS Coordinate & Accuracy Readout Pill
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Text(
                            text = if (hasGpsFix) {
                                String.format(Locale.US, "%.5f, %.5f", userLatLon.first, userLatLon.second)
                            } else if (locationGranted) {
                                "Acquiring GPS fix..."
                            } else {
                                "Location permission needed"
                            },
                            style = MaterialTheme.typography.bodySmall.merge(TabularNumberTextStyle),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (hasGpsFix && accuracyMeters != null) {
                            val accText = "Accuracy: ${accuracyMeters.roundToInt()} m" +
                                if (isLastKnownLocation) " • Last known location" else ""
                            Text(
                                text = accText,
                                style = MaterialTheme.typography.labelSmall.merge(TabularNumberTextStyle),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isImprovingAccuracy) {
                            Text(
                                text = "Improving location accuracy...",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Recenter button — prominent pill when user panned away
                Surface(
                    onClick = onRecenterClick,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .height(48.dp)
                        .testTag("explore_recenter_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = if (userPannedAway) 16.dp else 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = "Recenter map to live GPS",
                            modifier = Modifier.size(20.dp)
                        )
                        if (userPannedAway) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Recenter",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GoogleExploreMapContent(
    userLatLon: Pair<Double, Double>,
    accuracyMeters: Float,
    hasGpsFix: Boolean,
    userPannedAway: Boolean,
    recenterToken: Int,
    places: List<NearbyPlace>,
    selectedPlace: NearbyPlace?,
    pinnedPlaceIds: Set<String>,
    onUserPanned: () -> Unit,
    onSelectPlace: (NearbyPlace) -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val userLatLng = remember(userLatLon) { LatLng(userLatLon.first, userLatLon.second) }
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(userLatLng, 15f)
    }

    LaunchedEffect(cameraPositionState.isMoving, cameraPositionState.cameraMoveStartedReason) {
        if (cameraPositionState.isMoving &&
            cameraPositionState.cameraMoveStartedReason == CameraMoveStartedReason.GESTURE
        ) {
            onUserPanned()
        }
    }

    LaunchedEffect(recenterToken, userLatLng) {
        if (!userPannedAway || recenterToken > 0) {
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngZoom(userLatLng, 15.2f),
                durationMs = 450
            )
        }
    }

    GoogleMap(
        modifier = modifier,
        cameraPositionState = cameraPositionState,
        uiSettings = MapUiSettings(
            myLocationButtonEnabled = false,
            zoomControlsEnabled = false,
            compassEnabled = true
        )
    ) {
        if (hasGpsFix) {
            val userMarkerState = remember(userLatLng) { MarkerState(position = userLatLng) }
            Circle(
                center = userLatLng,
                radius = accuracyMeters.toDouble().coerceIn(8.0, 2000.0),
                fillColor = primaryColor.copy(alpha = 0.16f),
                strokeColor = primaryColor.copy(alpha = 0.65f),
                strokeWidth = 3f
            )
            Marker(
                state = userMarkerState,
                title = "Your Live Location",
                snippet = "Accuracy: ${accuracyMeters.roundToInt()} m",
                icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
            )
        }
        places.take(15).forEach { place ->
            key(place.osmId) {
                val isHighlighted = selectedPlace?.osmId == place.osmId || pinnedPlaceIds.contains(place.osmId)
                val hue = if (isHighlighted) BitmapDescriptorFactory.HUE_RED else BitmapDescriptorFactory.HUE_GREEN
                val placeState = remember(place.osmId, place.latitude, place.longitude) {
                    MarkerState(position = LatLng(place.latitude, place.longitude))
                }
                Marker(
                    state = placeState,
                    title = place.name,
                    snippet = place.etaLabel,
                    icon = BitmapDescriptorFactory.defaultMarker(hue),
                    onClick = {
                        onSelectPlace(place)
                        true
                    }
                )
            }
        }
    }
}

@Composable
private fun OsmExploreMapContent(
    userLatLon: Pair<Double, Double>,
    accuracyMeters: Float,
    hasGpsFix: Boolean,
    userPannedAway: Boolean,
    recenterToken: Int,
    places: List<NearbyPlace>,
    selectedPlace: NearbyPlace?,
    pinnedPlaceIds: Set<String>,
    onUserPanned: () -> Unit,
    onSelectPlace: (NearbyPlace) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val primaryArgb = MaterialTheme.colorScheme.primary.toArgb()
    val coralArgb = MascotMapPinCoral.toArgb()
    val accuracyFillArgb = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f).toArgb()

    remember {
        val cfg = Configuration.getInstance()
        cfg.userAgentValue = context.packageName
        cfg.osmdroidBasePath = File(context.cacheDir, "osmdroid").apply { mkdirs() }
        cfg.osmdroidTileCache = File(context.cacheDir, "osmdroid/tiles").apply { mkdirs() }
        true
    }

    var programmaticMove by remember { mutableStateOf(false) }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(15.0)
            controller.setCenter(GeoPoint(userLatLon.first, userLatLon.second))
            addMapListener(object : MapListener {
                override fun onScroll(event: ScrollEvent?): Boolean {
                    if (!programmaticMove && (event?.x != 0 || event?.y != 0)) {
                        onUserPanned()
                    }
                    return false
                }

                override fun onZoom(event: ZoomEvent?): Boolean {
                    if (!programmaticMove) {
                        onUserPanned()
                    }
                    return false
                }
            })
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    LaunchedEffect(recenterToken, userLatLon) {
        if (!userPannedAway || recenterToken > 0) {
            programmaticMove = true
            mapView.controller.animateTo(GeoPoint(userLatLon.first, userLatLon.second), 15.3, 400L)
            mapView.postDelayed({ programmaticMove = false }, 500L)
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { view ->
            view.overlays.clear()

            val userPoint = GeoPoint(userLatLon.first, userLatLon.second)
            if (hasGpsFix) {
                val circle = Polygon(view).apply {
                    points = Polygon.pointsAsCircle(
                        userPoint,
                        accuracyMeters.toDouble().coerceIn(8.0, 2000.0)
                    )
                    fillPaint.color = accuracyFillArgb
                    outlinePaint.color = primaryArgb
                    outlinePaint.strokeWidth = 3f
                }
                view.overlays.add(circle)

                val userMarker = OsmMarker(view).apply {
                    position = userPoint
                    setAnchor(OsmMarker.ANCHOR_CENTER, OsmMarker.ANCHOR_CENTER)
                    title = "Your Live Location"
                    icon = createPinDrawable(AndroidColor.rgb(32, 118, 224), sizePx = 36)
                }
                view.overlays.add(userMarker)
            }

            places.take(15).forEach { place ->
                val isHighlighted = selectedPlace?.osmId == place.osmId || pinnedPlaceIds.contains(place.osmId)
                val marker = OsmMarker(view).apply {
                    position = GeoPoint(place.latitude, place.longitude)
                    setAnchor(OsmMarker.ANCHOR_CENTER, OsmMarker.ANCHOR_CENTER)
                    title = place.name
                    snippet = place.etaLabel
                    icon = createPinDrawable(
                        fillColor = if (isHighlighted) coralArgb else primaryArgb,
                        sizePx = if (isHighlighted) 42 else 30
                    )
                    setOnMarkerClickListener { _, _ ->
                        onSelectPlace(place)
                        true
                    }
                }
                view.overlays.add(marker)
            }
            view.invalidate()
        }
    )
}

private fun createPinDrawable(fillColor: Int, sizePx: Int): GradientDrawable {
    return GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(fillColor)
        setStroke(4, AndroidColor.WHITE)
        setSize(sizePx, sizePx)
    }
}
