package com.zaktodo.shared.platform

import com.zaktodo.shared.data.DesktopLocalDatabase
import com.zaktodo.shared.data.LocalDatabase
import com.zaktodo.shared.domain.ZakDates
import com.zaktodo.shared.model.Task
import java.awt.FileDialog
import java.awt.Frame
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit
import javax.swing.SwingUtilities

actual fun createZakPlatform(): ZakPlatform = DesktopZakPlatform()

private class DesktopZakPlatform : ZakPlatform {
    override val isDesktop: Boolean = true
    override val platformName: String = "Desktop"
    override val defaultServerUrl: String = "http://localhost:3002"
    override val notificationsAvailable: Boolean = true
    override val softwareRenderer: Boolean = false

    override fun createLocalDatabase(): LocalDatabase = DesktopLocalDatabase(DesktopLocalDatabase.defaultPath())

    override fun rescheduleReminders(tasks: List<Task>, enabled: Boolean) = DesktopReminders.reschedule(tasks, enabled)

    override fun notifyNow(title: String, body: String) = DesktopReminders.notify(title, body)

    override fun requestNotificationPermission() = Unit

    override fun copyToClipboard(text: String) {
        runCatching { Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null) }
    }

    override fun exportJson(fileName: String, content: String): String {
        val home = System.getProperty("user.home")
        val downloads = File(home, "Downloads")
        val dir = File(if (downloads.isDirectory) downloads else File(home), "ZakTodo").apply { mkdirs() }
        val file = File(dir, fileName)
        file.writeText(content, Charsets.UTF_8)
        return "已导出到 ${file.absolutePath}"
    }

    override fun pickJsonFile(onResult: (String?) -> Unit) {
        SwingUtilities.invokeLater {
            val text = runCatching {
                val dialog = FileDialog(null as Frame?, "选择 ZakTodo 备份文件", FileDialog.LOAD)
                dialog.isVisible = true
                val file = dialog.file
                if (file == null) null else {
                    val f = File(dialog.directory ?: "", file)
                    if (f.length() > 20_000_000L) null else f.readText(Charsets.UTF_8)
                }
            }.getOrNull()
            onResult(text)
        }
    }
}

private data class DesktopReminder(val id: String, val title: String, val dueAt: Long?, val remindAt: Long)

/** 桌面端提醒：后台守护线程每 10 秒检查一次；到点用系统通知（macOS osascript）+ 应用内 Toast。 */
object DesktopReminders {
    private val scheduled = ConcurrentHashMap<String, DesktopReminder>()
    private val fired = ConcurrentHashMap.newKeySet<String>()
    private var timer: ScheduledExecutorService? = null

    @Synchronized
    fun reschedule(tasks: List<Task>, enabled: Boolean) {
        scheduled.clear()
        if (!enabled) return
        val now = System.currentTimeMillis()
        tasks.forEach { t ->
            val r = t.remindAt
            if (r != null && r > now) scheduled[t.id] = DesktopReminder(t.id, t.title.ifBlank { "任务提醒" }, t.dueAt, r)
        }
        ensureTimer()
    }

    private fun ensureTimer() {
        if (timer == null || timer!!.isShutdown) {
            val exec = Executors.newSingleThreadScheduledExecutor { r ->
                Thread(r, "zaktodo-reminders").apply { isDaemon = true }
            }
            exec.scheduleAtFixedRate({ tick() }, 5, 10, TimeUnit.SECONDS)
            timer = exec
        }
    }

    private fun tick() {
        val now = System.currentTimeMillis()
        scheduled.values.filter { it.remindAt <= now }.forEach { rem ->
            val key = "${rem.id}:${rem.remindAt}"
            if (fired.add(key)) {
                val body = if (rem.dueAt != null) "截止时间：${ZakDates.formatDue(rem.dueAt, true)}" else "记得完成这个任务"
                notify(rem.title, body)
            }
            scheduled.remove(rem.id)
        }
    }

    fun notify(title: String, body: String) {
        runCatching { InAppNotifications.listener?.invoke(title, body) }
        runCatching {
            val os = System.getProperty("os.name").lowercase()
            when {
                os.contains("mac") -> {
                    val script = "display notification \"${body.escape()}\" with title \"ZakTodo\" subtitle \"${title.escape()}\""
                    ProcessBuilder("osascript", "-e", script).start()
                }
                os.contains("linux") -> {
                    ProcessBuilder("notify-send", "ZakTodo · $title", body).start()
                }
                else -> Unit
            }
        }
    }

    private fun String.escape(): String = replace("\\", "\\\\").replace("\"", "\\\"")
}
