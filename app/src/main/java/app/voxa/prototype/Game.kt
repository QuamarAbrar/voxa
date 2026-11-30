package app.voxa.prototype

import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import java.time.LocalDate

/**
 * Voxa's game layer: XP, water-themed levels, a daily streak ("current"), daily quests, badges and
 * combos. Rewards only follow things the user actually did; nothing is bought or timed out.
 * All of it lives in local SharedPreferences and is removed by Preferences → Reset.
 */
enum class GameEvent(val xp: Int, val label: String) {
    ASK(10, "Asked Voxa"),
    DEEPER(5, "Went deeper"),
    PLAN_STEP(5, "Step ticked"),
    PLAN_DONE(30, "Plan cleared"),
    COMPARE_PICK(10, "Decision made"),
    DRAFT_COPIED(15, "Draft shipped"),
    TIMER_DONE(40, "Focus dive complete"),
    GUIDE_DONE(20, "Guide complete"),
    TASK_STEP(10, "Task step done"),
    TASK_DONE(40, "Mission complete")
}

data class Level(val number: Int, val name: String, val minXp: Int)

enum class Badge(val title: String, val detail: String) {
    FIRST_DROP("First drop", "Ask Voxa anything"),
    EXPLORER("Explorer", "Try all 7 kinds of answer"),
    FINISHER("Finisher", "Clear every step of a plan"),
    DEEP_DIVER("Deep diver", "Finish a focus timer"),
    WORDSMITH("Wordsmith", "Copy a draft"),
    DECIDER("Decider", "Pick what matters in a comparison"),
    NAVIGATOR("Navigator", "Complete a screen guide"),
    HANDS_FREE("Hands-free", "Finish a task Voxa did on screen"),
    COMBO("Combo x3", "Chain 3 actions in a row"),
    SWEEP("Daily sweep", "Finish all of today’s quests"),
    CURRENT_3("Steady current", "Use Voxa 3 days in a row"),
    CURRENT_7("Strong current", "Use Voxa 7 days in a row"),
    RIVER("River", "Reach level 5")
}

data class Quest(val id: String, val title: String, val event: GameEvent)

data class GameState(
    val xp: Int = 0,
    val streak: Int = 0,
    val lastDay: Long = -1,
    val kindsTried: Set<String> = emptySet(),
    val badges: Set<Badge> = emptySet(),
    val questDay: Long = -1,
    val questsDone: Set<String> = emptySet(),
    val combo: Int = 0,
    val lastEventAt: Long = 0
) {
    val level get() = GameRules.levelOf(xp)
    val next get() = GameRules.levels.getOrNull(level.number)
    /** 0..1 progress through the current level. */
    val levelProgress get() = next?.let { (xp - level.minXp).toFloat() / (it.minXp - level.minXp) } ?: 1f
}

data class Reward(
    val xp: Int,
    val label: String,
    val combo: Int,
    val badges: List<Badge>,
    val levelUp: Level?,
    val quests: List<Quest>
)

object GameRules {
    val levels = listOf(
        Level(1, "Droplet", 0), Level(2, "Ripple", 60), Level(3, "Stream", 160), Level(4, "Creek", 320),
        Level(5, "River", 520), Level(6, "Lake", 800), Level(7, "Tide", 1150), Level(8, "Ocean", 1600), Level(9, "Abyss", 2200)
    )
    fun levelOf(xp: Int) = levels.last { xp >= it.minXp }

    private val questPool = listOf(
        Quest("ask", "Ask Voxa anything", GameEvent.ASK),
        Quest("step", "Tick a plan step", GameEvent.PLAN_STEP),
        Quest("plan", "Clear a whole plan", GameEvent.PLAN_DONE),
        Quest("compare", "Settle a comparison", GameEvent.COMPARE_PICK),
        Quest("draft", "Ship a draft", GameEvent.DRAFT_COPIED),
        Quest("timer", "Finish a focus dive", GameEvent.TIMER_DONE),
        Quest("guide", "Complete a screen guide", GameEvent.GUIDE_DONE),
        Quest("task", "Let Voxa do a task", GameEvent.TASK_DONE)
    )
    const val QUEST_BONUS = 25
    const val SWEEP_BONUS = 50
    const val COMBO_WINDOW_MS = 90_000L

