package app.voxa.prototype

/**
 * Typed contract between the Voxa overlay UI and any assistant event source.
 * Composables depend only on [AssistantUiState] and [UserAction], allowing a real
 * backend or on-device orchestrator to replace [MockAssistantEngine] without UI rewrites.
 */
enum class SampleKind(val label: String) {
    MORNING_PLAN("Morning plan"),
    FOCUS_TIMER("Focus timer"),
    QUICK_ANSWER("Quick answer"),
    SCREEN_CUE("Screen cue")
}

data class PlanStep(
    val id: String,
    val label: String,
    val checked: Boolean
)

sealed interface ResponsePayload {
    val id: String
    val title: String
    val subtitle: String
    val spokenSummary: String
}

data class MorningPlanPayload(
    override val id: String,
    override val title: String,
    override val subtitle: String,
    override val spokenSummary: String,
    val steps: List<PlanStep>,
    val isRefined: Boolean,
    val followUpLabel: String
) : ResponsePayload

enum class FocusTimerStage {
    Ready,
    Running,
    Paused,
    Completed
}

data class FocusTimerPayload(
    override val id: String,
    override val title: String,
    override val subtitle: String,
    override val spokenSummary: String,
    val totalSeconds: Int,
    val remainingSeconds: Int,
    val isRunning: Boolean,
    val stage: FocusTimerStage = if (isRunning) FocusTimerStage.Running else FocusTimerStage.Ready,
    val endedEarly: Boolean = false,
    val isBreak: Boolean = false,
    val followUpLabel: String
) : ResponsePayload

data class QuickAnswerPayload(
    override val id: String = "answer",
    override val title: String = "Quick answer",
    override val subtitle: String = "Simulated spoken answer",
    override val spokenSummary: String,
    val detailed: Boolean
) : ResponsePayload

/** A demo screen coordinate, not a detected UI element. */
data class ScreenCuePayload(
    override val id: String = "screen_cue",
    override val title: String = "Screen cue",
    override val subtitle: String = "Example position · not screen-aware",
    override val spokenSummary: String,
    val anchorX: Float,
    val anchorY: Float,
    val alternate: Boolean
) : ResponsePayload

data class FallbackTextPayload(
    override val id: String,
    override val title: String,
    override val subtitle: String,
    override val spokenSummary: String,
    val body: String,
    val recoveryLabel: String
) : ResponsePayload

data class AssistantError(
    val title: String,
    val message: String,
    val recoveryLabel: String,
    val recoverable: Boolean = true
)

sealed interface AssistantPhase {
    data object Idle : AssistantPhase
    data class Listening(val simulatedTranscript: String) : AssistantPhase
    data class Thinking(
        val statusLabel: String,
        val targetSample: SampleKind,
        val followUpUtterance: String? = null
    ) : AssistantPhase
    data class Speaking(
        val spokenLine: String,
        val payload: ResponsePayload
    ) : AssistantPhase
    data class Presenting(val payload: ResponsePayload) : AssistantPhase
    data class Error(val error: AssistantError) : AssistantPhase
    data class Fallback(val payload: FallbackTextPayload) : AssistantPhase
}

data class AssistantUiState(
    val phase: AssistantPhase = AssistantPhase.Idle,
    val activeSample: SampleKind = SampleKind.MORNING_PLAN,
    val cardExpanded: Boolean = true,
    val orbVisualActive: Boolean = false,
    val activationReplayToken: Int = 0,
    val lastFollowUpLabel: String? = null
)

sealed interface UserAction {
    data class TriggerWakeWord(val sample: SampleKind, val durationMinutes: Int? = null) : UserAction
    data object VoiceFollowUpTurn : UserAction
    data class SetFocusDuration(val minutes: Int) : UserAction
    data object EndTimerEarly : UserAction
    data object StartShortBreak : UserAction
    data object ReplayActivation : UserAction
    data object FinishListening : UserAction
    data object CancelThinking : UserAction
    data class SelectSample(val sample: SampleKind) : UserAction
    data class TogglePlanStep(val stepId: String) : UserAction
    data object SimulateFollowUp : UserAction
    data class RefineResponse(val option: String) : UserAction
    data object ToggleTimerRunning : UserAction
    data object ResetTimer : UserAction
    data object TriggerSimulatedError : UserAction
    data object TriggerSimulatedFallback : UserAction
    data object RecoverFromError : UserAction
    data object ReturnFromFallback : UserAction
    data object ExpandCard : UserAction
    data object CollapseCard : UserAction
    data object DismissOverlay : UserAction
}
