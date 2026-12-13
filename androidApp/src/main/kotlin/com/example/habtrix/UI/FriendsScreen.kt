package com.example.habtrix.UI

import android.content.Context
import android.widget.Toast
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.habtrix.Network.ApiClient
import com.example.habtrix.R
import com.example.habtrix.resources.Res
import com.example.habtrix.resources.back
import org.jetbrains.compose.resources.painterResource
import org.json.JSONObject

data class FriendItem(
    val id: String,
    val fullName: String,
    val email: String,
    val rank: String,
    val totalElo: Int,
    val status: String
)

data class LobbyItem(
    val id: String,
    val name: String,
    val inviteCode: String,
    val sharedElo: Int,
    val currentRank: String,
    val memberCount: Int
)

@Composable
fun FriendsScreen(
    onMenuClick: () -> Unit = {},
    onBackClick: () -> Unit = {}
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(0) } // 0 = Priatelia, 1 = Lobby

    val friendsList = remember { mutableStateListOf<FriendItem>() }
    val searchResults = remember { mutableStateListOf<FriendItem>() }
    val lobbyList = remember { mutableStateListOf<LobbyItem>() }

    var searchQuery by remember { mutableStateOf("") }
    var newLobbyName by remember { mutableStateOf("") }
    var joinCode by remember { mutableStateOf("") }

    val token = remember(context) { ApiClient.getAuthToken(context) }

    LaunchedEffect(token) {
        if (token != null) {
            ApiClient.getFriendsList(
                token = token,
                onSuccess = { array ->
                    friendsList.clear()
                    for (i in 0 until array.length()) {
                        val obj = array.getJSONObject(i)
                        friendsList.add(
                            FriendItem(
                                id = obj.getString("id"),
                                fullName = obj.getString("fullName"),
                                email = obj.getString("email"),
                                rank = obj.getString("currentRank"),
                                totalElo = obj.getInt("totalElo"),
                                status = obj.optString("friendshipStatus", "ACCEPTED")
                            )
                        )
                    }
                },
                onError = { /* fallback */ }
            )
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
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 12.dp),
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

                Text(
                    text = stringResource(R.string.menu_friends),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = ThemeManager.textColor
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    ThemeToggleButton()
                    IconButton(onClick = onBackClick) {
                        Icon(
                            painter = painterResource(Res.drawable.back),
                            contentDescription = "Späť",
                            tint = ThemeManager.iconColor,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }

            // Tabs: Priatelia | Hra v Lobby
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = ThemeManager.screenBgColor,
                contentColor = ThemeManager.textColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            text = "Priatelia",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = ThemeManager.textColor
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            text = "Hra v Lobby",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = ThemeManager.textColor
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (selectedTab == 0) {
                // TAB 0: Priatelia & Vyhľadávanie
                Column(modifier = Modifier.fillMaxSize()) {
                    // Search bar for new friends
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = white,
                        border = BorderStroke(1.dp, ThemeManager.cardBorderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(fontSize = 16.sp, color = black),
                                modifier = Modifier.weight(1f),
                                decorationBox = { inner ->
                                    if (searchQuery.isEmpty()) {
                                        Text("Hľadať priateľov...", fontSize = 16.sp, color = gray_text)
                                    }
                                    inner()
                                }
                            )

                            Button(
                                onClick = {
                                    if (token != null && searchQuery.isNotBlank()) {
                                        ApiClient.searchFriends(
                                            token = token,
                                            query = searchQuery.trim(),
                                            onSuccess = { array ->
                                                searchResults.clear()
                                                for (i in 0 until array.length()) {
                                                    val obj = array.getJSONObject(i)
                                                    searchResults.add(
                                                        FriendItem(
                                                            id = obj.getString("id"),
                                                            fullName = obj.getString("fullName"),
                                                            email = obj.getString("email"),
                                                            rank = obj.getString("currentRank"),
                                                            totalElo = obj.getInt("totalElo"),
                                                            status = obj.optString("friendshipStatus", "NONE")
                                                        )
                                                    )
                                                }
                                            },
                                            onError = { msg ->
                                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = white, contentColor = black),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, black)
                            ) {
                                Text("Hľadať", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = black)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (searchResults.isNotEmpty()) {
                        Text("Výsledky vyhľadávania:", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = ThemeManager.textColor)
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(searchResults) { friend ->
                                FriendCard(
                                    friend = friend,
                                    onAddClick = {
                                        if (token != null) {
                                            ApiClient.sendFriendRequest(
                                                token = token,
                                                targetUserId = friend.id,
                                                onSuccess = {
                                                    Toast.makeText(context, "Žiadosť odoslaná!", Toast.LENGTH_SHORT).show()
                                                },
                                                onError = { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() }
                                            )
                                        }
                                    }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    Text("Moje priatelia:", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = ThemeManager.textColor)
                    Spacer(modifier = Modifier.height(8.dp))

                    if (friendsList.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Zatiaľ nemáte žiadnych priateľov", fontSize = 16.sp, color = gray_text)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(friendsList) { friend ->
                                FriendCard(friend = friend, onAddClick = null)
                            }
                        }
                    }
                }
            } else {
                // TAB 1: Hra v Lobby
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Create Lobby Box
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = white,
                        border = BorderStroke(ThemeManager.outerCardBorderWidth, ThemeManager.outerCardBorderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Vytvoriť spoločné Lobby", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = black)
                            Spacer(modifier = Modifier.height(10.dp))
                            BasicTextField(
                                value = newLobbyName,
                                onValueChange = { newLobbyName = it },
                                singleLine = true,
                                textStyle = TextStyle(fontSize = 16.sp, color = black),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .border(1.dp, black, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                decorationBox = { inner ->
                                    if (newLobbyName.isEmpty()) Text("Názov lobby (napr. Tím Šampióni)", color = gray_text, fontSize = 14.sp)
                                    inner()
                                }
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    if (token != null && newLobbyName.isNotBlank()) {
                                        ApiClient.createLobby(
                                            token = token,
                                            name = newLobbyName.trim(),
                                            onSuccess = { obj ->
                                                val code = obj.getString("inviteCode")
                                                Toast.makeText(context, "Lobby vytvorené! Kód: $code", Toast.LENGTH_LONG).show()
                                                newLobbyName = ""
                                            },
                                            onError = { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() }
                                        )
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = white, contentColor = black),
                                border = BorderStroke(1.dp, black),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Vytvoriť Lobby", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = black)
                            }
                        }
                    }

                    // Join Lobby Box
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = white,
                        border = BorderStroke(ThemeManager.outerCardBorderWidth, ThemeManager.outerCardBorderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Pripojiť sa cez kód", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = black)
                            Spacer(modifier = Modifier.height(10.dp))
                            BasicTextField(
                                value = joinCode,
                                onValueChange = { joinCode = it.uppercase() },
                                singleLine = true,
                                textStyle = TextStyle(fontSize = 16.sp, color = black, fontWeight = FontWeight.Bold),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .border(1.dp, black, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                decorationBox = { inner ->
                                    if (joinCode.isEmpty()) Text("Zadajte 6-miestny kód (napr. X7K2P9)", color = gray_text, fontSize = 14.sp)
                                    inner()
                                }
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    if (token != null && joinCode.isNotBlank()) {
                                        ApiClient.joinLobby(
                                            token = token,
                                            code = joinCode.trim(),
                                            onSuccess = { obj ->
                                                val name = obj.getString("name")
                                                Toast.makeText(context, "Pripojený do lobby: $name", Toast.LENGTH_LONG).show()
                                                joinCode = ""
                                            },
                                            onError = { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() }
                                        )
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = white, contentColor = black),
                                border = BorderStroke(1.dp, black),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Pripojiť sa", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = black)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FriendCard(
    friend: FriendItem,
    onAddClick: (() -> Unit)?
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
            Column(modifier = Modifier.weight(1f)) {
                Text(friend.fullName, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = black)
                Text(friend.email, fontSize = 13.sp, color = gray_text)
            }

            Column(horizontalAlignment = Alignment.End) {
                Text("${friend.totalElo} Elo", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = black)
                Text(friend.rank, fontSize = 12.sp, color = gray_text)
                if (onAddClick != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onAddClick,
                        colors = ButtonDefaults.buttonColors(containerColor = white, contentColor = black),
                        border = BorderStroke(1.dp, black),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("+ Pridať", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
