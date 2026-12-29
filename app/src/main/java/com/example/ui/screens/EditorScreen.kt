package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.NoteAdd
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Preview
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppSettings
import com.example.data.CatalogItemSuggestion
import com.example.data.CustomerSuggestion
import com.example.data.Invoice
import com.example.data.PaymentType
import com.example.data.PosActiveCell
import com.example.data.PosCellField
import com.example.data.PosNavDirection
import com.example.data.formatCleanDecimal
import com.example.data.formatDigitsForDisplay
import com.example.ui.components.PosInvoiceTable
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InvoiceBlueContainer
import com.example.ui.theme.InvoiceRedContainer
import com.example.ui.theme.InvoiceRedNumber
import com.example.ui.theme.InvoiceRoyalBlue
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.ui.theme.WhatsAppGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    invoice: Invoice,
    settings: AppSettings,
    posActiveCell: PosActiveCell?,
    pendingPosFocus: PosActiveCell?,
    isSaving: Boolean,
    hasUnsavedChanges: Boolean,
    undoDeleteAvailable: Boolean,
    customerSuggestions: List<CustomerSuggestion>,
    itemSuggestions: List<CatalogItemSuggestion>,
    onDateChange: (String) -> Unit,
    onInvoiceNumberChange: (String) -> Unit,
    onPaymentTypeChange: (PaymentType) -> Unit,
    onCustomerNameChange: (String) -> Unit,
    onSelectPosCell: (PosActiveCell?) -> Unit,
    onConsumePendingPosFocus: () -> Unit,
    onUpdatePosLine: (lineId: String, description: String?, qty: String?, total: String?) -> Unit,
    onNavigatePosCell: (fromLineId: String, fromField: PosCellField, direction: PosNavDirection) -> Unit,
    onAppendPosRow: () -> Unit,
    onDeletePosRow: (lineId: String) -> Unit,
    onUndoDeleteRow: () -> Unit,
    onToggleLineReceivedById: (lineId: String) -> Unit,
    onMarkAllReceived: (Boolean) -> Unit,
    onDeleteCurrentInvoice: () -> Unit,
    onNewInvoice: () -> Unit,
    onLoadSample: () -> Unit,
    onSaveInvoice: () -> Unit,
    onOpenPreview: () -> Unit,
    onOpenPrintDialog: () -> Unit,
    onSavePdf: () -> Unit,
    onSavePng: () -> Unit,
    onShareWhatsApp: () -> Unit,
    onSharePdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showMetaDialog by remember { mutableStateOf(false) }
    var showDeleteInvoiceConfirm by remember { mutableStateOf(false) }
    var showSaveShareSheet by remember { mutableStateOf(false) }

    val filledCount = remember(invoice.lines) { invoice.filledItemsCount() }
    val receivedCount = remember(invoice.lines) { invoice.receivedItemsCount() }
    val totalQuantity = remember(invoice.lines, settings.roundingMode) { invoice.totalQuantity(settings.roundingMode) }
    val grandTotal = remember(invoice.lines, settings.roundingMode) { invoice.grandTotal(settings.roundingMode) }

    val currencySuffix = if (settings.currencySymbol.isNotBlank()) " ${settings.currencySymbol}" else ""

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // 1. Compact Customer & Invoice Meta Strip
            InvoiceMetaHeader(
                customerName = invoice.customerName,
                invoiceNumber = invoice.invoiceNumber,
                date = invoice.date,
                paymentType = invoice.paymentType,
                customerSuggestions = customerSuggestions,
                onCustomerNameChange = onCustomerNameChange,
                onPaymentTypeChange = onPaymentTypeChange,
                onOpenMetaDialog = { showMetaDialog = true }
            )

            // 2. Slim POS Action Strip
            PosQuickActionStrip(
                hasFilledItems = filledCount > 0,
                receivedCount = receivedCount,
                filledCount = filledCount,
                showWarehouse = settings.showWarehouseCheckmarks,
                canUndoDelete = undoDeleteAvailable,
                canDeleteInvoice = invoice.id > 0L || filledCount > 0,
                onNewInvoice = onNewInvoice,
                onAddRow = onAppendPosRow,
                onUndoDelete = onUndoDeleteRow,
                onLoadSample = onLoadSample,
                onToggleAllReceived = { onMarkAllReceived(receivedCount < filledCount) },
                onPreview = onOpenPreview,
                onPrint = onOpenPrintDialog,
                onDeleteInvoice = { showDeleteInvoiceConfirm = true }
            )

            // 3. Full-height Strict-RTL Excel/POS Entry Table
            PosInvoiceTable(
                lines = invoice.lines,
                settings = settings,
                activeCell = posActiveCell,
                pendingFocusCell = pendingPosFocus,
                itemSuggestions = itemSuggestions,
                onSelectCell = onSelectPosCell,
                onConsumePendingFocus = onConsumePendingPosFocus,
                onUpdateLine = onUpdatePosLine,
                onNavigateCell = onNavigatePosCell,
                onAppendRow = onAppendPosRow,
                onDeleteRow = onDeletePosRow,
                onToggleReceived = onToggleLineReceivedById,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )

            // 4. Sticky Footer (Always visible right above keyboard!)
            PosStickyFooter(
                grandTotalText = formatCleanDecimal(grandTotal, settings.useArabicDigits) + currencySuffix,
                itemsCountText = formatDigitsForDisplay(filledCount.toString(), settings.useArabicDigits),
                totalQtyText = formatCleanDecimal(totalQuantity, settings.useArabicDigits),
                isSaving = isSaving,
                hasUnsavedChanges = hasUnsavedChanges,
                onSaveAndShare = { showSaveShareSheet = true }
            )
        }
    }

    // Invoice Number & Date Edit Dialog
    if (showMetaDialog) {
        var tempNumber by remember(invoice.invoiceNumber) { mutableStateOf(invoice.invoiceNumber) }
        var tempDate by remember(invoice.date) { mutableStateOf(invoice.date) }
        AlertDialog(
            onDismissRequest = { showMetaDialog = false },
            title = { Text("بيانات الفاتورة", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = tempNumber,
                        onValueChange = { tempNumber = it },
                        label = { Text("رقم الفاتورة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tempDate,
                        onValueChange = { tempDate = it },
                        label = { Text("التاريخ") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onInvoiceNumberChange(tempNumber.trim().ifBlank { invoice.invoiceNumber })
                        onDateChange(tempDate.trim().ifBlank { invoice.date })
                        showMetaDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = InvoiceRoyalBlue)
                ) {
                    Text("تطبيق")
                }
            },
            dismissButton = {
                TextButton(onClick = { showMetaDialog = false }) { Text("إلغاء") }
            }
        )
    }

    // Confirm delete current invoice
    if (showDeleteInvoiceConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteInvoiceConfirm = false },
            title = { Text(if (invoice.id > 0L) "حذف الفاتورة؟" else "مسح الفاتورة الحالية؟", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (invoice.id > 0L) "سيتم حذف الفاتورة رقم #${invoice.invoiceNumber} نهائياً من السجل."
                    else "سيتم مسح الأصناف الحالية وفتح فاتورة جديدة."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteInvoiceConfirm = false
                        onDeleteCurrentInvoice()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = InvoiceRedNumber)
                ) { Text("تأكيد الحذف") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteInvoiceConfirm = false }) { Text("إلغاء") }
            }
        )
    }

    // Save / Share Action Bottom Sheet
    if (showSaveShareSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSaveShareSheet = false },
            sheetState = sheetState,
            containerColor = PaperWhite
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "حفظ ومشاركة الفاتورة #${invoice.invoiceNumber}",
                        fontFamily = CairoFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = InvoiceRoyalBlue
                    )
                    Text(
                        text = "الإجمالي: ${formatCleanDecimal(grandTotal, settings.useArabicDigits)}$currencySuffix  •  الأصناف: $filledCount  •  الكميات: ${formatCleanDecimal(totalQuantity, settings.useArabicDigits)}",
                        fontFamily = CairoFontFamily,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    SheetActionRow(
                        label = "حفظ في السجل فقط",
                        icon = Icons.Outlined.Save,
                        containerColor = InvoiceRoyalBlue,
                        contentColor = PaperWhite,
                        tag = "sheet_save_only",
                        onClick = {
                            showSaveShareSheet = false
                            onSaveInvoice()
                        }
                    )
                    SheetActionRow(
                        label = "حفظ ومشاركة صورة (واتساب)",
                        icon = Icons.Outlined.Share,
                        containerColor = WhatsAppGreen,
                        contentColor = PaperWhite,
                        tag = "sheet_share_whatsapp",
                        onClick = {
                            showSaveShareSheet = false
                            onSaveInvoice()
                            onShareWhatsApp()
                        }
                    )
                    SheetActionRow(
                        label = "حفظ ومشاركة ملف PDF",
                        icon = Icons.Outlined.PictureAsPdf,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = InvoiceRoyalBlue,
                        tag = "sheet_share_pdf",
                        onClick = {
                            showSaveShareSheet = false
                            onSaveInvoice()
                            onSharePdf()
                        }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedSheetButton(
                            label = "تنزيل PDF",
                            icon = Icons.Outlined.PictureAsPdf,
                            onClick = {
                                showSaveShareSheet = false
                                onSavePdf()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedSheetButton(
                            label = "حفظ صورة",
                            icon = Icons.Outlined.Image,
                            onClick = {
                                showSaveShareSheet = false
                                onSavePng()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedSheetButton(
                            label = "طباعة",
                            icon = Icons.Outlined.Print,
                            onClick = {
                                showSaveShareSheet = false
                                onOpenPrintDialog()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }
    }
}

@Composable
private fun InvoiceMetaHeader(
    customerName: String,
    invoiceNumber: String,
    date: String,
    paymentType: PaymentType,
    customerSuggestions: List<CustomerSuggestion>,
    onCustomerNameChange: (String) -> Unit,
    onPaymentTypeChange: (PaymentType) -> Unit,
    onOpenMetaDialog: () -> Unit
) {
    var customerFocused by remember { mutableStateOf(false) }
    val matches = remember(customerName, customerSuggestions, customerFocused) {
        if (!customerFocused) emptyList()
        else {
            val q = customerName.trim()
            if (q.isEmpty()) customerSuggestions.take(4)
            else customerSuggestions.filter { it.name.contains(q, ignoreCase = true) && it.name != q }.take(4)
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Customer autocomplete input
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .background(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = "العميل",
                            tint = InvoiceRoyalBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (customerName.isEmpty() && !customerFocused) {
                                Text(
                                    text = "اسم العميل (اختياري)",
                                    fontFamily = CairoFontFamily,
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = customerName,
                                onValueChange = onCustomerNameChange,
                                singleLine = true,
                                cursorBrush = SolidColor(InvoiceRoyalBlue),
                                textStyle = TextStyle(
                                    color = InkBlack,
                                    fontFamily = CairoFontFamily,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Start,
                                    textDirection = TextDirection.Rtl
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { customerFocused = it.isFocused }
                                    .testTag("pos_customer_input")
                            )
                        }
                    }

                    if (matches.isNotEmpty()) {
                        DropdownMenu(
                            expanded = true,
                            onDismissRequest = { customerFocused = false },
                            modifier = Modifier.background(PaperWhite)
                        ) {
                            matches.forEach { suggestion ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = suggestion.name,
                                            fontFamily = CairoFontFamily,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    },
                                    onClick = {
                                        onCustomerNameChange(suggestion.name)
                                        customerFocused = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Payment type toggle chip (نقداً / أجل)
                val isCash = paymentType == PaymentType.CASH
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isCash) SuccessGreenContainer else InvoiceRedContainer,
                    border = BorderStroke(
                        0.8.dp,
                        if (isCash) SuccessGreen.copy(alpha = 0.5f) else InvoiceRedNumber.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(38.dp)
                        .clickable {
                            onPaymentTypeChange(if (isCash) PaymentType.CREDIT else PaymentType.CASH)
                        }
                        .testTag("pos_payment_chip")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Text(
                            text = if (isCash) "نقداً" else "آجل",
                            fontFamily = CairoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isCash) SuccessGreen else InvoiceRedNumber
                        )
                    }
                }

                // Invoice # & Date pill (tap to edit)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = InvoiceBlueContainer.copy(alpha = 0.5f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(38.dp)
                        .clickable(onClick = onOpenMetaDialog)
                        .testTag("pos_meta_chip")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(Icons.Outlined.Tag, contentDescription = null, tint = InvoiceRoyalBlue, modifier = Modifier.size(11.dp))
                            Text(
                                text = invoiceNumber,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = InvoiceRoyalBlue
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(9.dp))
                            Text(
                                text = date,
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), thickness = 0.7.dp)
        }
    }
}

@Composable
private fun PosQuickActionStrip(
    hasFilledItems: Boolean,
    receivedCount: Int,
    filledCount: Int,
    showWarehouse: Boolean,
    canUndoDelete: Boolean,
    canDeleteInvoice: Boolean,
    onNewInvoice: () -> Unit,
    onAddRow: () -> Unit,
    onUndoDelete: () -> Unit,
    onLoadSample: () -> Unit,
    onToggleAllReceived: () -> Unit,
    onPreview: () -> Unit,
    onPrint: () -> Unit,
    onDeleteInvoice: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 6.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StripActionChip(
            label = "صف جديد",
            icon = Icons.Outlined.Add,
            containerColor = SuccessGreenContainer,
            contentColor = SuccessGreen,
            tag = "action_add_row",
            onClick = onAddRow
        )
        StripActionChip(
            label = "جديدة",
            icon = Icons.AutoMirrored.Outlined.NoteAdd,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = InvoiceRoyalBlue,
            tag = "action_new_invoice",
            onClick = onNewInvoice
        )
        if (canUndoDelete) {
            StripActionChip(
                label = "تراجع عن حذف",
                icon = Icons.AutoMirrored.Outlined.Undo,
                containerColor = Color(0xFFFFF4E5),
                contentColor = Color(0xFFB45309),
                tag = "action_undo_delete",
                onClick = onUndoDelete
            )
        }
        if (showWarehouse && hasFilledItems) {
            val allDone = receivedCount == filledCount
            StripActionChip(
                label = "المخزن $receivedCount/$filledCount",
                icon = if (allDone) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                containerColor = if (allDone) SuccessGreenContainer else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (allDone) SuccessGreen else MaterialTheme.colorScheme.onSurface,
                tag = "warehouse_mark_all_button",
                onClick = onToggleAllReceived
            )
        }
        StripActionChip(
            label = "معاينة",
            icon = Icons.Outlined.Preview,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tag = "action_open_preview",
            onClick = onPreview
        )
        StripActionChip(
            label = "طباعة",
            icon = Icons.Outlined.Print,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tag = "action_print_invoice",
            onClick = onPrint
        )
        if (!hasFilledItems) {
            StripActionChip(
                label = "تجريبي",
                icon = Icons.Outlined.AutoAwesome,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                tag = "load_sample_chip",
                onClick = onLoadSample
            )
        }
        if (canDeleteInvoice) {
            StripActionChip(
                label = "مسح",
                icon = Icons.Outlined.DeleteOutline,
                containerColor = InvoiceRedContainer,
                contentColor = InvoiceRedNumber,
                tag = "action_delete_invoice",
                onClick = onDeleteInvoice
            )
        }
    }
}

@Composable
private fun StripActionChip(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = containerColor,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(34.dp)
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                fontFamily = CairoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PosStickyFooter(
    grandTotalText: String,
    itemsCountText: String,
    totalQtyText: String,
    isSaving: Boolean,
    hasUnsavedChanges: Boolean,
    onSaveAndShare: () -> Unit
) {
    Surface(
        color = PaperWhite,
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, InvoiceRoyalBlue.copy(alpha = 0.22f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pos_sticky_footer")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Totals summary block
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "الإجمالي:",
                        fontFamily = CairoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = grandTotalText,
                        fontFamily = CairoFontFamily,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = InvoiceRoyalBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("grand_total_value")
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FooterStatPill(label = "الأصناف", value = itemsCountText, tag = "footer_items_count")
                    FooterStatPill(label = "الكميات", value = totalQtyText, tag = "footer_total_qty")
                    AnimatedVisibility(visible = hasUnsavedChanges) {
                        Text(
                            text = "غير محفوظة",
                            fontFamily = CairoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFB45309)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Primary Save / Share Action Button
            Button(
                onClick = onSaveAndShare,
                enabled = !isSaving,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = InvoiceRoyalBlue,
                    contentColor = PaperWhite
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("pos_save_share_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Save,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isSaving) "جارٍ الحفظ..." else "حفظ / مشاركة",
                    fontFamily = CairoFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun FooterStatPill(
    label: String,
    value: String,
    tag: String
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = InvoiceBlueContainer.copy(alpha = 0.55f)
    ) {
        Text(
            text = "$label: $value",
            fontFamily = CairoFontFamily,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = InvoiceRoyalBlue,
            modifier = Modifier
                .padding(horizontal = 6.dp, vertical = 1.dp)
                .testTag(tag)
        )
    }
}

@Composable
private fun SheetActionRow(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    tag: String,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag(tag)
    ) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = label, fontFamily = CairoFontFamily, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun OutlinedSheetButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = InvoiceRoyalBlue, modifier = Modifier.size(18.dp))
            Text(
                text = label,
                fontFamily = CairoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
