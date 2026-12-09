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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.DropEntity
import com.example.model.DropBucket
import com.example.ui.BundleExportState
import com.example.ui.HiveUiState
import com.example.ui.components.DexCard
import com.example.ui.theme.DexBorder
import com.example.ui.theme.DexCharcoal
import com.example.ui.theme.DexCrimson
import com.example.ui.theme.DexCrimsonDark
import com.example.ui.theme.DexCrimsonSoft
import com.example.ui.theme.DexEmerald
import com.example.ui.theme.DexEmeraldSoft
import com.example.ui.theme.DexMutedText
import com.example.ui.theme.DexOffWhite
import com.example.ui.theme.DexSlateBlue
import com.example.ui.theme.DexSlateBlueSoft
import com.example.ui.theme.DexSubtleText
import com.example.ui.theme.DexSurfaceElevated
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun DropZoneScreen(
    state: HiveUiState,
    onSelectBucket: (DropBucket) -> Unit,
    onSearchChange: (String) -> Unit,
    onApproveToMain: (DropEntity) -> Unit,
    onMoveToQuarantine: (DropEntity) -> Unit,
    onDismissDrop: (DropEntity) -> Unit,
    onExportDropJson: (DropEntity) -> Unit,
    onOpenUrl: (String) -> Unit,
    onCreateNmtBundle: () -> Unit,
    onDismissSingleDropPreview: () -> Unit,
    onCopyText: (String) -> Unit,
    onDismissBundleModal: () -> Unit,
    onShareBundle: (BundleExportState) -> Unit,
    onSaveBundleToDevice: (BundleExportState) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeList = if (state.activeDropBucket == DropBucket.MAIN) {
        state.mainDrops
    } else {
        state.quarantineDrops
    }
    val query = state.dropSearchQuery.trim()
    val filteredList = if (query.isEmpty()) {
        activeList
    } else {
        activeList.filter { drop ->
            drop.title.contains(query, ignoreCase = true) ||
                drop.sourceDomain.contains(query, ignoreCase = true) ||
                drop.keywordsCsv.contains(query, ignoreCase = true) ||
                drop.canonicalUrl.contains(query, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // NMT Sync Bundle Banner Button
        item {
            Button(
                onClick = onCreateNmtBundle,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("create_nmt_bundle_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DexCrimsonDark,
                    contentColor = DexOffWhite
                ),
                border = BorderStroke(1.dp, DexCrimson)
            ) {
                Icon(
                    imageVector = Icons.Filled.Archive,
                    contentDescription = "Create NMT Sync Bundle",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Create NMT Sync Bundle",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Sub-tabs: Main Drops vs Quarantine
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DropBucketTab(
                    label = "Main Drops (${state.mainDrops.size})",
                    selected = state.activeDropBucket == DropBucket.MAIN,
                    onClick = { onSelectBucket(DropBucket.MAIN) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tab_main_drops")
                )
                DropBucketTab(
                    label = "Quarantine (${state.quarantineDrops.size})",
                    selected = state.activeDropBucket == DropBucket.QUARANTINE,
                    onClick = { onSelectBucket(DropBucket.QUARANTINE) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tab_quarantine_drops")
                )
            }
        }

        // Search Filter
        item {
            OutlinedTextField(
                value = state.dropSearchQuery,
                onValueChange = onSearchChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("drop_search_input"),
                placeholder = { Text("Filter drops by title, domain, or tag...", color = DexSubtleText) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Filter drops",
                        tint = DexMutedText
                    )
                },
                trailingIcon = {
                    if (state.dropSearchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear filter",
                                tint = DexMutedText
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DexCrimson,
                    unfocusedBorderColor = DexBorder,
                    focusedContainerColor = DexCharcoal,
                    unfocusedContainerColor = DexCharcoal,
                    focusedTextColor = DexOffWhite,
                    unfocusedTextColor = DexOffWhite
                )
            )
        }

        if (filteredList.isEmpty()) {
            item {
                DexCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = if (state.activeDropBucket == DropBucket.MAIN) {
                                Icons.Filled.Inbox
                            } else {
                                Icons.Filled.Shield
                            },
                            contentDescription = "Empty Drop Zone",
                            tint = DexMutedText,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (state.activeDropBucket == DropBucket.MAIN) {
                                "No Main Drops yet"
                            } else {
                                "Quarantine is clear"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = DexOffWhite
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (state.activeDropBucket == DropBucket.MAIN) {
                                "Enter a subject, item, file, or video on the Hive tab and tap Start Hunt."
                            } else {
                                "Lower-confidence or unverified findings appear here for manual review."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = DexMutedText
                        )
                    }
                }
            }
        } else {
            items(filteredList, key = { it.id }) { drop ->
                DropItemCard(
                    drop = drop,
                    isQuarantine = state.activeDropBucket == DropBucket.QUARANTINE,
                    onApproveToMain = { onApproveToMain(drop) },
                    onMoveToQuarantine = { onMoveToQuarantine(drop) },
                    onDismiss = { onDismissDrop(drop) },
                    onExportJson = { onExportDropJson(drop) },
                    onOpenUrl = { onOpenUrl(drop.canonicalUrl) }
                )
            }
        }
    }

    // Single Drop JSON Preview Modal
    state.singleDropJsonPreview?.let { json ->
        AlertDialog(
            onDismissRequest = onDismissSingleDropPreview,
            containerColor = DexSurfaceElevated,
            titleContentColor = DexOffWhite,
            textContentColor = DexMutedText,
            title = { Text("Drop JSON Export") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = json,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = DexOffWhite
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCopyText(json)
                        onDismissSingleDropPreview()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DexCrimson)
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy JSON", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy JSON")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissSingleDropPreview) {
                    Text("Close", color = DexMutedText)
                }
            }
        )
    }

    // Full NMT Sync Bundle Export Modal
    state.bundleExportState?.let { bundle ->
        AlertDialog(
            onDismissRequest = onDismissBundleModal,
            containerColor = DexSurfaceElevated,
            titleContentColor = DexOffWhite,
            textContentColor = DexMutedText,
            title = { Text("NMT Sync Bundle Ready") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Packaged ${bundle.dropCount} drops and ${bundle.urlCount} canonical URLs for your desktop coordinator.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DexOffWhite
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = DexCharcoal,
                        border = BorderStroke(1.dp, DexBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(10.dp)
                        ) {
                            Text(
                                text = bundle.jsonText,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = DexMutedText
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onSaveBundleToDevice(bundle) },
                        border = BorderStroke(1.dp, DexBorder)
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = "Save file", modifier = Modifier.size(16.dp), tint = DexOffWhite)
                        Spacer(Modifier.width(4.dp))
                        Text("Save", color = DexOffWhite)
                    }
                    Button(
                        onClick = { onShareBundle(bundle) },
                        colors = ButtonDefaults.buttonColors(containerColor = DexCrimson)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = "Share bundle", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Share")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissBundleModal) {
                    Text("Close", color = DexMutedText)
                }
            }
        )
    }
}

