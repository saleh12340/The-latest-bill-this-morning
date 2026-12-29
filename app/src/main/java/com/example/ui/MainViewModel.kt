package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActiveCell
import com.example.data.AppDatabase
import com.example.data.AppSettings
import com.example.data.CatalogItemSuggestion
import com.example.data.CellNavDirection
import com.example.data.CustomerSuggestion
import com.example.data.Invoice
import com.example.data.InvoiceCellField
import com.example.data.InvoiceLine
import com.example.data.InvoiceRepository
import com.example.data.PaymentType
import com.example.data.PosActiveCell
import com.example.data.PosCellField
import com.example.data.PosNavDirection
import com.example.data.PrintPaperSize
import com.example.data.computeNextCell
import com.example.data.computeNextPosCell
import com.example.data.clearHeaderAndFooterSettings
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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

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

    private val saveMutex = Mutex()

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
            lines = createEmptyLines(3)
        )
    )
    val currentInvoice: StateFlow<Invoice> = _currentInvoice.asStateFlow()

    private val _currentDestination = MutableStateFlow(AppDestination.EDITOR)
    val currentDestination: StateFlow<AppDestination> = _currentDestination.asStateFlow()

    private val _currentPageIndex = MutableStateFlow(0)
    val currentPageIndex: StateFlow<Int> = _currentPageIndex.asStateFlow()

    private val _activeLineIndex = MutableStateFlow<Int?>(null)
    val activeLineIndex: StateFlow<Int?> = _activeLineIndex.asStateFlow()

    private val _activeCell = MutableStateFlow<ActiveCell?>(null)
    val activeCell: StateFlow<ActiveCell?> = _activeCell.asStateFlow()

    private val _pendingFocusCell = MutableStateFlow<ActiveCell?>(null)
    val pendingFocusCell: StateFlow<ActiveCell?> = _pendingFocusCell.asStateFlow()

    private val _posActiveCell = MutableStateFlow<PosActiveCell?>(null)
    val posActiveCell: StateFlow<PosActiveCell?> = _posActiveCell.asStateFlow()

    private val _pendingPosFocus = MutableStateFlow<PosActiveCell?>(null)
    val pendingPosFocus: StateFlow<PosActiveCell?> = _pendingPosFocus.asStateFlow()

    private var lastDeletedRow: Pair<Int, InvoiceLine>? = null

    private val _lastDeletedRowAvailable = MutableStateFlow(false)
    val lastDeletedRowAvailable: StateFlow<Boolean> = _lastDeletedRowAvailable.asStateFlow()

    private val _isMultiSelectMode = MutableStateFlow(false)
    val isMultiSelectMode: StateFlow<Boolean> = _isMultiSelectMode.asStateFlow()

    private val _selectedLineIndices = MutableStateFlow<Set<Int>>(emptySet())
    val selectedLineIndices: StateFlow<Set<Int>> = _selectedLineIndices.asStateFlow()

    private val _zoomScale = MutableStateFlow(1f)
    val zoomScale: StateFlow<Float> = _zoomScale.asStateFlow()

    private val _selectedPaperSize = MutableStateFlow(PrintPaperSize.A4)
    val selectedPaperSize: StateFlow<PrintPaperSize> = _selectedPaperSize.asStateFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _hasUnsavedChanges = MutableStateFlow(false)
    val hasUnsavedChanges: StateFlow<Boolean> = _hasUnsavedChanges.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.seedInitialItemsIfEmpty()
            val s = repository.getSettingsOnce()
            _currentInvoice.update {
                it.copy(
                    invoiceNumber = formatInvoiceNumber(s.nextInvoiceNumber, s.numberPaddingDigits),
                    date = todayFormatted(),
                    lines = createEmptyLines(3)
                )
            }
            _hasUnsavedChanges.value = false
        }
    }

    fun navigateTo(destination: AppDestination) {
        _currentDestination.value = destination
        if (destination != AppDestination.EDITOR) {
            _activeLineIndex.value = null
            _activeCell.value = null
            _pendingFocusCell.value = null
            _posActiveCell.value = null
            _pendingPosFocus.value = null
        }
    }

    fun selectPage(index: Int) {
        val total = _currentInvoice.value.pageCount(settings.value.rowsPerHalf)
        _currentPageIndex.value = index.coerceIn(0, (total - 1).coerceAtLeast(0))
    }

    fun addNewPage(focusFirstRow: Boolean = false) {
        val perPage = settings.value.rowsPerHalf.coerceIn(10, 30) * 2
        val currentPages = _currentInvoice.value.pageCount(settings.value.rowsPerHalf)
        val targetSize = (currentPages + 1) * perPage
        _currentInvoice.update { inv ->
            val grown = inv.lines.toMutableList()
            while (grown.size < targetSize) grown.add(InvoiceLine())
            inv.copy(lines = grown)
        }
        _currentPageIndex.value = currentPages
        if (focusFirstRow) {
            val target = ActiveCell(currentPages * perPage, InvoiceCellField.DESCRIPTION)
            _activeLineIndex.value = target.lineIndex
            _activeCell.value = target
            _pendingFocusCell.value = target
        }
        _hasUnsavedChanges.value = true
        emitMessage("تمت إضافة صفحة جديدة (${currentPages + 1})")
    }

    fun pageFilledItemsCount(pageIndex: Int): Int {
        val perPage = settings.value.rowsPerHalf.coerceIn(10, 30) * 2
        val start = pageIndex * perPage
        val end = (start + perPage).coerceAtMost(_currentInvoice.value.lines.size)
        if (start >= end) return 0
        return (start until end).count { !_currentInvoice.value.lines[it].isBlank }
    }

    /**
     * Deletes an entire page while strictly preserving the last remaining page
     * and all items/ordering on every other page.
     */
    fun deletePage(pageIndex: Int): Boolean {
        val rowsPerHalf = settings.value.rowsPerHalf.coerceIn(10, 30)
        val perPage = rowsPerHalf * 2
        val currentPages = _currentInvoice.value.pageCount(rowsPerHalf)
        if (currentPages <= 1) {
            emitMessage("لا يمكن حذف الصفحة الأخيرة من الفاتورة")
            return false
        }
        if (pageIndex !in 0 until currentPages) return false

        val start = pageIndex * perPage
        _currentInvoice.update { inv ->
            val mutable = inv.lines.toMutableList()
            val end = (start + perPage).coerceAtMost(mutable.size)
            if (start < end) {
                mutable.subList(start, end).clear()
            }
            while (mutable.size < perPage) mutable.add(InvoiceLine())
            val aligned = ((mutable.size - 1) / perPage + 1) * perPage
            while (mutable.size < aligned) mutable.add(InvoiceLine())
            inv.copy(lines = mutable)
        }

        val newTotalPages = _currentInvoice.value.pageCount(rowsPerHalf)
        _currentPageIndex.value = _currentPageIndex.value.coerceIn(0, (newTotalPages - 1).coerceAtLeast(0))
        _activeLineIndex.value = null
        _activeCell.value = null
        _pendingFocusCell.value = null
        _selectedLineIndices.value = emptySet()
        _hasUnsavedChanges.value = true
        emitMessage("تم حذف الصفحة ${pageIndex + 1} وبقيت باقي الصفحات سليمة")
        return true
    }

    fun setZoom(scale: Float) {
        _zoomScale.value = scale.coerceIn(0.65f, 2.5f)
    }

    fun setPaperSize(size: PrintPaperSize) {
        _selectedPaperSize.value = size
    }

    fun selectLine(index: Int?) {
        _activeLineIndex.value = index
        if (index == null) {
            _activeCell.value = null
        }
    }

    fun selectCell(cell: ActiveCell?) {
        _activeCell.value = cell
        _activeLineIndex.value = cell?.lineIndex
    }

    fun consumePendingFocusCell() {
        _pendingFocusCell.value = null
    }

    fun navigateCell(from: ActiveCell, direction: CellNavDirection) {
        val rowsPerHalf = settings.value.rowsPerHalf.coerceIn(10, 30)
        val perPage = rowsPerHalf * 2
        val target = computeNextCell(
            current = from,
            direction = direction,
            rowsPerHalf = rowsPerHalf,
            totalLines = _currentInvoice.value.lines.size,
            showAmountColumn = settings.value.showTotalColumn
        )
        if (target == null) {
            // Enter pressed at the end of the very last row of the last page -> add new page automatically
            addNewPage(focusFirstRow = true)
            return
        }
        val targetPage = target.lineIndex / perPage
        if (targetPage != _currentPageIndex.value) {
            _currentPageIndex.value = targetPage
        }
        _activeLineIndex.value = target.lineIndex
        _activeCell.value = target
        _pendingFocusCell.value = target
    }

    fun focusFirstEmptyOrNewLine() {
        val perPage = settings.value.rowsPerHalf.coerceIn(10, 30) * 2
        val lines = _currentInvoice.value.lines
        val firstEmpty = lines.indexOfFirst { it.isBlank }
        if (firstEmpty >= 0) {
            val targetPage = firstEmpty / perPage
            _currentPageIndex.value = targetPage
            val cell = ActiveCell(firstEmpty, InvoiceCellField.DESCRIPTION)
            _activeLineIndex.value = firstEmpty
            _activeCell.value = cell
            _pendingFocusCell.value = cell
        } else {
            addNewPage(focusFirstRow = true)
        }
    }

    fun updateDate(date: String) {
        _currentInvoice.update { it.copy(date = date) }
        _hasUnsavedChanges.value = true
    }

    fun updateInvoiceNumber(number: String) {
        _currentInvoice.update { it.copy(invoiceNumber = number) }
        _hasUnsavedChanges.value = true
    }

    fun updateCustomerName(name: String) {
        _currentInvoice.update { it.copy(customerName = name) }
        _hasUnsavedChanges.value = true
    }

    fun updatePaymentType(type: PaymentType) {
        _currentInvoice.update { it.copy(paymentType = type) }
        _hasUnsavedChanges.value = true
    }

    fun updateLine(
        index: Int,
        qty: String? = null,
        description: String? = null,
        price: String? = null,
        manualTotal: String? = null
    ) {
        val perPage = settings.value.rowsPerHalf.coerceIn(10, 30) * 2
        _currentInvoice.update { inv ->
            val mutable = inv.lines.toMutableList()
            while (mutable.size <= index) mutable.add(InvoiceLine())
            val pageAligned = ((mutable.size - 1) / perPage + 1) * perPage
            while (mutable.size < pageAligned) mutable.add(InvoiceLine())
            val old = mutable[index]
            mutable[index] = old.copy(
                qty = qty ?: old.qty,
                description = description ?: old.description,
                price = price ?: old.price,
                manualTotal = manualTotal ?: old.manualTotal
            )
            inv.copy(lines = mutable)
        }
        _hasUnsavedChanges.value = true
    }

    // --- HIGH-SPEED STRICT-RTL POS TABLE ACTIONS ---
    fun selectPosCell(cell: PosActiveCell?) {
        _posActiveCell.value = cell
        val idx = cell?.let { c -> _currentInvoice.value.lines.indexOfFirst { it.id == c.lineId } }
        _activeLineIndex.value = idx?.takeIf { it >= 0 }
    }

    fun consumePendingPosFocus() {
        _pendingPosFocus.value = null
    }

    fun updatePosLine(
        lineId: String,
        description: String? = null,
        qty: String? = null,
        total: String? = null
    ) {
        _currentInvoice.update { inv ->
            val idx = inv.lines.indexOfFirst { it.id == lineId }
            if (idx < 0) return@update inv
            val mutable = inv.lines.toMutableList()
            val old = mutable[idx]
            mutable[idx] = old.copy(
                description = description ?: old.description,
                qty = qty ?: old.qty,
                manualTotal = total ?: old.manualTotal
            )
            inv.copy(lines = mutable)
        }
        _hasUnsavedChanges.value = true
    }

    fun appendPosRowAndFocus() {
        val newLine = InvoiceLine()
        _currentInvoice.update { inv ->
            inv.copy(lines = inv.lines + newLine)
        }
        val target = PosActiveCell(newLine.id, PosCellField.DESCRIPTION)
        _posActiveCell.value = target
        _activeLineIndex.value = _currentInvoice.value.lines.lastIndex
        _pendingPosFocus.value = target
        _hasUnsavedChanges.value = true
    }

    fun navigatePosCell(fromLineId: String, fromField: PosCellField, direction: PosNavDirection) {
        val lines = _currentInvoice.value.lines
        val rowIndex = lines.indexOfFirst { it.id == fromLineId }
        if (rowIndex < 0) return

        val next = computeNextPosCell(
            currentRowIndex = rowIndex,
            currentField = fromField,
            direction = direction,
            totalRows = lines.size
        )
        if (next.shouldAppendRow) {
            val newLine = InvoiceLine()
            _currentInvoice.update { inv ->
                inv.copy(lines = inv.lines + newLine)
            }
            val target = PosActiveCell(newLine.id, next.field)
            _posActiveCell.value = target
            _activeLineIndex.value = _currentInvoice.value.lines.lastIndex
            _pendingPosFocus.value = target
            _hasUnsavedChanges.value = true
        } else {
            val targetLine = lines.getOrNull(next.rowIndex) ?: return
            val target = PosActiveCell(targetLine.id, next.field)
            _posActiveCell.value = target
            _activeLineIndex.value = next.rowIndex
            _pendingPosFocus.value = target
        }
    }

    fun deletePosRow(lineId: String) {
        val currentLines = _currentInvoice.value.lines
        val idx = currentLines.indexOfFirst { it.id == lineId }
        if (idx < 0) return
        val removed = currentLines[idx]
        if (!removed.isBlank) {
            lastDeletedRow = idx to removed
            _lastDeletedRowAvailable.value = true
        }

        var focusAfter: PosActiveCell? = null
        _currentInvoice.update { inv ->
            val mutable = inv.lines.toMutableList()
            val removeIdx = mutable.indexOfFirst { it.id == lineId }
            if (removeIdx >= 0) {
                mutable.removeAt(removeIdx)
            }
            if (mutable.isEmpty()) {
                val fresh = InvoiceLine()
                mutable.add(fresh)
                focusAfter = PosActiveCell(fresh.id, PosCellField.DESCRIPTION)
            } else {
                val targetIdx = idx.coerceAtMost(mutable.lastIndex)
                focusAfter = PosActiveCell(mutable[targetIdx].id, PosCellField.DESCRIPTION)
            }
            inv.copy(lines = mutable)
        }
        val activeId = _posActiveCell.value?.lineId
        if (activeId == lineId) {
            _posActiveCell.value = focusAfter
            _activeLineIndex.value = focusAfter?.let { f ->
                _currentInvoice.value.lines.indexOfFirst { it.id == f.lineId }.takeIf { it >= 0 }
            }
        }
        _hasUnsavedChanges.value = true
        if (!removed.isBlank) {
            emitMessage("تم حذف الصنف \"${removed.description.ifBlank { "#${idx + 1}" }}\"")
        }
    }

    fun undoLastDeletedPosRow() {
        val saved = lastDeletedRow ?: return
        val (origIdx, line) = saved
        lastDeletedRow = null
        _lastDeletedRowAvailable.value = false
        _currentInvoice.update { inv ->
            val mutable = inv.lines.toMutableList()
            val insertAt = origIdx.coerceIn(0, mutable.size)
            mutable.add(insertAt, line)
            inv.copy(lines = mutable)
        }
        _hasUnsavedChanges.value = true
        emitMessage("تمت استعادة الصف المحذوف")
    }

    fun toggleLineReceivedById(lineId: String) {
        _currentInvoice.update { inv ->
            val mutable = inv.lines.toMutableList()
            val idx = mutable.indexOfFirst { it.id == lineId }
            if (idx >= 0) {
                val old = mutable[idx]
                mutable[idx] = old.copy(isReceivedInWarehouse = !old.isReceivedInWarehouse)
            }
            inv.copy(lines = mutable)
        }
        _hasUnsavedChanges.value = true
    }

    fun clearPosFocus() {
        _posActiveCell.value = null
        _pendingPosFocus.value = null
        _activeLineIndex.value = null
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
        _hasUnsavedChanges.value = true
    }

    fun markAllLinesReceived(received: Boolean) {
        _currentInvoice.update { inv ->
            inv.copy(
                lines = inv.lines.map { line ->
                    if (line.isBlank) line else line.copy(isReceivedInWarehouse = received)
                }
            )
        }
        _hasUnsavedChanges.value = true
        emitMessage(
            if (received) "تم تعليم جميع الأصناف كمنزّلة للمخزن"
            else "تم إلغاء علامات المخزن"
        )
    }

    fun advanceFromLine(index: Int) {
        val from = _activeCell.value?.takeIf { it.lineIndex == index }
            ?: ActiveCell(index, InvoiceCellField.DESCRIPTION)
        navigateCell(from, CellNavDirection.ENTER_NEXT)
    }

    // --- MULTI-ROW SELECT & DELETE ---
    fun toggleMultiSelectMode(enabled: Boolean = !_isMultiSelectMode.value) {
        _isMultiSelectMode.value = enabled
        if (!enabled) {
            _selectedLineIndices.value = emptySet()
        } else {
            _activeCell.value = null
            _pendingFocusCell.value = null
        }
    }

    fun toggleRowSelection(index: Int) {
        val line = _currentInvoice.value.lines.getOrNull(index) ?: return
        if (line.isBlank) return
        _selectedLineIndices.update { current ->
            if (index in current) current - index else current + index
        }
    }

    fun selectAllFilledRows() {
        val allFilled = _currentInvoice.value.lines
            .mapIndexedNotNull { idx, line -> if (!line.isBlank) idx else null }
            .toSet()
        _selectedLineIndices.value = allFilled
    }

    fun clearRowSelection() {
        _selectedLineIndices.value = emptySet()
    }

    fun deleteSelectedRows() {
        val toRemove = _selectedLineIndices.value
        if (toRemove.isEmpty()) return
        val perPage = settings.value.rowsPerHalf.coerceIn(10, 30) * 2
        _currentInvoice.update { inv ->
            val kept = inv.lines.filterIndexed { idx, _ -> idx !in toRemove }.toMutableList()
            while (kept.size < perPage) kept.add(InvoiceLine())
            val aligned = ((kept.size - 1) / perPage + 1) * perPage
            while (kept.size < aligned) kept.add(InvoiceLine())
            inv.copy(lines = kept)
        }
        val count = toRemove.size
        _selectedLineIndices.value = emptySet()
        _isMultiSelectMode.value = false
        val newPages = _currentInvoice.value.pageCount(settings.value.rowsPerHalf)
        _currentPageIndex.value = _currentPageIndex.value.coerceIn(0, (newPages - 1).coerceAtLeast(0))
        _activeLineIndex.value = null
        _activeCell.value = null
        _hasUnsavedChanges.value = true
        emitMessage("تم حذف $count صنف وإعادة حساب الإجمالي")
    }

    fun insertRowAboveActive() {
        val idx = _activeLineIndex.value ?: return
        val perPage = settings.value.rowsPerHalf.coerceIn(10, 30) * 2
        _currentInvoice.update { inv ->
            val mutable = inv.lines.toMutableList()
            val safeIdx = idx.coerceIn(0, mutable.size)
            mutable.add(safeIdx, InvoiceLine())
            while (mutable.size > perPage && mutable.last().isBlank) {
                mutable.removeAt(mutable.lastIndex)
            }
            val aligned = ((mutable.size - 1) / perPage + 1) * perPage
            while (mutable.size < aligned) mutable.add(InvoiceLine())
            inv.copy(lines = mutable)
        }
        val cell = ActiveCell(idx, InvoiceCellField.DESCRIPTION)
        _activeCell.value = cell
        _pendingFocusCell.value = cell
        _hasUnsavedChanges.value = true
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
                val aligned = ((mutable.size - 1) / perPage + 1) * perPage
                while (mutable.size < aligned) mutable.add(InvoiceLine())
            }
            inv.copy(lines = mutable)
        }
        val nextIdx = idx.coerceAtMost(_currentInvoice.value.lines.lastIndex)
        _activeLineIndex.value = nextIdx
        _activeCell.value = ActiveCell(nextIdx, InvoiceCellField.DESCRIPTION)
        val newPages = _currentInvoice.value.pageCount(settings.value.rowsPerHalf)
        _currentPageIndex.value = _currentPageIndex.value.coerceIn(0, (newPages - 1).coerceAtLeast(0))
        _hasUnsavedChanges.value = true
        emitMessage("تم حذف الصنف وإعادة حساب الإجمالي")
    }

    fun moveActiveRow(delta: Int) {
        val idx = _activeLineIndex.value ?: return
        val target = idx + delta
        if (target !in _currentInvoice.value.lines.indices) return
        val currentField = _activeCell.value?.field ?: InvoiceCellField.DESCRIPTION
        _currentInvoice.update { inv ->
            val mutable = inv.lines.toMutableList()
            val temp = mutable[idx]
            mutable[idx] = mutable[target]
            mutable[target] = temp
            inv.copy(lines = mutable)
        }
        val targetCell = ActiveCell(target, currentField)
        _activeLineIndex.value = target
        _activeCell.value = targetCell
        _pendingFocusCell.value = targetCell
        val perPage = settings.value.rowsPerHalf.coerceIn(10, 30) * 2
        _currentPageIndex.value = target / perPage
        _hasUnsavedChanges.value = true
    }

    fun createNewInvoice() {
        viewModelScope.launch {
            val s = repository.getSettingsOnce()
            val num = formatInvoiceNumber(s.nextInvoiceNumber, s.numberPaddingDigits)
            val freshLines = createEmptyLines(3)
            _currentInvoice.value = Invoice(
                id = 0L,
                invoiceNumber = num,
                date = todayFormatted(),
                customerName = "",
                paymentType = PaymentType.CASH,
                lines = freshLines
            )
            _currentPageIndex.value = 0
            _activeLineIndex.value = null
            _activeCell.value = null
            _pendingFocusCell.value = null
            _posActiveCell.value = null
            _pendingPosFocus.value = null
            lastDeletedRow = null
            _lastDeletedRowAvailable.value = false
            _isMultiSelectMode.value = false
            _selectedLineIndices.value = emptySet()
            _hasUnsavedChanges.value = false
            _currentDestination.value = AppDestination.EDITOR
            emitMessage("تم إنشاء فاتورة جديدة رقم $num")
        }
    }

    fun loadSampleInvoice() {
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
        val lines = sampleEntries.map { (q, d, unitPrice) ->
            InvoiceLine(qty = q, description = d, price = unitPrice)
        } + InvoiceLine()
        _currentInvoice.update {
            it.copy(
                customerName = "معيض الضبياني",
                paymentType = PaymentType.CASH,
                lines = lines
            )
        }
        _currentPageIndex.value = 0
        _posActiveCell.value = null
        _hasUnsavedChanges.value = true
        emitMessage("تم تحميل بيانات تجريبية جاهزة للإدخال والحساب")
    }

    /**
     * Thread-safe, duplicate-proof save using a Mutex so rapid taps never create duplicate invoices
     * or double-increment the invoice number counter.
     */
    fun saveCurrentInvoice(silent: Boolean = false) {
        if (_isSaving.value) return
        viewModelScope.launch {
            saveMutex.withLock {
                if (_isSaving.value) return@withLock
                _isSaving.value = true
                try {
                    val s = repository.getSettingsOnce()
                    val snapshot = _currentInvoice.value
                    val savedId = repository.saveInvoice(snapshot, s)
                    _currentInvoice.update { it.copy(id = savedId, updatedAt = System.currentTimeMillis()) }
                    _hasUnsavedChanges.value = false
                    if (!silent) emitMessage("تم حفظ الفاتورة رقم ${snapshot.invoiceNumber}")
                } finally {
                    _isSaving.value = false
                }
            }
        }
    }

    fun openInvoiceFromArchive(invoiceId: Long, goToPreview: Boolean = false) {
        viewModelScope.launch {
            val loaded = repository.getInvoiceById(invoiceId, 0) ?: return@launch
            val lastFilled = loaded.lines.indexOfLast { !it.isBlank }
            val trimmed = if (lastFilled >= 0) {
                loaded.lines.take(lastFilled + 1) + InvoiceLine()
            } else {
                createEmptyLines(3)
            }
            _currentInvoice.value = loaded.copy(lines = trimmed)
            _currentPageIndex.value = 0
            _activeLineIndex.value = null
            _activeCell.value = null
            _pendingFocusCell.value = null
            _posActiveCell.value = null
            _pendingPosFocus.value = null
            _isMultiSelectMode.value = false
            _selectedLineIndices.value = emptySet()
            _hasUnsavedChanges.value = false
            _currentDestination.value = if (goToPreview) AppDestination.PREVIEW else AppDestination.EDITOR
        }
    }

    fun duplicateInvoice(invoiceId: Long) {
        viewModelScope.launch {
            val s = repository.getSettingsOnce()
            val source = repository.getInvoiceById(invoiceId, 0) ?: return@launch
            val nextNum = formatInvoiceNumber(s.nextInvoiceNumber, s.numberPaddingDigits)
            val lastFilled = source.lines.indexOfLast { !it.isBlank }
            val trimmed = if (lastFilled >= 0) {
                source.lines.take(lastFilled + 1) + InvoiceLine()
            } else {
                createEmptyLines(3)
            }
            _currentInvoice.value = source.copy(
                id = 0L,
                invoiceNumber = nextNum,
                date = todayFormatted(),
                lines = trimmed,
                updatedAt = System.currentTimeMillis()
            )
            _currentPageIndex.value = 0
            _activeLineIndex.value = null
            _activeCell.value = null
            _posActiveCell.value = null
            _pendingPosFocus.value = null
            _isMultiSelectMode.value = false
            _selectedLineIndices.value = emptySet()
            _hasUnsavedChanges.value = true
            _currentDestination.value = AppDestination.EDITOR
            emitMessage("تم نسخ الفاتورة برقم جديد $nextNum")
        }
    }

    fun deleteInvoice(invoiceId: Long) {
        viewModelScope.launch {
            repository.deleteInvoice(invoiceId)
            if (_currentInvoice.value.id == invoiceId) {
                createNewInvoice()
                emitMessage("تم حذف الفاتورة")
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
            val perPage = updated.rowsPerHalf.coerceIn(10, 30) * 2
            _currentInvoice.update { inv ->
                val list = inv.lines.toMutableList()
                val aligned = ((list.size.coerceAtLeast(1) - 1) / perPage + 1) * perPage
                while (list.size < aligned) list.add(InvoiceLine())
                inv.copy(lines = list)
            }
        }
    }

    fun clearHeaderAndFooter() {
        viewModelScope.launch {
            val cleared = clearHeaderAndFooterSettings(settings.value)
            repository.saveSettings(cleared)
            emitMessage("تم إفراغ ترويسة وتذييل الفاتورة")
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
