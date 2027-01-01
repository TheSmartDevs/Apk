package com.example.data

import android.content.Context
import android.database.sqlite.SQLiteException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.util.Calendar
import java.util.Locale

class LexoraRepository(context: Context) {

    private val appContext = context.applicationContext
    private val wordHelper = DictionaryDatabaseHelper(appContext)
    private val idiomHelper = LexoraDatabaseHelper(appContext)
    private val userHelper = UserDataDatabaseHelper(appContext)

    suspend fun initialize(): DatabaseStats = withContext(Dispatchers.IO) {
        // Eagerly initialize both databases on background thread during splash
        idiomHelper.getReadableDatabase()
        wordHelper.getReadableDatabase()
        loadDatabaseStats()
    }

    suspend fun loadDatabaseStats(): DatabaseStats = withContext(Dispatchers.IO) {
        val idiomDb = idiomHelper.getReadableDatabase()
        val idiomMeta = mutableMapOf<String, String>()
        idiomDb.rawQuery("SELECT key, value FROM schema_meta", null).use { c ->
            while (c.moveToNext()) idiomMeta[c.getString(0)] = c.getString(1)
        }

        val typeCounts = mutableMapOf<String, Int>()
        var idiomTotal = 0
        idiomDb.rawQuery("SELECT entry_type, COUNT(*) FROM entries GROUP BY entry_type", null).use { c ->
            while (c.moveToNext()) {
                val t = c.getString(0)
                val cnt = c.getInt(1)
                typeCounts[t] = cnt
                idiomTotal += cnt
            }
        }

        val sources = mutableListOf<String>()
        idiomDb.rawQuery("SELECT name FROM sources ORDER BY name", null).use { c ->
            while (c.moveToNext()) sources.add(c.getString(0))
        }

        var wordTotal = 0
        var importedParts = 0
        var expectedTotal = 0
        wordHelper.getReadableDatabase()?.let { wdb ->
            val wMeta = mutableMapOf<String, String>()
            runCatching {
                wdb.rawQuery("SELECT key, value FROM dictionary_meta", null).use { c ->
                    while (c.moveToNext()) wMeta[c.getString(0)] = c.getString(1)
                }
            }
            wordTotal = runCatching {
                wdb.rawQuery("SELECT COUNT(*) FROM words", null).use {
                    if (it.moveToFirst()) it.getInt(0) else 0
                }
            }.getOrElse { wMeta["imported_word_count"]?.toIntOrNull() ?: 0 }
            importedParts = wMeta["imported_parts_count"]?.toIntOrNull() ?: 0
            expectedTotal = wMeta["total_original_words"]?.toIntOrNull() ?: 0
        }

        DatabaseStats(
            totalEntries = wordTotal + idiomTotal,
            dictionaryWordsCount = wordTotal,
            idiomDbCount = idiomTotal,
            idiomsCount = typeCounts["idiom"] ?: 0,
            phrasalVerbsCount = typeCounts["phrasal_verb"] ?: 0,
            proverbsCount = typeCounts["proverb"] ?: 0,
            phrasesCount = typeCounts["phrase"] ?: 0,
            importedPartsCount = importedParts,
            totalOriginalWordsExpected = expectedTotal,
            schemaVersion = idiomMeta["schema_version"] ?: "1",
            datasetScope = idiomMeta["dataset_scope"] ?: "idioms_v1",
            builtAtUtc = idiomMeta["built_at_utc"] ?: "",
            sources = sources,
        )
    }

