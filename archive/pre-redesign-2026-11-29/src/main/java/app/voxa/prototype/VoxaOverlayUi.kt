package app.voxa.prototype

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

private val DockDark = Color(0xEC131419)
private val DockBorder = Color(0xFF2B2E3A)
private val SkyBento = Color(0xFFC8E3FF)
private val ButterBento = Color(0xFFF6E28A)
private val PurePill = Color(0xFFFFFFFF)
private val CoralBadgeBg = Color(0xFFFBE1E1)
private val CoralBadgeInk = Color(0xFFB34444)

private val Ink = Color(0xFF11131A)
private val Muted = Color(0xFF535D6E)
private val LightInk = Color(0xFFF6F9FF)
private val LightMuted = Color(0xFF9AA8BD)
private val WaterInk = Color(0xFF1274D0)

private val OrbGradient = Brush.linearGradient(
    listOf(Color(0xFF6AD6FF), Color(0xFF1C8CEB), Color(0xFF0B56A8))
)

/**
 * Pure UI root for Voxa's card-free, playful orbital overlay around the living water orb.
 * Independent of [MockAssistantEngine]; consumes [AssistantUiState] and emits [UserAction].
 */
@Composable
fun VoxaOverlayRoot(
    state: AssistantUiState,
    blurSupported: Boolean,
    onAction: (UserAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val phase = state.phase
    val animEnabled = ValueAnimator.areAnimatorsEnabled()

    // No outer card or box wrapper — components float directly on screen around the orb.
    Box(
        modifier = modifier
            .widthIn(max = 396.dp)
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedVisibility(
                visible = phase is AssistantPhase.Presenting && state.cardExpanded,
                enter = scaleIn(
                    initialScale = if (animEnabled) 0.86f else 1f,
                    animationSpec = if (animEnabled) {
                        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
                    } else {
                        tween(0)
                    }
                ) + fadeIn(tween(if (animEnabled) 180 else 0)),
                exit = scaleOut(
                    targetScale = if (animEnabled) 0.88f else 1f,
                    animationSpec = tween(if (animEnabled) 140 else 0)
                ) + fadeOut(tween(if (animEnabled) 120 else 0))
            ) {
                if (phase is AssistantPhase.Presenting) {
                    OrbitalSurroundingCluster(
                        payload = phase.payload,
                        activeSample = state.activeSample,
                        lastFollowUpLabel = state.lastFollowUpLabel,
                        animEnabled = animEnabled,
                        onAction = onAction
                    )
                }
            }

            if (phase is AssistantPhase.Listening || phase is AssistantPhase.Thinking || phase is AssistantPhase.Speaking) {
                // Keep the center of the screen completely clear for the water droplet, full-screen ripple, and center orb.
                Spacer(Modifier.height(250.dp))
            }

            if (phase is AssistantPhase.Thinking) {
                PlayfulPopIn(0, animEnabled) {
                    FloatingDarkBubble {
                        ThinkingCardBody(phase = phase, animEnabled = animEnabled, onAction = onAction)
                    }
                }
            }

            if (phase is AssistantPhase.Speaking) {
                PlayfulPopIn(0, animEnabled) {
                    FloatingDarkBubble {
                        SpeakingCardBody(phase = phase)
                    }
                }
            }

            if (phase is AssistantPhase.Error) {
                PlayfulPopIn(0, animEnabled) {
                    FloatingDarkBubble {
                        ErrorCardBody(error = phase.error, onAction = onAction)
                    }
                }
            }

            if (phase is AssistantPhase.Fallback && state.cardExpanded) {
                PlayfulPopIn(0, animEnabled) {
                    FallbackOrbitalBody(payload = phase.payload, onAction = onAction)
                }
            }

            if (!(phase is AssistantPhase.Presenting && state.cardExpanded)) {
                FloatingDarkBubble {
                    CapsuleBar(state = state, animEnabled = animEnabled, onAction = onAction)
                }
            }

            if (phase is AssistantPhase.Listening) {
                ListeningActionRow(onAction = onAction)
            }
        }
    }
}

