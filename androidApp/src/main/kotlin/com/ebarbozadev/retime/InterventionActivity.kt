package com.ebarbozadev.retime

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import com.ebarbozadev.retime.shared.InterventionScreen
import kotlinx.coroutines.delay

/** Our own screen, never a system overlay. Back/exit remains available. */
class InterventionActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id=intent.getStringExtra("app").orEmpty()
        val pause=intent.getBooleanExtra("pause",false)
        val seconds=intent.getIntExtra("seconds",0).coerceIn(0,60)
        val name=runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(id,0)).toString() }.getOrDefault(id)
        setContent {
            var remaining by remember { mutableIntStateOf(seconds) }
            LaunchedEffect(Unit) { while(remaining>0) { delay(1000); remaining-- } }
            InterventionScreen(name,pause,remaining,seconds,onExit={ finish() },onContinue={
                if(pause && remaining==0 && DeviceCapabilities.catalog(this).any { it.id==id && it.canControl }) {
                    packageManager.getLaunchIntentForPackage(id)?.let {
                        ReTimeInterventionService.allowOnePause(id)
                        runCatching { startActivity(it) }
                    }
                }
                finish()
            },onSettings={
                startActivity(Intent(this,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)); finish()
            })
        }
    }
}
