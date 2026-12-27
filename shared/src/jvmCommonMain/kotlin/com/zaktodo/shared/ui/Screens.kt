package com.zaktodo.shared.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zaktodo.shared.data.ZakStore
import com.zaktodo.shared.domain.Quadrant
import com.zaktodo.shared.domain.SmartView
import com.zaktodo.shared.domain.SortMode
import com.zaktodo.shared.domain.TaskFilter
import com.zaktodo.shared.domain.TaskFilters
import com.zaktodo.shared.domain.ZakDates
import com.zaktodo.shared.domain.ZakStatsCalculator
import com.zaktodo.shared.model.Priority
import com.zaktodo.shared.model.Task
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import ui.feice.mochi.basic.MochiBarButton
import ui.feice.mochi.basic.MochiBarIconButton
import ui.feice.mochi.basic.MochiChip
import ui.feice.mochi.basic.MochiChipGroup
import ui.feice.mochi.basic.MochiDialogAction
import ui.feice.mochi.basic.MochiDialogActionRole
import ui.feice.mochi.basic.MochiDropdown
import ui.feice.mochi.basic.MochiConfirmationDialog
import ui.feice.mochi.basic.MochiFloatingActionButton
import ui.feice.mochi.basic.MochiItem
import ui.feice.mochi.basic.MochiProgressRing
import ui.feice.mochi.basic.MochiSearchBar
import ui.feice.mochi.basic.MochiSegmentedControl
import ui.feice.mochi.basic.MochiStat
import ui.feice.mochi.basic.MochiStatRow
import ui.feice.mochi.basic.MochiToastState
import ui.feice.mochi.basic.Text
import ui.feice.mochi.chart.MochiBarChart
import ui.feice.mochi.chart.MochiChartPoint
import ui.feice.mochi.chart.MochiChartSeries
import ui.feice.mochi.chart.MochiLineChart
import ui.feice.mochi.chart.MochiSectorChart
import ui.feice.mochi.icons.MochiLucideIcon
import ui.feice.mochi.list.MochiListButton
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection
import ui.feice.mochi.list.MochiListStatusChip
import ui.feice.mochi.navigation.MochiLazyLargeTitleScaffold
import ui.feice.mochi.navigation.MochiNavigator
import ui.feice.mochi.navigation.MochiTabScaffoldDefaults
import ui.feice.mochi.navigation.mochiGuideAnchor
import ui.feice.mochi.picker.MochiCalendar
import ui.feice.mochi.picker.MochiDateSelection
import ui.feice.mochi.theme.MochiTheme

// ───────────────────────── 今日 ─────────────────────────

