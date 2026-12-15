package com.example.habtrix.UI

import com.example.habtrix.Data.Dataclasses.habitTypeLabel
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource as androidPainterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.habtrix.Data.Dataclasses.Habit
import com.example.habtrix.R
import com.example.habtrix.UI.viewmodels.SingleEloViewModel
import com.example.habtrix.resources.Res
import com.example.habtrix.resources.bell
import com.example.habtrix.resources.chart_no_axes_combined
import com.example.habtrix.resources.circle_check
import com.example.habtrix.resources.circle_user_round
import org.jetbrains.compose.resources.painterResource

@Composable
fun SingleEloScreen(
    onMenuClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onPlusClick: () -> Unit = {},
    onNavigateToToDo: () -> Unit = {},
    onNavigateToStats: () -> Unit = {},
    onNavigateToMain: () -> Unit = {},
    onAddClick: (name: String, tasks: List<String>, type: String) -> Unit = { _, _, _ -> },
    context: Context = LocalContext.current,
    viewModel: SingleEloViewModel = remember(context) { SingleEloViewModel(context) }
) {
    var showAddingScreen by remember { mutableStateOf(false) }
    val habits by viewModel.habits.collectAsState()

    if (showAddingScreen) {
        AddingScreen(
            onMenuClick = onMenuClick,
            onBackClick = { showAddingScreen = false },
            onAddClick = { name, tasks, type ->
                viewModel.addHabit(name, tasks, type)
                onAddClick(name, tasks, type)
                showAddingScreen = false
            }
        )
    } else {
        SingleEloContent(
            habits = habits,
            onMenuClick = onMenuClick,
            onNotificationClick = onNotificationClick,
            onPlusClick = {
                onPlusClick()
                showAddingScreen = true
            },
            onNavigateToToDo = onNavigateToToDo,
            onNavigateToStats = onNavigateToStats,
            onNavigateToMain = onNavigateToMain
        )
    }
}

@Composable
private fun SingleEloContent(
    habits: List<Habit>,
    onMenuClick: () -> Unit,
    onNotificationClick: () -> Unit,
    onPlusClick: () -> Unit,
    onNavigateToToDo: () -> Unit,
    onNavigateToStats: () -> Unit,
    onNavigateToMain: () -> Unit
) {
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
                    color = if (ThemeManager.isDarkMode) Color(0xFF2C2C2C) else white,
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

            // Center Content
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.Top
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onPlusClick,
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = white,
                        contentColor = black
                    ),
                    border = BorderStroke(if (ThemeManager.isDarkMode) 2.dp else 1.dp, ThemeManager.outerCardBorderColor),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                ) {
                    Text(
                        text = "+ ",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = black
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (habits.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Nemáte zatiaľ žiadne Habity",
                            fontSize = 18.sp,
                            color = gray_text
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(habits) { habit ->
                            HabitCard(habit = habit)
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
                    Box(contentAlignment = Alignment.Center) {
                        IconButton(onClick = onNavigateToToDo) {
                            Icon(
                                painter = painterResource(Res.drawable.circle_check),
                                contentDescription = "ToDo",
                                tint = ThemeManager.iconColor,
                                modifier = Modifier.size(30.dp)
                            )
                        }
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
private fun HabitCard(habit: Habit) {
    val currentRank = getRankFromElo(habit.elo)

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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = habit.name,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = black
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.single_elo_type, habitTypeLabel(habit.type)),
                        fontSize = 14.sp,
                        color = gray_text
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = gray_gradient,
                    border = BorderStroke(1.dp, black),
                    modifier = Modifier.padding(start = 8.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.single_elo_current_elo, habit.elo),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = black
                        )
                        Text(
                            text = stringResource(R.string.single_elo_rank, currentRank),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal,
                            color = black
                        )

                        val wingsRes = getRankWingsDrawable(currentRank)
                        if (wingsRes != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Image(
                                painter = androidPainterResource(id = wingsRes),
                                contentDescription = "Rank Wings",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(70.dp, 35.dp)
                            )
                        }
                    }
                }
            }

            val tasksList = listOfNotNull(
                habit.optionalquest,
                habit.optionalquest1,
                habit.optionalquest2,
                habit.optionalquest3,
                habit.optionalquest4
            ).filter { it.isNotBlank() }

            if (tasksList.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Začiatočné úlohy:",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = black
                )
                Spacer(modifier = Modifier.height(4.dp))
                tasksList.forEach { task ->
                    Text(
                        text = "• $task",
                        fontSize = 14.sp,
                        color = black,
                        modifier = Modifier.padding(start = 6.dp, top = 2.dp)
                    )
                }
            }
        }
    }
}

@Preview
@Composable
fun SingleEloScreenPreview() {
    SingleEloScreen()
}
