package com.example.ui.mascot

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.components.OverlineLabel
import com.example.ui.screens.AmbientSymbol
import com.example.ui.screens.HomePlaygroundState
import com.example.ui.screens.PlaygroundActivity
import com.example.ui.theme.Emerald
import com.example.ui.theme.Ivory
import com.example.ui.theme.KuyoBowPinkBase
import com.example.ui.theme.KuyoBowPinkHighlight
import com.example.ui.theme.LocalKuyogColors
import com.example.ui.theme.MascotCreamBody
import com.example.ui.theme.MascotHeartPink
import com.example.ui.theme.MascotOutline
import com.example.ui.theme.MascotShade
import com.example.ui.theme.MascotShadowDark
import com.example.ui.theme.MascotShadowLight
import com.example.ui.theme.Obsidian
import com.example.ui.theme.Sand
import com.example.ui.theme.SparkleGold
import com.example.ui.theme.YogiBlueBase
import com.example.ui.theme.YogiBlueShadow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private class PlaygroundPathCache {
    val eggPath = Path()
    val stringPath = Path()
    val starPath = Path()
    val zPath = Path()
    val notePath = Path()
}

@Composable
fun HomePlaygroundStage(
    kind: MascotKind,
    state: HomePlaygroundState,
    bubbleText: String?,
    squashPulse: Float,
    isLoadingReply: Boolean,
    reduceMotion: Boolean,
    onScreenResumedChange: (Boolean) -> Unit,
    onTouchReaction: (MascotTouchReaction) -> Unit,
    modifier: Modifier = Modifier,
    stageHeight: Dp? = null
) {
    val ext = LocalKuyogColors.current
    val effectiveReduce = shouldReduceMotion(reduceMotion)
    val lifecycleOwner = LocalLifecycleOwner.current
    val pathCache = remember { PlaygroundPathCache() }

    var isResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    isResumed = true
                    onScreenResumedChange(true)
                }
                Lifecycle.Event.ON_PAUSE -> {
                    isResumed = false
                    onScreenResumedChange(false)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Continuous clock & smoothed spatial coordinates driven by a single 60fps-capped frame loop
    var breathPhase by remember { mutableFloatStateOf(0f) }
    var blinkPhase by remember { mutableFloatStateOf(0f) }
    var actionPhase by remember { mutableFloatStateOf(0f) }
    var propPhase by remember { mutableFloatStateOf(0f) }
    var currentX by remember { mutableFloatStateOf(0.50f) }
    var currentFacing by remember { mutableFloatStateOf(1f) }
    var currentBallX by remember { mutableFloatStateOf(0.72f) }
    var currentStarX by remember { mutableFloatStateOf(0.24f) }
    var currentBalloonX by remember { mutableFloatStateOf(0.76f) }
    var anticipationProgress by remember { mutableFloatStateOf(0f) } // > 0 during crouch before hop/cheer
    var lastTokenSeen by remember { mutableLongStateOf(-1L) }

    LaunchedEffect(state.activityToken, state.activity, effectiveReduce, state.isPausedForInput) {
        if (state.activityToken != lastTokenSeen) {
            lastTokenSeen = state.activityToken
            if (!effectiveReduce && !state.isPausedForInput &&
                (state.activity == PlaygroundActivity.HOP || state.activity == PlaygroundActivity.CHEER)
            ) {
                anticipationProgress = 1f
            } else {
                anticipationProgress = 0f
            }
        }
    }

    val isLoopPaused = state.isPausedForInput && !isLoadingReply
    val shouldRunClock = isResumed && !isLoopPaused

    LaunchedEffect(shouldRunClock, effectiveReduce, isLoadingReply, state) {
        if (!shouldRunClock) return@LaunchedEffect
        var lastNanos = 0L
        val minFrameNanos = 16_000_000L // cap at ~60fps
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos == 0L) {
                    lastNanos = frameNanos
                    return@withFrameNanos
                }
                val elapsed = frameNanos - lastNanos
                if (elapsed < minFrameNanos) return@withFrameNanos
                val dt = (elapsed / 1_000_000_000f).coerceAtMost(0.05f)
                lastNanos = frameNanos

                // Always-on gentle breathing even when Reduce Motion is enabled
                breathPhase = (breathPhase + dt / 2.6f) % 1f

                if (effectiveReduce) {
                    currentX = 0.50f
                    currentFacing = 1f
                    anticipationProgress = 0f
                    return@withFrameNanos
                }

                blinkPhase = (blinkPhase + dt / 4.6f) % 1f
                propPhase = (propPhase + dt / 3.4f) % 1f

                val actionCycleSec = when (state.activity) {
                    PlaygroundActivity.SPRINT, PlaygroundActivity.CHASE_STAR, PlaygroundActivity.CHASE_BALL -> 0.44f
                    PlaygroundActivity.HOP, PlaygroundActivity.CHEER -> 0.68f
                    PlaygroundActivity.DANCE -> 0.72f
                    PlaygroundActivity.WALK_LOOK, PlaygroundActivity.PLAY_BALL -> 0.78f
                    PlaygroundActivity.NAP -> 2.8f
                    else -> 1.15f
                }
                actionPhase = (actionPhase + dt / actionCycleSec) % 1f

                if (anticipationProgress > 0f) {
                    anticipationProgress = (anticipationProgress - dt * 5.2f).coerceAtLeast(0f)
                }

                // Smooth horizontal movement & clamped bounds across full width
                val targetX = if (isLoadingReply) 0.50f else state.targetXFraction.coerceIn(0.04f, 0.96f)
                val travelSpeed = when (state.activity) {
                    PlaygroundActivity.SPRINT, PlaygroundActivity.CHASE_BALL, PlaygroundActivity.CHASE_STAR -> 0.52f
                    else -> 0.28f
                }
                val dx = targetX - currentX
                if (abs(dx) > 0.002f) {
                    val step = travelSpeed * dt
                    currentX = if (abs(dx) <= step) targetX else currentX + (if (dx > 0f) step else -step)
                } else {
                    currentX = targetX
                }

                // Smooth horizontal facing flip (+1 right, -1 left)
                val desiredFacing = if (abs(dx) > 0.015f) {
                    if (dx > 0f) 1f else -1f
                } else if (state.facingRight) {
                    1f
                } else {
                    -1f
                }
                val df = desiredFacing - currentFacing
                if (abs(df) > 0.01f) {
                    val flipRate = dt * 7.5f
                    currentFacing = if (abs(df) <= flipRate) desiredFacing else currentFacing + (if (df > 0f) flipRate else -flipRate)
                } else {
                    currentFacing = desiredFacing
                }

                // Smooth prop glides toward targets
                currentBallX += (state.ballTargetXFraction - currentBallX) * (dt * 3.8f).coerceAtMost(1f)
                currentStarX += (state.starTargetXFraction - currentStarX) * (dt * 2.5f).coerceAtMost(1f)
                currentBalloonX += (state.balloonTargetXFraction - currentBalloonX) * (dt * 2.2f).coerceAtMost(1f)
            }
        }
    }

    val squashAnim by animateFloatAsState(
        targetValue = squashPulse,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 360f),
        label = "playground_squash"
    )

    val effectivePose = when {
        isLoadingReply || state.isPausedForInput -> MascotPose.THINK
        effectiveReduce -> MascotPose.IDLE
        else -> state.pose
    }
    val effectiveExpression = when {
        isLoadingReply -> MascotExpression.BRAVE
        state.isPausedForInput -> MascotExpression.HAPPY
        effectiveReduce && !state.isTouchOverride -> MascotExpression.HAPPY
        else -> state.emotion
    }

    val talkBackDesc = when {
        isLoadingReply || state.isPausedForInput -> "${kind.displayName} is thinking"
        else -> "${kind.displayName} is playing"
    }

    var dragAccumX by remember { mutableFloatStateOf(0f) }
    var dragAccumY by remember { mutableFloatStateOf(0f) }

    val groundColor = if (ext.isDark) Ivory.copy(alpha = 0.24f) else Obsidian.copy(alpha = 0.20f)
    val ledgeFill = if (ext.isDark) Color(0xFF3A4A5E) else Color(0xFFA7D2F5)
    val shadowColor = if (ext.isDark) MascotShadowDark.copy(alpha = 0.55f) else MascotShadowLight.copy(alpha = 0.72f)
    val ballPrimary = if (ext.isDark) Sand else Emerald
    val ballSecondary = Ivory
    val balloonColor = if (kind == MascotKind.KUYO) KuyoBowPinkBase else YogiBlueBase

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val computedStageHeight = stageHeight ?: (maxHeight * 0.45f).coerceIn(320.dp, 420.dp)
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ext.stageBackground,
            shadowElevation = 3.dp,
            border = BorderStroke(1.dp, ext.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(computedStageHeight)
                .testTag("home_playground_stage")
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
                    .semantics { contentDescription = talkBackDesc }
                    .pointerInput(kind, currentX) {
                        detectTapGestures(
                            onTap = { offset ->
                                val stageH = this.size.height.toFloat()
                                val stageW = this.size.width.toFloat()
                                val unitEst = (stageH * 0.38f) / 1.40f
                                val marginPx = 12.dp.toPx()
                                val minMascotX = marginPx + unitEst * 0.46f
                                val maxMascotX = (stageW - marginPx - unitEst * 0.46f).coerceAtLeast(minMascotX)
                                val mascotCenterX = minMascotX + (maxMascotX - minMascotX) * currentX.coerceIn(0f, 1f)
                                val mascotRadiusX = unitEst * 0.56f
                                val isTopAccessory = abs(offset.x - mascotCenterX) <= mascotRadiusX * 0.85f &&
                                    offset.y in (stageH * 0.32f)..(stageH * 0.52f)
                                val isYogiBowTie = kind == MascotKind.YOGI &&
                                    abs(offset.x - mascotCenterX) <= mascotRadiusX * 0.65f &&
                                    offset.y in (stageH * 0.60f)..(stageH * 0.76f)
                                if (isTopAccessory || isYogiBowTie) {
                                    onTouchReaction(MascotTouchReaction.ACCESSORY_TAP)
                                } else {
                                    onTouchReaction(MascotTouchReaction.TAP)
                                }
                            },
                            onDoubleTap = { onTouchReaction(MascotTouchReaction.DOUBLE_TAP) },
                            onLongPress = { onTouchReaction(MascotTouchReaction.LONG_PRESS) }
                        )
                    }
                    .pointerInput(kind) {
                        detectDragGestures(
                            onDragStart = {
                                dragAccumX = 0f
                                dragAccumY = 0f
                            },
                            onDrag = { _, dragAmount ->
                                dragAccumX += dragAmount.x
                                dragAccumY += dragAmount.y
                            },
                            onDragEnd = {
                                if (dragAccumY < -48f && abs(dragAccumY) > abs(dragAccumX)) {
                                    onTouchReaction(MascotTouchReaction.SWIPE_UP)
                                } else if (abs(dragAccumX) > 48f) {
                                    onTouchReaction(MascotTouchReaction.SWIPE_HORIZONTAL)
                                }
                            }
                        )
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    // Mascot total visual height ~38% of stage height (~130-150dp on standard stages)
                    val unit = ((h * 0.38f) / 1.40f).coerceAtLeast(48f)
                    val strokeW = (unit * 0.044f).coerceAtLeast(2.4f)
                    val groundY = h * 0.78f
                    val marginPx = 12.dp.toPx()

                    // 1. Drawn ground line at 78% of stage height
                    drawLine(
                        color = groundColor,
                        start = Offset(marginPx, groundY),
                        end = Offset((w - marginPx).coerceAtLeast(marginPx + 1f), groundY),
                        strokeWidth = (strokeW * 0.85f).coerceAtLeast(2f),
                        cap = StrokeCap.Round
                    )

                // 2. Props in Canvas: Star, Balloon (overhead/mid-sky), Ball (on ground line)
                val propSin = if (effectiveReduce) 0f else sin(propPhase * 2f * PI.toFloat())
                val propCos = if (effectiveReduce) 0f else cos(propPhase * 2f * PI.toFloat())

                // Twinkling Star prop
                val starX = w * currentStarX.coerceIn(0.14f, 0.86f)
                val starY = h * 0.27f + propCos * unit * 0.09f
                val starRadius = unit * 0.14f
                drawPlaygroundStar(
                    center = Offset(starX, starY),
                    outerR = starRadius,
                    rotationDeg = if (effectiveReduce) 0f else propSin * 14f,
                    strokeW = strokeW * 0.8f,
                    path = pathCache.starPath
                )

                // Floating Balloon prop
                val balloonX = w * currentBalloonX.coerceIn(0.14f, 0.86f)
                val balloonBob = if (state.activity == PlaygroundActivity.CHASE_BALLOON && !effectiveReduce) {
                    -abs(sin(actionPhase * 2f * PI.toFloat())) * unit * 0.16f + propSin * unit * 0.07f
                } else {
                    propSin * unit * 0.08f
                }
                val balloonY = h * 0.24f + balloonBob
                drawPlaygroundBalloon(
                    center = Offset(balloonX, balloonY),
                    radius = unit * 0.17f,
                    fill = balloonColor,
                    strokeW = strokeW * 0.85f,
                    stringPath = pathCache.stringPath,
                    sway = propCos * unit * 0.06f
                )

                // Playground Ball prop on floor line
                val ballX = w * currentBallX.coerceIn(0.12f, 0.88f)
                val ballR = unit * 0.135f
                val ballBounceY = if ((state.activity == PlaygroundActivity.CHASE_BALL || state.activity == PlaygroundActivity.PLAY_BALL) && !effectiveReduce) {
                    -abs(sin(actionPhase * 2f * PI.toFloat())) * unit * 0.16f
                } else 0f
                val ballY = groundY - ballR + ballBounceY
                drawOval(
                    color = shadowColor,
                    topLeft = Offset(ballX - ballR * 0.85f, groundY - ballR * 0.22f),
                    size = Size(ballR * 1.7f, ballR * 0.42f)
                )
                drawPlaygroundBall(
                    center = Offset(ballX, ballY),
                    radius = ballR,
                    primary = ballPrimary,
                    secondary = ballSecondary,
                    strokeW = strokeW * 0.85f,
                    spinDeg = (currentBallX - 0.5f) * 320f
                )

                // 3. Mascot physics & animations
                val breathSin = sin(breathPhase * 2f * PI.toFloat())
                val actionSin = if (effectiveReduce || isLoopPaused) 0f else sin(actionPhase * 2f * PI.toFloat())
                val actionCos = if (effectiveReduce || isLoopPaused) 1f else cos(actionPhase * 2f * PI.toFloat())
                val isBlinking = !effectiveReduce && !isLoopPaused && (
                    (blinkPhase in 0.84f..0.875f) || (blinkPhase in 0.90f..0.935f)
                )

                val crouchDip = if (effectiveReduce || isLoopPaused) 0f else sin(anticipationProgress * PI.toFloat())
                val breathScaleY = 1f + breathSin * (if (effectiveExpression == MascotExpression.SLEEPY) 0.028f else 0.02f) +
                    squashAnim * 0.11f - crouchDip * 0.13f
                val breathScaleX = 1f - breathSin * 0.014f - squashAnim * 0.08f + crouchDip * 0.11f
                val bowWiggle = if (effectiveReduce || isLoopPaused) 0f else breathSin * 3.5f

                val minMascotX = marginPx + unit * 0.46f
                val maxMascotX = (w - marginPx - unit * 0.46f).coerceAtLeast(minMascotX)
                val mascotX = (minMascotX + (maxMascotX - minMascotX) * currentX.coerceIn(0f, 1f))
                    .coerceIn(minMascotX, maxMascotX)
                val mascotBaseY = groundY - unit * 0.69f

                val hopLift = if (effectiveReduce || isLoopPaused) {
                    0f
                } else {
                    when (state.activity) {
                        PlaygroundActivity.CHEER, PlaygroundActivity.CHASE_BALLOON -> -abs(actionSin) * unit * 0.28f * (1f - crouchDip)
                        PlaygroundActivity.HOP -> -abs(actionSin) * unit * 0.24f * (1f - crouchDip)
                        PlaygroundActivity.SPRINT, PlaygroundActivity.CHASE_BALL, PlaygroundActivity.CHASE_STAR -> -abs(actionSin) * unit * 0.09f
                        PlaygroundActivity.WALK_LOOK, PlaygroundActivity.PLAY_BALL -> -abs(actionSin) * unit * 0.06f
                        PlaygroundActivity.DANCE -> -abs(actionSin) * unit * 0.08f
                        else -> 0f
                    }
                }

                val twirlSpinScale = if (state.activity == PlaygroundActivity.TWIRL && !effectiveReduce && !isLoopPaused) {
                    val c = cos(actionPhase * 2f * PI.toFloat())
                    if (abs(c) < 0.22f) (if (c >= 0f) 0.22f else -0.22f) else c
                } else 1f

                val bodyLean = if (effectiveReduce || isLoopPaused) {
                    if (effectivePose == MascotPose.THINK) -5f else 0f
                } else {
                    when (effectivePose) {
                        MascotPose.SPRINT -> 11f
                        MascotPose.WALK -> actionSin * 4f
                        MascotPose.THINK -> -6f
                        else -> if (state.activity == PlaygroundActivity.DANCE) actionSin * 7f else 0f
                    }
                }

                val mascotCenter = Offset(mascotX, mascotBaseY)
                val ledgeTop = groundY - unit * 0.44f
                val ledgeLeft = w * 0.13f
                val ledgeW = w * 0.22f
                val ledgeH = groundY - ledgeTop

                // Floor shadow beneath mascot (smaller during jump; hidden if peeking behind ledge)
                if (effectivePose != MascotPose.PEEK) {
                    val shadowScale = (1f + hopLift / (unit * 0.85f)).coerceIn(0.55f, 1.05f)
                    drawOval(
                        color = shadowColor,
                        topLeft = Offset(mascotCenter.x - unit * 0.44f * shadowScale, groundY - unit * 0.055f),
                        size = Size(unit * 0.88f * shadowScale, unit * 0.13f * shadowScale)
                    )
                }

                // Draw mascot (if not peeking, draw ledge in background first; if peeking, draw ledge AFTER mascot!)
                if (effectivePose != MascotPose.PEEK) {
                    drawSmallStageLedge(
                        left = ledgeLeft,
                        top = ledgeTop,
                        width = ledgeW,
                        height = ledgeH,
                        fill = ledgeFill,
                        strokeW = strokeW * 0.85f,
                        drawPaws = false
                    )
                }

                val eyeDartOffset = when {
                    effectivePose == MascotPose.PEEK && !effectiveReduce && !isLoopPaused ->
                        Offset(actionSin * unit * 0.035f, 0f)
                    state.activity == PlaygroundActivity.WALK_LOOK && !effectiveReduce && !isLoopPaused ->
                        Offset(actionCos * unit * 0.025f, 0f)
                    else -> Offset.Zero
                }

                val peekSlideY = if (effectivePose == MascotPose.PEEK) {
                    if (effectiveReduce || isLoopPaused) unit * 0.18f else unit * (0.18f + actionSin * 0.025f)
                } else 0f

                val horizontalScale = (if (abs(currentFacing) < 0.25f) {
                    if (currentFacing >= 0f) 0.25f else -0.25f
                } else currentFacing) * twirlSpinScale

                translate(left = 0f, top = hopLift + peekSlideY) {
                    scale(scaleX = horizontalScale, scaleY = 1f, pivot = mascotCenter) {
                        rotate(degrees = bodyLean, pivot = mascotCenter) {
                            scale(
                                scaleX = breathScaleX,
                                scaleY = breathScaleY,
                                pivot = Offset(mascotCenter.x, mascotCenter.y + unit * 0.5f)
                            ) {
                                // Feet
                                if (effectivePose != MascotPose.PEEK) {
                                    val leftFootLift = when {
                                        effectiveReduce || isLoopPaused -> 0f
                                        effectivePose == MascotPose.WALK -> if (actionSin > 0f) -actionSin * unit * 0.10f else 0f
                                        effectivePose == MascotPose.SPRINT -> -abs(actionSin) * unit * 0.13f
                                        else -> 0f
                                    }
                                    val rightFootLift = when {
                                        effectiveReduce || isLoopPaused -> 0f
                                        effectivePose == MascotPose.WALK -> if (actionSin < 0f) actionSin * unit * 0.10f else 0f
                                        effectivePose == MascotPose.SPRINT -> -abs(actionCos) * unit * 0.13f
                                        else -> 0f
                                    }
                                    val footW = unit * 0.24f
                                    val footH = unit * 0.15f
                                    listOf(
                                        Offset(mascotCenter.x - unit * 0.21f, mascotCenter.y + unit * 0.62f + leftFootLift),
                                        Offset(mascotCenter.x + unit * 0.21f, mascotCenter.y + unit * 0.62f + rightFootLift)
                                    ).forEach { fp ->
                                        drawOval(
                                            color = MascotCreamBody,
                                            topLeft = Offset(fp.x - footW / 2f, fp.y - footH / 2f),
                                            size = Size(footW, footH)
                                        )
                                        drawOval(
                                            color = MascotOutline,
                                            topLeft = Offset(fp.x - footW / 2f, fp.y - footH / 2f),
                                            size = Size(footW, footH),
                                            style = Stroke(width = strokeW)
                                        )
                                    }
                                }

                                // Arms
                                if (effectivePose != MascotPose.PEEK) {
                                    val armW = unit * 0.14f
                                    val armH = unit * 0.24f
                                    val leftShoulder = Offset(mascotCenter.x - unit * 0.44f, mascotCenter.y + unit * 0.04f)
                                    val rightShoulder = Offset(mascotCenter.x + unit * 0.44f, mascotCenter.y + unit * 0.04f)
                                    val leftArmAngle = when (effectivePose) {
                                        MascotPose.WAVE -> 132f + actionSin * 14f
                                        MascotPose.CHEER -> 142f + actionSin * 8f
                                        MascotPose.SHRUG -> 110f
                                        MascotPose.SPRINT -> 45f + actionSin * 24f
                                        MascotPose.WALK -> 24f + actionSin * 14f
                                        else -> if (state.activity == PlaygroundActivity.STRETCH) 148f else 24f
                                    }
                                    val rightArmAngle = when (effectivePose) {
                                        MascotPose.CHEER -> -142f - actionSin * 8f
                                        MascotPose.POINT -> -92f
                                        MascotPose.SHRUG -> -110f
                                        MascotPose.THINK -> -128f
                                        MascotPose.SPRINT -> -45f - actionSin * 24f
                                        MascotPose.WALK -> -24f - actionSin * 14f
                                        else -> if (state.activity == PlaygroundActivity.STRETCH) -148f else -24f
                                    }
                                    rotate(leftArmAngle, pivot = leftShoulder) {
                                        drawOval(
                                            color = MascotCreamBody,
                                            topLeft = Offset(leftShoulder.x - armW / 2f, leftShoulder.y - armH * 0.2f),
                                            size = Size(armW, armH)
                                        )
                                        drawOval(
                                            color = MascotOutline,
                                            topLeft = Offset(leftShoulder.x - armW / 2f, leftShoulder.y - armH * 0.2f),
                                            size = Size(armW, armH),
                                            style = Stroke(width = strokeW)
                                        )
                                    }
                                    if (effectivePose != MascotPose.THINK) {
                                        rotate(rightArmAngle, pivot = rightShoulder) {
                                            drawOval(
                                                color = MascotCreamBody,
                                                topLeft = Offset(rightShoulder.x - armW / 2f, rightShoulder.y - armH * 0.2f),
                                                size = Size(armW, armH)
                                            )
                                            drawOval(
                                                color = MascotOutline,
                                                topLeft = Offset(rightShoulder.x - armW / 2f, rightShoulder.y - armH * 0.2f),
                                                size = Size(armW, armH),
                                                style = Stroke(width = strokeW)
                                            )
                                        }
                                    }
                                }

                                // Egg body using pre-allocated Path
                                val bodyW = unit * 0.88f
                                val bodyH = unit * 1.12f
                                val topY = mascotCenter.y - bodyH * 0.52f
                                val botY = mascotCenter.y + bodyH * 0.48f
                                pathCache.eggPath.rewind()
                                pathCache.eggPath.apply {
                                    moveTo(mascotCenter.x, topY)
                                    cubicTo(
                                        mascotCenter.x + bodyW * 0.48f, topY,
                                        mascotCenter.x + bodyW * 0.54f, mascotCenter.y + bodyH * 0.06f,
                                        mascotCenter.x + bodyW * 0.48f, mascotCenter.y + bodyH * 0.26f
                                    )
                                    cubicTo(
                                        mascotCenter.x + bodyW * 0.42f, botY,
                                        mascotCenter.x + bodyW * 0.16f, botY,
                                        mascotCenter.x, botY
                                    )
                                    cubicTo(
                                        mascotCenter.x - bodyW * 0.16f, botY,
                                        mascotCenter.x - bodyW * 0.42f, botY,
                                        mascotCenter.x - bodyW * 0.48f, mascotCenter.y + bodyH * 0.26f
                                    )
                                    cubicTo(
                                        mascotCenter.x - bodyW * 0.54f, mascotCenter.y + bodyH * 0.06f,
                                        mascotCenter.x - bodyW * 0.48f, topY,
                                        mascotCenter.x, topY
                                    )
                                    close()
                                }
                                drawPath(pathCache.eggPath, MascotCreamBody)
                                clipPath(pathCache.eggPath) {
                                    drawOval(
                                        color = MascotShade,
                                        topLeft = Offset(mascotCenter.x - bodyW * 0.62f, topY - bodyH * 0.08f),
                                        size = Size(bodyW * 1.24f, bodyH * 1.14f),
                                        style = Stroke(width = unit * 0.13f)
                                    )
                                }
                                drawPath(pathCache.eggPath, MascotOutline, style = Stroke(width = strokeW))

                                // Face
                                drawMascotFace(
                                    kind = kind,
                                    expression = effectiveExpression,
                                    faceCenter = Offset(mascotCenter.x, mascotCenter.y - unit * 0.04f),
                                    unit = unit,
                                    strokeW = strokeW,
                                    isBlinking = isBlinking,
                                    eyeDartOffset = eyeDartOffset
                                )

                                // Bow / Tuft
                                when (kind) {
                                    MascotKind.KUYO -> drawKuyoPinkBow(
                                        topCenter = Offset(mascotCenter.x, topY - unit * 0.02f),
                                        unit = unit,
                                        wiggleDeg = bowWiggle,
                                        strokeW = strokeW
                                    )
                                    MascotKind.YOGI -> {
                                        drawYogiTuft(
                                            topCenter = Offset(mascotCenter.x, topY),
                                            unit = unit,
                                            wiggleDeg = bowWiggle,
                                            strokeW = strokeW
                                        )
                                        if (effectivePose != MascotPose.PEEK) {
                                            drawYogiBowTie(
                                                center = Offset(mascotCenter.x, mascotCenter.y + unit * 0.34f),
                                                unit = unit,
                                                strokeW = strokeW
                                            )
                                        }
                                    }
                                }

                                // Think arm in front of chin
                                if (effectivePose == MascotPose.THINK) {
                                    val chinArmCenter = Offset(mascotCenter.x + unit * 0.17f, mascotCenter.y + unit * 0.21f)
                                    rotate(-68f, pivot = chinArmCenter) {
                                        drawOval(
                                            color = MascotCreamBody,
                                            topLeft = Offset(chinArmCenter.x - unit * 0.07f, chinArmCenter.y - unit * 0.12f),
                                            size = Size(unit * 0.14f, unit * 0.24f)
                                        )
                                        drawOval(
                                            color = MascotOutline,
                                            topLeft = Offset(chinArmCenter.x - unit * 0.07f, chinArmCenter.y - unit * 0.12f),
                                            size = Size(unit * 0.14f, unit * 0.24f),
                                            style = Stroke(width = strokeW)
                                        )
                                    }
                                }
                            }
                        }

                        // Pose motion lines / thought bubbles (not PEEK ledge)
                        if (effectivePose != MascotPose.PEEK) {
                            drawPoseAccessories(
                                pose = effectivePose,
                                center = mascotCenter,
                                unit = unit,
                                strokeW = strokeW,
                                phase = if (isLoopPaused && !isLoadingReply) 0.25f else actionPhase,
                                ledgeColor = ledgeFill
                            )
                        }
                    }

                    // Small ambient Canvas symbols (no unsolicited text bubbles)
                    if (!effectiveReduce && !isLoopPaused && !isLoadingReply) {
                        drawAmbientSymbol(
                            symbol = state.ambientSymbol,
                            mascotCenter = mascotCenter,
                            unit = unit,
                            strokeW = strokeW,
                            phase = actionPhase,
                            kind = kind,
                            pathCache = pathCache
                        )
                    }
                }

                // If PEEK pose, render ledge in foreground right over lower body + paws gripping top edge
                if (effectivePose == MascotPose.PEEK) {
                    drawSmallStageLedge(
                        left = ledgeLeft,
                        top = ledgeTop,
                        width = ledgeW,
                        height = ledgeH,
                        fill = ledgeFill,
                        strokeW = strokeW * 0.85f,
                        drawPaws = true,
                        pawCenterX = mascotX.coerceIn(ledgeLeft + unit * 0.35f, ledgeLeft + ledgeW - unit * 0.35f),
                        unit = unit
                    )
                }
            }

            // Calm overline badge top-left
            OverlineLabel(
                text = "${kind.displayName.uppercase()} • PLAYGROUND",
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            )

            // Touch reaction pill ONLY when user interacts (never unsolicited during free play)
            AnimatedVisibility(
                visible = bubbleText != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 38.dp, start = 16.dp, end = 16.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    shadowElevation = 2.dp
                ) {
                    Text(
                        text = bubbleText.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
    }
}

private fun DrawScope.drawSmallStageLedge(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    fill: Color,
    strokeW: Float,
    drawPaws: Boolean,
    pawCenterX: Float = left + width * 0.5f,
    unit: Float = 60f
) {
    drawRoundRect(
        color = fill,
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(unit * 0.14f, unit * 0.14f)
    )
    drawRoundRect(
        color = MascotOutline,
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(unit * 0.14f, unit * 0.14f),
        style = Stroke(width = strokeW)
    )
    if (drawPaws) {
        listOf(-unit * 0.22f, unit * 0.22f).forEach { dx ->
            drawOval(
                color = MascotCreamBody,
                topLeft = Offset(pawCenterX + dx - unit * 0.085f, top - unit * 0.05f),
                size = Size(unit * 0.17f, unit * 0.10f)
            )
            drawOval(
                color = MascotOutline,
                topLeft = Offset(pawCenterX + dx - unit * 0.085f, top - unit * 0.05f),
                size = Size(unit * 0.17f, unit * 0.10f),
                style = Stroke(width = strokeW)
            )
        }
    }
}

private fun DrawScope.drawPlaygroundBall(
    center: Offset,
    radius: Float,
    primary: Color,
    secondary: Color,
    strokeW: Float,
    spinDeg: Float
) {
    rotate(degrees = spinDeg, pivot = center) {
        drawCircle(color = secondary, radius = radius, center = center)
        drawArc(
            color = primary,
            startAngle = -55f,
            sweepAngle = 110f,
            useCenter = true,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2f, radius * 2f)
        )
        drawArc(
            color = primary,
            startAngle = 125f,
            sweepAngle = 110f,
            useCenter = true,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2f, radius * 2f)
        )
        drawCircle(
            color = MascotOutline,
            radius = radius,
            center = center,
            style = Stroke(width = strokeW)
        )
    }
}

