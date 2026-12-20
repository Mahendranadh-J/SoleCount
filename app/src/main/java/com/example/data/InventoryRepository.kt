package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class LedgerSnapshot(
    val sizes: List<FootwearSizeEntity>,
    val metadata: LedgerMetadataEntity
)

class InventoryRepository(private val dao: FootwearDao) {

    val allSizesFlow: Flow<List<FootwearSizeEntity>> = dao.observeAllSizes()

    val metadataFlow: Flow<LedgerMetadataEntity> = dao.observeMetadata().map { existing ->
        existing ?: LedgerMetadataEntity.currentCalendarMonth()
    }

    suspend fun ensureInitializedMetadata(): LedgerMetadataEntity {
        val existing = dao.getMetadataOnce()
        if (existing != null) return existing
        val initial = LedgerMetadataEntity.currentCalendarMonth()
        dao.upsertMetadata(initial)
        return initial
    }

    suspend fun captureSnapshot(): LedgerSnapshot {
        val meta = ensureInitializedMetadata()
        val sizes = dao.getAllSizesOnce()
        return LedgerSnapshot(sizes = sizes, metadata = meta)
    }

    suspend fun restoreSnapshot(snapshot: LedgerSnapshot) {
        dao.replaceFullLedger(snapshot.sizes, snapshot.metadata)
    }

    suspend fun findByBarcode(rawBarcode: String): List<FootwearSizeEntity> {
        val clean = rawBarcode.trim()
        if (clean.isBlank()) return emptyList()
        val exact = dao.findByBarcode(clean)
        if (exact.isNotEmpty()) return exact

        // Handle UPC-A (12 digits) vs EAN-13 leading-zero equivalence (13 digits)
        return if (clean.length == 12 && clean.all { it.isDigit() }) {
            dao.findByBarcode("0$clean")
        } else if (clean.length == 13 && clean.startsWith("0")) {
            dao.findByBarcode(clean.drop(1))
        } else {
            emptyList()
        }
    }

    suspend fun sellOne(key: SizeKey): Boolean {
        val current = dao.findByKey(key.articleNumber, key.color, key.sizeUk) ?: return false
        if (current.available <= 0) return false
        dao.upsertSize(current.copy(sold = current.sold + 1))
        return true
    }

    suspend fun customerReturnOne(key: SizeKey): Boolean {
        val current = dao.findByKey(key.articleNumber, key.color, key.sizeUk) ?: return false
        dao.upsertSize(current.copy(returned = current.returned + 1))
        return true
    }

    suspend fun quickInwardOne(key: SizeKey): Boolean {
        val current = dao.findByKey(key.articleNumber, key.color, key.sizeUk) ?: return false
        dao.upsertSize(current.copy(inward = current.inward + 1))
        return true
    }

    suspend fun markDamagedOne(key: SizeKey): Boolean {
        val current = dao.findByKey(key.articleNumber, key.color, key.sizeUk) ?: return false
        if (current.available <= 0) return false
        dao.upsertSize(current.copy(damaged = current.damaged + 1))
        return true
    }

    suspend fun toggleOnDisplay(key: SizeKey): Boolean? {
        val current = dao.findByKey(key.articleNumber, key.color, key.sizeUk) ?: return null
        val updatedFlag = !current.onDisplay
        dao.upsertSize(current.copy(onDisplay = updatedFlag))
        return updatedFlag
    }

    suspend fun updateBarcode(key: SizeKey, barcode: String): Boolean {
        val current = dao.findByKey(key.articleNumber, key.color, key.sizeUk) ?: return false
        dao.upsertSize(current.copy(barcode = barcode.trim()))
        return true
    }

    suspend fun exchangeSize(returnedKey: SizeKey, replacementKey: SizeKey): Boolean {
        return dao.executeSizeExchange(returnedKey, replacementKey)
    }

    suspend fun saveBatchEntry(
        articleNumber: String,
        color: String,
        entries: List<BatchSizeInput>
    ) {
        ensureInitializedMetadata()
        dao.mergeBatchInward(articleNumber.trim(), color.trim(), entries)
    }

    suspend fun upsertImportedSizes(items: List<FootwearSizeEntity>) {
        ensureInitializedMetadata()
        if (items.isNotEmpty()) {
            dao.upsertSizes(items)
        }
    }

