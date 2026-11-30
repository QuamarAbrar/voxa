@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package app.voxa.prototype

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/*
 * The stage: Voxa as a full-screen overlay. No panels or cards. A deep scrim rises from the bottom,
 * the orb sits at the bottom and stays until the user taps empty screen, and every element floats
 * in on its own with a short staggered spring.
 *
 * One depth language for everything that's tappable: "lit glass" (a translucent fill brighter at
 * the top, a 1dp rim that catches light at the top edge, and a soft drop shadow). One primary
 * action per view is solid "lumen" white. Purple stays reserved for rewards.
 */

internal val Text100 = Color.White
internal val Text70 = Color(0xB3FFFFFF)
internal val Text50 = Color(0x80FFFFFF)
internal val GlassTop = Color(0x2EFFFFFF)
internal val GlassBottom = Color(0x12FFFFFF)
internal val RimTop = Color(0x66FFFFFF)
internal val RimBottom = Color(0x14FFFFFF)
internal val OrbGlow = Color(0xFF3D8BFF)

// ---------------------------------------------------------------- motion

/** Staggered spring entrance: rise, settle, fade in. [order] staggers siblings by 55ms. */
@Composable
fun Modifier.floatIn(order: Int = 0): Modifier {
    if (!motionEnabled()) return this
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) { delay(order * 55L); p.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)) }
    val rise = with(LocalDensity.current) { 22.dp.toPx() }
    return graphicsLayer {
        val v = p.value
        alpha = v.coerceIn(0f, 1f)
        translationY = (1f - v) * rise
        scaleX = 0.94f + 0.06f * v; scaleY = scaleX
    }
}

@Composable
private fun pressScale(source: MutableInteractionSource): Float {
    val pressed by source.collectIsPressedAsState()
    return animateFloatAsState(if (pressed && motionEnabled()) 0.95f else 1f, spring(stiffness = Spring.StiffnessHigh), label = "press").value
}

// ---------------------------------------------------------------- components

/** Lit-glass pill: the only secondary control on the stage. [selected] turns it solid. */
@Composable
fun GlassChip(label: String, modifier: Modifier = Modifier, selected: Boolean = false, icon: ImageVector? = null, order: Int = 0, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val s = pressScale(source)
    Row(
        modifier.floatIn(order).graphicsLayer { scaleX = s; scaleY = s }
            .then(if (selected) Modifier.shadow(6.dp, CircleShape, ambientColor = Color.Black, spotColor = Color.White) else Modifier)
            .clip(CircleShape)
            .background(if (selected) Brush.verticalGradient(listOf(Color.White, Color(0xFFE7E9F0))) else Brush.verticalGradient(listOf(GlassTop, GlassBottom)))
            .border(BorderStroke(1.dp, Brush.verticalGradient(listOf(RimTop, RimBottom))), CircleShape)
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .semantics { if (selected) stateDescription = "Selected" }
            .heightIn(min = 44.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) { Icon(icon, null, tint = if (selected) Vx.Ink else Text100, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(7.dp)) }
        Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) Vx.Ink else Text100, maxLines = 1)
    }
}

/** The one primary action per view: solid light with a soft glow under it. */
@Composable
fun LumenButton(label: String, modifier: Modifier = Modifier, icon: ImageVector? = null, order: Int = 0, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val s = pressScale(source)
    Row(
        modifier.floatIn(order).graphicsLayer { scaleX = s; scaleY = s }
            .shadow(8.dp, CircleShape, ambientColor = OrbGlow, spotColor = Color.White)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFE4E7EF))))
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .heightIn(min = 54.dp).padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) { Icon(icon, null, tint = Vx.Ink, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
        Text(label, style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp), color = Vx.Ink)
    }
}

@Composable
fun GhostAction(label: String, modifier: Modifier = Modifier, color: Color = Text70, order: Int = 0, onClick: () -> Unit) {
    Box(
        modifier.floatIn(order).clip(CircleShape).clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) { Text(label, style = MaterialTheme.typography.labelLarge, color = color) }
}

/** Round lit-glass icon button (close, add, remove). */
@Composable
fun GlassIcon(icon: ImageVector, label: String, size: Dp = 40.dp, onClick: () -> Unit) {
    Box(Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = label, onClick = onClick), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(size).clip(CircleShape)
                .background(Brush.verticalGradient(listOf(GlassTop, GlassBottom)))
                .border(BorderStroke(1.dp, Brush.verticalGradient(listOf(RimTop, RimBottom))), CircleShape),
            contentAlignment = Alignment.Center
        ) { Icon(icon, label, tint = Text100, modifier = Modifier.size(size * 0.45f)) }
    }
}

