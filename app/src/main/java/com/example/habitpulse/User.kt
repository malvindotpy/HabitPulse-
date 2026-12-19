package com.example.habitpulse.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// password is never stored, only a salted hash of it
@Entity(
    tableName = "users",
    indices = [Index(value = ["username"], unique = true)]
)
data class User(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val username: String,
    val passwordHash: String,
    val salt: String
)