    suspend fun commitStagedEntries(entries: List<StagedStockItem>) {
        ensureInitializedMetadata()
        dao.commitStagedEntries(entries)
    }

    suspend fun performMonthEndRollover(): LedgerMetadataEntity {
        val currentMeta = ensureInitializedMetadata()
        val currentSizes = dao.getAllSizesOnce()
        val rolledSizes = currentSizes.mapNotNull { item ->
            val closing = item.available
            if (closing == 0 && !item.onDisplay) {
                null
            } else {
                item.copy(
                    opening = closing,
                    inward = 0,
                    sold = 0,
                    returned = 0,
                    exchangedIn = 0,
                    exchangedOut = 0,
                    damaged = 0
                )
            }
        }
        val nextMeta = currentMeta.nextMonth()
        dao.replaceFullLedger(rolledSizes, nextMeta)
        return nextMeta
    }

    suspend fun eraseAllData() {
        val freshMeta = LedgerMetadataEntity.currentCalendarMonth()
        dao.replaceFullLedger(emptyList(), freshMeta)
    }

    suspend fun loadSampleStock() {
        val meta = ensureInitializedMetadata()
        val samples = listOf(
            // Article 4092 - Olive (Trail Runner)
            FootwearSizeEntity("4092", "Olive", 6, barcode = "8904092001062", opening = 2, inward = 1, sold = 1),
            FootwearSizeEntity("4092", "Olive", 7, barcode = "8904092001079", opening = 3, inward = 2, sold = 2, onDisplay = true),
            FootwearSizeEntity("4092", "Olive", 8, barcode = "8904092001086", opening = 4, inward = 0, sold = 3),
            FootwearSizeEntity("4092", "Olive", 9, barcode = "8904092001093", opening = 3, inward = 2, sold = 1, exchangedIn = 1),
            FootwearSizeEntity("4092", "Olive", 10, barcode = "8904092001109", opening = 2, inward = 0, sold = 2, onDisplay = false),
            FootwearSizeEntity("4092", "Olive", 11, barcode = "8904092001116", opening = 1, inward = 1, sold = 0),

            // Article 4092 - Black
            FootwearSizeEntity("4092", "Black", 7, barcode = "8904092002076", opening = 3, inward = 1, sold = 1),
            FootwearSizeEntity("4092", "Black", 8, barcode = "8904092002083", opening = 5, inward = 0, sold = 2, onDisplay = true),
            FootwearSizeEntity("4092", "Black", 9, barcode = "8904092002090", opening = 2, inward = 2, sold = 3),
            FootwearSizeEntity("4092", "Black", 10, barcode = "8904092002106", opening = 2, inward = 0, sold = 0, damaged = 1),

            // Article 7105 - Tan (Chelsea Leather Boot)
            FootwearSizeEntity("7105", "Tan", 6, barcode = "8907105001061", opening = 2, inward = 0, sold = 1),
            FootwearSizeEntity("7105", "Tan", 7, barcode = "8907105001078", opening = 3, inward = 1, sold = 1, returned = 1),
            FootwearSizeEntity("7105", "Tan", 8, barcode = "8907105001085", opening = 4, inward = 0, sold = 1, onDisplay = true),
            FootwearSizeEntity("7105", "Tan", 9, barcode = "8907105001092", opening = 2, inward = 1, sold = 2, exchangedOut = 1),
            FootwearSizeEntity("7105", "Tan", 10, barcode = "8907105001108", opening = 3, inward = 0, sold = 0),
            FootwearSizeEntity("7105", "Tan", 11, barcode = "8907105001115", opening = 1, inward = 1, sold = 1),

            // Article 8831 - Navy (Court Low Sneaker)
            FootwearSizeEntity("8831", "Navy", 5, barcode = "8908831001053", opening = 2, inward = 0, sold = 0),
            FootwearSizeEntity("8831", "Navy", 7, barcode = "8908831001077", opening = 3, inward = 2, sold = 2),
            FootwearSizeEntity("8831", "Navy", 8, barcode = "8908831001084", opening = 4, inward = 2, sold = 3, onDisplay = true),
            FootwearSizeEntity("8831", "Navy", 9, barcode = "8908831001091", opening = 2, inward = 0, sold = 1),
            FootwearSizeEntity("8831", "Navy", 12, barcode = "8908831001121", opening = 1, inward = 1, sold = 1)
        )
        dao.replaceFullLedger(samples, meta)
    }
}
