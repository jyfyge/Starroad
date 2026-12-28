package com.kelsuita.starroad.domain

import java.math.BigDecimal
import java.math.RoundingMode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.util.concurrent.ConcurrentHashMap

/**
 * Unified parser/encoder for `DetailEntity.memberAmount`.
 *
 * Supported encodings:
 * - Xiaoxing/Starroad JSON: `{"data":[{"memberId":1,"amount":12.34}]}` or a bare array.
 * - Legacy single-member string: `"1:12.34"` or `"1"`.
 *
 * All member-id matching is exact (never substring based), so member `1` never matches `12`.
 */
object MemberSplitCodec {
    private val json = Json { ignoreUnknownKeys = true }
    private val jsonCache = ConcurrentHashMap<String, List<Entry>>()

    data class Entry(
        val memberId: Long,
        val amountYuan: BigDecimal,
    )

    fun parseEntries(raw: String?): List<Entry> {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return emptyList()
        if (text.startsWith("{") || text.startsWith("[")) {
            jsonCache[text]?.let { return it }
            val parsed = runCatching {
                val arr = when (val root = json.parseToJsonElement(text)) {
                    is JsonArray -> root
                    is JsonObject -> root["data"] as? JsonArray
                    else -> null
                } ?: return@runCatching emptyList()
                arr.mapNotNull { el ->
                    val obj = el as? JsonObject ?: return@mapNotNull null
                    val mid = (obj["memberId"] as? JsonPrimitive)?.longOrNull?.takeIf { it > 0L }
                        ?: return@mapNotNull null
                    val rawAmount = (obj["amount"] as? JsonPrimitive)?.content ?: "0"
                    val amount = runCatching { BigDecimal(rawAmount.trim()) }
                        .getOrElse { BigDecimal.ZERO }
                    Entry(mid, amount)
                }
            }.getOrDefault(emptyList())
            if (jsonCache.size > 256) jsonCache.clear()
            jsonCache[text] = parsed
            return parsed
        }
        val idPart = text.substringBefore(":").trim().toLongOrNull()?.takeIf { it > 0L }
            ?: return emptyList()
        val amount = if (text.contains(":")) {
            runCatching { BigDecimal(text.substringAfter(":").trim()) }.getOrElse { BigDecimal.ZERO }
        } else {
            BigDecimal.ZERO
        }
        return listOf(Entry(idPart, amount))
    }

    /** Returns `(memberId, cents)` pairs, preserving order and ignoring non-positive ids. */
    fun parseCents(raw: String?): List<Pair<Long, Long>> =
        parseEntries(raw).map { it.memberId to yuanToCentsExact(it.amountYuan) }

    fun memberIds(raw: String?): Set<Long> = parseEntries(raw).mapTo(LinkedHashSet()) { it.memberId }

    fun encodesMultipleMembers(raw: String?): Boolean =
        parseEntries(raw).map { it.memberId }.distinct().size > 1

    fun containsMember(raw: String?, memberId: Long): Boolean =
        memberId > 0L && parseEntries(raw).any { it.memberId == memberId }

    fun encodeEntries(entries: List<Entry>): String? {
        if (entries.isEmpty()) return null
        val items = entries.joinToString(",") { e ->
            val yuan = e.amountYuan.setScale(2, RoundingMode.HALF_UP).toPlainString()
            """{"memberId":${e.memberId},"amount":$yuan}"""
        }
        return """{"data":[$items]}"""
    }

    fun encodeSingle(memberId: Long, amountCents: Long): String? {
        if (memberId <= 0L) return null
        val yuan = BigDecimal.valueOf(kotlin.math.abs(amountCents))
            .movePointLeft(2)
            .setScale(2, RoundingMode.HALF_UP)
            .toPlainString()
        return """{"data":[{"memberId":$memberId,"amount":$yuan}]}"""
    }

    fun encodeMulti(splits: List<Pair<Long, Long>>): String? {
        val cleaned = splits.filter { it.first > 0L }
        if (cleaned.isEmpty()) return null
        return encodeEntries(
            cleaned.map { (id, cents) ->
                Entry(
                    memberId = id,
                    amountYuan = BigDecimal.valueOf(kotlin.math.abs(cents)).movePointLeft(2),
                )
            },
        )
    }

    /**
     * Remaps member ids using [idMap] (unmapped members are dropped, matching Xiaoxing).
     * [centsTransform] can optionally convert each member amount (e.g. book currency change).
     * Legacy `"id:amount"` strings stay in that shape when possible.
     */
    fun remap(
        raw: String?,
        idMap: Map<Long, Long>,
        centsTransform: (Long) -> Long = { it },
    ): String? {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return null
        val legacySingle = !text.startsWith("{") && !text.startsWith("[")
        val entries = parseEntries(text)
        if (entries.isEmpty()) return null
        val merged = LinkedHashMap<Long, BigDecimal>()
        for (entry in entries) {
            val newId = idMap[entry.memberId] ?: continue
            val oldCents = yuanToCentsExact(entry.amountYuan)
            val newCents = centsTransform(oldCents)
            val newYuan = BigDecimal.valueOf(newCents).movePointLeft(2)
            merged[newId] = (merged[newId] ?: BigDecimal.ZERO) + newYuan
        }
        if (merged.isEmpty()) return null
        if (legacySingle && merged.size == 1) {
            val (id, amt) = merged.entries.first()
            val plain = amt.setScale(2, RoundingMode.HALF_UP).toPlainString()
            return if (text.contains(":")) "$id:$plain" else id.toString()
        }
        return encodeEntries(merged.map { Entry(it.key, it.value) })
    }

    private fun yuanToCentsExact(yuan: BigDecimal): Long =
        yuan.movePointRight(2).setScale(0, RoundingMode.HALF_UP).toLong()
}
