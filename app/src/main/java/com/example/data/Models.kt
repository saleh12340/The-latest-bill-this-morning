package com.example.data

import androidx.compose.ui.graphics.Color
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class PaymentType(val code: String, val labelAr: String) {
    CASH("cash", "نقداً"),
    CREDIT("credit", "أجل"),
    NONE("none", "غير محدد");

    companion object {
        fun fromCode(code: String?): PaymentType =
            entries.firstOrNull { it.code == code } ?: NONE
    }
}

enum class PrintPaperSize(val labelAr: String, val widthPt: Int, val heightPt: Int) {
    A4("A4", 595, 842),
    A5("A5", 420, 595)
}

enum class NumberRounding(val code: String, val labelAr: String) {
    TWO_DECIMALS("2dec", "منزلتان عشريتان"),
    WHOLE("whole", "عدد صحيح"),
    NEAREST_FIVE("five", "لأقرب 5"),
    EXACT("exact", "بدون تقريب");

    companion object {
        fun fromCode(code: String?): NumberRounding =
            entries.firstOrNull { it.code == code } ?: TWO_DECIMALS
    }
}

data class FontChoice(val key: String, val labelAr: String) {
    companion object {
        val ALL = listOf(
            FontChoice("aref_ruqaa", "رقعة يدوي (أقرب لخط اليد)"),
            FontChoice("marhey", "قلم سلس (مارهي)"),
            FontChoice("amiri", "نسخ كلاسيكي (أميري)"),
            FontChoice("tajawal", "واضح ومرتب (تجوّل)"),
            FontChoice("cairo", "عصري (كايرو)")
        )
    }
}

data class InkColorChoice(val hex: Long, val labelAr: String) {
    val color: Color get() = Color(hex)

    companion object {
        val ALL = listOf(
            InkColorChoice(0xFF111111, "أسود قلم"),
            InkColorChoice(0xFF0A2499, "أزرق حبر"),
            InkColorChoice(0xFF1B3058, "كحلي داكن"),
            InkColorChoice(0xFF333333, "رمادي فحمي")
        )
    }
}

data class InvoiceLine(
    val id: String = UUID.randomUUID().toString(),
    val qty: String = "",
    val description: String = "",
    val price: String = "",
    val isReceivedInWarehouse: Boolean = false,
    val manualTotal: String = ""
) {
    val isBlank: Boolean
        get() = qty.isBlank() && description.isBlank() && price.isBlank() && manualTotal.isBlank()

    fun lineTotal(rounding: NumberRounding): Double? {
        val manual = parseDecimalOrNull(manualTotal)
        if (manual != null) {
            return applyRounding(manual, rounding)
        }
        val q = parseDecimalOrNull(qty)
        val p = parseDecimalOrNull(price)
        return if (q != null && p != null) {
            applyRounding(q * p, rounding)
        } else {
            null
        }
    }

    /**
     * Value shown inside the editable Amount cell: uses the user's directly entered amount
     * when present, otherwise displays the computed legacy (qty * price) total without erasing price.
     */
    fun amountInputText(rounding: NumberRounding): String {
        if (manualTotal.isNotBlank()) return manualTotal
        val computed = lineTotal(rounding)
        return computed?.let { formatAmount(it, rounding, useArabicDigits = false) } ?: ""
    }
}

enum class InvoiceCellField {
    DESCRIPTION,
    QTY,
    AMOUNT
}

data class ActiveCell(
    val lineIndex: Int,
    val field: InvoiceCellField
)

enum class PosCellField {
    DESCRIPTION,
    QTY,
    TOTAL
}

data class PosActiveCell(
    val lineId: String,
    val field: PosCellField
)

enum class PosNavDirection {
    NEXT,
    PREV,
    UP,
    DOWN
}

data class PosNavigationTarget(
    val rowIndex: Int,
    val field: PosCellField,
    val shouldAppendRow: Boolean = false
)

