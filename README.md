# HabitPulse

A native Android habit tracker built in Kotlin with Jetpack Compose and a local Room database. Users create an account, add daily habits, tick them off and track their streaks and completion rate on a dashboard.

Built as a module project for Mobile and Wearable Application Development at Birmingham City University (2025/26).

<!-- Add screenshots here once taken, for example:
<p float="left">
  <img src="screenshots/login.png" width="230" />
  <img src="screenshots/home.png" width="230" />
  <img src="screenshots/analytics.png" width="230" />
</p>
-->

## Features

* Register and log in, with passwords stored as salted PBKDF2 hashes, never as plain text
* Each account has its own habits
* Tick habits off each day; they reset automatically at midnight
* Current streak for each habit, worked out from the real completion history, plus your best ever streak
* Home dashboard with today's progress bar, completion percentage, stats cards and a Monday to Sunday tracker
* Analytics screen with completion rate, done vs missed totals, a streak list and a weekly bar chart built from real data

## Tech stack

* **Language:** Kotlin
* **UI:** Jetpack Compose with Material 3
* **Storage:** Room (SQLite)
* **Async:** Kotlin coroutines
* **Build:** Gradle (Kotlin DSL), min SDK 24, target SDK 36

## How it works

* **Room database** with three tables: `users`, `habits` (each linked to a user) and `habit_completions`, which stores one row for every day a habit is completed. DAOs handle all queries (Data Access Object pattern)
* **Derived stats:** "done today", streaks and the weekly chart are all calculated from `habit_completions`, so nothing can drift out of sync and habits reset each day without a background job
* **Password hashing** (`PasswordHasher.kt`) using PBKDF2 with a random 16 byte salt per user and a constant time comparison on login. Hashing runs on a background thread so the UI stays responsive
* **Singleton database instance** (`DatabaseInstance.kt`) using `@Volatile` and `synchronized`, so the whole app shares one thread safe connection
* **Reactive UI:** Compose state (`remember` and `mutableStateOf`) redraws the screen automatically whenever habit data changes (Observer pattern)
* **Non blocking database calls:** every DAO function is a `suspend` function run inside a coroutine, so the UI thread never waits on the database

## Project structure

```
app/src/main/java/com/example/habitpulse/
  MainActivity.kt        App entry, navigation, home and analytics screens
  LoginScreen.kt         Login form and validation
  RegisterScreen.kt      Account creation
  AppDatabase.kt         Room database definition
  DatabaseInstance.kt    Singleton database access
  User.kt, UserDao.kt    User table and queries
  PasswordHasher.kt      Salted password hashing
  Habitenity.kt          Habit table
  HabitCompletion.kt     Daily completion history table
  Habitdao.kt            Habit and history queries
  DayUtils.kt            Date, week and streak calculations
  ui/theme/              Colours, typography and theme
```

## Running it

1. Clone the repo and open the `HabitPulse2` folder in Android Studio
2. Let Gradle sync
3. Run on an emulator or device with Android 7.0 (API 24) or later

## Next steps

* Move database logic into ViewModels (MVVM) so the screens only handle the UI
* Add unit tests for `DayUtils` and the DAOs
* Refresh the home screen automatically if the app is left open past midnight
* Add reminders with WorkManager
