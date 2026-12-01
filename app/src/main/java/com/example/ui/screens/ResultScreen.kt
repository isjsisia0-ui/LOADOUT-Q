package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.GameModule
import com.example.data.model.PillarModule
import com.example.domain.ScoredPreset
import com.example.ui.components.TacticalStatusPill
import com.example.ui.components.TelemetryDimensionRow
import com.example.ui.components.pillarAccentColor
import com.example.ui.components.pillarIcon
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.AlertCoralDim
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnAccentDark
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceLow
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.CoachUiState
import com.example.ui.viewmodel.PillarCalibrationRecord
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultScreen(
    game: GameModule,
    pillar: PillarModule,
    record: PillarCalibrationRecord,
    isOnline: Boolean,
    onBack: () -> Unit,
    onSelectPreset: (String) -> Unit,
    onRetakeQuiz: () -> Unit,
    onAskCoach: (String) -> Unit,
    onFormatFullSettings: (ScoredPreset) -> String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val accent = pillarAccentColor(pillar.pillarType)

    val scoring = record.scoringResult
    val activePresetScored = remember(scoring, record.inspectedPresetId) {
        scoring.rankedPresets.firstOrNull { it.preset.id == record.inspectedPresetId }
            ?: scoring.topMatch
    }
    val isTopRecommended = activePresetScored.preset.id == scoring.topMatch.preset.id

    var copiedShareCode by remember(activePresetScored.preset.id) { mutableStateOf(false) }
    var coachInput by remember { mutableStateOf("") }

    LaunchedEffect(copiedShareCode) {
        if (copiedShareCode) {
            delay(2000L)
            copiedShareCode = false
        }
    }

    fun copyToClipboard(label: String, text: String, snackbarMsg: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        scope.launch {
            snackbarHostState.showSnackbar(snackbarMsg)
        }
    }

    Scaffold(
        containerColor = ObsidianBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = pillar.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${game.shortName} • Offline Scoring Result",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("result_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBg)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 36.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Hero Recommendation Card
                item(key = "top_match_hero") {
                    RecommendationHeroCard(
                        pillar = pillar,
                        scored = activePresetScored,
                        isTopRecommended = isTopRecommended,
                        accent = accent
                    )
                }

                // 2. One-Tap Share Code & Full Settings Copy Card
                item(key = "share_code_card") {
                    ShareCodeCopyCard(
                        scored = activePresetScored,
                        accent = accent,
                        copiedShareCode = copiedShareCode,
                        onCopyCode = {
                            copyToClipboard(
                                label = activePresetScored.preset.shareCodeLabel,
                                text = activePresetScored.preset.shareCode,
                                snackbarMsg = "Share code copied: ${activePresetScored.preset.shareCode}"
                            )
                            copiedShareCode = true
                        },
                        onCopyFullSettings = {
                            val formatted = onFormatFullSettings(activePresetScored)
                            copyToClipboard(
                                label = "${game.name} ${pillar.title}",
                                text = formatted,
                                snackbarMsg = "Full ${activePresetScored.preset.name} settings copied!"
                            )
                        }
                    )
                }

                // 3. Why This Works Tactical Breakdown
                item(key = "why_this_works") {
                    WhyThisWorksCard(
                        personalizedInsight = scoring.personalizedInsight,
                        whyThisWorks = activePresetScored.preset.whyThisWorks,
                        proTip = activePresetScored.preset.proTip,
                        accent = accent
                    )
                }

                // 4. Structured Settings Breakdown
                item(key = "settings_breakdown") {
                    SettingsBreakdownCard(
                        settings = activePresetScored.preset.settings,
                        accent = accent
                    )
                }

                // 5. Offline Mathematical Vector Telemetry (User vs Preset)
                item(key = "telemetry_bars") {
                    PlaystyleTelemetryCard(
                        dimensionLabels = scoring.dimensionLabels,
                        userVector = scoring.userVector,
                        presetVector = activePresetScored.preset.weights,
                        accent = accent
                    )
                }

                // 6. Alternative Runner-Up Presets
                if (scoring.rankedPresets.size > 1) {
                    item(key = "alternatives") {
                        AlternativePresetsSection(
                            rankedPresets = scoring.rankedPresets,
                            selectedPresetId = activePresetScored.preset.id,
                            accent = accent,
                            onSelectPreset = onSelectPreset
                        )
                    }
                }

                // 7. Optional Online AI Tactical Coach (Gemini via Firebase AI Logic)
                item(key = "ai_tactical_coach") {
                    AiTacticalCoachCard(
                        pillar = pillar,
                        record = record,
                        isOnline = isOnline,
                        inputText = coachInput,
                        onInputChange = { coachInput = it },
                        onSend = { prompt ->
                            onAskCoach(prompt)
                            if (prompt == coachInput) {
                                coachInput = ""
                            }
                        }
                    )
                }

                // 8. Recalibrate Button
                item(key = "recalibrate_cta") {
                    OutlinedButton(
                        onClick = onRetakeQuiz,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("result_retake_quiz_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, SurfaceBorder)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.result_retake_quiz),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecommendationHeroCard(
    pillar: PillarModule,
    scored: ScoredPreset,
    isTopRecommended: Boolean,
    accent: Color
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = BorderStroke(1.4.dp, accent.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.16f),
                            SurfaceCard,
                            SurfaceCard
                        )
                    )
                )
                .padding(18.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TacticalStatusPill(
                        label = if (isTopRecommended) stringResource(R.string.result_top_match) else "ALTERNATIVE MATCH",
                        accentColor = accent,
                        icon = pillarIcon(pillar.pillarType)
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SignalEmerald.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, SignalEmerald.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "${scored.matchPercent}% MATCH",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                            color = SignalEmerald,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = scored.preset.roleTag,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = scored.preset.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = scored.preset.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricChip(
                        label = "COSINE",
                        value = "${(scored.cosineSimilarity * 100).roundToInt()}%",
                        accent = TacticalCyan
                    )
                    MetricChip(
                        label = "DISTANCE FIT",
                        value = "${(scored.distanceSimilarity * 100).roundToInt()}%",
                        accent = accent
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricChip(label: String, value: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, SurfaceBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ShareCodeCopyCard(
    scored: ScoredPreset,
    accent: Color,
    copiedShareCode: Boolean,
    onCopyCode: () -> Unit,
    onCopyFullSettings: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = BorderStroke(1.dp, SurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = scored.preset.shareCodeLabel.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ObsidianBg,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = scored.preset.shareCode,
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                    color = accent,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onCopyCode,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("copy_share_code_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (copiedShareCode) SignalEmerald else accent,
                        contentColor = OnAccentDark
                    )
                ) {
                    Icon(
                        imageVector = if (copiedShareCode) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.cd_copy_code),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (copiedShareCode) "Copied!" else stringResource(R.string.result_copy_share_code),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onCopyFullSettings,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("copy_full_settings_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SurfaceBorder)
                ) {
                    Text(
                        text = stringResource(R.string.result_copy_full_settings),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun WhyThisWorksCard(
    personalizedInsight: String,
    whyThisWorks: String,
    proTip: String,
    accent: Color
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = BorderStroke(1.dp, SurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Psychology,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.result_why_this_works),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = personalizedInsight,
                style = MaterialTheme.typography.bodyMedium,
                color = accent,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = whyThisWorks,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary.copy(alpha = 0.92f)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SurfaceElevated,
                border = BorderStroke(1.dp, TacticalAmber.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = TacticalAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "TACTICAL PRO TIP",
                            style = MaterialTheme.typography.labelSmall,
                            color = TacticalAmber
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = proTip,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsBreakdownCard(
    settings: List<com.example.data.model.SettingEntry>,
    accent: Color
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = BorderStroke(1.dp, SurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Recommended Configuration",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            settings.forEachIndexed { index, entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(0.44f)) {
                        Text(
                            text = entry.category.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                        Text(
                            text = entry.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = entry.value,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(0.56f)
                    )
                }
                if (index < settings.lastIndex) {
                    HorizontalDivider(color = SurfaceBorder.copy(alpha = 0.65f))
                }
            }
        }
    }
}

@Composable
private fun PlaystyleTelemetryCard(
    dimensionLabels: List<String>,
    userVector: List<Double>,
    presetVector: List<Double>,
    accent: Color
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = BorderStroke(1.dp, SurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Playstyle Vector Telemetry",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            dimensionLabels.forEachIndexed { idx, label ->
                TelemetryDimensionRow(
                    label = label,
                    userValue = userVector.getOrElse(idx) { 0.5 },
                    presetValue = presetVector.getOrElse(idx) { 0.5 },
                    accentColor = accent
                )
            }
        }
    }
}

@Composable
private fun AlternativePresetsSection(
    rankedPresets: List<ScoredPreset>,
    selectedPresetId: String,
    accent: Color,
    onSelectPreset: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.result_runner_ups),
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(rankedPresets, key = { it.preset.id }) { item ->
                val isSelected = item.preset.id == selectedPresetId
                Surface(
                    modifier = Modifier
                        .width(210.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectPreset(item.preset.id) }
                        .testTag("alt_preset_${item.preset.id}"),
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) accent.copy(alpha = 0.16f) else SurfaceCard,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) accent else SurfaceBorder
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.preset.roleTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) accent else TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${item.matchPercent}%",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                color = SignalEmerald
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.preset.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiTacticalCoachCard(
    pillar: PillarModule,
    record: PillarCalibrationRecord,
    isOnline: Boolean,
    inputText: String,
    onInputChange: (String) -> Unit,
    onSend: (String) -> Unit
) {
    val isBusy = record.coachUiState is CoachUiState.Loading || record.coachUiState is CoachUiState.Streaming

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = BorderStroke(
            width = 1.2.dp,
            color = if (isOnline) TacticalCyan.copy(alpha = 0.55f) else TacticalAmber.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_coach_section")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = if (isOnline) TacticalCyan else TacticalAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.ai_coach_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (isOnline) {
                TacticalStatusPill(
                    label = stringResource(R.string.ai_coach_online_badge),
                    accentColor = SignalEmerald
                )
            } else {
                TacticalStatusPill(
                    label = stringResource(R.string.ai_coach_offline_badge),
                    accentColor = TacticalAmber,
                    icon = Icons.Rounded.CloudOff,
                    modifier = Modifier.testTag("ai_coach_offline_badge")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = if (isOnline) {
                    "Context locked: your game, pillar, quiz answers, and matched preset are automatically shared with Gemini for tailored advice."
                } else {
                    "All offline recommendations, telemetry, and share codes remain 100% active. Reconnect anytime to consult the Gemini AI Coach."
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            // Quick tactical prompt chips (active when online)
            if (pillar.coachQuickPrompts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(pillar.coachQuickPrompts, key = { it }) { quickPrompt ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = isOnline && !isBusy) { onSend(quickPrompt) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isOnline) SurfaceElevated else SurfaceLow,
                            border = BorderStroke(
                                1.dp,
                                if (isOnline) TacticalCyan.copy(alpha = 0.35f) else SurfaceBorder
                            )
                        ) {
                            Text(
                                text = quickPrompt,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isOnline) TextPrimary else TextMuted,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Conversation messages & active streaming output
            AnimatedVisibility(
                visible = record.coachMessages.isNotEmpty() || record.coachUiState !is CoachUiState.Idle
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    record.coachMessages.forEach { msg ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (msg.isUser) TacticalCyan.copy(alpha = 0.14f) else ObsidianBg,
                            border = BorderStroke(
                                1.dp,
                                if (msg.isUser) TacticalCyan.copy(alpha = 0.35f) else SurfaceBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = if (msg.isUser) "YOU" else "GEMINI TACTICAL COACH",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (msg.isUser) TacticalCyan else SignalEmerald
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                            }
                        }
                    }

                    when (val state = record.coachUiState) {
                        is CoachUiState.Loading -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ObsidianBg,
                                border = BorderStroke(1.dp, SurfaceBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = TacticalCyan,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.ai_coach_streaming),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }

                        is CoachUiState.Streaming -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ObsidianBg,
                                border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "GEMINI TACTICAL COACH • LIVE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TacticalCyan
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = state.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }

                        is CoachUiState.Error -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AlertCoralDim,
                                border = BorderStroke(1.dp, AlertCoral.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = AlertCoral,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }

                        CoachUiState.Idle, is CoachUiState.Success -> Unit
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = onInputChange,
                    enabled = isOnline && !isBusy,
                    placeholder = {
                        Text(
                            text = if (isOnline) {
                                stringResource(R.string.ai_coach_input_hint)
                            } else {
                                "Connect to internet to ask AI Coach"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TacticalCyan,
                        unfocusedBorderColor = SurfaceBorder,
                        disabledBorderColor = SurfaceBorder.copy(alpha = 0.5f),
                        focusedContainerColor = ObsidianBg,
                        unfocusedContainerColor = ObsidianBg,
                        disabledContainerColor = SurfaceLow,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_coach_input")
                )

                Button(
                    onClick = { onSend(inputText) },
                    enabled = isOnline && !isBusy && inputText.isNotBlank(),
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("ai_coach_send_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TacticalCyan,
                        contentColor = OnAccentDark,
                        disabledContainerColor = SurfaceElevated,
                        disabledContentColor = TextMuted
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.cd_send_coach),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
