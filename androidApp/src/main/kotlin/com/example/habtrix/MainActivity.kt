package com.example.habtrix

import android.content.pm.PackageManager
import android.os.Build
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
        requestLocalNetworkPermissionIfNeeded()

        setContent {
            MainScreen { }
        }
    }

    /**
     * Android 17 (API 37) blokuje appkám spojenie do lokálnej siete (10.0.2.2 v emulátore,
     * 192.168.x.x na mobile), kým užívateľ nepovolí ACCESS_LOCAL_NETWORK. Bez neho
     * registrácia/prihlásenie nikdy nedorazí na backend.
     */
    private fun requestLocalNetworkPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < 37) return
        if (checkSelfPermission(LOCAL_NETWORK_PERMISSION) == PackageManager.PERMISSION_GRANTED) return
        requestPermissions(arrayOf(LOCAL_NETWORK_PERMISSION), REQUEST_LOCAL_NETWORK)
    }

    private companion object {
        const val LOCAL_NETWORK_PERMISSION = "android.permission.ACCESS_LOCAL_NETWORK"
        const val REQUEST_LOCAL_NETWORK = 4201
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    MainScreen { }
}
