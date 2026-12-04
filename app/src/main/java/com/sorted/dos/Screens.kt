@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.sorted.dos

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.roundToInt

private const val HOUR = 3_600_000L

// ---------------- Today
@Composable
fun TodayScreen(s: AppState) {
    val t = D.today()
    var edit by remember { mutableStateOf(false) }
    val m = s.mission[t]
    val ln = s.chk(t, "L").size
    val w = s.wake[t]
    val td = s.tasks.filter { it.list == "today" && (!it.done || it.doneAt == t) }
    val pri = s.calFor(D.planWk()).pri.filter { it.isNotBlank() }
    val status = if (ln >= 5) "Launch complete" else "Launch $ln of 5" + (w?.let { " · begin by ${D.clock(it + HOUR)}" } ?: "")
    val dayN = D.dayN(s.start)
    Screen {
        title("Today's mission", status)
        item {
            if (m == null || edit) {
                Entry("The one thing that makes today a success", m ?: "", "Set") { Store.setMission(t, it); edit = false }
            } else {
                Text(
                    m, fontSize = 32.sp, lineHeight = 36.sp, fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.fillMaxWidth().clickable { edit = true }.padding(vertical = 8.dp),
                )
            }
        }
        s.anchor[t]?.let { a ->
            item {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                    Text("Visual anchor  ", color = Muted)
                    Text(a, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.background(Accent).padding(horizontal = 10.dp, vertical = 2.dp))
                }
            }
        }
        if (pri.isNotEmpty()) {
            title("This week's top 3")
            itemsIndexed(pri) { i, p -> Text("${i + 1}.  $p", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 4.dp)) }
        }
        title("Deferred to today", "${td.count { !it.done }} left")
        if (td.isEmpty()) item { Empty("Nothing deferred to today.") } else items(td, key = { it.id }) { TaskRow(it) }
        title("Operating record", "last 14 days")
        item {
            Column {
                Hint("A filled square is a day the whole sequence ran.")
                Text("Launch sequence", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                DayGrid(14) { s.chk(it, "L").size >= 5 }
                Text("Shutdown protocol", fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))
                DayGrid(14) { s.chk(it, "S").size >= s.nShut() }
                Stats(
                    "${s.inbox().size}" to "to process",
                    "${s.tasks.count { it.list == "waiting" }}" to "delegated",
                    D.hm(s.shutAt) to "shutdown",
                )
                if (dayN <= 14) Hint("\nDay $dayN of 14. Run the system exactly as designed for two weeks; save changes for the weekly calibration.")
            }
        }
    }
}

// ---------------- Command center
@Composable
fun CommandScreen(s: AppState) {
    val ib = s.inbox()
    val wt = s.tasks.filter { it.list == "waiting" }
    val up = s.tasks.filter { it.list == "later" }.sortedBy { it.date }
    Screen {
        title("Command center", "${ib.size} to process")
        item { Hint("Capture all day with the bar above, or the widget, or Share from any app. Process at shutdown: every item gets one of four actions.") }
        if (ib.isEmpty()) item { Empty("Empty command center. Clear mind.") } else items(ib, key = { it.id }) { ProcessRow(it) }
        title("Delegated", "${wt.size} waiting")
        if (wt.isEmpty()) item { Empty("Nothing delegated.") } else items(wt, key = { it.id }) { TaskRow(it) }
        title("Deferred", "${up.size} scheduled")
        if (up.isEmpty()) item { Empty("Nothing scheduled. Deferred items land in Today on their day.") } else items(up, key = { it.id }) { TaskRow(it) }
    }
}

@Composable
fun ProcessRow(x: Task) {
    var mode by remember { mutableStateOf("") }
    val ctx = LocalContext.current
    Column(Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Text(x.t, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 8.dp),
        ) {
            Chip("Do · under 2 min", red = true) { Store.doNow(x.id); toast(ctx, "Done.") }
            Chip("Defer", filled = mode == "defer") { mode = if (mode == "defer") "" else "defer" }
            Chip("Delegate", filled = mode == "deleg") { mode = if (mode == "deleg") "" else "deleg" }
            Chip("Delete") { Store.delete(x.id) }
        }
        if (mode == "defer") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                Chip("Today", filled = true) { Store.deferTo(x.id, D.today()) }
                Chip("Tomorrow") { Store.deferTo(x.id, D.add(D.today(), 1)) }
                Chip("Pick a day") { pickDate(ctx) { Store.deferTo(x.id, it) } }
            }
        }
        if (mode == "deleg") Entry("Who should handle it?", "", "Send") { if (it.isNotBlank()) Store.delegate(x.id, it) }
        HorizontalDivider(Modifier.padding(top = 10.dp), color = Rule)
    }
}

