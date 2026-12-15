package com.example.habtrix.backend.repositories

import com.example.habtrix.backend.entities.EloLogDocument
import com.example.habtrix.backend.entities.FriendshipDocument
import com.example.habtrix.backend.entities.HabitConfirmDocument
import com.example.habtrix.backend.entities.LobbyDocument
import com.example.habtrix.backend.entities.LobbyHabitDocument
import com.example.habtrix.backend.entities.LobbyMemberDocument
import com.example.habtrix.backend.entities.NoteDocument
import com.example.habtrix.backend.entities.UserDocument
import com.google.cloud.firestore.Firestore
import org.springframework.stereotype.Repository

@Repository
class UserRepository(private val firestore: Firestore) {
    private val collectionName = "users"

    fun findById(id: String): UserDocument? {
        val doc = firestore.collection(collectionName).document(id).get().get()
        return if (doc.exists()) doc.toObject(UserDocument::class.java) else null
    }

    fun findByEmail(email: String): UserDocument? {
        val query = firestore.collection(collectionName).whereEqualTo("email", email).get().get()
        return if (!query.isEmpty) query.documents[0].toObject(UserDocument::class.java) else null
    }

    fun findByFriendTag(tag: String): UserDocument? {
        val query = firestore.collection(collectionName).whereEqualTo("friendTag", tag).limit(1).get().get()
        return if (!query.isEmpty) query.documents[0].toObject(UserDocument::class.java) else null
    }

    fun findAll(): List<UserDocument> =
        firestore.collection(collectionName).get().get().documents.mapNotNull { it.toObject(UserDocument::class.java) }

    fun existsByEmail(email: String): Boolean {
        return findByEmail(email) != null
    }

    fun save(user: UserDocument): UserDocument {
        val docRef = if (user.id.isBlank()) firestore.collection(collectionName).document() else firestore.collection(collectionName).document(user.id)
        val finalUser = user.copy(id = docRef.id)
        docRef.set(finalUser).get()
        return finalUser
    }

    fun searchUsers(queryStr: String, excludeUserId: String): List<UserDocument> {
        val snapshot = firestore.collection(collectionName).get().get()
        val q = queryStr.lowercase()
        return snapshot.documents.mapNotNull { it.toObject(UserDocument::class.java) }
            .filter { it.id != excludeUserId && (it.fullName.lowercase().contains(q) || it.email.lowercase().contains(q)) }
    }
}

@Repository
class FriendshipRepository(private val firestore: Firestore) {
    private val collectionName = "friendships"

    fun findById(id: String): FriendshipDocument? {
        val doc = firestore.collection(collectionName).document(id).get().get()
        return if (doc.exists()) doc.toObject(FriendshipDocument::class.java) else null
    }

    fun save(friendship: FriendshipDocument): FriendshipDocument {
        val docRef = if (friendship.id.isBlank()) firestore.collection(collectionName).document() else firestore.collection(collectionName).document(friendship.id)
        val finalDoc = friendship.copy(id = docRef.id)
        docRef.set(finalDoc).get()
        return finalDoc
    }

    fun findByUserIdAndStatus(userId: String, status: String): List<FriendshipDocument> {
        val snapshot = firestore.collection(collectionName)
            .whereEqualTo("status", status)
            .get().get()

        return snapshot.documents.mapNotNull { it.toObject(FriendshipDocument::class.java) }
            .filter { it.userId1 == userId || it.userId2 == userId }
    }

    fun findBetweenUsers(u1: String, u2: String): FriendshipDocument? {
        fun query(a: String, b: String) = firestore.collection(collectionName)
            .whereEqualTo("userId1", a)
            .whereEqualTo("userId2", b)
            .limit(1)
            .get().get()
            .documents.firstOrNull()?.toObject(FriendshipDocument::class.java)
        return query(u1, u2) ?: query(u2, u1)
    }

    /** Žiadosti čakajúce na [userId] (on je príjemca = userId2). */
    fun findPendingIncoming(userId: String): List<FriendshipDocument> =
        firestore.collection(collectionName)
            .whereEqualTo("userId2", userId)
            .whereEqualTo("status", "PENDING")
            .get().get()
            .documents.mapNotNull { it.toObject(FriendshipDocument::class.java) }

    fun delete(id: String) {
        firestore.collection(collectionName).document(id).delete().get()
    }
}

@Repository
class LobbyRepository(private val firestore: Firestore) {
    private val collectionName = "lobbies"

    fun findById(id: String): LobbyDocument? {
        val doc = firestore.collection(collectionName).document(id).get().get()
        return if (doc.exists()) doc.toObject(LobbyDocument::class.java) else null
    }

