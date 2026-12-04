@file:OptIn(ExperimentalMaterial3Api::class)

package com.sorted.dos

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun SortedTheme(content: @Composable () -> Unit) {
    val cs = if (isSystemInDarkTheme()) darkColorScheme(
        primary = Color(0xFFFF4560), onPrimary = Color.White,
        background = Color(0xFF0E0E0E), surface = Color(0xFF161616),
        onBackground = Color(0xFFF1F1F1), onSurface = Color(0xFFF1F1F1),
        surfaceVariant = Color(0xFF1A1A1A), onSurfaceVariant = Color(0xFF9C9C9C),
        outline = Color(0xFFF1F1F1), outlineVariant = Color(0xFF2C2C2C),
    ) else lightColorScheme(
        primary = Color(0xFFE4002B), onPrimary = Color.White,
        background = Color.White, surface = Color.White,
        onBackground = Color(0xFF111111), onSurface = Color(0xFF111111),
        surfaceVariant = Color(0xFFF2F2F2), onSurfaceVariant = Color(0xFF686868),
        outline = Color(0xFF111111), outlineVariant = Color(0xFFD9D9D9),
    )
    MaterialTheme(colorScheme = cs, content = content)
}

val Accent: Color @Composable get() = MaterialTheme.colorScheme.primary
val Ink: Color @Composable get() = MaterialTheme.colorScheme.onBackground
val Muted: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
val Soft: Color @Composable get() = MaterialTheme.colorScheme.surfaceVariant
val Rule: Color @Composable get() = MaterialTheme.colorScheme.outlineVariant
val Bg: Color @Composable get() = MaterialTheme.colorScheme.background

fun toast(ctx: Context, m: String) = Toast.makeText(ctx, m, Toast.LENGTH_SHORT).show()

fun pickDate(ctx: Context, cb: (String) -> Unit) {
    val d = LocalDate.now()
    val dlg = DatePickerDialog(ctx, { _, y, m, dd -> cb(LocalDate.of(y, m + 1, dd).toString()) }, d.year, d.monthValue - 1, d.dayOfMonth)
    dlg.datePicker.minDate = System.currentTimeMillis() - 1000
    dlg.show()
}

fun pickTime(ctx: Context, cur: String, cb: (String) -> Unit) {
    val t = runCatching { LocalTime.parse(cur) }.getOrDefault(LocalTime.of(9, 0))
    TimePickerDialog(ctx, { _, h, m -> cb("%02d:%02d".format(h, m)) }, t.hour, t.minute, false).show()
}

@Composable
fun Screen(content: LazyListScope.() -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 64.dp),
        content = content,
    )
}

fun LazyListScope.title(t: String, sub: String = "") {
    item { TitleRow(t, sub) }
}

@Composable
fun TitleRow(t: String, sub: String = "") {
    Column(Modifier.fillMaxWidth().padding(top = 20.dp)) {
        Box(Modifier.fillMaxWidth().height(2.dp).background(Ink))
        Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.Bottom) {
            Text(t, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            if (sub.isNotEmpty()) Text(sub, fontSize = 13.sp, color = Muted)
        }
    }
}

@Composable
fun Hint(s: String) {
    Text(s, fontSize = 14.sp, color = Muted, lineHeight = 19.sp, modifier = Modifier.padding(bottom = 6.dp))
}

@Composable
fun Empty(s: String) {
    Text(s, fontSize = 16.sp, color = Muted, modifier = Modifier.padding(vertical = 18.dp))
}

@Composable
fun Bar(fraction: Float, h: Dp = 8.dp) {
    Box(Modifier.fillMaxWidth().height(h).background(Soft)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight().background(Accent))
    }
}

@Composable
fun RedButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RectangleShape,
        colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color.White),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) { Text(label, fontWeight = FontWeight.Bold) }
}

@Composable
fun Chip(label: String, filled: Boolean = false, red: Boolean = false, onClick: () -> Unit) {
    val fg = when {
        filled -> Bg
        red -> Accent
        else -> Ink
    }
    Box(
        Modifier
            .heightIn(min = 40.dp)
            .border(1.5.dp, if (red && !filled) Accent else Ink)
            .background(if (filled) Ink else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
}

@Composable
fun Entry(hint: String, initial: String = "", btn: String = "Save", clear: Boolean = false, onSave: (String) -> Unit) {
    var v by remember(initial) { mutableStateOf(initial) }
    val go = {
        onSave(v.trim())
        if (clear) v = ""
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = v, onValueChange = { v = it },
            placeholder = { Text(hint) },
            singleLine = true, shape = RectangleShape,
            modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, capitalization = KeyboardCapitalization.Sentences),
            keyboardActions = KeyboardActions(onDone = { go() }),
        )
        Spacer(Modifier.width(8.dp))
        RedButton(btn) { go() }
    }
}

