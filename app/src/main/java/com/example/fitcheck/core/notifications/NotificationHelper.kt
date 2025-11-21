package com.example.fitcheck.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

object NotificationHelper {
    const val CHANNEL_ID = "fitcheck_reminders"
    const val GOAL_CHANNEL_ID = "fitcheck_goals"
    const val ACHIEVEMENT_CHANNEL_ID = "fitcheck_achievements"

    private const val CHANNEL_NAME = "Workout Reminders"
    private const val CHANNEL_DESC = "Daily reminders to stay active"

    private const val GOAL_CHANNEL_NAME = "Goal Updates"
    private const val GOAL_CHANNEL_DESC = "Notifications about your fitness goals"

    private const val ACHIEVEMENT_CHANNEL_NAME = "Achievements"
    private const val ACHIEVEMENT_CHANNEL_DESC = "Celebrate your fitness milestones"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java)

            // Reminder Channel
            val reminderChannel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = CHANNEL_DESC
                enableVibration(true)
            }

            // Goal Channel
            val goalChannel = NotificationChannel(
                GOAL_CHANNEL_ID,
                GOAL_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = GOAL_CHANNEL_DESC
                enableVibration(true)
            }

            // Achievement Channel
            val achievementChannel = NotificationChannel(
                ACHIEVEMENT_CHANNEL_ID,
                ACHIEVEMENT_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = ACHIEVEMENT_CHANNEL_DESC
                enableVibration(true)
            }

            manager?.createNotificationChannels(listOf(
                reminderChannel,
                goalChannel,
                achievementChannel
            ))
        }
    }
}