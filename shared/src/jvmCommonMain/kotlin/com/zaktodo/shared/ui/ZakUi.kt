package com.zaktodo.shared.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.zaktodo.shared.data.ZakStore
import com.zaktodo.shared.domain.SmartView
import com.zaktodo.shared.domain.SortMode
import com.zaktodo.shared.domain.ZakDates
import com.zaktodo.shared.model.Priority
import com.zaktodo.shared.model.Project
import com.zaktodo.shared.model.Recurrence
import com.zaktodo.shared.model.RecurrenceUnit
import com.zaktodo.shared.model.Subtask
import com.zaktodo.shared.model.Tag
import com.zaktodo.shared.model.Task
import com.zaktodo.shared.model.ThemeMode
import ui.feice.mochi.ios.MochiIosTheme
import ui.feice.mochi.picker.MochiDate
import ui.feice.mochi.picker.MochiTime
import ui.feice.mochi.theme.ColorSchemeMode
import ui.feice.mochi.theme.MochiGraphics
import ui.feice.mochi.theme.MochiGraphicsLevel
import ui.feice.mochi.theme.MochiMaterials
import ui.feice.mochi.theme.MochiTheme
import ui.feice.mochi.theme.ThemeController
import ui.feice.mochi.theme.mochiGlassMaterials

// ───────────────────────── 颜色 / 图标工具 ─────────────────────────

fun Long.toColor(): Color = Color((this and 0xFFFFFFFFL).toInt())

fun Color.toArgbLong(): Long = (toArgb().toLong() and 0xFFFFFFFFL)

fun priorityColor(p: Priority): Color = when (p) {
    Priority.HIGH -> Color(0xFFEF4444)
    Priority.MEDIUM -> Color(0xFFF59E0B)
    Priority.LOW -> Color(0xFF0EA5E9)
    Priority.NONE -> Color(0xFF64748B)
}

val DoneGreen: Color = Color(0xFF34C759)
val DeleteRed: Color = Color(0xFFEF4444)

fun smartViewIcon(v: SmartView): String = when (v) {
    SmartView.TODAY -> "sun"
    SmartView.INBOX -> "inbox"
    SmartView.UPCOMING -> "calendar-clock"
    SmartView.OVERDUE -> "circle-exclamation-point"
    SmartView.COMPLETED -> "circle-check"
    SmartView.ALL -> "list"
    SmartView.ARCHIVED -> "archive"
    SmartView.TRASH -> "trash"
    SmartView.QUADRANT -> "layout-grid"
}

fun msToMochiDate(ms: Long): MochiDate {
    val (y, m, d) = ZakDates.dateParts(ms)
    return MochiDate(y, m, d)
}

fun msToMochiTime(ms: Long): MochiTime {
    val parts = ZakDates.clockText(ms).split(":")
    return MochiTime(parts[0].toIntOrNull() ?: 9, parts[1].toIntOrNull() ?: 0)
}

fun MochiDate.startMs(): Long = ZakDates.fromParts(year, month, day)

fun MochiDate.at(hour: Int, minute: Int): Long = ZakDates.fromParts(year, month, day, hour, minute)

// ───────────────────────── 主题（mochi-ios 默认开 + 液态玻璃默认开） ─────────────────────────

@Composable
fun ZakTodoTheme(store: ZakStore, content: @Composable () -> Unit) {
    val settings = store.settings
    val dark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    // 模拟器 / 软件 GPU（SwiftShader）上关闭 AGSL 着色器，避免 HWUI RenderThread 崩溃；真机默认启用液态玻璃。
    val software = remember {
        val s = store.platform.softwareRenderer
        if (s) {
            MochiGraphics.glslEnabled = false
            MochiGraphics.level = MochiGraphicsLevel.Mid
        }
        s
    }
    val glass = settings.liquidGlass && !software
    if (settings.iosColors) {
        MochiIosTheme(isDark = dark, glass = glass, blur = glass) {
            content()
        }
    } else {
        val controller = remember { ThemeController() }
        SideEffect {
            controller.colorSchemeMode = when (settings.themeMode) {
                ThemeMode.SYSTEM -> ColorSchemeMode.System
                ThemeMode.LIGHT -> ColorSchemeMode.Light
                ThemeMode.DARK -> ColorSchemeMode.Dark
            }
        }
        val materials = remember(glass) {
            if (glass) mochiGlassMaterials() else MochiMaterials(scrollEdge = null)
        }
        MochiTheme(controller = controller, materials = materials) {
            content()
        }
    }
}

