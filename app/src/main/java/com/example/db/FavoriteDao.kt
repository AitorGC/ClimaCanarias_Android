package com.example.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorite_cities ORDER BY addedAt DESC")
    fun getAllFavorites(): Flow<List<FavoriteCity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(city: FavoriteCity)

    @Delete
    suspend fun deleteFavorite(city: FavoriteCity)

    @Query("DELETE FROM favorite_cities WHERE id = :id")
    suspend fun deleteFavoriteById(id: Int)

    @Query("DELETE FROM favorite_cities")
    suspend fun deleteAllFavorites()

    @Query("SELECT * FROM favorite_cities")
    suspend fun getFavoritesListSync(): List<FavoriteCity>

    @Query("SELECT COUNT(*) FROM favorite_cities")
    suspend fun getCount(): Int

    @Query("SELECT * FROM favorite_beaches ORDER BY addedAt DESC")
    fun getAllFavoriteBeaches(): Flow<List<FavoriteBeach>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavoriteBeach(beach: FavoriteBeach)

    @Delete
    suspend fun deleteFavoriteBeach(beach: FavoriteBeach)

    @Query("DELETE FROM favorite_beaches")
    suspend fun deleteAllFavoriteBeaches()

    @Query("SELECT * FROM favorite_beaches")
    suspend fun getFavoriteBeachesSync(): List<FavoriteBeach>

    @Query("SELECT * FROM favorite_stations ORDER BY addedAt DESC")
    fun getAllFavoriteStations(): Flow<List<FavoriteStation>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavoriteStation(station: FavoriteStation)

    @Delete
    suspend fun deleteFavoriteStation(station: FavoriteStation)

    @Query("DELETE FROM favorite_stations")
    suspend fun deleteAllFavoriteStations()

    @Query("SELECT * FROM favorite_stations")
    suspend fun getFavoriteStationsSync(): List<FavoriteStation>

    // Weather Cache operations
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveWeatherCache(weather: WeatherCacheEntity)

    @Query("SELECT * FROM weather_cache WHERE cityKey = :key LIMIT 1")
    suspend fun getWeatherCacheByKey(key: String): WeatherCacheEntity?

    @Query("SELECT * FROM weather_cache WHERE cityKey = :key LIMIT 1")
    fun observeWeatherCacheByKey(key: String): Flow<WeatherCacheEntity?>

    @Query("DELETE FROM weather_cache WHERE cityKey = :key")
    suspend fun deleteWeatherCacheByKey(key: String)

    @Query("DELETE FROM weather_cache")
    suspend fun clearAllWeatherCache()
}
