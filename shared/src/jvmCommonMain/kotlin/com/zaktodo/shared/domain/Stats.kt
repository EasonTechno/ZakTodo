package com.zaktodo.shared.domain

import com.zaktodo.shared.model.Priority
import com.zaktodo.shared.model.Project
import com.zaktodo.shared.model.Task

data class DayStat(val dayStart: Long, val label: String, val completed: Int, val created: Int)

data class ProjectStat(
    val projectId: String?,
    val name: String,
    val colorArgb: Long,
    val total: Int,
    val completed: Int,
    val overdue: Int,
)

data class ZakStats(
    val todayTotal: Int,
    val todayCompleted: Int,
    val total: Int,
    val totalCompleted: Int,
    val completionRate: Int,
    val streakDays: Int,
    val weekCompleted: Int,
    val overdue: Int,
    val upcoming: Int,
    val dailyAverage: Int,
    val last7: List<DayStat>,
    val last30: List<DayStat>,
    val byProject: List<ProjectStat>,
    val byPriority: List<Pair<Priority, Int>>,
)

/** 统计计算：完成趋势、连续打卡、项目/优先级分布。 */
object ZakStatsCalculator {

    fun compute(tasks: List<Task>, projects: List<Project>, weekStart: Int = 1, now: Long = ZakDates.now()): ZakStats {
        val live = tasks.filter { it.deletedAt == null }
        val todayStart = ZakDates.startOfDay(now)
        val todayEnd = ZakDates.endOfDay(now)

        val todayTotal = live.count { t ->
            t.dueAt != null && t.dueAt in todayStart..todayEnd
        }
        val todayCompleted = live.count { t ->
            val c = t.completedAt ?: return@count false
            c in todayStart..todayEnd
        }
        val total = live.size
        val totalCompleted = live.count { it.completed }
        val rate = if (total > 0) (totalCompleted * 100 / total) else 0
        val overdue = live.count { TaskFilters.isOverdue(it, now) }
        val upcoming = live.count { !it.completed && it.dueAt != null && it.dueAt > todayEnd }
        val weekStartMs = ZakDates.weekStartMs(now, weekStart)
        val weekCompleted = live.count { (it.completedAt ?: 0) >= weekStartMs }

        // 连续打卡：从今天（或昨天）往前数，每天至少完成 1 个任务
        val completedDays = live.mapNotNull { it.completedAt }.map { ZakDates.startOfDay(it) }.toSet()
        var streak = 0
        var cursor = todayStart
        if (todayStart !in completedDays) cursor = ZakDates.plusDaysStart(cursor, -1)
        while (cursor in completedDays) {
            streak++
            cursor = ZakDates.plusDaysStart(cursor, -1)
        }

        fun dailySeries(days: Int): List<DayStat> {
            val createdByDay = live.groupingBy { ZakDates.startOfDay(it.createdAt) }.eachCount()
            val completedByDay = live.mapNotNull { it.completedAt }.groupingBy { ZakDates.startOfDay(it) }.eachCount()
            return (days - 1 downTo 0).map { offset ->
                val day = ZakDates.plusDaysStart(todayStart, -offset.toLong())
                DayStat(
                    dayStart = day,
                    label = ZakDates.dateLabelShort(day),
                    completed = completedByDay[day] ?: 0,
                    created = createdByDay[day] ?: 0,
                )
            }
        }

        val last7 = dailySeries(7)
        val last30 = dailySeries(30)
        val activeDays = live.filter { it.createdAt > 0 }.map { ZakDates.startOfDay(it.createdAt) }.distinct().size
        val dailyAverage = if (activeDays > 0) totalCompleted / activeDays else 0

        val projectById = projects.associateBy { it.id }
        val byProject = live.groupBy { it.projectId }
            .map { (pid, list) ->
                val project = pid?.let { projectById[it] }
                val overdueCount = list.count { TaskFilters.isOverdue(it, now) }
                ProjectStat(
                    projectId = pid,
                    name = project?.name ?: "收件箱",
                    colorArgb = project?.colorArgb ?: 0xFF64748B,
                    total = list.size,
                    completed = list.count { it.completed },
                    overdue = overdueCount,
                )
            }
            .sortedWith(compareByDescending<ProjectStat> { it.total }.thenBy { it.name })

        val byPriority = Priority.entries.map { p -> p to live.count { !it.completed && it.priority == p } }

        return ZakStats(
            todayTotal = todayTotal,
            todayCompleted = todayCompleted,
            total = total,
            totalCompleted = totalCompleted,
            completionRate = rate,
            streakDays = streak,
            weekCompleted = weekCompleted,
            overdue = overdue,
            upcoming = upcoming,
            dailyAverage = dailyAverage,
            last7 = last7,
            last30 = last30,
            byProject = byProject,
            byPriority = byPriority,
        )
    }
}
