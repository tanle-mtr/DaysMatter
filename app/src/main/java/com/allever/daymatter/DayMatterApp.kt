package com.allever.daymatter

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.allever.daymatter.data.Prefs
import com.allever.daymatter.reminder.Notifier
import com.allever.daymatter.reminder.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class DayMatterApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        Prefs(this).applyTheme()
        Notifier.createChannel(this)
        // App 启动时按当前数据全量重排提醒（WorkManager 任务持久化，这里纠正增量偏差）
        appScope.launch { ReminderScheduler.rescheduleAll(this@DayMatterApp) }
    }
}
