package com.example.habitpulse.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// each habit belongs to one user
@Entity(
    tableName = "habits",
    indices = [Index(value = ["userId"])]
)
data class HabitEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val userId: Int,
    val name: String
)
