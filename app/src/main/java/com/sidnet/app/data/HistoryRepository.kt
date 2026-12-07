package com.sidnet.app.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.sidnet.app.data.local.SpeedTestDao
import com.sidnet.app.data.local.toDomain
import com.sidnet.app.data.local.toEntity
import com.sidnet.app.domain.model.SpeedTestRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SaveOutcome(val id: Long, val achievements: List<String>)

class HistoryRepository(private val dao: SpeedTestDao) {

    val all: Flow<List<SpeedTestRecord>> = dao.observeAll().map { list -> list.map { it.toDomain() } }
    val latest: Flow<SpeedTestRecord?> = dao.observeLatest().map { it?.toDomain() }

    fun observe(id: Long): Flow<SpeedTestRecord?> = dao.observeById(id).map { it?.toDomain() }

    /** Saves a finished test and reports personal bests (used for the achievement sound). */
    suspend fun save(record: SpeedTestRecord): SaveOutcome {
        val previousCount = dao.count()
        val bestDown = dao.bestDownload()
        val bestUp = dao.bestUpload()
        val bestPing = dao.bestPing()
        val id = dao.insert(record.toEntity())
        val achievements = buildList {
            if (previousCount == 0) {
                add("First speed test saved")
            } else {
                if (bestDown != null && record.downloadMbps > bestDown) add("New best download speed")
                if (bestUp != null && record.uploadMbps > bestUp) add("New best upload speed")
                if (bestPing != null && record.pingMs < bestPing) add("New best ping")
            }
        }
        return SaveOutcome(id, achievements)
    }

    suspend fun delete(id: Long) = dao.deleteById(id)
    suspend fun clear() = dao.clear()
}

object HistoryExporter {
    /** Writes history to a CSV file in the app cache and returns a shareable content:// Uri. */
    suspend fun exportCsv(context: Context, records: List<SpeedTestRecord>): Uri = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "sidnet_history.csv")
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        file.bufferedWriter().use { w ->
            w.appendLine("date_time,download_mbps,upload_mbps,ping_ms,jitter_ms,server,connection,downloaded_bytes,uploaded_bytes")
            records.forEach { r ->
                w.appendLine(
                    listOf(
                        fmt.format(Date(r.timestamp)),
                        "%.2f".format(Locale.US, r.downloadMbps),
                        "%.2f".format(Locale.US, r.uploadMbps),
                        "%.1f".format(Locale.US, r.pingMs),
                        "%.1f".format(Locale.US, r.jitterMs),
                        "\"${r.server.replace("\"", "\"\"")}\"",
                        r.connectionType,
                        r.downloadedBytes.toString(),
                        r.uploadedBytes.toString(),
                    ).joinToString(",")
                )
            }
        }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }
}