@Composable
fun Check(on: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(44.dp).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(24.dp).clip(CircleShape)
                .background(if (on) Accent else Color.Transparent)
                .border(2.dp, if (on) Accent else Ink, CircleShape),
            contentAlignment = Alignment.Center,
        ) { if (on) Text("✓", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
    }
}

@Composable
fun CheckRow(on: Boolean, text: String, sub: String = "", onToggle: () -> Unit, trailing: @Composable RowScope.() -> Unit = {}) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
            Check(on, onToggle)
            Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                Text(text, textDecoration = if (on) TextDecoration.LineThrough else null, color = if (on) Muted else Ink)
                if (sub.isNotEmpty()) Text(sub, fontSize = 13.sp, color = Muted)
            }
            trailing()
        }
        HorizontalDivider(color = Rule)
    }
}

@Composable
fun StepRow(i: Int, p: Proto, on: Boolean, toggle: () -> Unit, extra: @Composable () -> Unit = {}) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
            Text(
                "${i + 1}", fontSize = 46.sp, lineHeight = 46.sp, fontWeight = FontWeight.ExtraBold,
                color = if (on) Rule else Accent, modifier = Modifier.width(50.dp),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    p.t, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                    textDecoration = if (on) TextDecoration.LineThrough else null, color = if (on) Muted else Ink,
                )
                if (p.dur.isNotEmpty()) Text(p.dur, fontSize = 13.sp, color = Muted)
                if (p.d.isNotEmpty()) Text(p.d, fontSize = 14.sp, color = Muted, lineHeight = 19.sp, modifier = Modifier.padding(top = 2.dp))
                Box(Modifier.padding(top = 6.dp)) { extra() }
            }
            Check(on, toggle)
        }
        HorizontalDivider(color = Rule)
    }
}

@Composable
fun TaskRow(x: Task) {
    var menu by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    val sub = when (x.list) {
        "later" -> x.date?.let { D.nice(it) } ?: ""
        "waiting" -> "with ${x.who}"
        else -> ""
    }
    CheckRow(x.done, x.t, sub, onToggle = { Store.toggleDone(x.id) }) {
        Box {
            TextButton(onClick = { menu = true }) { Text("•••", color = Muted) }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                if (x.list != "today") DropdownMenuItem(text = { Text("Today") }, onClick = { menu = false; Store.deferTo(x.id, D.today()) })
                DropdownMenuItem(text = { Text("Tomorrow") }, onClick = { menu = false; Store.deferTo(x.id, D.add(D.today(), 1)) })
                DropdownMenuItem(text = { Text("Pick a day") }, onClick = { menu = false; pickDate(ctx) { Store.deferTo(x.id, it) } })
                DropdownMenuItem(text = { Text("Back to command center") }, onClick = { menu = false; Store.toInbox(x.id) })
                DropdownMenuItem(text = { Text("Delete", color = Accent) }, onClick = { menu = false; Store.delete(x.id) })
            }
        }
    }
}

@Composable
fun DayGrid(n: Int, on: (String) -> Boolean) {
    val t = D.today()
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (i in n - 1 downTo 0) {
            val d = D.add(t, -i)
            val base = Modifier.weight(1f).aspectRatio(1f).background(if (on(d)) Accent else Soft)
            Box(if (i == 0) base.border(2.dp, Ink) else base)
        }
    }
}

@Composable
fun Stats(vararg p: Pair<String, String>) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        p.forEach { (v, l) ->
            Column(Modifier.weight(1f).padding(end = 6.dp)) {
                Text(v, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                Text(l, fontSize = 12.sp, color = Muted, lineHeight = 15.sp)
            }
        }
    }
}

@Composable
fun TimeRow(label: String, value: String, onPick: (String) -> Unit) {
    val ctx = LocalContext.current
    Row(
        Modifier.fillMaxWidth().clickable { pickTime(ctx, value, onPick) }.padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
        Text(D.hm(value), color = Accent, fontWeight = FontWeight.Bold)
    }
    HorizontalDivider(color = Rule)
}
