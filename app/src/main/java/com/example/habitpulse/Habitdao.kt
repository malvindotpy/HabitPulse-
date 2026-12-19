package com.example.habitpulse.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

@Dao
abstract class HabitDao {

    @Query("SELECT * FROM habits WHERE userId = :userId")
    abstract suspend fun getHabitsForUser(userId: Int): List<HabitEntity>

    @Insert
    abstract suspend fun insertHabit(habit: HabitEntity)

    @Query("DELETE FROM habits WHERE id = :id")
    abstract suspend fun deleteHabit(id: Int)

    @Query("SELECT * FROM habit_completions WHERE habitId IN (SELECT id FROM habits WHERE userId = :userId)")
    abstract suspend fun getCompletionsForUser(userId: Int): List<HabitCompletion>

    // IGNORE so ticking the same habit twice on one day doesn't crash
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertCompletion(completion: HabitCompletion)

    @Query("DELETE FROM habit_completions WHERE habitId = :habitId AND day = :day")
    abstract suspend fun deleteCompletion(habitId: Int, day: Long)

    @Query("DELETE FROM habit_completions WHERE habitId = :habitId")
    abstract suspend fun deleteCompletionsForHabit(habitId: Int)

    // removes the habit and its history together
    @Transaction
    open suspend fun deleteHabitAndHistory(habitId: Int) {
        deleteCompletionsForHabit(habitId)
        deleteHabit(habitId)
    }
}
