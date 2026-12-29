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
    val isReceivedInWarehouse: Boolean = false
) {
    val isBlank: Boolean
        get() = qty.isBlank() && description.isBlank() && price.isBlank()

    fun lineTotal(rounding: NumberRounding): Double? {
        val q = parseDecimalOrNull(qty)
        val p = parseDecimalOrNull(price)
        return if (q != null && p != null) {
            applyRounding(q * p, rounding)
        } else {
            null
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
    val cleaned = normalizeDigits(raw).trim()
    if (cleaned.isEmpty()) return null
    return cleaned.toDoubleOrNull()?.takeIf { it.isFinite() }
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
    List(count.coerceAtLeast(20)) { InvoiceLine() }
