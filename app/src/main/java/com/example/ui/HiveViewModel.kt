package com.example.ui

import android.app.Application
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AuditEventEntity
import com.example.data.local.DropEntity
import com.example.data.local.HiveDatabase
import com.example.data.local.HiveSettingsEntity
import com.example.data.local.VisitedUrlEntity
import com.example.data.network.CandidateFinding
import com.example.data.repository.HiveRepository
import com.example.model.AuditCategory
import com.example.model.DropBucket
import com.example.model.HiveMode
import com.example.model.HiveTab
import com.example.model.HuntRunPhase
import com.example.model.StrainProfile
import com.example.model.TargetKind
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import kotlin.random.Random

data class BundleExportState(
    val jsonText: String,
    val file: File,
    val dropCount: Int,
    val urlCount: Int
)

data class HiveUiState(
    val activeTab: HiveTab = HiveTab.HIVE,
    val settings: HiveSettingsEntity = HiveSettingsEntity(),
    val targetSubjectInput: String = "",
    val selectedTargetKind: TargetKind = TargetKind.ANY,
    val taskIdInput: String = "hunt-001",
    val huntPhase: HuntRunPhase = HuntRunPhase.IDLE,
    val progressCurrent: Int = 0,
    val progressTotal: Int = 0,
    val jitterRemainingMs: Long = 0L,
    val jitterTotalMs: Long = 0L,
    val lastProbeMessage: String = "Ready. Enter a subject, item, file, or video to hunt online.",
    val isNetworkOnline: Boolean = true,
    val lastRunUsedLiveWeb: Boolean? = null,
    val duplicatesSkippedThisRun: Int = 0,
    val mainAddedThisRun: Int = 0,
    val quarantineAddedThisRun: Int = 0,
    val mainDrops: List<DropEntity> = emptyList(),
    val quarantineDrops: List<DropEntity> = emptyList(),
    val visitedUrls: List<VisitedUrlEntity> = emptyList(),
    val visitedUrlCount: Int = 0,
    val auditEvents: List<AuditEventEntity> = emptyList(),
    val activeDropBucket: DropBucket = DropBucket.MAIN,
    val dropSearchQuery: String = "",
    val selectedAuditCategory: AuditCategory? = null,
    val showVisitedRegistryTab: Boolean = false,
    val snackbarMessage: String? = null,
    val singleDropJsonPreview: String? = null,
    val bundleExportState: BundleExportState? = null
) {
    val activeMode: HiveMode
        get() = runCatching { HiveMode.valueOf(settings.mode) }.getOrDefault(HiveMode.STANDALONE)

    val activeStrain: StrainProfile
        get() = runCatching { StrainProfile.valueOf(settings.strainProfile) }.getOrDefault(StrainProfile.BALANCED)
}

class HiveViewModel(application: Application) : AndroidViewModel(application) {

    private val database = HiveDatabase.getInstance(application)
    private val repository = HiveRepository(application, database.hiveDao())

    private val localUi = MutableStateFlow(
        HiveUiState(isNetworkOnline = repository.isNetworkOnline())
    )

