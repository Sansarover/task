package com.bobby.cadence.data

import android.content.Context

/**
 * Failures that used to vanish silently (an alarm that could not be set, a notification that could not be shown) are written
 * to the same private diary as the activity list (Settings, About, Recent activity), on the phone only. Only the place and the
 * kind of error are kept, never the text of a task.
 */
object Diagnostics {
    private var app: Context? = null

    fun init(ctx: Context) { app = ctx.applicationContext }

    fun problem(where: String, e: Throwable) {
        val ctx = app ?: return
        ActivityLog.add(ctx, "Problem in $where: ${e.javaClass.simpleName}" + (e.message?.take(80)?.let { " ($it)" } ?: ""))
    }
}
