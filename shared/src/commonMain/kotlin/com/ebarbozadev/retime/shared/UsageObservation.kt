package com.ebarbozadev.retime.shared

enum class UsageEventKind { Resume, Pause, ScreenOn, ScreenOff, Lock, Unlock, Reset }
data class UsageEventSample(val at: Long, val kind: UsageEventKind, val appId: String = "", val activity: String = "")
data class UsageBucket(val label: String, val start: Long, val end: Long)
data class AppObservation(val appId: String, val millis: Long)
data class Observation(val totalMillis: Long?, val apps: List<AppObservation>, val bucketMillis: List<Long?>, val unlocks: Int?)

/** Best-effort foreground observation; does not assert complete device screen time. */
fun observeUsage(events: List<UsageEventSample>, start: Long, end: Long, buckets: List<UsageBucket>): Observation {
    require(end >= start)
    val active = mutableSetOf<Pair<String, String>>()
    val perApp = mutableMapOf<String, Long>()
    val hourly = LongArray(buckets.size)
    var total = 0L
    var screenOn: Boolean? = null
    var locked: Boolean? = null
    var unlocks = 0
    var lockEvidence = false
    var previous = start
    fun accumulate(to: Long) {
        val from = maxOf(previous, start)
        val until = minOf(to, end)
        if (until <= from || active.isEmpty() || screenOn == false || locked == true) return
        val duration = until - from
        total += duration
        active.map { it.first }.distinct().forEach { id -> perApp[id] = (perApp[id] ?: 0L) + duration }
        buckets.forEachIndexed { index, bucket ->
            hourly[index] += (minOf(until, bucket.end) - maxOf(from, bucket.start)).coerceAtLeast(0L)
        }
    }
    events.asSequence().filter { it.at < end }.sortedBy { it.at }.forEach { event ->
        accumulate(event.at)
        when (event.kind) {
            UsageEventKind.Resume -> if (event.appId.isNotBlank()) active.add(event.appId to event.activity) else Unit
            UsageEventKind.Pause -> active.remove(event.appId to event.activity)
            UsageEventKind.ScreenOn -> screenOn = true
            UsageEventKind.ScreenOff -> { screenOn = false; active.clear() }
            UsageEventKind.Lock -> { locked = true; active.clear(); if (event.at >= start) lockEvidence = true }
            UsageEventKind.Unlock -> { locked = false; if (event.at >= start) { unlocks++; lockEvidence = true } }
            UsageEventKind.Reset -> { active.clear(); screenOn = null; locked = null }
        }
        previous = event.at
    }
    accumulate(end)
    return Observation(
        totalMillis = total.takeIf { it > 0 },
        apps = perApp.map { AppObservation(it.key, it.value) }.sortedWith(compareByDescending<AppObservation> { it.millis }.thenBy { it.appId }),
        bucketMillis = hourly.map { it.takeIf { value -> value > 0 } },
        unlocks = unlocks.takeIf { lockEvidence }
    )
}

fun formatUsageDuration(millis: Long): String {
    if (millis in 1 until 60_000) return "<1min"
    val minutes = millis.coerceAtLeast(0) / 60_000
    val hours = minutes / 60
    return if (hours > 0) "${hours}h ${minutes % 60}min" else "${minutes}min"
}
