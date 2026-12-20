package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass
import java.util.Calendar
import java.util.Locale

val UK_SIZES: List<Int> = (5..12).toList()

data class PresetColorOption(
    val name: String,
    val swatchHex: Long
)

val PRESET_COLORS = listOf(
    PresetColorOption("Black", 0xFF1F242A),
    PresetColorOption("Brown", 0xFF6B4226),
    PresetColorOption("Tan", 0xFFC68B59),
    PresetColorOption("Olive", 0xFF556B2F),
    PresetColorOption("Navy", 0xFF1E3250),
    PresetColorOption("White", 0xFFF4F2ED),
    PresetColorOption("Grey", 0xFF7D8590),
    PresetColorOption("Beige", 0xFFD8C7A8)
)

@JsonClass(generateAdapter = true)
@Entity(
    tableName = "footwear_sizes",
    primaryKeys = ["articleNumber", "color", "sizeUk"],
    indices = [Index(value = ["barcode"])]
)
data class FootwearSizeEntity(
    val articleNumber: String,
    val color: String,
    val sizeUk: Int,
    val barcode: String = "",
    val opening: Int = 0,
    val inward: Int = 0,
    val sold: Int = 0,
    val returned: Int = 0,
    val exchangedIn: Int = 0,
    val exchangedOut: Int = 0,
    val damaged: Int = 0,
    val onDisplay: Boolean = false
) {
    val available: Int
        get() = maxOf(
            0,
            opening + inward - sold + returned + exchangedIn - exchangedOut - damaged
        )
}

@JsonClass(generateAdapter = true)
@Entity(tableName = "ledger_metadata")
data class LedgerMetadataEntity(
    @PrimaryKey val id: Int = 1,
    val activeYear: Int,
    val activeMonth: Int // 1..12
) {
    fun shortLabel(): String {
        val monthShort = MONTH_SHORT_NAMES.getOrElse(activeMonth - 1) { "Jan" }
        return "$monthShort $activeYear"
    }

    fun fullLabel(): String {
        val monthFull = MONTH_FULL_NAMES.getOrElse(activeMonth - 1) { "January" }
        return "$monthFull $activeYear"
    }

    fun fileSlug(): String {
        val monthShort = MONTH_SHORT_NAMES.getOrElse(activeMonth - 1) { "Jan" }
        return "${monthShort}_$activeYear"
    }

    fun nextMonth(): LedgerMetadataEntity {
        return if (activeMonth >= 12) {
            copy(activeYear = activeYear + 1, activeMonth = 1)
        } else {
            copy(activeMonth = activeMonth + 1)
        }
    }

    companion object {
        private val MONTH_SHORT_NAMES = listOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
        )
        private val MONTH_FULL_NAMES = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )

        fun currentCalendarMonth(): LedgerMetadataEntity {
            val cal = Calendar.getInstance(Locale.getDefault())
            return LedgerMetadataEntity(
                id = 1,
                activeYear = cal.get(Calendar.YEAR),
                activeMonth = cal.get(Calendar.MONTH) + 1
            )
        }
    }
}

data class SizeKey(
    val articleNumber: String,
    val color: String,
    val sizeUk: Int
)

data class BatchSizeInput(
    val sizeUk: Int,
    val quantity: Int,
    val barcode: String
)

data class StagedStockItem(
    val id: String,
    val articleNumber: String,
    val color: String,
    val sizeUk: Int,
    val quantity: Int,
    val barcode: String = ""
) {
    fun matchesKey(article: String, colour: String, size: Int): Boolean {
        return articleNumber.equals(article.trim(), ignoreCase = true) &&
            color.equals(colour.trim(), ignoreCase = true) &&
            sizeUk == size
    }
}

data class ArticleColorGroup(
    val articleNumber: String,
    val color: String,
    val sizesByUk: Map<Int, FootwearSizeEntity>,
    val matchingSizes: Set<Int> = emptySet()
) {
    val totalAvailable: Int
        get() = sizesByUk.values.sumOf { it.available }

    val totalSold: Int
        get() = sizesByUk.values.sumOf { it.sold }

    val displayCount: Int
        get() = sizesByUk.values.count { it.onDisplay }
}

data class MonthlySummary(
    val totalOpening: Int = 0,
    val totalInward: Int = 0,
    val totalSold: Int = 0,
    val totalReturned: Int = 0,
    val totalExchangedIn: Int = 0,
    val totalExchangedOut: Int = 0,
    val totalDamaged: Int = 0,
    val totalClosing: Int = 0,
    val totalOnDisplay: Int = 0
) {
    val totalReplacementsAndReturns: Int
        get() = totalReturned + totalExchangedIn
}

@JsonClass(generateAdapter = true)
data class SoleCountBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val metadata: LedgerMetadataEntity,
    val items: List<FootwearSizeEntity>
)
