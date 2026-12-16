package com.bobby.cadence

import com.bobby.cadence.nlp.LiteralText
import com.bobby.cadence.ui.findNewTag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NewGroupTagTest {
    @Test
    fun findsTheFirstNameLikeTag() {
        assertEquals("Home", findNewTag("buy milk #Home", -1)?.groupValues?.get(1))
        assertEquals("a", findNewTag("#a #b call", -1)?.groupValues?.get(1))
    }

    @Test
    fun ignoresNumbersAndPlainText() {
        assertNull(findNewTag("see issue #12", -1))
        assertNull(findNewTag("no tag here", -1))
        assertNull(findNewTag("C# lessons", -1))
    }

    @Test
    fun ignoresTagsAfterTheSlash() {
        val text = "a /note #x"
        assertNull(findNewTag(text, LiteralText.marker(text)))
    }
}