@Composable
internal fun Kicker(text: String, order: Int = 0) =
    Text(text, style = MaterialTheme.typography.labelMedium, color = Text50, modifier = Modifier.floatIn(order))

@Composable
private fun Headline(text: String, order: Int = 0) =
    Text(text, style = MaterialTheme.typography.displaySmall.copy(fontSize = 30.sp, lineHeight = 34.sp), color = Text100,
        modifier = Modifier.floatIn(order).semantics { heading() })

@Composable
private fun Basis(text: String, order: Int) =
    Text(text, style = MaterialTheme.typography.labelSmall, color = Text50, modifier = Modifier.floatIn(order).padding(top = 14.dp))

@Composable
private fun Notice(text: String?) {
    if (text == null) return
    Row(Modifier.floatIn(1).padding(top = 6.dp).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }, verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Check, null, tint = Color(0xFF7BE0B0), modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = Color(0xFF7BE0B0))
    }
}

@Composable
private fun Chips(content: @Composable FlowRowScope.() -> Unit) =
    FlowRow(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)

// ---------------------------------------------------------------- stage

/** The night-water ground: a deep scrim with the orb's light blooming from [glowFromBottom] (or [glowFromTop]). */
fun Modifier.stageBackdrop(glowFromBottom: Dp? = null, glowFromTop: Dp? = null, opaque: Boolean = false): Modifier =
    (if (opaque) background(Brush.verticalGradient(listOf(Color(0xFF0B0F1A), Color(0xFF05070D), Color(0xFF03040A))))
     else background(Brush.verticalGradient(0f to Color(0x99040509), 0.4f to Color(0xD9050710), 1f to Color(0xF5040509))))
        .drawBehind {
            val y = glowFromBottom?.let { size.height - it.toPx() } ?: glowFromTop?.toPx() ?: return@drawBehind
            val c = Offset(size.width / 2, y)
            drawCircle(Brush.radialGradient(listOf(OrbGlow.copy(alpha = 0.32f), Color.Transparent), center = c, radius = size.width * 0.8f), radius = size.width * 0.8f, center = c)
        }

/**
 * Full-screen Voxa. Taps on empty screen call [onDismiss]; the content and the orb keep their
 * own taps. [header] sits top-left (level HUD), [footer] under the orb (typing, in-app only).
 */
@Composable
fun VoxaStage(
    orbMode: OrbMotionMode,
    status: String?,
    onDismiss: () -> Unit,
    onOrb: () -> Unit,
    /** In-app, the droplet lands and becomes the orb each time this changes; null keeps a still orb (the overlay plays its own full-screen drop). */
    dropToken: Int? = null,
    header: @Composable () -> Unit = {},
    footer: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    val appear by animateFloatAsState(1f, tween(if (motionEnabled()) 320 else 0), label = "stage")
    Box(Modifier.fillMaxSize()) {
        // Scrim + glow. Tapping anywhere on it closes Voxa.
        Box(
            Modifier.fillMaxSize().graphicsLayer { alpha = appear }
                .stageBackdrop(glowFromBottom = 120.dp)
                .pointerInput(Unit) { detectTapGestures { onDismiss() } }
                .semantics { contentDescription = "Close Voxa"; onClick("Close Voxa") { onDismiss(); true } }
        )
        Column(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                header()
                Spacer(Modifier.weight(1f))
                GlassIcon(Icons.Rounded.Close, "Close Voxa", onClick = onDismiss)
            }
            Spacer(Modifier.weight(1f))
            // Content floats; taps between elements are swallowed so only empty screen closes.
            Column(
                Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(rememberScrollState())
                    .pointerInput(Unit) { detectTapGestures { } }.padding(horizontal = 24.dp),
                content = content
            )
            Spacer(Modifier.height(18.dp))
            if (status != null) Text(status, style = MaterialTheme.typography.labelMedium, color = Text70, maxLines = 1,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(horizontal = 24.dp).semantics { liveRegion = LiveRegionMode.Polite })
            Box(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp), contentAlignment = Alignment.Center) {
                if (dropToken != null) Box(
                    Modifier.size(width = 240.dp, height = 170.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = "Speak to Voxa", onClick = onOrb)
                        .semantics { contentDescription = "Voxa orb" }
                ) {
                    key(dropToken) { androidx.compose.ui.viewinterop.AndroidView(factory = { ActivationVisual(it).apply { replay() } }, update = { it.setMode(orbMode) }, modifier = Modifier.fillMaxSize()) }
                } else VoxaOrb(84.dp, orbMode, label = "Speak to Voxa", onClick = onOrb)
            }
            footer()
        }
    }
}