@Composable
fun TodayScreen(
    store: ZakStore,
    ui: ZakUiState,
    toast: MochiToastState,
    nav: MochiNavigator,
    desktop: Boolean = false,
) {
    val now = rememberNow()
    val scheme = MochiTheme.colorScheme
    val todayStart = ZakDates.startOfDay(now)
    val todayTasks = TaskFilters.apply(store.tasks, TaskFilter(SmartView.TODAY), store.projects, store.tags, now)
    val overdue = todayTasks.filter { !it.completed && TaskFilters.isOverdue(it, now) }
    val rest = todayTasks.filterNot { it in overdue }
    val stats = ZakStatsCalculator.compute(store.tasks, store.projects, store.settings.weekStart, now)
    val open: (Task) -> Unit = { task ->
        if (desktop) ui.desktopDetailId = task.id else ui.openTask(task)
    }

    Box(Modifier.fillMaxSize()) {
        MochiLazyLargeTitleScaffold(
            title = "今日",
            subtitle = ZakDates.formatDayHeader(now),
            actions = {
                MochiBarIconButton(onClick = { nav.push("search") }) {
                    MochiLucideIcon("search", contentDescription = "搜索")
                }
                MochiBarIconButton(onClick = { nav.push("settings/sync") }) {
                    MochiLucideIcon(
                        if (store.settings.token.isNotBlank()) "cloud-check" else "cloud",
                        contentDescription = "账号与同步",
                    )
                }
            },
        ) {
            item(key = "today-summary") {
                MochiListSection(header = "今日概览", modifier = Modifier.mochiGuideAnchor("today_stats")) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            val ratio = if (stats.todayTotal > 0) stats.todayCompleted.toFloat() / stats.todayTotal else 0f
                            MochiProgressRing(progress = ratio, size = 64.dp, strokeWidth = 7.dp) {
                                Text("${(ratio * 100).toInt()}%", style = MochiTheme.textStyles.footnote, color = scheme.onSurface)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = if (stats.todayTotal == 0) "今天还没有到期任务" else "今日完成 ${stats.todayCompleted} / ${stats.todayTotal}",
                                    style = MochiTheme.textStyles.titleMedium,
                                    color = scheme.onSurface,
                                )
                                Text(
                                    text = "连续打卡 ${stats.streakDays} 天 · 本周完成 ${stats.weekCompleted} 项",
                                    style = MochiTheme.textStyles.footnote,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                        }
                        MochiStatRow(Modifier.fillMaxWidth()) {
                            MochiStat(value = stats.overdue.toString(), label = "已过期")
                            MochiStat(value = stats.upcoming.toString(), label = "即将到来")
                            MochiStat(value = stats.totalCompleted.toString(), label = "累计完成")
                        }
                    }
                }
            }
            if (overdue.isNotEmpty()) {
                item(key = "today-overdue") {
                    ZakTaskList(
                        tasks = overdue, store = store, ui = ui, toast = toast, now = now, desktop = desktop,
                        header = "已过期 · ${overdue.size}", onOpen = open,
                    )
                }
            }
            if (rest.isNotEmpty()) {
                item(key = "today-list") {
                    ZakTaskList(
                        tasks = rest, store = store, ui = ui, toast = toast, now = now, desktop = desktop,
                        header = "今天的任务 · ${rest.size}", onOpen = open,
                    )
                }
            }
            if (todayTasks.isEmpty()) {
                item(key = "today-empty") {
                    ZakEmpty(
                        title = "今天没有任务",
                        message = "点击「+」添加任务",
                        icon = "sun",
                        actionLabel = "新建任务",
                        onAction = { ui.openTask(null, todayStart) },
                    )
                }
            }
            item(key = "today-spacer") { Spacer(Modifier.height(96.dp)) }
        }
        if (!desktop) {
            MochiFloatingActionButton(
                onClick = { ui.openTask(null, todayStart) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = MochiTabScaffoldDefaults.contentBottomPadding() + 8.dp)
                    .mochiGuideAnchor("today_fab"),
            ) {
                MochiLucideIcon("plus", contentDescription = "新建任务", size = 26.dp)
            }
        }
    }
}

// ───────────────────────── 任务（列表 / 看板 / 四象限） ─────────────────────────

