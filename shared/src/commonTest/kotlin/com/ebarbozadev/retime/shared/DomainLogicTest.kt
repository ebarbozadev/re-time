package com.ebarbozadev.retime.shared

import kotlin.test.*

class DomainLogicTest {
    private val daily = RuleSpec("daily", "A", false, RuleKind.Daily, 60, RestrictionLevel.Flexible)
    private val hard = RuleSpec("hard", "A", false, RuleKind.ForbiddenHours, 0, RestrictionLevel.Strict, startMinute = 100, endMinute = 200)
    private val input = RuleInput("A", "Social", 0, 120, mapOf("daily" to Counter(60, true)), interventionReady = true)
    @Test fun overnight() {
        assertTrue(withinSchedule(1, 1, 30, 1380, 60))
        assertFalse(withinSchedule(1, 2, 30, 1380, 60))
        assertFalse(withinSchedule(127, 0, 200, 100, 200))
    }
    @Test fun precedenceAndException() {
        assertEquals("hard", evaluateRules(listOf(daily, hard), input).hits.first().id)
        assertEquals(DecisionKind.Restricted, evaluateRules(listOf(daily, hard), input.copy(extendedRuleIds=setOf("daily"))).kind)
    }
    @Test fun safeUncertainty() {
        assertEquals(DecisionKind.Uncertain, evaluateRules(listOf(daily), input.copy(counters=mapOf("daily" to Counter(100,false)))).kind)
        assertEquals(DecisionKind.Uncertain, evaluateRules(listOf(hard), input.copy(interventionReady=false)).kind)
        assertEquals(DecisionKind.Allowed, evaluateRules(listOf(daily,hard), input.copy(essential=true)).kind)
    }

    @Test fun limitNoticeDistinguishesEstimatedUseFromMissingData() {
        val warningRule=daily.copy(level=RestrictionLevel.Notice)
        val estimated=input.copy(counters=mapOf("daily" to Counter(125,false)))
        val warning=evaluateRules(listOf(warningRule),estimated)
        assertEquals(DecisionKind.Warning,warning.kind)
        assertTrue(interventionNotice(warning,estimated).contains("atingido"))
        val strict=evaluateRules(listOf(daily),estimated)
        assertEquals(DecisionKind.Uncertain,strict.kind)
        assertTrue(interventionNotice(strict,estimated).contains("estimado"))
        val missing=estimated.copy(counters=emptyMap())
        assertTrue(interventionNotice(evaluateRules(listOf(daily),missing),missing).contains("não há dados"))
    }
    @Test fun deviceUnion() {
        assertEquals(170L, unionMillis(listOf(TimeSpan(0,100), TimeSpan(50,150), TimeSpan(200,220))))
    }
    @Test fun carryIn() {
        val result = reconstructTimeline(listOf(UsageEventSample(-20,UsageEventKind.Resume,"A","a"),UsageEventSample(60,UsageEventKind.Pause,"A","a")),0,100)
        assertEquals(SessionSlice("A",0,60),result.sessions.single())
        assertTrue(result.opens.isEmpty())
    }
    @Test fun simultaneousActivities() {
        val result = reconstructTimeline(listOf(UsageEventSample(0,UsageEventKind.Resume,"A","a"), UsageEventSample(10,UsageEventKind.Resume,"A","b"), UsageEventSample(30,UsageEventKind.Pause,"A","a"), UsageEventSample(50,UsageEventKind.Pause,"A","b")),0,100)
        assertEquals(50L,result.sessions.single().end)
        assertEquals(1,result.opens["A"])
    }
    @Test fun excludeAndLock() {
        val events = listOf(UsageEventSample(0,UsageEventKind.Resume,"A"),UsageEventSample(20,UsageEventKind.Lock),UsageEventSample(50,UsageEventKind.Unlock))
        assertEquals(20L,reconstructTimeline(events,0,100).sessions.single().end)
        assertEquals(1,reconstructTimeline(events,0,100).unlocks)
        assertTrue(reconstructTimeline(events,0,100,setOf("A")).sessions.isEmpty())
    }
    @Test fun recommendationsAndComparisons() {
        assertNull(changePercent(10,0,true))
        assertNull(changePercent(10,5,false))
        assertNull(suggestedDailyMinutes(List(6){600000L},60))
        assertEquals(15L,suggestedDailyMinutes(List(7){600000L},60))
    }
    @Test fun daysAndGroup() {
        assertEquals(DecisionKind.Allowed,evaluateRules(listOf(daily.copy(days=2)),input).kind)
        assertEquals(DecisionKind.Restricted,evaluateRules(listOf(daily.copy(group=true,target="Social")),input).kind)
    }

