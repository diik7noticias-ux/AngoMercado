package com.example.util

import java.text.Normalizer
import java.util.Locale

/**
 * Utilitários de pesquisa tolerantes a acentos (ex.: "Joao" encontra "João")
 * e pesquisa por múltiplas palavras (ex.: "Joao Luanda").
 */
object SearchMatchingUtils {

    private val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val MULTI_SPACE_REGEX = Regex("\\s+")

    fun normalizeForSearch(raw: String): String {
        if (raw.isBlank()) return ""
        val decomposed = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
        return DIACRITICS_REGEX
            .replace(decomposed, "")
            .lowercase(Locale.ROOT)
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
    }

    fun tokenizeQuery(query: String): List<String> {
        val norm = normalizeForSearch(query)
        if (norm.isBlank()) return emptyList()
        return norm.split(" ").filter { it.isNotBlank() }
    }

    fun matchesQueryTokens(query: String, vararg fields: String): Boolean {
        val tokens = tokenizeQuery(query)
        if (tokens.isEmpty()) return true
        val normalizedFields = fields.map { normalizeForSearch(it) }.filter { it.isNotBlank() }
        if (normalizedFields.isEmpty()) return false
        return tokens.all { token ->
            normalizedFields.any { field -> field.contains(token) }
        }
    }

    fun matchesRegion(filterValue: String, vararg fields: String): Boolean {
        val normFilter = normalizeForSearch(filterValue)
        if (normFilter.isBlank()) return true
        return fields.any { field ->
            normalizeForSearch(field).contains(normFilter)
        }
    }

    fun equalsNormalized(a: String, b: String): Boolean {
        return normalizeForSearch(a) == normalizeForSearch(b)
    }

    /**
     * Encontra intervalos de destaque no texto original mesmo quando a pesquisa não tem acentos.
     */
    fun findHighlightRanges(text: String, query: String): List<IntRange> {
        val cleanQ = normalizeForSearch(query)
        if (cleanQ.isBlank() || text.isBlank()) return emptyList()

        val tokens = if (cleanQ.length == 1) listOf(cleanQ) else tokenizeQuery(cleanQ)
        if (tokens.isEmpty()) return emptyList()

        // Mapeia cada caractere normalizado de volta ao índice do caractere original em `text`.
        val normBuilder = StringBuilder(text.length)
        val indexMap = ArrayList<Int>(text.length)
        for (i in text.indices) {
            val chStr = text[i].toString()
            val decomposed = Normalizer.normalize(chStr, Normalizer.Form.NFD)
            val stripped = DIACRITICS_REGEX.replace(decomposed, "").lowercase(Locale.ROOT)
            for (c in stripped) {
                normBuilder.append(c)
                indexMap.add(i)
            }
        }
        val normalizedText = normBuilder.toString()
        if (normalizedText.isEmpty()) return emptyList()

        val ranges = mutableListOf<IntRange>()
        tokens.forEach { token ->
            var start = 0
            while (start < normalizedText.length) {
                val idx = normalizedText.indexOf(token, start)
                if (idx == -1) break
                val origStart = indexMap[idx]
                val origEnd = indexMap[(idx + token.length - 1).coerceAtMost(indexMap.lastIndex)]
                ranges.add(origStart..origEnd)
                start = idx + token.length
            }
        }
        if (ranges.isEmpty()) return emptyList()

        ranges.sortBy { it.first }
        val merged = mutableListOf<IntRange>()
        for (r in ranges) {
            if (merged.isEmpty()) {
                merged.add(r)
            } else {
                val last = merged.last()
                if (r.first <= last.last + 1) {
                    merged[merged.lastIndex] = last.first..maxOf(last.last, r.last)
                } else {
                    merged.add(r)
                }
            }
        }
        return merged
    }
}
