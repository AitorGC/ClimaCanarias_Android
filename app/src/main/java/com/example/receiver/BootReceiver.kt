package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.repository.SettingsManager
import com.example.service.DailyWeatherNotificationWorker
import com.example.service.ExtremeWeatherWorker

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        Log.d("BootReceiver", "Received broadcast action: $action")
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == "android.intent.action.QUICKBOOT_POWERON"
        ) {
            try {
                // 1. Restaurar notificaciones diarias si están habilitadas
                val settingsManager = SettingsManager(context)
                val dailySettings = settingsManager.dailySettings.value
                if (dailySettings.enabled) {
                    Log.i("BootReceiver", "Rescheduling DailyWeatherNotificationWorker & DailyAlarmReceiver...")
                    DailyWeatherNotificationWorker.schedule(context, dailySettings, forceUpdate = true)
                }

                // 2. Restaurar comprobación de avisos AEMET para las islas seleccionadas
                Log.i("BootReceiver", "Rescheduling AemetWarningWorker...")
                com.example.service.AemetWarningWorker.schedule(context)

                // 3. Restaurar comprobación de avisos de clima extremo
                val extremeSettings = settingsManager.extremeSettings.value
                if (extremeSettings.enabled) {
                    Log.i("BootReceiver", "Rescheduling ExtremeWeatherWorker...")
                    ExtremeWeatherWorker.schedule(context)
                }

                // 4. Restaurar comprobación de alérgenos
                val allergySettings = settingsManager.settings.value
                val hasAnyAllergen = allergySettings.allergyGrass || allergySettings.allergyOlive ||
                        allergySettings.allergyMugwort || allergySettings.allergyAlder ||
                        allergySettings.allergyBirch || allergySettings.allergyRagweed ||
                        allergySettings.sensitiveToDust
                if (hasAnyAllergen) {
                    Log.i("BootReceiver", "Rescheduling AllergyNotificationWorker...")
                    com.example.service.AllergyNotificationWorker.schedule(context)
                }
            } catch (e: Exception) {
                Log.e("BootReceiver", "Error restoring scheduled tasks on boot", e)
            }
        }
    }
}
