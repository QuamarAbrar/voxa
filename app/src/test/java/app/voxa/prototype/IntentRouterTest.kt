package app.voxa.prototype

import org.junit.Assert.assertEquals
import org.junit.Test

class IntentRouterTest {
    private fun kind(q: String) = IntentRouter.route(q).kind

    @Test fun everySampleUtteranceRoutesToItsOwnKind() {
        ResponseKind.entries.forEach { assertEquals(it.name, it, kind(it.sampleUtterance)) }
    }

    @Test fun durationsAndFocus() {
        assertEquals(ResponseKind.FOCUS_TIMER, kind("focus for 10 min"))
        assertEquals(10, IntentRouter.route("focus for 10 min").minutes)
        assertEquals(45, IntentRouter.minutesIn("start a 45-minute focus block"))
        assertEquals(90, IntentRouter.minutesIn("timer 99 min"))
        assertEquals(ResponseKind.QUICK_ANSWER, kind("how do I focus better?"))
    }

    @Test fun unknownOrBlankAsksInsteadOfGuessing() {
        assertEquals(ResponseKind.CLARIFY, kind(""))
        assertEquals(ResponseKind.CLARIFY, kind("banana"))
        assertEquals(Confidence.LOW, IntentRouter.route("banana").confidence)
    }

    @Test fun otherPhrasings() {
        assertEquals(ResponseKind.DRAFT, kind("write an email to my landlord"))
        assertEquals(ResponseKind.COMPARISON, kind("compare these two phones"))
        assertEquals(ResponseKind.PLAN, kind("make a checklist for moving"))
        assertEquals(ResponseKind.SCREEN_GUIDE, kind("where is the wifi setting"))
    }
}