/**
 * Pure strict-RTL navigation for the Excel/POS invoice entry table.
 * Physically left -> right: [ حذف | الإجمالي | الكمية | التفاصيل | # ]
 * Editable RTL sequence (right -> left): DESCRIPTION -> QTY -> TOTAL -> next row DESCRIPTION.
 * Skips non-editable cells (# row index, delete button).
 */
fun computeNextPosCell(
    currentRowIndex: Int,
    currentField: PosCellField,
    direction: PosNavDirection,
    totalRows: Int
): PosNavigationTarget {
    val safeTotal = totalRows.coerceAtLeast(1)
    val safeRow = currentRowIndex.coerceIn(0, safeTotal - 1)
    val fields = listOf(PosCellField.DESCRIPTION, PosCellField.QTY, PosCellField.TOTAL)
    val fieldIdx = fields.indexOf(currentField)

    return when (direction) {
        PosNavDirection.NEXT -> {
            if (fieldIdx < fields.lastIndex) {
                PosNavigationTarget(safeRow, fields[fieldIdx + 1])
            } else if (safeRow < safeTotal - 1) {
                PosNavigationTarget(safeRow + 1, PosCellField.DESCRIPTION)
            } else {
                // Standing on TOTAL of the very last row -> caller appends a new row & focuses DESCRIPTION
                PosNavigationTarget(safeRow + 1, PosCellField.DESCRIPTION, shouldAppendRow = true)
            }
        }
        PosNavDirection.PREV -> {
            if (fieldIdx > 0) {
                PosNavigationTarget(safeRow, fields[fieldIdx - 1])
            } else if (safeRow > 0) {
                PosNavigationTarget(safeRow - 1, PosCellField.TOTAL)
            } else {
                PosNavigationTarget(0, PosCellField.DESCRIPTION)
            }
        }
        PosNavDirection.UP -> {
            PosNavigationTarget((safeRow - 1).coerceAtLeast(0), currentField)
        }
        PosNavDirection.DOWN -> {
            if (safeRow < safeTotal - 1) {
                PosNavigationTarget(safeRow + 1, currentField)
            } else {
                PosNavigationTarget(safeRow + 1, currentField, shouldAppendRow = true)
            }
        }
    }
}

enum class CellNavDirection {
    LEFT,
    RIGHT,
    UP,
    DOWN,
    ENTER_NEXT
}

/**
 * Pure RTL-aware navigation across the dual-half invoice grid.
 * Visually in each half (LTR coordinates): [DESCRIPTION | QTY | AMOUNT].
 * Physically on the page: [LEFT HALF] [RIGHT HALF] (Arabic entry starts in RIGHT HALF).
 * Returns null only when Enter passes the very last row of the last page (caller creates a new page).
 */
