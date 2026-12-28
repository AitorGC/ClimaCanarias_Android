package com.example.receiver

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.repository.DailyWeatherNotificationSettings
import com.example.repository.SettingsManager
import com.example.service.DailyWeatherNotificationWorker
import java.util.Calendar

class DailyAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        Log.i(TAG, "DailyAlarmReceiver triggered!")
        val settingsManager = SettingsManager(context)
        val settings = settingsManager.dailySettings.value

        if (!settings.enabled) {
            Log.d(TAG, "Daily notifications are disabled. Ignoring alarm.")
            return
        }

        // Encolar ejecución inmediata en WorkManager con restricción de red y política única separada
        // para no cancelar el trabajo periódico de respaldo.
        DailyWeatherNotificationWorker.enqueueImmediateRun(context)

        // Programar siempre la alarma del día siguiente (evitando re-disparo en el mismo minuto si se adelantó unos segundos)
        scheduleExactDailyAlarm(context, settings, forceNextDay = true)
    }

    companion object {
        private const val TAG = "DailyAlarmReceiver"
        private const val REQUEST_CODE = 9021

        internal fun computeNextAlarmTargetMillis(
            nowMillis: Long,
            hour: Int,
            minute: Int,
            forceNextDay: Boolean = false
        ): Long {
            val minLeadMs = if (forceNextDay) 15 * 60_000L else 10_000L
            val target = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (target.timeInMillis <= nowMillis + minLeadMs) {
                target.add(Calendar.DAY_OF_YEAR, 1)
            }
            return target.timeInMillis
        }

        fun scheduleExactDailyAlarm(
            context: Context,
            settings: DailyWeatherNotificationSettings,
            forceNextDay: Boolean = false
        ) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            if (alarmManager == null) {
                Log.e(TAG, "AlarmManager not available")
                return
            }

            if (!settings.enabled) {
                cancelAlarm(context)
                return
            }

            val nowMillis = System.currentTimeMillis()
            val targetMillis = computeNextAlarmTargetMillis(
                nowMillis = nowMillis,
                hour = settings.hour,
                minute = settings.minute,
                forceNextDay = forceNextDay
            )

            val intent = Intent(context, DailyAlarmReceiver::class.java)
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val pendingIntent = PendingIntent.getBroadcast(context, REQUEST_CODE, intent, flags)

            try {
                when {
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                        if (alarmManager.canScheduleExactAlarms()) {
                            alarmManager.setExactAndAllowWhileIdle(
                                AlarmManager.RTC_WAKEUP,
                                targetMillis,
                                pendingIntent
                            )
                        } else {
                            alarmManager.setAndAllowWhileIdle(
                                AlarmManager.RTC_WAKEUP,
                                targetMillis,
                                pendingIntent
                            )
                        }
                    }
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.M -> {
                        alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            targetMillis,
                            pendingIntent
                        )
                    }
                    else -> {
                        alarmManager.setExact(
                            AlarmManager.RTC_WAKEUP,
                            targetMillis,
                            pendingIntent
                        )
                    }
                }
                Log.i(TAG, "Daily alarm scheduled in ${(targetMillis - nowMillis) / 1000 / 60} min")
            } catch (se: SecurityException) {
                Log.w(TAG, "Exact alarm not permitted, falling back to setAndAllowWhileIdle", se)
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, targetMillis, pendingIntent)
                    } else {
                        alarmManager.set(AlarmManager.RTC_WAKEUP, targetMillis, pendingIntent)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error scheduling daily alarm, relying on WorkManager backup", e)
            }
        }

        fun cancelAlarm(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, DailyAlarmReceiver::class.java)
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val pendingIntent = PendingIntent.getBroadcast(context, REQUEST_CODE, intent, flags)
            alarmManager.cancel(pendingIntent)
            Log.d(TAG, "Cancelled daily alarm")
        }
    }
}
