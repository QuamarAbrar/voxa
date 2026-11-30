@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package app.voxa.prototype

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar

/**
 * Home in the stage language: night-water ground, the orb inside its level ring as the hero, and
 * everything else floating on the ground (no cards). Same lit-glass controls as the overlay.
 */
@Composable
fun FloatingHome(
    game: GameState, lastKind: ResponseKind?, lastRequest: String?, overlayAllowed: Boolean, controlOn: Boolean,
    personalization: PersonalizationContext = PersonalizationContext(),
    onAsk: (ResponseKind, String) -> Unit, onAskTyped: (String) -> Unit, onSpeak: () -> Unit, onTask: (String) -> Unit,
    onSettings: () -> Unit, onConnections: () -> Unit, onOverlay: () -> Unit, onTrophies: () -> Unit
) {
    val greeting = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) { in 5..11 -> "Good morning"; in 12..16 -> "Good afternoon"; else -> "Good evening" }
    val day = GameStore.today()
    val quests = GameRules.questsFor(day)
    val done = if (game.questDay == day) game.questsDone else emptySet()
    val streak = GameRules.liveStreak(game, day)

    Box(Modifier.fillMaxSize().stageBackdrop(glowFromTop = 300.dp, opaque = true)) {
        Column(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 8.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                VoxaWordmark(24.dp, Color.White)
                Spacer(Modifier.weight(1f))
                GlassIcon(Icons.Rounded.Apps, "Apps, browser and screen control", 40.dp, onConnections)
                GlassIcon(Icons.Rounded.Tune, "Preferences", 40.dp, onSettings)
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
                // Hero: the orb inside its level ring; tap to speak.
                Box(Modifier.fillMaxWidth().padding(top = 18.dp).floatIn(0), contentAlignment = Alignment.Center) {
                    LevelRing(game.levelProgress, 212.dp, 5.dp) { VoxaOrb(176.dp, OrbMotionMode.Listening, label = "Speak to Voxa", onClick = onSpeak) }
                }
                Text(greeting, style = MaterialTheme.typography.labelLarge, color = Text50, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 22.dp).floatIn(1))
                Text("What can I take off your mind?", style = MaterialTheme.typography.displaySmall.copy(fontSize = 30.sp, lineHeight = 35.sp), color = Text100,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 4.dp).floatIn(2).semantics { heading() })
                // Level line: one quiet sentence, tappable into the trophy room.
                Row(
                    Modifier.align(Alignment.CenterHorizontally).padding(top = 14.dp).floatIn(3).clip(CircleShape).clickable(onClickLabel = "Open trophy room", onClick = onTrophies)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Level ${game.level.number} · ${game.level.name}", style = MaterialTheme.typography.labelLarge, color = Color(0xFFD9C2FF))
                    Text(game.next?.let { "  ·  ${it.minXp - game.xp} XP to ${it.name}" } ?: "  ·  max depth", style = MaterialTheme.typography.labelMedium, color = Text50)
                    Spacer(Modifier.width(10.dp))
                    Icon(Icons.Rounded.Waves, null, tint = if (streak > 0) Vx.Gem else Text50, modifier = Modifier.size(15.dp))
                    Text(" $streak", style = MaterialTheme.typography.labelMedium, color = Text100)
                }

                Section("Today’s quests", "${done.size}/3", 4)
                quests.forEachIndexed { i, q ->
                    val ok = q.id in done
                    Row(Modifier.floatIn(5 + i).fillMaxWidth().heightIn(min = 48.dp).semantics(mergeDescendants = true) { stateDescription = if (ok) "Done" else "Not done" },
                        verticalAlignment = Alignment.CenterVertically) {
                        TactileCheck(ok)
                        Spacer(Modifier.width(14.dp))
                        Text(q.title, style = MaterialTheme.typography.bodyLarge, color = if (ok) Text50 else Text100, modifier = Modifier.weight(1f))
                        Text("+${GameRules.QUEST_BONUS}", style = MaterialTheme.typography.labelLarge, color = Color(0xFFD9C2FF))
                    }
                }
                Row(Modifier.floatIn(8).fillMaxWidth().clip(CircleShape).clickable(onClickLabel = "Open trophy room", onClick = onTrophies).padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Badge.entries.sortedByDescending { it in game.badges }.take(6).forEach { b -> BadgeCoin(b, b in game.badges, 30.dp, onDark = true) }
                    }
                    Text("${game.badges.size}/${Badge.entries.size} badges", style = MaterialTheme.typography.labelMedium, color = Text70)
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = Text50, modifier = Modifier.padding(start = 6.dp).size(16.dp))
                }

                if (lastKind != null) {
                    Section("Pick up where you left off", null, 9)
                    val u = lastRequest ?: lastKind.sampleUtterance
                    Starter(lastKind.label, u, xpFor(lastKind), 10, Icons.Rounded.History) { onAsk(lastKind, u) }
                }
                Section(if (personalization.isActive) "For you · ${personalization.connectedApps.size} app(s)" else "Try", null, 11)
                VoxaPersonalization.tailoredStarters(personalization, lastKind).forEachIndexed { i, s ->
                    Starter(s.label, s.utterance, xpFor(s.kind), 12 + i) { onAsk(s.kind, s.utterance) }
                }
                Starter("Mission", SAMPLE_TASK, "+${GameEvent.TASK_DONE.xp + 2 * GameEvent.TASK_STEP.xp}", 19, Icons.Rounded.TouchApp) { onTask(SAMPLE_TASK) }

                FlowRow(Modifier.padding(top = 22.dp, bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassChip(if (overlayAllowed) "Voxa over any app" else "Set up Voxa over any app", icon = Icons.Rounded.Layers, order = 20, onClick = onOverlay)
                    GlassChip(if (controlOn) "Screen control on" else "Connect apps", icon = Icons.Rounded.Apps, order = 21, onClick = onConnections)
                }
            }
            StageInput("Ask Voxa or tap mic…", leading = {
                Icon(
                    Icons.Rounded.Mic,
                    contentDescription = "Speak to Voxa",
                    tint = Text70,
                    modifier = Modifier
                        .padding(end = 10.dp)
                        .size(22.dp)
                        .clickable(role = Role.Button, onClick = onSpeak)
                )
            }, onSend = onAskTyped)
        }
    }
}

@Composable
private fun Section(title: String, trailing: String?, order: Int) {
    Row(Modifier.floatIn(order).fillMaxWidth().padding(top = 30.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = Text50, modifier = Modifier.weight(1f).semantics { heading() })
        if (trailing != null) Text(trailing, style = MaterialTheme.typography.labelLarge, color = Color(0xFFD9C2FF))
    }
}

/** A request you can start: kind, your words, what it's worth. Floats on the ground; the arrow is the only glass. */
@Composable
private fun Starter(kind: String, utterance: String, xp: String, order: Int, icon: ImageVector = Icons.AutoMirrored.Rounded.ArrowForward, onClick: () -> Unit) {
    Row(
        Modifier.floatIn(order).fillMaxWidth().clip(Vx.Block).clickable(role = Role.Button, onClick = onClick).heightIn(min = 60.dp).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(kind, style = MaterialTheme.typography.labelMedium, color = Text50)
            Text("“$utterance”", style = MaterialTheme.typography.bodyLarge, color = Text100)
        }
        Text(xp, style = MaterialTheme.typography.labelLarge, color = Color(0xFFD9C2FF), modifier = Modifier.padding(horizontal = 10.dp))
        Box(Modifier.size(32.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(GlassTop, GlassBottom))), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Text100, modifier = Modifier.size(16.dp))
        }
    }
}
