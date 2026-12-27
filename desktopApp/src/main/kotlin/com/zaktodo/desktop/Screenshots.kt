@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.zaktodo.desktop

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.zaktodo.shared.ZakAppHolder
import com.zaktodo.shared.ZakTodoApp
import com.zaktodo.shared.data.ZakStore
import com.zaktodo.shared.domain.SmartView
import com.zaktodo.shared.domain.ZakDates
import com.zaktodo.shared.model.Priority
import com.zaktodo.shared.model.Recurrence
import com.zaktodo.shared.model.RecurrenceUnit
import com.zaktodo.shared.model.Subtask
import com.zaktodo.shared.model.Task
import com.zaktodo.shared.model.ThemeMode
import com.zaktodo.shared.platform.createZakPlatform
import com.zaktodo.shared.ui.ProjectDraft
import com.zaktodo.shared.ui.ProjectEditorContent
import com.zaktodo.shared.ui.TaskDraft
import com.zaktodo.shared.ui.TaskEditorContent
import com.zaktodo.shared.ui.ZakTodoTheme
import com.zaktodo.shared.ui.ZakUiState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import ui.feice.mochi.basic.MochiToastState
import ui.feice.mochi.basic.rememberMochiToastState
import ui.feice.mochi.theme.MochiDefaults
import kotlinx.coroutines.Dispatchers
import org.jetbrains.skia.EncodedImageFormat
import java.io.File

/**
 * 离屏截图：用 Compose `ImageComposeScene` 渲染真实 `ZakTodoApp`（与桌面窗口完全相同的组合树）。
 * 本机屏幕锁定时系统截图不可用，因此提供该模式用于自动化走查与文档截图。
 */
fun renderZakDesktopScreenshots(outDir: File) {
    outDir.mkdirs()
    val dbFile = File(System.getProperty("java.io.tmpdir"), "zaktodo-shots-${System.currentTimeMillis()}.db")
    System.setProperty("zaktodo.db.path", dbFile.absolutePath)
    val platform = createZakPlatform()
    val store = ZakStore(platform.createLocalDatabase(), platform)
    val fixture = seedFixture(store)

    // 0. 首次启动新手引导
    render(store, ZakUiState(SmartView.TODAY), File(outDir, "00-desktop-guide.png"))
    store.markGuideSeen()

    // 1. 全部视图 + 右侧详情
    val uiAll = ZakUiState(SmartView.ALL)
    uiAll.desktopDetailId = fixture.headlineTaskId
    render(store, uiAll, File(outDir, "01-desktop-tasks-detail.png"))

    // 2. 今日
    render(store, ZakUiState(SmartView.TODAY), File(outDir, "02-desktop-today.png"))

    // 3. 收件箱
    render(store, ZakUiState(SmartView.INBOX), File(outDir, "03-desktop-inbox.png"))

    // 4. 四象限
    render(store, ZakUiState(SmartView.QUADRANT), File(outDir, "04-desktop-quadrant.png"))

    // 5. 看板
    val uiBoard = ZakUiState(SmartView.ALL)
    uiBoard.tasksMode = 1
    render(store, uiBoard, File(outDir, "05-desktop-board.png"))

    // 6. 日历
    val uiCal = ZakUiState(SmartView.TODAY)
    uiCal.desktopPage = "calendar"
    render(store, uiCal, File(outDir, "06-desktop-calendar.png"))

    // 7. 统计
    val uiStats = ZakUiState(SmartView.TODAY)
    uiStats.desktopPage = "stats"
    render(store, uiStats, File(outDir, "07-desktop-stats.png"))

    // 8. 任务编辑面板
    val headline = store.taskById(fixture.headlineTaskId)
    renderSheet(store, File(outDir, "08-desktop-task-editor.png")) { toast ->
        TaskEditorContent(store, TaskDraft.from(headline), toast, onClose = {})
    }

    // 9. 新建任务面板
    renderSheet(store, File(outDir, "09-desktop-task-new.png")) { toast ->
        TaskEditorContent(store, TaskDraft.from(null), toast, onClose = {})
    }

    // 10. 项目编辑面板
    renderSheet(store, File(outDir, "10-desktop-project-editor.png")) { toast ->
        ProjectEditorContent(store, ProjectDraft.from(store.activeProjects.firstOrNull()), toast, onClose = {})
    }

    // 11. 设置
    val uiSettings = ZakUiState(SmartView.TODAY)
    uiSettings.desktopPage = "settings"
    render(store, uiSettings, File(outDir, "11-desktop-settings.png"))

    // 12. 深色模式
    store.updateSettings { it.copy(themeMode = ThemeMode.DARK) }
    val uiDark = ZakUiState(SmartView.ALL)
    uiDark.desktopDetailId = fixture.headlineTaskId
    render(store, uiDark, File(outDir, "12-desktop-dark.png"))

    // 13. 浅色任务列表
    store.updateSettings { it.copy(themeMode = ThemeMode.LIGHT) }
    render(store, ZakUiState(SmartView.ALL), File(outDir, "13-desktop-tasks-light.png"))
    println("Screenshots written to ${outDir.absolutePath}")
}

