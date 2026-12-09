package com.ebarbozadev.retime.shared

import kotlin.test.*

class ExperienceMetricsTest {
    private val length=86_400_000L
    private fun day(key:String,start:Long,until:Long,observed:Long?,from:Long=start)=
        DayRecord(key,key,"UTC",key,start,start+length,from,until,observed,null,"00h|12h|22h","60000|120000|60000")

    @Test fun comparableDayUsesMatchedWindow() {
        val past=day("past",0,length,200_000)
        val today=day("today",length,length+100_000,40_000)
        val s=ProductState(zone="UTC",days=listOf(today,past),sessions=listOf(SessionRecord("past","a",0,80_000,""),SessionRecord("past","a",200_000,320_000,"")))
        assertEquals(-50.0,comparableDailyChange(s,today))
        assertNull(comparableDailyChange(s,today.copy(from=length+1)))
        assertNull(comparableDailyChange(s.copy(sessions=emptyList()),today))
    }

    @Test fun missingWeekIsNotCompared() {
        assertNull(comparableWeeklyChange(ProductState()))
    }

    @Test fun completeEquivalentWeek() {
        val records=(0..13).map { index -> day("d"+index,index*length,(index+1)*length,if(index<7) 100_000 else 50_000) }
        val s=ProductState(zone="UTC",date="d13",currentDayStart=13*length,recentWeekStart=7*length,
            days=records,sessions=records.take(7).map { SessionRecord(it.key,"a",it.dayStart,it.dayStart+100_000,"") })
        assertEquals(-50.0,comparableWeeklyChange(s))
        assertNull(comparableWeeklyChange(s.copy(days=records.drop(1))))
    }

    @Test fun nightShareUsesObservedHoursOnly() {
        assertEquals(50,nightShare(listOf(day("d",0,length,240_000))))
        assertNull(nightShare(emptyList()))
    }

    @Test fun classificationExclusionAndCollectiveRule() {
        val s=ProductState(settings=listOf(AppSettingsRecord("a",category="Social"),AppSettingsRecord("b",excludeProductivity=true)),
            rules=listOf(RuleRecord("r","Social",true,RuleKind.Daily.name,30,RestrictionLevel.Notice.name)))
        assertTrue(hasConfiguredRule(s,"a"))
        assertFalse(hasConfiguredRule(s,"b"))
        assertEquals(listOf("Lazer" to 100L),classifiedDurations(s,listOf(SessionRecord("d","a",0,100,"Lazer"),SessionRecord("d","b",0,200,"Produtivo"))))
    }

    @Test fun distributionUsesExplicitThenAppClassificationThenClearlyMarkedSuggestions() {
        val s=ProductState(settings=listOf(AppSettingsRecord("configured",classification="Produtivo")))
        val rows=listOf(SessionRecord("d","configured",0,100,""),SessionRecord("d","configured",100,150,"Lazer"),
            SessionRecord("d","com.instagram.android",0,70,""),SessionRecord("d","unknown",0,30,""))
        assertEquals(listOf("Produtivo" to 100L,"Distração (sugerido)" to 70L,"Lazer" to 50L,"Não classificado" to 30L),classifiedDurations(s,rows))
    }
}