@Composable
private fun DropBucketTab(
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

@Composable
private fun DropItemCard(
    drop: DropEntity,
    isQuarantine: Boolean,
    onApproveToMain: () -> Unit,
    onMoveToQuarantine: () -> Unit,
    onDismiss: () -> Unit,
    onExportJson: () -> Unit,
    onOpenUrl: () -> Unit
) {
    val highConfidence = drop.confidence >= 80
    val badgeBg = if (highConfidence) DexEmeraldSoft else DexSlateBlueSoft
    val badgeBorder = if (highConfidence) DexEmerald else DexSlateBlue

    DexCard(borderColor = if (isQuarantine) DexBorder else DexBorder) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = DexSurfaceElevated,
                        border = BorderStroke(1.dp, DexBorder)
                    ) {
                        Text(
                            text = drop.targetKind,
                            style = MaterialTheme.typography.labelSmall,
                            color = DexMutedText,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = drop.sourceDomain,
                        style = MaterialTheme.typography.labelSmall,
                        color = DexSubtleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = drop.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = DexOffWhite
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = badgeBg,
                border = BorderStroke(1.dp, badgeBorder)
            ) {
                Text(
                    text = "${drop.confidence}%",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = badgeBorder,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Clean Canonical URL row (clickable)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onOpenUrl),
            shape = RoundedCornerShape(8.dp),
            color = DexCharcoal,
            border = BorderStroke(1.dp, DexBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = drop.canonicalUrl,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = DexSlateBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = "Open canonical URL",
                    tint = DexMutedText,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        if (drop.summary.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = drop.summary,
                style = MaterialTheme.typography.bodySmall,
                color = DexMutedText,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }

        val keywords = drop.keywordsList()
        if (keywords.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                keywords.forEach { tag ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = DexSurfaceElevated,
                        border = BorderStroke(1.dp, DexBorder)
                    ) {
                        Text(
                            text = "#$tag",
                            style = MaterialTheme.typography.labelSmall,
                            color = DexMutedText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isQuarantine) {
                Button(
                    onClick = onApproveToMain,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .testTag("approve_drop_${drop.id}"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DexCrimson,
                        contentColor = DexOffWhite
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = "Approve to Main", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Approve to Main", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                }
            } else {
                OutlinedButton(
                    onClick = onMoveToQuarantine,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, DexBorder),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Icon(Icons.Filled.Shield, contentDescription = "Move to Quarantine", modifier = Modifier.size(16.dp), tint = DexMutedText)
                    Spacer(Modifier.width(5.dp))
                    Text("Quarantine", maxLines = 1, color = DexOffWhite, style = MaterialTheme.typography.labelMedium)
                }
            }

            OutlinedButton(
                onClick = onExportJson,
                modifier = Modifier.height(42.dp),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, DexBorder),
                contentPadding = PaddingValues(horizontal = 10.dp)
            ) {
                Icon(Icons.Filled.Code, contentDescription = "Export JSON", modifier = Modifier.size(16.dp), tint = DexOffWhite)
                Spacer(Modifier.width(4.dp))
                Text("JSON", color = DexOffWhite, style = MaterialTheme.typography.labelMedium)
            }

            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier
                    .height(42.dp)
                    .testTag("dismiss_drop_${drop.id}"),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, DexBorder),
                contentPadding = PaddingValues(horizontal = 10.dp)
            ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = "Dismiss finding", modifier = Modifier.size(16.dp), tint = DexMutedText)
            }
        }
    }
}
