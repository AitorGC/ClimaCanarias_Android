package com.example

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.screens.MainWeatherScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.WeatherViewModel
import kotlinx.coroutines.delay
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import android.os.Build

class MainActivity : ComponentActivity() {
  private val requestPermissionLauncher = registerForActivityResult(
    ActivityResultContracts.RequestPermission()
  ) { isGranted ->
    if (isGranted) {
      viewModel.scheduleBackgroundAlertsCheck()
    }
  }

  private fun checkAndRequestNotificationPermission() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
        requestPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
      }
    }
  }
  private val viewModel: WeatherViewModel by viewModels()
  private val currentTargetTab = mutableIntStateOf(0)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    com.example.service.ErrorControlService.init(this)
    com.example.data.ApiStatsTracker.init(this)
    com.example.service.ExtremeWeatherNotificationManager.createNotificationChannel(this)
    createDailyNotificationChannel()
    enableEdgeToEdge()

    handleNotificationIntent(intent)
    checkAndRequestNotificationPermission()

    setContent {
      val isDarkTheme by viewModel.isDarkTheme.collectAsStateWithLifecycle()
      val isAmoledTheme by viewModel.isAmoledTheme.collectAsStateWithLifecycle()
      val activeErrorReport by com.example.service.ErrorControlService.activeErrorReport.collectAsStateWithLifecycle()
      MyApplicationTheme(darkTheme = isDarkTheme, amoledTheme = isAmoledTheme) {
        var backPressedOnce by remember { mutableStateOf(false) }
        val context = LocalContext.current
        
        LaunchedEffect(backPressedOnce) {
            if (backPressedOnce) {
                delay(2000)
                backPressedOnce = false
            }
        }
        
        BackHandler(enabled = true) {
            if (backPressedOnce) {
                finish()
            } else {
                backPressedOnce = true
                Toast.makeText(context, "Presiona una vez más para salir", Toast.LENGTH_SHORT).show()
            }
        }

        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.colorScheme.background
        ) {
          MainWeatherScreen(viewModel = viewModel, initialPage = currentTargetTab.intValue)
        }

        val currentReport = activeErrorReport
        if (currentReport != null) {
          com.example.ui.components.ErrorReportModal(
            report = currentReport,
            onDismiss = { com.example.service.ErrorControlService.dismissCurrentError() }
          )
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleNotificationIntent(intent)
  }

  private fun handleNotificationIntent(intent: Intent?) {
    if (intent == null) return
    val targetTab = intent.getIntExtra("TARGET_TAB", 0)
    currentTargetTab.intValue = targetTab

    val cityName = intent.getStringExtra("TARGET_CITY_NAME")
    val lat = if (intent.hasExtra("TARGET_CITY_LAT")) intent.getDoubleExtra("TARGET_CITY_LAT", 0.0) else null
    val lon = if (intent.hasExtra("TARGET_CITY_LON")) intent.getDoubleExtra("TARGET_CITY_LON", 0.0) else null

    if (!cityName.isNullOrBlank()) {
      viewModel.selectCityByNameOrCoords(cityName, lat, lon)
    }
  }

  private fun createDailyNotificationChannel() {
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
      val notificationManager = getSystemService(android.content.Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
      val channel = android.app.NotificationChannel(
        com.example.service.DailyWeatherNotificationWorker.CHANNEL_ID,
        "Previsión Diaria del Clima",
        android.app.NotificationManager.IMPORTANCE_DEFAULT
      ).apply {
        description = "Resumen diario con temperatura actual y previsión más cercana"
        setShowBadge(true)
      }
      notificationManager.createNotificationChannel(channel)
    }
  }
}