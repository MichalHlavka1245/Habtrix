package com.example.habtrix.UI

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.habtrix.Network.ApiClient
import com.example.habtrix.resources.Res
import com.example.habtrix.resources.back
import org.jetbrains.compose.resources.painterResource
import org.json.JSONObject

/** Detail lobby tak, ako ho vracia backend (GET /api/v1/lobbies/{id}). */
data class LobbyDetail(
    val id: String,
    val name: String,
    val inviteCode: String,
    val ownerId: String,
    val sharedElo: Int,
    val currentRank: String,
    val sharedStreak: Int,
    val members: List<LobbyMember>
)

data class LobbyMember(
    val id: String,
    val fullName: String,
    val friendTag: String,
    val totalElo: Int,
    val rank: String,
    /** OWNER alebo MEMBER */
    val role: String
)

fun parseLobbyDetail(obj: JSONObject): LobbyDetail {
    val membersJson = obj.optJSONArray("members")
    val members = (0 until (membersJson?.length() ?: 0)).map { i ->
        val m = membersJson!!.getJSONObject(i)
        LobbyMember(
            id = m.optString("id"),
            fullName = m.optString("fullName"),
            friendTag = m.optString("friendTag"),
            totalElo = m.optInt("totalElo", 0),
            rank = m.optString("currentRank", "Bronze 1"),
            role = m.optString("friendshipStatus", "MEMBER")
        )
    }
    return LobbyDetail(
        id = obj.optString("id"),
        name = obj.optString("name"),
        inviteCode = obj.optString("inviteCode"),
        ownerId = obj.optString("ownerId"),
        sharedElo = obj.optInt("sharedElo", 0),
        currentRank = obj.optString("currentRank", "Bronze 1"),
        sharedStreak = obj.optInt("sharedStreak", 0),
        members = members.sortedBy { if (it.role == "OWNER") 0 else 1 }
    )
}

/**
 * Obrazovka jedného lobby – zobrazí sa hneď po vytvorení alebo pripojení.
 * [initial] = dáta, ktoré už prišli z create/join, aby sa nič nečakalo na sieť.
 */
@Composable
fun LobbyDetailScreen(
    lobbyId: String,
    initial: LobbyDetail? = null,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val token = remember(context) { ApiClient.getAuthToken(context) }
    var lobby by remember(lobbyId) { mutableStateOf(initial) }
    var error by remember(lobbyId) { mutableStateOf<String?>(null) }

    fun reload() {
        if (token == null) return
        ApiClient.getLobbyDetails(
            token = token,
            lobbyId = lobbyId,
            onSuccess = { lobby = parseLobbyDetail(it); error = null },
            onError = { error = it }
        )
    }

    LaunchedEffect(lobbyId) { reload() }
    // Systémové „späť“ vráti do zoznamu lobby namiesto zatvorenia appky
    BackHandler(onBack = onBackClick)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ThemeManager.screenBgColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick) {
                    Icon(
                        painter = painterResource(Res.drawable.back),
                        contentDescription = "Späť",
                        tint = ThemeManager.iconColor,
                        modifier = Modifier.size(36.dp)
                    )
                }
                Text(
                    text = lobby?.name ?: "Lobby",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = ThemeManager.textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                ThemeToggleButton()
            }

            val current = lobby
            if (current == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(error ?: "Načítavam lobby…", fontSize = 16.sp, color = if (error != null) red else gray_text)
                }
                return@Column
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    InviteCodeCard(
                        code = current.inviteCode,
                        onCopy = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Habtrix lobby", current.inviteCode))
                            Toast.makeText(context, "Kód skopírovaný: ${current.inviteCode}", Toast.LENGTH_SHORT).show()
                        }
                    )
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatBox("Spoločné Elo", current.sharedElo.toString(), Modifier.weight(1f))
                        StatBox("Rank", current.currentRank, Modifier.weight(1f))
                        StatBox("Streak", "${current.sharedStreak} 🔥", Modifier.weight(1f))
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Členovia (${current.members.size})",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = ThemeManager.textColor
                        )
                        Button(
                            onClick = { reload() },
                            colors = ButtonDefaults.buttonColors(containerColor = white, contentColor = black),
                            border = BorderStroke(1.dp, black),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Obnoviť", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                items(current.members, key = { it.id }) { member ->
                    MemberCard(member)
                }

                if (current.members.size < 2) {
                    item {
                        Text(
                            "Zatiaľ si tu sám. Pošli kamarátom kód ${current.inviteCode} – " +
                                "pripoja sa v Priatelia → Hra v Lobby → Pripojiť sa cez kód.",
                            fontSize = 14.sp,
                            color = gray_text,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InviteCodeCard(code: String, onCopy: () -> Unit) {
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
                Text("Pozývací kód", fontSize = 13.sp, color = gray_text)
                Text(code, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = black, letterSpacing = 4.sp)
                Text("Kamaráti sa ním pripoja do lobby", fontSize = 12.sp, color = gray_text)
            }
            Button(
                onClick = onCopy,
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
private fun StatBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = white,
        border = BorderStroke(1.dp, black),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, fontSize = 12.sp, color = gray_text)
            Spacer(Modifier.height(2.dp))
            Text(value, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = black, maxLines = 1)
        }
    }
}

@Composable
private fun MemberCard(member: LobbyMember) {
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
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(member.fullName, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = black)
                if (member.friendTag.isNotBlank()) Text(member.friendTag, fontSize = 13.sp, color = gray_text)
            }
            Column(horizontalAlignment = Alignment.End) {
                if (member.role == "OWNER") {
                    Text("Zakladateľ", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = black)
                }
                Text("${member.totalElo} Elo · ${member.rank}", fontSize = 13.sp, color = gray_text)
            }
        }
    }
}