// ---------------- Launch
@Composable
fun LaunchScreen(s: AppState) {
    val t = D.today()
    val l = s.chk(t, "L")
    val w = s.wake[t]
    Screen {
        title("Launch sequence", "${l.size} of 5 · under 5 min")
        item { Hint("Same five actions, same order, every morning. No negotiating: negotiating is a decision.") }
        itemsIndexed(LAUNCH) { i, p ->
            StepRow(i, p, i in l, { Store.toggle(t, "L", i) }) {
                when (p.k) {
                    "mission" -> {
                        val m = s.mission[t]
                        if (m != null) Text(m, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        else Entry("No mission from last night. Write one now", "", "Set") { Store.setMission(t, it) }
                    }
                    "anchor" -> Entry("One word for your anchor", s.anchor[t] ?: "", "Save") { Store.setAnchor(t, it) }
                    "begin" -> Text(
                        if (w != null) "Up at ${D.clock(w)}. Begin by ${D.clock(w + HOUR)}." else "Check off step 1 and the clock starts.",
                        fontWeight = FontWeight.Bold, color = if (w != null) Accent else Muted,
                    )
                    else -> {}
                }
            }
        }
        item {
            Column(Modifier.padding(top = 16.dp)) {
                Hint("Your planning and decision-making capacity peaks in the first hours after waking. This sequence spends that peak on your mission. It works because it was decided the night before, at shutdown.")
            }
        }
    }
}

// ---------------- Cockpit
@Composable
fun CockpitScreen(s: AppState) {
    val t = D.today()
    val all = COCKPIT.sumOf { it.second.size }
    val done = COCKPIT.sumOf { g -> g.second.count { it.first in s.cockpit } }
    var streak = 0
    while (streak < 60 && D.add(t, -streak) in s.dp) streak++
    Screen {
        title("Cockpit setup", "$done of $all · about 2 hours once")
        item { Hint("Maximum visibility, minimum reach. Anything that isn't part of the task competes for your attention.") }
        COCKPIT.forEach { (zone, list) ->
            item { Text(zone, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 14.dp)) }
            items(list, key = { it.first }) { (id, txt) -> CheckRow(id in s.cockpit, txt, onToggle = { Store.toggleCockpit(id) }) }
        }
        title("Default positions", "${s.homes.size} homes")
        item { Hint("Everything has a home. Time between use and return: zero. No temporary spots.") }
        items(s.homes, key = { it.id }) { h ->
            Column {
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(h.item, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("→", color = Accent, fontWeight = FontWeight.ExtraBold)
                    Text(h.home, modifier = Modifier.weight(1.4f).padding(start = 10.dp))
                    TextButton(onClick = { Store.removeHome(h.id) }) { Text("✕", color = Muted) }
                }
                HorizontalDivider(color = Rule)
            }
        }
        item { HomeEntry() }
        title("21 days to automatic", "$streak-day streak")
        item {
            Column {
                Hint("After about three weeks, putting things back stops being a decision. Mark each day nothing landed in a temporary spot.")
                DayGrid(21) { it in s.dp }
                Spacer(Modifier.height(8.dp))
                val on = t in s.dp
                Chip(if (on) "Today: everything is home" else "Mark today: everything is home", filled = on, red = !on) { Store.toggleDp(t) }
            }
        }
    }
}

@Composable
fun HomeEntry() {
    var item by remember { mutableStateOf("") }
    var home by remember { mutableStateOf("") }
    Column(Modifier.padding(top = 8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(item, { item = it }, placeholder = { Text("Item") }, singleLine = true, shape = RectangleShape, modifier = Modifier.weight(1f))
            OutlinedTextField(home, { home = it }, placeholder = { Text("Its home") }, singleLine = true, shape = RectangleShape, modifier = Modifier.weight(1.4f))
        }
        Box(Modifier.padding(top = 8.dp)) {
            RedButton("Add home") {
                if (item.isNotBlank() && home.isNotBlank()) { Store.addHome(item, home); item = ""; home = "" }
            }
        }
    }
}

