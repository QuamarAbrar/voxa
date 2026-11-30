package app.voxa.prototype

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat

private val HomeGround = Color(0xFFFAF8FF)
private val HomeInk = Color(0xFF11131A)
private val HomeMuted = Color(0xFF535D6E)
private val HomeSky = Color(0xFFC8E3FF)
private val HomeBlue = Color(0xFF1274D0)
private val HomeDark = Color(0xFF171924)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(primary = HomeBlue, background = HomeGround),
                typography = VoxaTypography
            ) {
                VoxaExperience(onDeveloperPreview = {
                    startActivity(Intent(this, DeveloperPreviewActivity::class.java))
                })
            }
        }
    }
}

@Composable
private fun VoxaHome(onDeveloperPreview: () -> Unit) {
    val scope = rememberCoroutineScope()
    val engine = remember { MockAssistantEngine(scope) }
    val state by engine.state.collectAsState()
    var sample by remember { mutableStateOf(SampleKind.MORNING_PLAN) }
    val phase = state.phase
    val idle = phase is AssistantPhase.Idle
    BackHandler(enabled = !idle) { engine.dispatch(UserAction.DismissOverlay) }

    Column(
        Modifier.fillMaxSize().background(HomeGround).statusBarsPadding().navigationBarsPadding()
            .padding(horizontal = 24.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Voxa", color = HomeInk, fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp, modifier = Modifier.weight(1f))
            TextButton(onClick = onDeveloperPreview) { Text("Developer preview", color = HomeMuted, fontSize = 12.sp) }
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (idle) {
                Spacer(Modifier.height(34.dp))
                AndroidView(
                    factory = { context -> ActivationVisual(context).apply { startOrbOnly(OrbMotionMode.Listening) } },
                    modifier = Modifier.size(190.dp)
                )
                Spacer(Modifier.height(24.dp))
                Text("A little space to think.", color = HomeInk, fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
                Spacer(Modifier.height(8.dp))
                Text("Choose a starting point, then shape it as you go.", color = HomeMuted, fontSize = 14.sp, lineHeight = 21.sp)
                Spacer(Modifier.height(32.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SampleOption("Morning plan", sample == SampleKind.MORNING_PLAN, Modifier.weight(1f)) { sample = SampleKind.MORNING_PLAN }
                    SampleOption("Focus timer", sample == SampleKind.FOCUS_TIMER, Modifier.weight(1f)) { sample = SampleKind.FOCUS_TIMER }
                }
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = { engine.dispatch(UserAction.SelectSample(sample)) },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = HomeDark, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp)
                ) { Text("Try Voxa", fontWeight = FontWeight.SemiBold) }
                Spacer(Modifier.height(12.dp))
                Text("Sample responses · no microphone is active", color = HomeMuted, fontSize = 12.sp)
            } else {
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Your space", color = HomeInk, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    TextButton(onClick = { engine.dispatch(UserAction.DismissOverlay) }) { Text("Close", color = HomeMuted) }
                }
                Spacer(Modifier.height(12.dp))
                when (phase) {
                    is AssistantPhase.Thinking -> StatusCard(phase.statusLabel)
                    is AssistantPhase.Speaking -> StatusCard("Preparing your sample…")
                    is AssistantPhase.Presenting -> when (val payload = phase.payload) {
                        is MorningPlanPayload -> HomePlan(payload, state.lastFollowUpLabel, engine::dispatch)
                        is FocusTimerPayload -> HomeTimer(payload, state.lastFollowUpLabel, engine::dispatch)
                        else -> StatusCard(payload.spokenSummary)
                    }
                    else -> StatusCard("Preparing your sample…")
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun SampleOption(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    FilterChip(
        selected = selected, onClick = onClick, modifier = modifier.heightIn(min = 48.dp),
        label = { Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) },
        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = HomeSky, selectedLabelColor = HomeInk, containerColor = Color.White, labelColor = HomeMuted)
    )
}

@Composable
private fun StatusCard(label: String) {
    Surface(shape = RoundedCornerShape(26.dp), color = HomeSky, modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }) {
        Text(label, Modifier.padding(20.dp), color = HomeInk, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ResponseHeader(title: String, headline: String, detail: String) {
    VoxaResponseCard {
        Column(Modifier.padding(20.dp).semantics { liveRegion = LiveRegionMode.Polite }) {
            Text(title, color = HomeMuted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(8.dp))
            Text(headline, color = HomeInk, fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(detail, color = HomeMuted, fontSize = 12.sp, lineHeight = 17.sp)
        }
    }
}

@Composable
private fun HomePlan(payload: MorningPlanPayload, followUp: String?, onAction: (UserAction) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ResponseHeader(payload.title, if (payload.isRefined) "A little less, a little better." else "Make space for what matters.", followUp?.let { "Follow-up $it" } ?: "Sample plan · changes stay here")
        Spacer(Modifier.height(4.dp))
        payload.steps.forEach { step -> PlanPillRow(step.label, step.checked) { onAction(UserAction.TogglePlanStep(step.id)) } }
        FloatingPillButton(
            leading = { Icon(Icons.Rounded.AutoAwesome, null, tint = HomeBlue, modifier = Modifier.size(18.dp)) },
            label = if (payload.isRefined) "Restore full plan" else "Make it shorter",
            trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward, darkTrailing = false,
            onClick = { onAction(UserAction.SimulateFollowUp) }
        )
    }
}

@Composable
private fun HomeTimer(payload: FocusTimerPayload, followUp: String?, onAction: (UserAction) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ResponseHeader(payload.title, if (payload.isRunning) "Focus in progress" else "Ready when you are", followUp?.let { "Follow-up $it" } ?: "Sample timer · no alarm will sound")
        Spacer(Modifier.height(4.dp))
        Surface(color = Color(0xFFF6E28A), shape = RoundedCornerShape(24.dp), shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Time remaining", color = HomeMuted, fontSize = 12.sp)
                    Text("%02d:%02d".format(payload.remainingSeconds / 60, payload.remainingSeconds % 60), color = HomeInk, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                }
                FilledTonalButton(onClick = { onAction(UserAction.ToggleTimerRunning) }, colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color.White, contentColor = HomeInk)) {
                    Text(if (payload.isRunning) "Pause" else "Start", fontWeight = FontWeight.SemiBold)
                }
            }
        }
        FloatingPillButton(
            leading = { Icon(Icons.Rounded.Schedule, null, tint = HomeBlue, modifier = Modifier.size(18.dp)) },
            label = "Add five minutes", trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward, darkTrailing = false,
            onClick = { onAction(UserAction.SimulateFollowUp) }
        )
        FloatingPillButton(
            leading = { Icon(Icons.Rounded.Refresh, null, tint = HomeMuted, modifier = Modifier.size(18.dp)) },
            label = "Reset timer", trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward, darkTrailing = false,
            onClick = { onAction(UserAction.ResetTimer) }
        )
    }
}
