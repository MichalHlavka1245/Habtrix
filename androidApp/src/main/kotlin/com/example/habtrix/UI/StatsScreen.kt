package com.example.habtrix.UI

import com.example.habtrix.Data.Dataclasses.habitTypeLabel
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.example.habtrix.Data.Dataclasses.HabitStats
import com.example.habtrix.R
import com.example.habtrix.UI.viewmodels.StatsViewModel
import com.example.habtrix.resources.Res
import com.example.habtrix.resources.bell
import com.example.habtrix.resources.chart_no_axes_combined
import com.example.habtrix.resources.circle_check
import com.example.habtrix.resources.circle_user_round
import org.jetbrains.compose.resources.painterResource

@Composable
fun StatsScreen(
    onMenuClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onNavigateToToDo: () -> Unit = {},
    onNavigateToMain: () -> Unit = {},
    context: Context = LocalContext.current,
    viewModel: StatsViewModel = remember(context) { StatsViewModel(context) }
) {
    val overallStats by viewModel.stats.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadStats()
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
                    text = stringResource(R.string.stats_title),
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
                // Section 1: Spoločné Elo (Celkové štatistiky)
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
                            text = stringResource(R.string.stats_overall_section),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = black
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        StatRow(
                            label = stringResource(R.string.stats_total_elo),
                            value = "${overallStats.totalElo} Elo"
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        StatRow(
                            label = stringResource(R.string.stats_week_gain),
                            value = "+${overallStats.eloGainWeek} Elo"
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        StatRow(
                            label = stringResource(R.string.stats_month_gain),
                            value = "+${overallStats.eloGainMonth} Elo"
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        StatRow(
                            label = stringResource(R.string.stats_daily_streak),
                            value = stringResource(R.string.stats_days_unit, overallStats.dailyStreak)
                        )
                    }
                }

                // Section 2: Štatistiky pre jednotlivé Habity zvlášť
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
                            text = stringResource(R.string.stats_individual_section),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = black
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        if (overallStats.habitStatsList.isEmpty()) {
                            Text(
                                text = stringResource(R.string.stats_no_habits),
                                fontSize = 15.sp,
                                color = gray_text,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                overallStats.habitStatsList.forEach { habitStat ->
                                    HabitStatCard(stat = habitStat)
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
                    IconButton(onClick = onNavigateToToDo) {
                        Icon(
                            painter = painterResource(Res.drawable.circle_check),
                            contentDescription = "ToDo",
                            tint = ThemeManager.iconColor,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .border(3.dp, ThemeManager.iconColor, RectangleShape)
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.chart_no_axes_combined),
                            contentDescription = "Stats",
                            tint = ThemeManager.iconColor,
                            modifier = Modifier.size(30.dp)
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
private fun StatRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 16.sp,
            color = black
        )
        Text(
            text = value,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = black
        )
    }
}

@Composable
private fun HabitStatCard(stat: HabitStats) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = gray_gradient,
        border = BorderStroke(1.dp, black),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stat.habitName,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = black
                    )
                    Text(
                        text = stringResource(R.string.single_elo_type, habitTypeLabel(stat.type)),
                        fontSize = 13.sp,
                        color = gray_text
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = white,
                    border = BorderStroke(1.dp, black)
                ) {
                    Text(
                        text = "${stat.currentElo} Elo",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = black,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            StatRow(
                label = stringResource(R.string.stats_week_gain),
                value = "+${stat.eloGainWeek} Elo"
            )
            Spacer(modifier = Modifier.height(4.dp))
            StatRow(
                label = stringResource(R.string.stats_month_gain),
                value = "+${stat.eloGainMonth} Elo"
            )
            Spacer(modifier = Modifier.height(4.dp))
            StatRow(
                label = stringResource(R.string.stats_daily_streak),
                value = stringResource(R.string.stats_days_unit, stat.dailyStreak)
            )
        }
    }
}

@Preview
@Composable
fun StatsScreenPreview() {
    StatsScreen()
}
