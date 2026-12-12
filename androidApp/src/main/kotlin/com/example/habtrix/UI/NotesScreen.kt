package com.example.habtrix.UI

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.habtrix.Data.Dataclasses.Note
import com.example.habtrix.R
import com.example.habtrix.UI.viewmodels.NotesViewModel
import com.example.habtrix.resources.Res
import com.example.habtrix.resources.back
import com.example.habtrix.resources.pencil
import org.jetbrains.compose.resources.painterResource

@Composable
fun NotesScreen(
    onMenuClick: () -> Unit = {},
    onBackClick: () -> Unit = {},
    context: Context = LocalContext.current,
    viewModel: NotesViewModel = remember(context) { NotesViewModel(context) }
) {
    val notes by viewModel.notes.collectAsState()
    var editingNote by remember { mutableStateOf<Note?>(null) }
    var isAddingNote by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ThemeManager.screenBgColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onMenuClick,
                    shape = RectangleShape,
                    color = if (ThemeManager.isDarkMode) androidx.compose.ui.graphics.Color(0xFF2C2C2C) else white,
                    border = BorderStroke(1.dp, ThemeManager.cardBorderColor),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                    ) {
                        HamburgerIcon(
                            modifier = Modifier.size(24.dp, 18.dp),
                            color = ThemeManager.textColor
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.notes_screen_title),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = ThemeManager.textColor
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    ThemeToggleButton()
                    IconButton(onClick = onBackClick) {
                        Icon(
                            painter = painterResource(Res.drawable.back),
                            contentDescription = "Späť",
                            tint = ThemeManager.iconColor,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }

            // List of Notes
            if (notes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.notes_empty),
                        fontSize = 20.sp,
                        color = gray_text
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(notes, key = { it.id }) { note ->
                        NoteCard(
                            note = note,
                            onClick = { editingNote = note }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Add Note Button
            Button(
                onClick = { isAddingNote = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = white,
                    contentColor = black
                ),
                shape = RoundedCornerShape(20.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                border = BorderStroke(1.dp, ThemeManager.cardBorderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
            ) {
                Text(
                    text = stringResource(R.string.notes_add_button),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = black
                )
            }
        }
    }

    // Add Note Dialog
    if (isAddingNote) {
        NoteDialog(
            dialogTitle = stringResource(R.string.notes_dialog_new_title),
            initialTitle = "",
            initialContent = "",
            onDismiss = { isAddingNote = false },
            onSave = { title, content ->
                viewModel.addNote(title, content)
                isAddingNote = false
            }
        )
    }

    // Edit Note Dialog
    editingNote?.let { note ->
        NoteDialog(
            dialogTitle = stringResource(R.string.notes_dialog_edit_title),
            initialTitle = note.title,
            initialContent = note.content,
            onDismiss = { editingNote = null },
            onSave = { title, content ->
                viewModel.updateNote(note.id, title, content)
                editingNote = null
            },
            onDelete = {
                viewModel.deleteNote(note.id)
                editingNote = null
            }
        )
    }
}

@Composable
private fun NoteCard(
    note: Note,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = white,
        border = BorderStroke(1.5.dp, ThemeManager.cardBorderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = note.title.ifBlank { stringResource(R.string.notes_untitled) },
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = black,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    painter = painterResource(Res.drawable.pencil),
                    contentDescription = "Upraviť",
                    tint = black,
                    modifier = Modifier.size(20.dp)
                )
            }

            if (note.content.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = note.content,
                    fontSize = 16.sp,
                    color = gray_text,
                    maxLines = 3
                )
            }
        }
    }
}

@Composable
private fun NoteDialog(
    dialogTitle: String,
    initialTitle: String,
    initialContent: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var title by remember { mutableStateOf(initialTitle) }
    var content by remember { mutableStateOf(initialContent) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = white,
            border = BorderStroke(2.dp, ThemeManager.cardBorderColor),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = dialogTitle,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = black
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Title Input
                BasicTextField(
                    value = title,
                    onValueChange = { title = it },
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 18.sp, color = black),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .border(1.dp, ThemeManager.cardBorderColor, RoundedCornerShape(12.dp)),
                    decorationBox = { innerTextField ->
                        Box(
                            contentAlignment = Alignment.CenterStart,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp)
                        ) {
                            if (title.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.notes_dialog_title_placeholder),
                                    fontSize = 18.sp,
                                    color = gray_text
                                )
                            }
                            innerTextField()
                        }
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Content Input
                BasicTextField(
                    value = content,
                    onValueChange = { content = it },
                    textStyle = TextStyle(fontSize = 16.sp, color = black),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .border(1.dp, ThemeManager.cardBorderColor, RoundedCornerShape(12.dp)),
                    decorationBox = { innerTextField ->
                        Box(
                            contentAlignment = Alignment.TopStart,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp)
                        ) {
                            if (content.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.notes_dialog_content_placeholder),
                                    fontSize = 16.sp,
                                    color = gray_text
                                )
                            }
                            innerTextField()
                        }
                    }
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Dialog Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onDelete != null) {
                        TextButton(onClick = onDelete) {
                            Text(
                                text = stringResource(R.string.btn_delete),
                                color = red,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Row {
                        TextButton(onClick = onDismiss) {
                            Text(
                                text = stringResource(R.string.btn_cancel),
                                color = gray_text,
                                fontSize = 16.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (title.isNotBlank() || content.isNotBlank()) {
                                    onSave(title, content)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = white,
                                contentColor = black
                            ),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ThemeManager.cardBorderColor)
                        ) {
                            Text(
                                text = stringResource(R.string.btn_save),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = black
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
fun NotesScreenPreview() {
    NotesScreen()
}
