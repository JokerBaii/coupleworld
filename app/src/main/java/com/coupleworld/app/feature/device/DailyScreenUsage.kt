package com.coupleworld.app.feature.device

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process
import java.time.Instant
import java.time.ZoneId

internal class DailyScreenUsage(private val context: Context) {
    @Suppress("DEPRECATION")
    fun hasAccess(): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
        return appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName,
        ) == AppOpsManager.MODE_ALLOWED
    }

    fun readSeconds(nowMs: Long): Int? {
        val manager = context.getSystemService(UsageStatsManager::class.java) ?: return null
        val zone = ZoneId.systemDefault()
        val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        val start = today.atStartOfDay(zone).toInstant().toEpochMilli()
        // A screen session can span midnight, so seed its state from the prior day.
        val previousDay = today.minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val events = try {
            manager.queryEvents(previousDay, nowMs)
        } catch (_: SecurityException) {
            null
        } ?: return null
        val event = UsageEvents.Event()
        var activeSince: Long? = null
        var totalMs = 0L
        var known = false
        while (events.getNextEvent(event)) {
            when (event.eventType) {
                UsageEvents.Event.SCREEN_INTERACTIVE -> {
                    if (activeSince == null) activeSince = event.timeStamp
                    known = true
                }
                UsageEvents.Event.SCREEN_NON_INTERACTIVE, UsageEvents.Event.DEVICE_SHUTDOWN -> {
                    activeSince?.let { totalMs += (event.timeStamp - maxOf(it, start)).coerceAtLeast(0) }
                    activeSince = null
                    if (event.timeStamp <= start) known = true
                }
            }
        }
        if (!known) return null
        activeSince?.let { totalMs += (nowMs - maxOf(it, start)).coerceAtLeast(0) }
        return (totalMs.coerceIn(0, (nowMs - start).coerceAtLeast(0)) / 1_000).toInt()
    }
}
