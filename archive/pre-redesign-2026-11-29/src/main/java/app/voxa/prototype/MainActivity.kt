package app.voxa.prototype

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val Ink = Color(0xFF1C2832)
private val Muted = Color(0xFF52636D)
private val Ground = Color(0xFFF1F5F3)
private val Card = Color(0xFFFFFFFF)
private val Teal = Color(0xFF126859)
private val Line = Color(0xFFE3EAE7)

private enum class Phase { Idle, Listening, Thinking, Speaking, Answer, Error, Fallback }

// Preserved from the first full-screen prototype for reference; setup launches separately.
class LegacyActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = true
        setContent { VoxaApp() }
    }
}

@Composable
private fun VoxaApp() {
    MaterialTheme(colorScheme = lightColorScheme(primary = Teal, surface = Card, background = Ground, onSurface = Ink)) {
        VoxaScreen()
    }
}

@Composable
private fun VoxaScreen() {
    var phaseName by rememberSaveable { mutableStateOf(Phase.Idle.name) }
    var shortPlan by rememberSaveable { mutableStateOf(false) }
    var firstDone by rememberSaveable { mutableStateOf(false) }
    var secondDone by rememberSaveable { mutableStateOf(false) }
    val phase = Phase.valueOf(phaseName)
    fun setPhase(next: Phase) { phaseName = next.name }
    fun reset() { shortPlan = false; firstDone = false; secondDone = false; setPhase(Phase.Idle) }

    LaunchedEffect(phase) {
        when (phase) {
            Phase.Thinking -> { delay(1150); setPhase(Phase.Speaking) }
            Phase.Speaking -> { delay(1500); setPhase(Phase.Answer) }
            else -> Unit
        }
    }

    Column(Modifier.fillMaxSize().background(Ground).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(32.dp).background(Teal, RoundedCornerShape(11.dp)), contentAlignment = Alignment.Center) {
                VoiceMark(Color.White, Modifier.size(19.dp), active = false)
            }
            Spacer(Modifier.width(10.dp))
            Text("voxa", fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.7).sp, color = Ink)
            Spacer(Modifier.weight(1f))
            Surface(color = Color(0xFFE3ECE8), shape = RoundedCornerShape(50)) {
                Text("DEMO MODE", Modifier.padding(horizontal = 11.dp, vertical = 6.dp), fontSize = 10.sp, letterSpacing = 0.8.sp, fontWeight = FontWeight.Bold, color = Teal)
            }
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
            Spacer(Modifier.height(16.dp))
            if (phase == Phase.Idle) {
                Text("A little less to hold\nin your head.", fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.7).sp, fontWeight = FontWeight.SemiBold, color = Ink)
                Spacer(Modifier.height(10.dp))
                Text("Speak, see the answer, and shape it as you go.", fontSize = 15.sp, lineHeight = 22.sp, color = Muted)
                Spacer(Modifier.height(28.dp))
            } else {
                Text("A conversation with Voxa", fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                Spacer(Modifier.height(20.dp))
            }
            when (phase) {
                Phase.Idle -> IdleContent(onStart = { setPhase(Phase.Listening) })
                Phase.Listening -> TranscriptCard()
                Phase.Thinking -> ProgressCard(onStop = { setPhase(Phase.Idle) })
                Phase.Speaking, Phase.Answer -> AnswerCard(
                    shortPlan, firstDone, secondDone,
                    onFirst = { firstDone = it }, onSecond = { secondDone = it },
                    onRefine = { shortPlan = !shortPlan; firstDone = false; secondDone = false; setPhase(Phase.Speaking) }, onReset = ::reset
                )
                Phase.Error -> StateCard("Couldn’t make a plan", "This is a simulated error. Nothing was saved or changed.", "Try the demo again", { setPhase(Phase.Listening) })
                Phase.Fallback -> StateCard("A simple answer instead", "The interactive card isn’t available in this demo state. Try choosing one priority and taking a short break.", "Back to start", ::reset)
            }
            Spacer(Modifier.height(24.dp))
            if (phase == Phase.Idle) {
                Text("EXPLORE STATES", fontSize = 10.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Bold, color = Muted)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { setPhase(Phase.Error) }, contentPadding = PaddingValues(horizontal = 14.dp), colors = ButtonDefaults.textButtonColors(containerColor = Color.White, contentColor = Ink)) { Text("Error", fontSize = 13.sp) }
                    TextButton(onClick = { setPhase(Phase.Fallback) }, contentPadding = PaddingValues(horizontal = 14.dp), colors = ButtonDefaults.textButtonColors(containerColor = Color.White, contentColor = Ink)) { Text("Text fallback", fontSize = 13.sp) }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
        Capsule(phase = phase, onAction = {
            when (phase) {
                Phase.Idle, Phase.Error, Phase.Fallback -> setPhase(Phase.Listening)
                Phase.Listening -> setPhase(Phase.Thinking)
                Phase.Thinking -> setPhase(Phase.Idle)
                Phase.Speaking -> setPhase(Phase.Answer)
                Phase.Answer -> setPhase(Phase.Listening)
            }
        })
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun IdleContent(onStart: () -> Unit) {
    Surface(shape = RoundedCornerShape(26.dp), color = Card) {
        Column(Modifier.fillMaxWidth().padding(22.dp)) {
            Text("Try a conversation", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Ink)
            Spacer(Modifier.height(8.dp))
            Text("Tap the capsule and try this sample request:", fontSize = 14.sp, lineHeight = 21.sp, color = Muted)
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth().background(Ground, RoundedCornerShape(17.dp)).clickable(onClick = onStart).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("“Plan a focused morning”", Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Ink)
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Start sample request", tint = Teal, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(15.dp))
            Text("A guided simulation · no audio is recorded", fontSize = 12.sp, color = Muted)
        }
    }
}

@Composable
private fun TranscriptCard() {
    Surface(shape = RoundedCornerShape(26.dp), color = Card) {
        Column(Modifier.fillMaxWidth().padding(22.dp)) {
            Text("Your request", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Muted)
            Spacer(Modifier.height(12.dp))
            Text("“Plan a focused morning”", fontSize = 21.sp, lineHeight = 28.sp, color = Ink, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(12.dp))
            Text("Sample transcript · tap Finish listening below", fontSize = 13.sp, color = Muted)
        }
    }
}

@Composable
private fun ProgressCard(onStop: () -> Unit) {
    Surface(shape = RoundedCornerShape(26.dp), color = Card) {
        Column(Modifier.fillMaxWidth().padding(22.dp).semantics { liveRegion = LiveRegionMode.Polite }) {
            Text("Putting a plan together", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Ink)
            Spacer(Modifier.height(8.dp))
            Text("Finding a simple place to start…", fontSize = 14.sp, color = Muted)
            Spacer(Modifier.height(14.dp))
            TextButton(onClick = onStop, contentPadding = PaddingValues(0.dp)) { Text("Stop", color = Teal) }
        }
    }
}

@Composable
private fun AnswerCard(short: Boolean, first: Boolean, second: Boolean, onFirst: (Boolean) -> Unit, onSecond: (Boolean) -> Unit, onRefine: () -> Unit, onReset: () -> Unit) {
    Surface(shape = RoundedCornerShape(26.dp), color = Card, modifier = Modifier.animateContentSize()) {
        Column(Modifier.fillMaxWidth().padding(22.dp).semantics { liveRegion = LiveRegionMode.Polite }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).background(Teal, CircleShape))
                Spacer(Modifier.width(8.dp))
                Text("YOUR PLAN · DEMO", fontSize = 10.sp, letterSpacing = 0.8.sp, fontWeight = FontWeight.Bold, color = Teal)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onReset, modifier = Modifier.size(40.dp)) { Icon(Icons.Rounded.Close, contentDescription = "Close plan", tint = Muted) }
            }
            Spacer(Modifier.height(7.dp))
            Text(if (short) "A lighter morning" else "A focused morning", fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold, color = Ink)
            Spacer(Modifier.height(7.dp))
            Text(if (short) "Two simple steps, with room to breathe." else "Start with one priority, then make space for a break.", fontSize = 14.sp, lineHeight = 21.sp, color = Muted)
            Spacer(Modifier.height(18.dp))
            PlanItem(if (short) "Choose your one priority" else "Pick your most important task", first, onFirst)
            HorizontalDivider(color = Line, modifier = Modifier.padding(start = 42.dp))
            PlanItem(if (short) "Take a short break" else "Give it a focused work block", second, onSecond)
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = Line)
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onRefine, contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp)) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(7.dp))
                Text(if (short) "Show the original" else "Make it shorter", fontWeight = FontWeight.SemiBold)
            }
            Text("Changes stay in this preview only", fontSize = 12.sp, color = Muted)
        }
    }
}

