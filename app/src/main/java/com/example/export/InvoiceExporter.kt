package com.example.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.AppSettings
import com.example.data.Invoice
import com.example.data.PrintPaperSize
import com.example.data.formatAmount
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Handles offline PNG export, multi-page A4/A5 PDF generation, Android PrintManager,
 * MediaStore gallery/downloads saving (zero storage permission), and WhatsApp/system sharing.
 */
object InvoiceExporter {

    private fun shareDir(context: Context): File =
        File(context.cacheDir, "invoices").apply { mkdirs() }

    private fun safeFileName(invoice: Invoice): String {
        val cleanNum = invoice.invoiceNumber.replace(Regex("[^a-zA-Z0-9_-]"), "").ifBlank { "invoice" }
        return "Fayez_Invoice_${cleanNum}_${System.currentTimeMillis()}"
    }

    suspend fun createPdfFile(
        context: Context,
        invoice: Invoice,
        settings: AppSettings,
        paperSize: PrintPaperSize
    ): File = withContext(Dispatchers.IO) {
        val totalPages = invoice.pageCount(settings.rowsPerHalf)
        val doc = PdfDocument()
        try {
            for (pageIndex in 0 until totalPages) {
                val info = PdfDocument.PageInfo.Builder(
                    paperSize.widthPt,
                    paperSize.heightPt,
                    pageIndex + 1
                ).create()
                val page = doc.startPage(info)
                InvoiceBitmapRenderer.drawInvoicePage(
                    context = context,
                    canvas = page.canvas,
                    width = paperSize.widthPt.toFloat(),
                    height = paperSize.heightPt.toFloat(),
                    invoice = invoice,
                    pageIndex = pageIndex,
                    totalPages = totalPages,
                    settings = settings
                )
                doc.finishPage(page)
            }
            val file = File(shareDir(context), "${safeFileName(invoice)}.pdf")
            FileOutputStream(file).use { doc.writeTo(it) }
            file
        } finally {
            doc.close()
        }
    }

