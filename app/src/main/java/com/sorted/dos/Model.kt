package com.sorted.dos

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.UUID

@Serializable
data class Task(
    val id: String,
    val t: String,
    val list: String = "inbox",   // inbox | today | later | waiting
    val date: String? = null,
    val who: String = "",
    val done: Boolean = false,
    val doneAt: String? = null,
    val at: String? = null,
)

@Serializable data class Home(val id: String, val item: String, val home: String)
@Serializable data class Step(val id: String, val t: String)
@Serializable data class Commit(val id: String, val day: Int, val time: String = "", val t: String, val hrs: Double = 1.0)

@Serializable
data class Cal(
    val commit: List<Commit> = emptyList(),
    val pri: List<String> = listOf("", "", ""),
    val elim: String = "",
    val elimDone: Boolean = false,
    val audit: Map<String, String> = emptyMap(),
    val tweak: String = "",
    val idm: String = "",
    val gap: String = "",
    val parts: Set<Int> = emptySet(),
)

@Serializable
data class AppState(
    val tasks: List<Task> = emptyList(),
    val mission: Map<String, String> = emptyMap(),
    val anchor: Map<String, String> = emptyMap(),
    val wake: Map<String, Long> = emptyMap(),
    val checks: Map<String, Set<Int>> = emptyMap(),
    val cockpit: Set<String> = emptySet(),
    val homes: List<Home> = emptyList(),
    val dp: Set<String> = emptySet(),
    val extra: List<Step> = emptyList(),
    val cal: Map<String, Cal> = emptyMap(),
    val identity: String = "",
    val start: String = "",
    val launchAt: String = "06:30",
    val shutAt: String = "21:00",
    val calAt: String = "18:00",
    val dayHrs: Double = 10.0,
    val remind: Boolean = true,
)

object D {
    private val fmtDay = DateTimeFormatter.ofPattern("EEE, MMM d")
    private val fmtClock = DateTimeFormatter.ofPattern("h:mm a")
    private val fmtHm = DateTimeFormatter.ofPattern("HH:mm")
    fun today(): String = LocalDate.now().toString()
    fun date(k: String): LocalDate = LocalDate.parse(k)
    fun add(k: String, n: Int): String = LocalDate.parse(k).plusDays(n.toLong()).toString()
    fun planWk(): String {
        val t = LocalDate.now()
        return if (t.dayOfWeek == DayOfWeek.SUNDAY) t.plusDays(1).toString()
        else t.minusDays((t.dayOfWeek.value - 1).toLong()).toString()
    }
    fun fmt(k: String): String = date(k).format(fmtDay)
    fun nice(k: String): String {
        val t = today()
        return when (k) {
            t -> "Today"
            add(t, 1) -> "Tomorrow"
            else -> fmt(k)
        }
    }
    fun clock(ms: Long): String = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalTime().format(fmtClock)
    fun hm(s: String): String = runCatching { LocalTime.parse(s).format(fmtClock) }.getOrDefault(s)
    fun nowHm(): String = LocalTime.now().format(fmtHm)
    fun dayN(start: String): Long = runCatching { ChronoUnit.DAYS.between(date(start), LocalDate.now()) + 1 }.getOrDefault(1)
}

fun uid(): String = UUID.randomUUID().toString().take(8)
val DAYS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

data class Proto(val t: String, val dur: String, val d: String, val k: String = "")

val LAUNCH = listOf(
    Proto("Make the bed", "90 sec", "The first finished task tells your brain today is a day things get done."),
    Proto("Glass of water", "10 sec", "You've gone 7 to 8 hours without water. Rehydrate first."),
    Proto("Review today's mission", "30 sec", "The one priority you wrote last night. Not email, not notifications.", "mission"),
    Proto("Set a visual anchor", "15 sec", "One physical object in your workspace that stands for the mission: a sticky note, a book, a printout.", "anchor"),
    Proto("Begin the mission", "within 60 min", "Start within an hour of waking, before any outside input reaches you.", "begin"),
)

