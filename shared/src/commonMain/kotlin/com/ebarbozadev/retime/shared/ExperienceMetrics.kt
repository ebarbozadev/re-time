package com.ebarbozadev.retime.shared

data class CalendarDay(val date:String,val number:Int,val start:Long,val end:Long)

fun classifiedDurations(s:ProductState,slices:List<SessionRecord>):List<Pair<String,Long>> =
    slices.filter { it.end>it.start && !s.settingsFor(it.appId).excludeProductivity }
        .groupBy { row ->
            row.classification.ifBlank {
                s.settingsFor(row.appId).classification.ifBlank {
                    suggestOrganization(row.appId, s.catalog.firstOrNull { it.id==row.appId }?.system==true)
                        ?.classification?.let { "$it (sugerido)" } ?: "Não classificado"
                }
            }
        }
        .mapValues { (_,rows)->rows.sumOf { it.end-it.start } }.toList().sortedByDescending { it.second }

fun hasConfiguredRule(s:ProductState,id:String):Boolean {
    val category=s.settingsFor(id).category
    return s.rules.any { it.enabled && ((!it.group && it.target==id) || (it.group && category.isNotBlank() && it.target==category)) }
}

/** Compare only observed positive durations over equivalent elapsed windows.
 * Full snapshot windows do not guarantee full OS event coverage.
 */
fun comparableDailyChange(s:ProductState,day:DayRecord?):Double? {
    if(day==null || day.from!=day.dayStart || day.observedMillis==null || day.until<=day.from || day.until>day.dayEnd) return null
    val previous=s.currentZoneDays.firstOrNull { it.dayEnd==day.dayStart && it.from==it.dayStart } ?: return null
    if(previous.dayEnd-previous.dayStart!=day.dayEnd-day.dayStart) return null
    val end=previous.dayStart+(day.until-day.dayStart)
    if(previous.until<end || previous.observedMillis==null) return null
    val spans=s.sessions.filter { it.dayKey==previous.key }.map { TimeSpan(maxOf(it.start,previous.dayStart),minOf(it.end,end)) }
    val baseline=unionMillis(spans).takeIf { it>0 } ?: return null
    return changePercent(day.observedMillis,baseline,true)
}

fun comparisonLabel(value:Double,period:String):String {
    val rounded=kotlin.math.round(kotlin.math.abs(value)).toInt()
    return when {
        rounded==0 -> "Uso observado semelhante a "+period
        value<0 -> "↓ "+rounded+"% menos que "+period
        else -> "↑ "+rounded+"% mais que "+period
    }
}

/** Share of observed duration in the 22:00–06:00 local hour buckets. */
fun nightShare(days:List<DayRecord>):Int? {
    var total=0L; var night=0L
    for(day in days) for((label,value) in day.hourLabels.split("|").zip(day.hours())) {
        val hour=label.removeSuffix("h").toIntOrNull() ?: continue
        if(hour !in 0..23 || value==null || value<=0) continue
        total+=value
        if(hour>=22 || hour<6) night+=value
    }
    return if(total>0) kotlin.math.round(night.toDouble()/total*100).toInt() else null
}

/** Seven recent days compared with the preceding seven equivalent observation windows.
 * Require contiguous civil dates, matching day lengths and available positive baselines.
 */
fun comparableWeeklyChange(s:ProductState):Double? {
    val days=s.currentZoneDays.filter { it.dayStart<=s.currentDayStart }.sortedByDescending { it.dayStart }.take(14).reversed()
    if(days.size!=14 || days.last().date!=s.date || days[7].dayStart!=s.recentWeekStart) return null
    if(days.zipWithNext().any { (a,b)->a.dayEnd!=b.dayStart }) return null
    var observed=0L
    var previous=0L
    for(i in 7..13) {
        val today=days[i]
        val prior=days[i-7]
        val current=today.observedMillis ?: return null
        if(today.from!=today.dayStart || prior.from!=prior.dayStart || today.until<=today.from || today.until>today.dayEnd ||
            (i<13 && today.until!=today.dayEnd) || today.dayEnd-today.dayStart!=prior.dayEnd-prior.dayStart || prior.observedMillis==null) return null
        val end=prior.dayStart+today.until-today.dayStart
        if(prior.until<end) return null
        val old=unionMillis(s.sessions.filter { it.dayKey==prior.key }.map { TimeSpan(maxOf(it.start,prior.dayStart),minOf(it.end,end)) })
        if(old<=0) return null
        observed+=current
        previous+=old
    }
    return changePercent(observed,previous,true)
}
