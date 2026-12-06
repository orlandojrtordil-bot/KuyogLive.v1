package com.example.data.wellness

import com.example.ui.mascot.MascotPose
import kotlin.math.min

object WellnessCatalog {

    val quickPromptChips: List<String> = listOf(
        "Lower back relief",
        "Desk stretch",
        "Legs",
        "Cardio, no jumping",
        "Tight shoulders",
        "Core stability",
        "Calm breathing"
    )

    // Hand-verified pose keyframes calibrated on a fixed skeleton for Cartoon Form Guide and Mascot sync
    private val POSE_SQUAT = PoseSpec(
        view = PoseView.SIDE,
        cycleDurationMs = 1900,
        keyframes = listOf(
            PoseKeyframe(
                headDeg = 0f, neckDeg = 0f, torsoTiltDeg = 4f, bodyOffsetY = 0f,
                shoulderLeftDeg = -14f, shoulderRightDeg = -10f, elbowLeftDeg = 8f, elbowRightDeg = 6f,
                hipLeftDeg = -4f, hipRightDeg = 2f, kneeLeftDeg = 6f, kneeRightDeg = 4f
            ),
            PoseKeyframe(
                headDeg = -6f, neckDeg = -4f, torsoTiltDeg = 28f, bodyOffsetY = 0.24f,
                shoulderLeftDeg = -84f, shoulderRightDeg = -76f, elbowLeftDeg = 10f, elbowRightDeg = 8f,
                hipLeftDeg = -78f, hipRightDeg = -72f, kneeLeftDeg = 112f, kneeRightDeg = 106f,
                ankleLeftDeg = 14f, ankleRightDeg = 14f
            )
        )
    )

    private val POSE_SUMO_SQUAT = PoseSpec(
        view = PoseView.FRONT,
        cycleDurationMs = 2000,
        keyframes = listOf(
            PoseKeyframe(0f, 0f, 0f, 28f, -28f, 10f, -10f, -14f, 14f, 0f, 0f),
            PoseKeyframe(0f, 8f, 0.22f, 52f, -52f, 32f, -32f, -52f, -52f, 82f, 82f)
        )
    )

    private val POSE_LUNGE = PoseSpec(
        view = PoseView.SIDE,
        cycleDurationMs = 2100,
        keyframes = listOf(
            PoseKeyframe(
                headDeg = 0f, torsoTiltDeg = 2f, bodyOffsetY = 0f,
                shoulderLeftDeg = -12f, shoulderRightDeg = -8f, elbowLeftDeg = 10f, elbowRightDeg = 8f,
                hipLeftDeg = -2f, hipRightDeg = 2f, kneeLeftDeg = 4f, kneeRightDeg = 4f
            ),
            PoseKeyframe(
                headDeg = 0f, torsoTiltDeg = 8f, bodyOffsetY = 0.20f,
                shoulderLeftDeg = -32f, shoulderRightDeg = 22f, elbowLeftDeg = 46f, elbowRightDeg = 38f,
                hipLeftDeg = -80f, hipRightDeg = 28f, kneeLeftDeg = 84f, kneeRightDeg = 82f
            ),
            PoseKeyframe(
                headDeg = 0f, torsoTiltDeg = 2f, bodyOffsetY = 0f,
                shoulderLeftDeg = -12f, shoulderRightDeg = -8f, elbowLeftDeg = 10f, elbowRightDeg = 8f,
                hipLeftDeg = -2f, hipRightDeg = 2f, kneeLeftDeg = 4f, kneeRightDeg = 4f
            ),
            PoseKeyframe(
                headDeg = 0f, torsoTiltDeg = 8f, bodyOffsetY = 0.20f,
                shoulderLeftDeg = 22f, shoulderRightDeg = -32f, elbowLeftDeg = 38f, elbowRightDeg = 46f,
                hipLeftDeg = 28f, hipRightDeg = -80f, kneeLeftDeg = 82f, kneeRightDeg = 84f
            )
        )
    )

    private val POSE_CALF_RAISE = PoseSpec(
        view = PoseView.SIDE,
        cycleDurationMs = 1700,
        keyframes = listOf(
            PoseKeyframe(0f, 2f, 0.02f, -14f, -10f, 10f, 8f, 0f, 4f, 4f, 4f, 0f, 0f),
            PoseKeyframe(-3f, 2f, -0.09f, -22f, -18f, 12f, 10f, 0f, 4f, 4f, 4f, 34f, 34f)
        )
    )

    private val POSE_WALL_PUSHUP = PoseSpec(
        view = PoseView.SIDE,
        cycleDurationMs = 1800,
        keyframes = listOf(
            PoseKeyframe(
                headDeg = -4f, torsoTiltDeg = 16f, bodyOffsetY = 0f,
                shoulderLeftDeg = -78f, shoulderRightDeg = -72f, elbowLeftDeg = 8f, elbowRightDeg = 6f,
                hipLeftDeg = 16f, hipRightDeg = 16f, kneeLeftDeg = 4f, kneeRightDeg = 4f,
                ankleLeftDeg = 12f, ankleRightDeg = 12f, wristLeftDeg = -45f, wristRightDeg = -45f
            ),
            PoseKeyframe(
                headDeg = -6f, torsoTiltDeg = 30f, bodyOffsetY = 0.04f,
                shoulderLeftDeg = -38f, shoulderRightDeg = -32f, elbowLeftDeg = 82f, elbowRightDeg = 78f,
                hipLeftDeg = 28f, hipRightDeg = 28f, kneeLeftDeg = 6f, kneeRightDeg = 6f,
                ankleLeftDeg = 18f, ankleRightDeg = 18f, wristLeftDeg = -55f, wristRightDeg = -55f
            )
        )
    )

    private val POSE_PUSHUP = PoseSpec(
        view = PoseView.SIDE,
        cycleDurationMs = 1900,
        keyframes = listOf(
            PoseKeyframe(
                headDeg = -14f, neckDeg = -6f, torsoTiltDeg = 66f, bodyOffsetY = 0.16f,
                shoulderLeftDeg = -18f, shoulderRightDeg = -14f, elbowLeftDeg = 8f, elbowRightDeg = 6f,
                hipLeftDeg = 64f, hipRightDeg = 64f, kneeLeftDeg = 4f, kneeRightDeg = 4f,
                ankleLeftDeg = 16f, ankleRightDeg = 16f, wristLeftDeg = -58f, wristRightDeg = -58f
            ),
            PoseKeyframe(
                headDeg = -16f, neckDeg = -8f, torsoTiltDeg = 78f, bodyOffsetY = 0.25f,
                shoulderLeftDeg = 26f, shoulderRightDeg = 22f, elbowLeftDeg = 92f, elbowRightDeg = 88f,
                hipLeftDeg = 74f, hipRightDeg = 74f, kneeLeftDeg = 4f, kneeRightDeg = 4f,
                ankleLeftDeg = 16f, ankleRightDeg = 16f, wristLeftDeg = -64f, wristRightDeg = -64f
            )
        )
    )

    private val POSE_PLANK = PoseSpec(
        view = PoseView.SIDE,
        cycleDurationMs = 2400,
        keyframes = listOf(
            PoseKeyframe(
                headDeg = -12f, neckDeg = -6f, torsoTiltDeg = 72f, bodyOffsetY = 0.20f,
                shoulderLeftDeg = -16f, shoulderRightDeg = -12f, elbowLeftDeg = 82f, elbowRightDeg = 78f,
                hipLeftDeg = 70f, hipRightDeg = 70f, kneeLeftDeg = 4f, kneeRightDeg = 4f,
                ankleLeftDeg = 16f, ankleRightDeg = 16f, wristLeftDeg = -14f, wristRightDeg = -14f
            ),
            PoseKeyframe(
                headDeg = -14f, neckDeg = -6f, torsoTiltDeg = 74f, bodyOffsetY = 0.19f,
                shoulderLeftDeg = -18f, shoulderRightDeg = -14f, elbowLeftDeg = 84f, elbowRightDeg = 80f,
                hipLeftDeg = 72f, hipRightDeg = 72f, kneeLeftDeg = 4f, kneeRightDeg = 4f,
                ankleLeftDeg = 16f, ankleRightDeg = 16f, wristLeftDeg = -14f, wristRightDeg = -14f
            )
        )
    )