/** Slim lit-glass input under the orb (in-app only; the system overlay never takes the keyboard). */
@Composable
fun StageInput(placeholder: String = "Ask a follow-up…", leading: @Composable () -> Unit = {}, onSend: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    fun send() { if (text.isNotBlank()) { onSend(text); text = "" } }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).clip(CircleShape)
            .background(Brush.verticalGradient(listOf(GlassTop, GlassBottom)))
            .border(BorderStroke(1.dp, Brush.verticalGradient(listOf(RimTop, RimBottom))), CircleShape)
            .heightIn(min = 52.dp).padding(start = 20.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        leading()
        Box(Modifier.weight(1f)) {
            if (text.isEmpty()) Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = Text50)
            BasicTextField(
                text, { text = it }, singleLine = true, textStyle = MaterialTheme.typography.bodyLarge.copy(color = Text100), cursorBrush = SolidColor(Text100),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { send() }),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = placeholder }
            )
        }
        GlassIcon(Icons.AutoMirrored.Rounded.Send, "Send", 36.dp, ::send)
    }
}

/** Glass level pill for the stage header. */
@Composable
fun StageHud(game: GameState, onClick: () -> Unit) {
    val streak = GameRules.liveStreak(game, GameStore.today())
    Row(
        Modifier.floatIn().clip(CircleShape)
            .background(Brush.verticalGradient(listOf(GlassTop, GlassBottom)))
            .border(BorderStroke(1.dp, Brush.verticalGradient(listOf(RimTop, RimBottom))), CircleShape)
            .clickable(onClickLabel = "Open trophy room", onClick = onClick)
            .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp)
            .semantics(mergeDescendants = true) { contentDescription = "Level ${game.level.number} ${game.level.name}, ${game.xp} XP, $streak day streak" },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Vx.Gem, Vx.GemInk))), contentAlignment = Alignment.Center) {
            Text("${game.level.number}", style = MaterialTheme.typography.labelLarge, color = Color.White)
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.width(64.dp)) {
            Text(game.level.name, style = MaterialTheme.typography.labelSmall, color = Text100, maxLines = 1)
            Spacer(Modifier.height(3.dp))
            Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(Color(0x26FFFFFF))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(game.levelProgress.coerceIn(0f, 1f)).clip(CircleShape).background(Brush.horizontalGradient(listOf(Color.White, Vx.Gem))))
            }
        }
        Spacer(Modifier.width(10.dp))
        Icon(Icons.Rounded.Waves, null, tint = if (streak > 0) Vx.Gem else Text50, modifier = Modifier.size(15.dp))
        Text(" $streak", style = MaterialTheme.typography.labelMedium, color = Text100)
    }
}

/** The quest for the response on screen, as a floating line (no strip, no box). */
@Composable
fun StageQuest(goal: Pair<String, Boolean>?) {
    if (goal == null) return
    Row(Modifier.floatIn(0).padding(bottom = 10.dp).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }, verticalAlignment = Alignment.CenterVertically) {
        Icon(if (goal.second) Icons.Rounded.CheckCircle else Icons.Rounded.Flag, null, tint = Vx.Gem, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(6.dp))
        Text(if (goal.second) "Quest complete · reward collected" else goal.first, style = MaterialTheme.typography.labelMedium, color = Color(0xFFD9C2FF))
    }
}

/** Status line under the content, from the assistant phase. */
fun stageStatus(state: AssistantUiState): String? = when (val p = state.phase) {
    is AssistantPhase.Listening -> "Listening · simulated"
    is AssistantPhase.Thinking -> p.statusLabel
    is AssistantPhase.Speaking -> null
    else -> null
}

fun orbModeOf(state: AssistantUiState) = when (state.phase) {
    is AssistantPhase.Thinking -> OrbMotionMode.Thinking
    is AssistantPhase.Speaking -> OrbMotionMode.Speaking
    else -> OrbMotionMode.Listening
}

// ---------------------------------------------------------------- responses

/**
 * Renders any [AssistantPhase] as floating elements. [compact] is the system overlay: no text
 * fields (it never takes keyboard focus from the app below).
 */
