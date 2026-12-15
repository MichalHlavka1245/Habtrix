package com.example.habtrix.UI

import com.example.habtrix.Data.Dataclasses.habitTypeLabel
import android.content.Context
import android.widget.Toast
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.habtrix.R
import com.example.habtrix.UI.viewmodels.HabitConfirmItem
import com.example.habtrix.UI.viewmodels.ToDoTask
import com.example.habtrix.UI.viewmodels.ToDoViewModel
import com.example.habtrix.resources.Res
import com.example.habtrix.resources.bell
import com.example.habtrix.resources.chart_no_axes_combined
import com.example.habtrix.resources.check
import com.example.habtrix.resources.circle_check
import com.example.habtrix.resources.circle_user_round
import org.jetbrains.compose.resources.painterResource

@Composable
fun ToDoScreen(
    onMenuClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onNavigateToMain: () -> Unit = {},
    onNavigateToStats: () -> Unit = {},
    context: Context = LocalContext.current,
    viewModel: ToDoViewModel = remember(context) { ToDoViewModel(context) }
) {
    val tasks by viewModel.tasks.collectAsState()
    val habitConfirms by viewModel.habitConfirms.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadTasksAndHabits()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ThemeManager.screenBgColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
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

                Text(
                    text = stringResource(R.string.todo_title),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = ThemeManager.textColor
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    ThemeToggleButton()
                    IconButton(onClick = onNotificationClick) {
                        Icon(
                            painter = painterResource(Res.drawable.bell),
                            contentDescription = "Notifications",
                            tint = ThemeManager.iconColor,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }

            // Scrollable Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Section 1: Začiatočné úlohy
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = white,
                    border = BorderStroke(ThemeManager.outerCardBorderWidth, ThemeManager.outerCardBorderColor),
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
                                text = stringResource(R.string.todo_initial_tasks_section),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = black
                            )

                            // Potvrdiť button using check.xml
                            Button(
                                onClick = {
                                    val earnedElo = viewModel.confirmSelectedTasks()
                                    if (earnedElo > 0) {
                                        val toastMsg = context.resources.getString(R.string.todo_toast_earned, earnedElo)
                                        Toast.makeText(
                                            context,
                                            toastMsg,
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        val toastMsg = context.resources.getString(R.string.todo_toast_select_first)
                                        Toast.makeText(
                                            context,
                                            toastMsg,
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = white,
                                    contentColor = black
                                ),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, black)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(Res.drawable.check),
                                        contentDescription = "Potvrdiť",
                                        tint = black,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.todo_confirm_button),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = black
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (tasks.isEmpty()) {
                            Text(
                                text = stringResource(R.string.todo_tasks_completed),
                                fontSize = 15.sp,
                                color = gray_text,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                tasks.forEach { task ->
                                    TaskCard(
                                        task = task,
                                        onToggle = { viewModel.toggleTaskSelection(task.id) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Section 2: Potvrdenie návyku / závislosti
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = white,
                    border = BorderStroke(ThemeManager.outerCardBorderWidth, ThemeManager.outerCardBorderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.todo_habit_confirm_section),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = black
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        if (habitConfirms.isEmpty()) {
                            Text(
                                text = stringResource(R.string.todo_no_habits),
                                fontSize = 15.sp,
                                color = gray_text,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                habitConfirms.forEach { item ->
                                    HabitConfirmCard(
                                        item = item,
                                        onConfirm = {
                                            val earnedElo = viewModel.confirmHabitDaily(item.id)
                                            if (earnedElo > 0) {
                                                val toastMsg = context.getString(R.string.todo_toast_habit_confirmed, earnedElo)
                                                Toast.makeText(
                                                    context,
                                                    toastMsg,
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Navigation Bar
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp)
                    .height(68.dp),
                shape = RoundedCornerShape(24.dp),
                color = ThemeManager.bottomNavBgColor,
                border = BorderStroke(ThemeManager.bottomNavBorderWidth, ThemeManager.bottomNavBorderColor)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .border(3.dp, ThemeManager.iconColor, RectangleShape)
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.circle_check),
                            contentDescription = "ToDo",
                            tint = ThemeManager.iconColor,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    IconButton(onClick = onNavigateToStats) {
                        Icon(
                            painter = painterResource(Res.drawable.chart_no_axes_combined),
                            contentDescription = "Stats",
                            tint = ThemeManager.iconColor,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    IconButton(onClick = onNavigateToMain) {
                        Icon(
                            painter = painterResource(Res.drawable.circle_user_round),
                            contentDescription = "Main",
                            tint = ThemeManager.iconColor,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskCard(
    task: ToDoTask,
    onToggle: () -> Unit
) {
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(12.dp),
        color = if (task.isSelected) gray_gradient else white,
        border = BorderStroke(1.dp, black),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = task.isSelected,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = black,
                    checkmarkColor = white
                )
            )

            Spacer(modifier = Modifier.width(8.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = task.taskText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = black
                )
                Text(
                    text = "Habit: ${task.habitName}",
                    fontSize = 13.sp,
                    color = gray_text
                )
            }
        }
    }
}

@Composable
private fun HabitConfirmCard(
    item: HabitConfirmItem,
    onConfirm: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = gray_gradient,
        border = BorderStroke(1.dp, black),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = item.habitName,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = black
                )
                Text(
                    text = stringResource(R.string.single_elo_type, habitTypeLabel(item.type)),
                    fontSize = 13.sp,
                    color = gray_text
                )
            }

            Button(
                onClick = onConfirm,
                enabled = !item.isConfirmedToday,
                colors = ButtonDefaults.buttonColors(
                    containerColor = white,
                    contentColor = black,
                    disabledContainerColor = bottom_nav_bg,
                    disabledContentColor = gray_text
                ),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, black)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.check),
                        contentDescription = "Splnené",
                        tint = if (item.isConfirmedToday) gray_text else black,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (item.isConfirmedToday) stringResource(R.string.todo_btn_confirmed) else stringResource(R.string.todo_btn_confirm_today),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Preview
@Composable
fun ToDoScreenPreview() {
    ToDoScreen()
}
