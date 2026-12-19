package com.example.export

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.FootwearSizeEntity
import com.example.data.LedgerMetadataEntity
import com.example.data.UK_SIZES
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class ExportFormat(val extension: String, val mimeType: String) {
    XLSX("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
    CSV("csv", "text/csv")
}

data class ExportFileResult(
    val format: ExportFormat,
    val fileName: String,
    val usedFallbackCsv: Boolean
)

object ReportExporter {

    fun suggestedFileName(metadata: LedgerMetadataEntity, format: ExportFormat): String {
        return "SoleCount_${metadata.fileSlug()}.${format.extension}"
    }

    fun exportToUri(
        context: Context,
        uri: Uri,
        items: List<FootwearSizeEntity>,
        metadata: LedgerMetadataEntity,
        preferCsv: Boolean = false
    ): ExportFileResult {
        val outputStream = context.contentResolver.openOutputStream(uri)
            ?: throw IllegalStateException("Could not open destination file.")

        return outputStream.use { stream ->
            if (preferCsv) {
                stream.write(buildCsvBytes(items, metadata))
                ExportFileResult(
                    format = ExportFormat.CSV,
                    fileName = suggestedFileName(metadata, ExportFormat.CSV),
                    usedFallbackCsv = false
                )
            } else {
                writeXlsxWithFallback(stream, items, metadata)
            }
        }
    }

    fun exportToShareCache(
        context: Context,
        items: List<FootwearSizeEntity>,
        metadata: LedgerMetadataEntity,
        preferCsv: Boolean = false
    ): Pair<Uri, ExportFileResult> {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val tempBytes = ByteArrayOutputStream()
        val result = if (preferCsv) {
            tempBytes.write(buildCsvBytes(items, metadata))
            ExportFileResult(
                format = ExportFormat.CSV,
                fileName = suggestedFileName(metadata, ExportFormat.CSV),
                usedFallbackCsv = false
            )
        } else {
            writeXlsxWithFallback(tempBytes, items, metadata)
        }

        val targetFile = File(exportDir, result.fileName)
        targetFile.writeBytes(tempBytes.toByteArray())
        val shareUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            targetFile
        )
        return shareUri to result
    }

    private fun writeXlsxWithFallback(
        output: OutputStream,
        items: List<FootwearSizeEntity>,
        metadata: LedgerMetadataEntity
    ): ExportFileResult {
        return try {
            val xlsxBytes = buildXlsxBytes(items)
            output.write(xlsxBytes)
            ExportFileResult(
                format = ExportFormat.XLSX,
                fileName = suggestedFileName(metadata, ExportFormat.XLSX),
                usedFallbackCsv = false
            )
        } catch (_: Exception) {
            output.write(buildCsvBytes(items, metadata))
            ExportFileResult(
                format = ExportFormat.CSV,
                fileName = suggestedFileName(metadata, ExportFormat.CSV),
                usedFallbackCsv = true
            )
        }
    }

    internal fun buildXlsxBytes(items: List<FootwearSizeEntity>): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zip ->
            addZipEntry(zip, "[Content_Types].xml", CONTENT_TYPES_XML)
            addZipEntry(zip, "_rels/.rels", ROOT_RELS_XML)
            addZipEntry(zip, "xl/workbook.xml", WORKBOOK_XML)
            addZipEntry(zip, "xl/_rels/workbook.xml.rels", WORKBOOK_RELS_XML)
            addZipEntry(zip, "xl/styles.xml", STYLES_XML)
            addZipEntry(zip, "xl/worksheets/sheet1.xml", buildSizeWiseSheetXml(items))
            addZipEntry(zip, "xl/worksheets/sheet2.xml", buildMatrixSheetXml(items))
        }
        return baos.toByteArray()
    }

    internal fun buildCsvBytes(
        items: List<FootwearSizeEntity>,
        metadata: LedgerMetadataEntity
    ): ByteArray {
        val sb = StringBuilder()
        sb.appendLine("SoleCount Month-End Report - ${metadata.fullLabel()}")
        sb.appendLine()
        sb.appendLine("SHEET 1: SIZE-WISE MOVEMENT")
        sb.appendLine(
            "Article Number,Color,Size (UK),Opening Stock,Stock In (+),Sold (-),Returns (+),Repl. In (+),Repl. Out (-),Damaged (-),Closing Stock,On Display,Barcode"
        )
        for (item in items) {
            sb.appendLine(
                listOf(
                    csvCell(item.articleNumber),
                    csvCell(item.color),
                    "UK ${item.sizeUk}",
                    item.opening,
                    item.inward,
                    item.sold,
                    item.returned,
                    item.exchangedIn,
                    item.exchangedOut,
                    item.damaged,
                    item.available,
                    if (item.onDisplay) "YES" else "NO",
                    csvCell(item.barcode)
                ).joinToString(",")
            )
        }
        sb.appendLine(
            listOf(
                "TOTAL",
                "",
                "${items.size} SKUs",
                items.sumOf { it.opening },
                items.sumOf { it.inward },
                items.sumOf { it.sold },
                items.sumOf { it.returned },
                items.sumOf { it.exchangedIn },
                items.sumOf { it.exchangedOut },
                items.sumOf { it.damaged },
                items.sumOf { it.available },
                items.count { it.onDisplay },
                ""
            ).joinToString(",")
        )

        sb.appendLine()
        sb.appendLine("SHEET 2: MATRIX SUMMARY")
        sb.appendLine(
            "Article Number,Color,UK 5,UK 6,UK 7,UK 8,UK 9,UK 10,UK 11,UK 12,Total Left,Total Sold"
        )
        val grouped = items.groupBy { it.articleNumber to it.color }
        for ((key, groupItems) in grouped) {
            val bySize = groupItems.associateBy { it.sizeUk }
            val sizeCols = UK_SIZES.map { uk -> bySize[uk]?.available ?: 0 }
            val totalLeft = groupItems.sumOf { it.available }
            val totalSold = groupItems.sumOf { it.sold }
            sb.appendLine(
                (listOf(csvCell(key.first), csvCell(key.second)) + sizeCols + listOf(totalLeft, totalSold))
                    .joinToString(",")
            )
        }
        return sb.toString().toByteArray(Charsets.UTF_8)
    }

    private fun buildSizeWiseSheetXml(items: List<FootwearSizeEntity>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append(
            """<cols>""" +
                """<col min="1" max="1" width="18" customWidth="1"/>""" +
                """<col min="2" max="2" width="14" customWidth="1"/>""" +
                """<col min="3" max="3" width="11" customWidth="1"/>""" +
                """<col min="4" max="12" width="13" customWidth="1"/>""" +
                """<col min="13" max="13" width="18" customWidth="1"/>""" +
                """</cols>"""
        )
        sb.append("<sheetData>")

        val headers = listOf(
            "Article Number", "Color", "Size (UK)", "Opening Stock", "Stock In (+)",
            "Sold (-)", "Returns (+)", "Repl. In (+)", "Repl. Out (-)",
            "Damaged (-)", "Closing Stock", "On Display", "EAN/UPC Barcode"
        )
        appendRow(sb, 1, headers.map { CellSpec.Text(it, style = 1) })

        items.forEachIndexed { idx, item ->
            val rowNum = idx + 2
            appendRow(
                sb,
                rowNum,
                listOf(
                    CellSpec.Text(item.articleNumber),
                    CellSpec.Text(item.color),
                    CellSpec.Text("UK ${item.sizeUk}"),
                    CellSpec.Number(item.opening),
                    CellSpec.Number(item.inward),
                    CellSpec.Number(item.sold),
                    CellSpec.Number(item.returned),
                    CellSpec.Number(item.exchangedIn),
                    CellSpec.Number(item.exchangedOut),
                    CellSpec.Number(item.damaged),
                    CellSpec.Number(item.available),
                    CellSpec.Text(if (item.onDisplay) "Yes" else "No"),
                    CellSpec.Text(item.barcode)
                )
            )
        }

        val totalRowNum = items.size + 2
        appendRow(
            sb,
            totalRowNum,
            listOf(
                CellSpec.Text("TOTAL", style = 2),
                CellSpec.Text("", style = 2),
                CellSpec.Text("${items.size} sizes", style = 2),
                CellSpec.Number(items.sumOf { it.opening }, style = 2),
                CellSpec.Number(items.sumOf { it.inward }, style = 2),
                CellSpec.Number(items.sumOf { it.sold }, style = 2),
                CellSpec.Number(items.sumOf { it.returned }, style = 2),
                CellSpec.Number(items.sumOf { it.exchangedIn }, style = 2),
                CellSpec.Number(items.sumOf { it.exchangedOut }, style = 2),
                CellSpec.Number(items.sumOf { it.damaged }, style = 2),
                CellSpec.Number(items.sumOf { it.available }, style = 2),
                CellSpec.Number(items.count { it.onDisplay }, style = 2),
                CellSpec.Text("", style = 2)
            )
        )

        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun buildMatrixSheetXml(items: List<FootwearSizeEntity>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append(
            """<cols>""" +
                """<col min="1" max="1" width="18" customWidth="1"/>""" +
                """<col min="2" max="2" width="14" customWidth="1"/>""" +
                """<col min="3" max="12" width="11" customWidth="1"/>""" +
                """</cols>"""
        )
        sb.append("<sheetData>")

        val headers = listOf(
            "Article Number", "Color",
            "UK 5", "UK 6", "UK 7", "UK 8", "UK 9", "UK 10", "UK 11", "UK 12",
            "Total Left", "Total Sold"
        )
        appendRow(sb, 1, headers.map { CellSpec.Text(it, style = 1) })

        val grouped = items.groupBy { it.articleNumber to it.color }.entries.toList()
        grouped.forEachIndexed { idx, (key, groupItems) ->
            val bySize = groupItems.associateBy { it.sizeUk }
            val sizeCells = UK_SIZES.map { uk -> CellSpec.Number(bySize[uk]?.available ?: 0) }
            val rowCells = listOf(
                CellSpec.Text(key.first),
                CellSpec.Text(key.second)
            ) + sizeCells + listOf(
                CellSpec.Number(groupItems.sumOf { it.available }),
                CellSpec.Number(groupItems.sumOf { it.sold })
            )
            appendRow(sb, idx + 2, rowCells)
        }

        val totalRowNum = grouped.size + 2
        val byUkTotals = UK_SIZES.map { uk ->
            CellSpec.Number(items.filter { it.sizeUk == uk }.sumOf { it.available }, style = 2)
        }
        appendRow(
            sb,
            totalRowNum,
            listOf(
                CellSpec.Text("TOTAL", style = 2),
                CellSpec.Text("${grouped.size} styles", style = 2)
            ) + byUkTotals + listOf(
                CellSpec.Number(items.sumOf { it.available }, style = 2),
                CellSpec.Number(items.sumOf { it.sold }, style = 2)
            )
        )

        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private sealed class CellSpec(val style: Int) {
        class Text(val value: String, style: Int = 0) : CellSpec(style)
        class Number(val value: Int, style: Int = 0) : CellSpec(style)
    }

    private fun appendRow(sb: StringBuilder, rowNum: Int, cells: List<CellSpec>) {
        sb.append("""<row r="$rowNum">""")
        cells.forEachIndexed { colIdx, cell ->
            val ref = "${colLetter(colIdx)}$rowNum"
            val sAttr = if (cell.style > 0) """ s="${cell.style}"""" else ""
            when (cell) {
                is CellSpec.Text -> {
                    sb.append("""<c r="$ref"$sAttr t="inlineStr"><is><t>${xmlEscape(cell.value)}</t></is></c>""")
                }
                is CellSpec.Number -> {
                    sb.append("""<c r="$ref"$sAttr><v>${cell.value}</v></c>""")
                }
            }
        }
        sb.append("</row>")
    }

    private fun colLetter(index: Int): String {
        var n = index
        val sb = StringBuilder()
        while (n >= 0) {
            sb.insert(0, ('A' + (n % 26)))
            n = (n / 26) - 1
        }
        return sb.toString()
    }

    private fun xmlEscape(value: String): String {
        return buildString(value.length) {
            for (ch in value) {
                when (ch) {
                    '&' -> append("&amp;")
                    '<' -> append("&lt;")
                    '>' -> append("&gt;")
                    '"' -> append("&quot;")
                    '\'' -> append("&apos;")
                    else -> if (ch >= ' ' || ch == '\t' || ch == '\n' || ch == '\r') append(ch)
                }
            }
        }
    }

    private fun csvCell(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    private fun addZipEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private const val CONTENT_TYPES_XML =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""

    private const val ROOT_RELS_XML =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private const val WORKBOOK_XML =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Size-Wise Movement" sheetId="1" r:id="rId1"/>
    <sheet name="Matrix Summary" sheetId="2" r:id="rId2"/>
  </sheets>
</workbook>"""

    private const val WORKBOOK_RELS_XML =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    private const val STYLES_XML =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
  </fonts>
  <fills count="4">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF22272E"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFFCECD6"/></patternFill></fill>
  </fills>
  <borders count="1">
    <border><left/><right/><top/><bottom/><diagonal/></border>
  </borders>
  <cellStyleXfs count="1">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
  </cellStyleXfs>
  <cellXfs count="3">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
    <xf numFmtId="0" fontId="0" fillId="3" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
  </cellXfs>
</styleSheet>"""
}
