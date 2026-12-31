package com.example.data.export

import android.content.Context
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Streams a generated A4 vector PDF directly into Android's native Print Framework.
 * Users get native live print preview, "Save as PDF" (with user-chosen destination),
 * physical printer selection, page range, and copies — zero silent writes to arbitrary folders.
 */
class TutorPayPrintAdapter(
    private val pdfFile: File,
    private val documentName: String,
    private val totalPages: Int
) : PrintDocumentAdapter() {

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes?,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback?,
        extras: Bundle?
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback?.onLayoutCancelled()
            return
        }
        val info = PrintDocumentInfo.Builder(documentName)
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(totalPages.coerceAtLeast(1))
            .build()
        callback?.onLayoutFinished(info, true)
    }

    override fun onWrite(
        pages: Array<out PageRange>?,
        destination: ParcelFileDescriptor?,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback?
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback?.onWriteCancelled()
            return
        }
        if (destination == null || !pdfFile.exists()) {
            callback?.onWriteFailed("PDF file is unavailable for printing.")
            return
        }
        try {
            FileInputStream(pdfFile).use { input ->
                FileOutputStream(destination.fileDescriptor).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        if (cancellationSignal?.isCanceled == true) {
                            callback?.onWriteCancelled()
                            return
                        }
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            }
            callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (t: Throwable) {
            callback?.onWriteFailed(t.message ?: "Failed to stream PDF to print manager.")
        }
    }
}

/**
 * Launches Android's native Print UI pre-configured for borderless A4 portrait color output.
 * Requires an Activity-backed [context].
 */
fun launchNativePdfPrint(
    context: Context,
    pdfFile: File,
    jobName: String,
    pageCount: Int
): Result<Unit> = runCatching {
    val printManager = context.getSystemService(PrintManager::class.java)
        ?: error("Print service is unavailable on this device.")
    val attributes = PrintAttributes.Builder()
        .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
        .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
        .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
        .build()
    printManager.print(
        jobName,
        TutorPayPrintAdapter(pdfFile = pdfFile, documentName = pdfFile.name, totalPages = pageCount),
        attributes
    )
}
