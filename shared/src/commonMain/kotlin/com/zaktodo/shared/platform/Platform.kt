package com.zaktodo.shared.platform

import com.zaktodo.shared.data.LocalDatabase
import com.zaktodo.shared.model.Task

/**
 * 平台能力接口：本地数据库、提醒通知、剪贴板、文件导出/导入。
 * Android 与 Desktop 各自提供实现；应用内逻辑只依赖此接口。
 */
interface ZakPlatform {
    val isDesktop: Boolean
    val platformName: String
    val defaultServerUrl: String
    val notificationsAvailable: Boolean

    /** 模拟器 / 软件 GPU（SwiftShader）时为 true：Android 端会关闭 AGSL 液态玻璃以避免 HWUI 崩溃。 */
    val softwareRenderer: Boolean

    fun createLocalDatabase(): LocalDatabase
    fun rescheduleReminders(tasks: List<Task>, enabled: Boolean)
    fun notifyNow(title: String, body: String)
    fun requestNotificationPermission()
    fun copyToClipboard(text: String)

    /** 导出备份文件，返回给用户看的位置说明。 */
    fun exportJson(fileName: String, content: String): String

    /** 选择并读取一个 JSON 备份文件；取消/失败时回调 null。 */
    fun pickJsonFile(onResult: (String?) -> Unit)
}

/** 应用内通知（例如桌面端在窗口内用 MochiToast 提示提醒）。 */
object InAppNotifications {
    var listener: ((String, String) -> Unit)? = null
}

expect fun createZakPlatform(): ZakPlatform
