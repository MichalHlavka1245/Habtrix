package com.example.habtrix.Data.Dataclasses

data class HabitStats(
    val habitName: String,
    val type: String,
    val currentElo: Int,
    val eloGainWeek: Int,
    val eloGainMonth: Int,
    val dailyStreak: Int
)

data class OverallUserStats(
    val totalElo: Int,
    val eloGainWeek: Int,
    val eloGainMonth: Int,
    val dailyStreak: Int,
    val habitStatsList: List<HabitStats> = emptyList()
)
