package com.abirxdhack.lexora.data

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.io.File
import java.io.FileOutputStream

/**
 * Manages copying and opening the unified read-only offline English-Bengali dictionary
 * database (`assets/database/dictionary.db`).
 *
 * Stored separately from `lexora.db` (expressions), `prepositions.db` (prepositions),
 * and `lexora_user.db` (user bookmarks/history) so dictionary updates never erase user progress.
 */
class DictionaryDatabaseHelper(private val context: Context) {

    companion object {
        private const val ASSET_PATH = "database/dictionary.db"
        private const val DB_NAME = "dictionary.db"
        private const val PREFS_NAME = "lexora_dictionary_db_state"
        private const val KEY_BUNDLED_VERSION = "bundled_dict_db_version"
        private const val KEY_APK_UPDATE_TIME = "bundled_apk_last_update_time"
        private const val BUNDLED_VERSION = 5
        private const val EXPECTED_UNCOMPRESSED_BYTES = 460_000_000L
    }

    @Volatile
    private var session: LexoraSqliteSession? = null

    private val lock = Any()

    fun isAvailable(): Boolean = runCatching {
        context.assets.list("database")?.contains(DB_NAME) == true
    }.getOrDefault(false)

    fun getSession(): LexoraSqliteSession? {
        session?.let { if (it.isOpen) return it }
        synchronized(lock) {
            session?.let { if (it.isOpen) return it }
            if (!isAvailable()) return null
            val dbFile = context.getDatabasePath(DB_NAME)
            ensureDatabaseCopied(dbFile)
            val opened = LexoraSqliteSession.openReadOnly(dbFile.absolutePath)
            session = opened
            return opened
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

        DatabaseStorageGuard.ensureSpaceAvailable(
            targetDir = dbFile.parentFile,
            requiredBytes = EXPECTED_UNCOMPRESSED_BYTES,
            databaseLabel = "Lexora's offline dictionary",
        )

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
            throw DatabaseStorageGuard.wrapIfStorageError(e, "Lexora's offline dictionary")
        }
    }

    fun close() {
        synchronized(lock) {
            session?.close()
            session = null
        }
    }
}