private data class Fixture(val headlineTaskId: String)

private fun seedFixture(store: ZakStore): Fixture {
    val now = ZakDates.now()
    val dayStart = ZakDates.startOfDay(now)
    fun days(n: Long, hour: Int = 9, minute: Int = 0) = ZakDates.atTimeMs(ZakDates.plusDaysStart(dayStart, n), hour, minute)

    val work = store.createProject("工作", 0xFF4F46E5, "briefcase")
    val life = store.createProject("生活", 0xFF10B981, "house")
    val study = store.createProject("学习", 0xFFF59E0B, "book-open")
    val urgent = store.createTag("紧急", 0xFFEF4444)
    val idea = store.createTag("灵感", 0xFF8B5CF6)
    val shop = store.createTag("采购", 0xFF0EA5E9)

    val headline = store.createTask(
        Task(
            id = "",
            projectId = work.id,
            title = "完成产品周报",
            notes = "## 本周进展\n\n- **需求评审** 已完成\n- 接口联调进行中\n- 下周计划：灰度发布\n\n> 周五 17:00 前发送给团队\n\n```kotlin\nval status = \"on track\"\n```",
            priority = Priority.HIGH,
            dueAt = days(0, 17, 0),
            dueHasTime = true,
            remindAt = days(0, 16, 30),
            tags = listOf(urgent.id),
            subtasks = listOf(
                Subtask(ZakDates.newId(), "整理需求评审记录", true),
                Subtask(ZakDates.newId(), "补充接口联调进度", false),
                Subtask(ZakDates.newId(), "发送给团队", false),
            ),
        ),
    )
    store.createTask(Task(id = "", projectId = work.id, title = "评审新版首页设计", priority = Priority.MEDIUM, dueAt = days(0, 10, 0), dueHasTime = true, completed = true, completedAt = days(0, 9, 40), tags = listOf(idea.id)))
    store.createTask(Task(id = "", projectId = work.id, title = "与设计团队同步", priority = Priority.HIGH, dueAt = days(-1, 18, 0), dueHasTime = true, remindAt = days(-1, 17, 30)))
    store.createTask(Task(id = "", title = "回复客户邮件", priority = Priority.LOW, dueAt = days(0, 14, 0), dueHasTime = true))
    store.createTask(Task(id = "", projectId = life.id, title = "预约年度体检", priority = Priority.MEDIUM, dueAt = days(3, 9, 0), dueHasTime = true, remindAt = days(3, 8, 30)))
    store.createTask(Task(id = "", projectId = study.id, title = "每天背 20 个单词", priority = Priority.LOW, dueAt = days(0, 20, 0), dueHasTime = true, recurrence = Recurrence.DAILY, remindAt = days(0, 19, 50)))
    store.createTask(Task(id = "", projectId = life.id, title = "买牛奶和水果", priority = Priority.LOW, dueAt = days(1, 0, 0), tags = listOf(shop.id)))
    store.createTask(Task(id = "", projectId = study.id, title = "读完《深度工作》第三章", priority = Priority.MEDIUM, dueAt = days(5, 0, 0), notes = "重点：深度工作的时间块安排。"))
    store.createTask(Task(id = "", title = "整理灵感笔记", priority = Priority.NONE, tags = listOf(idea.id)))
    store.createTask(Task(id = "", title = "研究 Compose Multiplatform 桌面打包", priority = Priority.LOW))
    store.createTask(Task(id = "", projectId = work.id, title = "提交季度预算", priority = Priority.HIGH, dueAt = days(2, 0, 0), subtasks = listOf(Subtask(ZakDates.newId(), "汇总各小组预算", true), Subtask(ZakDates.newId(), "提交财务", false))))
    store.createTask(Task(id = "", projectId = life.id, title = "健身 30 分钟", priority = Priority.MEDIUM, dueAt = days(0, 7, 30), dueHasTime = true, completed = true, completedAt = days(0, 8, 5)))
    store.createTask(Task(id = "", projectId = life.id, title = "给妈妈打电话", priority = Priority.LOW, dueAt = days(0, 0, 0), completed = true, completedAt = days(0, 0, 30)))
    store.createTask(Task(id = "", projectId = work.id, title = "团队周会", priority = Priority.MEDIUM, dueAt = days(1, 10, 0), dueHasTime = true, recurrence = Recurrence.WEEKLY, recurrenceWeekdays = listOf(1)))
    store.createTask(Task(id = "", projectId = life.id, title = "每月还信用卡", priority = Priority.MEDIUM, dueAt = days(6, 0, 0), recurrence = Recurrence.MONTHLY))
    store.createTask(Task(id = "", projectId = study.id, title = "更新简历作品集", priority = Priority.MEDIUM, dueAt = days(1, 20, 0), dueHasTime = true, recurrence = Recurrence.CUSTOM, recurrenceInterval = 2, recurrenceUnit = RecurrenceUnit.WEEK, recurrenceWeekdays = listOf(2, 4)))
    store.createTask(Task(id = "", projectId = life.id, title = "整理书架", priority = Priority.LOW, dueAt = days(-1, 20, 0), dueHasTime = true))
    store.createTask(Task(id = "", projectId = work.id, title = "准备客户演示材料", priority = Priority.HIGH, dueAt = days(4, 15, 0), dueHasTime = true))

    // 过去 6 天的已完成记录（用于趋势与连续打卡）
    val pastTitles = listOf("完成需求拆分", "同步接口文档", "修复登录问题", "撰写发布说明", "整理会议纪要", "复盘迭代数据")
    val projectIds = listOf(work.id, work.id, work.id, study.id, life.id, work.id)
    pastTitles.forEachIndexed { i, title ->
        val day = -(i + 1).toLong()
        store.createTask(
            Task(
                id = "",
                projectId = projectIds[i],
                title = title,
                priority = if (i % 2 == 0) Priority.MEDIUM else Priority.LOW,
                dueAt = days(day, 18, 0),
                dueHasTime = true,
                completed = true,
                completedAt = days(day, 17, 20),
            ),
        )
    }
    return Fixture(headline.id)
}

