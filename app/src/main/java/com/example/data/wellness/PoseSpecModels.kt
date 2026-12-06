package com.example.data.wellness

import com.example.ui.mascot.MascotPose
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

enum class ExerciseIllustrationType {
    SQUAT,
    LUNGE,
    PUSHUP,
    PLANK,
    BRIDGE,
    CALF_RAISE,
    MARCH,
    STRETCH,
    BREATH
}

enum class PoseView {
    FRONT,
    SIDE
}

data class PoseKeyframe(
    val headDeg: Float = 0f,
    val torsoTiltDeg: Float = 0f,
    val bodyOffsetY: Float = 0f,
    val shoulderLeftDeg: Float = 18f,
    val shoulderRightDeg: Float = -18f,
    val elbowLeftDeg: Float = 8f,
    val elbowRightDeg: Float = -8f,
    val hipLeftDeg: Float = 0f,
    val hipRightDeg: Float = 0f,
    val kneeLeftDeg: Float = 0f,
    val kneeRightDeg: Float = 0f,
    val ankleLeftDeg: Float = 0f,
    val ankleRightDeg: Float = 0f,
    val neckDeg: Float = 0f,
    val wristLeftDeg: Float = 0f,
    val wristRightDeg: Float = 0f
)

data class PoseSpec(
    val keyframes: List<PoseKeyframe>,
    val cycleDurationMs: Int = 1800,
    val view: PoseView = PoseView.FRONT
) {
    fun sampleAt(phase: Float): PoseKeyframe {
        if (keyframes.isEmpty()) return PoseKeyframe()
        if (keyframes.size == 1) return keyframes.first()
        val p = ((phase % 1f) + 1f) % 1f
        return if (keyframes.size == 2) {
            val t = (1f - cos(p * 2f * PI.toFloat())) * 0.5f
            lerpKeyframe(keyframes[0], keyframes[1], t)
        } else {
            val scaled = p * keyframes.size
            val idxA = scaled.toInt().coerceIn(0, keyframes.lastIndex)
            val idxB = (idxA + 1) % keyframes.size
            val local = scaled - idxA
            val smooth = (1f - cos(local * PI.toFloat())) * 0.5f
            lerpKeyframe(keyframes[idxA], keyframes[idxB], smooth)
        }
    }
}

private fun lerpFloat(a: Float, b: Float, t: Float): Float = a + (b - a) * t

private fun lerpKeyframe(a: PoseKeyframe, b: PoseKeyframe, t: Float): PoseKeyframe = PoseKeyframe(
    headDeg = lerpFloat(a.headDeg, b.headDeg, t),
    torsoTiltDeg = lerpFloat(a.torsoTiltDeg, b.torsoTiltDeg, t),
    bodyOffsetY = lerpFloat(a.bodyOffsetY, b.bodyOffsetY, t),
    shoulderLeftDeg = lerpFloat(a.shoulderLeftDeg, b.shoulderLeftDeg, t),
    shoulderRightDeg = lerpFloat(a.shoulderRightDeg, b.shoulderRightDeg, t),
    elbowLeftDeg = lerpFloat(a.elbowLeftDeg, b.elbowLeftDeg, t),
    elbowRightDeg = lerpFloat(a.elbowRightDeg, b.elbowRightDeg, t),
    hipLeftDeg = lerpFloat(a.hipLeftDeg, b.hipLeftDeg, t),
    hipRightDeg = lerpFloat(a.hipRightDeg, b.hipRightDeg, t),
    kneeLeftDeg = lerpFloat(a.kneeLeftDeg, b.kneeLeftDeg, t),
    kneeRightDeg = lerpFloat(a.kneeRightDeg, b.kneeRightDeg, t),
    ankleLeftDeg = lerpFloat(a.ankleLeftDeg, b.ankleLeftDeg, t),
    ankleRightDeg = lerpFloat(a.ankleRightDeg, b.ankleRightDeg, t),
    neckDeg = lerpFloat(a.neckDeg, b.neckDeg, t),
    wristLeftDeg = lerpFloat(a.wristLeftDeg, b.wristLeftDeg, t),
    wristRightDeg = lerpFloat(a.wristRightDeg, b.wristRightDeg, t)
)

data class Vec2(val x: Float, val y: Float) {
    operator fun plus(other: Vec2): Vec2 = Vec2(x + other.x, y + other.y)
    fun distanceTo(other: Vec2): Float = hypot(x - other.x, y - other.y)
}

