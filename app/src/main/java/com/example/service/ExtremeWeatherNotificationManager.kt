package com.example.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.data.ExtremeWeatherAlert
import java.util.Calendar

object ExtremeWeatherNotificationManager {

    const val CHANNEL_ID = "extreme_weather_alerts_channel"
    private const val CHANNEL_NAME = "Alertas Meteorológicas Extremas"
    private const val NOTIFICATION_GROUP_KEY = "com.example.EXTREME_WEATHER_GROUP"

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance).apply {
                description = "Notificaciones de fenómenos extremos (temperaturas >33°C, calima severa y avisos AEMET) en tus municipios favoritos"
                enableLights(true)
                lightColor = Color.RED
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 300, 200, 300)
                setShowBadge(true)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun sendNotification(context: Context, alert: ExtremeWeatherAlert, quietHoursEnabled: Boolean = false) {
        if (!hasNotificationPermission(context)) return

        createNotificationChannel(context)
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Check quiet hours (23:00 to 08:00) unless alert is Red
        if (quietHoursEnabled && alert.severityLevel.uppercase() != "ROJO") {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            if (hour >= 23 || hour < 8) {
                // In quiet hours, don't interrupt with sounds
            }
        }

        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }

        // Main Deep-Link Intent to open the city in Weather screen
        val cityDetailIntent = Intent(context, MainActivity::class.java).apply {
            this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("TARGET_TAB", 0)
            putExtra("TARGET_CITY_NAME", alert.cityName)
            putExtra("TARGET_CITY_LAT", alert.latitude)
            putExtra("TARGET_CITY_LON", alert.longitude)
            putExtra("TARGET_ALERT_TYPE", alert.type.name)
            putExtra("TARGET_ALERT_MSG", alert.message)
        }
        val cityPendingIntent = PendingIntent.getActivity(
            context,
            (alert.cityName.hashCode() + alert.type.hashCode()).coerceAtLeast(1),
            cityDetailIntent,
            flags
        )

        // Action Intent to open AEMET Alerts tab
        val aemetAlertsIntent = Intent(context, MainActivity::class.java).apply {
            this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("TARGET_TAB", 2) // Alertas tab
            putExtra("TARGET_CITY_NAME", alert.cityName)
        }
        val aemetPendingIntent = PendingIntent.getActivity(
            context,
            (alert.cityName.hashCode() + 9999).coerceAtLeast(1),
            aemetAlertsIntent,
            flags
        )

        val accentColor = when (alert.severityLevel.uppercase()) {
            "ROJO" -> 0xFFD32F2F.toInt()
            "NARANJA" -> 0xFFF57C00.toInt()
            "AMARILLO" -> 0xFFFBC02D.toInt()
            else -> 0xFFFF5722.toInt()
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(com.example.R.mipmap.ic_launcher)
            .setContentTitle(alert.title)
            .setContentText(alert.message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(alert.message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setColor(accentColor)
            .setColorized(true)
            .setAutoCancel(true)
            .setContentIntent(cityPendingIntent)
            .setGroup(NOTIFICATION_GROUP_KEY)
            .addAction(
                android.R.drawable.ic_menu_view,
                "Ver ${alert.cityName}",
                cityPendingIntent
            )
            .addAction(
                android.R.drawable.ic_dialog_info,
                "Ver Avisos AEMET",
                aemetPendingIntent
            )
            .build()

        val notificationId = (alert.cityName.hashCode() xor alert.type.name.hashCode()) and 0x7FFFFFFF
        notificationManager.notify(notificationId, notification)
    }
}
