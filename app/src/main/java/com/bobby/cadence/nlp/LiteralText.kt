package com.bobby.cadence.nlp

/**
 * A slash in quick add keeps what follows exactly as typed: "/today call mom" stays "today call mom", and
 * "buy groceries /9:30 pm" keeps "9:30 pm" in the title instead of making it a time. What comes before the slash is read as usual.
 */
object LiteralText {
    /**
     * Where the marker slash is, or -1. It only counts at the start or after a space, with text right behind it,
     * so "1/2", "and/or", "a / b" and "https://..." are left alone.
     */
    fun marker(text: String): Int {
        for (i in text.indices) {
            if (text[i] != '/') continue
            val before = i == 0 || text[i - 1].isWhitespace()
            val next = text.getOrNull(i + 1)
            if (before && next != null && !next.isWhitespace() && next != '/') return i
        }
        return -1
    }

    /** The title: what was read, then the text kept as typed. */
    fun join(title: String, literal: String): String =
        listOf(title.trim(), literal.trim()).filter { it.isNotEmpty() }.joinToString(" ")
}
