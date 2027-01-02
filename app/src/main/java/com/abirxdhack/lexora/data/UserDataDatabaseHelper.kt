package com.abirxdhack.lexora.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Separate user-data SQLite database for bookmarks, favorites, viewed entry history,
 * and recent search queries. Kept isolated from `dictionary.db`, `lexora.db`, and
 * `prepositions.db` so dictionary updates preserve all user progress.
 *
 * Schema v3 adds `source` ('word' | 'idiom' | 'preposition') to composite primary keys.
 * Schema v4 adds the `favorites` table non-destructively.
 */
class UserDataDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    companion object {
        private const val DB_NAME = "lexora_user.db"
        private const val DB_VERSION = 4
        private const val TABLE_BOOKMARKS = "bookmarks"
        private const val TABLE_FAVORITES = "favorites"
        private const val TABLE_HISTORY = "history"
        private const val TABLE_SEARCH_HISTORY = "search_history"
        private const val MAX_HISTORY_ROWS = 80
        private const val MAX_SEARCH_HISTORY_ROWS = 20
    }

    override fun onCreate(db: SQLiteDatabase) {
        createBookmarksTableV3(db)
        createFavoritesTable(db)
        createHistoryTableV3(db)
        createSearchHistoryTable(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            createSearchHistoryTable(db)
        }
        if (oldVersion < 3) {
            migrateToV3WithSource(db)
        }
        if (oldVersion < 4) {
            createFavoritesTable(db)
        }
    }

    private fun createBookmarksTableV3(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_BOOKMARKS (
                source     TEXT NOT NULL DEFAULT 'idiom',
                entry_id   INTEGER NOT NULL,
                created_at INTEGER NOT NULL,
                PRIMARY KEY (source, entry_id)
            )
            """.trimIndent()
        )
    }

    private fun createFavoritesTable(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_FAVORITES (
                source     TEXT NOT NULL DEFAULT 'idiom',
                entry_id   INTEGER NOT NULL,
                created_at INTEGER NOT NULL,
                PRIMARY KEY (source, entry_id)
            )
            """.trimIndent()
        )
    }

    private fun createHistoryTableV3(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_HISTORY (
                source    TEXT NOT NULL DEFAULT 'idiom',
                entry_id  INTEGER NOT NULL,
                viewed_at INTEGER NOT NULL,
                PRIMARY KEY (source, entry_id)
            )
            """.trimIndent()
        )
    }

    private fun createSearchHistoryTable(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_SEARCH_HISTORY (
                query       TEXT PRIMARY KEY,
                searched_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    private fun migrateToV3WithSource(db: SQLiteDatabase) {
        db.execSQL("ALTER TABLE $TABLE_BOOKMARKS RENAME TO bookmarks_v2")
        createBookmarksTableV3(db)
        db.execSQL(
            """
            INSERT OR IGNORE INTO $TABLE_BOOKMARKS (source, entry_id, created_at)
            SELECT 'idiom', entry_id, created_at FROM bookmarks_v2
            """.trimIndent()
        )
        db.execSQL("DROP TABLE bookmarks_v2")

        db.execSQL("ALTER TABLE $TABLE_HISTORY RENAME TO history_v2")
        createHistoryTableV3(db)
        db.execSQL(
            """
            INSERT OR IGNORE INTO $TABLE_HISTORY (source, entry_id, viewed_at)
            SELECT 'idiom', entry_id, viewed_at FROM history_v2
            """.trimIndent()
        )
        db.execSQL("DROP TABLE history_v2")
    }

    fun getBookmarkRefsOrdered(): List<EntryRef> {
        val refs = mutableListOf<EntryRef>()
        readableDatabase.rawQuery(
            "SELECT source, entry_id FROM $TABLE_BOOKMARKS ORDER BY created_at DESC",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                refs.add(EntryRef(EntrySource.fromKey(c.getString(0)), c.getInt(1)))
            }
        }
        return refs
    }

    fun getBookmarkKeySet(): Set<String> = getBookmarkRefsOrdered().map { it.uniqueKey }.toHashSet()

    fun isBookmarked(source: EntrySource, entryId: Int): Boolean {
        readableDatabase.rawQuery(
            "SELECT 1 FROM $TABLE_BOOKMARKS WHERE source = ? AND entry_id = ? LIMIT 1",
            arrayOf(source.key, entryId.toString()),
        ).use { return it.moveToFirst() }
    }

    fun toggleBookmark(source: EntrySource, entryId: Int): Boolean {
        val db = writableDatabase
        return if (isBookmarked(source, entryId)) {
            db.delete(
                TABLE_BOOKMARKS,
                "source = ? AND entry_id = ?",
                arrayOf(source.key, entryId.toString()),
            )
            false
        } else {
            val values = ContentValues().apply {
                put("source", source.key)
                put("entry_id", entryId)
                put("created_at", System.currentTimeMillis())
            }
            db.insertWithOnConflict(TABLE_BOOKMARKS, null, values, SQLiteDatabase.CONFLICT_REPLACE)
            true
        }
    }

    fun clearBookmarks() {
        writableDatabase.delete(TABLE_BOOKMARKS, null, null)
    }

    fun getFavoriteRefsOrdered(): List<EntryRef> {
        val refs = mutableListOf<EntryRef>()
        readableDatabase.rawQuery(
            "SELECT source, entry_id FROM $TABLE_FAVORITES ORDER BY created_at DESC",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                refs.add(EntryRef(EntrySource.fromKey(c.getString(0)), c.getInt(1)))
            }
        }
        return refs
    }

    fun getFavoriteKeySet(): Set<String> = getFavoriteRefsOrdered().map { it.uniqueKey }.toHashSet()

    fun isFavorite(source: EntrySource, entryId: Int): Boolean {
        readableDatabase.rawQuery(
            "SELECT 1 FROM $TABLE_FAVORITES WHERE source = ? AND entry_id = ? LIMIT 1",
            arrayOf(source.key, entryId.toString()),
        ).use { return it.moveToFirst() }
    }

    fun toggleFavorite(source: EntrySource, entryId: Int): Boolean {
        val db = writableDatabase
        return if (isFavorite(source, entryId)) {
            db.delete(
                TABLE_FAVORITES,
                "source = ? AND entry_id = ?",
                arrayOf(source.key, entryId.toString()),
            )
            false
        } else {
            val values = ContentValues().apply {
                put("source", source.key)
                put("entry_id", entryId)
                put("created_at", System.currentTimeMillis())
            }
            db.insertWithOnConflict(TABLE_FAVORITES, null, values, SQLiteDatabase.CONFLICT_REPLACE)
            true
        }
    }

    fun clearFavorites() {
        writableDatabase.delete(TABLE_FAVORITES, null, null)
    }

    fun recordHistory(source: EntrySource, entryId: Int) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put("source", source.key)
            put("entry_id", entryId)
            put("viewed_at", System.currentTimeMillis())
        }
        db.insertWithOnConflict(TABLE_HISTORY, null, values, SQLiteDatabase.CONFLICT_REPLACE)
        db.execSQL(
            """
            DELETE FROM $TABLE_HISTORY
            WHERE (source || ':' || entry_id) NOT IN (
                SELECT (source || ':' || entry_id) FROM $TABLE_HISTORY
                ORDER BY viewed_at DESC
                LIMIT $MAX_HISTORY_ROWS
            )
            """.trimIndent()
        )
    }

    fun getHistoryEntries(limit: Int = 80): List<Pair<EntryRef, Long>> {
        val result = mutableListOf<Pair<EntryRef, Long>>()
        readableDatabase.rawQuery(
            "SELECT source, entry_id, viewed_at FROM $TABLE_HISTORY ORDER BY viewed_at DESC LIMIT ?",
            arrayOf(limit.toString()),
        ).use { c ->
            while (c.moveToNext()) {
                result.add(EntryRef(EntrySource.fromKey(c.getString(0)), c.getInt(1)) to c.getLong(2))
            }
        }
        return result
    }

    fun getHistoryCount(): Int {
        readableDatabase.rawQuery("SELECT COUNT(*) FROM $TABLE_HISTORY", null).use { c ->
            return if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    fun clearHistory() {
        writableDatabase.delete(TABLE_HISTORY, null, null)
    }

    fun recordSearchQuery(rawQuery: String) {
        val cleaned = rawQuery.trim()
        if (cleaned.length < 2) return
        val db = writableDatabase
        val values = ContentValues().apply {
            put("query", cleaned)
            put("searched_at", System.currentTimeMillis())
        }
        db.insertWithOnConflict(TABLE_SEARCH_HISTORY, null, values, SQLiteDatabase.CONFLICT_REPLACE)
        db.execSQL(
            """
            DELETE FROM $TABLE_SEARCH_HISTORY
            WHERE query NOT IN (
                SELECT query FROM $TABLE_SEARCH_HISTORY
                ORDER BY searched_at DESC
                LIMIT $MAX_SEARCH_HISTORY_ROWS
            )
            """.trimIndent()
        )
    }

    fun getRecentSearchQueries(limit: Int = 10): List<String> {
        val list = mutableListOf<String>()
        readableDatabase.rawQuery(
            "SELECT query FROM $TABLE_SEARCH_HISTORY ORDER BY searched_at DESC LIMIT ?",
            arrayOf(limit.toString()),
        ).use { c ->
            while (c.moveToNext()) list.add(c.getString(0))
        }
        return list
    }

    fun deleteSearchQuery(query: String) {
        writableDatabase.delete(TABLE_SEARCH_HISTORY, "query = ?", arrayOf(query))
    }

    fun clearSearchHistory() {
        writableDatabase.delete(TABLE_SEARCH_HISTORY, null, null)
    }
}
