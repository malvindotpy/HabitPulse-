package com.example.habitpulse

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.example.habitpulse.data.DatabaseInstance
import com.example.habitpulse.data.HabitCompletion
import com.example.habitpulse.data.HabitEntity
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    RootApp()
                }
            }
        }
    }
}

// what the screens show for each habit, worked out from the completion history
data class HabitStatus(
    val habit: HabitEntity,
    val doneToday: Boolean,
    val streak: Int,
    val bestStreak: Int
)

@Composable
fun RootApp() {

    // null means nobody is logged in
    var loggedInUserId by remember { mutableStateOf<Int?>(null) }
    var showRegister by remember { mutableStateOf(false) }

    val userId = loggedInUserId

    if (userId != null) {
        HabitApp(userId = userId, onLogout = { loggedInUserId = null })
    } else if (showRegister) {
        RegisterScreen(onNavigateToLogin = { showRegister = false })
    } else {
        LoginScreen(
            onLoginSuccess = { id -> loggedInUserId = id },
            onNavigateToRegister = { showRegister = true }
        )
    }
}

@Composable
fun HabitApp(userId: Int, onLogout: () -> Unit) {

    val context = LocalContext.current
    val db = remember { DatabaseInstance.getDatabase(context) }
    val habitDao = db.habitDao()

    val coroutineScope = rememberCoroutineScope()

    var habits by remember { mutableStateOf(listOf<HabitStatus>()) }
    var weekCounts by remember { mutableStateOf(List(7) { 0 }) }
    var habitText by remember { mutableStateOf("") }
    var showDialog by remember { mutableStateOf(false) }
    var screen by remember { mutableStateOf("home") }

    // "done today" comes from today's date, so habits reset by themselves each day
    suspend fun loadData() {
        val today = DayUtils.today()
        val habitList = habitDao.getHabitsForUser(userId)
        val completions = habitDao.getCompletionsForUser(userId)

        val daysByHabit = completions.groupBy({ it.habitId }, { it.day })

        habits = habitList.map { habit ->
            val days = daysByHabit[habit.id].orEmpty().toSet()
            HabitStatus(
                habit = habit,
                doneToday = today in days,
                streak = DayUtils.currentStreak(days, today),
                bestStreak = DayUtils.longestStreak(days)
            )
        }

        // completions for each day Mon to Sun of this week
        val weekStart = DayUtils.startOfWeek(today)
        weekCounts = List(7) { i -> completions.count { it.day == weekStart + i } }
    }

    LaunchedEffect(userId) {
        loadData()
    }

    val completed = habits.count { it.doneToday }
    val totalHabits = habits.size
    val bestStreak = habits.maxOfOrNull { it.bestStreak } ?: 0

    val completionPercent = if (totalHabits > 0) {
        (completed * 100) / totalHabits
    } else {
        0
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "HabitPulse+",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )

            TextButton(onClick = onLogout) {
                Text("Logout")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row {
            AssistChip(
                onClick = { screen = "home" },
                label = { Text("Home") }
            )

            Spacer(modifier = Modifier.width(8.dp))

            AssistChip(
                onClick = { screen = "analytics" },
                label = { Text("Analytics") }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (screen == "home") {

            WeeklyProgressRow(weekCounts = weekCounts)

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {

                    Text("Today's Progress", style = MaterialTheme.typography.titleMedium)

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        "$completed / $totalHabits habits completed",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    if (habits.isNotEmpty()) {
                        LinearProgressIndicator(
                            progress = { completed.toFloat() / totalHabits.toFloat() },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    Text(
                        "🔥 Best streak: $bestStreak days",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            StatsDashboardRow(
                totalHabits = totalHabits,
                completedHabits = completed,
                bestStreak = bestStreak,
                completionPercent = completionPercent
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { showDialog = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("+ Add Habit", fontSize = 16.sp)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                "Your Habits",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (habits.isEmpty()) {
                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    "No habits yet. Tap '+ Add Habit' to get started.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            LazyColumn {
                itemsIndexed(habits) { _, item ->
                    val habit = item.habit
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {

                            Checkbox(
                                checked = item.doneToday,
                                onCheckedChange = { checked ->
                                    val today = DayUtils.today()

                                    // ticking saves today in the history, unticking removes it
                                    coroutineScope.launch {
                                        if (checked) {
                                            habitDao.insertCompletion(HabitCompletion(habit.id, today))
                                        } else {
                                            habitDao.deleteCompletion(habit.id, today)
                                        }
                                        loadData()
                                    }
                                }
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    habit.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = if (item.doneToday)
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                    else
                                        MaterialTheme.colorScheme.onSurface,
                                    textDecoration = if (item.doneToday)
                                        TextDecoration.LineThrough
                                    else null
                                )

                                Text(
                                    "🔥 ${item.streak} day streak",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            IconButton(onClick = {
                                coroutineScope.launch {
                                    habitDao.deleteHabitAndHistory(habit.id)
                                    loadData()
                                }
                            }) {
                                Text("✕", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

        } else {
            AnalyticsScreen(habits, weekCounts)
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                Button(onClick = {
                    if (habitText.isNotBlank()) {
                        coroutineScope.launch {
                            habitDao.insertHabit(
                                HabitEntity(
                                    userId = userId,
                                    name = habitText.trim()
                                )
                            )

                            loadData()
                            habitText = ""
                            showDialog = false
                        }
                    }
                }) {
                    Text("Add")
                }
            },
            dismissButton = {
                Button(onClick = { showDialog = false }) {
                    Text("Cancel")
                }
            },
            title = { Text("New Habit") },
            text = {
                TextField(
                    value = habitText,
                    onValueChange = { habitText = it },
                    placeholder = { Text("Enter habit name") }
                )
            }
        )
    }
}

// a day gets a tick if at least one habit was completed that day
@Composable
fun WeeklyProgressRow(weekCounts: List<Int>) {

    val weekDays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            Text(
                "Weekly Progress",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                weekDays.forEachIndexed { index, day ->

                    val isCompletedDay = weekCounts[index] > 0

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isCompletedDay) "✅" else "○",
                            fontSize = 22.sp
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = day,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StatsDashboardRow(
    totalHabits: Int,
    completedHabits: Int,
    bestStreak: Int,
    completionPercent: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("✅", fontSize = 22.sp)
                Text("$completedHabits/$totalHabits", fontWeight = FontWeight.Bold)
                Text("Done", fontSize = 12.sp)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🔥", fontSize = 22.sp)
                Text("$bestStreak", fontWeight = FontWeight.Bold)
                Text("Best Streak", fontSize = 12.sp)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("📊", fontSize = 22.sp)
                Text("$completionPercent%", fontWeight = FontWeight.Bold)
                Text("Progress", fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun AnalyticsScreen(habits: List<HabitStatus>, weekCounts: List<Int>) {

    val completed = habits.count { it.doneToday }
    val total = habits.size
    val missed = total - completed
    val bestStreak = habits.maxOfOrNull { it.bestStreak } ?: 0

    val completionPercent = if (total > 0) {
        (completed * 100) / total
    } else {
        0
    }

    val weekDays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    val weeklyProgress = weekCounts

    // scale bars to the busiest day so they never get taller than the chart
    val maxProgress = weeklyProgress.maxOrNull()?.takeIf { it > 0 } ?: 1

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {

        Text(
            "Analytics",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {

                Text(
                    "Weekly Progress Chart",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    weeklyProgress.forEachIndexed { index, progress ->

                        val barHeight = if (progress == 0) {
                            8.dp
                        } else {
                            (progress * 120 / maxProgress).dp
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Text(
                                text = progress.toString(),
                                fontSize = 12.sp
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .height(barHeight)
                                    .background(
                                        MaterialTheme.colorScheme.primary,
                                        RoundedCornerShape(8.dp)
                                    )
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = weekDays[index],
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {

            AnalyticsMiniCard(
                title = "Done",
                value = "$completed",
                icon = "✅",
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(8.dp))

            AnalyticsMiniCard(
                title = "Missed",
                value = "$missed",
                icon = "○",
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(8.dp))

            AnalyticsMiniCard(
                title = "Best",
                value = "$bestStreak",
                icon = "🔥",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {

                Text(
                    "Completion Rate",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    "$completionPercent%",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(8.dp))

                if (total > 0) {
                    LinearProgressIndicator(
                        progress = { completionPercent / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        "No habits completed yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            "Habit Streaks",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (habits.isEmpty()) {
            Text(
                "No habits to show yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        LazyColumn {
            itemsIndexed(habits) { _, item ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🔥", fontSize = 20.sp)

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            item.habit.name,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyLarge
                        )

                        Text(
                            "${item.streak} days",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AnalyticsMiniCard(
    title: String,
    value: String,
    icon: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(icon, fontSize = 20.sp)

            Text(
                value,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )

            Text(
                title,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}