package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.wellness.ExerciseIllustrationType
import com.example.data.wellness.FixedSkeletonRig
import com.example.data.wellness.PoseKeyframe
import com.example.data.wellness.PoseSpec
import com.example.data.wellness.PoseSpecValidator
import com.example.data.wellness.PoseView
import com.example.data.wellness.SolvedRig
import com.example.data.wellness.Vec2
import com.example.ui.mascot.shouldReduceMotion
import com.example.ui.theme.Emerald
import com.example.ui.theme.Ivory
import com.example.ui.theme.LocalKuyogColors
import com.example.ui.theme.MascotCheeks
import com.example.ui.theme.MascotCreamBody
import com.example.ui.theme.MascotOutline
import com.example.ui.theme.MascotShade
import com.example.ui.theme.MascotShadowDark
import com.example.ui.theme.MascotShadowLight
import com.example.ui.theme.Obsidian
import com.example.ui.theme.Sand
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private class CartoonGuidePathCache {
    val limbPath = Path()
    val torsoPath = Path()
    val shortsPath = Path()
    val hairPath = Path()
    val mouthPath = Path()
    val shoePath = Path()
    val highlightPath = Path()
}

private data class CartoonAthletePalette(
    val topFill: Color,
    val topFarFill: Color,
    val topHighlight: Color,
    val secondaryTrim: Color,
    val shortsFill: Color,
    val shortsFarFill: Color,
    val skinFill: Color,
    val skinFarFill: Color,
    val shoeFill: Color,
    val shoeFarFill: Color,
    val hairFill: Color,
    val outline: Color,
    val shadow: Color,
    val groundLine: Color
)

