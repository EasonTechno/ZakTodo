package com.zaktodo.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.zaktodo.shared.data.ZakStore
import com.zaktodo.shared.domain.ZakDates
import com.zaktodo.shared.model.Priority
import com.zaktodo.shared.model.Recurrence
import com.zaktodo.shared.model.RecurrenceUnit
import com.zaktodo.shared.model.Subtask
import com.zaktodo.shared.model.Task
import com.zaktodo.shared.model.ZakPalette
import com.zaktodo.shared.model.ZakProjectIcons
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import ui.feice.mochi.basic.MochiBarButton
import ui.feice.mochi.basic.MochiBarIconButton
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiChip
import ui.feice.mochi.basic.MochiChipGroup
import ui.feice.mochi.basic.MochiDropdown
import ui.feice.mochi.basic.MochiIconButton
import ui.feice.mochi.basic.MochiItem
import ui.feice.mochi.basic.MochiListTextFieldRow
import ui.feice.mochi.basic.MochiSheetContent
import ui.feice.mochi.basic.MochiSheetHeader
import ui.feice.mochi.basic.MochiStepper
import ui.feice.mochi.basic.MochiSwitch
import ui.feice.mochi.basic.MochiToastState
import ui.feice.mochi.basic.MochiTextField
import ui.feice.mochi.basic.Text
import ui.feice.mochi.icons.MochiIconStyle
import ui.feice.mochi.icons.MochiLucideIcon
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection
import ui.feice.mochi.markdown.MochiMarkdown
import ui.feice.mochi.picker.MochiColorWell
import ui.feice.mochi.picker.MochiDate
import ui.feice.mochi.picker.MochiDateField
import ui.feice.mochi.picker.MochiTimeField
import ui.feice.mochi.theme.MochiTheme

private val paletteOptions: List<Pair<String, Long>> = listOf(
    "靛蓝" to 0xFF4F46E5, "天蓝" to 0xFF0EA5E9, "翠绿" to 0xFF10B981, "琥珀" to 0xFFF59E0B,
    "红" to 0xFFEF4444, "粉" to 0xFFEC4899, "紫" to 0xFF8B5CF6, "青" to 0xFF14B8A6,
    "橙" to 0xFFF97316, "灰" to 0xFF64748B,
)

