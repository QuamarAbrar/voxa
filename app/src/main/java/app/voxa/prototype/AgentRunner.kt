package app.voxa.prototype

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Rect
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AppEntry(val pkg: String, val label: String)

/** Which apps the user connected and which browser Voxa opens links in. Stored on this phone only. */
class ConnectionsStore(private val sp: SharedPreferences) {
    val allowed: Set<String> get() = sp.getStringSet("allowed_apps", emptySet())!!.toSet()
    fun setAllowed(pkg: String, on: Boolean) = sp.edit().putStringSet("allowed_apps", if (on) allowed + pkg else allowed - pkg).apply()
    val browser: String? get() = sp.getString("browser", null)
    fun setBrowser(pkg: String) { sp.edit().putString("browser", pkg).apply(); setAllowed(pkg, true) }

    companion object {
        fun launchable(pm: PackageManager, self: String): List<AppEntry> =
            pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                .map { AppEntry(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
                .filter { it.pkg != self }.distinctBy { it.pkg }.sortedBy { it.label.lowercase() }

        fun browsers(pm: PackageManager): List<AppEntry> =
            pm.queryIntentActivities(Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")), PackageManager.MATCH_ALL)
                .map { AppEntry(it.activityInfo.packageName, it.loadLabel(pm).toString()) }.distinctBy { it.pkg }

        /** Exact label first, then prefix, then word-token overlap, then bounded Levenshtein edit distance. */
        fun resolve(apps: List<AppEntry>, name: String): AppEntry? {
            val q = name.trim().lowercase()
            if (q.isEmpty()) return null
            apps.firstOrNull { it.label.equals(q, true) }?.let { return it }
            apps.firstOrNull { it.label.startsWith(q, true) }?.let { return it }
            apps.firstOrNull { it.label.lowercase().contains(q) }?.let { return it }

            val qTokens = q.split(Regex("\\s+")).filter { it.isNotEmpty() }.toSet()
            var best: AppEntry? = null
            var bestScore = 0.0
            for (app in apps) {
                val l = app.label.lowercase()
                val lTokens = l.split(Regex("\\s+")).filter { it.isNotEmpty() }.toSet()
                val overlap = qTokens.intersect(lTokens).size.toDouble() / maxOf(qTokens.size, lTokens.size, 1)
                val maxLen = maxOf(q.length, l.length, 1)
                val sim = 1.0 - (levenshtein(q, l).toDouble() / maxLen)
                val score = maxOf(overlap, sim)
                if (score > bestScore && score >= 0.58) {
                    bestScore = score
                    best = app
                }
            }
            return best
        }

        private fun levenshtein(a: String, b: String): Int {
            val dp = IntArray(b.length + 1) { it }
            for (i in 1..a.length) {
                var prev = dp[0]
                dp[0] = i
                for (j in 1..b.length) {
                    val temp = dp[j]
                    val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                    dp[j] = minOf(dp[j] + 1, dp[j - 1] + 1, prev + cost)
                    prev = temp
                }
            }
            return dp[b.length]
        }
    }
}

enum class AgentStage { CHECKING, AWAITING, BLOCKED, RUNNING, DONE, STOPPED }

data class AgentUiState(
    val command: String,
    val steps: List<AgentStep>,
    val index: Int = 0,
    val stage: AgentStage = AgentStage.CHECKING,
    /** What Voxa will do next, or why it can't. */
    val message: String = "",
    val sensitive: Boolean = false,
    val target: Rect? = null,
    val log: List<Pair<Boolean, String>> = emptyList(),
    /** XP earned so far in this mission, shown in the dock. */
    val xp: Int = 0,
    val reward: String? = null
) {
    val step get() = steps.getOrNull(index)
}

/**
 * Runs a parsed command one step at a time. Each step is checked (connected app? control on?
 * target visible? password field?), shown to the user, and only run after [allow].
 * Results are reported from what Android returned, never assumed.
 */
class AgentRunner(
    private val context: Context,
    private val scope: CoroutineScope,
    command: String,
    steps: List<AgentStep>
) {
    private val store = ConnectionsStore(context.getSharedPreferences("voxa_demo_preferences", Context.MODE_PRIVATE))
    private val game = GameStore(context.getSharedPreferences("voxa_demo_preferences", Context.MODE_PRIVATE))
    private val apps by lazy { ConnectionsStore.launchable(context.packageManager, context.packageName) }
    private val _state = MutableStateFlow(AgentUiState(command, steps))
    val state: StateFlow<AgentUiState> = _state
    private var job: Job? = null
    private var pendingNode: android.view.accessibility.AccessibilityNodeInfo? = null
    private var pendingField: android.view.accessibility.AccessibilityNodeInfo? = null
    private var pendingApp: AppEntry? = null
    private var pendingRecipient: Contacts.Match? = null

    init { check() }

    private fun set(f: AgentUiState.() -> AgentUiState) = _state.update(f)
    private fun awaiting(msg: String, sensitive: Boolean = false, target: Rect? = null) = set { copy(stage = AgentStage.AWAITING, message = msg, sensitive = sensitive, target = target) }
    private fun blocked(msg: String) = set { copy(stage = AgentStage.BLOCKED, message = msg, sensitive = false, target = null) }

    private fun appName(pkg: String?) = apps.firstOrNull { it.pkg == pkg }?.label ?: pkg ?: "this app"

    /** Checks the current step against permissions and the live screen. Retries briefly while an app opens. */
    fun check() {
        job?.cancel()
        val step = _state.value.step ?: return finish()
        set { copy(stage = AgentStage.CHECKING, message = "Checking: ${step.describe}", target = null, sensitive = false) }
        job = scope.launch {
            val control = VoxaControlService.instance
            when (step) {
                is AgentStep.OpenApp -> {
                    val app = ConnectionsStore.resolve(apps, step.name)
                    pendingApp = app
                    when {
                        app == null -> blocked("No app called “${step.name}” is installed.")
                        app.pkg !in store.allowed -> blocked("${app.label} isn’t connected. Connect it in Voxa → Connections, then look again.")
                        else -> awaiting("Open ${app.label}?")
                    }
                }
                is AgentStep.OpenUrl, is AgentStep.WebSearch -> awaiting("${step.describe}? Opens in ${store.browser?.let(::appName) ?: "your default browser"}.")
                is AgentStep.SendSms, is AgentStep.Call, is AgentStep.ComposeEmail, is AgentStep.OpenWhatsApp, is AgentStep.SetAlarm, is AgentStep.SetTimer -> {
                    step.permissions().firstOrNull { !granted(it) }?.let { return@launch blocked("Voxa needs Android’s “${permissionName(it)}” permission for this. Allow it in Voxa, then look again.") }
                    when (step) {
                        is AgentStep.SendSms -> {
                            val c = Contacts.phone(context, step.to) ?: return@launch blocked("No phone number found for “${step.to}”. Use a contact’s name or a number.")
                            pendingRecipient = c
                            awaiting("Send this text to ${c.label}? “${step.body}”", sensitive = true)
                        }
                        is AgentStep.Call -> {
                            val c = Contacts.phone(context, step.to) ?: return@launch blocked("No phone number found for “${step.to}”.")
                            pendingRecipient = c
                            awaiting("Call ${c.label} now?", sensitive = true)
                        }
                        is AgentStep.ComposeEmail -> {
                            val c = Contacts.email(context, step.to) ?: return@launch blocked("No email address found for “${step.to}”.")
                            pendingRecipient = c
                            awaiting("Write this email to ${c.label} in your mail app? Voxa asks again before tapping Send.")
                        }
                        is AgentStep.OpenWhatsApp -> {
                            val c = Contacts.phone(context, step.to) ?: return@launch blocked("No phone number found for “${step.to}”.")
                            pendingRecipient = c
                            awaiting("Open WhatsApp to ${c.label} with this message? Voxa asks again before tapping Send.")
                        }
                        else -> awaiting("${step.describe}? It goes into your Clock app.")
                    }
                }
                else -> {
                    if (control == null) return@launch blocked("Screen control is off. Turn on “Voxa screen control” in Android Accessibility settings.")
                    if (step is AgentStep.Home) return@launch awaiting("Go to the home screen?")
                    // Give an app that's still opening a moment to draw.
                    var pkg: String? = null
                    for (i in 0 until 10) { pkg = control.foregroundPackage(); if (pkg != null && pkg in store.allowed) break; delay(300) }
                    if (pkg == null || pkg !in store.allowed) return@launch blocked("${appName(pkg)} isn’t connected, so Voxa won’t act in it. Connect it in Voxa → Connections.")
                    when (step) {
                        is AgentStep.Tap -> {
                            var node = control.findTarget(step.label)
                            repeat(8) { if (node == null) { delay(300); node = control.findTarget(step.label) } }
                            val n = node ?: return@launch blocked("Couldn’t find “${step.label}” on this screen in ${appName(pkg)}.")
                            pendingNode = n
                            val label = control.labelOf(n).ifBlank { step.label }
                            val risky = AgentCommands.isSensitive(label) || AgentCommands.isSensitive(step.label)
                            awaiting(if (risky) "Tap “$label”? This may send, buy, delete or publish something." else "Tap “$label” in ${appName(pkg)}?", risky, control.boundsOf(n))
                        }
                        is AgentStep.Type -> {
                            val f = control.inputField() ?: return@launch blocked("There’s no text field on this screen.")
                            if (f.isPassword) return@launch blocked("That’s a password field. Voxa never types into password fields — please type it yourself.")
                            pendingField = f
                            awaiting("Type “${step.text}” into ${appName(pkg)}? It replaces what’s in the field.", target = control.boundsOf(f))
                        }
                        is AgentStep.Scroll -> awaiting("${step.describe} in ${appName(pkg)}?")
                        AgentStep.Back -> awaiting("Go back in ${appName(pkg)}?")
                        else -> Unit
                    }
                }
            }
        }
    }

    fun allow() {
        val s = _state.value
        if (s.stage != AgentStage.AWAITING) return
        val step = s.step ?: return
        set { copy(stage = AgentStage.RUNNING, target = null, sensitive = false, message = "Doing: ${step.describe}") }
        job = scope.launch {
            val control = VoxaControlService.instance
            val (ok, what) = runCatching { perform(step, control) }.getOrElse { false to "${step.describe} failed: ${it.message}" }
            val gained = if (ok) game.award(GameEvent.TASK_STEP).xp else 0
            set { copy(log = log + (ok to what), xp = xp + gained) }
            delay(if (step is AgentStep.OpenApp || step is AgentStep.OpenUrl || step is AgentStep.WebSearch) 1200 else 600)
            next()
        }
    }

    private suspend fun perform(step: AgentStep, control: VoxaControlService?): Pair<Boolean, String> = when (step) {
        is AgentStep.SendSms -> pendingRecipient!!.let { c ->
            when (Sender.sms(context, c.value, step.body)) {
                true -> true to "Sent the text to ${c.label} (Android confirmed it left the phone)"
                false -> false to "Android reported the text to ${c.label} failed"
                null -> false to "No confirmation from Android yet — check your Messages app before resending"
            }
        }
        is AgentStep.Call -> pendingRecipient!!.let { c ->
            val safeNumber = AgentCommands.sanitizeDialNumber(c.value)
                ?: return false to "Blocked unsafe or invalid dial number"
            start(Intent(Intent.ACTION_CALL, Uri.parse("tel:$safeNumber")), "Started a call to ${c.label}")
        }
        is AgentStep.ComposeEmail -> pendingRecipient!!.let { c ->
            start(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).putExtra(Intent.EXTRA_EMAIL, arrayOf(c.value))
                .putExtra(Intent.EXTRA_SUBJECT, step.subject).putExtra(Intent.EXTRA_TEXT, step.body), "Opened an email to ${c.label} in your mail app (not sent yet)")
        }
        is AgentStep.OpenWhatsApp -> pendingRecipient!!.let { c ->
            val i = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/${c.value.filter(Char::isDigit)}?text=" + Uri.encode(step.body)))
            if (i.setPackage("com.whatsapp").resolveActivity(context.packageManager) == null) i.setPackage(null)
            start(i, "Opened WhatsApp to ${c.label} (not sent yet)")
        }
        is AgentStep.SetAlarm -> start(Intent(android.provider.AlarmClock.ACTION_SET_ALARM).putExtra(android.provider.AlarmClock.EXTRA_HOUR, step.hour)
            .putExtra(android.provider.AlarmClock.EXTRA_MINUTES, step.minute).putExtra(android.provider.AlarmClock.EXTRA_MESSAGE, "Voxa")
            .putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI, true), "Asked Clock to set an alarm for %d:%02d".format(step.hour, step.minute))
        is AgentStep.SetTimer -> start(Intent(android.provider.AlarmClock.ACTION_SET_TIMER).putExtra(android.provider.AlarmClock.EXTRA_LENGTH, step.seconds)
            .putExtra(android.provider.AlarmClock.EXTRA_MESSAGE, "Voxa").putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI, true), "Asked Clock to start a ${step.seconds / 60} min timer")
        is AgentStep.OpenApp -> {
            val app = pendingApp!!
            val intent = context.packageManager.getLaunchIntentForPackage(app.pkg)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent == null) false to "Couldn’t open ${app.label}" else { context.startActivity(intent); true to "Opened ${app.label}" }
        }
        is AgentStep.OpenUrl -> openLink(step.url, "Asked the browser to open ${step.url}")
        is AgentStep.WebSearch -> openLink("https://www.google.com/search?q=" + Uri.encode(step.query), "Asked the browser to search for “${step.query}”")
        is AgentStep.Tap -> {
            val node = pendingNode?.takeIf { runCatching { it.refresh() }.getOrDefault(false) } ?: control?.findTarget(step.label)
            node?.let { n ->
                val l = control!!.labelOf(n).ifBlank { step.label }
                if (control.tapReliable(n)) true to "Tapped “$l”" else false to "Android didn’t accept the tap on “$l”"
            } ?: (false to "Lost the target")
        }
        is AgentStep.Type -> {
            val field = pendingField?.takeIf { runCatching { it.refresh() }.getOrDefault(false) } ?: control?.inputField()
            field?.let { f ->
                if (!f.isPassword && control!!.type(f, step.text)) true to "Typed “${step.text}”" else false to "The field didn’t accept the text"
            } ?: (false to "Lost the field")
        }
        is AgentStep.Scroll -> if (control!!.scrollReliable(step.down)) true to step.describe.replace("Scroll", "Scrolled") else false to "Nothing on this screen scrolls"
        AgentStep.Back -> if (control!!.back()) true to "Went back" else false to "Back didn’t work"
        AgentStep.Home -> if (control!!.home()) true to "Went home" else false to "Home didn’t work"
    }

    private fun start(intent: Intent, done: String): Pair<Boolean, String> {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (intent.resolveActivity(context.packageManager) == null) return false to "No app on this phone can do that"
        return runCatching { context.startActivity(intent); true to done }.getOrElse { false to "Android blocked it: ${it.message}" }
    }

    private fun granted(p: String) = androidx.core.content.ContextCompat.checkSelfPermission(context, p) == PackageManager.PERMISSION_GRANTED

    private fun openLink(url: String, done: String): Pair<Boolean, String> {
        val uri = Uri.parse(url)
        val scheme = uri.scheme?.lowercase()
        if (scheme !in setOf("https", "http") || uri.host.isNullOrBlank()) {
            return false to "Blocked unsafe link"
        }
        val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        store.browser?.let { b -> if (intent.setPackage(b).resolveActivity(context.packageManager) == null) intent.setPackage(null) }
        return runCatching { context.startActivity(intent); true to done }.getOrElse { false to "No browser could open $url" }
    }

    fun skip() {
        val step = _state.value.step ?: return
        set { copy(log = log + (false to "Skipped: ${step.describe}")) }
        next()
    }

    private fun next() {
        pendingNode = null; pendingField = null; pendingApp = null; pendingRecipient = null
        set { copy(index = index + 1) }
        if (_state.value.step == null) finish() else check()
    }

    private fun finish() {
        job?.cancel()
        val s = _state.value
        val done = s.log.count { it.first }
        val bonus = if (done == s.steps.size && done > 0) game.award(GameEvent.TASK_DONE) else null
        val reward = bonus?.let { r -> buildString {
            append("Mission complete · +${s.xp + r.xp} XP")
            r.levelUp?.let { append(" · Level up: ${it.name}!") }
            r.badges.forEach { append(" · Badge: ${it.title}") }
        } } ?: if (s.xp > 0) "+${s.xp} XP" else null
        set { copy(stage = AgentStage.DONE, target = null, sensitive = false, reward = reward,
            message = when { s.steps.size == 1 && done == 1 -> "Done."; done == s.steps.size -> "Done — all ${s.steps.size} steps."; else -> "Finished: $done of ${s.steps.size} steps done." }) }
    }

    fun stop() {
        job?.cancel()
        set { copy(stage = AgentStage.STOPPED, target = null, sensitive = false, message = "Stopped. Nothing else will happen.") }
    }
}

fun permissionName(p: String) = when (p) {
    android.Manifest.permission.SEND_SMS -> "Send SMS"
    android.Manifest.permission.CALL_PHONE -> "Phone calls"
    android.Manifest.permission.READ_CONTACTS -> "Contacts"
    else -> p.substringAfterLast('.')
}
