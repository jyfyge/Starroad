package com.kelsuita.starroad.sync.bill

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element
import org.w3c.dom.Node

/**
 * Minimal pure-Kotlin `.xlsx` reader/writer (OOXML zip + XML) without third-party dependencies.
 * Supports reading shared strings, inline strings, cached formula values, column gaps, and
 * Excel serial dates via built-in/custom number formats.
 */
object XlsxReader {
    fun readFirstSheetRows(bytes: ByteArray): List<List<String>> {
        val entries = readZip(bytes)
        val workbookBytes = entries["xl/workbook.xml"] ?: return emptyList()
        val relsBytes = entries["xl/_rels/workbook.xml.rels"]
        val sheetPath = resolveFirstSheetPath(workbookBytes, relsBytes) ?: return emptyList()
        val sheetBytes = entries[sheetPath] ?: return emptyList()
        val sharedStrings = entries["xl/sharedStrings.xml"]?.let(::parseSharedStrings).orEmpty()
        val dateStyleIndexes = entries["xl/styles.xml"]?.let(::parseDateStyleIndexes).orEmpty()
        return parseSheet(sheetBytes, sharedStrings, dateStyleIndexes)
    }

    fun rowsToCsv(rows: List<List<String>>): String = buildString {
        rows.forEach { row ->
            row.joinTo(this, separator = ",") { cell -> csvCell(cell) }
            append('\n')
        }
    }

    private fun csvCell(value: String): String {
        val needsQuote = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        if (!needsQuote) return value
        return "\"" + value.replace("\"", "\"\"") + "\""
    }

    private const val MAX_ZIP_ENTRIES = 256
    private const val MAX_ENTRY_BYTES = 20L * 1024L * 1024L
    private const val MAX_ZIP_TOTAL_BYTES = 50L * 1024L * 1024L
    private const val MAX_COLS = 100

