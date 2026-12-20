package com.bobby.cadence.ui

/**
 * Search that forgives small typos. Exact substring always wins; otherwise every word of the
 * query must be close to some word of the text (edit distance 1 for 4-6 letters, 2 for longer;
 * words under 4 letters must match exactly as a prefix/substring).
 */
object FuzzySearch {
    fun matches(query: String, text: String): Boolean {
        val q = query.trim()
        if (q.isEmpty()) return true
        if (text.contains(q, ignoreCase = true)) return true
        val words = text.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return false
        return q.lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }.all { qw ->
            if (text.contains(qw, ignoreCase = true)) return@all true
            if (qw.length < 4) return@all false
            val limit = if (qw.length >= 7) 2 else 1
            words.any { w -> closeTo(qw, w, limit) || (w.length > qw.length && closeTo(qw, w.take(qw.length), limit)) }
        }
    }

    /** Damerau-style (adjacent swap counts as one) distance bounded by [limit]. */
    fun closeTo(a: String, b: String, limit: Int): Boolean {
        if (kotlin.math.abs(a.length - b.length) > limit) return false
        val d = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) d[i][0] = i
        for (j in 0..b.length) d[0][j] = j
        for (i in 1..a.length) for (j in 1..b.length) {
            val cost = if (a[i - 1] == b[j - 1]) 0 else 1
            var v = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + cost)
            if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) v = minOf(v, d[i - 2][j - 2] + 1)
            d[i][j] = v
        }
        return d[a.length][b.length] <= limit
    }
}
