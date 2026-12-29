package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FitScreen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppSettings
import com.example.data.Invoice
import com.example.data.PrintPaperSize
import com.example.ui.components.InvoiceSheet
import com.example.ui.theme.InvoiceRoyalBlue
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.WhatsAppGreen

@Composable
fun PreviewScreen(
    invoice: Invoice,
    pageIndex: Int,
    settings: AppSettings,
    zoomScale: Float,
    paperSize: PrintPaperSize,
    onSelectPage: (Int) -> Unit,
    onPaperSizeChange: (PrintPaperSize) -> Unit,
    onZoomChange: (Float) -> Unit,
    onPrint: (PrintPaperSize) -> Unit,
    onSavePdf: (PrintPaperSize) -> Unit,
    onSavePng: () -> Unit,
    onShareWhatsAppImage: () -> Unit,
    onSharePdf: (PrintPaperSize) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val totalPages = invoice.pageCount(settings.rowsPerHalf)
    var showAllPages by remember(invoice.id, totalPages) { mutableStateOf(totalPages > 1) }
    val verticalScroll = rememberScrollState()
    val horizontalScroll = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Paper size & page switcher bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PrintPaperSize.entries.forEach { size ->
                        FilterChip(
                            selected = paperSize == size,
                            onClick = { onPaperSizeChange(size) },
                            label = {
                                Text(text = "ورق ${size.labelAr}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = InvoiceRoyalBlue,
                                selectedLabelColor = PaperWhite
                            ),
                            modifier = Modifier.testTag("paper_size_${size.labelAr.lowercase()}")
                        )
                    }
                    if (totalPages > 1) {
                        FilterChip(
                            selected = showAllPages,
                            onClick = { showAllPages = true },
                            label = { Text("الكل ($totalPages)", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = InvoiceRoyalBlue,
                                selectedLabelColor = PaperWhite
                            ),
                            modifier = Modifier.testTag("preview_all_pages_chip")
                        )
                        for (p in 0 until totalPages) {
                            FilterChip(
                                selected = !showAllPages && pageIndex == p,
                                onClick = {
                                    showAllPages = false
                                    onSelectPage(p)
                                },
                                label = { Text("ص ${p + 1}", fontSize = 11.sp) }
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onZoomChange(zoomScale - 0.15f) }) {
                        Icon(Icons.Outlined.ZoomOut, contentDescription = "تصغير", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { onZoomChange(1f) }) {
                        Icon(Icons.Outlined.FitScreen, contentDescription = "ملاءمة الشاشة", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { onZoomChange(zoomScale + 0.15f) }) {
                        Icon(Icons.Outlined.ZoomIn, contentDescription = "تكبير", modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        // Clean read-only invoice preview: ALL pages stacked if multi-page, single clean page as-is if 1 page
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val fitWidthDp = (maxWidth - 20.dp).coerceAtLeast(320.dp)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(verticalScroll)
                    .horizontalScroll(horizontalScroll)
                    .padding(10.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                if (totalPages > 1 && showAllPages) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        for (p in 0 until totalPages) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "${invoice.customerName.ifBlank { "فاتورة #${invoice.invoiceNumber}" }}  •  صفحة ${p + 1} من $totalPages",
                                        color = InvoiceRoyalBlue,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                                InvoiceSheet(
                                    invoice = invoice,
                                    pageIndex = p,
                                    totalPages = totalPages,
                                    settings = settings,
                                    editable = false,
                                    modifier = Modifier.width(fitWidthDp * zoomScale)
                                )
                            }
                        }
                    }
                } else {
                    InvoiceSheet(
                        invoice = invoice,
                        pageIndex = pageIndex,
                        totalPages = totalPages,
                        settings = settings,
                        editable = false,
                        modifier = Modifier.width(fitWidthDp * zoomScale)
                    )
                }
            }
        }

        // Prominent Export & Share Panel
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onPrint(paperSize) },
                        colors = ButtonDefaults.buttonColors(containerColor = InvoiceRoyalBlue),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("preview_print_button")
                    ) {
                        Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("طباعة ${paperSize.labelAr}", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onShareWhatsAppImage,
                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("preview_whatsapp_button")
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("واتساب (صورة)", fontWeight = FontWeight.Bold)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onSavePdf(paperSize) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("preview_save_pdf_button")
                    ) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("حفظ PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onSavePng,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("preview_save_png_button")
                    ) {
                        Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("حفظ صورة", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onSharePdf(paperSize) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("preview_share_pdf_button")
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("مشاركة PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