@Composable
private fun PlanItem(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onChecked, colors = CheckboxDefaults.colors(checkedColor = Teal), modifier = Modifier.semantics { contentDescription = label })
        Spacer(Modifier.width(2.dp))
        Text(label, fontSize = 14.sp, lineHeight = 20.sp, color = Ink)
    }
}

@Composable
private fun StateCard(title: String, body: String, action: String, onClick: () -> Unit) {
    Surface(shape = RoundedCornerShape(26.dp), color = Card) {
        Column(Modifier.fillMaxWidth().padding(22.dp).semantics { liveRegion = LiveRegionMode.Polite }) {
            Text(title, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = Ink)
            Spacer(Modifier.height(9.dp))
            Text(body, fontSize = 14.sp, lineHeight = 21.sp, color = Muted)
            Spacer(Modifier.height(14.dp))
            TextButton(onClick = onClick, contentPadding = PaddingValues(0.dp)) { Text(action, color = Teal, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun Capsule(phase: Phase, onAction: () -> Unit) {
    val label = when (phase) {
        Phase.Idle, Phase.Error, Phase.Fallback -> "Tap to talk"
        Phase.Listening -> "Finish listening"
        Phase.Thinking -> "Stop"
        Phase.Speaking -> "Speaking…"
        Phase.Answer -> "Start another request"
    }
    val icon = when (phase) {
        Phase.Thinking -> Icons.Rounded.Stop
        else -> Icons.Rounded.Mic
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Button(
            onClick = onAction,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = Teal, contentColor = Color.White),
            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 14.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun VoiceMark(tint: Color, modifier: Modifier = Modifier, active: Boolean) {
    val pulse = if (active) {
        val transition = rememberInfiniteTransition(label = "legacy mark")
        val v by transition.animateFloat(0.5f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "p")
        v
    } else 0.8f
    Canvas(modifier) {
        val heights = listOf(0.4f, 0.75f, 1f, 0.75f, 0.4f)
        heights.forEachIndexed { i, h ->
            val x = size.width * (i + 1) / 6f
            val len = size.height * h * pulse
            drawLine(tint, Offset(x, (size.height - len) / 2), Offset(x, (size.height + len) / 2), 2.dp.toPx(), StrokeCap.Round)
        }
    }
}
