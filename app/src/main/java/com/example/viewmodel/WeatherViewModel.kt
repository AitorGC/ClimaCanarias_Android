package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit
import com.example.data.*
import com.example.data.InfoPlayasFlag
import com.example.db.FavoriteCity
import com.example.db.FavoriteBeach
import com.example.db.FavoriteStation
import com.example.repository.BeachRepository
import com.example.repository.CloudSyncManager
import com.example.repository.TideMapRepository
import com.example.repository.WeatherRepository
import com.example.repository.WindMapRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource

sealed interface WeatherUiState {
    object Loading : WeatherUiState
    data class Success(val data: WeatherDomainData) : WeatherUiState
    data class Error(val errorMessage: String, val fallbackData: WeatherDomainData? = null) : WeatherUiState
}

sealed interface MarineUiState {
    object Idle : MarineUiState
    object Loading : MarineUiState
    data class Success(
        val data: MarineWeatherDto, 
        val tides: List<TideInfo>,
        val sunrise: String?,
        val sunset: String?,
        val liveFlag: InfoPlayasFlag? = null,
        val liveBeach: InfoPlayasBeach? = null,
        val weatherData: WeatherDomainData? = null
    ) : MarineUiState
    data class Error(val message: String) : MarineUiState
}

sealed interface AemetStationsUiState {
    object Idle : AemetStationsUiState
    object Loading : AemetStationsUiState
    data class Success(val stations: List<AemetStationDomainData>) : AemetStationsUiState
    data class Error(val message: String) : AemetStationsUiState
}

sealed interface WarningsUiState {
    object Idle : WarningsUiState
    object Loading : WarningsUiState
    data class Success(val warnings: List<AemetWarningDomainData>) : WarningsUiState
    data class Error(val message: String) : WarningsUiState
}

class WeatherViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = WeatherRepository(application)
    private val windMapRepository = WindMapRepository()
    private val tideMapRepository = TideMapRepository(repository)
    private val beachRepository = BeachRepository(BeachDatabase.getDatabase(application, viewModelScope).beachDao())
    val cloudSync = CloudSyncManager(application)
    val settingsManager = com.example.repository.SettingsManager(application)
    val gobCanEmergencyRepository = com.example.repository.GobCanEmergencyRepository(application)
    val extremeAlertSettings: StateFlow<com.example.data.ExtremeAlertSettings> = settingsManager.extremeSettings
    val dailyNotificationSettings: StateFlow<com.example.repository.DailyWeatherNotificationSettings> = settingsManager.dailySettings

    // UI state flows
    val favorites: StateFlow<List<FavoriteCity>> = repository.allFavorites
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val favoriteBeaches: StateFlow<List<FavoriteBeach>> = repository.allFavoriteBeaches
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val favoriteStations: StateFlow<List<FavoriteStation>> = repository.allFavoriteStations
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _selectedCity = MutableStateFlow<FavoriteCity?>(null)
    val selectedCity: StateFlow<FavoriteCity?> = _selectedCity.asStateFlow()

    private val _actualLocation = MutableStateFlow<FavoriteCity?>(null)
    val actualLocation: StateFlow<FavoriteCity?> = _actualLocation.asStateFlow()

    private val _weatherUiState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val weatherUiState: StateFlow<WeatherUiState> = _weatherUiState.asStateFlow()

    // Beach flows
    val beaches: StateFlow<List<BeachPartial>> = beachRepository.getPartialBeaches()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _selectedBeach = MutableStateFlow<BeachEntity?>(null)
    val selectedBeach: StateFlow<BeachEntity?> = _selectedBeach.asStateFlow()

    private val _marineUiState = MutableStateFlow<MarineUiState>(MarineUiState.Idle)
    val marineUiState: StateFlow<MarineUiState> = _marineUiState.asStateFlow()

    // Interactive Wind & Tides Maps UI states (lazy-loaded on subtab open)
    private val _windMapState = MutableStateFlow<WindMapUiState>(WindMapUiState.Idle)
    val windMapState: StateFlow<WindMapUiState> = _windMapState.asStateFlow()

    private val _tideMapState = MutableStateFlow<TideMapUiState>(TideMapUiState.Idle)
    val tideMapState: StateFlow<TideMapUiState> = _tideMapState.asStateFlow()

    private val _isCelsius = MutableStateFlow(true)
    val isCelsius: StateFlow<Boolean> = _isCelsius.asStateFlow()

    
    // SharedPreferences for island warning preferences
    private val sharedPrefs = application.getSharedPreferences("clima_canarias_prefs", Context.MODE_PRIVATE)

    private val _isDarkTheme = MutableStateFlow(sharedPrefs.getBoolean("dark_theme", false))
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    private val _isAmoledTheme = MutableStateFlow(sharedPrefs.getBoolean("amoled_theme", false))
    val isAmoledTheme: StateFlow<Boolean> = _isAmoledTheme.asStateFlow()

    // Regional alerts simulated from AEMET
    private val _aemetAlert = MutableStateFlow<String?>(null)
    val aemetAlert: StateFlow<String?> = _aemetAlert.asStateFlow()

    // AEMET Stations UI state
    private val _aemetStationsUiState = MutableStateFlow<AemetStationsUiState>(AemetStationsUiState.Idle)
    val aemetStationsUiState: StateFlow<AemetStationsUiState> = _aemetStationsUiState.asStateFlow()

    // AEMET Warnings UI state
    private val _warningsUiState = MutableStateFlow<WarningsUiState>(WarningsUiState.Idle)
    val warningsUiState: StateFlow<WarningsUiState> = _warningsUiState.asStateFlow()

    // Gobierno de Canarias (1-1-2) Emergencias UI state
    private val _gobCanAlertsState = MutableStateFlow<GobCanAlertsUiState>(GobCanAlertsUiState.Idle)
    val gobCanAlertsState: StateFlow<GobCanAlertsUiState> = _gobCanAlertsState.asStateFlow()

    // Alerta activa de mayor severidad del Gobierno de Canarias para banner superior
    val activeGobCanAlert: StateFlow<GobCanEmergencyDeclaration?> = _gobCanAlertsState.map { state ->
        if (state is GobCanAlertsUiState.Success) {
            state.declarations.firstOrNull { it.isActive && !it.isSupersededOrFinalized && (it.level == GobCanEmergencyLevel.ALERTA_MAXIMA || it.level == GobCanEmergencyLevel.ALERTA || it.level == GobCanEmergencyLevel.EMERGENCIA) }
        } else null
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _selectedIslands = MutableStateFlow<Set<String>>(
        sharedPrefs.getStringSet("selected_islands", emptySet()) ?: emptySet()
    )
    val selectedIslands: StateFlow<Set<String>> = _selectedIslands.asStateFlow()

    private val _selectedZones = MutableStateFlow<Set<String>>(
        run {
            val savedZones = sharedPrefs.getStringSet("selected_zones", null)
            if (savedZones != null) {
                savedZones
            } else {
                val savedIslands = sharedPrefs.getStringSet("selected_islands", emptySet()) ?: emptySet()
                savedIslands.flatMap { com.example.util.AemetZoneDetector.ISLAND_TO_ZONES[it] ?: listOf(it) }.toSet()
            }
        }
    )
    val selectedZones: StateFlow<Set<String>> = _selectedZones.asStateFlow()

    private val _isAutoDarkMode = MutableStateFlow(sharedPrefs.getBoolean("auto_dark_mode", false))
    val isAutoDarkMode: StateFlow<Boolean> = _isAutoDarkMode.asStateFlow()

    fun toggleIslandSelection(island: String) {
        toggleIslandWithAllZones(island)
    }

    fun toggleZoneSelection(zoneName: String, island: String) {
        val currentZones = _selectedZones.value.toMutableSet()
        if (currentZones.contains(zoneName)) {
            currentZones.remove(zoneName)
        } else {
            currentZones.add(zoneName)
        }
        sharedPrefs.edit().putStringSet("selected_zones", currentZones).apply()
        _selectedZones.value = currentZones

        val islandZones = com.example.util.AemetZoneDetector.ISLAND_TO_ZONES[island] ?: listOf(zoneName)
        val hasAnyZone = islandZones.any { currentZones.contains(it) }
        val currentIslands = _selectedIslands.value.toMutableSet()
        if (hasAnyZone) {
            currentIslands.add(island)
        } else {
            currentIslands.remove(island)
        }
        sharedPrefs.edit().putStringSet("selected_islands", currentIslands).apply()
        _selectedIslands.value = currentIslands

        if (currentZones.isNotEmpty()) {
            scheduleBackgroundAlertsCheck()
            triggerImmediateAemetCheck()
        }
    }

    fun toggleIslandWithAllZones(island: String) {
        val islandZones = com.example.util.AemetZoneDetector.ISLAND_TO_ZONES[island] ?: listOf(island)
        val currentZones = _selectedZones.value.toMutableSet()
        val allSelected = islandZones.all { currentZones.contains(it) }

        if (allSelected) {
            currentZones.removeAll(islandZones.toSet())
        } else {
            currentZones.addAll(islandZones)
        }
        sharedPrefs.edit().putStringSet("selected_zones", currentZones).apply()
        _selectedZones.value = currentZones

        val currentIslands = _selectedIslands.value.toMutableSet()
        if (allSelected) {
            currentIslands.remove(island)
        } else {
            currentIslands.add(island)
        }
        sharedPrefs.edit().putStringSet("selected_islands", currentIslands).apply()
        _selectedIslands.value = currentIslands

        if (currentZones.isNotEmpty()) {
            scheduleBackgroundAlertsCheck()
            triggerImmediateAemetCheck()
        }
    }

    fun setSelectedIslands(islands: Set<String>) {
        val zones = islands.flatMap { com.example.util.AemetZoneDetector.ISLAND_TO_ZONES[it] ?: listOf(it) }.toSet()
        setSelectedZonesAndIslands(zones, islands)
    }

    fun setSelectedZonesAndIslands(zones: Set<String>, islands: Set<String>) {
        sharedPrefs.edit().putStringSet("selected_zones", zones).apply()
        _selectedZones.value = zones
        sharedPrefs.edit().putStringSet("selected_islands", islands).apply()
        _selectedIslands.value = islands
        Log.d("WeatherViewModel", "Set preferred islands: $islands and zones: $zones")
        if (zones.isNotEmpty() || islands.isNotEmpty()) {
            scheduleBackgroundAlertsCheck()
            triggerImmediateAemetCheck()
        }
    }

    private fun updateThemeForAutoMode() {
        if (_isAutoDarkMode.value) {
            val state = _weatherUiState.value
            if (state is WeatherUiState.Success) {
                val data = state.data
                val sunrise = data.sunrise ?: "07:00"
                val sunset = data.sunset ?: "20:00"
                
                val sdf = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                val nowStr = sdf.format(java.util.Date())
                
                // Compare times lexicographically since format is HH:mm (24h)
                val isNight = nowStr < sunrise || nowStr > sunset
                if (_isDarkTheme.value != isNight) {
                    _isDarkTheme.value = isNight
                }
            } else {
                // Fallback: 20:00 to 07:00 is night
                val sdf = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                val nowStr = sdf.format(java.util.Date())
                val isNight = nowStr < "07:00" || nowStr > "20:00"
                if (_isDarkTheme.value != isNight) {
                    _isDarkTheme.value = isNight
                }
            }
        }
    }

    init {
        ApiStatsTracker.init(application)
        CanaryPostalDatabase.initialize(application)
        // Initialize Room DB with predefined canary cities
        viewModelScope.launch {
            repository.initializePredefinedCitiesIfEmpty()
            
            // Listen to favorites list and set initial selection
            favorites.filter { it.isNotEmpty() }.first().let { list ->
                if (_selectedCity.value == null) {
                    val lastSelectedCityName = sharedPrefs.getString("last_selected_city", null)
                    val defaultCity = if (lastSelectedCityName != null) {
                        list.find { it.name == lastSelectedCityName } ?: list.first()
                    } else {
                        list.find { it.name.contains("Las Palmas") } ?: list.first()
                    }
                    selectCity(defaultCity)
                }
            }
        }
        viewModelScope.launch {
            _weatherUiState.collect {
                updateThemeForAutoMode()
            }
        }
        scheduleBackgroundAlertsCheck()
        restoreScheduledNotifications()
        loadWarnings()
    }

    private fun restoreScheduledNotifications() {
        viewModelScope.launch {
            try {
                // 1. Programar AemetWarningWorker cada 2 horas para las islas seleccionadas
                com.example.service.AemetWarningWorker.schedule(getApplication())

                // 2. Programar DailyWeatherNotificationWorker para la hora configurada (sin reiniciar delay si ya coincide)
                val dailySettings = settingsManager.dailySettings.value
                if (dailySettings.enabled) {
                    com.example.service.DailyWeatherNotificationWorker.schedule(getApplication(), dailySettings, forceUpdate = false)
                }

                // 3. Programar AllergyNotificationWorker si hay alergenos o polvo sahariano suscrito
                val allergySettings = settingsManager.settings.value
                val hasAnyAllergen = allergySettings.allergyGrass || allergySettings.allergyOlive ||
                        allergySettings.allergyMugwort || allergySettings.allergyAlder ||
                        allergySettings.allergyBirch || allergySettings.allergyRagweed ||
                        allergySettings.sensitiveToDust
                if (hasAnyAllergen) {
                    com.example.service.AllergyNotificationWorker.schedule(getApplication())
                }

                // 4. Programar ExtremeWeatherWorker si esta activo
                val extremeSettings = settingsManager.extremeSettings.value
                if (extremeSettings.enabled) {
                    com.example.service.ExtremeWeatherWorker.schedule(getApplication())
                }
            } catch (e: Exception) {
                android.util.Log.e("WeatherViewModel", "Error restoring notifications in init", e)
            }
        }
    }

        fun triggerImmediateAemetCheck() {
        try {
            val workRequest = androidx.work.OneTimeWorkRequestBuilder<com.example.service.AemetWarningWorker>()
                .setConstraints(
                    androidx.work.Constraints.Builder()
                        .setRequiredNetworkType(androidx.work.NetworkType.CONNECTED)
                        .build()
                )
                .build()
            androidx.work.WorkManager.getInstance(getApplication()).enqueue(workRequest)
            Log.d("WeatherViewModel", "Triggered immediate background check for AEMET warnings")
        } catch (e: Exception) {
            Log.e("WeatherViewModel", "Failed to trigger immediate AEMET check", e)
        }
    }

    fun scheduleBackgroundAlertsCheck() {
        try {
            val workManager = WorkManager.getInstance(getApplication())
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            
            val workRequest = PeriodicWorkRequestBuilder<com.example.service.AemetWarningWorker>(2, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
                
            workManager.enqueueUniquePeriodicWork(
                "AemetAlertsCheck",
                ExistingPeriodicWorkPolicy.KEEP,
                workRequest
            )

            // Programar worker de condiciones meteorológicas extremas para municipios favoritos
            if (extremeAlertSettings.value.enabled) {
                com.example.service.ExtremeWeatherWorker.schedule(getApplication())
            }

            // Programar notificación diaria si está habilitada (idempotente)
            if (dailyNotificationSettings.value.enabled) {
                com.example.service.DailyWeatherNotificationWorker.schedule(getApplication(), dailyNotificationSettings.value, forceUpdate = false)
            }
            // Programar comprobación periódica de alérgenos si el usuario tiene suscripciones activas
            val allergySettings = settingsManager.settings.value
            val hasAnyAllergen = allergySettings.allergyGrass || allergySettings.allergyOlive ||
                    allergySettings.allergyMugwort || allergySettings.allergyAlder ||
                    allergySettings.allergyBirch || allergySettings.allergyRagweed ||
                    allergySettings.sensitiveToDust
            if (hasAnyAllergen) {
                com.example.service.AllergyNotificationWorker.schedule(getApplication())
            }
        } catch (e: Exception) {
            Log.e("WeatherViewModel", "Failed to schedule background alerts check", e)
        }
    }

    fun updateExtremeAlertSettings(settings: com.example.data.ExtremeAlertSettings) {
        settingsManager.saveExtremeSettings(settings)
        if (settings.enabled) {
            com.example.service.ExtremeWeatherWorker.schedule(getApplication())
        } else {
            com.example.service.ExtremeWeatherWorker.cancel(getApplication())
        }
    }

    fun updateDailyNotificationSettings(settings: com.example.repository.DailyWeatherNotificationSettings) {
        settingsManager.saveDailySettings(settings)
        if (settings.enabled) {
            com.example.service.DailyWeatherNotificationWorker.clearDailySentDeduplication(getApplication())
            com.example.service.DailyWeatherNotificationWorker.schedule(getApplication(), settings, forceUpdate = true)
        } else {
            com.example.service.DailyWeatherNotificationWorker.cancel(getApplication())
        }
    }

    fun selectCityByNameOrCoords(cityName: String?, lat: Double?, lon: Double?) {
        if (cityName.isNullOrBlank()) return
        viewModelScope.launch {
            val currentFavs = favorites.value
            val match = currentFavs.firstOrNull { it.name.equals(cityName, ignoreCase = true) }
                ?: if (lat != null && lon != null) {
                    currentFavs.firstOrNull { Math.abs(it.latitude - lat) < 0.05 && Math.abs(it.longitude - lon) < 0.05 }
                } else null

            if (match != null) {
                selectCity(match)
            } else if (lat != null && lon != null) {
                val tempCity = com.example.db.FavoriteCity(name = cityName, latitude = lat, longitude = lon)
                selectCity(tempCity)
            }
        }
    }

    fun sendTestExtremeNotification(context: Context) {
        val currentCity = _selectedCity.value
        val name = currentCity?.name ?: "Santa Cruz de Tenerife"
        val lat = currentCity?.latitude ?: 28.4636
        val lon = currentCity?.longitude ?: -16.2518
        com.example.service.ExtremeWeatherWorker.sendTestNotification(context, name, lat, lon)
    }

    fun sendTestDailyNotification(context: Context) {
        viewModelScope.launch {
            try {
                val currentCity = _selectedCity.value ?: favorites.value.firstOrNull() ?: com.example.db.FavoriteCity(
                    name = "Las Palmas de GC",
                    latitude = 28.1235,
                    longitude = -15.4362
                )
                val weather = repository.fetchWeather(currentCity.name, currentCity.latitude, currentCity.longitude)
                com.example.service.DailyWeatherNotificationWorker.postDailyWeatherNotification(
                    context = context,
                    cityName = currentCity.name,
                    weather = weather,
                    notificationId = com.example.service.DailyWeatherNotificationWorker.NOTIFICATION_ID,
                    requestCode = 2002
                )
            } catch (e: Exception) {
                android.util.Log.e("WeatherViewModel", "Error sending test daily notification", e)
            }
        }
    }

    fun clearSelectedBeach() {
        _selectedBeach.value = null
        _marineUiState.value = MarineUiState.Idle
    }

    fun selectBeachId(id: String) {
        viewModelScope.launch {
            try {
                val beachEntity = beachRepository.getBeachDetailsById(id)
                com.example.service.ErrorControlService.recordBreadcrumb("USER", "Playa seleccionada: ${beachEntity.nombre}")
                _selectedBeach.value = beachEntity
                fetchMarineWeatherForBeach(beachEntity)
            } catch (e: Exception) {
                Log.w("WeatherVM", "Could not load beach $id", e)
            }
        }
    }

    fun loadWindMap(forceRefresh: Boolean = false) {
        if (!forceRefresh && _windMapState.value is WindMapUiState.Loading) return
        viewModelScope.launch {
            if (_windMapState.value !is WindMapUiState.Success || forceRefresh) {
                _windMapState.value = WindMapUiState.Loading
            }
            com.example.service.ErrorControlService.recordBreadcrumb("API", "Cargando mapa de viento Canarias")
            val result = windMapRepository.fetchWindMapData(forceRefresh)
            _windMapState.value = result.fold(
                onSuccess = { WindMapUiState.Success(it) },
                onFailure = { WindMapUiState.Error(it.message ?: "No se pudieron obtener los datos de viento") }
            )
        }
    }

    fun loadTideMap(forceRefresh: Boolean = false) {
        if (!forceRefresh && _tideMapState.value is TideMapUiState.Loading) return
        viewModelScope.launch {
            if (_tideMapState.value !is TideMapUiState.Success || forceRefresh) {
                _tideMapState.value = TideMapUiState.Loading
            }
            com.example.service.ErrorControlService.recordBreadcrumb("API", "Cargando mapa de mareas Canarias")
            val result = tideMapRepository.fetchTideMapData(forceRefresh)
            _tideMapState.value = result.fold(
                onSuccess = { TideMapUiState.Success(it) },
                onFailure = { TideMapUiState.Error(it.message ?: "No se pudieron obtener los datos de mareas") }
            )
        }
    }
    
    suspend fun fetchWeatherForBeach(lat: Double, lng: Double): WeatherDomainData? {
        return try {
            repository.fetchWeather("Playa", lat, lng)
        } catch (e: Exception) {
            null
        }
    }

    fun fetchMarineWeatherForBeach(beach: BeachEntity): kotlinx.coroutines.Job {
        return viewModelScope.launch {
            com.example.service.ErrorControlService.recordBreadcrumb("API", "Cargando datos marítimos: ${beach.nombre}")
            _marineUiState.value = MarineUiState.Loading
            try {
                val (data, tides) = repository.fetchMarineWeather(beach.lat, beach.lng)
                val weatherData = fetchWeatherForBeach(beach.lat, beach.lng)
                
                // Try to extract sunrise/sunset from the main weather state if it's already there
                val currentMainData = (_weatherUiState.value as? WeatherUiState.Success)?.data
                val sunrise = weatherData?.sunrise ?: currentMainData?.sunrise ?: "07:07"
                val sunset = weatherData?.sunset ?: currentMainData?.sunset ?: "20:50"

                var liveFlag: InfoPlayasFlag? = null
                var liveBeach: InfoPlayasBeach? = null
                try {
                    val beachResponse = com.example.data.WeatherApiClient.api.getInfoPlayasBeaches()
                    val beachData = beachResponse.data.firstOrNull { it.name?.contains(beach.nombre, ignoreCase = true) == true }
                    if (beachData != null) {
                        liveBeach = beachData
                        val flagResponse = com.example.data.WeatherApiClient.api.getInfoPlayasFlags()
                        liveFlag = flagResponse.data.find { it.beachLocationId == beachData.id }
                    }
                } catch (e: Exception) {
                    Log.e("WeatherVM", "Failed to fetch live flags", e)
                }
                
                if (data != null) {
                    _marineUiState.value = MarineUiState.Success(data, tides, sunrise, sunset, liveFlag, liveBeach, weatherData)
                } else {
                    _marineUiState.value = MarineUiState.Error("No se pudieron obtener los datos marítimos")
                }
            } catch (e: Exception) {
                Log.e("WeatherVM", "Marine Error", e)
                com.example.service.ErrorControlService.reportCriticalError("Datos Marítimos (${beach.nombre})", e)
                _marineUiState.value = MarineUiState.Error("Error: ${e.message}")
            }
        }
    }

    fun selectCity(city: FavoriteCity) {
        _selectedCity.value = city
        sharedPrefs.edit().putString("last_selected_city", city.name).apply()
        com.example.service.ErrorControlService.recordBreadcrumb("USER", "Localidad seleccionada: ${city.name}")
        com.example.service.ErrorControlService.updateActiveContext("Localidad: ${city.name} (Tema oscuro=${_isDarkTheme.value})")
        fetchWeatherForCity(city)
    }

    fun fetchWeatherForCity(city: FavoriteCity): kotlinx.coroutines.Job {
        return viewModelScope.launch {
            com.example.service.ErrorControlService.recordBreadcrumb("API", "Cargando previsión: ${city.name}")
            _weatherUiState.value = WeatherUiState.Loading
            _aemetAlert.value = null
            try {
                val data = repository.fetchWeather(city.name, city.latitude, city.longitude)
                _weatherUiState.value = WeatherUiState.Success(data)
                com.example.widget.WidgetDataUpdater.saveWeatherSummary(getApplication(), data)
                evaluateAemetAlerts(data)
            } catch (e: Exception) {
                Log.e("WeatherVM", "Weather fetch error", e)
                com.example.service.ErrorControlService.reportCriticalError("Previsión Principal (${city.name})", e)
                _weatherUiState.value = WeatherUiState.Error("Error: ${e.message}")
            }
        }
    }

    fun refreshData() {
        viewModelScope.launch {
            _isRefreshing.value = true
            val job1 = _selectedCity.value?.let { fetchWeatherForCity(it) }
            val job2 = _selectedBeach.value?.let { fetchMarineWeatherForBeach(it) }
            
            job1?.join()
            job2?.join()
            
            // Give PullToRefresh time to register the state change to dismiss smoothly
            kotlinx.coroutines.delay(500)
            
            _isRefreshing.value = false
        }
    }

    fun fetchCurrentLocation(context: Context) {
        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            
            fusedLocationClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, CancellationTokenSource().token)
                .addOnSuccessListener { location ->
                    if (location != null) {
                        viewModelScope.launch {
                            val city = FavoriteCity(
                                id = -1,
                                name = "Ubicación Actual",
                                latitude = location.latitude,
                                longitude = location.longitude
                            )
                            _actualLocation.value = city
                            selectCity(city)
                        }
                    }
                }
        }
    }

    fun removeActualLocation() {
        _actualLocation.value = null
        val defaultCity = favorites.value.firstOrNull()
        if (defaultCity != null) {
            selectCity(defaultCity)
        }
    }

    companion object {
        const val CANARY_MIN_LAT = 27.6000
        const val CANARY_MAX_LAT = 29.4500
        const val CANARY_MIN_LON = -18.2000
        const val CANARY_MAX_LON = -13.3000
    }

    private fun isWithinCanaryBounds(lat: Double, lon: Double): Boolean {
        return lat in CANARY_MIN_LAT..CANARY_MAX_LAT && lon in CANARY_MIN_LON..CANARY_MAX_LON
    }

    private fun parseDirectCoordinates(input: String): Pair<Double, Double>? {
        val clean = input.trim().replace(",", " ").replace(";", " ")
        val parts = clean.split("\\s+".toRegex()).filter { it.isNotBlank() }
        if (parts.size == 2) {
            val lat = parts[0].toDoubleOrNull()
            val lon = parts[1].toDoubleOrNull()
            if (lat != null && lon != null) {
                return Pair(lat, lon)
            }
        }
        return null
    }

    fun searchAndAddLocation(query: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            try {
                val trimmed = query.trim()
                if (trimmed.isEmpty()) {
                    onResult("Escriba una localidad o código postal de Canarias")
                    return@launch
                }

                // 1. Verificación de coordenadas directas ingresadas por el usuario
                val directCoords = parseDirectCoordinates(trimmed)
                if (directCoords != null) {
                    val (lat, lon) = directCoords
                    if (!isWithinCanaryBounds(lat, lon)) {
                        onResult("Coordenadas fuera de Canarias (27.60 a 29.45 N, -18.20 a -13.30 W)")
                        return@launch
                    }
                    val formattedName = "Canarias (${String.format(java.util.Locale.US, "%.2f, %.2f", lat, lon)})"
                    addCustomFavorite(formattedName, lat, lon)
                    onResult(null)
                    return@launch
                }

                // 2. Verificación en base de datos local de Códigos Postales y Localidades de Canarias (codigos-postales.csv)
                val localMatches = CanaryPostalDatabase.search(trimmed, limit = 30)
                if (trimmed.all { it.isDigit() }) {
                    if (localMatches.isNotEmpty()) {
                        if (localMatches.size == 1) {
                            val loc = localMatches.first()
                            addCustomFavorite(loc.localidad, loc.latitude, loc.longitude)
                            onResult(null)
                            return@launch
                        } else {
                            onResult("El C.P. $trimmed tiene ${localMatches.size} localidades. Seleccione una de la lista de sugerencias.")
                            return@launch
                        }
                    }
                    if (!trimmed.startsWith("35") && !trimmed.startsWith("38")) {
                        onResult("Solo se permiten códigos postales de Canarias (35xxx Las Palmas o 38xxx S/C de Tenerife)")
                        return@launch
                    }
                } else if (localMatches.isNotEmpty()) {
                    val exactMatch = localMatches.firstOrNull { it.localidad.equals(trimmed, ignoreCase = true) }
                    if (exactMatch != null) {
                        addCustomFavorite(exactMatch.localidad, exactMatch.latitude, exactMatch.longitude)
                        onResult(null)
                        return@launch
                    }
                }

                // 3. Consulta a Open-Meteo Geocoding con restricción y conteo de candidatos
                val encoded = java.net.URLEncoder.encode(trimmed, "UTF-8")
                val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=25&language=es&format=json&bbox=27.6000,-18.2000,29.4500,-13.3000"
                val response = com.example.data.WeatherApiClient.api.searchLocation(url)
                val candidates = response.results ?: emptyList()

                // 4. Doble filtro de seguridad estricto para Islas Canarias
                val canaryCandidates = candidates.filter { item ->
                    val inBbox = isWithinCanaryBounds(item.latitude, item.longitude)
                    if (!inBbox) return@filter false

                    val hasCanaryPostcode = item.postcodes?.any { it.startsWith("35") || it.startsWith("38") } == true
                    val isCanaryAdmin = item.admin1?.contains("Canarias", ignoreCase = true) == true ||
                            item.admin2?.contains("Palmas", ignoreCase = true) == true ||
                            item.admin2?.contains("Tenerife", ignoreCase = true) == true
                    val isCanaryTz = item.timezone.equals("Atlantic/Canary", ignoreCase = true)

                    hasCanaryPostcode || isCanaryAdmin || isCanaryTz
                }

                val bestMatch = canaryCandidates.firstOrNull()
                if (bestMatch != null) {
                    addCustomFavorite(bestMatch.name, bestMatch.latitude, bestMatch.longitude)
                    onResult(null)
                } else {
                    if (candidates.isNotEmpty()) {
                        onResult("Solo se permiten localidades de las Islas Canarias")
                    } else {
                        onResult("Ubicación no encontrada en las Islas Canarias")
                    }
                }
            } catch (e: Exception) {
                Log.e("WeatherViewModel", "Error buscando ubicación", e)
                if (e is retrofit2.HttpException && e.code() == 404) {
                    onResult("Ubicación no encontrada en las Islas Canarias")
                } else {
                    onResult("Error al conectar con el servicio de búsqueda")
                }
            }
        }
    }

    fun addCustomFavorite(name: String, latitude: Double, longitude: Double) {
        viewModelScope.launch {
            if (isWithinCanaryBounds(latitude, longitude)) {
                repository.addFavorite(name, latitude, longitude)
                val newCity = FavoriteCity(name = name, latitude = latitude, longitude = longitude)
                selectCity(newCity)
            } else {
                Log.w("WeatherViewModel", "Ubicación rechazada por estar fuera de Canarias: $name ($latitude, $longitude)")
            }
        }
    }

    fun removeFavorite(city: FavoriteCity) {
        viewModelScope.launch {
            repository.removeFavorite(city)
            if (_selectedCity.value == city) {
                favorites.value.firstOrNull { it != city }?.let { selectCity(it) }
            }
        }
    }

    fun addFavoriteBeach(id: String, name: String) {
        viewModelScope.launch {
            repository.addFavoriteBeach(id, name)
        }
    }

    fun removeFavoriteBeach(beach: FavoriteBeach) {
        viewModelScope.launch {
            repository.removeFavoriteBeach(beach)
        }
    }

    fun addFavoriteStation(indicativo: String, name: String) {
        viewModelScope.launch {
            repository.addFavoriteStation(indicativo, name)
        }
    }

    fun removeFavoriteStation(station: FavoriteStation) {
        viewModelScope.launch {
            repository.removeFavoriteStation(station)
        }
    }

    fun restorePredefinedCities() {
        viewModelScope.launch {
            repository.restorePredefinedCities()
        }
    }

    fun toggleTemperatureUnit() {
        _isCelsius.value = !_isCelsius.value
        cloudSync.updateTemperatureUnitPref(_isCelsius.value)
    }

    fun toggleAutoDarkMode() {
        _isAutoDarkMode.value = !_isAutoDarkMode.value
        sharedPrefs.edit().putBoolean("auto_dark_mode", _isAutoDarkMode.value).apply()
        updateThemeForAutoMode()
    }

    fun toggleAmoledTheme() {
        val newState = !_isAmoledTheme.value
        _isAmoledTheme.value = newState
        sharedPrefs.edit().putBoolean("amoled_theme", newState).apply()
        
        // Si el usuario activa el modo AMOLED desde los ajustes y no tiene el modo automático activo,
        // forzamos el modo oscuro para que el cambio a fondos 100% negros sea visible inmediatamente.
        if (newState && !_isDarkTheme.value && !_isAutoDarkMode.value) {
            _isDarkTheme.value = true
            sharedPrefs.edit().putBoolean("dark_theme", true).apply()
        }
    }

    fun toggleTheme() {
        _isDarkTheme.value = !_isDarkTheme.value
        sharedPrefs.edit().putBoolean("dark_theme", _isDarkTheme.value).apply()
    }

    fun triggerSaveToCloud() {
        cloudSync.saveToCloud(
            favorites.value,
            favoriteBeaches.value,
            favoriteStations.value,
            _isDarkTheme.value,
            _isCelsius.value
        )
    }

    fun triggerRestoreFromCloud() {
        cloudSync.restoreFromCloud { cities, beaches, stations, isDarkMode, isCelsius ->
            viewModelScope.launch {
                repository.replaceFavorites(cities)
                repository.replaceFavoriteBeaches(beaches)
                repository.replaceFavoriteStations(stations)
                _isDarkTheme.value = isDarkMode
                _isCelsius.value = isCelsius
            }
        }
    }

    fun triggerSync() {
        val user = cloudSync.userProfile.value ?: return
        viewModelScope.launch {
            val count = repository.getCount()
            if (count == 0) {
                triggerRestoreFromCloud()
            } else {
                cloudSync.restoreFromCloud { remoteCities, remoteBeaches, remoteStations, cloudIsDarkMode, cloudIsCelsius ->
                    viewModelScope.launch {
                        val currentCities = favorites.value
                        val mergedList = (currentCities + remoteCities).distinctBy { it.name }
                        repository.replaceFavorites(mergedList)
                        
                        val currentBeaches = favoriteBeaches.value
                        val mergedBeaches = (currentBeaches + remoteBeaches).distinctBy { it.id }
                        repository.replaceFavoriteBeaches(mergedBeaches)

                        val currentStations = favoriteStations.value
                        val mergedStations = (currentStations + remoteStations).distinctBy { it.indicativo }
                        repository.replaceFavoriteStations(mergedStations)

                        _isDarkTheme.value = cloudIsDarkMode
                        _isCelsius.value = cloudIsCelsius
                        cloudSync.saveToCloud(mergedList, mergedBeaches, mergedStations, cloudIsDarkMode, cloudIsCelsius)
                    }
                }
            }
        }
    }
    fun loadWarnings() {
        viewModelScope.launch {
            com.example.service.ErrorControlService.recordBreadcrumb("API", "Consultando avisos AEMET")
            _warningsUiState.value = WarningsUiState.Loading
            try {
                val apiKey = com.example.security.AemetCredentialManager.getAemetApiKey()
                val warningsList = repository.fetchAemetWarnings(apiKey)
                _warningsUiState.value = WarningsUiState.Success(warningsList)
            } catch (e: Exception) {
                com.example.service.ErrorControlService.reportCriticalError("Avisos AEMET", e)
                _warningsUiState.value = WarningsUiState.Error("Error: ${e.message}")
            }
        }
        loadGobCanAlerts()
    }

    fun loadGobCanAlerts(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            com.example.service.ErrorControlService.recordBreadcrumb("API", "Consultando emergencias GobCan 1-1-2")
            _gobCanAlertsState.value = GobCanAlertsUiState.Loading
            try {
                val declarations = gobCanEmergencyRepository.getEmergencyDeclarations(forceRefresh)
                val sdf = java.text.SimpleDateFormat("HH:mm 'h'", java.util.Locale("es", "ES"))
                val lastUpdated = sdf.format(java.util.Date())
                _gobCanAlertsState.value = GobCanAlertsUiState.Success(declarations, lastUpdated)
            } catch (e: Exception) {
                com.example.service.ErrorControlService.reportCriticalError("Emergencias GobCan 1-1-2", e)
                _gobCanAlertsState.value = GobCanAlertsUiState.Error("Error al consultar emergencias del Gobierno de Canarias: ${e.message}")
            }
        }
    }

    fun loadAemetStations() {
        viewModelScope.launch {
            com.example.service.ErrorControlService.recordBreadcrumb("API", "Consultando estaciones AEMET")
            _aemetStationsUiState.value = AemetStationsUiState.Loading
            try {
                val apiKey = com.example.security.AemetCredentialManager.getAemetApiKey()
                val list = repository.fetchAemetStations(apiKey)
                _aemetStationsUiState.value = AemetStationsUiState.Success(list)
            } catch (e: Exception) {
                com.example.service.ErrorControlService.reportCriticalError("Estaciones AEMET", e)
                _aemetStationsUiState.value = AemetStationsUiState.Error("Error: ${e.message}")
            }
        }
    }

    fun loadAemetStationObservation(stationIndicativo: String) {
        viewModelScope.launch {
            val currentState = _aemetStationsUiState.value
            val targetStation = if (currentState is AemetStationsUiState.Success) {
                currentState.stations.find { it.indicativo == stationIndicativo }
            } else null

            // Mark station as loading observation
            if (currentState is AemetStationsUiState.Success) {
                _aemetStationsUiState.value = AemetStationsUiState.Success(
                    currentState.stations.map {
                        if (it.indicativo == stationIndicativo) it.copy(isLoadingObservation = true, observationError = null) else it
                    }
                )
            }

            try {
                val apiKey = com.example.security.AemetCredentialManager.getAemetApiKey()
                val obs = repository.fetchAemetStationObservation(
                    apiKey = apiKey,
                    indicativo = stationIndicativo,
                    stationLat = targetStation?.latitud ?: 0.0,
                    stationLon = targetStation?.longitud ?: 0.0
                )
                val refreshedState = _aemetStationsUiState.value
                if (refreshedState is AemetStationsUiState.Success && obs != null) {
                    val updatedList = refreshedState.stations.map {
                        if (it.indicativo == stationIndicativo) {
                            it.copy(
                                isLoadingObservation = false,
                                temperatura = obs.ta?.toString()?.toDoubleOrNull(),
                                humedad = obs.hr?.toString()?.toDoubleOrNull(),
                                vientoVelocidad = obs.vv?.toString()?.toDoubleOrNull(),
                                vientoDireccion = obs.dv?.toString()?.toDoubleOrNull(),
                                presion = obs.pres?.toString()?.toDoubleOrNull(),
                                precipitacion = obs.prec?.toString()?.toDoubleOrNull(),
                                racha = obs.vmax?.toString()?.toDoubleOrNull(),
                                fechaObservacion = obs.fint,
                                observationError = null
                            )
                        } else it
                    }
                    _aemetStationsUiState.value = AemetStationsUiState.Success(updatedList)
                } else if (refreshedState is AemetStationsUiState.Success) {
                    val updatedList = refreshedState.stations.map {
                        if (it.indicativo == stationIndicativo) {
                            it.copy(
                                isLoadingObservation = false,
                                observationError = "No hay datos de telemetría recientes disponibles."
                            )
                        } else it
                    }
                    _aemetStationsUiState.value = AemetStationsUiState.Success(updatedList)
                }
            } catch (e: Exception) {
                val refreshedState = _aemetStationsUiState.value
                if (refreshedState is AemetStationsUiState.Success) {
                    val updatedList = refreshedState.stations.map {
                        if (it.indicativo == stationIndicativo) {
                            it.copy(
                                isLoadingObservation = false,
                                observationError = "Error al obtener telemetría: ${e.message}"
                            )
                        } else it
                    }
                    _aemetStationsUiState.value = AemetStationsUiState.Success(updatedList)
                }
            }
        }
    }

    val apiStatsSummary: StateFlow<GlobalApiSummary> = ApiStatsTracker.statsFlow

    fun resetApiStats() {
        ApiStatsTracker.resetAllStats()
    }

    private fun evaluateAemetAlerts(data: WeatherDomainData) {
        if (data.temperatureCelsius > 34.0) {
            _aemetAlert.value = "ALERTA ROJA: Temperaturas excepcionalmente altas detectadas. Extreme las precauciones."
        } else if (data.temperatureCelsius > 30.0) {
            _aemetAlert.value = "AVISO AMARILLO: Temperaturas altas. Manténgase hidratado."
        } else if (data.windSpeedKmh > 70.0) {
            _aemetAlert.value = "AVISO NARANJA: Rachas de viento muy fuertes. Peligro en zonas expuestas."
        } else {
            _aemetAlert.value = null
        }
    }

    private fun isWarningActive(warning: AemetWarningDomainData): Boolean {
        return com.example.util.CanaryIslandDetector.isWarningActive(warning)
    }
}
