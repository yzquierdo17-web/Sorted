@file:OptIn(ExperimentalMaterial3Api::class)

package com.sorted.dos

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter

val TABS = listOf(
    "today" to "Today", "capture" to "Command center", "launch" to "Launch",
    "cockpit" to "Cockpit", "shutdown" to "Shutdown", "week" to "Weekly",
)

class MainActivity : ComponentActivity() {
    private var startTab by mutableStateOf("today")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        Reminders.ensureChannel(this)
        Reminders.schedule(this)
        startTab = intent?.getStringExtra("tab") ?: "today"
        setContent { SortedTheme { App(startTab) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra("tab")?.let { startTab = it }
    }

    override fun onResume() {
        super.onResume()
        Store.refresh()
    }
}

@Composable
fun App(start: String) {
    var tab by rememberSaveable { mutableStateOf(start) }
    LaunchedEffect(start) { tab = start }
    val s = Store.state
    val ctx = LocalContext.current
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) perm.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Header(s)
            val ib = s.inbox().size
            ScrollableTabRow(
                selectedTabIndex = TABS.indexOfFirst { it.first == tab }.coerceAtLeast(0),
                edgePadding = 8.dp,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = Ink,
            ) {
                TABS.forEach { (k, l) ->
                    Tab(
                        selected = tab == k, onClick = { tab = k },
                        text = { Text(if (k == "capture" && ib > 0) "$l · $ib" else l, fontWeight = FontWeight.Bold) },
                    )
                }
            }
            CaptureBar()
            Banner(s) { tab = it }
            Box(Modifier.weight(1f)) {
                when (tab) {
                    "capture" -> CommandScreen(s)
                    "launch" -> LaunchScreen(s)
                    "cockpit" -> CockpitScreen(s)
                    "shutdown" -> ShutdownScreen(s) { tab = it }
                    "week" -> WeeklyScreen(s)
                    else -> TodayScreen(s)
                }
            }
        }
    }
}

@Composable
fun Header(s: AppState) {
    val t = D.today()
    val done = s.chk(t, "L").size + s.chk(t, "S").size
    val tot = 5 + s.nShut()
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 10.dp, bottom = 6.dp)) {
        Box(Modifier.fillMaxWidth().height(6.dp).background(Ink))
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text("Sorted", fontSize = 38.sp, lineHeight = 40.sp, fontWeight = FontWeight.ExtraBold)
                Text(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM d")), fontWeight = FontWeight.SemiBold)
            }
            Column(Modifier.width(140.dp), horizontalAlignment = Alignment.End) {
                Text("$done of $tot steps today", fontSize = 13.sp, color = Muted)
                Spacer(Modifier.height(4.dp))
                Bar(done.toFloat() / tot)
            }
        }
    }
}

@Composable
fun CaptureBar() {
    val ctx = LocalContext.current
    var v by remember { mutableStateOf("") }
    val go = {
        if (v.isNotBlank()) {
            Store.capture(v)
            v = ""
            toast(ctx, "Captured. It's safe now.")
        }
    }
    Row(
        Modifier.fillMaxWidth().background(Soft).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            v, { v = it }, placeholder = { Text("Capture anything") }, singleLine = true,
            shape = RectangleShape, modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, capitalization = KeyboardCapitalization.Sentences),
            keyboardActions = KeyboardActions(onDone = { go() }),
        )
        Spacer(Modifier.width(8.dp))
        RedButton("Capture") { go() }
    }
}

@Composable
fun Banner(s: AppState, go: (String) -> Unit) {
    val now by produceState(D.nowHm()) {
        while (true) {
            delay(30_000)
            value = D.nowHm()
        }
    }
    val t = D.today()
    val late = now >= s.shutAt && s.chk(t, "S").size < s.nShut()
    val sun = LocalDate.now().dayOfWeek == DayOfWeek.SUNDAY && now >= s.calAt && s.calFor(D.planWk()).parts.size < 4
    if (!late && !sun) return
    val ib = s.inbox().size
    val msg = when {
        late && ib > 0 -> "Shutdown time. $ib in the command center. Nothing survives overnight."
        late -> "Shutdown time. Close the day and set tomorrow's mission."
        else -> "Sunday calibration. 20 minutes to tune next week."
    }
    Row(
        Modifier.fillMaxWidth().background(Accent).padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(msg, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f))
        TextButton(onClick = { go(if (late) "shutdown" else "week") }) {
            Text(if (late) "Run" else "Start", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

class CaptureActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        val shared = if (intent?.action == Intent.ACTION_SEND) intent.getStringExtra(Intent.EXTRA_TEXT) ?: "" else ""
        setContent {
            SortedTheme {
                var v by remember { mutableStateOf(shared) }
                val fr = remember { FocusRequester() }
                LaunchedEffect(Unit) { runCatching { fr.requestFocus() } }
                val save = {
                    if (v.isNotBlank()) {
                        Store.capture(v)
                        toast(this@CaptureActivity, "Captured. It's safe now.")
                    }
                    finish()
                }
                AlertDialog(
                    onDismissRequest = { finish() },
                    shape = RectangleShape,
                    title = { Text("Capture", fontWeight = FontWeight.ExtraBold) },
                    text = {
                        OutlinedTextField(
                            v, { v = it }, placeholder = { Text("Don't sort it. Just get it out.") },
                            shape = RectangleShape, modifier = Modifier.fillMaxWidth().focusRequester(fr),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, capitalization = KeyboardCapitalization.Sentences),
                            keyboardActions = KeyboardActions(onDone = { save() }),
                        )
                    },
                    confirmButton = { RedButton("Capture") { save() } },
                    dismissButton = { TextButton(onClick = { finish() }) { Text("Cancel", color = Ink) } },
                )
            }
        }
    }
}