@Composable
fun ExerciseIllustrationCanvas(
    type: ExerciseIllustrationType,
    poseSpec: PoseSpec? = null,
    poseValid: Boolean = true,
    externalPhase: Float? = null,
    reduceMotion: Boolean = false,
    exerciseName: String = "",
    size: Dp = 104.dp,
    modifier: Modifier = Modifier
) {
    val effectiveReduce = shouldReduceMotion(reduceMotion)
    val ext = LocalKuyogColors.current
    val paths = remember { CartoonGuidePathCache() }

    val palette = remember(ext.isDark) {
        if (ext.isDark) {
            CartoonAthletePalette(
                topFill = Sand,
                topFarFill = lerp(Sand, Obsidian, 0.28f),
                topHighlight = lerp(Sand, Ivory, 0.35f),
                secondaryTrim = Ivory,
                shortsFill = Obsidian,
                shortsFarFill = Color(0xFF0E0E0E),
                skinFill = MascotCreamBody,
                skinFarFill = MascotShade,
                shoeFill = Sand,
                shoeFarFill = lerp(Sand, Obsidian, 0.28f),
                hairFill = Obsidian,
                outline = MascotOutline,
                shadow = MascotShadowDark.copy(alpha = 0.52f),
                groundLine = Ivory.copy(alpha = 0.24f)
            )
        } else {
            CartoonAthletePalette(
                topFill = Emerald,
                topFarFill = lerp(Emerald, Obsidian, 0.28f),
                topHighlight = lerp(Emerald, Ivory, 0.30f),
                secondaryTrim = Ivory,
                shortsFill = Obsidian,
                shortsFarFill = Color(0xFF2B2B2B),
                skinFill = MascotCreamBody,
                skinFarFill = MascotShade,
                shoeFill = Emerald,
                shoeFarFill = lerp(Emerald, Obsidian, 0.28f),
                hairFill = Obsidian,
                outline = MascotOutline,
                shadow = MascotShadowLight.copy(alpha = 0.72f),
                groundLine = Obsidian.copy(alpha = 0.18f)
            )
        }
    }

    val validSpec = poseSpec?.takeIf { poseValid && PoseSpecValidator.isValid(it) }

    val internalPhase = if (validSpec != null && externalPhase == null && !effectiveReduce) {
        val transition = rememberInfiniteTransition(label = "exercise_pose")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = validSpec.cycleDurationMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "pose_phase"
        )
        anim
    } else 0f

    val activePhase = if (effectiveReduce) 0f else (externalPhase ?: internalPhase)
    val desc = buildString {
        append("Form guide illustration")
        if (exerciseName.isNotBlank()) append(" for ").append(exerciseName)
        if (poseSpec != null && !poseValid) append(", pose preview unavailable")
    }

    Canvas(
        modifier = modifier
            .size(size)
            .clipToBounds()
            .semantics { contentDescription = desc }
    ) {
        val w = this.size.width
        val h = this.size.height
        val outlineW = (minOf(w, h) * 0.026f).coerceAtLeast(2.0f)

        // Ground baseline matching mascot stage proportions
        val groundY = h * 0.88f
        drawLine(
            color = palette.groundLine,
            start = Offset(w * 0.08f, groundY),
            end = Offset(w * 0.92f, groundY),
            strokeWidth = (outlineW * 0.75f).coerceAtLeast(1.5f),
            cap = StrokeCap.Round
        )

        if (validSpec != null) {
            if (effectiveReduce && validSpec.keyframes.size >= 2) {
                // Static ghost start pose + crisp peak end keyframe
                drawCartoonRiggedFigure(
                    kf = validSpec.keyframes.first(),
                    view = validSpec.view,
                    w = w,
                    h = h,
                    groundY = groundY,
                    outlineW = outlineW * 0.85f,
                    palette = palette,
                    paths = paths,
                    alphaMultiplier = 0.26f,
                    drawFloorShadow = false
                )
                drawCartoonRiggedFigure(
                    kf = validSpec.keyframes[1],
                    view = validSpec.view,
                    w = w,
                    h = h,
                    groundY = groundY,
                    outlineW = outlineW,
                    palette = palette,
                    paths = paths,
                    alphaMultiplier = 1f,
                    drawFloorShadow = true
                )
            } else {
                drawCartoonRiggedFigure(
                    kf = validSpec.sampleAt(activePhase),
                    view = validSpec.view,
                    w = w,
                    h = h,
                    groundY = groundY,
                    outlineW = outlineW,
                    palette = palette,
                    paths = paths,
                    alphaMultiplier = 1f,
                    drawFloorShadow = true
                )
            }
        } else {
            // Invalid or missing poseSpec: draw neutral calm filled athlete without guessing animated pose
            val neutralKf = fallbackKeyframeFor(type)
            val fallbackView = when (type) {
                ExerciseIllustrationType.SQUAT,
                ExerciseIllustrationType.LUNGE,
                ExerciseIllustrationType.PUSHUP,
                ExerciseIllustrationType.PLANK,
                ExerciseIllustrationType.BRIDGE,
                ExerciseIllustrationType.CALF_RAISE -> PoseView.SIDE
                else -> PoseView.FRONT
            }
            drawCartoonRiggedFigure(
                kf = neutralKf,
                view = fallbackView,
                w = w,
                h = h,
                groundY = groundY,
                outlineW = outlineW,
                palette = palette,
                paths = paths,
                alphaMultiplier = 1f,
                drawFloorShadow = true
            )
        }
    }
}

private fun fallbackKeyframeFor(type: ExerciseIllustrationType): PoseKeyframe = when (type) {
    ExerciseIllustrationType.PLANK, ExerciseIllustrationType.PUSHUP -> PoseKeyframe(
        headDeg = -8f, torsoTiltDeg = 68f, bodyOffsetY = 0.18f,
        shoulderLeftDeg = -16f, shoulderRightDeg = -12f,
        hipLeftDeg = 66f, hipRightDeg = 66f, kneeLeftDeg = 4f, kneeRightDeg = 4f
    )
    ExerciseIllustrationType.BRIDGE -> PoseKeyframe(
        headDeg = 14f, torsoTiltDeg = -78f, bodyOffsetY = 0.25f,
        shoulderLeftDeg = -84f, shoulderRightDeg = -80f,
        hipLeftDeg = -96f, hipRightDeg = -92f, kneeLeftDeg = 96f, kneeRightDeg = 92f
    )
    else -> PoseKeyframe()
}