// ---------------- Shutdown
@Composable
fun ShutdownScreen(s: AppState, go: (String) -> Unit) {
    val t = D.today()
    val tm = D.add(t, 1)
    val c = s.chk(t, "S")
    val ib = s.inbox().size
    val ctx = LocalContext.current
    val steps = SHUT + s.extra.map { Proto(it.t, "", "", "x:" + it.id) }
    val dayN = D.dayN(s.start)
    Screen {
        title("Shutdown protocol", "${c.size} of ${steps.size} · about 12 min")
        item { Hint("Close every open loop, save the state, prepare tomorrow's boot. Same time every evening.") }
        itemsIndexed(steps) { i, p ->
            StepRow(i, p, i in c, { Store.toggle(t, "S", i) }) {
                when {
                    p.k == "process" ->
                        if (ib > 0) Chip("$ib left to process", red = true) { go("capture") }
                        else Text("Command center is empty.", fontWeight = FontWeight.Bold)
                    p.k == "next" -> Entry("Tomorrow's one mission", s.mission[tm] ?: "", "Save") {
                        Store.setMission(tm, it); toast(ctx, "Tomorrow's mission saved")
                    }
                    p.k == "release" -> Text(
                        "The day is closed. Everything that needed to happen has been handled. Tomorrow is set. I am done.",
                        fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.ExtraBold,
                    )
                    p.k.startsWith("x:") -> Chip("Remove step") { Store.removeExtra(p.k.drop(2)) }
                    else -> {}
                }
            }
        }
        if (c.size >= steps.size) item {
            Text("System offline. Rest.", color = Accent, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 16.dp))
        }
        item {
            Column(Modifier.padding(top = 12.dp)) {
                Hint((if (dayN <= 14) "Day $dayN of 14: run it exactly as designed. " else "") + "Changes belong in the weekly calibration.")
                Entry("Add your own step", "", "Add", clear = true) { if (it.isNotBlank()) Store.addExtra(it) }
            }
        }
        title("Schedule & reminders")
        item {
            Column {
                TimeRow("Launch reminder", s.launchAt) { Store.setTimes(launch = it) }
                TimeRow("Shutdown starts", s.shutAt) { Store.setTimes(shut = it) }
                TimeRow("Sunday calibration", s.calAt) { Store.setTimes(calAt = it) }
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Reminder notifications", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Switch(checked = s.remind, onCheckedChange = { Store.setRemind(it) }, colors = SwitchDefaults.colors(checkedTrackColor = Accent))
                }
            }
        }
    }
}

// ---------------- Weekly calibration
@Composable
fun WeeklyScreen(s: AppState) {
    val t = D.today()
    val w = D.planWk()
    val c = s.calFor(w)
    val sun = LocalDate.now().dayOfWeek == DayOfWeek.SUNDAY
    val ctx = LocalContext.current
    Screen {
        title("Weekly calibration", "${c.parts.size} of 4 · about 20 min")
        item { Hint((if (sun) "Planning the week of " else "Week of ") + D.fmt(w) + ". Every Sunday at the same time. This is where the system gets tuned, and nowhere else.") }

        item { PartHead(w, 1, "Terrain map", 1 in c.parts) }
        item { Hint("Layer one: fixed commitments. Layer two: three priorities. Layer three: leave at least 30% empty. That space is where reality goes.") }
        item { WeekStrip(s, c, w) }
        items(c.commit.sortedWith(compareBy({ it.day }, { it.time })), key = { it.id }) { x ->
            Column {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(DAYS[x.day] + (if (x.time.isNotEmpty()) " " + D.hm(x.time) else ""), fontWeight = FontWeight.Bold, modifier = Modifier.width(104.dp))
                    Text(x.t, modifier = Modifier.weight(1f))
                    Text("${fmtH(x.hrs)} h", color = Muted)
                    TextButton(onClick = { Store.editCal(w) { cc -> cc.copy(commit = cc.commit.filter { it.id != x.id }) } }) { Text("✕", color = Muted) }
                }
                HorizontalDivider(color = Rule)
            }
        }
        item { CommitEntry(w) }
        item {
            Column(Modifier.padding(top = 18.dp)) {
                Text("Top 3 priorities for the week", fontWeight = FontWeight.Bold)
                Hint("Not tasks. The three things that would make this week a success whatever else happens.")
                PriEntry(w, c.pri)
            }
        }

        item { PartHead(w, 2, "Elimination round", 2 in c.parts) }
        item {
            Column {
                Hint("One commitment, subscription, obligation or possession that takes more than it gives. Cut it this week, not next month.")
                Entry("What goes this week?", c.elim, "Save") { v -> Store.editCal(w) { it.copy(elim = v.take(120), elimDone = if (v.isBlank()) false else it.elimDone) } }
                if (c.elim.isNotBlank()) {
                    Chip(if (c.elimDone) "Eliminated" else "Mark eliminated", filled = c.elimDone, red = !c.elimDone) {
                        Store.editCal(w) { it.copy(elimDone = !it.elimDone) }
                        if (!c.elimDone) toast(ctx, "Gone. One less source of friction.")
                    }
                }
                val n = s.cal.count { it.key.take(4) == t.take(4) && it.value.elimDone }
                Stats("$n" to "eliminated this year", "52" to "a year at one a week")
            }
        }

        item { PartHead(w, 3, "System audit", 3 in c.parts) }
        item { AuditBlock(s, c, w) }

        item { PartHead(w, 4, "Identity check", 4 in c.parts) }
        item {
            Column {
                Hint("One sentence about who you are becoming. Read it, then ask: did this week's behavior match?")
                Entry("I am someone who...", s.identity, "Save") { v -> Store.update { it.copy(identity = v.take(200)) } }
                if (s.identity.isNotBlank()) {
                    Text(s.identity, fontSize = 22.sp, lineHeight = 27.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(vertical = 10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Chip("Yes, it matched", filled = c.idm == "y") { Store.editCal(w) { it.copy(idm = if (it.idm == "y") "" else "y") } }
                        Chip("There was a gap", filled = c.idm == "n") { Store.editCal(w) { it.copy(idm = if (it.idm == "n") "" else "n") } }
                    }
                }
                if (c.idm == "n") Entry("Where was the gap? That's next week's focus", c.gap, "Save") { v -> Store.editCal(w) { it.copy(gap = v.take(200)) } }
            }
        }
        item {
            Column(Modifier.padding(top = 20.dp)) {
                Text("Plannable hours a day", fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                    listOf(8.0, 10.0, 12.0, 14.0).forEach { h -> Chip(fmtH(h), filled = s.dayHrs == h) { Store.setDayHrs(h) } }
                }
            }
        }
    }
}

