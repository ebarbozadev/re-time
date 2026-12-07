package com.ebarbozadev.retime.shared

data class ProductActions(
    val refresh: () -> Unit,
    val usageSettings: () -> Unit,
    val notificationSettings: () -> Unit,
    val accessibilitySettings: () -> Unit,
    val setInterventionConsent: (Boolean) -> Unit,
    val setBackgroundMonitoring: (Boolean) -> Unit,
    val setDashboardSection: (String, Boolean) -> Unit,
    val saveApp: (AppSettingsRecord) -> Unit,
    val saveRule: (RuleRecord) -> Unit,
    val deleteRule: (String) -> Unit,
    val saveProfile: (ProfileRecord) -> Unit,
    val deleteProfile: (String) -> Unit,
    val saveGoal: (GoalRecord) -> Unit,
    val deleteGoal: (String) -> Unit,
    val extend: (String,String) -> Unit,
    val reclassify: (SessionRecord,String) -> Unit,
    val clearHistory: () -> Unit,
    val setTheme: (String) -> Unit,
    val exportCsv: () -> Unit,
    val exportSettings: (String) -> Unit,
    val importSettings: (String) -> Unit
)
