package com.abirxdhack.lexora.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.util.Calendar
import java.util.Locale

class LexoraRepository(context: Context) {

    private val appContext = context.applicationContext
    private val wordHelper = DictionaryDatabaseHelper(appContext)
    private val idiomHelper = LexoraDatabaseHelper(appContext)
    private val prepositionHelper = PrepositionDatabaseHelper(appContext)
    private val userHelper = UserDataDatabaseHelper(appContext)

    suspend fun initialize(onDictionaryProgress: ((Int) -> Unit)? = null): DatabaseStats =
        withContext(Dispatchers.IO) {
            // Eagerly initialize all bundled databases on background thread during splash
            idiomHelper.getSession()
            wordHelper.getSession(onProgress = onDictionaryProgress)
            prepositionHelper.getSession()
            loadDatabaseStats()
        }

    suspend fun loadDatabaseStats(): DatabaseStats = withContext(Dispatchers.IO) {
        val idiomDb = idiomHelper.getSession()
        val idiomMeta = mutableMapOf<String, String>()
        idiomDb.queryList("SELECT key, value FROM schema_meta") { row ->
            idiomMeta[row.getString(0)] = row.getString(1)
        }

        val typeCounts = mutableMapOf<String, Int>()
        var idiomTotal = 0
        idiomDb.queryList("SELECT entry_type, COUNT(*) FROM entries GROUP BY entry_type") { row ->
            val t = row.getString(0)
            val cnt = row.getInt(1)
            typeCounts[t] = cnt
            idiomTotal += cnt
        }

        val totalSenses = runCatching {
            idiomDb.queryInt("SELECT COUNT(*) FROM entry_senses")
        }.getOrDefault(0)

        val sources = idiomDb.queryList("SELECT name FROM sources ORDER BY name") { row ->
            row.getString(0)
        }

        var wordTotal = 0
        var importedParts = 0
        var expectedTotal = 0
        val wordSession = wordHelper.getSession()
        wordSession?.let { wdb ->
            val wMeta = mutableMapOf<String, String>()
            runCatching {
                wdb.queryList("SELECT key, value FROM dictionary_meta") { row ->
                    wMeta[row.getString(0)] = row.getString(1)
                }
            }
            wordTotal = runCatching {
                wdb.queryInt("SELECT COUNT(*) FROM words")
            }.getOrElse { wMeta["imported_word_count"]?.toIntOrNull() ?: 0 }
            importedParts = wMeta["imported_parts_count"]?.toIntOrNull() ?: 0
            expectedTotal = wMeta["total_original_words"]?.toIntOrNull() ?: 0
        }

        val prepTypeCounts = mutableMapOf<String, Int>()
        var prepTotal = 0
        val prepSession = prepositionHelper.getSession()
        prepSession?.let { pdb ->
            runCatching {
                pdb.queryList("SELECT prep_type, COUNT(*) FROM prepositions GROUP BY prep_type") { row ->
                    val t = row.getString(0)
                    val cnt = row.getInt(1)
                    prepTypeCounts[t] = cnt
                    prepTotal += cnt
                }
            }
        }

        val bundledActive = idiomDb.usingBundledDriver &&
            (wordSession?.usingBundledDriver != false) &&
            (prepSession?.usingBundledDriver != false)

        DatabaseStats(
            totalEntries = wordTotal + idiomTotal + prepTotal,
            dictionaryWordsCount = wordTotal,
            idiomDbCount = idiomTotal,
            idiomsCount = typeCounts["idiom"] ?: 0,
            phrasalVerbsCount = typeCounts["phrasal_verb"] ?: 0,
            proverbsCount = typeCounts["proverb"] ?: 0,
            phrasesCount = typeCounts["phrase"] ?: 0,
            prepositionsCount = prepTotal,
            appropriatePrepositionsCount = prepTypeCounts["appropriate_preposition"] ?: 0,
            simplePrepositionsCount = prepTypeCounts["preposition"] ?: 0,
            phrasePrepositionsCount = prepTypeCounts["phrase_preposition"] ?: 0,
            totalSensesCount = totalSenses,
            importedPartsCount = importedParts,
            totalOriginalWordsExpected = expectedTotal,
            schemaVersion = idiomMeta["schema_version"] ?: "2",
            datasetScope = idiomMeta["dataset_scope"] ?: "idioms_and_phrasal_verbs_v2",
            builtAtUtc = idiomMeta["built_at_utc"] ?: "",
            sources = sources,
            usingBundledSqlite = bundledActive,
        )
    }

    suspend fun getExpressionOfTheDay(): DictionaryEntrySummary? = withContext(Dispatchers.IO) {
        val db = idiomHelper.getSession()
        val bookmarks = userHelper.getBookmarkKeySet()
        val total = db.queryInt("SELECT COUNT(*) FROM entries")
        if (total == 0) return@withContext null

        val cal = Calendar.getInstance()
        val daySeed = cal.get(Calendar.YEAR) * 366 + cal.get(Calendar.DAY_OF_YEAR)
        val offset = daySeed % total

        db.queryFirstOrNull(
            """
            SELECT id, headword, entry_type, meaning_en, meaning_bn, first_letter
            FROM entries
            ORDER BY id
            LIMIT 1 OFFSET ?
            """.trimIndent(),
            listOf(offset.toString()),
        ) { row ->
            val id = row.getInt(0)
            DictionaryEntrySummary(
                id = id,
                headword = row.getString(1),
                entryType = row.getString(2),
                meaningEn = row.getString(3),
                meaningBn = row.getString(4),
                firstLetter = row.getString(5),
                isBookmarked = bookmarks.contains("${EntrySource.IDIOM.key}:$id"),
                source = EntrySource.IDIOM,
            )
        }
    }

