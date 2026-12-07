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
}
