package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.voice.ChimeHelper
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.KuyogCard
import com.example.ui.components.OverlineLabel
import com.example.ui.components.PillPrimaryButton
import com.example.ui.components.PillSecondaryButton
import com.example.ui.mascot.InteractiveMascotStage
import com.example.ui.mascot.MascotExpression
import com.example.ui.mascot.MascotKind
import com.example.ui.mascot.MascotPose
import com.example.ui.mascot.MascotTouchReaction
import com.example.ui.mascot.shouldReduceMotion
import com.example.ui.theme.LocalKuyogColors
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import kotlinx.coroutines.delay
import java.util.concurrent.Executors
import kotlin.math.abs

@Composable
fun PlayScreen(
    mascot: MascotKind,
    reduceMotion: Boolean,
    soundMuted: Boolean,
    demoMode: Boolean,
    onClose: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val ext = LocalKuyogColors.current
    val effectiveReduce = shouldReduceMotion(reduceMotion)

    var copyFaceActive by remember { mutableStateOf(false) }
    var permissionDeniedNote by remember { mutableStateOf(false) }
    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    var currentExpression by remember { mutableStateOf(MascotExpression.HAPPY) }
    var currentPose by remember { mutableStateOf(MascotPose.IDLE) }
    var squashPulse by remember { mutableFloatStateOf(0f) }
    var statusText by remember { mutableStateOf("Tap ${mascot.displayName} or enable Copy Face to mirror expressions.") }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPerm = granted
        if (granted) {
            permissionDeniedNote = false
            copyFaceActive = true
            statusText = "Mirroring your expression calmly."
        } else {
            permissionDeniedNote = true
            copyFaceActive = false
            statusText = "Camera access declined. Continuing calm stage play."
        }
    }

    // Stop Copy Face immediately if lifecycle goes into ON_PAUSE
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE && copyFaceActive) {
                copyFaceActive = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Calm randomized loop when Copy Face is OFF
    LaunchedEffect(copyFaceActive, effectiveReduce, mascot) {
        if (copyFaceActive) return@LaunchedEffect
        if (effectiveReduce) {
            currentExpression = MascotExpression.CALM
            currentPose = MascotPose.IDLE
            return@LaunchedEffect
        }
        val playSequence = listOf(
            MascotPose.WAVE to MascotExpression.HAPPY,
            MascotPose.CHEER to MascotExpression.JOY,
            MascotPose.WALK to MascotExpression.PLAYFUL,
            MascotPose.PEEK to MascotExpression.STARRY,
            MascotPose.SPRINT to MascotExpression.BRAVE
        )
        var step = 0
        while (!copyFaceActive) {
            val (nextPose, nextExpr) = playSequence[step % playSequence.size]
            currentPose = nextPose
            currentExpression = nextExpr
            delay(3200L)
            step++
        }
    }

    val ringTransition = rememberInfiniteTransition(label = "play_ring")
    val ringPulse by ringTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_scale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp
            )
            .testTag("play_screen")
    ) {
        if (demoMode) {
            DemoModeBanner()
        }

        // Top Bar with Close X button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                OverlineLabel(text = "COMPANION STAGE")
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Play with ${mascot.displayName}",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
                modifier = Modifier.size(48.dp)
            ) {
                IconButton(
                    onClick = {
                        copyFaceActive = false
                        onClose()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("play_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Play stage",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Breathing Ring & Bounded Mascot Stage
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ext.stageBackground,
            shadowElevation = 3.dp,
            border = BorderStroke(1.dp, ext.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp, horizontal = 16.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(238.dp)
                        .clip(CircleShape)
                        .clipToBounds()
                        .border(
                            width = if (copyFaceActive) 3.dp else 2.dp,
                            color = MaterialTheme.colorScheme.primary.copy(
                                alpha = if (effectiveReduce) 0.35f else (0.28f * ringPulse).coerceIn(0.2f, 0.55f)
                            ),
                            shape = CircleShape
                        )
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f), CircleShape)
                ) {
                    InteractiveMascotStage(
                        kind = mascot,
                        expression = currentExpression,
                        pose = currentPose,
                        reduceMotion = effectiveReduce,
                        squashPulse = squashPulse,
                        size = 196.dp,
                        onReaction = { reaction ->
                            if (copyFaceActive) return@InteractiveMascotStage
                            ChimeHelper.playCalmChime(soundMuted)
                            squashPulse = 1f
                            when (reaction) {
                                MascotTouchReaction.TAP -> {
                                    currentPose = MascotPose.WAVE
                                    currentExpression = MascotExpression.HAPPY
                                    statusText = "${mascot.displayName} waves calmly."
                                }
                                MascotTouchReaction.DOUBLE_TAP -> {
                                    currentPose = MascotPose.CHEER
                                    currentExpression = MascotExpression.JOY
                                    statusText = "${mascot.displayName} celebrates with a hop."
                                }
                                MascotTouchReaction.LONG_PRESS -> {
                                    currentPose = MascotPose.IDLE
                                    currentExpression = MascotExpression.CALM
                                    statusText = "${mascot.displayName} settles quietly."
                                }
                                MascotTouchReaction.SWIPE_HORIZONTAL -> {
                                    currentPose = MascotPose.WALK
                                    currentExpression = MascotExpression.PLAYFUL
                                    statusText = "${mascot.displayName} takes a gentle stroll."
                                }
                                MascotTouchReaction.SWIPE_UP -> {
                                    currentPose = MascotPose.CHEER
                                    currentExpression = MascotExpression.STARRY
                                    statusText = "${mascot.displayName} leaps lightly."
                                }
                                MascotTouchReaction.ACCESSORY_TAP -> {
                                    currentPose = MascotPose.IDLE
                                    currentExpression = MascotExpression.SHY
                                    statusText = "${mascot.displayName} smiles shyly."
                                }
                            }
                            squashPulse = 0f
                        }
                    )
                }

                Spacer(Modifier.height(14.dp))

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, ext.cardBorder)
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Copy Face Controls Card (OFF by default, live camera only here when toggled ON)
        KuyogCard {
            OverlineLabel(text = "EXPRESSION MIRRORING")
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Copy Face Mode",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Uses your front camera on-device with ML Kit to mirror smiles, winks, and head tilts onto ${mascot.displayName}.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (permissionDeniedNote) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Camera permission was denied. Grant Camera permission to use Copy Face mirroring.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(Modifier.height(14.dp))

            if (!copyFaceActive) {
                PillPrimaryButton(
                    text = "Start Copy Face",
                    onClick = {
                        if (hasCameraPerm) {
                            permissionDeniedNote = false
                            copyFaceActive = true
                            statusText = "Mirroring your expression calmly."
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    showArrow = false,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "play_copy_face_button"
                )
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Compact front camera preview thumbnail
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .border(1.dp, ext.cardBorder, RoundedCornerShape(18.dp))
                            .background(ext.subtleSurface)
                    ) {
                        CopyFaceCameraAnalyzer(
                            onFaceDetected = { face ->
                                val mapped = mapFaceToMascot(face)
                                currentExpression = mapped.first
                                currentPose = mapped.second
                                statusText = "Mirrored expression: ${mapped.first.name.lowercase().replaceFirstChar { it.uppercase() }}"
                            },
                            onNoFace = {
                                currentExpression = MascotExpression.CALM
                                currentPose = MascotPose.IDLE
                                statusText = "Looking calmly for your face in frame..."
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Face,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Live on-device",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        PillSecondaryButton(
                            text = "Stop",
                            onClick = {
                                copyFaceActive = false
                                statusText = "Copy Face stopped."
                            },
                            leadingIcon = Icons.Rounded.Stop,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "play_stop_copy_face"
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun CopyFaceCameraAnalyzer(
    onFaceDetected: (Face) -> Unit,
    onNoFace: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }

    DisposableEffect(lifecycleOwner) {
        val analysisExecutor = Executors.newSingleThreadExecutor()
        val detector = FaceDetection.getClient(
            FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                .enableTracking()
                .build()
        )
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val mainExecutor = ContextCompat.getMainExecutor(context)
        var boundProvider: ProcessCameraProvider? = null

        cameraProviderFuture.addListener({
            try {
                val provider = cameraProviderFuture.get()
                boundProvider = provider

                val preview = Preview.Builder().build().apply {
                    surfaceProvider = previewView.surfaceProvider
                }
                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .apply {
                        setAnalyzer(analysisExecutor) { imageProxy ->
                            val mediaImage = imageProxy.image
                            if (mediaImage == null) {
                                imageProxy.close()
                                return@setAnalyzer
                            }
                            val inputImage = InputImage.fromMediaImage(
                                mediaImage,
                                imageProxy.imageInfo.rotationDegrees
                            )
                            detector.process(inputImage)
                                .addOnSuccessListener(mainExecutor) { faces ->
                                    val first = faces.firstOrNull()
                                    if (first != null) onFaceDetected(first) else onNoFace()
                                }
                                .addOnCompleteListener {
                                    imageProxy.close()
                                }
                        }
                    }

                provider.unbindAll()
                provider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_FRONT_CAMERA,
                    preview,
                    imageAnalysis
                )
            } catch (_: Exception) {
            }
        }, mainExecutor)

        onDispose {
            runCatching { boundProvider?.unbindAll() }
            runCatching { detector.close() }
            runCatching { analysisExecutor.shutdownNow() }
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}

private fun mapFaceToMascot(face: Face): Pair<MascotExpression, MascotPose> {
    val smile = face.smilingProbability ?: -1f
    val leftEye = face.leftEyeOpenProbability ?: -1f
    val rightEye = face.rightEyeOpenProbability ?: -1f
    val headTiltZ = abs(face.headEulerAngleZ)
    val headTurnY = abs(face.headEulerAngleY)

    return when {
        smile > 0.72f -> MascotExpression.JOY to MascotPose.CHEER
        smile > 0.38f -> MascotExpression.HAPPY to MascotPose.WAVE
        (leftEye in 0f..0.32f && rightEye > 0.62f) ||
            (rightEye in 0f..0.32f && leftEye > 0.62f) -> MascotExpression.WINK to MascotPose.IDLE
        leftEye in 0f..0.24f && rightEye in 0f..0.24f -> MascotExpression.SLEEPY to MascotPose.IDLE
        headTurnY > 20f -> MascotExpression.SHOCKED to MascotPose.PEEK
        headTiltZ > 15f -> MascotExpression.PLAYFUL to MascotPose.THINK
        else -> MascotExpression.CALM to MascotPose.IDLE
    }
}
