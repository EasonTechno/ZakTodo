package com.zaktodo.shared.model

import kotlinx.serialization.Serializable

/** 任务优先级（四象限视图由优先级 + 截止时间推导）。 */
@Serializable
enum class Priority(val label: String) {
    NONE("无"),
    LOW("低"),
    MEDIUM("中"),
    HIGH("高"),
}

/** 重复规则预设。 */
@Serializable
enum class Recurrence(val label: String) {
    NONE("不重复"),
    DAILY("每天"),
    WEEKLY("每周"),
    MONTHLY("每月"),
    YEARLY("每年"),
    CUSTOM("自定义"),
}

/** 自定义重复的单位。 */
@Serializable
enum class RecurrenceUnit(val label: String) {
    DAY("天"),
    WEEK("周"),
    MONTH("月"),
    YEAR("年"),
}

@Serializable
data class Subtask(
    val id: String,
    val title: String,
    val done: Boolean = false,
)

/**
 * 任务。所有时间字段为 epoch millis（本地时区解释）；同步采用 LWW（updatedAt）。
 * `deletedAt` 非空表示在回收站（墓碑记录会同步到服务端）；`archived` 表示归档。
 */
@Serializable
data class Task(
    val id: String,
    val projectId: String? = null,
    val title: String = "",
    val notes: String = "",
    val completed: Boolean = false,
    val completedAt: Long? = null,
    val priority: Priority = Priority.NONE,
    val dueAt: Long? = null,
    val dueHasTime: Boolean = false,
    val remindAt: Long? = null,
    val recurrence: Recurrence = Recurrence.NONE,
    val recurrenceInterval: Int = 1,
    val recurrenceUnit: RecurrenceUnit = RecurrenceUnit.DAY,
    val recurrenceWeekdays: List<Int> = emptyList(),
    val tags: List<String> = emptyList(),
    val subtasks: List<Subtask> = emptyList(),
    val sortOrder: Double = 0.0,
    val archived: Boolean = false,
    val deletedAt: Long? = null,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
)

/** 项目（列表）。 */
@Serializable
data class Project(
    val id: String,
    val name: String,
    val colorArgb: Long = 0xFF4F46E5,
    val icon: String = "folder",
    val sortOrder: Double = 0.0,
    val archived: Boolean = false,
    val deletedAt: Long? = null,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
)

/** 标签。 */
@Serializable
data class Tag(
    val id: String,
    val name: String,
    val colorArgb: Long = 0xFF0EA5E9,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
    val deletedAt: Long? = null,
)

/** 服务端同步请求：上传本地 dirty 记录 + 待永久清除的 id。 */
@Serializable
data class SyncRequest(
    val since: Long = 0,
    val changes: ChangeSet = ChangeSet(),
    val purgedTaskIds: List<String> = emptyList(),
    val purgedProjectIds: List<String> = emptyList(),
    val purgedTagIds: List<String> = emptyList(),
)

@Serializable
data class ChangeSet(
    val tasks: List<Task> = emptyList(),
    val projects: List<Project> = emptyList(),
    val tags: List<Tag> = emptyList(),
)

/** 服务端同步响应：该账号下的完整数据集（已按 LWW 合并）。 */
@Serializable
data class SyncResponse(
    val tasks: List<Task> = emptyList(),
    val projects: List<Project> = emptyList(),
    val tags: List<Tag> = emptyList(),
    val serverTime: Long = 0,
    val error: String? = null,
)

@Serializable
data class AuthRequest(val username: String, val password: String)

@Serializable
data class UserDto(val id: Long = 0, val username: String = "")

@Serializable
data class AuthResponse(val user: UserDto? = null, val token: String? = null, val error: String? = null)

/** 数据备份文件（导出/导入）。 */
@Serializable
data class BackupFile(
    val version: Int = 1,
    val exportedAt: Long = 0,
    val tasks: List<Task> = emptyList(),
    val projects: List<Project> = emptyList(),
    val tags: List<Tag> = emptyList(),
)

@Serializable
enum class ThemeMode(val label: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色"),
    DARK("深色"),
}

/** 本地设置（仅本机，存 KV）。 */
@Serializable
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** mochi-ios 配色默认开启 */
    val iosColors: Boolean = true,
    /** 液态玻璃默认开启 */
    val liquidGlass: Boolean = true,
    /** 默认视图：today / inbox / upcoming / all */
    val defaultView: String = "today",
    /** 一周起始日：1 = 周一，7 = 周日 */
    val weekStart: Int = 1,
    val notificationsEnabled: Boolean = true,
    val autoSync: Boolean = true,
    val serverUrl: String = "",
    val token: String = "",
    val username: String = "",
    val userId: Long = 0,
    val lastSyncAt: Long = 0,
    val guideSeen: Boolean = false,
)

/** 预设的柔和品牌色（项目/标签选择器使用）。 */
val ZakPalette: List<Long> = listOf(
    0xFF4F46E5, // indigo
    0xFF0EA5E9, // sky
    0xFF10B981, // emerald
    0xFFF59E0B, // amber
    0xFFEF4444, // red
    0xFFEC4899, // pink
    0xFF8B5CF6, // violet
    0xFF14B8A6, // teal
    0xFFF97316, // orange
    0xFF64748B, // slate
)

/** 项目可选图标（均为 mochi-icons 内置 Lucide 名称）。 */
val ZakProjectIcons: List<String> = listOf(
    "folder", "briefcase", "house", "book-open", "heart", "star", "flag", "lightbulb",
    "dumbbell", "shopping-cart", "plane", "graduation-cap", "code", "music", "camera", "coffee",
)