private fun DrawScope.drawCartoonRiggedFigure(
    kf: PoseKeyframe,
    view: PoseView,
    w: Float,
    h: Float,
    groundY: Float,
    outlineW: Float,
    palette: CartoonAthletePalette,
    paths: CartoonGuidePathCache,
    alphaMultiplier: Float,
    drawFloorShadow: Boolean
) {
    val rig = FixedSkeletonRig.solve(kf, view, w, h)
    val unit = minOf(w, h)

    // Keep complete silhouette grounded neatly inside the stage bounds
    val footBottomPad = unit * 0.038f
    val lowestY = maxOf(
        rig.pelvis.y + unit * 0.04f,
        rig.ankleLeft.y + footBottomPad,
        rig.ankleRight.y + footBottomPad,
        rig.footLeft.y + footBottomPad,
        rig.footRight.y + footBottomPad,
        rig.handLeft.y + unit * 0.03f,
        rig.handRight.y + unit * 0.03f,
        rig.kneeLeft.y + unit * 0.03f,
        rig.kneeRight.y + unit * 0.03f
    )
    val highestY = minOf(
        rig.headCenter.y - rig.headRadius * 1.15f,
        rig.handLeft.y - unit * 0.03f,
        rig.handRight.y - unit * 0.03f
    )
    var dyShift = 0f
    if (lowestY > groundY - unit * 0.01f) {
        dyShift = (groundY - unit * 0.01f) - lowestY
    } else if (highestY < h * 0.06f) {
        dyShift = (h * 0.06f) - highestY
    }

    val leftestX = minOf(
        rig.headCenter.x - rig.headRadius,
        rig.handLeft.x, rig.handRight.x,
        rig.footLeft.x, rig.footRight.x,
        rig.pelvis.x - unit * 0.08f
    )
    val rightestX = maxOf(
        rig.headCenter.x + rig.headRadius,
        rig.handLeft.x, rig.handRight.x,
        rig.footLeft.x, rig.footRight.x,
        rig.pelvis.x + unit * 0.08f
    )
    var dxShift = 0f
    val marginX = w * 0.07f
    if (leftestX < marginX) dxShift = marginX - leftestX
    else if (rightestX > w - marginX) dxShift = (w - marginX) - rightestX

    val shift = Vec2(dxShift, dyShift)

    val pelvis = rig.pelvis + shift
    val chest = rig.chest + shift
    val neck = rig.neck + shift
    val headCenter = rig.headCenter + shift
    val sL = rig.shoulderLeft + shift
    val sR = rig.shoulderRight + shift
    val eL = rig.elbowLeft + shift
    val eR = rig.elbowRight + shift
    val wL = rig.wristLeft + shift
    val wR = rig.wristRight + shift
    val haL = rig.handLeft + shift
    val haR = rig.handRight + shift
    val hL = rig.hipLeft + shift
    val hR = rig.hipRight + shift
    val kL = rig.kneeLeft + shift
    val kR = rig.kneeRight + shift
    val aL = rig.ankleLeft + shift
    val aR = rig.ankleRight + shift
    val fL = rig.footLeft + shift
    val fR = rig.footRight + shift

    // Soft floor shadow directly underneath character center of mass
    if (drawFloorShadow) {
        val shadowSpan = if (view == PoseView.SIDE && kotlin.math.abs(kf.torsoTiltDeg) > 45f) {
            unit * 0.62f
        } else {
            unit * 0.42f
        }
        val shadowCenterX = ((pelvis.x + fL.x + fR.x) / 3f).coerceIn(w * 0.22f, w * 0.78f)
        drawOval(
            color = palette.shadow.copy(alpha = palette.shadow.alpha * alphaMultiplier),
            topLeft = Offset(shadowCenterX - shadowSpan * 0.5f, groundY - unit * 0.025f),
            size = Size(shadowSpan, unit * 0.065f)
        )
    }

    val outlineColor = palette.outline.copy(alpha = alphaMultiplier)
    val thighStartR = unit * 0.048f
    val kneeR = unit * 0.036f
    val ankleR = unit * 0.025f
    val upperArmR = unit * 0.038f
    val elbowR = unit * 0.029f
    val wristR = unit * 0.022f

    // Painter's order:
    // 1. Far-side leg & arm (left side drawn slightly darker behind body)
    drawShoe(
        ankle = aL,
        toe = fL,
        radius = ankleR * 1.12f,
        fill = palette.shoeFarFill.copy(alpha = alphaMultiplier),
        soleColor = palette.secondaryTrim.copy(alpha = alphaMultiplier),
        outlineColor = outlineColor,
        outlineW = outlineW,
        shoePath = paths.shoePath
    )
    drawTaperedLimb(
        start = kL,
        end = aL,
        rStart = kneeR,
        rEnd = ankleR,
        fill = palette.skinFarFill.copy(alpha = alphaMultiplier),
        outline = outlineColor,
        outlineW = outlineW,
        path = paths.limbPath
    )
    drawTaperedLimb(
        start = hL,
        end = kL,
        rStart = thighStartR,
        rEnd = kneeR,
        fill = palette.shortsFarFill.copy(alpha = alphaMultiplier),
        outline = outlineColor,
        outlineW = outlineW,
        path = paths.limbPath
    )

    // Far arm (left)
    drawFarOrNearArm(
        shoulder = sL,
        elbow = eL,
        wrist = wL,
        hand = haL,
        upperR = upperArmR,
        elbowR = elbowR,
        wristR = wristR,
        sleeveFill = palette.topFarFill.copy(alpha = alphaMultiplier),
        skinFill = palette.skinFarFill.copy(alpha = alphaMultiplier),
        cuffFill = palette.secondaryTrim.copy(alpha = alphaMultiplier),
        outlineColor = outlineColor,
        outlineW = outlineW,
        limbPath = paths.limbPath
    )

    // 2. Torso (Athletic shorts pelvis + fitted athletic top + Ivory hem/collar + subtle highlight)
    val shoulderSpan = if (view == PoseView.SIDE) unit * 0.066f else unit * 0.096f
    val waistSpan = if (view == PoseView.SIDE) unit * 0.056f else unit * 0.072f
    drawAthleticTorso(
        pelvis = pelvis,
        chest = chest,
        shoulderSpan = shoulderSpan,
        waistSpan = waistSpan,
        topFill = palette.topFill.copy(alpha = alphaMultiplier),
        topHighlight = palette.topHighlight.copy(alpha = alphaMultiplier),
        shortsFill = palette.shortsFill.copy(alpha = alphaMultiplier),
        trimFill = palette.secondaryTrim.copy(alpha = alphaMultiplier),
        outline = outlineColor,
        outlineW = outlineW,
        torsoPath = paths.torsoPath,
        shortsPath = paths.shortsPath,
        highlightPath = paths.highlightPath
    )

    // 3. Neck & Head + Simple Face + Minimal Cap Hair
    drawTaperedLimb(
        start = chest,
        end = neck,
        rStart = unit * 0.032f,
        rEnd = unit * 0.028f,
        fill = palette.skinFill.copy(alpha = alphaMultiplier),
        outline = outlineColor,
        outlineW = outlineW,
        path = paths.limbPath
    )
    drawCartoonHead(
        headCenter = headCenter,
        headRadius = rig.headRadius,
        headAngleDeg = kf.torsoTiltDeg * (if (view == PoseView.SIDE) 0.55f else 0.35f) + kf.neckDeg + kf.headDeg,
        view = view,
        skinFill = palette.skinFill.copy(alpha = alphaMultiplier),
        hairFill = palette.hairFill.copy(alpha = alphaMultiplier),
        highlightFill = Color.White.copy(alpha = 0.32f * alphaMultiplier),
        outlineColor = outlineColor,
        outlineW = outlineW,
        alphaMultiplier = alphaMultiplier,
        hairPath = paths.hairPath,
        mouthPath = paths.mouthPath
    )

    // 4. Near-side leg (right)
    drawShoe(
        ankle = aR,
        toe = fR,
        radius = ankleR * 1.15f,
        fill = palette.shoeFill.copy(alpha = alphaMultiplier),
        soleColor = palette.secondaryTrim.copy(alpha = alphaMultiplier),
        outlineColor = outlineColor,
        outlineW = outlineW,
        shoePath = paths.shoePath
    )
    drawTaperedLimb(
        start = kR,
        end = aR,
        rStart = kneeR,
        rEnd = ankleR,
        fill = palette.skinFill.copy(alpha = alphaMultiplier),
        outline = outlineColor,
        outlineW = outlineW,
        path = paths.limbPath
    )
    drawTaperedLimb(
        start = hR,
        end = kR,
        rStart = thighStartR,
        rEnd = kneeR,
        fill = palette.shortsFill.copy(alpha = alphaMultiplier),
        outline = outlineColor,
        outlineW = outlineW,
        path = paths.limbPath
    )

    // 5. Near-side arm (right)
    drawFarOrNearArm(
        shoulder = sR,
        elbow = eR,
        wrist = wR,
        hand = haR,
        upperR = upperArmR,
        elbowR = elbowR,
        wristR = wristR,
        sleeveFill = palette.topFill.copy(alpha = alphaMultiplier),
        skinFill = palette.skinFill.copy(alpha = alphaMultiplier),
        cuffFill = palette.secondaryTrim.copy(alpha = alphaMultiplier),
        outlineColor = outlineColor,
        outlineW = outlineW,
        limbPath = paths.limbPath
    )
}

