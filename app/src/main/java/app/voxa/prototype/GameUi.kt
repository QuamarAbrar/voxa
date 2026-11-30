@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package app.voxa.prototype

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow

/** Reward purple ("gem"): only XP, streaks and badges use it, so rewards read differently from actions. */
private val Gold = Vx.GemInk   // text/icons on light surfaces
private val GoldInk = Vx.GemInk
private val GemFill = Color(0x1AAF6EFF)
private val GemGradient = Brush.linearGradient(listOf(Vx.Gem, Vx.GemInk))

fun badgeIcon(b: Badge): ImageVector = when (b) {
    Badge.FIRST_DROP -> Icons.Rounded.WaterDrop
    Badge.EXPLORER -> Icons.Rounded.Explore
    Badge.FINISHER -> Icons.Rounded.TaskAlt
    Badge.DEEP_DIVER -> Icons.Rounded.Timer
    Badge.WORDSMITH -> Icons.Rounded.EditNote
    Badge.DECIDER -> Icons.Rounded.Balance
    Badge.NAVIGATOR -> Icons.Rounded.NearMe
    Badge.HANDS_FREE -> Icons.Rounded.TouchApp
    Badge.COMBO -> Icons.Rounded.Bolt
    Badge.SWEEP -> Icons.Rounded.Stars
    Badge.CURRENT_3 -> Icons.Rounded.Waves
    Badge.CURRENT_7 -> Icons.Rounded.Tsunami
    Badge.RIVER -> Icons.Rounded.EmojiEvents
}

/** Level progress drawn as a ring around [content] (normally the orb). */
@Composable
fun LevelRing(progress: Float, size: Dp, stroke: Dp = 6.dp, content: @Composable BoxScope.() -> Unit) {
    val p by animateFloatAsState(progress.coerceIn(0f, 1f), tween(if (motionEnabled()) 700 else 0), label = "ring")
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = stroke.toPx()
            val inset = w / 2
            val arcSize = Size(this.size.width - w, this.size.height - w)
            drawArc(Color(0x26FFFFFF), 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(w))
            drawArc(Brush.sweepGradient(listOf(Color.White, Vx.Gem, Color.White)), -90f, 360f * p, false, Offset(inset, inset), arcSize, style = Stroke(w, cap = StrokeCap.Round))
        }
        Box(Modifier.padding(stroke * 2), contentAlignment = Alignment.Center, content = content)
    }
}

@Composable
fun XpBar(progress: Float, modifier: Modifier = Modifier, track: Color = Vx.Track) {
    val p by animateFloatAsState(progress.coerceIn(0f, 1f), tween(if (motionEnabled()) 600 else 0), label = "xp")
    Box(modifier.height(8.dp).clip(CircleShape).background(track)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(p).clip(CircleShape).background(Brush.horizontalGradient(listOf(Vx.Ink, Vx.Gem))))
    }
}

@Composable
fun StreakChip(days: Int, onDark: Boolean = true) {
    Row(
        Modifier.clip(CircleShape).background(if (onDark) Color(0x26FFFFFF) else Vx.Fill).padding(horizontal = 10.dp, vertical = 5.dp)
            .semantics(mergeDescendants = true) { contentDescription = "$days day streak" },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Waves, null, tint = if (days > 0) (if (onDark) Vx.Gem else Gold) else if (onDark) Color(0x99FFFFFF) else Vx.InkSoft, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("$days", style = MaterialTheme.typography.labelLarge, color = if (onDark) Color.White else Vx.Ink)
    }
}

@Composable
fun XpChip(text: String, onDark: Boolean = false) {
    Text(
        text, style = MaterialTheme.typography.labelMedium, color = if (onDark) Color.White else Vx.GemInk,
        modifier = Modifier.clip(CircleShape).background(if (onDark) Color(0x33AF6EFF) else GemFill).padding(horizontal = 9.dp, vertical = 3.dp)
    )
}

