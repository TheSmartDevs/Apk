package com.example.data

import android.content.Context
import android.database.sqlite.SQLiteException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.util.Calendar

class LexoraRepository(context: Context) {

    private val dictHelper = LexoraDatabaseHelper(context.applicationContext)
    private val userHelper = UserDataDatabaseHelper(context.applicationContext)

    suspend fun initialize(): DatabaseStats = withContext(Dispatchers.IO) {
        loadDatabaseStats()
    }

    suspend fun loadDatabaseStats(): DatabaseStats = withContext(Dispatchers.IO) {
        val db = dictHelper.getReadableDatabase()
        val meta = mutableMapOf<String, String>()
        db.rawQuery("SELECT key, value FROM schema_meta", null).use { c ->
            while (c.moveToNext()) meta[c.getString(0)] = c.getString(1)
        }

        val typeCounts = mutableMapOf<String, Int>()
        var total = 0
        db.rawQuery("SELECT entry_type, COUNT(*) FROM entries GROUP BY entry_type", null).use { c ->
            while (c.moveToNext()) {
                val t = c.getString(0)
                val cnt = c.getInt(1)
                typeCounts[t] = cnt
                total += cnt
            }
        }

        val sources = mutableListOf<String>()
        db.rawQuery("SELECT name FROM sources ORDER BY name", null).use { c ->
            while (c.moveToNext()) sources.add(c.getString(0))
        }

        DatabaseStats(
            totalEntries = total,
            idiomsCount = typeCounts["idiom"] ?: 0,
            phrasalVerbsCount = typeCounts["phrasal_verb"] ?: 0,
            proverbsCount = typeCounts["proverb"] ?: 0,
            phrasesCount = typeCounts["phrase"] ?: 0,
            schemaVersion = meta["schema_version"] ?: "1",
            datasetScope = meta["dataset_scope"] ?: "idioms_v1",
            builtAtUtc = meta["built_at_utc"] ?: "",
            sources = sources,
        )
    }

    suspend fun getExpressionOfTheDay(): DictionaryEntrySummary? = withContext(Dispatchers.IO) {
        val db = dictHelper.getReadableDatabase()
        val bookmarks = userHelper.getBookmarkIdSet()
        val total = db.rawQuery("SELECT COUNT(*) FROM entries", null).use {
            if (it.moveToFirst()) it.getInt(0) else 0
        }
        if (total == 0) return@withContext null

        val cal = Calendar.getInstance()
        val daySeed = cal.get(Calendar.YEAR) * 366 + cal.get(Calendar.DAY_OF_YEAR)
        val offset = daySeed % total

        db.rawQuery(
            """
            SELECT id, headword, entry_type, meaning_en, meaning_bn, first_letter
            FROM entries
            ORDER BY id
            LIMIT 1 OFFSET ?
            """.trimIndent(),
            arrayOf(offset.toString()),
        ).use { c ->
            if (!c.moveToFirst()) return@withContext null
            val id = c.getInt(0)
            DictionaryEntrySummary(
                id = id,
                headword = c.getString(1),
                entryType = c.getString(2),
                meaningEn = c.getString(3),
                meaningBn = c.getString(4),
                firstLetter = c.getString(5),
                isBookmarked = bookmarks.contains(id),
            )
        }
    }

