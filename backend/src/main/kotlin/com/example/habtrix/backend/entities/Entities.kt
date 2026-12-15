package com.example.habtrix.backend.entities

enum class AuthProvider { LOCAL, GOOGLE, FIREBASE }
enum class FriendshipStatus { PENDING, ACCEPTED, DECLINED, BLOCKED }
enum class LobbyRole { OWNER, MEMBER }

data class UserDocument(
    var id: String = "",
    var email: String = "",
    var passwordHash: String? = null,
    var fullName: String = "",
    var profilePictureUrl: String? = null,
    var authProvider: String = AuthProvider.LOCAL.name,
    var totalElo: Int = 0,
    var currentRank: String = "Bronze 1",
    var fcmToken: String? = null,
    /** Verejný identifikátor na pridanie priateľa, napr. "jozko#4821" (vždy malými písmenami). */
    var friendTag: String? = null,
    var createdAt: Long = System.currentTimeMillis()
)

data class FriendshipDocument(
    var id: String = "",
    var userId1: String = "",
    var userId2: String = "",
    var status: String = FriendshipStatus.PENDING.name,
    var requestedBy: String = "",
    var createdAt: Long = System.currentTimeMillis()
)

data class LobbyDocument(
    var id: String = "",
    var name: String = "",
    var inviteCode: String = "",
    var ownerId: String = "",
    var sharedElo: Int = 0,
    var currentRank: String = "Bronze 1",
    var sharedStreak: Int = 0,
    var createdAt: Long = System.currentTimeMillis()
)

data class LobbyMemberDocument(
    var id: String = "",
    var lobbyId: String = "",
    var userId: String = "",
    var role: String = LobbyRole.MEMBER.name,
    var joinedAt: Long = System.currentTimeMillis()
)

data class LobbyHabitDocument(
    var id: String = "",
    var lobbyId: String = "",
    var name: String = "",
    var type: String = "Návyk",
    var elo: Int = 0,
    var streak: Int = 0,
    var createdAt: Long = System.currentTimeMillis()
)

data class HabitConfirmDocument(
    var id: String = "",
    var habitName: String = "",
    var userId: String = "",
    var date: String = "",
    var eloEarned: Int = 100,
    var createdAt: Long = System.currentTimeMillis()
)

data class NoteDocument(
    var id: String = "",
    var userId: String = "",
    var title: String = "",
    var content: String = "",
    var timestamp: Long = System.currentTimeMillis()
)

data class EloLogDocument(
    var id: String = "",
    var userId: String = "",
    var habitName: String? = null,
    var eloDelta: Int = 0,
    var timestamp: Long = System.currentTimeMillis()
)
