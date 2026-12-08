package com.ebarbozadev.retime

import android.app.AppOpsManager
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Process
import android.os.Build
import android.provider.Telephony
import androidx.core.app.NotificationManagerCompat
import android.provider.Settings
import android.telecom.TelecomManager
import android.accessibilityservice.AccessibilityServiceInfo
import android.view.accessibility.AccessibilityManager
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.ebarbozadev.retime.shared.CatalogApp
import com.ebarbozadev.retime.shared.UsageAccess

internal object DeviceCapabilities {
    @Suppress("DEPRECATION")
    fun access(context: Context): UsageAccess = runCatching {
        val ops = context.getSystemService(AppOpsManager::class.java)
        if (ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,Process.myUid(),context.packageName)==AppOpsManager.MODE_ALLOWED) UsageAccess.Authorized else UsageAccess.NotAuthorized
    }.getOrDefault(UsageAccess.Unknown)

    fun notificationAllowed(context: Context): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= 27) context.getSystemService(NotificationManager::class.java).isNotificationListenerAccessGranted(ComponentName(context,ReTimeNotificationListener::class.java))
        else context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)
    }.getOrDefault(false)

    fun interventionEnabled(context: Context): Boolean = runCatching {
        val manager = context.getSystemService(AccessibilityManager::class.java)
        manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK).any {
            it.resolveInfo.serviceInfo.packageName == context.packageName &&
                it.resolveInfo.serviceInfo.name == ReTimeInterventionService::class.java.name
        }
    }.getOrDefault(false)

    @Suppress("DEPRECATION")
    fun catalog(context: Context): List<CatalogApp> {
        val pm = context.packageManager
        val launchers = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)
        val home = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),0).map { it.activityInfo.packageName }.toSet()
        val dialers = pm.queryIntentActivities(Intent(Intent.ACTION_DIAL),0).map { it.activityInfo.packageName }.toSet() +
            listOfNotNull(context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage)
        val sms = Telephony.Sms.getDefaultSmsPackage(context)
        val settings = pm.resolveActivity(Intent(Settings.ACTION_SETTINGS),0)?.activityInfo?.packageName
        return launchers.distinctBy { it.activityInfo.packageName }.map { item ->
            val info = item.activityInfo.applicationInfo
            val id = info.packageName
            val system = info.flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            CatalogApp(id,item.loadLabel(pm).toString(),!system && id != context.packageName && id !in home && id !in dialers && id != settings && id != sms,id==context.packageName || id in home || id==settings || id=="com.android.systemui" || id.startsWith("com.android.providers."))
        }.sortedBy { it.name.lowercase() }
    }

    @Suppress("DEPRECATION")
    fun icons(context: Context, ids: Set<String>): Map<String,ImageBitmap> = ids.mapNotNull { id ->
        runCatching {
            val drawable=context.packageManager.getApplicationIcon(id)
            val bitmap=Bitmap.createBitmap(72,72,Bitmap.Config.ARGB_8888)
            drawable.setBounds(0,0,72,72); drawable.draw(Canvas(bitmap))
            id to bitmap.asImageBitmap()
        }.getOrNull()
    }.toMap()
}
