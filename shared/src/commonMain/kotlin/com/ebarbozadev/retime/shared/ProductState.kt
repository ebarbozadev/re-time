package com.ebarbozadev.retime.shared

val dashboardSections = linkedMapOf(
    "chart" to "Gráfico por horário", "metrics" to "Desbloqueios e notificações",
    "apps" to "Apps mais usados", "goals" to "Metas", "insights" to "Padrões e recomendações"
)

data class CatalogApp(val id: String, val name: String, val canControl: Boolean = false, val system: Boolean = false)
data class ProductState(
    val access: UsageAccess = UsageAccess.Unknown,
    val notificationsAllowed: Boolean = false, val listenerConnected: Boolean = false,
    val interventionReady: Boolean = false, val loading: Boolean = false, val error: String? = null,
    val date: String = "", val dateLabel: String = "", val zone: String = "", val now: Long = 0,
    val weekday: Int = 0, val minute: Int = 0, val currentDayStart: Long = 0, val weekStart: Long = 0,
    val recentWeekStart: Long = 0, val recentMonthStart: Long = 0,
    val catalog: List<CatalogApp> = emptyList(), val days: List<DayRecord> = emptyList(),
    val apps: List<AppDayRecord> = emptyList(), val sessions: List<SessionRecord> = emptyList(),
    val settings: List<AppSettingsRecord> = emptyList(), val rules: List<RuleRecord> = emptyList(),
    val profiles: List<ProfileRecord> = emptyList(), val goals: List<GoalRecord> = emptyList(),
    val notifications: List<NotificationRecord> = emptyList(), val extensions: List<ExtensionRecord> = emptyList(),
    val interventions: List<InterventionRecord> = emptyList(),
    val timeLabels: Map<Long,String> = emptyMap(), val theme: String = "System", val interventionConsent: Boolean = false,
    val backgroundMonitoring: Boolean = false,
    val hiddenDashboardSections: Set<String> = emptySet(),
    val calendarWeek: List<CalendarDay> = emptyList(),
    val timelineV2Days: Set<String> = emptySet(),
    val categories: List<String> = defaultCategories,
    val classifications: List<String> = defaultClassifications,
    val onboardingStep: Int = 0,
    val onboardingObjective: String = ""
) {
    val today get() = days.firstOrNull { it.date == date && it.zone == zone }
    val todayApps get() = apps.filter { it.dayKey == today?.key }
    val todaySessions get() = sessions.filter { it.dayKey == today?.key }
    val currentZoneDays get() = days.filter { it.zone == zone }
    fun settingsFor(app: String) = settings.firstOrNull { it.appId == app } ?: AppSettingsRecord(app)
    fun appName(id: String) = catalog.firstOrNull { it.id == id }?.name ?: apps.firstOrNull { it.appId == id }?.name ?: id
    fun currentProfiles(): Set<String> = profiles.filter {
        it.enabled && (!it.scheduled || withinSchedule(it.days,weekday,minute,it.startMinute,it.endMinute))
    }.map { it.id }.toSet()
    fun currentRuleInput(appId: String, foregroundStart: Long? = null, reliableLive: Boolean = false): RuleInput {
        val config = settingsFor(appId)
        val counters = rules.associate { rule ->
            val matching = if (rule.group) settings.filter { it.category == rule.target }.map { it.appId }.toSet() else setOf(rule.target)
            val todayRows = todayApps.filter { it.appId in matching }
            val weekKeys = currentZoneDays.filter { it.dayStart >= weekStart }.map { it.key }.toSet()
            val weekRows = apps.filter { it.dayKey in weekKeys && it.appId in matching }
            val value: Long? = when (runCatching { RuleKind.valueOf(rule.kind) }.getOrNull()) {
                RuleKind.Daily -> if (rule.group) todaySessions.filter { it.appId in matching }.takeIf { it.isNotEmpty() }?.let { unionMillis(it.map { row -> TimeSpan(row.start,row.end) })/60_000 } else todayRows.takeIf { it.isNotEmpty() }?.sumOf { it.millis }?.div(60_000)
                RuleKind.Weekly -> if (rule.group) sessions.filter { it.dayKey in weekKeys && it.appId in matching }.takeIf { it.isNotEmpty() }?.let { unionMillis(it.map { row -> TimeSpan(row.start,row.end) })/60_000 } else weekRows.takeIf { it.isNotEmpty() }?.sumOf { it.millis }?.div(60_000)
                RuleKind.Openings -> todayRows.mapNotNull { it.openings }.takeIf { it.isNotEmpty() }?.sum()?.toLong()
                RuleKind.Session -> foregroundStart?.let { (now-it).coerceAtLeast(0)/60_000 }
                RuleKind.Interval -> foregroundStart?.let { entry -> sessions.filter { it.appId == appId && it.end <= entry }.maxOfOrNull { it.end }?.let { (entry-it)/60_000 } }
                else -> null
            }
            rule.id to Counter(value, reliableLive && rule.kind == RuleKind.Session.name)
        }
        return RuleInput(appId,config.category,weekday,minute,counters,currentProfiles(),
            extensions.filter { it.appId == appId && it.expiresAt > now }.map { it.ruleId }.toSet(),
            excluded=config.excludeControl, essential=catalog.none { it.id == appId && it.canControl },
            interventionReady=interventionReady && interventionConsent)
    }
}
fun DayRecord.hours(): List<Long?> = hourValues.split("|").map { it.toLongOrNull() }
