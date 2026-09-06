package com.cogito.app.notification

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.cogito.app.MainActivity
import com.cogito.app.R
import kotlin.random.Random

object AntiDoomscrollNotificationManager {

    const val CHANNEL_ID = "cogito_anti_doomscroll"
    const val CHANNEL_NAME = "Anti-Doomscroll Nudges"
    const val PREFS_NAME = "cogito_settings"
    const val KEY_NUDGES_ENABLED = "anti_doomscroll_enabled"
    private const val NOTIFICATION_ID = 4040

    data class MockNudge(val title: String, val body: String)

    private val MOCK_NUDGES = listOf(
        MockNudge(
            "Doomscrolling Again?",
            "Still scrolling short-form dopamine sludge? Epictetus is rolling in his grave. Climb a peak."
        ),
        MockNudge(
            "Your Screen Time Whispered 'Help'",
            "How about reading 3 philosophical cards instead of 30 mindless reels?"
        ),
        MockNudge(
            "A Message From Marcus Aurelius",
            "Marcus fought wars and wrote Meditations. You've been staring at algorithmic brainrot for 45 minutes."
        ),
        MockNudge(
            "The Dopamine Was Fake",
            "The algorithm won this round. Reclaim your consciousness with 2 minutes of Stoic wisdom."
        ),
        MockNudge(
            "Abyss Staring Contest?",
            "Nietzsche warned you about staring into the abyss. You stared at an infinite scroll feed instead."
        ),
        MockNudge(
            "Schopenhauer's Wake-Up Call",
            "Suffering is inevitable in this universe, but doomscrolling is entirely voluntary. Ascend your mountain."
        ),
        MockNudge(
            "Quick Reality Check",
            "Did you achieve inner peace from that 15th swipe? Thought so. Open Cogito."
        ),
        MockNudge(
            "Your Brain Cells Called",
            "They want to read Seneca instead of watching teenagers lip-sync on the internet."
        ),
        MockNudge(
            "Peak Abandonment Alert",
            "Your mountain isn't going to climb itself while you refresh your feed for the 20th time."
        ),
        MockNudge(
            "Cognitive Dissonance Detected",
            "You installed a micro-learning app to replace doomscrolling, remember? Tap to climb."
        ),
        MockNudge(
            "Dopamine Detox Needed",
            "Trade 60 seconds of algorithmic hypnosis for timeless wisdom from Plato and Austen."
        ),
        MockNudge(
            "Are You Still Swiping?",
            "The infinite feed has no finish line. But this chapter does. Read a micro-lesson now."
        )
    )

    fun initChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Sarcastic and philosophical reminders to stop doomscrolling and read books."
                enableVibration(true)
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun isNudgesEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_NUDGES_ENABLED, true)
    }

    fun setNudgesEnabled(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_NUDGES_ENABLED, enabled).apply()
        if (enabled) {
            schedulePeriodicNudges(context)
        } else {
            cancelPeriodicNudges(context)
        }
    }

    fun schedulePeriodicNudges(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, NotificationReceiver::class.java).apply {
            action = NotificationReceiver.ACTION_POST_NUDGE
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            1001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Schedule periodic reminder every 3 hours while user is likely scrolling
        val intervalMillis = 3 * 60 * 60 * 1000L
        val triggerAtMillis = SystemClock.elapsedRealtime() + intervalMillis

        try {
            alarmManager.setInexactRepeating(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                triggerAtMillis,
                intervalMillis,
                pendingIntent
            )
        } catch (e: Exception) {
            // Inexact repeating alarm fallback
        }
    }

    fun cancelPeriodicNudges(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, NotificationReceiver::class.java).apply {
            action = NotificationReceiver.ACTION_POST_NUDGE
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            1001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    fun showMockNudge(context: Context, isTest: Boolean = false): Boolean {
        // Ensure channel exists
        initChannel(context)

        // Check Android 13+ permission
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return false
            }
        }

        if (!isTest && !isNudgesEnabled(context)) {
            return false
        }

        val nudge = MOCK_NUDGES[Random.nextInt(MOCK_NUDGES.size)]

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            2001,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isTest) "[TEST] ${nudge.title}" else nudge.title

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_mountain)
            .setContentTitle(title)
            .setContentText(nudge.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(nudge.body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .addAction(
                R.drawable.ic_notification_mountain,
                "Ascend Peak",
                contentPendingIntent
            )

        val notificationManager = NotificationManagerCompat.from(context)
        try {
            notificationManager.notify(NOTIFICATION_ID, builder.build())
            return true
        } catch (e: SecurityException) {
            return false
        }
    }
}
