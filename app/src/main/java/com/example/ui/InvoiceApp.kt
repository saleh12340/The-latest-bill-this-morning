package com.example.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Preview
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.PrintPaperSize
import com.example.ui.screens.ArchiveScreen
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.PreviewScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.InvoiceRoyalBlue
import com.example.ui.theme.PaperWhite

@Composable
fun InvoiceApp(vm: MainViewModel = viewModel()) {
    val context = LocalContext.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val invoice by vm.currentInvoice.collectAsStateWithLifecycle()
    val savedInvoices by vm.savedInvoices.collectAsStateWithLifecycle()
    val customers by vm.customers.collectAsStateWithLifecycle()
    val catalogItems by vm.catalogItems.collectAsStateWithLifecycle()
    val destination by vm.currentDestination.collectAsStateWithLifecycle()
    val pageIndex by vm.currentPageIndex.collectAsStateWithLifecycle()
    val activeLineIndex by vm.activeLineIndex.collectAsStateWithLifecycle()
    val activeCell by vm.activeCell.collectAsStateWithLifecycle()
    val pendingFocusCell by vm.pendingFocusCell.collectAsStateWithLifecycle()
    val isMultiSelectMode by vm.isMultiSelectMode.collectAsStateWithLifecycle()
    val selectedLineIndices by vm.selectedLineIndices.collectAsStateWithLifecycle()
    val isSaving by vm.isSaving.collectAsStateWithLifecycle()
    val hasUnsavedChanges by vm.hasUnsavedChanges.collectAsStateWithLifecycle()
    val zoomScale by vm.zoomScale.collectAsStateWithLifecycle()
    val paperSize by vm.selectedPaperSize.collectAsStateWithLifecycle()
    val isExporting by vm.isExporting.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showPrintDialog by remember { mutableStateOf(false) }
    var lastBackPressMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        vm.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Prevent accidental immediate app close from Editor screen
    if (destination == AppDestination.EDITOR) {
        BackHandler {
            val now = System.currentTimeMillis()
            if (now - lastBackPressMs < 2000L) {
                (context as? android.app.Activity)?.finish()
            } else {
                lastBackPressMs = now
                Toast.makeText(context, "اضغط رجوع مرة أخرى للخروج", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Full Arabic RTL app shell
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    // Royal blue status-matching header bar
                    Surface(
                        color = InvoiceRoyalBlue,
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "فاتورة العزي",
                                    color = PaperWhite,
                                    fontSize = 16.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = when (destination) {
                                        AppDestination.EDITOR -> "•  #${invoice.invoiceNumber}"
                                        AppDestination.PREVIEW -> "•  المعاينة"
                                        AppDestination.ARCHIVE -> "•  السجل"
                                        AppDestination.SETTINGS -> "•  الإعدادات"
                                    },
                                    color = PaperWhite.copy(alpha = 0.88f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = PaperWhite.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "بدون إنترنت",
                                    color = PaperWhite,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            navItems.forEach { item ->
                                val selected = destination == item.destination
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { vm.navigateTo(item.destination) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                    modifier = Modifier.testTag(item.tag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            Spacer(modifier = Modifier.height(8.dp))
                            navItems.forEach { item ->
                                val selected = destination == item.destination
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { vm.navigateTo(item.destination) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label, fontSize = 11.sp) },
                                    modifier = Modifier.testTag(item.tag)
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (destination) {
                            AppDestination.EDITOR -> EditorScreen(
                                invoice = invoice,
                                pageIndex = pageIndex,
                                settings = settings,
                                zoomScale = zoomScale,
                                activeLineIndex = activeLineIndex,
                                activeCell = activeCell,
                                pendingFocusCell = pendingFocusCell,
                                isMultiSelectMode = isMultiSelectMode,
                                selectedLineIndices = selectedLineIndices,
                                isSaving = isSaving,
                                hasUnsavedChanges = hasUnsavedChanges,
                                customerSuggestions = customers,
                                itemSuggestions = catalogItems,
                                pageFilledItemsCount = vm::pageFilledItemsCount,
                                onSelectPage = vm::selectPage,
                                onAddPage = { vm.addNewPage(focusFirstRow = true) },
                                onDeletePage = { vm.deletePage(it) },
                                onZoomChange = vm::setZoom,
                                onDateChange = vm::updateDate,
                                onInvoiceNumberChange = vm::updateInvoiceNumber,
                                onPaymentTypeChange = vm::updatePaymentType,
                                onCustomerNameChange = vm::updateCustomerName,
                                onSelectLine = vm::selectLine,
                                onSelectCell = vm::selectCell,
                                onNavigateCell = vm::navigateCell,
                                onConsumePendingFocus = vm::consumePendingFocusCell,
                                onFocusFirstEmptyLine = vm::focusFirstEmptyOrNewLine,
                                onToggleMultiSelectMode = { vm.toggleMultiSelectMode() },
                                onToggleRowSelection = vm::toggleRowSelection,
                                onSelectAllFilledRows = vm::selectAllFilledRows,
                                onDeleteSelectedRows = vm::deleteSelectedRows,
                                onUpdateLine = vm::updateLine,
                                onToggleLineReceived = vm::toggleLineReceived,
                                onMarkAllReceived = vm::markAllLinesReceived,
                                onAdvanceFromLine = vm::advanceFromLine,
                                onInsertRowAbove = vm::insertRowAboveActive,
                                onMoveRowUp = { vm.moveActiveRow(-1) },
                                onMoveRowDown = { vm.moveActiveRow(1) },
                                onDeleteRow = vm::deleteActiveRow,
                                onDeleteCurrentInvoice = {
                                    if (invoice.id > 0L) vm.deleteInvoice(invoice.id)
                                    else vm.createNewInvoice()
                                },
                                onNewInvoice = vm::createNewInvoice,
                                onLoadSample = vm::loadSampleInvoice,
                                onSaveInvoice = { vm.saveCurrentInvoice() },
                                onOpenPrintDialog = { showPrintDialog = true },
                                onSavePdf = { vm.exportAndSavePdf(context) },
                                onSavePng = { vm.exportAndSavePng(context) },
                                onShareWhatsApp = { vm.shareInvoiceImage(context, preferWhatsApp = true) },
                                onOpenSettings = { vm.navigateTo(AppDestination.SETTINGS) }
                            )

                            AppDestination.PREVIEW -> PreviewScreen(
                                invoice = invoice,
                                pageIndex = pageIndex,
                                settings = settings,
                                zoomScale = zoomScale,
                                paperSize = paperSize,
                                onSelectPage = vm::selectPage,
                                onPaperSizeChange = vm::setPaperSize,
                                onZoomChange = vm::setZoom,
                                onPrint = { vm.printCurrentInvoice(context, it) },
                                onSavePdf = { vm.exportAndSavePdf(context, it) },
                                onSavePng = { vm.exportAndSavePng(context) },
                                onShareWhatsAppImage = { vm.shareInvoiceImage(context, preferWhatsApp = true) },
                                onSharePdf = { vm.shareInvoicePdf(context, preferWhatsApp = false, paperSize = it) },
                                onBack = { vm.navigateTo(AppDestination.EDITOR) }
                            )

                            AppDestination.ARCHIVE -> ArchiveScreen(
                                invoices = savedInvoices,
                                customers = customers,
                                catalogItems = catalogItems,
                                settings = settings,
                                onOpenInvoice = vm::openInvoiceFromArchive,
                                onDuplicateInvoice = vm::duplicateInvoice,
                                onDeleteInvoice = vm::deleteInvoice,
                                onSaveCustomer = vm::saveCustomer,
                                onDeleteCustomer = vm::deleteCustomer,
                                onSaveItem = vm::saveCatalogItem,
                                onDeleteItem = vm::deleteCatalogItem,
                                onBack = { vm.navigateTo(AppDestination.EDITOR) }
                            )

                            AppDestination.SETTINGS -> SettingsScreen(
                                settings = settings,
                                onUpdateSettings = vm::updateSettings,
                                onPickLogo = vm::importCustomLogo,
                                onPickBackground = vm::importCustomBackground,
                                onResetDefault = vm::resetSettingsToDefault,
                                onBack = { vm.navigateTo(AppDestination.EDITOR) }
                            )
                        }

                        if (isExporting) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(shape = MaterialTheme.shapes.medium, shadowElevation = 6.dp) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                        Text("جارٍ تجهيز الفاتورة...", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPrintDialog) {
        AlertDialog(
            onDismissRequest = { showPrintDialog = false },
            title = { Text("اختر مقاس الطباعة", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("يدعم التطبيق الطباعة عبر طابعات الواي فاي والبلوتوث المثبتة على أندرويد.")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                showPrintDialog = false
                                vm.printCurrentInvoice(context, PrintPaperSize.A5)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = InvoiceRoyalBlue),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("A5")
                        }
                        OutlinedButton(
                            onClick = {
                                showPrintDialog = false
                                vm.printCurrentInvoice(context, PrintPaperSize.A4)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("A4")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrintDialog = false }) { Text("إغلاق") }
            }
        )
    }
}

private data class NavItemSpec(
    val destination: AppDestination,
    val label: String,
    val selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val tag: String
)

private val navItems = listOf(
    NavItemSpec(AppDestination.EDITOR, "الفاتورة", Icons.Filled.Description, Icons.Outlined.Description, "nav_editor"),
    NavItemSpec(AppDestination.PREVIEW, "المعاينة", Icons.Filled.Preview, Icons.Outlined.Preview, "nav_preview"),
    NavItemSpec(AppDestination.ARCHIVE, "السجل", Icons.Filled.History, Icons.Outlined.History, "nav_archive"),
    NavItemSpec(AppDestination.SETTINGS, "الإعدادات", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
)
