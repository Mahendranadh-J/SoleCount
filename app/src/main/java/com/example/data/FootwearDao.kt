package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface FootwearDao {

    @Query("SELECT * FROM footwear_sizes ORDER BY articleNumber COLLATE NOCASE ASC, color COLLATE NOCASE ASC, sizeUk ASC")
    fun observeAllSizes(): Flow<List<FootwearSizeEntity>>

    @Query("SELECT * FROM ledger_metadata WHERE id = 1")
    fun observeMetadata(): Flow<LedgerMetadataEntity?>

    @Query("SELECT * FROM footwear_sizes ORDER BY articleNumber COLLATE NOCASE ASC, color COLLATE NOCASE ASC, sizeUk ASC")
    suspend fun getAllSizesOnce(): List<FootwearSizeEntity>

    @Query("SELECT * FROM ledger_metadata WHERE id = 1")
    suspend fun getMetadataOnce(): LedgerMetadataEntity?

    @Query("SELECT * FROM footwear_sizes WHERE articleNumber = :articleNumber AND color = :color AND sizeUk = :sizeUk LIMIT 1")
    suspend fun findByKey(articleNumber: String, color: String, sizeUk: Int): FootwearSizeEntity?

    @Query("SELECT * FROM footwear_sizes WHERE LOWER(articleNumber) = LOWER(:articleNumber) AND LOWER(color) = LOWER(:color) AND sizeUk = :sizeUk LIMIT 1")
    suspend fun findByKeyIgnoreCase(articleNumber: String, color: String, sizeUk: Int): FootwearSizeEntity?

    @Query("SELECT * FROM footwear_sizes WHERE barcode = :barcode AND barcode != ''")
    suspend fun findByBarcode(barcode: String): List<FootwearSizeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSize(entity: FootwearSizeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSizes(entities: List<FootwearSizeEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMetadata(metadata: LedgerMetadataEntity)

    @Query("DELETE FROM footwear_sizes")
    suspend fun deleteAllSizes()

    @Transaction
    suspend fun replaceFullLedger(
        sizes: List<FootwearSizeEntity>,
        metadata: LedgerMetadataEntity
    ) {
        deleteAllSizes()
        if (sizes.isNotEmpty()) {
            upsertSizes(sizes)
        }
        upsertMetadata(metadata)
    }

    @Transaction
    suspend fun executeSizeExchange(
        returnedKey: SizeKey,
        replacementKey: SizeKey
    ): Boolean {
        if (returnedKey == replacementKey) return false
        val returnedItem = findByKey(
            returnedKey.articleNumber,
            returnedKey.color,
            returnedKey.sizeUk
        ) ?: return false
        val replacementItem = findByKey(
            replacementKey.articleNumber,
            replacementKey.color,
            replacementKey.sizeUk
        ) ?: return false

        if (replacementItem.available <= 0) return false

        upsertSize(returnedItem.copy(exchangedIn = returnedItem.exchangedIn + 1))
        upsertSize(replacementItem.copy(exchangedOut = replacementItem.exchangedOut + 1))
        return true
    }

    @Transaction
    suspend fun mergeBatchInward(
        articleNumber: String,
        color: String,
        entries: List<BatchSizeInput>
    ) {
        val toSave = mutableListOf<FootwearSizeEntity>()
        for (entry in entries) {
            if (entry.quantity <= 0 && entry.barcode.isBlank()) continue
            val existing = findByKey(articleNumber, color, entry.sizeUk)
            if (existing != null) {
                val updatedBarcode = entry.barcode.trim().ifBlank { existing.barcode }
                toSave.add(
                    existing.copy(
                        inward = existing.inward + entry.quantity.coerceAtLeast(0),
                        barcode = updatedBarcode
                    )
                )
            } else if (entry.quantity > 0 || entry.barcode.isNotBlank()) {
                toSave.add(
                    FootwearSizeEntity(
                        articleNumber = articleNumber,
                        color = color,
                        sizeUk = entry.sizeUk,
                        barcode = entry.barcode.trim(),
                        inward = entry.quantity.coerceAtLeast(0)
                    )
                )
            }
        }
        if (toSave.isNotEmpty()) {
            upsertSizes(toSave)
        }
    }

    @Transaction
    suspend fun commitStagedEntries(entries: List<StagedStockItem>) {
        val toSave = mutableListOf<FootwearSizeEntity>()
        for (entry in entries) {
            val cleanArticle = entry.articleNumber.trim()
            val cleanColor = entry.color.trim()
            if (cleanArticle.isEmpty() || cleanColor.isEmpty() || entry.quantity <= 0) continue

            val existing = findByKeyIgnoreCase(cleanArticle, cleanColor, entry.sizeUk)
            if (existing != null) {
                val updatedBarcode = entry.barcode.trim().ifBlank { existing.barcode }
                toSave.add(
                    existing.copy(
                        inward = existing.inward + entry.quantity,
                        barcode = updatedBarcode
                    )
                )
            } else {
                toSave.add(
                    FootwearSizeEntity(
                        articleNumber = cleanArticle,
                        color = cleanColor,
                        sizeUk = entry.sizeUk,
                        barcode = entry.barcode.trim(),
                        inward = entry.quantity
                    )
                )
            }
        }
        if (toSave.isNotEmpty()) {
            upsertSizes(toSave)
        }
    }
}