    fun findByInviteCode(inviteCode: String): LobbyDocument? {
        val query = firestore.collection(collectionName).whereEqualTo("inviteCode", inviteCode).get().get()
        return if (!query.isEmpty) query.documents[0].toObject(LobbyDocument::class.java) else null
    }

    fun save(lobby: LobbyDocument): LobbyDocument {
        val docRef = if (lobby.id.isBlank()) firestore.collection(collectionName).document() else firestore.collection(collectionName).document(lobby.id)
        val finalDoc = lobby.copy(id = docRef.id)
        docRef.set(finalDoc).get()
        return finalDoc
    }
}

@Repository
class LobbyMemberRepository(private val firestore: Firestore) {
    private val collectionName = "lobby_members"

    fun findByLobbyId(lobbyId: String): List<LobbyMemberDocument> {
        val query = firestore.collection(collectionName).whereEqualTo("lobbyId", lobbyId).get().get()
        return query.documents.mapNotNull { it.toObject(LobbyMemberDocument::class.java) }
    }

    fun findByUserId(userId: String): List<LobbyMemberDocument> {
        val query = firestore.collection(collectionName).whereEqualTo("userId", userId).get().get()
        return query.documents.mapNotNull { it.toObject(LobbyMemberDocument::class.java) }
    }

    fun existsByLobbyIdAndUserId(lobbyId: String, userId: String): Boolean {
        val query = firestore.collection(collectionName)
            .whereEqualTo("lobbyId", lobbyId)
            .whereEqualTo("userId", userId)
            .get().get()
        return !query.isEmpty
    }

    fun save(member: LobbyMemberDocument): LobbyMemberDocument {
        val docRef = if (member.id.isBlank()) firestore.collection(collectionName).document() else firestore.collection(collectionName).document(member.id)
        val finalDoc = member.copy(id = docRef.id)
        docRef.set(finalDoc).get()
        return finalDoc
    }
}

@Repository
class LobbyHabitRepository(private val firestore: Firestore) {
    private val collectionName = "lobby_habits"

    fun findByLobbyId(lobbyId: String): List<LobbyHabitDocument> {
        val query = firestore.collection(collectionName).whereEqualTo("lobbyId", lobbyId).get().get()
        return query.documents.mapNotNull { it.toObject(LobbyHabitDocument::class.java) }
    }

    fun save(habit: LobbyHabitDocument): LobbyHabitDocument {
        val docRef = if (habit.id.isBlank()) firestore.collection(collectionName).document() else firestore.collection(collectionName).document(habit.id)
        val finalDoc = habit.copy(id = docRef.id)
        docRef.set(finalDoc).get()
        return finalDoc
    }
}

@Repository
class HabitConfirmRepository(private val firestore: Firestore) {
    private val collectionName = "habit_confirms"

    fun findByHabitNameAndUserIdAndDate(habitName: String, userId: String, date: String): HabitConfirmDocument? {
        val query = firestore.collection(collectionName)
            .whereEqualTo("habitName", habitName)
            .whereEqualTo("userId", userId)
            .whereEqualTo("date", date)
            .get().get()
        return if (!query.isEmpty) query.documents[0].toObject(HabitConfirmDocument::class.java) else null
    }

    fun save(confirm: HabitConfirmDocument): HabitConfirmDocument {
        val docRef = if (confirm.id.isBlank()) firestore.collection(collectionName).document() else firestore.collection(collectionName).document(confirm.id)
        val finalDoc = confirm.copy(id = docRef.id)
        docRef.set(finalDoc).get()
        return finalDoc
    }
}

@Repository
class NoteRepository(private val firestore: Firestore) {
    private val collectionName = "notes"

    fun findByUserId(userId: String): List<NoteDocument> {
        val query = firestore.collection(collectionName).whereEqualTo("userId", userId).get().get()
        return query.documents.mapNotNull { it.toObject(NoteDocument::class.java) }
    }

    fun save(note: NoteDocument): NoteDocument {
        val docRef = if (note.id.isBlank()) firestore.collection(collectionName).document() else firestore.collection(collectionName).document(note.id)
        val finalDoc = note.copy(id = docRef.id)
        docRef.set(finalDoc).get()
        return finalDoc
    }
}

@Repository
class EloLogRepository(private val firestore: Firestore) {
    private val collectionName = "elo_logs"

    fun save(log: EloLogDocument): EloLogDocument {
        val docRef = if (log.id.isBlank()) firestore.collection(collectionName).document() else firestore.collection(collectionName).document(log.id)
        val finalDoc = log.copy(id = docRef.id)
        docRef.set(finalDoc).get()
        return finalDoc
    }
}
