package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.LaunchDestination
import com.example.data.voice.ChimeHelper
import com.example.ui.components.OverlineLabel
import com.example.ui.mascot.MascotCanvas
import com.example.ui.mascot.MascotExpression
import com.example.ui.mascot.MascotKind
import com.example.ui.mascot.MascotPose
import com.example.ui.mascot.shouldReduceMotion
import com.example.ui.theme.LocalKuyogColors
import com.example.ui.theme.SparkleGold
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun SplashScreen(
    preloadProgress: Float,
    destination: LaunchDestination?,
    reduceMotion: Boolean,
    soundMuted: Boolean,
    onStartPreload: () -> Unit,
    onFinished: (LaunchDestination) -> Unit
) {
    val effectiveReduce = shouldReduceMotion(reduceMotion)
    var phase by remember { mutableIntStateOf(if (effectiveReduce) 2 else 0) }
    val slideOffset = remember { Animatable(if (effectiveReduce) 0f else 1f) }
    val bannerScale = remember { Animatable(if (effectiveReduce) 1f else 0.85f) }

    LaunchedEffect(Unit) {
        onStartPreload()
        if (!effectiveReduce) {
            phase = 0
            slideOffset.animateTo(0f, animationSpec = tween(800, easing = FastOutSlowInEasing))
            phase = 1
            bannerScale.animateTo(1f, animationSpec = tween(550, easing = FastOutSlowInEasing))
            delay(200)
            phase = 2
            ChimeHelper.playCalmChime(soundMuted)
            delay(1500)
        } else {
            delay(1200)
        }
        val target = destination ?: LaunchDestination.ONBOARDING
        onFinished(target)
    }

    SplashScreenContent(
        phase = phase,
        slideFraction = slideOffset.value,
        bannerScale = bannerScale.value,
        preloadProgress = preloadProgress,
        reduceMotion = effectiveReduce
    )
}

@Composable
fun SplashScreenContent(
    phase: Int,
    slideFraction: Float,
    bannerScale: Float,
    preloadProgress: Float,
    reduceMotion: Boolean
) {
    val ext = LocalKuyogColors.current
    val kuyoPose = when (phase) {
        0 -> MascotPose.SPRINT
        1 -> MascotPose.CHEER
        else -> MascotPose.WAVE
    }
    val yogiPose = when (phase) {
        0 -> MascotPose.SPRINT
        1 -> MascotPose.CHEER
        else -> MascotPose.IDLE
    }
    val expr = when (phase) {
        0 -> MascotExpression.BRAVE
        1 -> MascotExpression.JOY
        else -> MascotExpression.HAPPY
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 24.dp)
            .testTag("splash_screen")
    ) {
        Spacer(Modifier.height(12.dp))

        // Framed double-border banner with four-point corner sparkles
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (phase >= 1) 1f else 0.2f)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 4.dp,
                border = BorderStroke(1.5.dp, ext.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .padding(6.dp)
                        .border(1.dp, ext.cardBorder.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                        .padding(horizontal = 20.dp, vertical = 20.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OverlineLabel(text = "WELCOME TO KUYOGLIVE")
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "KuyogLive",
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Your Wellness, Exploration, and Food Companion",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Corner 4-point sparkles
            if (phase >= 1) {
                SplashCornerSparkle(Modifier.align(Alignment.TopStart).padding(2.dp))
                SplashCornerSparkle(Modifier.align(Alignment.TopEnd).padding(2.dp))
                SplashCornerSparkle(Modifier.align(Alignment.BottomStart).padding(2.dp))
                SplashCornerSparkle(Modifier.align(Alignment.BottomEnd).padding(2.dp))
            }
        }

        Spacer(Modifier.height(16.dp))

        // Duo Mascot Stage Card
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
                    .padding(vertical = 24.dp, horizontal = 12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val shiftPx = (slideFraction * 120f).roundToInt()
                    MascotCanvas(
                        kind = MascotKind.KUYO,
                        expression = expr,
                        pose = kuyoPose,
                        reduceMotion = reduceMotion,
                        size = 136.dp,
                        modifier = Modifier.offset { IntOffset(-shiftPx, 0) }
                    )
                    Spacer(Modifier.width(8.dp))
                    MascotCanvas(
                        kind = MascotKind.YOGI,
                        expression = expr,
                        pose = yogiPose,
                        reduceMotion = reduceMotion,
                        size = 136.dp,
                        modifier = Modifier.offset { IntOffset(shiftPx, 0) }
                    )
                }

                Spacer(Modifier.height(14.dp))

                AnimatedVisibility(
                    visible = phase >= 2,
                    enter = fadeIn(tween(300)) + scaleIn(initialScale = 0.94f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, ext.cardBorder)
                    ) {
                        Text(
                            text = "Welcome to KuyogLive. Please enjoy your session.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // Slim progress bar tied to real preload
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Preparing your workspace...",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 0.4.sp
            )
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { preloadProgress.coerceIn(0.15f, 1f) },
                color = MaterialTheme.colorScheme.primary,
                trackColor = ext.subtleSurface,
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .height(6.dp)
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
private fun SplashCornerSparkle(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(18.dp)) {
        val r = size.minDimension * 0.45f
        val c = Offset(size.width / 2f, size.height / 2f)
        val inner = r * 0.34f
        val p = Path().apply {
            moveTo(c.x, c.y - r)
            quadraticTo(c.x + inner * 0.4f, c.y - inner * 0.4f, c.x + r, c.y)
            quadraticTo(c.x + inner * 0.4f, c.y + inner * 0.4f, c.x, c.y + r)
            quadraticTo(c.x - inner * 0.4f, c.y + inner * 0.4f, c.x - r, c.y)
            quadraticTo(c.x - inner * 0.4f, c.y - inner * 0.4f, c.x, c.y - r)
            close()
        }
        drawPath(p, SparkleGold)
    }
}
