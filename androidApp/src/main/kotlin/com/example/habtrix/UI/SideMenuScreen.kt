package com.example.habtrix.UI

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.habtrix.R
import com.example.habtrix.resources.Res
import com.example.habtrix.resources.circle_user_round
import com.example.habtrix.resources.cross
import com.example.habtrix.resources.folder_sync
import com.example.habtrix.resources.otaznik
import com.example.habtrix.resources.pencil
import com.example.habtrix.resources.settings
import com.example.habtrix.resources.user_group
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

@Composable
fun SideMenuScreen(
    onMenuClick: () -> Unit = {},
    onNotesClick: () -> Unit = {},
    onMedicalHelpClick: () -> Unit = {},
    onBackupClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onFriendsGameClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onTutorialClick: () -> Unit = {},
    onLogoutClick: () -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ThemeManager.screenBgColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Top Bar with Hamburger Icon
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 12.dp),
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

                ThemeToggleButton()
            }

            // Menu Items List
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                SideMenuItem(
                    icon = Res.drawable.pencil,
                    title = stringResource(R.string.menu_notes),
                    onClick = onNotesClick
                )
                SideMenuItem(
                    icon = Res.drawable.cross,
                    title = stringResource(R.string.menu_medical_help),
                    onClick = onMedicalHelpClick
                )
                SideMenuItem(
                    icon = Res.drawable.folder_sync,
                    title = stringResource(R.string.menu_backup),
                    onClick = onBackupClick
                )
                SideMenuItem(
                    icon = Res.drawable.circle_user_round,
                    title = stringResource(R.string.menu_friends),
                    onClick = onProfileClick
                )
                SideMenuItem(
                    icon = Res.drawable.user_group,
                    title = stringResource(R.string.menu_friends_game),
                    onClick = onFriendsGameClick
                )
                SideMenuItem(
                    icon = Res.drawable.settings,
                    title = stringResource(R.string.menu_settings),
                    onClick = onSettingsClick
                )
                SideMenuItem(
                    icon = Res.drawable.otaznik,
                    title = stringResource(R.string.menu_tutorial),
                    onClick = onTutorialClick
                )
                SideMenuItem(
                    icon = Res.drawable.circle_user_round,
                    title = stringResource(R.string.menu_logout),
                    onClick = onLogoutClick
                )
            }
        }
    }
}

@Composable
private fun SideMenuItem(
    icon: DrawableResource,
    title: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RectangleShape,
        color = if (ThemeManager.isDarkMode) androidx.compose.ui.graphics.Color(0xFF2C2C2C) else gray_gradient,
        border = BorderStroke(1.5.dp, ThemeManager.cardBorderColor),
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = title,
                tint = ThemeManager.iconColor,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = title,
                fontSize = 26.sp,
                fontWeight = FontWeight.Normal,
                color = ThemeManager.textColor
            )
        }
    }
}

@Preview
@Composable
fun SideMenuScreenPreview() {
    SideMenuScreen()
}
