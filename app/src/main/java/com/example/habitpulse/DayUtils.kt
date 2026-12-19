package com.example.habitpulse

import java.util.TimeZone
import java.util.concurrent.TimeUnit

// java.time needs API 26 and the app supports API 24, so days are worked out by hand
object DayUtils {

    fun today(): Long {
        val now = System.currentTimeMillis()
        val offset = TimeZone.getDefault().getOffset(now)
        return TimeUnit.MILLISECONDS.toDays(now + offset)
    }

    // 0 = Monday ... 6 = Sunday (day 0, 1 Jan 1970, was a Thursday)
    fun dayOfWeekIndex(day: Long): Int = ((day + 3) % 7).toInt()

    fun startOfWeek(day: Long): Long = day - dayOfWeekIndex(day)

    // counts back from today, or from yesterday if today isn't done yet so the streak isn't lost mid day
    fun currentStreak(days: Set<Long>, today: Long): Int {
        var day = if (today in days) today else today - 1
        var streak = 0
        while (day in days) {
            streak++
            day--
        }
        return streak
    }

    fun longestStreak(days: Set<Long>): Int {
        var best = 0
        var run = 0
        var previous: Long? = null
        for (day in days.sorted()) {
            run = if (previous != null && day == previous + 1) run + 1 else 1
            if (run > best) best = run
            previous = day
        }
        return best
    }
}