@Composable
fun StageResponse(state: AssistantUiState, onAction: (UserAction) -> Unit, compact: Boolean, onTypeInstead: () -> Unit = {}, onTask: ((String) -> Unit)? = null) {
    AnimatedContent(
        targetState = state.phase::class to ((state.phase as? AssistantPhase.Presenting)?.payload?.kind),
        transitionSpec = { fadeIn(tween(if (motionEnabled()) 200 else 0)) togetherWith fadeOut(tween(if (motionEnabled()) 120 else 0)) },
        label = "response"
    ) { _ ->
        Column(Modifier.fillMaxWidth()) {
            when (val phase = state.phase) {
                AssistantPhase.Idle -> Headline(state.notice ?: "What can I take off your mind?")
                is AssistantPhase.Listening -> { Kicker("You"); Headline(phase.transcript.trim().let { t -> if (t.startsWith("“")) t else "“$t”" }, 1); Chips { GlassChip("Cancel", order = 2) { onAction(UserAction.Cancel) } } }
                is AssistantPhase.Thinking -> { Kicker("You"); Headline(phase.transcript.trim().let { t -> if (t.startsWith("“")) t else "“$t”" }, 1); Chips { GlassChip("Stop", order = 2) { onAction(UserAction.Cancel) } } }
                is AssistantPhase.Speaking -> Headline(phase.spokenLine)
                is AssistantPhase.Error -> {
                    Kicker("Something went wrong"); Headline(phase.error.title, 1)
                    Text(phase.error.message, style = MaterialTheme.typography.bodyLarge, color = Text70, modifier = Modifier.floatIn(2).padding(top = 8.dp))
                    LumenButton(phase.error.recoveryLabel, Modifier.padding(top = 20.dp), Icons.Rounded.Refresh, 3) { onAction(UserAction.Recover) }
                }
                is AssistantPhase.Fallback -> {
                    Kicker("Text-only answer"); Headline(phase.payload.title, 1)
                    Text(phase.payload.body, style = MaterialTheme.typography.bodyLarge, color = Text70, modifier = Modifier.floatIn(2).padding(top = 8.dp))
                    Chips { GlassChip(phase.payload.recoveryLabel, order = 3) { onAction(UserAction.Recover) } }
                }
                is AssistantPhase.Presenting -> when (val p = phase.payload) {
                    is QuickAnswerPayload -> Answer(p, state.notice, onAction)
                    is PlanPayload -> Plan(p, state.notice, onAction, compact)
                    is ComparisonPayload -> Compare(p, state.notice, onAction)
                    is DraftPayload -> Draft(p, onAction, compact, onTask)
                    is FocusTimerPayload -> Timer(p, onAction)
                    is ScreenGuidePayload -> Guide(p, onAction, compact)
                    is ClarifyPayload -> Clarify(p, onAction, compact, onTypeInstead)
                    is FallbackTextPayload -> Text(p.body, color = Text100)
                }
            }
        }
    }
}

@Composable
private fun Answer(p: QuickAnswerPayload, notice: String?, onAction: (UserAction) -> Unit) {
    Kicker("Answer")
    Text(p.answer, style = MaterialTheme.typography.displaySmall.copy(fontSize = 24.sp, lineHeight = 31.sp), color = Text100, modifier = Modifier.floatIn(1).padding(top = 4.dp))
    Notice(notice)
    if (p.detailed) p.detail.forEachIndexed { i, line ->
        Row(Modifier.floatIn(2 + i).padding(top = 12.dp)) {
            Text("${i + 1}", style = MaterialTheme.typography.labelLarge, color = Text50, modifier = Modifier.width(22.dp))
            Text(line, style = MaterialTheme.typography.bodyLarge, color = Text70)
        }
    }
    if (p.showExample) Text("e.g. ${p.example}", style = MaterialTheme.typography.bodyLarge, color = Text70, modifier = Modifier.floatIn(3).padding(top = 14.dp))
    Chips {
        GlassChip(if (p.detailed) "Keep it brief" else "More detail", order = 4) { onAction(UserAction.SetAnswerDetail(!p.detailed)) }
        GlassChip(if (p.showExample) "Hide example" else "Example", order = 5) { onAction(UserAction.ToggleAnswerExample) }
        GlassChip("15m focus", icon = Icons.Rounded.Timer, order = 6) { onAction(UserAction.Ask(ResponseKind.FOCUS_TIMER, "Start a 15 minute focus timer", 15, withActivation = false)) }
    }
    Basis(p.meta.basis, 7)
}