private fun DrawScope.drawFarOrNearArm(
    shoulder: Vec2,
    elbow: Vec2,
    wrist: Vec2,
    hand: Vec2,
    upperR: Float,
    elbowR: Float,
    wristR: Float,
    sleeveFill: Color,
    skinFill: Color,
    cuffFill: Color,
    outlineColor: Color,
    outlineW: Float,
    limbPath: Path
) {
    // Forearm & hand mitten first, then upper arm + short sleeve cap so sleeve sits cleanly over shoulder
    drawTaperedLimb(
        start = elbow,
        end = wrist,
        rStart = elbowR,
        rEnd = wristR,
        fill = skinFill,
        outline = outlineColor,
        outlineW = outlineW,
        path = limbPath
    )
    // Hand rounded mitten
    val handCenter = Offset((wrist.x + hand.x) * 0.5f, (wrist.y + hand.y) * 0.5f)
    val handR = wristR * 1.18f
    drawCircle(color = skinFill, radius = handR, center = handCenter)
    drawCircle(color = outlineColor, radius = handR, center = handCenter, style = Stroke(width = outlineW))

    // Lower half of upper arm skin
    val sleeveEnd = Vec2(
        shoulder.x + (elbow.x - shoulder.x) * 0.55f,
        shoulder.y + (elbow.y - shoulder.y) * 0.55f
    )
    drawTaperedLimb(
        start = shoulder,
        end = elbow,
        rStart = upperR,
        rEnd = elbowR,
        fill = skinFill,
        outline = outlineColor,
        outlineW = outlineW,
        path = limbPath
    )
    // Short athletic sleeve cap with cuff accent
    drawTaperedLimb(
        start = shoulder,
        end = sleeveEnd,
        rStart = upperR * 1.08f,
        rEnd = elbowR * 1.14f,
        fill = sleeveFill,
        outline = outlineColor,
        outlineW = outlineW,
        path = limbPath
    )
    drawCircle(color = cuffFill, radius = elbowR * 0.25f, center = Offset(sleeveEnd.x, sleeveEnd.y))
}