    suspend fun searchEntries(
        query: String,
        typeFilter: EntryTypeFilter = EntryTypeFilter.ALL,
        letterFilter: String? = null,
        limit: Int = 250,
    ): SearchResult = withContext(Dispatchers.IO) {
        val startNs = System.nanoTime()
        val db = dictHelper.getReadableDatabase()
        val bookmarks = userHelper.getBookmarkIdSet()
        val trimmed = query.trim()

        if (trimmed.isEmpty()) {
            val entries = browseEntriesInternal(typeFilter, letterFilter, limit, bookmarks)
            val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
            return@withContext SearchResult(entries, elapsedMs, usedFts = false)
        }

        val ftsQuery = buildFtsQuery(trimmed)
        var usedFts = true
        val results = try {
            val args = mutableListOf<String>()
            val sql = buildString {
                append(
                    """
                    SELECT e.id, e.headword, e.entry_type, e.meaning_en, e.meaning_bn, e.first_letter
                    FROM entries_fts f
                    JOIN entries e ON e.id = f.entry_id
                    WHERE entries_fts MATCH ?
                    """.trimIndent()
                )
                args.add(ftsQuery)
                typeFilter.dbValue?.let {
                    append(" AND e.entry_type = ?")
                    args.add(it)
                }
                append(" ORDER BY CASE WHEN LOWER(e.headword) = LOWER(?) THEN 0 WHEN LOWER(e.headword) LIKE LOWER(?) THEN 1 ELSE 2 END, bm25(entries_fts), e.headword COLLATE NOCASE")
                args.add(trimmed)
                args.add("$trimmed%")
                append(" LIMIT ?")
                args.add(limit.toString())
            }
            val list = mutableListOf<DictionaryEntrySummary>()
            db.rawQuery(sql, args.toTypedArray()).use { c ->
                while (c.moveToNext()) {
                    val id = c.getInt(0)
                    list.add(
                        DictionaryEntrySummary(
                            id = id,
                            headword = c.getString(1),
                            entryType = c.getString(2),
                            meaningEn = c.getString(3),
                            meaningBn = c.getString(4),
                            firstLetter = c.getString(5),
                            isBookmarked = bookmarks.contains(id),
                        )
                    )
                }
            }
            list
        } catch (_: SQLiteException) {
            usedFts = false
            fallbackLikeSearchInternal(trimmed, typeFilter, limit, bookmarks)
        }

        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
        SearchResult(results, elapsedMs, usedFts = usedFts)
    }

    private fun browseEntriesInternal(
        typeFilter: EntryTypeFilter,
        letterFilter: String?,
        limit: Int,
        bookmarks: Set<Int>,
    ): List<DictionaryEntrySummary> {
        val db = dictHelper.getReadableDatabase()
        val args = mutableListOf<String>()
        val conditions = mutableListOf<String>()

        typeFilter.dbValue?.let {
            conditions.add("entry_type = ?")
            args.add(it)
        }
        letterFilter?.takeIf { it.isNotBlank() && it != "All" }?.let {
            conditions.add("first_letter = ?")
            args.add(it.uppercase())
        }

        val whereClause = if (conditions.isEmpty()) "" else "WHERE ${conditions.joinToString(" AND ")}"
        args.add(limit.toString())

        val list = mutableListOf<DictionaryEntrySummary>()
        db.rawQuery(
            """
            SELECT id, headword, entry_type, meaning_en, meaning_bn, first_letter
            FROM entries
            $whereClause
            ORDER BY headword COLLATE NOCASE
            LIMIT ?
            """.trimIndent(),
            args.toTypedArray(),
        ).use { c ->
            while (c.moveToNext()) {
                val id = c.getInt(0)
                list.add(
                    DictionaryEntrySummary(
                        id = id,
                        headword = c.getString(1),
                        entryType = c.getString(2),
                        meaningEn = c.getString(3),
                        meaningBn = c.getString(4),
                        firstLetter = c.getString(5),
                        isBookmarked = bookmarks.contains(id),
                    )
                )
            }
        }
        return list
    }

