package com.example.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File
import java.io.FileOutputStream

/**
 * Manages copying and opening the unified read-only offline English-Bengali dictionary
 * database (`assets/database/dictionary.db`).
 *
 * Stored separately from both `lexora.db` (existing idioms) and `lexora_user.db`
 * (user bookmarks/history) so incremental dictionary updates never erase user progress
 * or affect existing idiom functionality.
 */
class DictionaryDatabaseHelper(private val context: Context) {

    companion object {
        private const val ASSET_PATH = "database/dictionary.db"
        private const val DB_NAME = "dictionary.db"
        private const val PREFS_NAME = "lexora_dictionary_db_state"
        private const val KEY_BUNDLED_VERSION = "bundled_dict_db_version"
        private const val KEY_BUNDLED_ASSET_SIZE = "bundled_dict_asset_size"
        private const val BUNDLED_VERSION = 2 // Bump when schema changes or new parts are imported
    }

    @Volatile
    private var database: SQLiteDatabase? = null

    private val lock = Any()

    fun isAvailable(): Boolean = runCatching {
        context.assets.list("database")?.contains(DB_NAME) == true
    }.getOrDefault(false)

    fun getReadableDatabase(): SQLiteDatabase? {
        database?.let { if (it.isOpen) return it }
        synchronized(lock) {
            database?.let { if (it.isOpen) return it }
            if (!isAvailable()) return null
            val dbFile = context.getDatabasePath(DB_NAME)
            ensureDatabaseCopied(dbFile)
            val db = SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY,
            )
            database = db
            return db
        }
    }

    private fun ensureDatabaseCopied(dbFile: File) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val installedVersion = prefs.getInt(KEY_BUNDLED_VERSION, 0)
        val installedSize = prefs.getLong(KEY_BUNDLED_ASSET_SIZE, -1L)

        // Check actual installed file validity; use version + asset descriptor check if available
        if (dbFile.exists() && dbFile.length() > 0L && installedVersion == BUNDLED_VERSION && installedSize == dbFile.length()) {
            return
        }

        dbFile.parentFile?.mkdirs()
        val tmpFile = File(dbFile.parentFile, "$DB_NAME.tmp")
        if (tmpFile.exists()) tmpFile.delete()

        try {
            context.assets.open(ASSET_PATH).use { input ->
                FileOutputStream(tmpFile).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            }

            if (tmpFile.length() <= 0L) {
                throw IllegalStateException("Copied dictionary database is empty.")
            }

            if (dbFile.exists()) dbFile.delete()
            if (!tmpFile.renameTo(dbFile)) {
                tmpFile.copyTo(dbFile, overwrite = true)
                tmpFile.delete()
            }

            prefs.edit()
                .putInt(KEY_BUNDLED_VERSION, BUNDLED_VERSION)
                .putLong(KEY_BUNDLED_ASSET_SIZE, dbFile.length())
                .apply()
        } catch (e: Exception) {
            if (tmpFile.exists()) tmpFile.delete()
            throw e
        }
    }

    fun close() {
        synchronized(lock) {
            database?.close()
            database = null
        }
    }
}
