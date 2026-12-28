package com.example.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        FavoriteCity::class,
        FavoriteBeach::class,
        FavoriteStation::class,
        WeatherCacheEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class FavoriteDatabase : RoomDatabase() {

    abstract fun favoriteDao(): FavoriteDao

    companion object {
        @Volatile
        private var INSTANCE: FavoriteDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `favorite_beaches` (" +
                    "`id` TEXT NOT NULL, " +
                    "`name` TEXT NOT NULL, " +
                    "`addedAt` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`id`))"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `favorite_stations` (" +
                    "`indicativo` TEXT NOT NULL, " +
                    "`name` TEXT NOT NULL, " +
                    "`addedAt` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`indicativo`))"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `weather_cache` (" +
                    "`cityKey` TEXT NOT NULL, " +
                    "`cityName` TEXT NOT NULL, " +
                    "`latitude` REAL NOT NULL, " +
                    "`longitude` REAL NOT NULL, " +
                    "`elevation` REAL, " +
                    "`temperatureCelsius` REAL NOT NULL, " +
                    "`humidity` REAL NOT NULL, " +
                    "`windSpeedKmh` REAL NOT NULL, " +
                    "`windDirectionDegrees` REAL NOT NULL, " +
                    "`conditionName` TEXT NOT NULL, " +
                    "`weatherCode` INTEGER NOT NULL, " +
                    "`uvIndex` REAL, " +
                    "`sunrise` TEXT, " +
                    "`sunset` TEXT, " +
                    "`airQualityJson` TEXT, " +
                    "`hourlyForecastJson` TEXT, " +
                    "`dailyForecastJson` TEXT, " +
                    "`lastUpdatedTimestamp` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`cityKey`))"
                )
            }
        }

        fun getDatabase(context: Context): FavoriteDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    FavoriteDatabase::class.java,
                    "climacanarias_database"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
