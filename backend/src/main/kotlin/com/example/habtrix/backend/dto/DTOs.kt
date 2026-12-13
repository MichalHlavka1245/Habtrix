package com.example.habtrix.backend.dto

import java.util.UUID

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
    val userId: UUID,
    val email: String,
    val fullName: String,
    val totalElo: Int,
    val currentRank: String
)

// Friends DTOs
data class FriendUserDTO(
    val id: UUID,
    val email: String,
    val fullName: String,
    val totalElo: Int,
    val currentRank: String,
    val friendshipStatus: String
)

// Lobby DTOs
data class CreateLobbyRequest(
    val name: String
)

data class JoinLobbyRequest(
    val inviteCode: String
)

data class LobbyResponseDTO(
    val id: UUID,
    val name: String,
    val inviteCode: String,
    val ownerId: UUID,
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
    val id: UUID,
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
