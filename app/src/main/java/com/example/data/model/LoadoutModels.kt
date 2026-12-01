package com.example.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GameCatalogManifest(
    val schemaVersion: Int,
    val games: List<String>
)

enum class PillarType(
    val routeKey: String,
    val displayTitle: String,
    val shortTitle: String
) {
    WEAPON(
        routeKey = "weapon",
        displayTitle = "Weapon Optimization",
        shortTitle = "Weapons"
    ),
    HUD(
        routeKey = "hud",
        displayTitle = "HUD Optimization",
        shortTitle = "HUD Layout"
    ),
    SENSITIVITY(
        routeKey = "sensitivity",
        displayTitle = "Accuracy & Sensitivity",
        shortTitle = "Sensitivity"
    ),
    PERFORMANCE(
        routeKey = "performance",
        displayTitle = "Performance Optimization",
        shortTitle = "Performance"
    );

    companion object {
        fun fromRouteKey(key: String): PillarType =
            entries.firstOrNull { it.routeKey.equals(key, ignoreCase = true) || it.name.equals(key, ignoreCase = true) }
                ?: WEAPON
    }
}

@JsonClass(generateAdapter = true)
data class GameModule(
    val id: String,
    val name: String,
    val shortName: String,
    val genre: String,
    val platform: String,
    val tagline: String,
    val bannerKey: String,
    val datasetTier: String,
    val accentHex: String,
    val pillars: List<PillarModule>
) {
    fun getPillar(type: PillarType): PillarModule? =
        pillars.firstOrNull { it.pillarType == type }
}

@JsonClass(generateAdapter = true)
data class PillarModule(
    val type: String,
    val title: String,
    val subtitle: String,
    val focusTag: String,
    val dimensions: List<String>,
    val dimensionWeights: List<Double>,
    val questions: List<QuizQuestion>,
    val presets: List<OptimizationPreset>,
    val coachQuickPrompts: List<String>
) {
    val pillarType: PillarType
        get() = PillarType.fromRouteKey(type)
}

@JsonClass(generateAdapter = true)
data class QuizQuestion(
    val id: String,
    val prompt: String,
    val contextHint: String,
    val options: List<QuizOption>
)

@JsonClass(generateAdapter = true)
data class QuizOption(
    val id: String,
    val label: String,
    val detail: String,
    val weights: List<Double>
)

@JsonClass(generateAdapter = true)
data class OptimizationPreset(
    val id: String,
    val name: String,
    val roleTag: String,
    val summary: String,
    val weights: List<Double>,
    val whyThisWorks: String,
    val proTip: String,
    val shareCodeLabel: String,
    val shareCode: String,
    val settings: List<SettingEntry>
)

@JsonClass(generateAdapter = true)
data class SettingEntry(
    val category: String,
    val label: String,
    val value: String
)
