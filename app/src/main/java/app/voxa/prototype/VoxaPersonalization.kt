package app.voxa.prototype

import android.content.Context
import java.util.Calendar

data class PersonalizationContext(
    val connectedApps: List<String> = emptyList(),
    val appCategories: List<String> = emptyList(),
    val preferredBrowser: String? = null,
    val timeOfDay: String = "day",
    val recentKinds: List<String> = emptyList()
) {
    val isActive: Boolean get() = connectedApps.isNotEmpty()
}

data class PersonalizedStarter(
    val kind: ResponseKind,
    val label: String,
    val utterance: String
)

/**
 * Privacy-preserving personalization engine: gathers non-sensitive app metadata
 * ONLY from apps explicitly connected by the user in [ConnectionsStore] when
 * [VoxaPreferences.personalizeFromApps] is enabled.
 */
object VoxaPersonalization {
    fun inferCategory(pkg: String, label: String): String {
        val s = "${pkg.lowercase()} ${label.lowercase()}"
        return when {
            listOf("whatsapp", "messaging", "sms", "telegram", "signal", "slack", "discord", "chat").any { it in s } -> "messaging"
            listOf("gmail", "mail", "outlook", "proton").any { it in s } -> "mail"
            listOf("calendar", "keep", "notes", "notion", "todo", "tasks", "docs", "drive").any { it in s } -> "productivity"
            listOf("clock", "timer", "alarm").any { it in s } -> "clock"
            listOf("spotify", "music", "youtube", "podcast", "audible").any { it in s } -> "media"
            listOf("chrome", "firefox", "browser", "brave", "edge", "safari", "opera").any { it in s } -> "browser"
            else -> "utility"
        }
    }

    fun timeOfDayLabel(hour: Int): String = when (hour) {
        in 5..11 -> "morning"
        in 12..16 -> "afternoon"
        in 17..21 -> "evening"
        else -> "night"
    }

    fun buildContext(
        connectedEntries: List<AppEntry>,
        preferredBrowserLabel: String?,
        hourOfDay: Int,
        recentKinds: List<String>,
        enabled: Boolean
    ): PersonalizationContext {
        if (!enabled || connectedEntries.isEmpty()) {
            return PersonalizationContext(timeOfDay = timeOfDayLabel(hourOfDay))
        }
        val names = connectedEntries.map { it.label.trim() }.filter { it.isNotEmpty() }.distinct().take(12)
        val cats = connectedEntries.map { inferCategory(it.pkg, it.label) }.distinct().take(8)
        return PersonalizationContext(
            connectedApps = names,
            appCategories = cats,
            preferredBrowser = preferredBrowserLabel?.trim()?.takeIf { it.isNotEmpty() },
            timeOfDay = timeOfDayLabel(hourOfDay),
            recentKinds = recentKinds.distinct().take(6)
        )
    }

    fun fromDevice(
        context: Context,
        connections: ConnectionsStore,
        prefs: VoxaPreferences,
        lastKind: ResponseKind? = null
    ): PersonalizationContext {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        if (!prefs.personalizeFromApps) return PersonalizationContext(timeOfDay = timeOfDayLabel(hour))
        val allowedPkgs = connections.allowed
        if (allowedPkgs.isEmpty()) return PersonalizationContext(timeOfDay = timeOfDayLabel(hour))
        val launchable = ConnectionsStore.launchable(context.packageManager, context.packageName)
        val connected = launchable.filter { it.pkg in allowedPkgs }
        val browserLabel = connections.browser?.let { b -> launchable.firstOrNull { it.pkg == b }?.label }
        return buildContext(
            connectedEntries = connected,
            preferredBrowserLabel = browserLabel,
            hourOfDay = hour,
            recentKinds = listOfNotNull(lastKind?.name),
            enabled = true
        )
    }

    /** Produces Home starter recommendations tailored to the user's connected app categories. */
    fun tailoredStarters(ctx: PersonalizationContext, lastKind: ResponseKind?): List<PersonalizedStarter> {
        val cats = ctx.appCategories.toSet()
        val firstApp = ctx.connectedApps.firstOrNull()
        val defaults = ResponseKind.entries.filter { it != lastKind && it != ResponseKind.CLARIFY }
        return defaults.map { k ->
            val utterance = when (k) {
                ResponseKind.PLAN -> when {
                    "productivity" in cats || "mail" in cats -> "Plan my ${ctx.timeOfDay} across ${firstApp ?: "my connected apps"}"
                    else -> "Plan my ${ctx.timeOfDay}"
                }
                ResponseKind.DRAFT -> when {
                    "messaging" in cats -> "Draft a quick ${ctx.timeOfDay} check-in for Sam"
                    "mail" in cats -> "Draft a concise email update to the team"
                    else -> k.sampleUtterance
                }
                ResponseKind.FOCUS_TIMER -> when {
                    "media" in cats -> "Start a 20 minute focus block with quiet audio"
                    else -> k.sampleUtterance
                }
                ResponseKind.COMPARISON -> when {
                    ctx.preferredBrowser != null -> "Compare 10m vs 20m focus"
                    else -> k.sampleUtterance
                }
                else -> k.sampleUtterance
            }
            val label = if (ctx.isActive && utterance != k.sampleUtterance) "${k.label} · For you" else k.label
            PersonalizedStarter(k, label, utterance)
        }
    }
}
