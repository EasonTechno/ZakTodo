package com.zaktodo.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.zaktodo.shared.data.ZakStore
import com.zaktodo.shared.domain.RecurrenceEngine
import com.zaktodo.shared.domain.SortMode
import com.zaktodo.shared.domain.ZakDates
import com.zaktodo.shared.model.Priority
import com.zaktodo.shared.model.Recurrence
import com.zaktodo.shared.model.Task
import kotlinx.coroutines.delay
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.basic.MochiCheckbox
import ui.feice.mochi.basic.MochiEmptyState
import ui.feice.mochi.basic.MochiToastState
import ui.feice.mochi.basic.Text
import ui.feice.mochi.icons.MochiLucideIcon
import ui.feice.mochi.list.MochiListDefaults
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection
import ui.feice.mochi.list.MochiListStatusChip
import ui.feice.mochi.list.MochiReorderState
import ui.feice.mochi.list.MochiSwipeAction
import ui.feice.mochi.list.MochiSwipeRow
import ui.feice.mochi.list.mochiReorderable
import ui.feice.mochi.list.rememberMochiReorderState
import ui.feice.mochi.theme.MochiTheme

/** 每 30 秒刷新一次的当前时间，用于「今天 / 已过期」等相对标签。 */
@Composable
fun rememberNow(): Long {
    var now by remember { mutableStateOf(ZakDates.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = ZakDates.now()
        }
    }
    return now
}

data class DueChip(val text: String, val container: Color, val content: Color)

@Composable
fun dueChipOf(task: Task, now: Long): DueChip? {
    val due = task.dueAt ?: return null
    val scheme = MochiTheme.colorScheme
    if (task.completed) {
        return DueChip(ZakDates.formatDue(due, task.dueHasTime, now), scheme.secondaryContainer, scheme.onSecondaryContainer)
    }
    val todayStart = ZakDates.startOfDay(now)
    val todayEnd = ZakDates.endOfDay(now)
    return when {
        due < todayStart -> DueChip("已过期", scheme.error, scheme.onError)
        due <= todayEnd -> DueChip(ZakDates.formatDue(due, task.dueHasTime, now), scheme.primary, scheme.onPrimary)
        else -> DueChip(ZakDates.formatDue(due, task.dueHasTime, now), scheme.secondaryContainer, scheme.onSecondaryContainer)
    }
}

fun taskSubtitle(task: Task, store: ZakStore, showProject: Boolean): String? {
    val parts = mutableListOf<String>()
    if (showProject && task.projectId != null) parts += store.projectName(task.projectId)
    val tagNames = task.tags.mapNotNull { store.tagById(it)?.name }
    if (tagNames.isNotEmpty()) parts += tagNames.joinToString(" ") { "#$it" }
    if (task.recurrence != Recurrence.NONE) parts += RecurrenceEngine.label(task)
    if (task.completed && task.completedAt != null) parts += "完成于 ${ZakDates.formatDue(task.completedAt, false)}"
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}

@Composable
fun ZakTaskRow(
    task: Task,
    store: ZakStore,
    now: Long,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    showProject: Boolean = true,
    onClick: () -> Unit,
    onToggleComplete: (Boolean) -> Unit,
    onToggleSelected: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val chip = dueChipOf(task, now)
    val subtitle = taskSubtitle(task, store, showProject)
    val doneSub = task.subtasks.count { it.done }
    val totalSub = task.subtasks.size
    val scheme = MochiTheme.colorScheme
    MochiListRow(
        title = task.title.ifBlank { "（无标题）" },
        modifier = modifier,
        subtitle = subtitle,
        leading = {
            if (selectionMode) {
                MochiCheckbox(checked = selected, onCheckedChange = { onToggleSelected() })
            } else {
                MochiCheckbox(checked = task.completed, onCheckedChange = { onToggleComplete(it) })
            }
        },
        titleTrailing = {
            if (task.priority != Priority.NONE) {
                MochiLucideIcon(
                    name = "flag",
                    tint = priorityColor(task.priority),
                    size = 15.dp,
                    contentDescription = "${task.priority.label}优先级",
                )
            }
        },
        trailing = {
            if (totalSub > 0) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    MochiLucideIcon("list-checks", size = 14.dp, tint = scheme.onSurfaceVariant)
                    Text("$doneSub/$totalSub", style = MochiTheme.textStyles.footnote, color = scheme.onSurfaceVariant)
                }
            }
        },
        status = if (chip != null) {
            { MochiListStatusChip(text = chip.text, containerColor = chip.container, contentColor = chip.content) }
        } else null,
        onClick = onClick,
    )
}

/**
 * 任务列表分组：MochiListSection + MochiSwipeRow（移动端左右滑操作）+ 手动排序（MochiReorder）。
 * 回收站模式显示「彻底删除 / 恢复」；已完成任务支持左滑取消完成。
 */
