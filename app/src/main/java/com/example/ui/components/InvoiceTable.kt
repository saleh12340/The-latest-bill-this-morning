package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ActiveCell
import com.example.data.AppSettings
import com.example.data.CatalogItemSuggestion
import com.example.data.CellNavDirection
import com.example.data.Invoice
import com.example.data.InvoiceCellField
import com.example.data.InvoiceLine
import com.example.data.formatAmount
import com.example.data.formatDigitsForDisplay
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InvoiceBlueContainer
import com.example.ui.theme.InvoiceRedContainer
import com.example.ui.theme.InvoiceRedNumber
import com.example.ui.theme.InvoiceRoyalBlue
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer

@Composable
fun InvoiceDualTableSection(
    invoice: Invoice,
    pageIndex: Int,
    settings: AppSettings,
    handwritingFont: FontFamily,
    inkColor: Color,
    editable: Boolean,
    activeLineIndex: Int?,
    activeCell: ActiveCell?,
    pendingFocusCell: ActiveCell?,
    isMultiSelectMode: Boolean,
    selectedLineIndices: Set<Int>,
    itemSuggestions: List<CatalogItemSuggestion>,
    onSelectLine: (Int) -> Unit,
    onSelectCell: (ActiveCell) -> Unit,
    onNavigateCell: (ActiveCell, CellNavDirection) -> Unit,
    onConsumePendingFocus: () -> Unit,
    onToggleRowSelection: (Int) -> Unit,
    onUpdateLine: (index: Int, qty: String?, description: String?, price: String?, manualTotal: String?) -> Unit,
    onToggleLineReceived: (Int) -> Unit,
    onAdvanceFromLine: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val rowsPerHalf = settings.rowsPerHalf.coerceIn(10, 30)
    val rightStart = pageIndex * rowsPerHalf * 2
    val leftStart = rightStart + rowsPerHalf

    val rightTotal = invoice.rightHalfTotal(pageIndex, rowsPerHalf, settings.roundingMode)
    val leftTotal = invoice.leftHalfTotal(pageIndex, rowsPerHalf, settings.roundingMode)
    val grandTotal = invoice.grandTotal(settings.roundingMode)
    val currencySuffix = if (settings.showCurrencyInTotals && settings.currencySymbol.isNotBlank()) {
        " ${settings.currencySymbol}"
    } else ""

    // FocusRequester registry for instant arrow/Enter jumps without dismissing the soft keyboard
    val focusRequesters = remember(pageIndex, rowsPerHalf) {
        mutableMapOf<ActiveCell, FocusRequester>()
    }
    fun requesterFor(cell: ActiveCell): FocusRequester =
        focusRequesters.getOrPut(cell) { FocusRequester() }

    LaunchedEffect(pendingFocusCell, pageIndex) {
        val target = pendingFocusCell ?: return@LaunchedEffect
        val pageStart = pageIndex * rowsPerHalf * 2
        val pageEnd = pageStart + rowsPerHalf * 2
        if (target.lineIndex in pageStart until pageEnd) {
            withFrameNanos { }
            runCatching { focusRequesters[target]?.requestFocus() }
            onConsumePendingFocus()
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(modifier = modifier.fillMaxWidth()) {
            // Dual-half side by side: LEFT half physically left, RIGHT half physically right
            Row(
                modifier = if (editable) {
                    Modifier
                        .fillMaxWidth()
                        .height((22 + 1 + rowsPerHalf * 26 + 2 + 19).dp)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                },
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                // Physical LEFT HALF (receives overflow after right half fills)
                InvoiceHalfTable(
                    startIndex = leftStart,
                    rowCount = rowsPerHalf,
                    lines = invoice.lines,
                    halfTotal = leftTotal,
                    settings = settings,
                    handwritingFont = handwritingFont,
                    inkColor = inkColor,
                    editable = editable,
                    activeLineIndex = activeLineIndex,
                    activeCell = activeCell,
                    isMultiSelectMode = isMultiSelectMode,
                    selectedLineIndices = selectedLineIndices,
                    itemSuggestions = itemSuggestions,
                    requesterFor = ::requesterFor,
                    onSelectLine = onSelectLine,
                    onSelectCell = onSelectCell,
                    onNavigateCell = onNavigateCell,
                    onToggleRowSelection = onToggleRowSelection,
                    onUpdateLine = onUpdateLine,
                    onToggleLineReceived = onToggleLineReceived,
                    onAdvanceFromLine = onAdvanceFromLine,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )

                // Physical RIGHT HALF (primary entry starts here like Arabic invoice pads)
                InvoiceHalfTable(
                    startIndex = rightStart,
                    rowCount = rowsPerHalf,
                    lines = invoice.lines,
                    halfTotal = rightTotal,
                    settings = settings,
                    handwritingFont = handwritingFont,
                    inkColor = inkColor,
                    editable = editable,
                    activeLineIndex = activeLineIndex,
                    activeCell = activeCell,
                    isMultiSelectMode = isMultiSelectMode,
                    selectedLineIndices = selectedLineIndices,
                    itemSuggestions = itemSuggestions,
                    requesterFor = ::requesterFor,
                    onSelectLine = onSelectLine,
                    onSelectCell = onSelectCell,
                    onNavigateCell = onNavigateCell,
                    onToggleRowSelection = onToggleRowSelection,
                    onUpdateLine = onUpdateLine,
                    onToggleLineReceived = onToggleLineReceived,
                    onAdvanceFromLine = onAdvanceFromLine,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }

            // Grand Total Bar directly beneath both halves
            if (settings.showGrandTotalBar) {
                Spacer(modifier = Modifier.height(3.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(6.dp),
                    color = InvoiceBlueContainer.copy(alpha = 0.25f),
                    border = BorderStroke(1.1.dp, InvoiceRoyalBlue)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val hasAnyTotal = invoice.lines.any { it.lineTotal(settings.roundingMode) != null }
                        val grandText = if (!hasAnyTotal) {
                            ""
                        } else {
                            formatAmount(grandTotal, settings.roundingMode, settings.useArabicDigits) + currencySuffix
                        }
                        Text(
                            text = grandText.ifBlank { "—" },
                            color = InvoiceRoyalBlue,
                            fontFamily = handwritingFont,
                            fontSize = 11.8.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("grand_total_value")
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "(الأصناف: ${formatDigitsForDisplay(invoice.filledItemsCount().toString(), settings.useArabicDigits)})",
                                color = InkBlack.copy(alpha = 0.72f),
                                fontFamily = CairoFontFamily,
                                fontSize = 7.sp,
                                style = TextStyle(textDirection = TextDirection.Rtl)
                            )
                            Text(
                                text = "الإجمالي العام",
                                color = InvoiceRoyalBlue,
                                fontFamily = CairoFontFamily,
                                fontSize = 8.8.sp,
                                fontWeight = FontWeight.Bold,
                                style = TextStyle(textDirection = TextDirection.Rtl)
                            )
                        }
                    }
                }
            }

            // Optional bank / payment details row
            if (settings.showPaymentDetails && settings.paymentDetailsText.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = settings.paymentDetailsText,
                    color = InkBlack,
                    fontFamily = CairoFontFamily,
                    fontSize = 6.5.sp,
                    textAlign = TextAlign.Center,
                    style = TextStyle(textDirection = TextDirection.Rtl),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PaperWhite.copy(alpha = 0.7f))
                        .padding(vertical = 1.dp)
                )
            }
        }
    }
}

