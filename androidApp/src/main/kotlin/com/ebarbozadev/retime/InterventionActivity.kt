package com.ebarbozadev.retime

import android.content.Intent
import android.os.Bundle
import android.content.res.Configuration
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.SideEffect
import androidx.core.view.WindowCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.*
import com.ebarbozadev.retime.shared.InterventionScreen
import kotlinx.coroutines.delay

/** Our own screen, never a system overlay. Back/exit remains available. */
class InterventionActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val id=intent.getStringExtra("app").orEmpty()
        val pause=intent.getBooleanExtra("pause",false)
        val notice=intent.getStringExtra("notice")
        val seconds=intent.getIntExtra("seconds",0).coerceIn(0,60)
        val name=runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(id,0)).toString() }.getOrDefault(id)
        val exitNotice = {
            startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            finish()
        }
        setContent {
            val light=(resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK)!=Configuration.UI_MODE_NIGHT_YES
            SideEffect { WindowCompat.getInsetsController(window,window.decorView).apply { isAppearanceLightStatusBars=light;isAppearanceLightNavigationBars=light } }
            var remaining by remember { mutableIntStateOf(seconds) }
            BackHandler(enabled=notice!=null) { exitNotice() }
            LaunchedEffect(Unit) { while(remaining>0) { delay(1000); remaining-- } }
            InterventionScreen(name,pause,remaining,seconds,onExit={
                if(notice!=null) exitNotice() else finish()
            },onContinue={
                if((notice!=null || pause && remaining==0) && DeviceCapabilities.catalog(this).any { it.id==id && it.canControl }) {
                    packageManager.getLaunchIntentForPackage(id)?.let {
                        if(notice!=null) ReTimeInterventionService.allowOneNotice(id) else ReTimeInterventionService.allowOnePause(id)
                        runCatching { startActivity(it) }
                    }
                }
                finish()
            },onSettings={
                startActivity(Intent(this,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)); finish()
            },notice=notice)
        }
    }
}
