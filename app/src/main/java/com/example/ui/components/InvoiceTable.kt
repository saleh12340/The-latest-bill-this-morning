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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppSettings
import com.example.data.CatalogItemSuggestion
import com.example.data.Invoice
import com.example.data.InvoiceLine
import com.example.data.formatAmount
import com.example.data.formatDigitsForDisplay
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InvoiceBlueContainer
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
    itemSuggestions: List<CatalogItemSuggestion>,
    onSelectLine: (Int) -> Unit,
    onUpdateLine: (index: Int, qty: String?, description: String?, price: String?) -> Unit,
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

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(modifier = modifier.fillMaxWidth()) {
            // Dual-half side by side: LEFT half physically left, RIGHT half physically right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(2.5.dp)
            ) {
                // Physical LEFT HALF (receives overflow after right half fills!)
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
                    itemSuggestions = itemSuggestions,
                    onSelectLine = onSelectLine,
                    onUpdateLine = onUpdateLine,
                    onToggleLineReceived = onToggleLineReceived,
                    onAdvanceFromLine = onAdvanceFromLine,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )

                // Physical RIGHT HALF (primary entry starts here just like Arabic pads!)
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
                    itemSuggestions = itemSuggestions,
                    onSelectLine = onSelectLine,
                    onUpdateLine = onUpdateLine,
                    onToggleLineReceived = onToggleLineReceived,
                    onAdvanceFromLine = onAdvanceFromLine,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }

            // Optional Grand Total Bar directly beneath both halves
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
                        val grandText = if (grandTotal == 0.0 && invoice.lines.none { it.lineTotal(settings.roundingMode) != null }) {
                            ""
                        } else {
                            formatAmount(grandTotal, settings.roundingMode, settings.useArabicDigits) + currencySuffix
                        }
                        Text(
                            text = grandText.ifBlank { "—" },
                            color = InvoiceRoyalBlue,
                            fontFamily = handwritingFont,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("grand_total_value")
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "(عدد الأصناف: ${formatDigitsForDisplay(invoice.filledItemsCount().toString(), settings.useArabicDigits)})",
                                color = InkBlack.copy(alpha = 0.72f),
                                fontFamily = CairoFontFamily,
                                fontSize = 6.8.sp,
                                style = TextStyle(textDirection = TextDirection.Rtl)
                            )
                            Text(
                                text = "الإجمالي العام",
                                color = InvoiceRoyalBlue,
                                fontFamily = CairoFontFamily,
                                fontSize = 8.5.sp,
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
    itemSuggestions: List<CatalogItemSuggestion>,
    onSelectLine: (Int) -> Unit,
    onUpdateLine: (index: Int, qty: String?, description: String?, price: String?) -> Unit,
    onToggleLineReceived: (Int) -> Unit,
    onAdvanceFromLine: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val showPrice = settings.showPriceColumn
    val showTotal = settings.showTotalColumn

    // Dynamic column weights matching original Arabic invoice layout (Description widest on left, numeric columns on right)
    val descWeight = when {
        showPrice && showTotal -> 2.15f
        showPrice || showTotal -> 2.65f
        else -> 3.4f
    }
    val qtyWeight = 0.72f
    val priceWeight = 0.85f
    val totalWeight = 0.95f

    Column(modifier = modifier) {
        // Double-bordered rounded header row matching the printed template
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp),
            shape = RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp),
            color = Color.Transparent,
            border = BorderStroke(1.1.dp, InkBlack)
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                // LEFT: Description
                TableHeaderCell(
                    arLabel = "التفاصيـــــل",
                    enLabel = "Description",
                    modifier = Modifier
                        .weight(descWeight)
                        .fillMaxHeight()
                )
                VerticalTableDivider()
                // Qty
                TableHeaderCell(
                    arLabel = "العدد",
                    enLabel = "Qty.",
                    modifier = Modifier
                        .weight(qtyWeight)
                        .fillMaxHeight()
                )
                if (showPrice) {
                    VerticalTableDivider()
                    TableHeaderCell(
                        arLabel = "السعر",
                        enLabel = "Price",
                        modifier = Modifier
                            .weight(priceWeight)
                            .fillMaxHeight()
                    )
                }
                if (showTotal) {
                    VerticalTableDivider()
                    TableHeaderCell(
                        arLabel = "الإجمالي",
                        enLabel = "Total",
                        modifier = Modifier
                            .weight(totalWeight)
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
                val isSelected = editable && activeLineIndex == globalIndex
                val isLast = offset == rowCount - 1

                InvoiceGridRow(
                    globalIndex = globalIndex,
                    line = line,
                    showPrice = showPrice,
                    showTotal = showTotal,
                    descWeight = descWeight,
                    qtyWeight = qtyWeight,
                    priceWeight = priceWeight,
                    totalWeight = totalWeight,
                    settings = settings,
                    handwritingFont = handwritingFont,
                    inkColor = inkColor,
                    editable = editable,
                    isSelected = isSelected,
                    isLast = isLast,
                    itemSuggestions = itemSuggestions,
                    onSelect = { onSelectLine(globalIndex) },
                    onUpdate = { q, d, p -> onUpdateLine(globalIndex, q, d, p) },
                    onToggleReceived = { onToggleLineReceived(globalIndex) },
                    onAdvance = { onAdvanceFromLine(globalIndex) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Half Total pill matching original template bottom box ("الإجمالي")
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
                        fontSize = (settings.invoiceFontSizeSp - 0.8f).coerceAtLeast(7f).sp,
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
            fontSize = 6.4.sp,
            lineHeight = 7.5.sp,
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
    showPrice: Boolean,
    showTotal: Boolean,
    descWeight: Float,
    qtyWeight: Float,
    priceWeight: Float,
    totalWeight: Float,
    settings: AppSettings,
    handwritingFont: FontFamily,
    inkColor: Color,
    editable: Boolean,
    isSelected: Boolean,
    isLast: Boolean,
    itemSuggestions: List<CatalogItemSuggestion>,
    onSelect: () -> Unit,
    onUpdate: (qty: String?, description: String?, price: String?) -> Unit,
    onToggleReceived: () -> Unit,
    onAdvance: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fontSize = settings.invoiceFontSizeSp.coerceIn(7f, 15f).sp
    val numFontSize = (settings.invoiceFontSizeSp - 1.2f).coerceIn(6.5f, 13f).sp
    val showCheckmark = if (editable) {
        settings.showWarehouseCheckmarks && !line.isBlank
    } else {
        settings.includeWarehouseChecksInExport && !line.isBlank
    }
    val rowBg = when {
        isSelected -> InvoiceBlueContainer.copy(alpha = 0.42f)
        line.isReceivedInWarehouse && showCheckmark -> SuccessGreenContainer.copy(alpha = 0.48f)
        else -> Color.Transparent
    }

    var descFocused by remember { mutableStateOf(false) }
    val matchingItems = remember(line.description, itemSuggestions, descFocused) {
        if (!editable || !descFocused) {
            emptyList()
        } else {
            val q = line.description.trim()
            if (q.isEmpty()) emptyList()
            else itemSuggestions.filter { it.name.contains(q, ignoreCase = true) && it.name != q }.take(5)
        }
    }

    Row(
        modifier = modifier
            .background(rowBg)
            .clickable(enabled = editable) { onSelect() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Description cell with dotted bottom rule matching printed pad
        Box(
            modifier = Modifier
                .weight(descWeight)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center
        ) {
            if (editable) {
                BasicTextField(
                    value = line.description,
                    onValueChange = { onUpdate(null, it, null) },
                    singleLine = true,
                    cursorBrush = SolidColor(InvoiceRoyalBlue),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { onAdvance() }),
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
                        .padding(start = if (showCheckmark) 15.dp else 2.dp, end = 2.dp)
                        .onFocusChanged { state ->
                            descFocused = state.isFocused
                            if (state.isFocused) onSelect()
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
                        .padding(start = if (showCheckmark) 15.dp else 2.dp, end = 2.dp)
                )
            }

            if (showCheckmark) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 1.5.dp)
                        .width(12.dp)
                        .height(12.dp)
                        .background(
                            color = if (line.isReceivedInWarehouse) SuccessGreen else PaperWhite.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(3.dp)
                        )
                        .border(
                            width = 0.8.dp,
                            color = if (line.isReceivedInWarehouse) SuccessGreen else InkBlack.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(3.dp)
                        )
                        .clickable(enabled = editable, onClick = onToggleReceived)
                        .testTag("cell_warehouse_check_$globalIndex"),
                    contentAlignment = Alignment.Center
                ) {
                    if (line.isReceivedInWarehouse) {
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
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = item.name,
                                        fontFamily = CairoFontFamily,
                                        fontSize = 12.sp,
                                        style = TextStyle(textDirection = TextDirection.Rtl)
                                    )
                                    if (item.defaultPrice.isNotBlank()) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = item.defaultPrice,
                                            fontSize = 11.sp,
                                            color = InvoiceRoyalBlue
                                        )
                                    }
                                }
                            },
                            onClick = {
                                val nextPrice = line.price.ifBlank { item.defaultPrice }
                                onUpdate(null, item.name, nextPrice.ifBlank { null })
                                descFocused = false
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

        // Qty cell
        NumericCell(
            value = line.qty,
            displayValue = formatDigitsForDisplay(line.qty, settings.useArabicDigits),
            editable = editable,
            fontFamily = handwritingFont,
            fontSize = numFontSize,
            inkColor = inkColor,
            isLast = isLast,
            tag = "cell_qty_$globalIndex",
            onFocus = onSelect,
            onValueChange = { onUpdate(it, null, null) },
            onNext = onAdvance,
            modifier = Modifier
                .weight(qtyWeight)
                .fillMaxHeight()
        )

        // Optional Price cell
        if (showPrice) {
            VerticalTableDivider()
            NumericCell(
                value = line.price,
                displayValue = formatDigitsForDisplay(line.price, settings.useArabicDigits),
                editable = editable,
                fontFamily = handwritingFont,
                fontSize = numFontSize,
                inkColor = inkColor,
                isLast = isLast,
                tag = "cell_price_$globalIndex",
                onFocus = onSelect,
                onValueChange = { onUpdate(null, null, it) },
                onNext = onAdvance,
                modifier = Modifier
                    .weight(priceWeight)
                    .fillMaxHeight()
            )
        }

        // Optional Total Amount cell (auto-calculated!)
        if (showTotal) {
            VerticalTableDivider()
            val computed = line.lineTotal(settings.roundingMode)
            val totalStr = computed?.let {
                formatAmount(it, settings.roundingMode, settings.useArabicDigits)
            } ?: ""
            Box(
                modifier = Modifier
                    .weight(totalWeight)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = totalStr,
                    color = inkColor,
                    fontFamily = handwritingFont,
                    fontSize = numFontSize,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 1.dp)
                )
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
    }
}

@Composable
private fun NumericCell(
    value: String,
    displayValue: String,
    editable: Boolean,
    fontFamily: FontFamily,
    fontSize: androidx.compose.ui.unit.TextUnit,
    inkColor: Color,
    isLast: Boolean,
    tag: String,
    onFocus: () -> Unit,
    onValueChange: (String) -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        if (editable) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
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
                    textAlign = TextAlign.Center,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 1.dp)
                    .onFocusChanged { if (it.isFocused) onFocus() }
                    .testTag(tag)
            )
        } else {
            Text(
                text = displayValue,
                color = inkColor,
                fontFamily = fontFamily,
                fontSize = fontSize,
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
