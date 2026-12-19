package com.bobby.cadence.data

import android.content.Context

/** Task ids whose phone-calendar event was wanted but could not be written; rescheduleAll tries them again (P0 R01). */
object CalendarRetry {
    private const val KEY = "ids"
    private fun sp(ctx: Context) = ctx.getSharedPreferences("cadence_calendar_retry", Context.MODE_PRIVATE)

    fun ids(ctx: Context): List<Long> = sp(ctx).getStringSet(KEY, emptySet()).orEmpty().mapNotNull { it.toLongOrNull() }

    @Synchronized fun add(ctx: Context, id: Long) {
        val cur = sp(ctx).getStringSet(KEY, emptySet()).orEmpty()
        if (id.toString() !in cur) sp(ctx).edit().putStringSet(KEY, cur + id.toString()).apply()
    }

    @Synchronized fun remove(ctx: Context, id: Long) {
        val cur = sp(ctx).getStringSet(KEY, emptySet()).orEmpty()
        if (id.toString() in cur) sp(ctx).edit().putStringSet(KEY, cur - id.toString()).apply()
    }
}