@Composable
private fun InvoiceHalfTable(
    startIndex: Int,
    rowCount: Int,
    lines: List<InvoiceLine>,
    halfTotal: Double,
    settings: AppSettings,
    handwritingFont: FontFamily,
    inkColor: Color,
    editable: Boolean,
    activeLineIndex: Int?,
    activeCell: ActiveCell?,
    isMultiSelectMode: Boolean,
    selectedLineIndices: Set<Int>,
    itemSuggestions: List<CatalogItemSuggestion>,
    requesterFor: (ActiveCell) -> FocusRequester,
    onSelectLine: (Int) -> Unit,
    onSelectCell: (ActiveCell) -> Unit,
    onNavigateCell: (ActiveCell, CellNavDirection) -> Unit,
    onToggleRowSelection: (Int) -> Unit,
    onUpdateLine: (index: Int, qty: String?, description: String?, price: String?, manualTotal: String?) -> Unit,
    onToggleLineReceived: (Int) -> Unit,
    onAdvanceFromLine: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    // Simplified 3-column layout (Price column removed permanently): Description | Qty | Amount
    val showAmount = settings.showTotalColumn
    val descWeight = if (showAmount) 2.55f else 3.45f
    val qtyWeight = 0.68f
    val amountWeight = 1.05f

    Column(modifier = modifier) {
        // Double-bordered rounded header row
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp),
            shape = RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp),
            color = InvoiceBlueContainer.copy(alpha = 0.14f),
            border = BorderStroke(1.1.dp, InkBlack)
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                TableHeaderCell(
                    arLabel = "التفاصيـــــل",
                    enLabel = "Description",
                    modifier = Modifier
                        .weight(descWeight)
                        .fillMaxHeight()
                )
                VerticalTableDivider()
                TableHeaderCell(
                    arLabel = "العدد",
                    enLabel = "Qty.",
                    modifier = Modifier
                        .weight(qtyWeight)
                        .fillMaxHeight()
                )
                if (showAmount) {
                    VerticalTableDivider()
                    TableHeaderCell(
                        arLabel = "المبلغ",
                        enLabel = "Amount",
                        modifier = Modifier
                            .weight(amountWeight)
                            .fillMaxHeight()
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(1.dp))

        // Main rows box
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .border(1.1.dp, InkBlack)
        ) {
            for (offset in 0 until rowCount) {
                val globalIndex = startIndex + offset
                val line = lines.getOrNull(globalIndex) ?: InvoiceLine()
                val isSelectedRow = editable && activeLineIndex == globalIndex
                val isCheckedForDelete = isMultiSelectMode && globalIndex in selectedLineIndices
                val isLast = offset == rowCount - 1

                InvoiceGridRow(
                    globalIndex = globalIndex,
                    line = line,
                    showAmount = showAmount,
                    descWeight = descWeight,
                    qtyWeight = qtyWeight,
                    amountWeight = amountWeight,
                    settings = settings,
                    handwritingFont = handwritingFont,
                    inkColor = inkColor,
                    editable = editable,
                    isSelected = isSelectedRow,
                    activeCellField = activeCell?.takeIf { it.lineIndex == globalIndex }?.field,
                    isMultiSelectMode = isMultiSelectMode,
                    isCheckedForDelete = isCheckedForDelete,
                    isLast = isLast,
                    itemSuggestions = itemSuggestions,
                    requesterFor = requesterFor,
                    onSelect = { onSelectLine(globalIndex) },
                    onSelectField = { field -> onSelectCell(ActiveCell(globalIndex, field)) },
                    onNavigate = { field, dir -> onNavigateCell(ActiveCell(globalIndex, field), dir) },
                    onToggleRowSelection = { onToggleRowSelection(globalIndex) },
                    onUpdate = { q, d, p, m -> onUpdateLine(globalIndex, q, d, p, m) },
                    onToggleReceived = { onToggleLineReceived(globalIndex) },
                    onAdvance = { onAdvanceFromLine(globalIndex) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Half Total pill ("الإجمالي")
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(19.dp),
            shape = RoundedCornerShape(bottomStart = 5.dp, bottomEnd = 5.dp),
            color = Color.Transparent,
            border = BorderStroke(1.1.dp, InkBlack)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val anyCalculated = (startIndex until (startIndex + rowCount).coerceAtMost(lines.size))
                    .any { lines[it].lineTotal(settings.roundingMode) != null }
                val totalDisplay = if (anyCalculated) {
                    formatAmount(halfTotal, settings.roundingMode, settings.useArabicDigits) +
                        if (settings.showCurrencyInTotals && settings.currencySymbol.isNotBlank()) " ${settings.currencySymbol}" else ""
                } else ""

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = totalDisplay,
                        color = inkColor,
                        fontFamily = handwritingFont,
                        fontSize = (settings.invoiceFontSizeSp - 0.6f).coerceAtLeast(7.2f).sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                VerticalTableDivider()
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .fillMaxHeight()
                        .background(InvoiceBlueContainer.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "الإجمالي",
                        color = InkBlack,
                        fontFamily = CairoFontFamily,
                        fontSize = 7.2.sp,
                        fontWeight = FontWeight.Bold,
                        style = TextStyle(textDirection = TextDirection.Rtl)
                    )
                }
            }
        }
    }
}

