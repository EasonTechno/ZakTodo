@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.zaktodo.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import com.zaktodo.shared.data.ZakStore
import com.zaktodo.shared.domain.SmartView
import com.zaktodo.shared.platform.InAppNotifications
import com.zaktodo.shared.platform.createZakPlatform
import com.zaktodo.shared.ui.AboutScreen
import com.zaktodo.shared.ui.AppearanceScreen
import com.zaktodo.shared.ui.CalendarScreen
import com.zaktodo.shared.ui.DataScreen
import com.zaktodo.shared.ui.DesktopShell
import com.zaktodo.shared.ui.GeneralScreen
import com.zaktodo.shared.ui.MeScreen
import com.zaktodo.shared.ui.ProjectEditorContent
import com.zaktodo.shared.ui.ProjectsScreen
import com.zaktodo.shared.ui.RemindersScreen
import com.zaktodo.shared.ui.SearchScreen
import com.zaktodo.shared.ui.StatsScreen
import com.zaktodo.shared.ui.SyncScreen
import com.zaktodo.shared.ui.TagEditorContent
import com.zaktodo.shared.ui.TagsScreen
import com.zaktodo.shared.ui.TaskEditorContent
import com.zaktodo.shared.ui.TasksScreen
import com.zaktodo.shared.ui.TodayScreen
import com.zaktodo.shared.ui.ZakTodoTheme
import com.zaktodo.shared.ui.ZakUiState
import kotlinx.collections.immutable.persistentListOf
import ui.feice.mochi.basic.MochiSheet
import ui.feice.mochi.basic.MochiSheetDetent
import ui.feice.mochi.basic.MochiTabItem
import ui.feice.mochi.basic.MochiToastHost
import ui.feice.mochi.basic.MochiToastState
import ui.feice.mochi.basic.rememberMochiSheetState
import ui.feice.mochi.basic.rememberMochiToastState
import ui.feice.mochi.effect.overscroll.ProvideMochiOverscroll
import ui.feice.mochi.effect.privacy.MochiPrivacyScreen
import ui.feice.mochi.icons.MochiIconStyle
import ui.feice.mochi.icons.MochiLucideIcon
import ui.feice.mochi.navigation.MochiGuideHost
import ui.feice.mochi.navigation.MochiGuideStep
import ui.feice.mochi.navigation.MochiNavHost
import ui.feice.mochi.navigation.MochiNavigator
import ui.feice.mochi.navigation.MochiTabScaffold
import ui.feice.mochi.navigation.rememberMochiNavigator
import ui.feice.mochi.navigation.rememberMochiTabScaffoldState
import ui.feice.mochi.theme.MochiDefaults

/** 应用级依赖持有者：由 Android `MainActivity` 与桌面端 `Main.kt` 共享（桌面端用于包裹窗口装饰器）。 */
class ZakAppHolder(
    val store: ZakStore,
    val ui: ZakUiState,
)

@Composable
fun rememberZakAppHolder(): ZakAppHolder {
    val platform = remember { createZakPlatform() }
    val store = remember { ZakStore(platform.createLocalDatabase(), platform) }
    val ui = remember { ZakUiState(SmartView.fromKey(store.settings.defaultView)) }
    return remember { ZakAppHolder(store, ui) }
}

/**
 * ZakTodo 应用根。全部界面来自 mochi-compose：MochiTheme/MochiIosTheme + 液态玻璃、MochiPrivacyScreen、
 * MochiNavHost 路由、MochiToastHost、MochiSheet 编辑器、MochiGuideHost 新手引导、MochiTabScaffold（窄屏）/ 桌面多栏。
 */
