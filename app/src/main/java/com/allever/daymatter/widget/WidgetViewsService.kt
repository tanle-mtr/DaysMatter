package com.allever.daymatter.widget

import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.allever.daymatter.R
import com.allever.daymatter.data.Matter
import com.allever.daymatter.data.Repository
import com.allever.daymatter.util.daysLeft

class WidgetViewsService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory = WidgetViewsFactory(applicationContext)
}

class WidgetViewsFactory(private val context: android.content.Context) : RemoteViewsService.RemoteViewsFactory {

    private var items: List<Matter> = emptyList()

    override fun onCreate() { load() }

    override fun onDataSetChanged() { load() }

    private fun load() {
        // binder 线程调用，可用同步查询
        val all = Repository.get(context).getAllMattersSync()
        // 优先展示未过期的，按剩余天数升序；已过期的排在后面
        items = all.sortedWith(
            compareBy<Matter> { it.daysLeft() < 0 }.thenBy { kotlin.math.abs(it.daysLeft()) }
        ).take(8)
    }

    override fun onDestroy() { items = emptyList() }

    override fun getCount(): Int = items.size

    override fun getViewAt(position: Int): RemoteViews {
        val matter = items[position]
        val views = RemoteViews(context.packageName, R.layout.widget_item)
        val left = matter.daysLeft()

        views.setTextViewText(R.id.widget_item_title, matter.title)
        views.setTextViewText(
            R.id.widget_item_days,
            if (left == 0) context.getString(R.string.widget_today)
            else "${kotlin.math.abs(left)}天"
        )

        // 点击条目打开 App（具体事件可由 Provider 设置模板 Intent）
        val fillIn = Intent().putExtra(EXTRA_MATTER_ID, matter.id)
        views.setOnClickFillInIntent(R.id.widget_item_root, fillIn)
        return views
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = items[position].id.toLong()
    override fun hasStableIds(): Boolean = true

    companion object {
        const val EXTRA_MATTER_ID = "widget_matter_id"
    }
}
