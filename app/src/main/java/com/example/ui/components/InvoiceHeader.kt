package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.AppSettings
import com.example.data.CustomerSuggestion
import com.example.data.Invoice
import com.example.data.PaymentType
import com.example.data.formatDigitsForDisplay
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InvoiceBrightBlue
import com.example.ui.theme.InvoiceDeepBlue
import com.example.ui.theme.InvoiceRedNumber
import com.example.ui.theme.InvoiceRoyalBlue
import com.example.ui.theme.PaperWhite
import java.io.File

@Composable
fun InvoiceHeaderSection(
    invoice: Invoice,
    settings: AppSettings,
    handwritingFont: FontFamily,
    inkColor: Color,
    editable: Boolean,
    customerSuggestions: List<CustomerSuggestion>,
    onDateChange: (String) -> Unit,
    onInvoiceNumberChange: (String) -> Unit,
    onPaymentTypeChange: (PaymentType) -> Unit,
    onCustomerNameChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(modifier = modifier.fillMaxWidth()) {
            // Top blue rounded header box matching original Fayez pad (fixed height for rock-solid layout stability)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(81.dp)
                        .align(Alignment.TopCenter),
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.6.dp, InvoiceRoyalBlue)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 8.dp, end = 8.dp, top = 5.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Physical LEFT: English details
                        Column(
                            modifier = Modifier.weight(1.25f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = settings.shopNameEn,
                                color = InvoiceRoyalBlue,
                                fontSize = 8.5.sp,
                                lineHeight = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = settings.shopSubtitleEn,
                                color = InkBlack,
                                fontSize = 7.2.sp,
                                lineHeight = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = settings.shopAddressEn,
                                color = InkBlack,
                                fontSize = 5.8.sp,
                                lineHeight = 7.2.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = settings.shopPhoneEn,
                                color = InkBlack,
                                fontSize = 5.8.sp,
                                lineHeight = 7.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Physical CENTER: Circular Fz logo badge (or custom uploaded logo)
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(54.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ShopEmblemBadge(settings = settings)
                        }

                        // Physical RIGHT: Arabic details
                        Column(
                            modifier = Modifier.weight(1.3f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = settings.shopNameAr,
                                color = InvoiceRoyalBlue,
                                fontFamily = CairoFontFamily,
                                fontSize = 10.5.sp,
                                lineHeight = 13.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                style = TextStyle(textDirection = TextDirection.Rtl),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = settings.shopSubtitleAr,
                                color = InkBlack,
                                fontFamily = CairoFontFamily,
                                fontSize = 7.8.sp,
                                lineHeight = 10.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                style = TextStyle(textDirection = TextDirection.Rtl),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = settings.shopAddressAr,
                                color = InkBlack,
                                fontFamily = CairoFontFamily,
                                fontSize = 5.8.sp,
                                lineHeight = 7.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                style = TextStyle(textDirection = TextDirection.Rtl),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = settings.shopPhoneAr,
                                color = InkBlack,
                                fontFamily = CairoFontFamily,
                                fontSize = 6.0.sp,
                                lineHeight = 7.5.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                style = TextStyle(textDirection = TextDirection.Rtl),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Middle ribbon bar straddling the bottom border of the header box
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    // LEFT: Invoice Number pill (red number)
                    NumberPillBox(
                        value = invoice.invoiceNumber,
                        editable = editable,
                        onValueChange = onInvoiceNumberChange,
                        useArabicDigits = settings.useArabicDigits,
                        modifier = Modifier.weight(0.95f)
                    )

                    // Subtle blue double line connector
                    DecorativeDoubleBar(modifier = Modifier.width(6.dp))

                    // CENTER: Royal Blue Ribbon (فاتورة بيع | □ نقداً | □ أجل)
                    SaleTypeRibbon(
                        title = settings.bannerTitle,
                        paymentType = invoice.paymentType,
                        editable = editable,
                        onPaymentTypeChange = onPaymentTypeChange,
                        modifier = Modifier.weight(1.42f)
                    )

                    // Subtle blue double line connector
                    DecorativeDoubleBar(modifier = Modifier.width(6.dp))

                    // RIGHT: Date pill
                    DatePillBox(
                        value = invoice.date,
                        editable = editable,
                        handwritingFont = handwritingFont,
                        inkColor = inkColor,
                        useArabicDigits = settings.useArabicDigits,
                        onValueChange = onDateChange,
                        modifier = Modifier.weight(1.05f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Customer line: [المحترم] ....... [customer name] ... المطلوب من الأخ /
            CustomerNameRow(
                customerName = invoice.customerName,
                prefix = settings.customerLabelPrefix,
                suffix = settings.customerLabelSuffix,
                handwritingFont = handwritingFont,
                inkColor = inkColor,
                editable = editable,
                suggestions = customerSuggestions,
                onCustomerNameChange = onCustomerNameChange
            )
        }
    }
}

@Composable
private fun DecorativeDoubleBar(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.height(10.dp)) {
        drawLine(InvoiceRoyalBlue, Offset(0f, 1f), Offset(size.width, 1f), strokeWidth = 1.4f)
        drawLine(InvoiceRoyalBlue, Offset(0f, 4.5f), Offset(size.width, 4.5f), strokeWidth = 2.2f)
        drawLine(InvoiceRoyalBlue, Offset(0f, 8.5f), Offset(size.width, 8.5f), strokeWidth = 1.4f)
    }
}

@Composable
private fun NumberPillBox(
    value: String,
    editable: Boolean,
    onValueChange: (String) -> Unit,
    useArabicDigits: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.height(22.dp),
        shape = RoundedCornerShape(6.dp),
        color = PaperWhite,
        border = BorderStroke(1.2.dp, InkBlack)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                if (editable) {
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        cursorBrush = SolidColor(InvoiceRedNumber),
                        textStyle = TextStyle(
                            color = InvoiceRedNumber,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            fontFamily = FontFamily.SansSerif,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("invoice_number_input")
                    )
                } else {
                    Text(
                        text = formatDigitsForDisplay(value, useArabicDigits),
                        color = InvoiceRedNumber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
            Text(
                text = "الرقم",
                color = InkBlack,
                fontFamily = CairoFontFamily,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Bold,
                style = TextStyle(textDirection = TextDirection.Rtl)
            )
        }
    }
}

@Composable
private fun DatePillBox(
    value: String,
    editable: Boolean,
    handwritingFont: FontFamily,
    inkColor: Color,
    useArabicDigits: Boolean,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.height(22.dp),
        shape = RoundedCornerShape(6.dp),
        color = PaperWhite,
        border = BorderStroke(1.2.dp, InkBlack)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                if (editable) {
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        cursorBrush = SolidColor(InvoiceRoyalBlue),
                        textStyle = TextStyle(
                            color = inkColor,
                            fontFamily = handwritingFont,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("invoice_date_input")
                    )
                } else {
                    Text(
                        text = formatDigitsForDisplay(value, useArabicDigits),
                        color = inkColor,
                        fontFamily = handwritingFont,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = "التاريخ",
                color = InkBlack,
                fontFamily = CairoFontFamily,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Bold,
                style = TextStyle(textDirection = TextDirection.Rtl)
            )
        }
    }
}

@Composable
private fun SaleTypeRibbon(
    title: String,
    paymentType: PaymentType,
    editable: Boolean,
    onPaymentTypeChange: (PaymentType) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(22.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(InvoiceDeepBlue, InvoiceRoyalBlue, InvoiceBrightBlue, InvoiceRoyalBlue, InvoiceDeepBlue)
                )
            )
            .border(1.dp, InvoiceDeepBlue, RoundedCornerShape(5.dp))
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            // Left: أجل checkbox
            PaymentCheckChip(
                label = "أجل",
                checked = paymentType == PaymentType.CREDIT,
                editable = editable,
                tag = "payment_credit_checkbox",
                onToggle = {
                    onPaymentTypeChange(
                        if (paymentType == PaymentType.CREDIT) PaymentType.NONE else PaymentType.CREDIT
                    )
                }
            )
            // Center: نقداً checkbox
            PaymentCheckChip(
                label = "نقداً",
                checked = paymentType == PaymentType.CASH,
                editable = editable,
                tag = "payment_cash_checkbox",
                onToggle = {
                    onPaymentTypeChange(
                        if (paymentType == PaymentType.CASH) PaymentType.NONE else PaymentType.CASH
                    )
                }
            )
            // Right: فاتورة بيع title
            Text(
                text = title,
                color = PaperWhite,
                fontFamily = CairoFontFamily,
                fontSize = 7.2.sp,
                fontWeight = FontWeight.Bold,
                style = TextStyle(textDirection = TextDirection.Rtl),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PaymentCheckChip(
    label: String,
    checked: Boolean,
    editable: Boolean,
    tag: String,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .testTag(tag)
            .clickable(enabled = editable, onClick = onToggle)
            .padding(horizontal = 2.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(PaperWhite, RoundedCornerShape(2.dp))
                .border(0.8.dp, InkBlack, RoundedCornerShape(2.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Text(
                    text = "✓",
                    color = InvoiceRoyalBlue,
                    fontSize = 8.sp,
                    lineHeight = 8.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        Text(
            text = label,
            color = PaperWhite,
            fontFamily = CairoFontFamily,
            fontSize = 7.0.sp,
            fontWeight = FontWeight.Bold,
            style = TextStyle(textDirection = TextDirection.Rtl),
            maxLines = 1
        )
    }
}

@Composable
private fun CustomerNameRow(
    customerName: String,
    prefix: String,
    suffix: String,
    handwritingFont: FontFamily,
    inkColor: Color,
    editable: Boolean,
    suggestions: List<CustomerSuggestion>,
    onCustomerNameChange: (String) -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val filteredSuggestions = remember(customerName, suggestions, focused) {
        if (!editable || !focused) {
            emptyList()
        } else {
            val q = customerName.trim()
            if (q.isEmpty()) {
                suggestions.take(6)
            } else {
                suggestions.filter { it.name.contains(q, ignoreCase = true) && it.name != q }.take(6)
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 1.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = suffix,
            color = InkBlack,
            fontFamily = CairoFontFamily,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            style = TextStyle(textDirection = TextDirection.Rtl)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (editable) {
                        BasicTextField(
                            value = customerName,
                            onValueChange = onCustomerNameChange,
                            singleLine = true,
                            cursorBrush = SolidColor(InvoiceRoyalBlue),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focused = false }),
                            textStyle = TextStyle(
                                color = inkColor,
                                fontFamily = handwritingFont,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                textDirection = TextDirection.Rtl,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { focused = it.isFocused }
                                .testTag("customer_name_input")
                        )
                    } else {
                        Text(
                            text = customerName,
                            color = inkColor,
                            fontFamily = handwritingFont,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            style = TextStyle(textDirection = TextDirection.Rtl),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                // Dotted baseline matching printed invoice
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                ) {
                    drawLine(
                        color = InkBlack,
                        start = Offset(0f, 0f),
                        end = Offset(size.width, 0f),
                        strokeWidth = 1.4f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 3f), 0f)
                    )
                }
            }

            if (filteredSuggestions.isNotEmpty()) {
                DropdownMenu(
                    expanded = true,
                    onDismissRequest = { focused = false },
                    modifier = Modifier.background(PaperWhite)
                ) {
                    filteredSuggestions.forEach { customer ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = customer.name,
                                    fontFamily = CairoFontFamily,
                                    fontSize = 13.sp,
                                    style = TextStyle(textDirection = TextDirection.Rtl)
                                )
                            },
                            onClick = {
                                onCustomerNameChange(customer.name)
                                focused = false
                            }
                        )
                    }
                }
            }
        }
        Text(
            text = prefix,
            color = InkBlack,
            fontFamily = CairoFontFamily,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            style = TextStyle(textDirection = TextDirection.Rtl)
        )
    }
}

@Composable
fun ShopEmblemBadge(settings: AppSettings, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val customBitmap: Bitmap? = remember(settings.customLogoPath) {
        if (settings.customLogoPath.isNotBlank()) {
            val f = File(settings.customLogoPath)
            if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
        } else {
            null
        }
    }

    if (customBitmap != null) {
        Image(
            bitmap = customBitmap.asImageBitmap(),
            contentDescription = stringResource(R.string.desc_shop_logo),
            contentScale = ContentScale.Crop,
            modifier = modifier
                .fillMaxSize()
                .clip(CircleShape)
                .border(1.4.dp, InvoiceRoyalBlue, CircleShape)
        )
    } else if (settings.logoArchText.isNotBlank() || settings.logoMonogram.isNotBlank()) {
        val cairoTypeface = remember(context) {
            ResourcesCompat.getFont(context, R.font.cairo) ?: Typeface.DEFAULT_BOLD
        }
        Canvas(modifier = modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h * 0.57f
            val r = w * 0.37f

            // Arched Arabic shop text along upper rim matching original logo
            if (settings.logoArchText.isNotBlank()) {
                drawIntoCanvas { canvas ->
                    val native = canvas.nativeCanvas
                    val arcRect = RectF(cx - r * 1.18f, cy - r * 1.18f, cx + r * 1.18f, cy + r * 1.18f)
                    val arcPath = AndroidPath().apply {
                        addArc(arcRect, -165f, 150f)
                    }
                    val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = InvoiceRoyalBlue.toArgb()
                        textSize = w * 0.145f
                        typeface = Typeface.create(cairoTypeface, Typeface.BOLD)
                        textAlign = Paint.Align.CENTER
                    }
                    native.drawTextOnPath(settings.logoArchText, arcPath, 0f, -1f, arcPaint)
                }
            }

            if (settings.logoMonogram.isNotBlank()) {
                // Blue circular emblem with subtle white inner ring
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF4F6BF7), InvoiceRoyalBlue, InvoiceDeepBlue),
                        center = Offset(cx - r * 0.25f, cy - r * 0.25f),
                        radius = r * 1.4f
                    ),
                    radius = r,
                    center = Offset(cx, cy)
                )

                // Crisp outlined monogram
                drawIntoCanvas { canvas ->
                    val native = canvas.nativeCanvas
                    val monoStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.White.toArgb()
                        style = Paint.Style.STROKE
                        strokeWidth = w * 0.045f
                        textSize = r * 1.25f
                        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                        textAlign = Paint.Align.CENTER
                    }
                    val monoFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = InvoiceRoyalBlue.toArgb()
                        style = Paint.Style.FILL
                        textSize = r * 1.25f
                        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                        textAlign = Paint.Align.CENTER
                    }
                    val metrics = monoFill.fontMetrics
                    val baseline = cy - (metrics.ascent + metrics.descent) / 2f
                    native.drawText(settings.logoMonogram, cx, baseline, monoStroke)
                    native.drawText(settings.logoMonogram, cx, baseline, monoFill)
                }
            }
        }
    }
}