private fun render(store: ZakStore, ui: ZakUiState, out: File, widthDp: Int = 1280, heightDp: Int = 840) {
    val density = 2f
    val holder = ZakAppHolder(store, ui)
    val scene = ImageComposeScene(
        width = (widthDp * density).toInt(),
        height = (heightDp * density).toInt(),
        density = Density(density),
        layoutDirection = LayoutDirection.Ltr,
        coroutineContext = Dispatchers.Unconfined,
    ) {
        ZakTodoApp(holder)
    }
    try {
        var t = 0L
        var image = scene.render(t)
        repeat(18) {
            t += 90_000_000L
            image = scene.render(t)
        }
        val data = image.encodeToData(EncodedImageFormat.PNG) ?: error("PNG encode failed")
        out.parentFile?.mkdirs()
        out.writeBytes(data.bytes)
        println("wrote ${out.name}")
    } finally {
        scene.close()
    }
}

/** 渲染 Sheet 内容（与 MochiSheet 中相同的编辑器组合），用于离屏截图。 */
private fun renderSheet(
    store: ZakStore,
    out: File,
    widthDp: Int = 560,
    heightDp: Int = 840,
    content: @Composable (MochiToastState) -> Unit,
) {
    val density = 2f
    val scene = ImageComposeScene(
        width = (widthDp * density).toInt(),
        height = (heightDp * density).toInt(),
        density = Density(density),
        layoutDirection = LayoutDirection.Ltr,
        coroutineContext = Dispatchers.Unconfined,
    ) {
        ZakTodoTheme(store) {
            val toast = rememberMochiToastState()
            Box(Modifier.fillMaxSize().background(Color(0x66000000)), contentAlignment = Alignment.Center) {
                Column(Modifier.width(widthDp.dp).fillMaxHeight().background(MochiDefaults.sheetBackground())) {
                    content(toast)
                }
            }
        }
    }
    try {
        var t = 0L
        var image = scene.render(t)
        repeat(18) {
            t += 90_000_000L
            image = scene.render(t)
        }
        val data = image.encodeToData(EncodedImageFormat.PNG) ?: error("PNG encode failed")
        out.parentFile?.mkdirs()
        out.writeBytes(data.bytes)
        println("wrote ${out.name}")
    } finally {
        scene.close()
    }
}