@Composable
private fun Plan(p: PlanPayload, notice: String?, onAction: (UserAction) -> Unit, compact: Boolean) {
    val done = p.steps.count { it.checked }
    Kicker(if (p.steps.isNotEmpty() && done == p.steps.size) "Plan · all done" else "Plan · $done of ${p.steps.size}")
    Headline(p.title, 1)
    Notice(notice)
    Spacer(Modifier.height(10.dp))
    val next = p.nextStep
    p.steps.forEachIndexed { i, step ->
        val isNext = step.id == next?.id
        Row(
            Modifier.floatIn(2 + i).fillMaxWidth().clip(RoundedCornerShape(14.dp))
                .clickable(role = Role.Checkbox) { onAction(UserAction.TogglePlanStep(step.id)) }
                .semantics(mergeDescendants = true) { stateDescription = if (step.checked) "Done" else if (isNext) "Next step" else "Not done" }
                .heightIn(min = 52.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TactileCheck(step.checked)
            Spacer(Modifier.width(14.dp))
            Text(
                step.label, modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                style = if (isNext) MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp) else MaterialTheme.typography.bodyLarge,
                color = if (step.checked) Text50 else if (isNext) Text100 else Text70,
                textDecoration = if (step.checked) TextDecoration.LineThrough else null
            )
            if (!compact) Box(Modifier.size(44.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = "Remove ${step.label}") { onAction(UserAction.RemovePlanStep(step.id)) }, contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Close, "Remove ${step.label}", tint = Text50, modifier = Modifier.size(16.dp))
            }
        }
    }
    if (p.steps.isEmpty()) Text("Nothing left. Add a step or restore the plan.", style = MaterialTheme.typography.bodyLarge, color = Text70)
    if (!compact) AddStep { onAction(UserAction.AddPlanStep(it)) }
    Chips {
        GlassChip(if (p.shortened) "Full plan" else "Make it shorter", order = 8) { onAction(UserAction.ShortenPlan(!p.shortened)) }
        if (next != null) GlassChip("Focus on next", icon = Icons.Rounded.Timer, order = 9) {
            onAction(UserAction.Ask(ResponseKind.FOCUS_TIMER, "Focus on “${next.label}” for 25 minutes", 25, withActivation = false))
        }
    }
    Basis(p.meta.basis, 10)
}

/** Raised round check: lit glass when open, solid light with an ink tick when done. */
@Composable
internal fun TactileCheck(checked: Boolean) {
    val fill by animateFloatAsState(if (checked) 1f else 0f, spring(dampingRatio = 0.6f), label = "check")
    Box(
        Modifier.size(28.dp).then(if (checked) Modifier.shadow(10.dp, CircleShape, spotColor = Color.White) else Modifier).clip(CircleShape)
            .background(if (checked) Brush.verticalGradient(listOf(Color.White, Color(0xFFE2E5EE))) else Brush.verticalGradient(listOf(GlassTop, GlassBottom)))
            .border(BorderStroke(1.dp, Brush.verticalGradient(listOf(RimTop, RimBottom))), CircleShape),
        contentAlignment = Alignment.Center
    ) { if (checked) Icon(Icons.Rounded.Check, null, tint = Vx.Ink, modifier = Modifier.size(16.dp).graphicsLayer { scaleX = fill; scaleY = fill }) }
}

@Composable
private fun AddStep(onAdd: (String) -> Unit) {
    var draft by remember { mutableStateOf("") }
    Row(Modifier.floatIn(7).fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(28.dp).border(BorderStroke(1.dp, Text50), CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Add, null, tint = Text50, modifier = Modifier.size(16.dp)) }
        Spacer(Modifier.width(14.dp))
        Box(Modifier.weight(1f)) {
            if (draft.isEmpty()) Text("Add a step", style = MaterialTheme.typography.bodyLarge, color = Text50)
            BasicTextField(draft, { draft = it }, singleLine = true, textStyle = MaterialTheme.typography.bodyLarge.copy(color = Text100), cursorBrush = SolidColor(Text100),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { onAdd(draft); draft = "" }),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Add a step" })
        }
        if (draft.isNotBlank()) GlassIcon(Icons.Rounded.Add, "Add step", 30.dp) { onAdd(draft); draft = "" }
    }
}

