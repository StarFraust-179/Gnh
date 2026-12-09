package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "drops")
data class DropEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val taskId: String,
    val querySubject: String,
    val targetKind: String,
    val title: String,
    val sourceDomain: String,
    val canonicalUrl: String,
    val summary: String,
    val confidence: Int,
    val keywordsCsv: String,
    val bucket: String,
    val isVerifiedSource: Boolean,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun keywordsList(): List<String> =
        keywordsCsv.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
}

@Entity(tableName = "visited_urls")
data class VisitedUrlEntity(
    @PrimaryKey val canonicalUrl: String,
    val rawUrl: String,
    val domain: String,
    val taskId: String,
    val firstSeenAt: Long = System.currentTimeMillis(),
    val hitCount: Int = 1
)

@Entity(tableName = "audit_events")
data class AuditEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val category: String,
    val title: String,
    val detail: String,
    val taskId: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "hive_settings")
data class HiveSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val unitId: String = "unit-android-01",
    val mode: String = "STANDALONE",
    val moralScore: Int = 50,
    val strainProfile: String = "BALANCED",
    val stripTrackingParams: Boolean = true,
    val respectBatteryHeat: Boolean = true,
    val quarantineUnverifiedDomains: Boolean = true
)
