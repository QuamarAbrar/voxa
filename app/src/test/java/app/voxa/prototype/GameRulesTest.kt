package app.voxa.prototype

import org.junit.Assert.*
import org.junit.Test

class GameRulesTest {
    private val day = 20_000L

    @Test fun firstAskGivesXpBadgeAndQuest() {
        val (s, r) = GameRules.apply(GameState(), GameEvent.ASK, ResponseKind.PLAN, day, 1_000_000)
        assertEquals(GameEvent.ASK.xp + GameRules.QUEST_BONUS, r.xp)
        assertEquals(listOf(Badge.FIRST_DROP), r.badges)
        assertEquals(1, s.streak)
        assertTrue("ask" in s.questsDone)
    }

    @Test fun questOnlyPaysOncePerDay() {
        val (s, _) = GameRules.apply(GameState(), GameEvent.ASK, null, day, 0)
        val (_, r) = GameRules.apply(s, GameEvent.ASK, null, day, 10_000_000)
        assertEquals(GameEvent.ASK.xp, r.xp)
        assertTrue(r.quests.isEmpty())
    }

    @Test fun comboChainsWithinWindowAndResets() {
        var s = GameState()
        var r: Reward? = null
        repeat(3) { i -> GameRules.apply(s, GameEvent.PLAN_STEP, null, day, 1_000L + i * 1_000).let { s = it.first; r = it.second } }
        assertEquals(3, r!!.combo)
        assertTrue(Badge.COMBO in s.badges)
        val (_, late) = GameRules.apply(s, GameEvent.PLAN_STEP, null, day, 10_000_000)
        assertEquals(1, late.combo)
    }

    @Test fun streakGrowsBreaksAndShowsLive() {
        var s = GameRules.apply(GameState(), GameEvent.ASK, null, day, 0).first
        s = GameRules.apply(s, GameEvent.ASK, null, day + 1, 0).first
        s = GameRules.apply(s, GameEvent.ASK, null, day + 2, 0).first
        assertEquals(3, s.streak); assertTrue(Badge.CURRENT_3 in s.badges)
        assertEquals(0, GameRules.liveStreak(s, day + 4))
        assertEquals(1, GameRules.apply(s, GameEvent.ASK, null, day + 5, 0).first.streak)
    }

    @Test fun levelUpAndProgress() {
        val (s, r) = GameRules.apply(GameState(xp = 55), GameEvent.ASK, null, day, 0)
        assertEquals("Ripple", r.levelUp?.name)
        assertTrue(s.levelProgress in 0f..1f)
        assertEquals("Abyss", GameRules.levelOf(99_999).name)
    }

    @Test fun dailyQuestsAreThreeDistinctAndIncludeAsk() {
        (0L..20L).forEach { d -> val q = GameRules.questsFor(day + d); assertEquals(3, q.map { it.id }.toSet().size); assertEquals("ask", q[0].id) }
    }
}
