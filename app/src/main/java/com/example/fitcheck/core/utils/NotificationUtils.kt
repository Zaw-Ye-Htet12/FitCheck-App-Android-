package com.example.fitcheck.core.utils

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.fitcheck.MainActivity
import com.example.fitcheck.R
import com.example.fitcheck.core.notifications.NotificationHelper

object NotificationUtils {

    private const val TAG = "NotificationUtils"

    private fun hasNotificationPermission(context: Context): Boolean {
        return ActivityCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun createMainIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    /**
     * Safely shows a notification with proper permission and exception handling
     */
    private fun showNotification(context: Context, notificationId: Int, builder: NotificationCompat.Builder) {
        if (!hasNotificationPermission(context)) {
            Log.w(TAG, "Notification permission not granted")
            return
        }

        try {
            with(NotificationManagerCompat.from(context)) {
                if (ActivityCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                ) {
                    notify(notificationId, builder.build())
                }
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException while showing notification: ${e.message}")
        } catch (e: Exception) {
            Log.e(TAG, "Error showing notification: ${e.message}")
        }
    }

    fun showWorkoutReminderNotification(context: Context) {
        val builder = NotificationCompat.Builder(context, NotificationHelper.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Time to Move! 🏃")
            .setContentText("Don't forget to log your workout today!")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(createMainIntent(context))
            .setAutoCancel(true)

        showNotification(context, 1001, builder)
    }

    fun showGoalProgressNotification(context: Context, progress: Int, remaining: Int) {
        val builder = NotificationCompat.Builder(context, NotificationHelper.GOAL_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Goal Progress: $progress%")
            .setContentText("Only $remaining calories to go! Keep it up! 💪")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(createMainIntent(context))
            .setAutoCancel(true)

        showNotification(context, 1002, builder)
    }

    fun showGoalCompletedNotification(context: Context) {
        val builder = NotificationCompat.Builder(context, NotificationHelper.ACHIEVEMENT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("🎉 Goal Achieved!")
            .setContentText("Congratulations! You've reached your fitness goal!")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(createMainIntent(context))
            .setAutoCancel(true)
            .setStyle(NotificationCompat.BigTextStyle()
                .bigText("Amazing work! You've successfully completed your fitness goal. Time to set a new challenge!"))

        showNotification(context, 1003, builder)
    }

    fun showRunCompletedNotification(context: Context, distance: Double, calories: Int) {
        val builder = NotificationCompat.Builder(context, NotificationHelper.ACHIEVEMENT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Run Completed! 🏃‍♂️")
            .setContentText("You ran %.2f km and burned %d calories!".format(distance, calories))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(createMainIntent(context))
            .setAutoCancel(true)

        showNotification(context, 1004, builder)
    }

    fun showWorkoutSavedNotification(context: Context, activityName: String, calories: Int) {
        val builder = NotificationCompat.Builder(context, NotificationHelper.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Workout Saved! ✅")
            .setContentText("$activityName session: $calories calories burned")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(createMainIntent(context))
            .setAutoCancel(true)

        showNotification(context, System.currentTimeMillis().toInt(), builder)
    }

    fun showCyclingCompletedNotification(context: Context, distance: Double, calories: Int) {
        val builder = NotificationCompat.Builder(context, NotificationHelper.ACHIEVEMENT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Cycling Completed! 🚴")
            .setContentText("You cycled %.2f km and burned %d calories!".format(distance, calories))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(createMainIntent(context))
            .setAutoCancel(true)

        showNotification(context, 1005, builder)
    }

    fun showWalkingCompletedNotification(context: Context, distance: Double, calories: Int, steps: Int) {
        val builder = NotificationCompat.Builder(context, NotificationHelper.ACHIEVEMENT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Walking Completed! 🚶")
            .setContentText("%.2f km • %d steps • %d calories burned!".format(distance, steps, calories))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(createMainIntent(context))
            .setAutoCancel(true)

        showNotification(context, 1006, builder)
    }

    fun showWeightliftingCompletedNotification(context: Context, sets: Int, reps: Int, calories: Int) {
        val builder = NotificationCompat.Builder(context, NotificationHelper.ACHIEVEMENT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Weightlifting Completed! 💪")
            .setContentText("%d sets • %d reps • %d calories burned!".format(sets, reps, calories))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(createMainIntent(context))
            .setAutoCancel(true)

        showNotification(context, 1007, builder)
    }

    fun showYogaCompletedNotification(context: Context, duration: Int, calories: Int) {
        val builder = NotificationCompat.Builder(context, NotificationHelper.ACHIEVEMENT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Yoga Session Completed! 🧘")
            .setContentText("%d minutes • %d calories burned! Namaste 🙏".format(duration, calories))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(createMainIntent(context))
            .setAutoCancel(true)

        showNotification(context, 1008, builder)
    }
}