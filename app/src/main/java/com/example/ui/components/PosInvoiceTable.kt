package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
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
import com.example.data.AppSettings
import com.example.data.CatalogItemSuggestion
import com.example.data.InvoiceLine
import com.example.data.PosActiveCell
import com.example.data.PosCellField
import com.example.data.PosNavDirection
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InvoiceBlueContainer
import com.example.ui.theme.InvoiceRedNumber
import com.example.ui.theme.InvoiceRoyalBlue
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer

/**
 * High-speed, strict-RTL invoice entry table.
 * Physically LEFT -> RIGHT: [ حذف | الإجمالي | الكمية | اسم الصنف | # ]
 * RTL reading & keyboard entry sequence (RIGHT -> LEFT):
 *   التفاصيل -> الكمية -> الإجمالي -> next row التفاصيل (auto-new row on last!).
 */
@Composable
fun PosInvoiceTable(
    lines: List<InvoiceLine>,
    settings: AppSettings,
    activeCell: PosActiveCell?,
    pendingFocusCell: PosActiveCell?,
    itemSuggestions: List<CatalogItemSuggestion>,
    onSelectCell: (PosActiveCell?) -> Unit,
    onConsumePendingFocus: () -> Unit,
    onUpdateLine: (lineId: String, description: String?, qty: String?, total: String?) -> Unit,
    onNavigateCell: (fromLineId: String, fromField: PosCellField, direction: PosNavDirection) -> Unit,
    onAppendRow: () -> Unit,
    onDeleteRow: (lineId: String) -> Unit,
    onToggleReceived: (lineId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val focusRequesters = remember { mutableStateMapOf<PosActiveCell, FocusRequester>() }

    fun requesterFor(lineId: String, field: PosCellField): FocusRequester {
        val key = PosActiveCell(lineId, field)
        return focusRequesters.getOrPut(key) { FocusRequester() }
    }

    LaunchedEffect(lines) {
        val validIds = lines.mapTo(HashSet()) { it.id }
        focusRequesters.keys.removeAll { it.lineId !in validIds }
    }

    LaunchedEffect(pendingFocusCell, lines.size) {
        val target = pendingFocusCell ?: return@LaunchedEffect
        val targetIndex = lines.indexOfFirst { it.id == target.lineId }
        if (targetIndex < 0) return@LaunchedEffect

        listState.animateScrollToItem(targetIndex)
        var focused = false
        repeat(3) {
            if (!focused) {
                withFrameNanos { }
                val requester = focusRequesters[target]
                if (requester != null) {
                    focused = runCatching {
                        requester.requestFocus()
                        true
                    }.getOrDefault(false)
                }
            }
        }
        onConsumePendingFocus()
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .background(PaperWhite)
        ) {
            // Column header: physically LEFT -> RIGHT = حذف | الإجمالي | الكمية | التفاصيل | #
            PosTableHeader()

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("pos_invoice_list"),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                itemsIndexed(
                    items = lines,
                    key = { _, line -> line.id }
                ) { index, line ->
                    val isActiveRow = activeCell?.lineId == line.id
                    PosItemRow(
                        rowNumber = index + 1,
                        line = line,
                        settings = settings,
                        isActiveRow = isActiveRow,
                        activeField = activeCell?.takeIf { it.lineId == line.id }?.field,
                        itemSuggestions = itemSuggestions,
                        requesterFor = { field -> requesterFor(line.id, field) },
                        onFocusField = { field -> onSelectCell(PosActiveCell(line.id, field)) },
                        onUpdateDescription = { onUpdateLine(line.id, it, null, null) },
                        onUpdateQty = { onUpdateLine(line.id, null, it, null) },
                        onUpdateTotal = { onUpdateLine(line.id, null, null, it) },
                        onPickSuggestion = { name ->
                            onUpdateLine(line.id, name, null, null)
                            onNavigateCell(line.id, PosCellField.DESCRIPTION, PosNavDirection.NEXT)
                        },
                        onNavigate = { field, dir -> onNavigateCell(line.id, field, dir) },
                        onDelete = { onDeleteRow(line.id) },
                        onToggleReceived = { onToggleReceived(line.id) }
                    )
                    HorizontalDivider(
                        color = if (isActiveRow) InvoiceRoyalBlue.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                        thickness = if (isActiveRow) 1.dp else 0.7.dp
                    )
                }

                item(key = "append_row_footer") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        TextButton(
                            onClick = onAppendRow,
                            modifier = Modifier.testTag("pos_add_row_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "إضافة صف جديد",
                                tint = InvoiceRoyalBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "إضافة صف جديد",
                                fontFamily = CairoFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = InvoiceRoyalBlue
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PosTableHeader() {
    Surface(
        color = InvoiceRoyalBlue,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                 .height(40.dp)
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeaderCell(
                label = "#",
                alignment = TextAlign.Center,
                modifier = Modifier.width(32.dp)
            )
            HeaderDivider()
            HeaderCell(
                label = "اسم الصنف",
                alignment = TextAlign.Start,
                modifier = Modifier
                     .weight(2.45f)
                    .padding(horizontal = 7.dp)
            )
            HeaderDivider()
            HeaderCell(
                label = "الكمية",
                alignment = TextAlign.Center,
                modifier = Modifier.weight(0.9f)
            )
            HeaderDivider()
            HeaderCell(
                label = "الإجمالي",
                alignment = TextAlign.Center,
                modifier = Modifier.weight(1.2f)
            )
            HeaderDivider()
            Box(
                modifier = Modifier.width(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "حذف",
                    color = PaperWhite,
                    fontFamily = CairoFontFamily,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun HeaderCell(
    label: String,
    alignment: TextAlign,
    modifier: Modifier = Modifier
) {
    Text(
        text = label,
        color = PaperWhite,
        fontFamily = CairoFontFamily,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        textAlign = alignment,
        maxLines = 1,
        overflow = TextOverflow.Clip,
        modifier = modifier
    )
}

@Composable
private fun HeaderDivider() {
    Box(
        modifier = Modifier
            .width(0.7.dp)
            .fillMaxHeight(0.6f)
            .background(PaperWhite.copy(alpha = 0.3f))
    )
}

@Composable
private fun PosItemRow(
    rowNumber: Int,
    line: InvoiceLine,
    settings: AppSettings,
    isActiveRow: Boolean,
    activeField: PosCellField?,
    itemSuggestions: List<CatalogItemSuggestion>,
    requesterFor: (PosCellField) -> FocusRequester,
    onFocusField: (PosCellField) -> Unit,
    onUpdateDescription: (String) -> Unit,
    onUpdateQty: (String) -> Unit,
    onUpdateTotal: (String) -> Unit,
    onPickSuggestion: (name: String) -> Unit,
    onNavigate: (PosCellField, PosNavDirection) -> Unit,
    onDelete: () -> Unit,
    onToggleReceived: () -> Unit
) {
    val showReceivedState = settings.showWarehouseCheckmarks && !line.isBlank
    val rowBackground = when {
        isActiveRow -> InvoiceBlueContainer.copy(alpha = 0.42f)
        showReceivedState && line.isReceivedInWarehouse -> SuccessGreenContainer.copy(alpha = 0.55f)
        rowNumber % 2 == 0 -> Color(0xFFF8FAFC)
        else -> PaperWhite
    }

    val editableTotal = line.amountInputText(settings.roundingMode)

    Row(
        modifier = Modifier
            .fillMaxWidth()
             .heightIn(min = 56.dp)
            .background(rowBackground)
            .then(
                if (isActiveRow) Modifier.border(BorderStroke(1.dp, InvoiceRoyalBlue.copy(alpha = 0.4f)))
                else Modifier
            )
            .testTag("pos_row_${rowNumber - 1}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Active row indicator bar on right (Start) edge in RTL
        Box(
            modifier = Modifier
                .width(if (isActiveRow) 3.dp else 0.dp)
                 .height(56.dp)
                .background(if (isActiveRow) InvoiceRoyalBlue else Color.Transparent)
        )

        // 1. Row Number (#) - Non-editable, skipped by keyboard; tap toggles warehouse check on filled rows
        Box(
            modifier = Modifier
                 .width(if (isActiveRow) 26.dp else 28.dp)
                .height(56.dp)
                .clickable(
                    enabled = showReceivedState,
                    role = Role.Checkbox,
                    onClick = onToggleReceived
                )
                .semantics {
                    contentDescription = if (showReceivedState && line.isReceivedInWarehouse) {
                        "صف $rowNumber نزل للمخزن"
                    } else {
                        "صف رقم $rowNumber"
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (showReceivedState && line.isReceivedInWarehouse) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = SuccessGreen,
                    modifier = Modifier.size(22.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = "نزل للمخزن",
                            tint = PaperWhite,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            } else {
                Text(
                    text = rowNumber.toString(),
                    fontFamily = CairoFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = if (isActiveRow) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isActiveRow) InvoiceRoyalBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        RowVerticalDivider()

        // 2. Details (التفاصيل) - Aligned START (Right in RTL), Text keyboard, Next -> Qty
        PosDescriptionCell(
            rowNumber = rowNumber,
            value = line.description,
            isFocused = activeField == PosCellField.DESCRIPTION,
            itemSuggestions = itemSuggestions,
            focusRequester = requesterFor(PosCellField.DESCRIPTION),
            onFocus = { onFocusField(PosCellField.DESCRIPTION) },
            onValueChange = onUpdateDescription,
            onPickSuggestion = onPickSuggestion,
            onNavigate = { dir -> onNavigate(PosCellField.DESCRIPTION, dir) },
            modifier = Modifier
                 .weight(2.45f)
                .heightIn(min = 56.dp)
        )

        RowVerticalDivider()

        // 3. Quantity (الكمية) - Centered, Decimal keyboard, Select All on Focus, Next -> Total
        PosNumericCell(
            value = line.qty,
            placeholder = "0",
            isFocused = activeField == PosCellField.QTY,
            textColor = InkBlack,
            focusRequester = requesterFor(PosCellField.QTY),
            tag = "pos_qty_${rowNumber - 1}",
            contentDesc = "كمية الصف $rowNumber",
            onFocus = { onFocusField(PosCellField.QTY) },
            onValueChange = onUpdateQty,
            onNavigate = { dir -> onNavigate(PosCellField.QTY, dir) },
            modifier = Modifier
                 .weight(0.9f)
                .heightIn(min = 56.dp)
        )

        RowVerticalDivider()

        // 4. Total (الإجمالي) - Centered, Decimal keyboard, Select All on Focus, Next -> Auto-New Row / Next Row التفاصيل
        PosNumericCell(
            value = editableTotal,
            placeholder = "0",
            isFocused = activeField == PosCellField.TOTAL,
            textColor = InvoiceRoyalBlue,
            focusRequester = requesterFor(PosCellField.TOTAL),
            tag = "pos_total_${rowNumber - 1}",
            contentDesc = "إجمالي الصف $rowNumber",
            onFocus = { onFocusField(PosCellField.TOTAL) },
            onValueChange = onUpdateTotal,
            onNavigate = { dir -> onNavigate(PosCellField.TOTAL, dir) },
            modifier = Modifier
                 .weight(1.2f)
                .heightIn(min = 56.dp)
        )

        RowVerticalDivider()

        // 5. Quick Delete Button - 48dp touch target, skipped by keyboard
        IconButton(
            onClick = onDelete,
            modifier = Modifier
                .size(42.dp)
                .testTag("pos_delete_${rowNumber - 1}")
        ) {
            Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = "حذف الصف $rowNumber",
                tint = if (line.isBlank) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                else InvoiceRedNumber,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun RowVerticalDivider() {
    Box(
        modifier = Modifier
            .width(0.6.dp)
            .height(34.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    )
}

@Composable
private fun PosDescriptionCell(
    rowNumber: Int,
    value: String,
    isFocused: Boolean,
    itemSuggestions: List<CatalogItemSuggestion>,
    focusRequester: FocusRequester,
    onFocus: () -> Unit,
    onValueChange: (String) -> Unit,
    onPickSuggestion: (name: String) -> Unit,
    onNavigate: (PosNavDirection) -> Unit,
    modifier: Modifier = Modifier
) {
    var fieldState by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    var focusedLocal by remember { mutableStateOf(false) }

    LaunchedEffect(value) {
        if (fieldState.text != value) {
            fieldState = TextFieldValue(value, TextRange(value.length))
        }
    }

    val suggestions = remember(value, itemSuggestions, focusedLocal) {
        if (!focusedLocal) emptyList()
        else {
            val q = value.trim()
            if (q.isEmpty()) emptyList()
            else itemSuggestions.filter { it.name.contains(q, ignoreCase = true) && it.name != q }.take(4)
        }
    }

    Box(
        modifier = modifier
            .clickable { runCatching { focusRequester.requestFocus() } }
            .padding(horizontal = 4.dp, vertical = 5.dp)
            .background(
                color = if (isFocused) InvoiceRoyalBlue.copy(alpha = 0.10f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
                shape = RoundedCornerShape(8.dp)
            )
            .then(if (isFocused) Modifier.border(BorderStroke(1.dp, InvoiceRoyalBlue), RoundedCornerShape(8.dp)) else Modifier),
        contentAlignment = Alignment.CenterStart
    ) {
        if (fieldState.text.isEmpty() && !focusedLocal) {
            Text(
                text = "اسم الصنف...",
                fontFamily = CairoFontFamily,
                fontSize = 12.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f),
                textAlign = TextAlign.Start,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }

        BasicTextField(
            value = fieldState,
            onValueChange = { next ->
                fieldState = next
                if (next.text != value) onValueChange(next.text)
            },
            singleLine = true,
            cursorBrush = SolidColor(InvoiceRoyalBlue),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(
                onNext = { onNavigate(PosNavDirection.NEXT) }
            ),
            textStyle = TextStyle(
                color = InkBlack,
                fontFamily = CairoFontFamily,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Start,
                textDirection = TextDirection.Rtl,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .semantics { contentDescription = "تفاصيل الصف $rowNumber" }
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.Enter, Key.NumPadEnter -> {
                            onNavigate(PosNavDirection.NEXT)
                            true
                        }
                        Key.Tab -> {
                            onNavigate(if (event.isShiftPressed) PosNavDirection.PREV else PosNavDirection.NEXT)
                            true
                        }
                        Key.DirectionDown -> {
                            onNavigate(PosNavDirection.DOWN)
                            true
                        }
                        Key.DirectionUp -> {
                            onNavigate(PosNavDirection.UP)
                            true
                        }
                        Key.DirectionLeft -> {
                            val len = fieldState.text.length
                            val sel = fieldState.selection
                            if (len == 0 || (sel.min == 0 && sel.max == len) || sel.min == 0) {
                                onNavigate(PosNavDirection.NEXT)
                                true
                            } else false
                        }
                        else -> false
                    }
                }
                .onFocusChanged { state ->
                    focusedLocal = state.isFocused
                    if (state.isFocused) onFocus()
                }
                .testTag("pos_desc_${rowNumber - 1}")
        )

        if (suggestions.isNotEmpty()) {
            DropdownMenu(
                expanded = true,
                onDismissRequest = { focusedLocal = false },
                modifier = Modifier.background(PaperWhite)
            ) {
                suggestions.forEach { item ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = item.name,
                                fontFamily = CairoFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = InkBlack
                            )
                        },
                        onClick = {
                            fieldState = TextFieldValue(item.name, TextRange(item.name.length))
                            focusedLocal = false
                            onPickSuggestion(item.name)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PosNumericCell(
    value: String,
    placeholder: String,
    isFocused: Boolean,
    textColor: Color,
    focusRequester: FocusRequester,
    tag: String,
    contentDesc: String,
    onFocus: () -> Unit,
    onValueChange: (String) -> Unit,
    onNavigate: (PosNavDirection) -> Unit,
    modifier: Modifier = Modifier
) {
    var fieldState by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    var wasFocused by remember { mutableStateOf(false) }
    var selectAllToken by remember { mutableIntStateOf(0) }

    LaunchedEffect(value) {
        if (fieldState.text != value) {
            fieldState = TextFieldValue(
                text = value,
                selection = TextRange(value.length)
            )
        }
    }

    LaunchedEffect(selectAllToken) {
        if (selectAllToken > 0 && wasFocused) {
            withFrameNanos { }
            fieldState = fieldState.copy(selection = TextRange(0, fieldState.text.length))
        }
    }

    Box(
        modifier = modifier
            .clickable { runCatching { focusRequester.requestFocus() } }
            .padding(horizontal = 3.dp, vertical = 5.dp)
            .background(
                color = if (isFocused) InvoiceRoyalBlue.copy(alpha = 0.10f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
                shape = RoundedCornerShape(8.dp)
            )
            .then(if (isFocused) Modifier.border(BorderStroke(1.dp, InvoiceRoyalBlue), RoundedCornerShape(8.dp)) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (fieldState.text.isEmpty() && !wasFocused) {
            Text(
                text = placeholder,
                fontFamily = CairoFontFamily,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.fillMaxWidth()
            )
        }

        BasicTextField(
            value = fieldState,
            onValueChange = { next ->
                fieldState = next
                if (next.text != value) onValueChange(next.text)
            },
            singleLine = true,
            cursorBrush = SolidColor(InvoiceRoyalBlue),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(
                onNext = { onNavigate(PosNavDirection.NEXT) },
                onDone = { onNavigate(PosNavDirection.NEXT) }
            ),
            textStyle = TextStyle(
                color = textColor,
                fontFamily = CairoFontFamily,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .semantics { contentDescription = contentDesc }
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.Enter, Key.NumPadEnter -> {
                            onNavigate(PosNavDirection.NEXT)
                            true
                        }
                        Key.Tab -> {
                            onNavigate(if (event.isShiftPressed) PosNavDirection.PREV else PosNavDirection.NEXT)
                            true
                        }
                        Key.DirectionDown -> {
                            onNavigate(PosNavDirection.DOWN)
                            true
                        }
                        Key.DirectionUp -> {
                            onNavigate(PosNavDirection.UP)
                            true
                        }
                        Key.DirectionLeft -> {
                            onNavigate(PosNavDirection.NEXT)
                            true
                        }
                        Key.DirectionRight -> {
                            onNavigate(PosNavDirection.PREV)
                            true
                        }
                        else -> false
                    }
                }
                .onFocusChanged { state ->
                    if (state.isFocused && !wasFocused) {
                        fieldState = TextFieldValue(
                            text = value,
                            selection = TextRange(0, value.length)
                        )
                        selectAllToken++
                        onFocus()
                    }
                    wasFocused = state.isFocused
                }
                .testTag(tag)
        )
    }
}
