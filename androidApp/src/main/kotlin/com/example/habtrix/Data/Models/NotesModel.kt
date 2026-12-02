package com.example.habtrix.Data.Repositaries

import android.content.Context
import android.content.SharedPreferences
import com.example.habtrix.Data.Dataclasses.Note
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

class NotesRepository(context: Context? = null) {
    private var prefs: SharedPreferences? =
        context?.applicationContext?.getSharedPreferences("habtrix_notes_prefs", Context.MODE_PRIVATE)

    private val _notes = MutableStateFlow<List<Note>>(emptyList())
    val notes: StateFlow<List<Note>> = _notes.asStateFlow()

    init {
        prefs?.let { loadFromPrefs(it) } ?: run {
            _notes.value = listOf(

            )
        }
    }

    fun initContext(context: Context) {
        if (prefs == null) {
            val newPrefs = context.applicationContext.getSharedPreferences("habtrix_notes_prefs", Context.MODE_PRIVATE)
            prefs = newPrefs
            loadFromPrefs(newPrefs)
        }
    }

    private fun loadFromPrefs(sharedPreferences: SharedPreferences) {
        val jsonString = sharedPreferences.getString("notes_json", null)
        if (!jsonString.isNullOrEmpty()) {
            try {
                val jsonArray = JSONArray(jsonString)
                val loadedList = mutableListOf<Note>()
                for (i in 0 until jsonArray.length()) {
                    val jsonObj = jsonArray.getJSONObject(i)
                    loadedList.add(Note.fromJson(jsonObj))
                }
                _notes.value = loadedList
            } catch (e: Exception) {
                e.printStackTrace()
            }
        } else {
            val defaultNotes = listOf(
                Note(
                    title = "Môj prvý zápisok",
                    content = "Nezabudnúť splniť dnešné návyky v aplikácii Habtrix."
                )
            )
            _notes.value = defaultNotes
            saveNotesToPrefs(defaultNotes, sharedPreferences)
        }
    }

    private fun saveNotesToPrefs(
        notesList: List<Note>,
        sharedPreferences: SharedPreferences? = prefs
    ) {
        val targetPrefs = sharedPreferences ?: prefs ?: return
        try {
            val jsonArray = JSONArray()
            notesList.forEach { note ->
                jsonArray.put(note.toJson())
            }
            targetPrefs.edit().putString("notes_json", jsonArray.toString()).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun addNote(title: String, content: String) {
        val newNote = Note(title = title, content = content)
        val updated = listOf(newNote) + _notes.value
        _notes.value = updated
        saveNotesToPrefs(updated)
    }

    fun updateNote(id: String, newTitle: String, newContent: String) {
        val updated = _notes.value.map { note ->
            if (note.id == id) {
                note.copy(title = newTitle, content = newContent)
            } else {
                note
            }
        }
        _notes.value = updated
        saveNotesToPrefs(updated)
    }

    fun deleteNote(id: String) {
        val updated = _notes.value.filter { it.id != id }
        _notes.value = updated
        saveNotesToPrefs(updated)
    }
}
