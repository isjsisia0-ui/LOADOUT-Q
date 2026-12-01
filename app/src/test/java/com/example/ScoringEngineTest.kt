package com.example

import com.example.data.model.GameCatalogManifest
import com.example.data.model.GameModule
import com.example.data.model.OptimizationPreset
import com.example.data.model.PillarModule
import com.example.data.model.PillarType
import com.example.data.model.QuizOption
import com.example.domain.ScoringEngine
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ScoringEngineTest {

    @Test
    fun evaluate_ranksClosestPresetFirstWithHighMatchPercent() {
        val cqcPreset = OptimizationPreset(
            id = "cqc",
            name = "CQC Shredder",
            roleTag = "SMG",
            summary = "Close quarters",
            weights = listOf(0.95, 0.20, 0.95, 0.40),
            whyThisWorks = "High mobility",
            proTip = "Slide peek",
            shareCodeLabel = "Code",
            shareCode = "CQC-123",
            settings = emptyList()
        )
        val sniperPreset = OptimizationPreset(
            id = "sniper",
            name = "Long Sniper",
            roleTag = "SNIPER",
            summary = "Long range",
            weights = listOf(0.20, 0.98, 0.30, 0.98),
            whyThisWorks = "High precision",
            proTip = "Pre-center",
            shareCodeLabel = "Code",
            shareCode = "SNP-999",
            settings = emptyList()
        )
        val pillar = PillarModule(
            type = "weapon",
            title = "Weapon Optimization",
            subtitle = "Test",
            focusTag = "TEST",
            dimensions = listOf("Aggression", "Range", "Mobility", "Precision"),
            dimensionWeights = listOf(1.2, 1.1, 1.0, 1.1),
            questions = emptyList(),
            presets = listOf(sniperPreset, cqcPreset),
            coachQuickPrompts = emptyList()
        )

        val aggressiveAnswers = listOf(
            QuizOption("a", "Aggressive", "Close", listOf(0.95, 0.15, 0.95, 0.35)),
            QuizOption("b", "Fast", "Slide", listOf(0.92, 0.20, 0.96, 0.40)),
            QuizOption("c", "RPM", "Fast", listOf(0.95, 0.25, 0.90, 0.42)),
            QuizOption("d", "Entry", "Breach", listOf(0.95, 0.22, 0.92, 0.40))
        )

        val result = ScoringEngine.evaluate(pillar, aggressiveAnswers)
        assertEquals("cqc", result.topMatch.preset.id)
        assertTrue("Expected top match >= 95%, got ${result.topMatch.matchPercent}", result.topMatch.matchPercent >= 95)
        assertTrue(result.topMatch.combinedScore > result.alternatives.first().combinedScore)
    }

    @Test
    fun offlineJsonDatasets_parseCleanlyAndContainFourIndependentPillars() {
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val manifestAdapter = moshi.adapter(GameCatalogManifest::class.java)
        val gameAdapter = moshi.adapter(GameModule::class.java)

        val assetsDir = File("src/main/assets/games")
        val manifestFile = File(assetsDir, "manifest.json")
        assertTrue("manifest.json must exist at ${manifestFile.absolutePath}", manifestFile.exists())

        val manifest = manifestAdapter.fromJson(manifestFile.readText())
        assertNotNull(manifest)
        assertEquals(4, manifest!!.games.size)

        manifest.games.forEach { fileName ->
            val gameFile = File(assetsDir, fileName)
            assertTrue("$fileName must exist", gameFile.exists())
            val game = gameAdapter.fromJson(gameFile.readText())
            assertNotNull("Failed to parse $fileName", game)
            assertEquals("Expected 4 pillars in ${game!!.name}", 4, game.pillars.size)

            PillarType.entries.forEach { pillarType ->
                val pillar = game.getPillar(pillarType)
                assertNotNull("Missing pillar $pillarType in ${game.name}", pillar)
                assertEquals(
                    "Expected 4 questions in ${game.name} -> $pillarType",
                    4,
                    pillar!!.questions.size
                )
                assertTrue(
                    "Expected >= 2 presets in ${game.name} -> $pillarType",
                    pillar.presets.size >= 2
                )
                pillar.presets.forEach { preset ->
                    assertTrue("Share code blank in ${preset.id}", preset.shareCode.isNotBlank())
                    assertEquals(pillar.dimensions.size, preset.weights.size)
                }
            }
        }
    }
}
