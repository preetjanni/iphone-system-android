package com.preetjani.iphonesystem.util

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.preetjani.iphonesystem.AlarmReceiver
import com.preetjani.iphonesystem.R
import com.preetjani.iphonesystem.ReminderReceiver
import com.preetjani.iphonesystem.data.Prefs
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class AlarmItem(val id: Int, val hour: Int, val minute: Int, val label: String, val enabled: Boolean)
data class ReminderItem(val id: Int, val title: String, val dueMillis: Long, val done: Boolean)

object Alarms {
    fun loadAlarms(context: Context): List<AlarmItem> {
        val arr = Prefs.getJsonArray(context, "alarms")
        val out = mutableListOf<AlarmItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                AlarmItem(
                    o.optInt("id"), o.optInt("hour"), o.optInt("minute"),
                    o.optString("label", "Alarm"), o.optBoolean("enabled", true),
                )
            )
        }
        return out.sortedWith(compareBy({ it.hour }, { it.minute }))
    }

    fun saveAlarms(context: Context, alarms: List<AlarmItem>) {
        val arr = JSONArray()
        for (a in alarms) {
            arr.put(JSONObject().apply {
                put("id", a.id); put("hour", a.hour); put("minute", a.minute)
                put("label", a.label); put("enabled", a.enabled)
            })
        }
        Prefs.putJsonArray(context, "alarms", arr)
        alarms.forEach { if (it.enabled) scheduleAlarm(context, it) else cancelAlarm(context, it.id) }
    }

    fun nextTriggerMillis(hour: Int, minute: Int): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    private fun alarmPendingIntent(context: Context, alarm: AlarmItem): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("alarm_id", alarm.id)
            putExtra("alarm_label", alarm.label)
        }
        return PendingIntent.getBroadcast(
            context, alarm.id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun scheduleAlarm(context: Context, alarm: AlarmItem) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val trigger = nextTriggerMillis(alarm.hour, alarm.minute)
        val pi = alarmPendingIntent(context, alarm)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pi)
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pi)
            }
        }
    }

    fun cancelAlarm(context: Context, id: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context, id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        am.cancel(pi)
    }

    fun loadReminders(context: Context): List<ReminderItem> {
        val arr = Prefs.getJsonArray(context, "reminders")
        val out = mutableListOf<ReminderItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                ReminderItem(
                    o.optInt("id"), o.optString("title"),
                    o.optLong("due"), o.optBoolean("done", false),
                )
            )
        }
        return out.sortedWith(compareBy({ it.done }, { it.dueMillis }))
    }

    fun saveReminders(context: Context, reminders: List<ReminderItem>) {
        val arr = JSONArray()
        for (r in reminders) {
            arr.put(JSONObject().apply {
                put("id", r.id); put("title", r.title)
                put("due", r.dueMillis); put("done", r.done)
            })
        }
        Prefs.putJsonArray(context, "reminders", arr)
        reminders.forEach { r ->
            if (!r.done && r.dueMillis > System.currentTimeMillis()) scheduleReminder(context, r)
            else cancelReminder(context, r.id)
        }
    }

    private fun scheduleReminder(context: Context, reminder: ReminderItem) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("reminder_id", reminder.id)
            putExtra("reminder_title", reminder.title)
        }
        val pi = PendingIntent.getBroadcast(
            context, 100000 + reminder.id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.dueMillis, pi)
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.dueMillis, pi)
            }
        }
    }

    private fun cancelReminder(context: Context, id: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(
            context, 100000 + id, Intent(context, ReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        am.cancel(pi)
    }

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel("alarms", "Alarms", NotificationManager.IMPORTANCE_HIGH)
        )
        nm.createNotificationChannel(
            NotificationChannel("reminders", "Reminders", NotificationManager.IMPORTANCE_HIGH)
        )
        nm.createNotificationChannel(
            NotificationChannel("lock", "Lock Screen", NotificationManager.IMPORTANCE_LOW)
        )
    }

    fun notifyReminder(context: Context, id: Int, title: String) {
        ensureChannels(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notification = NotificationCompat.Builder(context, "reminders")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Reminder")
            .setContentText(title)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        runCatching { nm.notify(200000 + id, notification) }
    }

    fun rescheduleAll(context: Context) {
        loadAlarms(context).filter { it.enabled }.forEach { scheduleAlarm(context, it) }
        loadReminders(context)
            .filter { !it.done && it.dueMillis > System.currentTimeMillis() }
            .forEach { scheduleReminder(context, it) }
    }
}
