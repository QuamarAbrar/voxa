package app.voxa.prototype

import android.animation.ValueAnimator
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay

private val Ink = Color(0xFF0E1B2E)
private val Subtle = Color(0xFF475D7A)
private val LightInk = Color(0xFFF3F8FF)
private val LightSubtle = Color(0xFFA8C2DF)
private val Accent = Color(0xFF1A84E8)
private val Deep = Color(0xFF103F73)
private val Glass = Color(0xEBFFFFFF)
private val CrystalTint = Color(0x22FFFFFF)
private val CrystalRim = Color(0x558FD9FF)
private val Edge = Color(0xFFBED8F4)
private val Sky = Color(0xFFD9EDFF)
private val Backdrop = Brush.verticalGradient(listOf(Color(0xFF081424), Color(0xFF0F2542), Color(0xFF0A182B)))

private enum class AnswerStyle(val label: String) { DEFAULT("No preference"), CONCISE("Concise"), DETAILED("More detail") }
private enum class ExtraScene { COMPARISON, REPLY_DRAFT, CLARIFICATION, SCREEN_CONTEXT, SCREEN_EXAMPLE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VoxaExperience(onDeveloperPreview: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("voxa_demo_preferences", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    val engine = remember { MockAssistantEngine(scope) }
    val state by engine.state.collectAsState()
    val phase = state.phase
    val response = phase as? AssistantPhase.Presenting
    val payload = response?.payload
    var answerStyle by remember { mutableStateOf(AnswerStyle.entries.firstOrNull { it.name == prefs.getString("answer_style", "DEFAULT") } ?: AnswerStyle.DEFAULT) }
    var returning by remember { mutableStateOf(prefs.getBoolean("tried_sample", false)) }
    var lastSample by remember { mutableStateOf(SampleKind.entries.firstOrNull { it.name == prefs.getString("last_sample", "FOCUS_TIMER") } ?: SampleKind.FOCUS_TIMER) }
    var focusMinutes by remember { mutableStateOf(prefs.getInt("focus_minutes", 20)) }
    var settings by remember { mutableStateOf(false) }
    var chooser by remember { mutableStateOf(false) }
    var extra by remember { mutableStateOf<ExtraScene?>(null) }
    var promptInput by remember { mutableStateOf("") }
    var clarificationPrompt by remember { mutableStateOf("“Help me with this afternoon”") }
    var dismissedSuggestion by remember { mutableStateOf(false) }
    var pendingAnswerStyle by remember { mutableStateOf<AnswerStyle?>(null) }
    val idle = phase is AssistantPhase.Idle && extra == null
    val motion = ValueAnimator.areAnimatorsEnabled()

    fun pauseTimer() {
        if ((phase as? AssistantPhase.Presenting)?.payload.let { it is FocusTimerPayload && it.isRunning }) engine.dispatch(UserAction.ToggleTimerRunning)
    }
    fun home() { pauseTimer(); engine.dispatch(UserAction.DismissOverlay); extra = null; settings = false; chooser = false }
    fun start(sample: SampleKind, minutes: Int? = if (sample == SampleKind.FOCUS_TIMER) focusMinutes else null) {
        pauseTimer(); extra = null; chooser = false; settings = false; dismissedSuggestion = false
        pendingAnswerStyle = if (sample == SampleKind.QUICK_ANSWER) answerStyle else null
        returning = true; lastSample = sample
        if (minutes != null) {
            focusMinutes = minutes
            prefs.edit().putInt("focus_minutes", minutes).apply()
        }
        prefs.edit().putBoolean("tried_sample", true).putString("last_sample", sample.name).apply()
        engine.dispatch(UserAction.TriggerWakeWord(sample, minutes))
    }
    fun showExtra(scene: ExtraScene) {
        pauseTimer(); engine.dispatch(UserAction.DismissOverlay); chooser = false; settings = false; extra = scene
    }
    fun routePrompt(raw: String) {
        val q = raw.trim().lowercase()
        promptInput = ""
        when {
            q.contains("compare") || q.contains("vs") || q.contains("tradeoff") -> showExtra(ExtraScene.COMPARISON)
            q.contains("reply") || q.contains("draft") || q.contains("message") || q.contains("email") -> showExtra(ExtraScene.REPLY_DRAFT)
            q.contains("screen") || q.contains("tap") || q.contains("scroll") || q.contains("cue") || q.contains("where") -> showExtra(ExtraScene.SCREEN_EXAMPLE)
            q.contains("plan") || q.contains("morning") || q.contains("reminder") || q.contains("checklist") -> start(SampleKind.MORNING_PLAN)
            q.contains("focus") || q.contains("timer") || Regex("\\b(10|15|20|25|45)m\\b").containsMatchIn(q) -> {
                val mins = Regex("\\b(10|15|20|25|45)\\b").find(q)?.groupValues?.get(1)?.toIntOrNull() ?: focusMinutes
                start(SampleKind.FOCUS_TIMER, mins)
            }
            q.contains("how") || q.contains("why") || q.contains("what") || q.contains("answer") || q.contains("explain") -> start(SampleKind.QUICK_ANSWER)
            else -> {
                clarificationPrompt = if (raw.isBlank()) "“Help me with this afternoon”" else "“${raw.trim()}”"
                showExtra(ExtraScene.CLARIFICATION)
            }
        }
    }
    fun updateStyle(style: AnswerStyle) {
        answerStyle = style
        prefs.edit().putString("answer_style", style.name).apply()
    }
    BackHandler(enabled = settings || chooser || !idle) {
        when { chooser -> chooser = false; settings -> settings = false; else -> home() }
    }
    LaunchedEffect(phase) {
        if (phase is AssistantPhase.Listening) { delay(850); engine.dispatch(UserAction.FinishListening) }
        if (phase is AssistantPhase.Presenting && phase.payload is QuickAnswerPayload && pendingAnswerStyle != null) {
            val preferredStyle = pendingAnswerStyle
            pendingAnswerStyle = null
            val shouldBeDetailed = preferredStyle == AnswerStyle.DETAILED
            if (phase.payload.detailed != shouldBeDetailed) {
                engine.dispatch(UserAction.RefineResponse(if (shouldBeDetailed) "answer_more" else "answer_brief"))
            }
        }
    }
    val stage = when (phase) {
        is AssistantPhase.Idle -> "idle"
        is AssistantPhase.Listening -> "listening"
        is AssistantPhase.Thinking -> "thinking"
        is AssistantPhase.Speaking -> "speaking"
        is AssistantPhase.Presenting -> "response"
        is AssistantPhase.Error -> "error"
        else -> "fallback"
    }
    val orbMode = when (phase) {
        is AssistantPhase.Thinking -> OrbMotionMode.Thinking
        is AssistantPhase.Speaking -> OrbMotionMode.Speaking
        else -> OrbMotionMode.Listening
    }

    Box(Modifier.fillMaxSize().background(Backdrop)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 24.dp, end = 14.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    VoxaBrandHeaderWordmark()
                }
                TextButton(
                    onClick = { pauseTimer(); settings = true; chooser = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Preferences", color = LightSubtle, fontSize = 13.sp, maxLines = 1, softWrap = false)
                }
            }
            if (settings) {
                PreferencesPage(answerStyle, ::updateStyle, onBack = { settings = false }, onDeveloperPreview = { home(); onDeveloperPreview() })
            } else {
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (idle) {
                        Spacer(Modifier.height(8.dp))
                        CrystalOrb(184, orbMode, "Ask Voxa", onClick = { chooser = true })
                        Text(
                            if (returning) "Ready for another\n${focusMinutes}m focus?" else "Start a focus block,\nright when you’re ready.",
                            color = LightInk,
                            fontSize = 26.sp,
                            lineHeight = 32.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            letterSpacing = (-0.4).sp
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Pick a length below or tap the crystal orb to ask Voxa.",
                            color = LightSubtle,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(20.dp))
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = Glass,
                            border = androidx.compose.foundation.BorderStroke(1.dp, CrystalRim),
                            shadowElevation = 6.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(18.dp)) {
                                Text("${focusMinutes}-minute focus", color = Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                Spacer(Modifier.height(4.dp))
                                Text("Quiet countdown · adjust length before starting.", color = Subtle, fontSize = 13.sp, lineHeight = 19.sp)
                                Spacer(Modifier.height(12.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(10, 15, 20, 25, 45).forEach { mins ->
                                        val selected = focusMinutes == mins
                                        Surface(
                                            onClick = {
                                                focusMinutes = mins
                                                prefs.edit().putInt("focus_minutes", mins).apply()
                                            },
                                            shape = RoundedCornerShape(50),
                                            color = if (selected) Deep else Color(0xFFEAF3FC),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                                                Text(
                                                    "${mins}m",
                                                    color = if (selected) Color.White else Ink,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                                PrimaryButton("Start ${focusMinutes}m focus") { start(SampleKind.FOCUS_TIMER, focusMinutes) }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        TextButton(onClick = { chooser = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Text("Other tasks", color = LightSubtle, fontWeight = FontWeight.SemiBold)
                        }
                        Text("Local preview · no microphone or alarm", color = LightSubtle.copy(alpha = 0.75f), fontSize = 12.sp, textAlign = TextAlign.Center)
                    } else if (extra != null) {
                        Spacer(Modifier.height(20.dp))
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                VoxaBrandHeaderWordmark()
                            }
                            CrystalOrb(76, OrbMotionMode.Listening, "Ask Voxa", onClick = { chooser = true })
                        }
                        Spacer(Modifier.height(12.dp))
                        when (extra) {
                            ExtraScene.COMPARISON -> ComparisonExample(
                                onTimer10 = { start(SampleKind.FOCUS_TIMER, 10) },
                                onTimer20 = { start(SampleKind.FOCUS_TIMER, 20) },
                                onPlan = { start(SampleKind.MORNING_PLAN) }
                            )
                            ExtraScene.REPLY_DRAFT -> ReplyDraftExample(
                                onSwitchToPlan = { start(SampleKind.MORNING_PLAN) }
                            )
                            ExtraScene.CLARIFICATION -> ClarificationExample(
                                promptText = clarificationPrompt,
                                onFocus10 = { start(SampleKind.FOCUS_TIMER, 10) },
                                onPlan = { start(SampleKind.MORNING_PLAN) },
                                onReply = { showExtra(ExtraScene.REPLY_DRAFT) },
                                onCompare = { showExtra(ExtraScene.COMPARISON) }
                            )
                            ExtraScene.SCREEN_CONTEXT -> ContextExample(onExample = { extra = ExtraScene.SCREEN_EXAMPLE }, onBack = ::home)
                            ExtraScene.SCREEN_EXAMPLE -> CueExample(onBack = { extra = ExtraScene.SCREEN_CONTEXT })
                            else -> Unit
                        }
                    } else {
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                val taskHeading = when (val p = payload) {
                                    is FocusTimerPayload -> p.title
                                    is MorningPlanPayload -> p.title
                                    is QuickAnswerPayload -> p.title
                                    else -> "Voxa"
                                }
                                val taskSub = when (val p = payload) {
                                    is FocusTimerPayload -> p.subtitle
                                    is MorningPlanPayload -> "Check off steps or refine"
                                    is QuickAnswerPayload -> "Tap the orb to ask a follow-up"
                                    else -> "Working on your request"
                                }
                                Text(if (response != null) taskHeading else "Working on it", color = LightInk, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(4.dp))
                                Text(taskSub, color = LightSubtle, fontSize = 12.sp, lineHeight = 17.sp)
                            }
                            CrystalOrb(78, orbMode, "Ask Voxa", onClick = { chooser = true })
                        }
                        Spacer(Modifier.height(14.dp))
                        AnimatedContent(targetState = stage, transitionSpec = { fadeIn(tween(if (motion) 180 else 0)) togetherWith fadeOut(tween(if (motion) 120 else 0)) }, label = "response state") { current ->
                            when (current) {
                                "listening" -> MessagePanel("Listening to an example", (phase as? AssistantPhase.Listening)?.simulatedTranscript ?: "Preparing an example…")
                                "thinking" -> MessagePanel("Thinking", (phase as? AssistantPhase.Thinking)?.statusLabel ?: "Putting it together…")
                                "speaking" -> MessagePanel("A first thought", (phase as? AssistantPhase.Speaking)?.spokenLine ?: "Almost ready…")
                                "response" -> when (val p = payload) {
                                    is MorningPlanPayload -> PlanCard(p, engine::dispatch)
                                    is FocusTimerPayload -> TimerCard(p, engine::dispatch)
                                    is QuickAnswerPayload -> AnswerCard(p, answerStyle, engine::dispatch)
                                    else -> MessagePanel("No response yet", "Choose another example to continue.")
                                }
                                "error" -> MessagePanel("That didn't work", "Nothing was changed. Choose another example to continue.")
                                else -> MessagePanel("Voxa", "Choose an example to continue.")
                            }
                        }
                        if (response != null && !dismissedSuggestion && (payload is MorningPlanPayload || payload is QuickAnswerPayload)) {
                            Spacer(Modifier.height(18.dp))
                            SuggestionCard(
                                text = if (payload is MorningPlanPayload) "Turn your priority into a focused block." else "Put that idea into practice with a focus block.",
                                onTry = { start(SampleKind.FOCUS_TIMER) }, onDismiss = { dismissedSuggestion = true }
                            )
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
                if (!idle) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = ::home, modifier = Modifier.weight(1f).heightIn(min = 50.dp), colors = ButtonDefaults.outlinedButtonColors(containerColor = Glass, contentColor = Ink), border = androidx.compose.foundation.BorderStroke(1.dp, Edge)) { Text("Home", fontWeight = FontWeight.SemiBold) }
                        Button(onClick = { chooser = true }, modifier = Modifier.weight(1.5f).heightIn(min = 50.dp), colors = ButtonDefaults.buttonColors(containerColor = Deep, contentColor = Color.White)) { Text("Ask Voxa", fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
        }
    }
    if (chooser) {
        ModalBottomSheet(onDismissRequest = { chooser = false }, containerColor = Color(0xFFF7FAFF)) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 24.dp, end = 24.dp, bottom = 32.dp)
            ) {
                Text("How can Voxa help?", color = Ink, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                Spacer(Modifier.height(5.dp))
                Text("All responses are mocked locally — no mic or real device control.", color = Subtle, fontSize = 13.sp)
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = promptInput,
                        onValueChange = { promptInput = it },
                        placeholder = { Text("Type a request (e.g. compare, reply, plan)", fontSize = 13.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { routePrompt(promptInput) }),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { routePrompt(promptInput) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Deep, contentColor = Color.White),
                        modifier = Modifier.heightIn(min = 52.dp)
                    ) {
                        Text("Ask", fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.height(14.dp))
                ChoiceRow("Start a ${focusMinutes}m focus timer", "Quiet countdown with pause and break flow", onClick = { start(SampleKind.FOCUS_TIMER, focusMinutes) })
                ChoiceRow("Plan & set a reminder", "Editable priority steps + mock 9:00 AM reminder", onClick = { start(SampleKind.MORNING_PLAN) })
                ChoiceRow("How do I focus?", "A short answer you can refine", onClick = { start(SampleKind.QUICK_ANSWER) })
                ChoiceRow("Compare focus blocks", "Side-by-side 10m vs 20m tradeoff", onClick = { showExtra(ExtraScene.COMPARISON) })
                ChoiceRow("Draft a reply", "Tone-adjustable message preview (mock)", onClick = { showExtra(ExtraScene.REPLY_DRAFT) })
                ChoiceRow("Clarify an ambiguous ask", "Disambiguate what kind of help you want", onClick = {
                    clarificationPrompt = "“Help me with this afternoon”"
                    showExtra(ExtraScene.CLARIFICATION)
                })
                ChoiceRow("Screen guidance (mock)", "Safe mock screen with target highlight & Confirm/Cancel", onClick = { showExtra(ExtraScene.SCREEN_EXAMPLE) })
            }
        }
    }
}

@Composable
private fun VoxaBrandHeaderWordmark() {
    Box(
        modifier = Modifier.height(28.dp).widthIn(min = 80.dp, max = 108.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Image(
            painter = painterResource(R.drawable.voxa_orb_still_halo),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(30.dp).offset(x = 8.dp).alpha(0.44f)
        )
        Image(
            painter = painterResource(R.drawable.ic_voxa_wordmark_bold),
            contentDescription = "Voxa",
            contentScale = ContentScale.Fit,
            modifier = Modifier.height(26.dp).fillMaxWidth()
        )
    }
}

@Composable
private fun CrystalOrb(size: Int, mode: OrbMotionMode, description: String, onClick: () -> Unit) {
    Box(Modifier.size(size.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = description, onClick = onClick).semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        AndroidView(factory = { ActivationVisual(it).apply { startOrbOnly(mode) } }, update = { it.setMode(mode) }, modifier = Modifier.fillMaxSize())
    }
}

@Composable
private fun PrimaryButton(label: String, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = Deep, contentColor = Color.White)) { Text(label, fontWeight = FontWeight.SemiBold) }
}

@Composable
private fun GlassPanel(content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(26.dp), color = Glass, border = androidx.compose.foundation.BorderStroke(1.dp, Color.White), shadowElevation = 5.dp, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), content = content)
    }
}

@Composable
private fun MessagePanel(title: String, body: String) {
    VoxaResponseCard { Column(Modifier.padding(20.dp).semantics { liveRegion = LiveRegionMode.Polite }) { Text(title, color = Subtle, fontSize = 13.sp, fontWeight = FontWeight.SemiBold); Spacer(Modifier.height(8.dp)); Text(body, color = Ink, fontSize = 19.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold) } }
}

@Composable
private fun PlanCard(payload: MorningPlanPayload, onAction: (UserAction) -> Unit) {
    val completed = payload.steps.count { it.checked }
    var reminderSet by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        VoxaResponseCard {
            Column(Modifier.padding(20.dp).semantics { liveRegion = LiveRegionMode.Polite }) {
                Text(if (payload.isRefined) "One thing at a time." else "A little structure for your morning.", color = Ink, fontSize = 21.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("$completed of ${payload.steps.size} steps complete", color = Subtle, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                val fraction = if (payload.steps.isEmpty()) 0f else completed.toFloat() / payload.steps.size
                Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(Color(0xFFABCFEF))) {
                    if (fraction > 0f) Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(Accent, CircleShape))
                }
            }
        }
        Spacer(Modifier.height(3.dp))
        payload.steps.forEach { step -> PlanPillRow(step.label, step.checked) { onAction(UserAction.TogglePlanStep(step.id)) } }
        // Simulated reminder pill (no real alarm or permission)
        Surface(
            onClick = { reminderSet = !reminderSet },
            shape = RoundedCornerShape(18.dp),
            color = if (reminderSet) Color(0xFFD9EDFF) else Glass,
            border = androidx.compose.foundation.BorderStroke(1.dp, if (reminderSet) Accent else Edge),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
        ) {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Schedule, null, tint = if (reminderSet) Accent else Subtle, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (reminderSet) "Reminder set · 9:00 AM (mock)" else "Set 9:00 AM reminder (mock)",
                        color = Ink,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        if (reminderSet) "Simulated · no real alarm scheduled" else "Tap to preview a local reminder",
                        color = Subtle,
                        fontSize = 11.sp
                    )
                }
                Text(
                    if (reminderSet) "Clear" else "Set",
                    color = Deep,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        TextButton(onClick = { onAction(UserAction.SimulateFollowUp) }, modifier = Modifier.align(Alignment.Start)) { Text(if (payload.isRefined) "Restore the full plan" else "Make the plan shorter", color = LightInk, fontWeight = FontWeight.SemiBold) }
    }
}

@Composable
private fun TimerCard(payload: FocusTimerPayload, onAction: (UserAction) -> Unit) {
    val totalMins = (payload.totalSeconds / 60).coerceAtLeast(1)
    GlassPanel {
        val statusBadge = when (payload.stage) {
            FocusTimerStage.Ready -> "${totalMins}m confirmed"
            FocusTimerStage.Running -> if (payload.isBreak) "Break live" else "Focusing"
            FocusTimerStage.Paused -> "Paused"
            FocusTimerStage.Completed -> if (payload.endedEarly) "Ended early" else "Complete"
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(payload.title, color = Subtle, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Surface(color = Color(0xFFE3F1FF), shape = RoundedCornerShape(50)) {
                Text(statusBadge, color = Deep, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            "%02d:%02d".format(payload.remainingSeconds / 60, payload.remainingSeconds % 60),
            color = Ink,
            fontSize = 58.sp,
            lineHeight = 64.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-1.5).sp
        )
        Text(
            when (payload.stage) {
                FocusTimerStage.Ready -> "${totalMins}m focus block confirmed · quiet countdown"
                FocusTimerStage.Running -> "Counting down · stay with one thing"
                FocusTimerStage.Paused -> "Paused · tap Resume whenever you’re ready"
                FocusTimerStage.Completed -> if (payload.endedEarly) "Session ended early · every minute counts" else "Nice work — ${totalMins}m focus complete"
            },
            color = Subtle,
            fontSize = 13.sp
        )
        Spacer(Modifier.height(16.dp))

        when (payload.stage) {
            FocusTimerStage.Ready -> {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(10, 15, 20, 25, 45).forEach { mins ->
                        val selected = totalMins == mins
                        Surface(
                            onClick = { onAction(UserAction.SetFocusDuration(mins)) },
                            shape = RoundedCornerShape(50),
                            color = if (selected) Ink else Color(0xFFEAF3FC),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                Text(
                                    "${mins}m",
                                    color = if (selected) Color.White else Ink,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                PrimaryButton("Start ${totalMins}m focus") { onAction(UserAction.ToggleTimerRunning) }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { onAction(UserAction.SimulateFollowUp) }) { Text("Add 5 minutes", color = Deep) }
            }
            FocusTimerStage.Running -> {
                PrimaryButton("Pause") { onAction(UserAction.ToggleTimerRunning) }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = { onAction(UserAction.EndTimerEarly) }) { Text("End early", color = Color(0xFFB34444), fontWeight = FontWeight.SemiBold) }
                    TextButton(onClick = { onAction(UserAction.SimulateFollowUp) }) { Text("Add 5 minutes", color = Deep) }
                }
            }
            FocusTimerStage.Paused -> {
                PrimaryButton("Resume") { onAction(UserAction.ToggleTimerRunning) }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = { onAction(UserAction.EndTimerEarly) }) { Text("End early", color = Color(0xFFB34444), fontWeight = FontWeight.SemiBold) }
                    TextButton(onClick = { onAction(UserAction.ResetTimer) }) { Text("Reset", color = Deep) }
                }
            }
            FocusTimerStage.Completed -> {
                PrimaryButton("Take a 5m break") { onAction(UserAction.StartShortBreak) }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = { onAction(UserAction.ToggleTimerRunning) }) { Text("Start another ${totalMins}m", color = Deep, fontWeight = FontWeight.SemiBold) }
                    TextButton(onClick = { onAction(UserAction.ResetTimer) }) { Text("Reset", color = Deep) }
                }
            }
        }
    }
}

