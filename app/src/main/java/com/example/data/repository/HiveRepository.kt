package com.example.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.local.AuditEventEntity
import com.example.data.local.DropEntity
import com.example.data.local.HiveDao
import com.example.data.local.HiveSettingsEntity
import com.example.data.local.VisitedUrlEntity
import com.example.data.network.CandidateFinding
import com.example.data.network.OnlineScoutClient
import com.example.model.AuditCategory
import com.example.model.DropBucket
import com.example.model.HiveMode
import com.example.model.StrainProfile
import com.example.model.TargetKind
import com.example.model.evaluateMoralPolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RouteOutcome(
    val wasDuplicate: Boolean,
    val routedBucket: DropBucket?,
    val canonicalUrl: String
)

class HiveRepository(
    private val context: Context,
    private val dao: HiveDao,
    private val scoutClient: OnlineScoutClient = OnlineScoutClient()
) {

    val mainDrops: Flow<List<DropEntity>> = dao.observeDropsByBucket(DropBucket.MAIN.name)
    val quarantineDrops: Flow<List<DropEntity>> = dao.observeDropsByBucket(DropBucket.QUARANTINE.name)
    val visitedUrls: Flow<List<VisitedUrlEntity>> = dao.observeVisitedUrls()
    val visitedUrlCount: Flow<Int> = dao.observeVisitedUrlCount()
    val auditEvents: Flow<List<AuditEventEntity>> = dao.observeAuditEvents()
    val settings: Flow<HiveSettingsEntity> = dao.observeSettings().map { it ?: HiveSettingsEntity() }

    suspend fun ensureDefaultSettings(): HiveSettingsEntity {
        val existing = dao.getSettingsOnce()
        if (existing != null) return existing
        val initial = HiveSettingsEntity()
        dao.upsertSettings(initial)
        return initial
    }

    suspend fun updateSettings(transform: (HiveSettingsEntity) -> HiveSettingsEntity) {
        val current = ensureDefaultSettings()
        val updated = transform(current)
        dao.upsertSettings(updated)
    }

    fun isNetworkOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun fetchCandidates(
        query: String,
        targetKind: TargetKind,
        settings: HiveSettingsEntity
    ): Pair<Boolean, List<CandidateFinding>> {
        val policy = evaluateMoralPolicy(settings.moralScore, settings.quarantineUnverifiedDomains)
        return scoutClient.huntOnlineOrFallback(
            query = query,
            targetKind = targetKind,
            stripTracking = settings.stripTrackingParams,
            autoExpand = policy.autoExpandsSearch
        )
    }

    suspend fun processCandidate(
        candidate: CandidateFinding,
        taskId: String,
        querySubject: String,
        settings: HiveSettingsEntity
    ): RouteOutcome {
        val existing = dao.findVisitedUrl(candidate.canonicalUrl)
        if (existing != null) {
            dao.upsertVisitedUrl(existing.copy(hitCount = existing.hitCount + 1))
            logAudit(
                category = AuditCategory.DEDUP,
                title = "Duplicate URL skipped",
                detail = "${candidate.canonicalUrl} already recorded (${existing.hitCount + 1} hits).",
                taskId = taskId
            )
            return RouteOutcome(wasDuplicate = true, routedBucket = null, canonicalUrl = candidate.canonicalUrl)
        }

        dao.upsertVisitedUrl(
            VisitedUrlEntity(
                canonicalUrl = candidate.canonicalUrl,
                rawUrl = candidate.rawUrl,
                domain = candidate.sourceDomain,
                taskId = taskId,
                firstSeenAt = System.currentTimeMillis(),
                hitCount = 1
            )
        )

        val policy = evaluateMoralPolicy(settings.moralScore, settings.quarantineUnverifiedDomains)
        val passesConfidence = candidate.confidence >= policy.minConfidence
        val passesVerification = !policy.strictQuarantine || candidate.isVerifiedSource
        val targetBucket = if (passesConfidence && passesVerification) {
            DropBucket.MAIN
        } else {
            DropBucket.QUARANTINE
        }

        dao.insertDrop(
            DropEntity(
                taskId = taskId,
                querySubject = querySubject,
                targetKind = candidate.mediaLabel,
                title = candidate.title,
                sourceDomain = candidate.sourceDomain,
                canonicalUrl = candidate.canonicalUrl,
                summary = candidate.summary,
                confidence = candidate.confidence,
                keywordsCsv = candidate.keywords.joinToString(", "),
                bucket = targetBucket.name,
                isVerifiedSource = candidate.isVerifiedSource
            )
        )

        val bucketWord = if (targetBucket == DropBucket.MAIN) "Main Drops" else "Quarantine"
        val reason = when {
            targetBucket == DropBucket.MAIN -> "Confidence ${candidate.confidence}% met >=${policy.minConfidence}% rule."
            !passesConfidence -> "Confidence ${candidate.confidence}% below >=${policy.minConfidence}% threshold."
            else -> "Held due to unverified domain under current Morals setting."
        }
        logAudit(
            category = AuditCategory.DROP,
            title = "Routed to $bucketWord: ${candidate.title.take(44)}",
            detail = "$reason (${candidate.sourceDomain})",
            taskId = taskId
        )

        return RouteOutcome(wasDuplicate = false, routedBucket = targetBucket, canonicalUrl = candidate.canonicalUrl)
    }

    suspend fun approveToMain(drop: DropEntity) {
        dao.updateDropBucket(drop.id, DropBucket.MAIN.name)
        logAudit(
            category = AuditCategory.DROP,
            title = "Approved to Main Drops",
            detail = "${drop.title} (${drop.canonicalUrl}) manually approved.",
            taskId = drop.taskId
        )
    }

    suspend fun moveToQuarantine(drop: DropEntity) {
        dao.updateDropBucket(drop.id, DropBucket.QUARANTINE.name)
        logAudit(
            category = AuditCategory.DROP,
            title = "Moved to Quarantine",
            detail = "${drop.title} held back for manual review.",
            taskId = drop.taskId
        )
    }

    suspend fun dismissDrop(drop: DropEntity) {
        dao.deleteDropById(drop.id)
        logAudit(
            category = AuditCategory.DROP,
            title = "Dismissed finding",
            detail = "Removed \"${drop.title}\" from Drop Zone.",
            taskId = drop.taskId
        )
    }

    suspend fun clearVisitedRegistry() {
        dao.clearVisitedUrls()
        logAudit(
            category = AuditCategory.DEDUP,
            title = "Visited URL registry cleared",
            detail = "All deduplication records reset by operator.",
            taskId = "system"
        )
    }

    suspend fun clearAuditHistory() {
        dao.clearAuditEvents()
        logAudit(
            category = AuditCategory.DOCTRINE,
            title = "Audit log reset",
            detail = "Started fresh local audit ledger.",
            taskId = "system"
        )
    }

    suspend fun logAudit(category: AuditCategory, title: String, detail: String, taskId: String) {
        dao.insertAuditEvent(
            AuditEventEntity(
                category = category.name,
                title = title,
                detail = detail,
                taskId = taskId
            )
        )
    }

    fun exportSingleDropJson(drop: DropEntity): String {
        return JSONObject().apply {
            put("schema", "hunt_peck_drop_v1")
            put("id", drop.id)
            put("task_id", drop.taskId)
            put("query_subject", drop.querySubject)
            put("target_kind", drop.targetKind)
            put("title", drop.title)
            put("source_domain", drop.sourceDomain)
            put("canonical_url", drop.canonicalUrl)
            put("summary", drop.summary)
            put("confidence_percent", drop.confidence)
            put("keywords", JSONArray(drop.keywordsList()))
            put("bucket", drop.bucket)
            put("verified_source", drop.isVerifiedSource)
            put("created_at_ms", drop.createdAt)
        }.toString(2)
    }

    suspend fun buildNmtSyncBundleJson(): Pair<String, File> {
        val settings = ensureDefaultSettings()
        val allDrops = dao.getAllDropsOnce()
        val visited = dao.getAllVisitedUrlsOnce()
        val audits = dao.getRecentAuditEventsOnce()
        val policy = evaluateMoralPolicy(settings.moralScore, settings.quarantineUnverifiedDomains)

        val isoFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        val now = Date()
        val modeEnum = runCatching { HiveMode.valueOf(settings.mode) }.getOrDefault(HiveMode.STANDALONE)
        val strainEnum = runCatching { StrainProfile.valueOf(settings.strainProfile) }.getOrDefault(StrainProfile.BALANCED)

        val root = JSONObject().apply {
            put("schema_version", "nmt_sync_bundle_v1")
            put("exported_at", isoFormatter.format(now))
            put("unit_identity", JSONObject().apply {
                put("unit_id", settings.unitId)
                put("mode", modeEnum.name)
                put("mode_label", modeEnum.label)
            })
            put("doctrine_and_pace", JSONObject().apply {
                put("moral_score", settings.moralScore)
                put("moral_tier", policy.tierTitle)
                put("min_confidence_threshold", policy.minConfidence)
                put("strain_profile", strainEnum.name)
                put("strip_tracking_params", settings.stripTrackingParams)
                put("respect_battery_heat", settings.respectBatteryHeat)
                put("quarantine_unverified_domains", settings.quarantineUnverifiedDomains)
            })
            put("stats", JSONObject().apply {
                put("total_drops", allDrops.size)
                put("main_drops", allDrops.count { it.bucket == DropBucket.MAIN.name })
                put("quarantine_drops", allDrops.count { it.bucket == DropBucket.QUARANTINE.name })
                put("visited_urls", visited.size)
            })
            put("visited_url_registry", JSONArray().apply {
                visited.forEach { v ->
                    put(JSONObject().apply {
                        put("canonical_url", v.canonicalUrl)
                        put("domain", v.domain)
                        put("task_id", v.taskId)
                        put("hit_count", v.hitCount)
                        put("first_seen_ms", v.firstSeenAt)
                    })
                }
            })
            put("main_drops", JSONArray().apply {
                allDrops.filter { it.bucket == DropBucket.MAIN.name }.forEach { d ->
                    put(JSONObject(exportSingleDropJson(d)))
                }
            })
            put("quarantine_drops", JSONArray().apply {
                allDrops.filter { it.bucket == DropBucket.QUARANTINE.name }.forEach { d ->
                    put(JSONObject(exportSingleDropJson(d)))
                }
            })
            put("recent_audit", JSONArray().apply {
                audits.take(50).forEach { a ->
                    put(JSONObject().apply {
                        put("category", a.category)
                        put("title", a.title)
                        put("detail", a.detail)
                        put("task_id", a.taskId)
                        put("timestamp_ms", a.timestamp)
                    })
                }
            })
        }

        val jsonText = root.toString(2)
        val bundleDir = File(context.cacheDir, "bundles").apply { mkdirs() }
        val fileName = "nmt_sync_${settings.unitId}_${System.currentTimeMillis() / 1000}.json"
        val outFile = File(bundleDir, fileName)
        outFile.writeText(jsonText)

        logAudit(
            category = AuditCategory.EXPORT,
            title = "Created NMT Sync Bundle",
            detail = "Packaged ${allDrops.size} drops and ${visited.size} URLs into $fileName.",
            taskId = "sync-export"
        )
        return Pair(jsonText, outFile)
    }
}
