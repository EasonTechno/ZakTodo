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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zaktodo.shared.data.SyncStatus
import com.zaktodo.shared.data.ZakStore
import com.zaktodo.shared.domain.SmartView
import com.zaktodo.shared.domain.SortMode
import com.zaktodo.shared.domain.TaskFilter
import com.zaktodo.shared.domain.TaskFilters
import com.zaktodo.shared.domain.ZakDates
import com.zaktodo.shared.model.ThemeMode
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import ui.feice.mochi.basic.MochiActivityIndicator
import ui.feice.mochi.basic.MochiBarIconButton
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiConfirmationDialog
import ui.feice.mochi.basic.MochiDialogAction
import ui.feice.mochi.basic.MochiDialogActionRole
import ui.feice.mochi.basic.MochiDropdown
import ui.feice.mochi.basic.MochiItem
import ui.feice.mochi.basic.MochiListTextFieldRow
import ui.feice.mochi.basic.MochiSearchBar
import ui.feice.mochi.basic.MochiSegmentedControl
import ui.feice.mochi.basic.MochiSwitch
import ui.feice.mochi.basic.MochiTextField
import ui.feice.mochi.basic.MochiToastState
import ui.feice.mochi.basic.Text
import ui.feice.mochi.icons.MochiLucideIcon
import ui.feice.mochi.list.MochiListButton
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection
import ui.feice.mochi.list.MochiListStatusChip
import ui.feice.mochi.list.MochiSwipeAction
import ui.feice.mochi.list.MochiSwipeRow
import ui.feice.mochi.markdown.MochiMarkdown
import ui.feice.mochi.navigation.MochiBackButton
import ui.feice.mochi.navigation.MochiLazyCompactTitleScaffold
import ui.feice.mochi.navigation.MochiLazyLargeTitleScaffold
import ui.feice.mochi.navigation.MochiNavigator
import ui.feice.mochi.theme.MochiTheme

// ───────────────────────── 我的（设置中心） ─────────────────────────

@Composable
fun MeScreen(
    store: ZakStore,
    ui: ZakUiState,
    toast: MochiToastState,
    nav: MochiNavigator,
    desktop: Boolean = false,
) {
    val settings = store.settings
    val loggedIn = settings.token.isNotBlank()
    val archivedCount = store.tasks.count { it.deletedAt == null && it.archived && !it.completed }
    val trashCount = store.tasks.count { it.deletedAt != null }
    val now = rememberNow()
    MochiLazyLargeTitleScaffold(
        title = "我的",
        subtitle = if (loggedIn) "已登录 ${settings.username}" else "本地模式",
    ) {
        item(key = "me-account") {
            MochiListSection {
                MochiListRow(
                    title = if (loggedIn) settings.username else "登录 / 注册账号",
                    subtitle = if (loggedIn) {
                        if (settings.lastSyncAt > 0) "上次同步 ${ZakDates.formatRelative(settings.lastSyncAt, now)}" else "已登录，尚未同步"
                    } else null,
                    leading = { MochiLucideIcon(if (loggedIn) "cloud-check" else "cloud") },
                    chevron = true,
                    onClick = { nav.push("settings/sync") },
                )
            }
        }
        item(key = "me-manage") {
            MochiListSection(header = "任务管理") {
                MochiListRow(
                    title = "项目",
                    value = "${store.activeProjects.size}",
                    leading = { MochiLucideIcon("folder") },
                    chevron = true,
                    onClick = { nav.push("projects") },
                )
                MochiListRow(
                    title = "标签",
                    value = "${store.activeTags.size}",
                    leading = { MochiLucideIcon("tag") },
                    chevron = true,
                    onClick = { nav.push("tags") },
                )
                MochiListRow(
                    title = "已归档",
                    value = "$archivedCount",
                    leading = { MochiLucideIcon("archive") },
                    chevron = true,
                    onClick = {
                        ui.selectView(SmartView.ARCHIVED)
                        if (desktop) ui.desktopPage = "tasks" else ui.tab = 1
                    },
                )
                MochiListRow(
                    title = "回收站",
                    value = "$trashCount",
                    leading = { MochiLucideIcon("trash") },
                    chevron = true,
                    onClick = {
                        ui.selectView(SmartView.TRASH)
                        if (desktop) ui.desktopPage = "tasks" else ui.tab = 1
                    },
                )
            }
        }
        item(key = "me-settings") {
            MochiListSection(header = "设置") {
                MochiListRow(
                    title = "外观",
                    subtitle = "iOS 配色${if (settings.iosColors) "开" else "关"} · 液态玻璃${if (settings.liquidGlass) "开" else "关"} · ${settings.themeMode.label}",
                    leading = { MochiLucideIcon("palette") },
                    chevron = true,
                    onClick = { nav.push("settings/appearance") },
                )
                MochiListRow(
                    title = "通知与提醒",
                    subtitle = if (settings.notificationsEnabled) "已开启" else "已关闭",
                    leading = { MochiLucideIcon("bell") },
                    chevron = true,
                    onClick = { nav.push("settings/reminders") },
                )
                MochiListRow(
                    title = "通用",
                    leading = { MochiLucideIcon("sliders-horizontal") },
                    chevron = true,
                    onClick = { nav.push("settings/general") },
                )
            }
        }
        item(key = "me-data") {
            MochiListSection(header = "数据") {
                MochiListRow(
                    title = "导出与导入",
                    leading = { MochiLucideIcon("database") },
                    chevron = true,
                    onClick = { nav.push("settings/data") },
                )
                MochiListRow(
                    title = "新手引导",
                    leading = { MochiLucideIcon("info") },
                    chevron = true,
                    onClick = {
                        store.resetGuide()
                        ui.tab = 0
                        if (desktop) {
                            ui.desktopPage = "tasks"
                            ui.selectView(SmartView.TODAY)
                        }
                        toast.show("回到首页后会重新显示引导")
                    },
                )
                MochiListRow(
                    title = "关于 ZakTodo",
                    value = "1.0.0",
                    leading = { MochiLucideIcon("info") },
                    chevron = true,
                    onClick = { nav.push("settings/about") },
                )
            }
        }
        item(key = "me-spacer") { Spacer(Modifier.height(96.dp)) }
    }
}

