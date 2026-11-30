package app.voxa.prototype

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowInsets
import android.view.WindowManager
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

/**
 * User-started mock overlay service; it does not capture audio, read screen pixels,
 * or start a real alarm.
 */
class OverlayService : Service(), LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {
    companion object {
        const val EXTRA_TASK = "sample_task"
    }

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val stateController = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = stateController.savedStateRegistry
    override val viewModelStore: ViewModelStore = ViewModelStore()

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var engine: MockAssistantEngine

    private var view: ComposeView? = null
    private var activationVisual: ActivationVisual? = null
    private var screenCue: ScreenCueView? = null
    private var lastReplayToken = -1

    override fun onCreate() {
        super.onCreate()
        stateController.performAttach()
        stateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        engine = MockAssistantEngine(serviceScope, onDismissRequested = { stopSelf() })
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                "voxa_overlay_demo",
                "Voxa overlay preview",
                NotificationManager.IMPORTANCE_LOW
            )
        )
        startForeground(
            17,
            Notification.Builder(this, "voxa_overlay_demo")
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setContentTitle("Voxa overlay preview")
                .setContentText("Demo active · no microphone is in use")
                .setOngoing(true)
                .build()
        )

        val sample = when (intent?.getStringExtra(EXTRA_TASK)) {
            "timer" -> SampleKind.FOCUS_TIMER
            "answer" -> SampleKind.QUICK_ANSWER
            "cue" -> SampleKind.SCREEN_CUE
            else -> SampleKind.MORNING_PLAN
        }
        engine.dispatch(UserAction.TriggerWakeWord(sample))

        if (view == null) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

            val wm = getSystemService(WindowManager::class.java)
            val blurSupported = false // Use crisp translucent tint fallback so the underlying app stays unblurred.

            val compose = ComposeView(this).apply {
                setViewTreeLifecycleOwner(this@OverlayService)
                setViewTreeSavedStateRegistryOwner(this@OverlayService)
                setViewTreeViewModelStoreOwner(this@OverlayService)
                setContent {
                    val uiState by engine.state.collectAsState()

                    LaunchedEffect(uiState.orbVisualActive, uiState.activationReplayToken) {
                        if (uiState.orbVisualActive && uiState.activationReplayToken != lastReplayToken) {
                            lastReplayToken = uiState.activationReplayToken
                            showActivation()
                        }
                    }

                    LaunchedEffect(uiState.phase, uiState.orbVisualActive) {
                        val visual = activationVisual
                        when (uiState.phase) {
                            is AssistantPhase.Listening -> visual?.setMode(OrbMotionMode.Listening)
                            is AssistantPhase.Thinking -> visual?.setMode(OrbMotionMode.Thinking)
                            is AssistantPhase.Speaking -> visual?.setMode(OrbMotionMode.Speaking)
                            is AssistantPhase.Presenting,
                            is AssistantPhase.Error,
                            is AssistantPhase.Fallback,
                            AssistantPhase.Idle -> {
                                if (visual != null) {
                                    visual.setMode(OrbMotionMode.HandOff) {
                                        removeActivation()
                                    }
                                }
                            }
                        }
                    }

                    LaunchedEffect(uiState.phase, uiState.cardExpanded) {
                        val payload = (uiState.phase as? AssistantPhase.Presenting)?.payload
                        if (payload is ScreenCuePayload && uiState.cardExpanded) showCue(payload)
                        else removeCue()
                    }

                    MaterialTheme {
                        VoxaOverlayRoot(
                            state = uiState,
                            blurSupported = blurSupported,
                            onAction = engine::dispatch
                        )
                    }
                }
            }

            // The system already positions this window above navigation bars. Add only
            // gesture inset beyond that area, avoiding a double navigation-bar offset.
            val extraGestureInset = if (Build.VERSION.SDK_INT >= 30) {
                val insets = wm.currentWindowMetrics.windowInsets
                val nav = insets.getInsetsIgnoringVisibility(WindowInsets.Type.navigationBars()).bottom
                val gestures = insets.getInsetsIgnoringVisibility(WindowInsets.Type.systemGestures()).bottom
                (gestures - nav).coerceAtLeast(0)
            } else 0

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.CENTER
                y = 0
            }

            try {
                wm.addView(compose, params)
                view = compose
            } catch (_: RuntimeException) {
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun showCue(payload: ScreenCuePayload) {
        val wm = getSystemService(WindowManager::class.java)
        val metrics = resources.displayMetrics
        val size = (96 * metrics.density).toInt()
        val bounds = if (Build.VERSION.SDK_INT >= 30) wm.currentWindowMetrics.bounds else null
        val width = bounds?.width() ?: metrics.widthPixels
        val height = bounds?.height() ?: metrics.heightPixels
        val params = WindowManager.LayoutParams(
            size, size, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (width * payload.anchorX - size / 2).toInt().coerceIn(0, (width - size).coerceAtLeast(0))
            y = (height * payload.anchorY - size / 2).toInt().coerceIn(0, (height - size).coerceAtLeast(0))
            alpha = 0.75f
            title = "Voxa example screen cue"
        }
        val current = screenCue
        try {
            if (current == null) {
                ScreenCueView(this).also { wm.addView(it, params); screenCue = it }
            } else wm.updateViewLayout(current, params)
        } catch (_: RuntimeException) { removeCue() }
    }

    private fun removeCue() {
        screenCue?.let { try { getSystemService(WindowManager::class.java).removeViewImmediate(it) } catch (_: RuntimeException) {} }
        screenCue = null
    }

    private fun showActivation() {
        val visual = activationVisual ?: ActivationVisual(this).also { newVisual ->
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                // Android 12+ can pass touches through a non-touchable application overlay
                // only when its window opacity is within the system's safe threshold.
                alpha = 0.75f
                title = "Voxa activation visual"
            }
            try {
                getSystemService(WindowManager::class.java).addView(newVisual, params)
                activationVisual = newVisual
            } catch (_: RuntimeException) {
                return
            }
        }
        visual.replay()
    }

    private fun removeActivation() {
        activationVisual?.let { visual ->
            visual.stop()
            try {
                getSystemService(WindowManager::class.java).removeViewImmediate(visual)
            } catch (_: RuntimeException) {
            }
        }
        activationVisual = null
    }

    override fun onDestroy() {
        serviceScope.cancel()
        removeActivation()
        removeCue()
        view?.let {
            try {
                getSystemService(WindowManager::class.java).removeViewImmediate(it)
            } catch (_: RuntimeException) {
            }
        }
        view = null
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        }
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        }
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        viewModelStore.clear()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
