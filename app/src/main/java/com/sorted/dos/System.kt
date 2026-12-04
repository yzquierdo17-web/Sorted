package com.sorted.dos

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.RemoteViews
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object Reminders {
    const val CH = "dos"

    fun ensureChannel(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CH) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CH, "Daily system", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Launch, shutdown and weekly calibration reminders"
                }
            )
        }
    }

    private fun pi(ctx: Context, id: Int): PendingIntent = PendingIntent.getBroadcast(
        ctx, id, Intent(ctx, ReminderReceiver::class.java).putExtra("kind", id),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    fun schedule(ctx: Context) {
        val s = Store.state
        val am = ctx.getSystemService(AlarmManager::class.java)
        for (id in 0..2) am.cancel(pi(ctx, id))
        if (!s.remind) return
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next(s.launchAt, false), pi(ctx, 0))
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next(s.shutAt, false), pi(ctx, 1))
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next(s.calAt, true), pi(ctx, 2))
    }

    private fun next(hm: String, sunday: Boolean): Long {
        val tm = runCatching { LocalTime.parse(hm) }.getOrDefault(LocalTime.of(9, 0))
        val now = LocalDateTime.now()
        var dt = LocalDate.now().atTime(tm)
        if (sunday) {
            while (dt.dayOfWeek != DayOfWeek.SUNDAY || !dt.isAfter(now)) dt = dt.plusDays(1)
        } else if (!dt.isAfter(now)) {
            dt = dt.plusDays(1)
        }
        return dt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Store.init(ctx)
        Reminders.ensureChannel(ctx)
        val s = Store.state
        val t = D.today()
        val kind = intent.getIntExtra("kind", 0)
        val ib = s.inbox().size
        val (title, body, tab) = when (kind) {
            0 -> Triple("Launch sequence", s.mission[t]?.let { "Bed, water, then your mission: $it" } ?: "Bed, water, mission, anchor, begin.", "launch")
            1 -> Triple(
                "Shutdown protocol",
                if (ib > 0) "$ib in the command center. Nothing survives overnight." else "Write tomorrow's mission and close the day.",
                "shutdown",
            )
            else -> Triple("Weekly calibration", "20 minutes: terrain map, elimination, audit, identity.", "week")
        }
        val open = PendingIntent.getActivity(
            ctx, 10 + kind,
            Intent(ctx, MainActivity::class.java).putExtra("tab", tab)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = Notification.Builder(ctx, Reminders.CH)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        val allowed = Build.VERSION.SDK_INT < 33 ||
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (allowed) ctx.getSystemService(NotificationManager::class.java).notify(100 + kind, n)
        Reminders.schedule(ctx)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Store.init(ctx)
        Reminders.schedule(ctx)
    }
}

class SortedWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, m: AppWidgetManager, ids: IntArray) {
        Store.init(ctx)
        Store.refresh()
        ids.forEach { m.updateAppWidget(it, views(ctx)) }
    }

    companion object {
        fun views(ctx: Context): RemoteViews {
            val s = Store.state
            val t = D.today()
            val v = RemoteViews(ctx.packageName, R.layout.widget_sorted)
            v.setTextViewText(R.id.w_mission, s.mission[t] ?: "No mission yet. Tap to write one.")
            v.setTextViewText(
                R.id.w_meta,
                "${s.inbox().size} to process · Launch ${s.chk(t, "L").size}/5 · Shutdown ${s.chk(t, "S").size}/${s.nShut()}",
            )
            v.setOnClickPendingIntent(
                R.id.w_root,
                PendingIntent.getActivity(
                    ctx, 1, Intent(ctx, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            )
            v.setOnClickPendingIntent(
                R.id.w_capture,
                PendingIntent.getActivity(
                    ctx, 2,
                    Intent(ctx, CaptureActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            )
            return v
        }

        fun refresh(ctx: Context) {
            val m = AppWidgetManager.getInstance(ctx)
            val ids = m.getAppWidgetIds(ComponentName(ctx, SortedWidget::class.java))
            ids.forEach { m.updateAppWidget(it, views(ctx)) }
        }
    }
}
