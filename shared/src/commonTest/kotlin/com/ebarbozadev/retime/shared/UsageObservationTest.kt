package com.ebarbozadev.retime.shared

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UsageObservationTest {
    private val buckets = listOf(UsageBucket("00h", 0, 100), UsageBucket("01h", 100, 200))
    private fun e(t: Long, k: UsageEventKind, id: String = "", a: String = "") = UsageEventSample(t,k,id,a)
    private fun obs(vararg events: UsageEventSample) = observeUsage(events.toList(), 0, 200, buckets)

    @Test fun overlapDoesNotDoubleCountDevice() {
        val r = obs(e(-10,UsageEventKind.Resume,"A","a"), e(20,UsageEventKind.Resume,"B","b"), e(60,UsageEventKind.Pause,"A","a"), e(150,UsageEventKind.Pause,"B","b"))
        assertEquals(150L, r.totalMillis)
        assertEquals(listOf(130L,60L),r.apps.map { it.millis })
        assertEquals(listOf(100L,50L),r.bucketMillis)
    }
    @Test fun sameAppActivitiesCountOnce() {
        val r = obs(e(10,UsageEventKind.Resume,"A","a"), e(20,UsageEventKind.Resume,"A","b"), e(30,UsageEventKind.Pause,"A","a"), e(40,UsageEventKind.Pause,"A","b"))
        assertEquals(30L,r.totalMillis)
        assertEquals(30L,r.apps.single().millis)
    }
    @Test fun lockAndScreenOffCloseObservation() {
        val r = obs(e(0,UsageEventKind.Resume,"A"), e(40,UsageEventKind.Lock), e(50,UsageEventKind.Unlock), e(70,UsageEventKind.Resume,"A"), e(100,UsageEventKind.ScreenOff))
        assertEquals(70L,r.totalMillis)
        assertEquals(1,r.unlocks)
    }
    @Test fun missingIsNotZero() {
        val r = obs()
        assertNull(r.totalMillis)
        assertNull(r.unlocks)
        assertTrue(r.bucketMillis.all { it == null })
    }
    @Test fun resetClearsActiveActivities() {
        assertEquals(50L, obs(e(0,UsageEventKind.Resume,"A"), e(50,UsageEventKind.Reset)).totalMillis)
    }
    @Test fun formatting() {
        assertEquals("<1min",formatUsageDuration(1000))
        assertEquals("1h 30min",formatUsageDuration(5_400_000))
    }
}
