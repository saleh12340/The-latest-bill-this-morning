package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppSettings
import com.example.data.CatalogItemSuggestion
import com.example.data.CustomerSuggestion
import com.example.data.Invoice
import com.example.data.PaymentType
import com.example.data.formatAmount
import com.example.ui.theme.InvoiceAmberContainer
import com.example.ui.theme.InvoiceRedNumber
import com.example.ui.theme.InvoiceRoyalBlue
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer

@Composable
fun ArchiveScreen(
    invoices: List<Invoice>,
    customers: List<CustomerSuggestion>,
    catalogItems: List<CatalogItemSuggestion>,
    settings: AppSettings,
    onOpenInvoice: (Long, Boolean) -> Unit,
    onDuplicateInvoice: (Long) -> Unit,
    onDeleteInvoice: (Long) -> Unit,
    onSaveCustomer: (String, String) -> Unit,
    onDeleteCustomer: (Long) -> Unit,
    onSaveItem: (String, String) -> Unit,
    onDeleteItem: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var paymentFilter by remember { mutableStateOf<PaymentType?>(null) }
    var confirmDeleteInvoiceId by remember { mutableStateOf<Long?>(null) }
    var showAddCustomerDialog by remember { mutableStateOf(false) }
    var showAddItemDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("الفواتير (${invoices.size})", fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                icon = { Icon(Icons.AutoMirrored.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("العملاء (${customers.size})", fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                icon = { Icon(Icons.Outlined.PeopleOutline, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("الأصناف (${catalogItems.size})", fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                icon = { Icon(Icons.Outlined.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
        }

        when (selectedTab) {
            0 -> InvoicesTabContent(
                invoices = invoices,
                settings = settings,
                searchQuery = searchQuery,
                paymentFilter = paymentFilter,
                onSearchChange = { searchQuery = it },
                onFilterChange = { paymentFilter = it },
                onOpenInvoice = onOpenInvoice,
                onDuplicateInvoice = onDuplicateInvoice,
                onRequestDelete = { confirmDeleteInvoiceId = it }
            )
            1 -> CustomersTabContent(
                customers = customers,
                onAddClick = { showAddCustomerDialog = true },
                onDelete = onDeleteCustomer
            )
            2 -> CatalogItemsTabContent(
                items = catalogItems,
                currency = settings.currencySymbol,
                onAddClick = { showAddItemDialog = true },
                onDelete = onDeleteItem
            )
        }
    }

    confirmDeleteInvoiceId?.let { id ->
        AlertDialog(
            onDismissRequest = { confirmDeleteInvoiceId = null },
            title = { Text("حذف الفاتورة؟", fontWeight = FontWeight.Bold) },
            text = { Text("سيتم حذف هذه الفاتورة نهائياً من السجل المحفوظ على الجهاز.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteInvoice(id)
                        confirmDeleteInvoiceId = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = InvoiceRedNumber)
                ) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteInvoiceId = null }) { Text("إلغاء") }
            }
        )
    }

    if (showAddCustomerDialog) {
        AddTwoFieldDialog(
            title = "إضافة عميل جديد",
            firstLabel = "اسم العميل",
            secondLabel = "رقم الهاتف (اختياري)",
            onDismiss = { showAddCustomerDialog = false },
            onSave = { name, phone ->
                onSaveCustomer(name, phone)
                showAddCustomerDialog = false
            }
        )
    }

    if (showAddItemDialog) {
        AddTwoFieldDialog(
            title = "إضافة صنف محفوظ",
            firstLabel = "اسم الصنف",
            secondLabel = "السعر الافتراضي (اختياري)",
            onDismiss = { showAddItemDialog = false },
            onSave = { name, price ->
                onSaveItem(name, price)
                showAddItemDialog = false
            }
        )
    }
}

@Composable
private fun InvoicesTabContent(
    invoices: List<Invoice>,
    settings: AppSettings,
    searchQuery: String,
    paymentFilter: PaymentType?,
    onSearchChange: (String) -> Unit,
    onFilterChange: (PaymentType?) -> Unit,
    onOpenInvoice: (Long, Boolean) -> Unit,
    onDuplicateInvoice: (Long) -> Unit,
    onRequestDelete: (Long) -> Unit
) {
    val filtered = remember(invoices, searchQuery, paymentFilter) {
        val q = searchQuery.trim()
        invoices.filter { inv ->
            val matchPay = paymentFilter == null || inv.paymentType == paymentFilter
            val matchText = q.isEmpty() ||
                inv.customerName.contains(q, true) ||
                inv.invoiceNumber.contains(q, true) ||
                inv.date.contains(q, true) ||
                inv.lines.any { it.description.contains(q, true) }
            matchPay && matchText
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("ابحث بالعميل أو الرقم أو الصنف...") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("archive_search_input")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = paymentFilter == null,
                onClick = { onFilterChange(null) },
                label = { Text("الكل") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = InvoiceRoyalBlue,
                    selectedLabelColor = PaperWhite
                )
            )
            FilterChip(
                selected = paymentFilter == PaymentType.CASH,
                onClick = { onFilterChange(PaymentType.CASH) },
                label = { Text("نقداً") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = SuccessGreen,
                    selectedLabelColor = PaperWhite
                )
            )
            FilterChip(
                selected = paymentFilter == PaymentType.CREDIT,
                onClick = { onFilterChange(PaymentType.CREDIT) },
                label = { Text("أجل") }
            )
        }

        if (filtered.isEmpty()) {
            EmptyStateBox(
                title = "لا توجد فواتير محفوظة بعد",
                subtitle = "احفظ أول فاتورة لتظهر هنا مع إمكانية البحث والفتح والتعديل والنسخ دون إنترنت."
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { inv ->
                    val totalStr = formatAmount(inv.grandTotal(settings.roundingMode), settings.roundingMode, settings.useArabicDigits)
                    val pages = inv.pageCount(settings.rowsPerHalf)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenInvoice(inv.id, true) }
                            .testTag("archive_invoice_card_${inv.id}"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = inv.customerName.ifBlank { "بدون اسم عميل" },
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "#${inv.invoiceNumber}",
                                            color = InvoiceRedNumber,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (pages > 1) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = InvoiceRoyalBlue
                                        ) {
                                            Text(
                                                text = if (pages == 2) "صفحتان" else "$pages صفحات",
                                                color = PaperWhite,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (inv.paymentType == PaymentType.CASH) SuccessGreenContainer else InvoiceAmberContainer
                                    ) {
                                        Text(
                                            text = inv.paymentType.labelAr,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "التاريخ: ${inv.date}  •  الأصناف: ${inv.filledItemsCount()}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "$totalStr ${settings.currencySymbol}".trim(),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = InvoiceRoyalBlue
                                )
                            }

                            val filledCount = inv.filledItemsCount()
                            val receivedCount = inv.receivedItemsCount()
                            if (settings.showWarehouseCheckmarks && filledCount > 0) {
                                val doneAll = receivedCount == filledCount
                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (doneAll) SuccessGreenContainer else InvoiceAmberContainer
                                ) {
                                    Text(
                                        text = if (doneAll) {
                                            "✓ نزل للمخزن بالكامل ($receivedCount/$filledCount)"
                                        } else {
                                            "المخزن: $receivedCount / $filledCount"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (doneAll) SuccessGreen else MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                IconButton(onClick = { onOpenInvoice(inv.id, false) }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "تعديل", modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { onOpenInvoice(inv.id, true) }) {
                                    Icon(Icons.Outlined.Visibility, contentDescription = "معاينة", modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { onDuplicateInvoice(inv.id) }) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = "نسخ", modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { onRequestDelete(inv.id) }) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "حذف",
                                        tint = InvoiceRedNumber,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomersTabContent(
    customers: List<CustomerSuggestion>,
    onAddClick: () -> Unit,
    onDelete: (Long) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("العملاء المحفوظون للاقتراح التلقائي", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Button(
                onClick = onAddClick,
                colors = ButtonDefaults.buttonColors(containerColor = InvoiceRoyalBlue),
                modifier = Modifier.testTag("add_customer_button")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("إضافة")
            }
        }
        if (customers.isEmpty()) {
            EmptyStateBox("لا يوجد عملاء بعد", "يُحفظ اسم كل عميل تلقائياً عند حفظ الفاتورة.")
        } else {
            LazyColumn(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(customers, key = { it.id }) { c ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                if (c.phone.isNotBlank()) {
                                    Text(c.phone, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            IconButton(onClick = { onDelete(c.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف العميل", tint = InvoiceRedNumber)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogItemsTabContent(
    items: List<CatalogItemSuggestion>,
    currency: String,
    onAddClick: () -> Unit,
    onDelete: (Long) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("الأصناف المحفوظة للاقتراح التلقائي", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Button(
                onClick = onAddClick,
                colors = ButtonDefaults.buttonColors(containerColor = InvoiceRoyalBlue),
                modifier = Modifier.testTag("add_catalog_item_button")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("إضافة")
            }
        }
        if (items.isEmpty()) {
            EmptyStateBox("لا توجد أصناف محفوظة", "يُحفظ كل صنف مع آخر سعر تلقائياً عند حفظ الفاتورة.")
        } else {
            LazyColumn(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(items, key = { it.id }) { item ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                if (item.defaultPrice.isNotBlank()) {
                                    Text(
                                        "السعر المعتاد: ${item.defaultPrice} $currency".trim(),
                                        fontSize = 12.sp,
                                        color = InvoiceRoyalBlue
                                    )
                                }
                            }
                            IconButton(onClick = { onDelete(item.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف الصنف", tint = InvoiceRedNumber)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyStateBox(title: String, subtitle: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                modifier = Modifier.size(56.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                subtitle,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun AddTwoFieldDialog(
    title: String,
    firstLabel: String,
    secondLabel: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = first,
                    onValueChange = { first = it },
                    label = { Text(firstLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = second,
                    onValueChange = { second = it },
                    label = { Text(secondLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (first.isNotBlank()) onSave(first, second) },
                enabled = first.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = InvoiceRoyalBlue)
            ) { Text("حفظ") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
