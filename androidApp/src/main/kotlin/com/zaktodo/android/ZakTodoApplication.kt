package com.zaktodo.android

import android.app.Application
import com.zaktodo.shared.AndroidBridge

class ZakTodoApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AndroidBridge.init(this, R.drawable.ic_stat_zaktodo)
    }
}
