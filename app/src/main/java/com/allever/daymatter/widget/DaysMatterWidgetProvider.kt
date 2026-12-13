package com.allever.daymatter.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.allever.daymatter.R
import com.allever.daymatter.data.Repository
import com.allever.daymatter.ui.MainActivity

class DaysMatterWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { updateWidget(context, appWidgetManager, it) }
        super.onUpdate(context, appWidgetManager, appWidgetIds)
    }

    private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_layout)

        // 是否有数据
        val hasData = Repository.get(context).getAllMattersSync().isNotEmpty()
        views.setViewVisibility(R.id.widget_list, if (hasData) android.view.View.VISIBLE else android.view.View.GONE)
        views.setViewVisibility(R.id.widget_empty, if (hasData) android.view.View.GONE else android.view.View.VISIBLE)

        // 列表数据
        val serviceIntent = Intent(context, WidgetViewsService::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        }
        views.setRemoteAdapter(R.id.widget_list, serviceIntent)

        // 点击条目：打开 App（携带事件 id，App 内可按需处理）
        val openApp = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        val template = PendingIntent.getActivity(context, 0, openApp, piFlags)
        views.setPendingIntentTemplate(R.id.widget_list, template)

        // 刷新按钮：触发自定义广播
        val refresh = Intent(context, DaysMatterWidgetProvider::class.java).apply {
            action = ACTION_REFRESH
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        }
        val refreshPi = PendingIntent.getBroadcast(context, id, refresh, piFlags)
        views.setOnClickPendingIntent(R.id.btnRefresh, refreshPi)

        // 点击整个头部也打开 App
        views.setOnClickPendingIntent(R.id.widget_root, template)

        manager.updateAppWidget(id, views)
        manager.notifyAppWidgetViewDataChanged(id, R.id.widget_list)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_REFRESH) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = intent.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_ID)
                ?: manager.getAppWidgetIds(ComponentName(context, DaysMatterWidgetProvider::class.java))
            ids.forEach { updateWidget(context, manager, it) }
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_REFRESH = "com.allever.daymatter.widget.REFRESH"
    }
}