    private val POSE_BRIDGE = PoseSpec(
        view = PoseView.SIDE,
        cycleDurationMs = 2200,
        keyframes = listOf(
            PoseKeyframe(
                headDeg = 14f, neckDeg = 6f, torsoTiltDeg = -82f, bodyOffsetY = 0.26f,
                shoulderLeftDeg = -86f, shoulderRightDeg = -82f, elbowLeftDeg = 6f, elbowRightDeg = 6f,
                hipLeftDeg = -108f, hipRightDeg = -104f, kneeLeftDeg = 104f, kneeRightDeg = 100f
            ),
            PoseKeyframe(
                headDeg = 18f, neckDeg = 8f, torsoTiltDeg = -58f, bodyOffsetY = 0.16f,
                shoulderLeftDeg = -86f, shoulderRightDeg = -82f, elbowLeftDeg = 6f, elbowRightDeg = 6f,
                hipLeftDeg = -66f, hipRightDeg = -62f, kneeLeftDeg = 68f, kneeRightDeg = 64f
            )
        )
    )

    private val POSE_DEAD_BUG = PoseSpec(
        view = PoseView.SIDE,
        cycleDurationMs = 2200,
        keyframes = listOf(
            PoseKeyframe(
                headDeg = 14f, torsoTiltDeg = -82f, bodyOffsetY = 0.24f,
                shoulderLeftDeg = -175f, shoulderRightDeg = -170f, elbowLeftDeg = 6f, elbowRightDeg = 6f,
                hipLeftDeg = -162f, hipRightDeg = -158f, kneeLeftDeg = 86f, kneeRightDeg = 84f
            ),
            PoseKeyframe(
                headDeg = 14f, torsoTiltDeg = -82f, bodyOffsetY = 0.24f,
                shoulderLeftDeg = 112f, shoulderRightDeg = -170f, elbowLeftDeg = 6f, elbowRightDeg = 6f,
                hipLeftDeg = -162f, hipRightDeg = -96f, kneeLeftDeg = 86f, kneeRightDeg = 14f
            ),
            PoseKeyframe(
                headDeg = 14f, torsoTiltDeg = -82f, bodyOffsetY = 0.24f,
                shoulderLeftDeg = -175f, shoulderRightDeg = -170f, elbowLeftDeg = 6f, elbowRightDeg = 6f,
                hipLeftDeg = -162f, hipRightDeg = -158f, kneeLeftDeg = 86f, kneeRightDeg = 84f
            ),
            PoseKeyframe(
                headDeg = 14f, torsoTiltDeg = -82f, bodyOffsetY = 0.24f,
                shoulderLeftDeg = -175f, shoulderRightDeg = 112f, elbowLeftDeg = 6f, elbowRightDeg = 6f,
                hipLeftDeg = -96f, hipRightDeg = -158f, kneeLeftDeg = 14f, kneeRightDeg = 84f
            )
        )
    )

    private val POSE_BIRD_DOG = PoseSpec(
        view = PoseView.SIDE,
        cycleDurationMs = 2300,
        keyframes = listOf(
            PoseKeyframe(
                headDeg = -12f, torsoTiltDeg = 84f, bodyOffsetY = 0.14f,
                shoulderLeftDeg = -2f, shoulderRightDeg = 2f, elbowLeftDeg = 4f, elbowRightDeg = 4f,
                hipLeftDeg = 0f, hipRightDeg = 4f, kneeLeftDeg = 88f, kneeRightDeg = 86f
            ),
            PoseKeyframe(
                headDeg = -12f, torsoTiltDeg = 84f, bodyOffsetY = 0.14f,
                shoulderLeftDeg = -94f, shoulderRightDeg = 2f, elbowLeftDeg = 4f, elbowRightDeg = 4f,
                hipLeftDeg = 0f, hipRightDeg = 86f, kneeLeftDeg = 88f, kneeRightDeg = 6f
            ),
            PoseKeyframe(
                headDeg = -12f, torsoTiltDeg = 84f, bodyOffsetY = 0.14f,
                shoulderLeftDeg = -2f, shoulderRightDeg = 2f, elbowLeftDeg = 4f, elbowRightDeg = 4f,
                hipLeftDeg = 0f, hipRightDeg = 4f, kneeLeftDeg = 88f, kneeRightDeg = 86f
            ),
            PoseKeyframe(
                headDeg = -12f, torsoTiltDeg = 84f, bodyOffsetY = 0.14f,
                shoulderLeftDeg = -2f, shoulderRightDeg = -94f, elbowLeftDeg = 4f, elbowRightDeg = 4f,
                hipLeftDeg = 86f, hipRightDeg = 4f, kneeLeftDeg = 6f, kneeRightDeg = 86f
            )
        )
    )

    private val POSE_MARCH = PoseSpec(
        view = PoseView.FRONT,
        cycleDurationMs = 1200,
        keyframes = listOf(
            PoseKeyframe(0f, 2f, -0.02f, 52f, -34f, 44f, -32f, -66f, 8f, 86f, 10f),
            PoseKeyframe(0f, 0f, 0f, 18f, -18f, 20f, -20f, 0f, 0f, 0f, 0f),
            PoseKeyframe(0f, 2f, -0.02f, -34f, 52f, -32f, 44f, 8f, -66f, 10f, 86f)
        )
    )

    private val POSE_STEP_JACK = PoseSpec(
        view = PoseView.FRONT,
        cycleDurationMs = 1500,
        keyframes = listOf(
            PoseKeyframe(0f, 0f, 0f, 16f, -16f, 10f, -10f, -4f, 4f, 4f, 4f),
            PoseKeyframe(0f, 0f, -0.04f, 148f, -148f, 14f, -14f, -32f, 4f, 10f, 8f),
            PoseKeyframe(0f, 0f, 0f, 16f, -16f, 10f, -10f, -4f, 4f, 4f, 4f),
            PoseKeyframe(0f, 0f, -0.04f, 148f, -148f, 14f, -14f, -4f, 32f, 8f, 10f)
        )
    )

    private val POSE_SHADOW_BOX = PoseSpec(
        view = PoseView.FRONT,
        cycleDurationMs = 1100,
        keyframes = listOf(
            PoseKeyframe(-4f, 8f, 0.04f, 74f, -64f, 92f, -92f, -18f, 14f, 22f, 22f),
            PoseKeyframe(0f, 10f, 0.04f, 96f, -64f, 12f, -94f, -20f, 16f, 24f, 24f),
            PoseKeyframe(4f, 8f, 0.04f, 64f, -96f, 94f, -12f, -16f, 20f, 24f, 24f)
        )
    )

    private val POSE_ARM_CIRCLES = PoseSpec(
        view = PoseView.FRONT,
        cycleDurationMs = 1600,
        keyframes = listOf(
            PoseKeyframe(0f, 0f, 0f, 94f, -94f, 8f, -8f, 0f, 0f, 0f, 0f),
            PoseKeyframe(0f, -2f, -0.02f, 134f, -134f, 8f, -8f, 0f, 0f, 0f, 0f),
            PoseKeyframe(0f, 2f, 0f, 68f, -68f, 8f, -8f, 0f, 0f, 0f, 0f)
        )
    )

    private val POSE_CHEST_OPENER = PoseSpec(
        view = PoseView.FRONT,
        cycleDurationMs = 2400,
        keyframes = listOf(
            PoseKeyframe(0f, 0f, 0f, 26f, -26f, 22f, -22f, 0f, 0f, 4f, 4f),
            PoseKeyframe(-8f, -10f, -0.02f, -46f, 46f, 18f, -18f, 0f, 0f, 4f, 4f)
        )
    )

    private val POSE_CAT_COW = PoseSpec(
        view = PoseView.SIDE,
        cycleDurationMs = 2400,
        keyframes = listOf(
            PoseKeyframe(
                headDeg = -14f, neckDeg = -10f, torsoTiltDeg = 76f, bodyOffsetY = 0.14f,
                shoulderLeftDeg = -2f, shoulderRightDeg = 2f, elbowLeftDeg = 4f, elbowRightDeg = 4f,
                hipLeftDeg = 0f, hipRightDeg = 4f, kneeLeftDeg = 88f, kneeRightDeg = 86f
            ),
            PoseKeyframe(
                headDeg = 16f, neckDeg = 12f, torsoTiltDeg = 92f, bodyOffsetY = 0.18f,
                shoulderLeftDeg = 0f, shoulderRightDeg = 4f, elbowLeftDeg = 6f, elbowRightDeg = 6f,
                hipLeftDeg = 4f, hipRightDeg = 8f, kneeLeftDeg = 88f, kneeRightDeg = 86f
            )
        )
    )

    private val POSE_CHILDS_REACH = PoseSpec(
        view = PoseView.SIDE,
        cycleDurationMs = 2800,
        keyframes = listOf(
            PoseKeyframe(
                headDeg = 8f, neckDeg = 4f, torsoTiltDeg = 48f, bodyOffsetY = 0.19f,
                shoulderLeftDeg = -115f, shoulderRightDeg = -110f, elbowLeftDeg = 10f, elbowRightDeg = 10f,
                hipLeftDeg = -78f, hipRightDeg = -74f, kneeLeftDeg = 138f, kneeRightDeg = 136f
            ),
            PoseKeyframe(
                headDeg = 14f, neckDeg = 6f, torsoTiltDeg = 78f, bodyOffsetY = 0.27f,
                shoulderLeftDeg = -102f, shoulderRightDeg = -98f, elbowLeftDeg = 6f, elbowRightDeg = 6f,
                hipLeftDeg = -92f, hipRightDeg = -88f, kneeLeftDeg = 150f, kneeRightDeg = 148f
            )
        )
    )

