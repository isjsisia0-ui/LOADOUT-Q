package com.example.data.ai

import com.example.data.model.GameModule
import com.example.data.model.PillarModule
import com.example.data.model.QuizOption
import com.example.domain.ScoringResult
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.roundToInt

/**
 * Online AI Tactical Coach powered by Firebase AI Logic (Gemini 3.8 Flash).
 * Lazily initializes the GenerativeModel so offline sessions never trigger Firebase AI calls.
 */
class AiTacticalCoachService {

    private val model by lazy {
        Firebase.ai.generativeModel(modelName = "gemini-3.8-flash")
    }

    fun streamCoachingAdvice(
        game: GameModule,
        pillar: PillarModule,
        selectedAnswers: List<Pair<String, QuizOption>>,
        scoringResult: ScoringResult,
        userQuestion: String
    ): Flow<String> {
        val prompt = buildTacticalPrompt(
            game = game,
            pillar = pillar,
            selectedAnswers = selectedAnswers,
            scoringResult = scoringResult,
            userQuestion = userQuestion
        )
        return model.generateContentStream(prompt).map { chunk ->
            chunk.text.orEmpty()
        }
    }

    private fun buildTacticalPrompt(
        game: GameModule,
        pillar: PillarModule,
        selectedAnswers: List<Pair<String, QuizOption>>,
        scoringResult: ScoringResult,
        userQuestion: String
    ): String {
        val top = scoringResult.topMatch
        val answersSummary = selectedAnswers.mapIndexed { idx, (question, option) ->
            "Q${idx + 1}: $question -> ${option.label} (${option.detail})"
        }.joinToString("\n")

        val profileSummary = scoringResult.dimensionLabels.mapIndexed { idx, label ->
            val pct = (scoringResult.userVector.getOrElse(idx) { 0.5 } * 100).roundToInt()
            "$label: $pct%"
        }.joinToString(" | ")

        val settingsSummary = top.preset.settings.joinToString("\n") {
            "- [${it.category}] ${it.label}: ${it.value}"
        }

        return """
You are LoadoutIQ's elite Esports Tactical Coach specializing in ${game.name} (${game.genre}, ${game.platform}).
Provide concise, high-impact, practical coaching advice tailored directly to the player's offline diagnostic results.
Use crisp tactical formatting (short paragraphs or tight bullet points), concrete in-game numbers/mechanics, and zero fluff.

=== PLAYER CONTEXT ===
Game: ${game.name}
Optimization Pillar: ${pillar.title}
Diagnostic Playstyle Profile: $profileSummary

Player Quiz Answers:
$answersSummary

Top Offline-Matched Preset (${top.matchPercent}% Match): ${top.preset.name} (${top.preset.roleTag})
Preset Summary: ${top.preset.summary}
Preset Share Code: ${top.preset.shareCode}
Preset Settings:
$settingsSummary

=== PLAYER QUESTION ===
$userQuestion

Respond directly as their tactical coach in under 220 words with immediately actionable adjustments or drills.
        """.trimIndent()
    }
}
