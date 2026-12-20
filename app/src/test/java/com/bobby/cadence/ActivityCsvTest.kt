package com.bobby.cadence

import com.bobby.cadence.data.ActivityLog
import org.junit.Assert.assertEquals
import org.junit.Test

class ActivityCsvTest {
    @Test fun quotesCommasAndQuotes() {
        val csv = ActivityLog.toCsv(listOf("20 Dec 10:00:01  Done: \"Buy milk, eggs\" (app)"))
        assertEquals("time,event\n\"20 Dec 10:00:01\",\"Done: \"\"Buy milk, eggs\"\" (app)\"\n", csv)
    }
    @Test fun emptyHasHeaderOnly() = assertEquals("time,event\n", ActivityLog.toCsv(emptyList()))
}
