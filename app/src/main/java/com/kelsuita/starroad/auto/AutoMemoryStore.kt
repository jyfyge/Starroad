package com.kelsuita.starroad.auto

import android.content.Context
import androidx.core.content.edit
import com.kelsuita.starroad.auto.vector.CategoryVectorEngine
import com.kelsuita.starroad.auto.vector.TextNormalizer
import com.kelsuita.starroad.auto.vector.VectorConfig
import com.kelsuita.starroad.data.db.CategoryVectorEntity
import com.kelsuita.starroad.data.db.StarroadDatabase
import org.json.JSONArray
import org.json.JSONObject

data class AutoMemoryRecord(
    val key: String,
    val rawText: String,
    val detailType: Int,
    val bookId: Long = 0L,
    val bigId: Long = 0L,
    val smallId: Long = 0L,
    val bigName: String = "",
    val smallName: String = "",
    val accountId: Long = 0L,
    val shopId: Long = 0L,
    val memberId: Long = 0L,
    val tagId: Long = 0L,
    val tagIds: List<Long> = emptyList(),
    val remarks: List<String> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val effectiveTagIds: List<Long>
        get() = tagIds.filter { it > 0L }.distinct().ifEmpty {
            if (tagId > 0L) listOf(tagId) else emptyList()
        }
}

/**
 * Persistent Xiaoxing-style merchant/text memory mapping for auto-accounting
 * (book / category / account / shop / member / tag / history remarks),
 * with bidirectional synchronization into [CategoryVectorEngine] so the BGE vector model
 * also generalizes from every remembered category mapping.
 */
object AutoMemoryStore {
    private const val PREFS = "starroad_auto_memory_prefs"
    private const val KEY_RECORDS = "memory_records_json"
    private const val KEY_HISTORY_REMARKS = "history_remarks_json"
    private const val MAX_RECORDS = 500
    private const val MAX_REMARKS = 30
    private val lock = Any()

    private fun prefs(ctx: Context) =
        ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun normalizeKey(rawText: String): String {
        val cleaned = TextNormalizer.clean(rawText).trim()
        val base = if (cleaned.length >= 2) cleaned else rawText.trim()
        return base.lowercase().take(64)
    }

