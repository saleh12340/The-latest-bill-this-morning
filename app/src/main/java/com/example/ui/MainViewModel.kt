package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.AppSettings
import com.example.data.CatalogItemSuggestion
import com.example.data.CustomerSuggestion
import com.example.data.Invoice
import com.example.data.InvoiceLine
import com.example.data.InvoiceRepository
import com.example.data.PaymentType
import com.example.data.PrintPaperSize
import com.example.data.createEmptyLines
import com.example.data.formatInvoiceNumber
import com.example.data.todayFormatted
import com.example.export.InvoiceExporter
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppDestination {
    EDITOR,
    PREVIEW,
    ARCHIVE,
    SETTINGS
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = InvoiceRepository(
        context = application.applicationContext,
        db = AppDatabase.getInstance(application.applicationContext)
    )

    val settings: StateFlow<AppSettings> = repository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppSettings()
    )

    val savedInvoices: StateFlow<List<Invoice>> = repository.allInvoices.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val customers: StateFlow<List<CustomerSuggestion>> = repository.allCustomers.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val catalogItems: StateFlow<List<CatalogItemSuggestion>> = repository.allCatalogItems.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _currentInvoice = MutableStateFlow(
        Invoice(
            id = 0L,
            invoiceNumber = "0316",
            date = todayFormatted(),
            customerName = "",
            paymentType = PaymentType.CASH,
            lines = createEmptyLines(42)
        )
    )
    val currentInvoice: StateFlow<Invoice> = _currentInvoice.asStateFlow()

    private val _currentDestination = MutableStateFlow(AppDestination.EDITOR)
    val currentDestination: StateFlow<AppDestination> = _currentDestination.asStateFlow()

    private val _currentPageIndex = MutableStateFlow(0)
    val currentPageIndex: StateFlow<Int> = _currentPageIndex.asStateFlow()

    private val _activeLineIndex = MutableStateFlow<Int?>(null)
    val activeLineIndex: StateFlow<Int?> = _activeLineIndex.asStateFlow()

    private val _zoomScale = MutableStateFlow(1f)
    val zoomScale: StateFlow<Float> = _zoomScale.asStateFlow()

    private val _selectedPaperSize = MutableStateFlow(PrintPaperSize.A4)
    val selectedPaperSize: StateFlow<PrintPaperSize> = _selectedPaperSize.asStateFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.seedInitialItemsIfEmpty()
            val s = repository.getSettingsOnce()
            val perPage = s.rowsPerHalf * 2
            _currentInvoice.update {
                it.copy(
                    invoiceNumber = formatInvoiceNumber(s.nextInvoiceNumber, s.numberPaddingDigits),
                    date = todayFormatted(),
                    lines = createEmptyLines(perPage)
                )
            }
        }
    }

    fun navigateTo(destination: AppDestination) {
        _currentDestination.value = destination
        if (destination != AppDestination.EDITOR) {
            _activeLineIndex.value = null
        }
    }

    fun selectPage(index: Int) {
        val total = _currentInvoice.value.pageCount(settings.value.rowsPerHalf)
        _currentPageIndex.value = index.coerceIn(0, (total - 1).coerceAtLeast(0))
    }

    fun addNewPage() {
        val perPage = settings.value.rowsPerHalf.coerceIn(10, 30) * 2
        val currentPages = _currentInvoice.value.pageCount(settings.value.rowsPerHalf)
        val targetSize = (currentPages + 1) * perPage
        _currentInvoice.update { inv ->
            val grown = inv.lines.toMutableList()
            while (grown.size < targetSize) grown.add(InvoiceLine())
            inv.copy(lines = grown)
        }
        _currentPageIndex.value = currentPages
        emitMessage("تمت إضافة صفحة جديدة (${currentPages + 1})")
    }

    fun setZoom(scale: Float) {
        _zoomScale.value = scale.coerceIn(0.65f, 2.5f)
    }

    fun setPaperSize(size: PrintPaperSize) {
        _selectedPaperSize.value = size
    }

    fun selectLine(index: Int?) {
        _activeLineIndex.value = index
    }

    fun updateDate(date: String) {
        _currentInvoice.update { it.copy(date = date) }
    }

    fun updateInvoiceNumber(number: String) {
        _currentInvoice.update { it.copy(invoiceNumber = number) }
    }

    fun updateCustomerName(name: String) {
        _currentInvoice.update { it.copy(customerName = name) }
    }

    fun updatePaymentType(type: PaymentType) {
        _currentInvoice.update { it.copy(paymentType = type) }
    }

    fun updateLine(index: Int, qty: String?, description: String?, price: String?) {
        val perPage = settings.value.rowsPerHalf.coerceIn(10, 30) * 2
        _currentInvoice.update { inv ->
            val mutable = inv.lines.toMutableList()
            while (mutable.size <= index) mutable.add(InvoiceLine())
            // Keep full page multiple so grid remains tidy
            val pageAligned = ((mutable.size - 1) / perPage + 1) * perPage
            while (mutable.size < pageAligned) mutable.add(InvoiceLine())
            val old = mutable[index]
            mutable[index] = old.copy(
                qty = qty ?: old.qty,
                description = description ?: old.description,
                price = price ?: old.price
            )
            inv.copy(lines = mutable)
        }
    }

    fun toggleLineReceived(index: Int) {
        val perPage = settings.value.rowsPerHalf.coerceIn(10, 30) * 2
        _currentInvoice.update { inv ->
            val mutable = inv.lines.toMutableList()
            while (mutable.size <= index) mutable.add(InvoiceLine())
            val pageAligned = ((mutable.size - 1) / perPage + 1) * perPage
            while (mutable.size < pageAligned) mutable.add(InvoiceLine())
            val old = mutable[index]
            mutable[index] = old.copy(isReceivedInWarehouse = !old.isReceivedInWarehouse)
            inv.copy(lines = mutable)
        }
    }

    fun markAllLinesReceived(received: Boolean) {
        _currentInvoice.update { inv ->
            inv.copy(
                lines = inv.lines.map { line ->
                    if (line.isBlank) line else line.copy(isReceivedInWarehouse = received)
                }
            )
        }
        emitMessage(
            if (received) "تم تعليم جميع الأصناف كمنزّلة للمخزن"
            else "تم إلغاء علامات المخزن"
        )
    }

    /**
     * Automatically advances to the next row, seamlessly moving from the bottom
     * of the Right Half into the top of the Left Half, and adding Page 2 when full!
     */
    fun advanceFromLine(index: Int) {
        val rowsPerHalf = settings.value.rowsPerHalf.coerceIn(10, 30)
        val perPage = rowsPerHalf * 2
        val nextIndex = index + 1
        val currentTotal = _currentInvoice.value.lines.size
        if (nextIndex >= currentTotal) {
            addNewPage()
        } else {
            val targetPage = nextIndex / perPage
            if (targetPage != _currentPageIndex.value) {
                _currentPageIndex.value = targetPage
            }
        }
        _activeLineIndex.value = nextIndex
    }

    fun insertRowAboveActive() {
        val idx = _activeLineIndex.value ?: return
        val perPage = settings.value.rowsPerHalf.coerceIn(10, 30) * 2
        _currentInvoice.update { inv ->
            val mutable = inv.lines.toMutableList()
            val safeIdx = idx.coerceIn(0, mutable.size)
            mutable.add(safeIdx, InvoiceLine())
            // Trim trailing blanks past page boundary if any
            while (mutable.size > perPage && mutable.last().isBlank) {
                mutable.removeAt(mutable.lastIndex)
            }
            val aligned = ((mutable.size - 1) / perPage + 1) * perPage
            while (mutable.size < aligned) mutable.add(InvoiceLine())
            inv.copy(lines = mutable)
        }
        emitMessage("تم إدراج سطر جديد")
    }

    fun deleteActiveRow() {
        val idx = _activeLineIndex.value ?: return
        val perPage = settings.value.rowsPerHalf.coerceIn(10, 30) * 2
        _currentInvoice.update { inv ->
            val mutable = inv.lines.toMutableList()
            if (idx in mutable.indices) {
                mutable.removeAt(idx)
                while (mutable.size < perPage) mutable.add(InvoiceLine())
            }
            inv.copy(lines = mutable)
        }
        _activeLineIndex.value = idx.coerceAtMost(_currentInvoice.value.lines.lastIndex)
    }

    fun moveActiveRow(delta: Int) {
        val idx = _activeLineIndex.value ?: return
        val target = idx + delta
        if (target !in _currentInvoice.value.lines.indices) return
        _currentInvoice.update { inv ->
            val mutable = inv.lines.toMutableList()
            val temp = mutable[idx]
            mutable[idx] = mutable[target]
            mutable[target] = temp
            inv.copy(lines = mutable)
        }
        _activeLineIndex.value = target
        val perPage = settings.value.rowsPerHalf.coerceIn(10, 30) * 2
        _currentPageIndex.value = target / perPage
    }

    fun createNewInvoice() {
        viewModelScope.launch {
            val s = repository.getSettingsOnce()
            val perPage = s.rowsPerHalf.coerceIn(10, 30) * 2
            _currentInvoice.value = Invoice(
                id = 0L,
                invoiceNumber = formatInvoiceNumber(s.nextInvoiceNumber, s.numberPaddingDigits),
                date = todayFormatted(),
                customerName = "",
                paymentType = PaymentType.CASH,
                lines = createEmptyLines(perPage)
            )
            _currentPageIndex.value = 0
            _activeLineIndex.value = null
            _currentDestination.value = AppDestination.EDITOR
            emitMessage("تم إنشاء فاتورة جديدة رقم ${formatInvoiceNumber(s.nextInvoiceNumber, s.numberPaddingDigits)}")
        }
    }

    fun loadSampleInvoice() {
        val perPage = settings.value.rowsPerHalf.coerceIn(10, 30) * 2
        val sampleEntries = listOf(
            Triple("2", "بسكوت ولد", "1200"),
            Triple("2", "تمرية عائلي", "1500"),
            Triple("3", "بسكوت أبو مية", "100"),
            Triple("1", "دهنة الماس", "2500"),
            Triple("5", "فول", "450"),
            Triple("2", "بازاليا", "500"),
            Triple("1", "قمرية صغير علب", "800"),
            Triple("1", "طعمية كبير علب", "1100"),
            Triple("1", "حليب بيبي صغير", "950"),
            Triple("1", "أناناس", "1300"),
            Triple("1", "خوخ", "1200"),
            Triple("4", "راني منوع", "350"),
            Triple("1", "حليب موز صغير", "600"),
            Triple("1", "حليب موز كبير", "1000"),
            Triple("5", "حليب الأخضر", "400"),
            Triple("5", "سويس رول عدد 12", "750"),
            Triple("1", "حليب يمني", "1600"),
            Triple("3", "عصير أبو مية", "100"),
            Triple("10", "زبادي", "250"),
            Triple("5", "فاخر زجاج", "900")
        )
        val lines = MutableList(perPage) { i ->
            sampleEntries.getOrNull(i)?.let { (q, d, p) ->
                InvoiceLine(qty = q, description = d, price = p)
            } ?: InvoiceLine()
        }
        _currentInvoice.update {
            it.copy(
                customerName = "معيض الضبياني",
                paymentType = PaymentType.CASH,
                lines = lines
            )
        }
        _currentPageIndex.value = 0
        emitMessage("تم تحميل بيانات تجريبية لمعاينة التصميم")
    }

    fun saveCurrentInvoice(silent: Boolean = false) {
        viewModelScope.launch {
            val s = repository.getSettingsOnce()
            val savedId = repository.saveInvoice(_currentInvoice.value, s)
            _currentInvoice.update { it.copy(id = savedId, updatedAt = System.currentTimeMillis()) }
            if (!silent) emitMessage("تم حفظ الفاتورة رقم ${_currentInvoice.value.invoiceNumber}")
        }
    }

    fun openInvoiceFromArchive(invoiceId: Long, goToPreview: Boolean = false) {
        viewModelScope.launch {
            val perPage = settings.value.rowsPerHalf.coerceIn(10, 30) * 2
            val loaded = repository.getInvoiceById(invoiceId, perPage) ?: return@launch
            val pageAligned = ((loaded.lines.size.coerceAtLeast(1) - 1) / perPage + 1) * perPage
            val paddedLines = loaded.lines.toMutableList()
            while (paddedLines.size < pageAligned) paddedLines.add(InvoiceLine())
            _currentInvoice.value = loaded.copy(lines = paddedLines)
            _currentPageIndex.value = 0
            _activeLineIndex.value = null
            _currentDestination.value = if (goToPreview) AppDestination.PREVIEW else AppDestination.EDITOR
        }
    }

    fun duplicateInvoice(invoiceId: Long) {
        viewModelScope.launch {
            val s = repository.getSettingsOnce()
            val perPage = s.rowsPerHalf.coerceIn(10, 30) * 2
            val source = repository.getInvoiceById(invoiceId, perPage) ?: return@launch
            val nextNum = formatInvoiceNumber(s.nextInvoiceNumber, s.numberPaddingDigits)
            _currentInvoice.value = source.copy(
                id = 0L,
                invoiceNumber = nextNum,
                date = todayFormatted(),
                updatedAt = System.currentTimeMillis()
            )
            _currentPageIndex.value = 0
            _currentDestination.value = AppDestination.EDITOR
            emitMessage("تم نسخ الفاتورة برقم جديد $nextNum")
        }
    }

    fun deleteInvoice(invoiceId: Long) {
        viewModelScope.launch {
            repository.deleteInvoice(invoiceId)
            if (_currentInvoice.value.id == invoiceId) {
                createNewInvoice()
            } else {
                emitMessage("تم حذف الفاتورة")
            }
        }
    }

    fun saveCustomer(name: String, phone: String) {
        viewModelScope.launch {
            repository.saveCustomer(name, phone)
            emitMessage("تم حفظ العميل")
        }
    }

    fun deleteCustomer(id: Long) {
        viewModelScope.launch { repository.deleteCustomer(id) }
    }

    fun saveCatalogItem(name: String, defaultPrice: String) {
        viewModelScope.launch {
            repository.saveCatalogItem(name, defaultPrice)
            emitMessage("تم حفظ الصنف")
        }
    }

    fun deleteCatalogItem(id: Long) {
        viewModelScope.launch { repository.deleteCatalogItem(id) }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            val updated = transform(settings.value)
            repository.saveSettings(updated)
            // Keep active invoice line list padded to new page size
            val perPage = updated.rowsPerHalf.coerceIn(10, 30) * 2
            _currentInvoice.update { inv ->
                val list = inv.lines.toMutableList()
                val aligned = ((list.size.coerceAtLeast(1) - 1) / perPage + 1) * perPage
                while (list.size < aligned) list.add(InvoiceLine())
                inv.copy(lines = list)
            }
        }
    }

    fun resetSettingsToDefault() {
        viewModelScope.launch {
            val currentNext = settings.value.nextInvoiceNumber
            repository.saveSettings(AppSettings(nextInvoiceNumber = currentNext))
            emitMessage("تمت استعادة قالب فايز مثنى الأصلي")
        }
    }

    fun importCustomLogo(uri: Uri) {
        viewModelScope.launch {
            val path = repository.copyPickedImageToInternalStorage(uri, "logo")
            if (path != null) {
                updateSettings { it.copy(customLogoPath = path) }
                emitMessage("تم تحديث شعار المحل")
            } else {
                emitMessage("تعذر تحميل صورة الشعار")
            }
        }
    }

    fun importCustomBackground(uri: Uri) {
        viewModelScope.launch {
            val path = repository.copyPickedImageToInternalStorage(uri, "template_bg")
            if (path != null) {
                updateSettings { it.copy(customBackgroundPath = path) }
                emitMessage("تم تعيين خلفية القالب الجديدة")
            } else {
                emitMessage("تعذر تحميل صورة القالب")
            }
        }
    }

    // --- EXPORT & SHARING ACTIONS ---
    fun exportAndSavePdf(context: Context, paperSize: PrintPaperSize = _selectedPaperSize.value) {
        if (_isExporting.value) return
        viewModelScope.launch {
            _isExporting.value = true
            try {
                val (_, message) = InvoiceExporter.savePdfToDownloads(
                    context = context,
                    invoice = _currentInvoice.value,
                    settings = settings.value,
                    paperSize = paperSize
                )
                emitMessage(message)
            } catch (e: Exception) {
                emitMessage("حدث خطأ أثناء حفظ PDF: ${e.message ?: ""}")
            } finally {
                _isExporting.value = false
            }
        }
    }

    fun exportAndSavePng(context: Context) {
        if (_isExporting.value) return
        viewModelScope.launch {
            _isExporting.value = true
            try {
                val (_, message) = InvoiceExporter.saveAllPagesPngToGallery(
                    context = context,
                    invoice = _currentInvoice.value,
                    settings = settings.value
                )
                emitMessage(message)
            } catch (e: Exception) {
                emitMessage("حدث خطأ أثناء حفظ الصورة: ${e.message ?: ""}")
            } finally {
                _isExporting.value = false
            }
        }
    }

    fun shareInvoiceImage(context: Context, preferWhatsApp: Boolean) {
        if (_isExporting.value) return
        viewModelScope.launch {
            _isExporting.value = true
            try {
                val inv = _currentInvoice.value
                val s = settings.value
                val totalPages = inv.pageCount(s.rowsPerHalf)
                val files = (0 until totalPages).map { page ->
                    InvoiceExporter.createPngFile(
                        context = context,
                        invoice = inv,
                        pageIndex = page,
                        settings = s
                    )
                }
                val caption = InvoiceExporter.buildCaption(inv, s)
                InvoiceExporter.shareMultipleFiles(
                    context = context,
                    files = files,
                    mimeType = "image/png",
                    caption = caption,
                    preferWhatsApp = preferWhatsApp
                )
            } catch (e: Exception) {
                emitMessage("تعذرت مشاركة الصورة: ${e.message ?: ""}")
            } finally {
                _isExporting.value = false
            }
        }
    }

    fun shareInvoicePdf(context: Context, preferWhatsApp: Boolean, paperSize: PrintPaperSize = _selectedPaperSize.value) {
        if (_isExporting.value) return
        viewModelScope.launch {
            _isExporting.value = true
            try {
                val file = InvoiceExporter.createPdfFile(
                    context = context,
                    invoice = _currentInvoice.value,
                    settings = settings.value,
                    paperSize = paperSize
                )
                val caption = InvoiceExporter.buildCaption(_currentInvoice.value, settings.value)
                InvoiceExporter.shareFile(
                    context = context,
                    file = file,
                    mimeType = "application/pdf",
                    caption = caption,
                    preferWhatsApp = preferWhatsApp
                )
            } catch (e: Exception) {
                emitMessage("تعذرت مشاركة PDF: ${e.message ?: ""}")
            } finally {
                _isExporting.value = false
            }
        }
    }

    fun printCurrentInvoice(context: Context, paperSize: PrintPaperSize = _selectedPaperSize.value) {
        InvoiceExporter.printInvoice(
            context = context,
            invoice = _currentInvoice.value,
            settings = settings.value,
            paperSize = paperSize
        )
    }

    private fun emitMessage(msg: String) {
        _snackbarEvents.tryEmit(msg)
    }
}