fun computeNextCell(
    current: ActiveCell,
    direction: CellNavDirection,
    rowsPerHalf: Int,
    totalLines: Int,
    showAmountColumn: Boolean
): ActiveCell? {
    val safeRows = rowsPerHalf.coerceAtLeast(1)
    val perPage = safeRows * 2
    val safeTotal = totalLines.coerceAtLeast(perPage)
    val pageIndex = current.lineIndex / perPage
    val offsetInPage = current.lineIndex % perPage
    val isInLeftHalf = offsetInPage >= safeRows
    val rowInHalf = offsetInPage % safeRows

    val orderedFields = if (showAmountColumn) {
        listOf(InvoiceCellField.DESCRIPTION, InvoiceCellField.QTY, InvoiceCellField.AMOUNT)
    } else {
        listOf(InvoiceCellField.DESCRIPTION, InvoiceCellField.QTY)
    }
    val effectiveField = if (current.field in orderedFields) current.field else orderedFields.last()
    val fieldIdx = orderedFields.indexOf(effectiveField)

    return when (direction) {
        CellNavDirection.RIGHT -> {
            if (fieldIdx < orderedFields.lastIndex) {
                ActiveCell(current.lineIndex, orderedFields[fieldIdx + 1])
            } else if (isInLeftHalf) {
                // Jump from rightmost edge of LEFT half across to leftmost column of RIGHT half
                val targetIndex = pageIndex * perPage + rowInHalf
                ActiveCell(targetIndex.coerceIn(0, safeTotal - 1), orderedFields.first())
            } else {
                // Already at rightmost edge of RIGHT half: advance to next row's Description
                val nextIndex = current.lineIndex + 1
                if (nextIndex < safeTotal) ActiveCell(nextIndex, orderedFields.first()) else current
            }
        }

        CellNavDirection.LEFT -> {
            if (fieldIdx > 0) {
                ActiveCell(current.lineIndex, orderedFields[fieldIdx - 1])
            } else if (!isInLeftHalf) {
                // Jump from leftmost edge of RIGHT half across to rightmost column of LEFT half
                val targetIndex = pageIndex * perPage + safeRows + rowInHalf
                ActiveCell(targetIndex.coerceIn(0, safeTotal - 1), orderedFields.last())
            } else {
                // Already at leftmost edge of LEFT half: move to previous row's last column
                val prevIndex = current.lineIndex - 1
                if (prevIndex >= 0) ActiveCell(prevIndex, orderedFields.last()) else current
            }
        }

        CellNavDirection.DOWN -> {
            val nextIndex = current.lineIndex + 1
            if (nextIndex < safeTotal) ActiveCell(nextIndex, effectiveField) else current
        }

        CellNavDirection.UP -> {
            val prevIndex = current.lineIndex - 1
            if (prevIndex >= 0) ActiveCell(prevIndex, effectiveField) else current
        }

        CellNavDirection.ENTER_NEXT -> {
            if (fieldIdx < orderedFields.lastIndex) {
                ActiveCell(current.lineIndex, orderedFields[fieldIdx + 1])
            } else {
                val nextIndex = current.lineIndex + 1
                if (nextIndex < safeTotal) {
                    ActiveCell(nextIndex, orderedFields.first())
                } else {
                    null // Signal caller to create a new page and focus nextIndex
                }
            }
        }
    }
}

data class Invoice(
    val id: Long = 0L,
    val invoiceNumber: String = "0316",
    val date: String = todayFormatted(),
    val customerName: String = "",
    val paymentType: PaymentType = PaymentType.CASH,
    val lines: List<InvoiceLine> = emptyList(),
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun pageCount(rowsPerHalf: Int): Int {
        val perPage = (rowsPerHalf.coerceAtLeast(10)) * 2
        val needed = if (lines.isEmpty()) 1 else ((lines.size - 1) / perPage) + 1
        return needed.coerceAtLeast(1)
    }

    fun rightHalfTotal(pageIndex: Int, rowsPerHalf: Int, rounding: NumberRounding): Double {
        val start = pageIndex * rowsPerHalf * 2
        val end = (start + rowsPerHalf).coerceAtMost(lines.size)
        if (start >= lines.size) return 0.0
        var sum = 0.0
        for (i in start until end) {
            lines[i].lineTotal(rounding)?.let { sum += it }
        }
        return applyRounding(sum, rounding)
    }

    fun leftHalfTotal(pageIndex: Int, rowsPerHalf: Int, rounding: NumberRounding): Double {
        val start = pageIndex * rowsPerHalf * 2 + rowsPerHalf
        val end = (start + rowsPerHalf).coerceAtMost(lines.size)
        if (start >= lines.size) return 0.0
        var sum = 0.0
        for (i in start until end) {
            lines[i].lineTotal(rounding)?.let { sum += it }
        }
        return applyRounding(sum, rounding)
    }

    fun grandTotal(rounding: NumberRounding): Double {
        var sum = 0.0
        for (line in lines) {
            line.lineTotal(rounding)?.let { sum += it }
        }
        return applyRounding(sum, rounding)
    }

    fun filledItemsCount(): Int = lines.count { !it.isBlank }

    fun receivedItemsCount(): Int = lines.count { !it.isBlank && it.isReceivedInWarehouse }

    fun totalQuantity(rounding: NumberRounding = NumberRounding.TWO_DECIMALS): Double {
        var sum = 0.0
        for (line in lines) {
            sum += parseDecimalOrZero(line.qty)
        }
        return applyRounding(sum, rounding)
    }
}

