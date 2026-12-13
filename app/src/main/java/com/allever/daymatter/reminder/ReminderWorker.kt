package com.allever.daymatter.reminder

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.allever.daymatter.data.Repository
import com.allever.daymatter.data.RepeatType

/**
 * 到点触发提醒：显示通知；若是重复事件，再为下一个周期排一次。
 */
class ReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val id = inputData.getInt(KEY_MATTER_ID, -1)
        if (id <= 0) return Result.success()

        val matter = Repository.get(applicationContext).getMatter(id) ?: return Result.success()

        // 事件已被关闭提醒则不再通知
        if (!matter.remindEnabled) return Result.success()

        Notifier.show(applicationContext, matter)

        // 重复事件：基于当前时间重新计算下一次并排程
        if (matter.repeatType != RepeatType.NONE) {
            ReminderScheduler.schedule(applicationContext, matter)
        }
        return Result.success()
    }

    companion object {
        const val KEY_MATTER_ID = "matter_id"
    }
}
