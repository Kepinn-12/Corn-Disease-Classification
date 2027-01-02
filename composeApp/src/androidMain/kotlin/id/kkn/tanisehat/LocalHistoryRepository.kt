package id.kkn.tanisehat

import android.content.Context
import id.kkn.tanisehat.shared.DetectionRecord
import id.kkn.tanisehat.shared.HistoryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Stores only classification records, never photo files. */
internal class LocalHistoryRepository(context: Context) : HistoryRepository {
    // Keep the original preference file and records key for in-place updates.
    private val prefs = context.getSharedPreferences("corn_history", Context.MODE_PRIVATE)
    private val lock = Mutex()
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun read(): List<DetectionRecord> = withContext(Dispatchers.IO) {
        lock.withLock { readUnsafe() }
    }

    override suspend fun add(record: DetectionRecord): List<DetectionRecord> = withContext(Dispatchers.IO) {
        lock.withLock {
            val existing = readUnsafe()
            val next = historyWith(existing, record)
            if (next === existing) return@withLock existing
            check(prefs.edit().putString("records", json.encodeToString(next)).commit())
            next
        }
    }

    override suspend fun deleteAll() = withContext(Dispatchers.IO) {
        lock.withLock {
            check(prefs.edit().remove("records").commit())
        }
    }

    private fun readUnsafe(): List<DetectionRecord> =
        prefs.getString("records", null)?.let { json.decodeFromString<List<DetectionRecord>>(it) } ?: emptyList()
}

internal fun historyWith(existing: List<DetectionRecord>, record: DetectionRecord): List<DetectionRecord> {
    require(record.validationStatus?.accepted == true && record.displayStatus.accepted)
    if (existing.any { it.id == record.id }) return existing
    return (listOf(record) + existing).take(100)
}