    private val POSE_NECK_RELEASE = PoseSpec(
        view = PoseView.FRONT,
        cycleDurationMs = 2800,
        keyframes = listOf(
            PoseKeyframe(headDeg = -22f, neckDeg = -14f, shoulderLeftDeg = 18f, shoulderRightDeg = -18f, elbowLeftDeg = 10f, elbowRightDeg = -10f),
            PoseKeyframe(headDeg = 0f, neckDeg = 0f, shoulderLeftDeg = 16f, shoulderRightDeg = -16f, elbowLeftDeg = 8f, elbowRightDeg = -8f),
            PoseKeyframe(headDeg = 22f, neckDeg = 14f, shoulderLeftDeg = 18f, shoulderRightDeg = -18f, elbowLeftDeg = 10f, elbowRightDeg = -10f)
        )
    )

    private val POSE_BREATH = PoseSpec(
        view = PoseView.FRONT,
        cycleDurationMs = 3600,
        keyframes = listOf(
            PoseKeyframe(0f, 0f, 0.02f, 22f, -22f, 28f, -28f, -8f, 8f, 12f, 12f),
            PoseKeyframe(-4f, -3f, -0.04f, 72f, -72f, 36f, -36f, -8f, 8f, 12f, 12f)
        )
    )

    private val POSE_SPINAL_TWIST = PoseSpec(
        view = PoseView.FRONT,
        cycleDurationMs = 2600,
        keyframes = listOf(
            PoseKeyframe(-18f, -8f, 0.04f, 48f, -18f, 32f, -16f, -18f, 6f, 38f, 38f),
            PoseKeyframe(0f, 0f, 0.04f, 20f, -20f, 20f, -20f, -12f, 12f, 38f, 38f),
            PoseKeyframe(18f, 8f, 0.04f, 18f, -48f, 16f, -32f, -6f, 18f, 38f, 38f)
        )
    )

    private val POSE_OVERHEAD_REACH = PoseSpec(
        view = PoseView.FRONT,
        cycleDurationMs = 2500,
        keyframes = listOf(
            PoseKeyframe(-8f, -14f, -0.02f, 164f, -28f, 10f, -12f, 0f, 0f, 4f, 4f),
            PoseKeyframe(0f, 0f, 0f, 22f, -22f, 8f, -8f, 0f, 0f, 4f, 4f),
            PoseKeyframe(8f, 14f, -0.02f, 28f, -164f, 12f, -10f, 0f, 0f, 4f, 4f)
        )
    )

    private val POSE_HINGE = PoseSpec(
        view = PoseView.SIDE,
        cycleDurationMs = 2200,
        keyframes = listOf(
            PoseKeyframe(0f, 0f, 0f, -14f, -10f, 8f, 6f, 0f, 4f, 6f, 6f),
            PoseKeyframe(6f, 56f, 0.06f, -8f, -4f, 10f, 8f, -22f, -18f, 24f, 20f)
        )
    )

    private val POSE_BALANCE = PoseSpec(
        view = PoseView.FRONT,
        cycleDurationMs = 2400,
        keyframes = listOf(
            PoseKeyframe(0f, 0f, 0f, 76f, -76f, 12f, -12f, -64f, 0f, 78f, 4f),
            PoseKeyframe(0f, 2f, -0.02f, 82f, -82f, 12f, -12f, -72f, 0f, 86f, 4f)
        )
    )

    private val POSE_WRIST_STRETCH = PoseSpec(
        view = PoseView.FRONT,
        cycleDurationMs = 2300,
        keyframes = listOf(
            PoseKeyframe(
                headDeg = 0f, torsoTiltDeg = 0f, bodyOffsetY = 0f,
                shoulderLeftDeg = 82f, shoulderRightDeg = -82f, elbowLeftDeg = 10f, elbowRightDeg = -10f,
                wristLeftDeg = -28f, wristRightDeg = 28f
            ),
            PoseKeyframe(
                headDeg = 0f, torsoTiltDeg = 0f, bodyOffsetY = 0f,
                shoulderLeftDeg = 92f, shoulderRightDeg = -92f, elbowLeftDeg = 32f, elbowRightDeg = -32f,
                wristLeftDeg = 42f, wristRightDeg = -42f
            )
        )
    )

    private val POSE_WALL_SIT = PoseSpec(
        view = PoseView.SIDE,
        cycleDurationMs = 2600,
        keyframes = listOf(
            PoseKeyframe(0f, 2f, 0.22f, -16f, -12f, 24f, 20f, -84f, -80f, 86f, 82f),
            PoseKeyframe(0f, 0f, 0.24f, -18f, -14f, 26f, 22f, -88f, -84f, 90f, 86f)
        )
    )

    private val POSE_SIDE_PLANK = PoseSpec(
        view = PoseView.FRONT,
        cycleDurationMs = 2400,
        keyframes = listOf(
            PoseKeyframe(-8f, 66f, 0.16f, 92f, -158f, 8f, -8f, -8f, 8f, 8f, 8f),
            PoseKeyframe(-6f, 62f, 0.13f, 92f, -166f, 8f, -8f, -6f, 6f, 6f, 6f)
        )
    )

