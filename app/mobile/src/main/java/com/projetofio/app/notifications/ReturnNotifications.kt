package com.projetofio.app.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.projetofio.app.FioApplication
import com.projetofio.app.MainActivity
import com.projetofio.app.R
import com.projetofio.app.application.ReturnScheduler
import com.projetofio.app.domain.FioReturn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private const val CHANNEL_ID = "fio_returns"
private const val ACTION_DELIVER_RETURN = "com.projetofio.app.action.DELIVER_RETURN"
const val EXTRA_RETURN_ID = "com.projetofio.app.extra.RETURN_ID"

class AndroidReturnScheduler(private val context: Context) : ReturnScheduler {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    override suspend fun schedule(returnRecord: FioReturn): Boolean {
        if (!hasNotificationPermission()) return false
        val scheduledAt = returnRecord.scheduledAt ?: return false
        ReturnNotifications.ensureChannel(context)
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            scheduledAt.toEpochMilli().coerceAtLeast(System.currentTimeMillis()),
            pendingIntent(returnRecord.id),
        )
        return true
    }

    override suspend fun cancel(returnId: String) {
        alarmManager.cancel(pendingIntent(returnId))
    }

    private fun pendingIntent(returnId: String): PendingIntent = PendingIntent.getBroadcast(
        context,
        requestCode(returnId),
        Intent(context, ReturnAlarmReceiver::class.java)
            .setAction(ACTION_DELIVER_RETURN)
            .putExtra(EXTRA_RETURN_ID, returnId),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun requestCode(returnId: String): Int = returnId.hashCode() and Int.MAX_VALUE

    private fun hasNotificationPermission(): Boolean = Build.VERSION.SDK_INT < 33 ||
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
}

object ReturnNotifications {
    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "Devoluções",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Uma notificação genérica quando algo seu voltar."
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PRIVATE
            },
        )
    }

    fun post(context: Context, returnId: String) {
        ensureChannel(context)
        val openIntent = PendingIntent.getActivity(
            context,
            returnId.hashCode() and Int.MAX_VALUE,
            Intent(context, MainActivity::class.java)
                .putExtra(EXTRA_RETURN_ID, returnId)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("Algo seu voltou.")
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .setShowWhen(false)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .build()
        context.getSystemService(NotificationManager::class.java)
            .notify(returnId.hashCode() and Int.MAX_VALUE, notification)
    }
}

class ReturnAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val returnId = intent.getStringExtra(EXTRA_RETURN_ID) ?: return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val application = context.applicationContext as FioApplication
                if (application.graph.returnsService.onNotificationTriggered(returnId)) {
                    ReturnNotifications.post(context.applicationContext, returnId)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