    private fun fallbackLikeSearchInternal(
        query: String,
        typeFilter: EntryTypeFilter,
        limit: Int,
        bookmarks: Set<Int>,
    ): List<DictionaryEntrySummary> {
        val db = dictHelper.getReadableDatabase()
        val pattern = "%$query%"
        val args = mutableListOf(pattern, pattern, pattern, pattern)
        val sql = buildString {
            append(
                """
                SELECT DISTINCT e.id, e.headword, e.entry_type, e.meaning_en, e.meaning_bn, e.first_letter
                FROM entries e
                LEFT JOIN entry_examples ex ON ex.entry_id = e.id
                WHERE (
                    e.headword LIKE ? OR
                    e.meaning_en LIKE ? OR
                    e.meaning_bn LIKE ? OR
                    ex.sentence LIKE ?
                )
                """.trimIndent()
            )
            typeFilter.dbValue?.let {
                append(" AND e.entry_type = ?")
                args.add(it)
            }
            append(" ORDER BY e.headword COLLATE NOCASE LIMIT ?")
            args.add(limit.toString())
        }
        val list = mutableListOf<DictionaryEntrySummary>()
        db.rawQuery(sql, args.toTypedArray()).use { c ->
            while (c.moveToNext()) {
                val id = c.getInt(0)
                list.add(
                    DictionaryEntrySummary(
                        id = id,
                        headword = c.getString(1),
                        entryType = c.getString(2),
                        meaningEn = c.getString(3),
                        meaningBn = c.getString(4),
                        firstLetter = c.getString(5),
                        isBookmarked = bookmarks.contains(id),
                    )
                )
            }
        }
        return list
    }

    private fun buildFtsQuery(raw: String): String {
        val cleaned = raw.replace(Regex("""["'()*^:+\-]"""), " ").trim()
        val tokens = cleaned.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return "\"\""
        return tokens.joinToString(" ") { "\"$it\"*" }
    }

    suspend fun getAvailableLetters(typeFilter: EntryTypeFilter = EntryTypeFilter.ALL): List<String> =
        withContext(Dispatchers.IO) {
            val db = dictHelper.getReadableDatabase()
            val letters = mutableListOf<String>()
            val sql = if (typeFilter.dbValue == null) {
                "SELECT DISTINCT first_letter FROM entries ORDER BY first_letter"
            } else {
                "SELECT DISTINCT first_letter FROM entries WHERE entry_type = ? ORDER BY first_letter"
            }
            val args = typeFilter.dbValue?.let { arrayOf(it) }
            db.rawQuery(sql, args).use { c ->
                while (c.moveToNext()) letters.add(c.getString(0))
            }
            letters
        }

    suspend fun getEntryDetail(entryId: Int, recordInHistory: Boolean = true): DictionaryEntryDetail? =
        withContext(Dispatchers.IO) {
            val db = dictHelper.getReadableDatabase()
            val base = db.rawQuery(
                """
                SELECT id, headword, entry_type, meaning_en, meaning_bn, review_status
                FROM entries
                WHERE id = ?
                LIMIT 1
                """.trimIndent(),
                arrayOf(entryId.toString()),
            ).use { c ->
                if (!c.moveToFirst()) return@withContext null
                EntryBase(
                    id = c.getInt(0),
                    headword = c.getString(1),
                    entryType = c.getString(2),
                    meaningEn = c.getString(3),
                    meaningBn = c.getString(4),
                    reviewStatus = c.getString(5),
                )
            }

            val otherMeanings = mutableListOf<String>()
            db.rawQuery(
                "SELECT meaning_text FROM entry_meanings WHERE entry_id = ? ORDER BY sort_order",
                arrayOf(entryId.toString()),
            ).use { c -> while (c.moveToNext()) otherMeanings.add(c.getString(0)) }

            val examples = mutableListOf<String>()
            db.rawQuery(
                "SELECT sentence FROM entry_examples WHERE entry_id = ? ORDER BY sort_order",
                arrayOf(entryId.toString()),
            ).use { c -> while (c.moveToNext()) examples.add(c.getString(0)) }

            val similar = mutableListOf<String>()
            db.rawQuery(
                "SELECT related_text FROM entry_relations WHERE entry_id = ? AND relation_type = 'similar' ORDER BY sort_order",
                arrayOf(entryId.toString()),
            ).use { c -> while (c.moveToNext()) similar.add(c.getString(0)) }

            val sources = mutableListOf<String>()
            db.rawQuery(
                """
                SELECT s.name
                FROM entry_sources es
                JOIN sources s ON s.id = es.source_id
                WHERE es.entry_id = ?
                ORDER BY s.name
                """.trimIndent(),
                arrayOf(entryId.toString()),
            ).use { c -> while (c.moveToNext()) sources.add(c.getString(0)) }

            val pdfNumbers = mutableListOf<Int>()
            db.rawQuery(
                "SELECT meta_value FROM entry_metadata WHERE entry_id = ? AND meta_key = 'pdf_numbers'",
                arrayOf(entryId.toString()),
            ).use { c ->
                if (c.moveToFirst()) {
                    runCatching {
                        val arr = JSONArray(c.getString(0))
                        for (i in 0 until arr.length()) pdfNumbers.add(arr.getInt(i))
                    }
                }
            }

            if (recordInHistory) userHelper.recordHistory(entryId)

            DictionaryEntryDetail(
                id = base.id,
                headword = base.headword,
                entryType = base.entryType,
                meaningEn = base.meaningEn,
                meaningBn = base.meaningBn,
                otherMeanings = otherMeanings,
                examples = examples,
                similarExpressions = similar,
                sources = sources,
                pdfNumbers = pdfNumbers,
                reviewStatus = base.reviewStatus,
                isBookmarked = userHelper.isBookmarked(entryId),
            )
        }

