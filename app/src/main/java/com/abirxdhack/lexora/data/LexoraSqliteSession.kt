package com.abirxdhack.lexora.data

import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteException
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.driver.bundled.SQLITE_OPEN_READONLY

/**
 * Thread-safe read-only SQLite query bridge backed by [BundledSQLiteDriver]
 * (SQLite 3.46+ with FTS5 Unicode `M*` category support for Bengali vowel marks).
 *
 * Falls back to the Android framework [SQLiteDatabase] only if the bundled native
 * JNI library cannot load on the host JVM.
 */
class LexoraSqliteSession private constructor(
    private val bundledConnection: SQLiteConnection?,
    private val platformDatabase: SQLiteDatabase?,
    val usingBundledDriver: Boolean,
) {

    private val queryLock = Any()

    @Volatile
    private var closed = false

    val isOpen: Boolean
        get() = !closed && (
            (bundledConnection != null) ||
                (platformDatabase?.isOpen == true)
            )

    fun <T> queryList(
        sql: String,
        args: List<String> = emptyList(),
        mapper: (LexoraRow) -> T,
    ): List<T> = synchronized(queryLock) {
        if (closed) throw IllegalStateException("SQLite session is already closed")
        val conn = bundledConnection
        if (conn != null) {
            val results = mutableListOf<T>()
            try {
                val stmt: SQLiteStatement = conn.prepare(sql)
                try {
                    args.forEachIndexed { index, value ->
                        stmt.bindText(index + 1, value)
                    }
                    val row = BundledLexoraRow(stmt)
                    while (stmt.step()) {
                        results.add(mapper(row))
                    }
                } finally {
                    stmt.close()
                }
            } catch (e: SQLiteException) {
                throw LexoraSqlException(e.message ?: "Bundled SQLite query error", e)
            }
            return@synchronized results
        }

        val db = platformDatabase ?: return@synchronized emptyList()
        val results = mutableListOf<T>()
        try {
            db.rawQuery(sql, args.toTypedArray()).use { cursor ->
                val row = PlatformLexoraRow(cursor)
                while (cursor.moveToNext()) {
                    results.add(mapper(row))
                }
            }
        } catch (e: android.database.sqlite.SQLiteException) {
            throw LexoraSqlException(e.message ?: "Platform SQLite query error", e)
        }
        results
    }

    fun <T> queryFirstOrNull(
        sql: String,
        args: List<String> = emptyList(),
        mapper: (LexoraRow) -> T,
    ): T? = synchronized(queryLock) {
        if (closed) throw IllegalStateException("SQLite session is already closed")
        val conn = bundledConnection
        if (conn != null) {
            try {
                val stmt: SQLiteStatement = conn.prepare(sql)
                try {
                    args.forEachIndexed { index, value ->
                        stmt.bindText(index + 1, value)
                    }
                    return@synchronized if (stmt.step()) {
                        mapper(BundledLexoraRow(stmt))
                    } else {
                        null
                    }
                } finally {
                    stmt.close()
                }
            } catch (e: SQLiteException) {
                throw LexoraSqlException(e.message ?: "Bundled SQLite query error", e)
            }
        }

        val db = platformDatabase ?: return@synchronized null
        try {
            db.rawQuery(sql, args.toTypedArray()).use { cursor ->
                return@synchronized if (cursor.moveToFirst()) {
                    mapper(PlatformLexoraRow(cursor))
                } else {
                    null
                }
            }
        } catch (e: android.database.sqlite.SQLiteException) {
            throw LexoraSqlException(e.message ?: "Platform SQLite query error", e)
        }
    }

    fun queryInt(
        sql: String,
        args: List<String> = emptyList(),
        defaultValue: Int = 0,
    ): Int = queryFirstOrNull(sql, args) { row -> row.getInt(0) } ?: defaultValue

    fun close() {
        synchronized(queryLock) {
            if (closed) return
            closed = true
            runCatching { bundledConnection?.close() }
            runCatching { platformDatabase?.close() }
        }
    }

    interface LexoraRow {
        fun getInt(index: Int): Int
        fun getIntOrNull(index: Int): Int?
        fun getString(index: Int): String
        fun getStringOrNull(index: Int): String?
    }

    private class BundledLexoraRow(private val stmt: SQLiteStatement) : LexoraRow {
        override fun getInt(index: Int): Int = if (stmt.isNull(index)) 0 else stmt.getInt(index)

        override fun getIntOrNull(index: Int): Int? = if (stmt.isNull(index)) null else stmt.getInt(index)

        override fun getString(index: Int): String = if (stmt.isNull(index)) "" else stmt.getText(index)

        override fun getStringOrNull(index: Int): String? = if (stmt.isNull(index)) null else stmt.getText(index)
    }

    private class PlatformLexoraRow(private val cursor: android.database.Cursor) : LexoraRow {
        override fun getInt(index: Int): Int = if (cursor.isNull(index)) 0 else cursor.getInt(index)

        override fun getIntOrNull(index: Int): Int? = if (cursor.isNull(index)) null else cursor.getInt(index)

        override fun getString(index: Int): String = if (cursor.isNull(index)) "" else cursor.getString(index)

        override fun getStringOrNull(index: Int): String? = if (cursor.isNull(index)) null else cursor.getString(index)
    }

    class LexoraSqlException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)

    companion object {
        @Volatile
        private var bundledUnavailable = false

        fun openReadOnly(dbPath: String): LexoraSqliteSession {
            if (!bundledUnavailable) {
                try {
                    val driver = BundledSQLiteDriver()
                    val connection = driver.open(dbPath, SQLITE_OPEN_READONLY)
                    return LexoraSqliteSession(
                        bundledConnection = connection,
                        platformDatabase = null,
                        usingBundledDriver = true,
                    )
                } catch (_: LinkageError) {
                    // JVM unit tests (Robolectric) may lack desktop sqliteJni native libs,
                    // throwing UnsatisfiedLinkError / ExceptionInInitializerError / NoClassDefFoundError.
                    bundledUnavailable = true
                }
            }
            val platformDb = SQLiteDatabase.openDatabase(
                dbPath,
                null,
                SQLiteDatabase.OPEN_READONLY,
            )
            return LexoraSqliteSession(
                bundledConnection = null,
                platformDatabase = platformDb,
                usingBundledDriver = false,
            )
        }
    }
}