@Composable
private fun FloatingDarkBubble(content: @Composable () -> Unit) {
    Surface(
        color = DockDark,
        shape = RoundedCornerShape(28.dp),
        shadowElevation = 14.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, DockBorder, RoundedCornerShape(28.dp))
    ) {
        content()
    }
}

@Composable
private fun PlayfulPopIn(
    delayMs: Int,
    animEnabled: Boolean,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(!animEnabled) }
    LaunchedEffect(animEnabled) {
        if (!animEnabled) {
            visible = true
        } else {
            if (delayMs > 0) kotlinx.coroutines.delay(delayMs.toLong())
            visible = true
        }
    }
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.78f,
        animationSpec = if (animEnabled) {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
        } else {
            tween(0)
        },
        label = "playful pop scale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(if (animEnabled) 180 else 0),
        label = "playful pop alpha"
    )
    Box(Modifier.scale(scale)) {
        androidx.compose.ui.layout.Layout(content = content) { measurables, constraints ->
            val placeables = measurables.map { it.measure(constraints) }
            val w = placeables.maxOfOrNull { it.width } ?: 0
            val h = placeables.maxOfOrNull { it.height } ?: 0
            layout(w, h) {
                placeables.forEach {
                    it.placeWithLayer(0, 0) {
                        this.alpha = alpha
                    }
                }
            }
        }
    }
}

