package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CallDao {
    @Query("SELECT * FROM call_records ORDER BY timestamp DESC")
    fun getAllCalls(): Flow<List<CallRecord>>

    @Insert
    suspend fun insertCall(record: CallRecord)
    
    @Query("DELETE FROM call_records")
    suspend fun clearHistory()
}
