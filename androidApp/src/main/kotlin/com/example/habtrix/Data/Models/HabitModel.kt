package com.example.habtrix.Data.Models

import android.content.Context
import com.example.habtrix.Data.Dataclasses.Habit
import com.example.habtrix.Data.Database.HabtrixDatabaseHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class HabitModel(context: Context? = null) {
    private var dbHelper: HabtrixDatabaseHelper? = context?.applicationContext?.let { HabtrixDatabaseHelper(it) }

    private val _habits = MutableStateFlow<List<Habit>>(emptyList())
    val habits: StateFlow<List<Habit>> = _habits.asStateFlow()

    init {
        reloadFromDatabase()
    }

    fun initContext(context: Context) {
        if (dbHelper == null) {
            dbHelper = HabtrixDatabaseHelper(context.applicationContext)
            reloadFromDatabase()
        }
    }

    fun reloadFromDatabase() {
        dbHelper?.let {
            _habits.value = it.getAllHabits()
        }
    }

    fun addHabit(
        name: String,
        tasks: List<String>,
        type: String,
        elo: Int = 0
    ) {
        dbHelper?.let { db ->
            db.addHabit(name, tasks, type)
            reloadFromDatabase()
        }
    }

    fun getCalculatedProfileEloPerHabit(baseDailyTotal: Int = 100): Int {
        val count = maxOf(_habits.value.size, 1)
        return maxOf(1, baseDailyTotal / count)
    }

    fun getCalculatedEloPerHabit(baseDailyTotal: Int = 100): Int {
        return getCalculatedProfileEloPerHabit(baseDailyTotal)
    }
}
