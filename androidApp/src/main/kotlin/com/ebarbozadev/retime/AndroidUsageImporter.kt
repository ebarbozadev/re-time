package com.ebarbozadev.retime

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import com.ebarbozadev.retime.shared.*
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Query available events once and replace day snapshots. All durations remain estimated. */
internal class AndroidUsageImporter(private val context: Context, private val dao: ReTimeDao) {
    @Suppress("DEPRECATION")
    suspend fun import(now: ZonedDateTime = ZonedDateTime.now(), daysBack: Int = 6) {
        require(daysBack in 0..6)
        if (DeviceCapabilities.access(context) != UsageAccess.Authorized) return
        val end = now.toInstant().toEpochMilli()
        val first = now.toLocalDate().minusDays(daysBack.toLong()).atStartOfDay(now.zone)
        val cutoff = dao.meta("deleteBefore")?.toLongOrNull() ?: Long.MIN_VALUE
        val queryStart = maxOf(first.minusDays(1).toInstant().toEpochMilli(),cutoff)
        if (queryStart >= end) return
        val service = context.getSystemService(UsageStatsManager::class.java) ?: error("Serviço de uso indisponível")
        val events = service.queryEvents(queryStart,end) ?: error("Eventos indisponíveis")
        val samples = ArrayList<UsageEventSample>()
        val event = UsageEvents.Event()
        while (events.hasNextEvent() && events.getNextEvent(event)) {
            val kind = when(event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> UsageEventKind.Resume
                UsageEvents.Event.ACTIVITY_PAUSED, UsageEvents.Event.ACTIVITY_STOPPED -> UsageEventKind.Pause
                UsageEvents.Event.SCREEN_INTERACTIVE -> UsageEventKind.ScreenOn
                UsageEvents.Event.SCREEN_NON_INTERACTIVE -> UsageEventKind.ScreenOff
                UsageEvents.Event.KEYGUARD_SHOWN -> UsageEventKind.Lock
                UsageEvents.Event.KEYGUARD_HIDDEN -> UsageEventKind.Unlock
                UsageEvents.Event.DEVICE_STARTUP,UsageEvents.Event.DEVICE_SHUTDOWN -> UsageEventKind.Reset
                else -> null
            } ?: continue
            samples.add(UsageEventSample(event.timeStamp,kind,event.packageName.orEmpty(),event.className.orEmpty()))
        }
        val config = dao.settings().associateBy { it.appId }
        val excluded = config.values.filter { it.excludeMonitoring }.map { it.appId }.toSet()
        val names = mutableMapOf<String,String>()
        val locale = Locale.forLanguageTag("pt-BR")
        for (index in 0..daysBack) {
            if (DeviceCapabilities.access(context) != UsageAccess.Authorized) return
            val day = first.toLocalDate().plusDays(index.toLong()).atStartOfDay(now.zone)
            val next = day.toLocalDate().plusDays(1).atStartOfDay(now.zone)
            val dayStart = day.toInstant().toEpochMilli()
            val dayEnd = next.toInstant().toEpochMilli()
            val from = maxOf(dayStart,cutoff)
            val until = minOf(dayEnd,end)
            if (from >= until) continue
            val key = day.toLocalDate().toString() + "|" + now.zone.id
            val prior = dao.day(key)
            if (prior != null && prior.until >= prior.dayEnd) continue
            val timeline = reconstructTimeline(samples,from,until,excluded)
            val spans = timeline.sessions.map { TimeSpan(it.start,it.end) }
            val total = unionMillis(spans).takeIf { it > 0 }
            if (total == null && timeline.unlocks == null) continue
            val hours = mutableListOf<String>()
            val values = mutableListOf<String>()
            var cursor = day
            while (cursor.isBefore(next)) {
                val hourEnd = minOf(cursor.plusHours(1),next)
                val hs = cursor.toInstant().toEpochMilli()
                val he = hourEnd.toInstant().toEpochMilli()
                hours.add(cursor.format(DateTimeFormatter.ofPattern("HH'h'")))
                val value = unionMillis(spans.map { TimeSpan(maxOf(it.start,hs),minOf(it.end,he)) })
                values.add(value.takeIf { it > 0 }?.toString() ?: "")
                cursor = hourEnd
            }
            val rows = timeline.sessions.groupBy { it.app }.map { (id,slices) ->
                val name = names.getOrPut(id) {
                    runCatching { context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(id,0)).toString() }.getOrDefault(id)
                }
                AppDayRecord(key,id,name,slices.sumOf { it.end-it.start },timeline.opens[id] ?: 0)
            }
            val record = DayRecord(key,day.toLocalDate().toString(),now.zone.id,
                day.format(DateTimeFormatter.ofPattern("EEE, d 'de' MMM",locale)),dayStart,dayEnd,from,until,total,timeline.unlocks,
                hours.joinToString("|"),values.joinToString("|"))
            if (DeviceCapabilities.access(context) != UsageAccess.Authorized) return
            dao.replaceSnapshot(record,rows,timeline.sessions.map {
                SessionRecord(key,it.app,it.start,it.end,config[it.app]?.classification.orEmpty())
            })
        }
    }
}