    /** Three quests a day, always including "ask" so day one is winnable; rotates by date. */
    fun questsFor(day: Long): List<Quest> {
        val rest = questPool.drop(1)
        val start = Math.floorMod(day, rest.size.toLong()).toInt()
        return listOf(questPool[0], rest[start], rest[(start + 3) % rest.size])
    }

    fun apply(s: GameState, e: GameEvent, kind: ResponseKind?, day: Long, now: Long): Pair<GameState, Reward> {
        val streak = when (s.lastDay) { day -> s.streak; day - 1 -> s.streak + 1; else -> 1 }
        val combo = if (now - s.lastEventAt in 0..COMBO_WINDOW_MS) s.combo + 1 else 1
        val todayDone = if (s.questDay == day) s.questsDone else emptySet()
        val newQuests = questsFor(day).filter { it.event == e && it.id !in todayDone }
        val doneAfter = todayDone + newQuests.map { it.id }
        val swept = newQuests.isNotEmpty() && doneAfter.size == 3
        // Combo bonus: +20% per chained action, capped at double.
        val base = e.xp + (e.xp * 0.2 * (combo - 1).coerceAtMost(5)).toInt()
        val gained = base + newQuests.size * QUEST_BONUS + (if (swept) SWEEP_BONUS else 0)
        val kinds = if (kind != null && e == GameEvent.ASK) s.kindsTried + kind.name else s.kindsTried
        val xp = s.xp + gained
        val earned = buildSet {
            if (e == GameEvent.ASK) add(Badge.FIRST_DROP)
            if (kinds.size >= ResponseKind.entries.size) add(Badge.EXPLORER)
            when (e) {
                GameEvent.PLAN_DONE -> add(Badge.FINISHER)
                GameEvent.TIMER_DONE -> add(Badge.DEEP_DIVER)
                GameEvent.DRAFT_COPIED -> add(Badge.WORDSMITH)
                GameEvent.COMPARE_PICK -> add(Badge.DECIDER)
                GameEvent.GUIDE_DONE -> add(Badge.NAVIGATOR)
                GameEvent.TASK_DONE -> add(Badge.HANDS_FREE)
                else -> Unit
            }
            if (combo >= 3) add(Badge.COMBO)
            if (swept) add(Badge.SWEEP)
            if (streak >= 3) add(Badge.CURRENT_3)
            if (streak >= 7) add(Badge.CURRENT_7)
            if (levelOf(xp).number >= 5) add(Badge.RIVER)
        } - s.badges
        val next = s.copy(xp = xp, streak = streak, lastDay = day, kindsTried = kinds, badges = s.badges + earned,
            questDay = day, questsDone = doneAfter, combo = combo, lastEventAt = now)
        val levelUp = levelOf(xp).takeIf { it.number > s.level.number }
        return next to Reward(gained, e.label, combo, earned.toList(), levelUp, newQuests)
    }

    /** Streak shown today: it only survives if yesterday or today had activity. */
    fun liveStreak(s: GameState, day: Long) = if (s.lastDay >= day - 1) s.streak else 0
}

/** Load-modify-save on every event so the app and the overlay service never overwrite each other. */
class GameStore(private val sp: SharedPreferences) {
    fun load() = GameState(
        xp = sp.getInt("game_xp", 0), streak = sp.getInt("game_streak", 0), lastDay = sp.getLong("game_last_day", -1),
        kindsTried = sp.getStringSet("game_kinds", emptySet())!!.toSet(),
        badges = sp.getStringSet("game_badges", emptySet())!!.mapNotNull { n -> Badge.entries.firstOrNull { it.name == n } }.toSet(),
        questDay = sp.getLong("game_quest_day", -1), questsDone = sp.getStringSet("game_quests", emptySet())!!.toSet(),
        combo = sp.getInt("game_combo", 0), lastEventAt = sp.getLong("game_last_at", 0)
    )

