package com.bobby.cadence

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.bobby.cadence.ui.QuickDraft
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Text typed into quick add and not added is kept until it is added or cleared (P1 T04). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class QuickDraftTest {
    private lateinit var ctx: Context

    @Before fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        QuickDraft.clear(ctx)
    }

    @Test fun typedTextComesBack() {
        QuickDraft.save(ctx, "call mom tomorrow")
        assertEquals("call mom tomorrow", QuickDraft.load(ctx))
    }

    @Test fun blankOrClearedMeansNothing() {
        QuickDraft.save(ctx, "x")
        QuickDraft.save(ctx, "   ")
        assertEquals("", QuickDraft.load(ctx))
        QuickDraft.save(ctx, "y")
        QuickDraft.clear(ctx)
        assertEquals("", QuickDraft.load(ctx))
    }
}
