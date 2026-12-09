package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.HiveTab
import com.example.ui.BundleExportState
import com.example.ui.HiveUiState
import com.example.ui.HiveViewModel
import com.example.ui.components.DexHeaderBar
import com.example.ui.screens.AuditScreen
import com.example.ui.screens.DropZoneScreen
import com.example.ui.screens.HiveScreen
import com.example.ui.screens.MoralsPaceScreen
import com.example.ui.theme.DexBorder
import com.example.ui.theme.DexCharcoal
import com.example.ui.theme.DexCrimson
import com.example.ui.theme.DexCrimsonSoft
import com.example.ui.theme.DexMutedText
import com.example.ui.theme.DexOffWhite
import com.example.ui.theme.DexSurface
import com.example.ui.theme.DexSurfaceElevated
import com.example.ui.theme.HuntPeckHiveTheme
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val darkScrim = DexCharcoal.toArgb()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(darkScrim),
            navigationBarStyle = SystemBarStyle.dark(darkScrim)
        )
        setContent {
            HuntPeckHiveTheme {
                val viewModel: HiveViewModel = viewModel()
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                HuntPeckHiveApp(state = state, viewModel = viewModel)
            }
        }
    }
}

@Composable
fun HuntPeckHiveApp(
    state: HiveUiState,
    viewModel: HiveViewModel
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingSaveBundle by remember { mutableStateOf<BundleExportState?>(null) }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        val bundle = pendingSaveBundle
        if (uri != null && bundle != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(bundle.jsonText.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                viewModel.showMessage("Saved NMT Sync Bundle to device.")
                viewModel.dismissBundleExport()
            }.onFailure {
                viewModel.showMessage("Could not save file: ${it.localizedMessage ?: "unknown error"}")
            }
        }
        pendingSaveBundle = null
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    BackHandler(enabled = state.activeTab != HiveTab.HIVE) {
        viewModel.selectTab(HiveTab.HIVE)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(DexCharcoal)
    ) {
        val useNavRail = maxWidth >= 700.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = DexCharcoal,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = DexSurfaceElevated,
                        contentColor = DexOffWhite,
                        actionColor = DexCrimson
                    )
                }
            },
            bottomBar = {
                if (!useNavRail) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DexSurface)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        HorizontalDivider(color = DexBorder, thickness = 1.dp)
                        NavigationBar(
                            containerColor = DexSurface,
                            contentColor = DexOffWhite,
                            tonalElevation = 0.dp
                        ) {
                            HiveTab.entries.forEach { tab ->
                                val selected = state.activeTab == tab
                                val badgeCount = if (tab == HiveTab.DROP_ZONE) {
                                    state.mainDrops.size + state.quarantineDrops.size
                                } else {
                                    0
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase(Locale.US)}"),
                                    icon = {
                                        TabIconWithBadge(
                                            tab = tab,
                                            selected = selected,
                                            badgeCount = badgeCount
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.title,
                                            maxLines = 1,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = DexOffWhite,
                                        selectedTextColor = DexOffWhite,
                                        indicatorColor = DexCrimsonSoft,
                                        unselectedIconColor = DexMutedText,
                                        unselectedTextColor = DexMutedText
                                    )
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars),
                        containerColor = DexSurface,
                        contentColor = DexOffWhite
                    ) {
                        HiveTab.entries.forEach { tab ->
                            val selected = state.activeTab == tab
                            val badgeCount = if (tab == HiveTab.DROP_ZONE) {
                                state.mainDrops.size + state.quarantineDrops.size
                            } else {
                                0
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase(Locale.US)}"),
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        badgeCount = badgeCount
                                    )
                                },
                                label = { Text(tab.title) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = DexOffWhite,
                                    selectedTextColor = DexOffWhite,
                                    indicatorColor = DexCrimsonSoft,
                                    unselectedIconColor = DexMutedText,
                                    unselectedTextColor = DexMutedText
                                )
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 640.dp)
                    ) {
                        DexHeaderBar(
                            isOnline = state.isNetworkOnline,
                            huntPhase = state.huntPhase
                        )
                        HorizontalDivider(color = DexBorder, thickness = 1.dp)

                        when (state.activeTab) {
                            HiveTab.HIVE -> HiveScreen(
                                state = state,
                                onModeSelected = viewModel::setHiveMode,
                                onUnitIdSaved = viewModel::updateUnitId,
                                onTargetSubjectChange = viewModel::updateTargetSubject,
                                onTargetKindSelected = viewModel::selectTargetKind,
                                onTaskIdChange = viewModel::updateTaskId,
                                onNextTaskId = viewModel::generateNextTaskId,
                                onStartOrPauseClick = viewModel::onStartOrPauseClicked,
                                onResetHuntClick = viewModel::resetHuntState
                            )

                            HiveTab.DROP_ZONE -> DropZoneScreen(
                                state = state,
                                onSelectBucket = viewModel::selectDropBucket,
                                onSearchChange = viewModel::updateDropSearch,
                                onApproveToMain = viewModel::approveToMain,
                                onMoveToQuarantine = viewModel::moveToQuarantine,
                                onDismissDrop = viewModel::dismissDrop,
                                onExportDropJson = viewModel::previewDropJson,
                                onOpenUrl = { url ->
                                    runCatching {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                        context.startActivity(intent)
                                    }.onFailure {
                                        viewModel.showMessage("No browser available to open link.")
                                    }
                                },
                                onCreateNmtBundle = viewModel::createNmtSyncBundle,
                                onDismissSingleDropPreview = viewModel::dismissSingleDropJson,
                                onCopyText = { txt ->
                                    clipboard.setText(AnnotatedString(txt))
                                    viewModel.showMessage("Copied JSON to clipboard.")
                                },
                                onDismissBundleModal = viewModel::dismissBundleExport,
                                onShareBundle = { bundle ->
                                    runCatching {
                                        val authority = "${context.packageName}.fileprovider"
                                        val uri = FileProvider.getUriForFile(context, authority, bundle.file)
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "application/json"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            putExtra(Intent.EXTRA_SUBJECT, "Hunt & Peck NMT Sync Bundle")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "Share NMT Sync Bundle"))
                                    }.onFailure {
                                        clipboard.setText(AnnotatedString(bundle.jsonText))
                                        viewModel.showMessage("Copied NMT Sync Bundle JSON to clipboard.")
                                    }
                                    viewModel.dismissBundleExport()
                                },
                                onSaveBundleToDevice = { bundle ->
                                    pendingSaveBundle = bundle
                                    createDocumentLauncher.launch(bundle.file.name)
                                }
                            )

                            HiveTab.MORALS_PACE -> MoralsPaceScreen(
                                state = state,
                                onMoralScoreChange = viewModel::setMoralScore,
                                onMoralScoreFinished = viewModel::commitMoralScoreAudit,
                                onStrainSelected = viewModel::setStrainProfile,
                                onToggleStripTracking = viewModel::toggleStripTracking,
                                onToggleBatteryHeat = viewModel::toggleBatteryHeat,
                                onToggleQuarantineUnverified = viewModel::toggleQuarantineUnverified
                            )

                            HiveTab.AUDIT -> AuditScreen(
                                state = state,
                                onToggleRegistryView = viewModel::setAuditRegistryView,
                                onCategorySelected = viewModel::setAuditCategoryFilter,
                                onClearRegistry = viewModel::clearVisitedRegistry,
                                onClearAuditLog = viewModel::clearAuditHistory
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIconWithBadge(
    tab: HiveTab,
    selected: Boolean,
    badgeCount: Int
) {
    val icon = when (tab) {
        HiveTab.HIVE -> if (selected) Icons.Filled.Radar else Icons.Outlined.Radar
        HiveTab.DROP_ZONE -> if (selected) Icons.Filled.Inventory2 else Icons.Outlined.Inventory2
        HiveTab.MORALS_PACE -> if (selected) Icons.Filled.Tune else Icons.Outlined.Tune
        HiveTab.AUDIT -> if (selected) Icons.Filled.History else Icons.Outlined.History
    }

    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = DexCrimson,
                    contentColor = Color(0xFFF2F2F2)
                ) {
                    Text(if (badgeCount > 99) "99+" else "$badgeCount")
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = tab.title)
        }
    } else {
        Icon(imageVector = icon, contentDescription = tab.title)
    }
}