fun fmtH(h: Double): String = if (h % 1.0 == 0.0) h.toInt().toString() else h.toString()

@Composable
fun PartHead(w: String, n: Int, name: String, done: Boolean) {
    Column(Modifier.fillMaxWidth().padding(top = 26.dp)) {
        Box(Modifier.fillMaxWidth().height(2.dp).background(Ink))
        Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("$n · $name", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            Chip(if (done) "Done" else "Mark done", filled = done) {
                Store.editCal(w) { it.copy(parts = if (n in it.parts) it.parts - n else it.parts + n) }
            }
        }
    }
}

@Composable
fun WeekStrip(s: AppState, c: Cal, w: String) {
    var tot = 0.0
    Column {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (i in 0..6) {
                val h = c.commit.filter { it.day == i }.sumOf { it.hrs }
                tot += h
                val pct = (h / s.dayHrs).coerceIn(0.0, 1.0).toFloat()
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(DAYS[i], fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("${D.date(D.add(w, i)).dayOfMonth}", fontSize = 12.sp, color = Muted)
                    Box(Modifier.fillMaxWidth().height(110.dp).background(Soft)) {
                        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(pct).background(if (pct > 0.7f) Accent else Ink))
                        Box(Modifier.align(Alignment.TopCenter).padding(top = 33.dp).fillMaxWidth().height(2.dp).background(Accent))
                    }
                    Text("${((1 - pct) * 100).roundToInt()}%", fontSize = 12.sp, color = Muted)
                }
            }
        }
        val free = ((1 - tot / (s.dayHrs * 7)) * 100).roundToInt()
        Text(
            "$free% of the week is margin" + (if (free < 30) ". Below 30%: one disruption will cascade." else ". Red line = 70% full."),
            color = if (free < 30) Accent else Muted, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
        )
    }
}