// ───────────────────────── UI 状态 ─────────────────────────

class ZakUiState(initialView: SmartView = SmartView.TODAY) {
    var tab by mutableIntStateOf(0)
    var view by mutableStateOf(initialView)
    var projectId by mutableStateOf<String?>(null)
    var tagId by mutableStateOf<String?>(null)
    var priority by mutableStateOf<Priority?>(null)
    var sort by mutableStateOf(SortMode.SMART)
    var query by mutableStateOf("")
    var tasksMode by mutableIntStateOf(0) // 0 列表 / 1 看板
    var selectionMode by mutableStateOf(false)
    var selectedIds by mutableStateOf<Set<String>>(emptySet())
    var selectedDateMs by mutableStateOf<Long?>(null)
    var calendarMode by mutableIntStateOf(0) // 0 月 / 1 周
    var desktopPage by mutableStateOf("tasks") // tasks / calendar / stats / settings
    var desktopDetailId by mutableStateOf<String?>(null)

    var editorDraft by mutableStateOf<TaskDraft?>(null)
    var editorTick by mutableIntStateOf(0)
    var projectEditor by mutableStateOf<ProjectDraft?>(null)
    var projectTick by mutableIntStateOf(0)
    var tagEditor by mutableStateOf<TagDraft?>(null)
    var tagTick by mutableIntStateOf(0)

    fun openTask(task: Task?, defaultDueMs: Long? = null) {
        editorDraft = TaskDraft.from(task, defaultDueMs)
        editorTick++
    }

    fun openProject(project: Project?) {
        projectEditor = ProjectDraft.from(project)
        projectTick++
    }

    fun openTag(tag: Tag?) {
        tagEditor = TagDraft.from(tag)
        tagTick++
    }

    fun selectView(view: SmartView) {
        this.view = view
        projectId = null
        tagId = null
        selectedIds = emptySet()
        selectionMode = false
    }

    fun selectProject(id: String?) {
        projectId = id
        tagId = null
        selectedIds = emptySet()
    }

    fun selectTag(id: String?) {
        tagId = id
        projectId = null
        selectedIds = emptySet()
    }

    fun toggleSelected(id: String) {
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
    }
}

// ───────────────────────── 编辑器草稿 ─────────────────────────

enum class ReminderOption(val label: String) {
    NONE("不提醒"),
    AT_DUE("截止时"),
    MIN_10("提前 10 分钟"),
    HOUR_1("提前 1 小时"),
    DAY_1("提前 1 天"),
    CUSTOM("自定义时间"),
}