    suspend fun savePdfToDownloads(
        context: Context,
        invoice: Invoice,
        settings: AppSettings,
        paperSize: PrintPaperSize
    ): Pair<File, String> = withContext(Dispatchers.IO) {
        val tempFile = createPdfFile(context, invoice, settings, paperSize)
        val displayName = "فاتورة_${invoice.invoiceNumber.ifBlank { "بيع" }}_${paperSize.labelAr}.pdf"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/FayezInvoices")
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    tempFile.inputStream().use { it.copyTo(out) }
                }
                return@withContext tempFile to "تم حفظ PDF في التنزيلات/FayezInvoices"
            }
        }
        tempFile to "تم تجهيز ملف PDF بنجاح"
    }

    suspend fun createPngFile(
        context: Context,
        invoice: Invoice,
        pageIndex: Int,
        settings: AppSettings
    ): File = withContext(Dispatchers.IO) {
        val totalPages = invoice.pageCount(settings.rowsPerHalf)
        val bitmap = InvoiceBitmapRenderer.renderPageBitmap(
            context = context,
            invoice = invoice,
            pageIndex = pageIndex,
            totalPages = totalPages,
            settings = settings,
            widthPx = 1240,
            heightPx = 1754
        )
        try {
            val file = File(shareDir(context), "${safeFileName(invoice)}_p${pageIndex + 1}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            file
        } finally {
            bitmap.recycle()
        }
    }

    suspend fun savePngToGallery(
        context: Context,
        invoice: Invoice,
        pageIndex: Int,
        settings: AppSettings
    ): Pair<File, String> = withContext(Dispatchers.IO) {
        val tempFile = createPngFile(context, invoice, pageIndex, settings)
        val displayName = "فاتورة_${invoice.invoiceNumber.ifBlank { "بيع" }}_ص${pageIndex + 1}.png"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/FayezInvoices")
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    tempFile.inputStream().use { it.copyTo(out) }
                }
                return@withContext tempFile to "تم حفظ الصورة في المعرض/FayezInvoices"
            }
        }
        tempFile to "تم تجهيز الصورة بنجاح"
    }

    suspend fun saveAllPagesPngToGallery(
        context: Context,
        invoice: Invoice,
        settings: AppSettings
    ): Pair<List<File>, String> = withContext(Dispatchers.IO) {
        val totalPages = invoice.pageCount(settings.rowsPerHalf)
        val savedFiles = mutableListOf<File>()
        var savedToMediaStore = 0
        for (p in 0 until totalPages) {
            val tempFile = createPngFile(context, invoice, p, settings)
            savedFiles.add(tempFile)
            val displayName = if (totalPages == 1) {
                "فاتورة_${invoice.invoiceNumber.ifBlank { "بيع" }}.png"
            } else {
                "فاتورة_${invoice.invoiceNumber.ifBlank { "بيع" }}_ص${p + 1}.png"
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/FayezInvoices")
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        tempFile.inputStream().use { it.copyTo(out) }
                    }
                    savedToMediaStore++
                }
            }
        }
        val msg = when {
            savedToMediaStore > 1 -> "تم حفظ جميع الصفحات ($savedToMediaStore صور) في المعرض/FayezInvoices"
            savedToMediaStore == 1 -> "تم حفظ الصورة في المعرض/FayezInvoices"
            else -> "تم تجهيز الصور بنجاح"
        }
        savedFiles to msg
    }

    fun uriForFile(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    fun shareFile(
        context: Context,
        file: File,
        mimeType: String,
        caption: String,
        preferWhatsApp: Boolean = false
    ) {
        val uri = uriForFile(context, file)
        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            if (caption.isNotBlank()) putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        if (preferWhatsApp) {
            val pm = context.packageManager
            val waPackages = listOf("com.whatsapp", "com.whatsapp.w4b")
            for (pkg in waPackages) {
                val targeted = Intent(baseIntent).setPackage(pkg)
                if (targeted.resolveActivity(pm) != null) {
                    context.startActivity(targeted)
                    return
                }
            }
        }
        context.startActivity(Intent.createChooser(baseIntent, "مشاركة الفاتورة"))
    }

    fun shareMultipleFiles(
        context: Context,
        files: List<File>,
        mimeType: String,
        caption: String,
        preferWhatsApp: Boolean = false
    ) {
        if (files.isEmpty()) return
        if (files.size == 1) {
            shareFile(context, files.first(), mimeType, caption, preferWhatsApp)
            return
        }
        val uris = ArrayList<Uri>(files.map { uriForFile(context, it) })
        val baseIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = mimeType
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            if (caption.isNotBlank()) putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        if (preferWhatsApp) {
            val pm = context.packageManager
            val waPackages = listOf("com.whatsapp", "com.whatsapp.w4b")
            for (pkg in waPackages) {
                val targeted = Intent(baseIntent).setPackage(pkg)
                if (targeted.resolveActivity(pm) != null) {
                    context.startActivity(targeted)
                    return
                }
            }
        }
        context.startActivity(Intent.createChooser(baseIntent, "مشاركة صفحات الفاتورة"))
    }

    fun buildCaption(invoice: Invoice, settings: AppSettings): String {
        val grand = formatAmount(invoice.grandTotal(settings.roundingMode), settings.roundingMode, settings.useArabicDigits)
        val parts = mutableListOf<String>()
        parts.add("${settings.shopNameAr} - ${settings.bannerTitle} رقم ${invoice.invoiceNumber}")
        if (invoice.customerName.isNotBlank()) parts.add("العميل: ${invoice.customerName}")
        parts.add("التاريخ: ${invoice.date}")
        if (invoice.lines.any { it.lineTotal(settings.roundingMode) != null }) {
            parts.add("الإجمالي: $grand ${settings.currencySymbol}".trim())
        }
        return parts.joinToString("\n")
    }

    fun printInvoice(
        context: Context,
        invoice: Invoice,
        settings: AppSettings,
        paperSize: PrintPaperSize
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "فاتورة_${invoice.invoiceNumber.ifBlank { "بيع" }}"
        val mediaSize = if (paperSize == PrintPaperSize.A5) {
            PrintAttributes.MediaSize.ISO_A5
        } else {
            PrintAttributes.MediaSize.ISO_A4
        }
        val attrs = PrintAttributes.Builder()
            .setMediaSize(mediaSize)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()

        printManager.print(jobName, object : PrintDocumentAdapter() {
            private var totalPages = 1

            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                totalPages = invoice.pageCount(settings.rowsPerHalf)
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(totalPages)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val doc = PdfDocument()
                try {
                    for (i in 0 until totalPages) {
                        if (cancellationSignal?.isCanceled == true) {
                            callback.onWriteCancelled()
                            return
                        }
                        val info = PdfDocument.PageInfo.Builder(
                            paperSize.widthPt,
                            paperSize.heightPt,
                            i + 1
                        ).create()
                        val page = doc.startPage(info)
                        InvoiceBitmapRenderer.drawInvoicePage(
                            context = context,
                            canvas = page.canvas,
                            width = paperSize.widthPt.toFloat(),
                            height = paperSize.heightPt.toFloat(),
                            invoice = invoice,
                            pageIndex = i,
                            totalPages = totalPages,
                            settings = settings
                        )
                        doc.finishPage(page)
                    }
                    FileOutputStream(destination.fileDescriptor).use { doc.writeTo(it) }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                } finally {
                    doc.close()
                }
            }
        }, attrs)
    }
}
