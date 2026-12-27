package com.zaktodo.shared.platform

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.zaktodo.shared.AndroidBridge
import com.zaktodo.shared.AndroidReminders
import com.zaktodo.shared.data.AndroidLocalDatabase
import com.zaktodo.shared.data.LocalDatabase
import com.zaktodo.shared.model.Task
import java.io.File

actual fun createZakPlatform(): ZakPlatform = AndroidZakPlatform()

private class AndroidZakPlatform : ZakPlatform {
    private val ctx: Context get() = AndroidBridge.appContext

    override val isDesktop: Boolean = false
    override val platformName: String = "Android"
    override val defaultServerUrl: String = "http://10.0.2.2:3002"
    override val notificationsAvailable: Boolean = true

    // 模拟器 / 软件 GPU（ranchu、SwiftShader）上 AGSL 液态玻璃会在 HWUI RenderThread 崩溃，
    // 因此仅在这些环境下运行时关闭玻璃与 GLSL，真机保持默认开启液态玻璃。
    override val softwareRenderer: Boolean by lazy { detectSoftwareRenderer() }

    override fun createLocalDatabase(): LocalDatabase = AndroidLocalDatabase(ctx)

    override fun rescheduleReminders(tasks: List<Task>, enabled: Boolean) {
        AndroidReminders.reschedule(ctx, tasks, enabled)
    }

    override fun notifyNow(title: String, body: String) {
        AndroidReminders.post(ctx, "zaktodo-test", title, body)
    }

    override fun requestNotificationPermission() {
        // 权限申请在 MainActivity 启动时统一发起
    }

    override fun copyToClipboard(text: String) {
        runCatching {
            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
            cm.setPrimaryClip(ClipData.newPlainText("ZakTodo", text))
        }
    }

    override fun exportJson(fileName: String, content: String): String {
        val bytes = content.toByteArray(Charsets.UTF_8)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/json")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/ZakTodo")
                }
                val uri = ctx.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    ctx.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                    return "已导出到 下载/ZakTodo/$fileName"
                }
            }
        }
        val dir = ctx.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: ctx.filesDir
        val file = File(dir, fileName)
        file.writeBytes(bytes)
        return "已导出到 ${file.absolutePath}"
    }

    override fun pickJsonFile(onResult: (String?) -> Unit) {
        AndroidBridge.requestPick(onResult)
    }

    private fun detectSoftwareRenderer(): Boolean {
        val fp = Build.FINGERPRINT.lowercase()
        val hw = Build.HARDWARE.lowercase()
        val product = Build.PRODUCT.lowercase()
        val model = Build.MODEL.lowercase()
        val manufacturer = Build.MANUFACTURER.lowercase()
        val board = Build.BOARD.lowercase()
        return fp.startsWith("generic") || fp.contains("emulator") || fp.contains("sdk_gphone") || fp.contains("sdk_phone") ||
            hw.contains("ranchu") || hw.contains("goldfish") || hw.contains("vbox") || hw.contains("emulator") ||
            board.contains("goldfish") || board.contains("ranchu") || board.contains("vbox") ||
            product.contains("sdk") || product.contains("emulator") ||
            model.contains("emulator") || model.contains("android sdk built for") ||
            (manufacturer.contains("google") && model.contains("sdk"))
    }
}