    val uiState: StateFlow<HiveUiState> = combine(
        localUi,
        repository.settings,
        repository.mainDrops,
        repository.quarantineDrops,
        repository.visitedUrls,
        repository.auditEvents
    ) { values ->
        val base = values[0] as HiveUiState
        val settings = values[1] as HiveSettingsEntity
        @Suppress("UNCHECKED_CAST")
        val mainDrops = values[2] as List<DropEntity>
        @Suppress("UNCHECKED_CAST")
        val quarantineDrops = values[3] as List<DropEntity>
        @Suppress("UNCHECKED_CAST")
        val visitedUrls = values[4] as List<VisitedUrlEntity>
        @Suppress("UNCHECKED_CAST")
        val auditEvents = values[5] as List<AuditEventEntity>

        base.copy(
            settings = settings,
            mainDrops = mainDrops,
            quarantineDrops = quarantineDrops,
            visitedUrls = visitedUrls,
            visitedUrlCount = visitedUrls.size,
            auditEvents = auditEvents
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HiveUiState()
    )

    private var huntJob: Job? = null
    private var pendingCandidates: List<CandidateFinding> = emptyList()
    private var pendingIndex: Int = 0
    private var activeTaskNumber: Int = 1

    init {
        viewModelScope.launch {
            repository.ensureDefaultSettings()
            refreshNetworkStatus()
        }
    }

    fun selectTab(tab: HiveTab) {
        refreshNetworkStatus()
        localUi.update { it.copy(activeTab = tab) }
    }

    fun updateTargetSubject(value: String) {
        localUi.update { it.copy(targetSubjectInput = value) }
    }

    fun selectTargetKind(kind: TargetKind) {
        localUi.update { it.copy(selectedTargetKind = kind) }
    }

    fun updateTaskId(value: String) {
        localUi.update { it.copy(taskIdInput = value) }
    }

    fun generateNextTaskId() {
        activeTaskNumber += 1
        val next = "hunt-%03d".format(activeTaskNumber)
        localUi.update { it.copy(taskIdInput = next) }
    }

    fun refreshNetworkStatus() {
        val online = repository.isNetworkOnline()
        localUi.update { it.copy(isNetworkOnline = online) }
    }

    fun onStartOrPauseClicked() {
        when (localUi.value.huntPhase) {
            HuntRunPhase.STARTING, HuntRunPhase.WIP -> pauseHunt()
            HuntRunPhase.PAUSED -> resumeHunt()
            HuntRunPhase.IDLE, HuntRunPhase.COMPLETED -> startNewHunt()
        }
    }

    fun resetHuntState() {
        huntJob?.cancel()
        pendingCandidates = emptyList()
        pendingIndex = 0
        localUi.update {
            it.copy(
                huntPhase = HuntRunPhase.IDLE,
                progressCurrent = 0,
                progressTotal = 0,
                jitterRemainingMs = 0L,
                jitterTotalMs = 0L,
                duplicatesSkippedThisRun = 0,
                mainAddedThisRun = 0,
                quarantineAddedThisRun = 0,
                lastProbeMessage = "Ready. Enter a subject, item, file, or video to hunt online."
            )
        }
    }

    private fun startNewHunt() {
        val query = localUi.value.targetSubjectInput.trim()
        if (query.isEmpty()) {
            localUi.update {
                it.copy(snackbarMessage = "Enter a subject, item, file, or video to hunt for.")
            }
            return
        }
        val taskId = localUi.value.taskIdInput.trim().ifEmpty { "hunt-001" }
        val targetKind = localUi.value.selectedTargetKind
        val currentSettings = uiState.value.settings

        huntJob?.cancel()
        pendingCandidates = emptyList()
        pendingIndex = 0

        huntJob = viewModelScope.launch {
            refreshNetworkStatus()
            localUi.update {
                it.copy(
                    taskIdInput = taskId,
                    huntPhase = HuntRunPhase.STARTING,
                    progressCurrent = 0,
                    progressTotal = 0,
                    jitterRemainingMs = 0L,
                    jitterTotalMs = 0L,
                    duplicatesSkippedThisRun = 0,
                    mainAddedThisRun = 0,
                    quarantineAddedThisRun = 0,
                    lastProbeMessage = "Initializing scout worker for \"$query\"..."
                )
            }

            repository.logAudit(
                category = AuditCategory.HUNT,
                title = "Started hunt ($taskId)",
                detail = "Target: \"$query\" [${targetKind.label}] • Mode: ${uiState.value.activeMode.label}",
                taskId = taskId
            )

            // Brief starting state so operator sees worker initialization
            delay(550L)

            val (usedLiveWeb, candidates) = repository.fetchCandidates(
                query = query,
                targetKind = targetKind,
                settings = currentSettings
            )

            val strain = uiState.value.activeStrain
            pendingCandidates = candidates.take(strain.defaultProbes.coerceAtLeast(candidates.size).coerceAtMost(10))
            pendingIndex = 0

            if (pendingCandidates.isEmpty()) {
                localUi.update {
                    it.copy(
                        huntPhase = HuntRunPhase.COMPLETED,
                        lastRunUsedLiveWeb = usedLiveWeb,
                        lastProbeMessage = "No matching records surfaced for \"$query\"."
                    )
                }
                return@launch
            }

            localUi.update {
                it.copy(
                    huntPhase = HuntRunPhase.WIP,
                    progressCurrent = 0,
                    progressTotal = pendingCandidates.size,
                    lastRunUsedLiveWeb = usedLiveWeb,
                    lastProbeMessage = if (usedLiveWeb) {
                        "Online swarm locked onto ${pendingCandidates.size} candidate leads."
                    } else {
                        "Offline cache mode: staged ${pendingCandidates.size} local leads."
                    }
                )
            }

            runProbeLoop(taskId, query)
        }
    }

    private fun pauseHunt() {
        huntJob?.cancel()
        localUi.update {
            it.copy(
                huntPhase = HuntRunPhase.PAUSED,
                jitterRemainingMs = 0L,
                lastProbeMessage = "Hunt paused by operator at probe ${it.progressCurrent}/${it.progressTotal}."
            )
        }
        viewModelScope.launch {
            repository.logAudit(
                category = AuditCategory.HUNT,
                title = "Paused hunt",
                detail = "Paused at ${localUi.value.progressCurrent}/${localUi.value.progressTotal} probes.",
                taskId = localUi.value.taskIdInput
            )
        }
    }

    private fun resumeHunt() {
        val query = localUi.value.targetSubjectInput.trim()
        val taskId = localUi.value.taskIdInput.trim().ifEmpty { "hunt-001" }
        huntJob?.cancel()
        huntJob = viewModelScope.launch {
            localUi.update {
                it.copy(
                    huntPhase = HuntRunPhase.WIP,
                    lastProbeMessage = "Resuming polite probe sequence..."
                )
            }
            repository.logAudit(
                category = AuditCategory.HUNT,
                title = "Resumed hunt",
                detail = "Resuming from probe ${pendingIndex + 1}/${pendingCandidates.size}.",
                taskId = taskId
            )
            runProbeLoop(taskId, query)
        }
    }

    private suspend fun runProbeLoop(taskId: String, query: String) {
        while (pendingIndex < pendingCandidates.size) {
            val currentSettings = uiState.value.settings
            val strain = uiState.value.activeStrain
            val lowBatteryMultiplier = if (currentSettings.respectBatteryHeat && isBatteryLow()) 1.5 else 1.0
            val delayMs = (Random.nextLong(strain.minDelayMs, strain.maxDelayMs + 1) * lowBatteryMultiplier).toLong()

            var remaining = delayMs
            localUi.update {
                it.copy(
                    jitterTotalMs = delayMs,
                    jitterRemainingMs = remaining
                )
            }

            while (remaining > 0L) {
                val step = minOf(100L, remaining)
                delay(step)
                remaining -= step
                localUi.update { it.copy(jitterRemainingMs = remaining) }
            }

            val candidate = pendingCandidates[pendingIndex]
            val outcome = repository.processCandidate(
                candidate = candidate,
                taskId = taskId,
                querySubject = query,
                settings = currentSettings
            )
            pendingIndex += 1

            localUi.update { state ->
                val dupDelta = if (outcome.wasDuplicate) 1 else 0
                val mainDelta = if (outcome.routedBucket == DropBucket.MAIN) 1 else 0
                val quarDelta = if (outcome.routedBucket == DropBucket.QUARANTINE) 1 else 0
                val statusText = when {
                    outcome.wasDuplicate -> "Skipped duplicate: ${candidate.sourceDomain}"
                    outcome.routedBucket == DropBucket.MAIN -> "Saved to Main Drops (${candidate.confidence}%): ${candidate.title.take(36)}"
                    else -> "Held in Quarantine (${candidate.confidence}%): ${candidate.title.take(36)}"
                }
                state.copy(
                    progressCurrent = pendingIndex,
                    duplicatesSkippedThisRun = state.duplicatesSkippedThisRun + dupDelta,
                    mainAddedThisRun = state.mainAddedThisRun + mainDelta,
                    quarantineAddedThisRun = state.quarantineAddedThisRun + quarDelta,
                    lastProbeMessage = statusText
                )
            }
        }

        localUi.update {
            it.copy(
                huntPhase = HuntRunPhase.COMPLETED,
                jitterRemainingMs = 0L,
                jitterTotalMs = 0L,
                lastProbeMessage = "Hunt complete: ${it.mainAddedThisRun} Main, ${it.quarantineAddedThisRun} Quarantine, ${it.duplicatesSkippedThisRun} duplicates skipped."
            )
        }
        repository.logAudit(
            category = AuditCategory.HUNT,
            title = "Completed hunt ($taskId)",
            detail = "Finished ${pendingCandidates.size} probes for \"$query\".",
            taskId = taskId
        )
    }

    private fun isBatteryLow(): Boolean {
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val status = getApplication<Application>().registerReceiver(null, filter) ?: return false
        val level = status.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = status.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (level < 0 || scale <= 0) return false
        return (level * 100f / scale) <= 20f
    }

    // Settings & Doctrine controls
    fun setHiveMode(mode: HiveMode) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(mode = mode.name) }
            repository.logAudit(
                category = AuditCategory.DOCTRINE,
                title = "Switched mode to ${mode.label}",
                detail = mode.shortHelp,
                taskId = "system"
            )
        }
    }

    fun updateUnitId(newUnitId: String) {
        val clean = newUnitId.trim().ifEmpty { "unit-android-01" }
        viewModelScope.launch {
            repository.updateSettings { it.copy(unitId = clean) }
            repository.logAudit(
                category = AuditCategory.DOCTRINE,
                title = "Updated Unit ID",
                detail = "Device identity set to $clean.",
                taskId = "system"
            )
        }
    }

    fun setMoralScore(score: Int) {
        val clamped = score.coerceIn(0, 100)
        viewModelScope.launch {
            repository.updateSettings { it.copy(moralScore = clamped) }
        }
    }

    fun commitMoralScoreAudit(score: Int) {
        viewModelScope.launch {
            repository.logAudit(
                category = AuditCategory.DOCTRINE,
                title = "Moral Meter set to $score",
                detail = "Updated filtering threshold and autonomy guardrails.",
                taskId = "system"
            )
        }
    }

    fun setStrainProfile(profile: StrainProfile) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(strainProfile = profile.name) }
            repository.logAudit(
                category = AuditCategory.DOCTRINE,
                title = "Pacer set to ${profile.label}",
                detail = profile.description,
                taskId = "system"
            )
        }
    }

    fun toggleStripTracking(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(stripTrackingParams = enabled) }
        }
    }

    fun toggleBatteryHeat(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(respectBatteryHeat = enabled) }
        }
    }

    fun toggleQuarantineUnverified(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(quarantineUnverifiedDomains = enabled) }
        }
    }

    // Drop Zone actions
    fun selectDropBucket(bucket: DropBucket) {
        localUi.update { it.copy(activeDropBucket = bucket) }
    }

    fun updateDropSearch(query: String) {
        localUi.update { it.copy(dropSearchQuery = query) }
    }

    fun approveToMain(drop: DropEntity) {
        viewModelScope.launch {
            repository.approveToMain(drop)
            localUi.update { it.copy(snackbarMessage = "Approved \"${drop.title.take(28)}\" to Main Drops.") }
        }
    }

    fun moveToQuarantine(drop: DropEntity) {
        viewModelScope.launch {
            repository.moveToQuarantine(drop)
            localUi.update { it.copy(snackbarMessage = "Moved to Quarantine for review.") }
        }
    }

    fun dismissDrop(drop: DropEntity) {
        viewModelScope.launch {
            repository.dismissDrop(drop)
            localUi.update { it.copy(snackbarMessage = "Finding dismissed.") }
        }
    }

    fun previewDropJson(drop: DropEntity) {
        val json = repository.exportSingleDropJson(drop)
        localUi.update { it.copy(singleDropJsonPreview = json) }
    }

    fun dismissSingleDropJson() {
        localUi.update { it.copy(singleDropJsonPreview = null) }
    }

    fun createNmtSyncBundle() {
        viewModelScope.launch {
            val (json, file) = repository.buildNmtSyncBundleJson()
            val state = uiState.value
            localUi.update {
                it.copy(
                    bundleExportState = BundleExportState(
                        jsonText = json,
                        file = file,
                        dropCount = state.mainDrops.size + state.quarantineDrops.size,
                        urlCount = state.visitedUrlCount
                    )
                )
            }
        }
    }

    fun dismissBundleExport() {
        localUi.update { it.copy(bundleExportState = null) }
    }

    // Audit actions
    fun setAuditCategoryFilter(category: AuditCategory?) {
        localUi.update { it.copy(selectedAuditCategory = category) }
    }

    fun setAuditRegistryView(showRegistry: Boolean) {
        localUi.update { it.copy(showVisitedRegistryTab = showRegistry) }
    }

    fun clearVisitedRegistry() {
        viewModelScope.launch {
            repository.clearVisitedRegistry()
            localUi.update { it.copy(snackbarMessage = "Visited URL registry cleared.") }
        }
    }

    fun clearAuditHistory() {
        viewModelScope.launch {
            repository.clearAuditHistory()
            localUi.update { it.copy(snackbarMessage = "Audit history cleared.") }
        }
    }

    fun showMessage(msg: String) {
        localUi.update { it.copy(snackbarMessage = msg) }
    }

    fun clearSnackbar() {
        localUi.update { it.copy(snackbarMessage = null) }
    }
}
