package com.example.habtrix.UI.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import com.example.habtrix.Data.Dataclasses.HabitStats
import com.example.habtrix.Data.Dataclasses.OverallUserStats
import com.example.habtrix.Data.Models.HabitModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class StatsViewModel(
    context: Context? = null,
    private val habitModel: HabitModel = HabitModel(context)
) : ViewModel() {

    private val _stats = MutableStateFlow(
        OverallUserStats(
            totalElo = 0,
            eloGainWeek = 0,
            eloGainMonth = 0,
            dailyStreak = 0,
            habitStatsList = emptyList()
        )
    )
    val stats: StateFlow<OverallUserStats> = _stats.asStateFlow()

    init {
        loadStats()
    }

    fun initContext(context: Context) {
        habitModel.initContext(context)
        loadStats()
    }

    fun loadStats() {
        val habits = habitModel.habits.value
        val totalElo = habits.sumOf { it.profileEloContribution }

        val habitStatsList = habits.map { habit ->
            val weekGain = if (habit.elo > 0) minOf(habit.elo, 350) else 0
            val monthGain = if (habit.elo > 0) minOf(habit.elo, 1200) else 0
            val streak = if (habit.elo > 0) maxOf(1, habit.elo / 100) else 0

            HabitStats(
                habitName = habit.name,
                type = habit.type,
                currentElo = habit.elo,
                eloGainWeek = weekGain,
                eloGainMonth = monthGain,
                dailyStreak = streak
            )
        }

        val overallWeekGain = habitStatsList.sumOf { it.eloGainWeek }
        val overallMonthGain = habitStatsList.sumOf { it.eloGainMonth }
        val overallStreak = habitStatsList.maxOfOrNull { it.dailyStreak } ?: 0

        _stats.value = OverallUserStats(
            totalElo = totalElo,
            eloGainWeek = overallWeekGain,
            eloGainMonth = overallMonthGain,
            dailyStreak = overallStreak,
            habitStatsList = habitStatsList
        )
    }
}
