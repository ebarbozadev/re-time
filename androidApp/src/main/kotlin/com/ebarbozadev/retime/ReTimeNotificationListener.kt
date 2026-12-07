package com.ebarbozadev.retime

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.ebarbozadev.retime.shared.AndroidDatabase
import com.ebarbozadev.retime.shared.NotificationRecord
import kotlinx.coroutines.*
import java.security.MessageDigest

class ReTimeNotificationListener : NotificationListenerService() {
    private val scope = CoroutineScope(SupervisorJob()+Dispatchers.IO)
    private val active = mutableSetOf<String>()
    companion object { @Volatile var connected = false; private set }

    private fun hash(value: String) = MessageDigest.getInstance("SHA-256").digest(value.toByteArray()).joinToString("") { "%02x".format(it) }

    override fun onListenerConnected() {
        super.onListenerConnected()
        active.clear()
        connected = runCatching {
            activeNotifications.orEmpty().forEach { active.add(hash(it.key)) }
            true
        }.getOrDefault(false)
    }
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val n = sbn ?: return
        if (!connected) return
        val key = hash(n.key)
        if (!active.add(key)) return
        // Count newly observed keys only; never read Notification extras, sender, or text.
        val row = NotificationRecord(hash(key + "|" + n.postTime),n.packageName,n.postTime)
        scope.launch { runCatching { AndroidDatabase.dao(applicationContext).recordNotification(row) } }
    }
    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn?.let { active.remove(hash(it.key)) }
    }
    override fun onListenerDisconnected() { connected=false; active.clear(); super.onListenerDisconnected() }
    override fun onDestroy() { connected=false; scope.cancel(); super.onDestroy() }
}
