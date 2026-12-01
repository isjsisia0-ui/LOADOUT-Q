package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiTacticalCoachService
import com.example.data.ai.NetworkMonitor
import com.example.data.model.GameModule
import com.example.data.model.PillarModule
import com.example.data.model.PillarType
import com.example.data.model.QuizOption
import com.example.data.repository.GameCatalogRepository
import com.example.domain.ScoringEngine
import com.example.domain.ScoringResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "LoadoutViewModel"

data class PillarKey(
    val gameId: String,
    val pillarType: PillarType
)

data class QuizSessionState(
    val gameId: String = "",
    val pillarType: PillarType = PillarType.WEAPON,
    val currentStep: Int = 0,
    val selectedOptionIds: Map<String, String> = emptyMap()
)

data class CoachMessage(
    val isUser: Boolean,
    val text: String
)

sealed interface CoachUiState {
    data object Idle : CoachUiState
    data object Loading : CoachUiState
    data class Streaming(val text: String) : CoachUiState
    data class Success(val text: String) : CoachUiState
    data class Error(val message: String) : CoachUiState
}

data class PillarCalibrationRecord(
    val gameId: String,
    val pillarType: PillarType,
    val selectedAnswers: List<Pair<String, QuizOption>>,
    val scoringResult: ScoringResult,
    val inspectedPresetId: String,
    val coachMessages: List<CoachMessage> = emptyList(),
    val coachUiState: CoachUiState = CoachUiState.Idle
)

data class LoadoutUiState(
    val isLoadingCatalog: Boolean = true,
    val catalogError: String? = null,
    val games: List<GameModule> = emptyList(),
    val selectedGenreFilter: String = "All",
    val activeQuiz: QuizSessionState = QuizSessionState(),
    val calibrations: Map<PillarKey, PillarCalibrationRecord> = emptyMap()
)

class LoadoutViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GameCatalogRepository(application.applicationContext)
    private val networkMonitor = NetworkMonitor(application.applicationContext)
    private val aiCoachService = AiTacticalCoachService()

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline

    private val _uiState = MutableStateFlow(LoadoutUiState())
    val uiState: StateFlow<LoadoutUiState> = _uiState.asStateFlow()

    private var activeCoachJob: Job? = null

    init {
        loadOfflineCatalog()
    }

    override fun onCleared() {
        super.onCleared()
        activeCoachJob?.cancel()
        networkMonitor.unregister()
    }

    private fun loadOfflineCatalog() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingCatalog = true, catalogError = null) }
            try {
                val games = repository.loadGames()
                _uiState.update {
                    it.copy(
                        isLoadingCatalog = false,
                        games = games,
                        catalogError = null
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load offline game datasets", e)
                _uiState.update {
                    it.copy(
                        isLoadingCatalog = false,
                        catalogError = e.localizedMessage ?: "Failed to load local datasets."
                    )
                }
            }
        }
    }

    fun selectGenreFilter(genre: String) {
        _uiState.update { it.copy(selectedGenreFilter = genre) }
    }

    fun getGame(gameId: String): GameModule? =
        _uiState.value.games.firstOrNull { it.id == gameId }

    fun getPillar(gameId: String, pillarType: PillarType): PillarModule? =
        getGame(gameId)?.getPillar(pillarType)

    fun getCalibration(gameId: String, pillarType: PillarType): PillarCalibrationRecord? =
        _uiState.value.calibrations[PillarKey(gameId, pillarType)]

    fun startQuiz(gameId: String, pillarType: PillarType) {
        _uiState.update { state ->
            state.copy(
                activeQuiz = QuizSessionState(
                    gameId = gameId,
                    pillarType = pillarType,
                    currentStep = 0,
                    selectedOptionIds = emptyMap()
                )
            )
        }
    }

    fun selectQuizOption(questionId: String, optionId: String) {
        _uiState.update { state ->
            val updated = state.activeQuiz.selectedOptionIds.toMutableMap()
            updated[questionId] = optionId
            state.copy(
                activeQuiz = state.activeQuiz.copy(selectedOptionIds = updated)
            )
        }
    }

    fun goToNextStep(totalQuestions: Int) {
        _uiState.update { state ->
            val next = (state.activeQuiz.currentStep + 1).coerceAtMost(totalQuestions - 1)
            state.copy(activeQuiz = state.activeQuiz.copy(currentStep = next))
        }
    }

    fun goToPreviousStep() {
        _uiState.update { state ->
            val prev = (state.activeQuiz.currentStep - 1).coerceAtLeast(0)
            state.copy(activeQuiz = state.activeQuiz.copy(currentStep = prev))
        }
    }

    fun completeQuizAndScore(gameId: String, pillarType: PillarType): Boolean {
        val pillar = getPillar(gameId, pillarType) ?: return false
        val selectedMap = _uiState.value.activeQuiz.selectedOptionIds
        val resolvedAnswers = pillar.questions.mapNotNull { question ->
            val chosenId = selectedMap[question.id] ?: return@mapNotNull null
            val option = question.options.firstOrNull { it.id == chosenId } ?: return@mapNotNull null
            question.prompt to option
        }

        if (resolvedAnswers.size < pillar.questions.size) return false

        val scoringResult = ScoringEngine.evaluate(
            pillar = pillar,
            selectedOptions = resolvedAnswers.map { it.second }
        )

        val key = PillarKey(gameId, pillarType)
        val record = PillarCalibrationRecord(
            gameId = gameId,
            pillarType = pillarType,
            selectedAnswers = resolvedAnswers,
            scoringResult = scoringResult,
            inspectedPresetId = scoringResult.topMatch.preset.id,
            coachMessages = emptyList(),
            coachUiState = CoachUiState.Idle
        )

        _uiState.update { state ->
            val updatedCalibrations = state.calibrations.toMutableMap()
            updatedCalibrations[key] = record
            state.copy(calibrations = updatedCalibrations)
        }
        return true
    }

    fun selectInspectedPreset(gameId: String, pillarType: PillarType, presetId: String) {
        val key = PillarKey(gameId, pillarType)
        _uiState.update { state ->
            val existing = state.calibrations[key] ?: return@update state
            val updated = state.calibrations.toMutableMap()
            updated[key] = existing.copy(inspectedPresetId = presetId)
            state.copy(calibrations = updated)
        }
    }

    fun askAiCoach(gameId: String, pillarType: PillarType, question: String) {
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return

        val key = PillarKey(gameId, pillarType)
        val game = getGame(gameId) ?: return
        val pillar = game.getPillar(pillarType) ?: return
        val record = _uiState.value.calibrations[key] ?: return

        if (!isOnline.value) {
            updateCalibration(key) {
                it.copy(
                    coachUiState = CoachUiState.Error(
                        "Offline mode — reconnect to ask the Gemini AI Tactical Coach."
                    )
                )
            }
            return
        }

        activeCoachJob?.cancel()
        activeCoachJob = viewModelScope.launch {
            updateCalibration(key) { current ->
                current.copy(
                    coachMessages = current.coachMessages + CoachMessage(isUser = true, text = trimmed),
                    coachUiState = CoachUiState.Loading
                )
            }

            val accumulated = StringBuilder()
            try {
                withTimeout(60_000L) {
                    aiCoachService.streamCoachingAdvice(
                        game = game,
                        pillar = pillar,
                        selectedAnswers = record.selectedAnswers,
                        scoringResult = record.scoringResult,
                        userQuestion = trimmed
                    ).collect { chunk ->
                        if (chunk.isNotEmpty()) {
                            accumulated.append(chunk)
                            val partial = accumulated.toString()
                            updateCalibration(key) { current ->
                                current.copy(coachUiState = CoachUiState.Streaming(partial))
                            }
                        }
                    }
                }

                val finalResponse = accumulated.toString().trim()
                if (finalResponse.isNotEmpty()) {
                    updateCalibration(key) { current ->
                        current.copy(
                            coachMessages = current.coachMessages + CoachMessage(
                                isUser = false,
                                text = finalResponse
                            ),
                            coachUiState = CoachUiState.Success(finalResponse)
                        )
                    }
                } else {
                    updateCalibration(key) { current ->
                        current.copy(
                            coachUiState = CoachUiState.Error(
                                "AI Coach returned an empty response. Please try again."
                            )
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Coach streaming timed out", e)
                updateCalibration(key) { current ->
                    current.copy(
                        coachUiState = CoachUiState.Error(
                            "AI Coach timed out after 60 seconds. Check your connection and retry."
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI Coach request failed", e)
                updateCalibration(key) { current ->
                    current.copy(
                        coachUiState = CoachUiState.Error(
                            e.localizedMessage ?: "Failed to reach Gemini AI Tactical Coach."
                        )
                    )
                }
            }
        }
    }

    fun formatFullSettingsForClipboard(
        gameName: String,
        pillarTitle: String,
        presetName: String,
        roleTag: String,
        shareCodeLabel: String,
        shareCode: String,
        settings: List<com.example.data.model.SettingEntry>,
        whyThisWorks: String
    ): String {
        val lines = settings.joinToString("\n") { "• [${it.category}] ${it.label}: ${it.value}" }
        return """
LoadoutIQ — $gameName | $pillarTitle
Preset: $presetName ($roleTag)
$shareCodeLabel: $shareCode

Settings:
$lines

Why This Works:
$whyThisWorks
        """.trimIndent()
    }

    private fun updateCalibration(
        key: PillarKey,
        transform: (PillarCalibrationRecord) -> PillarCalibrationRecord
    ) {
        _uiState.update { state ->
            val current = state.calibrations[key] ?: return@update state
            val updated = state.calibrations.toMutableMap()
            updated[key] = transform(current)
            state.copy(calibrations = updated)
        }
    }
}
