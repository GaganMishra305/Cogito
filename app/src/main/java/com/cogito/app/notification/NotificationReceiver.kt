package com.cogito.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class NotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == ACTION_POST_NUDGE) {
            AntiDoomscrollNotificationManager.showMockNudge(context)
        } else if (action == Intent.ACTION_BOOT_COMPLETED) {
            if (AntiDoomscrollNotificationManager.isNudgesEnabled(context)) {
                AntiDoomscrollNotificationManager.schedulePeriodicNudges(context)
            }
        }
    }

    companion object {
        const val ACTION_POST_NUDGE = "com.cogito.app.ACTION_POST_NUDGE"
    }
}