    val exercises: List<WellnessExercise> = listOf(
        WellnessExercise(
            exerciseId = "bodyweight_squat",
            name = "Bodyweight Squat",
            targetArea = "LOWER BODY",
            difficulty = "Beginner",
            isTimed = false,
            defaultValue = 12,
            timerSeconds = 40,
            estimatedCaloriesPerSet = 14,
            mascotPose = MascotPose.WALK,
            illustration = ExerciseIllustrationType.SQUAT,
            steps = listOf(
                "Stand with feet shoulder-width apart and toes turned slightly outward.",
                "Send hips back and bend knees smoothly until thighs are near parallel.",
                "Press through mid-foot and heels to return tall."
            ),
            formTip = "Keep chest lifted and knees aligned over second toes.",
            safetyNote = "Stop above any depth that causes knee discomfort.",
            synonyms = listOf("squat", "squats", "air squat", "sentadilla", "tuhod squat"),
            tags = listOf("legs", "glutes", "quads", "lower body", "tuhod", "paa", "binti", "tiil"),
            poseSpec = POSE_SQUAT
        ),
        WellnessExercise(
            exerciseId = "sumo_squat",
            name = "Wide Stance Squat",
            targetArea = "INNER THIGHS & GLUTES",
            difficulty = "Beginner",
            isTimed = false,
            defaultValue = 12,
            timerSeconds = 40,
            estimatedCaloriesPerSet = 14,
            mascotPose = MascotPose.WALK,
            illustration = ExerciseIllustrationType.SQUAT,
            steps = listOf(
                "Take a wide stance with toes angled outward forty-five degrees.",
                "Lower hips straight down while tracking knees over toes.",
                "Squeeze glutes smoothly as you return upright."
            ),
            formTip = "Keep spine tall rather than leaning deeply forward.",
            safetyNote = "Adjust foot angle to match comfortable hip rotation.",
            synonyms = listOf("sumo squat", "wide squat", "plie squat"),
            tags = listOf("legs", "hips", "inner thighs", "paa", "hita"),
            poseSpec = POSE_SUMO_SQUAT
        ),
        WellnessExercise(
            exerciseId = "chair_sit_to_stand",
            name = "Controlled Box Squat",
            targetArea = "LOWER BODY",
            difficulty = "Beginner",
            isTimed = false,
            defaultValue = 10,
            timerSeconds = 35,
            estimatedCaloriesPerSet = 11,
            mascotPose = MascotPose.WALK,
            illustration = ExerciseIllustrationType.SQUAT,
            steps = listOf(
                "Stand tall with feet hip-width apart and arms relaxed in front.",
                "Lower hips back smoothly with a two-second pause at quarter depth.",
                "Stand upright gently without locking knees."
            ),
            formTip = "Keep weight evenly spread across both feet.",
            safetyNote = "Keep range shallow if knees feel stiff.",
            synonyms = listOf("sit to stand", "quarter squat", "gentle squat", "knee friendly squat"),
            tags = listOf("legs", "knees", "beginner", "tuhod", "paa"),
            poseSpec = POSE_SQUAT
        ),
        WellnessExercise(
            exerciseId = "reverse_lunge",
            name = "Alternating Reverse Lunge",
            targetArea = "LOWER BODY",
            difficulty = "Beginner",
            isTimed = false,
            defaultValue = 10,
            timerSeconds = 40,
            estimatedCaloriesPerSet = 15,
            mascotPose = MascotPose.WALK,
            illustration = ExerciseIllustrationType.LUNGE,
            steps = listOf(
                "Stand tall with hands resting on hips or clasped gently in front.",
                "Step one foot backward and lower both knees to roughly ninety degrees.",
                "Drive through the front heel to stand and alternate sides."
            ),
            formTip = "Keep torso upright with weight balanced over the front heel.",
            safetyNote = "Shorten your stride if balance feels unsteady.",
            synonyms = listOf("lunge", "lunges", "reverse lunge", "backward lunge"),
            tags = listOf("legs", "glutes", "quads", "balance", "paa", "binti"),
            poseSpec = POSE_LUNGE
        ),
        WellnessExercise(
            exerciseId = "forward_lunge",
            name = "Alternating Forward Lunge",
            targetArea = "LOWER BODY",
            difficulty = "Intermediate",
            isTimed = false,
            defaultValue = 10,
            timerSeconds = 40,
            estimatedCaloriesPerSet = 16,
            mascotPose = MascotPose.WALK,
            illustration = ExerciseIllustrationType.LUNGE,
            steps = listOf(
                "Stand with feet hip-width apart and chest tall.",
                "Step one foot forward, landing heel-to-toe, and lower gently.",
                "Push cleanly back through the front foot to standing."
            ),
            formTip = "Keep front knee tracking directly over the middle toes.",
            safetyNote = "Avoid slamming the back knee into the floor.",
            synonyms = listOf("forward lunge", "front lunge", "walking lunge"),
            tags = listOf("legs", "quads", "glutes", "paa"),
            poseSpec = POSE_LUNGE
        ),
        WellnessExercise(
            exerciseId = "split_squat",
            name = "Stationary Split Squat",
            targetArea = "LOWER BODY",
            difficulty = "Intermediate",
            isTimed = true,
            defaultValue = 40,
            estimatedCaloriesPerSet = 15,
            mascotPose = MascotPose.WALK,
            illustration = ExerciseIllustrationType.LUNGE,
            steps = listOf(
                "Place one foot forward and one back in a staggered stance.",
                "Lower straight down until both knees form comfortable right angles.",
                "Press upward cleanly and switch legs halfway."
            ),
            formTip = "Keep feet on parallel tracks rather than a tightrope.",
            safetyNote = "Avoid letting the back knee strike the floor.",
            synonyms = listOf("split squat", "static lunge"),
            tags = listOf("legs", "thighs", "stability", "paa"),
            poseSpec = POSE_LUNGE
        ),
        WellnessExercise(
            exerciseId = "lateral_lunge",
            name = "Side Step Squat",
            targetArea = "HIPS & LEGS",
            difficulty = "Beginner",
            isTimed = false,
            defaultValue = 10,
            timerSeconds = 40,
            estimatedCaloriesPerSet = 14,
            mascotPose = MascotPose.WALK,
            illustration = ExerciseIllustrationType.LUNGE,
            steps = listOf(
                "Stand upright with feet close together and hands clasped at chest.",
                "Step out laterally while keeping the trailing leg straight.",
                "Push off the bent leg to return upright and switch sides."
            ),
            formTip = "Keep both feet pointing straight forward.",
            safetyNote = "Step comfortably within your natural hip mobility.",
            synonyms = listOf("lateral lunge", "side lunge", "side squat"),
            tags = listOf("hips", "legs", "adductors", "balakang", "paa"),
            poseSpec = POSE_SUMO_SQUAT
        ),
        WellnessExercise(
            exerciseId = "wall_sit",
            name = "Isometric Wall Sit",
            targetArea = "THIGHS & ENDURANCE",
            difficulty = "Intermediate",
            isTimed = true,
            defaultValue = 35,
            estimatedCaloriesPerSet = 13,
            mascotPose = MascotPose.SPRINT,
            illustration = ExerciseIllustrationType.SQUAT,
            steps = listOf(
                "Lean upper back gently against a sturdy smooth wall or upright air sit.",
                "Slide down until thighs are comfortably angled and ankles sit below knees.",
                "Breathe steadily while holding legs engaged."
            ),
            formTip = "Press shoulders lightly back and avoid resting hands on knees.",
            safetyNote = "Slide higher if any pressure builds around the kneecap.",
            synonyms = listOf("wall sit", "isometric squat", "squat hold"),
            tags = listOf("legs", "quads", "endurance", "tuhod", "paa"),
            poseSpec = POSE_WALL_SIT
        ),
        WellnessExercise(
            exerciseId = "standing_calf_raise",
            name = "Controlled Calf Raise",
            targetArea = "LOWER LEGS",
            difficulty = "Beginner",
            isTimed = false,
            defaultValue = 15,
            timerSeconds = 35,
            estimatedCaloriesPerSet = 8,
            mascotPose = MascotPose.CHEER,
            illustration = ExerciseIllustrationType.CALF_RAISE,
            steps = listOf(
                "Stand upright with feet hip-width apart.",
                "Rise smoothly onto the balls of both feet.",
                "Hold one second at the peak and lower slowly."
            ),
            formTip = "Keep ankles aligned without rolling outward.",
            safetyNote = "Stand near a wall for light fingertip balance if needed.",
            synonyms = listOf("calf raise", "heel raise", "tiptoe raise"),
            tags = listOf("calves", "ankles", "lower legs", "binti", "sakong"),
            poseSpec = POSE_CALF_RAISE
        ),
        WellnessExercise(
            exerciseId = "single_leg_balance",
            name = "Single-Leg Stance",
            targetArea = "ANKLE & BALANCE",
            difficulty = "Beginner",
            isTimed = true,
            defaultValue = 30,
            estimatedCaloriesPerSet = 5,
            mascotPose = MascotPose.POINT,
            illustration = ExerciseIllustrationType.CALF_RAISE,
            steps = listOf(
                "Stand tall and shift weight steadily onto your left foot.",
                "Lift right knee gently to a comfortable low height.",
                "Hold steady focus for half the timer, then switch legs."
            ),
            formTip = "Fix your gaze on a quiet spot ahead to steady posture.",
            safetyNote = "Lower your raised toes to the floor anytime for balance.",
            synonyms = listOf("single leg balance", "one leg stand", "ankle stability"),
            tags = listOf("balance", "ankles", "posture", "tiil", "paa"),
            poseSpec = POSE_BALANCE
        ),
        WellnessExercise(
            exerciseId = "glute_bridge",
            name = "Glute Bridge Hold & Lift",
            targetArea = "POSTERIOR CHAIN",
            difficulty = "Beginner",
            isTimed = false,
            defaultValue = 12,
            timerSeconds = 40,
            estimatedCaloriesPerSet = 11,
            mascotPose = MascotPose.IDLE,
            illustration = ExerciseIllustrationType.BRIDGE,
            steps = listOf(
                "Lie on your back with knees bent and feet flat hip-width apart.",
                "Exhale and press through heels to lift hips in line with shoulders.",
                "Pause briefly at the top, then lower with control."
            ),
            formTip = "Avoid overarching the lower back at the top.",
            safetyNote = "Keep neck relaxed against the floor.",
            synonyms = listOf("glute bridge", "hip bridge", "hip lift"),
            tags = listOf("glutes", "lower back", "hips", "likod", "balakang"),
            poseSpec = POSE_BRIDGE
        ),
        WellnessExercise(
            exerciseId = "glute_bridge_march",
            name = "Slow Bridge March",
            targetArea = "GLUTES & LOWER BACK",
            difficulty = "Intermediate",
            isTimed = true,
            defaultValue = 35,
            estimatedCaloriesPerSet = 12,
            mascotPose = MascotPose.WALK,
            illustration = ExerciseIllustrationType.BRIDGE,
            steps = listOf(
                "Lift hips into a steady glute bridge position.",
                "Slowly lift one foot two inches off the mat without dropping hips.",
                "Lower gently and alternate legs smoothly."
            ),
            formTip = "Keep pelvis level from side to side throughout.",
            safetyNote = "Lower hips to reset if lower back feels tight.",
            synonyms = listOf("bridge march", "single leg bridge march", "marching bridge"),
            tags = listOf("glutes", "core", "lower back", "likod"),
            poseSpec = POSE_BRIDGE
        ),
        WellnessExercise(
            exerciseId = "good_morning_hinge",
            name = "Bodyweight Hip Hinge",
            targetArea = "HAMSTRINGS & BACK",
            difficulty = "Beginner",
            isTimed = false,
            defaultValue = 12,
            timerSeconds = 36,
            estimatedCaloriesPerSet = 9,
            mascotPose = MascotPose.THINK,
            illustration = ExerciseIllustrationType.SQUAT,
            steps = listOf(
                "Stand tall with knees softly unlocked and hands at hips.",
                "Hinge hips backward with a flat back until torso angles forty-five degrees.",
                "Drive hips forward to stand upright smoothly."
            ),
            formTip = "Think of closing a door behind you with your hips.",
            safetyNote = "Never round your lumbar spine during the fold.",
            synonyms = listOf("hip hinge", "good morning", "bodyweight good morning"),
            tags = listOf("hamstrings", "lower back", "posture", "likod", "hita"),
            poseSpec = POSE_HINGE
        ),
        WellnessExercise(
            exerciseId = "wall_push_up",
            name = "Wall Push-Up",
            targetArea = "UPPER BODY",
            difficulty = "Beginner",
            isTimed = false,
            defaultValue = 12,
            timerSeconds = 35,
            estimatedCaloriesPerSet = 9,
            mascotPose = MascotPose.SPRINT,
            illustration = ExerciseIllustrationType.PUSHUP,
            steps = listOf(
                "Place palms flat at chest height against a sturdy wall.",
                "Keep body in one straight line from crown to heels.",
                "Bend elbows cleanly toward ribs, then press back smoothly."
            ),
            formTip = "Keep shoulders relaxed down away from ears.",
            safetyNote = "Step closer to the wall if wrists or shoulders feel strained.",
            synonyms = listOf("wall push up", "wall pushup", "standing push up", "easy pushup"),
            tags = listOf("chest", "arms", "shoulders", "upper body", "dibdib", "braso"),
            poseSpec = POSE_WALL_PUSHUP
        ),
        WellnessExercise(
            exerciseId = "incline_push_up",
            name = "Incline Push-Up",
            targetArea = "UPPER BODY",
            difficulty = "Beginner",
            isTimed = false,
            defaultValue = 10,
            timerSeconds = 35,
            estimatedCaloriesPerSet = 12,
            mascotPose = MascotPose.SPRINT,
            illustration = ExerciseIllustrationType.PUSHUP,
            steps = listOf(
                "Place hands slightly wider than shoulders on a firm floor or elevated surface.",
                "Keep body aligned smoothly from head to heels.",
                "Bend elbows at forty-five degrees, then press back cleanly."
            ),
            formTip = "Brace your core gently before each repetition.",
            safetyNote = "Keep wrists neutral and avoid locking elbows.",
            synonyms = listOf("incline pushup", "incline push up", "modified pushup"),
            tags = listOf("chest", "arms", "upper body", "dibdib", "braso"),
            poseSpec = POSE_WALL_PUSHUP
        ),
        WellnessExercise(
            exerciseId = "knee_push_up",
            name = "Kneeling Push-Up",
            targetArea = "CHEST & ARMS",
            difficulty = "Beginner",
            isTimed = false,
            defaultValue = 10,
            timerSeconds = 35,
            estimatedCaloriesPerSet = 13,
            mascotPose = MascotPose.SPRINT,
            illustration = ExerciseIllustrationType.PUSHUP,
            steps = listOf(
                "Set hands beneath shoulders with knees resting on a mat or towel.",
                "Lower chest calmly toward the floor with elbows angled back.",
                "Press smoothly back to extended arms."
            ),
            formTip = "Maintain a straight line from shoulders to knees.",
            safetyNote = "Pad knees softly if practicing on a firm floor.",
            synonyms = listOf("knee pushup", "knee push up", "kneeling pushup"),
            tags = listOf("chest", "triceps", "arms", "dibdib", "braso"),
            poseSpec = POSE_PUSHUP
        ),
        WellnessExercise(
            exerciseId = "standard_push_up",
            name = "Bodyweight Push-Up",
            targetArea = "UPPER BODY",
            difficulty = "Intermediate",
            isTimed = false,
            defaultValue = 10,
            timerSeconds = 35,
            estimatedCaloriesPerSet = 16,
            mascotPose = MascotPose.SPRINT,
            illustration = ExerciseIllustrationType.PUSHUP,
            steps = listOf(
                "Start in a high plank with hands stacked beneath shoulders.",
                "Lower chest steadily toward the floor with elbows angled back.",
                "Press the floor away until arms extend without sagging hips."
            ),
            formTip = "Look slightly ahead of your fingertips to keep neck aligned.",
            safetyNote = "Lower to knees whenever form begins to dip.",
            synonyms = listOf("push up", "pushup", "pushups", "press up", "push-up"),
            tags = listOf("chest", "arms", "shoulders", "triceps", "dibdib", "braso"),
            poseSpec = POSE_PUSHUP
        ),
        WellnessExercise(
            exerciseId = "triceps_floor_press",
            name = "Close-Grip Knee Press",
            targetArea = "TRICEPS & ARMS",
            difficulty = "Intermediate",
            isTimed = false,
            defaultValue = 10,
            timerSeconds = 35,
            estimatedCaloriesPerSet = 12,
            mascotPose = MascotPose.SPRINT,
            illustration = ExerciseIllustrationType.PUSHUP,
            steps = listOf(
                "Set hands shoulder-width apart with elbows tucked close to ribs.",
                "Lower chest halfway with deliberate control.",
                "Press smoothly upward through the palms."
            ),
            formTip = "Keep elbows brushing calmly beside the torso.",
            safetyNote = "Switch to wall height if elbows feel tender.",
            synonyms = listOf("triceps pushup", "close grip pushup", "arm press", "triceps"),
            tags = listOf("arms", "triceps", "upper body", "braso"),
            poseSpec = POSE_PUSHUP
        ),
        WellnessExercise(
            exerciseId = "prone_ytw_raise",
            name = "Prone Y-T Posture Lift",
            targetArea = "UPPER BACK & SHOULDERS",
            difficulty = "Beginner",
            isTimed = true,
            defaultValue = 35,
            estimatedCaloriesPerSet = 8,
            mascotPose = MascotPose.CHEER,
            illustration = ExerciseIllustrationType.STRETCH,
            steps = listOf(
                "Stand tall with knees softly bent or lie face down gently.",
                "Raise arms out into a wide Y, squeeze shoulder blades, then move to a T.",
                "Lower smoothly with quiet neck posture."
            ),
            formTip = "Lead each lift with the shoulder blades rather than shrugging.",
            safetyNote = "Keep movements gentle if shoulders feel pinched.",
            synonyms = listOf("y t w", "shoulder raise", "posture raise", "upper back lift"),
            tags = listOf("shoulders", "posture", "upper back", "balikat", "abaga", "likod"),
            poseSpec = POSE_ARM_CIRCLES
        ),
        WellnessExercise(
            exerciseId = "scapular_wall_slides",
            name = "Posture Angel Reach",
            targetArea = "SHOULDERS & UPPER BACK",
            difficulty = "Beginner",
            isTimed = true,
            defaultValue = 35,
            estimatedCaloriesPerSet = 6,
            mascotPose = MascotPose.CHEER,
            illustration = ExerciseIllustrationType.STRETCH,
            steps = listOf(
                "Stand tall with elbows bent at ninety degrees and palms facing forward.",
                "Glide arms steadily overhead into a calm V shape.",
                "Draw elbows gently down toward ribs to activate mid-back muscles."
            ),
            formTip = "Keep lower ribs softly tucked rather than flaring outward.",
            safetyNote = "Stay below any overhead height that pinches the shoulder.",
            synonyms = listOf("wall slides", "wall angels", "shoulder angels", "posture slides"),
            tags = listOf("shoulders", "tight shoulders", "desk", "posture", "balikat", "abaga"),
            poseSpec = POSE_ARM_CIRCLES
        ),
        WellnessExercise(
            exerciseId = "forearm_plank",
            name = "Steady Forearm Plank",
            targetArea = "CORE STABILITY",
            difficulty = "Beginner",
            isTimed = true,
            defaultValue = 35,
            estimatedCaloriesPerSet = 12,
            mascotPose = MascotPose.SPRINT,
            illustration = ExerciseIllustrationType.PLANK,
            steps = listOf(
                "Rest forearms on the floor with elbows directly under shoulders.",
                "Extend legs back and form a straight line from crown to heels.",
                "Breathe calmly while holding abdominal tension."
            ),
            formTip = "Press forearms gently into the mat to keep shoulders broad.",
            safetyNote = "Rest immediately if lower back begins to sag.",
            synonyms = listOf("plank", "forearm plank", "elbow plank", "planking"),
            tags = listOf("core", "abs", "stability", "tiyan"),
            poseSpec = POSE_PLANK
        ),
        WellnessExercise(
            exerciseId = "high_plank_hold",
            name = "High Plank Hold",
            targetArea = "CORE & SHOULDERS",
            difficulty = "Beginner",
            isTimed = true,
            defaultValue = 35,
            estimatedCaloriesPerSet = 12,
            mascotPose = MascotPose.SPRINT,
            illustration = ExerciseIllustrationType.PLANK,
            steps = listOf(
                "Place palms flat under shoulders and step feet hip-width apart.",
                "Press lightly away from the floor to keep upper back active.",
                "Hold steady alignment with calm nasal breathing."
            ),
            formTip = "Keep heels reaching back gently so calves stay lengthened.",
            safetyNote = "Lower knees cleanly if wrists fatigue.",
            synonyms = listOf("high plank", "straight arm plank", "plank hold"),
            tags = listOf("core", "abs", "shoulders", "tiyan"),
            poseSpec = POSE_PLANK
        ),
        WellnessExercise(
            exerciseId = "dead_bug",
            name = "Slow Dead Bug",
            targetArea = "CORE STABILITY",
            difficulty = "Beginner",
            isTimed = true,
            defaultValue = 40,
            estimatedCaloriesPerSet = 10,
            mascotPose = MascotPose.WALK,
            illustration = ExerciseIllustrationType.BRIDGE,
            steps = listOf(
                "Lie supine with arms reaching straight up and knees bent over hips.",
                "Exhale and slowly extend opposite arm and leg toward the floor.",
                "Return smoothly and alternate sides."
            ),
            formTip = "Keep lower back resting lightly on the mat throughout.",
            safetyNote = "Shorten leg extension range if back lifts.",
            synonyms = listOf("dead bug", "deadbug", "opposite arm leg"),
            tags = listOf("core", "lower back safe", "abs", "tiyan", "likod"),
            poseSpec = POSE_DEAD_BUG
        ),
        WellnessExercise(
            exerciseId = "bird_dog",
            name = "Quadruped Bird-Dog",
            targetArea = "POSTURE & CORE",
            difficulty = "Beginner",
            isTimed = true,
            defaultValue = 40,
            estimatedCaloriesPerSet = 10,
            mascotPose = MascotPose.POINT,
            illustration = ExerciseIllustrationType.PLANK,
            steps = listOf(
                "Begin on hands and knees with wrists under shoulders.",
                "Reach right arm forward and left leg back to hip height.",
                "Pause cleanly for two breaths, then switch sides."
            ),
            formTip = "Keep hips level as though balancing a cup on your back.",
            safetyNote = "Place a folded towel under knees for comfort.",
            synonyms = listOf("bird dog", "birddog", "quadruped reach"),
            tags = listOf("core", "lower back", "spine", "balance", "likod", "tiyan"),
            poseSpec = POSE_BIRD_DOG
        ),
        WellnessExercise(
            exerciseId = "side_plank_hold",
            name = "Modified Side Plank",
            targetArea = "OBLIQUES & HIPS",
            difficulty = "Intermediate",
            isTimed = true,
            defaultValue = 30,
            estimatedCaloriesPerSet = 10,
            mascotPose = MascotPose.POINT,
            illustration = ExerciseIllustrationType.PLANK,
            steps = listOf(
                "Lie on one side with forearm grounded beneath your shoulder.",
                "Bend bottom knee or stack feet and lift hips smoothly.",
                "Hold steady alignment before switching sides halfway."
            ),
            formTip = "Keep chest open rather than collapsing forward.",
            safetyNote = "Support with the bottom knee if shoulder fatigues.",
            synonyms = listOf("side plank", "oblique plank", "modified side plank"),
            tags = listOf("core", "obliques", "hips", "tiyan"),
            poseSpec = POSE_SIDE_PLANK
        ),
        WellnessExercise(
            exerciseId = "shoulder_taps",
            name = "Plank Shoulder Taps",
            targetArea = "CORE & SHOULDERS",
            difficulty = "Intermediate",
            isTimed = false,
            defaultValue = 12,
            timerSeconds = 35,
            estimatedCaloriesPerSet = 14,
            mascotPose = MascotPose.SPRINT,
            illustration = ExerciseIllustrationType.PLANK,
            steps = listOf(
                "Assume a strong high plank with feet slightly wider than hips.",
                "Slowly lift one hand to tap the opposite shoulder without swaying.",
                "Alternate sides with quiet, deliberate control."
            ),
            formTip = "Wider foot placement improves anti-rotation stability.",
            safetyNote = "Drop to knees if hips rotate noticeably.",
            synonyms = listOf("shoulder taps", "plank taps", "plank shoulder tap"),
            tags = listOf("core", "shoulders", "stability", "tiyan", "balikat"),
            poseSpec = POSE_PLANK
        ),
        WellnessExercise(
            exerciseId = "hollow_tuck",
            name = "Seated Knee Tuck Hold",
            targetArea = "CORE STABILITY",
            difficulty = "Beginner",
            isTimed = true,
            defaultValue = 30,
            estimatedCaloriesPerSet = 11,
            mascotPose = MascotPose.THINK,
            illustration = ExerciseIllustrationType.BRIDGE,
            steps = listOf(
                "Sit tall with knees bent and lightly support beside hips.",
                "Lean back slightly while keeping spine long and lift shins parallel.",
                "Hold steady breaths without rounding shoulders."
            ),
            formTip = "Draw navel gently toward the spine.",
            safetyNote = "Keep heels resting lightly down if hip flexors tighten.",
            synonyms = listOf("boat hold", "hollow hold", "knee tuck hold", "seated core"),
            tags = listOf("core", "abs", "tiyan"),
            poseSpec = POSE_DEAD_BUG
        ),
        WellnessExercise(
            exerciseId = "supine_march",
            name = "Floor Core March",
            targetArea = "GENTLE CORE",
            difficulty = "Beginner",
            isTimed = true,
            defaultValue = 35,
            estimatedCaloriesPerSet = 9,
            mascotPose = MascotPose.WALK,
            illustration = ExerciseIllustrationType.BRIDGE,
            steps = listOf(
                "Lie supine with knees bent and feet flat on the floor.",
                "Gently lift one knee above your hip, then lower and alternate.",
                "Keep abdominal wall steady throughout."
            ),
            formTip = "Move smoothly on slow exhales without lifting the lower back.",
            safetyNote = "Ideal if standing exercises feel heavy on joints.",
            synonyms = listOf("supine march", "toe taps", "lying march", "gentle abs"),
            tags = listOf("core", "abs", "lower back safe", "tiyan"),
            poseSpec = POSE_DEAD_BUG
        ),
        WellnessExercise(
            exerciseId = "superman_hold",
            name = "Prone Back Extension",
            targetArea = "UPPER & LOWER BACK",
            difficulty = "Beginner",
            isTimed = true,
            defaultValue = 30,
            estimatedCaloriesPerSet = 9,
            mascotPose = MascotPose.CHEER,
            illustration = ExerciseIllustrationType.BRIDGE,
            steps = listOf(
                "Lie face down with arms extended softly overhead.",
                "Lift chest and legs slightly off the mat in a gentle arc.",
                "Hold calmly for two seconds and lower with control."
            ),
            formTip = "Keep gaze downward toward the mat.",
            safetyNote = "Lift only a few centimeters; avoid straining the neck.",
            synonyms = listOf("superman", "back extension", "prone extension", "swimmers"),
            tags = listOf("back", "posture", "lower back", "likod"),
            poseSpec = POSE_BIRD_DOG
        ),
        WellnessExercise(
            exerciseId = "high_knee_march",
            name = "Brisk Standing March",
            targetArea = "CARDIO WARM-UP",
            difficulty = "Beginner",
            isTimed = true,
            defaultValue = 45,
            estimatedCaloriesPerSet = 15,
            mascotPose = MascotPose.WALK,
            illustration = ExerciseIllustrationType.MARCH,
            steps = listOf(
                "Stand tall with relaxed shoulders.",
                "Lift alternating knees toward waist height while swinging opposite arms.",
                "Maintain a steady, rhythmic cadence."
            ),
            formTip = "Land softly on the balls of your feet.",
            safetyNote = "Keep steps low and controlled on hard floors.",
            synonyms = listOf("march", "marching in place", "high knee march", "no jumping cardio", "low impact cardio"),
            tags = listOf("cardio", "no jumping", "warm up", "pawis", "walang talon", "walay lukso"),
            poseSpec = POSE_MARCH
        ),
        WellnessExercise(
            exerciseId = "step_jacks",
            name = "Low-Impact Step Jacks",
            targetArea = "FULL BODY CARDIO",
            difficulty = "Beginner",
            isTimed = true,
            defaultValue = 40,
            estimatedCaloriesPerSet = 14,
            mascotPose = MascotPose.CHEER,
            illustration = ExerciseIllustrationType.MARCH,
            steps = listOf(
                "Start with feet together and arms resting at your sides.",
                "Step one foot out laterally while raising arms overhead.",
                "Return to center and alternate sides cleanly."
            ),
            formTip = "Keep shoulders away from ears at the top of the reach.",
            safetyNote = "Reduce arm height if shoulders feel tight.",
            synonyms = listOf("step jacks", "no jump jacks", "low impact jumping jacks", "cardio no jumping"),
            tags = listOf("cardio", "no jumping", "full body", "walang talon", "walay lukso"),
            poseSpec = POSE_STEP_JACK
        ),
        WellnessExercise(
            exerciseId = "shadow_jab_cross",
            name = "Standing Jab-Cross Pace",
            targetArea = "CARDIO & ARMS",
            difficulty = "Beginner",
            isTimed = true,
            defaultValue = 40,
            estimatedCaloriesPerSet = 16,
            mascotPose = MascotPose.SPRINT,
            illustration = ExerciseIllustrationType.MARCH,
            steps = listOf(
                "Stand in an athletic staggered stance with hands guarding near chin.",
                "Extend alternating straight punches smoothly forward without snapping elbows.",
                "Pivot torso gently with steady breathing."
            ),
            formTip = "Maintain soft knees and retract each punch cleanly.",
            safetyNote = "Avoid locking your elbow joints at full extension.",
            synonyms = listOf("shadow boxing", "jab cross", "boxing cardio", "standing cardio"),
            tags = listOf("cardio", "no jumping", "arms", "shoulders", "pawis"),
            poseSpec = POSE_SHADOW_BOX
        ),
        WellnessExercise(
            exerciseId = "standing_oblique_march",
            name = "Standing Knee-to-Elbow Step",
            targetArea = "CARDIO & WAIST",
            difficulty = "Beginner",
            isTimed = true,
            defaultValue = 40,
            estimatedCaloriesPerSet = 14,
            mascotPose = MascotPose.WALK,
            illustration = ExerciseIllustrationType.MARCH,
            steps = listOf(
                "Stand tall with hands resting lightly behind ears or in front.",
                "Lift right knee toward opposite elbow while keeping spine long.",
                "Lower gently and alternate at an even, low-impact rhythm."
            ),
            formTip = "Bring knee upward rather than folding your neck down.",
            safetyNote = "Keep movements smooth and jump-free.",
            synonyms = listOf("cross body march", "standing crunch", "knee to elbow"),
            tags = listOf("cardio", "core", "no jumping", "tiyan"),
            poseSpec = POSE_MARCH
        ),
        WellnessExercise(
            exerciseId = "slow_mountain_climber",
            name = "Slow Plank Knee Drive",
            targetArea = "CARDIO & CORE",
            difficulty = "Intermediate",
            isTimed = true,
            defaultValue = 35,
            estimatedCaloriesPerSet = 16,
            mascotPose = MascotPose.SPRINT,
            illustration = ExerciseIllustrationType.PLANK,
            steps = listOf(
                "Hold a steady high plank with hands stacked under shoulders.",
                "Draw one knee quietly toward your chest, then return the foot.",
                "Alternate slowly without bouncing your hips."
            ),
            formTip = "Keep gaze forward and shoulders quiet over wrists.",
            safetyNote = "Elevate hands on a sturdy edge if wrists prefer less load.",
            synonyms = listOf("slow mountain climber", "mountain climbers", "plank knee drive"),
            tags = listOf("cardio", "core", "no jumping", "tiyan"),
            poseSpec = POSE_PLANK
        ),
        WellnessExercise(
            exerciseId = "arm_circles",
            name = "Posture Arm Circles",
            targetArea = "SHOULDER MOBILITY",
            difficulty = "Beginner",
            isTimed = true,
            defaultValue = 30,
            estimatedCaloriesPerSet = 7,
            mascotPose = MascotPose.WAVE,
            illustration = ExerciseIllustrationType.STRETCH,
            steps = listOf(
                "Stand tall with arms extended out to shoulder height.",
                "Draw smooth, controlled circles forward for half the interval.",
                "Reverse direction for the remaining seconds."
            ),
            formTip = "Keep ribs stacked cleanly over hips.",
            safetyNote = "Keep circles small and pain-free.",
            synonyms = listOf("arm circles", "shoulder circles", "tight shoulders", "shoulder relief"),
            tags = listOf("shoulders", "desk stretch", "mobility", "balikat", "abaga"),
            poseSpec = POSE_ARM_CIRCLES
        ),
        WellnessExercise(
            exerciseId = "thoracic_opener",
            name = "Standing Chest Opener",
            targetArea = "POSTURE & MOBILITY",
            difficulty = "Beginner",
            isTimed = true,
            defaultValue = 35,
            estimatedCaloriesPerSet = 5,
            mascotPose = MascotPose.SHRUG,
            illustration = ExerciseIllustrationType.STRETCH,
            steps = listOf(
                "Stand upright and clasp hands loosely behind your lower back.",
                "Gently draw shoulder blades together to open the collarbones.",
                "Breathe deeply into the upper chest."
            ),
            formTip = "Keep chin level rather than jutting forward.",
            safetyNote = "Release hands if any shoulder pinch occurs.",
            synonyms = listOf("chest opener", "chest stretch", "desk stretch", "posture opener", "tight shoulders"),
            tags = listOf("chest", "shoulders", "desk", "study break", "balikat", "abaga", "dibdib"),
            poseSpec = POSE_CHEST_OPENER
        ),
        WellnessExercise(
            exerciseId = "cat_cow",
            name = "Spinal Cat-Cow Flow",
            targetArea = "SPINE MOBILITY",
            difficulty = "Beginner",
            isTimed = true,
            defaultValue = 40,
            estimatedCaloriesPerSet = 6,
            mascotPose = MascotPose.IDLE,
            illustration = ExerciseIllustrationType.STRETCH,
            steps = listOf(
                "Begin on hands and knees with neutral spine.",
                "Inhale while softening belly and lifting gaze gently.",
                "Exhale while rounding upper back toward the ceiling."
            ),
            formTip = "Move smoothly in rhythm with slow nasal breaths.",
            safetyNote = "Keep elbow joints soft.",
            synonyms = listOf("cat cow", "cat-cow", "lower back relief", "back stretch", "spine flow"),
            tags = listOf("lower back", "spine", "back relief", "sakit likod", "likod", "buko"),
            poseSpec = POSE_CAT_COW
        ),
        WellnessExercise(
            exerciseId = "childs_pose_reach",
            name = "Restorative Child's Reach",
            targetArea = "RECOVERY & BACK",
            difficulty = "Beginner",
            isTimed = true,
            defaultValue = 40,
            estimatedCaloriesPerSet = 4,
            mascotPose = MascotPose.IDLE,
            illustration = ExerciseIllustrationType.STRETCH,
            steps = listOf(
                "Kneel comfortably with big toes touching and knees slightly wide.",
                "Sit hips back toward heels and walk hands softly forward.",
                "Rest forehead lightly and lengthen each exhale."
            ),
            formTip = "Relax jaw and shoulders completely.",
            safetyNote = "Place a cushion behind knees if deep flexion feels tight.",
            synonyms = listOf("child pose", "child's pose", "lower back stretch", "back relaxation"),
            tags = listOf("lower back", "recovery", "stretch", "likod", "hinga"),
            poseSpec = POSE_CHILDS_REACH
        ),
        WellnessExercise(
            exerciseId = "seated_spinal_twist",
            name = "Seated Desk Twist",
            targetArea = "BACK & POSTURE",
            difficulty = "Beginner",
            isTimed = true,
            defaultValue = 35,
            estimatedCaloriesPerSet = 5,
            mascotPose = MascotPose.WAVE,
            illustration = ExerciseIllustrationType.STRETCH,
            steps = listOf(
                "Sit tall with both feet planted firmly on the floor.",
                "Rotate torso gently to one side, resting hand on outer thigh.",
                "Hold three slow breaths and switch sides."
            ),
            formTip = "Lengthen crown upward before rotating.",
            safetyNote = "Twist only within a comfortable range.",
            synonyms = listOf("desk twist", "seated twist", "desk stretch", "back twist"),
            tags = listOf("desk stretch", "lower back", "study break", "likod"),
            poseSpec = POSE_SPINAL_TWIST
        ),
        WellnessExercise(
            exerciseId = "neck_side_release",
            name = "Gentle Neck Release",
            targetArea = "STUDY BREAK RELIEF",
            difficulty = "Beginner",
            isTimed = true,
            defaultValue = 30,
            estimatedCaloriesPerSet = 4,
            mascotPose = MascotPose.THINK,
            illustration = ExerciseIllustrationType.BREATH,
            steps = listOf(
                "Sit or stand tall with both shoulders relaxed downward.",
                "Tilt right ear gently toward right shoulder for fifteen seconds.",
                "Return through center and switch to the left side."
            ),
            formTip = "Avoid pulling on the head; let gravity do the work.",
            safetyNote = "Keep movements slow and skip if dizzy.",
            synonyms = listOf("neck stretch", "neck release", "stiff neck", "desk neck"),
            tags = listOf("neck", "tight shoulders", "desk stretch", "leeg", "liog", "balikat"),
            poseSpec = POSE_NECK_RELEASE
        ),
        WellnessExercise(
            exerciseId = "standing_side_reach",
            name = "Overhead Side Reach",
            targetArea = "SIDE BODY & RIBS",
            difficulty = "Beginner",
            isTimed = true,
            defaultValue = 35,
            estimatedCaloriesPerSet = 5,
            mascotPose = MascotPose.WAVE,
            illustration = ExerciseIllustrationType.STRETCH,
            steps = listOf(
                "Stand with feet hip-width apart and knees soft.",
                "Inhale and reach your right arm smoothly overhead to curve slightly left.",
                "Return tall and repeat cleanly on the opposite side."
            ),
            formTip = "Keep both heels grounded evenly on the floor.",
            safetyNote = "Bend softly rather than compressing your lower back.",
            synonyms = listOf("side stretch", "side bend", "overhead reach", "rib stretch"),
            tags = listOf("desk stretch", "shoulders", "side body", "balikat", "likod"),
            poseSpec = POSE_OVERHEAD_REACH
        ),
        WellnessExercise(
            exerciseId = "wrist_forearm_release",
            name = "Typing Wrist Release",
            targetArea = "WRISTS & FOREARMS",
            difficulty = "Beginner",
            isTimed = true,
            defaultValue = 30,
            estimatedCaloriesPerSet = 3,
            mascotPose = MascotPose.WAVE,
            illustration = ExerciseIllustrationType.STRETCH,
            steps = listOf(
                "Extend one arm forward at shoulder height with palm facing away.",
                "Gently draw fingers back with the opposite hand for a mild forearm stretch.",
                "Circle both wrists slowly and switch arms."
            ),
            formTip = "Keep shoulders dropped down away from the ears.",
            safetyNote = "Never force fingers past a gentle stretch sensation.",
            synonyms = listOf("wrist stretch", "forearm stretch", "typing stretch", "hand stretch"),
            tags = listOf("desk stretch", "study break", "wrists", "kamay", "kamot"),
            poseSpec = POSE_WRIST_STRETCH
        ),
        WellnessExercise(
            exerciseId = "box_breathing",
            name = "Four-Count Box Breathing",
            targetArea = "CALM & FOCUS",
            difficulty = "Beginner",
            isTimed = true,
            defaultValue = 48,
            estimatedCaloriesPerSet = 3,
            mascotPose = MascotPose.IDLE,
            illustration = ExerciseIllustrationType.BREATH,
            steps = listOf(
                "Sit comfortably with upright posture and relaxed hands.",
                "Inhale smoothly for four seconds and hold gently for four.",
                "Exhale steadily for four seconds and pause for four."
            ),
            formTip = "Let your shoulders remain quiet during each inhale.",
            safetyNote = "Return to natural breathing if lightheaded.",
            synonyms = listOf("box breathing", "breathing exercise", "calm breath", "relaxation"),
            tags = listOf("breathing", "calm", "stress", "focus", "hinga", "ginhawa"),
            poseSpec = POSE_BREATH
        ),
        WellnessExercise(
            exerciseId = "shoulder_drop_exhale",
            name = "Shoulder Drop Exhale",
            targetArea = "NECK & RECOVERY",
            difficulty = "Beginner",
            isTimed = true,
            defaultValue = 36,
            estimatedCaloriesPerSet = 3,
            mascotPose = MascotPose.SHRUG,
            illustration = ExerciseIllustrationType.BREATH,
            steps = listOf(
                "Sit upright with jaw unclenched and palms resting open.",
                "Inhale gently while lifting shoulders slightly toward ears.",
                "Exhale long and let shoulders melt downward completely."
            ),
            formTip = "Make the exhale slightly longer than the inhale.",
            safetyNote = "Keep lifts gentle if upper traps feel sore.",
            synonyms = listOf("shoulder shrug release", "stress release", "calm shoulders", "relax"),
            tags = listOf("tight shoulders", "breathing", "calm", "balikat", "abaga", "hinga"),
            poseSpec = POSE_BREATH
        )
    )

