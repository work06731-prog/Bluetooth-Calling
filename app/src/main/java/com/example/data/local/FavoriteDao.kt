package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorite_devices")
    fun getAllFavorites(): Flow<List<FavoriteDevice>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(device: FavoriteDevice)

    @Delete
    suspend fun deleteFavorite(device: FavoriteDevice)
}
