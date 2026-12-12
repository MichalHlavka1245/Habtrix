package com.example.habtrix.UI

import android.Manifest
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.habtrix.notifications.NotificationScheduler
import com.example.habtrix.resources.Res
import com.example.habtrix.resources.back
import com.example.habtrix.resources.chevron_down
import org.jetbrains.compose.resources.painterResource

@Composable
fun SettingScreen(
    onMenuClick: () -> Unit = {},
    onBackClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("habtrix_settings_prefs", Context.MODE_PRIVATE)
    }

    var selectedHour by remember {
        mutableStateOf(prefs.getInt("reminder_hour", 20))
    }
    var selectedMinute by remember {
        mutableStateOf(prefs.getInt("reminder_minute", 0))
    }

    var selectedLanguage by remember {
        mutableStateOf(LanguageManager.getSavedLanguageCode(context))
    }

    var hourMenuExpanded by remember { mutableStateOf(false) }
    var minuteMenuExpanded by remember { mutableStateOf(false) }
    var languageMenuExpanded by remember { mutableStateOf(false) }

    val hours = (0..23).toList()
    val minutes = listOf(0, 15, 30, 45)

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            NotificationScheduler.scheduleDailyReminder(context, selectedHour, selectedMinute)
        }
    }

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
                    text = stringResource(R.string.settings_title),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = ThemeManager.textColor
                )

                IconButton(onClick = onBackClick) {
                    Icon(
                        painter = painterResource(Res.drawable.back),
                        contentDescription = "Späť",
                        tint = ThemeManager.iconColor,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            // Settings Box 1 - Reminder Time
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = white,
                border = BorderStroke(1.5.dp, ThemeManager.cardBorderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_reminder_section),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = black
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = stringResource(R.string.settings_reminder_desc),
                        fontSize = 15.sp,
                        color = gray_text
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Hour Picker Dropdown
                        Box {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = gray_gradient,
                                border = BorderStroke(1.dp, ThemeManager.cardBorderColor),
                                modifier = Modifier
                                    .width(100.dp)
                                    .height(50.dp)
                                    .clickable { hourMenuExpanded = true }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = String.format("%02d", selectedHour),
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = black
                                    )
                                    Icon(
                                        painter = painterResource(Res.drawable.chevron_down),
                                        contentDescription = "Hodina",
                                        tint = black,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = hourMenuExpanded,
                                onDismissRequest = { hourMenuExpanded = false }
                            ) {
                                hours.forEach { hour ->
                                    DropdownMenuItem(
                                        text = { Text(text = String.format("%02d hod", hour)) },
                                        onClick = {
                                            selectedHour = hour
                                            hourMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Text(
                            text = " : ",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = black,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )

                        // Minute Picker Dropdown
                        Box {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = gray_gradient,
                                border = BorderStroke(1.dp, ThemeManager.cardBorderColor),
                                modifier = Modifier
                                    .width(100.dp)
                                    .height(50.dp)
                                    .clickable { minuteMenuExpanded = true }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = String.format("%02d", selectedMinute),
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = black
                                    )
                                    Icon(
                                        painter = painterResource(Res.drawable.chevron_down),
                                        contentDescription = "Minúta",
                                        tint = black,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = minuteMenuExpanded,
                                onDismissRequest = { minuteMenuExpanded = false }
                            ) {
                                minutes.forEach { minute ->
                                    DropdownMenuItem(
                                        text = { Text(text = String.format("%02d min", minute)) },
                                        onClick = {
                                            selectedMinute = minute
                                            minuteMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Settings Box 2 - Language Selector
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = white,
                border = BorderStroke(1.5.dp, ThemeManager.cardBorderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_language_section),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = black
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    val currentLangOption = LanguageManager.supportedLanguages.firstOrNull {
                        it.code == selectedLanguage
                    } ?: LanguageManager.supportedLanguages.first()

                    Box(modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = gray_gradient,
                            border = BorderStroke(1.dp, ThemeManager.cardBorderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .clickable { languageMenuExpanded = true }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${currentLangOption.flag}  ${currentLangOption.displayName}",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = black
                                )
                                Icon(
                                    painter = painterResource(Res.drawable.chevron_down),
                                    contentDescription = "Language",
                                    tint = black,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = languageMenuExpanded,
                            onDismissRequest = { languageMenuExpanded = false }
                        ) {
                            LanguageManager.supportedLanguages.forEach { lang ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "${lang.flag}  ${lang.displayName}",
                                            fontSize = 16.sp,
                                            fontWeight = if (lang.code == selectedLanguage) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        selectedLanguage = lang.code
                                        languageMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Save Button
            Button(
                onClick = {
                    prefs.edit()
                        .putInt("reminder_hour", selectedHour)
                        .putInt("reminder_minute", selectedMinute)
                        .apply()

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }

                    NotificationScheduler.scheduleDailyReminder(context, selectedHour, selectedMinute)
                    NotificationScheduler.checkAndSendReminderIfNeeded(context)

                    val currentSavedLang = LanguageManager.getSavedLanguageCode(context)
                    if (selectedLanguage != currentSavedLang) {
                        LanguageManager.setAppLocale(context, selectedLanguage)
                    } else {
                        val timeFormatted = String.format("%02d:%02d", selectedHour, selectedMinute)
                        val toastMsg = context.resources.getString(R.string.settings_toast_saved, timeFormatted)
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
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, ThemeManager.cardBorderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_save_btn),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = black
                )
            }
        }
    }
}

@Preview
@Composable
fun SettingScreenPreview() {
    SettingScreen()
}
