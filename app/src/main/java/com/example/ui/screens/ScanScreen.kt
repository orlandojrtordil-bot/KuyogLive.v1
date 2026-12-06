package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.ScanHistoryEntity
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.KuyogCard
import com.example.ui.components.MascotLoadingCard
import com.example.ui.components.OverlineLabel
import com.example.ui.components.PillPrimaryButton
import com.example.ui.components.PillSecondaryButton
import com.example.ui.components.SpeakStopIconButton
import com.example.ui.mascot.MascotKind
import com.example.ui.mascot.MascotPose
import com.example.ui.theme.LocalKuyogColors
import com.example.ui.theme.TabularNumberTextStyle
import java.io.File
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScanScreen(
    mascot: MascotKind,
    reduceMotion: Boolean,
    demoMode: Boolean,
    dailyCalorieGoal: Int,
    mode: ScanMode,
    uiState: ScanUiState,
    previewBitmap: Bitmap?,
    scanHistory: List<ScanHistoryEntity>,
    isSpeaking: Boolean,
    onSelectMode: (ScanMode) -> Unit,
    onGalleryUri: (Uri) -> Unit,
    onCaptureFile: (File) -> Unit,
    onRecheckDiagnose: (List<String>) -> Unit,
    onAnswerFollowUp: (String) -> Unit,
    onSaveToHistory: () -> Unit,
    onClearForRetake: () -> Unit,
    onRetry: () -> Unit,
    onSpeak: (String) -> Unit,
    onStopSpeak: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val ext = LocalKuyogColors.current

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraPermRequestedOnce by rememberSaveable { mutableStateOf(false) }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        cameraPermRequestedOnce = true
        hasCameraPerm = granted
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onGalleryUri(uri)
    }

    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }

    val activity = remember(context) { context.findScanActivity() }
    val showRationale = activity != null &&
        ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
    val permanentlyDenied = !hasCameraPerm && cameraPermRequestedOnce && !showRationale

    val startOfDayMillis = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val todayCalories = scanHistory
        .filter { it.mode == "COOK" && it.timestamp >= startOfDayMillis }
        .sumOf { it.totalCalories }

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
            .testTag("scan_screen")
    ) {
        if (demoMode) {
            item { DemoModeBanner() }
        }

        item {
            Column {
                OverlineLabel(text = "VISUAL ASSISTANT")
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Scan & Analyze",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Top Segmented Tabs: Identify / Diagnose / Cook
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ext.subtleSurface, CircleShape)
                    .padding(4.dp)
            ) {
                ScanMode.entries.forEach { m ->
                    val active = m == mode
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) MaterialTheme.colorScheme.primary else Color.Transparent
                            )
                            .clickable { onSelectMode(m) }
                            .testTag("scan_tab_${m.name.lowercase()}")
                    ) {
                        Text(
                            text = m.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Rounded Viewfinder with corner brackets, capture button, and Photo Picker
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 3.dp,
                border = BorderStroke(1.dp, ext.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(228.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(ext.subtleSurface)
                    ) {
                        if (previewBitmap != null && uiState !is ScanUiState.Idle) {
                            Image(
                                bitmap = previewBitmap.asImageBitmap(),
                                contentDescription = "Captured photo preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (hasCameraPerm) {
                            val previewView = remember { PreviewView(context) }
                            DisposableEffect(lifecycleOwner) {
                                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                                val executor = ContextCompat.getMainExecutor(context)
                                var boundProvider: ProcessCameraProvider? = null
                                cameraProviderFuture.addListener({
                                    try {
                                        val provider = cameraProviderFuture.get()
                                        boundProvider = provider
                                        val preview = Preview.Builder().build().apply {
                                            surfaceProvider = previewView.surfaceProvider
                                        }
                                        val capture = ImageCapture.Builder()
                                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                            .build()
                                        imageCapture = capture
                                        provider.unbindAll()
                                        provider.bindToLifecycle(
                                            lifecycleOwner,
                                            CameraSelector.DEFAULT_BACK_CAMERA,
                                            preview,
                                            capture
                                        )
                                    } catch (_: Exception) {
                                    }
                                }, executor)

                                onDispose {
                                    runCatching { boundProvider?.unbindAll() }
                                }
                            }
                            AndroidView(
                                factory = { previewView },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Text(
                                    text = if (permanentlyDenied) {
                                        "Camera access is turned off in Settings. You can enable it in Settings or choose a photo from your library."
                                    } else {
                                        "Camera permission allows live scanning. You may also choose any photo from your library without Camera access."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(10.dp))
                                if (permanentlyDenied) {
                                    PillSecondaryButton(
                                        text = "Open Settings",
                                        onClick = {
                                            context.startActivity(
                                                Intent(
                                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                    Uri.fromParts("package", context.packageName, null)
                                                )
                                            )
                                        },
                                        leadingIcon = Icons.Rounded.CameraAlt,
                                        testTag = "scan_open_settings_button"
                                    )
                                } else {
                                    PillSecondaryButton(
                                        text = "Enable Camera",
                                        onClick = {
                                            cameraPermRequestedOnce = true
                                            cameraPermLauncher.launch(Manifest.permission.CAMERA)
                                        },
                                        leadingIcon = Icons.Rounded.CameraAlt,
                                        testTag = "scan_enable_camera_button"
                                    )
                                }
                            }
                        }

                        // Corner Brackets Overlay
                        val bracketColor = MaterialTheme.colorScheme.primary
                        Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                            val len = 28.dp.toPx()
                            val stroke = 3.5.dp.toPx()
                            drawLine(bracketColor, Offset(0f, 0f), Offset(len, 0f), stroke, StrokeCap.Round)
                            drawLine(bracketColor, Offset(0f, 0f), Offset(0f, len), stroke, StrokeCap.Round)
                            drawLine(bracketColor, Offset(size.width, 0f), Offset(size.width - len, 0f), stroke, StrokeCap.Round)
                            drawLine(bracketColor, Offset(size.width, 0f), Offset(size.width, len), stroke, StrokeCap.Round)
                            drawLine(bracketColor, Offset(0f, size.height), Offset(len, size.height), stroke, StrokeCap.Round)
                            drawLine(bracketColor, Offset(0f, size.height), Offset(0f, size.height - len), stroke, StrokeCap.Round)
                            drawLine(bracketColor, Offset(size.width, size.height), Offset(size.width - len, size.height), stroke, StrokeCap.Round)
                            drawLine(bracketColor, Offset(size.width, size.height), Offset(size.width, size.height - len), stroke, StrokeCap.Round)
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        PillSecondaryButton(
                            text = "Gallery",
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            leadingIcon = Icons.Rounded.PhotoLibrary,
                            modifier = Modifier.weight(1f),
                            testTag = "scan_gallery_button"
                        )
                        PillPrimaryButton(
                            text = if (previewBitmap != null && uiState !is ScanUiState.Idle) "Retake" else "Capture",
                            onClick = {
                                if (previewBitmap != null && uiState !is ScanUiState.Idle) {
                                    onClearForRetake()
                                    return@PillPrimaryButton
                                }
                                if (!hasCameraPerm) {
                                    cameraPermRequestedOnce = true
                                    cameraPermLauncher.launch(Manifest.permission.CAMERA)
                                    return@PillPrimaryButton
                                }
                                val cap = imageCapture ?: return@PillPrimaryButton
                                val file = File(context.cacheDir, "raw_cap_${System.currentTimeMillis()}.jpg")
                                val opts = ImageCapture.OutputFileOptions.Builder(file).build()
                                cap.takePicture(
                                    opts,
                                    ContextCompat.getMainExecutor(context),
                                    object : ImageCapture.OnImageSavedCallback {
                                        override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                            onCaptureFile(file)
                                        }

                                        override fun onError(exception: ImageCaptureException) {
                                        }
                                    }
                                )
                            },
                            showArrow = false,
                            modifier = Modifier.weight(1f),
                            testTag = "scan_shutter_button"
                        )
                    }
                }
            }
        }

        // Daily Calorie Total in Cook Mode
        if (mode == ScanMode.COOK) {
            item {
                KuyogCard {
                    OverlineLabel(text = "TODAY'S MEAL CALORIES")
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "$todayCalories / $dailyCalorieGoal kcal",
                        style = MaterialTheme.typography.titleLarge.merge(TabularNumberTextStyle),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Result Cards (Title -> Summary -> Steps/Bullets -> Safety Note)
        when (uiState) {
            ScanUiState.Idle -> Unit
            is ScanUiState.Loading -> {
                item {
                    MascotLoadingCard(
                        kind = mascot,
                        message = uiState.message,
                        reduceMotion = reduceMotion,
                        pose = MascotPose.THINK
                    )
                }
            }
            is ScanUiState.Unclear -> {
                item {
                    KuyogCard(modifier = Modifier.testTag("scan_unclear_card")) {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                OverlineLabel(text = "PHOTO UNCLEAR")
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Unable to inspect clearly",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = uiState.reason,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(10.dp))
                        OverlineLabel(text = "PHOTO TIPS")
                        Spacer(Modifier.height(4.dp))
                        uiState.tips.forEach { tip ->
                            Text(
                                text = "• $tip",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        PillPrimaryButton(
                            text = "Retake Photo",
                            onClick = onClearForRetake,
                            showArrow = false,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "scan_unclear_retake_button"
                        )
                    }
                }
            }
            is ScanUiState.Error -> {
                item {
                    ErrorStateCard(
                        message = uiState.message,
                        onRetry = onRetry
                    )
                }
            }
            is ScanUiState.Ready -> {
                val r = uiState.result
                item {
                    KuyogCard(modifier = Modifier.testTag("scan_result_card")) {
                        // 1. Title + Overline + Speak/Stop
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                val overline = when (r) {
                                    is ScanResult.Identify -> "IDENTIFY • ${r.confidence.uppercase()} CONFIDENCE"
                                    is ScanResult.Diagnose -> "DIAGNOSE • ${r.severity.uppercase()} SEVERITY"
                                    is ScanResult.Cook -> "COOK & NUTRITION"
                                }
                                OverlineLabel(text = overline)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = r.title,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            SpeakStopIconButton(
                                isSpeaking = isSpeaking,
                                onSpeak = { onSpeak(buildScanSpeakText(r)) },
                                onStop = onStopSpeak
                            )
                        }

                        Spacer(Modifier.height(8.dp))

                        // 2. One-sentence Summary
                        Text(
                            text = r.summary,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(Modifier.height(12.dp))

                        // 3. Numbered Steps / Bullets + 4. Safety Note
                        when (r) {
                            is ScanResult.Identify -> {
                                if (r.details.isNotEmpty()) {
                                    OverlineLabel(text = "KEY DETAILS")
                                    Spacer(Modifier.height(6.dp))
                                    r.details.forEachIndexed { idx, detail ->
                                        Text(
                                            text = "${idx + 1}. $detail",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(vertical = 2.dp)
                                        )
                                    }
                                }
                                if (r.related.isNotEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                    OverlineLabel(text = "RELATED SUBJECTS")
                                    Spacer(Modifier.height(6.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        r.related.forEach { rel ->
                                            Surface(
                                                shape = CircleShape,
                                                color = ext.subtleSurface,
                                                border = BorderStroke(1.dp, ext.cardBorder)
                                            ) {
                                                Text(
                                                    text = rel,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "Safety Note: Verify critical identifications against primary field references before use or handling.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            is ScanResult.Diagnose -> {
                                val selectedChecks = remember(r) { mutableStateListOf<String>() }
                                if (r.checks.isNotEmpty()) {
                                    OverlineLabel(text = "YES / NO INSPECTION CHECKS")
                                    Spacer(Modifier.height(6.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(r.checks) { check ->
                                            val picked = check in selectedChecks
                                            FilterChip(
                                                selected = picked,
                                                onClick = {
                                                    if (picked) selectedChecks.remove(check) else selectedChecks.add(check)
                                                },
                                                label = { Text(check) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                                ),
                                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                            )
                                        }
                                    }
                                    if (selectedChecks.isNotEmpty()) {
                                        Spacer(Modifier.height(8.dp))
                                        PillSecondaryButton(
                                            text = "Refine Diagnosis",
                                            onClick = { onRecheckDiagnose(selectedChecks.toList()) },
                                            leadingIcon = Icons.Rounded.Refresh,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    Spacer(Modifier.height(12.dp))
                                }

                                OverlineLabel(text = "NUMBERED ACTION STEPS")
                                Spacer(Modifier.height(6.dp))
                                r.remedySteps.forEachIndexed { idx, step ->
                                    Text(
                                        text = "${idx + 1}. $step",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(vertical = 2.dp)
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = ext.subtleSurface,
                                    border = BorderStroke(1.dp, ext.cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(12.dp)
                                    ) {
                                        OverlineLabel(text = "SAFETY & ESCALATION")
                                        Text(
                                            text = "Safety Note: ${r.safetyNote}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "When to seek help: ${r.whenToSeekHelp}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }

                            is ScanResult.Cook -> {
                                if (r.ingredients.isNotEmpty()) {
                                    OverlineLabel(text = "DETECTED INGREDIENTS")
                                    Spacer(Modifier.height(4.dp))
                                    r.ingredients.forEach { ing ->
                                        Text(
                                            text = "• $ing",
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.padding(vertical = 1.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                }

                                OverlineLabel(text = "COOKING STEPS")
                                Spacer(Modifier.height(4.dp))
                                r.steps.forEachIndexed { idx, step ->
                                    Text(
                                        text = "${idx + 1}. $step",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(vertical = 2.dp)
                                    )
                                }

                                Spacer(Modifier.height(12.dp))
                                OverlineLabel(text = "ESTIMATED NUTRITION")
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    MetricStat("Calories", "${r.calories} kcal")
                                    MetricStat("Protein", "${r.protein} g")
                                    MetricStat("Carbs", "${r.carbs} g")
                                    MetricStat("Fat", "${r.fat} g")
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "Safety Note: ${r.portionNote.ifBlank { "Check internal food temperatures and allergen ingredients before serving." }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Clarifying Follow-up Question + Suggestion Chips
                        if (!r.followUpQuestion.isNullOrBlank()) {
                            Spacer(Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ext.subtleSurface,
                                border = BorderStroke(1.dp, ext.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = r.followUpQuestion!!,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (r.followUpChips.isNotEmpty()) {
                                        Spacer(Modifier.height(8.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            r.followUpChips.forEach { chip ->
                                                AssistChip(
                                                    onClick = { onAnswerFollowUp(chip) },
                                                    label = { Text(chip) },
                                                    modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        // Save & Share Action Row
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            PillSecondaryButton(
                                text = if (uiState.savedToRoom) "Saved" else "Save",
                                onClick = onSaveToHistory,
                                enabled = !uiState.savedToRoom,
                                leadingIcon = if (uiState.savedToRoom) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                modifier = Modifier.weight(1f),
                                testTag = "scan_save_button"
                            )
                            PillSecondaryButton(
                                text = "Share",
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, r.title)
                                        putExtra(Intent.EXTRA_TEXT, buildScanSpeakText(r))
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share scan summary"))
                                },
                                leadingIcon = Icons.Rounded.Share,
                                modifier = Modifier.weight(1f),
                                testTag = "scan_share_button"
                            )
                        }
                    }
                }
            }
        }

        // Saved Scan History
        if (scanHistory.isNotEmpty()) {
            item {
                KuyogCard {
                    OverlineLabel(text = "SAVED SCANS (${scanHistory.size})")
                    Spacer(Modifier.height(8.dp))
                    scanHistory.take(5).forEach { s ->
                        Text(
                            text = "• [${s.mode}] ${s.title}" + if (s.totalCalories > 0) " (${s.totalCalories} kcal)" else "",
                            style = MaterialTheme.typography.bodyMedium.merge(TabularNumberTextStyle),
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun buildScanSpeakText(result: ScanResult): String = when (result) {
    is ScanResult.Identify -> "${result.title}. ${result.summary} ${result.details.joinToString(". ")}"
    is ScanResult.Diagnose -> "${result.title}. ${result.summary} Steps: ${result.remedySteps.joinToString(". ")}. Safety note: ${result.safetyNote}"
    is ScanResult.Cook -> "${result.title}. ${result.summary} Calories: ${result.calories}. Steps: ${result.steps.joinToString(". ")}"
}

private tailrec fun Context.findScanActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findScanActivity()
    else -> null
}
