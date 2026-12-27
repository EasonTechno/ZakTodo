package com.zaktodo.shared

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.zaktodo.shared.domain.ZakDates
import com.zaktodo.shared.platform.InAppNotifications

/** 响铃时由 AlarmManager 触发的广播：发送本地通知。 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getStringExtra(EXTRA_ID) ?: return
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "任务提醒"
        val due = intent.getLongExtra(EXTRA_DUE, 0L)
        val body = if (due > 0) "截止时间：${ZakDates.formatDue(due, true)}" else "记得完成这个任务"
        AndroidReminders.post(context, taskId, title, body)
        InAppNotifications.listener?.invoke(title, body)
    }

    companion object {
        const val EXTRA_ID = "zaktodo_task_id"
        const val EXTRA_TITLE = "zaktodo_task_title"
        const val EXTRA_DUE = "zaktodo_task_due"
    }
}

/** Android 本地通知与 AlarmManager 调度。 */
object AndroidReminders {
    const val CHANNEL_ID = "zaktodo_reminders"
    private const val PREFS = "zaktodo_reminders"
    private const val KEY_IDS = "scheduled_ids"
    private const val FLAG_NO_CREATE_MUTABLE = PendingIntent.FLAG_NO_CREATE

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(CHANNEL_ID, "任务提醒", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "ZakTodo 截止与自定义提醒"
                    enableVibration(true)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    private fun pendingIntent(context: Context, taskId: String, title: String = "", due: Long = 0L, create: Boolean = true): PendingIntent? {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = "com.zaktodo.REMINDER"
            putExtra(ReminderReceiver.EXTRA_ID, taskId)
            if (title.isNotEmpty()) putExtra(ReminderReceiver.EXTRA_TITLE, title)
            putExtra(ReminderReceiver.EXTRA_DUE, due)
        }
        if (create) {
            return PendingIntent.getBroadcast(context, taskId.hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }
        return PendingIntent.getBroadcast(context, taskId.hashCode(), intent, FLAG_NO_CREATE_MUTABLE or PendingIntent.FLAG_IMMUTABLE)
    }

    fun reschedule(context: Context, tasks: List<com.zaktodo.shared.model.Task>, enabled: Boolean) {
        val am = context.getSystemService(android.app.AlarmManager::class.java) ?: return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val oldIds = prefs.getStringSet(KEY_IDS, emptySet()) ?: emptySet()
        oldIds.forEach { id -> cancel(context, id) }
        val now = System.currentTimeMillis()
        val newIds = mutableSetOf<String>()
        if (enabled) {
            ensureChannel(context)
            tasks.forEach { task ->
                val remindAt = task.remindAt
                if (remindAt != null && remindAt > now) {
                    val pi = pendingIntent(context, task.id, task.title, task.dueAt ?: 0L) ?: return@forEach
                    runCatching { am.setAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, remindAt, pi) }
                    newIds += task.id
                }
            }
        }
        prefs.edit().putStringSet(KEY_IDS, newIds).apply()
    }

    private fun cancel(context: Context, taskId: String) {
        val am = context.getSystemService(android.app.AlarmManager::class.java) ?: return
        val pi = pendingIntent(context, taskId, create = false) ?: return
        am.cancel(pi)
        pi.cancel()
    }

    fun post(context: Context, id: String, title: String, body: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        ensureChannel(context)
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val contentIntent = launch?.let {
            PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }
        val icon = if (AndroidBridge.smallIconRes != 0) AndroidBridge.smallIconRes else android.R.drawable.ic_dialog_info
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(icon)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .apply { if (contentIntent != null) setContentIntent(contentIntent) }
            .build()
        runCatching { nm.notify(id.hashCode(), notification) }
    }
}
