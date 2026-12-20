package com.bobby.cadence.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.bobby.cadence.data.AppSettings
import com.bobby.cadence.data.Fmt
import com.bobby.cadence.data.describe
import com.bobby.cadence.nlp.LiteralText
import com.bobby.cadence.nlp.ParsedTask
import com.bobby.cadence.nlp.TaskParser
import com.bobby.cadence.nlp.Token
import com.bobby.cadence.nlp.TokenKind
import com.bobby.cadence.Draft
import kotlinx.coroutines.delay
import java.time.LocalDate

/** Colours the recognised phrases while you type, so you can see what the parser understood. */
private class ParseHighlight(
    private val tokens: List<Token>,
    /** extra coloured stretches: start, end, colour (the "#group" tag takes its group's colour) */
    private val spans: List<Triple<Int, Int, androidx.compose.ui.graphics.Color>> = emptyList(),
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val b = AnnotatedString.Builder(text)
        for (t in tokens) {
            if (t.start < 0 || t.end > text.length || t.start >= t.end) continue
            val color = when (t.kind) {
                TokenKind.DATE, TokenKind.TIME -> C.Accent
                TokenKind.REPEAT -> C.Done
                TokenKind.PRIORITY -> C.Medium
                TokenKind.REMINDER -> C.Low
                TokenKind.NOTE -> C.Faint
            }
            b.addStyle(SpanStyle(color = color, fontWeight = FontWeight.Medium), t.start, t.end)
        }
        for ((s0, e0, c) in spans) {
            if (s0 < 0 || e0 > text.length || s0 >= e0) continue
            b.addStyle(SpanStyle(color = c, fontWeight = FontWeight.SemiBold), s0, e0)
        }
        return TransformedText(b.toAnnotatedString(), OffsetMapping.Identity)
    }
}

fun draftFromParsed(p: ParsedTask, s: AppSettings, rawTitle: String? = null): Draft {
    val reminders = p.reminders ?: if (p.date != null) s.defaultReminders else emptyList()
    return Draft(
        title = rawTitle ?: p.title,
        notes = p.notes ?: "",
        date = p.date,
        time = p.time,
        priority = p.priority ?: 0,
        reminders = reminders,
        rule = p.recurrence,
        durationMin = p.durationMin,
    )
}

/**
 * When one text holds several tasks ("... at 10. ... before 3pm. ... at 7pm"), the drafts for each of them; otherwise null.
 * A sentence like "add it to my work list" files the task before it under the project with that name.
 */
fun multiDrafts(
    text: String, parser: TaskParser, s: AppSettings, projects: List<com.bobby.cadence.data.Project>,
    defaultDate: LocalDate? = null, defaultProject: String? = null,
): List<Draft>? {
    if (!s.smartParsing) return null
    val items = parser.splitMulti(text)
    if (items.size < 2) return null
    val out = items.mapNotNull { item ->
        val tagged = extractProject(item.text, projects)
        val p0 = parser.parse(tagged.first, defaultDate)
        // "remind me 10 minutes before the first task" arrives on the item it names
        val p = item.reminders?.let { r -> p0.copy(reminders = ((p0.reminders ?: emptyList()) + r).distinct()) } ?: p0
        if (p.title.isBlank()) return@mapNotNull null
        val named = item.list?.let { n ->
            val key = n.lowercase().replace(Regex("[^\\p{L}\\p{N}]"), "")
            projects.firstOrNull { !it.archived && it.name.lowercase().replace(Regex("[^\\p{L}\\p{N}]"), "") == key }
        }
        val proj = tagged.second ?: named ?: projects.firstOrNull { it.uuid == defaultProject && !it.archived }
        draftFromParsed(p, s).let { it.copy(title = it.title.replace(Regex("\\s{2,}"), " ").trim(), projectUuid = proj?.uuid) }
    }
    return if (out.size >= 2) out else null
}

