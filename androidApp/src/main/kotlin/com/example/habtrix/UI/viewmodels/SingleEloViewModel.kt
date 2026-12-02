package com.example.habtrix.UI.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import com.example.habtrix.Data.Dataclasses.Habit
import com.example.habtrix.Data.Models.HabitModel
import kotlinx.coroutines.flow.StateFlow

class SingleEloViewModel(
    context: Context? = null,
    private val habitModel: HabitModel = HabitModel(context)
) : ViewModel() {

    val habits: StateFlow<List<Habit>> = habitModel.habits

    fun initContext(context: Context) {
        habitModel.initContext(context)
    }

    fun addHabit(name: String, tasks: List<String>, type: String) {
        habitModel.addHabit(name = name, tasks = tasks, type = type, elo = 0)
    }

    fun deleteHabit(habit: Habit) {
        habitModel.deleteHabit(habit)
    }
}
