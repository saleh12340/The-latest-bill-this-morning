package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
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
import com.example.data.formatDigitsForDisplay
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InvoiceRoyalBlue
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.resolveInvoiceFontFamily
import java.io.File

/**
 * Exact A4/A5 proportional replica of the attached Fayez Muthanna and brothers invoice pad.
 * Used both as the direct interactive entry screen AND the clean read-only preview output.
 */
@Composable
fun InvoiceSheet(
    invoice: Invoice,
    pageIndex: Int,
    totalPages: Int,
    settings: AppSettings,
    editable: Boolean,
    activeLineIndex: Int? = null,
    activeCell: com.example.data.ActiveCell? = null,
    pendingFocusCell: com.example.data.ActiveCell? = null,
    isMultiSelectMode: Boolean = false,
    selectedLineIndices: Set<Int> = emptySet(),
    customerSuggestions: List<CustomerSuggestion> = emptyList(),
    itemSuggestions: List<CatalogItemSuggestion> = emptyList(),
    onDateChange: (String) -> Unit = {},
    onInvoiceNumberChange: (String) -> Unit = {},
    onPaymentTypeChange: (PaymentType) -> Unit = {},
    onCustomerNameChange: (String) -> Unit = {},
    onSelectLine: (Int) -> Unit = {},
    onSelectCell: (com.example.data.ActiveCell) -> Unit = {},
    onNavigateCell: (com.example.data.ActiveCell, com.example.data.CellNavDirection) -> Unit = { _, _ -> },
    onConsumePendingFocus: () -> Unit = {},
    onToggleRowSelection: (Int) -> Unit = {},
    onUpdateLine: (index: Int, qty: String?, description: String?, price: String?, manualTotal: String?) -> Unit = { _, _, _, _, _ -> },
    onToggleLineReceived: (Int) -> Unit = {},
    onAdvanceFromLine: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val handwritingFont = remember(settings.invoiceFontKey) {
        resolveInvoiceFontFamily(settings.invoiceFontKey)
    }
    val inkColor = remember(settings.invoiceInkColorHex) {
        Color(settings.invoiceInkColorHex)
    }
    val customBgBitmap: Bitmap? = remember(settings.customBackgroundPath) {
        if (settings.customBackgroundPath.isNotBlank()) {
            val file = File(settings.customBackgroundPath)
            if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
        } else null
    }

    val sheetShapeModifier = if (editable) {
        modifier.fillMaxWidth()
    } else {
        modifier
            .fillMaxWidth()
            .aspectRatio(1f / 1.414f)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Surface(
            modifier = sheetShapeModifier,
            shape = RoundedCornerShape(4.dp),
            color = PaperWhite,
            shadowElevation = 6.dp
        ) {
            Box(
                modifier = (if (editable) Modifier.fillMaxWidth() else Modifier.fillMaxSize())
                    .background(PaperWhite)
            ) {
                // Optional custom uploaded invoice template photo as background
                if (customBgBitmap != null) {
                    Image(
                        bitmap = customBgBitmap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier
                            .matchParentSize()
                            .alpha(settings.backgroundOpacity.coerceIn(0.05f, 1f))
                    )
                }

                Row(modifier = if (editable) Modifier.fillMaxWidth() else Modifier.fillMaxSize()) {
                    // Subtle vertical printer credit along left margin matching original pad
                    if (settings.showSidePrinterText && settings.sidePrinterText.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .width(10.dp)
                                .then(if (editable) Modifier.align(Alignment.CenterVertically) else Modifier.fillMaxHeight()),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = settings.sidePrinterText,
                                color = InkBlack.copy(alpha = 0.72f),
                                fontFamily = CairoFontFamily,
                                fontSize = 5.2.sp,
                                maxLines = 1,
                                softWrap = false,
                                style = TextStyle(textDirection = TextDirection.Rtl),
                                modifier = Modifier
                                    .layout { measurable, constraints ->
                                        val placeable = measurable.measure(
                                            constraints.copy(
                                                maxWidth = if (constraints.hasBoundedHeight) constraints.maxHeight else 900,
                                                maxHeight = constraints.maxWidth
                                            )
                                        )
                                        layout(placeable.height, placeable.width) {
                                            placeable.place(
                                                x = (placeable.height - placeable.width) / 2,
                                                y = (placeable.width - placeable.height) / 2
                                            )
                                        }
                                    }
                                    .rotate(-90f)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(6.dp))
                    }

                    // Main invoice sheet body
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .then(if (editable) Modifier else Modifier.fillMaxHeight())
                            .padding(start = 2.dp, end = 6.dp, top = 6.dp, bottom = 7.dp)
                    ) {
                        InvoiceHeaderSection(
                            invoice = invoice,
                            settings = settings,
                            handwritingFont = handwritingFont,
                            inkColor = inkColor,
                            editable = editable,
                            customerSuggestions = customerSuggestions,
                            onDateChange = onDateChange,
                            onInvoiceNumberChange = onInvoiceNumberChange,
                            onPaymentTypeChange = onPaymentTypeChange,
                            onCustomerNameChange = onCustomerNameChange
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        InvoiceDualTableSection(
                            invoice = invoice,
                            pageIndex = pageIndex,
                            settings = settings,
                            handwritingFont = handwritingFont,
                            inkColor = inkColor,
                            editable = editable,
                            activeLineIndex = activeLineIndex,
                            activeCell = activeCell,
                            pendingFocusCell = pendingFocusCell,
                            isMultiSelectMode = isMultiSelectMode,
                            selectedLineIndices = selectedLineIndices,
                            itemSuggestions = itemSuggestions,
                            onSelectLine = onSelectLine,
                            onSelectCell = onSelectCell,
                            onNavigateCell = onNavigateCell,
                            onConsumePendingFocus = onConsumePendingFocus,
                            onToggleRowSelection = onToggleRowSelection,
                            onUpdateLine = onUpdateLine,
                            onToggleLineReceived = onToggleLineReceived,
                            onAdvanceFromLine = onAdvanceFromLine,
                            modifier = if (editable) {
                                Modifier.fillMaxWidth()
                            } else {
                                Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            }
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        InvoiceFooterSection(
                            settings = settings,
                            pageIndex = pageIndex,
                            totalPages = totalPages
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InvoiceFooterSection(
    settings: AppSettings,
    pageIndex: Int,
    totalPages: Int
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Disclaimer line matching original pad (balanced weights prevent crowding/wrapping)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = settings.footerLeftText,
                color = InvoiceRoyalBlue,
                fontFamily = CairoFontFamily,
                fontSize = 6.1.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Start,
                style = TextStyle(textDirection = TextDirection.Rtl),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = settings.footerRightText,
                color = InkBlack,
                fontFamily = CairoFontFamily,
                fontSize = 6.1.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.End,
                style = TextStyle(textDirection = TextDirection.Rtl),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        // Signatures row locked to bottom edge
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            // LEFT: Buyer signature
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.weight(1f)
            ) {
                DottedSignatureLine(modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = settings.buyerSignatureLabel,
                    color = InkBlack,
                    fontFamily = CairoFontFamily,
                    fontSize = 7.6.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(textDirection = TextDirection.Rtl)
                )
            }

            // Optional page indicator in center when multi-page
            if (totalPages > 1) {
                Text(
                    text = "صفحة ${formatDigitsForDisplay((pageIndex + 1).toString(), settings.useArabicDigits)} / ${formatDigitsForDisplay(totalPages.toString(), settings.useArabicDigits)}",
                    color = InvoiceRoyalBlue,
                    fontFamily = CairoFontFamily,
                    fontSize = 6.5.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            } else {
                Spacer(modifier = Modifier.width(18.dp))
            }

            // RIGHT: Seller signature
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.weight(1f)
            ) {
                DottedSignatureLine(modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = settings.sellerSignatureLabel,
                    color = InkBlack,
                    fontFamily = CairoFontFamily,
                    fontSize = 7.6.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(textDirection = TextDirection.Rtl)
                )
            }
        }
    }
}

@Composable
private fun DottedSignatureLine(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .height(2.dp)
            .padding(bottom = 1.dp)
    ) {
        drawLine(
            color = InkBlack,
            start = Offset(0f, 0f),
            end = Offset(size.width, 0f),
            strokeWidth = 1.2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.5f, 2.5f), 0f)
        )
    }
}