private fun DrawScope.drawPlaygroundBalloon(
    center: Offset,
    radius: Float,
    fill: Color,
    strokeW: Float,
    stringPath: Path,
    sway: Float
) {
    val knot = Offset(center.x, center.y + radius * 1.18f)
    stringPath.rewind()
    stringPath.apply {
        moveTo(knot.x, knot.y)
        quadraticTo(knot.x + sway, knot.y + radius * 0.9f, knot.x - sway * 0.5f, knot.y + radius * 1.9f)
    }
    drawPath(stringPath, MascotOutline.copy(alpha = 0.65f), style = Stroke(width = strokeW * 0.7f, cap = StrokeCap.Round))

    drawOval(
        color = fill,
        topLeft = Offset(center.x - radius * 0.88f, center.y - radius * 1.05f),
        size = Size(radius * 1.76f, radius * 2.15f)
    )
    drawArc(
        color = KuyoBowPinkHighlight.copy(alpha = 0.75f),
        startAngle = 210f,
        sweepAngle = 70f,
        useCenter = false,
        topLeft = Offset(center.x - radius * 0.62f, center.y - radius * 0.78f),
        size = Size(radius * 1.0f, radius * 1.2f),
        style = Stroke(width = strokeW * 0.85f, cap = StrokeCap.Round)
    )
    drawOval(
        color = MascotOutline,
        topLeft = Offset(center.x - radius * 0.88f, center.y - radius * 1.05f),
        size = Size(radius * 1.76f, radius * 2.15f),
        style = Stroke(width = strokeW)
    )
}

