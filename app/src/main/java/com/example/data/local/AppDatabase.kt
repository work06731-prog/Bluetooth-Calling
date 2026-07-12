package com.example.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [CallRecord::class, FavoriteDevice::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun callDao(): CallDao
    abstract fun favoriteDao(): FavoriteDao
}
