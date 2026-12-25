package com.tarang.elite.data.mobility

import com.tarang.elite.data.db.AppDatabase
import com.tarang.elite.data.db.NiggleEntity
import kotlinx.coroutines.flow.Flow

/** Mobility niggles & injuries the user is managing. Local only, like the rest of tracking. */
class NiggleRepository(db: AppDatabase) {
    private val dao = db.niggleDao()

    fun all(): Flow<List<NiggleEntity>> = dao.all()
    fun active(): Flow<List<NiggleEntity>> = dao.active()

    suspend fun add(area: String, severity: Int, note: String): Long {
        val now = System.currentTimeMillis()
        return dao.upsert(
            NiggleEntity(area = area, severity = severity, note = note, active = true, createdAt = now, updatedAt = now),
        )
    }

    suspend fun setActive(id: Long, active: Boolean) = dao.setActive(id, active, System.currentTimeMillis())
    suspend fun delete(id: Long) = dao.delete(id)
}
