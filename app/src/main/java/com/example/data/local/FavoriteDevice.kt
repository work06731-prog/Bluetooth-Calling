package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_devices")
data class FavoriteDevice(
    @PrimaryKey val deviceAddress: String,
    val deviceName: String
)
