package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.StrainProfile
import com.example.model.evaluateMoralPolicy
import com.example.ui.HiveUiState
import com.example.ui.components.DexCard
import com.example.ui.components.SectionLabel
import com.example.ui.theme.DexBorder
import com.example.ui.theme.DexCharcoal
import com.example.ui.theme.DexCrimson
import com.example.ui.theme.DexCrimsonSoft
import com.example.ui.theme.DexEmerald
import com.example.ui.theme.DexMutedText
import com.example.ui.theme.DexOffWhite
import com.example.ui.theme.DexSubtleText
import com.example.ui.theme.DexSurfaceElevated
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun MoralsPaceScreen(
    state: HiveUiState,
    onMoralScoreChange: (Int) -> Unit,
    onMoralScoreFinished: (Int) -> Unit,
    onStrainSelected: (StrainProfile) -> Unit,
    onToggleStripTracking: (Boolean) -> Unit,
    onToggleBatteryHeat: (Boolean) -> Unit,
    onToggleQuarantineUnverified: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val policy = evaluateMoralPolicy(
        score = state.settings.moralScore,
        quarantineUnverified = state.settings.quarantineUnverifiedDomains
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Moral Meter Slider (0 to 100)
        item {
            DexCard(accentLeftBar = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        SectionLabel(text = "Moral Meter")
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = policy.tierTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = DexOffWhite
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = DexCharcoal,
                        border = BorderStroke(1.dp, DexCrimson)
                    ) {
                        Text(
                            text = "${policy.score}",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = DexOffWhite,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Slider(
                    value = state.settings.moralScore.toFloat(),
                    onValueChange = { onMoralScoreChange(it.roundToInt()) },
                    onValueChangeFinished = { onMoralScoreFinished(state.settings.moralScore) },
                    valueRange = 0f..100f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("moral_meter_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = DexCrimson,
                        activeTrackColor = DexCrimson,
                        inactiveTrackColor = DexSurfaceElevated
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("0 • Low Guardrails", style = MaterialTheme.typography.labelSmall, color = DexSubtleText)
                    Text("50 • Balanced", style = MaterialTheme.typography.labelSmall, color = DexSubtleText)
                    Text("100 • Strict", style = MaterialTheme.typography.labelSmall, color = DexSubtleText)
                }

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DexCharcoal,
                    border = BorderStroke(1.dp, DexBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Minimum Accepted Confidence",
                                style = MaterialTheme.typography.labelMedium,
                                color = DexMutedText
                            )
                            Text(
                                text = ">= ${policy.minConfidence}%",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = DexEmerald
                            )
                        }
                        Text(
                            text = policy.plainEnglishSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = DexOffWhite
                        )
                    }
                }
            }
        }

        // 2. Strain & Pacer Profile Selector
        item {
            DexCard {
                SectionLabel(text = "Strain & Pacer Profile")
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Control how fast the phone probes online sources and manages battery/heat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DexMutedText
                )
                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StrainProfile.entries.forEach { profile ->
                        val selected = state.activeStrain == profile
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onStrainSelected(profile) }
                                .testTag("strain_${profile.name.lowercase(Locale.US)}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) DexCrimsonSoft else DexSurfaceElevated,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) DexCrimson else DexBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = profile.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = DexOffWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = profile.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DexMutedText
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Selected profile",
                                        tint = DexCrimson,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Guardrail & Pacing Toggles
        item {
            DexCard {
                SectionLabel(text = "Safety & Cleanup Toggles")
                Spacer(modifier = Modifier.height(10.dp))

                DoctrineToggleRow(
                    icon = {
                        Icon(Icons.Filled.LinkOff, contentDescription = null, tint = DexCrimson, modifier = Modifier.size(20.dp))
                    },
                    title = "Strip Tracking Parameters",
                    description = "Automatically cleans utm_*, fbclid, and gclid tags before saving URLs.",
                    checked = state.settings.stripTrackingParams,
                    onCheckedChange = onToggleStripTracking,
                    testTag = "toggle_strip_tracking"
                )

                Spacer(modifier = Modifier.height(10.dp))

                DoctrineToggleRow(
                    icon = {
                        Icon(Icons.Filled.BatteryChargingFull, contentDescription = null, tint = DexEmerald, modifier = Modifier.size(20.dp))
                    },
                    title = "Low-Battery & Heat Saver",
                    description = "Adds extra polite cooldown delay whenever battery drops below 20%.",
                    checked = state.settings.respectBatteryHeat,
                    onCheckedChange = onToggleBatteryHeat,
                    testTag = "toggle_battery_heat"
                )

                Spacer(modifier = Modifier.height(10.dp))

                DoctrineToggleRow(
                    icon = {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = DexOffWhite, modifier = Modifier.size(20.dp))
                    },
                    title = "Quarantine Unverified Domains",
                    description = "Hold findings from unverified mirrors in Quarantine until you approve them.",
                    checked = state.settings.quarantineUnverifiedDomains,
                    onCheckedChange = onToggleQuarantineUnverified,
                    testTag = "toggle_quarantine_unverified"
                )
            }
        }
    }
}

@Composable
private fun DoctrineToggleRow(
    icon: @Composable () -> Unit,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = DexCharcoal,
        border = BorderStroke(1.dp, DexBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            icon()
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = DexOffWhite
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = DexMutedText
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(testTag),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = DexOffWhite,
                    checkedTrackColor = DexCrimson,
                    uncheckedThumbColor = DexMutedText,
                    uncheckedTrackColor = DexSurfaceElevated,
                    uncheckedBorderColor = DexBorder
                )
            )
        }
    }
}
