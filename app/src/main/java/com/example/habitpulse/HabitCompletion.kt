package com.example.habitpulse.data

import androidx.room.Entity
import androidx.room.Index

// one row for every day a habit was completed
// day is the number of days since 1 Jan 1970 in local time (see DayUtils)
@Entity(
    tableName = "habit_completions",
    primaryKeys = ["habitId", "day"],
    indices = [Index(value = ["habitId"])]
)
data class HabitCompletion(
    val habitId: Int,
    val day: Long
)
