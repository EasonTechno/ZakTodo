package com.zaktodo.desktop

import androidx.compose.runtime.remember
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.zaktodo.shared.ZakTodoApp
import com.zaktodo.shared.handleZakDesktopKey
import com.zaktodo.shared.rememberZakAppHolder
import com.zaktodo.shared.ui.ZakTodoTheme
import ui.feice.mochi.window.MochiDesktopWindow
import java.awt.Dimension

fun main(args: Array<String>) {
    val shotIdx = args.indexOf("--screenshot")
    val argDir = if (shotIdx >= 0) args.getOrNull(shotIdx + 1) else null
    val shotDir = argDir ?: System.getProperty("zaktodo.screenshot.dir") ?: System.getenv("ZAKTODO_SCREENSHOT_DIR")
    if (shotDir != null) {
        renderZakDesktopScreenshots(java.io.File(shotDir))
        return
    }
    mainApp()
}

private fun mainApp() = application {
    val holder = rememberZakAppHolder()
    MochiDesktopWindow(
        onCloseRequest = ::exitApplication,
        state = rememberWindowState(width = 1280.dp, height = 840.dp, placement = WindowPlacement.Floating),
        title = "ZakTodo",
        icon = painterResource("zaktodo-icon.png"),
        minimumSize = Dimension(960, 640),
        decorator = { content -> ZakTodoTheme(holder.store) { content() } },
        onPreviewKeyEvent = { event -> handleZakDesktopKey(event, holder) },
    ) {
        ZakTodoApp(holder)
    }
}