@Composable
private fun AnswerCard(payload: QuickAnswerPayload, style: AnswerStyle, onAction: (UserAction) -> Unit) {
    var showExample by remember { mutableStateOf(false) }
    GlassPanel {
        Text("How do I focus?", color = Subtle, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        Text(
            if (payload.detailed) "Choose one task, silence distractions, and work for a short focused block before taking a break." else "Choose one priority and start with a short focus block.",
            color = Ink,
            fontSize = 21.sp,
            lineHeight = 29.sp,
            fontWeight = FontWeight.SemiBold
        )
        if (showExample) {
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFFEAF3FC),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Example: Mute notifications for 10m, open only your draft, and stop at the bell.",
                    color = Ink,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        if (style != AnswerStyle.DEFAULT) { Spacer(Modifier.height(10.dp)); Text("Answer style: ${style.label} · change in preferences", color = Subtle, fontSize = 12.sp) }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { onAction(UserAction.RefineResponse(if (payload.detailed) "answer_brief" else "answer_more")) }) {
                Text(if (payload.detailed) "Keep it brief" else "Tell me more", color = Deep, fontWeight = FontWeight.SemiBold)
            }
            TextButton(onClick = { showExample = !showExample }) {
                Text(if (showExample) "Hide example" else "Give an example", color = Deep, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun SuggestionCard(text: String, onTry: () -> Unit, onDismiss: () -> Unit) {
    Surface(shape = RoundedCornerShape(22.dp), color = Color(0xFFDDEBF9), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 15.dp)) {
            Text("A useful next step", color = Deep, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(5.dp))
            Text(text, color = Ink, fontSize = 14.sp, lineHeight = 20.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onTry) { Text("Try focus timer", color = Deep, fontWeight = FontWeight.SemiBold) }
                TextButton(onClick = onDismiss) { Text("Not now", color = Subtle) }
            }
        }
    }
}

@Composable
private fun ChoiceRow(title: String, detail: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 64.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(title, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold); Text(detail, color = Subtle, fontSize = 12.sp, lineHeight = 17.sp) }
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = Deep, modifier = Modifier.size(20.dp))
    }
    HorizontalDivider(color = Edge.copy(alpha = .7f))
}

