package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ArticleColorGroup
import com.example.data.BatchSizeInput
import com.example.data.FootwearSizeEntity
import com.example.data.InventoryRepository
import com.example.data.LedgerMetadataEntity
import com.example.data.LedgerSnapshot
import com.example.data.MonthlySummary
import com.example.data.SizeKey
import com.example.data.SoleCountDatabase
import com.example.data.UK_SIZES
import com.example.export.ExportFileResult
import com.example.export.JsonBackupManager
import com.example.export.ReportExporter
import com.example.export.ReportImporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class MainTab {
    STOCK, ADD_STOCK, MONTH_END
}

enum class StockFilter(val label: String) {
    ALL("All Stock"),
    LOW_OR_OUT("Low / Out (0-1)"),
    ON_DISPLAY("★ On Display"),
    SOLD_THIS_MONTH("Sold This Month")
}

sealed interface ScannerMode {
    data object FloorLookup : ScannerMode
    data object AddStockLookup : ScannerMode
    data class LinkExistingSize(val key: SizeKey) : ScannerMode
    data class BatchEntrySize(val sizeUk: Int) : ScannerMode
}

data class ArticleStockGroup(
    val articleNumber: String,
    val colorGroups: List<ArticleColorGroup>,
    val totalAvailable: Int,
    val totalSold: Int,
    val matchingSizesCount: Int
)

data class UndoBannerState(
    val id: Long,
    val message: String,
    val snapshot: LedgerSnapshot?,
    val canUndo: Boolean = snapshot != null
)

data class BatchEntryState(
    val isManualFormOpen: Boolean = false,
    val articleNumber: String = "",
    val color: String = "",
    val selectedSizes: Set<Int> = emptySet(),
    val quantities: Map<Int, Int> = UK_SIZES.associateWith { 0 },
    val barcodes: Map<Int, String> = UK_SIZES.associateWith { "" },
    val pendingBarcode: String = ""
) {
    val hasArticle: Boolean get() = articleNumber.isNotBlank()
    val hasColor: Boolean get() = color.isNotBlank()
    val hasSize: Boolean get() = selectedSizes.isNotEmpty()
    val hasAllDetails: Boolean get() = hasArticle && hasColor && hasSize
    val totalPairsToAdd: Int
        get() = selectedSizes.sumOf { quantities[it] ?: 0 }
}

data class InventoryUiState(
    val activeTab: MainTab = MainTab.STOCK,
    val metadata: LedgerMetadataEntity = LedgerMetadataEntity.currentCalendarMonth(),
    val allSizes: List<FootwearSizeEntity> = emptyList(),
    val filteredArticleGroups: List<ArticleStockGroup> = emptyList(),
    val expandedArticles: Set<String> = emptySet(),
    val summary: MonthlySummary = MonthlySummary(),
    val searchQuery: String = "",
    val selectedFilter: StockFilter = StockFilter.ALL,
    val selectedSizeForSheet: FootwearSizeEntity? = null,
    val sameColorReplacementOptions: List<FootwearSizeEntity> = emptyList(),
    val scannerMode: ScannerMode? = null,
    val unmappedBarcode: String? = null,
    val multiMatchCandidates: List<FootwearSizeEntity> = emptyList(),
    val undoBanner: UndoBannerState? = null,
    val batchEntry: BatchEntryState = BatchEntryState(),
    val distinctArticles: List<String> = emptyList(),
    val isBusy: Boolean = false
)

class InventoryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: InventoryRepository

    init {
        val db = SoleCountDatabase.getInstance(application)
        repository = InventoryRepository(db.footwearDao())
        viewModelScope.launch {
            repository.ensureInitializedMetadata()
        }
    }

    private val activeTabFlow = MutableStateFlow(MainTab.STOCK)
    private val searchQueryFlow = MutableStateFlow("")
    private val selectedFilterFlow = MutableStateFlow(StockFilter.ALL)
    private val selectedSizeKeyFlow = MutableStateFlow<SizeKey?>(null)
    private val expandedArticlesFlow = MutableStateFlow<Set<String>>(emptySet())
    private val scannerModeFlow = MutableStateFlow<ScannerMode?>(null)
    private val unmappedBarcodeFlow = MutableStateFlow<String?>(null)
    private val multiMatchCandidatesFlow = MutableStateFlow<List<FootwearSizeEntity>>(emptyList())
    private val undoBannerFlow = MutableStateFlow<UndoBannerState?>(null)
    private val batchEntryFlow = MutableStateFlow(BatchEntryState())
    private val isBusyFlow = MutableStateFlow(false)

    private var undoTimerJob: Job? = null

    private data class ControlState(
        val activeTab: MainTab,
        val searchQuery: String,
        val selectedFilter: StockFilter,
        val selectedSizeKey: SizeKey?,
        val expandedArticles: Set<String>,
        val scannerMode: ScannerMode?,
        val unmappedBarcode: String?,
        val multiMatchCandidates: List<FootwearSizeEntity>,
        val undoBanner: UndoBannerState?,
        val batchEntry: BatchEntryState,
        val isBusy: Boolean
    )

    private val controlsFlow = combine(
        combine(
            activeTabFlow,
            searchQueryFlow,
            selectedFilterFlow,
            selectedSizeKeyFlow,
            expandedArticlesFlow
        ) { tab, query, filter, key, expanded ->
            listOf(tab, query, filter, key, expanded)
        },
        combine(
            scannerModeFlow,
            unmappedBarcodeFlow,
            multiMatchCandidatesFlow,
            undoBannerFlow,
            combine(batchEntryFlow, isBusyFlow) { b, busy -> b to busy }
        ) { scanner, unmapped, multi, undo, batchBusy ->
            listOf(scanner, unmapped, multi, undo, batchBusy)
        }
    ) { base, extras ->
        @Suppress("UNCHECKED_CAST")
        val batchBusy = extras[4] as Pair<BatchEntryState, Boolean>
        ControlState(
            activeTab = base[0] as MainTab,
            searchQuery = base[1] as String,
            selectedFilter = base[2] as StockFilter,
            selectedSizeKey = base[3] as SizeKey?,
            expandedArticles = base[4] as Set<String>,
            scannerMode = extras[0] as ScannerMode?,
            unmappedBarcode = extras[1] as String?,
            multiMatchCandidates = extras[2] as List<FootwearSizeEntity>,
            undoBanner = extras[3] as UndoBannerState?,
            batchEntry = batchBusy.first,
            isBusy = batchBusy.second
        )
    }

    val uiState: StateFlow<InventoryUiState> = combine(
        repository.allSizesFlow,
        repository.metadataFlow,
        controlsFlow
    ) { allSizes, metadata, controls ->
        val summary = computeSummary(allSizes)
        val filteredArticleGroups = filterAndGroupByArticle(
            sizes = allSizes,
            query = controls.searchQuery,
            filter = controls.selectedFilter
        )
        val selectedEntity = controls.selectedSizeKey?.let { key ->
            allSizes.find {
                it.articleNumber == key.articleNumber &&
                    it.color == key.color &&
                    it.sizeUk == key.sizeUk
            }
        }
        val replacementOptions = if (selectedEntity != null) {
            allSizes.filter {
                it.articleNumber == selectedEntity.articleNumber &&
                    it.color == selectedEntity.color &&
                    it.sizeUk != selectedEntity.sizeUk &&
                    it.available > 0
            }.sortedBy { it.sizeUk }
        } else {
            emptyList()
        }

        val distinctArticles = allSizes.map { it.articleNumber }
            .distinct()
            .sortedWith(String.CASE_INSENSITIVE_ORDER)

        InventoryUiState(
            activeTab = controls.activeTab,
            metadata = metadata,
            allSizes = allSizes,
            filteredArticleGroups = filteredArticleGroups,
            expandedArticles = controls.expandedArticles,
            summary = summary,
            searchQuery = controls.searchQuery,
            selectedFilter = controls.selectedFilter,
            selectedSizeForSheet = selectedEntity,
            sameColorReplacementOptions = replacementOptions,
            scannerMode = controls.scannerMode,
            unmappedBarcode = controls.unmappedBarcode,
            multiMatchCandidates = controls.multiMatchCandidates,
            undoBanner = controls.undoBanner,
            batchEntry = controls.batchEntry,
            distinctArticles = distinctArticles,
            isBusy = controls.isBusy
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = InventoryUiState()
    )

    fun selectTab(tab: MainTab) {
        activeTabFlow.value = tab
    }

    fun updateSearchQuery(query: String) {
        searchQueryFlow.value = query
    }

    fun selectFilter(filter: StockFilter) {
        selectedFilterFlow.value = filter
    }

    fun toggleArticleExpanded(articleNumber: String) {
        expandedArticlesFlow.update { current ->
            if (articleNumber in current) current - articleNumber else current + articleNumber
        }
    }

    fun openAddStockForArticle(articleNumber: String) {
        batchEntryFlow.value = BatchEntryState(
            isManualFormOpen = true,
            articleNumber = articleNumber,
            color = "",
            selectedSizes = emptySet()
        )
        activeTabFlow.value = MainTab.ADD_STOCK
    }

    fun toggleManualAddForm() {
        batchEntryFlow.update { it.copy(isManualFormOpen = !it.isManualFormOpen) }
    }

    fun openManualAddForm() {
        batchEntryFlow.update { it.copy(isManualFormOpen = true) }
    }

    fun openSizeSheet(item: FootwearSizeEntity) {
        selectedSizeKeyFlow.value = SizeKey(item.articleNumber, item.color, item.sizeUk)
    }

    fun closeSizeSheet() {
        selectedSizeKeyFlow.value = null
    }

    fun openScanner(mode: ScannerMode) {
        scannerModeFlow.value = mode
    }

    fun closeScanner() {
        scannerModeFlow.value = null
    }

    fun dismissUnmappedBarcodeDialog() {
        unmappedBarcodeFlow.value = null
    }

    fun dismissMultiMatchDialog() {
        multiMatchCandidatesFlow.value = emptyList()
    }

    fun dismissBanner() {
        undoTimerJob?.cancel()
        undoBannerFlow.value = null
    }

    fun onBarcodeScanned(rawCode: String) {
        val code = rawCode.trim()
        val mode = scannerModeFlow.value ?: ScannerMode.FloorLookup
        scannerModeFlow.value = null
        if (code.isBlank()) return

        when (mode) {
            is ScannerMode.FloorLookup -> {
                viewModelScope.launch {
                    val matches = repository.findByBarcode(code)
                    when {
                        matches.size == 1 -> {
                            val hit = matches.first()
                            activeTabFlow.value = MainTab.STOCK
                            selectedFilterFlow.value = StockFilter.ALL
                            searchQueryFlow.value = "${hit.articleNumber} ${hit.color} ${hit.sizeUk}"
                            expandedArticlesFlow.update { it + hit.articleNumber }
                            selectedSizeKeyFlow.value = SizeKey(
                                hit.articleNumber,
                                hit.color,
                                hit.sizeUk
                            )
                        }
                        matches.size > 1 -> {
                            activeTabFlow.value = MainTab.STOCK
                            selectedFilterFlow.value = StockFilter.ALL
                            searchQueryFlow.value = code
                            expandedArticlesFlow.update { it + matches.map { m -> m.articleNumber } }
                            multiMatchCandidatesFlow.value = matches
                        }
                        else -> {
                            unmappedBarcodeFlow.value = code
                        }
                    }
                }
            }

            is ScannerMode.AddStockLookup -> {
                viewModelScope.launch {
                    val matches = repository.findByBarcode(code)
                    if (matches.isNotEmpty()) {
                        val hit = matches.first()
                        batchEntryFlow.value = BatchEntryState(
                            isManualFormOpen = true,
                            articleNumber = hit.articleNumber,
                            color = hit.color,
                            selectedSizes = setOf(hit.sizeUk),
                            quantities = UK_SIZES.associateWith { if (it == hit.sizeUk) 1 else 0 },
                            barcodes = UK_SIZES.associateWith { if (it == hit.sizeUk) code else "" }
                        )
                        showInfoBanner("Matched ${hit.articleNumber} UK ${hit.sizeUk} — tap + to add more")
                    } else {
                        batchEntryFlow.update { state ->
                            state.copy(
                                isManualFormOpen = true,
                                pendingBarcode = code
                            )
                        }
                        showInfoBanner("Scanned $code — enter article, color & size")
                    }
                }
            }

            is ScannerMode.LinkExistingSize -> {
                assignBarcodeToSize(mode.key, code, openSheetAfter = true)
            }

            is ScannerMode.BatchEntrySize -> {
                batchEntryFlow.update { state ->
                    val updatedBarcodes = state.barcodes.toMutableMap().apply {
                        this[mode.sizeUk] = code
                    }
                    val updatedQty = state.quantities.toMutableMap().apply {
                        if ((this[mode.sizeUk] ?: 0) == 0) {
                            this[mode.sizeUk] = 1
                        }
                    }
                    state.copy(
                        isManualFormOpen = true,
                        selectedSizes = state.selectedSizes + mode.sizeUk,
                        barcodes = updatedBarcodes,
                        quantities = updatedQty
                    )
                }
                showInfoBanner("Linked $code to UK ${mode.sizeUk}")
            }
        }
    }

    fun linkUnmappedBarcodeToSize(item: FootwearSizeEntity) {
        val code = unmappedBarcodeFlow.value ?: return
        unmappedBarcodeFlow.value = null
        assignBarcodeToSize(
            key = SizeKey(item.articleNumber, item.color, item.sizeUk),
            barcode = code,
            openSheetAfter = true
        )
    }

    fun startAddStockWithUnmappedBarcode(sizeUk: Int) {
        val code = unmappedBarcodeFlow.value ?: return
        unmappedBarcodeFlow.value = null
        batchEntryFlow.update { state ->
            val barcodes = state.barcodes.toMutableMap().apply { this[sizeUk] = code }
            val quantities = state.quantities.toMutableMap().apply {
                if ((this[sizeUk] ?: 0) == 0) this[sizeUk] = 1
            }
            state.copy(
                isManualFormOpen = true,
                selectedSizes = state.selectedSizes + sizeUk,
                barcodes = barcodes,
                quantities = quantities
            )
        }
        activeTabFlow.value = MainTab.ADD_STOCK
        showInfoBanner("Ready to add UK $sizeUk with barcode $code")
    }

    fun updateSizeBarcode(key: SizeKey, barcode: String) {
        assignBarcodeToSize(key = key, barcode = barcode.trim(), openSheetAfter = true)
    }

    private fun assignBarcodeToSize(key: SizeKey, barcode: String, openSheetAfter: Boolean) {
        viewModelScope.launch {
            val snapshot = repository.captureSnapshot()
            val updated = repository.updateBarcode(key, barcode)
            if (updated) {
                if (openSheetAfter) {
                    activeTabFlow.value = MainTab.STOCK
                    selectedFilterFlow.value = StockFilter.ALL
                    searchQueryFlow.value = "${key.articleNumber} ${key.color} ${key.sizeUk}"
                    expandedArticlesFlow.update { it + key.articleNumber }
                    selectedSizeKeyFlow.value = key
                }
                showUndoBanner(
                    message = "Linked barcode to ${key.articleNumber} ${key.color} UK ${key.sizeUk}",
                    snapshot = snapshot
                )
            }
        }
    }

    fun sellOne(item: FootwearSizeEntity) {
        if (item.available <= 0) return
        val key = SizeKey(item.articleNumber, item.color, item.sizeUk)
        viewModelScope.launch {
            val snapshot = repository.captureSnapshot()
            if (repository.sellOne(key)) {
                showUndoBanner(
                    message = "Sold 1 × ${item.articleNumber} (${item.color}) UK ${item.sizeUk}",
                    snapshot = snapshot
                )
            }
        }
    }

    fun customerReturnOne(item: FootwearSizeEntity) {
        val key = SizeKey(item.articleNumber, item.color, item.sizeUk)
        viewModelScope.launch {
            val snapshot = repository.captureSnapshot()
            if (repository.customerReturnOne(key)) {
                showUndoBanner(
                    message = "Return +1 on ${item.articleNumber} (${item.color}) UK ${item.sizeUk}",
                    snapshot = snapshot
                )
            }
        }
    }

    fun quickInwardOne(item: FootwearSizeEntity) {
        val key = SizeKey(item.articleNumber, item.color, item.sizeUk)
        viewModelScope.launch {
            val snapshot = repository.captureSnapshot()
            if (repository.quickInwardOne(key)) {
                showUndoBanner(
                    message = "Inward +1 on ${item.articleNumber} (${item.color}) UK ${item.sizeUk}",
                    snapshot = snapshot
                )
            }
        }
    }

    fun markDamagedOne(item: FootwearSizeEntity) {
        if (item.available <= 0) return
        val key = SizeKey(item.articleNumber, item.color, item.sizeUk)
        viewModelScope.launch {
            val snapshot = repository.captureSnapshot()
            if (repository.markDamagedOne(key)) {
                showUndoBanner(
                    message = "Marked 1 damaged on ${item.articleNumber} UK ${item.sizeUk}",
                    snapshot = snapshot
                )
            }
        }
    }

    fun toggleOnDisplay(item: FootwearSizeEntity) {
        val key = SizeKey(item.articleNumber, item.color, item.sizeUk)
        viewModelScope.launch {
            val snapshot = repository.captureSnapshot()
            val newFlag = repository.toggleOnDisplay(key)
            if (newFlag != null) {
                val label = if (newFlag) "Marked On Display ★" else "Removed from Display"
                showUndoBanner(
                    message = "$label: ${item.articleNumber} UK ${item.sizeUk}",
                    snapshot = snapshot
                )
            }
        }
    }

    fun exchangeSize(returnedItem: FootwearSizeEntity, replacementItem: FootwearSizeEntity) {
        if (replacementItem.available <= 0) return
        val returnedKey = SizeKey(
            returnedItem.articleNumber,
            returnedItem.color,
            returnedItem.sizeUk
        )
        val replacementKey = SizeKey(
            replacementItem.articleNumber,
            replacementItem.color,
            replacementItem.sizeUk
        )
        viewModelScope.launch {
            val snapshot = repository.captureSnapshot()
            if (repository.exchangeSize(returnedKey, replacementKey)) {
                selectedSizeKeyFlow.value = null
                showUndoBanner(
                    message = "Swapped UK ${returnedItem.sizeUk} → UK ${replacementItem.sizeUk} (${returnedItem.articleNumber})",
                    snapshot = snapshot
                )
            }
        }
    }

    fun updateBatchArticle(article: String) {
        batchEntryFlow.update { it.copy(articleNumber = article) }
    }

    fun updateBatchColor(color: String) {
        batchEntryFlow.update { it.copy(color = color) }
    }

    fun toggleBatchSize(sizeUk: Int) {
        batchEntryFlow.update { state ->
            val wasSelected = sizeUk in state.selectedSizes
            val nextSizes = if (wasSelected) {
                state.selectedSizes - sizeUk
            } else {
                state.selectedSizes + sizeUk
            }
            val nextBarcodes = state.barcodes.toMutableMap()
            var nextPending = state.pendingBarcode
            if (!wasSelected && state.pendingBarcode.isNotBlank() && nextBarcodes[sizeUk].isNullOrBlank()) {
                nextBarcodes[sizeUk] = state.pendingBarcode
                nextPending = ""
            }
            val nextQuantities = state.quantities.toMutableMap()
            if (wasSelected) {
                nextQuantities[sizeUk] = 0
            }
            state.copy(
                selectedSizes = nextSizes,
                quantities = nextQuantities,
                barcodes = nextBarcodes,
                pendingBarcode = nextPending
            )
        }
    }

    fun adjustBatchQuantity(sizeUk: Int, delta: Int) {
        batchEntryFlow.update { state ->
            val current = state.quantities[sizeUk] ?: 0
            val next = (current + delta).coerceIn(0, 999)
            state.copy(
                selectedSizes = state.selectedSizes + sizeUk,
                quantities = state.quantities.toMutableMap().apply { this[sizeUk] = next }
            )
        }
    }

    fun incrementAllSelectedBatchSizes() {
        batchEntryFlow.update { state ->
            if (state.selectedSizes.isEmpty()) return@update state
            val updated = state.quantities.toMutableMap()
            for (uk in state.selectedSizes) {
                updated[uk] = ((updated[uk] ?: 0) + 1).coerceIn(0, 999)
            }
            state.copy(quantities = updated)
        }
    }

    fun decrementAllSelectedBatchSizes() {
        batchEntryFlow.update { state ->
            if (state.selectedSizes.isEmpty()) return@update state
            val updated = state.quantities.toMutableMap()
            for (uk in state.selectedSizes) {
                updated[uk] = ((updated[uk] ?: 0) - 1).coerceIn(0, 999)
            }
            state.copy(quantities = updated)
        }
    }

    fun updateBatchBarcode(sizeUk: Int, barcode: String) {
        batchEntryFlow.update { state ->
            state.copy(
                barcodes = state.barcodes.toMutableMap().apply { this[sizeUk] = barcode }
            )
        }
    }

    fun quickFillBatchUk6To10() {
        batchEntryFlow.update { state ->
            val updatedQty = state.quantities.toMutableMap()
            for (uk in 6..10) {
                updatedQty[uk] = (updatedQty[uk] ?: 0) + 1
            }
            state.copy(
                selectedSizes = state.selectedSizes + (6..10),
                quantities = updatedQty
            )
        }
    }

    fun resetBatchEntry() {
        batchEntryFlow.value = BatchEntryState(isManualFormOpen = true)
    }

    fun saveBatchEntry() {
        val current = batchEntryFlow.value
        val cleanArticle = current.articleNumber.trim()
        val cleanColor = current.color.trim()
        if (cleanArticle.isEmpty() || cleanColor.isEmpty()) {
            showInfoBanner("Enter both Article Number and Color.")
            return
        }
        if (current.selectedSizes.isEmpty()) {
            showInfoBanner("Select at least one UK size.")
            return
        }
        val entries = current.selectedSizes.sorted().map { uk ->
            BatchSizeInput(
                sizeUk = uk,
                quantity = current.quantities[uk] ?: 0,
                barcode = current.barcodes[uk].orEmpty().trim()
            )
        }.filter { it.quantity > 0 || it.barcode.isNotBlank() }

        if (entries.isEmpty()) {
            showInfoBanner("Tap + to add at least 1 pair before saving.")
            return
        }

        viewModelScope.launch {
            val snapshot = repository.captureSnapshot()
            repository.saveBatchEntry(cleanArticle, cleanColor, entries)
            val totalAdded = entries.sumOf { it.quantity }
            batchEntryFlow.value = BatchEntryState(isManualFormOpen = false)
            activeTabFlow.value = MainTab.STOCK
            selectedFilterFlow.value = StockFilter.ALL
            searchQueryFlow.value = ""
            expandedArticlesFlow.update { it + cleanArticle }
            showUndoBanner(
                message = "Saved +$totalAdded pairs to $cleanArticle ($cleanColor)",
                snapshot = snapshot
            )
        }
    }

    fun loadSampleStock() {
        viewModelScope.launch {
            val snapshot = repository.captureSnapshot()
            repository.loadSampleStock()
            showUndoBanner(
                message = "Loaded 4 sample footwear styles with EAN barcodes",
                snapshot = snapshot
            )
        }
    }

    fun performMonthEndRollover() {
        viewModelScope.launch {
            val snapshot = repository.captureSnapshot()
            val nextMeta = repository.performMonthEndRollover()
            selectedSizeKeyFlow.value = null
            showUndoBanner(
                message = "Rolled over inventory to ${nextMeta.fullLabel()}",
                snapshot = snapshot
            )
        }
    }

    fun eraseAllData() {
        viewModelScope.launch {
            val snapshot = repository.captureSnapshot()
            repository.eraseAllData()
            selectedSizeKeyFlow.value = null
            expandedArticlesFlow.value = emptySet()
            searchQueryFlow.value = ""
            selectedFilterFlow.value = StockFilter.ALL
            showUndoBanner(
                message = "Erased all device inventory data",
                snapshot = snapshot
            )
        }
    }

    fun exportReportToUri(context: Context, uri: Uri, preferCsv: Boolean) {
        viewModelScope.launch {
            isBusyFlow.value = true
            try {
                val snapshot = repository.captureSnapshot()
                val result: ExportFileResult = withContext(Dispatchers.IO) {
                    ReportExporter.exportToUri(
                        context = context,
                        uri = uri,
                        items = snapshot.sizes,
                        metadata = snapshot.metadata,
                        preferCsv = preferCsv
                    )
                }
                val note = if (result.usedFallbackCsv) {
                    "Saved CSV fallback report (${result.fileName})"
                } else {
                    "Saved ${result.format.name} report (${result.fileName})"
                }
                showInfoBanner(note)
            } catch (e: Exception) {
                showInfoBanner("Export failed: ${e.localizedMessage ?: "Unknown error"}")
            } finally {
                isBusyFlow.value = false
            }
        }
    }

    fun prepareShareReport(
        context: Context,
        preferCsv: Boolean,
        onReady: (Uri, ExportFileResult) -> Unit
    ) {
        viewModelScope.launch {
            isBusyFlow.value = true
            try {
                val snapshot = repository.captureSnapshot()
                val (uri, result) = withContext(Dispatchers.IO) {
                    ReportExporter.exportToShareCache(
                        context = context,
                        items = snapshot.sizes,
                        metadata = snapshot.metadata,
                        preferCsv = preferCsv
                    )
                }
                onReady(uri, result)
            } catch (e: Exception) {
                showInfoBanner("Share failed: ${e.localizedMessage ?: "Unknown error"}")
            } finally {
                isBusyFlow.value = false
            }
        }
    }

    fun importSpreadsheet(context: Context, uri: Uri) {
        viewModelScope.launch {
            isBusyFlow.value = true
            try {
                val previous = repository.captureSnapshot()
                val result = withContext(Dispatchers.IO) {
                    ReportImporter.importFromUri(context, uri)
                }
                repository.upsertImportedSizes(result.items)
                showUndoBanner(
                    message = "Imported ${result.items.size} size records from ${result.sourceFormat.name}",
                    snapshot = previous
                )
            } catch (e: Exception) {
                showInfoBanner("Import failed: ${e.localizedMessage ?: "Invalid spreadsheet file"}")
            } finally {
                isBusyFlow.value = false
            }
        }
    }

    fun saveJsonBackup(context: Context, uri: Uri) {
        viewModelScope.launch {
            isBusyFlow.value = true
            try {
                val snapshot = repository.captureSnapshot()
                withContext(Dispatchers.IO) {
                    JsonBackupManager.exportToUri(context, uri, snapshot)
                }
                showInfoBanner("Saved JSON backup (${snapshot.sizes.size} size records)")
            } catch (e: Exception) {
                showInfoBanner("Backup failed: ${e.localizedMessage ?: "Unknown error"}")
            } finally {
                isBusyFlow.value = false
            }
        }
    }

    fun restoreJsonBackup(context: Context, uri: Uri) {
        viewModelScope.launch {
            isBusyFlow.value = true
            try {
                val previous = repository.captureSnapshot()
                val restored = withContext(Dispatchers.IO) {
                    JsonBackupManager.importFromUri(context, uri)
                }
                repository.restoreSnapshot(restored)
                showUndoBanner(
                    message = "Restored ${restored.sizes.size} records (${restored.metadata.shortLabel()})",
                    snapshot = previous
                )
            } catch (e: Exception) {
                showInfoBanner("Restore failed: ${e.localizedMessage ?: "Invalid JSON file"}")
            } finally {
                isBusyFlow.value = false
            }
        }
    }

    fun undoLastAction() {
        val banner = undoBannerFlow.value ?: return
        val snapshot = banner.snapshot ?: return
        undoTimerJob?.cancel()
        undoBannerFlow.value = null
        viewModelScope.launch {
            repository.restoreSnapshot(snapshot)
            showInfoBanner("Reverted: ${banner.message}")
        }
    }

    private fun showUndoBanner(message: String, snapshot: LedgerSnapshot) {
        undoTimerJob?.cancel()
        val id = System.currentTimeMillis()
        undoBannerFlow.value = UndoBannerState(
            id = id,
            message = message,
            snapshot = snapshot,
            canUndo = true
        )
        undoTimerJob = viewModelScope.launch {
            delay(5000L)
            if (undoBannerFlow.value?.id == id) {
                undoBannerFlow.value = null
            }
        }
    }

    private fun showInfoBanner(message: String) {
        undoTimerJob?.cancel()
        val id = System.currentTimeMillis()
        undoBannerFlow.value = UndoBannerState(
            id = id,
            message = message,
            snapshot = null,
            canUndo = false
        )
        undoTimerJob = viewModelScope.launch {
            delay(4000L)
            if (undoBannerFlow.value?.id == id) {
                undoBannerFlow.value = null
            }
        }
    }

    private fun computeSummary(sizes: List<FootwearSizeEntity>): MonthlySummary {
        return MonthlySummary(
            totalOpening = sizes.sumOf { it.opening },
            totalInward = sizes.sumOf { it.inward },
            totalSold = sizes.sumOf { it.sold },
            totalReturned = sizes.sumOf { it.returned },
            totalExchangedIn = sizes.sumOf { it.exchangedIn },
            totalExchangedOut = sizes.sumOf { it.exchangedOut },
            totalDamaged = sizes.sumOf { it.damaged },
            totalClosing = sizes.sumOf { it.available },
            totalOnDisplay = sizes.count { it.onDisplay }
        )
    }

    private fun filterAndGroupByArticle(
        sizes: List<FootwearSizeEntity>,
        query: String,
        filter: StockFilter
    ): List<ArticleStockGroup> {
        val tokens = query.trim()
            .lowercase()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }

        val byArticleColor = sizes.groupBy { it.articleNumber to it.color }
        val matchingColorGroups = mutableListOf<ArticleColorGroup>()

        for ((key, groupItems) in byArticleColor) {
            val article = key.first
            val color = key.second

            // Strictly show only in-stock items for default ALL view (no out-of-stock colors/sizes)
            val eligibleItems = when (filter) {
                StockFilter.ALL -> groupItems.filter { it.available > 0 }
                StockFilter.LOW_OR_OUT -> groupItems.filter { it.available <= 1 }
                StockFilter.ON_DISPLAY -> groupItems.filter { it.onDisplay && it.available > 0 }
                StockFilter.SOLD_THIS_MONTH -> groupItems.filter { it.sold > 0 }
            }
            if (eligibleItems.isEmpty()) continue

            val matchedSizes = mutableSetOf<Int>()
            val matchesQuery = if (tokens.isEmpty()) {
                true
            } else {
                var allTokensMatched = true
                for (token in tokens) {
                    val normalizedSizeToken = parseUkSizeToken(token)
                    val articleHit = article.lowercase().contains(token)
                    val colorHit = color.lowercase().contains(token)
                    val sizeHits = if (normalizedSizeToken != null) {
                        eligibleItems.filter { it.sizeUk == normalizedSizeToken }.map { it.sizeUk }
                    } else {
                        emptyList()
                    }
                    val barcodeHits = eligibleItems.filter {
                        it.barcode.isNotBlank() && it.barcode.lowercase().contains(token)
                    }.map { it.sizeUk }

                    if (!articleHit && !colorHit && sizeHits.isEmpty() && barcodeHits.isEmpty()) {
                        allTokensMatched = false
                        break
                    }
                    matchedSizes.addAll(sizeHits)
                    matchedSizes.addAll(barcodeHits)
                }
                allTokensMatched
            }

            if (matchesQuery) {
                // Only include eligible items inside the color group so out-of-stock sizes never appear
                val itemsToShow = if (tokens.isNotEmpty() && matchedSizes.isNotEmpty()) {
                    eligibleItems.filter { it.sizeUk in matchedSizes }
                } else {
                    eligibleItems
                }
                if (itemsToShow.isNotEmpty()) {
                    matchingColorGroups.add(
                        ArticleColorGroup(
                            articleNumber = article,
                            color = color,
                            sizesByUk = itemsToShow.associateBy { it.sizeUk },
                            matchingSizes = matchedSizes
                        )
                    )
                }
            }
        }

        return matchingColorGroups
            .groupBy { it.articleNumber }
            .map { (article, colorGroups) ->
                ArticleStockGroup(
                    articleNumber = article,
                    colorGroups = colorGroups.sortedBy { it.color.lowercase() },
                    totalAvailable = colorGroups.sumOf { it.totalAvailable },
                    totalSold = colorGroups.sumOf { it.totalSold },
                    matchingSizesCount = colorGroups.sumOf { it.matchingSizes.size }
                )
            }
            .sortedBy { it.articleNumber.lowercase() }
    }

    private fun parseUkSizeToken(token: String): Int? {
        val cleaned = token.removePrefix("uk").removePrefix("-").trim()
        val num = cleaned.toIntOrNull() ?: return null
        return if (num in 5..12) num else null
    }
}