@Composable
private fun TableHeaderCell(
    arLabel: String,
    enLabel: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 1.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = arLabel,
            color = InkBlack,
            fontFamily = CairoFontFamily,
            fontSize = 6.8.sp,
            lineHeight = 7.8.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            style = TextStyle(textDirection = TextDirection.Rtl),
            maxLines = 1,
            overflow = TextOverflow.Clip
        )
        Text(
            text = enLabel,
            color = InkBlack,
            fontFamily = FontFamily.Serif,
            fontSize = 5.8.sp,
            lineHeight = 6.8.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )
    }
}

@Composable
private fun VerticalTableDivider() {
    Box(
        modifier = Modifier
            .width(0.8.dp)
            .fillMaxHeight()
            .background(InkBlack)
    )
}

@Composable
private fun InvoiceGridRow(
    globalIndex: Int,
    line: InvoiceLine,
    showAmount: Boolean,
    descWeight: Float,
    qtyWeight: Float,
    amountWeight: Float,
    settings: AppSettings,
    handwritingFont: FontFamily,
    inkColor: Color,
    editable: Boolean,
    isSelected: Boolean,
    activeCellField: InvoiceCellField?,
    isMultiSelectMode: Boolean,
    isCheckedForDelete: Boolean,
    isLast: Boolean,
    itemSuggestions: List<CatalogItemSuggestion>,
    requesterFor: (ActiveCell) -> FocusRequester,
    onSelect: () -> Unit,
    onSelectField: (InvoiceCellField) -> Unit,
    onNavigate: (InvoiceCellField, CellNavDirection) -> Unit,
    onToggleRowSelection: () -> Unit,
    onUpdate: (qty: String?, description: String?, price: String?, manualTotal: String?) -> Unit,
    onToggleReceived: () -> Unit,
    onAdvance: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fontSize = if (editable) {
        settings.invoiceFontSizeSp.coerceIn(8f, 13.5f).sp
    } else {
        (settings.invoiceFontSizeSp * 0.76f).coerceIn(6.5f, 10f).sp
    }
    val numFontSize = if (editable) {
        (settings.invoiceFontSizeSp - 0.8f).coerceIn(7.5f, 12.5f).sp
    } else {
        (settings.invoiceFontSizeSp * 0.7f).coerceIn(6f, 9f).sp
    }
    val showCheckmark = if (editable) {
        !isMultiSelectMode && settings.showWarehouseCheckmarks && !line.isBlank
    } else {
        settings.includeWarehouseChecksInExport && !line.isBlank
    }
    val showMultiCheckbox = editable && isMultiSelectMode && !line.isBlank

    val rowBg = when {
        isCheckedForDelete -> InvoiceRedContainer.copy(alpha = 0.65f)
        isSelected -> InvoiceBlueContainer.copy(alpha = 0.42f)
        line.isReceivedInWarehouse && showCheckmark -> SuccessGreenContainer.copy(alpha = 0.48f)
        else -> Color.Transparent
    }

    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    LaunchedEffect(activeCellField) {
        if (activeCellField != null) {
            bringIntoViewRequester.bringIntoView()
        }
    }

    var descFocused by remember { mutableStateOf(false) }
    var descState by remember(globalIndex) {
        mutableStateOf(TextFieldValue(line.description, TextRange(line.description.length)))
    }
    LaunchedEffect(line.description) {
        if (descState.text != line.description) {
            descState = TextFieldValue(line.description, TextRange(line.description.length))
        }
    }

    val matchingItems = remember(line.description, itemSuggestions, descFocused) {
        if (!editable || !descFocused || isMultiSelectMode) {
            emptyList()
        } else {
            val q = line.description.trim()
            if (q.isEmpty()) emptyList()
            else itemSuggestions.filter { it.name.contains(q, ignoreCase = true) && it.name != q }.take(5)
        }
    }

    val leftPadDp = when {
        showMultiCheckbox || showCheckmark -> if (editable) 17.dp else 11.dp
        else -> 2.dp
    }

    Row(
        modifier = modifier
            .bringIntoViewRequester(bringIntoViewRequester)
            .background(rowBg)
            .clickable(enabled = editable) {
                if (isMultiSelectMode && !line.isBlank) {
                    onToggleRowSelection()
                } else {
                    onSelect()
                }
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Description cell with dotted bottom rule
        Box(
            modifier = Modifier
                .weight(descWeight)
                .fillMaxHeight()
                .background(
                    if (editable && activeCellField == InvoiceCellField.DESCRIPTION) {
                        InvoiceRoyalBlue.copy(alpha = 0.08f)
                    } else Color.Transparent
                ),
            contentAlignment = Alignment.Center
        ) {
            if (editable && !isMultiSelectMode) {
                BasicTextField(
                    value = descState,
                    onValueChange = { next ->
                        descState = next
                        if (next.text != line.description) {
                            onUpdate(null, next.text, null, null)
                        }
                    },
                    singleLine = true,
                    cursorBrush = SolidColor(InvoiceRoyalBlue),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(
                        onNext = { onNavigate(InvoiceCellField.DESCRIPTION, CellNavDirection.ENTER_NEXT) }
                    ),
                    textStyle = TextStyle(
                        color = inkColor,
                        fontFamily = handwritingFont,
                        fontSize = fontSize,
                        textAlign = TextAlign.Center,
                        textDirection = TextDirection.Rtl,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = leftPadDp, end = 3.dp, bottom = if (editable) 2.dp else 1.dp)
                        .focusRequester(requesterFor(ActiveCell(globalIndex, InvoiceCellField.DESCRIPTION)))
                        .onPreviewKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            when (event.key) {
                                Key.DirectionDown -> {
                                    onNavigate(InvoiceCellField.DESCRIPTION, CellNavDirection.DOWN)
                                    true
                                }
                                Key.DirectionUp -> {
                                    onNavigate(InvoiceCellField.DESCRIPTION, CellNavDirection.UP)
                                    true
                                }
                                Key.Enter, Key.NumPadEnter -> {
                                    onNavigate(InvoiceCellField.DESCRIPTION, CellNavDirection.ENTER_NEXT)
                                    true
                                }
                                Key.DirectionRight -> {
                                    val len = descState.text.length
                                    val sel = descState.selection
                                    val atEdgeOrEmpty = len == 0 || (sel.min == 0 && sel.max == len) || sel.max == len
                                    if (atEdgeOrEmpty) {
                                        onNavigate(InvoiceCellField.DESCRIPTION, CellNavDirection.RIGHT)
                                        true
                                    } else false
                                }
                                Key.DirectionLeft -> {
                                    val len = descState.text.length
                                    val sel = descState.selection
                                    val atEdgeOrEmpty = len == 0 || (sel.min == 0 && sel.max == len) || sel.min == 0
                                    if (atEdgeOrEmpty) {
                                        onNavigate(InvoiceCellField.DESCRIPTION, CellNavDirection.LEFT)
                                        true
                                    } else false
                                }
                                else -> false
                            }
                        }
                        .onFocusChanged { state ->
                            descFocused = state.isFocused
                            if (state.isFocused) onSelectField(InvoiceCellField.DESCRIPTION)
                        }
                        .testTag("cell_desc_$globalIndex")
                )
            } else {
                Text(
                    text = line.description,
                    color = inkColor,
                    fontFamily = handwritingFont,
                    fontSize = fontSize,
                    textAlign = TextAlign.Center,
                    style = TextStyle(
                        textDirection = TextDirection.Rtl,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = leftPadDp, end = 2.dp, bottom = 1.dp)
                )
            }

            // Multi-select checkbox (for bulk row deletion) OR Warehouse receiving checkbox
            val checkBoxSize = if (editable) 12.dp else 8.dp
            if (showMultiCheckbox) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 2.5.dp)
                        .width(checkBoxSize)
                        .height(checkBoxSize)
                        .background(
                            color = if (isCheckedForDelete) InvoiceRedNumber else PaperWhite,
                            shape = RoundedCornerShape(2.5.dp)
                        )
                        .border(
                            width = 0.9.dp,
                            color = if (isCheckedForDelete) InvoiceRedNumber else InkBlack.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(2.5.dp)
                        )
                        .clickable(onClick = onToggleRowSelection)
                        .testTag("cell_select_delete_$globalIndex"),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCheckedForDelete) {
                        Text(
                            text = "✓",
                            color = PaperWhite,
                            fontSize = 8.sp,
                            lineHeight = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                        )
                    }
                }
            } else if (showCheckmark) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 2.5.dp)
                        .width(checkBoxSize)
                        .height(checkBoxSize)
                        .background(
                            color = if (line.isReceivedInWarehouse) SuccessGreen else PaperWhite,
                            shape = RoundedCornerShape(2.5.dp)
                        )
                        .border(
                            width = 0.75.dp,
                            color = if (line.isReceivedInWarehouse) SuccessGreen else InkBlack.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(2.5.dp)
                        )
                        .clickable(enabled = editable, onClick = onToggleReceived)
                        .testTag("cell_warehouse_check_$globalIndex"),
                    contentAlignment = Alignment.Center
                ) {
                    if (line.isReceivedInWarehouse) {
                        Text(
                            text = "✓",
                            color = PaperWhite,
                            fontSize = if (editable) 8.sp else 6.sp,
                            lineHeight = if (editable) 8.sp else 6.sp,
                            fontWeight = FontWeight.ExtraBold,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                        )
                    }
                }
            }

            if (matchingItems.isNotEmpty()) {
                DropdownMenu(
                    expanded = true,
                    onDismissRequest = { descFocused = false },
                    modifier = Modifier.background(PaperWhite)
                ) {
                    matchingItems.forEach { item ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = item.name,
                                    fontFamily = CairoFontFamily,
                                    fontSize = 12.sp,
                                    style = TextStyle(textDirection = TextDirection.Rtl)
                                )
                            },
                            onClick = {
                                // Preserve catalog defaultPrice silently in line.price (hidden from table)
                                val nextPrice = line.price.ifBlank { item.defaultPrice }
                                descState = TextFieldValue(item.name, TextRange(item.name.length))
                                onUpdate(null, item.name, nextPrice.ifBlank { null }, null)
                                descFocused = false
                                onNavigate(InvoiceCellField.DESCRIPTION, CellNavDirection.ENTER_NEXT)
                            }
                        )
                    }
                }
            }

            if (!isLast) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.7.dp)
                        .align(Alignment.BottomCenter)
                ) {
                    drawLine(
                        color = InkBlack.copy(alpha = 0.72f),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, 0f),
                        strokeWidth = 0.9f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.2f, 2.2f), 0f)
                    )
                }
            }
        }

        VerticalTableDivider()

        // Qty cell (auto-selects all text on focus, full arrow-key navigation)
        NumericCell(
            rawValue = line.qty,
            displayValue = formatDigitsForDisplay(line.qty, settings.useArabicDigits),
            editable = editable && !isMultiSelectMode,
            isFocusedField = editable && activeCellField == InvoiceCellField.QTY,
            fontFamily = handwritingFont,
            fontSize = numFontSize,
            inkColor = inkColor,
            isLast = isLast,
            tag = "cell_qty_$globalIndex",
            focusRequester = requesterFor(ActiveCell(globalIndex, InvoiceCellField.QTY)),
            onFocus = { onSelectField(InvoiceCellField.QTY) },
            onValueChange = { onUpdate(it, null, null, null) },
            onNavigate = { dir -> onNavigate(InvoiceCellField.QTY, dir) },
            onNext = { onNavigate(InvoiceCellField.QTY, CellNavDirection.ENTER_NEXT) },
            modifier = Modifier
                .weight(qtyWeight)
                .fillMaxHeight()
        )

        // Editable Amount cell (replaces unit price column; supports direct entry OR legacy qty*price!)
        if (showAmount) {
            VerticalTableDivider()
            val editAmountText = line.amountInputText(settings.roundingMode)
            val displayAmountText = line.lineTotal(settings.roundingMode)?.let {
                formatAmount(it, settings.roundingMode, settings.useArabicDigits)
            } ?: ""
            NumericCell(
                rawValue = editAmountText,
                displayValue = displayAmountText,
                editable = editable && !isMultiSelectMode,
                isFocusedField = editable && activeCellField == InvoiceCellField.AMOUNT,
                fontFamily = handwritingFont,
                fontSize = numFontSize,
                inkColor = inkColor,
                isLast = isLast,
                tag = "cell_amount_$globalIndex",
                focusRequester = requesterFor(ActiveCell(globalIndex, InvoiceCellField.AMOUNT)),
                onFocus = { onSelectField(InvoiceCellField.AMOUNT) },
                onValueChange = { typed ->
                    // User directly entered the line amount; keep legacy unit price untouched unless cleared
                    onUpdate(null, null, null, typed)
                },
                onNavigate = { dir -> onNavigate(InvoiceCellField.AMOUNT, dir) },
                onNext = { onNavigate(InvoiceCellField.AMOUNT, CellNavDirection.ENTER_NEXT) },
                modifier = Modifier
                    .weight(amountWeight)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun NumericCell(
    rawValue: String,
    displayValue: String,
    editable: Boolean,
    isFocusedField: Boolean,
    fontFamily: FontFamily,
    fontSize: androidx.compose.ui.unit.TextUnit,
    inkColor: Color,
    isLast: Boolean,
    tag: String,
    focusRequester: FocusRequester,
    onFocus: () -> Unit,
    onValueChange: (String) -> Unit,
    onNavigate: (CellNavDirection) -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    var fieldState by remember(tag) {
        mutableStateOf(TextFieldValue(rawValue, TextRange(rawValue.length)))
    }
    var wasFocused by remember { mutableStateOf(false) }

    LaunchedEffect(rawValue) {
        if (fieldState.text != rawValue) {
            fieldState = TextFieldValue(
                text = rawValue,
                selection = if (wasFocused) TextRange(0, rawValue.length) else TextRange(rawValue.length)
            )
        }
    }

    Box(
        modifier = modifier
            .background(if (isFocusedField) InvoiceRoyalBlue.copy(alpha = 0.08f) else Color.Transparent),
        contentAlignment = Alignment.Center
    ) {
        if (editable) {
            BasicTextField(
                value = fieldState,
                onValueChange = { next ->
                    fieldState = next
                    if (next.text != rawValue) {
                        onValueChange(next.text)
                    }
                },
                singleLine = true,
                cursorBrush = SolidColor(InvoiceRoyalBlue),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(onNext = { onNext() }),
                textStyle = TextStyle(
                    color = inkColor,
                    fontFamily = fontFamily,
                    fontSize = fontSize,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 1.dp, end = 1.dp, bottom = 2.dp)
                    .focusRequester(focusRequester)
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (event.key) {
                            Key.DirectionDown -> {
                                onNavigate(CellNavDirection.DOWN)
                                true
                            }
                            Key.DirectionUp -> {
                                onNavigate(CellNavDirection.UP)
                                true
                            }
                            Key.DirectionLeft -> {
                                onNavigate(CellNavDirection.LEFT)
                                true
                            }
                            Key.DirectionRight -> {
                                onNavigate(CellNavDirection.RIGHT)
                                true
                            }
                            Key.Enter, Key.NumPadEnter -> {
                                onNext()
                                true
                            }
                            else -> false
                        }
                    }
                    .onFocusChanged { state ->
                        if (state.isFocused && !wasFocused) {
                            // Auto-select all text when entering a numeric cell for instant replacement
                            fieldState = TextFieldValue(
                                text = rawValue,
                                selection = TextRange(0, rawValue.length)
                            )
                            onFocus()
                        }
                        wasFocused = state.isFocused
                    }
                    .testTag(tag)
            )
        } else {
            Text(
                text = displayValue,
                color = inkColor,
                fontFamily = fontFamily,
                fontSize = fontSize,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Clip,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (!isLast) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.6.dp)
                    .align(Alignment.BottomCenter)
                    .background(InkBlack.copy(alpha = 0.72f))
            )
        }
    }
}
