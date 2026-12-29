package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.KeyboardTab
import androidx.compose.material.icons.automirrored.outlined.NoteAdd
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FitScreen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ActiveCell
import com.example.data.AppSettings
import com.example.data.CatalogItemSuggestion
import com.example.data.CellNavDirection
import com.example.data.CustomerSuggestion
import com.example.data.Invoice
import com.example.data.InvoiceCellField
import com.example.data.PaymentType
import com.example.ui.components.InvoiceSheet
import com.example.ui.theme.InvoiceRedContainer
import com.example.ui.theme.InvoiceRedNumber
import com.example.ui.theme.InvoiceRoyalBlue
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.ui.theme.WhatsAppGreen

@Composable
fun EditorScreen(
    invoice: Invoice,
    pageIndex: Int,
    settings: AppSettings,
    zoomScale: Float,
    activeLineIndex: Int?,
    activeCell: ActiveCell?,
    pendingFocusCell: ActiveCell?,
    isMultiSelectMode: Boolean,
    selectedLineIndices: Set<Int>,
    isSaving: Boolean,
    hasUnsavedChanges: Boolean,
    customerSuggestions: List<CustomerSuggestion>,
    itemSuggestions: List<CatalogItemSuggestion>,
    pageFilledItemsCount: (Int) -> Int,
    onSelectPage: (Int) -> Unit,
    onAddPage: () -> Unit,
    onDeletePage: (Int) -> Unit,
    onZoomChange: (Float) -> Unit,
    onDateChange: (String) -> Unit,
    onInvoiceNumberChange: (String) -> Unit,
    onPaymentTypeChange: (PaymentType) -> Unit,
    onCustomerNameChange: (String) -> Unit,
    onSelectLine: (Int) -> Unit,
    onSelectCell: (ActiveCell) -> Unit,
    onNavigateCell: (ActiveCell, CellNavDirection) -> Unit,
    onConsumePendingFocus: () -> Unit,
    onFocusFirstEmptyLine: () -> Unit,
    onToggleMultiSelectMode: () -> Unit,
    onToggleRowSelection: (Int) -> Unit,
    onSelectAllFilledRows: () -> Unit,
    onDeleteSelectedRows: () -> Unit,
    onUpdateLine: (index: Int, qty: String?, description: String?, price: String?, manualTotal: String?) -> Unit,
    onToggleLineReceived: (Int) -> Unit,
    onMarkAllReceived: (Boolean) -> Unit,
    onAdvanceFromLine: (Int) -> Unit,
    onInsertRowAbove: () -> Unit,
    onMoveRowUp: () -> Unit,
    onMoveRowDown: () -> Unit,
    onDeleteRow: () -> Unit,
    onDeleteCurrentInvoice: () -> Unit,
    onNewInvoice: () -> Unit,
    onLoadSample: () -> Unit,
    onSaveInvoice: () -> Unit,
    onOpenPrintDialog: () -> Unit,
    onSavePdf: () -> Unit,
    onSavePng: () -> Unit,
    onShareWhatsApp: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalPages = invoice.pageCount(settings.rowsPerHalf)
    val verticalScroll = rememberScrollState()
    val horizontalScroll = rememberScrollState()

    var showDeleteRowConfirm by remember { mutableStateOf(false) }
    var showDeleteSelectedConfirm by remember { mutableStateOf(false) }
    var showDeletePageConfirm by remember { mutableStateOf<Int?>(null) }
    var showDeleteInvoiceConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Compact quick action strip
        QuickActionStrip(
            isSaving = isSaving,
            hasUnsavedChanges = hasUnsavedChanges,
            isMultiSelectMode = isMultiSelectMode,
            canDeleteInvoice = invoice.id > 0L || invoice.filledItemsCount() > 0,
            onNewInvoice = onNewInvoice,
            onSaveInvoice = onSaveInvoice,
            onAddRow = onFocusFirstEmptyLine,
            onToggleMultiSelect = onToggleMultiSelectMode,
            onDeleteInvoice = { showDeleteInvoiceConfirm = true },
            onPrint = onOpenPrintDialog,
            onSavePdf = onSavePdf,
            onSavePng = onSavePng,
            onShare = onShareWhatsApp,
            onSettings = onOpenSettings
        )

        // Compact page switcher & zoom bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 0.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (p in 0 until totalPages) {
                    FilterChip(
                        selected = pageIndex == p,
                        onClick = { onSelectPage(p) },
                        label = {
                            Text(
                                text = "ص ${p + 1}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = InvoiceRoyalBlue,
                            selectedLabelColor = PaperWhite
                        ),
                        modifier = Modifier.testTag("page_chip_$p")
                    )
                }

                // Add new page button
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onAddPage)
                        .testTag("add_page_button"),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AddBox,
                            contentDescription = "إضافة صفحة",
                            tint = InvoiceRoyalBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (totalPages == 1) "صفحة 2" else "صفحة +",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = InvoiceRoyalBlue
                        )
                    }
                }

                // Delete current page button (ONLY enabled when more than 1 page exists)
                if (totalPages > 1) {
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable {
                                val filledOnPage = pageFilledItemsCount(pageIndex)
                                if (filledOnPage > 0) {
                                    showDeletePageConfirm = pageIndex
                                } else {
                                    onDeletePage(pageIndex)
                                }
                            }
                            .testTag("delete_page_button"),
                        shape = RoundedCornerShape(10.dp),
                        color = InvoiceRedContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "حذف الصفحة",
                                tint = InvoiceRedNumber,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "حذف ص ${pageIndex + 1}",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = InvoiceRedNumber
                            )
                        }
                    }
                }

                if (invoice.filledItemsCount() == 0) {
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onLoadSample)
                            .testTag("load_sample_chip"),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = "تجربة سريعة",
                                modifier = Modifier.size(15.dp)
                            )
                            Text(text = "تجريبي", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Zoom controls
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onZoomChange(zoomScale - 0.15f) },
                    modifier = Modifier.testTag("zoom_out_button")
                ) {
                    Icon(Icons.Outlined.ZoomOut, contentDescription = "تصغير", modifier = Modifier.size(19.dp))
                }
                Text(
                    text = "${(zoomScale * 100).toInt()}%",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                IconButton(
                    onClick = { onZoomChange(zoomScale + 0.15f) },
                    modifier = Modifier.testTag("zoom_in_button")
                ) {
                    Icon(Icons.Outlined.ZoomIn, contentDescription = "تكبير", modifier = Modifier.size(19.dp))
                }
                IconButton(
                    onClick = { onZoomChange(1f) },
                    modifier = Modifier.testTag("zoom_reset_button")
                ) {
                    Icon(Icons.Outlined.FitScreen, contentDescription = "ملاءمة الشاشة", modifier = Modifier.size(19.dp))
                }
            }
        }

        // Multi-Select Bulk Delete Bar (appears only when user taps "تحديد")
        AnimatedVisibility(
            visible = isMultiSelectMode,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                shape = RoundedCornerShape(10.dp),
                color = InvoiceRedContainer,
                border = BorderStroke(1.dp, InvoiceRedNumber.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "محدد للحذف: ${selectedLineIndices.size}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = InvoiceRedNumber
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TextButton(onClick = onSelectAllFilledRows) {
                            Text("الكل", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { if (selectedLineIndices.isNotEmpty()) showDeleteSelectedConfirm = true },
                            enabled = selectedLineIndices.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = InvoiceRedNumber),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("delete_selected_rows_button")
                        ) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("حذف (${selectedLineIndices.size})", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = onToggleMultiSelectMode) {
                            Icon(Icons.Outlined.Close, contentDescription = "إلغاء التحديد", modifier = Modifier.size(19.dp))
                        }
                    }
                }
            }
        }

        // Compact Live Warehouse Summary Bar
        val totalFilled = invoice.filledItemsCount()
        val totalReceived = invoice.receivedItemsCount()
        if (!isMultiSelectMode && settings.showWarehouseCheckmarks && totalFilled > 0) {
            val allReceived = totalReceived == totalFilled
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 1.dp),
                shape = RoundedCornerShape(8.dp),
                color = if (allReceived) SuccessGreenContainer else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (allReceived) SuccessGreen else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (allReceived) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                            contentDescription = "حالة المخزن",
                            tint = if (allReceived) SuccessGreen else InvoiceRoyalBlue,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = if (allReceived) {
                                "نزل الكل للمخزن ($totalReceived/$totalFilled)"
                            } else {
                                "المخزن: $totalReceived / $totalFilled صنف"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (allReceived) SuccessGreen else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("warehouse_progress_label")
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onMarkAllReceived(!allReceived) }
                            .testTag("warehouse_mark_all_button"),
                        shape = RoundedCornerShape(7.dp),
                        color = if (allReceived) PaperWhite else SuccessGreenContainer
                    ) {
                        Text(
                            text = if (allReceived) "مسح" else "تحديد الكل",
                            color = SuccessGreen,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        // Contextual Active Row + Touch Arrow-Key Toolbar (works great with & without hardware keyboard)
        AnimatedVisibility(
            visible = !isMultiSelectMode && activeLineIndex != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            activeLineIndex?.let { rowIdx ->
                val isRightHalf = (rowIdx % (settings.rowsPerHalf * 2)) < settings.rowsPerHalf
                val rowInHalf = (rowIdx % settings.rowsPerHalf) + 1
                val activeLine = invoice.lines.getOrNull(rowIdx)
                val isReceived = activeLine?.isReceivedInWarehouse == true
                val currentCell = activeCell?.takeIf { it.lineIndex == rowIdx }
                    ?: ActiveCell(rowIdx, InvoiceCellField.DESCRIPTION)

                val fieldLabel = when (currentCell.field) {
                    InvoiceCellField.DESCRIPTION -> "التفاصيل"
                    InvoiceCellField.QTY -> "العدد"
                    InvoiceCellField.AMOUNT -> "المبلغ"
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, InvoiceRoyalBlue.copy(alpha = 0.25f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Always-visible compact context line so row/column never clips off-screen
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${if (isRightHalf) "يمين" else "يسار"} • سطر $rowInHalf • $fieldLabel",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("active_row_context_label")
                            )
                            if (settings.showWarehouseCheckmarks && activeLine != null && !activeLine.isBlank) {
                                Text(
                                    text = if (isReceived) "نزل للمخزن ✓" else "لم ينزل للمخزن",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isReceived) SuccessGreen else InvoiceRoyalBlue,
                                    modifier = Modifier.clickable { onToggleLineReceived(rowIdx) }
                                )
                            }
                        }

                        HorizontalDivider(
                            color = InvoiceRoyalBlue.copy(alpha = 0.14f),
                            thickness = 0.8.dp
                        )

                        // Exactly 7 evenly-spaced non-scrolling controls fitting cleanly inside 360dp
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            IconButton(
                                onClick = { onNavigateCell(currentCell, CellNavDirection.RIGHT) },
                                modifier = Modifier.testTag("nav_arrow_right")
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "خانة يمين", modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = { onNavigateCell(currentCell, CellNavDirection.LEFT) },
                                modifier = Modifier.testTag("nav_arrow_left")
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "خانة يسار", modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = { onNavigateCell(currentCell, CellNavDirection.UP) },
                                modifier = Modifier.testTag("nav_arrow_up")
                            ) {
                                Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "السطر الأعلى", modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = { onNavigateCell(currentCell, CellNavDirection.DOWN) },
                                modifier = Modifier.testTag("nav_arrow_down")
                            ) {
                                Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "السطر الأسفل", modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = { onNavigateCell(currentCell, CellNavDirection.ENTER_NEXT) },
                                modifier = Modifier.testTag("nav_arrow_next")
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.KeyboardTab, contentDescription = "التالي", tint = InvoiceRoyalBlue, modifier = Modifier.size(19.dp))
                            }
                            IconButton(
                                onClick = onInsertRowAbove,
                                modifier = Modifier.testTag("row_insert_button")
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = "إدراج سطر", modifier = Modifier.size(19.dp))
                            }
                            IconButton(
                                onClick = {
                                    if (activeLine != null && !activeLine.isBlank) {
                                        showDeleteRowConfirm = true
                                    } else {
                                        onDeleteRow()
                                    }
                                },
                                modifier = Modifier.testTag("row_delete_button")
                            ) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = "حذف السطر",
                                    tint = InvoiceRedNumber,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Scrollable + Zoomable LIVE EDITABLE INVOICE CANVAS
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val fitWidthDp = (maxWidth - 8.dp).coerceAtLeast(320.dp)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(verticalScroll)
                    .horizontalScroll(horizontalScroll)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                InvoiceSheet(
                    invoice = invoice,
                    pageIndex = pageIndex,
                    totalPages = totalPages,
                    settings = settings,
                    editable = true,
                    activeLineIndex = activeLineIndex,
                    activeCell = activeCell,
                    pendingFocusCell = pendingFocusCell,
                    isMultiSelectMode = isMultiSelectMode,
                    selectedLineIndices = selectedLineIndices,
                    customerSuggestions = customerSuggestions,
                    itemSuggestions = itemSuggestions,
                    onDateChange = onDateChange,
                    onInvoiceNumberChange = onInvoiceNumberChange,
                    onPaymentTypeChange = onPaymentTypeChange,
                    onCustomerNameChange = onCustomerNameChange,
                    onSelectLine = onSelectLine,
                    onSelectCell = onSelectCell,
                    onNavigateCell = onNavigateCell,
                    onConsumePendingFocus = onConsumePendingFocus,
                    onToggleRowSelection = onToggleRowSelection,
                    onUpdateLine = onUpdateLine,
                    onToggleLineReceived = onToggleLineReceived,
                    onAdvanceFromLine = onAdvanceFromLine,
                    modifier = Modifier.width(fitWidthDp * zoomScale)
                )
            }
        }
    }

    // Confirm deleting a single populated row
    if (showDeleteRowConfirm) {
        val desc = activeLineIndex?.let { invoice.lines.getOrNull(it)?.description }.orEmpty()
        AlertDialog(
            onDismissRequest = { showDeleteRowConfirm = false },
            title = { Text("حذف الصنف؟", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (desc.isNotBlank()) "سيتم حذف الصنف \"$desc\" وإعادة حساب الإجمالي فوراً."
                    else "سيتم حذف هذا السطر وإعادة حساب الإجمالي فوراً."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteRowConfirm = false
                        onDeleteRow()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = InvoiceRedNumber)
                ) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteRowConfirm = false }) { Text("إلغاء") }
            }
        )
    }

    // Confirm deleting multiple selected rows
    if (showDeleteSelectedConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteSelectedConfirm = false },
            title = { Text("حذف الأصناف المحددة؟", fontWeight = FontWeight.Bold) },
            text = { Text("سيتم حذف ${selectedLineIndices.size} صنف دفعة واحدة وإعادة حساب إجمالي الفاتورة.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteSelectedConfirm = false
                        onDeleteSelectedRows()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = InvoiceRedNumber)
                ) { Text("حذف المحدد") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteSelectedConfirm = false }) { Text("إلغاء") }
            }
        )
    }

    // Confirm deleting a page containing data
    showDeletePageConfirm?.let { targetPage ->
        val count = pageFilledItemsCount(targetPage)
        AlertDialog(
            onDismissRequest = { showDeletePageConfirm = null },
            title = { Text("حذف الصفحة ${targetPage + 1}؟", fontWeight = FontWeight.Bold) },
            text = { Text("تحتوي هذه الصفحة على $count صنف. سيتم حذف هذه الصفحة فقط دون التأثير على باقي الصفحات.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeletePageConfirm = null
                        onDeletePage(targetPage)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = InvoiceRedNumber)
                ) { Text("حذف الصفحة") }
            },
            dismissButton = {
                TextButton(onClick = { showDeletePageConfirm = null }) { Text("إلغاء") }
            }
        )
    }

    // Confirm deleting current invoice
    if (showDeleteInvoiceConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteInvoiceConfirm = false },
            title = { Text(if (invoice.id > 0L) "حذف الفاتورة؟" else "مسح الفاتورة الحالية؟", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (invoice.id > 0L) "سيتم حذف الفاتورة رقم #${invoice.invoiceNumber} نهائياً من السجل."
                    else "سيتم مسح الأصناف الحالية وفتح فاتورة فارغة جديدة."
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
}

@Composable
private fun QuickActionStrip(
    isSaving: Boolean,
    hasUnsavedChanges: Boolean,
    isMultiSelectMode: Boolean,
    canDeleteInvoice: Boolean,
    onNewInvoice: () -> Unit,
    onSaveInvoice: () -> Unit,
    onAddRow: () -> Unit,
    onToggleMultiSelect: () -> Unit,
    onDeleteInvoice: () -> Unit,
    onPrint: () -> Unit,
    onSavePdf: () -> Unit,
    onSavePng: () -> Unit,
    onShare: () -> Unit,
    onSettings: () -> Unit
) {
    val scroll = rememberScrollState()
    Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scroll)
                .padding(horizontal = 6.dp, vertical = 1.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
        ToolbarPillButton(
            label = if (isSaving) "جارٍ..." else if (hasUnsavedChanges) "حفظ*" else "حفظ",
            icon = Icons.Outlined.Save,
            containerColor = if (isSaving) InvoiceRoyalBlue.copy(alpha = 0.65f) else InvoiceRoyalBlue,
            contentColor = PaperWhite,
            enabled = !isSaving,
            tag = "action_save_invoice",
            onClick = onSaveInvoice
        )
        ToolbarPillButton(
            label = "سطر جديد",
            icon = Icons.Outlined.Add,
            containerColor = SuccessGreenContainer,
            contentColor = SuccessGreen,
            tag = "action_add_row",
            onClick = onAddRow
        )
        ToolbarPillButton(
            label = if (isMultiSelectMode) "إنهاء" else "تحديد",
            icon = Icons.Outlined.Checklist,
            containerColor = if (isMultiSelectMode) InvoiceRedContainer else MaterialTheme.colorScheme.surfaceVariant,
            contentColor = if (isMultiSelectMode) InvoiceRedNumber else MaterialTheme.colorScheme.onSurface,
            tag = "action_multi_select",
            onClick = onToggleMultiSelect
        )
        ToolbarPillButton(
            label = "جديدة",
            icon = Icons.AutoMirrored.Outlined.NoteAdd,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            tag = "action_new_invoice",
            onClick = onNewInvoice
        )
        ToolbarPillButton(
            label = "طباعة",
            icon = Icons.Outlined.Print,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tag = "action_print_invoice",
            onClick = onPrint
        )
        ToolbarPillButton(
            label = "PDF",
            icon = Icons.Outlined.PictureAsPdf,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tag = "action_save_pdf",
            onClick = onSavePdf
        )
        ToolbarPillButton(
            label = "صورة",
            icon = Icons.Outlined.Image,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tag = "action_save_png",
            onClick = onSavePng
        )
        ToolbarPillButton(
            label = "واتساب",
            icon = Icons.Outlined.Share,
            containerColor = WhatsAppGreen,
            contentColor = PaperWhite,
            tag = "action_share_whatsapp",
            onClick = onShare
        )
        if (canDeleteInvoice) {
            ToolbarPillButton(
                label = "حذف",
                icon = Icons.Outlined.DeleteOutline,
                containerColor = InvoiceRedContainer,
                contentColor = InvoiceRedNumber,
                tag = "action_delete_invoice",
                onClick = onDeleteInvoice
            )
        }
        ToolbarPillButton(
            label = "إعدادات",
            icon = Icons.Outlined.Settings,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tag = "action_open_settings",
            onClick = onSettings
        )
        }
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
            thickness = 0.7.dp
        )
    }
}

@Composable
private fun ToolbarPillButton(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    tag: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(36.dp)
            .widthIn(min = 56.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(9.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(PaddingValues(horizontal = 8.dp)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                color = contentColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Clip
            )
        }
    }
}