    fun loadAll(ctx: Context): List<AutoMemoryRecord> = synchronized(lock) {
        val arr = runCatching { JSONArray(prefs(ctx).getString(KEY_RECORDS, "[]")) }.getOrDefault(JSONArray())
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val key = o.optString("key").trim()
                if (key.isEmpty()) continue
                val legacyTagId = o.optLong("tagId", 0L)
                val parsedTagIds = buildList {
                    val tArr = o.optJSONArray("tagIds")
                    if (tArr != null) {
                        for (j in 0 until tArr.length()) {
                            val tid = tArr.optLong(j, 0L)
                            if (tid > 0L) add(tid)
                        }
                    }
                    if (isEmpty() && legacyTagId > 0L) add(legacyTagId)
                }.distinct()
                val parsedRemarks = buildList {
                    val rArr = o.optJSONArray("remarks")
                    if (rArr != null) {
                        for (j in 0 until rArr.length()) {
                            val r = rArr.optString(j).trim()
                            if (r.isNotEmpty()) add(r)
                        }
                    }
                }.distinct().take(5)
                add(
                    AutoMemoryRecord(
                        key = key,
                        rawText = o.optString("rawText").ifBlank { key },
                        detailType = o.optInt("detailType", 0),
                        bookId = o.optLong("bookId", 0L),
                        bigId = o.optLong("bigId", 0L),
                        smallId = o.optLong("smallId", 0L),
                        bigName = o.optString("bigName"),
                        smallName = o.optString("smallName"),
                        accountId = o.optLong("accountId", 0L),
                        shopId = o.optLong("shopId", 0L),
                        memberId = o.optLong("memberId", 0L),
                        tagId = parsedTagIds.firstOrNull() ?: legacyTagId,
                        tagIds = parsedTagIds,
                        remarks = parsedRemarks,
                        updatedAt = o.optLong("updatedAt", 0L),
                    ),
                )
            }
        }
    }

    fun find(ctx: Context, rawText: String, detailType: Int, bookId: Long? = null): AutoMemoryRecord? {
        val key = normalizeKey(rawText)
        if (key.length < 2) return null
        val all = loadAll(ctx)
        if (bookId != null && bookId > 0L) {
            all.firstOrNull { it.key == key && it.detailType == detailType && it.bookId == bookId }?.let { return it }
        }
        return all.firstOrNull { it.key == key && it.detailType == detailType }
    }

    /** Returns up to 5 recent remarks previously entered for this merchant, followed by global remarks. */
    fun loadMerchantRemarks(ctx: Context, merchantText: String): List<String> {
        val key = normalizeKey(merchantText)
        val merchantHistory = if (key.length >= 2) {
            loadAll(ctx)
                .filter { it.key == key }
                .flatMap { it.remarks }
                .distinct()
                .take(5)
        } else {
            emptyList()
        }
        return (merchantHistory + loadHistoryRemarks(ctx)).distinct().take(12)
    }

    /**
     * Records user-confirmed auto-accounting selections into memory and feeds the category mapping
     * into [CategoryVectorEngine] (with strong manual-fix weight when the user changed category)
     * so unseen but semantically similar merchants also benefit.
     */
    suspend fun recordAndSyncVector(
        ctx: Context,
        database: StarroadDatabase,
        rawText: String,
        detailType: Int,
        bookId: Long,
        bigId: Long,
        smallId: Long,
        bigName: String,
        smallName: String,
        accountId: Long,
        shopId: Long,
        memberId: Long,
        tagId: Long = 0L,
        tagIds: List<Long> = emptyList(),
        excludedChannelTagId: Long = 0L,
        merchantKeyText: String = rawText,
        userChangedCategory: Boolean,
        detailId: Long = 0L,
    ) {
        val cleanTagIds = tagIds.ifEmpty { if (tagId > 0L) listOf(tagId) else emptyList() }
            .filter { it > 0L && it != excludedChannelTagId }
            .distinct()
        val key = normalizeKey(merchantKeyText.ifBlank { rawText })
        val trimmedRemark = rawText.trim().take(64)
        if (key.length >= 2) {
            synchronized(lock) {
                val all = loadAll(ctx)
                val prev = all.firstOrNull { it.key == key && it.detailType == detailType && it.bookId == bookId }
                    ?: all.firstOrNull { it.key == key && it.detailType == detailType }
                val nextRemarks = buildList {
                    if (trimmedRemark.length >= 2) add(trimmedRemark)
                    prev?.remarks?.forEach { if (it != trimmedRemark) add(it) }
                }.take(5)
                val list = all
                    .filterNot { it.key == key && it.detailType == detailType && (it.bookId == bookId || it.bookId == 0L) }
                    .toMutableList()
                list.add(
                    0,
                    AutoMemoryRecord(
                        key = key,
                        rawText = merchantKeyText.ifBlank { rawText }.trim().take(128),
                        detailType = detailType,
                        bookId = bookId,
                        bigId = bigId,
                        smallId = smallId,
                        bigName = bigName,
                        smallName = smallName,
                        accountId = accountId,
                        shopId = shopId,
                        memberId = memberId,
                        tagId = cleanTagIds.firstOrNull() ?: 0L,
                        tagIds = cleanTagIds,
                        remarks = nextRemarks,
                        updatedAt = System.currentTimeMillis(),
                    ),
                )
                saveAllLocked(ctx, list.take(MAX_RECORDS))
            }
        }
        if (rawText.isNotBlank()) {
            recordHistoryRemark(ctx, rawText)
        }
        if (detailType in 0..1 && bigName.isNotBlank() && rawText.isNotBlank()) {
            CategoryVectorEngine.learnSample(
                context = ctx,
                database = database,
                rawText = rawText,
                detailType = detailType,
                bigName = bigName,
                smallName = smallName,
                source = if (userChangedCategory) {
                    CategoryVectorEntity.SOURCE_MANUAL_FIX
                } else {
                    CategoryVectorEntity.SOURCE_A11Y_WEAK
                },
                detailId = detailId,
            )
        }
    }

    suspend fun removeAndSyncVector(
        ctx: Context,
        database: StarroadDatabase,
        key: String,
        detailType: Int,
    ) {
        val removed = synchronized(lock) {
            val all = loadAll(ctx)
            val target = all.firstOrNull { it.key == key && it.detailType == detailType }
            saveAllLocked(ctx, all.filterNot { it.key == key && it.detailType == detailType })
            target
        }
        if (removed != null && detailType in 0..1) {
            val core = TextNormalizer.clean(removed.rawText)
            if (TextNormalizer.isUsable(core)) {
                val hash = TextNormalizer.sha1(core)
                runCatching {
                    database.categoryVectorDao().deleteByHashAndType(
                        hash = hash,
                        type = detailType,
                        modelVersion = VectorConfig.MODEL_VERSION,
                    )
                }
            }
        }
    }

    fun clearAll(ctx: Context) = synchronized(lock) {
        prefs(ctx).edit { remove(KEY_RECORDS) }
    }

    fun loadHistoryRemarks(ctx: Context): List<String> = synchronized(lock) {
        val arr = runCatching { JSONArray(prefs(ctx).getString(KEY_HISTORY_REMARKS, "[]")) }.getOrDefault(JSONArray())
        buildList {
            for (i in 0 until arr.length()) {
                val s = arr.optString(i).trim()
                if (s.isNotEmpty()) add(s)
            }
        }
    }

    fun recordHistoryRemark(ctx: Context, remark: String) {
        val clean = remark.trim()
        if (clean.length < 2) return
        synchronized(lock) {
            val list = loadHistoryRemarks(ctx).filterNot { it == clean }.toMutableList()
            list.add(0, clean.take(64))
            val arr = JSONArray()
            list.take(MAX_REMARKS).forEach { arr.put(it) }
            prefs(ctx).edit { putString(KEY_HISTORY_REMARKS, arr.toString()) }
        }
    }

    private fun saveAllLocked(ctx: Context, list: List<AutoMemoryRecord>) {
        val arr = JSONArray()
        for (r in list) {
            arr.put(
                JSONObject().apply {
                    put("key", r.key)
                    put("rawText", r.rawText)
                    put("detailType", r.detailType)
                    put("bookId", r.bookId)
                    put("bigId", r.bigId)
                    put("smallId", r.smallId)
                    put("bigName", r.bigName)
                    put("smallName", r.smallName)
                    put("accountId", r.accountId)
                    put("shopId", r.shopId)
                    put("memberId", r.memberId)
                    val effTags = r.effectiveTagIds
                    put("tagId", effTags.firstOrNull() ?: 0L)
                    put("tagIds", JSONArray().apply { effTags.forEach { put(it) } })
                    put("remarks", JSONArray().apply { r.remarks.forEach { put(it) } })
                    put("updatedAt", r.updatedAt)
                },
            )
        }
        prefs(ctx).edit { putString(KEY_RECORDS, arr.toString()) }
    }
}