@Composable
private fun ComparisonExample(onTimer10: () -> Unit, onTimer20: () -> Unit, onPlan: () -> Unit) {
    var showCriteria by remember { mutableStateOf(false) }
    GlassPanel {
        Text("Compare focus blocks", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text("Side-by-side tradeoff (mock). Pick the pace that fits right now.", color = Subtle, fontSize = 13.sp, lineHeight = 19.sp)
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFFEAF3FC),
                border = androidx.compose.foundation.BorderStroke(1.dp, Edge),
                modifier = Modifier.weight(1f)
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text("10m", color = Deep, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("Quick start", color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text("Low friction when time is tight.", color = Subtle, fontSize = 12.sp, lineHeight = 16.sp)
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onTimer10,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = Ink),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp)
                    ) {
                        Text("Start 10m", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFFD9EDFF),
                border = androidx.compose.foundation.BorderStroke(1.dp, Accent),
                modifier = Modifier.weight(1f)
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text("20m", color = Deep, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("Deep block", color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text("Room to settle into one task.", color = Subtle, fontSize = 12.sp, lineHeight = 16.sp)
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onTimer20,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Deep, contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp)
                    ) {
                        Text("Start 20m", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        if (showCriteria) {
            Spacer(Modifier.height(10.dp))
            Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFFF3F8FE), modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Energy & interruptions: 10m fits between meetings; 20m works best when you have an uninterrupted window.",
                    color = Ink,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { showCriteria = !showCriteria }) {
                Text(if (showCriteria) "Hide tradeoff" else "Compare energy", color = Deep, fontWeight = FontWeight.SemiBold)
            }
            TextButton(onClick = onPlan) { Text("Plan instead", color = Deep) }
        }
    }
}

