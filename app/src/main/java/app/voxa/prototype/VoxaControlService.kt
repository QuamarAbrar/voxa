package app.voxa.prototype

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.ComponentName
import android.content.Context
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * The only part of Voxa that can see or touch other apps. It holds no state and reacts to no
 * events on its own: [AgentRunner] calls it, one user-approved step at a time.
 */
class VoxaControlService : AccessibilityService() {
    companion object {
        @Volatile var instance: VoxaControlService? = null
            private set

        fun isEnabled(context: Context): Boolean {
            val me = ComponentName(context, VoxaControlService::class.java)
            val enabled = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
            return enabled.split(':').any { ComponentName.unflattenFromString(it) == me }
        }
    }

    override fun onServiceConnected() { instance = this }
    override fun onUnbind(intent: android.content.Intent?): Boolean { instance = null; return super.onUnbind(intent) }
    override fun onDestroy() { instance = null; super.onDestroy() }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    /** Root of the top active application window that isn't Voxa's own panel. */
    private fun appRoot(): AccessibilityNodeInfo? {
        val candidates = windows
            .filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }
            .sortedWith(compareByDescending<AccessibilityWindowInfo> { it.isActive }.thenByDescending { it.layer })
        candidates.firstNotNullOfOrNull { w ->
            w.root?.takeIf { it.packageName?.toString() != packageName }
        }?.let { return it }
        return rootInActiveWindow?.takeIf { it.packageName?.toString() != packageName }
    }

    fun foregroundPackage(): String? = appRoot()?.packageName?.toString()

    /**
     * Full-tree BFS candidate scoring:
     * exact text/desc/hint > word-boundary > substring/token > resource-id tail,
     * preferring visible, enabled, clickable (or clickable-ancestor) nodes with valid bounds.
     */
    fun findTarget(label: String): AccessibilityNodeInfo? {
        val root = appRoot() ?: return null
        val q = label.trim().lowercase()
        if (q.isEmpty()) return null
        val qTokens = q.split(Regex("\\s+")).filter { it.isNotEmpty() }
        val wordRegex = Regex("\\b${Regex.escape(q)}\\b")

        var bestNode: AccessibilityNodeInfo? = null
        var bestScore = 0
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.addLast(root)
        var seen = 0

        while (queue.isNotEmpty() && seen++ < 2500) {
            val n = queue.removeFirst()
            for (i in 0 until n.childCount) n.getChild(i)?.let(queue::addLast)
            if (!n.isVisibleToUser || n.isPassword) continue

            val rect = boundsOf(n)
            if (rect.width() <= 0 || rect.height() <= 0) continue

            val texts = buildList {
                n.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(::add)
                n.contentDescription?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(::add)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    n.hintText?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(::add)
                }
            }
            val idTail = n.viewIdResourceName?.substringAfterLast('/')?.replace('_', ' ')?.trim().orEmpty()

            var textScore = 0
            for (t in texts) {
                val tl = t.lowercase()
                when {
                    tl == q -> textScore = maxOf(textScore, 100)
                    wordRegex.containsMatchIn(tl) -> textScore = maxOf(textScore, 70)
                    tl.contains(q) -> textScore = maxOf(textScore, 48)
                    qTokens.isNotEmpty() && qTokens.all { tl.contains(it) } -> textScore = maxOf(textScore, 40)
                }
            }
            if (textScore == 0 && idTail.isNotEmpty()) {
                val idl = idTail.lowercase()
                if (idl == q) textScore = 35
                else if (idl.contains(q)) textScore = 22
            }
            if (textScore == 0) continue

            var total = textScore
            if (hasClickableAncestor(n)) total += 18
            if (n.isEnabled) total += 10
            if (total > bestScore) {
                bestScore = total
                bestNode = n
            }
        }
        return bestNode
    }

    private fun hasClickableAncestor(node: AccessibilityNodeInfo): Boolean {
        var cur: AccessibilityNodeInfo? = node
        var depth = 0
        while (cur != null && depth++ < 6) {
            if (cur.isClickable) return true
            cur = cur.parent
        }
        return false
    }

    fun boundsOf(node: AccessibilityNodeInfo) = Rect().also { node.getBoundsInScreen(it) }
    fun labelOf(node: AccessibilityNodeInfo) =
        if (node.isPassword) "" else (node.text ?: node.contentDescription)?.toString().orEmpty()

    fun tap(node: AccessibilityNodeInfo): Boolean {
        runCatching { node.refresh() }
        var n: AccessibilityNodeInfo? = node
        while (n != null && !n.isClickable) n = n.parent
        if (n != null && n.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
        val r = boundsOf(node)
        if (r.width() <= 0 || r.height() <= 0) return false
        return dispatchGesture(
            GestureDescription.Builder().addStroke(
                GestureDescription.StrokeDescription(Path().apply { moveTo(r.exactCenterX(), r.exactCenterY()) }, 0, 65)
            ).build(),
            null,
            null
        )
    }

    suspend fun tapReliable(node: AccessibilityNodeInfo): Boolean {
        runCatching { node.refresh() }
        var n: AccessibilityNodeInfo? = node
        while (n != null && !n.isClickable) n = n.parent
        if (n != null && n.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
        val r = boundsOf(node)
        if (r.width() <= 0 || r.height() <= 0) return false
        return awaitGesture(Path().apply { moveTo(r.exactCenterX(), r.exactCenterY()) }, 65)
    }

    /** The field text would go into, or null. Callers must refuse when it is a password field. */
    fun inputField(): AccessibilityNodeInfo? {
        val root = appRoot() ?: return null
        return root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)?.takeIf { it.isEditable && it.isVisibleToUser }
            ?: firstNode(root) { it.isEditable && it.isVisibleToUser }
    }

    fun type(field: AccessibilityNodeInfo, text: String): Boolean {
        runCatching { field.refresh() }
        field.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        field.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        return field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        })
    }

    fun scroll(down: Boolean): Boolean {
        val root = appRoot() ?: return false
        val node = largestScrollable(root) ?: return false
        return node.performAction(if (down) AccessibilityNodeInfo.ACTION_SCROLL_FORWARD else AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)
    }

    suspend fun scrollReliable(down: Boolean): Boolean {
        val root = appRoot() ?: return false
        val node = largestScrollable(root)
        if (node != null && node.performAction(if (down) AccessibilityNodeInfo.ACTION_SCROLL_FORWARD else AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)) {
            return true
        }
        val dm = resources.displayMetrics
        val x = dm.widthPixels * 0.5f
        val startY = dm.heightPixels * (if (down) 0.72f else 0.28f)
        val endY = dm.heightPixels * (if (down) 0.28f else 0.72f)
        return awaitGesture(Path().apply { moveTo(x, startY); lineTo(x, endY) }, 260)
    }

    fun back() = performGlobalAction(GLOBAL_ACTION_BACK)
    fun home() = performGlobalAction(GLOBAL_ACTION_HOME)

    private suspend fun awaitGesture(path: Path, ms: Long): Boolean = suspendCancellableCoroutine { cont ->
        val gesture = GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path, 0, ms)).build()
        val dispatched = dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                if (cont.isActive) cont.resume(true)
            }
            override fun onCancelled(gestureDescription: GestureDescription?) {
                if (cont.isActive) cont.resume(false)
            }
        }, null)
        if (!dispatched && cont.isActive) cont.resume(false)
    }

    private fun largestScrollable(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val queue = ArrayDeque(listOf(root))
        var seen = 0
        var best: AccessibilityNodeInfo? = null
        var bestArea = 0
        while (queue.isNotEmpty() && seen++ < 2500) {
            val n = queue.removeFirst()
            if (n.isScrollable && n.isVisibleToUser) {
                val r = boundsOf(n)
                val area = r.width() * r.height()
                if (area > bestArea) {
                    bestArea = area
                    best = n
                }
            }
            for (i in 0 until n.childCount) n.getChild(i)?.let(queue::addLast)
        }
        return best
    }

    private fun firstNode(root: AccessibilityNodeInfo, match: (AccessibilityNodeInfo) -> Boolean): AccessibilityNodeInfo? {
        val queue = ArrayDeque(listOf(root))
        var seen = 0
        while (queue.isNotEmpty() && seen++ < 2500) {
            val n = queue.removeFirst()
            if (match(n)) return n
            for (i in 0 until n.childCount) n.getChild(i)?.let(queue::addLast)
        }
        return null
    }
}
