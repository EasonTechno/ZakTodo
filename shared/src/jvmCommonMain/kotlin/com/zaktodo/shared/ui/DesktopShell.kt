package com.zaktodo.shared.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.zaktodo.shared.data.ZakStore
import com.zaktodo.shared.domain.RecurrenceEngine
import com.zaktodo.shared.domain.SmartView
import com.zaktodo.shared.domain.TaskFilter
import com.zaktodo.shared.domain.TaskFilters
import com.zaktodo.shared.domain.ZakDates
import com.zaktodo.shared.model.Priority
import com.zaktodo.shared.model.Recurrence
import com.zaktodo.shared.model.Task
import ui.feice.mochi.basic.MochiBarIconButton
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiCheckbox
import ui.feice.mochi.basic.MochiChip
import ui.feice.mochi.basic.MochiChipGroup
import ui.feice.mochi.basic.MochiToastState
import ui.feice.mochi.basic.Text
import ui.feice.mochi.icons.MochiLucideIcon
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection
import ui.feice.mochi.list.MochiListStatusChip
import ui.feice.mochi.markdown.MochiMarkdown
import ui.feice.mochi.navigation.MochiLazyCompactTitleScaffold
import ui.feice.mochi.navigation.MochiNavigator
import ui.feice.mochi.navigation.MochiSidebarHeader
import ui.feice.mochi.navigation.MochiSidebarItem
import ui.feice.mochi.navigation.MochiSidebarProfileRow
import ui.feice.mochi.navigation.MochiSidebarSectionHeader
import ui.feice.mochi.navigation.mochiGuideAnchor
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.theme.MochiTheme

