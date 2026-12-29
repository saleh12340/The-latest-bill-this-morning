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

    @Test
    fun manualTotal_andLegacyPrice_coexistAndPreserveStoredPrices() {
        val mixedLines = listOf(
            // New direct-amount entry without unit price
            InvoiceLine(qty = "2", description = "سكر", price = "", manualTotal = "1500"),
            // Legacy row with stored unit price and no manualTotal
            InvoiceLine(qty = "3", description = "رز", price = "400", manualTotal = ""),
            // Legacy row edited directly to a new amount -> preserves legacy price in storage!
            InvoiceLine(qty = "4", description = "زيت", price = "500", manualTotal = "1900")
        )
        val invoice = Invoice(lines = mixedLines)
        assertEquals(1500.0, mixedLines[0].lineTotal(NumberRounding.TWO_DECIMALS)!!, 0.0001)
        assertEquals(1200.0, mixedLines[1].lineTotal(NumberRounding.TWO_DECIMALS)!!, 0.0001)
        assertEquals(1900.0, mixedLines[2].lineTotal(NumberRounding.TWO_DECIMALS)!!, 0.0001)
        assertEquals("1200", mixedLines[1].amountInputText(NumberRounding.TWO_DECIMALS))
        assertEquals(4600.0, invoice.grandTotal(NumberRounding.TWO_DECIMALS), 0.0001)

        // JSON round-trip keeps both manualTotal and original legacy price intact
        val decoded = InvoiceJsonCodec.decodeLines(InvoiceJsonCodec.encodeLines(mixedLines), minRows = 3)
        assertEquals("1500", decoded[0].manualTotal)
        assertEquals("400", decoded[1].price)
        assertEquals("", decoded[1].manualTotal)
        assertEquals("500", decoded[2].price)
        assertEquals("1900", decoded[2].manualTotal)
    }

    @Test
    fun arrowAndEnterNavigation_handlesColumnsHalvesAndNewPage() {
        val rowsPerHalf = 21
        val totalLines = 42

        // Within a row: DESCRIPTION -> QTY -> AMOUNT -> next row DESCRIPTION
        val start = com.example.data.ActiveCell(0, com.example.data.InvoiceCellField.DESCRIPTION)
        val toQty = com.example.data.computeNextCell(start, com.example.data.CellNavDirection.ENTER_NEXT, rowsPerHalf, totalLines, true)
        assertEquals(com.example.data.ActiveCell(0, com.example.data.InvoiceCellField.QTY), toQty)

        val toAmt = com.example.data.computeNextCell(toQty!!, com.example.data.CellNavDirection.ENTER_NEXT, rowsPerHalf, totalLines, true)
        assertEquals(com.example.data.ActiveCell(0, com.example.data.InvoiceCellField.AMOUNT), toAmt)

        val toNextRow = com.example.data.computeNextCell(toAmt!!, com.example.data.CellNavDirection.ENTER_NEXT, rowsPerHalf, totalLines, true)
        assertEquals(com.example.data.ActiveCell(1, com.example.data.InvoiceCellField.DESCRIPTION), toNextRow)

        // Right/Left arrows across halves on same row
        val jumpLeftHalf = com.example.data.computeNextCell(start, com.example.data.CellNavDirection.LEFT, rowsPerHalf, totalLines, true)
        assertEquals(com.example.data.ActiveCell(21, com.example.data.InvoiceCellField.AMOUNT), jumpLeftHalf)

        val jumpBackRightHalf = com.example.data.computeNextCell(jumpLeftHalf!!, com.example.data.CellNavDirection.RIGHT, rowsPerHalf, totalLines, true)
        assertEquals(com.example.data.ActiveCell(0, com.example.data.InvoiceCellField.DESCRIPTION), jumpBackRightHalf)

        // Up/Down arrows smoothly cross Right half bottom <-> Left half top
        val downToLeftHalf = com.example.data.computeNextCell(
            com.example.data.ActiveCell(20, com.example.data.InvoiceCellField.QTY),
            com.example.data.CellNavDirection.DOWN, rowsPerHalf, totalLines, true
        )
        assertEquals(com.example.data.ActiveCell(21, com.example.data.InvoiceCellField.QTY), downToLeftHalf)

        val upToRightHalf = com.example.data.computeNextCell(
            downToLeftHalf!!,
            com.example.data.CellNavDirection.UP, rowsPerHalf, totalLines, true
        )
        assertEquals(com.example.data.ActiveCell(20, com.example.data.InvoiceCellField.QTY), upToRightHalf)

        // Enter at very end of last page returns null -> signals automatic new page creation
        val endPage = com.example.data.computeNextCell(
            com.example.data.ActiveCell(41, com.example.data.InvoiceCellField.AMOUNT),
            com.example.data.CellNavDirection.ENTER_NEXT, rowsPerHalf, totalLines, true
        )
        assertNull(endPage)
    }

    @Test
    fun roomPersistence_editDeletePageAndDeleteInvoice_preservesOtherData() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(
            context,
            com.example.data.AppDatabase::class.java
        ).allowMainThreadQueries().build()
        try {
            val repo = com.example.data.InvoiceRepository(context, db)
            val settings = AppSettings()

            // Create and save invoice spanning 2 pages with legacy price + direct amount
            val lines = MutableList(50) { i ->
                InvoiceLine(qty = "1", description = "صنف $i", manualTotal = "100")
            }
            lines[0] = InvoiceLine(qty = "2", description = "فول قديم", price = "300", manualTotal = "")
            val id1 = repo.saveInvoice(
                Invoice(invoiceNumber = "0400", customerName = "أحمد صالح", paymentType = PaymentType.CREDIT, lines = lines),
                settings
            )

            // Re-open & edit an item + delete an item + verify recalculation
            val loaded = repo.getInvoiceById(id1, 0)!!
            assertEquals("أحمد صالح", loaded.customerName)
            assertEquals(5500.0, loaded.grandTotal(settings.roundingMode), 0.0001)
            assertEquals("300", loaded.lines[0].price)

            val editedLines = loaded.lines.toMutableList()
            editedLines[1] = editedLines[1].copy(manualTotal = "250")
            editedLines.removeAt(2)
            repo.saveInvoice(loaded.copy(lines = editedLines), settings)

            val afterEdit = repo.getInvoiceById(id1, 0)!!
            assertEquals(49, afterEdit.filledItemsCount())
            assertEquals(5550.0, afterEdit.grandTotal(settings.roundingMode), 0.0001)
            assertEquals("300", afterEdit.lines[0].price)

            // Delete the invoice and verify clean removal
            repo.deleteInvoice(id1)
            assertNull(repo.getInvoiceById(id1, 0))
        } finally {
            db.close()
        }
    }

    @Test
    fun posStrictRtlNavigation_autoAppendsRowAtLastTotal_andSkipsNonEditable() {
        val totalRows = 3

        // Row 0: DESCRIPTION -> QTY -> TOTAL -> Row 1 DESCRIPTION
        val toQty = com.example.data.computeNextPosCell(0, com.example.data.PosCellField.DESCRIPTION, com.example.data.PosNavDirection.NEXT, totalRows)
        assertEquals(0, toQty.rowIndex)
        assertEquals(com.example.data.PosCellField.QTY, toQty.field)
        assertEquals(false, toQty.shouldAppendRow)

        val toTotal = com.example.data.computeNextPosCell(0, com.example.data.PosCellField.QTY, com.example.data.PosNavDirection.NEXT, totalRows)
        assertEquals(0, toTotal.rowIndex)
        assertEquals(com.example.data.PosCellField.TOTAL, toTotal.field)
        assertEquals(false, toTotal.shouldAppendRow)

        val toRow1 = com.example.data.computeNextPosCell(0, com.example.data.PosCellField.TOTAL, com.example.data.PosNavDirection.NEXT, totalRows)
        assertEquals(1, toRow1.rowIndex)
        assertEquals(com.example.data.PosCellField.DESCRIPTION, toRow1.field)
        assertEquals(false, toRow1.shouldAppendRow)

        // Last row TOTAL + Next -> signals auto-new row and jumps to DESCRIPTION of new row
        val autoNew = com.example.data.computeNextPosCell(2, com.example.data.PosCellField.TOTAL, com.example.data.PosNavDirection.NEXT, totalRows)
        assertEquals(3, autoNew.rowIndex)
        assertEquals(com.example.data.PosCellField.DESCRIPTION, autoNew.field)
        assertTrue(autoNew.shouldAppendRow)

        // Backward navigation wraps cleanly to previous row's TOTAL
        val prevRowTotal = com.example.data.computeNextPosCell(1, com.example.data.PosCellField.DESCRIPTION, com.example.data.PosNavDirection.PREV, totalRows)
        assertEquals(0, prevRowTotal.rowIndex)
        assertEquals(com.example.data.PosCellField.TOTAL, prevRowTotal.field)
    }

    @Test
    fun clearHeaderAndFooter_emptiesTextsAndLogosButPreservesInvoiceConfig() {
        val original = AppSettings(
            shopNameAr = "محلات فايز مثنى",
            customLogoPath = "/data/logo.png",
            footerRightText = "البضاعة لا ترد",
            footerLeftText = "أوافق على السعر",
            currencySymbol = "ر.س",
            nextInvoiceNumber = 777,
            rowsPerHalf = 22
        )
        val cleared = com.example.data.clearHeaderAndFooterSettings(original)
        assertEquals("", cleared.shopNameAr)
        assertEquals("", cleared.shopSubtitleAr)
        assertEquals("", cleared.shopNameEn)
        assertEquals("", cleared.logoArchText)
        assertEquals("", cleared.logoMonogram)
        assertEquals("", cleared.customLogoPath)
        assertEquals("", cleared.bannerTitle)
        assertEquals("", cleared.footerRightText)
        assertEquals("", cleared.footerLeftText)
        assertEquals("", cleared.sellerSignatureLabel)
        assertEquals("", cleared.buyerSignatureLabel)
        assertEquals(false, cleared.showSidePrinterText)
        assertEquals(false, cleared.showPaymentDetails)
        // Operational settings remain intact
        assertEquals("ر.س", cleared.currencySymbol)
        assertEquals(777, cleared.nextInvoiceNumber)
        assertEquals(22, cleared.rowsPerHalf)
    }

    @Test
    fun posCalculation_handlesArabicDigits_loneDots_andCleanDecimalFormatting() {
        // Crash-free parsing for empty, lone dots, bidi chars, and Arabic numerals
        assertEquals(0.0, com.example.data.parseDecimalOrZero(""), 0.0001)
        assertEquals(0.0, com.example.data.parseDecimalOrZero("."), 0.0001)
        assertEquals(0.0, com.example.data.parseDecimalOrZero("٫"), 0.0001)
        assertEquals(0.0, com.example.data.parseDecimalOrZero("-."), 0.0001)
        assertEquals(0.0, com.example.data.parseDecimalOrZero("abc"), 0.0001)
        assertEquals(123.5, com.example.data.parseDecimalOrZero("\u200F١٢٣٫٥\u200E"), 0.0001)

        // Clean decimal formatting: strip .00 on integers, keep up to 2 decimals on fractions
        assertEquals("10", com.example.data.formatCleanDecimal(10.0))
        assertEquals("12.5", com.example.data.formatCleanDecimal(12.50))
        assertEquals("12.35", com.example.data.formatCleanDecimal(12.345))
        assertEquals("0", com.example.data.formatCleanDecimal(-0.0))
        assertEquals("١٢.٥", com.example.data.formatCleanDecimal(12.5, useArabicDigits = true))

        // Live invoice totals including totalQuantity with Arabic decimals & lone dots
        val invoice = Invoice(
            lines = listOf(
                InvoiceLine(qty = "٢٫٥", description = "فول", price = "٤٠٠"),
                InvoiceLine(qty = ".", description = "تجربة فارغة", price = "500"),
                InvoiceLine(qty = "3", description = "زبادي", price = "250.50")
            )
        )
        assertEquals(5.5, invoice.totalQuantity(NumberRounding.TWO_DECIMALS), 0.0001)
        assertEquals(1751.5, invoice.grandTotal(NumberRounding.TWO_DECIMALS), 0.0001)
    }

    @Test
    fun posSampleAndLegacyPrice_updateCleanlyWithoutDataLoss() {
        val line = InvoiceLine(qty = "2", description = "سكر", price = "350", manualTotal = "")
        assertEquals(700.0, line.lineTotal(NumberRounding.TWO_DECIMALS)!!, 0.0001)

        // Legacy row with manualTotal only still preserves its total until qty/price changes
        val legacyLine = InvoiceLine(qty = "1", description = "بند قديم", price = "", manualTotal = "1500")
        assertEquals(1500.0, legacyLine.lineTotal(NumberRounding.TWO_DECIMALS)!!, 0.0001)

        val invoice = Invoice(lines = listOf(line, legacyLine))
        assertEquals(2, invoice.filledItemsCount())
        assertEquals(3.0, invoice.totalQuantity(NumberRounding.TWO_DECIMALS), 0.0001)
        assertEquals(2200.0, invoice.grandTotal(NumberRounding.TWO_DECIMALS), 0.0001)
    }
}