    suspend fun getWordOfTheDay(): DictionaryEntrySummary? = withContext(Dispatchers.IO) {
        val wdb = wordHelper.getSession() ?: return@withContext null
        val bookmarks = userHelper.getBookmarkKeySet()
        val cal = Calendar.getInstance()
        val daySeed = cal.get(Calendar.YEAR) * 366 + cal.get(Calendar.DAY_OF_YEAR)

        val count = wdb.queryInt(
            "SELECT COUNT(*) FROM words WHERE has_examples = 1 AND has_synonyms = 1 AND has_antonyms = 1"
        )
        if (count == 0) return@withContext null

        val offset = daySeed % count
        wdb.queryFirstOrNull(
            """
            SELECT id, word, primary_bangla, primary_english, parts_of_speech_text, first_letter
            FROM words
            WHERE has_examples = 1 AND has_synonyms = 1 AND has_antonyms = 1
            ORDER BY id
            LIMIT 1 OFFSET ?
            """.trimIndent(),
            listOf(offset.toString()),
        ) { row ->
            val id = row.getInt(0)
            DictionaryEntrySummary(
                id = id,
                headword = formatWordDisplay(row.getString(1)),
                entryType = "word",
                meaningEn = row.getString(3).takeIf { it.isNotBlank() } ?: "",
                meaningBn = row.getString(2),
                firstLetter = row.getString(5),
                isBookmarked = bookmarks.contains("${EntrySource.WORD.key}:$id"),
                source = EntrySource.WORD,
                posLabel = formatPosLabel(row.getString(4)),
            )
        }
    }

