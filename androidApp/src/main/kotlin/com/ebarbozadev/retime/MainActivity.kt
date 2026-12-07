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

class MainActivity : ComponentActivity() {
    private val usageAccess = mutableStateOf(UsageAccess.Unknown)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        refreshAccess()
        setContent {
            FoundationScreen(usageAccess.value, onOpenSettings = {
                startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            })
        }
    }

    override fun onResume() {
        super.onResume()
        refreshAccess()
    }

    @Suppress("DEPRECATION")
    private fun refreshAccess() {
        usageAccess.value = runCatching {
            val manager = getSystemService(AppOpsManager::class.java)
            val mode = manager.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName
            )
            if (mode == AppOpsManager.MODE_ALLOWED) UsageAccess.Authorized else UsageAccess.NotAuthorized
        }.getOrDefault(UsageAccess.Unknown)
    }
}
