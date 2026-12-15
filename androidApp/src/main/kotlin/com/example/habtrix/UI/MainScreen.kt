package com.example.habtrix.UI

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource as androidPainterResource
import androidx.compose.ui.res.stringResource
import com.example.habtrix.Network.ApiClient
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.habtrix.Data.Models.HabitModel
import com.example.habtrix.R
import com.example.habtrix.resources.Res
import com.example.habtrix.resources.bell
import com.example.habtrix.resources.chart_no_axes_combined
import com.example.habtrix.resources.circle_check
import com.example.habtrix.resources.circle_user_round
import com.example.habtrix.resources.moon_icon
import com.example.habtrix.resources.sun_color_icon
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
    var rawSelectedBitmap by remember { mutableStateOf<Bitmap?>(null) }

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
    var testOverrideElo by remember { mutableStateOf<Int?>(null) }
    val activeProfileElo = testOverrideElo ?: totalProfileElo

    val currentRank = getRankFromElo(activeProfileElo)
    val nextRankElo = getNextRankElo(activeProfileElo)

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            try {
                val inputStream = context.contentResolver.openInputStream(it)
                val bitmap = BitmapFactory.decodeStream(inputStream)
                if (bitmap != null) {
                    rawSelectedBitmap = bitmap
                }
            } catch (e: Exception) {
                e.printStackTrace()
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
    var showFriends by remember { mutableStateOf(false) }
    var friendsInitialTab by remember { mutableStateOf(0) } // 0 = Priatelia, 1 = Hra v Lobby
    // Nespúšťame appku iba na základe lokálneho tokenu – najprv ho overíme voči Firestore.
    var showAuth by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        val token = ApiClient.getAuthToken(context)
        if (token.isNullOrBlank()) return@LaunchedEffect
        if (token.startsWith("offline_")) {
            // Offline prihlásenie bolo overené lokálnou DB – neposielame /me.
            showAuth = false
            return@LaunchedEffect
        }
        ApiClient.getCurrentUser(
            token = token,
            onSuccess = { showAuth = false },
            onError = { message ->
                if (message.contains("HTTP 40")) {
                    ApiClient.clearAuthToken(context)
                    showAuth = true
                }
            }
        )
    }

    if (showAuth) {
        LoginScreen(
            onAuthSuccess = { showAuth = false },
            onBackClick = { showAuth = false }
        )
        return
    }

    if (showFriends) {
        FriendsScreen(
            onMenuClick = {
                showFriends = false
                showSideMenu = true
            },
            onBackClick = { showFriends = false },
            initialTab = friendsInitialTab
        )
        return
    }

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
            onProfileClick = {
                showSideMenu = false
                friendsInitialTab = 0
                showFriends = true
            },
            onFriendsGameClick = {
                showSideMenu = false
                friendsInitialTab = 1 // "Play with Friends" otvorí rovno lobby
                showFriends = true
            },
            onSettingsClick = {
                showSideMenu = false
                showSettings = true
            },
            onLogoutClick = {
                ApiClient.clearAuthToken(context)
                com.example.habtrix.Network.GoogleSignInHelper.signOut()
                showSideMenu = false
                showAuth = true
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
                    onClick = {
                        showSideMenu = true
                        onMenuClick()
                    },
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
                            .border(1.5.dp, ThemeManager.playerCardBorderColor, RoundedCornerShape(20.dp)),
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
                    color = ThemeManager.textColor
                )

                Text(
                    text = stringResource(R.string.main_rank, currentRank),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = ThemeManager.textColor
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = stringResource(R.string.main_next_rank, nextRankElo),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Normal,
                    color = ThemeManager.textColor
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
                    border = BorderStroke(if (ThemeManager.isDarkMode) 2.dp else 1.dp, ThemeManager.outerCardBorderColor),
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
                color = ThemeManager.bottomNavBgColor,
                border = BorderStroke(ThemeManager.bottomNavBorderWidth, ThemeManager.bottomNavBorderColor)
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
                            tint = ThemeManager.iconColor,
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
                            painter = painterResource(Res.drawable.circle_user_round),
                            contentDescription = "Main",
                            tint = ThemeManager.iconColor,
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

    // Interactive Circular Image Crop Dialog
    rawSelectedBitmap?.let { bitmap ->
        ImageCropDialog(
            sourceBitmap = bitmap,
            onDismiss = { rawSelectedBitmap = null },
            onCropped = { croppedBitmap ->
                profileBitmap = croppedBitmap
                rawSelectedBitmap = null
            },
            context = context
        )
    }
}