val SHUT = listOf(
    Proto("Process the command center", "2 min", "Do, defer, delegate or delete every item. Nothing survives to tomorrow.", "process"),
    Proto("Write tomorrow's mission", "30 sec", "One sentence. Not three things, not a list. One mission.", "next"),
    Proto("Set out tomorrow's clothes", "30 sec", "The complete outfit, shoes included. Removes the morning's first decision."),
    Proto("Cockpit reset", "5 min", "Walk through your space and return every object to its home. Kitchen counter, desk, living room, bathroom."),
    Proto("Digital shutdown", "30 sec", "Close every app on the computer. Phone on silent, across the room, not on the nightstand."),
    Proto("The release statement", "10 sec", "Say it out loud, not in your head. After this the system is offline.", "release"),
)

val COCKPIT = listOf(
    "Desk" to listOf(
        "desk1" to "Clear every surface, then put back only what you use 3+ times a week",
        "desk2" to "Desk holds three things max: computer, command center, visual anchor",
    ),
    "Bedroom & closet" to listOf(
        "bed1" to "Nightstand: command center, glass of water, lamp. Nothing else",
        "clo1" to "Front rack holds only clothes you wear; move anything unworn for 90 days",
        "clo2" to "Keep 7 to 10 outfits that all fit and all work",
    ),
    "Kitchen & bathroom" to listOf(
        "kit1" to "Counter cleared; only daily-use appliances stay out",
        "kit2" to "Pantry: daily-use items at eye level, the rest higher or lower",
        "bath1" to "Bathroom counter: daily-use items only",
    ),
    "Phone & computer" to listOf(
        "ph1" to "Delete every app you haven't opened in 30 days",
        "ph2" to "Social media off the home screen; home screen is for production",
        "pc1" to "Zero files on the desktop, everything in folders",
        "pc2" to "Email processed to zero at fixed times, not watched all day",
        "pc3" to "Five browser tabs open at most",
    ),
)

fun AppState.inbox() = tasks.filter { it.list == "inbox" }
fun AppState.chk(d: String, m: String): Set<Int> = checks["$d:$m"] ?: emptySet()
fun AppState.nShut() = SHUT.size + extra.size
fun AppState.calFor(w: String): Cal = cal[w] ?: Cal()
fun AppState.mapTask(id: String, f: (Task) -> Task) = copy(tasks = tasks.map { if (it.id == id) f(it) else it })

fun AppState.normalized(): AppState {
    val t = D.today()
    val cut = D.add(t, -35)
    val old = D.add(t, -60)
    val ts = tasks.map {
        val d = it.date
        if (it.list == "later" && (d == null || d <= t)) it.copy(list = "today") else it
    }.filter {
        val da = it.doneAt
        !(it.done && da != null && da < cut)
    }
    return copy(
        tasks = ts,
        checks = checks.filterKeys { it.take(10) >= old },
        mission = mission.filterKeys { it >= old },
        anchor = anchor.filterKeys { it >= old },
        wake = wake.filterKeys { it >= old },
        dp = dp.filter { it >= old }.toSet(),
        cal = cal.filterKeys { it >= D.add(t, -70) },
    )
}

object Store {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private var file: File? = null
    private var app: Context? = null
    var state by mutableStateOf(AppState())
        private set

    fun init(ctx: Context) {
        if (file != null) return
        app = ctx.applicationContext
        val f = File(ctx.applicationContext.filesDir, "sorted.json")
        file = f
        state = if (f.exists()) runCatching { json.decodeFromString<AppState>(f.readText()) }.getOrElse { fresh() } else fresh()
        if (state.start.isEmpty()) state = state.copy(start = D.today())
        state = state.normalized()
    }

    private fun fresh() = AppState(
        start = D.today(),
        homes = listOf(
            "Keys" to "Bowl by the door", "Wallet" to "Next to the keys", "Bag" to "Hook by the door", "Notebook" to "Nightstand",
        ).map { (i, h) -> Home(uid(), i, h) },
    )

