package app.aether.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aether.core.designsystem.component.GlassPill
import app.aether.core.designsystem.component.Txt
import app.aether.core.designsystem.theme.Ink
import app.aether.core.designsystem.theme.Type
import app.aether.ui.common.Colophon
import app.aether.ui.common.rememberPageListState
import app.aether.ui.detail.BackLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.text.DateFormat
import java.util.Date

// A hidden, read-only tool: it never writes a system setting.

private val Hints = listOf("halo", "light", "led", "ring", "glow", "active")
private val Plain = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 17.sp)
private val Lit = Color(0xFFFFC857)

private fun matches(name: String) = Hints.any { name.contains(it, ignoreCase = true) }

/** Every table that could be read, and why each other one couldn't. */
private class Snapshot(val time: Long, val tables: Map<String, Map<String, String>>, val failed: Map<String, String>)

private class Change(val space: String, val key: String, val old: String?, val new: String?)

private fun take(context: Context): Snapshot {
    val tables = LinkedHashMap<String, Map<String, String>>()
    val failed = LinkedHashMap<String, String>()
    listOf(
        "system" to Settings.System.CONTENT_URI,
        "secure" to Settings.Secure.CONTENT_URI,
        "global" to Settings.Global.CONTENT_URI,
    ).forEach { (space, uri) ->
        try {
            val rows = HashMap<String, String>()
            context.contentResolver.query(uri, arrayOf("name", "value"), null, null, null)?.use { c ->
                val name = c.getColumnIndexOrThrow("name")
                val value = c.getColumnIndexOrThrow("value")
                while (c.moveToNext()) rows[c.getString(name) ?: continue] = c.getString(value) ?: "null"
            }
            if (rows.isEmpty()) failed[space] = "nothing was returned" else tables[space] = rows
        } catch (e: Exception) {
            failed[space] = "${e.javaClass.simpleName}: ${e.message}"
        }
    }
    return Snapshot(System.currentTimeMillis(), tables, failed)
}

// Kept on disk so A survives a trip to the phone's Settings, even if VoidBeat is closed meanwhile.
private fun file(context: Context, slot: String) = File(context.noBackupFilesDir, "halo-$slot.json")

private fun save(context: Context, slot: String, s: Snapshot) {
    val json = JSONObject()
        .put("time", s.time)
        .put("tables", JSONObject(s.tables.mapValues { JSONObject(it.value) }))
        .put("failed", JSONObject(s.failed))
    file(context, slot).writeText(json.toString())
}

private fun JSONObject.strings() = keys().asSequence().associateWith { getString(it) }

private fun load(context: Context, slot: String): Snapshot? = runCatching {
    val json = JSONObject(file(context, slot).readText())
    val tables = json.getJSONObject("tables")
    Snapshot(
        json.getLong("time"),
        tables.keys().asSequence().associateWith { tables.getJSONObject(it).strings() },
        json.getJSONObject("failed").strings(),
    )
}.getOrNull()

/** Only tables read both times are compared: a failed read is not a thousand vanished keys. */
private fun diff(a: Snapshot, b: Snapshot): List<Change> =
    a.tables.keys.intersect(b.tables.keys).flatMap { space ->
        val old = a.tables.getValue(space)
        val new = b.tables.getValue(space)
        (old.keys + new.keys).filter { old[it] != new[it] }.map { Change(space, it, old[it], new[it]) }
    }.sortedWith(compareBy({ !matches(it.key) }, { it.space }, { it.key }))

private fun problems(a: Snapshot?, b: Snapshot?): List<String> =
    listOf("A" to a, "B" to b).flatMap { (slot, s) ->
        s?.failed?.map { "Snapshot $slot could not read ${it.key}: ${it.value}" }.orEmpty()
    }

private fun report(a: Snapshot, b: Snapshot, changes: List<Change>) = buildString {
    appendLine("${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}, ${Build.DISPLAY}")
    appendLine("Read in A: ${a.tables.map { "${it.key} (${it.value.size})" }}")
    appendLine("Read in B: ${b.tables.map { "${it.key} (${it.value.size})" }}")
    problems(a, b).forEach(::appendLine)
    appendLine("${changes.size} changes, A -> B")
    changes.forEach {
        appendLine("${if (matches(it.key)) "* " else ""}${it.space}/${it.key}: ${it.old ?: "(absent)"} -> ${it.new ?: "(absent)"}")
    }
}

@Composable
fun HaloKeysScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var a by remember { mutableStateOf(load(context, "a")) }
    var b by remember { mutableStateOf(load(context, "b")) }
    var note by remember { mutableStateOf("") }
    var showAll by remember { mutableStateOf(false) }

    fun snap(slot: String) {
        scope.launch {
            note = "Reading…"
            val s = withContext(Dispatchers.IO) { take(context) }
            if (slot == "a") { a = s; b = null; file(context, "b").delete() } else b = s
            note = runCatching { withContext(Dispatchers.IO) { save(context, slot, s) } }
                .fold({ "Snapshot ${slot.uppercase()} taken" }, { "Taken, but not saved: ${it.message}" })
        }
    }

    val first = a
    val second = b
    val changes = remember(first, second) { if (first != null && second != null) diff(first, second) else emptyList() }
    val latest = second ?: first
    val named = remember(latest) {
        latest?.tables?.flatMap { (space, rows) ->
            rows.filterKeys(::matches).map { "$space/${it.key} = ${it.value}" }
        }?.sorted().orEmpty()
    }
    val side = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp)
    fun stamp(s: Snapshot?) = s?.let { DateFormat.getTimeInstance().format(Date(it.time)) } ?: "not taken"

    LazyColumn(Modifier.fillMaxSize(), state = rememberPageListState(), contentPadding = PaddingValues(bottom = 0.dp)) {
        item { BackLine() }
        item {
            Column(side, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Txt("Halo key finder", Type.TitleSmall)
                Txt("1. Turn Halo ON in phone Settings, come back, take A.\n2. Turn Halo OFF, come back, take B.\nThis only reads.", Type.Body, color = Ink.Grey)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassPill("Snapshot A", small = true, onClick = { snap("a") })
                    GlassPill("Snapshot B", small = true, onClick = { snap("b") })
                }
                Txt("A: ${stamp(first)}   B: ${stamp(second)}   $note", Plain)
                problems(first, second).forEach { Txt(it, Plain, color = Lit) }
            }
        }
        if (first != null && second != null) {
            item {
                Column(side, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Txt("${changes.size} changes", Type.TitleSmall)
                    GlassPill("Copy diff", small = true, onClick = {
                        context.getSystemService(ClipboardManager::class.java)
                            .setPrimaryClip(ClipData.newPlainText("Halo diff", report(first, second, changes)))
                        note = "Diff copied"
                    })
                }
            }
            items(changes) {
                Column(side) {
                    Txt("${it.space}/${it.key}", Plain, color = if (matches(it.key)) Lit else Ink.White)
                    Txt("old: ${it.old ?: "(absent)"}\nnew: ${it.new ?: "(absent)"}", Plain, color = Ink.Grey, maxLines = 8)
                }
            }
        }
        if (latest != null) {
            item {
                Column(side) {
                    GlassPill(if (showAll) "Hide matching keys" else "Show ${named.size} matching keys", small = true, onClick = { showAll = !showAll })
                }
            }
            if (showAll) items(named) { Txt(it, Plain, side, color = Lit, maxLines = 6) }
        }
        item { Colophon() }
    }
}
