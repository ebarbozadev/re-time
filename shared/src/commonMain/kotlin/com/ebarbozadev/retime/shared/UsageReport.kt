package com.ebarbozadev.retime.shared

data class ObservedApp(val id: String, val name: String, val millis: Long)
data class UsageReport(
    val dateLabel: String,
    val updatedLabel: String,
    val totalMillis: Long?,
    val apps: List<ObservedApp>,
    val hourLabels: List<String>,
    val hourMillis: List<Long?>,
    val unlocks: Int?
)
