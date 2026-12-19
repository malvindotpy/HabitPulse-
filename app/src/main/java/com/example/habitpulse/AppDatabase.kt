package com.example.habitpulse.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [User::class, HabitEntity::class, HabitCompletion::class], version = 3)
abstract class AppDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun habitDao(): HabitDao
}