data class SolvedRig(
    val view: PoseView,
    val pelvis: Vec2,
    val chest: Vec2,
    val neck: Vec2,
    val headCenter: Vec2,
    val headRadius: Float,
    val shoulderLeft: Vec2,
    val shoulderRight: Vec2,
    val elbowLeft: Vec2,
    val elbowRight: Vec2,
    val wristLeft: Vec2,
    val wristRight: Vec2,
    val handLeft: Vec2,
    val handRight: Vec2,
    val hipLeft: Vec2,
    val hipRight: Vec2,
    val kneeLeft: Vec2,
    val kneeRight: Vec2,
    val ankleLeft: Vec2,
    val ankleRight: Vec2,
    val footLeft: Vec2,
    val footRight: Vec2
) {
    fun boneLengths(): FloatArray = floatArrayOf(
        pelvis.distanceTo(chest),
        chest.distanceTo(neck),
        neck.distanceTo(headCenter),
        shoulderLeft.distanceTo(elbowLeft),
        elbowLeft.distanceTo(wristLeft),
        wristLeft.distanceTo(handLeft),
        shoulderRight.distanceTo(elbowRight),
        elbowRight.distanceTo(wristRight),
        wristRight.distanceTo(handRight),
        hipLeft.distanceTo(kneeLeft),
        kneeLeft.distanceTo(ankleLeft),
        ankleLeft.distanceTo(footLeft),
        hipRight.distanceTo(kneeRight),
        kneeRight.distanceTo(ankleRight),
        ankleRight.distanceTo(footRight)
    )
}

object FixedSkeletonRig {
    private fun toRad(deg: Float): Float = (deg * PI / 180.0).toFloat()

    // Fixed bone convention: 0 deg = straight down (0, +1); +90 = left (-1, 0); -90 = right (+1, 0)
    private fun polarDown(angleDeg: Float, length: Float): Vec2 {
        val rad = toRad(angleDeg)
        return Vec2(-sin(rad) * length, cos(rad) * length)
    }

    private fun polarUp(angleDeg: Float, length: Float): Vec2 {
        val rad = toRad(angleDeg)
        return Vec2(sin(rad) * length, -cos(rad) * length)
    }