private fun DrawScope.drawAthleticTorso(
    pelvis: Vec2,
    chest: Vec2,
    shoulderSpan: Float,
    waistSpan: Float,
    topFill: Color,
    topHighlight: Color,
    shortsFill: Color,
    trimFill: Color,
    outline: Color,
    outlineW: Float,
    torsoPath: Path,
    shortsPath: Path,
    highlightPath: Path
) {
    val dx = chest.x - pelvis.x
    val dy = chest.y - pelvis.y
    val len = hypot(dx, dy).coerceAtLeast(1f)
    // Perpendicular vector pointing right when standing upright (dx=0, dy=-len -> perp=(1, 0))
    val px = -dy / len
    val py = dx / len
    val ux = dx / len
    val uy = dy / len

    val waistCenter = Vec2(pelvis.x + dx * 0.26f, pelvis.y + dy * 0.26f)

    // Shorts pelvis block (bottom ~28% of torso)
    shortsPath.rewind()
    val sLeftTop = Offset(waistCenter.x - px * waistSpan, waistCenter.y - py * waistSpan)
    val sRightTop = Offset(waistCenter.x + px * waistSpan, waistCenter.y + py * waistSpan)
    val sRightBot = Offset(pelvis.x + px * (waistSpan * 0.92f) - ux * waistSpan * 0.55f, pelvis.y + py * (waistSpan * 0.92f) - uy * waistSpan * 0.55f)
    val sLeftBot = Offset(pelvis.x - px * (waistSpan * 0.92f) - ux * waistSpan * 0.55f, pelvis.y - py * (waistSpan * 0.92f) - uy * waistSpan * 0.55f)
    shortsPath.apply {
        moveTo(sLeftTop.x, sLeftTop.y)
        lineTo(sRightTop.x, sRightTop.y)
        quadraticTo(
            (sRightTop.x + sRightBot.x) * 0.5f + px * waistSpan * 0.16f,
            (sRightTop.y + sRightBot.y) * 0.5f + py * waistSpan * 0.16f,
            sRightBot.x, sRightBot.y
        )
        quadraticTo(
            pelvis.x - ux * waistSpan * 0.72f,
            pelvis.y - uy * waistSpan * 0.72f,
            sLeftBot.x, sLeftBot.y
        )
        quadraticTo(
            (sLeftBot.x + sLeftTop.x) * 0.5f - px * waistSpan * 0.16f,
            (sLeftBot.y + sLeftTop.y) * 0.5f - py * waistSpan * 0.16f,
            sLeftTop.x, sLeftTop.y
        )
        close()
    }
    drawPath(shortsPath, shortsFill)
    drawPath(shortsPath, outline, style = Stroke(width = outlineW, join = StrokeJoin.Round))

    // Fitted Athletic Top
    val cLeft = Offset(chest.x - px * shoulderSpan, chest.y - py * shoulderSpan)
    val cRight = Offset(chest.x + px * shoulderSpan, chest.y + py * shoulderSpan)
    val cTop = Offset(chest.x + ux * (shoulderSpan * 0.45f), chest.y + uy * (shoulderSpan * 0.45f))
    torsoPath.rewind()
    torsoPath.apply {
        moveTo(sLeftTop.x, sLeftTop.y)
        cubicTo(
            sLeftTop.x - px * waistSpan * 0.08f,
            sLeftTop.y - py * waistSpan * 0.08f,
            cLeft.x - px * shoulderSpan * 0.06f,
            cLeft.y - py * shoulderSpan * 0.06f,
            cLeft.x, cLeft.y
        )
        quadraticTo(cTop.x, cTop.y, cRight.x, cRight.y)
        cubicTo(
            cRight.x + px * shoulderSpan * 0.06f,
            cRight.y + py * shoulderSpan * 0.06f,
            sRightTop.x + px * waistSpan * 0.08f,
            sRightTop.y + py * waistSpan * 0.08f,
            sRightTop.x, sRightTop.y
        )
        close()
    }
    drawPath(torsoPath, topFill)

    // Subtle chest highlight band + crisp Ivory waistband stripe
    highlightPath.rewind()
    highlightPath.apply {
        moveTo(cLeft.x * 0.35f + cRight.x * 0.65f, cLeft.y * 0.35f + cRight.y * 0.65f)
        lineTo(sRightTop.x * 0.85f + sLeftTop.x * 0.15f, sRightTop.y * 0.85f + sLeftTop.y * 0.15f)
    }
    drawPath(highlightPath, topHighlight, style = Stroke(width = outlineW * 1.4f, cap = StrokeCap.Round))

    drawLine(
        color = trimFill,
        start = sLeftTop,
        end = sRightTop,
        strokeWidth = (outlineW * 1.1f).coerceAtLeast(2.2f),
        cap = StrokeCap.Round
    )
    drawPath(torsoPath, outline, style = Stroke(width = outlineW, join = StrokeJoin.Round))
}

