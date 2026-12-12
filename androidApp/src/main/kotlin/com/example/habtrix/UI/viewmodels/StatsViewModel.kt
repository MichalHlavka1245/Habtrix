package com.example.habtrix.UI.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import com.example.habtrix.Data.Dataclasses.OverallUserStats
import com.example.habtrix.Data.Database.HabtrixDatabaseHelper
import com.example.habtrix.Data.Models.HabitModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class StatsViewModel(
    context: Context? = null,
    private val habitModel: HabitModel = HabitModel(context)
) : ViewModel() {

    private var dbHelper: HabtrixDatabaseHelper? = context?.applicationContext?.let { HabtrixDatabaseHelper(it) }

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
        if (dbHelper == null) {
            dbHelper = HabtrixDatabaseHelper(context.applicationContext)
        }
        loadStats()
    }

    fun loadStats() {
        dbHelper?.let { db ->
            _stats.value = db.getOverallStats()
        }
    }
}