    suspend fun getBookmarkedEntries(): List<DictionaryEntrySummary> = withContext(Dispatchers.IO) {
        val ids = userHelper.getBookmarkIdsOrdered()
        if (ids.isEmpty()) return@withContext emptyList()
        loadSummariesByIds(ids, bookmarkedSet = ids.toHashSet())
    }

    suspend fun getHistoryEntries(limit: Int = 10): List<HistoryItem> = withContext(Dispatchers.IO) {
        val rows = userHelper.getHistoryEntries(limit)
        if (rows.isEmpty()) return@withContext emptyList()
        val ids = rows.map { it.first }
        val bookmarks = userHelper.getBookmarkIdSet()
        val summaryMap = loadSummariesByIds(ids, bookmarks).associateBy { it.id }
        rows.mapNotNull { (id, ts) -> summaryMap[id]?.let { HistoryItem(it, ts) } }
    }

    suspend fun getHistoryCount(): Int = withContext(Dispatchers.IO) {
        userHelper.getHistoryCount()
    }

    suspend fun toggleBookmark(entryId: Int): Boolean = withContext(Dispatchers.IO) {
        userHelper.toggleBookmark(entryId)
    }

    suspend fun clearBookmarks() = withContext(Dispatchers.IO) {
        userHelper.clearBookmarks()
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        userHelper.clearHistory()
    }

    private fun loadSummariesByIds(
        orderedIds: List<Int>,
        bookmarkedSet: Set<Int>,
    ): List<DictionaryEntrySummary> {
        if (orderedIds.isEmpty()) return emptyList()
        val db = dictHelper.getReadableDatabase()
        val placeholders = orderedIds.joinToString(",") { "?" }
        val map = mutableMapOf<Int, DictionaryEntrySummary>()
        db.rawQuery(
            """
            SELECT id, headword, entry_type, meaning_en, meaning_bn, first_letter
            FROM entries
            WHERE id IN ($placeholders)
            """.trimIndent(),
            orderedIds.map { it.toString() }.toTypedArray(),
        ).use { c ->
            while (c.moveToNext()) {
                val id = c.getInt(0)
                map[id] = DictionaryEntrySummary(
                    id = id,
                    headword = c.getString(1),
                    entryType = c.getString(2),
                    meaningEn = c.getString(3),
                    meaningBn = c.getString(4),
                    firstLetter = c.getString(5),
                    isBookmarked = bookmarkedSet.contains(id),
                )
            }
        }
        return orderedIds.mapNotNull { map[it] }
    }

    private data class EntryBase(
        val id: Int,
        val headword: String,
        val entryType: String,
        val meaningEn: String,
        val meaningBn: String,
        val reviewStatus: String,
    )
}
