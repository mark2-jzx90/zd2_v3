package com.bignerdranch.android.zd2_v3.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HealthDao {
    @Query("SELECT * FROM health_records ORDER BY id DESC")
    fun getAll(): Flow<List<HealthRecord>>

    @Insert
    suspend fun insert(record: HealthRecord)

    @Delete
    suspend fun delete(record: HealthRecord)
}
