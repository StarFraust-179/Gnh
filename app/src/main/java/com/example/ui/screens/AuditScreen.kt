package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AuditCategory
import com.example.ui.HiveUiState
import com.example.ui.components.DexCard
import com.example.ui.theme.DexBorder
import com.example.ui.theme.DexCrimson
import com.example.ui.theme.DexCrimsonDark
import com.example.ui.theme.DexCrimsonSoft
import com.example.ui.theme.DexEmerald
import com.example.ui.theme.DexMutedText
import com.example.ui.theme.DexOffWhite
import com.example.ui.theme.DexSlateBlue
import com.example.ui.theme.DexSubtleText
import com.example.ui.theme.DexSurfaceElevated
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AuditScreen(
    state: HiveUiState,
    onToggleRegistryView: (Boolean) -> Unit,
    onCategorySelected: (AuditCategory?) -> Unit,
    onClearRegistry: () -> Unit,
    onClearAuditLog: () -> Unit,
    modifier: Modifier = Modifier
) {
    var confirmClearRegistry by remember { mutableStateOf(false) }
    var confirmClearLog by remember { mutableStateOf(false) }
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }

    val filteredEvents = if (state.selectedAuditCategory == null) {
        state.auditEvents
    } else {
        state.auditEvents.filter { it.category == state.selectedAuditCategory.name }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Sub-view toggle: Activity Log vs Visited URL Registry
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AuditModeTab(
                    label = "Activity Log (${state.auditEvents.size})",
                    selected = !state.showVisitedRegistryTab,
                    onClick = { onToggleRegistryView(false) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("audit_log_tab")
                )
                AuditModeTab(
                    label = "URL Registry (${state.visitedUrlCount})",
                    selected = state.showVisitedRegistryTab,
                    onClick = { onToggleRegistryView(true) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("audit_registry_tab")
                )
            }
        }

        if (!state.showVisitedRegistryTab) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = state.selectedAuditCategory == null,
                        onClick = { onCategorySelected(null) },
                        label = { Text("All") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DexCrimsonDark,
                            selectedLabelColor = DexOffWhite,
                            containerColor = DexSurfaceElevated,
                            labelColor = DexMutedText
                        )
                    )
                    AuditCategory.entries.forEach { cat ->
                        val selected = state.selectedAuditCategory == cat
                        FilterChip(
                            selected = selected,
                            onClick = { onCategorySelected(cat) },
                            label = { Text(cat.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DexCrimsonDark,
                                selectedLabelColor = DexOffWhite,
                                containerColor = DexSurfaceElevated,
                                labelColor = DexMutedText
                            )
                        )
                    }
                }
            }

            if (state.auditEvents.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(
                            onClick = { confirmClearLog = true },
                            border = BorderStroke(1.dp, DexBorder),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp), tint = DexMutedText)
                            Spacer(Modifier.width(6.dp))
                            Text("Clear Log", color = DexMutedText, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            if (filteredEvents.isEmpty()) {
                item {
                    DexCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Filled.History, contentDescription = null, tint = DexMutedText, modifier = Modifier.size(36.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("No audit entries yet", style = MaterialTheme.typography.titleMedium, color = DexOffWhite)
                            Text("Actions, probes, deduplication skips, and exports are logged here.", style = MaterialTheme.typography.bodySmall, color = DexMutedText)
                        }
                    }
                }
            } else {
                items(filteredEvents, key = { it.id }) { ev ->
                    DexCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = DexSurfaceElevated,
                                border = BorderStroke(1.dp, DexBorder)
                            ) {
                                Text(
                                    text = ev.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DexCrimson,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "${ev.taskId} • ${timeFormat.format(Date(ev.timestamp))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DexSubtleText
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = ev.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = DexOffWhite,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = ev.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = DexMutedText
                        )
                    }
                }
            }
        } else {
            // Visited URL Registry view
            if (state.visitedUrls.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Deduplication prevents re-fetching seen URLs.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DexMutedText,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = { confirmClearRegistry = true },
                            border = BorderStroke(1.dp, DexBorder),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Reset Registry", color = DexOffWhite, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            if (state.visitedUrls.isEmpty()) {
                item {
                    DexCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Filled.Link, contentDescription = null, tint = DexMutedText, modifier = Modifier.size(36.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("Visited URL Registry is empty", style = MaterialTheme.typography.titleMedium, color = DexOffWhite)
                            Text("Canonical URLs discovered during hunts are recorded here.", style = MaterialTheme.typography.bodySmall, color = DexMutedText)
                        }
                    }
                }
            } else {
                items(state.visitedUrls, key = { it.canonicalUrl }) { entry ->
                    DexCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = entry.domain,
                                style = MaterialTheme.typography.labelMedium,
                                color = DexEmerald
                            )
                            Text(
                                text = "${entry.hitCount}x seen • ${entry.taskId}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DexSubtleText
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = entry.canonicalUrl,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = DexSlateBlue,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (confirmClearRegistry) {
        AlertDialog(
            onDismissRequest = { confirmClearRegistry = false },
            containerColor = DexSurfaceElevated,
            titleContentColor = DexOffWhite,
            textContentColor = DexMutedText,
            title = { Text("Reset Visited URL Registry?") },
            text = { Text("Future hunts will be able to re-visit and re-import previously seen URLs.") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearRegistry()
                        confirmClearRegistry = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DexCrimson)
                ) { Text("Reset") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearRegistry = false }) { Text("Cancel", color = DexMutedText) }
            }
        )
    }

    if (confirmClearLog) {
        AlertDialog(
            onDismissRequest = { confirmClearLog = false },
            containerColor = DexSurfaceElevated,
            titleContentColor = DexOffWhite,
            textContentColor = DexMutedText,
            title = { Text("Clear Audit Log?") },
            text = { Text("Removes historical activity events from this device.") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAuditLog()
                        confirmClearLog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DexCrimson)
                ) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearLog = false }) { Text("Cancel", color = DexMutedText) }
            }
        )
    }
}

@Composable
private fun AuditModeTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) DexCrimsonSoft else DexSurfaceElevated,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) DexCrimson else DexBorder
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) DexOffWhite else DexMutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
