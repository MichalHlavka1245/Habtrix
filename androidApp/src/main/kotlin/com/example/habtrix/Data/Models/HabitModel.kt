package com.example.habtrix.Data.Models

import android.content.Context
import android.content.SharedPreferences
import com.example.habtrix.Data.Dataclasses.Habit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

class HabitModel(context: Context? = null) {
    private var prefs: SharedPreferences? =
        context?.applicationContext?.getSharedPreferences("habtrix_habits_prefs", Context.MODE_PRIVATE)

    private val _habits = MutableStateFlow<List<Habit>>(emptyList())
    val habits: StateFlow<List<Habit>> = _habits.asStateFlow()

    init {
        prefs?.let { loadFromPrefs(it) }
    }

    fun initContext(context: Context) {
        if (prefs == null) {
            val newPrefs = context.applicationContext.getSharedPreferences("habtrix_habits_prefs", Context.MODE_PRIVATE)
            prefs = newPrefs
            loadFromPrefs(newPrefs)
        }
    }

    private fun loadFromPrefs(sharedPreferences: SharedPreferences) {
        val jsonString = sharedPreferences.getString("habits_json", null)
        if (!jsonString.isNullOrEmpty()) {
            try {
                val jsonArray = JSONArray(jsonString)
                val loadedList = mutableListOf<Habit>()
                for (i in 0 until jsonArray.length()) {
                    val jsonObj = jsonArray.getJSONObject(i)
                    loadedList.add(Habit.fromJson(jsonObj))
                }
                _habits.value = loadedList
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun saveToPrefs(
        habitsList: List<Habit>,
        sharedPreferences: SharedPreferences? = prefs
    ) {
        val targetPrefs = sharedPreferences ?: prefs ?: return
        try {
            val jsonArray = JSONArray()
            habitsList.forEach { habit ->
                jsonArray.put(habit.toJson())
            }
            targetPrefs.edit().putString("habits_json", jsonArray.toString()).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun addHabit(
        name: String,
        tasks: List<String>,
        type: String,
        elo: Int = 0
    ) {
        val newHabit = Habit(
            name = name,
            optionalquest = tasks.getOrNull(0),
            optionalquest1 = tasks.getOrNull(1),
            optionalquest2 = tasks.getOrNull(2),
            optionalquest3 = tasks.getOrNull(3),
            optionalquest4 = tasks.getOrNull(4),
            type = type,
            elo = elo,
            profileEloContribution = elo
        )
        val updatedList = _habits.value + newHabit
        _habits.value = updatedList
        saveToPrefs(updatedList)
    }

    fun getCalculatedProfileEloPerHabit(baseDailyTotal: Int = 100): Int {
        val count = maxOf(_habits.value.size, 1)
        return maxOf(1, baseDailyTotal / count)
    }

    fun getCalculatedEloPerHabit(baseDailyTotal: Int = 100): Int {
        return getCalculatedProfileEloPerHabit(baseDailyTotal)
    }

    fun addEloToHabit(habitName: String, individualAmount: Int = 100) {
        val profileContributionAmount = getCalculatedProfileEloPerHabit(individualAmount)

        val updatedList = _habits.value.map { habit ->
            if (habit.name.equals(habitName, ignoreCase = true)) {
                habit.copy(
                    elo = habit.elo + individualAmount,
                    profileEloContribution = habit.profileEloContribution + profileContributionAmount
                )
            } else {
                habit
            }
        }
        _habits.value = updatedList
        saveToPrefs(updatedList)
    }

    fun deleteHabit(habit: Habit) {
        val updatedList = _habits.value.filter { it != habit }
        _habits.value = updatedList
        saveToPrefs(updatedList)
    }
}
