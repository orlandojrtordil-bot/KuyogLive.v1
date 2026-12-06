package com.example.ui.mascot

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.wellness.PoseSpec
import com.example.data.wellness.PoseSpecValidator
import com.example.ui.theme.LocalKuyogColors
import com.example.ui.theme.MascotCreamBody
import com.example.ui.theme.MascotOutline
import com.example.ui.theme.MascotShade
import com.example.ui.theme.MascotShadowDark
import com.example.ui.theme.MascotShadowLight
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun shouldReduceMotion(userPreference: Boolean): Boolean {
    val context = LocalContext.current
    val systemScale = remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        } catch (_: Exception) {
            1f
        }
    }
    return userPreference || systemScale == 0f
}

@Composable
fun MascotCanvas(
    kind: MascotKind,
    expression: MascotExpression = MascotExpression.CALM,
    pose: MascotPose = MascotPose.IDLE,
    reduceMotion: Boolean = false,
    size: Dp = 156.dp,
    squashPulse: Float = 0f,
    poseSpec: PoseSpec? = null,
    externalPhase: Float? = null,
    modifier: Modifier = Modifier
) {
    val effectiveReduce = shouldReduceMotion(reduceMotion)
    val ext = LocalKuyogColors.current
    val shadowColor = if (ext.isDark) MascotShadowDark.copy(alpha = 0.5f) else MascotShadowLight.copy(alpha = 0.72f)
    val ledgeColor = if (ext.isDark) Color(0xFF3A4A5E) else Color(0xFFA7D2F5)

    val validSpec = poseSpec?.takeIf { PoseSpecValidator.isValid(it) }
    val eggPath = remember { Path() }
    val infiniteTransition = rememberInfiniteTransition(label = "mascot_ambient")

    val breathRaw by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (pose == MascotPose.TIRED) 3800 else 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "breath"
    )
    val blinkRaw by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "blink"
    )
    val actionRaw by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = validSpec?.cycleDurationMs ?: when (pose) {
                    MascotPose.SPRINT -> 420
                    MascotPose.CHEER -> 680
                    MascotPose.WALK -> 760
                    else -> 1100
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "action"
    )

    val animBreath = if (effectiveReduce) 0f else breathRaw
    val animBlink = if (effectiveReduce) 0f else blinkRaw
    val animAction = if (effectiveReduce) 0.25f else (externalPhase ?: actionRaw)
    val syncedKeyframe = validSpec?.sampleAt(if (effectiveReduce) 0f else (externalPhase ?: actionRaw))

    // Two quick blinks per loop
    val isBlinking = !effectiveReduce && (
        (animBlink in 0.84f..0.875f) || (animBlink in 0.90f..0.935f)
    )

    val squashAnim by animateFloatAsState(
        targetValue = squashPulse,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 360f),
        label = "squash"
    )

    val breathSin = sin(animBreath * 2f * PI.toFloat())
    val actionSin = sin(animAction * 2f * PI.toFloat())

    val breathScaleY = 1f + breathSin * (if (pose == MascotPose.TIRED) 0.03f else 0.02f) + squashAnim * 0.10f
    val breathScaleX = 1f - breathSin * 0.014f - squashAnim * 0.08f
    val bowWiggle = if (effectiveReduce) 0f else breathSin * 3.5f

    Canvas(
        modifier = modifier
            .size(size)
            .clipToBounds()
            .semantics {
                contentDescription = "${kind.displayName} mascot, ${expression.name.lowercase()} expression"
            }
    ) {
        val unit = minOf(this.size.width, this.size.height) * 0.52f
        val center = Offset(this.size.width / 2f, this.size.height * 0.53f)
        val strokeW = (unit * 0.042f).coerceAtLeast(2.2f)

        val jumpLift = if (syncedKeyframe != null) {
            (syncedKeyframe.bodyOffsetY * unit * 0.48f).coerceIn(-unit * 0.16f, unit * 0.16f)
        } else {
            when (pose) {
                MascotPose.CHEER -> -abs(actionSin) * unit * 0.18f
                MascotPose.WALK -> -abs(actionSin) * unit * 0.05f
                MascotPose.SPRINT -> -abs(actionSin) * unit * 0.06f
                else -> 0f
            }
        }
        val bodyLean = if (syncedKeyframe != null) {
            (syncedKeyframe.torsoTiltDeg * 0.30f + (syncedKeyframe.headDeg + syncedKeyframe.neckDeg) * 0.22f)
                .coerceIn(-24f, 24f)
        } else {
            when (pose) {
                MascotPose.SPRINT -> 11f
                MascotPose.WALK -> actionSin * 4f
                MascotPose.THINK -> -6f
                else -> 0f
            }
        }
        val peekSlideY = if (pose == MascotPose.PEEK && syncedKeyframe == null) {
            if (effectiveReduce) unit * 0.14f else unit * (0.14f + sin(animAction * 2f * PI.toFloat()) * 0.02f)
        } else 0f

        val eyeDartOffset = if (pose == MascotPose.PEEK && !effectiveReduce) {
            Offset(sin(animAction * 2f * PI.toFloat()) * unit * 0.035f, 0f)
        } else Offset.Zero

        // Floor shadow (shrinks on cheer jump; omitted when peeking behind ledge)
        if (pose != MascotPose.PEEK || syncedKeyframe != null) {
            val shadowScale = (1f + jumpLift / (unit * 0.7f)).coerceIn(0.6f, 1.05f)
            drawOval(
                color = shadowColor,
                topLeft = Offset(
                    center.x - unit * 0.44f * shadowScale,
                    center.y + unit * 0.68f
                ),
                size = Size(unit * 0.88f * shadowScale, unit * 0.14f * shadowScale)
            )
        }

        translate(left = 0f, top = jumpLift + peekSlideY) {
            rotate(degrees = bodyLean, pivot = center) {
                scale(scaleX = breathScaleX, scaleY = breathScaleY, pivot = Offset(center.x, center.y + unit * 0.5f)) {
                    // Feet (hidden behind ledge in PEEK unless driven by poseSpec)
                    if (pose != MascotPose.PEEK || syncedKeyframe != null) {
                        val leftFootLift = if (syncedKeyframe != null) {
                            (-syncedKeyframe.kneeLeftDeg / 160f * unit * 0.10f - syncedKeyframe.ankleLeftDeg / 65f * unit * 0.05f)
                                .coerceIn(-unit * 0.14f, unit * 0.04f)
                        } else {
                            when (pose) {
                                MascotPose.WALK -> if (actionSin > 0f) -actionSin * unit * 0.09f else 0f
                                MascotPose.SPRINT -> -abs(actionSin) * unit * 0.12f
                                else -> 0f
                            }
                        }
                        val rightFootLift = if (syncedKeyframe != null) {
                            (-syncedKeyframe.kneeRightDeg / 160f * unit * 0.10f - syncedKeyframe.ankleRightDeg / 65f * unit * 0.05f)
                                .coerceIn(-unit * 0.14f, unit * 0.04f)
                        } else {
                            when (pose) {
                                MascotPose.WALK -> if (actionSin < 0f) actionSin * unit * 0.09f else 0f
                                MascotPose.SPRINT -> -abs(cos(animAction * 2f * PI.toFloat())) * unit * 0.12f
                                else -> 0f
                            }
                        }
                        val leftSpreadX = syncedKeyframe?.let {
                            val dir = if (validSpec?.view == com.example.data.wellness.PoseView.SIDE) 0.0008f else -0.0012f
                            (it.hipLeftDeg * dir * unit).coerceIn(-unit * 0.10f, unit * 0.10f)
                        } ?: 0f
                        val rightSpreadX = syncedKeyframe?.let {
                            val dir = if (validSpec?.view == com.example.data.wellness.PoseView.SIDE) -0.0008f else 0.0012f
                            (it.hipRightDeg * dir * unit).coerceIn(-unit * 0.10f, unit * 0.10f)
                        } ?: 0f

                        val footW = unit * 0.24f
                        val footH = unit * 0.15f
                        val leftFootPos = Offset(center.x - unit * 0.21f + leftSpreadX, center.y + unit * 0.62f + leftFootLift)
                        val rightFootPos = Offset(center.x + unit * 0.21f + rightSpreadX, center.y + unit * 0.62f + rightFootLift)

                        listOf(leftFootPos, rightFootPos).forEach { fp ->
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

                    // Arms behind or beside body (except PEEK paws unless synced by poseSpec)
                    if (pose != MascotPose.PEEK || syncedKeyframe != null) {
                        val armW = unit * 0.14f
                        val armH = unit * 0.24f
                        val leftShoulder = Offset(center.x - unit * 0.44f, center.y + unit * 0.04f)
                        val rightShoulder = Offset(center.x + unit * 0.44f, center.y + unit * 0.04f)

                        val leftArmAngle = if (syncedKeyframe != null) {
                            if (validSpec?.view == com.example.data.wellness.PoseView.SIDE) {
                                (-syncedKeyframe.shoulderLeftDeg - syncedKeyframe.elbowLeftDeg * 0.18f + syncedKeyframe.wristLeftDeg * 0.12f)
                                    .coerceIn(-165f, 165f)
                            } else {
                                (syncedKeyframe.shoulderLeftDeg + syncedKeyframe.elbowLeftDeg * 0.20f + syncedKeyframe.wristLeftDeg * 0.12f)
                                    .coerceIn(-165f, 165f)
                            }
                        } else {
                            when (pose) {
                                MascotPose.WAVE -> 132f + actionSin * 14f
                                MascotPose.CHEER -> 142f + actionSin * 8f
                                MascotPose.SHRUG -> 110f
                                MascotPose.TIRED -> 20f
                                MascotPose.SPRINT -> 45f + actionSin * 24f
                                MascotPose.WALK -> 24f + actionSin * 14f
                                else -> 24f
                            }
                        }
                        val rightArmAngle = if (syncedKeyframe != null) {
                            if (validSpec?.view == com.example.data.wellness.PoseView.SIDE) {
                                (syncedKeyframe.shoulderRightDeg - syncedKeyframe.elbowRightDeg * 0.18f + syncedKeyframe.wristRightDeg * 0.12f)
                                    .coerceIn(-165f, 165f)
                            } else {
                                (syncedKeyframe.shoulderRightDeg + syncedKeyframe.elbowRightDeg * 0.20f + syncedKeyframe.wristRightDeg * 0.12f)
                                    .coerceIn(-165f, 165f)
                            }
                        } else {
                            when (pose) {
                                MascotPose.CHEER -> -142f - actionSin * 8f
                                MascotPose.POINT -> -92f
                                MascotPose.SHRUG -> -110f
                                MascotPose.TIRED -> -20f
                                MascotPose.THINK -> -128f
                                MascotPose.SPRINT -> -45f - actionSin * 24f
                                MascotPose.WALK -> -24f - actionSin * 14f
                                else -> -24f
                            }
                        }

                        // Left arm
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
                        // Right arm (drawn after body if THINK and not synced)
                        if (pose != MascotPose.THINK || syncedKeyframe != null) {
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

                    // Egg Body Path (narrower top, wider lower curves matching sheet proportions)
                    val bodyW = unit * 0.88f
                    val bodyH = unit * 1.12f
                    val topY = center.y - bodyH * 0.52f
                    val botY = center.y + bodyH * 0.48f
                    eggPath.rewind()
                    eggPath.apply {
                        moveTo(center.x, topY)
                        cubicTo(
                            center.x + bodyW * 0.48f, topY,
                            center.x + bodyW * 0.54f, center.y + bodyH * 0.06f,
                            center.x + bodyW * 0.48f, center.y + bodyH * 0.26f
                        )
                        cubicTo(
                            center.x + bodyW * 0.42f, botY,
                            center.x + bodyW * 0.16f, botY,
                            center.x, botY
                        )
                        cubicTo(
                            center.x - bodyW * 0.16f, botY,
                            center.x - bodyW * 0.42f, botY,
                            center.x - bodyW * 0.48f, center.y + bodyH * 0.26f
                        )
                        cubicTo(
                            center.x - bodyW * 0.54f, center.y + bodyH * 0.06f,
                            center.x - bodyW * 0.48f, topY,
                            center.x, topY
                        )
                        close()
                    }
                    drawPath(eggPath, MascotCreamBody)

                    // Subtle rim shadow clipped inside egg body
                    clipPath(eggPath) {
                        drawOval(
                            color = MascotShade,
                            topLeft = Offset(center.x - bodyW * 0.62f, topY - bodyH * 0.08f),
                            size = Size(bodyW * 1.24f, bodyH * 1.14f),
                            style = Stroke(width = unit * 0.13f)
                        )
                    }
                    drawPath(eggPath, MascotOutline, style = Stroke(width = strokeW))

                    // Face
                    drawMascotFace(
                        kind = kind,
                        expression = if (pose == MascotPose.TIRED) MascotExpression.SAD else expression,
                        faceCenter = Offset(center.x, center.y - unit * 0.04f),
                        unit = unit,
                        strokeW = strokeW,
                        isBlinking = isBlinking,
                        eyeDartOffset = eyeDartOffset
                    )

                    // Yogi bow tie or Kuyo pink bow
                    when (kind) {
                        MascotKind.KUYO -> drawKuyoPinkBow(
                            topCenter = Offset(center.x, topY - unit * 0.02f),
                            unit = unit,
                            wiggleDeg = bowWiggle,
                            strokeW = strokeW
                        )
                        MascotKind.YOGI -> {
                            drawYogiTuft(
                                topCenter = Offset(center.x, topY),
                                unit = unit,
                                wiggleDeg = bowWiggle,
                                strokeW = strokeW
                            )
                            if (pose != MascotPose.PEEK) {
                                drawYogiBowTie(
                                    center = Offset(center.x, center.y + unit * 0.34f),
                                    unit = unit,
                                    strokeW = strokeW
                                )
                            }
                        }
                    }

                    // Think pose chin arm drawn in front (only when not synced to poseSpec)
                    if (pose == MascotPose.THINK && syncedKeyframe == null) {
                        val chinArmCenter = Offset(center.x + unit * 0.17f, center.y + unit * 0.21f)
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

            // Pose-specific foreground elements (only when not synced to poseSpec)
            if (syncedKeyframe == null) {
                drawPoseAccessories(
                    pose = pose,
                    center = center,
                    unit = unit,
                    strokeW = strokeW,
                    phase = animAction,
                    ledgeColor = ledgeColor
                )
            }
        }
    }
}

private fun cos(v: Float): Float = kotlin.math.cos(v)

enum class MascotTouchReaction {
    TAP,
    DOUBLE_TAP,
    LONG_PRESS,
    SWIPE_HORIZONTAL,
    SWIPE_UP,
    ACCESSORY_TAP
}

@Composable
fun InteractiveMascotStage(
    kind: MascotKind,
    expression: MascotExpression,
    pose: MascotPose,
    reduceMotion: Boolean,
    squashPulse: Float,
    onReaction: (MascotTouchReaction) -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 176.dp
) {
    var dragAccumX by remember { mutableFloatStateOf(0f) }
    var dragAccumY by remember { mutableFloatStateOf(0f) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clipToBounds()
            .pointerInput(kind) {
                detectTapGestures(
                    onTap = { offset ->
                        val isTopAccessory = offset.y < this.size.height * 0.26f &&
                            offset.x in (this.size.width * 0.30f)..(this.size.width * 0.70f)
                        val isYogiBowTie = kind == MascotKind.YOGI &&
                            offset.y in (this.size.height * 0.62f)..(this.size.height * 0.78f) &&
                            offset.x in (this.size.width * 0.34f)..(this.size.width * 0.66f)
                        if (isTopAccessory || isYogiBowTie) {
                            onReaction(MascotTouchReaction.ACCESSORY_TAP)
                        } else {
                            onReaction(MascotTouchReaction.TAP)
                        }
                    },
                    onDoubleTap = { onReaction(MascotTouchReaction.DOUBLE_TAP) },
                    onLongPress = { onReaction(MascotTouchReaction.LONG_PRESS) }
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
                            onReaction(MascotTouchReaction.SWIPE_UP)
                        } else if (abs(dragAccumX) > 48f) {
                            onReaction(MascotTouchReaction.SWIPE_HORIZONTAL)
                        }
                    }
                )
            }
    ) {
        MascotCanvas(
            kind = kind,
            expression = expression,
            pose = pose,
            reduceMotion = reduceMotion,
            size = size,
            squashPulse = squashPulse,
            modifier = Modifier.fillMaxSize()
        )
    }
}
