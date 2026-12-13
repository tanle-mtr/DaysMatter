package com.allever.daymatter.util

import com.allever.daymatter.data.Matter
import com.allever.daymatter.data.RepeatType
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

private const val DATE_PATTERN = "yyyy-MM-dd"
private val chineseWeekdays = arrayOf("日", "一", "二", "三", "四", "五", "六")

fun LocalDate.toChineseWeekday(): String = "星期${chineseWeekdays[dayOfWeek.value % 7]}"

fun LocalDate.toDisplayDate(): String =
    "${year}年${monthValue}月${dayOfMonth}日 ${toChineseWeekday()}"

fun parseDate(text: String): LocalDate = LocalDate.parse(text)

fun LocalDate.formatDate(): String = String.format(Locale.CHINA, DATE_PATTERN, year, monthValue, dayOfMonth)

/**
 * 计算某个事件距离今天的天数。
 * 重复事件会先把目标日推进到最近的occurrence，结果始终 >= 0。
 * 非重复事件：正数表示"还有 N 天"，负数表示"已过去 N 天"。
 */
fun Matter.daysLeft(today: LocalDate = LocalDate.now()): Int {
    var target = parseDate(targetDate)
    if (repeatType != RepeatType.NONE && target.isBefore(today)) {
        target = nextOccurrence(target, today, repeatType)
    }
    return ChronoUnit.DAYS.between(today, target).toInt()
}

fun Matter.nextOccurrence(today: LocalDate = LocalDate.now()): LocalDate {
    val target = parseDate(targetDate)
    return if (repeatType == RepeatType.NONE) target else nextOccurrence(target, target, repeatType, today)
}

private fun nextOccurrence(
    origin: LocalDate,
    from: LocalDate,
    repeatType: Int,
    today: LocalDate = from
): LocalDate {
    var candidate = origin
    var guard = 0
    while (candidate.isBefore(today) && guard++ < 10000) {
        candidate = when (repeatType) {
            RepeatType.WEEKLY -> candidate.plusWeeks(1)
            RepeatType.MONTHLY -> candidate.plusMonths(1)
            RepeatType.YEARLY -> candidate.plusYears(1)
            else -> candidate.plusYears(1)
        }
    }
    return if (candidate.isBefore(today)) origin else candidate
}

fun repeatTypeName(type: Int): String = when (type) {
    RepeatType.WEEKLY -> "每周重复"
    RepeatType.MONTHLY -> "每月重复"
    RepeatType.YEARLY -> "每年重复"
    else -> "不重复"
}
