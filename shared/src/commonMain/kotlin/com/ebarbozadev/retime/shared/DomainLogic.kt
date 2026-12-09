package com.ebarbozadev.retime.shared

/** Rules and analytics independent of platform APIs. Counters can be unavailable or estimated. */
enum class RuleKind { Daily, Weekly, Session, Openings, ForbiddenHours, AllowedHours, Interval, Always, Pause }
enum class RestrictionLevel { Notice, Flexible, Strict }
enum class DecisionKind { Allowed, Uncertain, Warning, Pause, Restricted }
data class Counter(val value: Long?, val reliable: Boolean = false)
data class RuleSpec(
    val id: String, val target: String, val group: Boolean, val kind: RuleKind,
    val amount: Long, val level: RestrictionLevel, val days: Int = 127,
    val startMinute: Int = 0, val endMinute: Int = 0, val enabled: Boolean = true,
    val profile: String = ""
)
data class RuleInput(
    val app: String, val category: String, val weekday: Int, val minute: Int,
    val counters: Map<String, Counter> = emptyMap(), val activeProfiles: Set<String> = emptySet(),
    val extendedRuleIds: Set<String> = emptySet(), val excluded: Boolean = false,
    val essential: Boolean = false, val interventionReady: Boolean = false
)
data class RuleHit(val id: String, val kind: DecisionKind, val level: RestrictionLevel)
data class RuleResult(val kind: DecisionKind, val hits: List<RuleHit>)

/** State whether a limit was actually observed instead of treating missing data as a hit. */
fun limitWasObserved(result: RuleResult, input: RuleInput): Boolean = result.kind==DecisionKind.Warning ||
    result.kind==DecisionKind.Uncertain && result.hits.any { it.kind==DecisionKind.Uncertain && input.counters[it.id]?.value != null }

fun interventionNotice(result: RuleResult, input: RuleInput): String = when (result.kind) {
    DecisionKind.Warning -> "Re:Time · limite observado atingido"
    DecisionKind.Uncertain -> if (limitWasObserved(result,input))
        "Re:Time · limite estimado atingido; bloqueio indisponível para este tipo de regra"
    else "Re:Time · não há dados suficientes para verificar a regra"
    else -> ""
}

/** Half-open local interval. After midnight belongs to the day the interval started. */
fun withinSchedule(days: Int, weekday: Int, minute: Int, start: Int, end: Int): Boolean {
    if (weekday !in 0..6 || minute !in 0..1439 || start !in 0..1439 || end !in 0..1439 || start == end) return false
    fun enabled(day: Int) = days and (1 shl day) != 0
    return if (start < end) enabled(weekday) && minute >= start && minute < end
    else (enabled(weekday) && minute >= start) || (enabled((weekday + 6) % 7) && minute < end)
}

fun evaluateRules(rules: List<RuleSpec>, input: RuleInput): RuleResult {
    if (input.excluded || input.essential) return RuleResult(DecisionKind.Allowed, emptyList())
    if (input.weekday !in 0..6 || input.minute !in 0..1439) return RuleResult(DecisionKind.Uncertain, emptyList())
    val hits = rules.filter { rule ->
        rule.enabled && (if (rule.group) rule.target == input.category else rule.target == input.app) &&
            (rule.profile.isBlank() || rule.profile in input.activeProfiles) &&
            !(rule.level == RestrictionLevel.Flexible && rule.id in input.extendedRuleIds)
    }.mapNotNull { rule ->
        val today = rule.days and (1 shl input.weekday) != 0
        val scheduled = rule.kind == RuleKind.ForbiddenHours || rule.kind == RuleKind.AllowedHours
        if (!today && !scheduled) return@mapNotNull null
        val validSchedule = rule.startMinute in 0..1439 && rule.endMinute in 0..1439 && rule.startMinute != rule.endMinute
        val counter = input.counters[rule.id]
        val triggered: Boolean? = when (rule.kind) {
            RuleKind.ForbiddenHours -> if (validSchedule) withinSchedule(rule.days, input.weekday, input.minute, rule.startMinute, rule.endMinute) else null
            RuleKind.AllowedHours -> if (!validSchedule) null else if (!today && !withinSchedule(rule.days, input.weekday, input.minute, rule.startMinute, rule.endMinute)) false else !withinSchedule(rule.days, input.weekday, input.minute, rule.startMinute, rule.endMinute)
            RuleKind.Always -> true
            RuleKind.Pause -> rule.amount > 0
            RuleKind.Interval -> if (rule.amount <= 0) null else counter?.value?.let { it < rule.amount }
            else -> if (rule.amount <= 0) null else counter?.value?.let { it >= rule.amount }
        }
        if (triggered == false) return@mapNotNull null
        val counterBased = !scheduled && rule.kind != RuleKind.Always && rule.kind != RuleKind.Pause
        val outcome = when {
            triggered == null -> DecisionKind.Uncertain
            rule.kind == RuleKind.Pause -> if (input.interventionReady) DecisionKind.Pause else DecisionKind.Uncertain
            rule.level == RestrictionLevel.Notice -> DecisionKind.Warning
            counterBased && counter?.reliable != true -> DecisionKind.Uncertain
            !input.interventionReady -> DecisionKind.Uncertain
            else -> DecisionKind.Restricted
        }
        RuleHit(rule.id, outcome, rule.level)
    }.sortedWith(compareByDescending<RuleHit> { it.kind.ordinal }.thenByDescending { it.level.ordinal }.thenBy { it.id })
    return RuleResult(hits.firstOrNull()?.kind ?: DecisionKind.Allowed, hits)
}

