package com.tarang.elite.data.cloud

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.tarang.elite.data.db.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.UUID
import kotlin.system.exitProcess

data class BackupStatus(
    val lastBackupAt: Long = 0,
    val lastCheckedAt: Long = 0,
    val records: Int = 0,
    val running: Boolean = false,
    val lastError: String? = null,
)

/**
 * Backs the phone up to Supabase. Every Room table and the app's settings files are turned into
 * generic JSON rows in one cloud table (elite_records), so new tables need no cloud changes.
 * The phone is the source of truth: rows deleted on the phone are removed from the cloud too.
 */
class CloudBackup(
    private val context: Context,
    private val db: AppDatabase,
    private val session: CloudSession,
) {
    private val prefs = context.getSharedPreferences(STATE_PREFS, Context.MODE_PRIVATE)
    private val mutex = Mutex()
    private val _status = MutableStateFlow(readStatus())
    val status: StateFlow<BackupStatus> = _status.asStateFlow()

    /**
     * [force] uploads even if nothing has changed. [overwrite] allows a phone that has never backed
     * up to replace an existing cloud copy; without it, a fresh install can't wipe your history.
     */
    suspend fun backup(force: Boolean = false, overwrite: Boolean = false): CloudResult<Int> = mutex.withLock {
        withContext(Dispatchers.IO) {
            val account = session.account.value ?: return@withContext CloudResult.Fail("Not signed in.")
            val token = session.token() ?: return@withContext fail("Sign in again to keep backing up.")
            _status.value = _status.value.copy(running = true, lastError = null)
            try {
                if (!overwrite && prefs.getLong("backupAt", 0) == 0L) {
                    val probe = http("GET", "/rest/v1/elite_records?select=pk&limit=1", null, token)
                    if (probe.ok && JSONArray(probe.body).length() > 0) {
                        _status.value = readStatus()
                        return@withContext CloudResult.Fail(CLOUD_HAS_DATA)
                    }
                }
                val rows = dump()
                val hash = sha256(rows.joinToString("\n") { it.tbl + "|" + it.pk + "|" + it.data })
                val now = System.currentTimeMillis()
                if (!force && hash == prefs.getString("hash", null)) {
                    prefs.edit().putLong("checkedAt", now).apply()
                    _status.value = readStatus()
                    return@withContext CloudResult.Ok(rows.size)
                }

                val run = UUID.randomUUID().toString()
                rows.chunked(BATCH).forEach { batch ->
                    val arr = JSONArray()
                    batch.forEach { r ->
                        arr.put(
                            JSONObject()
                                .put("user_id", account.userId)
                                .put("tbl", r.tbl)
                                .put("pk", r.pk)
                                .put("data", r.data)
                                .put("sync_run", run),
                        )
                    }
                    val reply = http(
                        "POST", "/rest/v1/elite_records?on_conflict=user_id,tbl,pk", arr.toString(), token,
                        mapOf("Prefer" to "resolution=merge-duplicates,return=minimal"),
                    )
                    if (!reply.ok) return@withContext fail("Upload failed: ${reply.errorMessage()}")
                }
                // Everything uploaded: drop cloud rows that no longer exist on the phone.
                val del = http("DELETE", "/rest/v1/elite_records?sync_run=neq.${enc(run)}", null, token)
                if (!del.ok) return@withContext fail("Tidy-up failed: ${del.errorMessage()}")

                prefs.edit()
                    .putString("hash", hash)
                    .putLong("backupAt", now)
                    .putLong("checkedAt", now)
                    .putInt("records", rows.size)
                    .remove("error")
                    .apply()
                _status.value = readStatus()
                CloudResult.Ok(rows.size)
            } catch (e: IOException) {
                fail("Couldn't reach the cloud. It will try again later.")
            } catch (e: Exception) {
                fail("Backup error: ${e.message}")
            }
        }
    }

    /**
     * Replaces everything on this phone with the cloud copy, then restarts the app so every
     * screen reloads. The AI key is not part of the backup (it is locked to the phone's hardware).
     */
    suspend fun restore(): CloudResult<Int> = mutex.withLock {
        withContext(Dispatchers.IO) {
            val token = session.token() ?: return@withContext CloudResult.Fail("Sign in first.")
            try {
                val all = mutableListOf<JSONObject>()
                var offset = 0
                while (true) {
                    val r = http(
                        "GET", "/rest/v1/elite_records?select=tbl,pk,data&order=tbl,pk&limit=$PAGE&offset=$offset",
                        null, token,
                    )
                    if (!r.ok) return@withContext CloudResult.Fail("Download failed: ${r.errorMessage()}")
                    val arr = JSONArray(r.body)
                    for (i in 0 until arr.length()) all += arr.getJSONObject(i)
                    if (arr.length() < PAGE) break
                    offset += PAGE
                }
                if (all.isEmpty()) return@withContext CloudResult.Fail("There's no backup in the cloud yet.")

                val sql = db.openHelper.writableDatabase
                val tables = tableNames()
                sql.beginTransaction()
                try {
                    tables.forEach { sql.execSQL("DELETE FROM `$it`") }
                    all.filter { it.getString("tbl") in tables }.forEach { rec ->
                        val data = rec.getJSONObject("data")
                        val cv = ContentValues()
                        data.keys().forEach { k ->
                            when (val v = data.get(k)) {
                                JSONObject.NULL -> cv.putNull(k)
                                is Int -> cv.put(k, v.toLong())
                                is Long -> cv.put(k, v)
                                is Double -> cv.put(k, v)
                                is Boolean -> cv.put(k, if (v) 1L else 0L)
                                is Number -> cv.put(k, v.toDouble())
                                else -> cv.put(k, v.toString())
                            }
                        }
                        sql.insert(rec.getString("tbl"), SQLiteDatabase.CONFLICT_REPLACE, cv)
                    }
                    sql.setTransactionSuccessful()
                } finally {
                    sql.endTransaction()
                }

                all.filter { it.getString("tbl") == PREFS_TBL && it.getString("pk") in PREF_FILES }.forEach { rec ->
                    val editor = context.getSharedPreferences(rec.getString("pk"), Context.MODE_PRIVATE).edit().clear()
                    val data = rec.getJSONObject("data")
                    data.keys().forEach { k ->
                        val entry = data.getJSONObject(k)
                        when (entry.getString("t")) {
                            "b" -> editor.putBoolean(k, entry.getBoolean("v"))
                            "i" -> editor.putInt(k, entry.getInt("v"))
                            "l" -> editor.putLong(k, entry.getLong("v"))
                            "f" -> editor.putFloat(k, entry.getDouble("v").toFloat())
                            "s" -> editor.putString(k, entry.getString("v"))
                            "set" -> {
                                val a = entry.getJSONArray("v")
                                editor.putStringSet(k, (0 until a.length()).map { a.getString(it) }.toSet())
                            }
                        }
                    }
                    editor.commit()
                }
                // The restored data now matches the cloud; next backup only uploads real changes.
                prefs.edit().remove("hash").putLong("backupAt", System.currentTimeMillis()).remove("error").commit()
                CloudResult.Ok(all.size)
            } catch (e: IOException) {
                CloudResult.Fail("Couldn't reach the cloud. Check your connection.")
            } catch (e: Exception) {
                CloudResult.Fail("Restore error: ${e.message}")
            }
        }
    }

    /** Relaunches the app so every repository re-reads the restored data. */
    fun restartApp() {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
        context.startActivity(Intent.makeRestartActivityTask(intent.component))
        exitProcess(0)
    }

    /* ------------------------------------------------------------------ */

    private data class Row(val tbl: String, val pk: String, val data: JSONObject)

    private fun tableNames(): List<String> {
        val out = mutableListOf<String>()
        db.openHelper.readableDatabase.query(
            "SELECT name FROM sqlite_master WHERE type='table' AND name NOT IN " +
                "('android_metadata','room_master_table','sqlite_sequence') AND name NOT LIKE 'sqlite_%'",
        ).use { c -> while (c.moveToNext()) out += c.getString(0) }
        return out.sorted()
    }

    private fun primaryKey(table: String): List<String> {
        val cols = mutableListOf<Pair<Int, String>>()
        db.openHelper.readableDatabase.query("PRAGMA table_info(`$table`)").use { c ->
            val nameIdx = c.getColumnIndexOrThrow("name")
            val pkIdx = c.getColumnIndexOrThrow("pk")
            while (c.moveToNext()) {
                val pk = c.getInt(pkIdx)
                if (pk > 0) cols += pk to c.getString(nameIdx)
            }
        }
        return cols.sortedBy { it.first }.map { it.second }
    }

    private fun dump(): List<Row> {
        val rows = mutableListOf<Row>()
        val sql = db.openHelper.readableDatabase
        tableNames().forEach { table ->
            val pkCols = primaryKey(table)
            sql.query("SELECT * FROM `$table`").use { c ->
                while (c.moveToNext()) {
                    val o = rowJson(c)
                    val pk = if (pkCols.isEmpty()) sha256(o.toString()).take(16)
                    else pkCols.joinToString("|") { o.opt(it)?.toString() ?: "" }
                    rows += Row(table, pk, o)
                }
            }
        }
        PREF_FILES.forEach { name ->
            val all = context.getSharedPreferences(name, Context.MODE_PRIVATE).all
            if (all.isEmpty()) return@forEach
            val o = JSONObject()
            all.toSortedMap().forEach { (k, v) ->
                val entry = when (v) {
                    is Boolean -> JSONObject().put("t", "b").put("v", v)
                    is Int -> JSONObject().put("t", "i").put("v", v)
                    is Long -> JSONObject().put("t", "l").put("v", v)
                    is Float -> JSONObject().put("t", "f").put("v", v.toDouble())
                    is String -> JSONObject().put("t", "s").put("v", v)
                    is Set<*> -> JSONObject().put("t", "set").put("v", JSONArray(v.map { it.toString() }.sorted()))
                    else -> null
                }
                entry?.let { o.put(k, it) }
            }
            rows += Row(PREFS_TBL, name, o)
        }
        return rows
    }

    private fun rowJson(c: Cursor): JSONObject {
        val o = JSONObject()
        for (i in 0 until c.columnCount) {
            val name = c.getColumnName(i)
            when (c.getType(i)) {
                Cursor.FIELD_TYPE_NULL -> o.put(name, JSONObject.NULL)
                Cursor.FIELD_TYPE_INTEGER -> o.put(name, c.getLong(i))
                Cursor.FIELD_TYPE_FLOAT -> o.put(name, c.getDouble(i))
                Cursor.FIELD_TYPE_STRING -> o.put(name, c.getString(i))
                else -> Unit // no blobs in this schema
            }
        }
        return o
    }

    private fun fail(message: String): CloudResult<Nothing> {
        prefs.edit().putString("error", message).apply()
        _status.value = readStatus()
        return CloudResult.Fail(message)
    }

    private fun readStatus() = BackupStatus(
        lastBackupAt = prefs.getLong("backupAt", 0),
        lastCheckedAt = prefs.getLong("checkedAt", 0),
        records = prefs.getInt("records", 0),
        running = false,
        lastError = prefs.getString("error", null),
    )

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private fun sha256(s: String): String =
        MessageDigest.getInstance("SHA-256").digest(s.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }

    companion object {
        private const val STATE_PREFS = "cloud_backup"
        /** Returned when the cloud already holds a backup this phone hasn't adopted yet. */
        const val CLOUD_HAS_DATA = "cloud_has_data"
        private const val PREFS_TBL = "_prefs"
        private const val BATCH = 400
        private const val PAGE = 1000
        /** Settings files worth keeping. Excludes the AI key vault (hardware-bound) and cloud login state. */
        val PREF_FILES = listOf("profile", "settings", "coach_memory", "meta", "seed_flags")
    }
}
