package com.example.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File
import java.io.FileOutputStream

/**
 * Manages copying and opening the bundled read-only offline dictionary database
 * (`assets/database/lexora.db`). Stored separately from user bookmarks/history
 * so future dictionary updates never erase saved study data.
 */
class LexoraDatabaseHelper(private val context: Context) {

    companion object {
        private const val ASSET_PATH = "database/lexora.db"
        private const val DB_NAME = "lexora.db"
        private const val PREFS_NAME = "lexora_db_state"
        private const val KEY_BUNDLED_VERSION = "bundled_db_version"
        private const val BUNDLED_VERSION = 1
    }

    @Volatile
    private var database: SQLiteDatabase? = null

    private val lock = Any()

    fun getReadableDatabase(): SQLiteDatabase {
        database?.let { if (it.isOpen) return it }
        synchronized(lock) {
            database?.let { if (it.isOpen) return it }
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
        if (dbFile.exists() && dbFile.length() > 0L && installedVersion == BUNDLED_VERSION) {
            return
        }

        dbFile.parentFile?.mkdirs()
        val tmpFile = File(dbFile.parentFile, "$DB_NAME.tmp")
        if (tmpFile.exists()) tmpFile.delete()

        context.assets.open(ASSET_PATH).use { input ->
            FileOutputStream(tmpFile).use { output ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    output.write(buffer, 0, read)
                }
                output.flush()
            }
        }

        if (dbFile.exists()) dbFile.delete()
        if (!tmpFile.renameTo(dbFile)) {
            tmpFile.copyTo(dbFile, overwrite = true)
            tmpFile.delete()
        }

        prefs.edit().putInt(KEY_BUNDLED_VERSION, BUNDLED_VERSION).apply()
    }

    fun close() {
        synchronized(lock) {
            database?.close()
            database = null
        }
    }
}
