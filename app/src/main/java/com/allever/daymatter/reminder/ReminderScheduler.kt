package com.allever.daymatter.reminder

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.allever.daymatter.data.Matter
import com.allever.daymatter.data.Repository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * 提醒调度中心。
 * 使用 WorkManager 的 unique work，保证同一事件只有一条待触发任务，
 * 且任务持久化（进程被杀 / 设备重启后仍会恢复）。
 */
object ReminderScheduler {

    private fun workName(id: Int) = "reminder_$id"

    /** 为单个事件排程（或替换已有排程）。 */
    fun schedule(context: Context, matter: Matter) {
        val wm = WorkManager.getInstance(context.applicationContext)
        val triggerAt = matter.nextReminderTriggerAt()
        if (triggerAt == null) {
            // 无需提醒（关闭 / 已过期）：取消旧任务
            wm.cancelUniqueWork(workName(matter.id))
            return
        }
        val delay = triggerAt - System.currentTimeMillis()
        if (delay <= 0) {
            wm.cancelUniqueWork(workName(matter.id))
            return
        }

        val input = workDataOf(ReminderWorker.KEY_MATTER_ID to matter.id)
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInputData(input)
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .addTag(TAG_REMINDER)
            .build()
        wm.enqueueUniqueWork(workName(matter.id), ExistingWorkPolicy.REPLACE, request)
    }

    /** 取消单个事件的提醒。 */
    fun cancel(context: Context, id: Int) {
        WorkManager.getInstance(context.applicationContext).cancelUniqueWork(workName(id))
    }

    /**
     * 全量重排：读取所有事件并为开启提醒者重新排程。
     * 用于 App 启动、开机广播后，确保调度与数据一致。
     */
    suspend fun rescheduleAll(context: Context) = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val matters = Repository.get(app).getAllMattersOnce()
        val wm = WorkManager.getInstance(app)
        wm.cancelAllWorkByTag(TAG_REMINDER)
        matters.forEach { schedule(app, it) }
    }

    const val TAG_REMINDER = "daysmatter_reminder"
}
