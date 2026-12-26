package com.example.util

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.RecurringExpense
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class ReminderSettings(
    val dailyEnabled: Boolean = false,
    val dailyHour: Int = 20,
    val billEnabled: Boolean = false
)

object ReminderHelper {
    private const val PREFS_NAME = "sakutahun_reminders"
    private const val KEY_DAILY_ENABLED = "daily_enabled"
    private const val KEY_DAILY_HOUR = "daily_hour"
    private const val KEY_BILL_ENABLED = "bill_enabled"
    private const val KEY_RECURRING_CACHE = "recurring_cache"

    const val CHANNEL_ID = "sakutahun_reminders_channel"
    const val ACTION_DAILY = "com.example.action.DAILY_REMINDER"
    const val ACTION_BILL = "com.example.action.BILL_REMINDER"
    private const val REQ_DAILY = 4101
    private const val REQ_BILL = 4102

    fun loadSettings(context: Context): ReminderSettings {
        val p = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return ReminderSettings(
            dailyEnabled = p.getBoolean(KEY_DAILY_ENABLED, false),
            dailyHour = p.getInt(KEY_DAILY_HOUR, 20),
            billEnabled = p.getBoolean(KEY_BILL_ENABLED, false)
        )
    }

    fun cacheRecurringBills(context: Context, list: List<RecurringExpense>) {
        val arr = JSONArray()
        list.filter { it.active }.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("title", item.title)
                    put("amount", item.amount)
                    put("dueDay", item.dueDay)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_RECURRING_CACHE, arr.toString())
            .apply()
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Pengingat SakuTahun",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Pengingat catat pengeluaran harian dan jatuh tempo tagihan rutin."
            }
            val nm = context.getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    fun updateDailyReminder(context: Context, enabled: Boolean, hour: Int) {
        val clampedHour = hour.coerceIn(6, 23)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DAILY_ENABLED, enabled)
            .putInt(KEY_DAILY_HOUR, clampedHour)
            .apply()
        ensureChannel(context)
        val alarm = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = buildPendingIntent(context, ACTION_DAILY, REQ_DAILY)
        if (!enabled) {
            alarm.cancel(pi)
            return
        }
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, clampedHour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        alarm.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pi
        )
    }

    fun updateBillReminder(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_BILL_ENABLED, enabled)
            .apply()
        ensureChannel(context)
        val alarm = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = buildPendingIntent(context, ACTION_BILL, REQ_BILL)
        if (!enabled) {
            alarm.cancel(pi)
            return
        }
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 8)
            set(Calendar.MINUTE, 30)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        alarm.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pi
        )
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showNotification(context: Context, id: Int, title: String, message: String) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            id,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
        }
    }

    fun getDueBillsMessage(context: Context): String? {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_RECURRING_CACHE, null) ?: return null
        val calToday = Calendar.getInstance()
        val today = calToday.get(Calendar.DAY_OF_MONTH)
        val todayMax = calToday.getActualMaximum(Calendar.DAY_OF_MONTH)
        val calTomorrow = (calToday.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        val tomorrow = calTomorrow.get(Calendar.DAY_OF_MONTH)
        val tomorrowMax = calTomorrow.getActualMaximum(Calendar.DAY_OF_MONTH)
        val dueTitles = mutableListOf<String>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val due = obj.optInt("dueDay", -1)
                val title = obj.optString("title", "")
                val amt = obj.optLong("amount", 0L)
                if (title.isNotBlank() && due in 1..31) {
                    val effectiveToday = due.coerceAtMost(todayMax)
                    val effectiveTomorrow = due.coerceAtMost(tomorrowMax)
                    when {
                        effectiveToday == today -> {
                            dueTitles += "$title (${Formatters.rupiahCompact(amt)}, hari ini)"
                        }
                        effectiveTomorrow == tomorrow -> {
                            dueTitles += "$title (${Formatters.rupiahCompact(amt)}, besok)"
                        }
                    }
                }
            }
        } catch (_: Exception) {
            return null
        }
        return if (dueTitles.isEmpty()) null
        else "Tagihan rutin mendekati jatuh tempo: ${dueTitles.joinToString(", ")}."
    }

    private fun buildPendingIntent(context: Context, action: String, reqCode: Int): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ReminderHelper.ACTION_DAILY -> {
                ReminderHelper.showNotification(
                    context,
                    id = 5101,
                    title = "Waktunya catat pengeluaran hari ini",
                    message = "Sisihkan 1 menit di SakuTahun supaya evaluasi bulanan tetap akurat."
                )
            }
            ReminderHelper.ACTION_BILL -> {
                val msg = ReminderHelper.getDueBillsMessage(context)
                if (msg != null) {
                    ReminderHelper.showNotification(
                        context,
                        id = 5102,
                        title = "Pengingat Tagihan Rutin",
                        message = msg
                    )
                }
            }
        }
    }
}