/** 桌面端（macOS / Windows / Linux）：左侧 Sidebar + 中间任务列表 + 右侧任务详情，多栏布局。 */
@Composable
fun DesktopShell(store: ZakStore, ui: ZakUiState, toast: MochiToastState, nav: MochiNavigator) {
    val scheme = MochiTheme.colorScheme
    val now = rememberNow()
    val settings = store.settings
    val loggedIn = settings.token.isNotBlank()
    val countByView: Map<SmartView, Int> = SmartView.entries.associateWith { v ->
        TaskFilters.apply(store.tasks, TaskFilter(v), store.projects, store.tags, now).size
    }
    val projectCounts = store.tasks
        .filter { it.deletedAt == null && !it.archived && it.projectId != null }
        .groupingBy { it.projectId!! }.eachCount()
    val tagCounts = store.tasks
        .filter { it.deletedAt == null && !it.archived }
        .flatMap { it.tags }
        .groupingBy { it }.eachCount()

    Row(Modifier.fillMaxSize().background(MochiDefaults.groupedBackground())) {
        // ── 侧栏 ──
        Column(Modifier.width(248.dp).fillMaxHeight().background(scheme.surface)) {
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MochiLucideIcon("list-todo", tint = scheme.primary, size = 24.dp, contentDescription = null)
                    Text("ZakTodo", style = MochiTheme.textStyles.titleLarge, color = scheme.onSurface, modifier = Modifier.weight(1f))
                    MochiBarIconButton(
                        onClick = { ui.openTask(null, null) },
                        modifier = Modifier.mochiGuideAnchor("desk_new_task"),
                    ) {
                        MochiLucideIcon("plus", contentDescription = "新建任务")
                    }
                }
                MochiSidebarHeader(
                    query = ui.query,
                    onQueryChange = { ui.query = it; ui.desktopPage = "tasks" },
                    placeholder = "搜索任务",
                )
                MochiSidebarSectionHeader("视图")
                SmartView.entries.forEach { v ->
                    val selected = ui.desktopPage == "tasks" && ui.view == v && ui.projectId == null && ui.tagId == null
                    MochiSidebarItem(
                        title = v.label,
                        onClick = { ui.desktopPage = "tasks"; ui.selectView(v) },
                        selected = selected,
                        leading = { MochiLucideIcon(smartViewIcon(v), size = 18.dp, tint = if (selected) scheme.primary else scheme.onSurfaceVariant) },
                        trailing = {
                            val c = countByView[v] ?: 0
                            if (c > 0) Text(c.toString(), style = MochiTheme.textStyles.footnote, color = scheme.onSurfaceVariant)
                        },
                    )
                }
                MochiSidebarSectionHeader("项目")
                store.activeProjects.forEach { p ->
                    val selected = ui.desktopPage == "tasks" && ui.projectId == p.id
                    MochiSidebarItem(
                        title = p.name,
                        onClick = { ui.desktopPage = "tasks"; ui.selectProject(p.id) },
                        selected = selected,
                        leading = { MochiLucideIcon(p.icon, size = 18.dp, tint = p.colorArgb.toColor()) },
                        trailing = {
                            val c = projectCounts[p.id] ?: 0
                            if (c > 0) Text(c.toString(), style = MochiTheme.textStyles.footnote, color = scheme.onSurfaceVariant)
                        },
                    )
                }
                MochiSidebarItem(
                    title = "新建项目",
                    onClick = { ui.openProject(null) },
                    leading = { MochiLucideIcon("plus", size = 18.dp, tint = scheme.onSurfaceVariant) },
                )
                MochiSidebarSectionHeader("标签")
                store.activeTags.forEach { t ->
                    val selected = ui.desktopPage == "tasks" && ui.tagId == t.id
                    MochiSidebarItem(
                        title = t.name,
                        onClick = { ui.desktopPage = "tasks"; ui.selectTag(t.id) },
                        selected = selected,
                        leading = { MochiLucideIcon("tag", size = 18.dp, tint = t.colorArgb.toColor()) },
                        trailing = {
                            val c = tagCounts[t.id] ?: 0
                            if (c > 0) Text(c.toString(), style = MochiTheme.textStyles.footnote, color = scheme.onSurfaceVariant)
                        },
                    )
                }
                MochiSidebarItem(
                    title = "管理标签",
                    onClick = { nav.push("tags") },
                    leading = { MochiLucideIcon("sliders-horizontal", size = 18.dp, tint = scheme.onSurfaceVariant) },
                )
                MochiSidebarSectionHeader("更多")
                MochiSidebarItem(
                    title = "日历",
                    onClick = { ui.desktopPage = "calendar" },
                    selected = ui.desktopPage == "calendar",
                    leading = { MochiLucideIcon("calendar-days", size = 18.dp, tint = if (ui.desktopPage == "calendar") scheme.primary else scheme.onSurfaceVariant) },
                )
                MochiSidebarItem(
                    title = "统计",
                    onClick = { ui.desktopPage = "stats" },
                    selected = ui.desktopPage == "stats",
                    leading = { MochiLucideIcon("chart-column", size = 18.dp, tint = if (ui.desktopPage == "stats") scheme.primary else scheme.onSurfaceVariant) },
                )
                MochiSidebarItem(
                    title = "设置",
                    onClick = { ui.desktopPage = "settings" },
                    selected = ui.desktopPage == "settings",
                    leading = { MochiLucideIcon("settings", size = 18.dp, tint = if (ui.desktopPage == "settings") scheme.primary else scheme.onSurfaceVariant) },
                )
                Spacer(Modifier.height(16.dp))
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(scheme.outlineVariant.copy(alpha = 0.5f)))
            MochiSidebarProfileRow(
                name = if (loggedIn) settings.username else "本地模式",
                subtitle = if (loggedIn) {
                    if (settings.lastSyncAt > 0) "已同步 · ${ZakDates.formatRelative(settings.lastSyncAt, now)}" else "已登录 · 尚未同步"
                } else "未登录",
                onClick = { nav.push("settings/sync") },
                trailing = { MochiLucideIcon(if (loggedIn) "cloud-check" else "cloud", size = 18.dp, tint = scheme.onSurfaceVariant) },
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            )
        }

        Box(Modifier.width(1.dp).fillMaxHeight().background(scheme.outlineVariant.copy(alpha = 0.5f)))

        // ── 主区域 ──
        Box(Modifier.weight(1f).fillMaxHeight()) {
            when (ui.desktopPage) {
                "tasks" -> Row(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        TasksScreen(store, ui, toast, desktop = true)
                    }
                    Box(Modifier.width(1.dp).fillMaxHeight().background(scheme.outlineVariant.copy(alpha = 0.5f)))
                    Box(Modifier.width(400.dp).fillMaxHeight()) {
                        DesktopDetailPane(store, ui, toast)
                    }
                }
                "calendar" -> CalendarScreen(store, ui, toast, desktop = true)
                "stats" -> StatsScreen(store, ui, desktop = true)
                else -> MeScreen(store, ui, toast, nav, desktop = true)
            }
        }
    }
}

