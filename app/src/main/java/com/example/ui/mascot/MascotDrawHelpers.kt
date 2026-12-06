package com.example.ui.mascot

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.ui.theme.KuyoBowPinkBase
import com.example.ui.theme.KuyoBowPinkHighlight
import com.example.ui.theme.KuyoBowPinkShadow
import com.example.ui.theme.MascotAngerRed
import com.example.ui.theme.MascotCheeks
import com.example.ui.theme.MascotCreamBody
import com.example.ui.theme.MascotHeartPink
import com.example.ui.theme.MascotMapPinCoral
import com.example.ui.theme.MascotOutline
import com.example.ui.theme.MascotShade
import com.example.ui.theme.MascotTearBlue
import com.example.ui.theme.MascotTonguePink
import com.example.ui.theme.SparkleGold
import com.example.ui.theme.YogiBlueBase
import com.example.ui.theme.YogiBlueHighlight
import com.example.ui.theme.YogiBlueShadow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun DrawScope.drawFourPointSparkle(
    center: Offset,
    radius: Float,
    color: Color = SparkleGold,
    outlineWidth: Float = 0f
) {
    val inner = radius * 0.34f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x + inner * 0.4f, center.y - inner * 0.4f, center.x + radius, center.y)
        quadraticTo(center.x + inner * 0.4f, center.y + inner * 0.4f, center.x, center.y + radius)
        quadraticTo(center.x - inner * 0.4f, center.y + inner * 0.4f, center.x - radius, center.y)
        quadraticTo(center.x - inner * 0.4f, center.y - inner * 0.4f, center.x, center.y - radius)
        close()
    }
    drawPath(path = path, color = color)
    if (outlineWidth > 0f) {
        drawPath(
            path = path,
            color = MascotOutline,
            style = Stroke(width = outlineWidth, join = StrokeJoin.Round)
        )
    }
}

internal fun DrawScope.drawSmallHeart(
    center: Offset,
    size: Float,
    color: Color,
    outlineWidth: Float = 0f
) {
    val w = size
    val h = size
    val path = Path().apply {
        moveTo(center.x, center.y + h * 0.42f)
        cubicTo(
            center.x - w * 0.65f, center.y + h * 0.05f,
            center.x - w * 0.55f, center.y - h * 0.48f,
            center.x, center.y - h * 0.14f
        )
        cubicTo(
            center.x + w * 0.55f, center.y - h * 0.48f,
            center.x + w * 0.65f, center.y + h * 0.05f,
            center.x, center.y + h * 0.42f
        )
        close()
    }
    drawPath(path, color = color)
    if (outlineWidth > 0f) {
        drawPath(path, color = MascotOutline, style = Stroke(width = outlineWidth, join = StrokeJoin.Round))
    }
}

internal fun DrawScope.drawKuyoPinkBow(
    topCenter: Offset,
    unit: Float,
    wiggleDeg: Float,
    strokeW: Float
) {
    rotate(degrees = wiggleDeg, pivot = topCenter) {
        val bowW = unit * 0.36f
        val bowH = unit * 0.19f
        // Left loop
        val leftLoop = Path().apply {
            moveTo(topCenter.x - unit * 0.05f, topCenter.y)
            cubicTo(
                topCenter.x - bowW * 0.9f, topCenter.y - bowH * 1.15f,
                topCenter.x - bowW * 1.25f, topCenter.y + bowH * 0.65f,
                topCenter.x - unit * 0.05f, topCenter.y + bowH * 0.25f
            )
            close()
        }
        // Right loop
        val rightLoop = Path().apply {
            moveTo(topCenter.x + unit * 0.05f, topCenter.y)
            cubicTo(
                topCenter.x + bowW * 0.9f, topCenter.y - bowH * 1.15f,
                topCenter.x + bowW * 1.25f, topCenter.y + bowH * 0.65f,
                topCenter.x + unit * 0.05f, topCenter.y + bowH * 0.25f
            )
            close()
        }
        drawPath(leftLoop, KuyoBowPinkBase)
        drawPath(rightLoop, KuyoBowPinkBase)

        // Highlight crescents on top of loops
        drawArc(
            color = KuyoBowPinkHighlight,
            startAngle = 200f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(topCenter.x - bowW * 0.95f, topCenter.y - bowH * 0.72f),
            size = Size(bowW * 0.7f, bowH * 0.65f),
            style = Stroke(width = strokeW * 0.85f, cap = StrokeCap.Round)
        )
        drawArc(
            color = KuyoBowPinkHighlight,
            startAngle = 230f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(topCenter.x + bowW * 0.25f, topCenter.y - bowH * 0.72f),
            size = Size(bowW * 0.7f, bowH * 0.65f),
            style = Stroke(width = strokeW * 0.85f, cap = StrokeCap.Round)
        )

        // Subtle inner crease shadows
        drawLine(
            color = KuyoBowPinkShadow,
            start = Offset(topCenter.x - unit * 0.08f, topCenter.y + unit * 0.01f),
            end = Offset(topCenter.x - bowW * 0.45f, topCenter.y + bowH * 0.06f),
            strokeWidth = strokeW * 0.85f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = KuyoBowPinkShadow,
            start = Offset(topCenter.x + unit * 0.08f, topCenter.y + unit * 0.01f),
            end = Offset(topCenter.x + bowW * 0.45f, topCenter.y + bowH * 0.06f),
            strokeWidth = strokeW * 0.85f,
            cap = StrokeCap.Round
        )

        drawPath(leftLoop, MascotOutline, style = Stroke(width = strokeW, join = StrokeJoin.Round))
        drawPath(rightLoop, MascotOutline, style = Stroke(width = strokeW, join = StrokeJoin.Round))

        // Center knot
        val knotR = unit * 0.075f
        drawCircle(color = KuyoBowPinkBase, radius = knotR, center = Offset(topCenter.x, topCenter.y + unit * 0.01f))
        drawCircle(
            color = MascotOutline,
            radius = knotR,
            center = Offset(topCenter.x, topCenter.y + unit * 0.01f),
            style = Stroke(width = strokeW)
        )
    }
}