private fun DrawScope.drawCartoonHead(
    headCenter: Vec2,
    headRadius: Float,
    headAngleDeg: Float,
    view: PoseView,
    skinFill: Color,
    hairFill: Color,
    highlightFill: Color,
    outlineColor: Color,
    outlineW: Float,
    alphaMultiplier: Float,
    hairPath: Path,
    mouthPath: Path
) {
    val c = Offset(headCenter.x, headCenter.y)
    rotate(degrees = headAngleDeg.coerceIn(-85f, 85f), pivot = c) {
        // Head fill
        drawCircle(color = skinFill, radius = headRadius, center = c)

        // Subtle warm highlight crescent on upper left crown
        drawArc(
            color = highlightFill,
            startAngle = 200f,
            sweepAngle = 75f,
            useCenter = false,
            topLeft = Offset(c.x - headRadius * 0.74f, c.y - headRadius * 0.74f),
            size = Size(headRadius * 1.48f, headRadius * 1.48f),
            style = Stroke(width = headRadius * 0.16f, cap = StrokeCap.Round)
        )

        // Head outline
        drawCircle(color = outlineColor, radius = headRadius, center = c, style = Stroke(width = outlineW))

        // Minimal cap hair (neutral sleek dome + gentle front sweep)
        hairPath.rewind()
        hairPath.apply {
            moveTo(c.x - headRadius * 0.96f, c.y - headRadius * 0.18f)
            cubicTo(
                c.x - headRadius * 0.92f, c.y - headRadius * 1.15f,
                c.x + headRadius * 0.92f, c.y - headRadius * 1.15f,
                c.x + headRadius * 0.96f, c.y - headRadius * 0.22f
            )
            // Soft minimal cap brim line
            quadraticTo(
                c.x + headRadius * 0.35f, c.y - headRadius * 0.42f,
                c.x + headRadius * 0.05f, c.y - headRadius * 0.24f
            )
            quadraticTo(
                c.x - headRadius * 0.38f, c.y - headRadius * 0.44f,
                c.x - headRadius * 0.96f, c.y - headRadius * 0.18f
            )
            close()
        }
        drawPath(hairPath, hairFill)
        drawPath(hairPath, outlineColor, style = Stroke(width = outlineW * 0.85f, join = StrokeJoin.Round))

        // Face features (dot eyes, soft pink blush, small calm smile)
        val blushColor = MascotCheeks.copy(alpha = 0.78f * alphaMultiplier)
        val dotR = (headRadius * 0.125f).coerceAtLeast(1.4f)
        if (view == PoseView.SIDE) {
            // Facing right (+X)
            val eyeX = c.x + headRadius * 0.46f
            val eyeY = c.y - headRadius * 0.02f
            drawCircle(color = outlineColor, radius = dotR, center = Offset(eyeX, eyeY))
            drawOval(
                color = blushColor,
                topLeft = Offset(c.x + headRadius * 0.18f, c.y + headRadius * 0.14f),
                size = Size(headRadius * 0.34f, headRadius * 0.18f)
            )
            mouthPath.rewind()
            mouthPath.apply {
                moveTo(c.x + headRadius * 0.48f, c.y + headRadius * 0.36f)
                quadraticTo(
                    c.x + headRadius * 0.64f, c.y + headRadius * 0.42f,
                    c.x + headRadius * 0.74f, c.y + headRadius * 0.28f
                )
            }
            drawPath(mouthPath, outlineColor, style = Stroke(width = outlineW * 0.78f, cap = StrokeCap.Round))
        } else {
            val eyeSpread = headRadius * 0.34f
            val eyeY = c.y + headRadius * 0.04f
            drawCircle(color = outlineColor, radius = dotR, center = Offset(c.x - eyeSpread, eyeY))
            drawCircle(color = outlineColor, radius = dotR, center = Offset(c.x + eyeSpread, eyeY))

            // Soft blush ovals
            drawOval(
                color = blushColor,
                topLeft = Offset(c.x - headRadius * 0.64f, c.y + headRadius * 0.18f),
                size = Size(headRadius * 0.28f, headRadius * 0.15f)
            )
            drawOval(
                color = blushColor,
                topLeft = Offset(c.x + headRadius * 0.36f, c.y + headRadius * 0.18f),
                size = Size(headRadius * 0.28f, headRadius * 0.15f)
            )

            // Small happy calm smile
            mouthPath.rewind()
            mouthPath.apply {
                moveTo(c.x - headRadius * 0.18f, c.y + headRadius * 0.32f)
                quadraticTo(
                    c.x, c.y + headRadius * 0.48f,
                    c.x + headRadius * 0.18f, c.y + headRadius * 0.32f
                )
            }
            drawPath(mouthPath, outlineColor, style = Stroke(width = outlineW * 0.78f, cap = StrokeCap.Round))
        }
    }
}