    fun refresh() { state = state.normalized(); save() }

    fun update(f: (AppState) -> AppState) {
        state = f(state).normalized()
        save()
    }

    private fun save() {
        val f = file ?: return
        runCatching { f.writeText(json.encodeToString(AppState.serializer(), state)) }
        app?.let { SortedWidget.refresh(it) }
    }

    // ---- tasks
    fun capture(text: String) {
        if (text.isBlank()) return
        update { it.copy(tasks = it.tasks + Task(uid(), text.trim().take(300), "inbox", at = D.today())) }
    }
    fun toggleDone(id: String) {
        val t = D.today()
        update { s -> s.mapTask(id) {
            val d = !it.done
            it.copy(done = d, doneAt = if (d) t else null, list = if (it.list == "waiting" && d) "today" else it.list)
        } }
    }
    fun doNow(id: String) = update { s -> s.mapTask(id) { it.copy(list = "today", done = true, doneAt = D.today()) } }
    fun deferTo(id: String, d: String) = update { s ->
        s.mapTask(id) { it.copy(date = d, list = if (d <= D.today()) "today" else "later", done = false, doneAt = null) }
    }
    fun delegate(id: String, who: String) = update { s -> s.mapTask(id) { it.copy(list = "waiting", who = who.trim().take(60)) } }
    fun toInbox(id: String) = update { s -> s.mapTask(id) { it.copy(list = "inbox", date = null, who = "") } }
    fun delete(id: String) = update { s -> s.copy(tasks = s.tasks.filter { it.id != id }) }

    // ---- daily
    fun setMission(day: String, v: String) = update { s ->
        s.copy(mission = if (v.isBlank()) s.mission - day else s.mission + (day to v.trim().take(200)))
    }
    fun setAnchor(day: String, v: String) = update { s ->
        s.copy(anchor = if (v.isBlank()) s.anchor - day else s.anchor + (day to v.trim().take(40)))
    }
    fun toggle(d: String, m: String, i: Int) = update { s ->
        val k = "$d:$m"
        val c = s.checks[k] ?: emptySet()
        val nc = if (i in c) c - i else c + i
        var n = s.copy(checks = s.checks + (k to nc))
        if (m == "L" && i in nc && d !in n.wake) n = n.copy(wake = n.wake + (d to System.currentTimeMillis()))
        n
    }
    fun toggleCockpit(id: String) = update { s -> s.copy(cockpit = if (id in s.cockpit) s.cockpit - id else s.cockpit + id) }
    fun addHome(item: String, home: String) = update { s -> s.copy(homes = s.homes + Home(uid(), item.trim().take(60), home.trim().take(80))) }
    fun removeHome(id: String) = update { s -> s.copy(homes = s.homes.filter { it.id != id }) }
    fun toggleDp(d: String) = update { s -> s.copy(dp = if (d in s.dp) s.dp - d else s.dp + d) }
    fun addExtra(t: String) = update { s -> s.copy(extra = s.extra + Step(uid(), t.trim().take(120))) }
    fun removeExtra(id: String) = update { s -> s.copy(extra = s.extra.filter { it.id != id }) }

    // ---- settings
    fun setTimes(launch: String? = null, shut: String? = null, calAt: String? = null) {
        update { s -> s.copy(launchAt = launch ?: s.launchAt, shutAt = shut ?: s.shutAt, calAt = calAt ?: s.calAt) }
        app?.let { Reminders.schedule(it) }
    }
    fun setRemind(on: Boolean) {
        update { it.copy(remind = on) }
        app?.let { Reminders.schedule(it) }
    }
    fun setDayHrs(h: Double) = update { it.copy(dayHrs = h.coerceIn(1.0, 20.0)) }

    // ---- weekly
    fun editCal(w: String, f: (Cal) -> Cal) = update { s -> s.copy(cal = s.cal + (w to f(s.calFor(w)))) }
}