@Composable
private fun Compare(p: ComparisonPayload, notice: String?, onAction: (UserAction) -> Unit) {
    Kicker("Compare · what matters most?")
    Row(Modifier.padding(top = 10.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Priority.entries.forEachIndexed { i, pr -> GlassChip(pr.label, selected = pr == p.priority, order = 1 + i) { onAction(UserAction.SetComparePriority(pr)) } }
    }
    Notice(notice)
    Row(Modifier.fillMaxWidth().padding(top = 22.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        p.options.forEachIndexed { i, o ->
            val best = o.id == p.recommendedId
            val a by animateFloatAsState(if (best) 1f else 0.45f, tween(if (motionEnabled()) 300 else 0), label = "best")
            Column(Modifier.weight(1f).floatIn(4 + i).graphicsLayer { alpha = a }.semantics(mergeDescendants = true) { if (best) stateDescription = "Recommended" }) {
                Text(if (best) "Best · ${o.name}" else o.name, style = MaterialTheme.typography.labelLarge, color = if (best) Color(0xFFD9C2FF) else Text70)
                Text("${o.minutes}", style = MaterialTheme.typography.displaySmall.copy(fontSize = 64.sp, lineHeight = 64.sp, fontWeight = FontWeight.Light, letterSpacing = (-0.04).sp, fontFeatureSettings = "tnum"), color = Text100)
                Text("min · ${o.minutesNote}", style = MaterialTheme.typography.labelMedium, color = Text70)
                Text("${o.cost} · ${o.effort.lowercase()} effort", style = MaterialTheme.typography.labelMedium, color = Text50, modifier = Modifier.padding(top = 2.dp))
            }
        }
    }
    Text(p.reason, style = MaterialTheme.typography.bodyLarge, color = Text100, modifier = Modifier.floatIn(6).padding(top = 20.dp).semantics { liveRegion = LiveRegionMode.Polite })
    Basis("${p.unknowns} ${p.meta.basis}", 7)
}

@Composable
private fun Draft(p: DraftPayload, onAction: (UserAction) -> Unit, compact: Boolean, onTask: ((String) -> Unit)?) {
    val clipboard = LocalClipboardManager.current
    Kicker("Draft to ${p.recipient} · not sent")
    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        DraftTone.entries.forEachIndexed { i, t -> GlassChip(t.label, selected = t == p.tone && !p.edited, order = 1 + i) { onAction(UserAction.SetDraftTone(t)) } }
    }
    val style = MaterialTheme.typography.displaySmall.copy(fontSize = 24.sp, lineHeight = 32.sp, color = Text100)
    Box(Modifier.floatIn(4).padding(top = 18.dp)) {
        if (compact) Text(p.text, style = style)
        else BasicTextField(p.text, { onAction(UserAction.EditDraft(it)) }, textStyle = style, cursorBrush = SolidColor(Text100),
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Draft to ${p.recipient}, editable" })
    }
    if (p.edited) Text("Edited by you", style = MaterialTheme.typography.labelSmall, color = Text50, modifier = Modifier.padding(top = 6.dp))
    if (onTask != null) {
        // Real sending: hands the draft to a task; each send still waits for "Yes, do it".
        LumenButton("Send as text", Modifier.padding(top = 22.dp), Icons.AutoMirrored.Rounded.Send, 5) { onTask("text ${p.recipient} saying ${p.text}") }
        Chips {
            GlassChip("Email it", icon = Icons.Rounded.Email, order = 6) { onTask("email ${p.recipient} saying ${p.text}") }
            GlassChip("WhatsApp", icon = Icons.Rounded.Chat, order = 7) { onTask("whatsapp ${p.recipient} saying ${p.text}") }
            GlassChip(if (p.stage == DraftStage.COPIED) "Copied" else "Copy", icon = if (p.stage == DraftStage.COPIED) Icons.Rounded.Check else Icons.Rounded.ContentCopy, order = 8) {
                clipboard.setText(AnnotatedString(p.text)); onAction(UserAction.DraftCopied)
            }
        }
    } else LumenButton(if (p.stage == DraftStage.COPIED) "Copied" else "Copy text", Modifier.padding(top = 22.dp), if (p.stage == DraftStage.COPIED) Icons.Rounded.Check else Icons.Rounded.ContentCopy, 5) {
        clipboard.setText(AnnotatedString(p.text)); onAction(UserAction.DraftCopied)
    }
    Basis(if (p.stage == DraftStage.COPIED) "On your clipboard. Voxa didn’t send anything." else p.channelNote, 9)
}

@Composable
private fun Timer(p: FocusTimerPayload, onAction: (UserAction) -> Unit) {
    val mins = p.totalSeconds / 60
    val status = when (p.stage) {
        FocusTimerStage.Ready -> "Ready"
        FocusTimerStage.Running -> if (p.isBreak) "Break" else "Focusing"
        FocusTimerStage.Paused -> "Paused"
        FocusTimerStage.Completed -> if (p.endedEarly) "Ended early" else "Complete"
    }
    Kicker("Focus · $status")
    Text(
        "%02d:%02d".format(p.remainingSeconds / 60, p.remainingSeconds % 60), color = Text100,
        style = MaterialTheme.typography.displaySmall.copy(fontSize = 96.sp, lineHeight = 100.sp, fontWeight = FontWeight.Thin, letterSpacing = (-3).sp, fontFeatureSettings = "tnum"),
        modifier = Modifier.floatIn(1).semantics { contentDescription = "${p.remainingSeconds / 60} minutes ${p.remainingSeconds % 60} seconds remaining, $status" }
    )
    val progress = if (p.totalSeconds == 0) 0f else 1f - p.remainingSeconds / p.totalSeconds.toFloat()
    Box(Modifier.floatIn(2).fillMaxWidth().height(3.dp).clip(CircleShape).background(Color(0x1FFFFFFF))) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(progress).shadow(6.dp, CircleShape, spotColor = Color.White).clip(CircleShape).background(Color.White))
    }
    when (p.stage) {
        FocusTimerStage.Ready -> {
            Chips { listOf(10, 15, 20, 25, 45).forEachIndexed { i, m -> GlassChip("${m}m", selected = m == mins, order = 3 + i) { onAction(UserAction.SetFocusDuration(m)) } } }
            LumenButton("Start ${mins}m", Modifier.fillMaxWidth().padding(top = 20.dp), Icons.Rounded.PlayArrow, 8) { onAction(UserAction.ToggleTimerRunning) }
        }
        FocusTimerStage.Running -> {
            LumenButton("Pause", Modifier.fillMaxWidth().padding(top = 20.dp), Icons.Rounded.Pause, 3) { onAction(UserAction.ToggleTimerRunning) }
            Chips { GlassChip("+5 min", order = 4) { onAction(UserAction.AddFiveMinutes) }; GlassChip("End early", order = 5) { onAction(UserAction.EndTimerEarly) } }
        }
        FocusTimerStage.Paused -> {
            LumenButton("Resume", Modifier.fillMaxWidth().padding(top = 20.dp), Icons.Rounded.PlayArrow, 3) { onAction(UserAction.ToggleTimerRunning) }
            Chips { GlassChip("Reset", order = 4) { onAction(UserAction.ResetTimer) }; GlassChip("End early", order = 5) { onAction(UserAction.EndTimerEarly) } }
        }
        FocusTimerStage.Completed -> {
            if (!p.isBreak) LumenButton("Take a 5m break", Modifier.fillMaxWidth().padding(top = 20.dp), order = 3) { onAction(UserAction.StartShortBreak) }
            Chips { GlassChip(if (p.isBreak) "Back to focus" else "Go again", order = 4) { onAction(UserAction.ResetTimer) } }
        }
    }
    Basis("No alarm — runs while Voxa is open.", 9)
}

