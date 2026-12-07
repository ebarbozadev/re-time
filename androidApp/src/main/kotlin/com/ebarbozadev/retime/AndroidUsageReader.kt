package com.ebarbozadev.retime

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.ebarbozadev.retime.shared.*
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

internal data class DeviceReport(val report: UsageReport, val icons: Map<String, ImageBitmap>)

internal class AndroidUsageReader(private val context: Context) {
    @Suppress("DEPRECATION")
    fun readToday(): DeviceReport {
        val now = ZonedDateTime.now()
        val day = now.toLocalDate().atStartOfDay(now.zone)
        val nextDay = day.toLocalDate().plusDays(1).atStartOfDay(now.zone)
        val start = day.toInstant().toEpochMilli()
        val end = now.toInstant().toEpochMilli()
        val queryStart = day.toLocalDate().minusDays(1).atStartOfDay(now.zone).toInstant().toEpochMilli()
        val manager = context.getSystemService(UsageStatsManager::class.java)
            ?: error("Serviço de uso indisponível.")
        val events = manager.queryEvents(queryStart, end) ?: error("Eventos não disponibilizados pelo Android.")
        val samples = mutableListOf<UsageEventSample>()
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            if (!events.getNextEvent(event)) break
            val kind = when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> UsageEventKind.Resume
                UsageEvents.Event.ACTIVITY_PAUSED, UsageEvents.Event.ACTIVITY_STOPPED -> UsageEventKind.Pause
                UsageEvents.Event.SCREEN_INTERACTIVE -> UsageEventKind.ScreenOn
                UsageEvents.Event.SCREEN_NON_INTERACTIVE -> UsageEventKind.ScreenOff
                UsageEvents.Event.KEYGUARD_SHOWN -> UsageEventKind.Lock
                UsageEvents.Event.KEYGUARD_HIDDEN -> UsageEventKind.Unlock
                UsageEvents.Event.DEVICE_STARTUP, UsageEvents.Event.DEVICE_SHUTDOWN -> UsageEventKind.Reset
                else -> null
            } ?: continue
            samples.add(UsageEventSample(event.timeStamp, kind, event.packageName.orEmpty(), event.className.orEmpty()))
        }
        val buckets = mutableListOf<UsageBucket>()
        var cursor = day
        while (cursor.isBefore(nextDay)) {
            val next = cursor.plusHours(1).let { if (it.isAfter(nextDay)) nextDay else it }
            buckets.add(UsageBucket(cursor.format(DateTimeFormatter.ofPattern("HH'h'")), cursor.toInstant().toEpochMilli(), next.toInstant().toEpochMilli()))
            cursor = next
        }
        val observation = observeUsage(samples, start, end, buckets)
        val icons = mutableMapOf<String, ImageBitmap>()
        val apps = observation.apps.map { app ->
            val name = runCatching {
                val info = context.packageManager.getApplicationInfo(app.appId, 0)
                context.packageManager.getApplicationLabel(info).toString()
            }.getOrDefault(app.appId)
            runCatching {
                val drawable = context.packageManager.getApplicationIcon(app.appId)
                val bitmap = Bitmap.createBitmap(72, 72, Bitmap.Config.ARGB_8888)
                drawable.setBounds(0, 0, 72, 72)
                drawable.draw(Canvas(bitmap))
                icons[app.appId] = bitmap.asImageBitmap()
            }
            ObservedApp(app.appId, name, app.millis)
        }
        val locale = Locale.forLanguageTag("pt-BR")
        return DeviceReport(
            UsageReport(
                dateLabel = day.format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMM", locale)),
                updatedLabel = now.format(DateTimeFormatter.ofPattern("HH:mm", locale)),
                totalMillis = observation.totalMillis,
                apps = apps,
                hourLabels = buckets.map { it.label },
                hourMillis = observation.bucketMillis,
                unlocks = observation.unlocks
            ),
            icons
        )
    }
}
