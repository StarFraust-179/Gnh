package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.HiveMode
import com.example.model.HuntRunPhase
import com.example.model.TargetKind
import com.example.ui.HiveUiState
import com.example.ui.components.DexCard
import com.example.ui.components.HuntStatusPill
import com.example.ui.components.SectionLabel
import com.example.ui.theme.DexBorder
import com.example.ui.theme.DexCharcoal
import com.example.ui.theme.DexCrimson
import com.example.ui.theme.DexCrimsonDark
import com.example.ui.theme.DexCrimsonSoft
import com.example.ui.theme.DexEmerald
import com.example.ui.theme.DexMutedText
import com.example.ui.theme.DexOffWhite
import com.example.ui.theme.DexSubtleText
import com.example.ui.theme.DexSurfaceElevated
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Locale

@Composable
fun HiveScreen(
    state: HiveUiState,
    onModeSelected: (HiveMode) -> Unit,
    onUnitIdSaved: (String) -> Unit,
    onTargetSubjectChange: (String) -> Unit,
    onTargetKindSelected: (TargetKind) -> Unit,
    onTaskIdChange: (String) -> Unit,
    onNextTaskId: () -> Unit,
    onStartOrPauseClick: () -> Unit,
    onResetHuntClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showEditUnitDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Unit Identity Card
        item {
            DexCard(accentLeftBar = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        SectionLabel(text = "Unit Identity")
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = state.settings.unitId,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = DexOffWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            IconButton(
                                onClick = { showEditUnitDialog = true },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("edit_unit_id_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Edit Unit ID",
                                    tint = DexMutedText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    HuntStatusPill(phase = state.huntPhase)
                }

                Spacer(modifier = Modifier.height(12.dp))
                SectionLabel(text = "Operating Mode")
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HiveMode.entries.forEach { mode ->
                        val selected = state.activeMode == mode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onModeSelected(mode) }
                                .testTag("mode_${mode.name.lowercase(Locale.US)}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) DexCrimsonSoft else DexSurfaceElevated,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) DexCrimson else DexBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (mode == HiveMode.STANDALONE) {
                                        Icons.Filled.PhoneAndroid
                                    } else {
                                        Icons.Filled.Sync
                                    },
                                    contentDescription = mode.label,
                                    tint = if (selected) DexOffWhite else DexMutedText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) DexOffWhite else DexMutedText,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = state.activeMode.shortHelp,
                    style = MaterialTheme.typography.bodySmall,
                    color = DexMutedText
                )
            }
        }

        // 2. Hunt Task & Subject/Item/File/Video Search Box
        item {
            DexCard {
                SectionLabel(text = "Hunt Target")
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Subject, Item, File, or Video to Hunt Online",
                    style = MaterialTheme.typography.titleMedium,
                    color = DexOffWhite
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = state.targetSubjectInput,
                    onValueChange = onTargetSubjectChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("target_subject_input"),
                    placeholder = {
                        Text(
                            text = "Type a subject, item, file, PDF, or video...",
                            color = DexSubtleText
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Target search icon",
                            tint = DexCrimson
                        )
                    },
                    trailingIcon = {
                        if (state.targetSubjectInput.isNotEmpty()) {
                            IconButton(
                                onClick = { onTargetSubjectChange("") },
                                modifier = Modifier.testTag("clear_subject_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear target text",
                                    tint = DexMutedText
                                )
                            }
                        }
                    },
                    singleLine = false,
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (state.huntPhase == HuntRunPhase.IDLE || state.huntPhase == HuntRunPhase.COMPLETED) {
                                onStartOrPauseClick()
                            }
                        }
                    ),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DexCrimson,
                        unfocusedBorderColor = DexBorder,
                        focusedContainerColor = DexCharcoal,
                        unfocusedContainerColor = DexCharcoal,
                        focusedTextColor = DexOffWhite,
                        unfocusedTextColor = DexOffWhite,
                        cursorColor = DexCrimson
                    )
                )

                // Quick sample picks when box is empty
                AnimatedVisibility(visible = state.targetSubjectInput.isBlank()) {
                    Column {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "Solar inverter manual pdf",
                                "Voyager golden record video",
                                "RISC-V open hardware",
                                "Apollo 11 guidance software"
                            ).forEach { sample ->
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { onTargetSubjectChange(sample) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = DexSurfaceElevated,
                                    border = BorderStroke(1.dp, DexBorder)
                                ) {
                                    Text(
                                        text = sample,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = DexMutedText,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                SectionLabel(text = "Target Format")
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TargetKind.entries.forEach { kind ->
                        val selected = state.selectedTargetKind == kind
                        FilterChip(
                            selected = selected,
                            onClick = { onTargetKindSelected(kind) },
                            label = { Text(kind.label) },
                            modifier = Modifier.testTag("target_kind_${kind.name.lowercase(Locale.US)}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DexCrimsonDark,
                                selectedLabelColor = DexOffWhite,
                                containerColor = DexSurfaceElevated,
                                labelColor = DexMutedText
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = DexBorder,
                                selectedBorderColor = DexCrimson
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = state.taskIdInput,
                        onValueChange = onTaskIdChange,
                        label = { Text("Task ID") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("task_id_input"),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DexCrimson,
                            unfocusedBorderColor = DexBorder,
                            focusedContainerColor = DexCharcoal,
                            unfocusedContainerColor = DexCharcoal,
                            focusedTextColor = DexOffWhite,
                            unfocusedTextColor = DexOffWhite,
                            focusedLabelColor = DexOffWhite,
                            unfocusedLabelColor = DexMutedText
                        )
                    )

                    OutlinedButton(
                        onClick = onNextTaskId,
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("next_task_id_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, DexBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DexOffWhite)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "Generate next Task ID",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New ID")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                val isRunning = state.huntPhase == HuntRunPhase.WIP || state.huntPhase == HuntRunPhase.STARTING
                val buttonText = when (state.huntPhase) {
                    HuntRunPhase.STARTING, HuntRunPhase.WIP -> "Pause Hunt"
                    HuntRunPhase.PAUSED -> "Resume Hunt"
                    HuntRunPhase.IDLE, HuntRunPhase.COMPLETED -> "Start Hunt"
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onStartOrPauseClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("hunt_action_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRunning) DexSurfaceElevated else DexCrimson,
                            contentColor = DexOffWhite
                        ),
                        border = if (isRunning) BorderStroke(1.dp, DexCrimson) else null
                    ) {
                        Icon(
                            imageVector = if (isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = buttonText,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = buttonText,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (state.huntPhase == HuntRunPhase.PAUSED || state.huntPhase == HuntRunPhase.COMPLETED) {
                        OutlinedButton(
                            onClick = onResetHuntClick,
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("reset_hunt_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, DexBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DexMutedText)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Reset hunt",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Live Swarm Telemetry Card
        item {
            DexCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionLabel(text = "Live Swarm Telemetry")
                    val sourceModeText = when (state.lastRunUsedLiveWeb) {
                        true -> "Live Web Probes"
                        false -> "Offline Local Cache"
                        null -> if (state.isNetworkOnline) "Web Ready" else "Offline Ready"
                    }
                    Text(
                        text = sourceModeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (state.lastRunUsedLiveWeb == true) DexEmerald else DexMutedText
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Progress bar
                val progressFraction = if (state.progressTotal > 0) {
                    (state.progressCurrent.toFloat() / state.progressTotal.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Hunt Progress",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DexOffWhite
                    )
                    Text(
                        text = "${state.progressCurrent} / ${state.progressTotal} probes",
                        style = MaterialTheme.typography.labelSmall,
                        color = DexOffWhite
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = DexCrimson,
                    trackColor = DexSurfaceElevated
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Jitter timer readout
                val jitterSec = state.jitterRemainingMs / 1000.0
                val jitterFraction = if (state.jitterTotalMs > 0L) {
                    (1f - (state.jitterRemainingMs.toFloat() / state.jitterTotalMs.toFloat())).coerceIn(0f, 1f)
                } else {
                    0f
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DexCharcoal,
                    border = BorderStroke(1.dp, DexBorder)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Timer,
                                    contentDescription = "Polite jitter countdown",
                                    tint = DexCrimson,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Polite Pacing Timer",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = DexOffWhite
                                )
                            }
                            Text(
                                text = if (state.jitterRemainingMs > 0L) {
                                    String.format(Locale.US, "%.1fs", jitterSec)
                                } else {
                                    "Standby"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state.jitterRemainingMs > 0L) DexOffWhite else DexMutedText
                            )
                        }
                        if (state.jitterRemainingMs > 0L) {
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { jitterFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = DexEmerald,
                                trackColor = DexSurfaceElevated
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = state.lastProbeMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = DexMutedText
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Metrics row: Deduplication + Strain
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TelemetryStatBox(
                        icon = {
                            Icon(
                                imageVector = Icons.Filled.VerifiedUser,
                                contentDescription = "Deduplicated URLs",
                                tint = DexEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = "Unique URLs Seen",
                        value = "${state.visitedUrlCount}",
                        subtext = "${state.duplicatesSkippedThisRun} dupes skipped",
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryStatBox(
                        icon = {
                            Icon(
                                imageVector = Icons.Filled.Speed,
                                contentDescription = "Device strain status",
                                tint = DexCrimson,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = "Device Strain",
                        value = state.activeStrain.label,
                        subtext = "Morals ${state.settings.moralScore}/100",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    if (showEditUnitDialog) {
        var draftId by remember(state.settings.unitId) { mutableStateOf(state.settings.unitId) }
        AlertDialog(
            onDismissRequest = { showEditUnitDialog = false },
            containerColor = DexSurfaceElevated,
            titleContentColor = DexOffWhite,
            textContentColor = DexMutedText,
            title = { Text("Rename Unit Identity") },
            text = {
                OutlinedTextField(
                    value = draftId,
                    onValueChange = { draftId = it },
                    label = { Text("Unit ID") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DexCrimson,
                        unfocusedBorderColor = DexBorder,
                        focusedTextColor = DexOffWhite,
                        unfocusedTextColor = DexOffWhite
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUnitIdSaved(draftId)
                        showEditUnitDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DexCrimson)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditUnitDialog = false }) {
                    Text("Cancel", color = DexMutedText)
                }
            }
        )
    }
}

@Composable
private fun TelemetryStatBox(
    icon: @Composable () -> Unit,
    label: String,
    value: String,
    subtext: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = DexCharcoal,
        border = BorderStroke(1.dp, DexBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                icon()
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = DexMutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = DexOffWhite
            )
            Text(
                text = subtext,
                style = MaterialTheme.typography.bodySmall,
                color = DexSubtleText
            )
        }
    }
}
