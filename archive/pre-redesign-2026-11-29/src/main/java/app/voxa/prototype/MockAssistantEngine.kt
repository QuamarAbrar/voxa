package app.voxa.prototype

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Local mock event source simulating wake-word activation, thinking, speaking,
 * spoken follow-ups, countdown ticks, and recoverable error/fallback states.
 * Contains no networking, microphone access, or backend dependencies.
 */
class MockAssistantEngine(
    private val scope: CoroutineScope,
    private val onDismissRequested: () -> Unit = {}
) {
    private val _state = MutableStateFlow(AssistantUiState())
    val state: StateFlow<AssistantUiState> = _state.asStateFlow()

    private var planRefined = false
    private var step1Checked = false
    private var step2Checked = false
    private var answerDetailed = false
    private var cueAlternate = false

    private var timerTotalSeconds = 20 * 60
    private var timerRemainingSeconds = 20 * 60
    private var timerRunning = false
    private var timerStage = FocusTimerStage.Ready
    private var timerEndedEarly = false
    private var timerIsBreak = false

    private var transitionJob: Job? = null
    private var timerJob: Job? = null

    fun dispatch(action: UserAction) {
        when (action) {
            is UserAction.TriggerWakeWord -> startListening(action.sample, action.durationMinutes)
            UserAction.VoiceFollowUpTurn -> startVoiceFollowUpTurn()
            is UserAction.SetFocusDuration -> setFocusDuration(action.minutes)
            UserAction.EndTimerEarly -> endTimerEarly()
            UserAction.StartShortBreak -> startShortBreak()
            UserAction.ReplayActivation -> replayActivation()
            UserAction.FinishListening -> runSamplePipeline(_state.value.activeSample, followUpUtterance = null)
            UserAction.CancelThinking -> cancelThinking()
            is UserAction.SelectSample -> {
                if (action.sample != _state.value.activeSample || _state.value.phase !is AssistantPhase.Presenting) {
                    runSamplePipeline(action.sample, followUpUtterance = null, quick = true)
                }
            }
            is UserAction.TogglePlanStep -> togglePlanStep(action.stepId)
            UserAction.SimulateFollowUp -> simulateSpokenFollowUp()
            is UserAction.RefineResponse -> refineResponse(action.option)
            UserAction.ToggleTimerRunning -> toggleTimer()
            UserAction.ResetTimer -> resetTimer()
            UserAction.TriggerSimulatedError -> triggerError()
            UserAction.TriggerSimulatedFallback -> triggerFallback()
            UserAction.RecoverFromError -> startListening(_state.value.activeSample)
            UserAction.ReturnFromFallback -> runSamplePipeline(_state.value.activeSample, followUpUtterance = null, quick = true)
            UserAction.ExpandCard -> _state.update { it.copy(cardExpanded = true) }
            UserAction.CollapseCard -> _state.update { it.copy(cardExpanded = false) }
            UserAction.DismissOverlay -> {
                transitionJob?.cancel()
                timerJob?.cancel()
                _state.update { it.copy(orbVisualActive = false, phase = AssistantPhase.Idle) }
                onDismissRequested()
            }
        }
    }

    private fun startListening(sample: SampleKind, durationMinutes: Int? = null) {
        transitionJob?.cancel()
        if (durationMinutes != null) {
            timerJob?.cancel()
            timerRunning = false
            timerTotalSeconds = durationMinutes * 60
            timerRemainingSeconds = durationMinutes * 60
            timerStage = FocusTimerStage.Ready
            timerEndedEarly = false
            timerIsBreak = false
        }
        val activeMinutes = (timerTotalSeconds / 60).coerceAtLeast(1)
        val transcript = when (sample) {
            SampleKind.MORNING_PLAN -> "“Hey Voxa, plan a focused morning”"
            SampleKind.FOCUS_TIMER -> "“Hey Voxa, start a $activeMinutes-minute focus timer”"
            SampleKind.QUICK_ANSWER -> "“Hey Voxa, how do I focus?”"
            SampleKind.SCREEN_CUE -> "“Hey Voxa, show me where to look”"
        }
        _state.update {
            it.copy(
                phase = AssistantPhase.Listening(transcript),
                activeSample = sample,
                cardExpanded = true,
                orbVisualActive = true,
                activationReplayToken = it.activationReplayToken + 1,
                lastFollowUpLabel = null
            )
        }
        // Voice-first hands-free flow: automatically think & respond after listening,
        // while still allowing immediate tap actions during the listening window.
        transitionJob = scope.launch {
            delay(3200L)
            if (_state.value.phase is AssistantPhase.Listening) {
                runSamplePipeline(sample, followUpUtterance = null)
            }
        }
    }

    private fun startVoiceFollowUpTurn() {
        val current = _state.value
        if (current.phase is AssistantPhase.Presenting) {
            transitionJob?.cancel()
            val sample = current.activeSample
            val utterance = when (sample) {
                SampleKind.MORNING_PLAN -> {
                    planRefined = !planRefined
                    if (planRefined) "“Make it shorter”" else "“Restore full plan”"
                }
                SampleKind.FOCUS_TIMER -> {
                    timerRemainingSeconds = (timerRemainingSeconds + 300).coerceAtMost(99 * 60)
                    timerTotalSeconds = maxOf(timerTotalSeconds, timerRemainingSeconds)
                    "“Add five minutes”"
                }
                SampleKind.QUICK_ANSWER -> { answerDetailed = !answerDetailed; "“Tell me more”" }
                SampleKind.SCREEN_CUE -> { cueAlternate = !cueAlternate; "“Show another spot”" }
            }
            _state.update {
                it.copy(
                    phase = AssistantPhase.Listening("“Hey Voxa, ${utterance.trim('“', '”').replaceFirstChar { c -> c.lowercase() }}”"),
                    cardExpanded = true,
                    orbVisualActive = true,
                    activationReplayToken = it.activationReplayToken + 1
                )
            }
            transitionJob = scope.launch {
                delay(2200L)
                if (_state.value.phase is AssistantPhase.Listening) {
                    runSamplePipeline(sample, followUpUtterance = utterance, quick = true)
                }
            }
        } else {
            startListening(current.activeSample)
        }
    }

    private fun replayActivation() {
        _state.update {
            it.copy(
                orbVisualActive = true,
                activationReplayToken = it.activationReplayToken + 1
            )
        }
    }

    private fun cancelThinking() {
        transitionJob?.cancel()
        startListening(_state.value.activeSample)
    }

    private fun runSamplePipeline(
        sample: SampleKind,
        followUpUtterance: String?,
        quick: Boolean = false
    ) {
        transitionJob?.cancel()
        val thinkingLabel = when {
            followUpUtterance != null -> "Updating ${sample.label.lowercase()}…"
            sample == SampleKind.MORNING_PLAN -> "Putting a morning plan together…"
            sample == SampleKind.FOCUS_TIMER -> "Setting up your focus timer…"
            sample == SampleKind.QUICK_ANSWER -> "Preparing a quick answer…"
            else -> "Preparing an example cue…"
        }
        _state.update {
            it.copy(
                phase = AssistantPhase.Thinking(thinkingLabel, sample, followUpUtterance),
                activeSample = sample,
                cardExpanded = true,
                orbVisualActive = true,
                lastFollowUpLabel = followUpUtterance
            )
        }
        transitionJob = scope.launch {
            delay(if (quick) 650L else 950L)
            val payload = buildPayload(sample)
            _state.update {
                it.copy(
                    phase = AssistantPhase.Speaking(payload.spokenSummary, payload),
                    orbVisualActive = true
                )
            }
            delay(if (quick) 800L else 1100L)
            _state.update {
                it.copy(
                    phase = AssistantPhase.Presenting(payload),
                    orbVisualActive = false
                )
            }
        }
    }

    private fun simulateSpokenFollowUp() {
        val currentSample = _state.value.activeSample
        val utterance = when (currentSample) {
            SampleKind.MORNING_PLAN -> {
                planRefined = !planRefined
                if (planRefined) "“Make it shorter”" else "“Restore full plan”"
            }
            SampleKind.FOCUS_TIMER -> {
                timerRemainingSeconds = (timerRemainingSeconds + 300).coerceAtMost(99 * 60)
                timerTotalSeconds = maxOf(timerTotalSeconds, timerRemainingSeconds)
                "“Add five minutes”"
            }
            SampleKind.QUICK_ANSWER -> { answerDetailed = !answerDetailed; "“Tell me more”" }
            SampleKind.SCREEN_CUE -> { cueAlternate = !cueAlternate; "“Show another spot”" }
        }
        _state.update { it.copy(phase = AssistantPhase.Presenting(buildPayload(currentSample)), lastFollowUpLabel = utterance) }
    }

    private fun refineResponse(option: String) {
        if (_state.value.phase !is AssistantPhase.Presenting) return
        when (option) {
            "answer_brief" -> answerDetailed = false
            "answer_more" -> answerDetailed = true
            "cue_top" -> cueAlternate = false
            "cue_middle" -> cueAlternate = true
            "plan_full" -> planRefined = false
            "timer_reset" -> { resetTimer(); return }
            else -> return
        }
        _state.update { it.copy(phase = AssistantPhase.Presenting(buildPayload(it.activeSample)), lastFollowUpLabel = null) }
    }

    private fun togglePlanStep(stepId: String) {
        when (stepId) {
            "step_1" -> step1Checked = !step1Checked
            "step_2" -> step2Checked = !step2Checked
        }
        refreshPresentingPayload()
    }

    private fun setFocusDuration(minutes: Int) {
        timerJob?.cancel()
        timerRunning = false
        timerTotalSeconds = (minutes * 60).coerceIn(60, 99 * 60)
        timerRemainingSeconds = timerTotalSeconds
        timerStage = FocusTimerStage.Ready
        timerEndedEarly = false
        timerIsBreak = false
        refreshPresentingPayload()
    }

    private fun toggleTimer() {
        if (timerStage == FocusTimerStage.Completed || timerRemainingSeconds <= 0) {
            timerRemainingSeconds = timerTotalSeconds
            timerEndedEarly = false
        }
        timerRunning = !timerRunning
        timerStage = if (timerRunning) FocusTimerStage.Running else FocusTimerStage.Paused
        timerJob?.cancel()
        if (timerRunning) {
            timerJob = scope.launch {
                while (timerRunning && timerRemainingSeconds > 0) {
                    delay(1000L)
                    timerRemainingSeconds--
                    if (timerRemainingSeconds == 0) {
                        timerRunning = false
                        timerStage = FocusTimerStage.Completed
                        timerEndedEarly = false
                    }
                    if (_state.value.activeSample == SampleKind.FOCUS_TIMER &&
                        _state.value.phase is AssistantPhase.Presenting
                    ) {
                        refreshPresentingPayload()
                    }
                }
            }
        }
        refreshPresentingPayload()
    }

    private fun endTimerEarly() {
        timerJob?.cancel()
        timerRunning = false
        timerStage = FocusTimerStage.Completed
        timerEndedEarly = true
        refreshPresentingPayload()
    }

    private fun startShortBreak() {
        timerJob?.cancel()
        timerTotalSeconds = 5 * 60
        timerRemainingSeconds = 5 * 60
        timerIsBreak = true
        timerEndedEarly = false
        timerRunning = false
        toggleTimer()
    }

    private fun resetTimer() {
        timerJob?.cancel()
        timerRunning = false
        if (timerIsBreak) {
            timerTotalSeconds = 20 * 60
        }
        timerRemainingSeconds = timerTotalSeconds
        timerStage = FocusTimerStage.Ready
        timerEndedEarly = false
        timerIsBreak = false
        refreshPresentingPayload()
    }

    private fun triggerError() {
        transitionJob?.cancel()
        _state.update {
            it.copy(
                phase = AssistantPhase.Error(
                    AssistantError(
                        title = "Couldn’t make the sample",
                        message = "This is a simulated error. Nothing was saved or changed.",
                        recoveryLabel = "Try again",
                        recoverable = true
                    )
                ),
                orbVisualActive = false
            )
        }
    }

    private fun triggerFallback() {
        transitionJob?.cancel()
        val payload = FallbackTextPayload(
            id = "fallback_1",
            title = "A simple answer instead",
            subtitle = "Text fallback · interactive card unavailable",
            spokenSummary = "Here is a simple summary: choose one priority and take a short break.",
            body = "The rich card isn’t available in this simulated fallback state. Start with your single most important task, then pause for a brief reset.",
            recoveryLabel = "Back to sample card"
        )
        _state.update {
            it.copy(
                phase = AssistantPhase.Fallback(payload),
                cardExpanded = true,
                orbVisualActive = false
            )
        }
    }

    private fun refreshPresentingPayload() {
        val current = _state.value
        if (current.phase is AssistantPhase.Presenting || current.phase is AssistantPhase.Speaking) {
            val updated = buildPayload(current.activeSample)
            val nextPhase = when (current.phase) {
                is AssistantPhase.Presenting -> AssistantPhase.Presenting(updated)
                is AssistantPhase.Speaking -> AssistantPhase.Speaking(updated.spokenSummary, updated)
                else -> current.phase
            }
            _state.update { it.copy(phase = nextPhase) }
        }
    }

    private fun buildPayload(sample: SampleKind): ResponsePayload = when (sample) {
        SampleKind.MORNING_PLAN -> {
            val steps = if (planRefined) {
                listOf(PlanStep("step_1", "Choose one priority", step1Checked))
            } else {
                listOf(
                    PlanStep("step_1", "Pick your most important task", step1Checked),
                    PlanStep("step_2", "Take a short break", step2Checked)
                )
            }
            MorningPlanPayload(
                id = if (planRefined) "plan_short" else "plan_full",
                title = "Morning plan",
                subtitle = "Sample · changes stay here",
                spokenSummary = if (planRefined) {
                    "Trimmed your morning plan to one priority."
                } else {
                    "Here’s a focused morning plan with two simple steps."
                },
                steps = steps,
                isRefined = planRefined,
                followUpLabel = if (planRefined) "Simulate: “Restore full plan”" else "Simulate: “Make it shorter”"
            )
        }
        SampleKind.QUICK_ANSWER -> QuickAnswerPayload(
            spokenSummary = if (answerDetailed) "Choose one task, silence distractions, and work for a short focused block before taking a break." else "Choose one priority and start with a short focus block.",
            detailed = answerDetailed
        )
        SampleKind.SCREEN_CUE -> ScreenCuePayload(
            spokenSummary = if (cueAlternate) "Here is another example location." else "Look near the top of the screen.",
            // Keep both demo markers clear of the centered response cluster.
            anchorX = if (cueAlternate) 0.24f else 0.78f,
            anchorY = 0.18f,
            alternate = cueAlternate
        )
        SampleKind.FOCUS_TIMER -> {
            val mins = (timerTotalSeconds / 60).coerceAtLeast(1)
            val subtitleText = when (timerStage) {
                FocusTimerStage.Ready -> if (timerIsBreak) "5m break ready" else "${mins}m focus confirmed · quiet mode"
                FocusTimerStage.Running -> if (timerIsBreak) "Break in progress" else "Focusing · quiet countdown"
                FocusTimerStage.Paused -> "Paused · tap Resume to continue"
                FocusTimerStage.Completed -> if (timerEndedEarly) "Wrapped early · nice effort" else "Focus block complete"
            }
            val summaryText = when (timerStage) {
                FocusTimerStage.Ready -> "Focus timer ready for $mins minutes."
                FocusTimerStage.Running -> "Focus timer running."
                FocusTimerStage.Paused -> "Focus timer paused."
                FocusTimerStage.Completed -> if (timerEndedEarly) "Focus session ended early." else "Your $mins-minute focus block is complete."
            }
            FocusTimerPayload(
                id = "timer_focus",
                title = if (timerIsBreak) "Short break" else "Focus timer",
                subtitle = subtitleText,
                spokenSummary = summaryText,
                totalSeconds = timerTotalSeconds,
                remainingSeconds = timerRemainingSeconds,
                isRunning = timerRunning,
                stage = timerStage,
                endedEarly = timerEndedEarly,
                isBreak = timerIsBreak,
                followUpLabel = "Simulate: “Add five minutes”"
            )
        }
    }
}
