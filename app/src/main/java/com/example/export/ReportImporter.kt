package com.example.export

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.FootwearSizeEntity
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.StringReader
import java.util.zip.ZipInputStream

data class SpreadsheetImportResult(
    val items: List<FootwearSizeEntity>,
    val sourceFormat: ExportFormat
)

object ReportImporter {

    fun importFromUri(context: Context, uri: Uri): SpreadsheetImportResult {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Could not open selected file.")
        val displayName = resolveDisplayName(context, uri).lowercase()
        val isZipHeader = bytes.size >= 4 &&
            bytes[0] == 0x50.toByte() &&
            bytes[1] == 0x4B.toByte()

        return if (isZipHeader || displayName.endsWith(".xlsx")) {
            SpreadsheetImportResult(
                items = parseXlsxBytes(bytes),
                sourceFormat = ExportFormat.XLSX
            )
        } else {
            SpreadsheetImportResult(
                items = parseCsvBytes(bytes),
                sourceFormat = ExportFormat.CSV
            )
        }
    }

    internal fun parseXlsxBytes(bytes: ByteArray): List<FootwearSizeEntity> {
        var sharedStringsXml: String? = null
        var sheet1Xml: String? = null
        var firstSheetXml: String? = null

        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val entryName = entry.name.replace('\\', '/').lowercase()
                when {
                    entryName == "xl/sharedstrings.xml" -> {
                        sharedStringsXml = zip.readBytes().toString(Charsets.UTF_8)
                    }
                    entryName == "xl/worksheets/sheet1.xml" -> {
                        sheet1Xml = zip.readBytes().toString(Charsets.UTF_8)
                    }
                    firstSheetXml == null && entryName.startsWith("xl/worksheets/") && entryName.endsWith(".xml") -> {
                        firstSheetXml = zip.readBytes().toString(Charsets.UTF_8)
                    }
                }
                entry = zip.nextEntry
            }
        }

        val targetSheetXml = sheet1Xml ?: firstSheetXml
            ?: throw IllegalArgumentException("No worksheet found inside the .xlsx file.")

        val sharedStrings = if (sharedStringsXml != null) {
            parseSharedStrings(sharedStringsXml!!)
        } else {
            emptyList()
        }

        val rows = parseWorksheetRows(targetSheetXml, sharedStrings)
        return parseFootwearRows(rows)
    }

    internal fun parseCsvBytes(bytes: ByteArray): List<FootwearSizeEntity> {
        val text = bytes.toString(Charsets.UTF_8)
        val lines = text.lineSequence().toList()
        val parsedRows = mutableListOf<List<String>>()
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue
            if (trimmed.startsWith("SHEET 2:", ignoreCase = true)) break
            parsedRows.add(splitCsvLine(line))
        }
        return parseFootwearRows(parsedRows)
    }

    private fun parseSharedStrings(xml: String): List<String> {
        val strings = mutableListOf<String>()
        val factory = XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))

        var insideSi = false
        var insideT = false
        val current = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "si" -> {
                            insideSi = true
                            current.setLength(0)
                        }
                        "t" -> if (insideSi) insideT = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (insideSi && insideT) {
                        current.append(parser.text)
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "t" -> insideT = false
                        "si" -> {
                            strings.add(current.toString())
                            insideSi = false
                        }
                    }
                }
            }
            event = parser.next()
        }
        return strings
    }

    private fun parseWorksheetRows(
        xml: String,
        sharedStrings: List<String>
    ): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val factory = XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))

        var currentRow: MutableMap<Int, String>? = null
        var currentColIndex = -1
        var currentCellType: String? = null
        var insideV = false
        var insideT = false
        val textBuffer = StringBuilder()
        var fallbackColCounter = 0

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "row" -> {
                            currentRow = mutableMapOf()
                            fallbackColCounter = 0
                        }
                        "c" -> {
                            val ref = parser.getAttributeValue(null, "r")
                            currentColIndex = if (!ref.isNullOrBlank()) {
                                columnIndexFromRef(ref)
                            } else {
                                fallbackColCounter
                            }
                            fallbackColCounter = currentColIndex + 1
                            currentCellType = parser.getAttributeValue(null, "t")
                            textBuffer.setLength(0)
                        }
                        "v" -> insideV = true
                        "t" -> insideT = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (insideV || insideT) {
                        textBuffer.append(parser.text)
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "v" -> insideV = false
                        "t" -> insideT = false
                        "c" -> {
                            val rawValue = textBuffer.toString()
                            val resolved = if (currentCellType == "s") {
                                val idx = rawValue.trim().toIntOrNull()
                                if (idx != null && idx in sharedStrings.indices) sharedStrings[idx] else ""
                            } else {
                                rawValue
                            }
                            if (currentRow != null && currentColIndex >= 0) {
                                currentRow!![currentColIndex] = resolved
                            }
                            currentColIndex = -1
                            currentCellType = null
                            textBuffer.setLength(0)
                        }
                        "row" -> {
                            val rowMap = currentRow
                            if (!rowMap.isNullOrEmpty()) {
                                val maxCol = rowMap.keys.maxOrNull() ?: 0
                                val list = (0..maxCol).map { col -> rowMap[col].orEmpty() }
                                rows.add(list)
                            }
                            currentRow = null
                        }
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun parseFootwearRows(rows: List<List<String>>): List<FootwearSizeEntity> {
        // Locate the header row containing "Article" and "Color" and "Size"
        val headerIdx = rows.indexOfFirst { row ->
            val joined = row.joinToString(" ").lowercase()
            joined.contains("article") && joined.contains("color") && joined.contains("size")
        }
        if (headerIdx == -1) {
            throw IllegalArgumentException(
                "Could not find SoleCount Size-Wise Movement headers (Article Number, Color, Size)."
            )
        }

        val headers = rows[headerIdx].map { it.trim().lowercase() }
        fun findCol(vararg keywords: String, fallback: Int): Int {
            val found = headers.indexOfFirst { h -> keywords.any { kw -> h.contains(kw) } }
            return if (found >= 0) found else fallback
        }

        val colArticle = findCol("article", fallback = 0)
        val colColor = findCol("color", "colour", fallback = 1)
        val colSize = findCol("size", fallback = 2)
        val colOpening = findCol("opening", fallback = 3)
        val colInward = findCol("stock in", "inward", fallback = 4)
        val colSold = findCol("sold", fallback = 5)
        val colReturned = findCol("return", fallback = 6)
        val colReplIn = findCol("repl. in", "exchanged in", "exchange in", fallback = 7)
        val colReplOut = findCol("repl. out", "exchanged out", "exchange out", fallback = 8)
        val colDamaged = findCol("damaged", "rtv", fallback = 9)
        val colDisplay = findCol("display", fallback = 11)
        val colBarcode = findCol("barcode", "ean", "upc", fallback = 12)

        val parsed = mutableListOf<FootwearSizeEntity>()
        for (i in (headerIdx + 1) until rows.size) {
            val row = rows[i]
            val article = row.getOrNull(colArticle).orEmpty().trim()
            if (article.isEmpty()) continue
            if (article.equals("TOTAL", ignoreCase = true)) break
            if (article.startsWith("SHEET 2:", ignoreCase = true)) break

            val color = row.getOrNull(colColor).orEmpty().trim()
            if (color.isEmpty()) continue

            val sizeUk = parseSizeUk(row.getOrNull(colSize).orEmpty()) ?: continue

            val displayRaw = row.getOrNull(colDisplay).orEmpty().trim().lowercase()
            val onDisplay = displayRaw == "yes" || displayRaw == "true" || displayRaw == "1" || displayRaw == "★"

            parsed.add(
                FootwearSizeEntity(
                    articleNumber = article,
                    color = color,
                    sizeUk = sizeUk,
                    barcode = row.getOrNull(colBarcode).orEmpty().trim(),
                    opening = parseIntCell(row.getOrNull(colOpening)),
                    inward = parseIntCell(row.getOrNull(colInward)),
                    sold = parseIntCell(row.getOrNull(colSold)),
                    returned = parseIntCell(row.getOrNull(colReturned)),
                    exchangedIn = parseIntCell(row.getOrNull(colReplIn)),
                    exchangedOut = parseIntCell(row.getOrNull(colReplOut)),
                    damaged = parseIntCell(row.getOrNull(colDamaged)),
                    onDisplay = onDisplay
                )
            )
        }

        if (parsed.isEmpty()) {
            throw IllegalArgumentException("No valid footwear size rows found in the uploaded file.")
        }
        return parsed
    }

    private fun parseSizeUk(raw: String): Int? {
        val cleaned = raw.trim().uppercase()
            .removePrefix("UK")
            .trim()
        val asDouble = cleaned.toDoubleOrNull() ?: return null
        val asInt = asDouble.toInt()
        return if (asInt in 5..12) asInt else null
    }

    private fun parseIntCell(raw: String?): Int {
        val cleaned = raw?.trim().orEmpty()
        if (cleaned.isEmpty()) return 0
        return cleaned.toDoubleOrNull()?.toInt()?.coerceAtLeast(0) ?: 0
    }

    private fun columnIndexFromRef(cellRef: String): Int {
        var result = 0
        for (ch in cellRef) {
            if (ch.isLetter()) {
                result = result * 26 + (ch.uppercaseChar() - 'A' + 1)
            } else {
                break
            }
        }
        return (result - 1).coerceAtLeast(0)
    }

    private fun splitCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    result.add(current.toString())
                    current.setLength(0)
                }
                else -> current.append(ch)
            }
            i++
        }
        result.add(current.toString())
        return result
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0).orEmpty() else ""
                }.orEmpty()
        }.getOrDefault("")
    }
}
