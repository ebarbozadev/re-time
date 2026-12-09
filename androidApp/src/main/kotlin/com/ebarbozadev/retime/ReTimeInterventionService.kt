package com.ebarbozadev.retime

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.Intent
import android.os.PowerManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import com.ebarbozadev.retime.shared.*
import kotlinx.coroutines.*
import java.time.ZonedDateTime
import java.util.UUID

/**
 * Voluntary, experimental intervention. Reads package transitions only, not UI content.
 * Unverified usage counters cannot trigger hard blocks; schedules and explicit permanent rules can.
 */
class ReTimeInterventionService : AccessibilityService() {
    private data class Evaluation(val result:RuleResult,val rules:List<RuleRecord>,val notice:String,val reached:Boolean)
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private var foreground: String?=null
    private var started=0L
    private var job: Job?=null
    private var lastNotice=""
    private var lastAction=0L
    private var skipPauseForSession=false
    private var skipNoticeForSession=false
    private var lastCounterRefresh=0L
    companion object {
        @Volatile var connected=false; private set
        @Volatile private var bypassApp: String?=null
        @Volatile private var bypassUntil=0L
        @Volatile private var bypassNotice=false
        fun allowOnePause(app: String) { bypassApp=app; bypassNotice=false; bypassUntil=System.currentTimeMillis()+15_000 }
        fun allowOneNotice(app: String) { bypassApp=app; bypassNotice=true; bypassUntil=System.currentTimeMillis()+15_000 }
    }
    override fun onServiceConnected() { super.onServiceConnected(); connected=true }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if(event?.eventType!=AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val id=event.packageName?.toString()?.takeIf { it.isNotBlank() } ?: return
        if(id==foreground) return
        foreground=id
        started=System.currentTimeMillis()
        lastNotice=""
        val bypass=bypassApp==id && bypassUntil>=started
        skipPauseForSession=bypass && !bypassNotice
        skipNoticeForSession=bypass && bypassNotice
        if(bypass){ bypassApp=null; bypassUntil=0L }
        job?.cancel()
        // No processing for our own UI; essential/system package check is repeated on each action.
        if(id==packageName || id=="com.android.systemui") return
        job=scope.launch {
            while(isActive && foreground==id) {
                val outcome=withContext(Dispatchers.IO) { runCatching { evaluate(id) }.getOrNull() }
                if(outcome==null) break
                if(foreground!=id || !interactive()) break
                val (result,rules,notice,reached)=outcome
                if(result.kind==DecisionKind.Restricted || result.kind==DecisionKind.Pause) {
                    val now=System.currentTimeMillis()
                    if(now-lastAction<1500) break
                    lastAction=now
                    // Recheck consent and current package before acting; fail open on any failure.
                    val allowed=withContext(Dispatchers.IO) { runCatching { AndroidDatabase.dao(applicationContext).meta("interventionConsent")=="true" }.getOrDefault(false) }
                    if(!allowed || DeviceCapabilities.access(this@ReTimeInterventionService)!=UsageAccess.Authorized || !DeviceCapabilities.interventionEnabled(this@ReTimeInterventionService) || foreground!=id || !interactive()) break
                    val redirected=performGlobalAction(GLOBAL_ACTION_HOME)
                    val selected=rules.firstOrNull { it.id==result.hits.firstOrNull()?.id }
                    val pause=result.kind==DecisionKind.Pause
                    if(redirected) {
                        runCatching { startActivity(Intent(this@ReTimeInterventionService,InterventionActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                            .putExtra("app",id).putExtra("pause",pause)
                            .putExtra("seconds",if(pause) (selected?.amount ?: 10L).toInt().coerceIn(1,60) else 0)) }
                        Toast.makeText(applicationContext,if(pause) "Re:Time · pausa de conscientização" else "Re:Time · restrição ativa",Toast.LENGTH_SHORT).show()
                    }
                    withContext(Dispatchers.IO) {
                        runCatching { AndroidDatabase.dao(applicationContext).recordIntervention(InterventionRecord(UUID.randomUUID().toString(),id,now,if(redirected) "Redirecionado à tela inicial" else "Intervenção falhou",result.hits.joinToString(",") { it.id })) }
                    }
                    break
                }
                if(result.kind==DecisionKind.Warning || result.kind==DecisionKind.Uncertain) {
                    val key=result.kind.name+result.hits.joinToString { it.id }
                    if(lastNotice!=key && !skipNoticeForSession) {
                        lastNotice=key
                        // A reached estimated limit merits an actionable warning even
                        // when Android suppresses background toasts. Missing data
                        // alone must not interrupt the app.
                        if(reached) {
                            val allowed=withContext(Dispatchers.IO) { runCatching { AndroidDatabase.dao(applicationContext).meta("interventionConsent")=="true" }.getOrDefault(false) }
                            if(!allowed || DeviceCapabilities.access(this@ReTimeInterventionService)!=UsageAccess.Authorized || !DeviceCapabilities.interventionEnabled(this@ReTimeInterventionService) || foreground!=id || !interactive()) break
                            // Launch directly: HOME is asynchronous and can otherwise
                            // move the warning behind the launcher immediately.
                            runCatching { startActivity(Intent(this@ReTimeInterventionService,InterventionActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                                .putExtra("app",id).putExtra("notice",notice)) }
                            break
                        } else Toast.makeText(applicationContext,notice,Toast.LENGTH_LONG).show()
                    }
                }
                // Evaluate only while an eligible app with active rules is in foreground.
                if(rules.isEmpty()) break
                delay(15_000)
            }
        }
    }

    private fun interactive(): Boolean =
        getSystemService(PowerManager::class.java).isInteractive && !getSystemService(KeyguardManager::class.java).isKeyguardLocked

    private suspend fun evaluate(id: String): Evaluation? {
        if(!interactive() || !DeviceCapabilities.interventionEnabled(this)) return null
        val dao=AndroidDatabase.dao(applicationContext)
        if(dao.meta("interventionConsent")!="true" || DeviceCapabilities.access(this)!=UsageAccess.Authorized) return null
        val catalog=DeviceCapabilities.catalog(this)
        if(catalog.none { it.id==id && it.canControl }) return null
        val settings=dao.settings()
        val config=settings.firstOrNull { it.appId==id } ?: AppSettingsRecord(id)
        if(config.excludeControl) return null
        val rules=dao.rules().filter { it.enabled && (if(it.group) it.target==config.category && config.category.isNotBlank() else it.target==id) && !(skipPauseForSession && it.kind==RuleKind.Pause.name) }
        if(rules.isEmpty()) return null
        val now=ZonedDateTime.now()
        // Refresh estimated counters at most once per minute, only when a foreground rule needs them.
        val elapsed=android.os.SystemClock.elapsedRealtime()
        if(rules.any { it.kind in listOf(RuleKind.Daily.name,RuleKind.Weekly.name,RuleKind.Openings.name,RuleKind.Interval.name) } &&
            (lastCounterRefresh==0L || elapsed-lastCounterRefresh>=60_000L)) {
            lastCounterRefresh=elapsed
            try { AndroidUsageImporter(applicationContext,dao).import(now,daysBack=0) }
            catch(e: CancellationException) { throw e }
            catch(_: Exception) { /* Missing usage must not authorize a restrictive action. */ }
        }
        val dayStart=now.toLocalDate().atStartOfDay(now.zone)
        val weekStart=dayStart.minusDays((now.dayOfWeek.value-1).toLong())
        val days=dao.days(14)
        val keys=days.map { it.key }
        val timelineV2=dao.timelineV2Keys().map { it.removePrefix("timeline.v2:") }.toSet()
        val state=ProductState(
            access=UsageAccess.Authorized,interventionReady=true,interventionConsent=true,catalog=catalog,settings=settings,rules=rules,
            profiles=dao.profiles(),days=days,apps=if(keys.isEmpty()) emptyList() else dao.appDays(keys).map { if(it.dayKey in timelineV2) it else it.copy(openings=null) },
            sessions=if(keys.isEmpty()) emptyList() else dao.sessions(keys),extensions=dao.extensions(dayStart.minusDays(1).toInstant().toEpochMilli()),
            date=now.toLocalDate().toString(),zone=now.zone.id,now=now.toInstant().toEpochMilli(),weekday=now.dayOfWeek.value-1,
            minute=now.hour*60+now.minute,currentDayStart=dayStart.toInstant().toEpochMilli(),weekStart=weekStart.toInstant().toEpochMilli()
        )
        // UsageStats snapshots are partial; estimated counters never grant hard restrictions.
        val input=state.currentRuleInput(id,foregroundStart=started,reliableLive=false)
        val result=evaluateRules(rules.map { it.spec() },input)
        return Evaluation(result,rules,interventionNotice(result,input),limitWasObserved(result,input))
    }
    override fun onInterrupt() { job?.cancel(); foreground=null }
    override fun onDestroy() { connected=false; scope.cancel(); super.onDestroy() }
}
