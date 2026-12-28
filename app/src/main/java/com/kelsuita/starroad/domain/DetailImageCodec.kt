package com.kelsuita.starroad.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** Parses / encodes detail image references. Supports Starroad comma lists and Xiaoxing JSON. */
object DetailImageCodec {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun parse(raw: String?): List<String> {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return emptyList()
        val out = ArrayList<String>()
        if (text.startsWith("{") || text.startsWith("[")) {
            val parsed = runCatching {
                val arr = when (val root = json.parseToJsonElement(text)) {
                    is JsonArray -> root
                    is JsonObject -> (root["s"] ?: root["images"]) as? JsonArray
                    else -> null
                } ?: return@runCatching emptyList()
                arr.mapNotNull { el ->
                    (el as? JsonPrimitive)?.content?.trim()?.takeIf { it.isNotEmpty() }
                }
            }.getOrDefault(emptyList())
            out += parsed
        }
        if (out.isEmpty()) {
            out += text.split(",", "|", "\n")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        }
        return out.distinct()
    }

    fun encode(paths: List<String>): String = paths.filter { it.isNotBlank() }.joinToString(",")
}
