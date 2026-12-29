package com.example.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.AppSettings
import com.example.data.Invoice
import com.example.data.PaymentType
import com.example.data.formatAmount
import com.example.data.formatDigitsForDisplay
import com.example.ui.theme.resolveInvoiceFontResId
import java.io.File

/**
 * High-resolution native Android Canvas renderer producing exact A4/A5 replicas
 * of the Fayez Muthanna and brothers invoice template for PNG, PDF, and Printing.
 */
object InvoiceBitmapRenderer {

    private const val ROYAL_BLUE = 0xFF0E2AA8.toInt()
    private const val DEEP_BLUE = 0xFF0A1D78.toInt()
    private const val BRIGHT_BLUE = 0xFF1A3BD6.toInt()
    private const val BLUE_LIGHT_BG = 0xFFDDE3FF.toInt()
    private const val RED_NUMBER = 0xFFC81D25.toInt()
    private const val INK_BLACK = 0xFF111318.toInt()

    fun renderPageBitmap(
        context: Context,
        invoice: Invoice,
        pageIndex: Int,
        totalPages: Int,
        settings: AppSettings,
        widthPx: Int = 1240,
        heightPx: Int = 1754
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawInvoicePage(context, canvas, widthPx.toFloat(), heightPx.toFloat(), invoice, pageIndex, totalPages, settings)
        return bitmap
    }

    fun drawInvoicePage(
        context: Context,
        canvas: Canvas,
        width: Float,
        height: Float,
        invoice: Invoice,
        pageIndex: Int,
        totalPages: Int,
        settings: AppSettings
    ) {
        val s = width / 595f // Normalized scale relative to A4 points

        // Pure white paper background
        canvas.drawColor(Color.WHITE)

        // Optional custom uploaded template background photo
        if (settings.customBackgroundPath.isNotBlank()) {
            val bgFile = File(settings.customBackgroundPath)
            if (bgFile.exists()) {
                BitmapFactory.decodeFile(bgFile.absolutePath)?.let { bg ->
                    val alphaPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                        alpha = (settings.backgroundOpacity.coerceIn(0.05f, 1f) * 255).toInt()
                    }
                    canvas.drawBitmap(bg, null, RectF(0f, 0f, width, height), alphaPaint)
                    bg.recycle()
                }
            }
        }

        val uiTypeface = ResourcesCompat.getFont(context, R.font.cairo) ?: Typeface.DEFAULT
        val uiBold = Typeface.create(uiTypeface, Typeface.BOLD)
        val handTypeface = ResourcesCompat.getFont(context, resolveInvoiceFontResId(settings.invoiceFontKey))
            ?: Typeface.DEFAULT
        val handBold = Typeface.create(handTypeface, Typeface.BOLD)
        val inkColor = settings.invoiceInkColorHex.toInt()

        val leftMargin = if (settings.showSidePrinterText && settings.sidePrinterText.isNotBlank()) 22f * s else 14f * s
        val rightMargin = 14f * s
        val topMargin = 14f * s
        val bottomMargin = 14f * s
        val contentLeft = leftMargin
        val contentRight = width - rightMargin
        val contentWidth = contentRight - contentLeft

