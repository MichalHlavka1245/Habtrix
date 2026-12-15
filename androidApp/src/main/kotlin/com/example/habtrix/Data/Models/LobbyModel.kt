package com.example.habtrix.Data.Models

import android.content.Context
import com.example.habtrix.Network.ApiClient
import com.example.habtrix.UI.FriendItem
import com.example.habtrix.UI.LobbyItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

// MVI State
data class LobbyState(
    val isLoading: Boolean = false,
    val friendsList: List<FriendItem> = emptyList(),
    val searchResults: List<FriendItem> = emptyList(),
    val lobbiesList: List<LobbyItem> = emptyList(),
    val errorMessage: String? = null,
    val successMessage: String? = null
)

// MVI Intent
sealed class LobbyIntent {
    data class CreateLobby(val name: String) : LobbyIntent()
    data class JoinLobby(val inviteCode: String) : LobbyIntent()
    data class SearchFriends(val query: String) : LobbyIntent()
    data class SendFriendRequest(val targetUserId: String) : LobbyIntent()
    object LoadFriendsList : LobbyIntent()
}

class LobbyModel(private val context: Context) {
    private val _state = MutableStateFlow(LobbyState())
    val state: StateFlow<LobbyState> = _state.asStateFlow()

    fun processIntent(intent: LobbyIntent) {
        when (intent) {
            is LobbyIntent.LoadFriendsList -> loadFriendsList()
            is LobbyIntent.SearchFriends -> searchFriends(intent.query)
            is LobbyIntent.SendFriendRequest -> sendFriendRequest(intent.targetUserId)
            is LobbyIntent.CreateLobby -> createLobby(intent.name)
            is LobbyIntent.JoinLobby -> joinLobby(intent.inviteCode)
        }
    }

    private fun getToken(): String? = ApiClient.getAuthToken(context)

    private fun loadFriendsList() {
        val token = getToken() ?: return
        _state.value = _state.value.copy(isLoading = true, errorMessage = null)
        ApiClient.getFriendsList(
            token = token,
            onSuccess = { array ->
                val list = parseFriendsArray(array)
                _state.value = _state.value.copy(
                    isLoading = false,
                    friendsList = list
                )
            },
            onError = { msg ->
                _state.value = _state.value.copy(isLoading = false, errorMessage = msg)
            }
        )
    }

    private fun searchFriends(query: String) {
        val token = getToken() ?: return
        if (query.isBlank()) return
        _state.value = _state.value.copy(isLoading = true, errorMessage = null)
        ApiClient.searchFriends(
            token = token,
            query = query,
            onSuccess = { array ->
                val list = parseFriendsArray(array)
                _state.value = _state.value.copy(
                    isLoading = false,
                    searchResults = list
                )
            },
            onError = { msg ->
                _state.value = _state.value.copy(isLoading = false, errorMessage = msg)
            }
        )
    }

    private fun sendFriendRequest(targetUserId: String) {
        val token = getToken() ?: return
        ApiClient.sendFriendRequest(
            token = token,
            targetUserId = targetUserId,
            onSuccess = { message ->
                _state.value = _state.value.copy(successMessage = message)
            },
            onError = { msg ->
                _state.value = _state.value.copy(errorMessage = msg)
            }
        )
    }

    private fun createLobby(name: String) {
        val token = getToken() ?: return
        if (name.isBlank()) return
        _state.value = _state.value.copy(isLoading = true, errorMessage = null)
        ApiClient.createLobby(
            token = token,
            name = name,
            onSuccess = { obj ->
                val code = obj.optString("inviteCode", "")
                _state.value = _state.value.copy(
                    isLoading = false,
                    successMessage = "Lobby $name vytvorené! Kód: $code"
                )
            },
            onError = { msg ->
                _state.value = _state.value.copy(isLoading = false, errorMessage = msg)
            }
        )
    }

    private fun joinLobby(inviteCode: String) {
        val token = getToken() ?: return
        if (inviteCode.isBlank()) return
        _state.value = _state.value.copy(isLoading = true, errorMessage = null)
        ApiClient.joinLobby(
            token = token,
            code = inviteCode,
            onSuccess = { obj ->
                val name = obj.optString("name", "")
                _state.value = _state.value.copy(
                    isLoading = false,
                    successMessage = "Pripojený do lobby $name"
                )
            },
            onError = { msg ->
                _state.value = _state.value.copy(isLoading = false, errorMessage = msg)
            }
        )
    }

    private fun parseFriendsArray(array: JSONArray): List<FriendItem> {
        val list = mutableListOf<FriendItem>()
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            list.add(
                FriendItem(
                    id = obj.optString("id", ""),
                    fullName = obj.optString("fullName", ""),
                    email = obj.optString("email", ""),
                    rank = obj.optString("currentRank", "Bronze 1"),
                    totalElo = obj.optInt("totalElo", 0),
                    status = obj.optString("friendshipStatus", "NONE"),
                    friendTag = obj.optString("friendTag", ""),
                    requestId = obj.optString("requestId", "").ifBlank { null }
                )
            )
        }
        return list
    }
}
