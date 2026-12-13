package com.bobby.cadence

import com.bobby.cadence.nlp.LiteralText
import org.junit.Assert.assertEquals
import org.junit.Test

class LiteralTextTest {
    @Test fun slashAtStartCounts() = assertEquals(0, LiteralText.marker("/today call mom"))

    @Test fun slashAfterSpaceCounts() = assertEquals(14, LiteralText.marker("buy groceries /9:30 pm"))

    @Test fun noSlashMeansNoMarker() = assertEquals(-1, LiteralText.marker("buy groceries tomorrow"))

    @Test fun slashInsideWordsAndNumbersIsLeftAlone() {
        assertEquals(-1, LiteralText.marker("mix 1/2 cup and/or water"))
        assertEquals(-1, LiteralText.marker("read https://example.com/page"))
        assertEquals(-1, LiteralText.marker("a / b"))
        assertEquals(-1, LiteralText.marker("trailing /"))
        assertEquals(-1, LiteralText.marker("a //b"))
    }

    @Test fun firstMarkerWins() = assertEquals(2, LiteralText.marker("a /b /c"))

    @Test fun joinKeepsBothPartsAndSkipsEmptyOnes() {
        assertEquals("buy groceries 9:30 pm", LiteralText.join("buy groceries", "9:30 pm"))
        assertEquals("today call mom", LiteralText.join("", "today call mom"))
        assertEquals("call mom", LiteralText.join("call mom ", ""))
    }
}
