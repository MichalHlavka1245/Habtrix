package com.example.habtrix.Data.Repositaries

import android.content.Context
import com.example.habtrix.Data.Dataclasses.Note
import com.example.habtrix.Data.Database.HabtrixDatabaseHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class NotesRepository(context: Context? = null) {
    private var dbHelper: HabtrixDatabaseHelper? = context?.applicationContext?.let { HabtrixDatabaseHelper(it) }

    private val _notes = MutableStateFlow<List<Note>>(emptyList())
    val notes: StateFlow<List<Note>> = _notes.asStateFlow()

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
        dbHelper?.let { db ->
            _notes.value = db.getAllNotes()
        }
    }

    fun addNote(title: String, content: String) {
        dbHelper?.let { db ->
            db.addNote(title, content)
            reloadFromDatabase()
        }
    }

    fun updateNote(id: String, newTitle: String, newContent: String) {
        dbHelper?.let { db ->
            db.updateNote(id, newTitle, newContent)
            reloadFromDatabase()
        }
    }

    fun deleteNote(id: String) {
        dbHelper?.let { db ->
            db.deleteNote(id)
            reloadFromDatabase()
        }
    }
}
