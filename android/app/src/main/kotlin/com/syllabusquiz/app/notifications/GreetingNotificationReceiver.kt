package com.syllabusquiz.app.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.syllabusquiz.app.MainActivity
import com.syllabusquiz.app.R

class GreetingNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val slot = intent.getStringExtra("slot") ?: "morning"
        val prefs = context.getSharedPreferences("sumesaimcqs_prefs", Context.MODE_PRIVATE)
        val name = prefs.getString("user_name", "")?.trim().orEmpty()
        val displayName = if (name.isNotEmpty()) ", $name" else ""

        val (title, body, notifId) = when (slot) {
            "morning" -> Triple(
                "Good Morning$displayName!",
                "Start your day sharp—attempt a quick quiz on sumesaimcqs.",
                1001
            )
            "int335_exam" -> Triple(
                "Good Luck for your INT335 Exam$displayName!",
                "You've got this! Stay calm and do your best.",
                1005
            )
            "afternoon" -> Triple(
                "Good Afternoon$displayName!",
                "Take a quick afternoon quiz break on sumesaimcqs.",
                1002
            )
            "evening" -> Triple(
                "Good Evening$displayName!",
                "Evening revision time! Check your subjects on sumesaimcqs.",
                1003
            )
            else -> Triple(
                "Good Night$displayName!",
                "Wrap up your day with a quick MCQ test before sleep!",
                1004
            )
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "sumesaimcqs_daily_greetings"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Daily Study Greetings",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            manager.createNotificationChannel(channel)
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingOpen = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(pendingOpen)
            .build()

        manager.notify(notifId, notification)
    }
}
