package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HiveDao {

    @Query("SELECT * FROM drops WHERE bucket = :bucket ORDER BY createdAt DESC, id DESC")
    fun observeDropsByBucket(bucket: String): Flow<List<DropEntity>>

    @Query("SELECT * FROM drops ORDER BY createdAt DESC, id DESC")
    fun observeAllDrops(): Flow<List<DropEntity>>

    @Query("SELECT * FROM drops ORDER BY createdAt DESC, id DESC")
    suspend fun getAllDropsOnce(): List<DropEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDrop(drop: DropEntity): Long

    @Query("UPDATE drops SET bucket = :newBucket WHERE id = :id")
    suspend fun updateDropBucket(id: Long, newBucket: String)

    @Query("DELETE FROM drops WHERE id = :id")
    suspend fun deleteDropById(id: Long)

    @Query("SELECT * FROM visited_urls ORDER BY firstSeenAt DESC")
    fun observeVisitedUrls(): Flow<List<VisitedUrlEntity>>

    @Query("SELECT COUNT(*) FROM visited_urls")
    fun observeVisitedUrlCount(): Flow<Int>

    @Query("SELECT * FROM visited_urls ORDER BY firstSeenAt DESC")
    suspend fun getAllVisitedUrlsOnce(): List<VisitedUrlEntity>

    @Query("SELECT * FROM visited_urls WHERE canonicalUrl = :canonicalUrl LIMIT 1")
    suspend fun findVisitedUrl(canonicalUrl: String): VisitedUrlEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVisitedUrl(entry: VisitedUrlEntity)

    @Query("DELETE FROM visited_urls")
    suspend fun clearVisitedUrls()

    @Query("SELECT * FROM audit_events ORDER BY timestamp DESC, id DESC LIMIT 200")
    fun observeAuditEvents(): Flow<List<AuditEventEntity>>

    @Query("SELECT * FROM audit_events ORDER BY timestamp DESC, id DESC LIMIT 100")
    suspend fun getRecentAuditEventsOnce(): List<AuditEventEntity>

    @Insert
    suspend fun insertAuditEvent(event: AuditEventEntity)

    @Query("DELETE FROM audit_events")
    suspend fun clearAuditEvents()

    @Query("SELECT * FROM hive_settings WHERE id = 1 LIMIT 1")
    fun observeSettings(): Flow<HiveSettingsEntity?>

    @Query("SELECT * FROM hive_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettingsOnce(): HiveSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: HiveSettingsEntity)
}
