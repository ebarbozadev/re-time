package com.ebarbozadev.retime

import android.app.AppOpsManager
import android.content.Intent
import android.os.Bundle
import android.os.Process
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import com.ebarbozadev.retime.shared.FoundationScreen
import com.ebarbozadev.retime.shared.UsageAccess
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {
    private val usageAccess = mutableStateOf(UsageAccess.Unknown)
    private val result = mutableStateOf<DeviceReport?>(null)
    private val loading = mutableStateOf(false)
    private val failure = mutableStateOf<String?>(null)
    private val executor = Executors.newSingleThreadExecutor()
    private var generation = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FoundationScreen(
                access = usageAccess.value,
                onOpenSettings = ::openUsageSettings,
                report = result.value?.report,
                appIcons = result.value?.icons.orEmpty(),
                loading = loading.value,
                error = failure.value,
                onRefresh = ::refresh
            )
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    override fun onDestroy() {
        generation++
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun openUsageSettings() {
        runCatching { startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
            .onFailure { failure.value = "Não foi possível abrir os ajustes de acesso ao uso." }
    }

    @Suppress("DEPRECATION")
    private fun readAccess(): UsageAccess = runCatching {
        val manager = getSystemService(AppOpsManager::class.java)
        val mode = manager.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName
        )
        if (mode == AppOpsManager.MODE_ALLOWED) UsageAccess.Authorized else UsageAccess.NotAuthorized
    }.getOrDefault(UsageAccess.Unknown)

    private fun refresh() {
        val request = ++generation
        val access = readAccess()
        usageAccess.value = access
        result.value = null
        failure.value = null
        loading.value = access == UsageAccess.Authorized
        if (access != UsageAccess.Authorized) return
        executor.execute {
            val query = runCatching { AndroidUsageReader(applicationContext).readToday() }
            runOnUiThread {
                if (request != generation || isDestroyed) return@runOnUiThread
                usageAccess.value = readAccess()
                loading.value = false
                if (usageAccess.value != UsageAccess.Authorized) {
                    result.value = null
                    return@runOnUiThread
                }
                query.onSuccess { result.value = it }
                    .onFailure { failure.value = "Não foi possível consultar os eventos de uso. Tente novamente." }
            }
        }
    }
}
