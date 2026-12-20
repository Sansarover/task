package com.bobby.cadence.data

/**
 * What is new, in plain words, shown once on the first open after an update.
 *
 * To add a release: put a new [Entry] at the TOP of [all], with the same number as the tag you push (tag v4.5.0 -> "4.5.0").
 * Write for people, not for developers: what they can do now, in a sentence each.
 */
object ReleaseNotes {
    class Entry(val version: String, val title: String, val new: List<String>, val fixes: List<String> = emptyList(), val sizeNote: String = "")

    val all: List<Entry> = listOf(
        Entry(
            "4.7.0", "Steadier reminders and a live countdown",
            new = listOf(
                "Urgent tasks can show a live countdown before they are due. Settings, Reminders, Live countdown. On Android 16 it can pin to the status bar like a Live Update; the Focus timer can too.",
                "Typing \"3 days a week\", \"twice a week\" or \"weekly 3 days\" sets a repeat on that many evenly spread weekdays (for example 3 gives Mon, Wed, Fri). You can change the days afterwards.",
                "Settings, Permissions shows the next reminder Cadence has set and the last one it showed, so you can tell a phone that holds reminders back from a reminder that was never set.",
                "Settings, Data has Undo last restore. Every restore first keeps a copy of what was on your phone.",
            ),
            fixes = listOf(
                "Tapping Done on a notification and in the app at the same moment can no longer make two copies of a repeating task.",
                "A finished task can no longer be snoozed, and a second Undo does nothing.",
                "A reminder that arrives twice, or for a time the task no longer has, is not shown again.",
                "Tasks due on the 29th, 30th or 31st stay there after a short month. A Feb 29 yearly task returns on Feb 29.",
                "A restore either completes or leaves everything as it was. Backups to your folder never lose the day's file if a write fails, and keep the last 7.",
                "After a restart, a running focus timer is paused with the time it had already run kept, so you can resume or end it. Time while the phone was off counts, but never past the end of the block.",
                "Undoing a completed task no longer leaves its date and time crossed out.",
                "Settings, About rows are even: a title with one short line under it.",
                "The live countdown and Focus timer no longer sit hard against the end of the title when the notification is expanded.",
                "A focus session that was finished but could not be saved (the app was stopped at the wrong moment) is now kept and saved the next time Cadence starts.",
                "A phone-calendar event that could not be written (for example the permission was missing at that moment) is remembered and added later, without you doing anything.",
                "Skipping a repeat from a stale screen (a second tap, or after the task was finished) no longer moves it twice or overwrites a newer edit.",
                "Settings, Permissions also shows when reminders were last re-armed, how many problems were noted, and has a Send a test reminder button.",
                "Changing a habit's goal no longer rewrites its past: a day that met the old goal stays done, and one that fell short stays not done. Older marks keep using the current goal.",
                "Habits: Skip today (in a habit's page) marks a day as skipped on purpose. It does not break the streak, is left out of the 30-day rate, and stops the reminder. The 15-week grid now tells missed (dark), skipped (grey) and not-planned days (outline) apart.",
                "The task editor shows the essentials first (title, notes, date, time, reminders, priority); Repeat, length, project and phone calendar sit under More options, and open by themselves when they are set.",
                "The Save button stays above the keyboard. Closing the editor with unsaved changes asks first; a new task's title and notes can be kept as a draft. Editing shows which fields you changed, and Duplicate makes a fresh copy (without the done state or a past date).",
                "Quick add understands more: \"5pm to 6pm\" (a start time and a length), \"before bed\" (10:30 pm), \"after lunch\" (1 pm), \"in 2 working days\" and \"last day of every month\".",
                "Quick add keeps what you typed if you close it before adding. Settings, Tasks has Keep adding: after you add a task the sheet stays open and empty for the next one.",
                "Settings, Reminders has Quiet hours: reminders that arrive in the window you choose still show, but without sound or vibration; High priority can be let through. Nothing is held back.",
                "Weekly habit reminders follow your week-start setting.",
            ),
        ),
        Entry(
            "4.6.2", "Better reminders and a Countdown for every tag",
            new = listOf(
                "New tasks can get several reminders at once, for example 20 minutes before and at the time. Tick them in Settings, Reminders.",
                "Countdown remembers its own length for each tag. Set it in Focus settings, or pick a tag and change Length.",
                "Focus settings has its own row on the Focus page in every mode, so it is easy to find.",
                "The Focus widget can start on a tag as well as a task. Choose both in the widget's settings.",
                "A habit's reminder form lists the exact times it rings and when the next one is.",
                "The Calendar day list fades softly at its edges, like the other pages.",
            ),
            fixes = listOf(
                "A habit reminder now stays in your notifications until you tap Done or the habit is complete. It used to disappear the moment it rang.",
                "Repeating habit reminders start at the time you chose, not earlier.",
                "The last row on the Focus page has room below it.",
            ),
        ),
        Entry(
            "4.6.1", "Countdown, events, groups and softer edges",
            new = listOf(
                "Focus has a Countdown: pick a length like 45 minutes, press start, and it rings at zero. No breaks, and it is saved in your focus history.",
                "The Focus widget can start on a task you choose. Pick it in the widget's settings.",
                "Quick add can make an event: two round buttons next to Add switch between a task and an event. An event stays inside Cadence unless you turn on Add to phone calendar.",
                "Type # in quick add to pick a group. The tag takes the group's colour, and the groups you have are listed as you type.",
                "Type a # with a new name to make a new group. Cadence tells you it is new while you type, and creates it when you add the task.",
                "Say how long a task takes: \"write report takes about an hour\" sets its length.",
                "Pages fade softly at the top and bottom edges instead of cutting off.",
            ),
            fixes = listOf(
                "The last row of the Focus page no longer sits half hidden behind the Start button.",
            ),
        ),
        Entry(
            "4.6.0", "Calmer Focus, habit swipes and icons",
            new = listOf(
                "Focus runs full screen on your own wallpaper, as a glass sphere or a clock face. It fades in gently, and one button leaves full screen.",
                "Real ambient sounds: rain, waves, fire, brown noise, a ticking clock. They fade in slowly and loop without a gap. Add your own tracks too.",
                "A chime when a round or break ends, and your own sound for task and habit reminders.",
                "Focus tags have colours, shown in Insights and the Focus widget.",
                "New Focus widget and Quick Settings tile. Each tag can have its own length.",
                "Habits: swipe right to mark done, left to edit. Pick an icon for each one. Reminders can repeat through the day.",
                "Habits can show on the Today widget.",
                "Steps are listed under their task. Switch it off in Settings.",
                "Type a / when adding a task to keep what follows exactly as typed: \"buy groceries /9:30 pm\" stays as written.",
                "Widgets update faster.",
            ),
            fixes = listOf(
                "A repeating task finished late now stays on the day it was due in the calendar.",
                "Voice input falls back to the phone's own engine when the one you chose refuses other apps.",
                "Habits no longer show a tick before they are done.",
                "The running Focus screen keeps clear of the camera, and the light theme is readable.",
            ),
            sizeNote = "The app is about 8.5 MB bigger than before because the sounds are real recordings, mostly the fireplace. Everything stays on your phone and nothing is downloaded.",
        ),
        Entry(
            "4.5.0", "Habits, themes, a new Focus timer and more",
            listOf(
                "New Habits page. Tick things off each day or count them (like glasses of water), see your streak, and get a reminder if you want one.",
                "Focus has a new Pomodoro timer: a glass sphere that fills with water as your session goes by. The Open timer keeps its ring.",
                "The bottom bar is calmer: pages show just an icon, and the page you are on opens up to show its name.",
                "Calendar: touch and hold a task or event in the day list, then drag it onto a date in the calendar to move it. Events in your phone calendar move too.",
                "Widgets have more options: text size, how many tasks, order, priority colours and the add button.",
                "Pick a look: AMOLED black, Dark, Graphite, Light, Midnight or Mocha. Settings, Appearance.",
                "Hide the pages you do not use. Settings, Pages takes Calendar and Focus out of the bottom bar.",
                "The Today widget now shows only what is due today or late. It no longer adds the next repeating task.",
                "Widgets update the moment you add, finish or delete a task, and roll over to the new day at midnight.",
                "Dictation now happens inside Cadence, with no Google pop-up. You can pick another speech engine in Settings, Tasks.",
                "New tasks can be saved to your phone calendar automatically. Settings, Calendar.",
                "Urgent tasks can wake the screen like an alarm. Settings, Reminders.",
            ),
        ),
    )

    private fun parts(v: String): List<Int> = v.trim().removePrefix("v").split('.').map { it.takeWhile { c -> c.isDigit() }.toIntOrNull() ?: 0 }

    /** > 0 when [a] is the newer version. */
    fun compare(a: String, b: String): Int {
        val x = parts(a)
        val y = parts(b)
        for (i in 0 until maxOf(x.size, y.size)) {
            val d = x.getOrElse(i) { 0 } - y.getOrElse(i) { 0 }
            if (d != 0) return d
        }
        return 0
    }

    /** True for a real release number like 4.5.0; a build named "dev" has no notes. */
    fun isRelease(v: String): Boolean = v.trim().removePrefix("v").firstOrNull()?.isDigit() == true

    /** The notes to show now: releases newer than the last one seen, up to the installed one, newest first (at most three). */
    fun unseen(lastSeen: String, installed: String): List<Entry> {
        if (!isRelease(installed)) return emptyList()
        return all.filter { compare(it.version, lastSeen) > 0 && compare(it.version, installed) <= 0 }
            .sortedWith { a, b -> compare(b.version, a.version) }
            .take(3)
    }
}
