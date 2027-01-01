package com.example.data

import android.content.Context
import android.content.pm.PackageManager
import android.database.sqlite.SQLiteDatabase
import android.os.Build
import java.io.File
import java.io.FileOutputStream

/**
 * Manages copying and opening the unified read-only offline English-Bengali dictionary
 * database (`assets/database/dictionary.db`).
 *
 * Stored separately from both `lexora.db` (existing idioms) and `lexora_user.db`
 * (user bookmarks/history) so dictionary updates never erase user progress
 * or affect existing idiom functionality.
 */
class DictionaryDatabaseHelper(private val context: Context) {

    companion object {
        private const val ASSET_PATH = "database/dictionary.db"
        private const val DB_NAME = "dictionary.db"
        private const val PREFS_NAME = "lexora_dictionary_db_state"
        private const val KEY_BUNDLED_VERSION = "bundled_dict_db_version"
        private const val KEY_APK_UPDATE_TIME = "bundled_apk_last_update_time"
        private const val BUNDLED_VERSION = 3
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

    private fun getApkLastUpdateTime(): Long = runCatching {
        val pm = context.packageManager
        val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, 0)
        }
        pkgInfo.lastUpdateTime
    }.getOrDefault(0L)

    private fun ensureDatabaseCopied(dbFile: File) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val installedVersion = prefs.getInt(KEY_BUNDLED_VERSION, 0)
        val installedApkTime = prefs.getLong(KEY_APK_UPDATE_TIME, -1L)
        val currentApkTime = getApkLastUpdateTime()

        if (
            dbFile.exists() &&
            dbFile.length() > 0L &&
            installedVersion == BUNDLED_VERSION &&
            installedApkTime == currentApkTime &&
            currentApkTime > 0L
        ) {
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
                .putLong(KEY_APK_UPDATE_TIME, currentApkTime)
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