    /**
     * Unified paginated search across `dictionary.db`, `lexora.db`, and `prepositions.db`.
     * Uses BundledSQLiteDriver (SQLite 3.46+) so FTS5 `M*` tokenization preserves
     * Bengali combining vowel marks across all Android versions.
     */
    suspend fun searchEntries(
        query: String,
        typeFilter: EntryTypeFilter = EntryTypeFilter.ALL,
        prepositionSubFilter: PrepositionSubFilter = PrepositionSubFilter.ALL,
        letterFilter: String? = null,
        direction: SearchDirection = SearchDirection.BOTH,
        limit: Int = 60,
        offset: Int = 0,
    ): SearchResult = withContext(Dispatchers.IO) {
        val startNs = System.nanoTime()
        val bookmarks = userHelper.getBookmarkKeySet()
        val trimmed = query.trim()

        val includeWords = typeFilter == EntryTypeFilter.ALL || typeFilter == EntryTypeFilter.WORD
        val includePrepositions = typeFilter == EntryTypeFilter.ALL || typeFilter == EntryTypeFilter.PREPOSITION
        val includeIdioms = typeFilter != EntryTypeFilter.WORD && typeFilter != EntryTypeFilter.PREPOSITION

        if (trimmed.isEmpty()) {
            val combined = mutableListOf<DictionaryEntrySummary>()
            var hasMore = false
            val fetchLimit = limit + 1

            when (typeFilter) {
                EntryTypeFilter.WORD -> {
                    val words = browseWords(letterFilter, fetchLimit, offset, bookmarks)
                    if (words.size > limit) hasMore = true
                    combined.addAll(words.take(limit))
                }
                EntryTypeFilter.PREPOSITION -> {
                    val preps = browsePrepositions(prepositionSubFilter, letterFilter, fetchLimit, offset, bookmarks)
                    if (preps.size > limit) hasMore = true
                    combined.addAll(preps.take(limit))
                }
                EntryTypeFilter.ALL -> {
                    val words = browseWords(letterFilter, fetchLimit, offset, bookmarks)
                    combined.addAll(words.take(limit))
                    if (words.size > limit) {
                        hasMore = true
                    } else if (offset == 0 && combined.size < limit) {
                        val rem = limit - combined.size
                        val idioms = browseIdioms(EntryTypeFilter.ALL, letterFilter, rem, 0, bookmarks)
                        combined.addAll(idioms)
                        if (combined.size < limit) {
                            val prepRem = limit - combined.size
                            combined.addAll(
                                browsePrepositions(PrepositionSubFilter.ALL, letterFilter, prepRem, 0, bookmarks)
                            )
                        }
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

        val targetCount = offset + limit + 1
        val ranked = LinkedHashMap<String, DictionaryEntrySummary>(minOf(targetCount, 128))
        var usedFts = false

        val normalizedQ = trimmed.lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")
        val isAsciiQuery = normalizedQ.all { it.code < 128 }

        // Stage 1: Exact + indexed prefix matches from dictionary.db
        if (includeWords && direction != SearchDirection.BN_TO_EN && isAsciiQuery) {
            searchWordsExactAndPrefix(normalizedQ, targetCount, bookmarks).forEach {
                ranked.putIfAbsent(it.uniqueKey, it)
            }
        }

        // Stage 2: Exact + prefix/partial matches from lexora.db (idioms, phrasal verbs, proverbs, phrases)
        if (includeIdioms && ranked.size < targetCount) {
            searchIdiomsPrefixAndPartial(trimmed, typeFilter, direction, targetCount - ranked.size, bookmarks).forEach {
                ranked.putIfAbsent(it.uniqueKey, it)
            }
        }

        // Stage 2b: Exact + prefix/partial matches from prepositions.db
        if (includePrepositions && ranked.size < targetCount) {
            searchPrepositionsPrefixAndPartial(
                trimmed,
                prepositionSubFilter,
                direction,
                targetCount - ranked.size,
                bookmarks,
            ).forEach {
                ranked.putIfAbsent(it.uniqueKey, it)
            }
        }

        // Stage 3: FTS5 search in dictionary.db (English + Bengali whole-token M* FTS5)
        if (includeWords && ranked.size < targetCount) {
            try {
                val ftsWords = searchWordsFts(trimmed, direction, (targetCount - ranked.size) + 15, bookmarks)
                usedFts = true
                for (item in ftsWords) {
                    if (ranked.size >= targetCount) break
                    ranked.putIfAbsent(item.uniqueKey, item)
                }
            } catch (_: LexoraSqliteSession.LexoraSqlException) {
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
            } catch (_: LexoraSqliteSession.LexoraSqlException) {
                // Stage 2 partial match already captured rows
            }
        }

        // Stage 5: FTS5 expansion in prepositions.db
        if (includePrepositions && ranked.size < targetCount) {
            try {
                val ftsPreps = searchPrepositionsFts(
                    trimmed,
                    prepositionSubFilter,
                    direction,
                    (targetCount - ranked.size) + 15,
                    bookmarks,
                )
                usedFts = true
                for (item in ftsPreps) {
                    if (ranked.size >= targetCount) break
                    ranked.putIfAbsent(item.uniqueKey, item)
                }
            } catch (_: LexoraSqliteSession.LexoraSqlException) {
                // Stage 2b partial match already captured rows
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
        val wdb = wordHelper.getSession() ?: return emptyList()
        val args = mutableListOf<String>()
        val whereClause = letterFilter
            ?.takeIf { it.isNotBlank() && it != "All" }
            ?.let {
                args.add(it.uppercase(Locale.ROOT))
                "WHERE first_letter = ?"
            } ?: ""
        args.add(limit.toString())
        args.add(offset.toString())

        return wdb.queryList(
            """
            SELECT id, word, primary_bangla, primary_english, parts_of_speech_text, first_letter
            FROM words
            $whereClause
            ORDER BY normalized_word
            LIMIT ? OFFSET ?
            """.trimIndent(),
            args,
        ) { row ->
            val id = row.getInt(0)
            DictionaryEntrySummary(
                id = id,
                headword = formatWordDisplay(row.getString(1)),
                entryType = "word",
                meaningEn = row.getString(3).takeIf { it.isNotBlank() } ?: "",
                meaningBn = row.getString(2),
                firstLetter = row.getString(5),
                isBookmarked = bookmarks.contains("${EntrySource.WORD.key}:$id"),
                source = EntrySource.WORD,
                posLabel = formatPosLabel(row.getString(4)),
            )
        }
    }

    private fun searchWordsExactAndPrefix(
        normalizedQ: String,
        limit: Int,
        bookmarks: Set<String>,
    ): List<DictionaryEntrySummary> {
        val wdb = wordHelper.getSession() ?: return emptyList()
        val nextPrefix = computePrefixUpperBound(normalizedQ) ?: return emptyList()

        return wdb.queryList(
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
            listOf(normalizedQ, nextPrefix, normalizedQ, limit.toString()),
        ) { row ->
            val id = row.getInt(0)
            DictionaryEntrySummary(
                id = id,
                headword = formatWordDisplay(row.getString(1)),
                entryType = "word",
                meaningEn = row.getString(3).takeIf { it.isNotBlank() } ?: "",
                meaningBn = row.getString(2),
                firstLetter = row.getString(5),
                isBookmarked = bookmarks.contains("${EntrySource.WORD.key}:$id"),
                source = EntrySource.WORD,
                posLabel = formatPosLabel(row.getString(4)),
            )
        }
    }

    private fun searchWordsFts(
        query: String,
        direction: SearchDirection,
        limit: Int,
        bookmarks: Set<String>,
    ): List<DictionaryEntrySummary> {
        val wdb = wordHelper.getSession() ?: return emptyList()
        val ftsQuery = buildWordsFtsQuery(query, direction)
        return wdb.queryList(
            """
            SELECT w.id, w.word, w.primary_bangla, w.primary_english, w.parts_of_speech_text, w.first_letter
            FROM words_fts f
            JOIN words w ON w.id = f.word_id
            WHERE words_fts MATCH ?
            ORDER BY bm25(words_fts), w.word_len, w.normalized_word
            LIMIT ?
            """.trimIndent(),
            listOf(ftsQuery, limit.toString()),
        ) { row ->
            val id = row.getInt(0)
            DictionaryEntrySummary(
                id = id,
                headword = formatWordDisplay(row.getString(1)),
                entryType = "word",
                meaningEn = row.getString(3).takeIf { it.isNotBlank() } ?: "",
                meaningBn = row.getString(2),
                firstLetter = row.getString(5),
                isBookmarked = bookmarks.contains("${EntrySource.WORD.key}:$id"),
                source = EntrySource.WORD,
                posLabel = formatPosLabel(row.getString(4)),
            )
        }
    }

    private fun searchWordsLikeFallback(
        query: String,
        direction: SearchDirection,
        limit: Int,
        bookmarks: Set<String>,
    ): List<DictionaryEntrySummary> {
        val wdb = wordHelper.getSession() ?: return emptyList()
        val lowerQ = query.lowercase(Locale.ROOT)
        val whereClause = when (direction) {
            SearchDirection.EN_TO_BN -> "normalized_word LIKE ?"
            SearchDirection.BN_TO_EN -> "primary_bangla LIKE ?"
            SearchDirection.BOTH -> "(normalized_word LIKE ? OR primary_bangla LIKE ?)"
        }
        val args = when (direction) {
            SearchDirection.EN_TO_BN -> listOf("%$lowerQ%", limit.toString())
            SearchDirection.BN_TO_EN -> listOf("%$query%", limit.toString())
            SearchDirection.BOTH -> listOf("%$lowerQ%", "%$query%", limit.toString())
        }
        return wdb.queryList(
            """
            SELECT id, word, primary_bangla, primary_english, parts_of_speech_text, first_letter
            FROM words
            WHERE $whereClause
            ORDER BY word_len, normalized_word
            LIMIT ?
            """.trimIndent(),
            args,
        ) { row ->
            val id = row.getInt(0)
            DictionaryEntrySummary(
                id = id,
                headword = formatWordDisplay(row.getString(1)),
                entryType = "word",
                meaningEn = row.getString(3).takeIf { it.isNotBlank() } ?: "",
                meaningBn = row.getString(2),
                firstLetter = row.getString(5),
                isBookmarked = bookmarks.contains("${EntrySource.WORD.key}:$id"),
                source = EntrySource.WORD,
                posLabel = formatPosLabel(row.getString(4)),
            )
        }
    }

    private fun searchIdiomsPrefixAndPartial(
        query: String,
        typeFilter: EntryTypeFilter,
        direction: SearchDirection,
        limit: Int,
        bookmarks: Set<String>,
    ): List<DictionaryEntrySummary> {
        val db = idiomHelper.getSession()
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

        if (typeFilter != EntryTypeFilter.ALL && typeFilter != EntryTypeFilter.WORD && typeFilter != EntryTypeFilter.PREPOSITION) {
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

        return db.queryList(sql, whereArgs + orderArgs + limit.toString()) { row ->
            val id = row.getInt(0)
            DictionaryEntrySummary(
                id = id,
                headword = row.getString(1),
                entryType = row.getString(2),
                meaningEn = row.getString(3),
                meaningBn = row.getString(4),
                firstLetter = row.getString(5),
                isBookmarked = bookmarks.contains("${EntrySource.IDIOM.key}:$id"),
                source = EntrySource.IDIOM,
            )
        }
    }

    private fun searchIdiomsFts(
        query: String,
        typeFilter: EntryTypeFilter,
        direction: SearchDirection,
        limit: Int,
        bookmarks: Set<String>,
    ): List<DictionaryEntrySummary> {
        val db = idiomHelper.getSession()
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
            if (typeFilter != EntryTypeFilter.ALL && typeFilter != EntryTypeFilter.WORD && typeFilter != EntryTypeFilter.PREPOSITION) {
                typeFilter.dbValue?.let {
                    append(" AND e.entry_type = ?")
                    args.add(it)
                }
            }
            append(" ORDER BY bm25(entries_fts), e.headword COLLATE NOCASE LIMIT ?")
            args.add(limit.toString())
        }
        return db.queryList(sql, args) { row ->
            val id = row.getInt(0)
            DictionaryEntrySummary(
                id = id,
                headword = row.getString(1),
                entryType = row.getString(2),
                meaningEn = row.getString(3),
                meaningBn = row.getString(4),
                firstLetter = row.getString(5),
                isBookmarked = bookmarks.contains("${EntrySource.IDIOM.key}:$id"),
                source = EntrySource.IDIOM,
            )
        }
    }

    private fun browseIdioms(
        typeFilter: EntryTypeFilter,
        letterFilter: String?,
        limit: Int,
        offset: Int,
        bookmarks: Set<String>,
    ): List<DictionaryEntrySummary> {
        val db = idiomHelper.getSession()
        val args = mutableListOf<String>()
        val conditions = mutableListOf<String>()

        if (typeFilter != EntryTypeFilter.ALL && typeFilter != EntryTypeFilter.WORD && typeFilter != EntryTypeFilter.PREPOSITION) {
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

        return db.queryList(
            """
            SELECT id, headword, entry_type, meaning_en, meaning_bn, first_letter
            FROM entries
            $whereClause
            ORDER BY headword COLLATE NOCASE
            LIMIT ? OFFSET ?
            """.trimIndent(),
            args,
        ) { row ->
            val id = row.getInt(0)
            DictionaryEntrySummary(
                id = id,
                headword = row.getString(1),
                entryType = row.getString(2),
                meaningEn = row.getString(3),
                meaningBn = row.getString(4),
                firstLetter = row.getString(5),
                isBookmarked = bookmarks.contains("${EntrySource.IDIOM.key}:$id"),
                source = EntrySource.IDIOM,
            )
        }
    }

    private fun browsePrepositions(
        subFilter: PrepositionSubFilter,
        letterFilter: String?,
        limit: Int,
        offset: Int,
        bookmarks: Set<String>,
    ): List<DictionaryEntrySummary> {
        val pdb = prepositionHelper.getSession() ?: return emptyList()
        val args = mutableListOf<String>()
        val conditions = mutableListOf<String>()

        subFilter.dbValue?.let {
            conditions.add("prep_type = ?")
            args.add(it)
        }
        letterFilter?.takeIf { it.isNotBlank() && it != "All" }?.let {
            conditions.add("first_letter = ?")
            args.add(it.uppercase(Locale.ROOT))
        }

        val whereClause = if (conditions.isEmpty()) "" else "WHERE ${conditions.joinToString(" AND ")}"
        args.add(limit.toString())
        args.add(offset.toString())

        return pdb.queryList(
            """
            SELECT id, expression, prep_type, meaning_en, meaning_bn, first_letter
            FROM prepositions
            $whereClause
            ORDER BY expression COLLATE NOCASE
            LIMIT ? OFFSET ?
            """.trimIndent(),
            args,
        ) { row ->
            val id = row.getInt(0)
            DictionaryEntrySummary(
                id = id,
                headword = row.getString(1),
                entryType = row.getString(2),
                meaningEn = row.getString(3),
                meaningBn = row.getString(4),
                firstLetter = row.getString(5),
                isBookmarked = bookmarks.contains("${EntrySource.PREPOSITION.key}:$id"),
                source = EntrySource.PREPOSITION,
            )
        }
    }

    private fun searchPrepositionsPrefixAndPartial(
        query: String,
        subFilter: PrepositionSubFilter,
        direction: SearchDirection,
        limit: Int,
        bookmarks: Set<String>,
    ): List<DictionaryEntrySummary> {
        val pdb = prepositionHelper.getSession() ?: return emptyList()
        val lowerQ = query.lowercase(Locale.ROOT)
        val prefixPat = "$lowerQ%"
        val wordBoundaryPat = "% $lowerQ%"
        val containsPat = "%$lowerQ%"

        val whereParts = mutableListOf<String>()
        val whereArgs = mutableListOf<String>()

        when (direction) {
            SearchDirection.EN_TO_BN -> {
                whereParts.add("(LOWER(expression) LIKE ? OR LOWER(meaning_en) LIKE ?)")
                whereArgs.add(containsPat)
                whereArgs.add(containsPat)
            }
            SearchDirection.BN_TO_EN -> {
                whereParts.add("meaning_bn LIKE ?")
                whereArgs.add("%$query%")
            }
            SearchDirection.BOTH -> {
                whereParts.add("(LOWER(expression) LIKE ? OR meaning_bn LIKE ? OR LOWER(meaning_en) LIKE ?)")
                whereArgs.add(containsPat)
                whereArgs.add("%$query%")
                whereArgs.add(containsPat)
            }
        }

        subFilter.dbValue?.let {
            whereParts.add("prep_type = ?")
            whereArgs.add(it)
        }

        val orderArgs = listOf(lowerQ, prefixPat, wordBoundaryPat, containsPat, "$query%", "%$query%")
        val sql = """
            SELECT id, expression, prep_type, meaning_en, meaning_bn, first_letter
            FROM prepositions
            WHERE ${whereParts.joinToString(" AND ")}
            ORDER BY
                CASE
                    WHEN LOWER(expression) = ? THEN 0
                    WHEN LOWER(expression) LIKE ? THEN 1
                    WHEN LOWER(expression) LIKE ? THEN 2
                    WHEN LOWER(expression) LIKE ? THEN 3
                    WHEN meaning_bn LIKE ? THEN 4
                    WHEN meaning_bn LIKE ? THEN 5
                    ELSE 6
                END,
                LENGTH(expression),
                expression COLLATE NOCASE
            LIMIT ?
        """.trimIndent()

        return pdb.queryList(sql, whereArgs + orderArgs + limit.toString()) { row ->
            val id = row.getInt(0)
            DictionaryEntrySummary(
                id = id,
                headword = row.getString(1),
                entryType = row.getString(2),
                meaningEn = row.getString(3),
                meaningBn = row.getString(4),
                firstLetter = row.getString(5),
                isBookmarked = bookmarks.contains("${EntrySource.PREPOSITION.key}:$id"),
                source = EntrySource.PREPOSITION,
            )
        }
    }

    private fun searchPrepositionsFts(
        query: String,
        subFilter: PrepositionSubFilter,
        direction: SearchDirection,
        limit: Int,
        bookmarks: Set<String>,
    ): List<DictionaryEntrySummary> {
        val pdb = prepositionHelper.getSession() ?: return emptyList()
        val ftsQuery = buildPrepositionsFtsQuery(query, direction)
        val args = mutableListOf(ftsQuery)
        val sql = buildString {
            append(
                """
                SELECT p.id, p.expression, p.prep_type, p.meaning_en, p.meaning_bn, p.first_letter
                FROM prepositions_fts f
                JOIN prepositions p ON p.id = f.preposition_id
                WHERE prepositions_fts MATCH ?
                """.trimIndent()
            )
            subFilter.dbValue?.let {
                append(" AND p.prep_type = ?")
                args.add(it)
            }
            append(" ORDER BY bm25(prepositions_fts), p.expression COLLATE NOCASE LIMIT ?")
            args.add(limit.toString())
        }
        return pdb.queryList(sql, args) { row ->
            val id = row.getInt(0)
            DictionaryEntrySummary(
                id = id,
                headword = row.getString(1),
                entryType = row.getString(2),
                meaningEn = row.getString(3),
                meaningBn = row.getString(4),
                firstLetter = row.getString(5),
                isBookmarked = bookmarks.contains("${EntrySource.PREPOSITION.key}:$id"),
                source = EntrySource.PREPOSITION,
            )
        }
    }

    private fun tokenizeForFts(raw: String): String {
        val cleaned = raw.replace(Regex("""["'()*^:+\-]"""), " ").trim()
        val tokens = cleaned.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return "\"\""
        return tokens.joinToString(" ") { "\"$it\"*" }
    }

    private fun buildWordsFtsQuery(raw: String, direction: SearchDirection): String {
        val joined = tokenizeForFts(raw)
        if (joined == "\"\"") return joined
        return when (direction) {
            SearchDirection.EN_TO_BN -> "{word english_definitions synonyms antonyms} : ($joined)"
            SearchDirection.BN_TO_EN -> "bangla_meanings : ($joined)"
            SearchDirection.BOTH -> joined
        }
    }

    private fun buildIdiomsFtsQuery(raw: String, direction: SearchDirection): String {
        val joined = tokenizeForFts(raw)
        if (joined == "\"\"") return joined
        return when (direction) {
            SearchDirection.EN_TO_BN -> "{headword meaning_en other_meanings examples related} : ($joined)"
            SearchDirection.BN_TO_EN -> "meaning_bn : ($joined)"
            SearchDirection.BOTH -> joined
        }
    }

    private fun buildPrepositionsFtsQuery(raw: String, direction: SearchDirection): String {
        val joined = tokenizeForFts(raw)
        if (joined == "\"\"") return joined
        return when (direction) {
            SearchDirection.EN_TO_BN -> "{expression meaning_en examples similar} : ($joined)"
            SearchDirection.BN_TO_EN -> "meaning_bn : ($joined)"
            SearchDirection.BOTH -> joined
        }
    }

    private fun computePrefixUpperBound(prefix: String): String? {
        if (prefix.isEmpty()) return null
        val last = prefix.last()
        return prefix.dropLast(1) + (last.code + 1).toChar()
    }

    suspend fun getAvailableLetters(
        typeFilter: EntryTypeFilter = EntryTypeFilter.ALL,
        prepositionSubFilter: PrepositionSubFilter = PrepositionSubFilter.ALL,
    ): List<String> = withContext(Dispatchers.IO) {
        val letters = sortedSetOf<String>()
        if (typeFilter == EntryTypeFilter.ALL || typeFilter == EntryTypeFilter.WORD) {
            wordHelper.getSession()?.queryList(
                "SELECT DISTINCT first_letter FROM words ORDER BY first_letter"
            ) { row ->
                letters.add(row.getString(0))
            }
        }
        if (typeFilter == EntryTypeFilter.ALL || typeFilter == EntryTypeFilter.PREPOSITION) {
            prepositionHelper.getSession()?.let { pdb ->
                val subDb = if (typeFilter == EntryTypeFilter.PREPOSITION) prepositionSubFilter.dbValue else null
                val sql = if (subDb == null) {
                    "SELECT DISTINCT first_letter FROM prepositions ORDER BY first_letter"
                } else {
                    "SELECT DISTINCT first_letter FROM prepositions WHERE prep_type = ? ORDER BY first_letter"
                }
                val args = if (subDb == null) emptyList() else listOf(subDb)
                pdb.queryList(sql, args) { row ->
                    letters.add(row.getString(0))
                }
            }
        }
        if (typeFilter != EntryTypeFilter.WORD && typeFilter != EntryTypeFilter.PREPOSITION) {
            val db = idiomHelper.getSession()
            val sql = if (typeFilter.dbValue == null) {
                "SELECT DISTINCT first_letter FROM entries ORDER BY first_letter"
            } else {
                "SELECT DISTINCT first_letter FROM entries WHERE entry_type = ? ORDER BY first_letter"
            }
            val args = typeFilter.dbValue?.let { listOf(it) } ?: emptyList()
            db.queryList(sql, args) { row ->
                letters.add(row.getString(0))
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

        val order = when (preferredSource) {
            EntrySource.WORD -> listOf(EntrySource.WORD, EntrySource.IDIOM, EntrySource.PREPOSITION)
            EntrySource.IDIOM -> listOf(EntrySource.IDIOM, EntrySource.PREPOSITION, EntrySource.WORD)
            EntrySource.PREPOSITION -> listOf(EntrySource.PREPOSITION, EntrySource.IDIOM, EntrySource.WORD)
        }

        for (src in order) {
            when (src) {
                EntrySource.WORD -> {
                    wordHelper.getSession()?.queryFirstOrNull(
                        "SELECT id FROM words WHERE normalized_word = ? LIMIT 1",
                        listOf(norm),
                    ) { row -> EntryRef(EntrySource.WORD, row.getInt(0)) }?.let { return@withContext it }
                }
                EntrySource.IDIOM -> {
                    idiomHelper.getSession().queryFirstOrNull(
                        "SELECT id FROM entries WHERE normalized_key = ? LIMIT 1",
                        listOf(norm),
                    ) { row -> EntryRef(EntrySource.IDIOM, row.getInt(0)) }?.let { return@withContext it }
                }
                EntrySource.PREPOSITION -> {
                    prepositionHelper.getSession()?.queryFirstOrNull(
                        "SELECT id FROM prepositions WHERE normalized_key = ? LIMIT 1",
                        listOf(norm),
                    ) { row -> EntryRef(EntrySource.PREPOSITION, row.getInt(0)) }?.let { return@withContext it }
                }
            }
        }
        null
    }

    suspend fun getWordDetail(wordId: Int, recordInHistory: Boolean = true): WordDetail? =
        withContext(Dispatchers.IO) {
            val wdb = wordHelper.getSession() ?: return@withContext null
            val rawJson = wdb.queryFirstOrNull(
                "SELECT raw_json FROM words WHERE id = ? LIMIT 1",
                listOf(wordId.toString()),
            ) { row -> row.getString(0) } ?: return@withContext null

            if (recordInHistory) userHelper.recordHistory(EntrySource.WORD, wordId)
            val bookmarked = userHelper.isBookmarked(EntrySource.WORD, wordId)
            WordJsonParser.parse(rawJson, isBookmarked = bookmarked)
        }

    suspend fun getEntryDetail(entryId: Int, recordInHistory: Boolean = true): DictionaryEntryDetail? =
        withContext(Dispatchers.IO) {
            val db = idiomHelper.getSession()
            val idArg = listOf(entryId.toString())
            val base = db.queryFirstOrNull(
                """
                SELECT id, headword, entry_type, meaning_en, meaning_bn, review_status
                FROM entries
                WHERE id = ?
                LIMIT 1
                """.trimIndent(),
                idArg,
            ) { row ->
                EntryBase(
                    id = row.getInt(0),
                    headword = row.getString(1),
                    entryType = row.getString(2),
                    meaningEn = row.getString(3),
                    meaningBn = row.getString(4),
                    reviewStatus = row.getString(5),
                )
            } ?: return@withContext null

            val senses = runCatching {
                db.queryList(
                    """
                    SELECT sense_order, meaning_en, meaning_bn, example, page
                    FROM entry_senses
                    WHERE entry_id = ?
                    ORDER BY sense_order
                    """.trimIndent(),
                    idArg,
                ) { row ->
                    EntrySense(
                        senseOrder = row.getInt(0),
                        meaningEn = row.getString(1),
                        meaningBn = row.getString(2),
                        example = row.getStringOrNull(3)?.takeIf { it.isNotBlank() },
                        page = row.getIntOrNull(4),
                    )
                }
            }.getOrDefault(emptyList())

            val otherMeanings = db.queryList(
                "SELECT meaning_text FROM entry_meanings WHERE entry_id = ? ORDER BY sort_order",
                idArg,
            ) { row -> row.getString(0) }

            val examples = db.queryList(
                "SELECT sentence FROM entry_examples WHERE entry_id = ? ORDER BY sort_order",
                idArg,
            ) { row -> row.getString(0) }

            val similar = db.queryList(
                "SELECT related_text FROM entry_relations WHERE entry_id = ? AND relation_type = 'similar' ORDER BY sort_order",
                idArg,
            ) { row -> row.getString(0) }

            val sources = db.queryList(
                """
                SELECT s.name
                FROM entry_sources es
                JOIN sources s ON s.id = es.source_id
                WHERE es.entry_id = ?
                ORDER BY s.name
                """.trimIndent(),
                idArg,
            ) { row -> row.getString(0) }

            val pdfNumbers = mutableListOf<Int>()
            db.queryFirstOrNull(
                "SELECT meta_value FROM entry_metadata WHERE entry_id = ? AND meta_key = 'pdf_numbers'",
                idArg,
            ) { row -> row.getString(0) }?.let { raw ->
                runCatching {
                    val arr = JSONArray(raw)
                    for (i in 0 until arr.length()) pdfNumbers.add(arr.getInt(i))
                }
            }

            val pvPages = mutableListOf<Int>()
            db.queryFirstOrNull(
                "SELECT meta_value FROM entry_metadata WHERE entry_id = ? AND meta_key = 'pv_pages'",
                idArg,
            ) { row -> row.getString(0) }?.let { raw ->
                runCatching {
                    val arr = JSONArray(raw)
                    for (i in 0 until arr.length()) pvPages.add(arr.getInt(i))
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
                senses = senses,
                pvPages = pvPages,
            )
        }

    suspend fun getPrepositionDetail(
        prepositionId: Int,
        recordInHistory: Boolean = true,
    ): PrepositionDetail? = withContext(Dispatchers.IO) {
        val pdb = prepositionHelper.getSession() ?: return@withContext null
        val idArg = listOf(prepositionId.toString())
        val base = pdb.queryFirstOrNull(
            """
            SELECT id, expression, prep_type, meaning_en, meaning_bn, review_status
            FROM prepositions
            WHERE id = ?
            LIMIT 1
            """.trimIndent(),
            idArg,
        ) { row ->
            PrepositionBase(
                id = row.getInt(0),
                expression = row.getString(1),
                prepType = row.getString(2),
                meaningEn = row.getString(3),
                meaningBn = row.getString(4),
                reviewStatus = row.getString(5),
            )
        } ?: return@withContext null

        val examples = pdb.queryList(
            "SELECT sentence FROM preposition_examples WHERE preposition_id = ? ORDER BY sort_order",
            idArg,
        ) { row -> row.getString(0) }

        val similarItems = pdb.queryList(
            "SELECT expression, meaning_en FROM preposition_similar WHERE preposition_id = ? ORDER BY sort_order",
            idArg,
        ) { row ->
            PrepositionSimilarItem(
                expression = row.getString(0),
                meaningEn = row.getStringOrNull(1)?.takeIf { it.isNotBlank() },
            )
        }

        val sources = pdb.queryList(
            "SELECT source_name FROM preposition_sources WHERE preposition_id = ? ORDER BY sort_order",
            idArg,
        ) { row -> row.getString(0) }

        if (recordInHistory) userHelper.recordHistory(EntrySource.PREPOSITION, prepositionId)

        PrepositionDetail(
            id = base.id,
            expression = base.expression,
            prepType = base.prepType,
            meaningEn = base.meaningEn,
            meaningBn = base.meaningBn,
            examples = examples,
            similarItems = similarItems,
            sources = sources,
            reviewStatus = base.reviewStatus,
            isBookmarked = userHelper.isBookmarked(EntrySource.PREPOSITION, prepositionId),
        )
    }

    suspend fun getBookmarkedEntries(): List<DictionaryEntrySummary> = withContext(Dispatchers.IO) {
        val refs = userHelper.getBookmarkRefsOrdered()
        if (refs.isEmpty()) return@withContext emptyList()
        val favorites = userHelper.getFavoriteKeySet()
        loadSummariesByRefs(
            orderedRefs = refs,
            bookmarkedKeys = refs.map { it.uniqueKey }.toHashSet(),
            favoriteKeys = favorites,
        )
    }

    suspend fun getFavoriteEntries(): List<DictionaryEntrySummary> = withContext(Dispatchers.IO) {
        val refs = userHelper.getFavoriteRefsOrdered()
        if (refs.isEmpty()) return@withContext emptyList()
        val bookmarks = userHelper.getBookmarkKeySet()
        loadSummariesByRefs(
            orderedRefs = refs,
            bookmarkedKeys = bookmarks,
            favoriteKeys = refs.map { it.uniqueKey }.toHashSet(),
        )
    }

    suspend fun getHistoryEntries(limit: Int = 80): List<HistoryItem> = withContext(Dispatchers.IO) {
        val rows = userHelper.getHistoryEntries(limit)
        if (rows.isEmpty()) return@withContext emptyList()
        val refs = rows.map { it.first }
        val bookmarks = userHelper.getBookmarkKeySet()
        val favorites = userHelper.getFavoriteKeySet()
        val summaryMap = loadSummariesByRefs(refs, bookmarks, favorites).associateBy { it.uniqueKey }
        rows.mapNotNull { (ref, ts) -> summaryMap[ref.uniqueKey]?.let { HistoryItem(it, ts) } }
    }

    suspend fun getHistoryCount(): Int = withContext(Dispatchers.IO) {
        userHelper.getHistoryCount()
    }

    suspend fun toggleBookmark(source: EntrySource, entryId: Int): Boolean = withContext(Dispatchers.IO) {
        userHelper.toggleBookmark(source, entryId)
    }

    suspend fun toggleFavorite(source: EntrySource, entryId: Int): Boolean = withContext(Dispatchers.IO) {
        userHelper.toggleFavorite(source, entryId)
    }

    suspend fun clearBookmarks() = withContext(Dispatchers.IO) {
        userHelper.clearBookmarks()
    }

    suspend fun clearFavorites() = withContext(Dispatchers.IO) {
        userHelper.clearFavorites()
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        userHelper.clearHistory()
    }

    suspend fun verifyOfflineDatabases(): Pair<DatabaseStats, DatabaseVerificationReport> =
        withContext(Dispatchers.IO) {
            val stats = loadDatabaseStats()
            val dictOk = wordHelper.getSession()?.let {
                runCatching { it.queryInt("SELECT COUNT(*) FROM words") > 0 }.getOrDefault(false)
            } ?: false
            val idiomOk = runCatching {
                idiomHelper.getSession().queryInt("SELECT COUNT(*) FROM entries") > 0
            }.getOrDefault(false)
            val prepOk = prepositionHelper.getSession()?.let {
                runCatching { it.queryInt("SELECT COUNT(*) FROM prepositions") > 0 }.getOrDefault(false)
            } ?: false

            val healthy = dictOk && idiomOk && prepOk
            val msg = if (healthy) {
                "All 3 offline databases verified (${stats.totalEntries} entries ready offline)."
            } else {
                val missing = buildList {
                    if (!dictOk) add("dictionary.db")
                    if (!idiomOk) add("lexora.db")
                    if (!prepOk) add("prepositions.db")
                }.joinToString(", ")
                "Verification issue detected in: $missing."
            }
            stats to DatabaseVerificationReport(
                isHealthy = healthy,
                message = msg,
                verifiedAtMillis = System.currentTimeMillis(),
            )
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
        favoriteKeys: Set<String> = emptySet(),
    ): List<DictionaryEntrySummary> {
        if (orderedRefs.isEmpty()) return emptyList()
        val wordIds = orderedRefs.filter { it.source == EntrySource.WORD }.map { it.id }
        val idiomIds = orderedRefs.filter { it.source == EntrySource.IDIOM }.map { it.id }
        val prepIds = orderedRefs.filter { it.source == EntrySource.PREPOSITION }.map { it.id }
        val map = mutableMapOf<String, DictionaryEntrySummary>()

        if (wordIds.isNotEmpty()) {
            wordHelper.getSession()?.let { wdb ->
                val placeholders = wordIds.joinToString(",") { "?" }
                wdb.queryList(
                    """
                    SELECT id, word, primary_bangla, primary_english, parts_of_speech_text, first_letter
                    FROM words
                    WHERE id IN ($placeholders)
                    """.trimIndent(),
                    wordIds.map { it.toString() },
                ) { row ->
                    val id = row.getInt(0)
                    val key = "${EntrySource.WORD.key}:$id"
                    map[key] = DictionaryEntrySummary(
                        id = id,
                        headword = formatWordDisplay(row.getString(1)),
                        entryType = "word",
                        meaningEn = row.getString(3).takeIf { it.isNotBlank() } ?: "",
                        meaningBn = row.getString(2),
                        firstLetter = row.getString(5),
                        isBookmarked = bookmarkedKeys.contains(key),
                        source = EntrySource.WORD,
                        posLabel = formatPosLabel(row.getString(4)),
                        isFavorite = favoriteKeys.contains(key),
                    )
                }
            }
        }

        if (idiomIds.isNotEmpty()) {
            val db = idiomHelper.getSession()
            val placeholders = idiomIds.joinToString(",") { "?" }
            db.queryList(
                """
                SELECT id, headword, entry_type, meaning_en, meaning_bn, first_letter
                FROM entries
                WHERE id IN ($placeholders)
                """.trimIndent(),
                idiomIds.map { it.toString() },
            ) { row ->
                val id = row.getInt(0)
                val key = "${EntrySource.IDIOM.key}:$id"
                map[key] = DictionaryEntrySummary(
                    id = id,
                    headword = row.getString(1),
                    entryType = row.getString(2),
                    meaningEn = row.getString(3),
                    meaningBn = row.getString(4),
                    firstLetter = row.getString(5),
                    isBookmarked = bookmarkedKeys.contains(key),
                    source = EntrySource.IDIOM,
                    isFavorite = favoriteKeys.contains(key),
                )
            }
        }

        if (prepIds.isNotEmpty()) {
            prepositionHelper.getSession()?.let { pdb ->
                val placeholders = prepIds.joinToString(",") { "?" }
                pdb.queryList(
                    """
                    SELECT id, expression, prep_type, meaning_en, meaning_bn, first_letter
                    FROM prepositions
                    WHERE id IN ($placeholders)
                    """.trimIndent(),
                    prepIds.map { it.toString() },
                ) { row ->
                    val id = row.getInt(0)
                    val key = "${EntrySource.PREPOSITION.key}:$id"
                    map[key] = DictionaryEntrySummary(
                        id = id,
                        headword = row.getString(1),
                        entryType = row.getString(2),
                        meaningEn = row.getString(3),
                        meaningBn = row.getString(4),
                        firstLetter = row.getString(5),
                        isBookmarked = bookmarkedKeys.contains(key),
                        source = EntrySource.PREPOSITION,
                        isFavorite = favoriteKeys.contains(key),
                    )
                }
            }
        }

        return orderedRefs.mapNotNull { map[it.uniqueKey] }
    }

    private fun formatWordDisplay(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.length <= 1) return trimmed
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

    private data class PrepositionBase(
        val id: Int,
        val expression: String,
        val prepType: String,
        val meaningEn: String,
        val meaningBn: String,
        val reviewStatus: String,
    )
}
