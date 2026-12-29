package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppSettings
import com.example.data.FontChoice
import com.example.data.InkColorChoice
import com.example.data.NumberRounding
import com.example.ui.theme.InvoiceRedNumber
import com.example.ui.theme.InvoiceRoyalBlue
import com.example.ui.theme.PaperWhite

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onPickLogo: (Uri) -> Unit,
    onPickBackground: (Uri) -> Unit,
    onClearHeaderFooter: () -> Unit,
    onResetDefault: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onPickLogo(uri) }

    val bgPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onPickBackground(uri) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Typography & Ink inside the invoice
        SettingsCard(title = "الخط والحبر داخل الفاتورة") {
            Text("نوع الخط العربي", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FontChoice.ALL.forEach { choice ->
                    FilterChip(
                        selected = settings.invoiceFontKey == choice.key,
                        onClick = { onUpdateSettings { it.copy(invoiceFontKey = choice.key) } },
                        label = { Text(choice.labelAr, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = InvoiceRoyalBlue,
                            selectedLabelColor = PaperWhite
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text("حجم الخط داخل الخلايا: ${"%.1f".format(settings.invoiceFontSizeSp)}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Slider(
                value = settings.invoiceFontSizeSp,
                onValueChange = { v -> onUpdateSettings { it.copy(invoiceFontSizeSp = v) } },
                valueRange = 8f..14.5f
            )

            Text("لون الخط (القلم)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                InkColorChoice.ALL.forEach { choice ->
                    val selected = settings.invoiceInkColorHex == choice.hex
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(choice.color)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) InvoiceRoyalBlue else Color.Gray,
                                    shape = CircleShape
                                )
                                .clickable { onUpdateSettings { it.copy(invoiceInkColorHex = choice.hex) } }
                        )
                        Text(choice.labelAr, fontSize = 10.sp)
                    }
                }
            }
        }

        // 2. Columns, Currency & Rounding
        SettingsCard(title = "الأعمدة والحسابات والعملة") {
            SettingSwitchRow(
                label = "إظهار عمود المبلغ لكل صنف",
                checked = settings.showTotalColumn,
                onCheckedChange = { c -> onUpdateSettings { it.copy(showTotalColumn = c) } }
            )
            SettingSwitchRow(
                label = "إظهار شريط الإجمالي العام أسفل الفاتورة",
                checked = settings.showGrandTotalBar,
                onCheckedChange = { c -> onUpdateSettings { it.copy(showGrandTotalBar = c) } }
            )
            SettingSwitchRow(
                label = "إظهار رمز العملة بجانب الإجماليات",
                checked = settings.showCurrencyInTotals,
                onCheckedChange = { c -> onUpdateSettings { it.copy(showCurrencyInTotals = c) } }
            )
            SettingSwitchRow(
                label = "استخدام الأرقام العربية (١٢٣)",
                checked = settings.useArabicDigits,
                onCheckedChange = { c -> onUpdateSettings { it.copy(useArabicDigits = c) } }
            )
            SettingSwitchRow(
                label = "تفعيل علامة نزول الأصناف للمخزن",
                checked = settings.showWarehouseCheckmarks,
                onCheckedChange = { c -> onUpdateSettings { it.copy(showWarehouseCheckmarks = c) } }
            )
            SettingSwitchRow(
                label = "إظهار علامة المخزن في الطباعة و PDF/الصورة",
                checked = settings.includeWarehouseChecksInExport,
                onCheckedChange = { c -> onUpdateSettings { it.copy(includeWarehouseChecksInExport = c) } }
            )

            Text("العملة", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("ر.ي", "ر.س", "$", "د.إ", "ع.د", "ج.م").forEach { cur ->
                    FilterChip(
                        selected = settings.currencySymbol == cur,
                        onClick = { onUpdateSettings { it.copy(currencySymbol = cur) } },
                        label = { Text(cur, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = InvoiceRoyalBlue,
                            selectedLabelColor = PaperWhite
                        )
                    )
                }
            }
            OutlinedTextField(
                value = settings.currencySymbol,
                onValueChange = { v -> onUpdateSettings { it.copy(currencySymbol = v) } },
                label = { Text("عملة مخصصة") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("التقريب العشري", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                NumberRounding.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.roundingMode == mode,
                        onClick = { onUpdateSettings { it.copy(roundingMode = mode) } },
                        label = { Text(mode.labelAr, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = InvoiceRoyalBlue,
                            selectedLabelColor = PaperWhite
                        )
                    )
                }
            }

            Text("عدد الأسطر في كل شق: ${settings.rowsPerHalf} (${settings.rowsPerHalf * 2} صنف بالصفحة)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Slider(
                value = settings.rowsPerHalf.toFloat(),
                onValueChange = { v -> onUpdateSettings { it.copy(rowsPerHalf = v.toInt()) } },
                valueRange = 14f..26f,
                steps = 11
            )

            OutlinedTextField(
                value = settings.nextInvoiceNumber.toString(),
                onValueChange = { v ->
                    val parsed = v.filter { it.isDigit() }.toIntOrNull()
                    if (parsed != null && parsed > 0) onUpdateSettings { it.copy(nextInvoiceNumber = parsed) }
                },
                label = { Text("رقم الفاتورة التلقائي القادم") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // 3. Header & Logo customization
        SettingsCard(title = "الترويسة والشعار") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = InvoiceRoyalBlue),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("upload_logo_button")
                ) {
                    Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("رفع شعار المحل", fontSize = 12.sp)
                }
                if (settings.customLogoPath.isNotBlank()) {
                    OutlinedButton(
                        onClick = { onUpdateSettings { it.copy(customLogoPath = "") } }
                    ) { Text("إلغاء الشعار", color = InvoiceRedNumber, fontSize = 12.sp) }
                }
            }

            OutlinedTextField(
                value = settings.shopNameAr,
                onValueChange = { v -> onUpdateSettings { it.copy(shopNameAr = v) } },
                label = { Text("اسم المحل (عربي)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = settings.shopSubtitleAr,
                onValueChange = { v -> onUpdateSettings { it.copy(shopSubtitleAr = v) } },
                label = { Text("النشاط (عربي)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = settings.shopAddressAr,
                onValueChange = { v -> onUpdateSettings { it.copy(shopAddressAr = v) } },
                label = { Text("العنوان (عربي)") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = settings.shopPhoneAr,
                onValueChange = { v -> onUpdateSettings { it.copy(shopPhoneAr = v) } },
                label = { Text("الأرقام (عربي)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = settings.shopNameEn,
                onValueChange = { v -> onUpdateSettings { it.copy(shopNameEn = v) } },
                label = { Text("اسم المحل (إنجليزي)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = settings.shopSubtitleEn,
                onValueChange = { v -> onUpdateSettings { it.copy(shopSubtitleEn = v) } },
                label = { Text("النشاط (إنجليزي)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = settings.shopAddressEn,
                onValueChange = { v -> onUpdateSettings { it.copy(shopAddressEn = v) } },
                label = { Text("العنوان (إنجليزي)") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = settings.shopPhoneEn,
                onValueChange = { v -> onUpdateSettings { it.copy(shopPhoneEn = v) } },
                label = { Text("الأرقام (إنجليزي)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = settings.logoMonogram,
                onValueChange = { v -> onUpdateSettings { it.copy(logoMonogram = v.take(4)) } },
                label = { Text("رمز الشعار الدائري (مثل Fz)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = settings.bannerTitle,
                onValueChange = { v -> onUpdateSettings { it.copy(bannerTitle = v) } },
                label = { Text("عنوان الشريط الأزرق (فاتورة بيع)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // 4. Custom Template Background Image
        SettingsCard(title = "خلفية قالب فاتورة مخصص") {
            Text(
                "يمكنك رفع صورة قالب الفاتورة الأصلي أو أي قالب آخر لتظهر كخلفية تحت الخلايا.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        bgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = InvoiceRoyalBlue),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("upload_background_button")
                ) {
                    Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("رفع صورة قالب", fontSize = 12.sp)
                }
                if (settings.customBackgroundPath.isNotBlank()) {
                    OutlinedButton(
                        onClick = { onUpdateSettings { it.copy(customBackgroundPath = "") } }
                    ) { Text("إزالة الخلفية", color = InvoiceRedNumber, fontSize = 12.sp) }
                }
            }
            if (settings.customBackgroundPath.isNotBlank()) {
                Text("شفافية الخلفية: ${(settings.backgroundOpacity * 100).toInt()}%", fontSize = 12.sp)
                Slider(
                    value = settings.backgroundOpacity,
                    onValueChange = { v -> onUpdateSettings { it.copy(backgroundOpacity = v) } },
                    valueRange = 0.08f..1f
                )
            }
        }

        // 5. Footer & Payment details
        SettingsCard(title = "التذييل وبيانات الدفع") {
            SettingSwitchRow(
                label = "إظهار سطر بيانات الدفع/الحساب البنكي",
                checked = settings.showPaymentDetails,
                onCheckedChange = { c -> onUpdateSettings { it.copy(showPaymentDetails = c) } }
            )
            if (settings.showPaymentDetails) {
                OutlinedTextField(
                    value = settings.paymentDetailsText,
                    onValueChange = { v -> onUpdateSettings { it.copy(paymentDetailsText = v) } },
                    label = { Text("بيانات الحساب أو التحويل") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            OutlinedTextField(
                value = settings.footerRightText,
                onValueChange = { v -> onUpdateSettings { it.copy(footerRightText = v) } },
                label = { Text("نص الملاحظة اليمنى أسفل الفاتورة") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = settings.footerLeftText,
                onValueChange = { v -> onUpdateSettings { it.copy(footerLeftText = v) } },
                label = { Text("نص الإقرار اليسرى أسفل الفاتورة") },
                modifier = Modifier.fillMaxWidth()
            )
            SettingSwitchRow(
                label = "إظهار نص المطبعة الجانبي العمودي",
                checked = settings.showSidePrinterText,
                onCheckedChange = { c -> onUpdateSettings { it.copy(showSidePrinterText = c) } }
            )
        }

        // One-tap Clear Header & Footer button
        Button(
            onClick = onClearHeaderFooter,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFFFF4E5),
                contentColor = Color(0xFFB45309)
            ),
            border = BorderStroke(1.dp, Color(0xFFB45309).copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("clear_header_footer_button")
        ) {
            Icon(Icons.Outlined.RestartAlt, contentDescription = null, tint = Color(0xFFB45309))
            Spacer(modifier = Modifier.width(6.dp))
            Text("إفراغ ترويسة وتذييل الفاتورة", fontWeight = FontWeight.Bold)
        }

        // Reset button
        OutlinedButton(
            onClick = onResetDefault,
            border = BorderStroke(1.dp, InvoiceRedNumber.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("reset_settings_button")
        ) {
            Icon(Icons.Outlined.RestartAlt, contentDescription = null, tint = InvoiceRedNumber)
            Spacer(modifier = Modifier.width(6.dp))
            Text("استعادة القالب الأصلي الافتراضي", color = InvoiceRedNumber, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = InvoiceRoyalBlue
            )
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