/** 任务编辑器内容（放在 MochiSheet 内）：标题、完成/归档、截止时间、提醒、优先级、项目、标签、重复、子任务、备注。 */
@Composable
fun TaskEditorContent(
    store: ZakStore,
    initial: TaskDraft,
    toast: MochiToastState,
    onClose: () -> Unit,
) {
    var draft by remember(initial) { mutableStateOf(initial) }
    var newSubtask by remember { mutableStateOf("") }
    var newTagName by remember { mutableStateOf("") }
    var showNotesPreview by remember { mutableStateOf(false) }
    var projectMenuOpen by remember { mutableStateOf(false) }
    val isNew = initial.id == null
    val canSave = draft.title.isNotBlank()
    val now = ZakDates.now()
    val activeProjects = store.activeProjects
    val activeTags = store.activeTags

    fun addSubtask() {
        val title = newSubtask.trim()
        if (title.isEmpty()) return
        draft = draft.copy(subtasks = draft.subtasks + Subtask(ZakDates.newId(), title))
        newSubtask = ""
    }

    fun save() {
        if (!canSave) return
        val task: Task = draft.toTask()
        if (isNew) {
            store.createTask(task)
            toast.show("已创建任务")
        } else {
            store.updateTask(task)
            val orig = initial.original
            if (orig != null && task.completed != orig.completed) {
                store.setCompleted(task.id, task.completed)
            }
            toast.show("已保存修改")
        }
        onClose()
    }

    MochiSheetHeader(
        title = if (isNew) "新建任务" else "编辑任务",
        navigationIcon = {
            MochiBarIconButton(onClick = onClose) {
                MochiLucideIcon("x", contentDescription = "关闭")
            }
        },
        actions = {
            MochiBarButton(text = "保存", onClick = { save() }, enabled = canSave)
        },
    )
    MochiSheetContent {
        MochiTextField(
            value = draft.title,
            onValueChange = { draft = draft.copy(title = it.take(200)) },
            placeholder = "任务标题",
            modifier = Modifier.fillMaxWidth(),
            maxLength = 200,
            clearButton = true,
        )

        if (!isNew) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MochiButton(
                    onClick = { draft = draft.copy(completed = !draft.completed) },
                    style = MochiButtonStyle.Tonal,
                ) {
                    MochiLucideIcon(if (draft.completed) "rotate-ccw" else "check", size = 18.dp)
                    Text(if (draft.completed) "标记未完成" else "标记完成")
                }
                MochiButton(
                    onClick = { draft = draft.copy(archived = !draft.archived) },
                    style = MochiButtonStyle.Outlined,
                ) {
                    MochiLucideIcon("archive", size = 18.dp)
                    Text(if (draft.archived) "取消归档" else "归档")
                }
            }
        }

        // ── 截止日期 / 时间 ──
        MochiListSection(header = "截止日期") {
            MochiListRow(
                title = "快捷选择",
            )
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
                MochiChipGroup(wrap = true, contentPadding = PaddingValues(0.dp)) {
                    MochiChip(label = "今天", selected = false, onClick = { draft = draft.copy(dueDate = msToMochiDate(now)) })
                    MochiChip(label = "明天", selected = false, onClick = { draft = draft.copy(dueDate = msToMochiDate(ZakDates.plusDaysStart(now, 1))) })
                    val todayDow = ZakDates.dateOf(now).dayOfWeek.value
                    val delta = (8 - todayDow) % 7
                    val nextMonday = ZakDates.plusDaysStart(now, (if (delta == 0) 7 else delta).toLong())
                    MochiChip(label = "下周一", selected = false, onClick = { draft = draft.copy(dueDate = msToMochiDate(nextMonday)) })
                    MochiChip(label = "清除", selected = false, onClick = { draft = draft.copy(dueDate = null, hasTime = false, reminder = ReminderOption.NONE) })
                }
            }
            if (draft.dueDate == null) {
                MochiListRow(
                    title = "未设置截止日期",
                    trailing = {
                        MochiDateField(
                            date = msToMochiDate(now),
                            onDateChange = { draft = draft.copy(dueDate = it) },
                            format = { "${it.year}年${it.month}月${it.day}日" },
                        )
                    },
                )
            } else {
                val dueDate = draft.dueDate!!
                MochiListRow(
                    title = "到期日",
                    subtitle = ZakDates.formatDue(dueDate.startMs(), false, now),
                    trailing = {
                        MochiDateField(
                            date = dueDate,
                            onDateChange = { draft = draft.copy(dueDate = it) },
                            format = { "${it.year}年${it.month}月${it.day}日" },
                        )
                    },
                )
                MochiListRow(
                    title = "包含具体时间",
                    trailing = {
                        MochiSwitch(checked = draft.hasTime, onCheckedChange = { draft = draft.copy(hasTime = it) })
                    },
                )
                if (draft.hasTime) {
                    MochiListRow(
                        title = "截止时间",
                        trailing = {
                            MochiTimeField(
                                time = draft.dueTime,
                                onTimeChange = { draft = draft.copy(dueTime = it) },
                                minuteInterval = 5,
                                format = { "%02d:%02d".format(it.hour, it.minute) },
                            )
                        },
                    )
                }
            }
        }

        // ── 提醒 ──
        if (draft.dueDate != null) {
            MochiListSection(header = "提醒") {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MochiChipGroup(wrap = true, contentPadding = PaddingValues(0.dp)) {
                        ReminderOption.entries.forEach { option ->
                            MochiChip(
                                label = option.label,
                                selected = draft.reminder == option,
                                onClick = {
                                    draft = draft.copy(
                                        reminder = option,
                                        customRemindDate = draft.customRemindDate ?: draft.dueDate,
                                    )
                                },
                            )
                        }
                    }
                    if (draft.reminder == ReminderOption.CUSTOM) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MochiDateField(
                                date = draft.customRemindDate ?: draft.dueDate ?: msToMochiDate(now),
                                onDateChange = { draft = draft.copy(customRemindDate = it) },
                                format = { "${it.year}年${it.month}月${it.day}日" },
                            )
                            MochiTimeField(
                                time = draft.customRemindTime,
                                onTimeChange = { draft = draft.copy(customRemindTime = it) },
                                minuteInterval = 5,
                                format = { "%02d:%02d".format(it.hour, it.minute) },
                            )
                        }
                    }
                }
            }
        }

        // ── 优先级 ──
        MochiListSection(header = "优先级") {
            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                MochiChipGroup(wrap = true, contentPadding = PaddingValues(0.dp)) {
                    Priority.entries.forEach { p ->
                        MochiChip(
                            label = p.label,
                            selected = draft.priority == p,
                            onClick = { draft = draft.copy(priority = p) },
                            leadingIcon = {
                                MochiLucideIcon(
                                    "flag",
                                    size = 15.dp,
                                    tint = priorityColor(p),
                                    style = if (draft.priority == p) MochiIconStyle.Filled else MochiIconStyle.Outline,
                                )
                            },
                        )
                    }
                }
            }
        }

        // ── 项目 ──
        MochiListSection(header = "项目") {
            MochiListRow(
                title = "所属项目",
                leading = { MochiLucideIcon(store.projectById(draft.projectId)?.icon ?: "inbox", tint = store.projectById(draft.projectId)?.colorArgb?.toColor() ?: MochiTheme.colorScheme.onSurfaceVariant) },
                trailing = {
                    val menuItems = (persistentListOf(MochiItem("收件箱")) + activeProjects.map { p -> MochiItem(p.name, icon = { tint -> MochiLucideIcon(p.icon, tint = tint) }) }).toImmutableList()
                    val selectedIndex = if (draft.projectId == null) 0 else (activeProjects.indexOfFirst { it.id == draft.projectId } + 1).coerceAtLeast(0)
                    MochiDropdown(
                        expanded = projectMenuOpen,
                        onExpandedChange = { projectMenuOpen = it },
                        items = menuItems,
                        onItemClick = { index ->
                            draft = draft.copy(projectId = if (index == 0) null else activeProjects.getOrNull(index - 1)?.id)
                        },
                        selectedIndex = selectedIndex,
                    ) {
                        Text(store.projectName(draft.projectId))
                    }
                },
            )
        }

        // ── 标签 ──
        MochiListSection(header = "标签") {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (activeTags.isNotEmpty()) {
                    MochiChipGroup(wrap = true, contentPadding = PaddingValues(0.dp)) {
                        activeTags.forEach { tag ->
                            MochiChip(
                                label = tag.name,
                                selected = tag.id in draft.tags,
                                showCheck = true,
                                onClick = {
                                    draft = draft.copy(tags = if (tag.id in draft.tags) draft.tags - tag.id else draft.tags + tag.id)
                                },
                                leadingIcon = { MochiLucideIcon("tag", size = 14.dp, tint = tag.colorArgb.toColor()) },
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MochiTextField(
                        value = newTagName,
                        onValueChange = { newTagName = it.take(24) },
                        placeholder = "新标签名称",
                        modifier = Modifier.weight(1f),
                    )
                    MochiButton(
                        onClick = {
                            if (newTagName.isNotBlank()) {
                                val paletteIndex = store.tags.size % ZakPalette.size
                                val tag = store.createTag(newTagName, ZakPalette[paletteIndex])
                                draft = draft.copy(tags = draft.tags + tag.id)
                                newTagName = ""
                            }
                        },
                        style = MochiButtonStyle.Tonal,
                    ) { Text("添加") }
                }
            }
        }

        // ── 重复 ──
        MochiListSection(header = "重复") {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MochiChipGroup(wrap = true, contentPadding = PaddingValues(0.dp)) {
                    Recurrence.entries.forEach { r ->
                        MochiChip(
                            label = r.label,
                            selected = draft.recurrence == r,
                            onClick = { draft = draft.copy(recurrence = r) },
                        )
                    }
                }
                if (draft.recurrence == Recurrence.CUSTOM) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("每", style = MochiTheme.textStyles.body, color = MochiTheme.colorScheme.onSurface)
                        MochiStepper(
                            value = draft.recurrenceInterval,
                            onValueChange = { draft = draft.copy(recurrenceInterval = it) },
                            range = 1..99,
                        )
                        MochiChipGroup(wrap = false, contentPadding = PaddingValues(0.dp)) {
                            RecurrenceUnit.entries.forEach { unit ->
                                MochiChip(
                                    label = unit.label,
                                    selected = draft.recurrenceUnit == unit,
                                    onClick = { draft = draft.copy(recurrenceUnit = unit) },
                                )
                            }
                        }
                    }
                }
                val showWeekdays = draft.recurrence == Recurrence.WEEKLY ||
                    (draft.recurrence == Recurrence.CUSTOM && draft.recurrenceUnit == RecurrenceUnit.WEEK)
                if (showWeekdays) {
                    MochiChipGroup(wrap = true, contentPadding = PaddingValues(0.dp)) {
                        (1..7).forEach { day ->
                            MochiChip(
                                label = ZakDates.weekdayShort(day),
                                selected = day in draft.recurrenceWeekdays,
                                showCheck = true,
                                onClick = {
                                    draft = draft.copy(
                                        recurrenceWeekdays = if (day in draft.recurrenceWeekdays) draft.recurrenceWeekdays - day else draft.recurrenceWeekdays + day,
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }

        // ── 子任务 ──
        MochiListSection(
            header = "子任务",
            footer = if (draft.subtasks.isNotEmpty()) "已完成 ${draft.subtasks.count { it.done }} / ${draft.subtasks.size}" else null,
        ) {
            draft.subtasks.forEach { st ->
                MochiListRow(
                    title = st.title,
                    leading = {
                        MochiCheckboxProxy(checked = st.done) { v ->
                            draft = draft.copy(subtasks = draft.subtasks.map { if (it.id == st.id) it.copy(done = v) else it })
                        }
                    },
                    trailing = {
                        MochiIconButton(
                            onClick = { draft = draft.copy(subtasks = draft.subtasks.filterNot { it.id == st.id }) },
                            style = MochiButtonStyle.Text,
                            size = 34.dp,
                        ) {
                            MochiLucideIcon("x", size = 16.dp, contentDescription = "删除子任务")
                        }
                    },
                )
            }
            MochiListTextFieldRow(
                value = newSubtask,
                onValueChange = { newSubtask = it.take(80) },
                label = "添加",
                placeholder = "子任务标题，按回车添加",
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { addSubtask() }),
            )
        }

        // ── 备注 ──
        MochiListSection(header = "备注") {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (showNotesPreview) {
                    if (draft.notes.isBlank()) {
                        Text("（还没有备注）", style = MochiTheme.textStyles.footnote, color = MochiTheme.colorScheme.onSurfaceVariant)
                    } else {
                        MochiMarkdown(text = draft.notes, modifier = Modifier.fillMaxWidth())
                    }
                } else {
                    MochiTextField(
                        value = draft.notes,
                        onValueChange = { draft = draft.copy(notes = it) },
                        placeholder = "添加备注，支持 Markdown…",
                        singleLine = false,
                        maxLines = 6,
                        clearButton = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                MochiChip(
                    label = if (showNotesPreview) "继续编辑" else "预览 Markdown",
                    selected = showNotesPreview,
                    onClick = { showNotesPreview = !showNotesPreview },
                )
            }
        }

        // ── 底部操作 ──
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            MochiButton(onClick = { save() }, enabled = canSave, modifier = Modifier.weight(1f)) {
                MochiLucideIcon("check", size = 18.dp)
                Text(if (isNew) "创建任务" else "保存修改")
            }
            if (!isNew) {
                val original = initial.original
                if (original?.deletedAt != null) {
                    MochiButton(
                        onClick = {
                            store.restoreTask(original.id)
                            toast.show("已从回收站恢复")
                            onClose()
                        },
                        style = MochiButtonStyle.Tonal,
                    ) {
                        MochiLucideIcon("rotate-ccw", size = 18.dp)
                        Text("恢复")
                    }
                } else {
                    MochiButton(
                        onClick = {
                            store.deleteTask(original!!.id)
                            toast.showUndo("已移到回收站", actionLabel = "撤销") { store.restoreTask(original.id) }
                            onClose()
                        },
                        style = MochiButtonStyle.Outlined,
                    ) {
                        MochiLucideIcon("trash", size = 18.dp)
                        Text("删除")
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun MochiCheckboxProxy(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    ui.feice.mochi.basic.MochiCheckbox(checked = checked, onCheckedChange = onCheckedChange)
}

@Composable
fun ProjectEditorContent(
    store: ZakStore,
    initial: ProjectDraft,
    toast: MochiToastState,
    onClose: () -> Unit,
) {
    var draft by remember(initial) { mutableStateOf(initial) }
    val isNew = initial.id == null
    val canSave = draft.name.isNotBlank()
    fun save() {
        if (!canSave) return
        if (isNew) {
            store.createProject(draft.name, draft.colorArgb, draft.icon)
            toast.show("已创建项目")
        } else {
            store.projectById(initial.id)?.let { existing ->
                store.updateProject(existing.copy(name = draft.name.trim(), colorArgb = draft.colorArgb, icon = draft.icon))
            }
            toast.show("已保存项目")
        }
        onClose()
    }
    MochiSheetHeader(
        title = if (isNew) "新建项目" else "编辑项目",
        navigationIcon = { MochiBarIconButton(onClick = onClose) { MochiLucideIcon("x", contentDescription = "关闭") } },
        actions = { MochiBarButton(text = "保存", onClick = { save() }, enabled = canSave) },
    )
    MochiSheetContent {
        MochiListSection(header = "名称") {
            MochiListTextFieldRow(
                value = draft.name,
                onValueChange = { draft = draft.copy(name = it.take(40)) },
                label = "项目",
                placeholder = "例如：工作 / 学习 / 生活",
            )
        }
        MochiListSection(header = "颜色") {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MochiColorWell(
                        color = draft.colorArgb.toColor(),
                        onColorChange = { draft = draft.copy(colorArgb = it.toArgbLong()) },
                        title = "项目颜色",
                        supportsAlpha = false,
                    )
                    Text("自定义颜色", style = MochiTheme.textStyles.subhead, color = MochiTheme.colorScheme.onSurface)
                }
                MochiChipGroup(wrap = true, contentPadding = PaddingValues(0.dp)) {
                    paletteOptions.forEach { (label, color) ->
                        MochiChip(
                            label = label,
                            selected = draft.colorArgb == color,
                            onClick = { draft = draft.copy(colorArgb = color) },
                            leadingIcon = { MochiLucideIcon("circle", size = 14.dp, tint = color.toColor(), style = MochiIconStyle.Filled) },
                        )
                    }
                }
            }
        }
        MochiListSection(header = "图标") {
            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                MochiChipGroup(wrap = true, contentPadding = PaddingValues(0.dp)) {
                    ZakProjectIcons.forEach { iconName ->
                        MochiChip(
                            label = iconName,
                            selected = draft.icon == iconName,
                            onClick = { draft = draft.copy(icon = iconName) },
                            leadingIcon = { MochiLucideIcon(iconName, size = 15.dp) },
                        )
                    }
                }
            }
        }
        if (!isNew) {
            MochiButton(
                onClick = {
                    store.deleteProject(initial.id!!)
                    toast.show("已删除项目，任务已移入收件箱")
                    onClose()
                },
                style = MochiButtonStyle.Outlined,
                modifier = Modifier.fillMaxWidth(),
            ) {
                MochiLucideIcon("trash", size = 18.dp)
                Text("删除项目")
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun TagEditorContent(
    store: ZakStore,
    initial: TagDraft,
    toast: MochiToastState,
    onClose: () -> Unit,
) {
    var draft by remember(initial) { mutableStateOf(initial) }
    val isNew = initial.id == null
    val canSave = draft.name.isNotBlank()
    fun save() {
        if (!canSave) return
        if (isNew) {
            store.createTag(draft.name, draft.colorArgb)
            toast.show("已创建标签")
        } else {
            store.tagById(initial.id ?: "")?.let { existing ->
                store.updateTag(existing.copy(name = draft.name.trim(), colorArgb = draft.colorArgb))
            }
            toast.show("已保存标签")
        }
        onClose()
    }
    MochiSheetHeader(
        title = if (isNew) "新建标签" else "编辑标签",
        navigationIcon = { MochiBarIconButton(onClick = onClose) { MochiLucideIcon("x", contentDescription = "关闭") } },
        actions = { MochiBarButton(text = "保存", onClick = { save() }, enabled = canSave) },
    )
    MochiSheetContent {
        MochiListSection(header = "名称") {
            MochiListTextFieldRow(
                value = draft.name,
                onValueChange = { draft = draft.copy(name = it.take(24)) },
                label = "标签",
                placeholder = "例如：紧急 / 灵感 / 采购",
            )
        }
        MochiListSection(header = "颜色") {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MochiColorWell(
                        color = draft.colorArgb.toColor(),
                        onColorChange = { draft = draft.copy(colorArgb = it.toArgbLong()) },
                        title = "标签颜色",
                        supportsAlpha = false,
                    )
                    Text("自定义颜色", style = MochiTheme.textStyles.subhead, color = MochiTheme.colorScheme.onSurface)
                }
                MochiChipGroup(wrap = true, contentPadding = PaddingValues(0.dp)) {
                    paletteOptions.forEach { (label, color) ->
                        MochiChip(
                            label = label,
                            selected = draft.colorArgb == color,
                            onClick = { draft = draft.copy(colorArgb = color) },
                            leadingIcon = { MochiLucideIcon("circle", size = 14.dp, tint = color.toColor(), style = MochiIconStyle.Filled) },
                        )
                    }
                }
            }
        }
        if (!isNew) {
            MochiButton(
                onClick = {
                    store.deleteTag(initial.id!!)
                    toast.show("已删除标签")
                    onClose()
                },
                style = MochiButtonStyle.Outlined,
                modifier = Modifier.fillMaxWidth(),
            ) {
                MochiLucideIcon("trash", size = 18.dp)
                Text("删除标签")
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
