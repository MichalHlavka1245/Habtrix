package com.example.habtrix.UI.viewmodels

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import com.example.habtrix.Data.Models.HabitModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class ToDoTask(
    val id: String,
    val habitName: String,
    val taskText: String,
    val isSelected: Boolean = false
)

data class HabitConfirmItem(
    val id: String,
    val habitName: String,
    val type: String,
    val lastConfirmedTimestamp: Long = 0L,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0
) {
    val isConfirmedToday: Boolean
        get() {
            if (lastConfirmedTimestamp == 0L) return false
            val calendar = Calendar.getInstance()
            val now = calendar.timeInMillis

            calendar.set(Calendar.HOUR_OF_DAY, reminderHour)
            calendar.set(Calendar.MINUTE, reminderMinute)
            calendar.set(Calendar.SECOND, 0)
            calendar.set(Calendar.MILLISECOND, 0)

            if (calendar.timeInMillis > now) {
                calendar.add(Calendar.DAY_OF_YEAR, -1)
            }

            return lastConfirmedTimestamp >= calendar.timeInMillis
        }
}

class ToDoViewModel(
    context: Context? = null,
    private val habitModel: HabitModel = HabitModel(context)
) : ViewModel() {

    private var prefs: SharedPreferences? =
        context?.applicationContext?.getSharedPreferences("habtrix_todo_prefs", Context.MODE_PRIVATE)

    private var settingsPrefs: SharedPreferences? =
        context?.applicationContext?.getSharedPreferences("habtrix_settings_prefs", Context.MODE_PRIVATE)

    private val _tasks = MutableStateFlow<List<ToDoTask>>(emptyList())
    val tasks: StateFlow<List<ToDoTask>> = _tasks.asStateFlow()

    private val _habitConfirms = MutableStateFlow<List<HabitConfirmItem>>(emptyList())
    val habitConfirms: StateFlow<List<HabitConfirmItem>> = _habitConfirms.asStateFlow()

    init {
        loadTasksAndHabits()
    }

    fun initContext(context: Context) {
        habitModel.initContext(context)
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences("habtrix_todo_prefs", Context.MODE_PRIVATE)
        }
        if (settingsPrefs == null) {
            settingsPrefs = context.applicationContext.getSharedPreferences("habtrix_settings_prefs", Context.MODE_PRIVATE)
        }
        loadTasksAndHabits()
    }

    fun loadTasksAndHabits() {
        val completedTaskIds = getCompletedTaskIdsFromPrefs()
        val habitLastConfirmMap = getHabitLastConfirmMapFromPrefs()

        val hour = settingsPrefs?.getInt("reminder_hour", 20) ?: 20
        val minute = settingsPrefs?.getInt("reminder_minute", 0) ?: 0

        val habitsList = habitModel.habits.value
        val taskList = mutableListOf<ToDoTask>()
        val confirmList = mutableListOf<HabitConfirmItem>()

        if (habitsList.isEmpty()) {
            if (!completedTaskIds.contains("1")) taskList.add(ToDoTask("1", "Zdravie", "Vypiť 2l čistej vody"))
            if (!completedTaskIds.contains("2")) taskList.add(ToDoTask("2", "Cvičenie", "Ranný 10-minútový strečing"))
            if (!completedTaskIds.contains("3")) taskList.add(ToDoTask("3", "Mysel", "Meditácia 5 minút"))

            confirmList.add(
                HabitConfirmItem(
                    id = "c1",
                    habitName = "Ranné cvičenie",
                    type = "Návyk",
                    lastConfirmedTimestamp = habitLastConfirmMap["c1"] ?: 0L,
                    reminderHour = hour,
                    reminderMinute = minute
                )
            )
            confirmList.add(
                HabitConfirmItem(
                    id = "c2",
                    habitName = "Bez nezdravého jedla",
                    type = "Závislosť",
                    lastConfirmedTimestamp = habitLastConfirmMap["c2"] ?: 0L,
                    reminderHour = hour,
                    reminderMinute = minute
                )
            )
        } else {
            habitsList.forEachIndexed { index, habit ->
                val tasksForHabit = listOfNotNull(
                    habit.optionalquest,
                    habit.optionalquest1,
                    habit.optionalquest2,
                    habit.optionalquest3,
                    habit.optionalquest4
                ).filter { it.isNotBlank() }

                tasksForHabit.forEachIndexed { tIndex, quest ->
                    val taskId = "${habit.name}_$tIndex"
                    if (!completedTaskIds.contains(taskId)) {
                        taskList.add(
                            ToDoTask(
                                id = taskId,
                                habitName = habit.name,
                                taskText = quest
                            )
                        )
                    }
                }

                val habitConfirmId = "habit_$index"
                confirmList.add(
                    HabitConfirmItem(
                        id = habitConfirmId,
                        habitName = habit.name,
                        type = habit.type,
                        lastConfirmedTimestamp = habitLastConfirmMap[habitConfirmId] ?: 0L,
                        reminderHour = hour,
                        reminderMinute = minute
                    )
                )
            }
        }

        _tasks.value = taskList
        _habitConfirms.value = confirmList
    }

    fun toggleTaskSelection(id: String) {
        _tasks.value = _tasks.value.map { task ->
            if (task.id == id) task.copy(isSelected = !task.isSelected) else task
        }
    }

    fun confirmSelectedTasks(): Int {
        val selected = _tasks.value.filter { it.isSelected }
        if (selected.isEmpty()) return 0

        val eloPerTask = habitModel.getCalculatedEloPerHabit(100)
        val totalEarned = selected.size * eloPerTask
        val completedIds = selected.map { it.id }.toSet()

        saveCompletedTaskIdsToPrefs(completedIds)

        selected.forEach { task ->
            habitModel.addEloToHabit(task.habitName, 100)
        }

        _tasks.value = _tasks.value.filter { !it.isSelected }
        return totalEarned
    }

    fun confirmHabitDaily(id: String): Int {
        var earnedElo = 0
        val currentTime = System.currentTimeMillis()

        _habitConfirms.value = _habitConfirms.value.map { item ->
            if (item.id == id && !item.isConfirmedToday) {
                earnedElo = habitModel.getCalculatedEloPerHabit(100)
                habitModel.addEloToHabit(item.habitName, 100)
                saveHabitConfirmTimestampToPrefs(id, currentTime)
                item.copy(lastConfirmedTimestamp = currentTime)
            } else {
                item
            }
        }
        return earnedElo
    }

    private fun getCompletedTaskIdsFromPrefs(): Set<String> {
        val targetPrefs = prefs ?: return emptySet()
        val jsonString = targetPrefs.getString("completed_tasks_json", "[]") ?: "[]"
        val set = mutableSetOf<String>()
        try {
            val jsonArray = JSONArray(jsonString)
            for (i in 0 until jsonArray.length()) {
                set.add(jsonArray.getString(i))
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return set
    }

    private fun saveCompletedTaskIdsToPrefs(newCompletedIds: Set<String>) {
        val targetPrefs = prefs ?: return
        val currentSet = getCompletedTaskIdsFromPrefs().toMutableSet()
        currentSet.addAll(newCompletedIds)

        val jsonArray = JSONArray()
        currentSet.forEach { jsonArray.put(it) }

        targetPrefs.edit().putString("completed_tasks_json", jsonArray.toString()).apply()
    }

    private fun getHabitLastConfirmMapFromPrefs(): Map<String, Long> {
        val targetPrefs = prefs ?: return emptyMap()
        val jsonString = targetPrefs.getString("habit_confirms_json", "{}") ?: "{}"
        val map = mutableMapOf<String, Long>()
        try {
            val jsonObj = JSONObject(jsonString)
            jsonObj.keys().forEach { key ->
                map[key] = jsonObj.optLong(key, 0L)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return map
    }

    private fun saveHabitConfirmTimestampToPrefs(id: String, timestamp: Long) {
        val targetPrefs = prefs ?: return
        val currentMap = getHabitLastConfirmMapFromPrefs().toMutableMap()
        currentMap[id] = timestamp

        val jsonObj = JSONObject()
        currentMap.forEach { (key, value) ->
            jsonObj.put(key, value)
        }

        targetPrefs.edit().putString("habit_confirms_json", jsonObj.toString()).apply()
    }
}
