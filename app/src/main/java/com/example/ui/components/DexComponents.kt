package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.HuntRunPhase
import com.example.ui.theme.DexBorder
import com.example.ui.theme.DexCharcoal
import com.example.ui.theme.DexCrimson
import com.example.ui.theme.DexCrimsonDark
import com.example.ui.theme.DexEmerald
import com.example.ui.theme.DexMutedText
import com.example.ui.theme.DexOffWhite
import com.example.ui.theme.DexSurface
import com.example.ui.theme.DexSurfaceElevated
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusStartingYellowOutline
import com.example.ui.theme.StatusWipOrangeOutline

@Composable
fun DexHeaderBar(
    isOnline: Boolean,
    huntPhase: HuntRunPhase,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DexSurfaceElevated, DexCharcoal)
                )
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(DexCrimsonDark.copy(alpha = 0.35f))
                    .border(1.dp, DexCrimson, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Radar,
                    contentDescription = "Hunt and Peck Scanner",
                    tint = DexCrimson,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Text(
                    text = "Hunt & Peck Hive",
                    style = MaterialTheme.typography.titleMedium,
                    color = DexOffWhite,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Local-First Research Swarm",
                    style = MaterialTheme.typography.bodySmall,
                    color = DexMutedText
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (huntPhase == HuntRunPhase.STARTING || huntPhase == HuntRunPhase.WIP) {
                HuntStatusPill(phase = huntPhase)
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = DexSurface,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isOnline) DexEmerald.copy(alpha = 0.6f) else DexBorder
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (isOnline) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                        contentDescription = if (isOnline) "Online" else "Offline",
                        tint = if (isOnline) DexEmerald else DexMutedText,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (isOnline) "Online" else "Offline",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isOnline) DexEmerald else DexMutedText
                    )
                }
            }
        }
    }
}

@Composable
fun HuntStatusPill(
    phase: HuntRunPhase,
    modifier: Modifier = Modifier
) {
    val (label, outlineColor, textColor) = when (phase) {
        HuntRunPhase.STARTING -> Triple("STARTING", StatusStartingYellowOutline, StatusStartingYellowOutline)
        HuntRunPhase.WIP -> Triple("WIP", StatusWipOrangeOutline, StatusWipOrangeOutline)
        HuntRunPhase.PAUSED -> Triple("PAUSED", DexMutedText, DexOffWhite)
        HuntRunPhase.COMPLETED -> Triple("DONE", DexEmerald, DexEmerald)
        HuntRunPhase.IDLE -> Triple("READY", DexBorder, DexMutedText)
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = DexCharcoal,
        border = BorderStroke(1.2.dp, outlineColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(outlineColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = textColor
            )
        }
    }
}

@Composable
fun DexCard(
    modifier: Modifier = Modifier,
    borderColor: Color = DexBorder,
    accentLeftBar: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = DexSurface,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            if (accentLeftBar) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(48.dp)
                        .padding(top = 14.dp)
                        .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                        .background(DexCrimson)
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                content = content
            )
        }
    }
}

@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.SemiBold
        ),
        color = DexMutedText,
        modifier = modifier
    )
}