@Composable
fun TasksScreen(
    store: ZakStore,
    ui: ZakUiState,
    toast: MochiToastState,
    desktop: Boolean = false,
) {
    val now = rememberNow()
    val project = ui.projectId?.let { store.projectById(it) }
    val tag = ui.tagId?.let { store.tagById(it) }
    val filter = TaskFilter(ui.view, ui.projectId, ui.tagId, ui.priority, ui.query, ui.sort)
    val tasks = TaskFilters.apply(store.tasks, filter, store.projects, store.tags, now)
    val title = when {
        project != null -> project.name
        tag != null -> "#${tag.name}"
        else -> ui.view.label
    }
    val subtitle = "${tasks.size} 项任务" + if (ui.query.isNotBlank()) " · 搜索「${ui.query}」" else ""
    val open: (Task) -> Unit = { task ->
        if (desktop) ui.desktopDetailId = task.id else ui.openTask(task)
    }
    var confirmEmptyTrash by remember { mutableStateOf(false) }
    var confirmBulkDelete by remember { mutableStateOf(false) }
    val trashView = ui.view == SmartView.TRASH && project == null && tag == null
    val archivedView = ui.view == SmartView.ARCHIVED && project == null && tag == null
    val quadrantView = ui.view == SmartView.QUADRANT && project == null && tag == null
    val boardMode = ui.tasksMode == 1 && !trashView && !archivedView

    Box(Modifier.fillMaxSize()) {
        MochiLazyLargeTitleScaffold(
            title = title,
            subtitle = subtitle,
            navigationIcon = if (ui.selectionMode) {
                {
                    MochiBarIconButton(onClick = { ui.selectionMode = false; ui.selectedIds = emptySet() }) {
                        MochiLucideIcon("x", contentDescription = "退出批量操作")
                    }
                }
            } else null,
            actions = {
                if (ui.selectionMode) {
                    val allSelected = tasks.isNotEmpty() && ui.selectedIds.size == tasks.size
                    MochiBarButton(
                        text = if (allSelected) "取消全选" else "全选",
                        onClick = { ui.selectedIds = if (allSelected) emptySet() else tasks.map { it.id }.toSet() },
                    )
                } else {
                    MochiBarIconButton(onClick = { ui.selectionMode = true; ui.selectedIds = emptySet() }) {
                        MochiLucideIcon("list-checks", contentDescription = "批量选择")
                    }
                    MochiBarIconButton(onClick = { ui.openTask(null, null) }) {
                        MochiLucideIcon("plus", contentDescription = "新建任务")
                    }
                }
            },
            searchBar = {
                MochiSearchBar(
                    query = ui.query,
                    onQueryChange = { ui.query = it },
                    placeholder = "搜索任务、备注、子任务、标签…",
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            },
        ) {
            if (!desktop) {
                item(key = "filters-views") {
                    MochiChipGroup(
                        wrap = false,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        spacing = 8.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        SmartView.entries.forEach { v ->
                            MochiChip(
                                label = v.label,
                                selected = ui.view == v && ui.projectId == null && ui.tagId == null,
                                onClick = { ui.selectView(v) },
                                leadingIcon = { MochiLucideIcon(smartViewIcon(v), size = 15.dp) },
                            )
                        }
                    }
                }
            }
            item(key = "filters-projects") {
                MochiChipGroup(
                    wrap = false,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    spacing = 8.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    MochiChip(
                        label = "全部",
                        selected = ui.projectId == null && ui.tagId == null,
                        onClick = { ui.selectProject(null) },
                    )
                    store.activeProjects.forEach { p ->
                        MochiChip(
                            label = p.name,
                            selected = ui.projectId == p.id,
                            onClick = { ui.selectProject(if (ui.projectId == p.id) null else p.id) },
                            leadingIcon = { MochiLucideIcon(p.icon, size = 15.dp, tint = p.colorArgb.toColor()) },
                        )
                    }
                    store.activeTags.forEach { t ->
                        MochiChip(
                            label = "#${t.name}",
                            selected = ui.tagId == t.id,
                            onClick = { ui.selectTag(if (ui.tagId == t.id) null else t.id) },
                            leadingIcon = { MochiLucideIcon("tag", size = 14.dp, tint = t.colorArgb.toColor()) },
                        )
                    }
                }
            }
            item(key = "toolbar") {
                var sortOpen by remember { mutableStateOf(false) }
                var prioOpen by remember { mutableStateOf(false) }
                val sortItems = remember { SortMode.entries.map { MochiItem(it.label) }.toImmutableList() }
                val prioItems = remember {
                    persistentListOf(MochiItem("全部优先级"), MochiItem("高"), MochiItem("中"), MochiItem("低"), MochiItem("无"))
                }
                val prioIndex = when (ui.priority) {
                    null -> 0
                    Priority.HIGH -> 1
                    Priority.MEDIUM -> 2
                    Priority.LOW -> 3
                    Priority.NONE -> 4
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MochiSegmentedControl(
                        selectedIndex = ui.tasksMode,
                        onSelect = { ui.tasksMode = it },
                        items = persistentListOf("列表", "看板"),
                        modifier = Modifier.weight(1f),
                    )
                    MochiDropdown(
                        expanded = sortOpen,
                        onExpandedChange = { sortOpen = it },
                        items = sortItems,
                        onItemClick = { idx -> ui.sort = SortMode.entries[idx] },
                        selectedIndex = ui.sort.ordinal,
                    ) {
                        MochiLucideIcon("arrow-up-down", size = 16.dp)
                        Text(ui.sort.label, style = MochiTheme.textStyles.footnote)
                    }
                    MochiDropdown(
                        expanded = prioOpen,
                        onExpandedChange = { prioOpen = it },
                        items = prioItems,
                        onItemClick = { idx ->
                            ui.priority = when (idx) {
                                1 -> Priority.HIGH
                                2 -> Priority.MEDIUM
                                3 -> Priority.LOW
                                4 -> Priority.NONE
                                else -> null
                            }
                        },
                        selectedIndex = prioIndex,
                    ) {
                        MochiLucideIcon("funnel", size = 16.dp)
                        Text(if (ui.priority == null) "优先级" else ui.priority!!.label, style = MochiTheme.textStyles.footnote)
                    }
                }
            }

            if (ui.selectionMode) {
                item(key = "batch-bar") {
                    MochiListSection(header = "批量操作", footer = "已选 ${ui.selectedIds.size} 项") {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            MochiChipGroup(wrap = true, contentPadding = PaddingValues(0.dp)) {
                                MochiChip("完成", false, onClick = {
                                    store.bulkComplete(ui.selectedIds, true)
                                    toast.show("已批量完成 ${ui.selectedIds.size} 项")
                                    ui.selectedIds = emptySet(); ui.selectionMode = false
                                })
                                MochiChip("取消完成", false, onClick = {
                                    store.bulkComplete(ui.selectedIds, false)
                                    toast.show("已批量取消完成")
                                    ui.selectedIds = emptySet(); ui.selectionMode = false
                                })
                                MochiChip("归档", false, onClick = {
                                    store.bulkArchive(ui.selectedIds, true)
                                    toast.show("已批量归档 ${ui.selectedIds.size} 项")
                                    ui.selectedIds = emptySet(); ui.selectionMode = false
                                })
                                MochiChip("删除", false, onClick = { confirmBulkDelete = true })
                            }
                            if (store.activeProjects.isNotEmpty() || true) {
                                MochiChipGroup(wrap = true, contentPadding = PaddingValues(0.dp)) {
                                    MochiChip("移到收件箱", false, onClick = {
                                        store.bulkMove(ui.selectedIds, null)
                                        toast.show("已移动到收件箱")
                                        ui.selectedIds = emptySet(); ui.selectionMode = false
                                    })
                                    store.activeProjects.forEach { p ->
                                        MochiChip("移到 ${p.name}", false, onClick = {
                                            store.bulkMove(ui.selectedIds, p.id)
                                            toast.show("已移动到 ${p.name}")
                                            ui.selectedIds = emptySet(); ui.selectionMode = false
                                        })
                                    }
                                }
                            }
                        }
                    }
                }
            }

            when {
                tasks.isEmpty() -> item(key = "empty") {
                    if (trashView) {
                        ZakEmpty(
                            title = "回收站是空的",
                            message = "删除的任务会显示在这里",
                            icon = "trash",
                        )
                    } else if (archivedView) {
                        ZakEmpty(
                            title = "没有已归档的任务",
                            icon = "archive",
                        )
                    } else if (ui.query.isNotBlank()) {
                        ZakEmpty(
                            title = "没有匹配的任务",
                            icon = "search",
                            actionLabel = "清空搜索",
                            onAction = { ui.query = "" },
                        )
                    } else {
                        val noCreate = ui.view == SmartView.COMPLETED || ui.view == SmartView.INBOX && false
                        ZakEmpty(
                            title = emptyTitleFor(ui.view),
                            message = emptyMessageFor(ui.view),
                            icon = smartViewIcon(ui.view),
                            actionLabel = if (noCreate) null else "新建任务",
                            onAction = if (noCreate) null else ({ ui.openTask(null, null) }),
                        )
                    }
                }
                boardMode -> item(key = "board") {
                    TaskBoard(tasks, store, ui, toast, now, open)
                }
                quadrantView && ui.tasksMode == 0 -> {
                    Quadrant.entries.forEach { q ->
                        val group = tasks.filter { TaskFilters.quadrantOf(it, now) == q }
                        if (group.isNotEmpty()) {
                            item(key = "quad-${q.name}") {
                                ZakTaskList(
                                    tasks = group, store = store, ui = ui, toast = toast, now = now, desktop = desktop,
                                    header = "${q.label} · ${group.size}", onOpen = open,
                                )
                            }
                        }
                    }
                }
                else -> {
                    item(key = "task-list") {
                        ZakTaskList(
                            tasks = tasks, store = store, ui = ui, toast = toast, now = now, desktop = desktop,
                            allowReorder = true,
                            trashMode = trashView,
                            footer = null,
                            onOpen = open,
                        )
                    }
                    if (trashView) {
                        item(key = "trash-actions") {
                            MochiListSection {
                                MochiListButton(text = "恢复全部", onClick = {
                                    store.restoreAllTrash()
                                    toast.show("已恢复回收站中的全部任务")
                                })
                                MochiListButton(text = "清空回收站", destructive = true, onClick = { confirmEmptyTrash = true })
                            }
                        }
                    }
                }
            }
            item(key = "tasks-spacer") { Spacer(Modifier.height(100.dp)) }
        }

        if (!desktop) {
            MochiFloatingActionButton(
                onClick = { ui.openTask(null, null) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = MochiTabScaffoldDefaults.contentBottomPadding() + 8.dp)
                    .mochiGuideAnchor("tasks_fab"),
            ) {
                MochiLucideIcon("plus", contentDescription = "新建任务", size = 26.dp)
            }
        }
    }

    MochiConfirmationDialog(
        visible = confirmEmptyTrash,
        onDismissRequest = { confirmEmptyTrash = false },
        title = "清空回收站？",
        message = "回收站中的 ${tasks.size} 个任务将被彻底删除，无法恢复。",
        actions = persistentListOf(
            MochiDialogAction("清空", MochiDialogActionRole.Destructive) {
                store.emptyTrash()
                toast.show("回收站已清空")
            },
        ),
    )
    MochiConfirmationDialog(
        visible = confirmBulkDelete,
        onDismissRequest = { confirmBulkDelete = false },
        title = "删除所选任务？",
        message = "${ui.selectedIds.size} 个任务将被移到回收站，可在回收站恢复。",
        actions = persistentListOf(
            MochiDialogAction("删除", MochiDialogActionRole.Destructive) {
                store.bulkDelete(ui.selectedIds)
                toast.show("已移到回收站")
                ui.selectedIds = emptySet(); ui.selectionMode = false
            },
        ),
    )
}

