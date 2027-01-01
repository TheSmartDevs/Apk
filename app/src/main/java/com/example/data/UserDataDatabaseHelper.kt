package com.example.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Separate user-data SQLite database for bookmarks and viewing history.
 * Kept isolated from `lexora.db` so dictionary updates preserve user progress.
 */
class UserDataDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    companion object {
        private const val DB_NAME = "lexora_user.db"
        private const val DB_VERSION = 1
        private const val TABLE_BOOKMARKS = "bookmarks"
        private const val TABLE_HISTORY = "history"
        private const val MAX_HISTORY_ROWS = 60
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_BOOKMARKS (
                entry_id   INTEGER PRIMARY KEY,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_HISTORY (
                entry_id  INTEGER PRIMARY KEY,
                viewed_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Future migrations preserve user data safely
    }

    fun getBookmarkIdsOrdered(): List<Int> {
        val ids = mutableListOf<Int>()
        readableDatabase.rawQuery(
            "SELECT entry_id FROM $TABLE_BOOKMARKS ORDER BY created_at DESC",
            null,
        ).use { c ->
            while (c.moveToNext()) ids.add(c.getInt(0))
        }
        return ids
    }

    fun getBookmarkIdSet(): Set<Int> = getBookmarkIdsOrdered().toHashSet()

    fun isBookmarked(entryId: Int): Boolean {
        readableDatabase.rawQuery(
            "SELECT 1 FROM $TABLE_BOOKMARKS WHERE entry_id = ? LIMIT 1",
            arrayOf(entryId.toString()),
        ).use { return it.moveToFirst() }
    }

    fun toggleBookmark(entryId: Int): Boolean {
        val db = writableDatabase
        return if (isBookmarked(entryId)) {
            db.delete(TABLE_BOOKMARKS, "entry_id = ?", arrayOf(entryId.toString()))
            false
        } else {
            val values = ContentValues().apply {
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

    fun recordHistory(entryId: Int) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put("entry_id", entryId)
            put("viewed_at", System.currentTimeMillis())
        }
        db.insertWithOnConflict(TABLE_HISTORY, null, values, SQLiteDatabase.CONFLICT_REPLACE)
        db.execSQL(
            """
            DELETE FROM $TABLE_HISTORY
            WHERE entry_id NOT IN (
                SELECT entry_id FROM $TABLE_HISTORY
                ORDER BY viewed_at DESC
                LIMIT $MAX_HISTORY_ROWS
            )
            """.trimIndent()
        )
    }

    fun getHistoryEntries(limit: Int = 20): List<Pair<Int, Long>> {
        val result = mutableListOf<Pair<Int, Long>>()
        readableDatabase.rawQuery(
            "SELECT entry_id, viewed_at FROM $TABLE_HISTORY ORDER BY viewed_at DESC LIMIT ?",
            arrayOf(limit.toString()),
        ).use { c ->
            while (c.moveToNext()) result.add(c.getInt(0) to c.getLong(1))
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
}
