package com.example.habtrix.UI.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import com.example.habtrix.Data.Database.HabtrixDatabaseHelper
import com.example.habtrix.Data.Models.HabitModel
import com.example.habtrix.Data.Repositories.FirestoreSync
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ToDoTask(
    val id: String,
    val habitId: String,
    val habitName: String,
    val taskText: String,
    val isCompleted: Boolean = false,
    val isSelected: Boolean = false
)

data class HabitConfirmItem(
    val id: String,
    val habitName: String,
    val type: String,
    val isConfirmedToday: Boolean = false
)

class ToDoViewModel(
    context: Context? = null,
    private val habitModel: HabitModel = HabitModel(context)
) : ViewModel() {

    private var appContext: Context? = context?.applicationContext
    private var dbHelper: HabtrixDatabaseHelper? = appContext?.let { HabtrixDatabaseHelper(it) }

    private val _tasks = MutableStateFlow<List<ToDoTask>>(emptyList())
    val tasks: StateFlow<List<ToDoTask>> = _tasks.asStateFlow()

    private val _habitConfirms = MutableStateFlow<List<HabitConfirmItem>>(emptyList())
    val habitConfirms: StateFlow<List<HabitConfirmItem>> = _habitConfirms.asStateFlow()

    init {
        loadTasksAndHabits()
    }

    fun initContext(context: Context) {
        appContext = context.applicationContext
        habitModel.initContext(context)
        if (dbHelper == null) {
            dbHelper = HabtrixDatabaseHelper(context.applicationContext)
        }
        loadTasksAndHabits()
    }

    fun loadTasksAndHabits() {
        dbHelper?.let { db ->
            _tasks.value = db.getUncompletedToDoTasks()
            _habitConfirms.value = db.getHabitConfirmItems()
        }
    }

    fun toggleTaskSelection(id: String) {
        dbHelper?.let { db ->
            db.toggleTaskSelection(id)
            _tasks.value = db.getUncompletedToDoTasks()
        }
    }

    fun confirmSelectedTasks(): Int {
        var earned = 0
        dbHelper?.let { db ->
            earned = db.confirmSelectedTasks()
            _tasks.value = db.getUncompletedToDoTasks()
            habitModel.reloadFromDatabase()
            appContext?.let { FirestoreSync.pushNow(it) }
        }
        return earned
    }

    fun confirmHabitDaily(id: String): Int {
        var earned = 0
        dbHelper?.let { db ->
            earned = db.confirmHabitDaily(id)
            _habitConfirms.value = db.getHabitConfirmItems()
            habitModel.reloadFromDatabase()
            appContext?.let { FirestoreSync.pushNow(it) }
        }
        return earned
    }
}