@Composable
private fun ReplyDraftExample(onSwitchToPlan: () -> Unit) {
    var tone by remember { mutableStateOf("Warm") }
    var shorter by remember { mutableStateOf(false) }
    var copiedMock by remember { mutableStateOf(false) }
    val draft = when (tone) {
        "Concise" -> if (shorter) "Will review by 2 PM." else "Got it — I’ll review the deck before 2 PM and leave notes."
        "Direct" -> if (shorter) "Reviewing by 2 PM; notes to follow." else "I’ll review the deck by 2 PM and send over any edits."
        else -> if (shorter) "Happy to! I’ll take a look before 2 PM." else "Thanks for sending this over! I’ll review the deck before 2 PM and share quick thoughts."
    }
    GlassPanel {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Reply draft · Team chat", color = Subtle, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Surface(color = Color(0xFFE3F1FF), shape = RoundedCornerShape(50)) {
                Text("Mock preview", color = Deep, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Prompt: “Can you review the deck before 3 PM?”", color = Subtle, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Warm", "Concise", "Direct").forEach { option ->
                val selected = tone == option
                Surface(
                    onClick = { tone = option; copiedMock = false },
                    shape = RoundedCornerShape(50),
                    color = if (selected) Deep else Color(0xFFEAF3FC),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                        Text(option, color = if (selected) Color.White else Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFFF3F8FE),
            border = androidx.compose.foundation.BorderStroke(1.dp, Edge),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                draft,
                color = Ink,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(14.dp).semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
        Spacer(Modifier.height(14.dp))
        PrimaryButton(if (copiedMock) "Copied to demo preview ✓" else "Copy draft (mock)") {
            copiedMock = true
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { shorter = !shorter; copiedMock = false }) {
                Text(if (shorter) "Restore full draft" else "Shorten draft", color = Deep, fontWeight = FontWeight.SemiBold)
            }
            TextButton(onClick = onSwitchToPlan) {
                Text("Add to plan", color = Deep)
            }
        }
    }
}

@Composable
private fun ClarificationExample(promptText: String, onFocus10: () -> Unit, onPlan: () -> Unit, onReply: () -> Unit, onCompare: () -> Unit) {
    GlassPanel {
        Text("Clarification", color = Subtle, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(promptText, color = Subtle, fontSize = 13.sp)
        Spacer(Modifier.height(4.dp))
        Text("Which kind of help do you want?", color = Ink, fontSize = 21.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ChoiceRow("Start a 10m focus block", "Jump straight into a quiet countdown", onClick = onFocus10)
            ChoiceRow("Plan my afternoon", "Checkable steps + mock reminder", onClick = onPlan)
            ChoiceRow("Draft a quick reply", "Warm, concise, or direct message", onClick = onReply)
            ChoiceRow("Compare 10m vs 20m", "Side-by-side pace tradeoff", onClick = onCompare)
        }
    }
}

@Composable
private fun ContextExample(onExample: () -> Unit, onBack: () -> Unit) {
    GlassPanel {
        Text("What would you like help with?", color = Ink, fontSize = 22.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text("Voxa has no real screen access or device control. Open the safe mock screen below to preview target highlighting and Confirm/Cancel.", color = Subtle, fontSize = 14.sp, lineHeight = 21.sp)
        Spacer(Modifier.height(18.dp))
        PrimaryButton("Open mock screen preview", onExample)
        TextButton(onClick = onBack) { Text("Not now", color = Deep) }
    }
}

@Composable
private fun CueExample(onBack: () -> Unit) {
    var actionMode by remember { mutableStateOf("Tap") } // "Tap" or "Scroll"
    var ambiguous by remember { mutableStateOf(false) }
    var chosenSave by remember { mutableStateOf<String?>(null) }
    var statusNote by remember { mutableStateOf("Highlighted target ready — review before Confirm.") }

    GlassPanel {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Screen guidance", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Surface(color = Color(0xFFE3F1FF), shape = RoundedCornerShape(50)) {
                Text("Mock screen only", color = Deep, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("Simulated preview · no screen access or real device control.", color = Subtle, fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))

        // Preview mode & ambiguity toggles
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Tap", "Scroll").forEach { mode ->
                val selected = actionMode == mode
                Surface(
                    onClick = {
                        actionMode = mode
                        statusNote = if (mode == "Tap") "Tap preview ready on highlighted target." else "Scroll preview ready toward ‘Notes’."
                    },
                    shape = RoundedCornerShape(50),
                    color = if (selected) Deep else Color(0xFFEAF3FC),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                        Text("Preview $mode", color = if (selected) Color.White else Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Surface(
                onClick = {
                    ambiguous = !ambiguous
                    chosenSave = null
                    statusNote = if (ambiguous) "Found 2 ‘Save’ targets — pick one before Confirm." else "Single target highlighted."
                },
                shape = RoundedCornerShape(50),
                color = if (ambiguous) Color(0xFFFBE1E1) else Color(0xFFEAF3FC),
                modifier = Modifier.weight(1f)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(if (ambiguous) "Ambiguous ✓" else "Ambiguous?", color = if (ambiguous) Color(0xFFB34444) else Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Safe embedded MOCK SCREEN PREVIEW
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF0E1D33),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF3E78B8)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("MOCK SCREEN PREVIEW · Notes", color = LightSubtle, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Draft: Project sync", color = LightInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    val topHighlighted = (!ambiguous && actionMode == "Tap") || (ambiguous && chosenSave == "Top")
                    Surface(
                        color = if (topHighlighted) Color(0xFF1C8CEB) else Color(0xFF1F3552),
                        shape = RoundedCornerShape(50),
                        border = if (topHighlighted || ambiguous) androidx.compose.foundation.BorderStroke(2.dp, Color(0xFF8FD9FF)) else null
                    ) {
                        Text(
                            if (ambiguous) "Save" else "Send",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                Surface(
                    color = Color(0xFF162A47),
                    shape = RoundedCornerShape(12.dp),
                    border = if (actionMode == "Scroll" && !ambiguous) androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF8FD9FF)) else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (actionMode == "Scroll") "↓ Scroll preview: Notes & checklist" else "“Ready to share the updated timeline.”",
                            color = LightSubtle,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                        if (ambiguous) {
                            val bottomHighlighted = chosenSave == "Bottom"
                            Surface(
                                color = if (bottomHighlighted) Color(0xFF1C8CEB) else Color(0xFF1F3552),
                                shape = RoundedCornerShape(50),
                                border = androidx.compose.foundation.BorderStroke(2.dp, Color(0xFF8FD9FF))
                            ) {
                                Text("Save", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                        }
                    }
                }
            }
        }

        if (ambiguous) {
            Spacer(Modifier.height(10.dp))
            Text("Ambiguous target: choose which ‘Save’ to preview", color = Color(0xFFB34444), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Top", "Bottom").forEach { pos ->
                    val picked = chosenSave == pos
                    OutlinedButton(
                        onClick = {
                            chosenSave = pos
                            statusNote = "Selected $pos ‘Save’ on mock screen — tap Confirm to preview."
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = if (picked) Color(0xFFD9EDFF) else Color.White, contentColor = Ink),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("$pos ‘Save’", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(statusNote, color = Subtle, fontSize = 12.sp, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        Spacer(Modifier.height(12.dp))

        val canConfirm = !ambiguous || chosenSave != null
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = {
                    chosenSave = null
                    statusNote = "Cancelled — mock screen unchanged."
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).heightIn(min = 46.dp)
            ) {
                Text("Cancel", fontWeight = FontWeight.SemiBold)
            }
            Button(
                onClick = {
                    val targetName = if (ambiguous) "$chosenSave ‘Save’" else if (actionMode == "Scroll") "‘Notes’" else "‘Send’"
                    statusNote = "Simulated ${actionMode.lowercase()} confirmed on $targetName — no real device action occurred."
                },
                enabled = canConfirm,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Deep, contentColor = Color.White),
                modifier = Modifier.weight(1f).heightIn(min = 46.dp)
            ) {
                Text("Confirm", fontWeight = FontWeight.SemiBold)
            }
        }
        TextButton(onClick = onBack) { Text("Back", color = Deep) }
    }
}

@Composable
private fun PreferencesPage(style: AnswerStyle, onStyle: (AnswerStyle) -> Unit, onBack: () -> Unit, onDeveloperPreview: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
        Spacer(Modifier.height(20.dp))
        Text("What Voxa remembers", color = LightInk, fontSize = 25.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("Optional. Choose how much detail the sample answer starts with.", color = LightSubtle, fontSize = 14.sp, lineHeight = 21.sp)
        Spacer(Modifier.height(20.dp))
        GlassPanel {
            Text("Answer style", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            AnswerStyle.entries.forEach { choice ->
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.RadioButton) { onStyle(choice) }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = style == choice, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = Accent))
                    Spacer(Modifier.width(6.dp))
                    Text(choice.label, color = Ink, fontSize = 14.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Stored only on this device, from your selection. No chats or personal facts are saved. Choose No preference to remove it.", color = Subtle, fontSize = 12.sp, lineHeight = 18.sp)
        }
        Spacer(Modifier.height(16.dp))
        PrimaryButton("Back to Voxa", onBack)
        Spacer(Modifier.height(12.dp))
        TextButton(onClick = onDeveloperPreview) { Text("Developer preview", color = Subtle, fontSize = 12.sp) }
        Spacer(Modifier.height(20.dp))
    }
}