/** Compact heads-up display for chat: level, XP bar, streak. */
@Composable
fun HudBar(game: GameState, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val streak = GameRules.liveStreak(game, GameStore.today())
    Row(
        modifier.shadow(1.dp, CircleShape).clip(CircleShape).background(Color.White).border(1.dp, Vx.Hairline, CircleShape).clickable(onClickLabel = "Open trophy room", onClick = onClick)
            .padding(start = 4.dp, end = 10.dp, top = 4.dp, bottom = 4.dp)
            .semantics(mergeDescendants = true) { contentDescription = "Level ${game.level.number} ${game.level.name}, ${game.xp} XP, $streak day streak" },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(GemGradient), contentAlignment = Alignment.Center) {
            Text("${game.level.number}", style = MaterialTheme.typography.labelLarge, color = Color.White)
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.width(72.dp)) {
            Text(game.level.name, style = MaterialTheme.typography.labelSmall, color = Vx.Foam, maxLines = 1)
            Spacer(Modifier.height(3.dp))
            XpBar(game.levelProgress, Modifier.fillMaxWidth())
        }
        Spacer(Modifier.width(10.dp))
        Icon(Icons.Rounded.Waves, null, tint = if (streak > 0) Gold else Vx.InkSoft, modifier = Modifier.size(16.dp))
        Text(" $streak", style = MaterialTheme.typography.labelMedium, color = Vx.Foam)
    }
}

/** The goal for the response on screen and what it's worth. */
@Composable
fun QuestStrip(goal: Pair<String, Boolean>?, onDark: Boolean = true) {
    if (goal == null) return
    val (text, done) = goal
    Row(
        Modifier.fillMaxWidth().clip(Vx.Block).background(GemFill)
            .padding(horizontal = 14.dp, vertical = 10.dp).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(if (done) Icons.Rounded.CheckCircle else Icons.Rounded.Flag, null, tint = if (onDark) Gold else GoldInk, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(if (done) "Quest complete" else "Quest", style = MaterialTheme.typography.labelSmall, color = if (onDark) Gold else GoldInk)
        Spacer(Modifier.width(8.dp))
        Text(if (done) "Reward collected" else text, style = MaterialTheme.typography.labelMedium, color = Vx.Ink, modifier = Modifier.weight(1f))
    }
}

/**
 * Floating "+XP" toasts, badge unlocks and the level-up moment (the droplet replays as the new
 * level). Rewards arrive from [rewards]; [onReward] lets the caller refresh its [GameState].
 * [celebrate] = false in the overlay, which has no activity window to host a dialog.
 */
@Composable
fun RewardLayer(rewards: SharedFlow<Reward>, onReward: () -> Unit, modifier: Modifier = Modifier, celebrate: Boolean = true) {
    val haptics = LocalHapticFeedback.current
    var toast by remember { mutableStateOf<Reward?>(null) }
    var toastKey by remember { mutableIntStateOf(0) }
    var levelUp by remember { mutableStateOf<Pair<Level, List<Badge>>?>(null) }
    LaunchedEffect(rewards) {
        rewards.collect { r ->
            onReward()
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            if (r.levelUp != null && celebrate) levelUp = r.levelUp to r.badges
            toast = r; toastKey++
        }
    }
    LaunchedEffect(toastKey) { if (toast != null) { delay(2600); toast = null } }

    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(
            visible = toast != null,
            enter = if (motionEnabled()) slideInVertically { -it } + fadeIn() else fadeIn(tween(0)),
            exit = if (motionEnabled()) slideOutVertically { -it } + fadeOut() else fadeOut(tween(0))
        ) {
            val r = toast ?: return@AnimatedVisibility
            Surface(shape = Vx.Pill, color = Vx.Ink, border = BorderStroke(1.dp, Color(0x29FFFFFF)), shadowElevation = 8.dp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).semantics { liveRegion = LiveRegionMode.Polite }) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("+${r.xp} XP", style = MaterialTheme.typography.titleMedium, color = Vx.Gem)
                        Spacer(Modifier.width(10.dp))
                        Text(r.label, style = MaterialTheme.typography.labelLarge, color = Color.White)
                        if (r.combo >= 2) { Spacer(Modifier.width(10.dp)); ComboChip(r.combo) }
                    }
                    r.quests.forEach { Text("Daily quest done: ${it.title} · +${GameRules.QUEST_BONUS}", style = MaterialTheme.typography.labelMedium, color = Color(0xB3FFFFFF)) }
                    r.levelUp?.takeIf { !celebrate }?.let { Text("Level up! Level ${it.number} · ${it.name}", style = MaterialTheme.typography.labelLarge, color = Vx.Gem) }
                    if (r.badges.isNotEmpty() && (r.levelUp == null || !celebrate)) r.badges.forEach { b ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                            Icon(badgeIcon(b), null, tint = Vx.Gem, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Badge unlocked: ${b.title}", style = MaterialTheme.typography.labelMedium, color = Color.White)
                        }
                    }
                }
            }
        }
    }

    levelUp?.let { (level, badges) -> LevelUpDialog(level, badges) { levelUp = null } }
}

