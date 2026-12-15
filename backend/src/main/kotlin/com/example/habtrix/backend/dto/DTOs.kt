package com.example.habtrix.backend.dto

// Auth DTOs
data class RegisterRequest(
    val email: String,
    val password: String,
    val fullName: String
)

data class LoginRequest(
    val email: String,
    val password: String
)

data class GoogleAuthRequest(
    val idToken: String,
    val fcmToken: String? = null
)

data class AuthResponse(
    val token: String,
    val userId: String,
    val email: String,
    val fullName: String,
    val totalElo: Int,
    val currentRank: String,
    val friendTag: String = ""
)

// Friends DTOs
data class FriendUserDTO(
    val id: String,
    /** Vyplnený len pri priateľoch – cudzím ľuďom vo vyhľadávaní e-mail neukazujeme. */
    val email: String,
    val fullName: String,
    val totalElo: Int,
    val currentRank: String,
    /** NONE, PENDING_SENT, PENDING_RECEIVED, ACCEPTED (v lobby: OWNER / MEMBER). */
    val friendshipStatus: String,
    val friendTag: String = "",
    /** Id žiadosti, ak existuje (na prijatie/odmietnutie). */
    val requestId: String? = null
)

data class FriendRequestByTagRequest(
    val tag: String
)

data class FriendRequestDTO(
    val requestId: String,
    val from: FriendUserDTO,
    val createdAt: Long
)

data class MessageResponse(
    val message: String
)

// Lobby DTOs
data class CreateLobbyRequest(
    val name: String
)

data class JoinLobbyRequest(
    val inviteCode: String
)

data class LobbyResponseDTO(
    val id: String,
    val name: String,
    val inviteCode: String,
    val ownerId: String,
    val sharedElo: Int,
    val currentRank: String,
    val sharedStreak: Int,
    val members: List<FriendUserDTO>
)

data class CreateLobbyHabitRequest(
    val name: String,
    val type: String
)

// Sync DTOs (Room DB Sync)
data class SyncPushRequest(
    val habits: List<SyncHabitDTO> = emptyList(),
    val confirms: List<SyncConfirmDTO> = emptyList(),
    val notes: List<SyncNoteDTO> = emptyList()
)

data class SyncHabitDTO(
    val name: String,
    val type: String,
    val elo: Int
)

data class SyncConfirmDTO(
    val habitName: String,
    val date: String,
    val eloEarned: Int
)

data class SyncNoteDTO(
    val id: String,
    val title: String,
    val content: String,
    val timestamp: Long
)

data class SyncPullResponse(
    val totalElo: Int,
    val currentRank: String,
    val lobbies: List<LobbyResponseDTO>,
    val friends: List<FriendUserDTO>
)
