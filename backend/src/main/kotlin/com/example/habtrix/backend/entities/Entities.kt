package com.example.habtrix.backend.entities

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

enum class AuthProvider { LOCAL, GOOGLE }
enum class FriendshipStatus { PENDING, ACCEPTED, DECLINED, BLOCKED }
enum class LobbyRole { OWNER, MEMBER }

@Entity
@Table(name = "users")
data class UserEntity(
    @Id
    val id: UUID = UUID.randomUUID(),

    @Column(unique = true, nullable = false)
    val email: String = "",

    val passwordHash: String? = null,

    val fullName: String = "",

    val profilePictureUrl: String? = null,

    @Enumerated(EnumType.STRING)
    val authProvider: AuthProvider = AuthProvider.LOCAL,

    val totalElo: Int = 0,

    val currentRank: String = "Bronze 1",

    val fcmToken: String? = null,

    val createdAt: Instant = Instant.now()
)

@Entity
@Table(name = "friendships")
data class FriendshipEntity(
    @Id
    val id: UUID = UUID.randomUUID(),

    val userId1: UUID = UUID.randomUUID(),

    val userId2: UUID = UUID.randomUUID(),

    @Enumerated(EnumType.STRING)
    val status: FriendshipStatus = FriendshipStatus.PENDING,

    val requestedBy: UUID = UUID.randomUUID(),

    val createdAt: Instant = Instant.now()
)

@Entity
@Table(name = "lobbies")
data class LobbyEntity(
    @Id
    val id: UUID = UUID.randomUUID(),

    val name: String = "",

    @Column(unique = true, nullable = false)
    val inviteCode: String = "",

    val ownerId: UUID = UUID.randomUUID(),

    val sharedElo: Int = 0,

    val currentRank: String = "Bronze 1",

    val sharedStreak: Int = 0,

    val createdAt: Instant = Instant.now()
)

@Entity
@Table(name = "lobby_members")
data class LobbyMemberEntity(
    @Id
    val id: UUID = UUID.randomUUID(),

    val lobbyId: UUID = UUID.randomUUID(),

    val userId: UUID = UUID.randomUUID(),

    @Enumerated(EnumType.STRING)
    val role: LobbyRole = LobbyRole.MEMBER,

    val joinedAt: Instant = Instant.now()
)

@Entity
@Table(name = "lobby_habits")
data class LobbyHabitEntity(
    @Id
    val id: UUID = UUID.randomUUID(),

    val lobbyId: UUID = UUID.randomUUID(),

    val name: String = "",

    val type: String = "Návyk",

    val elo: Int = 0,

    val streak: Int = 0,

    val createdAt: Instant = Instant.now()
)

@Entity
@Table(name = "habit_confirms")
data class HabitConfirmEntity(
    @Id
    val id: UUID = UUID.randomUUID(),

    val habitName: String = "",

    val userId: UUID = UUID.randomUUID(),

    val date: String = "",

    val eloEarned: Int = 100,

    val createdAt: Instant = Instant.now()
)

@Entity
@Table(name = "notes")
data class NoteEntity(
    @Id
    val id: UUID = UUID.randomUUID(),

    val userId: UUID = UUID.randomUUID(),

    val title: String = "",

    val content: String = "",

    val timestamp: Long = System.currentTimeMillis()
)

@Entity
@Table(name = "elo_logs")
data class EloLogEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    val userId: UUID = UUID.randomUUID(),

    val habitName: String? = null,

    val eloDelta: Int = 0,

    val timestamp: Long = System.currentTimeMillis()
)