    suspend fun getExpressionOfTheDay(): DictionaryEntrySummary? = withContext(Dispatchers.IO) {
        val db = idiomHelper.getReadableDatabase()
        val bookmarks = userHelper.getBookmarkKeySet()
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
                isBookmarked = bookmarks.contains("${EntrySource.IDIOM.key}:$id"),
                source = EntrySource.IDIOM,
            )
        }
    }

    suspend fun getWordOfTheDay(): DictionaryEntrySummary? = withContext(Dispatchers.IO) {
        val wdb = wordHelper.getReadableDatabase() ?: return@withContext null
        val bookmarks = userHelper.getBookmarkKeySet()
        val cal = Calendar.getInstance()
        val daySeed = cal.get(Calendar.YEAR) * 366 + cal.get(Calendar.DAY_OF_YEAR)

        // Pick from rich words that have examples, synonyms, and antonyms so the spotlight is helpful
        val count = wdb.rawQuery(
            "SELECT COUNT(*) FROM words WHERE has_examples = 1 AND has_synonyms = 1 AND has_antonyms = 1",
            null,
        ).use { if (it.moveToFirst()) it.getInt(0) else 0 }
        if (count == 0) return@withContext null

        val offset = daySeed % count
        wdb.rawQuery(
            """
            SELECT id, word, primary_bangla, primary_english, parts_of_speech_text, first_letter
            FROM words
            WHERE has_examples = 1 AND has_synonyms = 1 AND has_antonyms = 1
            ORDER BY id
            LIMIT 1 OFFSET ?
            """.trimIndent(),
            arrayOf(offset.toString()),
        ).use { c ->
            if (!c.moveToFirst()) return@withContext null
            val id = c.getInt(0)
            DictionaryEntrySummary(
                id = id,
                headword = formatWordDisplay(c.getString(1)),
                entryType = "word",
                meaningEn = c.getString(3)?.takeIf { it.isNotBlank() } ?: "",
                meaningBn = c.getString(2),
                firstLetter = c.getString(5),
                isBookmarked = bookmarks.contains("${EntrySource.WORD.key}:$id"),
                source = EntrySource.WORD,
                posLabel = formatPosLabel(c.getString(4)),
            )
        }
    }

    /**
     * Unified paginated search across both `dictionary.db` and `lexora.db`.
     * Uses indexed range prefix scans + FTS5 so searching 57k–332k+ words stays sub-millisecond
     * without ever loading large tables into memory.
     */
    suspend fun searchEntries(
        query: String,
        typeFilter: EntryTypeFilter = EntryTypeFilter.ALL,
        letterFilter: String? = null,
        direction: SearchDirection = SearchDirection.BOTH,
        limit: Int = 60,
        offset: Int = 0,
    ): SearchResult = withContext(Dispatchers.IO) {
        val startNs = System.nanoTime()
        val bookmarks = userHelper.getBookmarkKeySet()
        val trimmed = query.trim()

        val includeWords = typeFilter == EntryTypeFilter.ALL || typeFilter == EntryTypeFilter.WORD
        val includeIdioms = typeFilter != EntryTypeFilter.WORD

        if (trimmed.isEmpty()) {
            val combined = mutableListOf<DictionaryEntrySummary>()
            var hasMore = false
            val fetchLimit = limit + 1

            when {
                typeFilter == EntryTypeFilter.WORD -> {
                    val words = browseWords(letterFilter, fetchLimit, offset, bookmarks)
                    if (words.size > limit) hasMore = true
                    combined.addAll(words.take(limit))
                }
                typeFilter == EntryTypeFilter.ALL -> {
                    val words = browseWords(letterFilter, fetchLimit, offset, bookmarks)
                    combined.addAll(words.take(limit))
                    if (words.size > limit) {
                        hasMore = true
                    } else if (offset == 0 && combined.size < limit) {
                        val rem = limit - combined.size
                        combined.addAll(browseIdioms(EntryTypeFilter.ALL, letterFilter, rem, 0, bookmarks))
                    }
                }
                else -> {
                    val idioms = browseIdioms(typeFilter, letterFilter, fetchLimit, offset, bookmarks)
                    if (idioms.size > limit) hasMore = true
                    combined.addAll(idioms.take(limit))
                }
            }
            val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
            return@withContext SearchResult(combined, elapsedMs, usedFts = false, hasMore = hasMore)
        }

        // For non-empty query, fetch limit + offset + 1 capped reasonably for pagination
        val targetCount = offset + limit + 1
        val ranked = LinkedHashMap<String, DictionaryEntrySummary>(minOf(targetCount, 128))
        var usedFts = false

        val normalizedQ = trimmed.lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")
        val isAsciiQuery = normalizedQ.all { it.code < 128 }

        // Stage 1: Exact + indexed prefix matches from dictionary.db (fastest & most relevant)
        if (includeWords && direction != SearchDirection.BN_TO_EN && isAsciiQuery) {
            searchWordsExactAndPrefix(normalizedQ, targetCount, bookmarks).forEach {
                ranked.putIfAbsent(it.uniqueKey, it)
            }
        }

        // Stage 2: Exact + prefix matches from lexora.db (preserves all idioms & expressions)
        if (includeIdioms && ranked.size < targetCount) {
            val idiomHits = searchIdiomsPrefixAndPartial(trimmed, typeFilter, direction, targetCount - ranked.size, bookmarks)
            idiomHits.forEach { ranked.putIfAbsent(it.uniqueKey, it) }
        }

        // Stage 3: FTS5 search in dictionary.db (Bengali meanings, English defs, synonyms, antonyms)
        if (includeWords && ranked.size < targetCount) {
            try {
                val ftsWords = searchWordsFts(trimmed, direction, (targetCount - ranked.size) + 15, bookmarks)
                usedFts = true
                for (item in ftsWords) {
                    if (ranked.size >= targetCount) break
                    ranked.putIfAbsent(item.uniqueKey, item)
                }
            } catch (_: SQLiteException) {
                // Fallback partial LIKE if FTS5 unavailable
                val likeWords = searchWordsLikeFallback(trimmed, direction, targetCount - ranked.size, bookmarks)
                likeWords.forEach { ranked.putIfAbsent(it.uniqueKey, it) }
            }
        }

        // Stage 4: FTS5 expansion in lexora.db
        if (includeIdioms && ranked.size < targetCount) {
            try {
                val ftsIdioms = searchIdiomsFts(trimmed, typeFilter, direction, (targetCount - ranked.size) + 15, bookmarks)
                usedFts = true
                for (item in ftsIdioms) {
                    if (ranked.size >= targetCount) break
                    ranked.putIfAbsent(item.uniqueKey, item)
                }
            } catch (_: SQLiteException) {
                // Already handled in Stage 2
            }
        }

        val allItems = ranked.values.toList()
        val page = if (offset >= allItems.size) emptyList() else allItems.drop(offset).take(limit)
        val hasMore = allItems.size > offset + limit
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
        SearchResult(page, elapsedMs, usedFts = usedFts, hasMore = hasMore)
    }

    private fun browseWords(
        letterFilter: String?,
        limit: Int,
        offset: Int,
        bookmarks: Set<String>,
    ): List<DictionaryEntrySummary> {
        val wdb = wordHelper.getReadableDatabase() ?: return emptyList()
        val args = mutableListOf<String>()
        val whereClause = letterFilter
            ?.takeIf { it.isNotBlank() && it != "All" }
            ?.let {
                args.add(it.uppercase(Locale.ROOT))
                "WHERE first_letter = ?"
            } ?: ""
        args.add(limit.toString())
        args.add(offset.toString())

        val list = mutableListOf<DictionaryEntrySummary>()
        wdb.rawQuery(
            """
            SELECT id, word, primary_bangla, primary_english, parts_of_speech_text, first_letter
            FROM words
            $whereClause
            ORDER BY normalized_word
            LIMIT ? OFFSET ?
            """.trimIndent(),
            args.toTypedArray(),
        ).use { c ->
            while (c.moveToNext()) {
                val id = c.getInt(0)
                list.add(
                    DictionaryEntrySummary(
                        id = id,
                        headword = formatWordDisplay(c.getString(1)),
                        entryType = "word",
                        meaningEn = c.getString(3)?.takeIf { it.isNotBlank() } ?: "",
                        meaningBn = c.getString(2),
                        firstLetter = c.getString(5),
                        isBookmarked = bookmarks.contains("${EntrySource.WORD.key}:$id"),
                        source = EntrySource.WORD,
                        posLabel = formatPosLabel(c.getString(4)),
                    )
                )
            }
        }
        return list
    }

    private fun searchWordsExactAndPrefix(
        normalizedQ: String,
        limit: Int,
        bookmarks: Set<String>,
    ): List<DictionaryEntrySummary> {
        val wdb = wordHelper.getReadableDatabase() ?: return emptyList()
        val nextPrefix = computePrefixUpperBound(normalizedQ) ?: return emptyList()
        val list = mutableListOf<DictionaryEntrySummary>()

        // Range scan uses idx_words_normalized directly — O(log N) sub-millisecond even at 332k+ rows
        wdb.rawQuery(
            """
            SELECT id, word, primary_bangla, primary_english, parts_of_speech_text, first_letter
            FROM words
            WHERE normalized_word >= ? AND normalized_word < ?
            ORDER BY
                CASE WHEN normalized_word = ? THEN 0 ELSE 1 END,
                word_len,
                normalized_word
            LIMIT ?
            """.trimIndent(),
            arrayOf(normalizedQ, nextPrefix, normalizedQ, limit.toString()),
        ).use { c ->
            while (c.moveToNext()) {
                val id = c.getInt(0)
                list.add(
                    DictionaryEntrySummary(
                        id = id,
                        headword = formatWordDisplay(c.getString(1)),
                        entryType = "word",
                        meaningEn = c.getString(3)?.takeIf { it.isNotBlank() } ?: "",
                        meaningBn = c.getString(2),
                        firstLetter = c.getString(5),
                        isBookmarked = bookmarks.contains("${EntrySource.WORD.key}:$id"),
                        source = EntrySource.WORD,
                        posLabel = formatPosLabel(c.getString(4)),
                    )
                )
            }
        }
        return list
    }

    private fun searchWordsFts(
        query: String,
        direction: SearchDirection,
        limit: Int,
        bookmarks: Set<String>,
    ): List<DictionaryEntrySummary> {
        val wdb = wordHelper.getReadableDatabase() ?: return emptyList()
        val ftsQuery = buildWordsFtsQuery(query, direction)
        val list = mutableListOf<DictionaryEntrySummary>()
        wdb.rawQuery(
            """
            SELECT w.id, w.word, w.primary_bangla, w.primary_english, w.parts_of_speech_text, w.first_letter
            FROM words_fts f
            JOIN words w ON w.id = f.word_id
            WHERE words_fts MATCH ?
            ORDER BY bm25(words_fts), w.word_len, w.normalized_word
            LIMIT ?
            """.trimIndent(),
            arrayOf(ftsQuery, limit.toString()),
        ).use { c ->
            while (c.moveToNext()) {
                val id = c.getInt(0)
                list.add(
                    DictionaryEntrySummary(
                        id = id,
                        headword = formatWordDisplay(c.getString(1)),
                        entryType = "word",
                        meaningEn = c.getString(3)?.takeIf { it.isNotBlank() } ?: "",
                        meaningBn = c.getString(2),
                        firstLetter = c.getString(5),
                        isBookmarked = bookmarks.contains("${EntrySource.WORD.key}:$id"),
                        source = EntrySource.WORD,
                        posLabel = formatPosLabel(c.getString(4)),
                    )
                )
            }
        }
        return list
    }

    private fun searchWordsLikeFallback(
        query: String,
        direction: SearchDirection,
        limit: Int,
        bookmarks: Set<String>,
    ): List<DictionaryEntrySummary> {
        val wdb = wordHelper.getReadableDatabase() ?: return emptyList()
        val lowerQ = query.lowercase(Locale.ROOT)
        val whereClause = when (direction) {
            SearchDirection.EN_TO_BN -> "normalized_word LIKE ?"
            SearchDirection.BN_TO_EN -> "primary_bangla LIKE ?"
            SearchDirection.BOTH -> "(normalized_word LIKE ? OR primary_bangla LIKE ?)"
        }
        val args = when (direction) {
            SearchDirection.EN_TO_BN -> arrayOf("%$lowerQ%", limit.toString())
            SearchDirection.BN_TO_EN -> arrayOf("%$query%", limit.toString())
            SearchDirection.BOTH -> arrayOf("%$lowerQ%", "%$query%", limit.toString())
        }
        val list = mutableListOf<DictionaryEntrySummary>()
        wdb.rawQuery(
            """
            SELECT id, word, primary_bangla, primary_english, parts_of_speech_text, first_letter
            FROM words
            WHERE $whereClause
            ORDER BY word_len, normalized_word
            LIMIT ?
            """.trimIndent(),
            args,
        ).use { c ->
            while (c.moveToNext()) {
                val id = c.getInt(0)
                list.add(
                    DictionaryEntrySummary(
                        id = id,
                        headword = formatWordDisplay(c.getString(1)),
                        entryType = "word",
                        meaningEn = c.getString(3)?.takeIf { it.isNotBlank() } ?: "",
                        meaningBn = c.getString(2),
                        firstLetter = c.getString(5),
                        isBookmarked = bookmarks.contains("${EntrySource.WORD.key}:$id"),
                        source = EntrySource.WORD,
                        posLabel = formatPosLabel(c.getString(4)),
                    )
                )
            }
        }
        return list
    }

    private fun searchIdiomsPrefixAndPartial(
        query: String,
        typeFilter: EntryTypeFilter,
        direction: SearchDirection,
        limit: Int,
        bookmarks: Set<String>,
    ): List<DictionaryEntrySummary> {
        val db = idiomHelper.getReadableDatabase()
        val lowerQ = query.lowercase(Locale.ROOT)
        val prefixPat = "$lowerQ%"
        val wordBoundaryPat = "% $lowerQ%"
        val containsPat = "%$lowerQ%"

        val whereParts = mutableListOf<String>()
        val whereArgs = mutableListOf<String>()

        when (direction) {
            SearchDirection.EN_TO_BN -> {
                whereParts.add("(LOWER(headword) LIKE ? OR LOWER(meaning_en) LIKE ?)")
                whereArgs.add(containsPat)
                whereArgs.add(containsPat)
            }
            SearchDirection.BN_TO_EN -> {
                whereParts.add("meaning_bn LIKE ?")
                whereArgs.add("%$query%")
            }
            SearchDirection.BOTH -> {
                whereParts.add("(LOWER(headword) LIKE ? OR meaning_bn LIKE ? OR LOWER(meaning_en) LIKE ?)")
                whereArgs.add(containsPat)
                whereArgs.add("%$query%")
                whereArgs.add(containsPat)
            }
        }

        if (typeFilter != EntryTypeFilter.ALL && typeFilter != EntryTypeFilter.WORD) {
            typeFilter.dbValue?.let {
                whereParts.add("entry_type = ?")
                whereArgs.add(it)
            }
        }

        val orderArgs = listOf(lowerQ, prefixPat, wordBoundaryPat, containsPat, "$query%", "%$query%")
        val sql = """
            SELECT id, headword, entry_type, meaning_en, meaning_bn, first_letter
            FROM entries
            WHERE ${whereParts.joinToString(" AND ")}
            ORDER BY
                CASE
                    WHEN LOWER(headword) = ? THEN 0
                    WHEN LOWER(headword) LIKE ? THEN 1
                    WHEN LOWER(headword) LIKE ? THEN 2
                    WHEN LOWER(headword) LIKE ? THEN 3
                    WHEN meaning_bn LIKE ? THEN 4
                    WHEN meaning_bn LIKE ? THEN 5
                    ELSE 6
                END,
                LENGTH(headword),
                headword COLLATE NOCASE
            LIMIT ?
        """.trimIndent()

        val list = mutableListOf<DictionaryEntrySummary>()
        db.rawQuery(sql, (whereArgs + orderArgs + limit.toString()).toTypedArray()).use { c ->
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
                        isBookmarked = bookmarks.contains("${EntrySource.IDIOM.key}:$id"),
                        source = EntrySource.IDIOM,
                    )
                )
            }
        }
        return list
    }

    private fun searchIdiomsFts(
        query: String,
        typeFilter: EntryTypeFilter,
        direction: SearchDirection,
        limit: Int,
        bookmarks: Set<String>,
    ): List<DictionaryEntrySummary> {
        val db = idiomHelper.getReadableDatabase()
        val ftsQuery = buildIdiomsFtsQuery(query, direction)
        val args = mutableListOf(ftsQuery)
        val sql = buildString {
            append(
                """
                SELECT e.id, e.headword, e.entry_type, e.meaning_en, e.meaning_bn, e.first_letter
                FROM entries_fts f
                JOIN entries e ON e.id = f.entry_id
                WHERE entries_fts MATCH ?
                """.trimIndent()
            )
            if (typeFilter != EntryTypeFilter.ALL && typeFilter != EntryTypeFilter.WORD) {
                typeFilter.dbValue?.let {
                    append(" AND e.entry_type = ?")
                    args.add(it)
                }
            }
            append(" ORDER BY bm25(entries_fts), e.headword COLLATE NOCASE LIMIT ?")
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
                        isBookmarked = bookmarks.contains("${EntrySource.IDIOM.key}:$id"),
                        source = EntrySource.IDIOM,
                    )
                )
            }
        }
        return list
    }

    private fun browseIdioms(
        typeFilter: EntryTypeFilter,
        letterFilter: String?,
        limit: Int,
        offset: Int,
        bookmarks: Set<String>,
    ): List<DictionaryEntrySummary> {
        val db = idiomHelper.getReadableDatabase()
        val args = mutableListOf<String>()
        val conditions = mutableListOf<String>()

        if (typeFilter != EntryTypeFilter.ALL && typeFilter != EntryTypeFilter.WORD) {
            typeFilter.dbValue?.let {
                conditions.add("entry_type = ?")
                args.add(it)
            }
        }
        letterFilter?.takeIf { it.isNotBlank() && it != "All" }?.let {
            conditions.add("first_letter = ?")
            args.add(it.uppercase(Locale.ROOT))
        }

        val whereClause = if (conditions.isEmpty()) "" else "WHERE ${conditions.joinToString(" AND ")}"
        args.add(limit.toString())
        args.add(offset.toString())

        val list = mutableListOf<DictionaryEntrySummary>()
        db.rawQuery(
            """
            SELECT id, headword, entry_type, meaning_en, meaning_bn, first_letter
            FROM entries
            $whereClause
            ORDER BY headword COLLATE NOCASE
            LIMIT ? OFFSET ?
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
                        isBookmarked = bookmarks.contains("${EntrySource.IDIOM.key}:$id"),
                        source = EntrySource.IDIOM,
                    )
                )
            }
        }
        return list
    }

    private fun buildWordsFtsQuery(raw: String, direction: SearchDirection): String {
        val cleaned = raw.replace(Regex("""["'()*^:+\-]"""), " ").trim()
        val tokens = cleaned.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return "\"\""
        val joined = tokens.joinToString(" ") { "\"$it\"*" }
        return when (direction) {
            SearchDirection.EN_TO_BN -> "{word english_definitions synonyms antonyms} : ($joined)"
            SearchDirection.BN_TO_EN -> "bangla_meanings : ($joined)"
            SearchDirection.BOTH -> joined
        }
    }

    private fun buildIdiomsFtsQuery(raw: String, direction: SearchDirection): String {
        val cleaned = raw.replace(Regex("""["'()*^:+\-]"""), " ").trim()
        val tokens = cleaned.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return "\"\""
        val joined = tokens.joinToString(" ") { "\"$it\"*" }
        return when (direction) {
            SearchDirection.EN_TO_BN -> "{headword meaning_en other_meanings examples related} : ($joined)"
            SearchDirection.BN_TO_EN -> "meaning_bn : ($joined)"
            SearchDirection.BOTH -> joined
        }
    }

    private fun computePrefixUpperBound(prefix: String): String? {
        if (prefix.isEmpty()) return null
        val last = prefix.last()
        return prefix.dropLast(1) + (last.code + 1).toChar()
    }

    suspend fun getAvailableLetters(typeFilter: EntryTypeFilter = EntryTypeFilter.ALL): List<String> =
        withContext(Dispatchers.IO) {
            val letters = sortedSetOf<String>()
            if (typeFilter == EntryTypeFilter.ALL || typeFilter == EntryTypeFilter.WORD) {
                wordHelper.getReadableDatabase()?.rawQuery(
                    "SELECT DISTINCT first_letter FROM words ORDER BY first_letter",
                    null,
                )?.use { c ->
                    while (c.moveToNext()) letters.add(c.getString(0))
                }
            }
            if (typeFilter != EntryTypeFilter.WORD) {
                val db = idiomHelper.getReadableDatabase()
                val sql = if (typeFilter.dbValue == null) {
                    "SELECT DISTINCT first_letter FROM entries ORDER BY first_letter"
                } else {
                    "SELECT DISTINCT first_letter FROM entries WHERE entry_type = ? ORDER BY first_letter"
                }
                val args = typeFilter.dbValue?.let { arrayOf(it) }
                db.rawQuery(sql, args).use { c ->
                    while (c.moveToNext()) letters.add(c.getString(0))
                }
            }
            letters.toList()
        }

    suspend fun resolveRelatedTarget(
        text: String,
        preferredSource: EntrySource,
    ): EntryRef? = withContext(Dispatchers.IO) {
        val norm = text.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")
        if (norm.isEmpty()) return@withContext null

        val order = if (preferredSource == EntrySource.WORD) {
            listOf(EntrySource.WORD, EntrySource.IDIOM)
        } else {
            listOf(EntrySource.IDIOM, EntrySource.WORD)
        }

        for (src in order) {
            when (src) {
                EntrySource.WORD -> {
                    wordHelper.getReadableDatabase()?.rawQuery(
                        "SELECT id FROM words WHERE normalized_word = ? LIMIT 1",
                        arrayOf(norm),
                    )?.use { c ->
                        if (c.moveToFirst()) return@withContext EntryRef(EntrySource.WORD, c.getInt(0))
                    }
                }
                EntrySource.IDIOM -> {
                    idiomHelper.getReadableDatabase().rawQuery(
                        "SELECT id FROM entries WHERE normalized_key = ? LIMIT 1",
                        arrayOf(norm),
                    ).use { c ->
                        if (c.moveToFirst()) return@withContext EntryRef(EntrySource.IDIOM, c.getInt(0))
                    }
                }
            }
        }
        null
    }

    suspend fun getWordDetail(wordId: Int, recordInHistory: Boolean = true): WordDetail? =
        withContext(Dispatchers.IO) {
            val wdb = wordHelper.getReadableDatabase() ?: return@withContext null
            val rawJson = wdb.rawQuery(
                "SELECT raw_json FROM words WHERE id = ? LIMIT 1",
                arrayOf(wordId.toString()),
            ).use { c ->
                if (!c.moveToFirst()) return@withContext null
                c.getString(0)
            }
            if (recordInHistory) userHelper.recordHistory(EntrySource.WORD, wordId)
            val bookmarked = userHelper.isBookmarked(EntrySource.WORD, wordId)
            WordJsonParser.parse(rawJson, isBookmarked = bookmarked)
        }

    suspend fun getEntryDetail(entryId: Int, recordInHistory: Boolean = true): DictionaryEntryDetail? =
        withContext(Dispatchers.IO) {
            val db = idiomHelper.getReadableDatabase()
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

            if (recordInHistory) userHelper.recordHistory(EntrySource.IDIOM, entryId)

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
                isBookmarked = userHelper.isBookmarked(EntrySource.IDIOM, entryId),
            )
        }

    suspend fun getBookmarkedEntries(): List<DictionaryEntrySummary> = withContext(Dispatchers.IO) {
        val refs = userHelper.getBookmarkRefsOrdered()
        if (refs.isEmpty()) return@withContext emptyList()
        loadSummariesByRefs(refs, bookmarkedKeys = refs.map { it.uniqueKey }.toHashSet())
    }

    suspend fun getHistoryEntries(limit: Int = 10): List<HistoryItem> = withContext(Dispatchers.IO) {
        val rows = userHelper.getHistoryEntries(limit)
        if (rows.isEmpty()) return@withContext emptyList()
        val refs = rows.map { it.first }
        val bookmarks = userHelper.getBookmarkKeySet()
        val summaryMap = loadSummariesByRefs(refs, bookmarks).associateBy { it.uniqueKey }
        rows.mapNotNull { (ref, ts) -> summaryMap[ref.uniqueKey]?.let { HistoryItem(it, ts) } }
    }

    suspend fun getHistoryCount(): Int = withContext(Dispatchers.IO) {
        userHelper.getHistoryCount()
    }

    suspend fun toggleBookmark(source: EntrySource, entryId: Int): Boolean = withContext(Dispatchers.IO) {
        userHelper.toggleBookmark(source, entryId)
    }

    suspend fun clearBookmarks() = withContext(Dispatchers.IO) {
        userHelper.clearBookmarks()
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        userHelper.clearHistory()
    }

    suspend fun recordSearchQuery(query: String) = withContext(Dispatchers.IO) {
        userHelper.recordSearchQuery(query)
    }

    suspend fun getRecentSearchQueries(limit: Int = 10): List<String> = withContext(Dispatchers.IO) {
        userHelper.getRecentSearchQueries(limit)
    }

    suspend fun deleteSearchQuery(query: String) = withContext(Dispatchers.IO) {
        userHelper.deleteSearchQuery(query)
    }

    suspend fun clearSearchHistory() = withContext(Dispatchers.IO) {
        userHelper.clearSearchHistory()
    }

    private fun loadSummariesByRefs(
        orderedRefs: List<EntryRef>,
        bookmarkedKeys: Set<String>,
    ): List<DictionaryEntrySummary> {
        if (orderedRefs.isEmpty()) return emptyList()
        val wordIds = orderedRefs.filter { it.source == EntrySource.WORD }.map { it.id }
        val idiomIds = orderedRefs.filter { it.source == EntrySource.IDIOM }.map { it.id }
        val map = mutableMapOf<String, DictionaryEntrySummary>()

        if (wordIds.isNotEmpty()) {
            wordHelper.getReadableDatabase()?.let { wdb ->
                val placeholders = wordIds.joinToString(",") { "?" }
                wdb.rawQuery(
                    """
                    SELECT id, word, primary_bangla, primary_english, parts_of_speech_text, first_letter
                    FROM words
                    WHERE id IN ($placeholders)
                    """.trimIndent(),
                    wordIds.map { it.toString() }.toTypedArray(),
                ).use { c ->
                    while (c.moveToNext()) {
                        val id = c.getInt(0)
                        val key = "${EntrySource.WORD.key}:$id"
                        map[key] = DictionaryEntrySummary(
                            id = id,
                            headword = formatWordDisplay(c.getString(1)),
                            entryType = "word",
                            meaningEn = c.getString(3)?.takeIf { it.isNotBlank() } ?: "",
                            meaningBn = c.getString(2),
                            firstLetter = c.getString(5),
                            isBookmarked = bookmarkedKeys.contains(key),
                            source = EntrySource.WORD,
                            posLabel = formatPosLabel(c.getString(4)),
                        )
                    }
                }
            }
        }

        if (idiomIds.isNotEmpty()) {
            val db = idiomHelper.getReadableDatabase()
            val placeholders = idiomIds.joinToString(",") { "?" }
            db.rawQuery(
                """
                SELECT id, headword, entry_type, meaning_en, meaning_bn, first_letter
                FROM entries
                WHERE id IN ($placeholders)
                """.trimIndent(),
                idiomIds.map { it.toString() }.toTypedArray(),
            ).use { c ->
                while (c.moveToNext()) {
                    val id = c.getInt(0)
                    val key = "${EntrySource.IDIOM.key}:$id"
                    map[key] = DictionaryEntrySummary(
                        id = id,
                        headword = c.getString(1),
                        entryType = c.getString(2),
                        meaningEn = c.getString(3),
                        meaningBn = c.getString(4),
                        firstLetter = c.getString(5),
                        isBookmarked = bookmarkedKeys.contains(key),
                        source = EntrySource.IDIOM,
                    )
                }
            }
        }

        return orderedRefs.mapNotNull { map[it.uniqueKey] }
    }

    private fun formatWordDisplay(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.length <= 1) return trimmed
        // Convert ALL-CAPS dictionary headwords (e.g. "BEAUTIFUL") to readable Title Case ("Beautiful")
        return if (trimmed == trimmed.uppercase(Locale.ROOT) && trimmed.any { it.isLetter() }) {
            trimmed.lowercase(Locale.ROOT).split(" ").joinToString(" ") { part ->
                part.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
            }
        } else {
            trimmed
        }
    }

    private fun formatPosLabel(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return raw.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.equals("MORE", ignoreCase = true) }
            .take(2)
            .joinToString(" · ") { token ->
                token.lowercase(Locale.ROOT).replaceFirstChar { it.titlecase(Locale.ROOT) }
            }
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
