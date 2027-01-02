package com.abirxdhack.lexora.data

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.driver.bundled.SQLITE_OPEN_CREATE
import androidx.sqlite.driver.bundled.SQLITE_OPEN_READWRITE
import androidx.sqlite.execSQL
import org.json.JSONArray
import org.json.JSONObject
import org.tukaani.xz.XZInputStream
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream

/**
 * Manages first-launch unpacking and indexing of Lexora's read-only offline
 * English–Bengali dictionary database.
 *
 * When `assets/database/dictionary.db.xz` is packaged:
 * 1. Verifies at least 520 MB of free internal storage.
 * 2. Decompresses the XZ stream to a temporary file (`dictionary.db.tmp`).
 * 3. Uses [BundledSQLiteDriver] to recreate the four manual indexes and the
 *    `words_fts` FTS5 virtual table (with Bengali `M*` mark-preserving tokenizer),
 *    populating all rows inside a transaction using the exact same extraction
 *    logic as `tools/rebuild_dictionary_fts5.py`.
 * 4. Renames the temporary file to `dictionary.db` and commits the version marker
 *    only after every step succeeds.
 *
 * If interrupted at any point, the next launch cleans up temporary files and
 * restarts setup safely. Stored separately from `lexora.db`, `prepositions.db`,
 * and `lexora_user.db` so dictionary updates never erase user progress.
 */
class DictionaryDatabaseHelper(private val context: Context) {

    companion object {
        private const val DB_NAME = "dictionary.db"
        private const val ASSET_NAME_XZ = "dictionary.db.xz"
        private const val ASSET_PATH_XZ = "database/dictionary.db.xz"
        private const val ASSET_PATH_RAW = "database/dictionary.db"
        private const val PREFS_NAME = "lexora_dictionary_db_state"
        private const val KEY_BUNDLED_VERSION = "bundled_dict_db_version"
        private const val KEY_APK_UPDATE_TIME = "bundled_apk_last_update_time"
        private const val BUNDLED_VERSION = 6
        private const val REQUIRED_FREE_BYTES = 520L * 1024L * 1024L // 520 MiB
        private const val EXPECTED_SLIMMED_BYTES = 373_420_032L
        private const val EXPECTED_RAW_BYTES = 460_000_000L
        private const val COPY_BUFFER_BYTES = 64 * 1024
        private const val FTS_BATCH_SIZE = 2500

        internal const val TARGET_TOKENIZER = "unicode61 remove_diacritics 0 categories 'L* N* Co M*'"

        private val INDEX_DDLS = listOf(
            "idx_words_normalized" to "CREATE INDEX IF NOT EXISTS idx_words_normalized ON words(normalized_word)",
            "idx_words_letter_norm" to "CREATE INDEX IF NOT EXISTS idx_words_letter_norm ON words(first_letter, normalized_word)",
            "idx_words_word_nocase" to "CREATE INDEX IF NOT EXISTS idx_words_word_nocase ON words(word COLLATE NOCASE)",
            "idx_words_source_part" to "CREATE INDEX IF NOT EXISTS idx_words_source_part ON words(source_part)",
        )

        private const val CREATE_WORDS_FTS_SQL = """
            CREATE VIRTUAL TABLE words_fts USING fts5(
                word_id UNINDEXED,
                word,
                bangla_meanings,
                english_definitions,
                synonyms,
                antonyms,
                tokenize = "$TARGET_TOKENIZER"
            )
        """

        private const val INSERT_WORDS_FTS_SQL = """
            INSERT INTO words_fts (
                word_id, word, bangla_meanings, english_definitions, synonyms, antonyms
            ) VALUES (?, ?, ?, ?, ?, ?)
        """

        internal data class FtsFields(
            val wordId: Long,
            val word: String,
            val banglaMeanings: String,
            val englishDefinitions: String,
            val synonyms: String,
            val antonyms: String,
        )

        /**
         * Exact Kotlin port of `extract_fts_fields_from_raw` in
         * `tools/rebuild_dictionary_fts5.py`.
         */
        internal fun extractFtsFieldsFromRaw(
            wordId: Long,
            wordCol: String,
            rawJson: String,
        ): FtsFields {
            val rec = JSONObject(rawJson)
            val meanings = rec.optJSONArray("meanings")
            val allBn = LinkedHashSet<String>()
            val allEnDef = LinkedHashSet<String>()
            val allSyn = LinkedHashSet<String>()
            val allAnt = LinkedHashSet<String>()

            if (meanings != null) {
                for (i in 0 until meanings.length()) {
                    val m = meanings.optJSONObject(i) ?: continue

                    val bnArr = m.optJSONArray("bangla_meanings")
                    if (bnArr != null) {
                        for (j in 0 until bnArr.length()) {
                            val item = bnArr.opt(j)
                            if (item != null && item != JSONObject.NULL) {
                                val s = item.toString().trim()
                                if (s.isNotEmpty()) allBn.add(s)
                            }
                        }
                    }

                    val enDef = m.opt("english_definition")
                    when {
                        enDef is String -> {
                            val s = enDef.trim()
                            if (s.isNotEmpty()) allEnDef.add(s)
                        }
                        enDef is JSONArray -> {
                            for (j in 0 until enDef.length()) {
                                val item = enDef.opt(j)
                                if (item != null && item != JSONObject.NULL) {
                                    val s = item.toString().trim()
                                    if (s.isNotEmpty()) allEnDef.add(s)
                                }
                            }
                        }
                    }

                    val synArr = m.optJSONArray("synonyms")
                    if (synArr != null) {
                        for (j in 0 until synArr.length()) {
                            val item = synArr.opt(j)
                            if (item != null && item != JSONObject.NULL) {
                                val s = item.toString().trim()
                                if (s.isNotEmpty()) allSyn.add(s)
                            }
                        }
                    }

                    val antArr = m.optJSONArray("antonyms")
                    if (antArr != null) {
                        for (j in 0 until antArr.length()) {
                            val item = antArr.opt(j)
                            if (item != null && item != JSONObject.NULL) {
                                val s = item.toString().trim()
                                if (s.isNotEmpty()) allAnt.add(s)
                            }
                        }
                    }
                }
            }

            return FtsFields(
                wordId = wordId,
                word = wordCol,
                banglaMeanings = allBn.joinToString(" | "),
                englishDefinitions = allEnDef.joinToString(" | "),
                synonyms = allSyn.joinToString(" | "),
                antonyms = allAnt.joinToString(" | "),
            )
        }
    }

