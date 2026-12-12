package com.example.habtrix.UI

import android.content.Context
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.habtrix.resources.Res
import com.example.habtrix.resources.moon_icon
import com.example.habtrix.resources.sun_color_icon
import org.jetbrains.compose.resources.painterResource

object ThemeManager {
    var isDarkMode by mutableStateOf(false)
        private set

    fun init(context: Context) {
        val prefs = context.getSharedPreferences("habtrix_theme_prefs", Context.MODE_PRIVATE)
        isDarkMode = prefs.getBoolean("is_dark_mode", false)
    }

    fun toggleTheme(context: Context) {
        isDarkMode = !isDarkMode
        val prefs = context.getSharedPreferences("habtrix_theme_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("is_dark_mode", isDarkMode).apply()
    }

    val screenBgColor: Color
        get() = if (isDarkMode) main_screen_bg_dark else main_screen_bg

    val textColor: Color
        get() = if (isDarkMode) white else black

    val iconColor: Color
        get() = if (isDarkMode) white else black

    val bottomNavBgColor: Color
        get() = if (isDarkMode) bottom_nav_bg_dark else bottom_nav_bg

    val bottomNavBorderColor: Color
        get() = if (isDarkMode) white else bottom_nav_border

    val bottomNavBorderWidth: Dp
        get() = if (isDarkMode) 2.5.dp else 1.dp

    val playerCardBorderColor: Color
        get() = if (isDarkMode) white else black

    val outerCardBorderColor: Color
        get() = if (isDarkMode) cyan_border_stroke_dark else black

    val outerCardBorderWidth: Dp
        get() = if (isDarkMode) 2.dp else 1.5.dp

    val cardBgColor: Color
        get() = if (isDarkMode) Color(0xFF2C2C2C) else white

    val cardBorderColor: Color
        get() = if (isDarkMode) Color(0xFF555555) else black
}

@Composable
fun ThemeToggleButton(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    IconButton(
        onClick = { ThemeManager.toggleTheme(context) },
        modifier = modifier
    ) {
        Icon(
            painter = painterResource(
                if (ThemeManager.isDarkMode) Res.drawable.sun_color_icon else Res.drawable.moon_icon
            ),
            contentDescription = "Toggle Theme",
            tint = Color.Unspecified,
            modifier = Modifier.size(34.dp)
        )
    }
}