    fun solve(kf: PoseKeyframe, view: PoseView, w: Float, h: Float): SolvedRig {
        val unit = minOf(w, h)
        val torsoLen = unit * 0.225f
        val neckLen = unit * 0.045f
        val headRadius = unit * 0.095f
        val headOffset = headRadius * 1.05f
        val upperArmLen = unit * 0.130f
        val forearmLen = unit * 0.115f
        val handLen = unit * 0.048f
        val thighLen = unit * 0.155f
        val shinLen = unit * 0.155f
        val footLen = unit * 0.072f

        val cx = w * 0.50f
        val pelvis = Vec2(cx, h * 0.54f + kf.bodyOffsetY * h * 0.42f)

        val torsoAngle = if (view == PoseView.SIDE) kf.torsoTiltDeg * 0.85f else kf.torsoTiltDeg * 0.65f
        val torsoRad = toRad(torsoAngle)
        val chest = pelvis + polarUp(torsoAngle, torsoLen)
        val neckAngle = torsoAngle + kf.neckDeg
        val neck = chest + polarUp(neckAngle, neckLen)
        val headAngle = neckAngle + kf.headDeg
        val headCenter = neck + polarUp(headAngle, headOffset)

        val torsoRightAxis = Vec2(cos(torsoRad), sin(torsoRad))
        val shoulderHalf = if (view == PoseView.SIDE) unit * 0.018f else unit * 0.092f
        val hipHalf = if (view == PoseView.SIDE) unit * 0.016f else unit * 0.056f

        val shoulderLeft = chest + Vec2(-torsoRightAxis.x * shoulderHalf, -torsoRightAxis.y * shoulderHalf)
        val shoulderRight = chest + Vec2(torsoRightAxis.x * shoulderHalf, torsoRightAxis.y * shoulderHalf)
        val hipLeft = pelvis + Vec2(-torsoRightAxis.x * hipHalf, -torsoRightAxis.y * hipHalf)
        val hipRight = pelvis + Vec2(torsoRightAxis.x * hipHalf, torsoRightAxis.y * hipHalf)

        val leftArmUpper: Float
        val rightArmUpper: Float
        val leftForearmAngle: Float
        val rightForearmAngle: Float
        val leftHandAngle: Float
        val rightHandAngle: Float

        val leftThighAngle: Float
        val rightThighAngle: Float
        val leftShinAngle: Float
        val rightShinAngle: Float
        val leftFootAngle: Float
        val rightFootAngle: Float

        if (view == PoseView.SIDE) {
            // Side profile facing RIGHT (+X):
            // 0 deg = down, -90 deg = forward (+X), +90 deg = backward (-X), +-180 deg = up
            leftArmUpper = kf.shoulderLeftDeg
            rightArmUpper = kf.shoulderRightDeg
            leftForearmAngle = leftArmUpper - kf.elbowLeftDeg * 0.85f
            rightForearmAngle = rightArmUpper - kf.elbowRightDeg * 0.85f
            leftHandAngle = leftForearmAngle + kf.wristLeftDeg
            rightHandAngle = rightForearmAngle + kf.wristRightDeg

            // Thigh 0 = straight down, negative = forward (+X), positive = back (-X)
            // Positive kneeDeg bends shin backward (-X) from thigh
            leftThighAngle = kf.hipLeftDeg
            rightThighAngle = kf.hipRightDeg
            leftShinAngle = leftThighAngle + kf.kneeLeftDeg
            rightShinAngle = rightThighAngle + kf.kneeRightDeg
            leftFootAngle = -90f + kf.ankleLeftDeg * 0.65f
            rightFootAngle = -90f + kf.ankleRightDeg * 0.65f
        } else {
            leftArmUpper = kf.shoulderLeftDeg
            rightArmUpper = kf.shoulderRightDeg
            leftForearmAngle = leftArmUpper - kf.elbowLeftDeg * 0.65f
            rightForearmAngle = rightArmUpper - kf.elbowRightDeg * 0.65f
            leftHandAngle = leftForearmAngle + kf.wristLeftDeg
            rightHandAngle = rightForearmAngle + kf.wristRightDeg

            leftThighAngle = 10f + kf.hipLeftDeg * 0.50f
            rightThighAngle = -10f - kf.hipRightDeg * 0.50f
            leftShinAngle = leftThighAngle - kf.kneeLeftDeg * 0.50f
            rightShinAngle = rightThighAngle + kf.kneeRightDeg * 0.50f
            leftFootAngle = 74f + kf.ankleLeftDeg * 0.45f
            rightFootAngle = -74f - kf.ankleRightDeg * 0.45f
        }

        val elbowLeft = shoulderLeft + polarDown(leftArmUpper, upperArmLen)
        val elbowRight = shoulderRight + polarDown(rightArmUpper, upperArmLen)
        val wristLeft = elbowLeft + polarDown(leftForearmAngle, forearmLen)
        val wristRight = elbowRight + polarDown(rightForearmAngle, forearmLen)
        val handLeft = wristLeft + polarDown(leftHandAngle, handLen)
        val handRight = wristRight + polarDown(rightHandAngle, handLen)

        val kneeLeft = hipLeft + polarDown(leftThighAngle, thighLen)
        val kneeRight = hipRight + polarDown(rightThighAngle, thighLen)
        val ankleLeft = kneeLeft + polarDown(leftShinAngle, shinLen)
        val ankleRight = kneeRight + polarDown(rightShinAngle, shinLen)
        val footLeft = ankleLeft + polarDown(leftFootAngle, footLen)
        val footRight = ankleRight + polarDown(rightFootAngle, footLen)

        return SolvedRig(
            view = view,
            pelvis = pelvis,
            chest = chest,
            neck = neck,
            headCenter = headCenter,
            headRadius = headRadius,
            shoulderLeft = shoulderLeft,
            shoulderRight = shoulderRight,
            elbowLeft = elbowLeft,
            elbowRight = elbowRight,
            wristLeft = wristLeft,
            wristRight = wristRight,
            handLeft = handLeft,
            handRight = handRight,
            hipLeft = hipLeft,
            hipRight = hipRight,
            kneeLeft = kneeLeft,
            kneeRight = kneeRight,
            ankleLeft = ankleLeft,
            ankleRight = ankleRight,
            footLeft = footLeft,
            footRight = footRight
        )
    }
}