@Composable
fun ImageCropDialog(
    sourceBitmap: Bitmap,
    onDismiss: () -> Unit,
    onCropped: (ImageBitmap) -> Unit,
    context: Context
) {
    var scale by remember { mutableStateOf(1f) }
    var offsetX by remember { mutableStateOf(0f) }
    var offsetY by remember { mutableStateOf(0f) }
    val density = LocalDensity.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF1E1E1E)),
            color = Color(0xFF1E1E1E)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header Title
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = stringResource(R.string.crop_dialog_title),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                // Interactive Crop View Area
                val containerSizeDp = 300.dp
                val containerSizePx = with(density) { containerSizeDp.toPx() }

                Box(
                    modifier = Modifier
                        .size(containerSizeDp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black)
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 4f)
                                offsetX += pan.x
                                offsetY += pan.y
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // Render image inside box
                    Image(
                        bitmap = sourceBitmap.asImageBitmap(),
                        contentDescription = "Photo to crop",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offsetX,
                                translationY = offsetY
                            )
                    )

                    // Circular Crop Mask Overlay (semi-transparent black outside circle)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val circleRadius = size.minDimension / 2f
                        val center = Offset(size.width / 2f, size.height / 2f)

                        val circlePath = Path().apply {
                            addOval(Rect(center, circleRadius))
                        }

                        clipPath(circlePath, clipOp = ClipOp.Difference) {
                            drawRect(Color.Black.copy(alpha = 0.65f))
                        }

                        drawCircle(
                            color = Color.White.copy(alpha = 0.8f),
                            radius = circleRadius,
                            center = center,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                        )
                    }
                }

                // Bottom Zoom Slider with - and +
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "—",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier
                                .clickable { scale = (scale - 0.2f).coerceIn(1f, 4f) }
                                .padding(8.dp)
                        )

                        Slider(
                            value = scale,
                            onValueChange = { scale = it },
                            valueRange = 1f..4f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFF007AFF),
                                activeTrackColor = Color.White.copy(alpha = 0.8f),
                                inactiveTrackColor = Color.Gray
                            ),
                            modifier = Modifier.weight(1f)
                        )

                        Text(
                            text = "+",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier
                                .clickable { scale = (scale + 0.2f).coerceIn(1f, 4f) }
                                .padding(8.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Buttons: Cancel & Save
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text(
                                text = stringResource(R.string.btn_cancel),
                                fontSize = 18.sp,
                                color = Color.LightGray
                            )
                        }

                        Button(
                            onClick = {
                                val croppedBitmap = cropBitmapToCircle(
                                    sourceBitmap = sourceBitmap,
                                    scale = scale,
                                    offsetX = offsetX,
                                    offsetY = offsetY,
                                    containerSizePx = containerSizePx
                                )
                                val savedImage = saveCroppedBitmap(context, croppedBitmap)
                                if (savedImage != null) {
                                    onCropped(savedImage)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.btn_save),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun cropBitmapToCircle(
    sourceBitmap: Bitmap,
    scale: Float,
    offsetX: Float,
    offsetY: Float,
    containerSizePx: Float,
    outputSizePx: Int = 512
): Bitmap {
    val output = Bitmap.createBitmap(outputSizePx, outputSizePx, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(output)

    val path = android.graphics.Path().apply {
        addCircle(outputSizePx / 2f, outputSizePx / 2f, outputSizePx / 2f, android.graphics.Path.Direction.CW)
    }
    canvas.clipPath(path)

    val factor = outputSizePx.toFloat() / containerSizePx
    val fitScale = Math.max(containerSizePx / sourceBitmap.width, containerSizePx / sourceBitmap.height)
    val totalScale = fitScale * scale * factor

    val scaledW = sourceBitmap.width * totalScale
    val scaledH = sourceBitmap.height * totalScale

    val left = (outputSizePx - scaledW) / 2f + offsetX * factor
    val top = (outputSizePx - scaledH) / 2f + offsetY * factor

    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG)
    val rect = android.graphics.RectF(left, top, left + scaledW, top + scaledH)
    canvas.drawBitmap(sourceBitmap, null, rect, paint)

    return output
}

private fun saveCroppedBitmap(context: Context, bitmap: Bitmap): ImageBitmap? {
    return try {
        val file = File(context.filesDir, "profile_picture.jpg")
        file.outputStream().use { outputStream ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, outputStream)
        }
        bitmap.asImageBitmap()
    } catch (e: Exception) {
        e.printStackTrace()
        null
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
        rank.startsWith("Gold", ignoreCase = true) -> (-140).dp
        rank.startsWith("Diamond", ignoreCase = true) -> (-175).dp
        rank.startsWith("Chalenger", ignoreCase = true) -> (-115).dp
        rank.startsWith("Champion", ignoreCase = true) -> (-175).dp
        rank.startsWith("Master", ignoreCase = true) -> (-115).dp
        rank.startsWith("Pro", ignoreCase = true) -> (-80).dp
        rank.startsWith("Paragon", ignoreCase = true) -> (-115).dp
        else -> (-115).dp
    }
}

fun getRankFireHeight(rank: String): Dp {
    return when {
        rank.startsWith("Gold", ignoreCase = true) -> 160.dp
        rank.startsWith("Diamond", ignoreCase = true) -> 180.dp
        rank.startsWith("Chalenger", ignoreCase = true) -> 180.dp
        rank.startsWith("Champion", ignoreCase = true) -> 180.dp
        rank.startsWith("Master", ignoreCase = true) -> 180.dp
        rank.startsWith("Pro", ignoreCase = true) -> 90.dp
        rank.startsWith("Paragon", ignoreCase = true) -> 180.dp
        else -> 180.dp
    }
}

fun getRankFireWidth(rank: String): Dp {
    return when {
        rank.startsWith("Gold", ignoreCase = true) -> 180.dp
        rank.startsWith("Pro", ignoreCase = true) -> 220.dp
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
