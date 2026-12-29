package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.NoteAdd
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FitScreen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppSettings
import com.example.data.CatalogItemSuggestion
import com.example.data.CustomerSuggestion
import com.example.data.Invoice
import com.example.data.PaymentType
import com.example.ui.components.InvoiceSheet
import com.example.ui.theme.InvoiceRoyalBlue
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.ui.theme.WhatsAppGreen

@Composable
fun EditorScreen(
    invoice: Invoice,
    pageIndex: Int,
    settings: AppSettings,
    zoomScale: Float,
    activeLineIndex: Int?,
    customerSuggestions: List<CustomerSuggestion>,
    itemSuggestions: List<CatalogItemSuggestion>,
    onSelectPage: (Int) -> Unit,
    onAddPage: () -> Unit,
    onZoomChange: (Float) -> Unit,
    onDateChange: (String) -> Unit,
    onInvoiceNumberChange: (String) -> Unit,
    onPaymentTypeChange: (PaymentType) -> Unit,
    onCustomerNameChange: (String) -> Unit,
    onSelectLine: (Int) -> Unit,
    onUpdateLine: (index: Int, qty: String?, description: String?, price: String?) -> Unit,
    onToggleLineReceived: (Int) -> Unit,
    onMarkAllReceived: (Boolean) -> Unit,
    onAdvanceFromLine: (Int) -> Unit,
    onInsertRowAbove: () -> Unit,
    onMoveRowUp: () -> Unit,
    onMoveRowDown: () -> Unit,
    onDeleteRow: () -> Unit,
    onNewInvoice: () -> Unit,
    onLoadSample: () -> Unit,
    onSaveInvoice: () -> Unit,
    onOpenPrintDialog: () -> Unit,
    onSavePdf: () -> Unit,
    onSavePng: () -> Unit,
    onShareWhatsApp: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalPages = invoice.pageCount(settings.rowsPerHalf)
    val verticalScroll = rememberScrollState()
    val horizontalScroll = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Large clear action dock required by user: فاتورة جديدة، حفظ، طباعة، PDF، صورة، مشاركة، إعدادات
        QuickActionStrip(
            onNewInvoice = onNewInvoice,
            onSaveInvoice = onSaveInvoice,
            onPrint = onOpenPrintDialog,
            onSavePdf = onSavePdf,
            onSavePng = onSavePng,
            onShare = onShareWhatsApp,
            onSettings = onOpenSettings
        )

        // Compact page switcher & zoom bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Page pills
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (p in 0 until totalPages) {
                    FilterChip(
                        selected = pageIndex == p,
                        onClick = { onSelectPage(p) },
                        label = {
                            Text(
                                text = "ص ${p + 1}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = InvoiceRoyalBlue,
                            selectedLabelColor = PaperWhite
                        ),
                        modifier = Modifier.testTag("page_chip_$p")
                    )
                }
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onAddPage)
                        .testTag("add_page_button"),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AddBox,
                            contentDescription = "إضافة صفحة",
                            tint = InvoiceRoyalBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (totalPages == 1) "صفحة 2" else "صفحة +",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = InvoiceRoyalBlue
                        )
                    }
                }
                if (invoice.filledItemsCount() == 0) {
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onLoadSample)
                            .testTag("load_sample_chip"),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = "تجربة سريعة",
                                modifier = Modifier.size(15.dp)
                            )
                            Text(text = "نموذج تجريبي", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Zoom controls
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onZoomChange(zoomScale - 0.15f) },
                    modifier = Modifier.testTag("zoom_out_button")
                ) {
                    Icon(Icons.Outlined.ZoomOut, contentDescription = "تصغير", modifier = Modifier.size(20.dp))
                }
                Text(
                    text = "${(zoomScale * 100).toInt()}%",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                IconButton(
                    onClick = { onZoomChange(zoomScale + 0.15f) },
                    modifier = Modifier.testTag("zoom_in_button")
                ) {
                    Icon(Icons.Outlined.ZoomIn, contentDescription = "تكبير", modifier = Modifier.size(20.dp))
                }
                IconButton(
                    onClick = { onZoomChange(1f) },
                    modifier = Modifier.testTag("zoom_reset_button")
                ) {
                    Icon(Icons.Outlined.FitScreen, contentDescription = "ملاءمة الشاشة", modifier = Modifier.size(20.dp))
                }
            }
        }

        // Live Warehouse Receiving Summary Bar
        val totalFilled = invoice.filledItemsCount()
        val totalReceived = invoice.receivedItemsCount()
        if (settings.showWarehouseCheckmarks && totalFilled > 0) {
            val allReceived = totalReceived == totalFilled
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                shape = RoundedCornerShape(10.dp),
                color = if (allReceived) SuccessGreenContainer else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (allReceived) SuccessGreen else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (allReceived) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                            contentDescription = "حالة المخزن",
                            tint = if (allReceived) SuccessGreen else InvoiceRoyalBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (allReceived) {
                                "اكتمل نزول جميع الأصناف للمخزن ($totalReceived / $totalFilled)"
                            } else {
                                "نزل للمخزن: $totalReceived / $totalFilled صنف"
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (allReceived) SuccessGreen else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("warehouse_progress_label")
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onMarkAllReceived(!allReceived) }
                            .testTag("warehouse_mark_all_button"),
                        shape = RoundedCornerShape(8.dp),
                        color = if (allReceived) PaperWhite else SuccessGreenContainer
                    ) {
                        Text(
                            text = if (allReceived) "مسح الكل" else "تحديد الكل",
                            color = SuccessGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Contextual Row Action Toolbar when a line cell is selected
        AnimatedVisibility(
            visible = activeLineIndex != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            activeLineIndex?.let { rowIdx ->
                val isRightHalf = (rowIdx % (settings.rowsPerHalf * 2)) < settings.rowsPerHalf
                val rowInHalf = (rowIdx % settings.rowsPerHalf) + 1
                val activeLine = invoice.lines.getOrNull(rowIdx)
                val isReceived = activeLine?.isReceivedInWarehouse == true
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, InvoiceRoyalBlue.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isRightHalf) "الشق الأيمن • سطر $rowInHalf" else "الشق الأيسر • سطر $rowInHalf",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (settings.showWarehouseCheckmarks && activeLine != null && !activeLine.isBlank) {
                                IconButton(
                                    onClick = { onToggleLineReceived(rowIdx) },
                                    modifier = Modifier.testTag("row_warehouse_toggle_button")
                                ) {
                                    Icon(
                                        imageVector = if (isReceived) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                                        contentDescription = if (isReceived) "إلغاء نزول للمخزن" else "تعليم نزل للمخزن",
                                        tint = if (isReceived) SuccessGreen else InvoiceRoyalBlue,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = onInsertRowAbove,
                                modifier = Modifier.testTag("row_insert_button")
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = "إدراج سطر", modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = onMoveRowUp,
                                modifier = Modifier.testTag("row_move_up_button")
                            ) {
                                Icon(Icons.Outlined.ArrowUpward, contentDescription = "تحريك لأعلى", modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = onMoveRowDown,
                                modifier = Modifier.testTag("row_move_down_button")
                            ) {
                                Icon(Icons.Outlined.ArrowDownward, contentDescription = "تحريك لأسفل", modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = onDeleteRow,
                                modifier = Modifier.testTag("row_delete_button")
                            ) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = "حذف السطر",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Scrollable + Zoomable LIVE EDITABLE INVOICE CANVAS
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val fitWidthDp = (maxWidth - 16.dp).coerceAtLeast(320.dp)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(verticalScroll)
                    .horizontalScroll(horizontalScroll)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                InvoiceSheet(
                    invoice = invoice,
                    pageIndex = pageIndex,
                    totalPages = totalPages,
                    settings = settings,
                    editable = true,
                    activeLineIndex = activeLineIndex,
                    customerSuggestions = customerSuggestions,
                    itemSuggestions = itemSuggestions,
                    onDateChange = onDateChange,
                    onInvoiceNumberChange = onInvoiceNumberChange,
                    onPaymentTypeChange = onPaymentTypeChange,
                    onCustomerNameChange = onCustomerNameChange,
                    onSelectLine = onSelectLine,
                    onUpdateLine = onUpdateLine,
                    onToggleLineReceived = onToggleLineReceived,
                    onAdvanceFromLine = onAdvanceFromLine,
                    modifier = Modifier.width(fitWidthDp * zoomScale)
                )
            }
        }
    }
}

@Composable
private fun QuickActionStrip(
    onNewInvoice: () -> Unit,
    onSaveInvoice: () -> Unit,
    onPrint: () -> Unit,
    onSavePdf: () -> Unit,
    onSavePng: () -> Unit,
    onShare: () -> Unit,
    onSettings: () -> Unit
) {
    val scroll = rememberScrollState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .horizontalScroll(scroll)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ToolbarPillButton(
            label = "جديدة",
            icon = Icons.AutoMirrored.Outlined.NoteAdd,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            tag = "action_new_invoice",
            onClick = onNewInvoice
        )
        ToolbarPillButton(
            label = "حفظ",
            icon = Icons.Outlined.Save,
            containerColor = InvoiceRoyalBlue,
            contentColor = PaperWhite,
            tag = "action_save_invoice",
            onClick = onSaveInvoice
        )
        ToolbarPillButton(
            label = "طباعة",
            icon = Icons.Outlined.Print,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tag = "action_print_invoice",
            onClick = onPrint
        )
        ToolbarPillButton(
            label = "PDF",
            icon = Icons.Outlined.PictureAsPdf,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tag = "action_save_pdf",
            onClick = onSavePdf
        )
        ToolbarPillButton(
            label = "صورة",
            icon = Icons.Outlined.Image,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tag = "action_save_png",
            onClick = onSavePng
        )
        ToolbarPillButton(
            label = "واتساب",
            icon = Icons.Outlined.Share,
            containerColor = WhatsAppGreen,
            contentColor = PaperWhite,
            tag = "action_share_whatsapp",
            onClick = onShare
        )
        ToolbarPillButton(
            label = "إعدادات",
            icon = Icons.Outlined.Settings,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tag = "action_open_settings",
            onClick = onSettings
        )
    }
}

@Composable
private fun ToolbarPillButton(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(44.dp)
            .widthIn(min = 66.dp)
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(12.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(PaddingValues(horizontal = 10.dp)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                color = contentColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Clip
            )
        }
    }
}
