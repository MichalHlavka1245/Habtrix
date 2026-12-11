package com.example.habtrix

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.habtrix.UI.LanguageManager
import com.example.habtrix.UI.MainScreen
import com.example.habtrix.UI.ThemeManager
import com.example.habtrix.notifications.NotificationScheduler

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        LanguageManager.applySavedLocale(this)
        ThemeManager.init(this)
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        NotificationScheduler.createNotificationChannel(applicationContext)
        NotificationScheduler.checkAndSendReminderIfNeeded(applicationContext)

        setContent {
            MainScreen { }
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    MainScreen { }
}
