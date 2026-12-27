package com.zaktodo.shared.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID

/** 本地时区日期/时间工具（Android 与 Desktop 共用）。 */
object ZakDates {
    private val zone: ZoneId get() = ZoneId.systemDefault()

    fun now(): Long = System.currentTimeMillis()

    fun newId(): String = UUID.randomUUID().toString()

    fun dateOf(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()

    fun startOfDay(ms: Long): Long = dateOf(ms).atStartOfDay(zone).toInstant().toEpochMilli()

    fun endOfDay(ms: Long): Long =
        dateOf(ms).atTime(LocalTime.of(23, 59, 59, 999_000_000)).atZone(zone).toInstant().toEpochMilli()

    fun todayStart(now: Long = now()): Long = startOfDay(now)

    fun todayEnd(now: Long = now()): Long = endOfDay(now)

    fun plusDaysStart(ms: Long, days: Long): Long = dateOf(ms).plusDays(days).atStartOfDay(zone).toInstant().toEpochMilli()

    fun atTime(date: LocalDate, hour: Int, minute: Int): Long =
        date.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()

    fun atTimeMs(dayMs: Long, hour: Int, minute: Int): Long = atTime(dateOf(dayMs), hour, minute)

    fun dateParts(ms: Long): Triple<Int, Int, Int> {
        val d = dateOf(ms)
        return Triple(d.year, d.monthValue, d.dayOfMonth)
    }

    fun fromParts(year: Int, month: Int, day: Int, hour: Int = 0, minute: Int = 0): Long {
        val safeDay = day.coerceIn(1, LocalDate.of(year, month, 1).lengthOfMonth())
        return LocalDate.of(year, month, safeDay).atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()
    }

    /** 星期序号：1 = 周一 … 7 = 周日。 */
    fun weekday(ms: Long): Int = dateOf(ms).dayOfWeek.value

    fun weekdayShort(day: Int): String = when (day.coerceIn(1, 7)) {
        1 -> "周一"; 2 -> "周二"; 3 -> "周三"; 4 -> "周四"; 5 -> "周五"; 6 -> "周六"; else -> "周日"
    }

    /** 包含 ms 的那一周的起始日 0 点（weekStart：1 周一 / 7 周日）。 */
    fun weekStartMs(ms: Long, weekStart: Int): Long {
        val d = dateOf(ms)
        val current = d.dayOfWeek.value
        val diff = if (weekStart == 7) current % 7 else current - 1
        return d.minusDays(diff.toLong()).atStartOfDay(zone).toInstant().toEpochMilli()
    }

    fun clockText(ms: Long): String {
        val t = Instant.ofEpochMilli(ms).atZone(zone).toLocalTime()
        return "%02d:%02d".format(t.hour, t.minute)
    }

    fun formatDayHeader(ms: Long): String {
        val d = dateOf(ms)
        return "${d.monthValue}月${d.dayOfMonth}日 ${weekdayShort(d.dayOfWeek.value)}"
    }

    fun formatDue(ms: Long, hasTime: Boolean, now: Long = now()): String {
        val d = dateOf(ms)
        val today = dateOf(now)
        val base = when (d) {
            today -> "今天"
            today.plusDays(1) -> "明天"
            today.minusDays(1) -> "昨天"
            else -> if (d.year == today.year) "${d.monthValue}月${d.dayOfMonth}日"
            else "${d.year}年${d.monthValue}月${d.dayOfMonth}日"
        }
        return if (hasTime) "$base ${clockText(ms)}" else base
    }

    fun formatFull(ms: Long, hasTime: Boolean): String {
        val d = dateOf(ms)
        val day = "${d.year}年${d.monthValue}月${d.dayOfMonth}日 ${weekdayShort(d.dayOfWeek.value)}"
        return if (hasTime) "$day ${clockText(ms)}" else day
    }

    fun formatDateTime(ms: Long): String {
        val d = dateOf(ms)
        return "%04d-%02d-%02d %s".format(d.year, d.monthValue, d.dayOfMonth, clockText(ms))
    }

    fun formatRelative(ms: Long, now: Long = now()): String {
        val diff = now - ms
        return when {
            diff < 60_000 -> "刚刚"
            diff < 3600_000 -> "${diff / 60_000} 分钟前"
            diff < 86_400_000 -> "${diff / 3600_000} 小时前"
            diff < 7 * 86_400_000L -> "${diff / 86_400_000} 天前"
            else -> formatDateTime(ms)
        }
    }

    fun dateLabelShort(ms: Long): String {
        val d = dateOf(ms)
        return "${d.monthValue}/${d.dayOfMonth}"
    }
}