/** Merge overlapping spans so concurrent foreground apps do not inflate device time. */
data class TimeSpan(val start: Long, val end: Long)
fun unionMillis(spans: List<TimeSpan>): Long {
    val sorted = spans.filter { it.end > it.start }.sortedBy { it.start }
    if (sorted.isEmpty()) return 0
    var start = sorted.first().start
    var end = sorted.first().end
    var sum = 0L
    for (span in sorted.drop(1)) {
        if (span.start <= end) end = maxOf(end, span.end)
        else { sum += end - start; start = span.start; end = span.end }
    }
    return sum + end - start
}

data class SessionSlice(val app: String, val start: Long, val end: Long)
data class TimelineObservation(val sessions: List<SessionSlice>, val opens: Map<String, Int>, val unlocks: Int?)

/** Estimated app-level sessions. Brief same-package Activity handoffs are joined only
 * when there is no intervening other-app resume, screen-off, lock or reset.
 * A carry-in is not a new opening. Zero-length lifecycle churn is not counted.
 * The 1s grace is a documented approximation, not a measurement of actual launches.
 */
fun reconstructTimeline(events: List<UsageEventSample>, start: Long, end: Long, excluded: Set<String> = emptySet()): TimelineObservation {
    require(end >= start)
    data class Entry(val at:Long,val opening:Boolean)
    data class Closed(val start:Long,val end:Long,val opening:Boolean)
    val active=mutableSetOf<Pair<String,String>>()
    val begins=mutableMapOf<String,Entry>()
    val history=mutableMapOf<String,MutableList<Closed>>()
    val pending=mutableSetOf<String>()
    var interactive:Boolean?=null
    var locked:Boolean?=null
    var unlocks=0
    var lockEvidence=false
    fun eligible()=if(interactive==false || locked==true) emptySet() else active.map { it.first }.filter { it !in excluded }.toSet()
    fun reconcile(at:Long, countOpen:Boolean, allowMerge:Boolean) {
        val after=eligible()
        (begins.keys.toSet()-after).forEach { app ->
            val entry=begins.remove(app) ?: return@forEach
            if(at>entry.at) {
                history.getOrPut(app){mutableListOf()}.add(Closed(entry.at,at,entry.opening))
                if(allowMerge && active.none { it.first!=app }) pending.add(app) else pending.remove(app)
            }
        }
        (after-begins.keys).forEach { app ->
            val rows=history[app]
            val previous=rows?.lastOrNull()
            if(allowMerge && app in pending && rows!=null && previous!=null && at-previous.end in 0L..1000L) {
                rows.removeAt(rows.lastIndex)
                begins[app]=Entry(previous.start,previous.opening)
            } else begins[app]=Entry(at,countOpen)
            pending.remove(app)
        }
    }
    events.asSequence().filter { it.at<end }.sortedBy { it.at }.forEach { event ->
        val boundary=event.kind in setOf(UsageEventKind.ScreenOff,UsageEventKind.Lock,UsageEventKind.Reset)
        if(boundary) pending.clear()
        when(event.kind) {
            UsageEventKind.Resume -> if(event.appId.isNotBlank()) {
                pending.removeAll { it!=event.appId }
                active.add(event.appId to event.activity)
            }
            UsageEventKind.Pause -> active.remove(event.appId to event.activity)
            UsageEventKind.ScreenOn -> interactive=true
            UsageEventKind.ScreenOff -> {interactive=false;active.clear()}
            UsageEventKind.Lock -> {locked=true;active.clear();if(event.at>=start) lockEvidence=true}
            UsageEventKind.Unlock -> {
                if(event.at>=start) {if(locked!=false) unlocks++;lockEvidence=true}
                locked=false
            }
            UsageEventKind.Reset -> {active.clear();interactive=null;locked=null}
        }
        reconcile(event.at,event.kind==UsageEventKind.Resume,!boundary)
    }
    active.clear()
    reconcile(end,false,false)
    val sessions=mutableListOf<SessionSlice>()
    val opens=mutableMapOf<String,Int>()
    history.forEach { (app,rows)->
        rows.forEach { row ->
            val from=maxOf(start,row.start);val to=minOf(end,row.end)
            if(to>from) {
                sessions.add(SessionSlice(app,from,to))
                if(row.opening && row.start in start until end) opens[app]=(opens[app] ?: 0)+1
            }
        }
    }
    return TimelineObservation(sessions.sortedBy { it.start },opens,unlocks.takeIf { lockEvidence })
}

/** Percent change requires comparable, positive baseline; no fabricated denominator. */
fun changePercent(current: Long?, previous: Long?, comparable: Boolean): Double? =
    if (!comparable || current == null || previous == null || previous <= 0 || current < 0) null
    else (current.toDouble() - previous.toDouble()) / previous.toDouble() * 100

fun suggestedDailyMinutes(observedFullDays: List<Long>, currentLimitMinutes: Long): Long? {
    if (observedFullDays.size < 7 || observedFullDays.any { it < 0 } || currentLimitMinutes <= 0) return null
    val mean = observedFullDays.average() / 60_000.0
    val candidate = ((mean * 1.2 / 5).toLong() + 1) * 5
    return candidate.coerceAtLeast(5).takeIf { it <= currentLimitMinutes * 0.8 }
}
