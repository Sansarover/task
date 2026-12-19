package com.bobby.cadence

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.bobby.cadence.ui.EditorDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The unsaved title and notes of a new task are kept until saved or discarded (P1 T04). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class EditorDraftTest {
    private lateinit var ctx: Context

    @Before fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        EditorDraft.clear(ctx)
    }

    @Test fun aSavedDraftComesBack() {
        EditorDraft.save(ctx, "Buy milk", "2 litres")
        assertEquals("Buy milk" to "2 litres", EditorDraft.load(ctx))
    }

    @Test fun clearingRemovesIt() {
        EditorDraft.save(ctx, "Buy milk", "")
        EditorDraft.clear(ctx)
        assertNull(EditorDraft.load(ctx))
    }

    @Test fun anEmptyDraftIsNotKept() {
        EditorDraft.save(ctx, "Buy milk", "")
        EditorDraft.save(ctx, "  ", "")
        assertNull(EditorDraft.load(ctx))
    }
}
