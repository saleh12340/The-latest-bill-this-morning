package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppSettings
import com.example.data.Invoice
import com.example.data.InvoiceJsonCodec
import com.example.data.InvoiceLine
import com.example.data.NumberRounding
import com.example.data.PaymentType
import com.example.data.applyRounding
import com.example.data.formatAmount
import com.example.data.formatInvoiceNumber
import com.example.data.normalizeDigits
import com.example.data.parseDecimalOrNull
import com.example.export.InvoiceBitmapRenderer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class InvoiceLogicTest {

    @Test
    fun appBranding_matchesAlazziInvoice() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("فاتورة العزي", context.getString(R.string.app_name))
        assertEquals("com.alazzi.invoice", context.packageName)
    }

    @Test
    fun arabicAndDecimalDigits_parseAccurately() {
        assertEquals(12.5, parseDecimalOrNull("١٢٫٥")!!, 0.0001)
        assertEquals(3.75, parseDecimalOrNull("3,75")!!, 0.0001)
        assertEquals(1000.0, parseDecimalOrNull("١٠٠٠")!!, 0.0001)
        assertNull(parseDecimalOrNull("   "))
        assertNull(parseDecimalOrNull("abc"))
        assertEquals("123.45", normalizeDigits("١٢٣٫٤٥"))
    }

    @Test
    fun roundingModes_workCorrectly() {
        assertEquals(12.35, applyRounding(12.345, NumberRounding.TWO_DECIMALS), 0.0001)
        assertEquals(12.0, applyRounding(12.345, NumberRounding.WHOLE), 0.0001)
        assertEquals(15.0, applyRounding(12.6, NumberRounding.NEAREST_FIVE), 0.0001)
        assertEquals("12.35", formatAmount(12.345, NumberRounding.TWO_DECIMALS, false))
        assertEquals("١٢", formatAmount(12.345, NumberRounding.WHOLE, true))
    }

    @Test
    fun dualHalfTotals_andMultiPageOverflow_calculateCorrectly() {
        val lines = (0 until 45).map { i ->
            InvoiceLine(qty = "2", description = "صنف $i", price = "10")
        }
        val invoice = Invoice(
            invoiceNumber = formatInvoiceNumber(317, 4),
            date = "29/12/2026",
            customerName = "معيض الضبياني",
            paymentType = PaymentType.CASH,
            lines = lines
        )

        assertEquals("0317", invoice.invoiceNumber)
        assertEquals(2, invoice.pageCount(rowsPerHalf = 21))
        assertEquals(420.0, invoice.rightHalfTotal(0, 21, NumberRounding.TWO_DECIMALS), 0.0001)
        assertEquals(420.0, invoice.leftHalfTotal(0, 21, NumberRounding.TWO_DECIMALS), 0.0001)
        assertEquals(60.0, invoice.rightHalfTotal(1, 21, NumberRounding.TWO_DECIMALS), 0.0001)
        assertEquals(0.0, invoice.leftHalfTotal(1, 21, NumberRounding.TWO_DECIMALS), 0.0001)
        assertEquals(900.0, invoice.grandTotal(NumberRounding.TWO_DECIMALS), 0.0001)
        assertEquals(45, invoice.filledItemsCount())
    }

    @Test
    fun settingsAndLines_jsonRoundTripPreservesData() {
        val settings = AppSettings(
            shopNameAr = "محلات العزي التجارية",
            currencySymbol = "ر.س",
            showPriceColumn = false,
            roundingMode = NumberRounding.NEAREST_FIVE,
            nextInvoiceNumber = 500
        )
        val decoded = InvoiceJsonCodec.decodeSettings(InvoiceJsonCodec.encodeSettings(settings))
        assertEquals(settings.shopNameAr, decoded.shopNameAr)
        assertEquals(settings.currencySymbol, decoded.currencySymbol)
        assertEquals(false, decoded.showPriceColumn)
        assertEquals(NumberRounding.NEAREST_FIVE, decoded.roundingMode)
        assertEquals(500, decoded.nextInvoiceNumber)

        val encodedLines = InvoiceJsonCodec.encodeLines(
            listOf(
                InvoiceLine(qty = "2.5", description = "فول", price = "400"),
                InvoiceLine()
            )
        )
        val decodedLines = InvoiceJsonCodec.decodeLines(encodedLines, minRows = 42)
        assertEquals(42, decodedLines.size)
        assertEquals("فول", decodedLines[0].description)
        assertNotNull(decodedLines[0].lineTotal(NumberRounding.TWO_DECIMALS))
        assertEquals(1000.0, decodedLines[0].lineTotal(NumberRounding.TWO_DECIMALS)!!, 0.0001)
    }

    @Test
    fun warehouseReceived_persistsAndCountsCorrectly() {
        val lines = listOf(
            InvoiceLine(qty = "2", description = "فول", price = "400", isReceivedInWarehouse = true),
            InvoiceLine(qty = "1", description = "بازاليا", price = "500", isReceivedInWarehouse = false),
            InvoiceLine(qty = "3", description = "زبادي", price = "250", isReceivedInWarehouse = true)
        )
        val invoice = Invoice(lines = lines)
        assertEquals(3, invoice.filledItemsCount())
        assertEquals(2, invoice.receivedItemsCount())

        val encoded = InvoiceJsonCodec.encodeLines(lines)
        val decoded = InvoiceJsonCodec.decodeLines(encoded, minRows = 10)
        assertEquals(true, decoded[0].isReceivedInWarehouse)
        assertEquals(false, decoded[1].isReceivedInWarehouse)
        assertEquals(true, decoded[2].isReceivedInWarehouse)

        // Backward compatibility: legacy JSON missing the flag defaults to false
        val legacyDecoded = InvoiceJsonCodec.decodeLines(
            """[{"id":"1","qty":"5","description":"سكر","price":"300"}]""",
            minRows = 2
        )
        assertEquals(false, legacyDecoded[0].isReceivedInWarehouse)
    }

    @Test
    fun bitmapRenderer_drawsValidA4InvoicePages() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val invoice = Invoice(
            invoiceNumber = "0316",
            date = "29/12/2026",
            customerName = "معيض الضبياني",
            paymentType = PaymentType.CASH,
            lines = List(25) { idx -> InvoiceLine(qty = "2", description = "بسكوت ولد $idx", price = "500") }
        )
        val settings = AppSettings()
        val bmp = InvoiceBitmapRenderer.renderPageBitmap(
            context = context,
            invoice = invoice,
            pageIndex = 0,
            totalPages = 1,
            settings = settings,
            widthPx = 620,
            heightPx = 877
        )
        assertEquals(620, bmp.width)
        assertEquals(877, bmp.height)
        assertTrue(bmp.byteCount > 0)
        bmp.recycle()
    }
}