@Composable
fun CommitEntry(w: String) {
    var day by remember { mutableIntStateOf(0) }
    var time by remember { mutableStateOf("") }
    var txt by remember { mutableStateOf("") }
    var hrs by remember { mutableStateOf("1") }
    val ctx = LocalContext.current
    Column(Modifier.padding(top = 10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            DAYS.forEachIndexed { i, d ->
                Box(
                    Modifier.weight(1f).height(40.dp).border(1.5.dp, Ink)
                        .background(if (day == i) Ink else Color.Transparent).clickable { day = i },
                    contentAlignment = Alignment.Center,
                ) { Text(d.take(2), color = if (day == i) Bg else Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
            }
        }
        OutlinedTextField(
            txt, { txt = it }, placeholder = { Text("Meeting, appointment, deadline") }, singleLine = true,
            shape = RectangleShape, modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
            Chip(if (time.isEmpty()) "Time" else D.hm(time)) { pickTime(ctx, time.ifEmpty { "09:00" }) { time = it } }
            OutlinedTextField(
                hrs, { hrs = it }, label = { Text("Hours") }, singleLine = true, shape = RectangleShape,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.width(96.dp),
            )
            Spacer(Modifier.weight(1f))
            RedButton("Add") {
                if (txt.isNotBlank()) {
                    val h = hrs.toDoubleOrNull()?.takeIf { it > 0 && it <= 16 } ?: 1.0
                    val c = Commit(uid(), day, time, txt.trim().take(100), h)
                    Store.editCal(w) { it.copy(commit = it.commit + c) }
                    txt = ""; time = ""
                }
            }
        }
    }
}

@Composable
fun PriEntry(w: String, pri: List<String>) {
    val v = remember(w, pri) { mutableStateListOf(pri.getOrElse(0) { "" }, pri.getOrElse(1) { "" }, pri.getOrElse(2) { "" }) }
    val ctx = LocalContext.current
    Column {
        for (i in 0..2) {
            OutlinedTextField(
                v[i], { x -> v[i] = x }, placeholder = { Text("Priority ${i + 1}") }, singleLine = true,
                shape = RectangleShape, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            )
        }
        Box(Modifier.padding(top = 6.dp)) {
            RedButton("Save priorities") {
                val list = v.map { it.trim().take(120) }
                Store.editCal(w) { it.copy(pri = list) }
                toast(ctx, "Week's priorities saved")
            }
        }
    }
}

@Composable
fun AuditBlock(s: AppState, c: Cal, w: String) {
    val t = D.today()
    val last = (0..6).map { D.add(t, -it) }
    fun full(d: String, m: String, n: Int) = s.chk(d, m).size >= n
    val ln = last.count { full(it, "L", 5) }
    val sn = last.count { full(it, "S", s.nShut()) }
    val dp = last.count { it in s.dp }
    val capd = s.tasks.count { val a = it.at; a != null && a >= last[6] }
    val left = s.inbox().size
    val rate = DoubleArray(7)
    val cnt = IntArray(7)
    for (i in 1..28) {
        val d = D.add(t, -i)
        val k = D.date(d).dayOfWeek.value - 1
        cnt[k]++
        if (full(d, "L", 5)) rate[k] += 1.0
    }
    val r = (0..6).map { if (cnt[it] > 0) rate[it] / cnt[it] else 1.0 }
    val worst = r.indices.minByOrNull { r[it] } ?: 0
    Column {
        Hint("Is each module still working? If one weakened, find why and make one small tweak. Not a redesign.")
        Stats("$capd" to "captured, 7 days", "$ln/7" to "full launches", "$sn/7" to "full shutdowns", "$dp/7" to "all home")
        Text(
            if (r[worst] < 1.0) "Launch is weakest on ${DAYS[worst]} over the last 4 weeks. Look for something structural that day, like an early meeting."
            else "Launch completion by weekday, last 4 weeks.",
            fontSize = 14.sp, color = Muted, modifier = Modifier.padding(top = 12.dp),
        )
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            r.forEachIndexed { i, v ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(DAYS[i], fontSize = 12.sp, color = if (i == worst && v < 1.0) Accent else Muted)
                    Bar(v.toFloat(), 6.dp)
                }
            }
        }
        listOf(
            "cc" to "Command center used consistently?" + (if (left > 0) " ($left unprocessed)" else ""),
            "launch" to "Launch sequence running every morning?",
            "cockpit" to "Cockpit staying clean?",
            "shut" to "Shutdown completing every evening?",
        ).forEach { (k, label) ->
            Column(Modifier.padding(vertical = 6.dp)) {
                Text(label)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                    Chip("Working", filled = c.audit[k] == "y") { Store.editCal(w) { it.copy(audit = it.audit + (k to (if (it.audit[k] == "y") "" else "y"))) } }
                    Chip("Weakened", filled = c.audit[k] == "n") { Store.editCal(w) { it.copy(audit = it.audit + (k to (if (it.audit[k] == "n") "" else "n"))) } }
                }
            }
        }
        Entry("One structural tweak for next week", c.tweak, "Save") { v -> Store.editCal(w) { it.copy(tweak = v.take(200)) } }
    }
}
