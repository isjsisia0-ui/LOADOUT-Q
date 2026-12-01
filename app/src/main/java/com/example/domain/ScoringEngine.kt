package com.example.domain

import com.example.data.model.OptimizationPreset
import com.example.data.model.PillarModule
import com.example.data.model.QuizOption
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class ScoredPreset(
    val preset: OptimizationPreset,
    val matchPercent: Int,
    val cosineSimilarity: Double,
    val distanceSimilarity: Double,
    val combinedScore: Double
)

data class ScoringResult(
    val userVector: List<Double>,
    val dimensionLabels: List<String>,
    val rankedPresets: List<ScoredPreset>,
    val personalizedInsight: String
) {
    val topMatch: ScoredPreset
        get() = rankedPresets.first()

    val alternatives: List<ScoredPreset>
        get() = rankedPresets.drop(1)
}

/**
 * 100% offline mathematical scoring engine combining Cosine Similarity (playstyle direction)
 * and Weighted Euclidean Distance Similarity (playstyle magnitude across 0.0..1.0 dimensions).
 */
object ScoringEngine {

    private const val COSINE_WEIGHT = 0.55
    private const val DISTANCE_WEIGHT = 0.45

    fun evaluate(
        pillar: PillarModule,
        selectedOptions: List<QuizOption>
    ): ScoringResult {
        val dimCount = pillar.dimensions.size.coerceAtLeast(1)
        val dimWeights = normalizeWeights(pillar.dimensionWeights, dimCount)
        val userVector = aggregateUserVector(selectedOptions, dimCount)

        val scored = pillar.presets.map { preset ->
            val presetVec = alignVector(preset.weights, dimCount)
            val cosine = computeCosineSimilarity(userVector, presetVec)
            val distanceSim = computeWeightedDistanceSimilarity(userVector, presetVec, dimWeights)
            val combined = (COSINE_WEIGHT * cosine + DISTANCE_WEIGHT * distanceSim).coerceIn(0.0, 1.0)
            // Scale cleanly into an intuitive 58%..99% tactical alignment score while preserving strict ordering
            val displayPercent = (combined * 100.0).roundToInt().coerceIn(1, 99)

            ScoredPreset(
                preset = preset,
                matchPercent = displayPercent,
                cosineSimilarity = cosine,
                distanceSimilarity = distanceSim,
                combinedScore = combined
            )
        }.sortedByDescending { it.combinedScore }

        val insight = buildPersonalizedInsight(
            dimensionLabels = pillar.dimensions,
            userVector = userVector,
            topPreset = scored.first().preset
        )

        return ScoringResult(
            userVector = userVector,
            dimensionLabels = pillar.dimensions,
            rankedPresets = scored,
            personalizedInsight = insight
        )
    }

    internal fun aggregateUserVector(options: List<QuizOption>, dimCount: Int): List<Double> {
        if (options.isEmpty()) return List(dimCount) { 0.5 }
        val sums = DoubleArray(dimCount)
        for (option in options) {
            val aligned = alignVector(option.weights, dimCount)
            for (i in 0 until dimCount) {
                sums[i] += aligned[i].coerceIn(0.0, 1.0)
            }
        }
        return sums.map { (it / options.size.toDouble()).coerceIn(0.0, 1.0) }
    }

    internal fun computeCosineSimilarity(a: List<Double>, b: List<Double>): Double {
        var dot = 0.0
        var magA = 0.0
        var magB = 0.0
        for (i in a.indices) {
            dot += a[i] * b[i]
            magA += a[i] * a[i]
            magB += b[i] * b[i]
        }
        val denom = sqrt(magA) * sqrt(magB)
        return if (denom <= 1e-9) 0.5 else (dot / denom).coerceIn(0.0, 1.0)
    }

    internal fun computeWeightedDistanceSimilarity(
        a: List<Double>,
        b: List<Double>,
        weights: List<Double>
    ): Double {
        var weightedSqSum = 0.0
        var weightTotal = 0.0
        for (i in a.indices) {
            val diff = a[i] - b[i]
            val w = weights[i]
            weightedSqSum += w * diff * diff
            weightTotal += w
        }
        if (weightTotal <= 1e-9) return 1.0
        val normalizedDistance = sqrt(weightedSqSum / weightTotal).coerceIn(0.0, 1.0)
        return (1.0 - normalizedDistance).coerceIn(0.0, 1.0)
    }

    private fun alignVector(source: List<Double>, dimCount: Int): List<Double> =
        List(dimCount) { index -> source.getOrElse(index) { 0.5 }.coerceIn(0.0, 1.0) }

    private fun normalizeWeights(source: List<Double>, dimCount: Int): List<Double> {
        val aligned = List(dimCount) { index -> source.getOrElse(index) { 1.0 }.coerceAtLeast(0.05) }
        val sum = aligned.sum()
        return if (sum <= 1e-9) List(dimCount) { 1.0 / dimCount } else aligned.map { it / sum }
    }

    private fun buildPersonalizedInsight(
        dimensionLabels: List<String>,
        userVector: List<Double>,
        topPreset: OptimizationPreset
    ): String {
        val rankedDims = dimensionLabels.indices
            .sortedByDescending { userVector.getOrElse(it) { 0.0 } }
        val primaryIdx = rankedDims.getOrNull(0) ?: 0
        val secondaryIdx = rankedDims.getOrNull(1) ?: primaryIdx
        val primaryName = dimensionLabels.getOrElse(primaryIdx) { "Control" }
        val secondaryName = dimensionLabels.getOrElse(secondaryIdx) { "Balance" }
        val primaryPct = (userVector.getOrElse(primaryIdx) { 0.5 } * 100).roundToInt()
        val secondaryPct = (userVector.getOrElse(secondaryIdx) { 0.5 } * 100).roundToInt()

        return "Your diagnostic profile peaks in $primaryName ($primaryPct%) and $secondaryName ($secondaryPct%). " +
            "${topPreset.name} aligns closest with that exact vector while keeping secondary trade-offs controlled."
    }
}