    val byId: Map<String, WellnessExercise> = exercises.associateBy { it.exerciseId }

    fun catalogPromptSummary(): String = exercises.joinToString("\n") {
        "${it.exerciseId} | ${it.name} | ${it.targetArea} | ${it.difficulty} | " +
            "${if (it.isTimed) "${it.defaultValue}s" else "${it.defaultValue} reps"} | ${it.synonyms.take(2).joinToString(", ")}"
    }

    fun followUpSuggestionsFor(exercise: WellnessExercise): List<String> {
        return when {
            "LOWER" in exercise.targetArea || "LEGS" in exercise.targetArea ->
                listOf("Core stability", "Gentle calf stretch", "Calm breathing")
            "CORE" in exercise.targetArea || "OBLIQUES" in exercise.targetArea ->
                listOf("Lower back relief", "Cardio, no jumping", "Legs")
            "CARDIO" in exercise.targetArea ->
                listOf("Calm breathing", "Desk stretch", "Core stability")
            "BACK" in exercise.targetArea || "SPINE" in exercise.targetArea ->
                listOf("Tight shoulders", "Core stability", "Desk stretch")
            else ->
                listOf("Lower back relief", "Legs", "Cardio, no jumping")
        }
    }

    fun findDirectMatch(rawQuery: String): WellnessExercise? {
        val clean = normalize(rawQuery)
        if (clean.isBlank()) return null

        // 1. Exact ID or exact name or exact synonym
        exercises.firstOrNull {
            normalize(it.exerciseId.replace("_", " ")) == clean ||
                normalize(it.name) == clean ||
                it.synonyms.any { syn -> normalize(syn) == clean }
        }?.let { return it }

        val queryTokens = clean.split(" ").filter { it.length >= 2 }
        if (queryTokens.isEmpty()) return null

        // Check if caller explicitly asks for no jumping
        val wantsNoJump = "no jump" in clean || "low impact" in clean || "walang talon" in clean || "walay lukso" in clean

        // 2. Scored match across synonyms, tags, name, targetArea (with typo tolerance <= 2 for >=5-char words)
        var bestExercise: WellnessExercise? = null
        var bestScore = 0

        for (ex in exercises) {
            if (!SafetyAndEquipmentFilter.isSafeEquipmentFree(ex, clean)) continue
            var score = 0
            val exName = normalize(ex.name)
            val exTarget = normalize(ex.targetArea)

            if (clean in exName || exName in clean) score += 25
            for (syn in ex.synonyms.map(::normalize)) {
                if (clean in syn || syn in clean) score += 20
                if (queryTokens.any { token -> token == syn || (token.length >= 5 && levenshtein(token, syn) <= 2) }) {
                    score += 18
                }
            }
            for (tag in ex.tags.map(::normalize)) {
                if (clean == tag || tag in clean) score += 12
                for (token in queryTokens) {
                    if (token == tag) score += 10
                    else if (token.length >= 5 && tag.length >= 5 && levenshtein(token, tag) <= 2) score += 7
                }
            }
            for (token in queryTokens) {
                if (token in exName.split(" ")) score += 8
                if (token in exTarget.split(" ")) score += 5
            }
            if (wantsNoJump && "no jumping" in ex.tags) score += 12

            if (score > bestScore) {
                bestScore = score
                bestExercise = ex
            }
        }

        // Only return a direct catalog hit if confidence is genuinely strong (>= 12 points)
        return if (bestScore >= 12) bestExercise else null
    }