data class AppSettings(
    val shopNameAr: String = "محلات فايز مثنى وإخوانه",
    val shopSubtitleAr: String = "للتجارة العامة والتوكيلات",
    val shopAddressAr: String = "العنوان: رصابة - فرع الحداء - جوار أم البوادي للصرافة",
    val shopPhoneAr: String = "ت: ٠٦/٨٤٩٩٨٧  موبايل : ٧٧٧٤٣٧٥١٤",
    val shopNameEn: String = "Fayez Muthanna and brothers",
    val shopSubtitleEn: String = "General Trading & Agencies",
    val shopAddressEn: String = "Address: Rsabh - branch of Boors next to Am Albawadi Exchange",
    val shopPhoneEn: String = "Tel: 06/ 849987- Mobil: 777 437 514",
    val logoArchText: String = "محلات فايز مثنى واخوانه",
    val logoMonogram: String = "Fz",
    val customLogoPath: String = "",
    val customBackgroundPath: String = "",
    val backgroundOpacity: Float = 0.28f,
    val bannerTitle: String = "فاتورة بيع",
    val customerLabelPrefix: String = "المطلوب من الأخ /",
    val customerLabelSuffix: String = "المحترم",
    val footerRightText: String = "البضاعة المباعة لا ترد ولا تستبدل بعد خروجها من المحل.",
    val footerLeftText: String = "× أوافق على السعر وملتزم بالسداد عند الطلب.",
    val sellerSignatureLabel: String = "توقيع البائع :",
    val buyerSignatureLabel: String = "توقيع المشتري :",
    val sidePrinterText: String = "مطابع المحطاط ت: ٠٥٠٤١٧٤٣١٠ - ٧٧٢٣٣٦٢٦",
    val showSidePrinterText: Boolean = true,
    val paymentDetailsText: String = "",
    val showPaymentDetails: Boolean = false,
    val currencySymbol: String = "ر.ي",
    val showPriceColumn: Boolean = true,
    val showTotalColumn: Boolean = true,
    val showCurrencyInTotals: Boolean = false,
    val showGrandTotalBar: Boolean = true,
    val invoiceFontKey: String = "aref_ruqaa",
    val invoiceFontSizeSp: Float = 11.5f,
    val invoiceInkColorHex: Long = 0xFF111111,
    val roundingMode: NumberRounding = NumberRounding.TWO_DECIMALS,
    val rowsPerHalf: Int = 21,
    val nextInvoiceNumber: Int = 317,
    val numberPaddingDigits: Int = 4,
    val useArabicDigits: Boolean = false,
    val showWarehouseCheckmarks: Boolean = true,
    val includeWarehouseChecksInExport: Boolean = false
)

/**
 * Clears every invoice header and footer text/logo field in one tap while preserving
 * invoice numbering, currency, rounding, font, ink color, and rows configuration.
 */
fun clearHeaderAndFooterSettings(current: AppSettings): AppSettings = current.copy(
    shopNameAr = "",
    shopSubtitleAr = "",
    shopAddressAr = "",
    shopPhoneAr = "",
    shopNameEn = "",
    shopSubtitleEn = "",
    shopAddressEn = "",
    shopPhoneEn = "",
    logoArchText = "",
    logoMonogram = "",
    customLogoPath = "",
    bannerTitle = "",
    footerRightText = "",
    footerLeftText = "",
    sellerSignatureLabel = "",
    buyerSignatureLabel = "",
    sidePrinterText = "",
    showSidePrinterText = false,
    paymentDetailsText = "",
    showPaymentDetails = false
)

data class CustomerSuggestion(
    val id: Long = 0L,
    val name: String,
    val phone: String = "",
    val lastUsedAt: Long = System.currentTimeMillis()
)

data class CatalogItemSuggestion(
    val id: Long = 0L,
    val name: String,
    val defaultPrice: String = "",
    val lastUsedAt: Long = System.currentTimeMillis()
)

