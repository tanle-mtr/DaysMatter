package com.allever.daymatter.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.allever.daymatter.R
import com.allever.daymatter.data.Matter
import com.allever.daymatter.ui.MainActivity

object Notifier {
    private const val CHANNEL_PREFIX = "daysmatter_rem_"

    /**
     * 通知渠道一经创建，声音/振动不可修改。因此按「铃声 URI + 振动」组合生成稳定渠道 ID，
     * 让不同配置的事件各自拥有正确的声音与振动。
     */
    private fun channelIdFor(matter: Matter): String {
        val key = "${matter.remindRingtoneUri}|${matter.remindVibrate}"
        return CHANNEL_PREFIX + Integer.toHexString(key.hashCode())
    }

    private fun soundUri(context: Context, matter: Matter): Uri {
        return if (matter.remindRingtoneUri.isNotBlank()) {
            runCatching { Uri.parse(matter.remindRingtoneUri) }.getOrNull()
                ?: Settings.System.DEFAULT_NOTIFICATION_URI
        } else {
            Settings.System.DEFAULT_NOTIFICATION_URI
        }
    }

    /** 确保指定事件配置对应的通知渠道存在。 */
    fun createChannel(context: Context, matter: Matter? = null) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return

        // 若指定了具体事件，为其配置单独建渠道
        if (matter != null) {
            val id = channelIdFor(matter)
            if (nm.getNotificationChannel(id) == null) {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val channel = NotificationChannel(
                    id, "倒数日提醒", NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "重要日子的到点提醒"
                    setSound(soundUri(context, matter), attrs)
                    enableVibration(matter.remindVibrate)
                    if (matter.remindVibrate) {
                        vibrationPattern = longArrayOf(0, 250, 150, 250)
                    }
                    setShowBadge(true)
                }
                nm.createNotificationChannel(channel)
            }
            return
        }

        // 默认渠道（App 启动时初始化，兜底用）
        val defaultId = CHANNEL_PREFIX + "default"
        if (nm.getNotificationChannel(defaultId) == null) {
            val channel = NotificationChannel(
                defaultId, "倒数日提醒", NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "重要日子的到点提醒"
                enableVibration(true)
                setShowBadge(true)
            }
            nm.createNotificationChannel(channel)
        }
    }

    fun canPostNotifications(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun show(context: Context, matter: Matter) {
        createChannel(context, matter)
        if (!canPostNotifications(context)) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        val pi = PendingIntent.getActivity(context, matter.id, intent, piFlags)

        val text = "${matter.targetDate} · 别忘了这个重要的日子"

        val builder = NotificationCompat.Builder(context, channelIdFor(matter))
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(matter.title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)

        // Android 8 以下渠道无效，声音/振动需在通知上直接设置
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            builder.setSound(soundUri(context, matter))
            if (matter.remindVibrate) builder.setVibrate(longArrayOf(0, 250, 150, 250))
            builder.setDefaults(NotificationCompat.DEFAULT_LIGHTS)
        }

        try {
            NotificationManagerCompat.from(context).notify(matter.id, builder.build())
        } catch (_: SecurityException) {
            // 权限在调度后被撤销，忽略
        }
    }
}
