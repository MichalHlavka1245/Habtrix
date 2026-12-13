package com.example.habtrix.backend.repositories

import com.example.habtrix.backend.entities.EloLogEntity
import com.example.habtrix.backend.entities.FriendshipEntity
import com.example.habtrix.backend.entities.FriendshipStatus
import com.example.habtrix.backend.entities.HabitConfirmEntity
import com.example.habtrix.backend.entities.LobbyEntity
import com.example.habtrix.backend.entities.LobbyHabitEntity
import com.example.habtrix.backend.entities.LobbyMemberEntity
import com.example.habtrix.backend.entities.NoteEntity
import com.example.habtrix.backend.entities.UserEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import java.util.Optional
import java.util.UUID

@Repository
interface UserRepository : JpaRepository<UserEntity, UUID> {
    fun findByEmail(email: String): Optional<UserEntity>
    fun existsByEmail(email: String): Boolean
    fun findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(nameQuery: String, emailQuery: String): List<UserEntity>
}

@Repository
interface FriendshipRepository : JpaRepository<FriendshipEntity, UUID> {
    @Query("""
        SELECT f FROM FriendshipEntity f 
        WHERE (f.userId1 = :userId OR f.userId2 = :userId) AND f.status = :status
    """)
    fun findByUserIdAndStatus(userId: UUID, status: FriendshipStatus): List<FriendshipEntity>

    @Query("""
        SELECT f FROM FriendshipEntity f 
        WHERE ((f.userId1 = :u1 AND f.userId2 = :u2) OR (f.userId1 = :u2 AND f.userId2 = :u1))
    """)
    fun findFriendshipBetween(u1: UUID, u2: UUID): Optional<FriendshipEntity>
}

@Repository
interface LobbyRepository : JpaRepository<LobbyEntity, UUID> {
    fun findByInviteCode(inviteCode: String): Optional<LobbyEntity>
}

@Repository
interface LobbyMemberRepository : JpaRepository<LobbyMemberEntity, UUID> {
    fun findByLobbyId(lobbyId: UUID): List<LobbyMemberEntity>
    fun findByUserId(userId: UUID): List<LobbyMemberEntity>
    fun existsByLobbyIdAndUserId(lobbyId: UUID, userId: UUID): Boolean
}

@Repository
interface LobbyHabitRepository : JpaRepository<LobbyHabitEntity, UUID> {
    fun findByLobbyId(lobbyId: UUID): List<LobbyHabitEntity>
}

@Repository
interface HabitConfirmRepository : JpaRepository<HabitConfirmEntity, UUID> {
    fun findByHabitNameAndUserIdAndDate(habitName: String, userId: UUID, date: String): Optional<HabitConfirmEntity>
}

@Repository
interface NoteRepository : JpaRepository<NoteEntity, UUID> {
    fun findByUserIdOrderByTimestampDesc(userId: UUID): List<NoteEntity>
}

@Repository
interface EloLogRepository : JpaRepository<EloLogEntity, Long> {
    fun findByUserIdAndTimestampGreaterThanEqual(userId: UUID, timestamp: Long): List<EloLogEntity>
}