        // Vertical printer credit along left margin
        if (settings.showSidePrinterText && settings.sidePrinterText.isNotBlank()) {
            val sidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xB8111318.toInt()
                textSize = 7.5f * s
                typeface = uiTypeface
                textAlign = Paint.Align.CENTER
            }
            canvas.save()
            canvas.translate(12f * s, height / 2f)
            canvas.rotate(-90f)
            canvas.drawText(settings.sidePrinterText, 0f, 0f, sidePaint)
            canvas.restore()
        }

        // --- TOP BLUE ROUNDED HEADER BOX ---
        val headerTop = topMargin
        val headerBottom = headerTop + 106f * s
        val headerRect = RectF(contentLeft, headerTop, contentRight, headerBottom)
        val headerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ROYAL_BLUE
            style = Paint.Style.STROKE
            strokeWidth = 2.2f * s
        }
        canvas.drawRoundRect(headerRect, 14f * s, 14f * s, headerBorderPaint)

        val headerInnerBottom = headerBottom - 16f * s
        val centerLogoX = contentLeft + contentWidth * 0.485f
        val logoRadius = 33f * s
        val logoCenterY = headerTop + (headerInnerBottom - headerTop) * 0.56f

        // LEFT: English Header text
        val enLeft = contentLeft + 8f * s
        val enRight = centerLogoX - logoRadius - 10f * s
        val enCenterX = (enLeft + enRight) / 2f
        val enWidth = enRight - enLeft

        drawCenteredTextEllipsized(
            canvas, settings.shopNameEn, enCenterX, headerTop + 23f * s, enWidth,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ROYAL_BLUE; textSize = 12.2f * s; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
        )
        drawCenteredTextEllipsized(
            canvas, settings.shopSubtitleEn, enCenterX, headerTop + 39f * s, enWidth,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK_BLACK; textSize = 9.8f * s; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
        )
        drawWrappedCenteredText(
            canvas, settings.shopAddressEn, enCenterX, headerTop + 53f * s, enWidth, 10f * s, 2,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK_BLACK; textSize = 8.0f * s; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
        )
        drawCenteredTextEllipsized(
            canvas, settings.shopPhoneEn, enCenterX, headerTop + 75f * s, enWidth,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK_BLACK; textSize = 8.2f * s; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
        )

        // CENTER: Logo badge (custom image or arched Fz emblem)
        val customLogo = if (settings.customLogoPath.isNotBlank()) {
            val f = File(settings.customLogoPath)
            if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
        } else null

        if (customLogo != null) {
            val logoRect = RectF(centerLogoX - logoRadius, logoCenterY - logoRadius, centerLogoX + logoRadius, logoCenterY + logoRadius)
            val clipPath = Path().apply { addCircle(centerLogoX, logoCenterY, logoRadius, Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(clipPath)
            canvas.drawBitmap(customLogo, null, logoRect, Paint(Paint.FILTER_BITMAP_FLAG))
            canvas.restore()
            canvas.drawCircle(centerLogoX, logoCenterY, logoRadius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ROYAL_BLUE; style = Paint.Style.STROKE; strokeWidth = 1.6f * s
            })
            customLogo.recycle()
        } else {
            // Arched Arabic shop name above blue circle
            val arcR = logoRadius * 1.15f
            val arcRect = RectF(centerLogoX - arcR, logoCenterY - arcR, centerLogoX + arcR, logoCenterY + arcR)
            val arcPath = Path().apply { addArc(arcRect, -165f, 150f) }
            canvas.drawTextOnPath(
                settings.logoArchText, arcPath, 0f, -2f * s,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = ROYAL_BLUE; textSize = 9.0f * s; typeface = uiBold; textAlign = Paint.Align.CENTER
                }
            )
            // Circular gradient emblem
            val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    centerLogoX - logoRadius * 0.25f, logoCenterY - logoRadius * 0.25f,
                    logoRadius * 1.45f,
                    intArrayOf(0xFF4F6BF7.toInt(), ROYAL_BLUE, DEEP_BLUE),
                    null, Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(centerLogoX, logoCenterY, logoRadius * 0.92f, circlePaint)

            val mono = settings.logoMonogram.ifBlank { "Fz" }
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE; style = Paint.Style.STROKE; strokeWidth = 3.2f * s
                textSize = logoRadius * 1.18f; typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ROYAL_BLUE; style = Paint.Style.FILL
                textSize = logoRadius * 1.18f; typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val baseline = logoCenterY - (fillPaint.fontMetrics.ascent + fillPaint.fontMetrics.descent) / 2f
            canvas.drawText(mono, centerLogoX, baseline, strokePaint)
            canvas.drawText(mono, centerLogoX, baseline, fillPaint)
        }

        // RIGHT: Arabic Header text
        val arLeft = centerLogoX + logoRadius + 10f * s
        val arRight = contentRight - 8f * s
        val arCenterX = (arLeft + arRight) / 2f
        val arWidth = arRight - arLeft

        drawCenteredTextEllipsized(
            canvas, settings.shopNameAr, arCenterX, headerTop + 26f * s, arWidth,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ROYAL_BLUE; textSize = 15.8f * s; typeface = uiBold; textAlign = Paint.Align.CENTER
            }
        )
        drawCenteredTextEllipsized(
            canvas, settings.shopSubtitleAr, arCenterX, headerTop + 44f * s, arWidth,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK_BLACK; textSize = 11.4f * s; typeface = uiBold; textAlign = Paint.Align.CENTER
            }
        )
        drawWrappedCenteredText(
            canvas, settings.shopAddressAr, arCenterX, headerTop + 58f * s, arWidth, 10.5f * s, 2,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK_BLACK; textSize = 8.0f * s; typeface = uiBold; textAlign = Paint.Align.CENTER
            }
        )
        drawCenteredTextEllipsized(
            canvas, settings.shopPhoneAr, arCenterX, headerTop + 79f * s, arWidth,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK_BLACK; textSize = 8.2f * s; typeface = uiBold; textAlign = Paint.Align.CENTER
            }
        )

        // --- MIDDLE RIBBON BAR (straddling bottom edge of header) ---
        val ribbonH = 26f * s
        val ribbonTop = headerBottom - ribbonH * 0.56f
        val ribbonBottom = ribbonTop + ribbonH
        val ribbonYCenter = (ribbonTop + ribbonBottom) / 2f

        val numRect = RectF(contentLeft + 8f * s, ribbonTop, contentLeft + contentWidth * 0.275f, ribbonBottom)
        val midRect = RectF(contentLeft + contentWidth * 0.31f, ribbonTop, contentLeft + contentWidth * 0.695f, ribbonBottom)
        val dateRect = RectF(contentLeft + contentWidth * 0.725f, ribbonTop, contentRight - 8f * s, ribbonBottom)

        // Decorative horizontal blue connectors
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ROYAL_BLUE; strokeWidth = 2f * s }
        listOf(numRect.right + 1f * s to midRect.left - 1f * s, midRect.right + 1f * s to dateRect.left - 1f * s).forEach { (x1, x2) ->
            canvas.drawLine(x1, ribbonYCenter - 4f * s, x2, ribbonYCenter - 4f * s, barPaint)
            canvas.drawLine(x1, ribbonYCenter, x2, ribbonYCenter, barPaint)
            canvas.drawLine(x1, ribbonYCenter + 4f * s, x2, ribbonYCenter + 4f * s, barPaint)
        }

        val whiteFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; style = Paint.Style.FILL }
        val pillStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK_BLACK; style = Paint.Style.STROKE; strokeWidth = 1.4f * s }

        // Invoice Number pill (LEFT)
        canvas.drawRoundRect(numRect, 6f * s, 6f * s, whiteFill)
        canvas.drawRoundRect(numRect, 6f * s, 6f * s, pillStroke)
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_BLACK; textSize = 10.5f * s; typeface = uiBold; textAlign = Paint.Align.RIGHT
        }
        val labelBase = ribbonYCenter - (labelPaint.fontMetrics.ascent + labelPaint.fontMetrics.descent) / 2f
        canvas.drawText("الرقم", numRect.right - 8f * s, labelBase, labelPaint)
        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = RED_NUMBER; textSize = 15.5f * s; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val numBase = ribbonYCenter - (numPaint.fontMetrics.ascent + numPaint.fontMetrics.descent) / 2f
        canvas.drawText(
            formatDigitsForDisplay(invoice.invoiceNumber, settings.useArabicDigits),
            (numRect.left + numRect.right - 34f * s) / 2f,
            numBase,
            numPaint
        )

        // Royal Blue Sale Ribbon (CENTER)
        val ribbonFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                midRect.left, midRect.top, midRect.right, midRect.top,
                intArrayOf(DEEP_BLUE, ROYAL_BLUE, BRIGHT_BLUE, ROYAL_BLUE, DEEP_BLUE),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(midRect, 6f * s, 6f * s, ribbonFill)
        canvas.drawRoundRect(midRect, 6f * s, 6f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = DEEP_BLUE; style = Paint.Style.STROKE; strokeWidth = 1.2f * s
        })

        val ribbonTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = 10.2f * s; typeface = uiBold; textAlign = Paint.Align.CENTER
        }
        val ribBase = ribbonYCenter - (ribbonTextPaint.fontMetrics.ascent + ribbonTextPaint.fontMetrics.descent) / 2f
        canvas.drawText(settings.bannerTitle, midRect.right - 38f * s, ribBase, ribbonTextPaint)

        // Checkboxes: نقداً and أجل
        drawCanvasCheckbox(canvas, midRect.left + 84f * s, ribbonYCenter, 11f * s, "نقداً", invoice.paymentType == PaymentType.CASH, uiBold, s)
        drawCanvasCheckbox(canvas, midRect.left + 20f * s, ribbonYCenter, 11f * s, "أجل", invoice.paymentType == PaymentType.CREDIT, uiBold, s)

        // Date pill (RIGHT)
        canvas.drawRoundRect(dateRect, 6f * s, 6f * s, whiteFill)
        canvas.drawRoundRect(dateRect, 6f * s, 6f * s, pillStroke)
        canvas.drawText("التاريخ", dateRect.right - 8f * s, labelBase, labelPaint)
        val dateValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor; textSize = 12.5f * s; typeface = handBold; textAlign = Paint.Align.CENTER
        }
        val dateValBase = ribbonYCenter - (dateValPaint.fontMetrics.ascent + dateValPaint.fontMetrics.descent) / 2f
        canvas.drawText(
            formatDigitsForDisplay(invoice.date, settings.useArabicDigits),
            (dateRect.left + dateRect.right - 40f * s) / 2f,
            dateValBase,
            dateValPaint
        )

        // --- CUSTOMER NAME LINE ---
        val custY = ribbonBottom + 21f * s
        val custLabelRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_BLACK; textSize = 11f * s; typeface = uiBold; textAlign = Paint.Align.RIGHT
        }
        val custLabelLeft = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_BLACK; textSize = 11f * s; typeface = uiBold; textAlign = Paint.Align.LEFT
        }
        canvas.drawText(settings.customerLabelPrefix, contentRight - 4f * s, custY, custLabelRight)
        canvas.drawText(settings.customerLabelSuffix, contentLeft + 4f * s, custY, custLabelLeft)

        val lineLeft = contentLeft + 52f * s
        val lineRight = contentRight - 88f * s
        val dottedLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_BLACK; strokeWidth = 1.1f * s; pathEffect = DashPathEffect(floatArrayOf(3f * s, 3f * s), 0f)
        }
        canvas.drawLine(lineLeft, custY + 2f * s, lineRight, custY + 2f * s, dottedLinePaint)
        if (invoice.customerName.isNotBlank()) {
            val custValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkColor; textSize = 14.5f * s; typeface = handTypeface; textAlign = Paint.Align.CENTER
            }
            drawCenteredTextEllipsized(canvas, invoice.customerName, (lineLeft + lineRight) / 2f, custY - 2f * s, lineRight - lineLeft, custValPaint)
        }

        // --- DUAL-HALF TABLE ---
        val tableTop = custY + 11f * s
        val footerAreaH = 44f * s
        val grandTotalH = if (settings.showGrandTotalBar) 24f * s else 0f
        val paymentNoteH = if (settings.showPaymentDetails && settings.paymentDetailsText.isNotBlank()) 14f * s else 0f
        val tableSectionBottom = height - bottomMargin - footerAreaH - grandTotalH - paymentNoteH
        val halfTotalH = 24f * s
        val tableHeaderH = 26f * s
        val rowsTop = tableTop + tableHeaderH + 2f * s
        val rowsBottom = tableSectionBottom - halfTotalH - 3f * s
        val gapBetweenHalves = 5f * s
        val halfWidth = (contentWidth - gapBetweenHalves) / 2f

        val rowsPerHalf = settings.rowsPerHalf.coerceIn(10, 30)
        val rightStart = pageIndex * rowsPerHalf * 2
        val leftStart = rightStart + rowsPerHalf

        // Draw LEFT half (overflow items)
        drawHalfTable(
            canvas = canvas,
            left = contentLeft,
            top = tableTop,
            width = halfWidth,
            headerH = tableHeaderH,
            rowsTop = rowsTop,
            rowsBottom = rowsBottom,
            totalTop = tableSectionBottom - halfTotalH,
            totalH = halfTotalH,
            startIndex = leftStart,
            rowCount = rowsPerHalf,
            invoice = invoice,
            halfTotal = invoice.leftHalfTotal(pageIndex, rowsPerHalf, settings.roundingMode),
            settings = settings,
            uiBold = uiBold,
            handTypeface = handTypeface,
            handBold = handBold,
            inkColor = inkColor,
            s = s
        )

        // Draw RIGHT half (primary items)
        drawHalfTable(
            canvas = canvas,
            left = contentLeft + halfWidth + gapBetweenHalves,
            top = tableTop,
            width = halfWidth,
            headerH = tableHeaderH,
            rowsTop = rowsTop,
            rowsBottom = rowsBottom,
            totalTop = tableSectionBottom - halfTotalH,
            totalH = halfTotalH,
            startIndex = rightStart,
            rowCount = rowsPerHalf,
            invoice = invoice,
            halfTotal = invoice.rightHalfTotal(pageIndex, rowsPerHalf, settings.roundingMode),
            settings = settings,
            uiBold = uiBold,
            handTypeface = handTypeface,
            handBold = handBold,
            inkColor = inkColor,
            s = s
        )

        var cursorY = tableSectionBottom + 5f * s
        val currencySuffix = if (settings.showCurrencyInTotals && settings.currencySymbol.isNotBlank()) " ${settings.currencySymbol}" else ""

        // Grand Total Bar
        if (settings.showGrandTotalBar) {
            val grandRect = RectF(contentLeft, cursorY, contentRight, cursorY + grandTotalH - 2f * s)
            canvas.drawRoundRect(grandRect, 6f * s, 6f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x44DDE3FF })
            canvas.drawRoundRect(grandRect, 6f * s, 6f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ROYAL_BLUE; style = Paint.Style.STROKE; strokeWidth = 1.4f * s
            })
            val gMidY = grandRect.centerY()
            val hasTotals = invoice.lines.any { it.lineTotal(settings.roundingMode) != null }
            val grandValStr = if (hasTotals) {
                formatAmount(invoice.grandTotal(settings.roundingMode), settings.roundingMode, settings.useArabicDigits) + currencySuffix
            } else "—"
            val gValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ROYAL_BLUE; textSize = 13.5f * s; typeface = handBold; textAlign = Paint.Align.LEFT
            }
            val gValBase = gMidY - (gValPaint.fontMetrics.ascent + gValPaint.fontMetrics.descent) / 2f
            canvas.drawText(grandValStr, grandRect.left + 12f * s, gValBase, gValPaint)

            val gLblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ROYAL_BLUE; textSize = 11.2f * s; typeface = uiBold; textAlign = Paint.Align.RIGHT
            }
            val gLblBase = gMidY - (gLblPaint.fontMetrics.ascent + gLblPaint.fontMetrics.descent) / 2f
            canvas.drawText(
                "الإجمالي العام   (عدد الأصناف: ${formatDigitsForDisplay(invoice.filledItemsCount().toString(), settings.useArabicDigits)})",
                grandRect.right - 12f * s, gLblBase, gLblPaint
            )
            cursorY += grandTotalH + 2f * s
        }

        // Optional payment/bank details line
        if (settings.showPaymentDetails && settings.paymentDetailsText.isNotBlank()) {
            val payPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK_BLACK; textSize = 8.4f * s; typeface = uiTypeface; textAlign = Paint.Align.CENTER
            }
            canvas.drawText(settings.paymentDetailsText, contentLeft + contentWidth / 2f, cursorY + 8f * s, payPaint)
            cursorY += paymentNoteH
        }

        // --- FOOTER DISCLAIMERS & SIGNATURES (fixed bottom anchor across all pages) ---
        val disclaimerY = height - bottomMargin - 28f * s
        val maxDisclaimerWidth = contentWidth * 0.48f
        val rightDiscPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_BLACK; textSize = 8.4f * s; typeface = uiBold; textAlign = Paint.Align.RIGHT
        }
        val leftDiscPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ROYAL_BLUE; textSize = 8.4f * s; typeface = uiBold; textAlign = Paint.Align.LEFT
        }
        canvas.drawText(
            TextUtils.ellipsize(settings.footerRightText, TextPaint(rightDiscPaint), maxDisclaimerWidth, TextUtils.TruncateAt.END).toString(),
            contentRight - 4f * s,
            disclaimerY,
            rightDiscPaint
        )
        canvas.drawText(
            TextUtils.ellipsize(settings.footerLeftText, TextPaint(leftDiscPaint), maxDisclaimerWidth, TextUtils.TruncateAt.END).toString(),
            contentLeft + 4f * s,
            disclaimerY,
            leftDiscPaint
        )

        val sigY = height - bottomMargin - 6f * s
        val sigLabelPaintRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_BLACK; textSize = 10.5f * s; typeface = uiBold; textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(settings.sellerSignatureLabel, contentRight - 10f * s, sigY, sigLabelPaintRight)
        canvas.drawLine(contentRight - 195f * s, sigY, contentRight - 72f * s, sigY, dottedLinePaint)

        val buyerLabelX = contentLeft + contentWidth * 0.37f
        canvas.drawText(settings.buyerSignatureLabel, buyerLabelX, sigY, sigLabelPaintRight)
        canvas.drawLine(contentLeft + 8f * s, sigY, buyerLabelX - 66f * s, sigY, dottedLinePaint)

        if (totalPages > 1) {
            canvas.drawText(
                "صفحة ${formatDigitsForDisplay((pageIndex + 1).toString(), settings.useArabicDigits)} / ${formatDigitsForDisplay(totalPages.toString(), settings.useArabicDigits)}",
                contentLeft + contentWidth / 2f,
                sigY,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ROYAL_BLUE; textSize = 8.6f * s; typeface = uiBold; textAlign = Paint.Align.CENTER }
            )
        }
    }

    private fun drawHalfTable(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        headerH: Float,
        rowsTop: Float,
        rowsBottom: Float,
        totalTop: Float,
        totalH: Float,
        startIndex: Int,
        rowCount: Int,
        invoice: Invoice,
        halfTotal: Double,
        settings: AppSettings,
        uiBold: Typeface,
        handTypeface: Typeface,
        handBold: Typeface,
        inkColor: Int,
        s: Float
    ) {
        val showPrice = settings.showPriceColumn
        val showTotal = settings.showTotalColumn

        val descW = when {
            showPrice && showTotal -> 2.15f
            showPrice || showTotal -> 2.65f
            else -> 3.4f
        }
        val qtyW = 0.72f
        val priceW = if (showPrice) 0.85f else 0f
        val totalW = if (showTotal) 0.95f else 0f
        val sumW = descW + qtyW + priceW + totalW

        val colDescRight = left + width * (descW / sumW)
        val colQtyRight = colDescRight + width * (qtyW / sumW)
        val colPriceRight = colQtyRight + width * (priceW / sumW)
        val colTotalRight = left + width

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_BLACK; style = Paint.Style.STROKE; strokeWidth = 1.25f * s
        }
        val thinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_BLACK; style = Paint.Style.STROKE; strokeWidth = 0.85f * s
        }
        val dottedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xCC111318.toInt(); strokeWidth = 0.75f * s; pathEffect = DashPathEffect(floatArrayOf(2.5f * s, 2.5f * s), 0f)
        }

        // Header rounded rect
        val headerRect = RectF(left, top, left + width, top + headerH)
        canvas.drawRoundRect(headerRect, 5f * s, 5f * s, borderPaint)

        // Vertical column separators inside header & body
        val dividers = buildList {
            add(colDescRight)
            add(colQtyRight)
            if (showPrice) add(colPriceRight)
        }
        dividers.forEach { x ->
            canvas.drawLine(x, top, x, top + headerH, thinPaint)
            canvas.drawLine(x, rowsTop, x, rowsBottom, thinPaint)
        }

        // Header labels
        val arHdr = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK_BLACK; textSize = 8.4f * s; typeface = uiBold; textAlign = Paint.Align.CENTER }
        val enHdr = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK_BLACK; textSize = 7.4f * s; typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD); textAlign = Paint.Align.CENTER }

        drawTwoLineHeader(canvas, (left + colDescRight) / 2f, headerRect.centerY(), "التفاصيــــل", "Description", arHdr, enHdr, s)
        drawTwoLineHeader(canvas, (colDescRight + colQtyRight) / 2f, headerRect.centerY(), "العدد", "Qty.", arHdr, enHdr, s)
        if (showPrice) {
            drawTwoLineHeader(canvas, (colQtyRight + colPriceRight) / 2f, headerRect.centerY(), "السعر", "Price", arHdr, enHdr, s)
        }
        if (showTotal) {
            val tLeft = if (showPrice) colPriceRight else colQtyRight
            drawTwoLineHeader(canvas, (tLeft + colTotalRight) / 2f, headerRect.centerY(), "الإجمالي", "Total", arHdr, enHdr, s)
        }

        // Rows outer box
        canvas.drawRect(left, rowsTop, left + width, rowsBottom, borderPaint)

        val rowH = (rowsBottom - rowsTop) / rowCount
        val descFontSize = settings.invoiceFontSizeSp.coerceIn(7f, 15f) * 1.18f * s
        val numFontSize = (settings.invoiceFontSizeSp - 1.0f).coerceIn(6.5f, 13.5f) * 1.12f * s

        val descPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor; this.textSize = descFontSize; typeface = handTypeface; textAlign = Paint.Align.CENTER
        }
        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor; this.textSize = numFontSize; typeface = handTypeface; textAlign = Paint.Align.CENTER
        }

        for (i in 0 until rowCount) {
            val yTop = rowsTop + i * rowH
            val yBot = yTop + rowH
            val yMid = (yTop + yBot) / 2f

            if (i < rowCount - 1) {
                canvas.drawLine(left + 1f * s, yBot, colDescRight - 1f * s, yBot, dottedPaint)
                canvas.drawLine(colDescRight, yBot, colTotalRight, yBot, thinPaint)
            }

            val line = invoice.lines.getOrNull(startIndex + i) ?: continue
            val showCheck = settings.includeWarehouseChecksInExport && !line.isBlank
            if (showCheck && line.isReceivedInWarehouse) {
                canvas.drawRect(
                    left + 0.8f * s,
                    yTop + 0.5f * s,
                    colTotalRight - 0.8f * s,
                    yBot - 0.5f * s,
                    Paint().apply { color = 0x55D7F2E3 }
                )
            }
            if (showCheck) {
                val boxSize = (rowH * 0.52f).coerceIn(7f * s, 11.5f * s)
                val bx = left + 2.5f * s
                val by = yMid - boxSize / 2f
                val boxRect = RectF(bx, by, bx + boxSize, by + boxSize)
                if (line.isReceivedInWarehouse) {
                    canvas.drawRoundRect(boxRect, 2f * s, 2f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1B7F4B.toInt() })
                    val tick = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.WHITE; strokeWidth = 1.4f * s; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND
                    }
                    canvas.drawLine(bx + boxSize * 0.22f, yMid, bx + boxSize * 0.45f, by + boxSize * 0.78f, tick)
                    canvas.drawLine(bx + boxSize * 0.45f, by + boxSize * 0.78f, bx + boxSize * 0.82f, by + boxSize * 0.22f, tick)
                } else {
                    canvas.drawRoundRect(boxRect, 2f * s, 2f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = 0x80111318.toInt(); style = Paint.Style.STROKE; strokeWidth = 0.8f * s
                    })
                }
            }

            val descBase = yMid - (descPaint.fontMetrics.ascent + descPaint.fontMetrics.descent) / 2f
            val numBase = yMid - (numPaint.fontMetrics.ascent + numPaint.fontMetrics.descent) / 2f

            if (line.description.isNotBlank()) {
                val descLeftPad = if (showCheck) 14f * s else 3f * s
                drawCenteredTextEllipsized(
                    canvas,
                    line.description,
                    (left + descLeftPad + colDescRight) / 2f,
                    descBase,
                    (colDescRight - left - descLeftPad) - 4f * s,
                    descPaint
                )
            }
            if (line.qty.isNotBlank()) {
                drawCenteredTextEllipsized(canvas, formatDigitsForDisplay(line.qty, settings.useArabicDigits), (colDescRight + colQtyRight) / 2f, numBase, (colQtyRight - colDescRight) - 2f * s, numPaint)
            }
            if (showPrice && line.price.isNotBlank()) {
                drawCenteredTextEllipsized(canvas, formatDigitsForDisplay(line.price, settings.useArabicDigits), (colQtyRight + colPriceRight) / 2f, numBase, (colPriceRight - colQtyRight) - 2f * s, numPaint)
            }
            if (showTotal) {
                val lt = line.lineTotal(settings.roundingMode)
                if (lt != null) {
                    val tLeft = if (showPrice) colPriceRight else colQtyRight
                    drawCenteredTextEllipsized(
                        canvas,
                        formatAmount(lt, settings.roundingMode, settings.useArabicDigits),
                        (tLeft + colTotalRight) / 2f,
                        numBase,
                        (colTotalRight - tLeft) - 2f * s,
                        numPaint
                    )
                }
            }
        }

        // Half Total pill ("الإجمالي")
        val totRect = RectF(left, totalTop, left + width, totalTop + totalH)
        val lblWidth = 54f * s
        val lblLeft = totRect.right - lblWidth
        canvas.drawRoundRect(totRect, 5f * s, 5f * s, borderPaint)
        canvas.drawRect(lblLeft, totalTop + 1f * s, totRect.right - 1f * s, totRect.bottom - 1f * s, Paint().apply { color = 0x33DDE3FF })
        canvas.drawLine(lblLeft, totalTop, lblLeft, totRect.bottom, thinPaint)

        val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_BLACK; this.textSize = 9.5f * s; typeface = uiBold; textAlign = Paint.Align.CENTER
        }
        canvas.drawText("الإجمالي", (lblLeft + totRect.right) / 2f, totRect.centerY() - (lblPaint.fontMetrics.ascent + lblPaint.fontMetrics.descent) / 2f, lblPaint)

        val anyCalc = (startIndex until (startIndex + rowCount).coerceAtMost(invoice.lines.size))
            .any { invoice.lines[it].lineTotal(settings.roundingMode) != null }
        if (anyCalc) {
            val suffix = if (settings.showCurrencyInTotals && settings.currencySymbol.isNotBlank()) " ${settings.currencySymbol}" else ""
            val totText = formatAmount(halfTotal, settings.roundingMode, settings.useArabicDigits) + suffix
            val totPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkColor; this.textSize = numFontSize; typeface = handBold; textAlign = Paint.Align.CENTER
            }
            drawCenteredTextEllipsized(
                canvas, totText, (left + lblLeft) / 2f,
                totRect.centerY() - (totPaint.fontMetrics.ascent + totPaint.fontMetrics.descent) / 2f,
                (lblLeft - left) - 4f * s, totPaint
            )
        }
    }

    private fun drawTwoLineHeader(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        ar: String,
        en: String,
        arPaint: Paint,
        enPaint: Paint,
        s: Float
    ) {
        canvas.drawText(ar, cx, cy - 2f * s, arPaint)
        canvas.drawText(en, cx, cy + 8.2f * s, enPaint)
    }

    private fun drawCanvasCheckbox(
        canvas: Canvas,
        startX: Float,
        cy: Float,
        boxSize: Float,
        label: String,
        checked: Boolean,
        uiBold: Typeface,
        s: Float
    ) {
        val box = RectF(startX, cy - boxSize / 2f, startX + boxSize, cy + boxSize / 2f)
        canvas.drawRoundRect(box, 2f * s, 2f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        canvas.drawRoundRect(box, 2f * s, 2f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_BLACK; style = Paint.Style.STROKE; strokeWidth = 0.9f * s
        })
        if (checked) {
            val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ROYAL_BLUE; strokeWidth = 1.8f * s; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND
            }
            canvas.drawLine(box.left + boxSize * 0.2f, box.centerY(), box.centerX(), box.bottom - boxSize * 0.2f, tickPaint)
            canvas.drawLine(box.centerX(), box.bottom - boxSize * 0.2f, box.right - boxSize * 0.15f, box.top + boxSize * 0.18f, tickPaint)
        }
        val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = 9.6f * s; typeface = uiBold; textAlign = Paint.Align.LEFT
        }
        canvas.drawText(label, box.right + 4f * s, cy - (lblPaint.fontMetrics.ascent + lblPaint.fontMetrics.descent) / 2f, lblPaint)
    }

    private fun drawCenteredTextEllipsized(
        canvas: Canvas,
        text: String,
        cx: Float,
        baselineY: Float,
        maxWidth: Float,
        paint: Paint
    ) {
        if (text.isBlank() || maxWidth <= 2f) return
        val tp = TextPaint(paint)
        val clipped = TextUtils.ellipsize(text, tp, maxWidth, TextUtils.TruncateAt.END).toString()
        canvas.drawText(clipped, cx, baselineY, paint)
    }

    private fun drawWrappedCenteredText(
        canvas: Canvas,
        text: String,
        cx: Float,
        firstBaselineY: Float,
        maxWidth: Float,
        lineStep: Float,
        maxLines: Int,
        paint: Paint
    ) {
        if (text.isBlank() || maxWidth <= 4f) return
        val words = text.trim().split(Regex("\\s+"))
        val lines = mutableListOf<String>()
        var current = ""
        for (w in words) {
            val candidate = if (current.isEmpty()) w else "$current $w"
            if (paint.measureText(candidate) <= maxWidth || current.isEmpty()) {
                current = candidate
            } else {
                lines.add(current)
                current = w
                if (lines.size >= maxLines) break
            }
        }
        if (lines.size < maxLines && current.isNotEmpty()) lines.add(current)
        lines.forEachIndexed { idx, line ->
            drawCenteredTextEllipsized(canvas, line, cx, firstBaselineY + idx * lineStep, maxWidth, paint)
        }
    }
}