object PoseSpecValidator {
    fun isValid(spec: PoseSpec?): Boolean {
        if (spec == null) return false
        if (spec.keyframes.size !in 2..4) return false
        if (spec.cycleDurationMs !in 800..5000) return false

        val boundsValid = spec.keyframes.all { kf ->
            val values = listOf(
                kf.headDeg,
                kf.neckDeg,
                kf.torsoTiltDeg,
                kf.bodyOffsetY,
                kf.shoulderLeftDeg,
                kf.shoulderRightDeg,
                kf.elbowLeftDeg,
                kf.elbowRightDeg,
                kf.wristLeftDeg,
                kf.wristRightDeg,
                kf.hipLeftDeg,
                kf.hipRightDeg,
                kf.kneeLeftDeg,
                kf.kneeRightDeg,
                kf.ankleLeftDeg,
                kf.ankleRightDeg
            )
            if (values.any { !it.isFinite() }) return@all false
            kf.headDeg in -45f..45f &&
                kf.neckDeg in -30f..30f &&
                kf.torsoTiltDeg in -95f..95f &&
                kf.bodyOffsetY in -0.45f..0.45f &&
                kf.shoulderLeftDeg in -180f..180f &&
                kf.shoulderRightDeg in -180f..180f &&
                kf.elbowLeftDeg in -165f..165f &&
                kf.elbowRightDeg in -165f..165f &&
                kf.wristLeftDeg in -75f..75f &&
                kf.wristRightDeg in -75f..75f &&
                kf.hipLeftDeg in -175f..175f &&
                kf.hipRightDeg in -175f..175f &&
                kf.kneeLeftDeg in -160f..160f &&
                kf.kneeRightDeg in -160f..160f &&
                kf.ankleLeftDeg in -65f..65f &&
                kf.ankleRightDeg in -65f..65f
        }
        if (!boundsValid) return false

        // Verify constant invisible skeleton bone lengths across every keyframe
        val baselineLengths = FixedSkeletonRig.solve(spec.keyframes.first(), spec.view, 100f, 100f).boneLengths()
        for (i in 1 until spec.keyframes.size) {
            val curLengths = FixedSkeletonRig.solve(spec.keyframes[i], spec.view, 100f, 100f).boneLengths()
            for (b in baselineLengths.indices) {
                if (!curLengths[b].isFinite() || abs(curLengths[b] - baselineLengths[b]) > 0.05f) {
                    return false
                }
            }
        }
        return true
    }
}


data class WellnessExercise(
    val exerciseId: String,
    val name: String,
    val targetArea: String,
    val difficulty: String,
    val isTimed: Boolean,
    val defaultValue: Int, // seconds if isTimed, else reps
    val timerSeconds: Int = if (isTimed) defaultValue else (defaultValue * 3).coerceIn(25, 60),
    val restSeconds: Int = 20,
    val estimatedCaloriesPerSet: Int,
    val mascotPose: MascotPose,
    val illustration: ExerciseIllustrationType,
    val steps: List<String>,
    val formTip: String,
    val safetyNote: String,
    val synonyms: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val poseSpec: PoseSpec? = null
)

object SafetyAndEquipmentFilter {
    private val EQUIPMENT_TERMS = listOf(
        "dumbbell", "dumbbells", "barbell", "barbells", "kettlebell", "kettlebells",
        "resistance band", "elastic band", "pull-up bar", "pullup bar", "chin-up bar",
        "smith machine", "cable machine", "leg press", "lat pulldown", "treadmill",
        "elliptical", "stationary bike", "rowing machine", "medicine ball",
        "stability ball", "swiss ball", "foam roller", "trx", "gymnastic ring",
        "weight plate", "weighted vest", "ankle weight", "jump rope", "skipping rope",
        "plyo box", "step box", "ab wheel", "bench press", "preacher curl", "ez bar"
    )

    private val UNSAFE_TERMS = listOf(
        "headstand", "neck bridge", "neck stand", "handstand push", "backflip",
        "front flip", "somersault", "pistol squat", "dragon flag", "human flag",
        "jefferson curl", "sissy squat", "max load", "one rep max", "1rm",
        "explosive box", "depth jump", "spinal snap", "extreme twist",
        "ballistic stretch", "hyperextension weighted"
    )

    private val JUMPING_TERMS = listOf(
        "burpee", "tuck jump", "box jump", "star jump", "jumping jack", "jump squat", "plyo hop"
    )

    fun isSafeEquipmentFree(exercise: WellnessExercise, userQuery: String = ""): Boolean {
        val haystack = buildString {
            append(exercise.exerciseId).append(' ')
            append(exercise.name).append(' ')
            append(exercise.targetArea).append(' ')
            append(exercise.steps.joinToString(" ")).append(' ')
            append(exercise.formTip).append(' ')
            append(exercise.safetyNote)
        }.lowercase()

        if (EQUIPMENT_TERMS.any { it in haystack }) return false
        if (UNSAFE_TERMS.any { it in haystack }) return false

        val normalizedQuery = userQuery.lowercase()
        val wantsNoJumping = "no jump" in normalizedQuery ||
            "low impact" in normalizedQuery ||
            "walang talon" in normalizedQuery ||
            "walay lukso" in normalizedQuery
        if (wantsNoJumping && JUMPING_TERMS.any { it in haystack }) return false

        if (exercise.steps.size < 2 || exercise.name.isBlank()) return false
        return true
    }
}
