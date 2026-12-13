package com.allever.daymatter.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 分类实体。默认分类（isDefault = true）不可删除或修改名称。
 */
@Entity(tableName = "sorts")
data class Sort(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val isDefault: Boolean = false,
    val orderIndex: Int = 0
)

/**
 * 倒数日事件实体。
 * targetDate 以 yyyy-MM-dd 存储，便于比较与计算。
 */
@Entity(tableName = "matters")
data class Matter(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val targetDate: String,
    val sortId: Int = 0,
    val pinned: Boolean = false,
    val repeatType: Int = RepeatType.NONE,
    val note: String = "",
    // 提醒配置
    val remindEnabled: Boolean = false,
    val remindDaysBefore: Int = 0,   // 提前 N 天提醒（0=当天，1=前一天…）
    val remindHour: Int = 9,         // 提醒时间（小时，24 小时制）
    val remindMinute: Int = 0,       // 提醒时间（分钟）
    val remindVibrate: Boolean = true,       // 是否振动
    val remindRingtoneUri: String = "",      // 自定义铃声 URI 字符串，空表示系统默认
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    /** 计算本次提醒应触发的时间戳（毫秒）。返回 null 表示无需提醒（已过期且非重复）。 */
    fun nextReminderTriggerAt(now: java.time.LocalDateTime = java.time.LocalDateTime.now()): Long? {
        if (!remindEnabled) return null
        var date = java.time.LocalDate.parse(targetDate)
        var guard = 0
        while (guard++ < 1000) {
            // 按重复类型把目标日推进到不早于今天
            date = when (repeatType) {
                RepeatType.WEEKLY -> advanceUntil(date, now.toLocalDate()) { it.plusWeeks(1) }
                RepeatType.MONTHLY -> advanceUntil(date, now.toLocalDate()) { it.plusMonths(1) }
                RepeatType.YEARLY -> advanceUntil(date, now.toLocalDate()) { it.plusYears(1) }
                else -> date
            }
            val fireAt = date.minusDays(remindDaysBefore.toLong())
                .atTime(remindHour, remindMinute)
            if (fireAt.isAfter(now)) {
                return fireAt.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            }
            if (repeatType == RepeatType.NONE) return null
            // 重复事件：目标日再推进一个周期，重新计算
            date = when (repeatType) {
                RepeatType.WEEKLY -> date.plusWeeks(1)
                RepeatType.MONTHLY -> date.plusMonths(1)
                RepeatType.YEARLY -> date.plusYears(1)
                else -> return null
            }
        }
        return null
    }

    private fun advanceUntil(
        start: java.time.LocalDate,
        notBefore: java.time.LocalDate,
        step: (java.time.LocalDate) -> java.time.LocalDate
    ): java.time.LocalDate {
        var d = start
        var guard = 0
        while (d.isBefore(notBefore) && guard++ < 1000) d = step(d)
        return d
    }
}

object RepeatType {
    const val NONE = 0
    const val WEEKLY = 1
    const val MONTHLY = 2
    const val YEARLY = 3
}