    @Volatile
    private var session: LexoraSqliteSession? = null

    private val lock = Any()

    private fun hasXzAsset(): Boolean = runCatching {
        context.assets.list("database")?.contains(ASSET_NAME_XZ) == true
    }.getOrDefault(false)

    private fun hasRawAsset(): Boolean = runCatching {
        context.assets.list("database")?.contains(DB_NAME) == true
    }.getOrDefault(false)

    fun isAvailable(): Boolean = hasXzAsset() || hasRawAsset()

    fun getSession(onProgress: ((Int) -> Unit)? = null): LexoraSqliteSession? {
        session?.let { if (it.isOpen) return it }
        synchronized(lock) {
            session?.let { if (it.isOpen) return it }
            val useXz = hasXzAsset()
            val useRaw = !useXz && hasRawAsset()
            if (!useXz && !useRaw) return null

            val dbFile = context.getDatabasePath(DB_NAME)
            if (useXz) {
                ensureXzDatabasePrepared(dbFile, onProgress)
            } else {
                ensureRawDatabaseCopied(dbFile)
            }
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

    private fun isInstalledCurrent(dbFile: File, currentApkTime: Long): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val installedVersion = prefs.getInt(KEY_BUNDLED_VERSION, 0)
        val installedApkTime = prefs.getLong(KEY_APK_UPDATE_TIME, -1L)
        return dbFile.exists() &&
            dbFile.length() > 0L &&
            installedVersion == BUNDLED_VERSION &&
            installedApkTime == currentApkTime &&
            currentApkTime > 0L
    }

    private fun deleteSidecarFiles(baseFile: File) {
        val parent = baseFile.parentFile ?: return
        val name = baseFile.name
        listOf("$name-journal", "$name-wal", "$name-shm").forEach { suffix ->
            val f = File(parent, suffix)
            if (f.exists()) f.delete()
        }
    }

    private fun ensureXzDatabasePrepared(dbFile: File, onProgress: ((Int) -> Unit)?) {
        val currentApkTime = getApkLastUpdateTime()
        if (isInstalledCurrent(dbFile, currentApkTime)) {
            return
        }

        val parentDir = dbFile.parentFile ?: error("Database directory is unavailable.")
        parentDir.mkdirs()

        val tmpFile = File(parentDir, "$DB_NAME.tmp")
        if (tmpFile.exists()) tmpFile.delete()
        deleteSidecarFiles(tmpFile)

        // Check for at least 520 MB free space before decompressing and indexing
        DatabaseStorageGuard.ensureSpaceAvailable(
            targetDir = parentDir,
            requiredBytes = REQUIRED_FREE_BYTES,
            databaseLabel = "Lexora's offline dictionary",
            safetyMarginBytes = 0L,
        )

        var lastReported = -1
        fun report(percent: Int) {
            val clamped = percent.coerceIn(0, 100)
            if (clamped != lastReported) {
                lastReported = clamped
                onProgress?.invoke(clamped)
            }
        }

        report(0)

        try {
            // Step 1: Decompress dictionary.db.xz -> dictionary.db.tmp (0% -> 45%)
            var bytesWritten = 0L
            context.assets.open(ASSET_PATH_XZ).use { assetStream ->
                BufferedInputStream(assetStream, COPY_BUFFER_BYTES).use { bufferedIn ->
                    XZInputStream(bufferedIn).use { xzIn ->
                        BufferedOutputStream(FileOutputStream(tmpFile), COPY_BUFFER_BYTES).use { out ->
                            val buffer = ByteArray(COPY_BUFFER_BYTES)
                            while (true) {
                                val read = xzIn.read(buffer)
                                if (read <= 0) break
                                out.write(buffer, 0, read)
                                bytesWritten += read
                                val frac = (bytesWritten.toDouble() / EXPECTED_SLIMMED_BYTES.toDouble())
                                    .coerceIn(0.0, 1.0)
                                report((frac * 45.0).toInt())
                            }
                            out.flush()
                        }
                    }
                }
            }

            if (tmpFile.length() <= 0L) {
                throw IllegalStateException("Decompressed dictionary database is empty.")
            }

            report(45)

            // Step 2: Recreate indexes and words_fts with BundledSQLiteDriver (45% -> 99%)
            rebuildIndexesAndFts(tmpFile, ::report)

            // Ensure no leftover sidecar files remain for tmp or target before atomic swap
            deleteSidecarFiles(tmpFile)
            deleteSidecarFiles(dbFile)

            if (dbFile.exists()) dbFile.delete()
            if (!tmpFile.renameTo(dbFile)) {
                tmpFile.copyTo(dbFile, overwrite = true)
                tmpFile.delete()
            }

            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putInt(KEY_BUNDLED_VERSION, BUNDLED_VERSION)
                .putLong(KEY_APK_UPDATE_TIME, currentApkTime)
                .commit()

            report(100)
        } catch (e: Exception) {
            if (tmpFile.exists()) tmpFile.delete()
            deleteSidecarFiles(tmpFile)
            throw DatabaseStorageGuard.wrapIfStorageError(e, "Lexora's offline dictionary")
        }
    }

    private fun rebuildIndexesAndFts(dbFile: File, report: (Int) -> Unit) {
        val driver = BundledSQLiteDriver()
        val conn: SQLiteConnection = driver.open(
            dbFile.absolutePath,
            SQLITE_OPEN_READWRITE or SQLITE_OPEN_CREATE,
        )
        var inTransaction = false
        try {
            // Safe because we only operate on dictionary.db.tmp and rename on full success.
            conn.execSQL("PRAGMA journal_mode = DELETE")
            conn.execSQL("PRAGMA synchronous = OFF")
            conn.execSQL("PRAGMA temp_store = MEMORY")
            conn.execSQL("PRAGMA cache_size = -32768")

            INDEX_DDLS.forEachIndexed { idx, (_, ddl) ->
                conn.execSQL(ddl)
                report(47 + (idx * 2)) // 47, 49, 51, 53
            }

            val totalWords = conn.prepare("SELECT COUNT(*) FROM words").use { stmt ->
                if (stmt.step()) stmt.getInt(0) else 0
            }
            if (totalWords <= 0) {
                throw IllegalStateException("Dictionary words table is empty after decompression.")
            }

            conn.execSQL("BEGIN IMMEDIATE")
            inTransaction = true

            conn.execSQL("DROP TABLE IF EXISTS words_fts")
            conn.execSQL(CREATE_WORDS_FTS_SQL)

            val insertStmt = conn.prepare(INSERT_WORDS_FTS_SQL)
            try {
                var lastId = -1L
                var processed = 0
                val batch = ArrayList<FtsFields>(FTS_BATCH_SIZE)

                while (true) {
                    batch.clear()
                    conn.prepare(
                        "SELECT id, word, raw_json FROM words WHERE id > ? ORDER BY id LIMIT ?"
                    ).use { readStmt ->
                        readStmt.bindLong(1, lastId)
                        readStmt.bindLong(2, FTS_BATCH_SIZE.toLong())
                        while (readStmt.step()) {
                            val wid = readStmt.getLong(0)
                            val wcol = readStmt.getText(1)
                            val rawJson = readStmt.getText(2)
                            batch.add(extractFtsFieldsFromRaw(wid, wcol, rawJson))
                            lastId = wid
                        }
                    }
                    if (batch.isEmpty()) break

                    for (item in batch) {
                        insertStmt.reset()
                        insertStmt.clearBindings()
                        insertStmt.bindLong(1, item.wordId)
                        insertStmt.bindText(2, item.word)
                        insertStmt.bindText(3, item.banglaMeanings)
                        insertStmt.bindText(4, item.englishDefinitions)
                        insertStmt.bindText(5, item.synonyms)
                        insertStmt.bindText(6, item.antonyms)
                        insertStmt.step()
                    }

                    processed += batch.size
                    val ftsFrac = (processed.toDouble() / totalWords.toDouble()).coerceIn(0.0, 1.0)
                    report(53 + (ftsFrac * 43.0).toInt()) // 53% -> 96%
                }
            } finally {
                insertStmt.close()
            }

            conn.execSQL("COMMIT")
            inTransaction = false

            val ftsCount = conn.prepare("SELECT COUNT(*) FROM words_fts").use { stmt ->
                if (stmt.step()) stmt.getInt(0) else 0
            }
            if (ftsCount != totalWords) {
                throw IllegalStateException(
                    "words_fts row count mismatch: expected=$totalWords, actual=$ftsCount"
                )
            }

            report(97)
            conn.execSQL("INSERT INTO words_fts(words_fts) VALUES('optimize')")
            report(98)
            conn.execSQL("ANALYZE")
            report(99)
        } catch (e: Exception) {
            if (inTransaction) {
                runCatching { conn.execSQL("ROLLBACK") }
            }
            throw e
        } finally {
            runCatching { conn.close() }
        }
    }

    private fun ensureRawDatabaseCopied(dbFile: File) {
        val currentApkTime = getApkLastUpdateTime()
        if (isInstalledCurrent(dbFile, currentApkTime)) {
            return
        }

        dbFile.parentFile?.mkdirs()
        val tmpFile = File(dbFile.parentFile, "$DB_NAME.tmp")
        if (tmpFile.exists()) tmpFile.delete()
        deleteSidecarFiles(tmpFile)

        DatabaseStorageGuard.ensureSpaceAvailable(
            targetDir = dbFile.parentFile,
            requiredBytes = EXPECTED_RAW_BYTES,
            databaseLabel = "Lexora's offline dictionary",
        )

        try {
            context.assets.open(ASSET_PATH_RAW).use { input ->
                FileOutputStream(tmpFile).use { output ->
                    val buffer = ByteArray(COPY_BUFFER_BYTES)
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

            deleteSidecarFiles(dbFile)
            if (dbFile.exists()) dbFile.delete()
            if (!tmpFile.renameTo(dbFile)) {
                tmpFile.copyTo(dbFile, overwrite = true)
                tmpFile.delete()
            }

            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putInt(KEY_BUNDLED_VERSION, BUNDLED_VERSION)
                .putLong(KEY_APK_UPDATE_TIME, currentApkTime)
                .commit()
        } catch (e: Exception) {
            if (tmpFile.exists()) tmpFile.delete()
            deleteSidecarFiles(tmpFile)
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
