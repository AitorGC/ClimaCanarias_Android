package com.example.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_stations")
data class FavoriteStation(
    @PrimaryKey val indicativo: String,
    val name: String,
    val addedAt: Long = System.currentTimeMillis()
)
