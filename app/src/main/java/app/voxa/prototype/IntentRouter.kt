package app.voxa.prototype

/**
 * Local stand-in for intent classification. Maps a request to one allowlisted [ResponseKind].
 * shortcut: keyword scoring, English only; replace with the backend's intent + confidence.
 */
data class Route(val kind: ResponseKind, val confidence: Confidence, val minutes: Int?, val utterance: String)

object IntentRouter {
    private val minutesRegex = Regex("\\b(\\d{1,2})\\s*-?\\s*(m|min|mins|minute|minutes)\\b")

    private val signals: Map<ResponseKind, List<String>> = mapOf(
        ResponseKind.SCREEN_GUIDE to listOf("screen", "where do i", "where is", "find the", "turn on", "turn off", "tap", "button", "setting", "this app", "here"),
        ResponseKind.COMPARISON to listOf("compare", " vs", "versus", " or ", "which is better", "better option", "should i take", "tradeoff"),
        ResponseKind.DRAFT to listOf("reply", "draft", "message", "email", "text ", "write", "respond", "tell sam", "let them know"),
        ResponseKind.PLAN to listOf("plan", "checklist", "steps", "organize", "organise", "to-do", "todo", "schedule my", "routine"),
        ResponseKind.FOCUS_TIMER to listOf("timer", "pomodoro", "countdown", "focus for", "focus block", "start a focus"),
        ResponseKind.QUICK_ANSWER to listOf("how do", "how can", "why", "what is", "what's", "explain", "tips")
    )

    fun minutesIn(text: String): Int? =
        minutesRegex.find(text.lowercase())?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(1, 90)

    fun route(raw: String): Route {
        val text = raw.trim()
        val q = " ${text.lowercase()} "
        if (text.isEmpty()) return Route(ResponseKind.CLARIFY, Confidence.LOW, null, text)
        val minutes = minutesIn(text)
        val scores = signals.mapValues { (_, words) -> words.count { q.contains(it) } }.toMutableMap()
        // A duration alongside "focus" is a timer request, unless the user explicitly asked to compare options.
        if (minutes != null && q.contains("focus") && !q.contains("compare") && !q.contains(" vs") && !q.contains("versus")) {
            scores[ResponseKind.FOCUS_TIMER] = scores.getValue(ResponseKind.FOCUS_TIMER) + 2
        }
        // Conceptual questions ("Explain...", "What is...") beat incidental noun matches like "Pomodoro".
        if (minutes == null && (q.contains(" explain ") || q.contains(" what is ") || q.contains(" what's ")) &&
            !q.contains(" start ") && !q.contains(" set ") && !q.contains(" run ")) {
            scores[ResponseKind.QUICK_ANSWER] = scores.getValue(ResponseKind.QUICK_ANSWER) + 1
        }
        // A bare question mark only means "answer" when nothing more specific was asked.
        if (q.contains("?") && scores.filterKeys { it != ResponseKind.QUICK_ANSWER }.values.all { it == 0 }) {
            scores[ResponseKind.QUICK_ANSWER] = scores.getValue(ResponseKind.QUICK_ANSWER) + 1
        }
        val ranked = scores.entries.sortedByDescending { it.value }
        val best = ranked[0]
        val runnerUp = ranked[1].value
        return when {
            best.value == 0 -> Route(ResponseKind.CLARIFY, Confidence.LOW, minutes, text)
            best.value == runnerUp -> Route(ResponseKind.CLARIFY, Confidence.LOW, minutes, text)
            best.value - runnerUp == 1 && best.value == 1 -> Route(best.key, Confidence.MEDIUM, minutes, text)
            else -> Route(best.key, Confidence.HIGH, minutes, text)
        }
    }
}