private fun emptyTitleFor(view: SmartView): String = when (view) {
    SmartView.TODAY -> "今天没有任务"
    SmartView.INBOX -> "收件箱是空的"
    SmartView.UPCOMING -> "没有即将到来的任务"
    SmartView.OVERDUE -> "没有已过期的任务"
    SmartView.COMPLETED -> "还没有已完成的任务"
    SmartView.ALL -> "还没有任务"
    SmartView.ARCHIVED -> "没有已归档的任务"
    SmartView.TRASH -> "回收站是空的"
    SmartView.QUADRANT -> "四象限里还没有任务"
}

private fun emptyMessageFor(view: SmartView): String? = when (view) {
    SmartView.TODAY -> "今天到期的任务会显示在这里"
    SmartView.INBOX -> "没有项目的任务会显示在这里"
    SmartView.UPCOMING -> "未来截止的任务会显示在这里"
    SmartView.OVERDUE -> "已过期的未完成任务会显示在这里"
    SmartView.COMPLETED -> "完成的任务会显示在这里"
    SmartView.ALL -> null
    SmartView.ARCHIVED -> null
    SmartView.TRASH -> null
    SmartView.QUADRANT -> null
}

@Composable
private fun TaskBoard(
    tasks: List<Task>,
    store: ZakStore,
    ui: ZakUiState,
    toast: MochiToastState,
    now: Long,
    onOpen: (Task) -> Unit,
) {
    val columns = listOf(Priority.HIGH, Priority.MEDIUM, Priority.LOW, Priority.NONE)
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        columns.forEach { p ->
            val colTasks = tasks.filter { it.priority == p }
            Column(Modifier.width(264.dp)) {
                if (colTasks.isEmpty()) {
                    MochiListSection(header = "${p.label}优先级 · 0") {
                        MochiListRow(title = "暂无任务", enabled = false)
                    }
                } else {
                    ZakTaskList(
                        tasks = colTasks, store = store, ui = ui, toast = toast, now = now, desktop = true,
                        header = "${p.label}优先级 · ${colTasks.size}", onOpen = onOpen,
                    )
                }
            }
        }
    }
}

