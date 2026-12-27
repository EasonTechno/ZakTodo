package com.zaktodo.shared.domain

import com.zaktodo.shared.model.Recurrence
import com.zaktodo.shared.model.RecurrenceUnit
import com.zaktodo.shared.model.Task
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** 重复任务引擎：按本地时区推进 dueAt / remindAt，并生成下一次任务。 */
object RecurrenceEngine {

    fun nextDue(task: Task, now: Long): Long? {
        if (task.recurrence == Recurrence.NONE) return null
        val base = task.dueAt ?: now
        val zone = ZoneId.systemDefault()
        val zdt = Instant.ofEpochMilli(base).atZone(zone)
        val interval = task.recurrenceInterval.coerceAtLeast(1)
        val nextDate: LocalDate = when (task.recurrence) {
            Recurrence.DAILY -> zdt.toLocalDate().plusDays(1)
            Recurrence.WEEKLY -> nextWeekly(zdt.toLocalDate(), task.recurrenceWeekdays, 1)
            Recurrence.MONTHLY -> zdt.toLocalDate().plusMonths(1)
            Recurrence.YEARLY -> zdt.toLocalDate().plusYears(1)
            Recurrence.CUSTOM -> when (task.recurrenceUnit) {
                RecurrenceUnit.DAY -> zdt.toLocalDate().plusDays(interval.toLong())
                RecurrenceUnit.WEEK -> nextWeekly(zdt.toLocalDate(), task.recurrenceWeekdays, interval)
                RecurrenceUnit.MONTH -> zdt.toLocalDate().plusMonths(interval.toLong())
                RecurrenceUnit.YEAR -> zdt.toLocalDate().plusYears(interval.toLong())
            }
            Recurrence.NONE -> return null
        }
        val time = if (task.dueHasTime) zdt.toLocalTime() else LocalTime.MIDNIGHT
        return nextDate.atTime(time).atZone(zone).toInstant().toEpochMilli()
    }

    private fun nextWeekly(from: LocalDate, weekdays: List<Int>, intervalWeeks: Int): LocalDate {
        val days = weekdays.filter { it in 1..7 }.distinct().sorted()
        if (days.isEmpty()) return from.plusWeeks(intervalWeeks.toLong().coerceAtLeast(1))
        for (i in 1..7) {
            val candidate = from.plusDays(i.toLong())
            if (candidate.dayOfWeek.value in days) return candidate
        }
        return from.plusWeeks(intervalWeeks.toLong().coerceAtLeast(1))
    }

    fun nextRemindAt(task: Task, nextDue: Long): Long? {
        val remind = task.remindAt ?: return null
        val due = task.dueAt ?: return null
        return nextDue + (remind - due)
    }

    /** 完成重复任务后生成下一次任务（新 id，子任务重置，保留优先级/标签/备注等）。 */
    fun spawnNext(task: Task, now: Long = ZakDates.now()): Task? {
        var next = nextDue(task, now) ?: return null
        var guard = 0
        while (next <= now && guard++ < 400) {
            next = nextDue(task.copy(dueAt = next), now) ?: break
        }
        return task.copy(
            id = ZakDates.newId(),
            completed = false,
            completedAt = null,
            dueAt = next,
            remindAt = nextRemindAt(task, next),
            subtasks = task.subtasks.map { it.copy(id = ZakDates.newId(), done = false) },
            createdAt = now,
            updatedAt = now,
            deletedAt = null,
            archived = false,
        )
    }

    fun label(task: Task): String {
        val base = when (task.recurrence) {
            Recurrence.NONE -> return ""
            Recurrence.DAILY -> "每天"
            Recurrence.WEEKLY -> {
                val days = task.recurrenceWeekdays.filter { it in 1..7 }.sorted()
                if (days.isEmpty()) "每周" else "每周 " + days.joinToString("、") { ZakDates.weekdayShort(it).removePrefix("周") }
            }
            Recurrence.MONTHLY -> "每月"
            Recurrence.YEARLY -> "每年"
            Recurrence.CUSTOM -> "每 ${task.recurrenceInterval.coerceAtLeast(1)} ${task.recurrenceUnit.label}"
        }
        if (task.recurrence == Recurrence.CUSTOM || task.recurrence == Recurrence.WEEKLY) {
            val days = task.recurrenceWeekdays.filter { it in 1..7 }.sorted()
            if (days.isNotEmpty() && task.recurrenceUnit == RecurrenceUnit.WEEK && task.recurrence == Recurrence.CUSTOM) {
                return base + " " + days.joinToString("、") { ZakDates.weekdayShort(it).removePrefix("周") }
            }
        }
        return base
    }
}