    fun award(e: GameEvent, kind: ResponseKind? = null): Reward {
        val (s, r) = GameRules.apply(load(), e, kind, today(), System.currentTimeMillis())
        sp.edit().putInt("game_xp", s.xp).putInt("game_streak", s.streak).putLong("game_last_day", s.lastDay)
            .putStringSet("game_kinds", s.kindsTried).putStringSet("game_badges", s.badges.map { it.name }.toSet())
            .putLong("game_quest_day", s.questDay).putStringSet("game_quests", s.questsDone)
            .putInt("game_combo", s.combo).putLong("game_last_at", s.lastEventAt).apply()
        return r
    }

    fun reset() = sp.edit().apply { sp.all.keys.filter { it.startsWith("game_") }.forEach(::remove) }.apply()

    companion object { fun today() = LocalDate.now().toEpochDay() }
}

/**
 * Turns assistant actions and states into [GameEvent]s, once per request each, so repeating a
 * toggle can't farm XP. Shared by the app screen and the overlay.
 */
class GameTracker(private val store: GameStore) {
    private val _rewards = MutableSharedFlow<Reward>(extraBufferCapacity = 8)
    val rewards: SharedFlow<Reward> = _rewards
    private val earned = mutableSetOf<String>()

    private fun once(key: String, e: GameEvent, kind: ResponseKind? = null) {
        if (earned.add(key)) _rewards.tryEmit(store.award(e, kind))
    }

    fun award(e: GameEvent) = _rewards.tryEmit(store.award(e))

    /** Call before dispatching [action] to the engine; [state] is the state it acts on. */
    fun onAction(action: UserAction, state: AssistantUiState) {
        val payload = (state.phase as? AssistantPhase.Presenting)?.payload
        when (action) {
            is UserAction.Ask -> { earned.clear(); once("ask", GameEvent.ASK, action.kind) }
            is UserAction.SetAnswerDetail -> if (action.detailed) once("deeper", GameEvent.DEEPER)
            is UserAction.TogglePlanStep -> (payload as? PlanPayload)?.let { p ->
                val step = p.steps.firstOrNull { it.id == action.stepId } ?: return
                if (!step.checked) {
                    once("step:${step.id}", GameEvent.PLAN_STEP)
                    if (p.steps.count { !it.checked } == 1) once("plan", GameEvent.PLAN_DONE)
                }
            }
            is UserAction.SetComparePriority -> once("compare", GameEvent.COMPARE_PICK)
            UserAction.DraftCopied -> once("draft", GameEvent.DRAFT_COPIED)
            UserAction.GuideConfirm -> once("guide", GameEvent.GUIDE_DONE)
            else -> Unit
        }
    }

    /** Completion that happens by itself, e.g. a timer reaching zero. */
    fun onState(state: AssistantUiState) {
        val t = (state.phase as? AssistantPhase.Presenting)?.payload as? FocusTimerPayload ?: return
        if (t.stage == FocusTimerStage.Completed && !t.endedEarly && !t.isBreak) once("timer", GameEvent.TIMER_DONE)
    }

    /** What finishing the current response is worth, for the quest strip. */
    fun goal(state: AssistantUiState): Pair<String, Boolean>? = when (val p = (state.phase as? AssistantPhase.Presenting)?.payload) {
        is PlanPayload -> "Clear all ${p.steps.size} steps · +${GameEvent.PLAN_DONE.xp} XP" to ("plan" in earned)
        is FocusTimerPayload -> if (p.isBreak) null else "Finish the dive · +${GameEvent.TIMER_DONE.xp} XP" to ("timer" in earned)
        is DraftPayload -> "Copy it to ship it · +${GameEvent.DRAFT_COPIED.xp} XP" to ("draft" in earned)
        is ComparisonPayload -> "Pick what matters · +${GameEvent.COMPARE_PICK.xp} XP" to ("compare" in earned)
        is ScreenGuidePayload -> "Reach the button · +${GameEvent.GUIDE_DONE.xp} XP" to ("guide" in earned)
        is QuickAnswerPayload -> "Go deeper · +${GameEvent.DEEPER.xp} XP" to ("deeper" in earned)
        else -> null
    }
}