fun todayFormatted(): String {
    val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH)
    return sdf.format(Date())
}

fun normalizeDigits(input: String): String {
    val sb = StringBuilder(input.length)
    for (ch in input) {
        when (ch) {
            '٠', '۰' -> sb.append('0')
            '١', '۱' -> sb.append('1')
            '٢', '۲' -> sb.append('2')
            '٣', '۳' -> sb.append('3')
            '٤', '۴' -> sb.append('4')
            '٥', '۵' -> sb.append('5')
            '٦', '۶' -> sb.append('6')
            '٧', '۷' -> sb.append('7')
            '٨', '۸' -> sb.append('8')
            '٩', '۹' -> sb.append('9')
            '٫', '،', ',' -> sb.append('.')
            else -> sb.append(ch)
        }
    }
    return sb.toString()
}

fun toArabicIndicDigits(input: String): String {
    val map = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    val sb = StringBuilder(input.length)
    for (ch in input) {
        if (ch in '0'..'9') sb.append(map[ch - '0']) else sb.append(ch)
    }
    return sb.toString()
}

fun formatDigitsForDisplay(input: String, useArabicDigits: Boolean): String =
    if (useArabicDigits) toArabicIndicDigits(input) else input

fun parseDecimalOrNull(raw: String): Double? {
    val cleaned = normalizeDigits(raw)
        .replace(Regex("[\\u200E\\u200F\\u061C\\u202A-\\u202E\\u2066-\\u2069\\s]"), "")
    if (cleaned.isEmpty() || cleaned == "." || cleaned == "-" || cleaned == "+" || cleaned == "-." || cleaned == "+.") {
        return null
    }
    return cleaned.toDoubleOrNull()?.takeIf { it.isFinite() }
}

/**
 * Crash-safe numeric parser for live POS calculation: treats empty, lone dots,
 * and malformed text strictly as 0.0 without throwing NumberFormatException.
 */
fun parseDecimalOrZero(raw: String): Double = parseDecimalOrNull(raw) ?: 0.0

/**
 * Clean decimal formatter for POS cells and sticky footer: hides trailing ".00" on whole
 * numbers and rounds fractional values cleanly to 2 decimal places (HALF_UP).
 */
fun formatCleanDecimal(value: Double, useArabicDigits: Boolean = false): String {
    if (!value.isFinite()) return formatDigitsForDisplay("0", useArabicDigits)
    val bd = BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros()
    val plain = bd.toPlainString()
    val normalized = if (plain == "-0" || plain.isEmpty()) "0" else plain
    return formatDigitsForDisplay(normalized, useArabicDigits)
}

fun applyRounding(value: Double, rounding: NumberRounding): Double {
    if (!value.isFinite()) return 0.0
    return when (rounding) {
        NumberRounding.TWO_DECIMALS ->
            BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toDouble()
        NumberRounding.WHOLE ->
            BigDecimal.valueOf(value).setScale(0, RoundingMode.HALF_UP).toDouble()
        NumberRounding.NEAREST_FIVE ->
            kotlin.math.round(value / 5.0) * 5.0
        NumberRounding.EXACT -> value
    }
}

fun formatAmount(value: Double, rounding: NumberRounding, useArabicDigits: Boolean = false): String {
    val rounded = applyRounding(value, rounding)
    val text = when {
        rounding == NumberRounding.WHOLE || rounding == NumberRounding.NEAREST_FIVE ->
            String.format(Locale.ENGLISH, "%.0f", rounded)
        else -> {
            val bd = BigDecimal.valueOf(rounded).stripTrailingZeros()
            val plain = bd.toPlainString()
            if (plain == "-0") "0" else plain
        }
    }
    return formatDigitsForDisplay(text, useArabicDigits)
}

fun formatInvoiceNumber(number: Int, padding: Int): String =
    number.coerceAtLeast(1).toString().padStart(padding.coerceIn(1, 8), '0')

fun createEmptyLines(count: Int): List<InvoiceLine> =
    List(count.coerceAtLeast(1)) { InvoiceLine() }
