package com.example.habtrix.UI.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import com.example.habtrix.Data.Dataclasses.Note
import com.example.habtrix.Data.Repositaries.NotesRepository
import kotlinx.coroutines.flow.StateFlow

class NotesViewModel(
    context: Context? = null,
    private val repository: NotesRepository = NotesRepository(context)
) : ViewModel() {

    val notes: StateFlow<List<Note>> = repository.notes

    fun initContext(context: Context) {
        repository.initContext(context)
    }

    fun addNote(title: String, content: String) {
        if (title.isNotBlank() || content.isNotBlank()) {
            repository.addNote(title.trim(), content.trim())
        }
    }

    fun updateNote(id: String, title: String, content: String) {
        if (title.isNotBlank() || content.isNotBlank()) {
            repository.updateNote(id, title.trim(), content.trim())
        }
    }

    fun deleteNote(id: String) {
        repository.deleteNote(id)
    }
}