    fun looksLikeExerciseRequest(rawPrompt: String): Boolean {
        val clean = normalize(rawPrompt)
        if (clean.isBlank()) return false

        val exerciseSignals = listOf(
            "exercise", "workout", "stretch", "stretching", "mobility", "posture",
            "cardio", "squat", "squats", "lunge", "plank", "pushup", "push up",
            "bridge", "calf", "warm up", "warmup", "cool down", "cooldown",
            "tight shoulder", "tight shoulders", "lower back", "back pain", "back relief",
            "neck pain", "stiff neck", "desk stretch", "breathing exercise", "box breathing",
            "sentadilla", "tuhod", "likod", "balikat", "abaga", "liog", "leeg",
            "pawis", "walang talon", "walay lukso", "ehersisyo", "pampapawis"
        )
        if (exerciseSignals.any { it in clean }) return true
        return findDirectMatch(rawPrompt) != null
    }

    private fun normalize(text: String): String =
        text.lowercase()
            .replace("[^a-z0-9\\s-]".toRegex(), " ")
            .replace('-', ' ')
            .replace("\\s+".toRegex(), " ")
            .trim()

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..b.length) {
                val cur = dp[j]
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[j] = min(min(dp[j] + 1, dp[j - 1] + 1), prev + cost)
                prev = cur
            }
        }
        return dp[b.length]
    }
}
