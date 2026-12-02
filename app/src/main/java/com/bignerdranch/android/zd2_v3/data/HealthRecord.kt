package com.bignerdranch.android.zd2_v3.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "health_records")
data class HealthRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val pulse: Int,
    val steps: Int,
    val sleep: String,
    val mood: String,
    val date: String
)