internal fun DrawScope.drawYogiTuft(
    topCenter: Offset,
    unit: Float,
    wiggleDeg: Float,
    strokeW: Float
) {
    rotate(degrees = wiggleDeg, pivot = topCenter) {
        val tuftPath = Path().apply {
            moveTo(topCenter.x - unit * 0.16f, topCenter.y + unit * 0.05f)
            cubicTo(
                topCenter.x - unit * 0.24f, topCenter.y - unit * 0.15f,
                topCenter.x - unit * 0.08f, topCenter.y - unit * 0.22f,
                topCenter.x - unit * 0.02f, topCenter.y - unit * 0.13f
            )
            cubicTo(
                topCenter.x + unit * 0.02f, topCenter.y - unit * 0.26f,
                topCenter.x + unit * 0.24f, topCenter.y - unit * 0.18f,
                topCenter.x + unit * 0.16f, topCenter.y + unit * 0.05f
            )
            close()
        }
        drawPath(tuftPath, YogiBlueBase)
        drawArc(
            color = YogiBlueHighlight,
            startAngle = 210f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = Offset(topCenter.x - unit * 0.06f, topCenter.y - unit * 0.18f),
            size = Size(unit * 0.18f, unit * 0.12f),
            style = Stroke(width = strokeW * 0.8f, cap = StrokeCap.Round)
        )
        drawPath(tuftPath, MascotOutline, style = Stroke(width = strokeW, join = StrokeJoin.Round))
    }
}

internal fun DrawScope.drawYogiBowTie(
    center: Offset,
    unit: Float,
    strokeW: Float
) {
    val w = unit * 0.16f
    val h = unit * 0.11f
    val leftTri = Path().apply {
        moveTo(center.x, center.y)
        lineTo(center.x - w, center.y - h)
        lineTo(center.x - w, center.y + h)
        close()
    }
    val rightTri = Path().apply {
        moveTo(center.x, center.y)
        lineTo(center.x + w, center.y - h)
        lineTo(center.x + w, center.y + h)
        close()
    }
    drawPath(leftTri, YogiBlueBase)
    drawPath(rightTri, YogiBlueBase)
    drawLine(
        color = YogiBlueShadow,
        start = Offset(center.x - w * 0.35f, center.y + h * 0.25f),
        end = Offset(center.x - w * 0.8f, center.y + h * 0.55f),
        strokeWidth = strokeW * 0.7f,
        cap = StrokeCap.Round
    )
    drawPath(leftTri, MascotOutline, style = Stroke(width = strokeW * 0.9f, join = StrokeJoin.Round))
    drawPath(rightTri, MascotOutline, style = Stroke(width = strokeW * 0.9f, join = StrokeJoin.Round))
    drawCircle(color = YogiBlueHighlight, radius = unit * 0.048f, center = center)
    drawCircle(color = MascotOutline, radius = unit * 0.048f, center = center, style = Stroke(width = strokeW * 0.9f))
}