// ───────────────────────── 日历（月 / 周视图） ─────────────────────────

@Composable
fun CalendarScreen(
    store: ZakStore,
    ui: ZakUiState,
    toast: MochiToastState,
    desktop: Boolean = false,
) {
    val now = rememberNow()
    val scheme = MochiTheme.colorScheme
    val selectedMs = ui.selectedDateMs ?: ZakDates.startOfDay(now)
    val dayStart = ZakDates.startOfDay(selectedMs)
    val dayEnd = ZakDates.endOfDay(selectedMs)
    val selectedDate = msToMochiDate(selectedMs)
    val weekStart = store.settings.weekStart
    val weekStartMs = ZakDates.weekStartMs(selectedMs, weekStart)
    val dayTasks = store.tasks
        .filter { it.deletedAt == null && it.dueAt != null && it.dueAt in dayStart..dayEnd }
        .sortedWith(compareBy<Task> { it.completed }.thenBy { it.dueAt ?: 0L }.thenByDescending { it.priority.ordinal })
    val open: (Task) -> Unit = { task ->
        if (desktop) ui.desktopDetailId = task.id else ui.openTask(task)
    }
    fun tasksOn(dayMs: Long): List<Task> {
        val s = ZakDates.startOfDay(dayMs)
        val e = ZakDates.endOfDay(dayMs)
        return store.tasks.filter { it.deletedAt == null && it.dueAt != null && it.dueAt in s..e }
    }

    Box(Modifier.fillMaxSize()) {
        MochiLazyLargeTitleScaffold(
            title = "日历",
            subtitle = ZakDates.formatDayHeader(selectedMs),
            actions = {
                MochiBarButton(text = "今天", onClick = { ui.selectedDateMs = ZakDates.startOfDay(now) })
                MochiBarIconButton(onClick = { ui.openTask(null, dayStart) }) {
                    MochiLucideIcon("plus", contentDescription = "在所选日期新建任务")
                }
            },
        ) {
            item(key = "cal-mode") {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    MochiSegmentedControl(
                        selectedIndex = ui.calendarMode,
                        onSelect = { ui.calendarMode = it },
                        items = persistentListOf("月视图", "周视图"),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            if (ui.calendarMode == 0) {
                item(key = "cal-month") {
                    MochiListSection(header = "月历") {
                        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                            MochiCalendar(
                                selection = MochiDateSelection.Single(selectedDate),
                                onSelectionChange = { selection ->
                                    (selection as? MochiDateSelection.Single)?.date?.let { ui.selectedDateMs = it.startMs() }
                                },
                                firstDayOfWeek = weekStart,
                            )
                        }
                    }
                }
            } else {
                item(key = "cal-week") {
                    MochiListSection(header = "本周") {
                        (0..6).forEach { offset ->
                            val dayMs = ZakDates.plusDaysStart(weekStartMs, offset.toLong())
                            val list = tasksOn(dayMs)
                            val done = list.count { it.completed }
                            val isToday = dayMs == ZakDates.startOfDay(now)
                            MochiListRow(
                                title = ZakDates.formatDayHeader(dayMs) + if (isToday) " · 今天" else "",
                                subtitle = if (list.isEmpty()) "没有任务" else "${list.size} 项任务 · 已完成 $done",
                                status = if (list.isNotEmpty()) {
                                    {
                                        MochiListStatusChip(
                                            text = if (done == list.size) "全部完成" else "待办 ${list.size - done}",
                                            containerColor = if (done == list.size) DoneGreen else scheme.primary,
                                            contentColor = scheme.onPrimary,
                                        )
                                    }
                                } else null,
                                leading = { MochiLucideIcon("calendar-days", tint = if (isToday) scheme.primary else scheme.onSurfaceVariant) },
                                value = ZakDates.dateLabelShort(dayMs),
                                chevron = true,
                                onClick = { ui.selectedDateMs = dayMs },
                            )
                        }
                    }
                }
            }
            if (dayTasks.isEmpty()) {
                item(key = "cal-empty") {
                    ZakEmpty(
                        title = "这一天没有任务",
                        message = "点击「+」添加任务",
                        icon = "calendar-days",
                        actionLabel = "添加任务",
                        onAction = { ui.openTask(null, dayStart) },
                    )
                }
            } else {
                item(key = "cal-tasks") {
                    ZakTaskList(
                        tasks = dayTasks, store = store, ui = ui, toast = toast, now = now, desktop = desktop,
                        header = "${ZakDates.formatDayHeader(selectedMs)} · ${dayTasks.size} 项任务",
                        onOpen = open,
                    )
                }
            }
            item(key = "cal-spacer") { Spacer(Modifier.height(96.dp)) }
        }
        if (!desktop) {
            MochiFloatingActionButton(
                onClick = { ui.openTask(null, dayStart) },
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = MochiTabScaffoldDefaults.contentBottomPadding() + 8.dp),
            ) {
                MochiLucideIcon("plus", contentDescription = "新建任务", size = 26.dp)
            }
        }
    }
}

