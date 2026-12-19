package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.SizeKey
import com.example.export.ExportFormat
import com.example.export.JsonBackupManager
import com.example.export.ReportExporter
import com.example.scanner.BarcodeScannerOverlay
import com.example.ui.InventoryViewModel
import com.example.ui.MainTab
import com.example.ui.ScannerMode
import com.example.ui.components.SoleCountBottomBar
import com.example.ui.components.SoleCountHeader
import com.example.ui.components.SoleCountNavRail
import com.example.ui.components.UndoToastBanner
import com.example.ui.screens.AddStockScreen
import com.example.ui.screens.MonthEndScreen
import com.example.ui.screens.StockScreen
import com.example.ui.sheets.MultiMatchBarcodeDialog
import com.example.ui.sheets.StockActionBottomSheet
import com.example.ui.sheets.UnmappedBarcodeDialog
import com.example.ui.theme.SoleCountTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SoleCountTheme {
                SoleCountApp()
            }
        }
    }
}

@Composable
fun SoleCountApp(viewModel: InventoryViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val saveXlsxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ExportFormat.XLSX.mimeType)
    ) { uri ->
        if (uri != null) {
            viewModel.exportReportToUri(context, uri, preferCsv = false)
        }
    }

    val saveCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ExportFormat.CSV.mimeType)
    ) { uri ->
        if (uri != null) {
            viewModel.exportReportToUri(context, uri, preferCsv = true)
        }
    }

    val saveBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.saveJsonBackup(context, uri)
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.restoreJsonBackup(context, uri)
        }
    }

    val importSpreadsheetLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importSpreadsheet(context, uri)
        }
    }

    if (state.activeTab != MainTab.STOCK && state.scannerMode == null) {
        BackHandler {
            viewModel.selectTab(MainTab.STOCK)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                SoleCountHeader(
                    activeMonthLabel = state.metadata.shortLabel(),
                    onScanClick = { viewModel.openScanner(ScannerMode.FloorLookup) }
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    SoleCountBottomBar(
                        activeTab = state.activeTab,
                        onSelectTab = viewModel::selectTab
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    SoleCountNavRail(
                        activeTab = state.activeTab,
                        onSelectTab = viewModel::selectTab
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        when (state.activeTab) {
                            MainTab.STOCK -> StockScreen(
                                summary = state.summary,
                                articleGroups = state.filteredArticleGroups,
                                expandedArticles = state.expandedArticles,
                                hasAnyStock = state.allSizes.isNotEmpty(),
                                searchQuery = state.searchQuery,
                                selectedFilter = state.selectedFilter,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onSelectFilter = viewModel::selectFilter,
                                onToggleArticleExpanded = viewModel::toggleArticleExpanded,
                                onAddStockForArticle = viewModel::openAddStockForArticle,
                                onScanBarcodeClick = { viewModel.openScanner(ScannerMode.FloorLookup) },
                                onSellOne = viewModel::sellOne,
                                onOpenSizeActions = viewModel::openSizeSheet,
                                onLoadSampleStock = viewModel::loadSampleStock,
                                onNavigateToAddStock = {
                                    viewModel.openManualAddForm()
                                    viewModel.selectTab(MainTab.ADD_STOCK)
                                }
                            )

                            MainTab.ADD_STOCK -> AddStockScreen(
                                state = state.batchEntry,
                                distinctArticles = state.distinctArticles,
                                onToggleManualForm = viewModel::toggleManualAddForm,
                                onScanFromAddTab = { viewModel.openScanner(ScannerMode.AddStockLookup) },
                                onArticleChange = viewModel::updateBatchArticle,
                                onColorChange = viewModel::updateBatchColor,
                                onToggleSize = viewModel::toggleBatchSize,
                                onAdjustQuantity = viewModel::adjustBatchQuantity,
                                onDecrementAllSelected = viewModel::decrementAllSelectedBatchSizes,
                                onIncrementAllSelected = viewModel::incrementAllSelectedBatchSizes,
                                onUpdateBarcode = viewModel::updateBatchBarcode,
                                onScanBarcodeForSize = { uk ->
                                    viewModel.openScanner(ScannerMode.BatchEntrySize(uk))
                                },
                                onQuickFillUk6To10 = viewModel::quickFillBatchUk6To10,
                                onReset = viewModel::resetBatchEntry,
                                onSave = viewModel::saveBatchEntry
                            )

                            MainTab.MONTH_END -> MonthEndScreen(
                                metadata = state.metadata,
                                summary = state.summary,
                                totalSkuRows = state.allSizes.size,
                                isBusy = state.isBusy,
                                onSaveXlsx = {
                                    saveXlsxLauncher.launch(
                                        ReportExporter.suggestedFileName(
                                            state.metadata,
                                            ExportFormat.XLSX
                                        )
                                    )
                                },
                                onShareXlsx = {
                                    viewModel.prepareShareReport(context, preferCsv = false) { uri, result ->
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = result.format.mimeType
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            putExtra(
                                                Intent.EXTRA_SUBJECT,
                                                "SoleCount ${state.metadata.fullLabel()} Inventory Report"
                                            )
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(
                                            Intent.createChooser(shareIntent, "Share ${result.fileName}")
                                        )
                                    }
                                },
                                onSaveCsv = {
                                    saveCsvLauncher.launch(
                                        ReportExporter.suggestedFileName(
                                            state.metadata,
                                            ExportFormat.CSV
                                        )
                                    )
                                },
                                onUploadSpreadsheet = {
                                    importSpreadsheetLauncher.launch(
                                        arrayOf(
                                            ExportFormat.XLSX.mimeType,
                                            ExportFormat.CSV.mimeType,
                                            "text/comma-separated-values",
                                            "*/*"
                                        )
                                    )
                                },
                                onConfirmRollover = viewModel::performMonthEndRollover,
                                onSaveJsonBackup = {
                                    saveBackupLauncher.launch(
                                        JsonBackupManager.suggestedBackupFileName(
                                            state.metadata.fileSlug()
                                        )
                                    )
                                },
                                onRestoreJsonBackup = {
                                    restoreBackupLauncher.launch(arrayOf("application/json", "*/*"))
                                },
                                onConfirmEraseAll = viewModel::eraseAllData
                            )
                        }
                    }

                    UndoToastBanner(
                        banner = state.undoBanner,
                        onUndo = viewModel::undoLastAction,
                        onDismiss = viewModel::dismissBanner,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }

        // Stock Action Bottom Sheet
        val selectedItem = state.selectedSizeForSheet
        if (selectedItem != null) {
            StockActionBottomSheet(
                item = selectedItem,
                replacementOptions = state.sameColorReplacementOptions,
                onDismiss = viewModel::closeSizeSheet,
                onSellOne = { viewModel.sellOne(selectedItem) },
                onExchangeSize = { replacement ->
                    viewModel.exchangeSize(selectedItem, replacement)
                },
                onCustomerReturn = { viewModel.customerReturnOne(selectedItem) },
                onQuickInward = { viewModel.quickInwardOne(selectedItem) },
                onMarkDamaged = { viewModel.markDamagedOne(selectedItem) },
                onToggleDisplay = { viewModel.toggleOnDisplay(selectedItem) },
                onScanBarcodeForSize = {
                    viewModel.openScanner(
                        ScannerMode.LinkExistingSize(
                            SizeKey(
                                selectedItem.articleNumber,
                                selectedItem.color,
                                selectedItem.sizeUk
                            )
                        )
                    )
                },
                onUpdateBarcodeManually = { code ->
                    val key = SizeKey(
                        selectedItem.articleNumber,
                        selectedItem.color,
                        selectedItem.sizeUk
                    )
                    viewModel.updateSizeBarcode(key, code)
                }
            )
        }

        // Unmapped Barcode Resolution Dialog
        val unmappedCode = state.unmappedBarcode
        if (unmappedCode != null) {
            UnmappedBarcodeDialog(
                barcode = unmappedCode,
                allSizes = state.allSizes,
                onDismiss = viewModel::dismissUnmappedBarcodeDialog,
                onLinkToExisting = viewModel::linkUnmappedBarcodeToSize,
                onStartAddStockWithSize = viewModel::startAddStockWithUnmappedBarcode
            )
        }

        // Multiple Matches Dialog
        if (state.multiMatchCandidates.isNotEmpty()) {
            MultiMatchBarcodeDialog(
                candidates = state.multiMatchCandidates,
                onDismiss = viewModel::dismissMultiMatchDialog,
                onSelect = { chosen ->
                    viewModel.dismissMultiMatchDialog()
                    viewModel.openSizeSheet(chosen)
                }
            )
        }

        // CameraX + ML Kit Barcode Scanner Overlay
        val scannerMode = state.scannerMode
        if (scannerMode != null) {
            val (scanTitle, scanSubtitle) = when (scannerMode) {
                is ScannerMode.FloorLookup ->
                    "Scan Shoebox Barcode" to "Instantly locates item & opens floor actions"
                is ScannerMode.AddStockLookup ->
                    "Scan to Add Stock" to "Pre-fills article, color & size for quick inward"
                is ScannerMode.LinkExistingSize ->
                    "Link EAN / UPC Barcode" to "${scannerMode.key.articleNumber} ${scannerMode.key.color} • UK ${scannerMode.key.sizeUk}"
                is ScannerMode.BatchEntrySize ->
                    "Scan Box Barcode" to "Assigning EAN / UPC to UK ${scannerMode.sizeUk}"
            }
            BarcodeScannerOverlay(
                title = scanTitle,
                subtitle = scanSubtitle,
                onBarcodeScanned = viewModel::onBarcodeScanned,
                onDismiss = viewModel::closeScanner
            )
        }
    }
}