@Composable
fun ZakTaskList(
    tasks: List<Task>,
    store: ZakStore,
    ui: ZakUiState,
    toast: MochiToastState,
    now: Long,
    desktop: Boolean,
    showProject: Boolean = true,
    allowReorder: Boolean = false,
    swipe: Boolean = true,
    header: String? = null,
    footer: String? = null,
    trashMode: Boolean = false,
    onOpen: (Task) -> Unit,
) {
    val scheme = MochiTheme.colorScheme
    val cardColor = MochiListDefaults.colors().container

    val handleToggle: (Task, Boolean) -> Unit = { task, checked ->
        if (checked && task.recurrence != Recurrence.NONE) {
            store.setCompleted(task.id, true)
            toast.show("已完成，已生成下次重复任务")
        } else {
            store.setCompleted(task.id, checked)
        }
    }
    val handleDelete: (Task) -> Unit = { task ->
        store.deleteTask(task.id)
        toast.showUndo("已移到回收站", actionLabel = "撤销") { store.restoreTask(task.id) }
    }
    val handleArchive: (Task) -> Unit = { task ->
        val target = !task.archived
        store.setArchived(task.id, target)
        toast.showUndo(if (target) "已归档" else "已取消归档", actionLabel = "撤销") { store.setArchived(task.id, !target) }
    }

    if (allowReorder && ui.sort == SortMode.MANUAL && !trashMode) {
        val reorder: MochiReorderState = rememberMochiReorderState { from, to ->
            val ids = tasks.map { it.id }.toMutableList()
            if (from in ids.indices && to in ids.indices) {
                val item = ids.removeAt(from)
                ids.add(to, item)
                store.reorderTasks(ids)
            }
        }
        MochiListSection(header = header, footer = footer) {
            tasks.forEachIndexed { index, task ->
                key(task.id) {
                    ZakTaskRow(
                        task = task,
                        store = store,
                        now = now,
                        selectionMode = ui.selectionMode,
                        selected = task.id in ui.selectedIds,
                        showProject = showProject,
                        onClick = { if (ui.selectionMode) ui.toggleSelected(task.id) else onOpen(task) },
                        onToggleComplete = { handleToggle(task, it) },
                        onToggleSelected = { ui.toggleSelected(task.id) },
                        modifier = Modifier.mochiReorderable(reorder, task.id, index, cardColor),
                    )
                }
            }
        }
        return
    }

    MochiListSection(header = header, footer = footer) {
        tasks.forEach { task ->
            val row: @Composable () -> Unit = {
                ZakTaskRow(
                    task = task,
                    store = store,
                    now = now,
                    selectionMode = ui.selectionMode,
                    selected = task.id in ui.selectedIds,
                    showProject = showProject,
                    onClick = { if (ui.selectionMode) ui.toggleSelected(task.id) else onOpen(task) },
                    onToggleComplete = { handleToggle(task, it) },
                    onToggleSelected = { ui.toggleSelected(task.id) },
                )
            }
            when {
                desktop || !swipe || ui.selectionMode -> row()
                trashMode -> MochiSwipeRow(
                    actions = listOf(
                        MochiSwipeAction(
                            label = "彻底删除",
                            color = scheme.error,
                            onClick = { store.purgeTask(task.id) },
                            removesRow = true,
                            icon = { tint -> MochiLucideIcon("trash", tint = tint, size = 18.dp) },
                        ),
                        MochiSwipeAction(
                            label = "恢复",
                            color = DoneGreen,
                            onClick = { store.restoreTask(task.id) },
                            removesRow = true,
                            icon = { tint -> MochiLucideIcon("rotate-ccw", tint = tint, size = 18.dp) },
                        ),
                    ),
                ) { row() }
                else -> {
                    val actions = buildList {
                        add(
                            MochiSwipeAction(
                                label = "删除",
                                color = scheme.error,
                                onClick = { handleDelete(task) },
                                removesRow = true,
                                icon = { tint -> MochiLucideIcon("trash", tint = tint, size = 18.dp) },
                            ),
                        )
                        if (task.completed) {
                            add(
                                MochiSwipeAction(
                                    label = "取消完成",
                                    color = Color(0xFF0EA5E9),
                                    onClick = { handleToggle(task, false) },
                                    icon = { tint -> MochiLucideIcon("rotate-ccw", tint = tint, size = 18.dp) },
                                ),
                            )
                        } else {
                            add(
                                MochiSwipeAction(
                                    label = "完成",
                                    color = DoneGreen,
                                    onClick = { handleToggle(task, true) },
                                    removesRow = true,
                                    icon = { tint -> MochiLucideIcon("check", tint = tint, size = 18.dp) },
                                ),
                            )
                        }
                    }
                    val leading = listOf(
                        MochiSwipeAction(
                            label = if (task.archived) "取消归档" else "归档",
                            color = Color(0xFF64748B),
                            onClick = { handleArchive(task) },
                            icon = { tint -> MochiLucideIcon("archive", tint = tint, size = 18.dp) },
                        ),
                    )
                    MochiSwipeRow(actions = actions, leadingActions = leading) { row() }
                }
            }
        }
    }
}

@Composable
fun ZakEmpty(
    title: String,
    message: String? = null,
    icon: String = "list-todo",
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    MochiEmptyState(
        title = title,
        message = message,
        modifier = modifier,
        icon = { MochiLucideIcon(icon, size = 48.dp) },
        action = if (actionLabel != null && onAction != null) {
            { MochiButton(onClick = onAction) { Text(actionLabel) } }
        } else null,
    )
}