data class TaskDraft(
    val id: String? = null,
    val projectId: String? = null,
    val title: String = "",
    val notes: String = "",
    val completed: Boolean = false,
    val completedAt: Long? = null,
    val priority: Priority = Priority.NONE,
    val dueDate: MochiDate? = null,
    val hasTime: Boolean = false,
    val dueTime: MochiTime = MochiTime(9, 0),
    val reminder: ReminderOption = ReminderOption.NONE,
    val customRemindDate: MochiDate? = null,
    val customRemindTime: MochiTime = MochiTime(9, 0),
    val recurrence: Recurrence = Recurrence.NONE,
    val recurrenceInterval: Int = 1,
    val recurrenceUnit: RecurrenceUnit = RecurrenceUnit.DAY,
    val recurrenceWeekdays: Set<Int> = emptySet(),
    val tags: Set<String> = emptySet(),
    val subtasks: List<Subtask> = emptyList(),
    val archived: Boolean = false,
    val sortOrder: Double = 0.0,
    val createdAt: Long = 0,
    val original: Task? = null,
) {
    fun dueAtMs(): Long? {
        val d = dueDate ?: return null
        return if (hasTime) d.at(dueTime.hour, dueTime.minute) else d.at(0, 0)
    }

    fun remindAtMs(): Long? {
        val due = dueAtMs()
        return when (reminder) {
            ReminderOption.NONE -> null
            ReminderOption.AT_DUE -> due
            ReminderOption.MIN_10 -> due?.minus(10 * 60_000L)
            ReminderOption.HOUR_1 -> due?.minus(60 * 60_000L)
            ReminderOption.DAY_1 -> due?.minus(24 * 60 * 60_000L)
            ReminderOption.CUSTOM -> customRemindDate?.at(customRemindTime.hour, customRemindTime.minute)
        }
    }

    fun toTask(): Task {
        val orig = original
        return Task(
            id = id ?: "",
            projectId = projectId,
            title = title.trim(),
            notes = notes,
            completed = completed,
            completedAt = if (completed) (orig?.completedAt ?: completedAt) else null,
            priority = priority,
            dueAt = dueAtMs(),
            dueHasTime = hasTime && dueDate != null,
            remindAt = remindAtMs(),
            recurrence = recurrence,
            recurrenceInterval = recurrenceInterval.coerceIn(1, 999),
            recurrenceUnit = recurrenceUnit,
            recurrenceWeekdays = recurrenceWeekdays.filter { it in 1..7 }.sorted(),
            tags = tags.toList(),
            subtasks = subtasks.map { it.copy(title = it.title.trim()) }.filter { it.title.isNotEmpty() },
            sortOrder = orig?.sortOrder ?: sortOrder,
            archived = archived,
            deletedAt = orig?.deletedAt,
            createdAt = orig?.createdAt ?: createdAt,
            updatedAt = orig?.updatedAt ?: 0,
        )
    }

    companion object {
        fun from(task: Task?, defaultDueMs: Long? = null): TaskDraft {
            if (task == null) {
                return TaskDraft(dueDate = defaultDueMs?.let { msToMochiDate(it) })
            }
            var reminder = ReminderOption.NONE
            var customDate: MochiDate? = null
            var customTime = MochiTime(9, 0)
            val r = task.remindAt
            val due = task.dueAt
            if (r != null) {
                when {
                    due != null && r == due -> reminder = ReminderOption.AT_DUE
                    due != null && r == due - 10 * 60_000L -> reminder = ReminderOption.MIN_10
                    due != null && r == due - 60 * 60_000L -> reminder = ReminderOption.HOUR_1
                    due != null && r == due - 24 * 60 * 60_000L -> reminder = ReminderOption.DAY_1
                    else -> {
                        reminder = ReminderOption.CUSTOM
                        customDate = msToMochiDate(r)
                        customTime = msToMochiTime(r)
                    }
                }
            }
            return TaskDraft(
                id = task.id,
                projectId = task.projectId,
                title = task.title,
                notes = task.notes,
                completed = task.completed,
                completedAt = task.completedAt,
                priority = task.priority,
                dueDate = task.dueAt?.let { msToMochiDate(it) },
                hasTime = task.dueHasTime,
                dueTime = task.dueAt?.let { msToMochiTime(it) } ?: MochiTime(9, 0),
                reminder = reminder,
                customRemindDate = customDate,
                customRemindTime = customTime,
                recurrence = task.recurrence,
                recurrenceInterval = task.recurrenceInterval,
                recurrenceUnit = task.recurrenceUnit,
                recurrenceWeekdays = task.recurrenceWeekdays.toSet(),
                tags = task.tags.toSet(),
                subtasks = task.subtasks,
                archived = task.archived,
                sortOrder = task.sortOrder,
                createdAt = task.createdAt,
                original = task,
            )
        }
    }
}

data class ProjectDraft(
    val id: String? = null,
    val name: String = "",
    val colorArgb: Long = 0xFF4F46E5,
    val icon: String = "folder",
) {
    companion object {
        fun from(project: Project?): ProjectDraft = if (project == null) ProjectDraft() else ProjectDraft(
            id = project.id, name = project.name, colorArgb = project.colorArgb, icon = project.icon,
        )
    }
}

data class TagDraft(
    val id: String? = null,
    val name: String = "",
    val colorArgb: Long = 0xFF0EA5E9,
) {
    companion object {
        fun from(tag: Tag?): TagDraft = if (tag == null) TagDraft() else TagDraft(tag.id, tag.name, tag.colorArgb)
    }
}