private fun DrawScope.drawShoe(
    ankle: Vec2,
    toe: Vec2,
    radius: Float,
    fill: Color,
    soleColor: Color,
    outlineColor: Color,
    outlineW: Float,
    shoePath: Path
) {
    val dx = toe.x - ankle.x
    val dy = toe.y - ankle.y
    val len = hypot(dx, dy).coerceAtLeast(1f)
    val ux = dx / len
    val uy = dy / len
    // Normal pointing downward/perpendicular
    val nx = -uy
    val ny = ux

    val heel = Vec2(ankle.x - ux * radius * 0.55f, ankle.y - uy * radius * 0.55f)
    val tip = Vec2(toe.x + ux * radius * 0.35f, toe.y + uy * radius * 0.35f)
    val topArch = Vec2((heel.x + tip.x) * 0.5f - nx * radius * 1.1f, (heel.y + tip.y) * 0.5f - ny * radius * 1.1f)
    val soleMid = Vec2((heel.x + tip.x) * 0.5f + nx * radius * 0.72f, (heel.y + tip.y) * 0.5f + ny * radius * 0.72f)

    shoePath.rewind()
    shoePath.apply {
        moveTo(heel.x, heel.y)
        quadraticTo(topArch.x, topArch.y, tip.x, tip.y)
        quadraticTo(soleMid.x, soleMid.y, heel.x, heel.y)
        close()
    }
    drawPath(shoePath, fill)
    drawLine(
        color = soleColor,
        start = Offset(heel.x + nx * radius * 0.36f, heel.y + ny * radius * 0.36f),
        end = Offset(tip.x + nx * radius * 0.25f, tip.y + ny * radius * 0.25f),
        strokeWidth = (outlineW * 0.85f).coerceAtLeast(1.8f),
        cap = StrokeCap.Round
    )
    drawPath(shoePath, outlineColor, style = Stroke(width = outlineW * 0.9f, join = StrokeJoin.Round))
}

