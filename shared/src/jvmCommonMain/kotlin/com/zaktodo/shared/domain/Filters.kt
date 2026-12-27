package com.zaktodo.shared.domain

import com.zaktodo.shared.model.Priority
import com.zaktodo.shared.model.Project
import com.zaktodo.shared.model.Tag
import com.zaktodo.shared.model.Task

/** 智能视图 / 筛选器。 */
enum class SmartView(val key: String, val label: String) {
    TODAY("today", "今日"),
    INBOX("inbox", "收件箱"),
    UPCOMING("upcoming", "即将到来"),
    OVERDUE("overdue", "已过期"),
    COMPLETED("completed", "已完成"),
    ALL("all", "全部"),
    ARCHIVED("archived", "已归档"),
    TRASH("trash", "回收站"),
    QUADRANT("quadrant", "四象限");

    companion object {
        fun fromKey(key: String?): SmartView = entries.firstOrNull { it.key == key } ?: TODAY
    }
}

enum class SortMode(val label: String) {
    SMART("智能排序"),
    MANUAL("手动排序"),
    DUE("按截止时间"),
    PRIORITY("按优先级"),
    CREATED("按创建时间"),
    TITLE("按标题"),
}

/** 四象限。 */
enum class Quadrant(val label: String) {
    Q1("重要且紧急"),
    Q2("重要不紧急"),
    Q3("紧急不重要"),
    Q4("不重要不紧急"),
}

data class TaskFilter(
    val view: SmartView = SmartView.TODAY,
    val projectId: String? = null,
    val tagId: String? = null,
    val priority: Priority? = null,
    val query: String = "",
    val sort: SortMode = SortMode.SMART,
)

object TaskFilters {

    fun quadrantOf(task: Task, now: Long): Quadrant {
        val important = task.priority == Priority.HIGH || task.priority == Priority.MEDIUM
        val urgent = !task.completed && task.dueAt != null && task.dueAt <= ZakDates.endOfDay(now)
        return when {
            important && urgent -> Quadrant.Q1
            important -> Quadrant.Q2
            urgent -> Quadrant.Q3
            else -> Quadrant.Q4
        }
    }

    fun isOverdue(task: Task, now: Long): Boolean =
        !task.completed && task.dueAt != null && task.dueAt < ZakDates.startOfDay(now)

    fun isDueToday(task: Task, now: Long): Boolean {
        val due = task.dueAt ?: return false
        return due >= ZakDates.startOfDay(now) && due <= ZakDates.endOfDay(now)
    }

    fun apply(
        tasks: List<Task>,
        filter: TaskFilter,
        projects: List<Project>,
        tags: List<Tag>,
        now: Long = ZakDates.now(),
    ): List<Task> {
        val todayStart = ZakDates.startOfDay(now)
        val todayEnd = ZakDates.endOfDay(now)
        var list = tasks.filter { t ->
            when (filter.view) {
                SmartView.TRASH -> t.deletedAt != null
                SmartView.ARCHIVED -> t.deletedAt == null && t.archived
                else -> t.deletedAt == null && !t.archived
            }
        }
        list = when (filter.view) {
            SmartView.TODAY -> list.filter { t ->
                t.dueAt != null && t.dueAt <= todayEnd &&
                    (!t.completed || (t.completedAt ?: 0) >= todayStart)
            }
            SmartView.INBOX -> list.filter { it.projectId == null && !it.completed }
            SmartView.UPCOMING -> list.filter { !it.completed && it.dueAt != null && it.dueAt > todayEnd }
            SmartView.OVERDUE -> list.filter { !it.completed && it.dueAt != null && it.dueAt < todayStart }
            SmartView.COMPLETED -> list.filter { it.completed }
            SmartView.ALL, SmartView.ARCHIVED, SmartView.TRASH -> list
            SmartView.QUADRANT -> list.filter { !it.completed }
        }
        filter.projectId?.let { pid -> list = list.filter { it.projectId == pid } }
        filter.tagId?.let { tid -> list = list.filter { tid in it.tags } }
        filter.priority?.let { p -> list = list.filter { it.priority == p } }

        val q = filter.query.trim().lowercase()
        if (q.isNotEmpty()) {
            val projectNames = projects.associate { it.id to it.name.lowercase() }
            val tagNames = tags.associate { it.id to it.name.lowercase() }
            list = list.filter { t ->
                t.title.lowercase().contains(q) ||
                    t.notes.lowercase().contains(q) ||
                    t.subtasks.any { it.title.lowercase().contains(q) } ||
                    (t.projectId?.let { projectNames[it] }?.contains(q) == true) ||
                    t.tags.any { tagNames[it]?.contains(q) == true }
            }
        }

        return when (filter.sort) {
            SortMode.SMART -> list.sortedWith(
                compareBy<Task> { it.completed }
                    .thenBy { t ->
                        val due = t.dueAt
                        when {
                            due == null -> 3
                            due < todayStart -> 0
                            due <= todayEnd -> 1
                            else -> 2
                        }
                    }
                    .thenBy { it.dueAt ?: Long.MAX_VALUE }
                    .thenByDescending { it.priority.ordinal }
                    .thenBy { it.sortOrder },
            )
            SortMode.MANUAL -> list.sortedWith(compareBy<Task> { it.sortOrder }.thenBy { it.createdAt })
            SortMode.DUE -> list.sortedWith(
                compareBy<Task> { it.dueAt ?: Long.MAX_VALUE }.thenByDescending { it.priority.ordinal },
            )
            SortMode.PRIORITY -> list.sortedWith(
                compareByDescending<Task> { it.priority.ordinal }.thenBy { it.dueAt ?: Long.MAX_VALUE },
            )
            SortMode.CREATED -> list.sortedByDescending { it.createdAt }
            SortMode.TITLE -> list.sortedBy { it.title.lowercase() }
        }
    }
}
