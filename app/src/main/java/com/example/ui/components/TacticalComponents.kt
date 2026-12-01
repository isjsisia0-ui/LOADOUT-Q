package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.PillarType
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PillarHudAccent
import com.example.ui.theme.PillarPerformanceAccent
import com.example.ui.theme.PillarSensitivityAccent
import com.example.ui.theme.PillarWeaponAccent
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@DrawableRes
fun resolveGameBannerRes(bannerKey: String): Int = when (bannerKey.lowercase()) {
    "codm" -> R.drawable.img_banner_codm
    "delta" -> R.drawable.img_banner_delta
    "pubgm" -> R.drawable.img_banner_pubgm
    "warzone" -> R.drawable.img_banner_warzone
    else -> R.drawable.img_banner_codm
}

fun pillarAccentColor(type: PillarType): Color = when (type) {
    PillarType.WEAPON -> PillarWeaponAccent
    PillarType.HUD -> PillarHudAccent
    PillarType.SENSITIVITY -> PillarSensitivityAccent
    PillarType.PERFORMANCE -> PillarPerformanceAccent
}

fun pillarIcon(type: PillarType): ImageVector = when (type) {
    PillarType.WEAPON -> Icons.Rounded.GpsFixed
    PillarType.HUD -> Icons.Rounded.GridView
    PillarType.SENSITIVITY -> Icons.Rounded.TrackChanges
    PillarType.PERFORMANCE -> Icons.Rounded.Speed
}

@Composable
fun TacticalStatusPill(
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    leadingDot: Boolean = true,
    icon: ImageVector? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = accentColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.42f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(14.dp)
                )
            } else if (leadingDot) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun TelemetryDimensionRow(
    label: String,
    userValue: Double,
    presetValue: Double,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val animatedUser by animateFloatAsState(
        targetValue = userValue.toFloat().coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 320f),
        label = "user_telemetry_bar"
    )
    val animatedPreset by animateFloatAsState(
        targetValue = presetValue.toFloat().coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 320f),
        label = "preset_telemetry_bar"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary,
                fontWeight = FontWeight.Medium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "YOU ${(userValue * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = accentColor
                )
                Text(
                    text = "PRESET ${(presetValue * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = TextMuted
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(SurfaceElevated)
                .border(0.5.dp, SurfaceBorder, RoundedCornerShape(4.dp))
        ) {
            // Preset target underlay bar
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedPreset)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(TextSecondary.copy(alpha = 0.25f))
            )
            // User vector foreground bar
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedUser)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(accentColor)
            )
        }
    }
}

@Composable
fun SegmentedQuizProgressBar(
    currentStep: Int,
    totalSteps: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for (i in 0 until totalSteps) {
            val isCompleted = i < currentStep
            val isActive = i == currentStep
            val segmentColor = when {
                isCompleted -> accentColor
                isActive -> accentColor.copy(alpha = 0.72f)
                else -> SurfaceElevated
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(segmentColor)
            )
        }
    }
}
