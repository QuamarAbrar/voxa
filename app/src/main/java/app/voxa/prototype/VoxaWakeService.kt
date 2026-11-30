package app.voxa.prototype

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import java.util.Locale

/**
 * Background foreground service listening for "Hey Voxa" anywhere on the device.
 * Once triggered, hands off to [VoxaVoiceInput] with a 5s start-of-speech gap and
 * 6s mid-sentence pause window, then launches [OverlayService] (or [MainActivity]).
 */
class VoxaWakeService : Service() {
    companion object {
        const val CHANNEL_ID = "voxa_wake_channel"
        const val NOTIF_ID = 18

        fun start(context: Context) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) return
            if (!SpeechRecognizer.isRecognitionAvailable(context)) return
            ContextCompat.startForegroundService(context, Intent(context, VoxaWakeService::class.java))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, VoxaWakeService::class.java))
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var wakeRecognizer: SpeechRecognizer? = null
    private var commandCapture: VoxaVoiceInput? = null
    private var running = false
    private var capturingCommand = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            stopSelf()
            return START_NOT_STICKY
        }
        startForegroundWakeNotification("Listening for “Hey Voxa”")
        if (!running) {
            running = true
            startPassiveWakePass()
        }
        return START_STICKY
    }

    private fun startForegroundWakeNotification(statusText: String) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Voxa hands-free wake", NotificationManager.IMPORTANCE_LOW)
        )
        val notif = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_voxa_mark_v_mono)
            .setContentTitle("Voxa hands-free is ready")
            .setContentText(statusText)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 30) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else {
            startForeground(NOTIF_ID, notif)
        }
    }

    private fun startPassiveWakePass() {
        if (!running || capturingCommand) return
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            stopSelf()
            return
        }
        runCatching { wakeRecognizer?.destroy() }
        val sr = SpeechRecognizer.createSpeechRecognizer(this)
        wakeRecognizer = sr
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onEvent(eventType: Int, params: Bundle?) {}

            override fun onPartialResults(partialResults: Bundle?) {
                val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                val hit = WakeWordMatcher.detect(text)
                if (hit.matched && hit.inlineCommand.isEmpty()) {
                    onWakeTriggered("")
                }
            }

            override fun onResults(results: Bundle?) {
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                val hit = WakeWordMatcher.detect(text)
                if (hit.matched) {
                    onWakeTriggered(hit.inlineCommand)
                } else {
                    scheduleNextWakePass(180)
                }
            }

            override fun onError(error: Int) {
                if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                    stopSelf()
                    return
                }
                scheduleNextWakePass(if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) 600 else 250)
            }
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        sr.startListening(intent)
    }

    private fun scheduleNextWakePass(delayMs: Long) {
        if (!running || capturingCommand) return
        handler.postDelayed({ startPassiveWakePass() }, delayMs)
    }

    private fun onWakeTriggered(inlineCommand: String) {
        if (capturingCommand) return
        capturingCommand = true
        runCatching { wakeRecognizer?.destroy() }
        wakeRecognizer = null

        if (inlineCommand.isNotBlank()) {
            dispatchCommand(inlineCommand)
            capturingCommand = false
            scheduleNextWakePass(800)
            return
        }

        startForegroundWakeNotification("Ready — speak now (5s gap · 6s pause)")
        commandCapture?.destroy()
        commandCapture = VoxaVoiceInput(
            context = this,
            onPartial = { partial -> startForegroundWakeNotification("Heard: “$partial”") },
            onResult = { spoken ->
                capturingCommand = false
                startForegroundWakeNotification("Listening for “Hey Voxa”")
                dispatchCommand(spoken)
                scheduleNextWakePass(900)
            },
            onError = {
                capturingCommand = false
                startForegroundWakeNotification("Listening for “Hey Voxa”")
                scheduleNextWakePass(400)
            },
            onListeningChanged = {},
            initialGapMs = WakeWordMatcher.INITIAL_START_GAP_MS,
            midPauseMs = WakeWordMatcher.MID_SENTENCE_PAUSE_MS
        ).also { it.start() }
    }

    private fun dispatchCommand(spoken: String) {
        val cmd = spoken.trim()
        if (cmd.isEmpty()) return
        if (Settings.canDrawOverlays(this)) {
            val intent = Intent(this, OverlayService::class.java).apply {
                if (AgentCommands.parse(cmd) != null) {
                    putExtra(OverlayService.EXTRA_COMMAND, cmd)
                } else {
                    putExtra(OverlayService.EXTRA_UTTERANCE, cmd)
                }
            }
            ContextCompat.startForegroundService(this, intent)
        } else {
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(MainActivity.EXTRA_VOICE_UTTERANCE, cmd)
            }
            startActivity(intent)
        }
    }

    override fun onDestroy() {
        running = false
        capturingCommand = false
        handler.removeCallbacksAndMessages(null)
        runCatching { wakeRecognizer?.destroy() }
        wakeRecognizer = null
        commandCapture?.destroy()
        commandCapture = null
        super.onDestroy()
    }
}