val ADD_HINTS = listOf(
    "Call mom tomorrow 6pm !!",
    "Pay rent every 1st",
    "Gym every Mon Wed Fri 7am",
    "Submit report by Friday 5pm !!!",
    "Buy milk on the way home",
    "Water the plants every 3 days",
    "Dentist next Tuesday 4:30pm",
    "Read 20 pages tonight",
    "Renew passport on 15 March",
    "Team sync every weekday 10am",
    "Birthday gift for Sam by Saturday !",
    "Take vitamins daily 9am",
)

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun QuickAddSheet(
    defaultDate: LocalDate?,
    initialText: String = "",
    settings: AppSettings,
    is24: Boolean,
    today: LocalDate,
    onDismiss: () -> Unit,
    onAdd: (Draft) -> Unit,
    onMore: (Draft) -> Unit,
    projects: List<com.bobby.cadence.data.Project> = emptyList(),
    defaultProject: String? = null,
    /** adding an event: a block of time with no checkbox, optionally also written to the phone calendar */
    asEvent: Boolean = false,
    phoneCalendarAvailable: Boolean = true,
    /** several tasks typed or spoken at once; null falls back to adding them one by one */
    onAddMany: ((List<Draft>) -> Unit)? = null,
    /** makes a new group (project) for a "#name" that matches none; calls back with its uuid. Null turns that off. */
    createGroup: ((name: String, color: Int, done: (String) -> Unit) -> Unit)? = null,
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val parser = remember { TaskParser() }
    val hint = remember { ADD_HINTS.random() }
    val draftCtx = androidx.compose.ui.platform.LocalContext.current
    // what was typed and not added is kept, so closing the sheet by accident loses nothing
    val startText = remember { if (initialText.isNotBlank() || asEvent) initialText else QuickDraft.load(draftCtx) }
    var value by remember { mutableStateOf(TextFieldValue(startText, TextRange(startText.length))) }
    LaunchedEffect(value.text) { if (!asEvent && initialText.isBlank()) QuickDraft.save(draftCtx, value.text) }
    val focus = remember { FocusRequester() }
    // task or event: the two round buttons next to Add switch it. Starts as the caller asked.
    var eventMode by remember { mutableStateOf(asEvent) }

    // "#name" picks a project. The tag is blanked out (same length) so the parser's positions still line up.
    val doneColor = C.Done
    val tagHit = remember(value.text, projects) { findProjectTag(value.text, projects) }
    // a "#name" that matches no group is the start of a new one: it is shown as such and created when the task is added
    val newTag: MatchResult? = remember(value.text, projects, eventMode, tagHit, createGroup == null, settings.smartParsing) {
        if (createGroup == null || eventMode || tagHit != null) null
        else findNewTag(value.text, if (settings.smartParsing) LiteralText.marker(value.text) else -1)
    }
    val tagged: Pair<String, com.bobby.cadence.data.Project?> = remember(value.text, projects, newTag) {
        val base = extractProject(value.text, projects)
        if (newTag == null) base else Pair(base.first.replaceRange(newTag.range, " ".repeat(newTag.value.length)), base.second)
    }
    // a "/" keeps everything after it exactly as typed (no date, time, priority or repeat is read from it)
    val noParse = !settings.smartParsing
    val slashAt = if (noParse) -1 else LiteralText.marker(tagged.first)
    val parseText = if (slashAt >= 0) tagged.first.substring(0, slashAt) else tagged.first
    val literal = if (slashAt >= 0) tagged.first.substring(slashAt + 1) else ""
    val project = tagged.second ?: projects.firstOrNull { it.uuid == defaultProject && !it.archived }
    // "#group": the tag takes its group's colour while you type, and typing "#" lists the groups to pick from
    val hashSpans = remember(tagHit, newTag, eventMode, doneColor) {
        val out = ArrayList<Triple<Int, Int, androidx.compose.ui.graphics.Color>>()
        if (!eventMode) {
            tagHit?.let { out += Triple(it.first.range.first, it.first.range.last + 1, androidx.compose.ui.graphics.Color(it.second.color)) }
            newTag?.let { out += Triple(it.range.first, it.range.last + 1, doneColor) }
        }
        out
    }
    val hashQuery = remember(value.text) { Regex("(?<![\\p{L}\\p{N}])#([\\p{L}\\p{N}_-]*)$").find(value.text) }
    val hashSuggestions = remember(hashQuery?.value, projects, eventMode) {
        val q = hashQuery?.groupValues?.get(1)?.lowercase()?.replace(Regex("[^\\p{L}\\p{N}]"), "")
        if (q == null || eventMode) emptyList<com.bobby.cadence.data.Project>()
        else projects.filter { !it.archived }
            .filter { pr -> pr.name.lowercase().replace(Regex("[^\\p{L}\\p{N}]"), "").let { n -> n.startsWith(q) && n != q } }
            .take(6)
    }
    val parsed: ParsedTask? = remember(parseText, defaultDate, noParse) {
        if (noParse) null else parser.parse(parseText, defaultDate)
    }
    val draft: Draft = remember(parsed, tagged, literal, project, defaultDate, settings) {
        val base = if (parsed != null) draftFromParsed(parsed, settings)
        else draftFromParsed(
            ParsedTask(tagged.first.trim(), null, defaultDate, null, null, null, null, emptyList()), settings,
        )
        base.copy(title = LiteralText.join(base.title.replace(Regex("\\s{2,}"), " "), literal.replace(Regex("\\s{2,}"), " ")), projectUuid = project?.uuid)
    }
    var toPhone by remember { mutableStateOf(false) }
    // more than one task in the text: show them as a list to confirm
    var keepOne by remember { mutableStateOf(false) }
    var dropped by remember { mutableStateOf(setOf<Int>()) }
    // the list waits for a short pause in typing, so half-written sentences do not flicker in and out
    var settled by remember { mutableStateOf(value.text) }
    LaunchedEffect(value.text) { delay(350); settled = value.text }
    val multiAll: List<Draft>? = remember(settled, projects, settings, defaultDate, defaultProject, eventMode, noParse, slashAt) {
        if (eventMode || noParse || slashAt >= 0) null else multiDrafts(settled, parser, settings, projects, defaultDate, defaultProject)
    }
    val multi: List<Draft>? = if (keepOne) null else multiAll?.filterIndexed { i, _ -> i !in dropped }?.takeIf { it.isNotEmpty() }
    LaunchedEffect(multiAll?.size) { dropped = emptySet(); if (multiAll == null) keepOne = false }
    val canAdd = if (multi != null) true else draft.title.isNotBlank()
    // colours for the typed text: with several tasks in the box, every task's own date, time and so on is coloured
    val hlTokens: List<Token> = remember(tagged, parsed, keepOne, eventMode, defaultDate, noParse) {
        if (noParse || parsed == null) emptyList()
        else if (keepOne || eventMode) parsed.tokens
        else {
            val whole = tagged.first
            val items = parser.splitMulti(whole)
            if (items.size < 2) parsed.tokens
            else {
                var from = 0
                val out = ArrayList<Token>()
                for (item in items) {
                    val at = whole.indexOf(item.text, from)
                    if (at < 0) continue
                    from = at + item.text.length
                    for (t in parser.parse(item.text, defaultDate).tokens) out += Token(t.start + at, t.end + at, t.kind)
                }
                parser.reminderClause(whole)?.let { out += Token(it.range.first, it.range.last + 1, com.bobby.cadence.nlp.TokenKind.REMINDER) }
                out
            }
        }
    }
    // an event with a start time and no length gets an hour; one with no time is an all-day event
    val finalDraft: Draft = if (!eventMode) draft else draft.copy(
        isEvent = true, projectUuid = null,
        durationMin = draft.durationMin ?: if (draft.time != null) 60 else null,
        date = draft.date ?: defaultDate ?: LocalDate.now(),
        addToCalendar = toPhone,
    )

    // let the sheet finish sliding up first; then the keyboard comes in underneath and lifts it
    LaunchedEffect(Unit) {
        withTimeoutOrNull(900) { snapshotFlow { sheet.currentValue }.first { it == SheetValue.Expanded } }
        delay(80)
        runCatching { focus.requestFocus() }
    }

    // dictation: listens right here (no system pop-up, also from the widget and the tile) and fills the field as you speak
    val qaCtx = androidx.compose.ui.platform.LocalContext.current
    var dictating by remember { mutableStateOf(false) }
    var dictBase by remember { mutableStateOf("") }
    var recognizer by remember { mutableStateOf(Speech.create(qaCtx, settings.speechEngine)) }
    var triedDefault by remember { mutableStateOf(settings.speechEngine.isBlank()) }
    val engineName = remember { Speech.label(qaCtx, settings.speechEngine) }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { try { recognizer?.destroy() } catch (e: Exception) { } } }
    fun say(msg: String) = android.widget.Toast.makeText(qaCtx, msg, android.widget.Toast.LENGTH_SHORT).show()
    fun heard(part: String) {
        val said = normalizeSpeech(part)
        if (said.isBlank()) return
        val t = dictBase.trimEnd()
        val n = if (t.isEmpty()) said else "$t $said"
        value = TextFieldValue(n, TextRange(n.length))
    }
    fun startDictation() {
        val r = recognizer
        if (r == null) { say("Speech input is not available on this phone"); return }
        dictBase = value.text
        dictating = true
        r.setRecognitionListener(object : android.speech.RecognitionListener {
            override fun onReadyForSpeech(params: android.os.Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEvent(eventType: Int, params: android.os.Bundle?) {}
            override fun onEndOfSpeech() { dictating = false }
            override fun onError(error: Int) {
                dictating = false
                if (!triedDefault && Speech.engineFailed(error)) {
                    triedDefault = true
                    Speech.markBad(qaCtx, settings.speechEngine)
                    try { recognizer?.destroy() } catch (e: Exception) { }
                    recognizer = Speech.create(qaCtx, "")
                    say("$engineName ${Speech.errorText(error)}. Using the phone default")
                    if (recognizer != null) startDictation()
                    return
                }
                when (error) {
                    android.speech.SpeechRecognizer.ERROR_NO_MATCH, android.speech.SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> say("Did not catch that")
                    android.speech.SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> say("Microphone permission is needed")
                    android.speech.SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {}
                    else -> say("Speech input ${Speech.errorText(error)}")
                }
            }
            override fun onResults(results: android.os.Bundle?) {
                dictating = false
                results?.getStringArrayList(android.speech.SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { heard(it) }
                runCatching { focus.requestFocus() }
            }
            override fun onPartialResults(partialResults: android.os.Bundle?) {
                partialResults?.getStringArrayList(android.speech.SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { heard(it) }
            }
        })
        try {
            r.startListening(Speech.request(qaCtx))
        } catch (e: Exception) {
            dictating = false
            say("Could not start the microphone")
        }
    }
    fun stopDictation() {
        try { recognizer?.stopListening() } catch (e: Exception) { }
        dictating = false
    }
    val micPermission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { ok -> if (ok) startDictation() else say("Microphone permission is needed") }
    fun dictate() {
        if (dictating) { stopDictation(); return }
        if (androidx.core.content.ContextCompat.checkSelfPermission(qaCtx, android.Manifest.permission.RECORD_AUDIO) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) startDictation() else micPermission.launch(android.Manifest.permission.RECORD_AUDIO)
    }

    fun append(word: String) {
        val t = value.text.trimEnd()
        val n = if (t.isEmpty()) word else "$t $word"
        value = TextFieldValue(n, TextRange(n.length))
    }

    fun submit() {
        // typed a moment ago and not settled yet: work it out again from the exact text
        val m = if (noParse || slashAt >= 0) null else if (settled == value.text || keepOne || eventMode) multi
        else multiDrafts(value.text, parser, settings, projects, defaultDate, defaultProject)
        if (m != null) {
            if (onAddMany != null) onAddMany(m) else m.forEach { onAdd(it) }
        } else if (canAdd) {
            val groupName = if (multi == null) newTag?.groupValues?.get(1) else null
            if (groupName != null && createGroup != null && !eventMode) {
                val palette = com.bobby.cadence.data.PROJECT_COLORS
                createGroup(groupName, palette[projects.size % palette.size]) { uuid ->
                    say("New group \u201C$groupName\u201D created")
                    onAdd(finalDraft.copy(projectUuid = uuid))
                }
            } else onAdd(finalDraft)
        }
        QuickDraft.clear(draftCtx)
        // "Keep adding": the sheet stays, empty, for the next one
        if (settings.keepAdding && (m != null || canAdd)) {
            value = TextFieldValue("")
            dropped = emptySet()
            keepOne = false
            runCatching { focus.requestFocus() }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        modifier = Modifier.statusBarsPadding(),
        containerColor = C.Surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(Modifier.padding(top = 12.dp, bottom = 4.dp).size(width = 36.dp, height = 4.dp).clip(CircleShape).background(C.SurfaceTop))
        },
    ) {
        Column(
            Modifier.fillMaxWidth().imePadding().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (eventMode) "New event" else "New task", color = C.Dim, style = MaterialTheme.typography.labelMedium)
                if (project != null) {
                    Text("\u25CF ${project.name}", color = androidx.compose.ui.graphics.Color(project.color), style = MaterialTheme.typography.labelMedium)
                }
            }

            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f).padding(top = 6.dp)) {
                    if (value.text.isEmpty()) {
                        Text(
                            hint,
                            color = C.Faint,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Normal),
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = { value = it },
                        modifier = Modifier.fillMaxWidth().focusRequester(focus),
                        textStyle = MaterialTheme.typography.headlineSmall.copy(color = C.Text, fontWeight = FontWeight.Normal),
                        cursorBrush = SolidColor(C.Accent),
                        visualTransformation = ParseHighlight(hlTokens, hashSpans),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { submit() }),
                        maxLines = 4,
                    )
                }
                Box(
                    Modifier.size(44.dp).clip(CircleShape).then(
                        if (dictating) Modifier.accentFill(CircleShape) else Modifier.background(C.SurfaceHi).border(1.dp, C.Stroke, CircleShape),
                    ).tap { dictate() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(MicIcon, if (dictating) "Stop listening" else "Speak the task", tint = if (dictating) C.AccentOn else C.Accent, modifier = Modifier.size(22.dp))
                }
            }

            // what the parser understood
            val chips = ArrayList<Pair<String, androidx.compose.ui.graphics.Color>>()
            draft.date?.let { chips += Fmt.date(it, today) to C.Accent }
            draft.time?.let { chips += Fmt.time(it, is24) to C.Accent }
            draft.rule?.let { chips += "↻ " + it.describe() to C.Accent }
            draft.durationMin?.let { chips += durText(it * 60) to C.Accent }
            if (tagHit != null && !eventMode) chips += "# ${tagHit.second.name}" to androidx.compose.ui.graphics.Color(tagHit.second.color)
            if (newTag != null && multi == null) chips += "+ ${newTag.groupValues[1]}" to doneColor
            if (draft.priority > 0) chips += priorityLabel(draft.priority) + " priority" to priorityColor(draft.priority)
            if (draft.date != null && parsed?.reminders != null) {
                if (draft.reminders.isEmpty()) chips += "No reminder" to C.Dim
                else draft.reminders.forEach { chips += Fmt.offsetLabel(it) to C.Accent }
            }
            if (multiAll != null && !keepOne && multi != null) {
                MultiPreview(
                    all = multiAll, dropped = dropped, today = today, is24 = is24, projects = projects,
                    onToggle = { i -> dropped = if (i in dropped) dropped - i else dropped + i },
                    onKeepOne = { keepOne = true },
                )
            } else if (multiAll != null && keepOne) {
                Text("Adding as one task. Tap to split it into ${multiAll.size} again.", color = C.Accent, style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).tap { keepOne = false }.padding(vertical = 4.dp))
            }
            if (multi == null && chips.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    chips.forEach { (t, c) -> Tag(t, c) }
                }
            }

            if (slashAt >= 0) {
                Text("Kept as typed after the /", color = C.Faint, style = MaterialTheme.typography.bodySmall)
            }

            if (eventMode) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("Add to phone calendar", color = if (toPhone) C.Text else C.Dim, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            if (!toPhone) "Off: the event stays inside Cadence"
                            else if (phoneCalendarAvailable) "It also shows up in your calendar app" else "Allow calendar access when you add it",
                            color = C.Faint, style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    CadenceSwitch(toPhone, onChange = { toPhone = it })
                }
            }

            if (newTag != null && multi == null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Add, null, tint = doneColor, modifier = Modifier.size(16.dp))
                    Text(
                        "New group \u201C${newTag.groupValues[1]}\u201D will be created when you add this",
                        color = doneColor, style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            if (hashSuggestions.isNotEmpty()) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    hashSuggestions.forEach { pr ->
                        Pill("# ${pr.name}", color = androidx.compose.ui.graphics.Color(pr.color), onClick = {
                            val q = hashQuery
                            if (q != null) {
                                val tag = "#" + pr.name.replace(Regex("[^\\p{L}\\p{N}_-]"), "")
                                val n = value.text.replaceRange(q.range, tag) + " "
                                value = TextFieldValue(n, TextRange(n.length))
                            }
                        })
                    }
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (eventMode) {
                    Pill("1 hour", onClick = { append("for 1 hour") })
                    Pill("30 min", onClick = { append("for 30 min") })
                }
                Pill("Today", onClick = { append("today") })
                Pill("Tomorrow", onClick = { append("tomorrow") })
                Pill("Next week", onClick = { append("next week") })
                Pill("Evening", onClick = { append("this evening") })
                Pill("!!!", color = C.High, onClick = { append("!!!") })
                Pill("Daily", color = C.Done, onClick = { append("every day") })
                Pill("Weekly", color = C.Done, onClick = { append("every week") })
                Pill("Remind 10m", color = C.Low, onClick = { append("remind 10 min before") })
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (multi == null) Pill("More options", onClick = { QuickDraft.clear(draftCtx); if (canAdd) onMore(finalDraft) else onMore(finalDraft.copy(title = "")) })
                Spacer(Modifier.weight(1f))
                ModeButton(Glyph.CHECK_CIRCLE, "Task", !eventMode) { eventMode = false }
                ModeButton(Glyph.CALENDAR, "Event", eventMode) { eventMode = true }
                Box(
                    Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .accentFillIf(canAdd, RoundedCornerShape(24.dp))
                        .tap(enabled = canAdd) { submit() }
                        .padding(horizontal = 22.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Add, null, tint = if (canAdd) C.AccentOn else C.Faint, modifier = Modifier.size(20.dp))
                        Text(if (eventMode) "Add event" else if (multi != null) "Add ${multi.size} tasks" else "Add task", color = if (canAdd) C.AccentOn else C.Faint, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/** Round button of the task / event pair next to Add. */
@Composable
private fun ModeButton(glyph: Glyph, label: String, on: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).then(
            if (on) Modifier.accentFill(CircleShape) else Modifier.background(C.SurfaceHi).border(1.dp, C.Stroke, CircleShape),
        ).semantics { contentDescription = label }.tap { onClick() },
        contentAlignment = Alignment.Center,
    ) { GlyphIcon(glyph, if (on) C.AccentOn else C.Dim, size = 22.dp) }
}

/**
 * Finds a "#name" in [text] that matches a project (case and spaces ignored, archived projects skipped).
 * Returns the text with that tag blanked out by spaces of the same length, and the project.
 */
fun extractProject(text: String, projects: List<com.bobby.cadence.data.Project>): Pair<String, com.bobby.cadence.data.Project?> {
    val hit = findProjectTag(text, projects) ?: return text to null
    return text.replaceRange(hit.first.range, " ".repeat(hit.first.value.length)) to hit.second
}

/**
 * The first "#name" in [text] to treat as a new group: callers use it only when no tag matches an existing group.
 * Tags with no letter in them ("#12") and anything after a "/" (position [slashAt], or -1 for none) are ignored.
 */
fun findNewTag(text: String, slashAt: Int): MatchResult? {
    if ('#' !in text) return null
    for (m in Regex("(?<![\\p{L}\\p{N}])#([\\p{L}\\p{N}_-]+)").findAll(text)) {
        if (slashAt >= 0 && m.range.first > slashAt) break
        if (m.groupValues[1].none { it.isLetter() }) continue
        return m
    }
    return null
}

/** The first "#name" in [text] that matches a project, with that project. */
fun findProjectTag(text: String, projects: List<com.bobby.cadence.data.Project>): Pair<MatchResult, com.bobby.cadence.data.Project>? {
    if ('#' !in text || projects.isEmpty()) return null
    fun norm(s: String) = s.lowercase().replace(Regex("[^\\p{L}\\p{N}]"), "")
    val live = projects.filter { !it.archived }
    for (m in Regex("(?<![\\p{L}\\p{N}])#([\\p{L}\\p{N}_-]+)").findAll(text)) {
        val key = norm(m.groupValues[1])
        if (key.isEmpty()) continue
        // exact name first, then a project whose name starts with it, then one that contains it, as long as that is unambiguous
        val hit = live.firstOrNull { norm(it.name) == key }
            ?: live.filter { norm(it.name).startsWith(key) }.singleOrNull()
            ?: live.filter { key.length >= 3 && norm(it.name).contains(key) }.singleOrNull()
        if (hit != null) return m to hit
    }
    return null
}

/** Files a draft under the project named by a "#tag" still sitting in its title. */
fun applyHashtag(d: Draft, projects: List<com.bobby.cadence.data.Project>): Draft {
    if (d.projectUuid != null || d.isEvent || '#' !in d.title) return d
    val (blanked, p) = extractProject(d.title, projects)
    return if (p == null) d else d.copy(title = blanked.replace(Regex("\\s{2,}"), " ").trim(), projectUuid = p.uuid)
}

/** The tasks found in one text, each with its when and project, so they can be checked before adding. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun MultiPreview(
    all: List<Draft>, dropped: Set<Int>, today: LocalDate, is24: Boolean,
    projects: List<com.bobby.cadence.data.Project>,
    onToggle: (Int) -> Unit, onKeepOne: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(C.SurfaceHi).border(1.dp, C.Stroke, RoundedCornerShape(18.dp)),
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${all.size - dropped.size} tasks found", color = C.Text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("Keep as one", color = C.Accent, style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).tap { onKeepOne() }.padding(horizontal = 10.dp, vertical = 8.dp))
        }
        all.forEachIndexed { i, d ->
            val off = i in dropped
            Row(
                Modifier.fillMaxWidth().tap { onToggle(i) }.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier.size(20.dp).clip(CircleShape)
                        .background(if (off) androidx.compose.ui.graphics.Color.Transparent else C.Accent)
                        .border(1.5.dp, if (off) C.Ring else C.Accent, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { if (!off) GlyphIcon(Glyph.CHECK_CIRCLE, C.AccentOn, size = 14.dp) }
                Column(Modifier.weight(1f)) {
                    Text(
                        d.title, color = if (off) C.Faint else C.Text, style = MaterialTheme.typography.bodyLarge, maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        textDecoration = if (off) androidx.compose.ui.text.style.TextDecoration.LineThrough else null,
                    )
                    val proj = projects.firstOrNull { it.uuid == d.projectUuid }
                    val line = listOfNotNull(
                        d.date?.let { Fmt.date(it, today) + (d.time?.let { t -> ", " + Fmt.time(t, is24) } ?: "") },
                        d.durationMin?.let { durText(it * 60) },
                        d.reminders.firstOrNull { it > 0 }?.takeIf { d.date != null }?.let { Fmt.offsetLabel(it) + " reminder" },
                        d.rule?.describe(),
                        if (d.priority > 0) priorityLabel(d.priority) else null,
                        proj?.name,
                    ).joinToString("  \u00B7  ")
                    if (line.isNotEmpty()) Text(line, color = C.Faint, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

/** The text typed into quick add and not added yet, kept on the phone only. */
internal object QuickDraft {
    private fun sp(ctx: android.content.Context) = ctx.getSharedPreferences("cadence_quick_draft", android.content.Context.MODE_PRIVATE)
    fun save(ctx: android.content.Context, text: String) {
        if (text.isBlank()) clear(ctx) else sp(ctx).edit().putString("text", text).apply()
    }
    fun load(ctx: android.content.Context): String = sp(ctx).getString("text", "").orEmpty()
    fun clear(ctx: android.content.Context) { sp(ctx).edit().clear().apply() }
}
