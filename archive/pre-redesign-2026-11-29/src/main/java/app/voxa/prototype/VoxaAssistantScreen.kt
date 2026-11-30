package app.voxa.prototype

import android.animation.ValueAnimator
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay

private val Ground = Color(0xFFFAF8FF)
private val Ink = Color(0xFF151722)
private val Muted = Color(0xFF4E5D70)
private val Blue = Color(0xFF126DC2)
private val BlueTint = Color(0xFFE7F2FF)
private val Dark = Color(0xFF171924)
private val Yellow = Color(0xFFF6E28A)

@Composable
internal fun VoxaAssistantScreen(onDeveloperPreview: () -> Unit) {
    val scope = rememberCoroutineScope()
    val engine = remember { MockAssistantEngine(scope) }
    val state by engine.state.collectAsState()
    val phase = state.phase
    val idle = phase is AssistantPhase.Idle
    val presenting = phase as? AssistantPhase.Presenting
    val payload = presenting?.payload
    val motion = ValueAnimator.areAnimatorsEnabled()
    fun returnHome() {
        if ((state.phase as? AssistantPhase.Presenting)?.payload.let { it is FocusTimerPayload && it.isRunning }) {
            engine.dispatch(UserAction.ToggleTimerRunning)
        }
        engine.dispatch(UserAction.DismissOverlay)
    }
    fun start(sample: SampleKind) {
        if ((state.phase as? AssistantPhase.Presenting)?.payload.let { it is FocusTimerPayload && it.isRunning }) {
            engine.dispatch(UserAction.ToggleTimerRunning)
        }
        engine.dispatch(UserAction.TriggerWakeWord(sample))
    }
    BackHandler(enabled = !idle) { returnHome() }
    // The transcript is an example, not microphone input. Advance it automatically.
    LaunchedEffect(phase) {
        if (phase is AssistantPhase.Listening) {
            delay(950)
            engine.dispatch(UserAction.FinishListening)
        }
    }
    val stage = when (phase) {
        is AssistantPhase.Idle -> "idle"
        is AssistantPhase.Listening -> "listening"
        is AssistantPhase.Thinking -> "thinking"
        is AssistantPhase.Speaking -> "speaking"
        is AssistantPhase.Presenting -> "response"
        else -> "other"
    }
    val followUp = when (payload) {
        is MorningPlanPayload -> if (payload.isRefined) "restore the full plan" else "make the plan shorter"
        is FocusTimerPayload -> "add five minutes"
        is QuickAnswerPayload -> if (payload.detailed) "make the answer brief" else "hear more"
        else -> "refine"
    }
    val mode = when (phase) {
        is AssistantPhase.Thinking -> OrbMotionMode.Thinking
        is AssistantPhase.Speaking -> OrbMotionMode.Speaking
        else -> OrbMotionMode.Listening
    }

    Column(Modifier.fillMaxSize().background(Ground).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 16.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Voxa", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp, modifier = Modifier.weight(1f))
            TextButton(onClick = { if (!idle) returnHome(); onDeveloperPreview() }) { Text("Developer preview", color = Muted, fontSize = 12.sp) }
        }
        Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(7.dp).background(Blue, CircleShape))
            Spacer(Modifier.width(7.dp))
            Text("Interactive preview · no mic or alarm", color = Muted, fontSize = 12.sp)
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(if (idle) 18.dp else 8.dp))
            if (idle) {
                AssistantOrb(190, mode, "Start Morning plan", onClick = { start(SampleKind.MORNING_PLAN) })
                Spacer(Modifier.height(4.dp))
                Text("Tap the orb to try Voxa", color = Ink, fontSize = 23.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Spacer(Modifier.height(5.dp))
                Text("Start with a morning plan, or choose a prompt below.", color = Muted, fontSize = 13.sp, lineHeight = 18.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(24.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Try asking", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("Choose one", color = Muted, fontSize = 12.sp)
                }
                Spacer(Modifier.height(10.dp))
                StarterPrompt("Plan a focused morning", "Morning plan", Icons.Rounded.CalendarToday) { start(SampleKind.MORNING_PLAN) }
                Spacer(Modifier.height(8.dp))
                StarterPrompt("Start a focus timer", "Focus timer", Icons.Rounded.Schedule) { start(SampleKind.FOCUS_TIMER) }
                Spacer(Modifier.height(8.dp))
                StarterPrompt("How do I focus?", "Quick answer", Icons.Rounded.ChatBubbleOutline) { start(SampleKind.QUICK_ANSWER) }
            } else {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(if (presenting != null) "Your response" else "Voxa is here", color = Ink, fontSize = 23.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(5.dp))
                        Text(if (presenting != null) "Tap orb to $followUp" else "Working through your request", color = Muted, fontSize = 12.sp, lineHeight = 17.sp)
                    }
                    AssistantOrb(104, mode, if (presenting != null) "Refine current response" else "Voxa is responding", enabled = presenting != null) {
                        engine.dispatch(UserAction.SimulateFollowUp)
                    }
                }
                Spacer(Modifier.height(12.dp))
                AnimatedContent(
                    targetState = stage,
                    transitionSpec = { fadeIn(tween(if (motion) 180 else 0)) togetherWith fadeOut(tween(if (motion) 120 else 0)) },
                    label = "assistant state"
                ) { currentStage ->
                    when (currentStage) {
                        "listening" -> StatePanel("Listening", (phase as? AssistantPhase.Listening)?.simulatedTranscript ?: "Preparing your request")
                        "thinking" -> StatePanel("Thinking", (phase as? AssistantPhase.Thinking)?.statusLabel ?: "Putting it together…")
                        "speaking" -> StatePanel("Voxa responds", (phase as? AssistantPhase.Speaking)?.spokenLine ?: "Almost ready…")
                        "response" -> when (val p = payload) {
                            is MorningPlanPayload -> PlanResponse(p, engine::dispatch)
                            is FocusTimerPayload -> TimerResponse(p, engine::dispatch)
                            is QuickAnswerPayload -> AnswerResponse(p, engine::dispatch)
                            else -> StatePanel("Voxa", "Choose a prompt to begin.")
                        }
                        else -> StatePanel("Voxa", "Choose a prompt to begin.")
                    }
                }
                if (presenting != null) {
                    Spacer(Modifier.height(24.dp))
                    Text("Try another prompt", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    val alternatives = listOf(SampleKind.MORNING_PLAN, SampleKind.FOCUS_TIMER, SampleKind.QUICK_ANSWER).filter { it != state.activeSample }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        alternatives.forEach { sample ->
                            OutlinedButton(onClick = { start(sample) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp), contentPadding = PaddingValues(horizontal = 6.dp), colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = Ink)) {
                                Text(sample.label, fontSize = 12.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
        if (!idle) {
            Surface(color = Ground, modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = ::returnHome,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = Ink),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp).heightIn(min = 50.dp)
                ) { Text("Try another request", fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

@Composable
private fun AssistantOrb(size: Int, mode: OrbMotionMode, description: String, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier.size(size.dp).clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = description, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        AndroidView(factory = { context -> ActivationVisual(context).apply { startOrbOnly(mode) } }, update = { it.setMode(mode) }, modifier = Modifier.fillMaxSize())
    }
}

@Composable
private fun StarterPrompt(label: String, category: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(20.dp), color = Color.White, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp)) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(38.dp).background(BlueTint, CircleShape), contentAlignment = Alignment.Center) { Icon(icon, null, tint = Blue, modifier = Modifier.size(18.dp)) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(label, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(category, color = Muted, fontSize = 11.sp)
            }
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = Muted, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun StatePanel(title: String, body: String) {
    VoxaResponseCard {
        Column(Modifier.padding(20.dp).semantics { liveRegion = LiveRegionMode.Polite }) {
            Text(title, color = Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text(body, color = Ink, fontSize = 19.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun PlanResponse(payload: MorningPlanPayload, onAction: (UserAction) -> Unit) {
    val completed = payload.steps.count { it.checked }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        VoxaResponseCard {
            Column(Modifier.padding(18.dp).semantics { liveRegion = LiveRegionMode.Polite }) {
                Text("Morning plan", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text(if (payload.isRefined) "A little less, a little better." else "Make space for what matters.", color = Ink, fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("$completed of ${payload.steps.size} complete", color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text("${if (payload.steps.isEmpty()) 0 else completed * 100 / payload.steps.size}%", color = Blue, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(7.dp))
                val progress = if (payload.steps.isEmpty()) 0f else completed.toFloat() / payload.steps.size
                Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(Color(0xFFACCEED)).semantics { progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f) }) {
                    if (progress > 0f) Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(Blue, CircleShape))
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        payload.steps.forEach { step -> PlanPillRow(step.label, step.checked) { onAction(UserAction.TogglePlanStep(step.id)) } }
        ActionPill(if (payload.isRefined) "Restore full plan" else "Make it shorter", Icons.Rounded.AutoAwesome) { onAction(UserAction.SimulateFollowUp) }
    }
}

@Composable
private fun TimerResponse(payload: FocusTimerPayload, onAction: (UserAction) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        VoxaResponseCard {
            Column(Modifier.padding(18.dp)) {
                Text("Focus timer", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text(if (payload.isRunning) "Focus in progress" else "Ready when you are", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(5.dp))
                Text("A little time for what matters.", color = Muted, fontSize = 13.sp)
            }
        }
        Surface(color = Yellow, shape = RoundedCornerShape(24.dp), shadowElevation = 5.dp, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(horizontal = 18.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (payload.isRunning) "Counting down" else "Time remaining", color = Muted, fontSize = 12.sp)
                    Text("%02d:%02d".format(payload.remainingSeconds / 60, payload.remainingSeconds % 60), color = Ink, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                }
                Button(onClick = { onAction(UserAction.ToggleTimerRunning) }, colors = ButtonDefaults.buttonColors(containerColor = Dark, contentColor = Color.White)) { Text(if (payload.isRunning) "Pause" else "Start") }
            }
        }
        ActionPill("Add five minutes", Icons.Rounded.Schedule) { onAction(UserAction.SimulateFollowUp) }
        ActionPill("Reset timer", Icons.Rounded.Refresh) { onAction(UserAction.ResetTimer) }
    }
}

@Composable
private fun AnswerResponse(payload: QuickAnswerPayload, onAction: (UserAction) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        VoxaResponseCard {
            Column(Modifier.padding(20.dp).semantics { liveRegion = LiveRegionMode.Polite }) {
                Text("Quick answer", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Text(payload.spokenSummary, color = Ink, fontSize = 19.sp, lineHeight = 27.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(2.dp))
        ActionPill(if (payload.detailed) "Keep it brief" else "Tell me more", Icons.Rounded.AutoAwesome) {
            onAction(UserAction.RefineResponse(if (payload.detailed) "answer_brief" else "answer_more"))
        }
    }
}

@Composable
private fun ActionPill(label: String, icon: ImageVector, onClick: () -> Unit) {
    FloatingPillButton(
        leading = { Icon(icon, null, tint = Blue, modifier = Modifier.size(18.dp)) },
        label = label, trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward, darkTrailing = false, onClick = onClick
    )
}
