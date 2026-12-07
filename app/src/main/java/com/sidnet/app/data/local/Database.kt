package com.sidnet.app.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import com.sidnet.app.domain.model.SpeedTestRecord
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "speed_tests")
data class SpeedTestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val downloadMbps: Double,
    val uploadMbps: Double,
    val pingMs: Double,
    val jitterMs: Double,
    val server: String,
    val connectionType: String,
    val downloadedBytes: Long,
    val uploadedBytes: Long,
)

@Dao
interface SpeedTestDao {
    @Query("SELECT * FROM speed_tests ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<SpeedTestEntity>>

    @Query("SELECT * FROM speed_tests WHERE id = :id")
    fun observeById(id: Long): Flow<SpeedTestEntity?>

    @Query("SELECT * FROM speed_tests ORDER BY timestamp DESC LIMIT 1")
    fun observeLatest(): Flow<SpeedTestEntity?>

    @Insert
    suspend fun insert(entity: SpeedTestEntity): Long

    @Query("DELETE FROM speed_tests WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM speed_tests")
    suspend fun clear()

    @Query("SELECT MAX(downloadMbps) FROM speed_tests")
    suspend fun bestDownload(): Double?

    @Query("SELECT MAX(uploadMbps) FROM speed_tests")
    suspend fun bestUpload(): Double?

    @Query("SELECT MIN(pingMs) FROM speed_tests")
    suspend fun bestPing(): Double?

    @Query("SELECT COUNT(*) FROM speed_tests")
    suspend fun count(): Int
}

@Database(entities = [SpeedTestEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun speedTestDao(): SpeedTestDao
}

fun SpeedTestEntity.toDomain() = SpeedTestRecord(
    id = id, timestamp = timestamp, downloadMbps = downloadMbps, uploadMbps = uploadMbps,
    pingMs = pingMs, jitterMs = jitterMs, server = server, connectionType = connectionType,
    downloadedBytes = downloadedBytes, uploadedBytes = uploadedBytes,
)

fun SpeedTestRecord.toEntity() = SpeedTestEntity(
    id = 0, timestamp = timestamp, downloadMbps = downloadMbps, uploadMbps = uploadMbps,
    pingMs = pingMs, jitterMs = jitterMs, server = server, connectionType = connectionType,
    downloadedBytes = downloadedBytes, uploadedBytes = uploadedBytes,
)
