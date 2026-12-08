package com.ebarbozadev.retime

import android.content.Context
import com.ebarbozadev.retime.shared.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.graphics.ImageBitmap
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

internal class ProductRepository(private val context: Context) {
    val dao get() = AndroidDatabase.dao(context)

    suspend fun load(importUsage: Boolean): Pair<ProductState,Map<String,ImageBitmap>> = withContext(Dispatchers.IO) {
        val now = ZonedDateTime.now()
        val access = DeviceCapabilities.access(context)
        var error: String? = null
        if (importUsage && access == UsageAccess.Authorized) {
            try { AndroidUsageImporter(context,dao).import(now) }
            catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: Exception) { error = "A consulta de uso falhou. O histórico salvo continua identificado como estimado." }
        }
        val days = dao.days(90)
        val keys = days.map { it.key }
        val timelineV2=dao.timelineV2Keys().map { it.removePrefix("timeline.v2:") }.toSet()
        val appRows = if(keys.isEmpty()) emptyList() else dao.appDays(keys).map { if(it.dayKey in timelineV2) it else it.copy(openings=null) }
        val sessions = if(keys.isEmpty()) emptyList() else dao.sessions(keys)
        val start = now.toLocalDate().atStartOfDay(now.zone)
        val week = start.minusDays((now.dayOfWeek.value-1).toLong())
        val catalog = DeviceCapabilities.catalog(context)
        val configs=dao.settings();val rules=dao.rules();val goals=dao.goals()
        val categories=taxonomyRegistry(dao.meta("taxonomy.categories"),defaultCategories,configs.map { it.category }+rules.filter { it.group }.map { it.target }+goals.map { it.category })
        val classifications=taxonomyRegistry(dao.meta("taxonomy.classifications"),defaultClassifications,configs.map { it.classification })
        val notifications = dao.notifications(start.minusDays(89).toInstant().toEpochMilli())
        val interventions = dao.interventions()
        val formatter = DateTimeFormatter.ofPattern("dd/MM HH:mm",Locale.forLanguageTag("pt-BR"))
        val timestamps = (sessions.flatMap { listOf(it.start,it.end) } + interventions.map { it.at }).distinct()
        val state = ProductState(
            access=DeviceCapabilities.access(context),
            notificationsAllowed=DeviceCapabilities.notificationAllowed(context),
            listenerConnected=ReTimeNotificationListener.connected,
            interventionReady=DeviceCapabilities.interventionEnabled(context) && ReTimeInterventionService.connected,
            error=error, date=now.toLocalDate().toString(),
            dateLabel=now.format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMM",Locale.forLanguageTag("pt-BR"))).replaceFirstChar { it.uppercase() },
            zone=now.zone.id,now=now.toInstant().toEpochMilli(),weekday=now.dayOfWeek.value-1,
            minute=now.hour*60+now.minute,currentDayStart=start.toInstant().toEpochMilli(),weekStart=week.toInstant().toEpochMilli(),
            recentWeekStart=start.minusDays(6).toInstant().toEpochMilli(),recentMonthStart=start.minusDays(29).toInstant().toEpochMilli(),
            catalog=catalog,days=days,apps=appRows,sessions=sessions,settings=configs,rules=rules,timelineV2Days=timelineV2,categories=categories,classifications=classifications,
            onboardingStep=dao.meta("onboarding.step")?.toIntOrNull()?.coerceIn(0,9) ?: 0,
            onboardingObjective=dao.meta("onboarding.objective").orEmpty(),
            profiles=dao.profiles(),goals=goals,notifications=notifications,
            extensions=dao.extensions(start.minusDays(1).toInstant().toEpochMilli()),interventions=interventions,
            timeLabels=timestamps.associateWith { Instant.ofEpochMilli(it).atZone(now.zone).format(formatter) },
            theme=dao.meta("theme") ?: "System",interventionConsent=dao.meta("interventionConsent")=="true",
            backgroundMonitoring=dao.meta("backgroundMonitoring")=="true",
            hiddenDashboardSections=dao.meta("hiddenDashboardSections").orEmpty().split("|").filter { it in dashboardSections }.toSet(),
            calendarWeek=(0L..6L).map { offset ->
                val date=week.toLocalDate().plusDays(offset)
                CalendarDay(date.toString(),date.dayOfMonth,date.atStartOfDay(now.zone).toInstant().toEpochMilli(),date.plusDays(1).atStartOfDay(now.zone).toInstant().toEpochMilli())
            }
        )
        state to DeviceCapabilities.icons(context,(catalog.map { it.id } + appRows.filter { it.dayKey==state.today?.key }.map { it.appId }).toSet())
    }
}