// ───────────────────────── 统计 ─────────────────────────

@Composable
fun StatsScreen(
    store: ZakStore,
    ui: ZakUiState,
    desktop: Boolean = false,
) {
    val now = rememberNow()
    val scheme = MochiTheme.colorScheme
    val stats = ZakStatsCalculator.compute(store.tasks, store.projects, store.settings.weekStart, now)
    val hasData = store.tasks.any { it.deletedAt == null }

    MochiLazyLargeTitleScaffold(
        title = "统计",
    ) {
        if (!hasData) {
            item(key = "stats-empty") {
                ZakEmpty(
                    title = "还没有统计数据",
                    icon = "chart-column",
                )
            }
            return@MochiLazyLargeTitleScaffold
        }

        item(key = "stats-hero") {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                MochiStatRow(Modifier.fillMaxWidth()) {
                    MochiStat(value = stats.todayCompleted.toString(), label = "今日完成")
                    MochiStat(value = stats.totalCompleted.toString(), label = "累计完成")
                    MochiStat(value = stats.completionRate.toString(), label = "完成率", unit = "%")
                    MochiStat(value = stats.streakDays.toString(), label = "连续打卡", unit = "天")
                }
            }
        }

        item(key = "stats-trend") {
            MochiListSection(header = "最近 7 天完成趋势") {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    MochiBarChart(
                        points = stats.last7.map { MochiChartPoint(it.label, it.completed.toFloat()) }.toImmutableList(),
                        modifier = Modifier.fillMaxWidth().height(190.dp),
                        valueFormatter = { "${it.toInt()} 项" },
                    )
                }
            }
        }

        item(key = "stats-30d") {
            MochiListSection(header = "最近 30 天新增 / 完成") {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    MochiLineChart(
                        series = persistentListOf(
                            MochiChartSeries(
                                name = "完成",
                                points = stats.last30.map { MochiChartPoint(it.label, it.completed.toFloat()) }.toImmutableList(),
                                color = DoneGreen,
                            ),
                            MochiChartSeries(
                                name = "新增",
                                points = stats.last30.map { MochiChartPoint(it.label, it.created.toFloat()) }.toImmutableList(),
                                color = scheme.primary,
                            ),
                        ),
                        modifier = Modifier.fillMaxWidth().height(190.dp),
                        smooth = true,
                        showPoints = false,
                        xLabelStride = 5,
                        valueFormatter = { "${it.toInt()} 项" },
                    )
                }
            }
        }

        if (stats.byProject.isNotEmpty()) {
            item(key = "stats-projects") {
                MochiListSection(header = "项目分布") {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        MochiSectorChart(
                            points = stats.byProject.map {
                                MochiChartPoint(it.name, it.total.toFloat(), it.colorArgb.toColor())
                            }.toImmutableList(),
                            modifier = Modifier.size(220.dp).align(Alignment.CenterHorizontally),
                            valueFormatter = { "${it.toInt()} 项" },
                            centerContent = { selected ->
                                val selectedStat = selected?.let { stats.byProject.getOrNull(it) }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = (selectedStat?.total ?: stats.total).toString(),
                                        style = MochiTheme.textStyles.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = scheme.onSurface,
                                    )
                                    Text(
                                        text = selectedStat?.name ?: "全部任务",
                                        style = MochiTheme.textStyles.footnote,
                                        color = scheme.onSurfaceVariant,
                                    )
                                }
                            },
                        )
                    }
                }
            }
            item(key = "stats-project-list") {
                MochiListSection(header = "项目完成情况") {
                    stats.byProject.forEach { p ->
                        MochiListRow(
                            title = p.name,
                            subtitle = "已完成 ${p.completed} / ${p.total}" + if (p.overdue > 0) " · 逾期 ${p.overdue}" else "",
                            leading = { MochiLucideIcon("folder", tint = p.colorArgb.toColor()) },
                            value = if (p.total > 0) "${p.completed * 100 / p.total}%" else "0%",
                        )
                    }
                }
            }
        }

        item(key = "stats-priority") {
            MochiListSection(header = "未完成任务 · 优先级分布") {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    MochiBarChart(
                        points = stats.byPriority.map { (p, count) ->
                            MochiChartPoint(p.label, count.toFloat(), priorityColor(p))
                        }.toImmutableList(),
                        modifier = Modifier.fillMaxWidth().height(170.dp),
                        valueFormatter = { "${it.toInt()} 项" },
                    )
                }
            }
        }

        item(key = "stats-overview") {
            MochiListSection(header = "更多数据") {
                MochiListRow(title = "已过期未完成", value = "${stats.overdue} 项", leading = { MochiLucideIcon("circle-exclamation-point") })
                MochiListRow(title = "即将到来", value = "${stats.upcoming} 项", leading = { MochiLucideIcon("calendar-clock") })
                MochiListRow(title = "本周已完成", value = "${stats.weekCompleted} 项", leading = { MochiLucideIcon("calendar-check") })
                MochiListRow(title = "日均完成", value = "${stats.dailyAverage} 项", leading = { MochiLucideIcon("chart-line") })
                MochiListRow(title = "任务总数", value = "${stats.total} 项", leading = { MochiLucideIcon("list") })
            }
        }

        item(key = "stats-spacer") { Spacer(Modifier.height(96.dp)) }
    }
}
