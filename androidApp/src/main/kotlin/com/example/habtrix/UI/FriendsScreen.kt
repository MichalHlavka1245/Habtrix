package com.example.habtrix.UI

import android.content.ClipData
import android.content.ClipboardManager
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
    /** NONE, PENDING_SENT, PENDING_RECEIVED, ACCEPTED */
    val status: String,
    val friendTag: String = "",
    val requestId: String? = null
)

data class FriendRequestItem(
    val requestId: String,
    val from: FriendItem
)

fun parseFriendItem(obj: JSONObject) = FriendItem(
    id = obj.optString("id", ""),
    fullName = obj.optString("fullName", ""),
    email = obj.optString("email", ""),
    rank = obj.optString("currentRank", "Bronze 1"),
    totalElo = obj.optInt("totalElo", 0),
    status = obj.optString("friendshipStatus", "NONE"),
    friendTag = obj.optString("friendTag", ""),
    requestId = obj.optString("requestId", "").ifBlank { null }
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
    onBackClick: () -> Unit = {},
    /** 0 = Priatelia, 1 = Hra v Lobby */
    initialTab: Int = 0
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(initialTab) } // 0 = Priatelia, 1 = Lobby
    /** Otvorené lobby – po vytvorení/pripojení sa sem rovno prepneme. */
    var openLobby by remember { mutableStateOf<LobbyDetail?>(null) }

    val friendsList = remember { mutableStateListOf<FriendItem>() }
    val searchResults = remember { mutableStateListOf<FriendItem>() }
    val incomingRequests = remember { mutableStateListOf<FriendRequestItem>() }
    val lobbyList = remember { mutableStateListOf<LobbyDetail>() }

    var searchQuery by remember { mutableStateOf("") }
    var newLobbyName by remember { mutableStateOf("") }
    var joinCode by remember { mutableStateOf("") }
    var myTag by remember { mutableStateOf("") }

    val token = remember(context) { ApiClient.getAuthToken(context) }
    val toast: (String) -> Unit = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }

    fun loadFriends() {
        if (token == null) return
        ApiClient.getFriendsList(
            token = token,
            onSuccess = { array ->
                friendsList.clear()
                for (i in 0 until array.length()) friendsList.add(parseFriendItem(array.getJSONObject(i)))
            },
            onError = toast
        )
        ApiClient.getIncomingFriendRequests(
            token = token,
            onSuccess = { array ->
                incomingRequests.clear()
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    incomingRequests.add(
                        FriendRequestItem(obj.getString("requestId"), parseFriendItem(obj.getJSONObject("from")))
                    )
                }
            },
            onError = toast
        )
    }

    fun runSearch() {
        if (token == null || searchQuery.isBlank()) return
        ApiClient.searchFriends(
            token = token,
            query = searchQuery.trim(),
            onSuccess = { array ->
                searchResults.clear()
                for (i in 0 until array.length()) searchResults.add(parseFriendItem(array.getJSONObject(i)))
                if (array.length() == 0) toast("Nikoho sme nenašli")
            },
            onError = toast
        )
    }

    /** Po každej akcii obnovíme zoznamy, aby sedeli stavy tlačidiel. */
    val afterAction: (String) -> Unit = { message ->
        toast(message)
        loadFriends()
        if (searchResults.isNotEmpty()) runSearch()
    }

    fun loadLobbies() {
        if (token == null) return
        ApiClient.getMyLobbies(
            token = token,
            onSuccess = { array ->
                lobbyList.clear()
                for (i in 0 until array.length()) lobbyList.add(parseLobbyDetail(array.getJSONObject(i)))
            },
            onError = toast
        )
    }

    LaunchedEffect(token) {
        if (token != null) {
            loadFriends()
            loadLobbies()
            ApiClient.getCurrentUser(
                token = token,
                onSuccess = { me -> myTag = me.friendTag },
                onError = { }
            )
        }
    }

    openLobby?.let { lobby ->
        LobbyDetailScreen(
            lobbyId = lobby.id,
            initial = lobby,
            onBackClick = {
                openLobby = null
                selectedTab = 1
                loadLobbies()
            }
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
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        MyTagCard(
                            tag = myTag,
                            onCopy = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Habtrix tag", myTag))
                                toast("Tag skopírovaný: $myTag")
                            }
                        )
                    }

                    item {
                        // Vyhľadanie podľa tagu (meno#1234) alebo mena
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
                                            Text("Tag (meno#1234) alebo meno", fontSize = 16.sp, color = gray_text)
                                        }
                                        inner()
                                    }
                                )

                                Button(
                                    onClick = { runSearch() },
                                    colors = ButtonDefaults.buttonColors(containerColor = white, contentColor = black),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, black)
                                ) {
                                    Text("Hľadať", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = black)
                                }
                            }
                        }
                    }

                    if (searchResults.isNotEmpty()) {
                        item { SectionTitle("Výsledky vyhľadávania") }
                        items(searchResults, key = { "s_" + it.id }) { user ->
                            val action: FriendAction? = when (user.status) {
                                "NONE" -> FriendAction("+ Pridať") {
                                    ApiClient.sendFriendRequest(token ?: return@FriendAction, user.id, afterAction, toast)
                                }
                                "PENDING_RECEIVED" -> user.requestId?.let { id ->
                                    FriendAction("Prijať") {
                                        ApiClient.acceptFriendRequest(token ?: return@FriendAction, id, afterAction, toast)
                                    }
                                }
                                "PENDING_SENT" -> FriendAction("Odoslané", enabled = false) {}
                                "ACCEPTED" -> FriendAction("Priateľ", enabled = false) {}
                                else -> null
                            }
                            FriendCard(friend = user, actions = listOfNotNull(action))
                        }
                    }

                    if (incomingRequests.isNotEmpty()) {
                        item { SectionTitle("Žiadosti o priateľstvo (${incomingRequests.size})") }
                        items(incomingRequests, key = { "r_" + it.requestId }) { request ->
                            FriendCard(
                                friend = request.from,
                                actions = listOf(
                                    FriendAction("Prijať") {
                                        ApiClient.acceptFriendRequest(token ?: return@FriendAction, request.requestId, afterAction, toast)
                                    },
                                    FriendAction("Odmietnuť") {
                                        ApiClient.declineFriendRequest(token ?: return@FriendAction, request.requestId, afterAction, toast)
                                    }
                                )
                            )
                        }
                    }

                    item { SectionTitle("Moji priatelia") }
                    if (friendsList.isEmpty()) {
                        item {
                            Text(
                                "Zatiaľ nemáte žiadnych priateľov. Pošli kamarátovi svoj tag.",
                                fontSize = 16.sp,
                                color = gray_text,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        }
                    } else {
                        items(friendsList, key = { "f_" + it.id }) { friend ->
                            FriendCard(
                                friend = friend,
                                actions = listOf(
                                    FriendAction("Odstrániť") {
                                        ApiClient.removeFriend(token ?: return@FriendAction, friend.id, afterAction, toast)
                                    }
                                )
                            )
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
                                                newLobbyName = ""
                                                toast("Lobby vytvorené!")
                                                openLobby = parseLobbyDetail(obj) // rovno do lobby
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
                                                joinCode = ""
                                                toast("Pripojený do lobby ${obj.optString("name")}")
                                                openLobby = parseLobbyDetail(obj) // rovno do lobby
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

                    // Moje lobby – ťuknutím sa otvorí
                    Text("Moje lobby", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = ThemeManager.textColor)
                    if (lobbyList.isEmpty()) {
                        Text("Zatiaľ nie si v žiadnom lobby.", fontSize = 15.sp, color = gray_text)
                    } else {
                        lobbyList.forEach { lobby ->
                            LobbyRowCard(lobby = lobby, onClick = { openLobby = lobby })
                        }
                    }
                }
            }
        }
    }
}