private fun DrawScope.drawTaperedLimb(
    start: Vec2,
    end: Vec2,
    rStart: Float,
    rEnd: Float,
    fill: Color,
    outline: Color,
    outlineW: Float,
    path: Path
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = hypot(dx, dy)
    if (len < 0.5f) {
        drawCircle(color = fill, radius = rStart, center = Offset(start.x, start.y))
        drawCircle(color = outline, radius = rStart, center = Offset(start.x, start.y), style = Stroke(width = outlineW))
        return
    }
    val ux = dx / len
    val uy = dy / len
    val px = -uy
    val py = ux

    val a1x = start.x + px * rStart
    val a1y = start.y + py * rStart
    val a2x = start.x - px * rStart
    val a2y = start.y - py * rStart

    val b1x = end.x + px * rEnd
    val b1y = end.y + py * rEnd
    val b2x = end.x - px * rEnd
    val b2y = end.y - py * rEnd

    val capStartCtrlX = start.x - ux * rStart * 1.15f
    val capStartCtrlY = start.y - uy * rStart * 1.15f
    val capEndCtrlX = end.x + ux * rEnd * 1.15f
    val capEndCtrlY = end.y + uy * rEnd * 1.15f

    // Build smooth closed capsule path around both joints using reusable Path
    val angle = atan2(dy, dx)
    val perpA = angle + (PI.toFloat() * 0.5f)
    val endCapApex = Offset(end.x + cos(angle) * rEnd * 0.95f, end.y + sin(angle) * rEnd * 0.95f)
    val startCapApex = Offset(start.x - cos(angle) * rStart * 0.95f, start.y - sin(angle) * rStart * 0.95f)
    val mid1 = Offset((a1x + b1x) * 0.5f + cos(perpA) * (rStart * 0.08f), (a1y + b1y) * 0.5f + sin(perpA) * (rStart * 0.08f))

    path.rewind()
    path.apply {
        moveTo(a1x, a1y)
        quadraticTo(mid1.x, mid1.y, b1x, b1y)
        cubicTo(
            b1x + ux * rEnd * 0.65f, b1y + uy * rEnd * 0.65f,
            endCapApex.x + px * rEnd * 0.35f, endCapApex.y + py * rEnd * 0.35f,
            endCapApex.x, endCapApex.y
        )
        cubicTo(
            endCapApex.x - px * rEnd * 0.35f, endCapApex.y - py * rEnd * 0.35f,
            b2x + ux * rEnd * 0.65f, b2y + uy * rEnd * 0.65f,
            b2x, b2y
        )
        lineTo(a2x, a2y)
        cubicTo(
            a2x - ux * rStart * 0.65f, a2y - uy * rStart * 0.65f,
            startCapApex.x - px * rStart * 0.35f, startCapApex.y - py * rStart * 0.35f,
            startCapApex.x, startCapApex.y
        )
        cubicTo(
            startCapApex.x + px * rStart * 0.35f, startCapApex.y + py * rStart * 0.35f,
            a1x - ux * rStart * 0.65f, a1y - uy * rStart * 0.65f,
            a1x, a1y
        )
        close()
    }
    // Keep unused cap control vars suppressed cleanly:
    @Suppress("UNUSED_VARIABLE")
    val unusedCtrl = capStartCtrlX + capStartCtrlY + capEndCtrlX + capEndCtrlY

    drawPath(path = path, color = fill)
    drawPath(
        path = path,
        color = outline,
        style = Stroke(width = outlineW, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}
