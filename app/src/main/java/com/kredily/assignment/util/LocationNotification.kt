package com.kredily.assignment.util

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import com.kredily.assignment.R

object LocationNotification {
    private const val CHANNEL_ID = "location_tracking_channel"

    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Location Tracking",
            NotificationManager.IMPORTANCE_LOW
        )
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    fun build(context: Context): Notification {
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("Location Tracking")
            .setContentText("Your location is being tracked in the background.")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .build()
    }
}
