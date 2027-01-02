package com.abirxdhack.lexora.data

import android.database.sqlite.SQLiteFullException
import android.os.StatFs
import android.system.ErrnoException
import android.system.OsConstants
import java.io.File
import java.io.IOException

/**
 * Thrown when the device lacks enough free internal storage to unpack or write
 * Lexora's offline SQLite databases. Carries a plain, user-facing message.
 */
class InsufficientStorageException(
    message: String,
    cause: Throwable? = null,
) : IOException(message, cause)

internal object DatabaseStorageGuard {
    private const val SAFETY_MARGIN_BYTES = 32L * 1024L * 1024L // 32 MB headroom
    private const val BYTES_PER_MB = 1024L * 1024L

    fun ensureSpaceAvailable(
        targetDir: File?,
        requiredBytes: Long,
        databaseLabel: String,
        safetyMarginBytes: Long = SAFETY_MARGIN_BYTES,
        availableBytesProvider: (File) -> Long? = { dir ->
            val stat = StatFs(dir.absolutePath)
            if (stat.totalBytes > 0L) stat.availableBytes else null
        },
    ) {
        var checkDir: File? = targetDir
        while (checkDir != null && !checkDir.exists()) {
            checkDir = checkDir.parentFile
        }
        val existingDir = checkDir ?: return
        val totalNeeded = requiredBytes + safetyMarginBytes
        val available = runCatching { availableBytesProvider(existingDir) }.getOrNull() ?: return
        if (available < totalNeeded) {
            val neededMb = ((totalNeeded + BYTES_PER_MB - 1) / BYTES_PER_MB).coerceAtLeast(1L)
            val availableMb = (available / BYTES_PER_MB).coerceAtLeast(0L)
            throw InsufficientStorageException(
                "Not enough storage space to prepare $databaseLabel. " +
                    "Please free up at least ${neededMb} MB (currently ${availableMb} MB available) and reopen Lexora."
            )
        }
    }

    fun wrapIfStorageError(error: Throwable, databaseLabel: String): Throwable {
        if (error is InsufficientStorageException) return error
        if (isLowStorageThrowable(error)) {
            return InsufficientStorageException(
                "Not enough storage space to set up $databaseLabel. " +
                    "Please free up some device storage and reopen Lexora.",
                cause = error,
            )
        }
        return error
    }

    private fun isLowStorageThrowable(error: Throwable): Boolean {
        var current: Throwable? = error
        var depth = 0
        while (current != null && depth < 6) {
            if (current is InsufficientStorageException || current is SQLiteFullException) return true
            if (current is ErrnoException && current.errno == OsConstants.ENOSPC) return true
            val msg = current.message?.lowercase().orEmpty()
            if (
                msg.contains("no space left") ||
                msg.contains("enospc") ||
                msg.contains("disk is full") ||
                msg.contains("not enough space") ||
                msg.contains("database or disk is full")
            ) {
                return true
            }
            current = current.cause
            depth++
        }
        return false
    }
}