    private fun readZip(bytes: ByteArray): Map<String, ByteArray> {
        val map = LinkedHashMap<String, ByteArray>()
        var entryCount = 0
        var totalBytes = 0L
        val buffer = ByteArray(8192)
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                entryCount++
                if (entryCount > MAX_ZIP_ENTRIES) {
                    zis.closeEntry()
                    break
                }
                val name = entry.name.removePrefix("/")
                val needed = !entry.isDirectory && isNeededZipEntry(name)
                if (needed) {
                    val out = ByteArrayOutputStream()
                    var entryBytes = 0L
                    var exceeded = false
                    while (true) {
                        val read = zis.read(buffer)
                        if (read <= 0) break
                        entryBytes += read
                        totalBytes += read
                        if (entryBytes > MAX_ENTRY_BYTES || totalBytes > MAX_ZIP_TOTAL_BYTES) {
                            exceeded = true
                            break
                        }
                        out.write(buffer, 0, read)
                    }
                    if (!exceeded) {
                        map[name] = out.toByteArray()
                    }
                }
                zis.closeEntry()
                if (totalBytes > MAX_ZIP_TOTAL_BYTES) break
            }
        }
        return map
    }

    private fun isNeededZipEntry(name: String): Boolean {
        if (name == "xl/workbook.xml" ||
            name == "xl/_rels/workbook.xml.rels" ||
            name == "xl/sharedStrings.xml" ||
            name == "xl/styles.xml"
        ) return true
        return name.startsWith("xl/worksheets/") && name.endsWith(".xml")
    }

    private fun containsForbiddenXmlDeclaration(bytes: ByteArray): Boolean {
        val headLen = minOf(bytes.size, 64 * 1024)
        val text = String(bytes, 0, headLen, Charsets.UTF_8)
        return text.contains("<!DOCTYPE", ignoreCase = true) ||
            text.contains("<!ENTITY", ignoreCase = true)
    }

    private fun parseXml(bytes: ByteArray): Element? = runCatching {
        if (containsForbiddenXmlDeclaration(bytes)) return@runCatching null
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = false
            runCatching { isXIncludeAware = false }
            runCatching { isExpandEntityReferences = false }
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
            runCatching { setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false) }
        }
        factory.newDocumentBuilder().parse(ByteArrayInputStream(bytes)).documentElement
    }.getOrNull()

    private fun resolveFirstSheetPath(workbook: ByteArray, rels: ByteArray?): String? {
        val wbRoot = parseXml(workbook) ?: return null
        val sheets = wbRoot.getElementsByTagName("sheet")
        val firstSheet = (0 until sheets.length).map { sheets.item(it) as? Element }.firstOrNull() ?: return null
        val rid = firstSheet.getAttribute("r:id").ifBlank {
            firstSheet.getAttribute("id").ifBlank { "rId1" }
        }
        val targets = HashMap<String, String>()
        rels?.let { relBytes ->
            val relRoot = parseXml(relBytes)
            if (relRoot != null) {
                val nodes = relRoot.getElementsByTagName("Relationship")
                for (i in 0 until nodes.length) {
                    val el = nodes.item(i) as? Element ?: continue
                    val id = el.getAttribute("Id")
                    val target = el.getAttribute("Target")
                    if (id.isNotBlank() && target.isNotBlank()) targets[id] = target
                }
            }
        }
        val rawTarget = targets[rid] ?: "worksheets/sheet1.xml"
        return when {
            rawTarget.startsWith("/") -> rawTarget.removePrefix("/")
            rawTarget.startsWith("xl/") -> rawTarget
            else -> "xl/" + rawTarget.removePrefix("./")
        }
    }

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val root = parseXml(bytes) ?: return emptyList()
        val sis = root.getElementsByTagName("si")
        val out = ArrayList<String>(sis.length)
        for (i in 0 until sis.length) {
            val si = sis.item(i) as? Element ?: continue
            out += collectText(si)
        }
        return out
    }

    private fun collectText(element: Element): String {
        val sb = StringBuilder()
        val texts = element.getElementsByTagName("t")
        if (texts.length > 0) {
            for (i in 0 until texts.length) {
                sb.append(texts.item(i).textContent ?: "")
            }
            return sb.toString()
        }
        appendNodeText(element, sb)
        return sb.toString()
    }

    private fun appendNodeText(node: Node, sb: StringBuilder) {
        var child = node.firstChild
        while (child != null) {
            if (child.nodeType == Node.TEXT_NODE) {
                sb.append(child.nodeValue ?: "")
            } else {
                appendNodeText(child, sb)
            }
            child = child.nextSibling
        }
    }

    private fun parseDateStyleIndexes(bytes: ByteArray): Set<Int> {
        val root = parseXml(bytes) ?: return emptySet()
        val customDateIds = HashSet<Int>()
        val numFmts = root.getElementsByTagName("numFmt")
        for (i in 0 until numFmts.length) {
            val el = numFmts.item(i) as? Element ?: continue
            val id = el.getAttribute("numFmtId").toIntOrNull() ?: continue
            val code = el.getAttribute("formatCode")
            if (isDateFormatCode(code)) customDateIds += id
        }
        val dateStyles = HashSet<Int>()
        val cellXfs = root.getElementsByTagName("cellXfs")
        if (cellXfs.length > 0) {
            val xfs = (cellXfs.item(0) as? Element)?.getElementsByTagName("xf")
            if (xfs != null) {
                for (i in 0 until xfs.length) {
                    val xf = xfs.item(i) as? Element ?: continue
                    val fmtId = xf.getAttribute("numFmtId").toIntOrNull() ?: 0
                    if (fmtId in BUILTIN_DATE_FORMATS || fmtId in customDateIds) {
                        dateStyles += i
                    }
                }
            }
        }
        return dateStyles
    }

    private fun isDateFormatCode(code: String): Boolean {
        if (code.isBlank()) return false
        val cleaned = code
            .replace(Regex("\"[^\"]*\""), "")
            .replace(Regex("\\[[^]]*]"), "")
            .replace(Regex("\\\\.", RegexOption.DOT_MATCHES_ALL), "")
            .lowercase()
        if (cleaned.contains("general") || cleaned.contains("0.00")) return false
        return cleaned.any { it == 'y' || it == 'd' || it == 'h' || it == 's' } ||
            (cleaned.contains('m') && !cleaned.contains('0'))
    }

    private fun parseSheet(bytes: ByteArray, sharedStrings: List<String>, dateStyles: Set<Int>): List<List<String>> {
        val root = parseXml(bytes) ?: return emptyList()
        val sheetData = root.getElementsByTagName("sheetData")
        if (sheetData.length == 0) return emptyList()
        val rows = (sheetData.item(0) as? Element)?.getElementsByTagName("row") ?: return emptyList()
        val result = mutableListOf<List<String>>()
        var maxCols = 0
        val rawRows = mutableListOf<List<String>>()
        for (i in 0 until rows.length) {
            val row = rows.item(i) as? Element ?: continue
            val cells = row.getElementsByTagName("c")
            val values = mutableListOf<String>()
            var cursor = 0
            for (j in 0 until cells.length) {
                val cell = cells.item(j) as? Element ?: continue
                val ref = cell.getAttribute("r")
                val colIndex = columnIndexFromRef(ref) ?: cursor
                if (colIndex !in 0 until MAX_COLS) {
                    cursor = (colIndex + 1).coerceAtMost(MAX_COLS)
                    continue
                }
                while (values.size <= colIndex) values += ""
                values[colIndex] = cellValue(cell, sharedStrings, dateStyles)
                cursor = colIndex + 1
            }
            while (values.isNotEmpty() && values.last().isEmpty()) values.removeAt(values.lastIndex)
            if (values.size > maxCols) maxCols = values.size
            rawRows += values
        }
        for (r in rawRows) {
            if (r.size < maxCols) result += r + List(maxCols - r.size) { "" } else result += r
        }
        while (result.isNotEmpty() && result.last().all { it.isBlank() }) result.removeAt(result.lastIndex)
        return result
    }

    private fun cellValue(cell: Element, sharedStrings: List<String>, dateStyles: Set<Int>): String {
        val type = cell.getAttribute("t")
        return when (type) {
            "inlineStr" -> {
                val isNodes = cell.getElementsByTagName("is")
                if (isNodes.length > 0) collectText(isNodes.item(0) as Element) else cell.textContent.orEmpty()
            }
            "s" -> {
                val idx = firstChildText(cell, "v")?.trim()?.toIntOrNull()
                sharedStrings.getOrNull(idx ?: -1).orEmpty()
            }
            "b" -> if (firstChildText(cell, "v")?.trim() == "1") "TRUE" else "FALSE"
            "str", "e" -> firstChildText(cell, "v").orEmpty()
            else -> {
                val raw = firstChildText(cell, "v").orEmpty()
                if (raw.isBlank()) return ""
                val style = cell.getAttribute("s").toIntOrNull() ?: -1
                if (style in dateStyles) {
                    val serial = raw.toDoubleOrNull()
                    if (serial != null) formatSerialDate(serial) else raw
                } else {
                    raw
                }
            }
        }
    }

    private fun firstChildText(cell: Element, tag: String): String? {
        val nodes = cell.getElementsByTagName(tag)
        if (nodes.length == 0) return null
        return nodes.item(0).textContent
    }

    private fun columnIndexFromRef(ref: String): Int? {
        if (ref.isBlank()) return null
        var col = 0
        var hasLetter = false
        for (ch in ref) {
            if (ch in 'A'..'Z' || ch in 'a'..'z') {
                hasLetter = true
                col = col * 26 + (ch.uppercaseChar() - 'A' + 1)
            } else {
                break
            }
        }
        return if (hasLetter) col - 1 else null
    }

    private fun formatSerialDate(serial: Double): String {
        if (!serial.isFinite() || serial <= 0.0) return serial.toString()
        val wholeDays = serial.toLong()
        val fraction = serial - wholeDays
        val epoch = LocalDate.of(1899, 12, 30).atStartOfDay()
        val dateTime = epoch.plusDays(wholeDays)
        val seconds = ((fraction * 86400.0) + 0.5).toLong()
        val dt = dateTime.plusSeconds(seconds)
        return if (seconds == 0L) {
            dt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
        } else {
            dt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
        }
    }

    private val BUILTIN_DATE_FORMATS = (14..22).toSet() + (45..47).toSet()
}