@Composable
private fun WaterOrbHub(
    onClick: () -> Unit
) {
    Box(
        Modifier
            .size(106.dp)
            .clickable(onClickLabel = "Say Hey Voxa", onClick = onClick)
            .semantics { contentDescription = "Say Hey Voxa" },
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = { ctx ->
                ActivationVisual(ctx).apply {
                    startOrbOnly(OrbMotionMode.Listening)
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun OrbitalSurroundingCluster(
    payload: ResponsePayload,
    activeSample: SampleKind,
    lastFollowUpLabel: String?,
    animEnabled: Boolean,
    onAction: (UserAction) -> Unit
) {
    Column(
        Modifier
            .heightIn(max = 600.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when (payload) {
            is MorningPlanPayload -> MorningPlanOrbital(payload, lastFollowUpLabel, animEnabled, onAction)
            is FocusTimerPayload -> FocusTimerOrbital(payload, lastFollowUpLabel, animEnabled, onAction)
            is QuickAnswerPayload -> ContextualOrbital(payload.title, payload.subtitle, payload.spokenSummary, animEnabled, onAction) {
                FollowUpChoices("Brief", "Tell me more", { onAction(UserAction.RefineResponse("answer_brief")) }, { onAction(UserAction.RefineResponse("answer_more")) })
            }
            is ScreenCuePayload -> ContextualOrbital(payload.title, payload.subtitle, payload.spokenSummary, animEnabled, onAction) {
                FollowUpChoices("Top example", "Another spot", { onAction(UserAction.RefineResponse("cue_top")) }, { onAction(UserAction.RefineResponse("cue_middle")) })
            }
            is FallbackTextPayload -> {
                PlayfulPopIn(0, animEnabled) {
                    Surface(color = SkyBento, shape = RoundedCornerShape(24.dp), shadowElevation = 10.dp) {
                        Text(payload.body, color = Ink, fontSize = 14.sp, modifier = Modifier.padding(16.dp))
                    }
                }
            }
        }

        // Floating voice-first "Hey Voxa" pill
        PlayfulPopIn(210, animEnabled) {
            FloatingPillButton(
                leading = {
                    VoiceMark(
                        phase = AssistantPhase.Idle,
                        animEnabled = false,
                        sizeDp = 28,
                        onClick = { onAction(UserAction.VoiceFollowUpTurn) }
                    )
                },
                label = "Simulate “Hey Voxa” reply",
                trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                darkTrailing = true,
                onClick = { onAction(UserAction.VoiceFollowUpTurn) }
            )
        }

        // Floating mode pills (no outer bar)
        PlayfulPopIn(250, animEnabled) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SampleChip("Answer", activeSample == SampleKind.QUICK_ANSWER, "Switch to Quick answer") { onAction(UserAction.SelectSample(SampleKind.QUICK_ANSWER)) }
                SampleChip("Cue", activeSample == SampleKind.SCREEN_CUE, "Switch to Screen cue") { onAction(UserAction.SelectSample(SampleKind.SCREEN_CUE)) }
                SampleChip("Plan", activeSample == SampleKind.MORNING_PLAN, "Switch to Morning plan") { onAction(UserAction.SelectSample(SampleKind.MORNING_PLAN)) }
                SampleChip("Timer", activeSample == SampleKind.FOCUS_TIMER, "Switch to Focus timer") { onAction(UserAction.SelectSample(SampleKind.FOCUS_TIMER)) }
                SampleChip("Fallback", false, "Preview text fallback") { onAction(UserAction.TriggerSimulatedFallback) }
            }
        }
    }
}

@Composable
internal fun VoxaResponseCard(content: @Composable () -> Unit) {
    Surface(
        color = SkyBento,
        shape = RoundedCornerShape(26.dp),
        shadowElevation = 12.dp,
        modifier = Modifier.fillMaxWidth(),
        content = content
    )
}

@Composable
private fun MorningPlanOrbital(
    payload: MorningPlanPayload,
    lastFollowUpLabel: String?,
    animEnabled: Boolean,
    onAction: (UserAction) -> Unit
) {
    val doneCount = payload.steps.count { it.checked }
    val totalCount = payload.steps.size.coerceAtLeast(1)
    val pct = (doneCount * 100) / totalCount
    val xpEarned = doneCount * 50
    val animatedProgress by animateFloatAsState(
        targetValue = doneCount.toFloat() / totalCount.toFloat(),
        animationSpec = if (animEnabled) spring(dampingRatio = Spring.DampingRatioMediumBouncy) else tween(0),
        label = "xp progress"
    )

    // Top orbital bubble: Sky-blue hero + floating Collapse / Dismiss circles
    PlayfulPopIn(0, animEnabled) {
        VoxaResponseCard {
            Column(Modifier.padding(14.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CalendarToday, null, tint = Ink, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(payload.title, color = Muted, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                    CircleDockIcon(Icons.Rounded.KeyboardArrowDown, "Collapse card", false) { onAction(UserAction.CollapseCard) }
                    Spacer(Modifier.width(8.dp))
                    CircleDockIcon(Icons.Rounded.Close, "Dismiss Voxa", true) { onAction(UserAction.DismissOverlay) }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    if (payload.isRefined) "A little less, a little better." else "Make space for what matters.",
                    color = Ink,
                    fontSize = 19.sp,
                    lineHeight = 23.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        if (lastFollowUpLabel != null) "Follow-up $lastFollowUpLabel" else "#focus  #morning  #heyvoxa",
                        color = Muted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Surface(color = CoralBadgeBg, shape = RoundedCornerShape(50)) {
                        Text(
                            if (doneCount == totalCount) "Level up! ★" else if (payload.isRefined) "Refined ↗" else "+${totalCount * 50} XP",
                            color = CoralBadgeInk,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }

    // Center Orbital Ring: Butter-yellow XP satellite <- Living Water Orb -> Refine action satellite
    PlayfulPopIn(65, animEnabled) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = ButterBento,
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 10.dp,
                modifier = Modifier.weight(1f)
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Text(
                        if (xpEarned > 0) "+$xpEarned XP" else "Progress",
                        color = Muted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text("$pct%", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (doneCount == totalCount) "Complete!" else "$doneCount/$totalCount ready",
                        color = Ink,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0x2811131A))
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(animatedProgress.coerceAtLeast(0.06f))
                                .height(5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Ink)
                        )
                    }
                }
            }

            WaterOrbHub(onClick = { onAction(UserAction.VoiceFollowUpTurn) })

            Surface(
                onClick = { onAction(UserAction.SimulateFollowUp) },
                color = PurePill,
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 10.dp,
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = WaterInk, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.height(6.dp))
                    Text(
                        payload.followUpLabel,
                        color = Ink,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    // Bottom orbital arc: Floating white step pills
    payload.steps.forEachIndexed { index, step ->
        PlayfulPopIn(120 + index * 45, animEnabled) {
            PlanPillRow(
                text = step.label,
                checked = step.checked,
                onClick = { onAction(UserAction.TogglePlanStep(step.id)) }
            )
        }
    }
}

@Composable
private fun FocusTimerOrbital(
    payload: FocusTimerPayload,
    lastFollowUpLabel: String?,
    animEnabled: Boolean,
    onAction: (UserAction) -> Unit
) {
    val progress = if (payload.totalSeconds > 0) {
        (payload.remainingSeconds.toFloat() / payload.totalSeconds.toFloat()).coerceIn(0f, 1f)
    } else 0f

    // Top sky-blue header bubble
    PlayfulPopIn(0, animEnabled) {
        VoxaResponseCard {
            Column(Modifier.padding(14.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Timer, null, tint = Ink, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(payload.title, color = Muted, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                    CircleDockIcon(Icons.Rounded.KeyboardArrowDown, "Collapse card", false) { onAction(UserAction.CollapseCard) }
                    Spacer(Modifier.width(8.dp))
                    CircleDockIcon(Icons.Rounded.Close, "Dismiss Voxa", true) { onAction(UserAction.DismissOverlay) }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    if (payload.isRunning) "Focus in progress" else "Ready when you are",
                    color = Ink,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        if (lastFollowUpLabel != null) "Follow-up $lastFollowUpLabel" else "Preview only · no alarm will sound",
                        color = Muted,
                        fontSize = 11.sp
                    )
                    Surface(color = CoralBadgeBg, shape = RoundedCornerShape(50)) {
                        Text(
                            if (payload.isRunning) "Live · +120 XP" else "+120 XP",
                            color = CoralBadgeInk,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }

    // Center Orbital Ring: Countdown satellite <- Living Water Orb -> Start/Pause satellite
    PlayfulPopIn(65, animEnabled) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = ButterBento,
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 10.dp,
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.fillMaxSize()) {
                            val stroke = 4.dp.toPx()
                            val inset = stroke / 2f
                            val arcSize = Size(size.width - stroke, size.height - stroke)
                            drawArc(Color(0x3311131A), -90f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                            drawArc(Ink, -90f, progress * 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "%02d:%02d".format(payload.remainingSeconds / 60, payload.remainingSeconds % 60),
                        color = Ink,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            WaterOrbHub(onClick = { onAction(UserAction.VoiceFollowUpTurn) })

            Surface(
                onClick = { onAction(UserAction.ToggleTimerRunning) },
                color = PurePill,
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 10.dp,
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        if (payload.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        null,
                        tint = Ink,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (payload.isRunning) "Pause demo" else "Start demo",
                        color = Ink,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    // Bottom floating timer pills
    PlayfulPopIn(120, animEnabled) {
        FloatingPillButton(
            leading = { Icon(Icons.Rounded.AutoAwesome, null, tint = WaterInk, modifier = Modifier.size(18.dp)) },
            label = payload.followUpLabel,
            trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
            darkTrailing = false,
            onClick = { onAction(UserAction.SimulateFollowUp) }
        )
    }

    PlayfulPopIn(160, animEnabled) {
        FloatingPillButton(
            leading = { Icon(Icons.Rounded.Refresh, null, tint = Muted, modifier = Modifier.size(18.dp)) },
            label = "Reset",
            trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
            darkTrailing = false,
            onClick = { onAction(UserAction.ResetTimer) }
        )
    }
}

@Composable
private fun ContextualOrbital(
    title: String,
    subtitle: String,
    answer: String,
    animEnabled: Boolean,
    onAction: (UserAction) -> Unit,
    followUps: @Composable () -> Unit
) {
    PlayfulPopIn(0, animEnabled) {
        Surface(color = SkyBento, shape = RoundedCornerShape(26.dp), shadowElevation = 12.dp, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(title, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(subtitle, color = Muted, fontSize = 11.sp)
                    }
                    CircleDockIcon(Icons.Rounded.KeyboardArrowDown, "Collapse card", false) { onAction(UserAction.CollapseCard) }
                    Spacer(Modifier.width(8.dp))
                    CircleDockIcon(Icons.Rounded.Close, "Dismiss Voxa", true) { onAction(UserAction.DismissOverlay) }
                }
                Spacer(Modifier.height(8.dp))
                Text(answer, color = Ink, fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
    PlayfulPopIn(70, animEnabled) {
        WaterOrbHub(onClick = { onAction(UserAction.VoiceFollowUpTurn) })
    }
    PlayfulPopIn(120, animEnabled) {
        followUps()
    }
}

@Composable
private fun FollowUpChoices(first: String, second: String, onFirst: () -> Unit, onSecond: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(first to onFirst, second to onSecond).forEach { (label, action) ->
            Surface(
                onClick = action,
                color = PurePill,
                shape = RoundedCornerShape(50),
                shadowElevation = 8.dp,
                modifier = Modifier.weight(1f).heightIn(min = 46.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                    Text(label, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ThinkingCardBody(
    phase: AssistantPhase.Thinking,
    animEnabled: Boolean,
    onAction: (UserAction) -> Unit
) {
    Column(Modifier.padding(start = 18.dp, end = 12.dp, top = 14.dp, bottom = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ThinkingDots(animEnabled)
            Spacer(Modifier.width(10.dp))
            Text(phase.statusLabel, color = LightInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            TextButton(onClick = { onAction(UserAction.CancelThinking) }, colors = ButtonDefaults.textButtonColors(contentColor = LightMuted)) {
                Text("Cancel", fontSize = 13.sp)
            }
        }
        phase.followUpUtterance?.let { utterance ->
            Text("Follow-up $utterance", color = LightMuted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun SpeakingCardBody(phase: AssistantPhase.Speaking) {
    Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 4.dp)) {
        Text("Voxa speaking · simulated", color = Color(0xFF7FD6FF), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text("“${phase.spokenLine}”", color = LightInk, fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ErrorCardBody(
    error: AssistantError,
    onAction: (UserAction) -> Unit
) {
    Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 10.dp)) {
        Text(error.title, color = LightInk, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(error.message, color = LightMuted, fontSize = 13.sp, lineHeight = 18.sp)
        if (error.recoverable) {
            Spacer(Modifier.height(10.dp))
            FloatingPillButton(
                leading = { Icon(Icons.Rounded.Refresh, null, tint = WaterInk, modifier = Modifier.size(18.dp)) },
                label = error.recoveryLabel,
                trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                darkTrailing = true,
                onClick = { onAction(UserAction.RecoverFromError) }
            )
        }
    }
}

@Composable
private fun FallbackOrbitalBody(
    payload: FallbackTextPayload,
    onAction: (UserAction) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(color = SkyBento, shape = RoundedCornerShape(24.dp), shadowElevation = 10.dp, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(payload.title, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(payload.subtitle, color = Muted, fontSize = 12.sp)
                    }
                    CircleDockIcon(Icons.Rounded.KeyboardArrowDown, "Collapse card", false) { onAction(UserAction.CollapseCard) }
                }
                Spacer(Modifier.height(8.dp))
                Text(payload.body, color = Ink, fontSize = 14.sp, lineHeight = 20.sp)
            }
        }
        FloatingPillButton(
            leading = { Icon(Icons.Rounded.Refresh, null, tint = WaterInk, modifier = Modifier.size(18.dp)) },
            label = payload.recoveryLabel,
            trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
            darkTrailing = true,
            onClick = { onAction(UserAction.ReturnFromFallback) }
        )
    }
}

@Composable
private fun CapsuleBar(
    state: AssistantUiState,
    animEnabled: Boolean,
    onAction: (UserAction) -> Unit
) {
    val phase = state.phase
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        VoiceMark(
            phase = phase,
            animEnabled = animEnabled,
            sizeDp = 40,
            onClick = { onAction(UserAction.VoiceFollowUpTurn) }
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            val headline = when (phase) {
                AssistantPhase.Idle -> "Say “Hey Voxa”"
                is AssistantPhase.Listening -> "Listening · simulated"
                is AssistantPhase.Thinking -> "Thinking · simulated"
                is AssistantPhase.Speaking -> "Speaking · simulated"
                is AssistantPhase.Presenting -> if (state.cardExpanded) "Voxa · voice ready" else "Voxa · card collapsed"
                is AssistantPhase.Error -> "Sample unavailable"
                is AssistantPhase.Fallback -> if (state.cardExpanded) "Voxa · text fallback" else "Voxa · fallback collapsed"
            }
            val subline = when (phase) {
                AssistantPhase.Idle -> "Tap orb to talk · no mic active"
                is AssistantPhase.Listening -> "${phase.simulatedTranscript} · auto-answering"
                is AssistantPhase.Thinking -> "Preparing response"
                is AssistantPhase.Speaking -> "Handing off to orb"
                is AssistantPhase.Presenting -> if (state.cardExpanded) "Say “Hey Voxa” to reply or refine" else "Say “Hey Voxa” or tap to expand"
                is AssistantPhase.Error -> "Say “Hey Voxa” to try again"
                is AssistantPhase.Fallback -> if (state.cardExpanded) "Say “Hey Voxa” to ask more" else "Tap to reopen fallback"
            }
            Text(headline, color = LightInk, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold)
            Text(subline, color = LightMuted, fontSize = 11.sp, lineHeight = 15.sp)
        }

        if (phase is AssistantPhase.Presenting || phase is AssistantPhase.Fallback || phase is AssistantPhase.Error || phase is AssistantPhase.Idle) {
            Surface(
                onClick = { onAction(UserAction.VoiceFollowUpTurn) },
                shape = RoundedCornerShape(50),
                color = Color(0xFF223349),
                modifier = Modifier
                    .padding(end = 4.dp)
                    .border(0.8.dp, Color(0xFF3E6796), RoundedCornerShape(50))
                    .semantics { contentDescription = "Hey Voxa voice turn" }
            ) {
                Text(
                    "Hey Voxa",
                    color = Color(0xFF8FD9FF),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
        if ((phase is AssistantPhase.Presenting || phase is AssistantPhase.Fallback) && !state.cardExpanded) {
            IconButton(onClick = { onAction(UserAction.ExpandCard) }, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Rounded.KeyboardArrowUp, "Expand card", tint = LightInk)
            }
        }
        if (phase is AssistantPhase.Listening) {
            IconButton(onClick = { onAction(UserAction.ReplayActivation) }, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Rounded.Replay, "Replay activation", tint = LightInk, modifier = Modifier.size(20.dp))
            }
        }
        IconButton(onClick = { onAction(UserAction.DismissOverlay) }, modifier = Modifier.size(44.dp)) {
            Icon(Icons.Rounded.Close, "Dismiss Voxa", tint = LightInk, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun ListeningActionRow(onAction: (UserAction) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
    ) {
        Button(
            onClick = { onAction(UserAction.FinishListening) },
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = PurePill, contentColor = Ink),
            contentPadding = PaddingValues(horizontal = 16.dp),
            modifier = Modifier.heightIn(min = 42.dp)
        ) {
            Text("Show sample", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
        }
        Surface(
            onClick = { onAction(UserAction.TriggerSimulatedError) },
            shape = RoundedCornerShape(50),
            color = DockDark,
            shadowElevation = 6.dp
        ) {
            Text("Test error", color = LightMuted, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
        }
        Surface(
            onClick = { onAction(UserAction.TriggerSimulatedFallback) },
            shape = RoundedCornerShape(50),
            color = DockDark,
            shadowElevation = 6.dp
        ) {
            Text("Fallback", color = LightMuted, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
        }
    }
}

@Composable
private fun CircleDockIcon(
    icon: ImageVector,
    contentDescription: String,
    dark: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (dark) Ink else PurePill,
        modifier = Modifier
            .size(38.dp)
            .semantics { this.contentDescription = contentDescription }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = if (dark) Color.White else Ink, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
internal fun FloatingPillButton(
    leading: @Composable () -> Unit,
    label: String,
    trailingIcon: ImageVector,
    darkTrailing: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = PurePill,
        shadowElevation = 10.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        Row(
            Modifier.padding(start = 14.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            leading()
            Spacer(Modifier.width(12.dp))
            Text(label, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (darkTrailing) Ink else Color.Transparent)
                    .border(
                        width = if (darkTrailing) 0.dp else 1.dp,
                        color = if (darkTrailing) Color.Transparent else Color(0xFFD6DCE6),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(trailingIcon, contentDescription = null, tint = if (darkTrailing) Color.White else Ink, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
internal fun PlanPillRow(text: String, checked: Boolean, onClick: () -> Unit) {
    val pillShape = RoundedCornerShape(50)
    Surface(
        shape = pillShape,
        color = PurePill,
        shadowElevation = 10.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(pillShape)
                .padding(start = 14.dp, end = 12.dp, top = 6.dp, bottom = 6.dp)
                .semantics(mergeDescendants = true) { contentDescription = text }
                .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onClick() }),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (checked) WaterInk else Color(0xFFF0F4FA))
                    .border(
                        width = 1.5.dp,
                        color = if (checked) WaterInk else Color(0xFFC2CDDC),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (checked) {
                    Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(15.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text,
                color = Ink,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Surface(
                color = if (checked) Color(0x1F1274D0) else Color(0xFFF3F6FB),
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    if (checked) "✓ +50" else "+50 XP",
                    color = if (checked) WaterInk else Muted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun ThinkingDots(animEnabled: Boolean) {
    val phase = if (animEnabled) {
        val transition = rememberInfiniteTransition(label = "thinking dots")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Restart),
            label = "dot wave"
        )
        value
    } else 1.5f

    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(3) { i ->
            val dist = kotlin.math.abs(phase - i).coerceAtMost(1f)
            val alpha = 0.35f + 0.65f * (1f - dist)
            Box(Modifier.size(6.dp).clip(CircleShape).background(Color(0xFF7FD6FF).copy(alpha = alpha)))
        }
    }
}

@Composable
private fun VoiceMark(
    phase: AssistantPhase,
    animEnabled: Boolean,
    sizeDp: Int = 40,
    onClick: () -> Unit
) {
    val isMoving = animEnabled && (
        phase is AssistantPhase.Listening ||
            phase is AssistantPhase.Thinking ||
            phase is AssistantPhase.Speaking
        )
    val pulse = if (isMoving) {
        val duration = when (phase) {
            is AssistantPhase.Thinking -> 520
            is AssistantPhase.Speaking -> 380
            else -> 880
        }
        val transition = rememberInfiniteTransition(label = "voice state")
        val value by transition.animateFloat(
            initialValue = 0.40f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(duration, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "voice pulse"
        )
        value
    } else 0.78f

    Box(
        Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(OrbGradient)
            .border(1.dp, Color(0xCCFFFFFF), CircleShape)
            .clickable(onClickLabel = "Say Hey Voxa", onClick = onClick)
            .semantics { contentDescription = "Say Hey Voxa" },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size((sizeDp * 0.55f).dp)) {
            val heights = listOf(0.35f, 0.65f, 1f, 0.65f, 0.35f)
            heights.forEachIndexed { i, h ->
                val factor = when {
                    !isMoving -> 0.78f
                    phase is AssistantPhase.Thinking -> if (i == 2) pulse else 0.55f
                    phase is AssistantPhase.Speaking -> if (i % 2 == 0) pulse else (1.35f - pulse).coerceIn(0.35f, 1f)
                    else -> if (i % 2 == 1) pulse else 0.80f
                }
                val adjusted = h * factor
                val x = size.width * (i + 1) / 6f
                val len = size.height * adjusted
                drawLine(Color.White, Offset(x, (size.height - len) / 2), Offset(x, (size.height + len) / 2), 2.2.dp.toPx(), StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun SampleChip(label: String, selected: Boolean, description: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) Color(0xFF153456) else DockDark,
        shadowElevation = 6.dp,
        modifier = Modifier
            .heightIn(min = 36.dp)
            .border(
                width = 0.8.dp,
                color = if (selected) Color(0xFF56B8F5) else DockBorder,
                shape = RoundedCornerShape(50)
            )
            .semantics {
                contentDescription = description
                stateDescription = if (selected) "Selected" else "Not selected"
            }
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)) {
            Text(
                label,
                color = if (selected) Color(0xFF9ADFFF) else LightMuted,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
