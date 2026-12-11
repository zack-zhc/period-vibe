package com.example.periodvibe.utils

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

class NotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val type = intent.getStringExtra("notification_type")
        val title = intent.getStringExtra("title")
            ?: context.getString(com.example.periodvibe.R.string.notif_period_title)
        val message = intent.getStringExtra("message")
            ?: context.getString(com.example.periodvibe.R.string.notif_period_message_default)

        Log.i(TAG, "alarm fired: type=$type notificationsEnabled=" +
            "${NotificationPermissions.areNotificationsEnabled(context)}")

        NotificationManager(context).showNotification(
            title = title,
            message = message,
            id = NotificationManager.notificationIdFor(type)
        )
    }

    private companion object {
        const val TAG = "PV-NOTIF"
    }
}