private fun DrawScope.drawPlaygroundStar(
    center: Offset,
    outerR: Float,
    rotationDeg: Float,
    strokeW: Float,
    path: Path
) {
    val innerR = outerR * 0.45f
    rotate(degrees = rotationDeg, pivot = center) {
        path.rewind()
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) outerR else innerR
            val angle = (i * 36f - 90f) * PI.toFloat() / 180f
            val x = center.x + cos(angle) * r
            val y = center.y + sin(angle) * r
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, SparkleGold)
        drawPath(path, MascotOutline, style = Stroke(width = strokeW, join = StrokeJoin.Round))
    }
}

private fun DrawScope.drawAmbientSymbol(
    symbol: AmbientSymbol,
    mascotCenter: Offset,
    unit: Float,
    strokeW: Float,
    phase: Float,
    kind: MascotKind,
    pathCache: PlaygroundPathCache
) {
    val floatLift = phase * unit * 0.24f
    val symbolAlpha = (1f - phase * 0.45f).coerceIn(0.35f, 1f)
    when (symbol) {
        AmbientSymbol.NONE -> Unit
        AmbientSymbol.SPARKLES -> {
            val pulse = 0.85f + 0.22f * sin(phase * 2f * PI.toFloat())
            drawFourPointSparkle(
                center = Offset(mascotCenter.x - unit * 0.56f, mascotCenter.y - unit * 0.50f),
                radius = unit * 0.08f * pulse,
                color = SparkleGold
            )
            drawFourPointSparkle(
                center = Offset(mascotCenter.x + unit * 0.56f, mascotCenter.y - unit * 0.44f),
                radius = unit * 0.065f * pulse,
                color = SparkleGold
            )
        }
        AmbientSymbol.HEART -> {
            drawSmallHeart(
                center = Offset(mascotCenter.x + unit * 0.52f, mascotCenter.y - unit * 0.46f - floatLift),
                size = unit * 0.14f,
                color = (if (kind == MascotKind.KUYO) MascotHeartPink else YogiBlueBase).copy(alpha = symbolAlpha),
                outlineWidth = strokeW * 0.55f
            )
        }
        AmbientSymbol.MUSIC_NOTES -> {
            val nx = mascotCenter.x + unit * 0.52f
            val ny = mascotCenter.y - unit * 0.48f - floatLift * 0.7f
            val headR = unit * 0.055f
            pathCache.notePath.rewind()
            pathCache.notePath.apply {
                moveTo(nx + headR * 0.8f, ny)
                lineTo(nx + headR * 0.8f, ny - unit * 0.18f)
                lineTo(nx + headR * 2.3f, ny - unit * 0.22f)
                lineTo(nx + headR * 2.3f, ny - unit * 0.04f)
            }
            val noteColor = (if (kind == MascotKind.KUYO) KuyoBowPinkBase else YogiBlueShadow).copy(alpha = symbolAlpha)
            drawCircle(noteColor, radius = headR, center = Offset(nx, ny))
            drawCircle(noteColor, radius = headR, center = Offset(nx + headR * 1.5f, ny - unit * 0.04f))
            drawPath(pathCache.notePath, noteColor, style = Stroke(width = strokeW * 0.9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        AmbientSymbol.ZZZ -> {
            val zx = mascotCenter.x + unit * 0.46f
            val zy = mascotCenter.y - unit * 0.46f - floatLift * 0.85f
            val r = unit * 0.06f
            pathCache.zPath.rewind()
            pathCache.zPath.apply {
                moveTo(zx - r, zy - r)
                lineTo(zx + r, zy - r)
                lineTo(zx - r, zy + r)
                lineTo(zx + r, zy + r)
            }
            drawPath(
                path = pathCache.zPath,
                color = YogiBlueShadow.copy(alpha = symbolAlpha),
                style = Stroke(width = strokeW * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}
