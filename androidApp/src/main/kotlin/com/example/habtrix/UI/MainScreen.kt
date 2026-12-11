package com.example.habtrix.UI

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource as androidPainterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.habtrix.Data.Models.HabitModel
import com.example.habtrix.R
import com.example.habtrix.resources.Res
import com.example.habtrix.resources.bell
import com.example.habtrix.resources.chart_no_axes_combined
import com.example.habtrix.resources.circle_check
import com.example.habtrix.resources.circle_user_round
import org.jetbrains.compose.resources.painterResource
import java.io.File

@Composable
fun MainScreen(
    onMenuClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onSingleEloClick: () -> Unit = {},
    onNavigateToToDo: () -> Unit = {},
    onNavigateToStats: () -> Unit = {}
) {
    val context = LocalContext.current
    var profileBitmap by remember { mutableStateOf<ImageBitmap?>(loadSavedProfileBitmap(context)) }
    var showChangeProfileDialog by remember { mutableStateOf(false) }

    val habitModel = remember(context) { HabitModel(context) }
    val habits by habitModel.habits.collectAsState()
    val totalProfileElo = habits.sumOf { it.profileEloContribution }

    // =========================================================================
    // POMOCNÁ TESTOVACIA PREMENNÁ PRE OTESTOVANIE UI PRE DANÝ RANK / ELO
    // Ak chceš otestovať vzhľad pre konkrétny rank, zmeň null na požadované číslo:
    //  50     -> Bronze 1
    //  1500   -> Silver 1
    //  7000   -> Gold 1
    //  15000  -> Diamond 1
    //  24000  -> Challenger 1
    //  32000  -> Champion 1
    //  40000  -> Master 1
    //  95000  -> Pro
    //  100000 -> Paragon
    // =========================================================================
    var testOverrideElo by remember { mutableStateOf<Int?>(9000) }
    val activeProfileElo = testOverrideElo ?: totalProfileElo

    val currentRank = getRankFromElo(activeProfileElo)
    val nextRankElo = getNextRankElo(activeProfileElo)

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            val savedImage = saveProfileImage(context, it)
            if (savedImage != null) {
                profileBitmap = savedImage
            }
        }
    }

    var showSideMenu by remember { mutableStateOf(false) }
    var showSingleElo by remember { mutableStateOf(false) }
    var showNotes by remember { mutableStateOf(false) }
    var showMedicalHelp by remember { mutableStateOf(false) }
    var showToDo by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showStats by remember { mutableStateOf(false) }

    if (showStats) {
        StatsScreen(
            onMenuClick = {
                showStats = false
                showSideMenu = true
            },
            onNavigateToToDo = {
                showStats = false
                showToDo = true
            },
            onNavigateToMain = { showStats = false }
        )
        return
    }

    if (showSettings) {
        SettingScreen(
            onMenuClick = {
                showSettings = false
                showSideMenu = true
            },
            onBackClick = { showSettings = false }
        )
        return
    }

    if (showToDo) {
        ToDoScreen(
            onMenuClick = {
                showToDo = false
                showSideMenu = true
            },
            onNavigateToMain = { showToDo = false }
        )
        return
    }

    if (showMedicalHelp) {
        ProfesinalHelpScreen(
            onMenuClick = {
                showMedicalHelp = false
                showSideMenu = true
            },
            onBackClick = { showMedicalHelp = false }
        )
        return
    }

    if (showNotes) {
        NotesScreen(
            onMenuClick = {
                showNotes = false
                showSideMenu = true
            },
            onBackClick = { showNotes = false }
        )
        return
    }

    if (showSideMenu) {
        SideMenuScreen(
            onMenuClick = { showSideMenu = false },
            onNotesClick = {
                showSideMenu = false
                showNotes = true
            },
            onMedicalHelpClick = {
                showSideMenu = false
                showMedicalHelp = true
            },
            onSettingsClick = {
                showSideMenu = false
                showSettings = true
            }
        )
        return
    }

    if (showSingleElo) {
        SingleEloScreen(
            onMenuClick = { showSideMenu = true },
            onNotificationClick = onNotificationClick,
            onNavigateToToDo = {
                showSingleElo = false
                showToDo = true
                onNavigateToToDo()
            },
            onNavigateToStats = onNavigateToStats,
            onNavigateToMain = { showSingleElo = false }
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(main_screen_bg)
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
                    onClick = {
                        showSideMenu = true
                        onMenuClick()
                    },
                    shape = RectangleShape,
                    color = white,
                    border = BorderStroke(1.dp, black),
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
                            color = black
                        )
                    }
                }

                IconButton(onClick = onNotificationClick) {
                    Icon(
                        painter = painterResource(Res.drawable.bell),
                        contentDescription = "Notifications",
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            // Center Content
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                // Profile Card Container with Fire Effect at Top
                val fireRes = getRankFireDrawable(currentRank)

                Box(
                    modifier = Modifier.width(300.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    // 1. Profile Card with Rank Gradient
                    Box(
                        modifier = Modifier
                            .width(300.dp)
                            .height(500.dp)
                            .background(
                                brush = getRankBackgroundBrush(currentRank),
                                shape = RoundedCornerShape(20.dp)
                            )
                            .border(1.5.dp, black, RoundedCornerShape(20.dp)),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 40.dp)
                                .size(280.dp, 210.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            // Profile Circle
                            Box(
                                modifier = Modifier
                                    .size(170.dp)
                                    .clip(CircleShape)
                                    .background(white)
                                    .border(4.dp, black, CircleShape)
                                    .clickable {
                                        if (profileBitmap == null) {
                                            imagePickerLauncher.launch(arrayOf("image/*"))
                                        } else {
                                            showChangeProfileDialog = true
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (profileBitmap != null) {
                                    Image(
                                        bitmap = profileBitmap!!,
                                        contentDescription = "Profile Picture",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(Res.drawable.circle_user_round),
                                        contentDescription = "Profile Picture",
                                        modifier = Modifier.size(110.dp)
                                    )
                                }
                            }

                            // Rank Wings Overlay from res/drawable according to rank name
                            val wingsRes = getRankWingsDrawable(currentRank)
                            val isWideWing = currentRank.startsWith("Gold", ignoreCase = true) ||
                                    currentRank.startsWith("Champion", ignoreCase = true) ||
                                    currentRank.startsWith("Chalenger", ignoreCase = true) ||
                                    currentRank.startsWith("Master", ignoreCase = true)

                            val wingsWidth = when {
                                currentRank.startsWith("Gold", ignoreCase = true) -> 280.dp
                                currentRank.startsWith("Chalenger", ignoreCase = true) -> 280.dp
                                currentRank.startsWith("Champion", ignoreCase = true) -> 280.dp
                                currentRank.startsWith("Master", ignoreCase = true) -> 280.dp
                                else -> 230.dp
                            }

                            val wingsHeight = if (isWideWing) 150.dp else 120.dp
                            val wingsOffsetY = when {
                                currentRank.startsWith("Diamond", ignoreCase = true) -> 5.dp
                                currentRank.startsWith("Champion", ignoreCase = true) -> 12.dp
                                currentRank.startsWith("Gold", ignoreCase = true) -> 20.dp
                                currentRank.startsWith("Chalenger", ignoreCase = true) -> 26.dp
                                isWideWing -> 20.dp
                                else -> 18.dp
                            }

                            if (wingsRes != null) {
                                Image(
                                    painter = androidPainterResource(id = wingsRes),
                                    contentDescription = "Rank Wings",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(wingsWidth, wingsHeight)
                                        .align(Alignment.BottomCenter)
                                        .offset(y = wingsOffsetY)
                                )
                            }
                        }
                    }

                    // 2. Fire Effect in front of the profile card (popredie)
                    if (fireRes != null) {
                        val fireOffsetY = getRankFireOffsetY(currentRank)
                        val fireHeight = getRankFireHeight(currentRank)
                        val fireWidth = getRankFireWidth(currentRank)

                        Image(
                            painter = androidPainterResource(id = fireRes),
                            contentDescription = "Rank Fire",
                            contentScale = if (currentRank.startsWith("Pro", ignoreCase = true)) ContentScale.Fit else ContentScale.FillWidth,
                            modifier = Modifier
                                .width(fireWidth)
                                .height(fireHeight)
                                .offset(y = fireOffsetY)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(R.string.main_current_elo, activeProfileElo),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Normal,
                    color = black
                )

                Text(
                    text = stringResource(R.string.main_rank, currentRank),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = black
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = stringResource(R.string.main_next_rank, nextRankElo),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Normal,
                    color = black
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        showSingleElo = true
                        onSingleEloClick()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = white,
                        contentColor = black
                    ),
                    shape = RoundedCornerShape(50),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .width(250.dp)
                        .height(48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.main_single_elo_button),
                        fontSize = 20.sp,
                        color = black
                    )
                }
            }

            // Bottom Navigation Bar
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp)
                    .height(68.dp),
                shape = RoundedCornerShape(24.dp),
                color = bottom_nav_bg,
                border = BorderStroke(1.dp, bottom_nav_border)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        showToDo = true
                        onNavigateToToDo()
                    }) {
                        Icon(
                            painter = painterResource(Res.drawable.circle_check),
                            contentDescription = "ToDo",
                            tint = black,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    IconButton(onClick = {
                        showStats = true
                        onNavigateToStats()
                    }) {
                        Icon(
                            painter = painterResource(Res.drawable.chart_no_axes_combined),
                            contentDescription = "Stats",
                            tint = black,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .border(3.dp, black, RectangleShape)
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.circle_user_round),
                            contentDescription = "Main",
                            tint = black,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
        }
    }

    // Change Profile Picture Dialog
    if (showChangeProfileDialog) {
        Dialog(onDismissRequest = { showChangeProfileDialog = false }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = white,
                border = BorderStroke(1.5.dp, black),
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
                        text = stringResource(R.string.main_change_profile_dialog_title),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = black
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = stringResource(R.string.main_change_profile_dialog_msg),
                        fontSize = 16.sp,
                        color = black
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { showChangeProfileDialog = false }) {
                            Text(
                                text = stringResource(R.string.btn_cancel),
                                fontSize = 16.sp,
                                color = gray_text
                            )
                        }

                        Button(
                            onClick = {
                                showChangeProfileDialog = false
                                imagePickerLauncher.launch(arrayOf("image/*"))
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = white,
                                contentColor = black
                            ),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, black)
                        ) {
                            Text(
                                text = stringResource(R.string.btn_change),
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

fun getRankWingsDrawable(rank: String): Int? {
    return when {
        rank.startsWith("Bronze", ignoreCase = true) -> R.drawable.bronze__1_
        rank.startsWith("Silver", ignoreCase = true) -> R.drawable.silver
        rank.startsWith("Gold", ignoreCase = true) -> R.drawable.gold
        rank.startsWith("Diamond", ignoreCase = true) -> R.drawable.diamond
        rank.startsWith("Chalenger", ignoreCase = true) -> R.drawable.chaleneger
        rank.startsWith("Champion", ignoreCase = true) -> R.drawable.champion
        rank.startsWith("Master", ignoreCase = true) -> R.drawable.master
        rank.startsWith("Pro", ignoreCase = true) -> R.drawable.pro
        rank.startsWith("Paragon", ignoreCase = true) -> R.drawable.paragon
        else -> null
    }
}

fun getRankFireDrawable(rank: String): Int? {
    return when {
        rank.startsWith("Gold", ignoreCase = true) -> R.drawable.gold_fire
        rank.startsWith("Diamond", ignoreCase = true) -> R.drawable.diamond_fire
        rank.startsWith("Chalenger", ignoreCase = true) -> R.drawable.chalenger_fire
        rank.startsWith("Champion", ignoreCase = true) -> R.drawable.champion_fire
        rank.startsWith("Master", ignoreCase = true) -> R.drawable.master_fire
        rank.startsWith("Pro", ignoreCase = true) -> R.drawable.pro_fire
        rank.startsWith("Paragon", ignoreCase = true) -> R.drawable.paragon_fire
        else -> null
    }
}

fun getRankFireOffsetY(rank: String): Dp {
    return when {
        rank.startsWith("Gold", ignoreCase = true) -> (-145).dp
        rank.startsWith("Diamond", ignoreCase = true) -> (-175).dp
        rank.startsWith("Chalenger", ignoreCase = true) -> (-115).dp
        rank.startsWith("Champion", ignoreCase = true) -> (-175).dp
        rank.startsWith("Master", ignoreCase = true) -> (-115).dp
        rank.startsWith("Pro", ignoreCase = true) -> (-115).dp
        rank.startsWith("Paragon", ignoreCase = true) -> (-115).dp
        else -> (-115).dp
    }
}

fun getRankFireHeight(rank: String): Dp {
    return when {
        rank.startsWith("Gold", ignoreCase = true) -> 180.dp
        rank.startsWith("Diamond", ignoreCase = true) -> 180.dp
        rank.startsWith("Chalenger", ignoreCase = true) -> 180.dp
        rank.startsWith("Champion", ignoreCase = true) -> 180.dp
        rank.startsWith("Master", ignoreCase = true) -> 180.dp
        rank.startsWith("Pro", ignoreCase = true) -> 135.dp
        rank.startsWith("Paragon", ignoreCase = true) -> 180.dp
        else -> 180.dp
    }
}

fun getRankFireWidth(rank: String): Dp {
    return when{
        rank.startsWith("Gold", ignoreCase = true) -> 200.dp
        rank.startsWith("Pro", ignoreCase = true) -> 410.dp
        else -> 300.dp
    }
}

fun getRankBackgroundBrush(rank: String): Brush {
    val colors = when {
        rank.startsWith("Bronze", ignoreCase = true) ->
            listOf(Color(0xFF000000), Color(0xFF3E2723), Color(0xFF8B4513))
        rank.startsWith("Silver", ignoreCase = true) ->
            listOf(Color(0xFF000000), Color(0xFF757575), Color(0xFFC0C0C0))
        rank.startsWith("Gold", ignoreCase = true) ->
            listOf(Color(0xFF000000), Color(0xFFFF8C00), Color(0xFFFFD700))
        rank.startsWith("Diamond", ignoreCase = true) ->
            listOf(Color(0xFF000000), Color(0xFF00008B), Color(0xFF0066FF), Color(0xFF00D4FF))
        rank.startsWith("Chalenger", ignoreCase = true) ->
            listOf(Color(0xFF000000), Color(0xFF0033CC), Color(0xFFFFD700))
        rank.startsWith("Champion", ignoreCase = true) ->
            listOf(Color(0xFF000000), Color(0xFF4B0082), Color(0xFF8A2BE2), Color(0xFFDA70D6))
        rank.startsWith("Master", ignoreCase = true) ->
            listOf(Color(0xFF000000), Color(0xFF8B4513), Color(0xFFFF8C00), Color(0xFFFFD700))
        rank.startsWith("Pro", ignoreCase = true) ->
            listOf(Color(0xFF000000), Color(0xFF004D40), Color(0xFF00E676), Color(0xFFFFD700))
        rank.startsWith("Paragon", ignoreCase = true) ->
            listOf(Color(0xFF000000), Color(0xFFFF00FF), Color(0xFF40E0D0), Color(0xFFFF0000), Color(0xFFFFD700))
        else ->
            listOf(profile_card_bg, profile_card_bg)
    }
    return Brush.verticalGradient(colors)
}

private fun getNextRankElo(currentElo: Int): Int {
    val thresholds = listOf(
        200, 700, 1000, 2500, 4500, 6000, 8500, 11500, 14000, 17000, 20000,
        23000, 26000, 29000, 31500, 33500, 35000, 36500, 54700, 72900, 91100, 100000
    )
    return thresholds.firstOrNull { it > currentElo } ?: 100000
}

private fun saveProfileImage(context: Context, uri: Uri): ImageBitmap? {
    return try {
        val inputStream = context.contentResolver.openInputStream(uri) ?: return null
        val file = File(context.filesDir, "profile_picture.jpg")
        file.outputStream().use { outputStream ->
            inputStream.copyTo(outputStream)
        }
        val bitmap = BitmapFactory.decodeFile(file.absolutePath)
        bitmap?.asImageBitmap()
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

private fun loadSavedProfileBitmap(context: Context): ImageBitmap? {
    return try {
        val file = File(context.filesDir, "profile_picture.jpg")
        if (file.exists()) {
            val bitmap = BitmapFactory.decodeFile(file.absolutePath)
            bitmap?.asImageBitmap()
        } else {
            null
        }
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

@Composable
fun HamburgerIcon(
    modifier: Modifier = Modifier,
    color: Color = black
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .background(color, shape = RoundedCornerShape(2.dp))
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .background(color, shape = RoundedCornerShape(2.dp))
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .background(color, shape = RoundedCornerShape(2.dp))
        )
    }
}

@Preview
@Composable
fun MainScreenPreview() {
    MainScreen()
}
