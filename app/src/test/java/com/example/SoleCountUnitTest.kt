package com.example

import com.example.data.FootwearSizeEntity
import com.example.data.LedgerMetadataEntity
import com.example.export.ReportExporter
import com.example.export.ReportImporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

class SoleCountUnitTest {

    @Test
    fun stockFormulaCalculatesAvailableAndClampsAtZero() {
        val normal = FootwearSizeEntity(
            articleNumber = "4092",
            color = "Olive",
            sizeUk = 9,
            opening = 5,
            inward = 3,
            sold = 4,
            returned = 1,
            exchangedIn = 2,
            exchangedOut = 1,
            damaged = 1
        )
        // 5 + 3 - 4 + 1 + 2 - 1 - 1 = 5
        assertEquals(5, normal.available)

        val clamped = normal.copy(sold = 20)
        assertEquals(0, clamped.available)
    }

    @Test
    fun xlsxGeneratorProducesValidTwoSheetWorkbook() {
        val sample = listOf(
            FootwearSizeEntity("4092", "Olive", 8, barcode = "8904092001086", opening = 4, sold = 2),
            FootwearSizeEntity("4092", "Olive", 9, barcode = "8904092001093", opening = 3, inward = 1, onDisplay = true)
        )
        val bytes = ReportExporter.buildXlsxBytes(sample)
        val entryNames = mutableSetOf<String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entryNames.add(entry.name)
                entry = zis.nextEntry
            }
        }
        assertTrue(entryNames.contains("[Content_Types].xml"))
        assertTrue(entryNames.contains("xl/workbook.xml"))
        assertTrue(entryNames.contains("xl/worksheets/sheet1.xml"))
        assertTrue(entryNames.contains("xl/worksheets/sheet2.xml"))

        val csv = ReportExporter.buildCsvBytes(sample, LedgerMetadataEntity(1, 2026, 11))
            .toString(Charsets.UTF_8)
        assertTrue(csv.contains("SIZE-WISE MOVEMENT"))
        assertTrue(csv.contains("MATRIX SUMMARY"))
        assertTrue(csv.contains("8904092001086"))

        val csvRestored = ReportImporter.parseCsvBytes(csv.toByteArray(Charsets.UTF_8))
        assertEquals(2, csvRestored.size)
        assertEquals("4092", csvRestored[0].articleNumber)
        assertEquals(4, csvRestored[0].opening)
        assertEquals(2, csvRestored[0].sold)
        assertEquals("8904092001086", csvRestored[0].barcode)
        assertEquals(true, csvRestored[1].onDisplay)
    }
}
