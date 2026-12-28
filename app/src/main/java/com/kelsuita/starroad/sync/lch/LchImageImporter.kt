package com.kelsuita.starroad.sync.lch

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.room.withTransaction
import com.kelsuita.starroad.data.db.StarroadDatabase
import com.kelsuita.starroad.domain.DetailImageCodec
import java.io.ByteArrayInputStream
import java.io.File
import java.util.zip.ZipInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LchImageImportResult(
    val copiedFiles: Int,
    val updatedDetails: Int,
    val updatedIcons: Int,
    val missingFiles: Int,
)

private data class SourceImage(
    val name: String,
    val open: () -> ByteArray?,
)

/** Imports user's Xiaoxing custom images (bill photos / icons) from a zip or SAF folder tree. */
object LchImageImporter {
    private val IMAGE_EXTS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")
    private const val MAX_FILE_BYTES = 30 * 1024 * 1024

    suspend fun importFromZip(
        context: Context,
        database: StarroadDatabase,
        zipBytes: ByteArray,
    ): LchImageImportResult = withContext(Dispatchers.IO) {
        val entries = HashMap<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                if (!entry.isDirectory && isImageName(entry.name)) {
                    entries[entry.name] = zis.readBytes()
                }
                zis.closeEntry()
            }
        }
        val sources = entries.map { (name, bytes) -> SourceImage(name) { bytes } }
        importSources(context, database, sources)
    }

    suspend fun importFromTree(
        context: Context,
        database: StarroadDatabase,
        treeUri: Uri,
    ): LchImageImportResult = withContext(Dispatchers.IO) {
        val sources = mutableListOf<SourceImage>()
        val resolver = context.contentResolver

        fun walk(parentDocumentId: String, depth: Int) {
            if (depth > 12) return
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocumentId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
            )
            resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                while (cursor.moveToNext()) {
                    val docId = cursor.getString(0) ?: continue
                    val name = cursor.getString(1) ?: continue
                    val mime = cursor.getString(2).orEmpty()
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        walk(docId, depth + 1)
                    } else if (isImageName(name)) {
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        sources += SourceImage(name) {
                            runCatching {
                                resolver.openInputStream(docUri)?.use { it.readBytes() }
                            }.getOrNull()
                        }
                    }
                }
            }
        }

        val rootDocId = runCatching {
            DocumentsContract.getTreeDocumentId(treeUri)
        }.getOrNull()
        if (rootDocId != null) walk(rootDocId, 0)
        importSources(context, database, sources)
    }

    private suspend fun importSources(
        context: Context,
        database: StarroadDatabase,
        sources: List<SourceImage>,
    ): LchImageImportResult {
        val byName = LinkedHashMap<String, SourceImage>()
        for (s in sources) {
            val base = sanitizeFileName(basename(s.name))
            if (base.isNotEmpty()) byName.putIfAbsent(base.lowercase(), s)
        }
        var copied = 0
        var updatedDetails = 0
        var updatedIcons = 0
        var missing = 0
        val cachedCopied = HashMap<String, String?>()

        fun copyTo(dirName: String, token: String): String? {
            val base = sanitizeFileName(basename(token))
            if (base.isEmpty()) return null
            val cacheKey = "$dirName/${base.lowercase()}"
            if (cachedCopied.containsKey(cacheKey)) return cachedCopied[cacheKey]
            val src = byName[base.lowercase()]
            if (src == null) {
                cachedCopied[cacheKey] = null
                return null
            }
            val dir = File(context.filesDir, dirName).apply { mkdirs() }
            val outFile = File(dir, base)
            if (!outFile.isFile || outFile.length() <= 0L) {
                val bytes = src.open()
                if (bytes == null || bytes.isEmpty() || bytes.size > MAX_FILE_BYTES) {
                    cachedCopied[cacheKey] = null
                    return null
                }
                outFile.writeBytes(bytes)
                copied++
            }
            val rel = "$dirName/$base"
            cachedCopied[cacheKey] = rel
            return rel
        }

        database.withTransaction {
            for (d in database.detailDao().getAllActive()) {
                val tokens = DetailImageCodec.parse(d.img)
                if (tokens.isEmpty()) continue
                val mapped = ArrayList<String>()
                var anyMissing = false
                for (t in tokens) {
                    val rel = copyTo("bill_images", t)
                    if (rel != null) mapped += rel else {
                        anyMissing = true
                        missing++
                    }
                }
                if (mapped.isNotEmpty()) {
                    val encoded = DetailImageCodec.encode(mapped)
                    if (d.img != encoded) {
                        database.detailDao().updateDetail(d.copy(img = encoded))
                        updatedDetails++
                    }
                } else if (anyMissing) {
                    // Keep legacy value untouched if nothing could be matched yet.
                }
            }

            for (acc in database.accountDao().getAllAccounts()) {
                val icon = acc.icon?.trim().orEmpty()
                if (!isImageName(icon)) continue
                val rel = copyTo("account_icons", icon) ?: continue
                if (acc.icon != rel) {
                    database.accountDao().updateAccount(acc.copy(icon = rel))
                    updatedIcons++
                }
            }
            for (m in database.memberDao().getAll()) {
                val icon = m.icon?.trim().orEmpty()
                if (!isImageName(icon)) continue
                val rel = copyTo("member_avatars", icon) ?: continue
                if (m.icon != rel) {
                    database.memberDao().updateMember(m.copy(icon = rel))
                    updatedIcons++
                }
            }
            for (shop in database.shopDao().getAll()) {
                val icon = shop.icon?.trim().orEmpty()
                if (!isImageName(icon)) continue
                val rel = copyTo("shop_icons", icon) ?: continue
                if (shop.icon != rel) {
                    database.shopDao().updateShop(shop.copy(icon = rel))
                    updatedIcons++
                }
            }
            for (big in database.categoryDao().getAllBig()) {
                val icon = big.icon?.trim().orEmpty()
                if (!isImageName(icon)) continue
                val rel = copyTo("category_icons", icon) ?: continue
                if (big.icon != rel) {
                    database.categoryDao().updateBig(big.copy(icon = rel))
                    updatedIcons++
                }
            }
            for (small in database.categoryDao().getAllSmall()) {
                val icon = small.icon?.trim().orEmpty()
                if (!isImageName(icon)) continue
                val rel = copyTo("category_icons", icon) ?: continue
                if (small.icon != rel) {
                    database.categoryDao().updateSmall(small.copy(icon = rel))
                    updatedIcons++
                }
            }
        }
        return LchImageImportResult(
            copiedFiles = copied,
            updatedDetails = updatedDetails,
            updatedIcons = updatedIcons,
            missingFiles = missing,
        )
    }

    private fun basename(path: String): String {
        val clean = path.trim().substringBefore('?').substringBefore('#')
        return clean.substringAfterLast('/').substringAfterLast('\\')
    }

    private fun sanitizeFileName(name: String): String {
        val base = name.trim()
        if (base.isEmpty() || base == "." || base == "..") return ""
        return base.replace(Regex("[\\\\/:*?\"<>|\\x00-\\x1F]"), "_")
    }

    private fun isImageName(raw: String): Boolean {
        val ext = raw.substringAfterLast('.', "").lowercase()
        return ext in IMAGE_EXTS
    }
}
