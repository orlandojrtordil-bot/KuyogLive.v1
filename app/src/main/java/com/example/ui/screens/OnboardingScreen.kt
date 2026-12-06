package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.KuyogCard
import com.example.ui.components.OverlineLabel
import com.example.ui.components.PillPrimaryButton
import com.example.ui.components.PillSecondaryButton
import com.example.ui.mascot.MascotCanvas
import com.example.ui.mascot.MascotExpression
import com.example.ui.mascot.MascotKind
import com.example.ui.mascot.MascotPose
import com.example.ui.theme.LocalKuyogColors
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    initialMascot: MascotKind,
    reduceMotion: Boolean,
    onFinish: (MascotKind) -> Unit
) {
    val ext = LocalKuyogColors.current
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()
    var chosenMascot by remember(initialMascot) { mutableStateOf(initialMascot) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("onboarding_screen"),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Skip row
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            OverlineLabel(text = "STEP ${pagerState.currentPage + 1} OF 3")
            TextButton(
                onClick = { onFinish(chosenMascot) },
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("onboarding_skip")
            ) {
                Text("Skip", style = MaterialTheme.typography.labelLarge)
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
        ) { page ->
            when (page) {
                0 -> OnboardingSlide(
                    overline = "CALM COMPANION",
                    headline = "Your Wellness, Exploration & Food Space",
                    subtitle = "Stay centered with guided equipment-free movement routines, local exploration, and quiet daily check-ins.",
                    mascot = MascotKind.KUYO,
                    expression = MascotExpression.HAPPY,
                    pose = MascotPose.WAVE,
                    reduceMotion = reduceMotion
                )
                1 -> OnboardingSlide(
                    overline = "MULTIMODAL ASSISTANCE",
                    headline = "Move, Scan & Explore Nearby",
                    subtitle = "Discover nearby local places, scan ingredients for recipes, track routines, and chat with your companion.",
                    mascot = MascotKind.YOGI,
                    expression = MascotExpression.STARRY,
                    pose = MascotPose.POINT,
                    reduceMotion = reduceMotion
                )
                else -> Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OverlineLabel(text = "COMPANION SELECTION")
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Select Your Companion",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Your chosen companion appears on Home and guides your sessions. You can switch later in Settings.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(20.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MascotChoiceCard(
                            kind = MascotKind.KUYO,
                            roleLabel = "Equinox Voice",
                            selected = chosenMascot == MascotKind.KUYO,
                            reduceMotion = reduceMotion,
                            onSelect = { chosenMascot = MascotKind.KUYO },
                            modifier = Modifier.weight(1f)
                        )
                        MascotChoiceCard(
                            kind = MascotKind.YOGI,
                            roleLabel = "Eris Voice",
                            selected = chosenMascot == MascotKind.YOGI,
                            reduceMotion = reduceMotion,
                            onSelect = { chosenMascot = MascotKind.YOGI },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // Step dots + Back / Next / Get Started controls
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(3) { idx ->
                    val active = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(if (active) 24.dp else 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) MaterialTheme.colorScheme.primary
                                else ext.cardBorder
                            )
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (pagerState.currentPage > 0) {
                    PillSecondaryButton(
                        text = "Back",
                        onClick = {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "onboarding_back"
                    )
                }
                val isLast = pagerState.currentPage == 2
                PillPrimaryButton(
                    text = if (isLast) "Get started" else "Next",
                    onClick = {
                        if (isLast) onFinish(chosenMascot)
                        else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    },
                    modifier = Modifier.weight(1f),
                    testTag = if (isLast) "onboarding_get_started" else "onboarding_next"
                )
            }
        }
    }
}

@Composable
private fun OnboardingSlide(
    overline: String,
    headline: String,
    subtitle: String,
    mascot: MascotKind,
    expression: MascotExpression,
    pose: MascotPose,
    reduceMotion: Boolean
) {
    val ext = LocalKuyogColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ext.stageBackground,
            shadowElevation = 2.dp,
            border = BorderStroke(1.dp, ext.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 28.dp)
            ) {
                MascotCanvas(
                    kind = mascot,
                    expression = expression,
                    pose = pose,
                    reduceMotion = reduceMotion,
                    size = 180.dp
                )
            }
        }
        Spacer(Modifier.height(22.dp))
        OverlineLabel(text = overline)
        Spacer(Modifier.height(8.dp))
        Text(
            text = headline,
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MascotChoiceCard(
    kind: MascotKind,
    roleLabel: String,
    selected: Boolean,
    reduceMotion: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalKuyogColors.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else ext.stageBackground,
        shadowElevation = if (selected) 4.dp else 1.dp,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else ext.cardBorder
        ),
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onSelect)
            .testTag("select_mascot_${kind.name.lowercase()}")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(14.dp)
        ) {
            MascotCanvas(
                kind = kind,
                expression = if (selected) MascotExpression.JOY else MascotExpression.HAPPY,
                pose = if (selected) MascotPose.WAVE else MascotPose.IDLE,
                reduceMotion = reduceMotion,
                size = 122.dp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = kind.displayName,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = roleLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