@Composable
private fun Guide(p: ScreenGuidePayload, onAction: (UserAction) -> Unit, compact: Boolean) {
    Kicker("Screen guide · simulated")
    when (p.stage) {
        GuideStage.NEEDS_CONTEXT -> {
            Headline(p.spokenSummary, 1)
            Text("Real guidance would need ${p.requiredAccess.replaceFirstChar { it.lowercase() }}. Try it on a sample screen instead.", style = MaterialTheme.typography.bodyLarge, color = Text70, modifier = Modifier.floatIn(2).padding(top = 10.dp))
            LumenButton("Use a sample screen", Modifier.fillMaxWidth().padding(top = 22.dp), order = 3) { onAction(UserAction.GuideUseSampleScreen) }
            GhostAction("Not now", Modifier.fillMaxWidth(), order = 4) { onAction(UserAction.GuideCancel) }
        }
        GuideStage.AMBIGUOUS, GuideStage.PREVIEW -> {
            if (!compact) SampleScreen(p)
            if (p.stage == GuideStage.AMBIGUOUS) {
                Headline("Which one did you mean?", 2)
                Chips { p.candidates.forEachIndexed { i, t -> GlassChip(t.label, icon = Icons.AutoMirrored.Rounded.ArrowForward, order = 3 + i) { onAction(UserAction.GuidePick(t.id)) } } }
            } else {
                val t = p.selected!!
                Headline("Tap “${t.label}”", 2)
                Text("${t.path} · ${if (compact) "the marker shows a sample position" else "lit up above"}", style = MaterialTheme.typography.labelMedium, color = Text70, modifier = Modifier.floatIn(3).padding(top = 6.dp))
                LumenButton("Confirm", Modifier.fillMaxWidth().padding(top = 22.dp), order = 4) { onAction(UserAction.GuideConfirm) }
                GhostAction("Cancel", Modifier.fillMaxWidth(), order = 5) { onAction(UserAction.GuideCancel) }
            }
        }
        GuideStage.CONFIRMED, GuideStage.CANCELLED -> {
            Headline(if (p.stage == GuideStage.CONFIRMED) "Simulated — nothing was tapped." else "Cancelled. Nothing changed.", 1)
            Chips { GlassChip("Start over", icon = Icons.Rounded.Refresh, order = 2) { onAction(UserAction.Ask(ResponseKind.SCREEN_GUIDE, ResponseKind.SCREEN_GUIDE.sampleUtterance, withActivation = false)) } }
        }
    }
}