@Composable
fun ComboChip(combo: Int) {
    Row(Modifier.clip(CircleShape).background(Vx.Gem).padding(horizontal = 8.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Bolt, null, tint = Vx.Ink, modifier = Modifier.size(14.dp))
        Text("x$combo", style = MaterialTheme.typography.labelMedium, color = Vx.Ink)
    }
}

@Composable
private fun LevelUpDialog(level: Level, badges: List<Badge>, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = Vx.Panel, color = Color.White, border = BorderStroke(1.dp, Vx.Hairline)) {
            Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                MediaTile(Modifier.height(220.dp)) {
                    AndroidView(factory = { ActivationVisual(it).apply { replay() } }, modifier = Modifier.fillMaxSize())
                }
                Spacer(Modifier.height(16.dp))
                Text("Level up", style = MaterialTheme.typography.labelMedium, color = Gold)
                Spacer(Modifier.height(4.dp))
                Text("Level ${level.number} · ${level.name}", style = MaterialTheme.typography.displaySmall, color = Vx.Foam, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
                Spacer(Modifier.height(6.dp))
                Text(GameRules.levels.getOrNull(level.number)?.let { "Next: ${it.name} at ${it.minXp} XP" } ?: "You reached the deepest level.", style = MaterialTheme.typography.bodyMedium, color = Vx.InkSoft)
                badges.forEach { b ->
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(badgeIcon(b), null, tint = Gold); Spacer(Modifier.width(8.dp))
                        Text("Badge unlocked: ${b.title}", style = MaterialTheme.typography.labelLarge, color = Vx.Ink)
                    }
                }
                Spacer(Modifier.height(18.dp))
                Button(onClick = onDismiss, shape = Vx.Pill, colors = ButtonDefaults.buttonColors(containerColor = Vx.Ink, contentColor = Vx.OnInk), modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Keep going", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

/** Home hub: orb inside the level ring, streak, today's quests, latest badges. */
@Composable
fun HubCard(game: GameState, onOrb: () -> Unit, onTrophies: () -> Unit) {
    val day = GameStore.today()
    val quests = GameRules.questsFor(day)
    val done = if (game.questDay == day) game.questsDone else emptySet()
    val streak = GameRules.liveStreak(game, day)
    Column(Modifier.fillMaxWidth()) {
        MediaTile {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                LevelRing(game.levelProgress, 128.dp) { VoxaOrb(108.dp, OrbMotionMode.Listening, label = "Speak to Voxa", onClick = onOrb) }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text("Level ${game.level.number}", style = MaterialTheme.typography.labelMedium, color = Vx.Gem)
                    Text(game.level.name, style = MaterialTheme.typography.displaySmall, color = Color.White, modifier = Modifier.semantics { heading() })
                    Text(game.next?.let { "${it.minXp - game.xp} XP to ${it.name}" } ?: "Max depth reached", style = MaterialTheme.typography.labelMedium, color = Color(0xB3FFFFFF))
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        StreakChip(streak, onDark = true)
                        Text("${game.xp} XP", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Surface(shape = Vx.Panel, color = Vx.Frost, border = BorderStroke(1.dp, Vx.Hairline), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Flag, null, tint = Gold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Today’s quests", style = MaterialTheme.typography.titleMedium, color = Vx.Foam, modifier = Modifier.weight(1f))
                    Text("${done.size}/3", style = MaterialTheme.typography.labelLarge, color = Gold)
                }
                Spacer(Modifier.height(8.dp))
                quests.forEach { q ->
                    val ok = q.id in done
                    Row(Modifier.padding(vertical = 5.dp).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, if (ok) "Done" else "Not done", tint = if (ok) Gold else Vx.InkSoft, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(q.title, style = MaterialTheme.typography.bodyMedium, color = if (ok) Vx.InkSoft else Vx.Ink, modifier = Modifier.weight(1f))
                        XpChip("+${GameRules.QUEST_BONUS}")
                    }
                }
                Text(if (done.size == 3) "Daily sweep collected · see you tomorrow" else "Finish all three for a +${GameRules.SWEEP_BONUS} XP sweep bonus",
                    style = MaterialTheme.typography.labelSmall, color = Vx.InkSoft, modifier = Modifier.padding(top = 4.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Surface(onClick = onTrophies, shape = Vx.Panel, color = Vx.Frost, border = BorderStroke(1.dp, Vx.Hairline), modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Badges", style = MaterialTheme.typography.titleMedium, color = Vx.Foam)
                Spacer(Modifier.width(10.dp))
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Badge.entries.sortedByDescending { it in game.badges }.take(6).forEach { b -> BadgeCoin(b, b in game.badges, 28.dp) }
                }
                Text("${game.badges.size}/${Badge.entries.size}", style = MaterialTheme.typography.labelLarge, color = Gold)
                Spacer(Modifier.width(8.dp)); GlassButton(Icons.AutoMirrored.Rounded.ArrowForward, "Open trophy room")
            }
        }
    }
}

@Composable
fun BadgeCoin(b: Badge, earned: Boolean, size: Dp, onDark: Boolean = false) {
    val locked = if (onDark) Color(0x1FFFFFFF) else Vx.Fill
    Box(
        Modifier.size(size).clip(CircleShape)
            .background(if (earned) GemGradient else Brush.linearGradient(listOf(locked, locked))),
        contentAlignment = Alignment.Center
    ) {
        Icon(if (earned) badgeIcon(b) else Icons.Rounded.Lock, null, tint = if (earned) Color.White else if (onDark) Color(0x99FFFFFF) else Vx.InkSoft, modifier = Modifier.size(size * 0.55f))
    }
}

/** Full progress view: the level path, stats and every badge with how to earn it. */
@Composable
fun TrophyRoom(game: GameState, onBack: () -> Unit) {
    val streak = GameRules.liveStreak(game, GameStore.today())
    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Vx.Foam) }
            Text("Trophy room", style = MaterialTheme.typography.headlineSmall, color = Vx.Foam, modifier = Modifier.semantics { heading() })
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Stat("Total XP", "${game.xp}", Modifier.weight(1f))
                Stat("Streak", "$streak d", Modifier.weight(1f))
                Stat("Badges", "${game.badges.size}/${Badge.entries.size}", Modifier.weight(1f))
            }
            FrostPanel {
                Text("The dive", style = MaterialTheme.typography.titleMedium, color = Vx.Ink)
                Text("Each level goes a little deeper.", style = MaterialTheme.typography.labelMedium, color = Vx.InkSoft)
                Spacer(Modifier.height(10.dp))
                GameRules.levels.forEach { l ->
                    val reached = game.xp >= l.minXp
                    val current = l == game.level
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(28.dp).clip(CircleShape).background(if (reached) Vx.Ink else Vx.Fill), contentAlignment = Alignment.Center) {
                            Text("${l.number}", style = MaterialTheme.typography.labelMedium, color = if (reached) Color.White else Vx.InkSoft)
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(l.name, style = MaterialTheme.typography.labelLarge, color = if (reached) Vx.Ink else Vx.InkSoft, modifier = Modifier.weight(1f))
                        if (current) XpChip("You’re here") else Text("${l.minXp} XP", style = MaterialTheme.typography.labelMedium, color = Vx.InkSoft)
                    }
                    if (current && game.next != null) XpBar(game.levelProgress, Modifier.fillMaxWidth().padding(start = 40.dp, bottom = 4.dp), Vx.Track)
                }
            }
            FrostPanel {
                Text("Badges", style = MaterialTheme.typography.titleMedium, color = Vx.Ink)
                Spacer(Modifier.height(8.dp))
                Badge.entries.forEach { b ->
                    val earned = b in game.badges
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
                        BadgeCoin(b, earned, 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(b.title, style = MaterialTheme.typography.labelLarge, color = if (earned) Vx.Ink else Vx.InkSoft)
                            Text(b.detail, style = MaterialTheme.typography.labelMedium, color = Vx.InkSoft)
                        }
                        if (earned) Icon(Icons.Rounded.CheckCircle, "Earned", tint = GoldInk) else Text("Locked", style = MaterialTheme.typography.labelSmall, color = Vx.InkSoft)
                    }
                }
            }
            FrostPanel {
                Text("How XP works", style = MaterialTheme.typography.titleMedium, color = Vx.Ink)
                Spacer(Modifier.height(4.dp))
                GameEvent.entries.forEach { e ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                        Text(e.label, style = MaterialTheme.typography.bodyMedium, color = Vx.Ink, modifier = Modifier.weight(1f))
                        Text("+${e.xp}", style = MaterialTheme.typography.labelLarge, color = GoldInk)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Chain actions within 90 seconds for a combo (+20% each, up to double). Each reward counts once per request. Progress stays on this phone.",
                    style = MaterialTheme.typography.labelSmall, color = Vx.InkSoft)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier) {
    Surface(shape = Vx.Block, color = Vx.Frost, border = BorderStroke(1.dp, Vx.Hairline), modifier = modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = Gold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Vx.InkSoft)
        }
    }
}