internal fun DrawScope.drawMascotFace(
    kind: MascotKind,
    expression: MascotExpression,
    faceCenter: Offset,
    unit: Float,
    strokeW: Float,
    isBlinking: Boolean,
    eyeDartOffset: Offset
) {
    val eyeSpread = unit * 0.205f
    val eyeY = faceCenter.y - unit * 0.04f
    val leftEyeCenter = Offset(faceCenter.x - eyeSpread, eyeY) + eyeDartOffset
    val rightEyeCenter = Offset(faceCenter.x + eyeSpread, eyeY) + eyeDartOffset
    val cheekY = faceCenter.y + unit * 0.105f
    val cheekSpread = unit * 0.31f

    // Cheeks
    val cheekAlpha = if (expression == MascotExpression.SHY) 0.95f else 0.85f
    drawOval(
        color = MascotCheeks.copy(alpha = cheekAlpha),
        topLeft = Offset(faceCenter.x - cheekSpread - unit * 0.085f, cheekY - unit * 0.048f),
        size = Size(unit * 0.17f, unit * 0.095f)
    )
    drawOval(
        color = MascotCheeks.copy(alpha = cheekAlpha),
        topLeft = Offset(faceCenter.x + cheekSpread - unit * 0.085f, cheekY - unit * 0.048f),
        size = Size(unit * 0.17f, unit * 0.095f)
    )
    if (expression == MascotExpression.SHY) {
        for (i in -1..1) {
            val dx = i * unit * 0.035f
            drawLine(
                color = MascotTonguePink,
                start = Offset(faceCenter.x - cheekSpread + dx - unit * 0.015f, cheekY + unit * 0.028f),
                end = Offset(faceCenter.x - cheekSpread + dx + unit * 0.015f, cheekY - unit * 0.028f),
                strokeWidth = strokeW * 0.45f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = MascotTonguePink,
                start = Offset(faceCenter.x + cheekSpread + dx - unit * 0.015f, cheekY + unit * 0.028f),
                end = Offset(faceCenter.x + cheekSpread + dx + unit * 0.015f, cheekY - unit * 0.028f),
                strokeWidth = strokeW * 0.45f,
                cap = StrokeCap.Round
            )
        }
    }

    // Helper for shiny standard eye
    fun drawShinyEye(center: Offset, scale: Float = 1f, lashesOnLeft: Boolean? = null) {
        val rx = unit * 0.082f * scale
        val ry = unit * 0.102f * scale
        drawOval(
            color = MascotOutline,
            topLeft = Offset(center.x - rx, center.y - ry),
            size = Size(rx * 2f, ry * 2f)
        )
        // Upper catchlight
        drawCircle(
            color = Color.White,
            radius = rx * 0.36f,
            center = Offset(center.x - rx * 0.3f, center.y - ry * 0.32f)
        )
        // Tiny lower sparkle
        drawCircle(
            color = Color.White.copy(alpha = 0.9f),
            radius = rx * 0.16f,
            center = Offset(center.x + rx * 0.28f, center.y + ry * 0.35f)
        )
        if (kind == MascotKind.KUYO && lashesOnLeft != null) {
            val dir = if (lashesOnLeft) -1f else 1f
            drawLine(
                color = MascotOutline,
                start = Offset(center.x + dir * rx * 0.72f, center.y - ry * 0.42f),
                end = Offset(center.x + dir * rx * 1.48f, center.y - ry * 0.92f),
                strokeWidth = strokeW * 0.8f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = MascotOutline,
                start = Offset(center.x + dir * rx * 0.85f, center.y - ry * 0.05f),
                end = Offset(center.x + dir * rx * 1.55f, center.y - ry * 0.32f),
                strokeWidth = strokeW * 0.75f,
                cap = StrokeCap.Round
            )
        }
    }

    fun drawHappyArcEye(center: Offset, upward: Boolean = true) {
        val w = unit * 0.16f
        val h = unit * 0.11f
        val path = Path().apply {
            if (upward) {
                moveTo(center.x - w * 0.5f, center.y + h * 0.2f)
                quadraticTo(center.x, center.y - h * 0.9f, center.x + w * 0.5f, center.y + h * 0.2f)
            } else {
                moveTo(center.x - w * 0.5f, center.y - h * 0.15f)
                quadraticTo(center.x, center.y + h * 0.65f, center.x + w * 0.5f, center.y - h * 0.15f)
            }
        }
        drawPath(path, MascotOutline, style = Stroke(width = strokeW * 1.15f, cap = StrokeCap.Round))
    }

    fun drawBrows(leftAngleDeg: Float, rightAngleDeg: Float, yShift: Float = 0f) {
        val browY = eyeY - unit * 0.16f + yShift
        val browHalf = unit * 0.07f
        rotate(leftAngleDeg, Offset(leftEyeCenter.x, browY)) {
            drawLine(
                color = MascotOutline,
                start = Offset(leftEyeCenter.x - browHalf, browY),
                end = Offset(leftEyeCenter.x + browHalf, browY),
                strokeWidth = strokeW * 0.85f,
                cap = StrokeCap.Round
            )
        }
        rotate(rightAngleDeg, Offset(rightEyeCenter.x, browY)) {
            drawLine(
                color = MascotOutline,
                start = Offset(rightEyeCenter.x - browHalf, browY),
                end = Offset(rightEyeCenter.x + browHalf, browY),
                strokeWidth = strokeW * 0.85f,
                cap = StrokeCap.Round
            )
        }
    }

    if (isBlinking) {
        drawHappyArcEye(leftEyeCenter, upward = false)
        drawHappyArcEye(rightEyeCenter, upward = false)
    } else {
        when (expression) {
            MascotExpression.HAPPY -> {
                drawShinyEye(leftEyeCenter, lashesOnLeft = true)
                drawShinyEye(rightEyeCenter, lashesOnLeft = false)
                if (kind == MascotKind.YOGI) drawBrows(-8f, 8f)
            }
            MascotExpression.JOY, MascotExpression.PLAYFUL -> {
                drawHappyArcEye(leftEyeCenter, upward = true)
                drawHappyArcEye(rightEyeCenter, upward = true)
            }
            MascotExpression.WINK -> {
                drawShinyEye(leftEyeCenter, lashesOnLeft = true)
                drawHappyArcEye(rightEyeCenter, upward = true)
                drawSmallHeart(
                    center = Offset(faceCenter.x + unit * 0.44f, faceCenter.y - unit * 0.28f),
                    size = unit * 0.11f,
                    color = MascotHeartPink
                )
            }
            MascotExpression.SHOCKED -> {
                drawBrows(0f, 0f, yShift = -unit * 0.04f)
                listOf(leftEyeCenter, rightEyeCenter).forEach { c ->
                    drawCircle(Color.White, radius = unit * 0.11f, center = c)
                    drawCircle(MascotOutline, radius = unit * 0.11f, center = c, style = Stroke(strokeW * 0.9f))
                    drawCircle(MascotOutline, radius = unit * 0.045f, center = c)
                }
            }
            MascotExpression.LOVE -> {
                drawSmallHeart(leftEyeCenter, size = unit * 0.16f, color = MascotHeartPink)
                drawSmallHeart(rightEyeCenter, size = unit * 0.16f, color = MascotHeartPink)
            }
            MascotExpression.SAD -> {
                drawBrows(-18f, 18f)
                drawShinyEye(leftEyeCenter, scale = 0.95f)
                drawShinyEye(rightEyeCenter, scale = 0.95f)
                // Tear drops
                listOf(leftEyeCenter, rightEyeCenter).forEachIndexed { idx, c ->
                    val dir = if (idx == 0) -1f else 1f
                    val tx = c.x + dir * unit * 0.06f
                    val ty = c.y + unit * 0.14f
                    val tear = Path().apply {
                        moveTo(tx, ty - unit * 0.055f)
                        quadraticTo(tx + unit * 0.05f, ty + unit * 0.03f, tx, ty + unit * 0.055f)
                        quadraticTo(tx - unit * 0.05f, ty + unit * 0.03f, tx, ty - unit * 0.055f)
                        close()
                    }
                    drawPath(tear, MascotTearBlue)
                }
            }
            MascotExpression.ANGRY -> {
                drawBrows(24f, -24f, yShift = unit * 0.02f)
                drawShinyEye(leftEyeCenter, scale = 0.95f)
                drawShinyEye(rightEyeCenter, scale = 0.95f)
                // Red anger cross upper right
                val ax = faceCenter.x + unit * 0.42f
                val ay = faceCenter.y - unit * 0.34f
                val r = unit * 0.06f
                drawArc(MascotAngerRed, 320f, 80f, false, Offset(ax - r, ay - r), Size(r, r * 1.4f), style = Stroke(strokeW * 0.7f, cap = StrokeCap.Round))
                drawArc(MascotAngerRed, 140f, 80f, false, Offset(ax, ay - r), Size(r, r * 1.4f), style = Stroke(strokeW * 0.7f, cap = StrokeCap.Round))
            }
            MascotExpression.SLEEPY -> {
                drawHappyArcEye(leftEyeCenter, upward = false)
                drawHappyArcEye(rightEyeCenter, upward = false)
                // Small Z
                val zx = faceCenter.x + unit * 0.44f
                val zy = faceCenter.y - unit * 0.32f
                val zPath = Path().apply {
                    moveTo(zx - unit * 0.045f, zy - unit * 0.05f)
                    lineTo(zx + unit * 0.045f, zy - unit * 0.05f)
                    lineTo(zx - unit * 0.045f, zy + unit * 0.05f)
                    lineTo(zx + unit * 0.045f, zy + unit * 0.05f)
                }
                drawPath(zPath, YogiBlueShadow, style = Stroke(strokeW * 0.75f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            MascotExpression.SHY -> {
                drawBrows(-12f, 12f)
                drawShinyEye(leftEyeCenter, lashesOnLeft = true)
                drawShinyEye(rightEyeCenter, lashesOnLeft = false)
            }
            MascotExpression.WORRIED -> {
                drawBrows(-20f, 20f)
                drawShinyEye(leftEyeCenter, scale = 0.95f)
                drawShinyEye(rightEyeCenter, scale = 0.95f)
                // Sweat drop
                val sx = faceCenter.x + unit * 0.44f
                val sy = faceCenter.y - unit * 0.25f
                val drop = Path().apply {
                    moveTo(sx, sy - unit * 0.06f)
                    quadraticTo(sx + unit * 0.05f, sy + unit * 0.04f, sx, sy + unit * 0.065f)
                    quadraticTo(sx - unit * 0.05f, sy + unit * 0.04f, sx, sy - unit * 0.06f)
                    close()
                }
                drawPath(drop, YogiBlueBase)
            }
            MascotExpression.DIZZY -> {
                listOf(leftEyeCenter, rightEyeCenter).forEach { c ->
                    val spiral = Path()
                    val turns = 2.3f
                    val steps = 28
                    for (i in 0..steps) {
                        val t = i.toFloat() / steps
                        val angle = t * turns * 2f * PI.toFloat()
                        val radius = t * unit * 0.08f
                        val px = c.x + cos(angle) * radius
                        val py = c.y + sin(angle) * radius
                        if (i == 0) spiral.moveTo(px, py) else spiral.lineTo(px, py)
                    }
                    drawPath(spiral, MascotOutline, style = Stroke(strokeW * 0.65f, cap = StrokeCap.Round))
                }
            }
            MascotExpression.STARRY -> {
                listOf(leftEyeCenter, rightEyeCenter).forEach { c ->
                    drawCircle(MascotOutline, radius = unit * 0.095f, center = c)
                    drawFourPointSparkle(c, radius = unit * 0.068f, color = Color.White)
                }
                drawFourPointSparkle(Offset(faceCenter.x - unit * 0.45f, faceCenter.y - unit * 0.18f), unit * 0.08f)
                drawFourPointSparkle(Offset(faceCenter.x + unit * 0.45f, faceCenter.y - unit * 0.18f), unit * 0.08f)
            }
            MascotExpression.SMUG -> {
                drawBrows(-4f, -14f, yShift = -unit * 0.01f)
                listOf(leftEyeCenter, rightEyeCenter).forEach { c ->
                    drawOval(
                        color = MascotOutline,
                        topLeft = Offset(c.x - unit * 0.08f, c.y - unit * 0.045f),
                        size = Size(unit * 0.16f, unit * 0.1f)
                    )
                    drawRect(
                        color = MascotCreamBody,
                        topLeft = Offset(c.x - unit * 0.09f, c.y - unit * 0.08f),
                        size = Size(unit * 0.18f, unit * 0.06f)
                    )
                    drawLine(
                        color = MascotOutline,
                        start = Offset(c.x - unit * 0.085f, c.y - unit * 0.02f),
                        end = Offset(c.x + unit * 0.085f, c.y - unit * 0.02f),
                        strokeWidth = strokeW * 0.9f,
                        cap = StrokeCap.Round
                    )
                }
            }
            MascotExpression.BRAVE -> {
                drawBrows(18f, -18f)
                drawShinyEye(leftEyeCenter, lashesOnLeft = true)
                drawShinyEye(rightEyeCenter, lashesOnLeft = false)
            }
            MascotExpression.CALM -> {
                drawHappyArcEye(leftEyeCenter, upward = false)
                drawHappyArcEye(rightEyeCenter, upward = false)
            }
        }
    }

    // Mouths
    val mouthY = faceCenter.y + unit * 0.115f
    when (expression) {
        MascotExpression.HAPPY, MascotExpression.WINK, MascotExpression.SHY,
        MascotExpression.BRAVE, MascotExpression.CALM -> {
            val mPath = Path().apply {
                moveTo(faceCenter.x - unit * 0.068f, mouthY - unit * 0.015f)
                quadraticTo(faceCenter.x, mouthY + unit * 0.075f, faceCenter.x + unit * 0.068f, mouthY - unit * 0.015f)
            }
            drawPath(mPath, MascotOutline, style = Stroke(strokeW * 1.05f, cap = StrokeCap.Round))
        }
        MascotExpression.JOY, MascotExpression.LOVE, MascotExpression.STARRY -> {
            val mw = unit * 0.15f
            val mh = unit * 0.11f
            val openMouth = Path().apply {
                moveTo(faceCenter.x - mw * 0.5f, mouthY - unit * 0.02f)
                lineTo(faceCenter.x + mw * 0.5f, mouthY - unit * 0.02f)
                quadraticTo(faceCenter.x, mouthY + mh, faceCenter.x - mw * 0.5f, mouthY - unit * 0.02f)
                close()
            }
            drawPath(openMouth, MascotOutline)
            drawOval(
                color = MascotTonguePink,
                topLeft = Offset(faceCenter.x - mw * 0.25f, mouthY + mh * 0.25f),
                size = Size(mw * 0.5f, mh * 0.45f)
            )
            drawPath(openMouth, MascotOutline, style = Stroke(strokeW * 0.8f, join = StrokeJoin.Round))
        }
        MascotExpression.PLAYFUL -> {
            val mw = unit * 0.12f
            drawLine(
                color = MascotOutline,
                start = Offset(faceCenter.x - mw * 0.55f, mouthY),
                end = Offset(faceCenter.x + mw * 0.55f, mouthY),
                strokeWidth = strokeW * 1.0f,
                cap = StrokeCap.Round
            )
            val tongue = Path().apply {
                moveTo(faceCenter.x - mw * 0.34f, mouthY)
                cubicTo(
                    faceCenter.x - mw * 0.34f, mouthY + unit * 0.11f,
                    faceCenter.x + mw * 0.34f, mouthY + unit * 0.11f,
                    faceCenter.x + mw * 0.34f, mouthY
                )
                close()
            }
            drawPath(tongue, MascotTonguePink)
            drawPath(tongue, MascotOutline, style = Stroke(strokeW * 0.8f, join = StrokeJoin.Round))
        }
        MascotExpression.SHOCKED, MascotExpression.DIZZY -> {
            drawOval(
                color = MascotTonguePink,
                topLeft = Offset(faceCenter.x - unit * 0.045f, mouthY - unit * 0.02f),
                size = Size(unit * 0.09f, unit * 0.105f)
            )
            drawOval(
                color = MascotOutline,
                topLeft = Offset(faceCenter.x - unit * 0.045f, mouthY - unit * 0.02f),
                size = Size(unit * 0.09f, unit * 0.105f),
                style = Stroke(strokeW * 0.9f)
            )
        }
        MascotExpression.SAD -> {
            val frown = Path().apply {
                moveTo(faceCenter.x - unit * 0.065f, mouthY + unit * 0.04f)
                quadraticTo(faceCenter.x, mouthY - unit * 0.05f, faceCenter.x + unit * 0.065f, mouthY + unit * 0.04f)
                close()
            }
            drawPath(frown, MascotTonguePink)
            drawPath(frown, MascotOutline, style = Stroke(strokeW * 0.9f, join = StrokeJoin.Round))
        }
        MascotExpression.ANGRY -> {
            val frown = Path().apply {
                moveTo(faceCenter.x - unit * 0.06f, mouthY + unit * 0.04f)
                quadraticTo(faceCenter.x, mouthY - unit * 0.03f, faceCenter.x + unit * 0.06f, mouthY + unit * 0.04f)
            }
            drawPath(frown, MascotOutline, style = Stroke(strokeW * 1.0f, cap = StrokeCap.Round))
        }
        MascotExpression.SLEEPY -> {
            drawLine(
                color = MascotOutline,
                start = Offset(faceCenter.x - unit * 0.045f, mouthY + unit * 0.01f),
                end = Offset(faceCenter.x + unit * 0.045f, mouthY + unit * 0.01f),
                strokeWidth = strokeW * 0.95f,
                cap = StrokeCap.Round
            )
        }
        MascotExpression.WORRIED -> {
            val wavy = Path().apply {
                moveTo(faceCenter.x - unit * 0.07f, mouthY + unit * 0.02f)
                quadraticTo(faceCenter.x - unit * 0.035f, mouthY - unit * 0.025f, faceCenter.x, mouthY + unit * 0.02f)
                quadraticTo(faceCenter.x + unit * 0.035f, mouthY + unit * 0.06f, faceCenter.x + unit * 0.07f, mouthY + unit * 0.02f)
            }
            drawPath(wavy, MascotOutline, style = Stroke(strokeW * 0.95f, cap = StrokeCap.Round))
        }
        MascotExpression.SMUG -> {
            val smirk = Path().apply {
                moveTo(faceCenter.x - unit * 0.055f, mouthY + unit * 0.01f)
                quadraticTo(faceCenter.x + unit * 0.02f, mouthY + unit * 0.045f, faceCenter.x + unit * 0.07f, mouthY - unit * 0.015f)
            }
            drawPath(smirk, MascotOutline, style = Stroke(strokeW * 1.0f, cap = StrokeCap.Round))
        }
    }
}

internal fun DrawScope.drawPoseAccessories(
    pose: MascotPose,
    center: Offset,
    unit: Float,
    strokeW: Float,
    phase: Float,
    ledgeColor: Color
) {
    when (pose) {
        MascotPose.WAVE -> {
            val waveAlpha = 0.45f + 0.55f * ((sin(phase * 2f * PI.toFloat()) + 1f) * 0.5f)
            val baseX = center.x - unit * 0.62f
            val baseY = center.y - unit * 0.25f
            listOf(-18f, 0f, 18f).forEachIndexed { i, dy ->
                drawLine(
                    color = MascotOutline.copy(alpha = waveAlpha),
                    start = Offset(baseX - i * unit * 0.02f, baseY + dy * (unit / 120f)),
                    end = Offset(baseX - unit * 0.09f, baseY + (dy - 8f) * (unit / 120f)),
                    strokeWidth = strokeW * 0.8f,
                    cap = StrokeCap.Round
                )
            }
        }
        MascotPose.WALK -> {
            val dustShift = (phase * unit * 0.14f)
            drawCircle(
                color = MascotShade.copy(alpha = 1f - phase * 0.6f),
                radius = unit * 0.045f,
                center = Offset(center.x - unit * 0.42f - dustShift, center.y + unit * 0.65f)
            )
            drawCircle(
                color = MascotShade.copy(alpha = 0.8f - phase * 0.5f),
                radius = unit * 0.03f,
                center = Offset(center.x - unit * 0.52f - dustShift, center.y + unit * 0.61f)
            )
        }
        MascotPose.POINT -> {
            val pinBob = sin(phase * 2f * PI.toFloat()) * unit * 0.04f
            val pinCenter = Offset(center.x + unit * 0.62f, center.y - unit * 0.15f + pinBob)
            val pinR = unit * 0.075f
            val pinPath = Path().apply {
                moveTo(pinCenter.x, pinCenter.y + pinR * 1.45f)
                cubicTo(
                    pinCenter.x - pinR * 1.15f, pinCenter.y + pinR * 0.2f,
                    pinCenter.x - pinR * 1.05f, pinCenter.y - pinR * 1.1f,
                    pinCenter.x, pinCenter.y - pinR * 1.1f
                )
                cubicTo(
                    pinCenter.x + pinR * 1.05f, pinCenter.y - pinR * 1.1f,
                    pinCenter.x + pinR * 1.15f, pinCenter.y + pinR * 0.2f,
                    pinCenter.x, pinCenter.y + pinR * 1.45f
                )
                close()
            }
            drawPath(pinPath, MascotMapPinCoral)
            drawCircle(Color.White, radius = pinR * 0.36f, center = Offset(pinCenter.x, pinCenter.y - pinR * 0.18f))
        }
        MascotPose.THINK -> {
            val pulse = 0.85f + 0.18f * sin(phase * 2f * PI.toFloat())
            drawCircle(Color.White, radius = unit * 0.035f * pulse, center = Offset(center.x + unit * 0.36f, center.y - unit * 0.52f))
            drawCircle(MascotOutline, radius = unit * 0.035f * pulse, center = Offset(center.x + unit * 0.36f, center.y - unit * 0.52f), style = Stroke(strokeW * 0.5f))
            drawOval(
                color = Color.White,
                topLeft = Offset(center.x + unit * 0.42f, center.y - unit * 0.72f),
                size = Size(unit * 0.22f * pulse, unit * 0.14f * pulse)
            )
            drawOval(
                color = MascotOutline,
                topLeft = Offset(center.x + unit * 0.42f, center.y - unit * 0.72f),
                size = Size(unit * 0.22f * pulse, unit * 0.14f * pulse),
                style = Stroke(strokeW * 0.6f)
            )
        }
        MascotPose.CHEER -> {
            val s = 0.85f + 0.25f * sin(phase * 2f * PI.toFloat())
            drawFourPointSparkle(Offset(center.x - unit * 0.52f, center.y - unit * 0.48f), unit * 0.085f * s)
            drawFourPointSparkle(Offset(center.x + unit * 0.52f, center.y - unit * 0.48f), unit * 0.085f * s)
        }
        MascotPose.SPRINT -> {
            val lineAlpha = 0.65f
            for (i in 0..2) {
                val y = center.y - unit * 0.12f + i * unit * 0.14f
                val xOffset = ((phase * 30f + i * 10f) % 18f) * (unit / 120f)
                drawLine(
                    color = MascotOutline.copy(alpha = lineAlpha),
                    start = Offset(center.x - unit * 0.72f - xOffset, y),
                    end = Offset(center.x - unit * 0.50f - xOffset, y),
                    strokeWidth = strokeW * 0.75f,
                    cap = StrokeCap.Round
                )
            }
            // Sweat drop
            val dropY = center.y - unit * 0.46f + phase * unit * 0.1f
            val sx = center.x + unit * 0.45f
            val drop = Path().apply {
                moveTo(sx, dropY - unit * 0.055f)
                quadraticTo(sx + unit * 0.045f, dropY + unit * 0.03f, sx, dropY + unit * 0.055f)
                quadraticTo(sx - unit * 0.045f, dropY + unit * 0.03f, sx, dropY - unit * 0.055f)
                close()
            }
            drawPath(drop, YogiBlueBase)
        }
        MascotPose.PEEK -> {
            val ledgeTop = center.y + unit * 0.14f
            drawRoundRect(
                color = ledgeColor,
                topLeft = Offset(center.x - unit * 0.68f, ledgeTop),
                size = Size(unit * 1.36f, unit * 0.58f),
                cornerRadius = CornerRadius(unit * 0.12f, unit * 0.12f)
            )
            drawRoundRect(
                color = MascotOutline,
                topLeft = Offset(center.x - unit * 0.68f, ledgeTop),
                size = Size(unit * 1.36f, unit * 0.58f),
                cornerRadius = CornerRadius(unit * 0.12f, unit * 0.12f),
                style = Stroke(width = strokeW * 0.85f)
            )
            // Small paws gripping ledge
            listOf(-unit * 0.24f, unit * 0.24f).forEach { px ->
                drawOval(
                    color = MascotCreamBody,
                    topLeft = Offset(center.x + px - unit * 0.09f, ledgeTop - unit * 0.055f),
                    size = Size(unit * 0.18f, unit * 0.11f)
                )
                drawOval(
                    color = MascotOutline,
                    topLeft = Offset(center.x + px - unit * 0.09f, ledgeTop - unit * 0.055f),
                    size = Size(unit * 0.18f, unit * 0.11f),
                    style = Stroke(strokeW * 0.85f)
                )
            }
        }
        MascotPose.SHRUG -> {
            val qBob = sin(phase * 2f * PI.toFloat()) * unit * 0.04f
            val qx = center.x + unit * 0.48f
            val qy = center.y - unit * 0.52f + qBob
            val qPath = Path().apply {
                moveTo(qx - unit * 0.05f, qy - unit * 0.06f)
                cubicTo(
                    qx - unit * 0.05f, qy - unit * 0.15f,
                    qx + unit * 0.07f, qy - unit * 0.15f,
                    qx + unit * 0.07f, qy - unit * 0.07f
                )
                quadraticTo(qx + unit * 0.07f, qy - unit * 0.01f, qx, qy + unit * 0.02f)
            }
            drawPath(qPath, YogiBlueShadow, style = Stroke(strokeW * 0.95f, cap = StrokeCap.Round))
            drawCircle(YogiBlueShadow, radius = strokeW * 0.6f, center = Offset(qx, qy + unit * 0.08f))
        }
        MascotPose.TIRED -> {
            val dropY = center.y - unit * 0.36f + phase * unit * 0.09f
            val sx = center.x + unit * 0.42f
            val drop = Path().apply {
                moveTo(sx, dropY - unit * 0.06f)
                quadraticTo(sx + unit * 0.048f, dropY + unit * 0.03f, sx, dropY + unit * 0.06f)
                quadraticTo(sx - unit * 0.048f, dropY + unit * 0.03f, sx, dropY - unit * 0.06f)
                close()
            }
            drawPath(drop, MascotTearBlue)
        }
        MascotPose.IDLE -> Unit
    }
}
