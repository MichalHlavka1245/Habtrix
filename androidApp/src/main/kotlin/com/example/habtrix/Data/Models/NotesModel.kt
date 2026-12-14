package com.example.habtrix.Data.Repositaries

import android.content.Context
import com.example.habtrix.Data.Dataclasses.Note
import com.example.habtrix.Data.Database.HabtrixDatabaseHelper
import com.example.habtrix.Data.Repositories.FirestoreSync
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class NotesRepository(context: Context? = null) {
    private var appContext: Context? = context?.applicationContext
    private var dbHelper: HabtrixDatabaseHelper? = appContext?.let { HabtrixDatabaseHelper(it) }

    private val _notes = MutableStateFlow<List<Note>>(emptyList())
    val notes: StateFlow<List<Note>> = _notes.asStateFlow()

    init {
        reloadFromDatabase()
    }

    fun initContext(context: Context) {
        appContext = context.applicationContext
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
            appContext?.let { FirestoreSync.pushNow(it) }
        }
    }

    fun updateNote(id: String, newTitle: String, newContent: String) {
        dbHelper?.let { db ->
            db.updateNote(id, newTitle, newContent)
            reloadFromDatabase()
            appContext?.let { FirestoreSync.pushNow(it) }
        }
    }

    fun deleteNote(id: String) {
        dbHelper?.let { db ->
            db.deleteNote(id)
            reloadFromDatabase()
        }
    }
}
