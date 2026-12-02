package com.coupleworld.app.data.push

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import com.coupleworld.app.MainActivity
import com.coupleworld.app.data.cloud.InteractionEvent

internal fun notifyInteraction(context: Context, event: InteractionEvent) {
    val manager = context.getSystemService(NotificationManager::class.java) ?: return
    if (!manager.areNotificationsEnabled()) return
    val channel = "interactions"
    manager.createNotificationChannel(NotificationChannel(channel, "互动消息", NotificationManager.IMPORTANCE_DEFAULT))
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("coupleworld://interaction/${event.id}"), context, MainActivity::class.java)
    val open = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
    val notification = NotificationCompat.Builder(context, channel)
        .setSmallIcon(android.R.drawable.stat_notify_chat)
        .setContentTitle("小世界")
        .setContentText("你收到了一条${event.kind.label}消息")
        .setContentIntent(open)
        .setAutoCancel(true)
        .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
        .build()
    try {
        manager.notify(event.id, 0, notification)
    } catch (_: SecurityException) {
        // The system permission may have changed since it was checked.
    }
}
