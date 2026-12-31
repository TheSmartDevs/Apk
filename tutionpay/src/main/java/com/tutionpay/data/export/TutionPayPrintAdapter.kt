package com.tutionpay.data.export

import android.content.Context
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import java.io.FileOutputStream

/**
 * Opens Android's native Print / Save as PDF dialog using a generated PdfDocument file.
 * Handles save, print, and user cancellation gracefully without hardcoding export directories.
 */
object TutionPayPrintHelper {

    fun openPrintDialog(
        context: Context,
        jobName: String,
        pdfGenerator: (outputStream: FileOutputStream) -> Unit,
        onError: (String) -> Unit
    ) {
        val printManager = context.getSystemService(PrintManager::class.java)
        if (printManager == null) {
            onError("Print service is unavailable on this device.")
            return
        }
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    return
                }
                runCatching {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        pdfGenerator(out)
                        out.flush()
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }.onFailure { err ->
                    onError(err.localizedMessage ?: "Failed to generate PDF.")
                    callback.onWriteFailed(err.localizedMessage)
                }
            }
        }

        val attrs = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
            .build()

        printManager.print(jobName, adapter, attrs)
    }

    fun writeDocumentSafely(doc: PdfDocument, out: FileOutputStream) {
        try {
            doc.writeTo(out)
        } finally {
            doc.close()
        }
    }
}