// ───────────────────────── 外观 ─────────────────────────

@Composable
fun AppearanceScreen(store: ZakStore, toast: MochiToastState) {
    val settings = store.settings
    val scheme = MochiTheme.colorScheme
    MochiLazyCompactTitleScaffold(
        title = "外观",
        navigationIcon = { MochiBackButton() },
    ) {
        item(key = "appearance-mochi") {
            MochiListSection(header = "mochi 视觉") {
                MochiListRow(
                    title = "iOS 配色",
                    leading = { MochiLucideIcon("palette") },
                    trailing = {
                        MochiSwitch(
                            checked = settings.iosColors,
                            onCheckedChange = { v -> store.updateSettings { it.copy(iosColors = v) } },
                        )
                    },
                )
                MochiListRow(
                    title = "液态玻璃",
                    subtitle = if (store.platform.softwareRenderer) "当前设备不支持液态玻璃" else null,
                    leading = { MochiLucideIcon("layers") },
                    trailing = {
                        MochiSwitch(
                            checked = settings.liquidGlass,
                            onCheckedChange = { v -> store.updateSettings { it.copy(liquidGlass = v) } },
                        )
                    },
                )
            }
        }
        item(key = "appearance-mode") {
            MochiListSection(header = "深浅色") {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MochiSegmentedControl(
                        selectedIndex = settings.themeMode.ordinal,
                        onSelect = { idx -> store.updateSettings { it.copy(themeMode = ThemeMode.entries[idx]) } },
                        items = persistentListOf("跟随系统", "浅色", "深色"),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        item(key = "appearance-spacer") { Spacer(Modifier.height(32.dp)) }
    }
}

// ───────────────────────── 通用 ─────────────────────────

private val defaultViewOptions: List<Pair<String, String>> = listOf(
    "today" to "今日",
    "inbox" to "收件箱",
    "upcoming" to "即将到来",
    "all" to "全部",
)

@Composable
fun GeneralScreen(store: ZakStore, ui: ZakUiState, toast: MochiToastState) {
    val settings = store.settings
    var viewOpen by remember { mutableStateOf(false) }
    val viewIdx = defaultViewOptions.indexOfFirst { it.first == settings.defaultView }.coerceAtLeast(0)
    val scheme = MochiTheme.colorScheme
    MochiLazyCompactTitleScaffold(
        title = "通用",
        navigationIcon = { MochiBackButton() },
    ) {
        item(key = "general-view") {
            MochiListSection(header = "默认视图") {
                MochiListRow(
                    title = "默认视图",
                    leading = { MochiLucideIcon("layout-list") },
                    trailing = {
                        MochiDropdown(
                            expanded = viewOpen,
                            onExpandedChange = { viewOpen = it },
                            items = remember { defaultViewOptions.map { MochiItem(it.second) }.toImmutableList() },
                            onItemClick = { idx ->
                                val key = defaultViewOptions[idx].first
                                store.updateSettings { it.copy(defaultView = key) }
                                ui.view = SmartView.fromKey(key)
                                toast.show("默认视图已设为「${defaultViewOptions[idx].second}」")
                            },
                            selectedIndex = viewIdx,
                        ) {
                            Text(defaultViewOptions[viewIdx].second)
                        }
                    },
                )
            }
        }
        item(key = "general-week") {
            MochiListSection(header = "日历") {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("一周起始日", style = MochiTheme.textStyles.body, color = scheme.onSurface)
                    MochiSegmentedControl(
                        selectedIndex = if (settings.weekStart == 7) 1 else 0,
                        onSelect = { idx ->
                            store.updateSettings { it.copy(weekStart = if (idx == 1) 7 else 1) }
                            toast.show("一周起始日已设为${if (idx == 1) "周日" else "周一"}")
                        },
                        items = persistentListOf("周一", "周日"),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        item(key = "general-spacer") { Spacer(Modifier.height(32.dp)) }
    }
}

// ───────────────────────── 通知与提醒 ─────────────────────────

@Composable
fun RemindersScreen(store: ZakStore, toast: MochiToastState) {
    val settings = store.settings
    val now = rememberNow()
    val scheme = MochiTheme.colorScheme
    val planned = store.tasks
        .filter { it.deletedAt == null && !it.completed && it.remindAt != null && it.remindAt!! > now }
        .sortedBy { it.remindAt }
    MochiLazyCompactTitleScaffold(
        title = "通知与提醒",
        navigationIcon = { MochiBackButton() },
    ) {
        item(key = "reminders-switch") {
            MochiListSection(header = "任务提醒") {
                MochiListRow(
                    title = "启用通知提醒",
                    subtitle = if (store.platform.notificationsAvailable) null else "当前平台不可用",
                    leading = { MochiLucideIcon("bell") },
                    trailing = {
                        MochiSwitch(
                            checked = settings.notificationsEnabled,
                            onCheckedChange = { v ->
                                store.updateSettings { it.copy(notificationsEnabled = v) }
                                toast.show(if (v) "已开启通知提醒" else "已关闭通知提醒")
                            },
                        )
                    },
                )
                MochiListRow(
                    title = "发送测试通知",
                    leading = { MochiLucideIcon("bell-ring") },
                    chevron = true,
                    onClick = {
                        store.platform.notifyNow("ZakTodo 测试通知", "通知已开启，任务到点会这样提醒你")
                        toast.show("已发送测试通知")
                    },
                )
            }
        }
        item(key = "reminders-planned") {
            MochiListSection(
                header = "已计划的提醒",
                footer = null,
            ) {
                if (planned.isEmpty()) {
                    MochiListRow(
                        title = "暂无计划提醒",
                        leading = { MochiLucideIcon("alarm-clock") },
                        enabled = false,
                    )
                } else {
                    planned.forEach { task ->
                        MochiListRow(
                            title = task.title.ifBlank { "（无标题）" },
                            subtitle = "提醒时间 ${ZakDates.formatDateTime(task.remindAt!!)}",
                            leading = { MochiLucideIcon("alarm-clock") },
                            status = {
                                MochiListStatusChip(
                                    text = ZakDates.formatDue(task.remindAt!!, true, now),
                                    containerColor = scheme.secondaryContainer,
                                    contentColor = scheme.onSecondaryContainer,
                                )
                            },
                        )
                    }
                }
            }
        }
        item(key = "reminders-spacer") { Spacer(Modifier.height(32.dp)) }
    }
}

// ───────────────────────── 账号与同步 ─────────────────────────

@Composable
fun SyncScreen(store: ZakStore, toast: MochiToastState) {
    val scope = rememberCoroutineScope()
    val settings = store.settings
    val scheme = MochiTheme.colorScheme
    val loggedIn = settings.token.isNotBlank()
    var serverUrl by remember { mutableStateOf(settings.serverUrl.ifBlank { store.platform.defaultServerUrl }) }
    var username by remember { mutableStateOf(settings.username) }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmLogout by remember { mutableStateOf(false) }
    val now = rememberNow()

    fun submit(register: Boolean) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            val auth = if (register) store.register(serverUrl, username, password) else store.login(serverUrl, username, password)
            auth.onSuccess {
                password = ""
                toast.show(if (register) "注册成功，正在同步…" else "登录成功，正在同步…")
                store.syncNow().onSuccess { msg -> toast.show(msg) }.onFailure { e ->
                    error = e.message
                    toast.show("同步失败：${e.message}")
                }
            }.onFailure { e ->
                error = e.message
            }
            busy = false
        }
    }

    fun syncNow() {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            store.syncNow().onSuccess { toast.show(it) }.onFailure { e ->
                error = e.message
                toast.show("同步失败：${e.message}")
            }
            busy = false
        }
    }

    MochiLazyCompactTitleScaffold(
        title = "账号与同步",
        navigationIcon = { MochiBackButton() },
    ) {
        if (!loggedIn) {
            item(key = "sync-auth") {
                MochiListSection(header = "登录 / 注册") {
                    MochiListTextFieldRow(
                        value = serverUrl,
                        onValueChange = { serverUrl = it },
                        label = "服务器",
                        placeholder = store.platform.defaultServerUrl,
                    )
                    MochiListTextFieldRow(
                        value = username,
                        onValueChange = { username = it.take(32) },
                        label = "用户名",
                        placeholder = "至少 3 个字符",
                    )
                    MochiListTextFieldRow(
                        value = password,
                        onValueChange = { password = it },
                        label = "密码",
                        placeholder = "至少 6 个字符",
                        secure = true,
                    )
                }
            }
            if (error != null) {
                item(key = "sync-error") {
                    Text(
                        text = error!!,
                        color = scheme.error,
                        style = MochiTheme.textStyles.footnote,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
            item(key = "sync-buttons") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MochiButton(onClick = { submit(false) }, enabled = !busy, modifier = Modifier.weight(1f)) {
                        if (busy) {
                            MochiActivityIndicator(size = 16.dp)
                        } else {
                            MochiLucideIcon("log-in", size = 18.dp)
                        }
                        Text("登录")
                    }
                    MochiButton(onClick = { submit(true) }, style = MochiButtonStyle.Tonal, enabled = !busy, modifier = Modifier.weight(1f)) {
                        MochiLucideIcon("plus", size = 18.dp)
                        Text("注册")
                    }
                }
            }
        } else {
            item(key = "sync-account") {
                MochiListSection(header = "当前账号") {
                    MochiListRow(
                        title = settings.username,
                        subtitle = "服务器 ${settings.serverUrl}",
                        leading = { MochiLucideIcon("circle-user-round") },
                    )
                    MochiListRow(
                        title = "上次同步",
                        value = if (settings.lastSyncAt > 0) ZakDates.formatRelative(settings.lastSyncAt, now) else "尚未同步",
                        leading = { MochiLucideIcon("refresh-cw") },
                    )
                    MochiListRow(
                        title = "自动同步",
                        leading = { MochiLucideIcon("cloud") },
                        trailing = {
                            MochiSwitch(
                                checked = settings.autoSync,
                                onCheckedChange = { v ->
                                    store.updateSettings { it.copy(autoSync = v) }
                                    toast.show(if (v) "已开启自动同步" else "已关闭自动同步")
                                },
                            )
                        },
                    )
                }
            }
            if (error != null) {
                item(key = "sync-error") {
                    Text(
                        text = error!!,
                        color = scheme.error,
                        style = MochiTheme.textStyles.footnote,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
            val statusText = when {
                busy || store.syncStatus == SyncStatus.SYNCING -> "正在同步…"
                store.syncStatus == SyncStatus.SUCCESS -> store.syncMessage ?: "同步完成"
                store.syncStatus == SyncStatus.ERROR -> "同步失败：${store.lastSyncError ?: "未知错误"}"
                else -> null
            }
            if (statusText != null) {
                item(key = "sync-status") {
                    Text(
                        text = statusText,
                        color = if (store.syncStatus == SyncStatus.ERROR) scheme.error else scheme.onSurfaceVariant,
                        style = MochiTheme.textStyles.footnote,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
            item(key = "sync-actions") {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MochiButton(onClick = { syncNow() }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                        if (busy) {
                            MochiActivityIndicator(size = 16.dp)
                        } else {
                            MochiLucideIcon("refresh-cw", size = 18.dp)
                        }
                        Text(if (busy) "同步中…" else "立即同步")
                    }
                    MochiButton(onClick = { confirmLogout = true }, style = MochiButtonStyle.Outlined, modifier = Modifier.fillMaxWidth()) {
                        MochiLucideIcon("log-out", size = 18.dp)
                        Text("退出登录")
                    }
                }
            }
        }
        item(key = "sync-spacer") { Spacer(Modifier.height(32.dp)) }
    }

    MochiConfirmationDialog(
        visible = confirmLogout,
        onDismissRequest = { confirmLogout = false },
        title = "退出登录？",
        message = "退出后本地数据仍会保留，重新登录后可继续同步。",
        actions = persistentListOf(
            MochiDialogAction("退出登录", MochiDialogActionRole.Destructive) {
                store.logout()
                toast.show("已退出登录")
            },
        ),
    )
}

// ───────────────────────── 数据导出 / 导入 ─────────────────────────

@Composable
fun DataScreen(store: ZakStore, toast: MochiToastState) {
    var importText by remember { mutableStateOf("") }
    var confirmPasteImport by remember { mutableStateOf(false) }
    var lastMessage by remember { mutableStateOf<String?>(null) }
    val scheme = MochiTheme.colorScheme
    MochiLazyCompactTitleScaffold(
        title = "导出与导入",
        navigationIcon = { MochiBackButton() },
    ) {
        item(key = "data-export") {
            MochiListSection(header = "导出") {
                MochiListRow(
                    title = "导出到文件",
                    subtitle = if (store.platform.isDesktop) "下载/ZakTodo" else "下载/ZakTodo",
                    leading = { MochiLucideIcon("download") },
                    chevron = true,
                    onClick = {
                        val msg = runCatching { store.exportBackup() }.getOrElse { "导出失败：${it.message}" }
                        lastMessage = msg
                        toast.show(msg)
                    },
                )
                MochiListRow(
                    title = "复制备份 JSON",
                    leading = { MochiLucideIcon("copy") },
                    chevron = true,
                    onClick = {
                        store.platform.copyToClipboard(store.buildBackupJson())
                        toast.show("已复制备份 JSON 到剪贴板")
                    },
                )
            }
        }
        item(key = "data-import") {
            MochiListSection(header = "导入") {
                MochiListRow(
                    title = "从文件导入",
                    leading = { MochiLucideIcon("upload") },
                    chevron = true,
                    onClick = {
                        store.platform.pickJsonFile { text ->
                            if (text == null) {
                                toast.show("未选择备份文件或无法读取")
                            } else {
                                store.importBackup(text).onSuccess { msg ->
                                    lastMessage = msg
                                    toast.show(msg)
                                }.onFailure { e ->
                                    lastMessage = "导入失败：${e.message}"
                                    toast.show("导入失败：${e.message}")
                                }
                            }
                        }
                    },
                )
            }
        }
        item(key = "data-paste") {
            MochiListSection(header = "粘贴 JSON 导入") {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MochiTextField(
                        value = importText,
                        onValueChange = { importText = it },
                        placeholder = "在此粘贴备份 JSON…",
                        singleLine = false,
                        maxLines = 5,
                        clearButton = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    MochiButton(
                        onClick = { confirmPasteImport = true },
                        enabled = importText.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        MochiLucideIcon("upload", size = 18.dp)
                        Text("导入粘贴内容")
                    }
                }
            }
        }
        item(key = "data-current") {
            MochiListSection(header = "当前数据") {
                MochiListRow(title = "任务", value = "${store.tasks.size} 条", leading = { MochiLucideIcon("list-todo") })
                MochiListRow(title = "项目", value = "${store.activeProjects.size} 个", leading = { MochiLucideIcon("folder") })
                MochiListRow(title = "标签", value = "${store.activeTags.size} 个", leading = { MochiLucideIcon("tag") })
            }
        }
        if (lastMessage != null) {
            item(key = "data-last") {
                Text(
                    text = lastMessage!!,
                    style = MochiTheme.textStyles.footnote,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
        item(key = "data-spacer") { Spacer(Modifier.height(40.dp)) }
    }

    MochiConfirmationDialog(
        visible = confirmPasteImport,
        onDismissRequest = { confirmPasteImport = false },
        title = "导入并替换当前数据？",
        message = "当前本地的 ${store.tasks.size} 条任务将被备份中的内容替换。",
        actions = persistentListOf(
            MochiDialogAction("导入", MochiDialogActionRole.Primary) {
                store.importBackup(importText).onSuccess { msg ->
                    lastMessage = msg
                    importText = ""
                    toast.show(msg)
                }.onFailure { e ->
                    lastMessage = "导入失败：${e.message}"
                    toast.show("导入失败：${e.message}")
                }
            },
        ),
    )
}

// ───────────────────────── 关于 ─────────────────────────

@Composable
fun AboutScreen(store: ZakStore) {
    val scheme = MochiTheme.colorScheme
    MochiLazyCompactTitleScaffold(
        title = "关于",
        subtitle = "ZakTodo 1.0.0",
        navigationIcon = { MochiBackButton() },
    ) {
        item(key = "about-hero") {
            MochiListSection {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 24.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MochiLucideIcon("list-todo", size = 56.dp, tint = scheme.primary, contentDescription = "ZakTodo")
                    Text("ZakTodo", style = MochiTheme.textStyles.titleLarge, color = scheme.onSurface)
                    Text(
                        text = "版本 1.0.0",
                        style = MochiTheme.textStyles.footnote,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
        }
        item(key = "about-tech") {
            MochiListSection(header = "技术") {
                MochiListRow(title = "设计系统", value = "mochi-compose 0.7.1", leading = { MochiLucideIcon("layers") })
                MochiListRow(title = "iOS 外观", value = "mochi-ios 0.7.1", leading = { MochiLucideIcon("palette") })
                MochiListRow(title = "图标", value = "mochi-icons 0.7.1", leading = { MochiLucideIcon("sparkles") })
                MochiListRow(title = "Markdown", value = "mochi-markdown 0.7.1", leading = { MochiLucideIcon("file-text") })
                MochiListRow(title = "服务端", value = "Node.js + Express + SQLite", leading = { MochiLucideIcon("cloud") })
                MochiListRow(title = "当前平台", value = store.platform.platformName, leading = { MochiLucideIcon("monitor") })
            }
        }
        item(key = "about-spacer") { Spacer(Modifier.height(32.dp)) }
    }
}

// ───────────────────────── 项目管理 ─────────────────────────

@Composable
fun ProjectsScreen(store: ZakStore, ui: ZakUiState, toast: MochiToastState) {
    val scheme = MochiTheme.colorScheme
    MochiLazyCompactTitleScaffold(
        title = "项目",
        subtitle = "${store.activeProjects.size} 个项目",
        navigationIcon = { MochiBackButton() },
        actions = {
            MochiBarIconButton(onClick = { ui.openProject(null) }) {
                MochiLucideIcon("plus", contentDescription = "新建项目")
            }
        },
    ) {
        if (store.activeProjects.isEmpty()) {
            item(key = "projects-empty") {
                ZakEmpty(
                    title = "还没有项目",
                    icon = "folder",
                    actionLabel = "新建项目",
                    onAction = { ui.openProject(null) },
                )
            }
        } else {
            item(key = "projects-list") {
                MochiListSection {
                    store.activeProjects.forEach { project ->
                        val list = store.tasks.filter { it.deletedAt == null && it.projectId == project.id }
                        val done = list.count { it.completed }
                        val percent = if (list.isEmpty()) 0 else done * 100 / list.size
                        MochiSwipeRow(
                            actions = listOf(
                                MochiSwipeAction(
                                    label = "删除",
                                    color = scheme.error,
                                    onClick = {
                                        store.deleteProject(project.id)
                                        toast.show("已删除项目，任务已移入收件箱")
                                    },
                                    removesRow = true,
                                    icon = { tint -> MochiLucideIcon("trash", tint = tint, size = 18.dp) },
                                ),
                            ),
                        ) {
                            MochiListRow(
                                title = project.name,
                                subtitle = "完成 $done / ${list.size} 项",
                                value = "$percent%",
                                leading = { MochiLucideIcon(project.icon, tint = project.colorArgb.toColor()) },
                                chevron = true,
                                onClick = { ui.openProject(project) },
                            )
                        }
                    }
                }
            }
        }
        item(key = "projects-add") {
            MochiListSection {
                MochiListButton(text = "新建项目", onClick = { ui.openProject(null) })
            }
        }
        item(key = "projects-spacer") { Spacer(Modifier.height(32.dp)) }
    }
}

// ───────────────────────── 标签管理 ─────────────────────────

@Composable
fun TagsScreen(store: ZakStore, ui: ZakUiState, toast: MochiToastState) {
    val scheme = MochiTheme.colorScheme
    MochiLazyCompactTitleScaffold(
        title = "标签",
        subtitle = "${store.activeTags.size} 个标签",
        navigationIcon = { MochiBackButton() },
        actions = {
            MochiBarIconButton(onClick = { ui.openTag(null) }) {
                MochiLucideIcon("plus", contentDescription = "新建标签")
            }
        },
    ) {
        if (store.activeTags.isEmpty()) {
            item(key = "tags-empty") {
                ZakEmpty(
                    title = "还没有标签",
                    icon = "tag",
                    actionLabel = "新建标签",
                    onAction = { ui.openTag(null) },
                )
            }
        } else {
            item(key = "tags-list") {
                MochiListSection {
                    store.activeTags.forEach { tag ->
                        val count = store.tasks.count { it.deletedAt == null && tag.id in it.tags }
                        MochiSwipeRow(
                            actions = listOf(
                                MochiSwipeAction(
                                    label = "删除",
                                    color = scheme.error,
                                    onClick = {
                                        store.deleteTag(tag.id)
                                        toast.show("已删除标签")
                                    },
                                    removesRow = true,
                                    icon = { tint -> MochiLucideIcon("trash", tint = tint, size = 18.dp) },
                                ),
                            ),
                        ) {
                            MochiListRow(
                                title = tag.name,
                                subtitle = "$count 项任务",
                                leading = { MochiLucideIcon("tag", tint = tag.colorArgb.toColor()) },
                                chevron = true,
                                onClick = { ui.openTag(tag) },
                            )
                        }
                    }
                }
            }
        }
        item(key = "tags-add") {
            MochiListSection {
                MochiListButton(text = "新建标签", onClick = { ui.openTag(null) })
            }
        }
        item(key = "tags-spacer") { Spacer(Modifier.height(32.dp)) }
    }
}

// ───────────────────────── 搜索页 ─────────────────────────

@Composable
fun SearchScreen(store: ZakStore, ui: ZakUiState, toast: MochiToastState) {
    var query by remember { mutableStateOf("") }
    val now = rememberNow()
    val searchUi = remember { ZakUiState(SmartView.ALL) }
    val results = if (query.isBlank()) {
        emptyList()
    } else {
        TaskFilters.apply(
            store.tasks,
            TaskFilter(view = SmartView.ALL, query = query, sort = SortMode.SMART),
            store.projects,
            store.tags,
            now,
        )
    }
    MochiLazyCompactTitleScaffold(
        title = "搜索",
        navigationIcon = { MochiBackButton() },
        searchBar = {
            MochiSearchBar(
                query = query,
                onQueryChange = { query = it },
                placeholder = "搜索任务、备注、子任务、标签…",
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        },
    ) {
        when {
            query.isBlank() -> item(key = "search-hint") {
                ZakEmpty(
                    title = "输入关键词开始搜索",
                    icon = "search",
                )
            }
            results.isEmpty() -> item(key = "search-empty") {
                ZakEmpty(
                    title = "没有找到相关任务",
                    icon = "search",
                )
            }
            else -> item(key = "search-results") {
                ZakTaskList(
                    tasks = results,
                    store = store,
                    ui = searchUi,
                    toast = toast,
                    now = now,
                    desktop = true,
                    showProject = true,
                    header = "找到 ${results.size} 项任务",
                    onOpen = { ui.openTask(it) },
                )
            }
        }
        item(key = "search-spacer") { Spacer(Modifier.height(40.dp)) }
    }
}
