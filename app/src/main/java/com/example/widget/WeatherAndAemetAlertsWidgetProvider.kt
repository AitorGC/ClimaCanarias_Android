package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent

class WeatherAndAemetAlertsWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        WidgetDataUpdater.updateWeatherAndAlertsWidget(context)
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetDataUpdater.updateWeatherAndAlertsWidget(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_COMBO_WIDGET || intent.action == WeatherCompactWidgetProvider.ACTION_REFRESH_WIDGET) {
            WidgetDataUpdater.updateWeatherAndAlertsWidget(context)
        }
    }

    companion object {
        const val ACTION_REFRESH_COMBO_WIDGET = "com.aitorgc.climacanarias.ACTION_REFRESH_COMBO_WIDGET"
    }
}