@Composable
private fun DesktopDetailPane(store: ZakStore, ui: ZakUiState, toast: MochiToastState) {
    val task: Task? = store.taskById(ui.desktopDetailId)
    val scheme = MochiTheme.colorScheme
    if (task == null) {
        Box(Modifier.fillMaxSize().background(MochiDefaults.groupedBackground()), contentAlignment = Alignment.Center) {
            ZakEmpty(
                title = "选择一个任务",
                message = "按 ⌘N 新建任务",
                icon = "list-todo",
                actionLabel = "新建任务",
                onAction = { ui.openTask(null, null) },
            )
        }
        return
    }
    MochiLazyCompactTitleScaffold(
        title = "任务详情",
        subtitle = when {
            task.deletedAt != null -> "回收站"
            task.archived -> "已归档"
            task.completed -> "已完成"
            else -> "待办"
        },
        actions = {
            MochiBarIconButton(onClick = { ui.openTask(task) }) {
                MochiLucideIcon("pencil", contentDescription = "编辑任务")
            }
            MochiBarIconButton(onClick = { store.setCompleted(task.id, !task.completed) }) {
                MochiLucideIcon("circle-check", contentDescription = if (task.completed) "取消完成" else "标记完成")
            }
        },
    ) {
        item(key = "detail-title") {
            MochiListSection {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MochiCheckbox(checked = task.completed, onCheckedChange = { store.setCompleted(task.id, it) })
                        Text(
                            text = task.title.ifBlank { "（无标题）" },
                            style = MochiTheme.textStyles.titleLarge,
                            color = scheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (task.priority != Priority.NONE || task.projectId != null || task.recurrence != Recurrence.NONE) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (task.priority != Priority.NONE) {
                                MochiListStatusChip(text = "${task.priority.label}优先级", containerColor = priorityColor(task.priority), contentColor = Color.White)
                            }
                            if (task.projectId != null) {
                                MochiListStatusChip(
                                    text = store.projectName(task.projectId),
                                    containerColor = store.projectById(task.projectId)?.colorArgb?.toColor() ?: scheme.primaryContainer,
                                    contentColor = Color.White,
                                )
                            }
                            if (task.recurrence != Recurrence.NONE) {
                                MochiListStatusChip(text = RecurrenceEngine.label(task), containerColor = scheme.secondaryContainer, contentColor = scheme.onSecondaryContainer)
                            }
                        }
                    }
                }
            }
        }
        item(key = "detail-time") {
            MochiListSection(header = "时间与规则") {
                MochiListRow(
                    title = "截止时间",
                    value = task.dueAt?.let { ZakDates.formatDue(it, task.dueHasTime) } ?: "未设置",
                    leading = { MochiLucideIcon("calendar-clock") },
                )
                MochiListRow(
                    title = "提醒",
                    value = task.remindAt?.let { ZakDates.formatDue(it, true) } ?: "未设置",
                    leading = { MochiLucideIcon("bell") },
                )
                if (task.recurrence != Recurrence.NONE) {
                    MochiListRow(title = "重复规则", value = RecurrenceEngine.label(task), leading = { MochiLucideIcon("repeat") })
                }
                MochiListRow(
                    title = "创建时间",
                    value = if (task.createdAt > 0) ZakDates.formatDateTime(task.createdAt) else "—",
                    leading = { MochiLucideIcon("clock") },
                )
            }
        }
        val tagList = task.tags.mapNotNull { store.tagById(it) }
        if (tagList.isNotEmpty()) {
            item(key = "detail-tags") {
                MochiListSection(header = "标签") {
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        MochiChipGroup(wrap = true, contentPadding = PaddingValues(0.dp)) {
                            tagList.forEach { t ->
                                MochiChip(
                                    label = t.name,
                                    selected = true,
                                    showCheck = true,
                                    onClick = {},
                                    leadingIcon = { MochiLucideIcon("tag", size = 14.dp, tint = t.colorArgb.toColor()) },
                                )
                            }
                        }
                    }
                }
            }
        }
        if (task.subtasks.isNotEmpty()) {
            item(key = "detail-subtasks") {
                MochiListSection(
                    header = "子任务",
                    footer = "已完成 ${task.subtasks.count { it.done }} / ${task.subtasks.size}",
                ) {
                    task.subtasks.forEach { st ->
                        MochiListRow(
                            title = st.title,
                            leading = { MochiCheckbox(checked = st.done, onCheckedChange = { store.toggleSubtask(task.id, st.id) }) },
                        )
                    }
                }
            }
        }
        if (task.notes.isNotBlank()) {
            item(key = "detail-notes") {
                MochiListSection(header = "备注") {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        MochiMarkdown(text = task.notes)
                    }
                }
            }
        }
        item(key = "detail-actions") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MochiButton(onClick = { ui.openTask(task) }) {
                    MochiLucideIcon("pencil", size = 18.dp)
                    Text("编辑")
                }
                MochiButton(
                    onClick = {
                        val target = !task.archived
                        store.setArchived(task.id, target)
                        toast.show(if (target) "已归档" else "已取消归档")
                    },
                    style = MochiButtonStyle.Tonal,
                ) {
                    MochiLucideIcon("archive", size = 18.dp)
                    Text(if (task.archived) "取消归档" else "归档")
                }
                MochiButton(
                    onClick = {
                        store.deleteTask(task.id)
                        ui.desktopDetailId = null
                        toast.showUndo("已移到回收站", actionLabel = "撤销") { store.restoreTask(task.id) }
                    },
                    style = MochiButtonStyle.Outlined,
                ) {
                    MochiLucideIcon("trash", size = 18.dp)
                    Text("删除")
                }
            }
        }
        item(key = "detail-spacer") { Spacer(Modifier.height(24.dp)) }
    }
}