@Composable
fun ZakTodoApp(holder: ZakAppHolder? = null) {
    val h = holder ?: rememberZakAppHolder()
    val store = h.store
    val ui = h.ui
    val toast = rememberMochiToastState()
    val nav = rememberMochiNavigator("main")
    val editorSheet = rememberMochiSheetState(detents = listOf(MochiSheetDetent.Large), initial = MochiSheetDetent.Large)
    val projectSheet = rememberMochiSheetState(detents = listOf(MochiSheetDetent.Large), initial = MochiSheetDetent.Large)
    val tagSheet = rememberMochiSheetState(detents = listOf(MochiSheetDetent.Large), initial = MochiSheetDetent.Large)

    DisposableEffect(store) {
        val listener: (String, String) -> Unit = { title, body -> toast.show(title, subtitle = body) }
        InAppNotifications.listener = listener
        onDispose {
            if (InAppNotifications.listener === listener) InAppNotifications.listener = null
        }
    }

    // 启动后自动同步（已登录且开启自动同步）
    LaunchedEffect(store) {
        if (store.settings.token.isNotBlank() && store.settings.autoSync) {
            runCatching { store.syncNow() }
        }
    }

    LaunchedEffect(ui.editorTick) { if (ui.editorDraft != null) editorSheet.show() }
    LaunchedEffect(ui.projectTick) { if (ui.projectEditor != null) projectSheet.show() }
    LaunchedEffect(ui.tagTick) { if (ui.tagEditor != null) tagSheet.show() }

    ZakTodoTheme(store) {
        ProvideMochiOverscroll {
            MochiPrivacyScreen(enabled = true) {
                Box(Modifier.fillMaxSize().background(MochiDefaults.groupedBackground())) {
                        MochiNavHost(navigator = nav, modifier = Modifier.fillMaxSize()) { route ->
                            ZakRoute(route, store, ui, toast, nav)
                        }
                        MochiToastHost(toast)

                        MochiSheet(state = editorSheet, onDismiss = { ui.editorDraft = null }) {
                            val draft = ui.editorDraft
                            if (draft != null) {
                                TaskEditorContent(
                                    store = store,
                                    initial = draft,
                                    toast = toast,
                                    onClose = {
                                        editorSheet.hide()
                                        ui.editorDraft = null
                                    },
                                )
                            }
                        }
                        MochiSheet(state = projectSheet, onDismiss = { ui.projectEditor = null }) {
                            val draft = ui.projectEditor
                            if (draft != null) {
                                ProjectEditorContent(
                                    store = store,
                                    initial = draft,
                                    toast = toast,
                                    onClose = {
                                        projectSheet.hide()
                                        ui.projectEditor = null
                                    },
                                )
                            }
                        }
                        MochiSheet(state = tagSheet, onDismiss = { ui.tagEditor = null }) {
                            val draft = ui.tagEditor
                            if (draft != null) {
                                TagEditorContent(
                                    store = store,
                                    initial = draft,
                                    toast = toast,
                                    onClose = {
                                        tagSheet.hide()
                                        ui.tagEditor = null
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

@Composable
private fun ZakRoute(route: String, store: ZakStore, ui: ZakUiState, toast: MochiToastState, nav: MochiNavigator) {
    when (route) {
        "main" -> MainContent(store, ui, toast, nav)
        "search" -> SearchScreen(store, ui, toast)
        "projects" -> ProjectsScreen(store, ui, toast)
        "tags" -> TagsScreen(store, ui, toast)
        "settings/appearance" -> AppearanceScreen(store, toast)
        "settings/general" -> GeneralScreen(store, ui, toast)
        "settings/reminders" -> RemindersScreen(store, toast)
        "settings/sync" -> SyncScreen(store, toast)
        "settings/data" -> DataScreen(store, toast)
        "settings/about" -> AboutScreen(store)
        else -> {
            MainContent(store, ui, toast, nav)
        }
    }
}

@Composable
private fun MainContent(store: ZakStore, ui: ZakUiState, toast: MochiToastState, nav: MochiNavigator) {
    val desktop = store.platform.isDesktop
    val steps = remember(desktop) {
        if (desktop) {
            listOf(
                MochiGuideStep("desk_new_task", "新建任务", "点击「+」创建任务"),
                MochiGuideStep("desk_sidebar", "视图与项目", "在左侧切换"),
            )
        } else {
            listOf(
                MochiGuideStep("today_fab", "添加任务", "点击「+」新建任务"),
                MochiGuideStep("today_stats", "今日概览", null),
            )
        }
    }
    var step by remember { mutableIntStateOf(0) }
    val showGuide = !store.settings.guideSeen && step < steps.size
    MochiGuideHost(
        step = if (showGuide) steps[step] else null,
        onDismiss = {
            if (step + 1 < steps.size) {
                step++
            } else {
                store.markGuideSeen()
                step = 0
            }
        },
        modifier = Modifier.fillMaxSize(),
    ) {
        if (desktop) DesktopShell(store, ui, toast, nav) else MobileTabs(store, ui, toast, nav)
    }
}

@Composable
private fun MobileTabs(store: ZakStore, ui: ZakUiState, toast: MochiToastState, nav: MochiNavigator) {
    val tabState = rememberMochiTabScaffoldState(ui.tab)
    LaunchedEffect(ui.tab) {
        if (tabState.selectedIndex != ui.tab) tabState.select(ui.tab)
    }
    val tabs = remember {
        persistentListOf(
            MochiTabItem(
                label = "今日",
                selectedIcon = { tint -> MochiLucideIcon("sun", tint = tint, style = MochiIconStyle.Filled) },
            ) { tint -> MochiLucideIcon("sun", tint = tint) },
            MochiTabItem(
                label = "任务",
                selectedIcon = { tint -> MochiLucideIcon("list-todo", tint = tint, style = MochiIconStyle.Filled) },
            ) { tint -> MochiLucideIcon("list-todo", tint = tint) },
            MochiTabItem(
                label = "日历",
                selectedIcon = { tint -> MochiLucideIcon("calendar-days", tint = tint, style = MochiIconStyle.Filled) },
            ) { tint -> MochiLucideIcon("calendar-days", tint = tint) },
            MochiTabItem(
                label = "统计",
                selectedIcon = { tint -> MochiLucideIcon("chart-column", tint = tint, style = MochiIconStyle.Filled) },
            ) { tint -> MochiLucideIcon("chart-column", tint = tint) },
            MochiTabItem(
                label = "我的",
                selectedIcon = { tint -> MochiLucideIcon("circle-user-round", tint = tint, style = MochiIconStyle.Filled) },
            ) { tint -> MochiLucideIcon("circle-user-round", tint = tint) },
        )
    }
    MochiTabScaffold(items = tabs, state = tabState, onSelect = { ui.tab = it }) { page ->
        when (page) {
            0 -> TodayScreen(store, ui, toast, nav)
            1 -> TasksScreen(store, ui, toast)
            2 -> CalendarScreen(store, ui, toast)
            3 -> StatsScreen(store, ui)
            else -> MeScreen(store, ui, toast, nav)
        }
    }
}

/**
 * 桌面端全局快捷键：⌘/Ctrl+N 新建任务、⌘/Ctrl+1..6 切换视图、⌘/Ctrl+E 编辑所选任务、⌘/Ctrl+Enter 完成/取消所选任务。
 */
fun handleZakDesktopKey(event: KeyEvent, holder: ZakAppHolder): Boolean {
    if (event.type != KeyEventType.KeyDown) return false
    if (event.isAltPressed) return false
    if (!event.isMetaPressed && !event.isCtrlPressed) return false
    val ui = holder.ui
    return when (event.key) {
        Key.N -> {
            ui.desktopPage = "tasks"
            ui.openTask(null, null)
            true
        }
        Key.One -> {
            ui.desktopPage = "tasks"
            ui.selectView(SmartView.TODAY)
            true
        }
        Key.Two -> {
            ui.desktopPage = "tasks"
            ui.selectView(SmartView.INBOX)
            true
        }
        Key.Three -> {
            ui.desktopPage = "tasks"
            ui.selectView(SmartView.UPCOMING)
            true
        }
        Key.Four -> {
            ui.desktopPage = "calendar"
            true
        }
        Key.Five -> {
            ui.desktopPage = "stats"
            true
        }
        Key.Six -> {
            ui.desktopPage = "settings"
            true
        }
        Key.E -> {
            val task = holder.store.taskById(ui.desktopDetailId)
            if (task != null) {
                ui.openTask(task)
                true
            } else {
                false
            }
        }
        Key.Enter -> {
            val task = holder.store.taskById(ui.desktopDetailId)
            if (task != null) {
                holder.store.setCompleted(task.id, !task.completed)
                true
            } else {
                false
            }
        }
        else -> false
    }
}
