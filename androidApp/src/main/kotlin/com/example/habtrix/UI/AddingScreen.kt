package com.example.habtrix.UI

import com.example.habtrix.Data.Dataclasses.HabitType
import com.example.habtrix.Data.Dataclasses.label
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.habtrix.R
import com.example.habtrix.resources.Res
import com.example.habtrix.resources.back
import com.example.habtrix.resources.chevron_down
import org.jetbrains.compose.resources.painterResource

@Composable
fun AddingScreen(
    onMenuClick: () -> Unit = {},
    onBackClick: () -> Unit = {},
    onAddClick: (name: String, tasks: List<String>, type: String) -> Unit = { _, _, _ -> }
) {
    var name by remember { mutableStateOf("") }
    val tasks = remember { mutableStateListOf("", "", "", "", "") }
    var selectedType by remember { mutableStateOf<HabitType?>(null) }
    var typeMenuExpanded by remember { mutableStateOf(false) }


    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ThemeManager.screenBgColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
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

            Spacer(modifier = Modifier.height(8.dp))

            // Názov
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = white,
                modifier = Modifier
                    .width(280.dp)
                    .height(80.dp)
            ) {
                BasicTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 28.sp, color = black),
                    modifier = Modifier.fillMaxSize(),
                    decorationBox = { innerTextField ->
                        Box(
                            contentAlignment = Alignment.CenterStart,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp)
                        ) {
                            if (name.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.adding_title),
                                    fontSize = 28.sp,
                                    color = gray_text
                                )
                            }
                            innerTextField()
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Karta so začiatočnými úlohami
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(white, shape = RoundedCornerShape(20.dp))
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.adding_initial_tasks_label),
                    fontSize = 16.sp,
                    color = gray_text
                )

                Spacer(modifier = Modifier.height(14.dp))

                tasks.forEachIndexed { index, value ->
                    AddingTextField(
                        value = value,
                        onValueChange = { tasks[index] = it }
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Výber typu
                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .border(1.dp, ThemeManager.cardBorderColor, RoundedCornerShape(24.dp))
                            .clickable { typeMenuExpanded = true }
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedType?.label() ?: stringResource(R.string.adding_select_type),
                            fontSize = 18.sp,
                            color = if (selectedType == null) gray_text else black
                        )
                        Icon(
                            painter = painterResource(Res.drawable.chevron_down),
                            contentDescription = "Vybrať typ",
                            tint = black,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = typeMenuExpanded,
                        onDismissRequest = { typeMenuExpanded = false }
                    ) {
                        HabitType.entries.forEach { type ->
                            DropdownMenuItem(
                                text = { Text(type.label()) },
                                onClick = {
                                    selectedType = type
                                    typeMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        val type = selectedType
                        if (name.isNotBlank() && type != null) {
                            // ukladáme kľúč (ADDICTION/HABIT), nie preložený text
                            onAddClick(name.trim(), tasks.filter { it.isNotBlank() }, type.key)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = white,
                        contentColor = black
                    ),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, ThemeManager.cardBorderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                ) {
                    Text(
                        text = stringResource(R.string.adding_button),
                        fontSize = 28.sp,
                        color = black
                    )
                }
            }
        }
    }
}

@Composable
private fun AddingTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(fontSize = 18.sp, color = black),
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .border(1.dp, ThemeManager.cardBorderColor, RoundedCornerShape(24.dp)),
        decorationBox = { innerTextField ->
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                innerTextField()
            }
        }
    )
}

@Preview
@Composable
fun AddingScreenPreview() {
    AddingScreen()
}