private class FriendAction(
    val label: String,
    val enabled: Boolean = true,
    val onClick: () -> Unit
)

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        fontSize = 17.sp,
        fontWeight = FontWeight.Bold,
        color = ThemeManager.textColor,
        modifier = Modifier.padding(top = 6.dp)
    )
}

@Composable
private fun MyTagCard(tag: String, onCopy: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = gray_gradient,
        border = BorderStroke(1.dp, black),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Tvoj tag", fontSize = 13.sp, color = gray_text)
                Text(
                    if (tag.isBlank()) "načítavam…" else tag,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = black
                )
                Text("Pošli ho kamarátovi, nech ťa pridá", fontSize = 12.sp, color = gray_text)
            }
            Button(
                onClick = onCopy,
                enabled = tag.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = white, contentColor = black),
                border = BorderStroke(1.dp, black),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Kopírovať", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun FriendCard(
    friend: FriendItem,
    actions: List<FriendAction>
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
                if (friend.friendTag.isNotBlank()) {
                    Text(friend.friendTag, fontSize = 13.sp, color = gray_text)
                }
                Text("${friend.totalElo} Elo · ${friend.rank}", fontSize = 13.sp, color = gray_text)
            }

            Column(horizontalAlignment = Alignment.End) {
                actions.forEach { action ->
                    Button(
                        onClick = action.onClick,
                        enabled = action.enabled,
                        colors = ButtonDefaults.buttonColors(containerColor = white, contentColor = black),
                        border = BorderStroke(1.dp, black),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(action.label, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun LobbyRowCard(lobby: LobbyDetail, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = gray_gradient,
        border = BorderStroke(1.dp, black),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(lobby.name, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = black)
                Text(
                    "Kód ${lobby.inviteCode} · ${lobby.members.size} " +
                        if (lobby.members.size == 1) "člen" else if (lobby.members.size in 2..4) "členovia" else "členov",
                    fontSize = 13.sp,
                    color = gray_text
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("${lobby.sharedElo} Elo", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = black)
                Text("Otvoriť ›", fontSize = 12.sp, color = gray_text)
            }
        }
    }
}
