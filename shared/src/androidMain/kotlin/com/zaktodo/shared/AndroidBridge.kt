package com.zaktodo.shared

import android.content.Context

/** Android 与 shared 之间的桥（由 androidApp 在 Application / MainActivity 中调用）。 */
object AndroidBridge {
    lateinit var appContext: Context
        private set

    /** 通知栏小图标资源 id（由 androidApp 传入 R.drawable.ic_stat_zaktodo）。 */
    var smallIconRes: Int = 0

    /** 由 MainActivity 注册的系统文件选择器（ACTION_OPEN_DOCUMENT）。 */
    var pickLauncher: (() -> Unit)? = null

    private var pendingPick: ((String?) -> Unit)? = null

    fun init(context: Context, smallIconRes: Int = 0) {
        appContext = context.applicationContext
        this.smallIconRes = smallIconRes
    }

    fun requestPick(onResult: (String?) -> Unit) {
        val launcher = pickLauncher
        if (launcher == null) {
            onResult(null)
            return
        }
        pendingPick = onResult
        launcher()
    }

    fun deliverPickedJson(text: String?) {
        val cb = pendingPick
        pendingPick = null
        cb?.invoke(text)
    }
}