/** A drawn sample screen floating with depth (never a capture of the device). */
@Composable
private fun SampleScreen(p: ScreenGuidePayload) {
    val sel = p.selected?.id
    val ambiguous = p.stage == GuideStage.AMBIGUOUS
    val shape = RoundedCornerShape(22.dp)
    Column(
        Modifier.floatIn(1).padding(top = 12.dp, bottom = 18.dp).fillMaxWidth().shadow(24.dp, shape).clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF1E222B), Color(0xFF14171D))))
            .border(BorderStroke(1.dp, Brush.verticalGradient(listOf(RimTop, RimBottom))), shape).padding(14.dp)
            .semantics(mergeDescendants = true) { contentDescription = "Sample settings screen. Not your device." }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Wi‑Fi", "Bluetooth", "Dark theme").forEachIndexed { i, l ->
                val hit = i == 2 && (ambiguous || sel == "tile")
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(if (hit) Color.White else Color(0xFF2A2F3A)).padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) { Text(l, color = if (hit) Vx.Ink else Color(0xFFE6EAF0), fontSize = 11.sp, maxLines = 1) }
            }
        }
        Spacer(Modifier.height(8.dp))
        listOf("Network & internet", "Display · Dark theme", "Sound").forEach { l ->
            val hit = l.startsWith("Display") && (ambiguous || sel == "display")
            Text(l, color = if (hit) Vx.Ink else Color(0xFFE6EAF0), fontSize = 13.sp,
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp).clip(RoundedCornerShape(12.dp)).background(if (hit) Color.White else Color.Transparent).padding(horizontal = 12.dp, vertical = 10.dp))
        }
    }
}

@Composable
private fun Clarify(p: ClarifyPayload, onAction: (UserAction) -> Unit, compact: Boolean, onTypeInstead: () -> Unit) {
    Kicker("You said “${p.originalRequest}”")
    Headline(p.question, 1)
    Column(Modifier.padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        p.options.forEachIndexed { i, o ->
            GlassChip(o.label, icon = Icons.AutoMirrored.Rounded.ArrowForward, order = 2 + i) {
                onAction(UserAction.Ask(o.resolvesTo, o.utterance, IntentRouter.minutesIn(o.utterance), withActivation = false))
            }
        }
    }
    if (!compact) GhostAction("Something else — type it", order = 6, onClick = onTypeInstead)
    Basis(p.meta.basis, 7)
}

// ---------------------------------------------------------------- missions

/** An on-screen task, one approved step at a time, as floating elements. */
@Composable
fun StageMission(state: AgentUiState, runner: AgentRunner, onClose: () -> Unit) {
    val finished = state.stage == AgentStage.DONE || state.stage == AgentStage.STOPPED
    Kicker(if (finished) "Mission ended" else "Mission · step ${state.index + 1} of ${state.steps.size}")
    Box(Modifier.floatIn(1).padding(top = 8.dp, bottom = 4.dp).fillMaxWidth().height(3.dp).clip(CircleShape).background(Color(0x1FFFFFFF))) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(if (state.steps.isEmpty()) 0f else state.log.size / state.steps.size.toFloat()).clip(CircleShape).background(Brush.horizontalGradient(listOf(Color.White, Vx.Gem))))
    }
    state.log.forEach { (ok, line) ->
        Text((if (ok) "✓  " else "✕  ") + line, style = MaterialTheme.typography.bodyMedium, color = if (ok) Color(0xFF7BE0B0) else Text50, modifier = Modifier.padding(top = 6.dp))
    }
    Text(state.message, style = MaterialTheme.typography.displaySmall.copy(fontSize = 24.sp, lineHeight = 30.sp),
        color = if (state.sensitive || state.stage == AgentStage.BLOCKED) Color(0xFFFF9C8A) else Text100,
        modifier = Modifier.floatIn(2).padding(top = 12.dp).semantics { liveRegion = LiveRegionMode.Polite })
    state.reward?.let { Text(it, style = MaterialTheme.typography.labelLarge, color = Color(0xFFD9C2FF), modifier = Modifier.floatIn(3).padding(top = 8.dp)) }
    when (state.stage) {
        AgentStage.AWAITING -> {
            LumenButton(if (state.sensitive) "Yes, do it" else "Allow", Modifier.fillMaxWidth().padding(top = 22.dp), order = 3, onClick = runner::allow)
            Chips { GlassChip("Skip", order = 4, onClick = runner::skip); GlassChip("Stop", order = 5, onClick = runner::stop) }
        }
        AgentStage.BLOCKED -> {
            LumenButton("Look again", Modifier.fillMaxWidth().padding(top = 22.dp), Icons.Rounded.Refresh, 3, runner::check)
            Chips { GlassChip("Skip", order = 4, onClick = runner::skip); GlassChip("Stop", order = 5, onClick = runner::stop) }
        }
        AgentStage.CHECKING, AgentStage.RUNNING -> Chips { GlassChip("Stop", order = 3, onClick = runner::stop) }
        AgentStage.DONE, AgentStage.STOPPED -> LumenButton("Done", Modifier.fillMaxWidth().padding(top = 22.dp), order = 3, onClick = onClose)
    }
}

/** Sample switcher for the system overlay, as a floating row of glass chips. */
@Composable
fun StageTryRow(current: ResponseKind?, onAsk: (ResponseKind) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ResponseKind.entries.forEachIndexed { i, k -> GlassChip(k.label, selected = k == current, order = i) { onAsk(k) } }
    }
}