    @kotlin.test.Test fun pauseRequiresPermission() {
        val pause=RuleSpec("p","A",false,RuleKind.Pause,10,RestrictionLevel.Notice)
        val input=RuleInput("A","Social",0,100)
        kotlin.test.assertEquals(DecisionKind.Uncertain,evaluateRules(listOf(pause),input).kind)
        kotlin.test.assertEquals(DecisionKind.Pause,evaluateRules(listOf(pause),input.copy(interventionReady=true)).kind)
    }

    @kotlin.test.Test fun groupCounterUsesUnionAndIntervalNeedsEntry() {
        val day=DayRecord("d","2026-12-07","UTC","Seg",0,86_400_000,0,300_000,180_000,null,"","")
        val daily=RuleRecord("d1","Social",true,RuleKind.Daily.name,3,RestrictionLevel.Notice.name)
        val interval=RuleRecord("i","A",false,RuleKind.Interval.name,2,RestrictionLevel.Notice.name)
        val state=ProductState(date=day.date,zone=day.zone,now=300_000,days=listOf(day),
            settings=listOf(AppSettingsRecord("A","Social"),AppSettingsRecord("B","Social")),
            sessions=listOf(SessionRecord("d","A",0,120_000,""),SessionRecord("d","B",60_000,180_000,"")),
            rules=listOf(daily,interval))
        val input=state.currentRuleInput("A",foregroundStart=240_000)
        kotlin.test.assertEquals(3L,input.counters["d1"]?.value)
        kotlin.test.assertEquals(2L,input.counters["i"]?.value)
        kotlin.test.assertNull(state.currentRuleInput("A").counters["i"]?.value)
    }

    @Test fun samePackageActivityHandoffsDoNotInflateOpenings() {
        val events=listOf(
            UsageEventSample(0,UsageEventKind.Resume,"A","first"),
            UsageEventSample(2_000,UsageEventKind.Pause,"A","first"),
            UsageEventSample(2_080,UsageEventKind.Resume,"A","second"),
            UsageEventSample(2_090,UsageEventKind.Pause,"A","first"),
            UsageEventSample(4_000,UsageEventKind.Pause,"A","second"))
        val result=reconstructTimeline(events,0,5_000)
        assertEquals(listOf(SessionSlice("A",0,4_000)),result.sessions)
        assertEquals(1,result.opens["A"])
    }
    @Test fun otherAppAndLockPreventJoining() {
        val events=listOf(
            UsageEventSample(0,UsageEventKind.Resume,"A","a"),
            UsageEventSample(2000,UsageEventKind.Pause,"A","a"),
            UsageEventSample(2010,UsageEventKind.Resume,"B","b"),
            UsageEventSample(2040,UsageEventKind.Pause,"B","b"),
            UsageEventSample(2050,UsageEventKind.Resume,"A","a"),
            UsageEventSample(3000,UsageEventKind.Lock),
            UsageEventSample(3010,UsageEventKind.Unlock),
            UsageEventSample(3020,UsageEventKind.Unlock),
            UsageEventSample(3050,UsageEventKind.Resume,"A","a"))
        val result=reconstructTimeline(events,0,5000,setOf("B"))
        assertEquals(3,result.opens["A"])
        assertEquals(3,result.sessions.size)
        assertEquals(1,result.unlocks)
    }
    @Test fun zeroDurationDoesNotCountAsOpening() {
        val result=reconstructTimeline(listOf(UsageEventSample(0,UsageEventKind.Resume,"A"),UsageEventSample(0,UsageEventKind.Pause,"A")),0,100)
        assertTrue(result.opens.isEmpty())
        assertTrue(result.sessions.isEmpty())
    }
    @Test fun carryInHandoffRemainsOneContinuingSession() {
        val result=reconstructTimeline(listOf(UsageEventSample(-200,UsageEventKind.Resume,"A","a"),UsageEventSample(20,UsageEventKind.Pause,"A","a"),UsageEventSample(30,UsageEventKind.Resume,"A","b")),0,100)
        assertEquals(SessionSlice("A",0,100),result.sessions.single())
        assertTrue(result.opens.isEmpty())
    }
}
