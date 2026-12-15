package com.syllabusquiz.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar

object GreetingNotificationScheduler {
    fun scheduleDailyGreetings(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val slots = listOf(
            Triple("morning", 8, 0),
            Triple("int335_exam", 9, 0),
            Triple("afternoon", 13, 0),
            Triple("evening", 17, 30),
            Triple("night", 21, 30)
        )

        slots.forEachIndexed { index, (slot, hour, minute) ->
            val intent = Intent(context, GreetingNotificationReceiver::class.java).apply {
                putExtra("slot", slot)
            }
            val pending = PendingIntent.getBroadcast(
                context,
                2000 + index,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }

            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                cal.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                pending
            )
        }
    }
}
