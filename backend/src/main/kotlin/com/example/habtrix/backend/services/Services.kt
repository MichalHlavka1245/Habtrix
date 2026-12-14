package com.example.habtrix.backend.services

import com.example.habtrix.backend.dto.AuthResponse
import com.example.habtrix.backend.dto.CreateLobbyHabitRequest
import com.example.habtrix.backend.dto.CreateLobbyRequest
import com.example.habtrix.backend.dto.FriendUserDTO
import com.example.habtrix.backend.dto.GoogleAuthRequest
import com.example.habtrix.backend.dto.JoinLobbyRequest
import com.example.habtrix.backend.dto.LobbyResponseDTO
import com.example.habtrix.backend.dto.LoginRequest
import com.example.habtrix.backend.dto.RegisterRequest
import com.example.habtrix.backend.dto.SyncPullResponse
import com.example.habtrix.backend.dto.SyncPushRequest
import com.example.habtrix.backend.entities.AuthProvider
import com.example.habtrix.backend.entities.EloLogDocument
import com.example.habtrix.backend.entities.FriendshipDocument
import com.example.habtrix.backend.entities.FriendshipStatus
import com.example.habtrix.backend.entities.HabitConfirmDocument
import com.example.habtrix.backend.entities.LobbyDocument
import com.example.habtrix.backend.entities.LobbyHabitDocument
import com.example.habtrix.backend.entities.LobbyMemberDocument
import com.example.habtrix.backend.entities.LobbyRole
import com.example.habtrix.backend.entities.NoteDocument
import com.example.habtrix.backend.entities.UserDocument
import com.example.habtrix.backend.repositories.EloLogRepository
import com.example.habtrix.backend.repositories.FriendshipRepository
import com.example.habtrix.backend.repositories.HabitConfirmRepository
import com.example.habtrix.backend.repositories.LobbyHabitRepository
import com.example.habtrix.backend.repositories.LobbyMemberRepository
import com.example.habtrix.backend.repositories.LobbyRepository
import com.example.habtrix.backend.repositories.NoteRepository
import com.example.habtrix.backend.repositories.UserRepository
import com.example.habtrix.backend.security.JwtTokenProvider
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserRecord
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.Message
import com.google.firebase.messaging.Notification
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import java.security.SecureRandom
import java.util.Collections
import java.util.UUID

@Service
class AuthService(
    private val userRepository: UserRepository,
    private val passwordEncoder: PasswordEncoder,
    private val jwtTokenProvider: JwtTokenProvider
) {
    private val logger = org.slf4j.LoggerFactory.getLogger(AuthService::class.java)

    fun register(request: RegisterRequest): AuthResponse {
        if (request.password.length < 6) {
            throw IllegalArgumentException("Heslo musí mať aspoň 6 znakov")
        }
        val email = normalizeEmail(request.email)
        if (email.isBlank() || !email.contains("@")) {
            throw IllegalArgumentException("Zadaj platnú e-mailovú adresu")
        }
        if (userRepository.existsByEmail(email)) {
            throw IllegalArgumentException("E-mail je už zaregistrovaný")
        }

        // Vytvoríme aj Firebase Authentication user, aby bol viditeľný v konzole
        // (Firebase Console -> Authentication -> Users). Firestore zostáva zdroj pravdy.
        val firebaseUid = createOrUpdateFirebaseAuthUser(request.copy(email = email))

        val user = UserDocument(
            id = firebaseUid, // ak sa Auth nepodarí, ostane "" a repository vygeneruje id
            email = email,
            passwordHash = passwordEncoder.encode(request.password),
            fullName = request.fullName,
            authProvider = AuthProvider.LOCAL.name
        )
        val savedUser = userRepository.save(user)
        logger.info("Registered user {} in Firestore (firebaseUid={})", savedUser.id, firebaseUid)

        val token = jwtTokenProvider.createToken(savedUser.id, savedUser.email)

        return AuthResponse(
            token = token,
            userId = savedUser.id,
            email = savedUser.email,
            fullName = savedUser.fullName,
            totalElo = savedUser.totalElo,
            currentRank = savedUser.currentRank
        )
    }

    /**
     * Best-effort: ak je v konzole zapnutý Email/Password provider, user sa objaví
     * v Authentication. Ak nie, registrácia stále prebehne do Firestore.
     */
    private fun normalizeEmail(email: String): String = email.trim().lowercase()

    private fun createOrUpdateFirebaseAuthUser(request: RegisterRequest): String {
        val auth = FirebaseAuth.getInstance()
        return try {
            auth.createUser(
                UserRecord.CreateRequest()
                    .setEmail(request.email.trim())
                    .setPassword(request.password)
                    .setDisplayName(request.fullName)
            ).uid
        } catch (e: Exception) {
            val existing = try {
                auth.getUserByEmail(request.email.trim())
            } catch (ignored: Exception) {
                null
            }
            if (existing != null) {
                try {
                    auth.updateUser(
                        UserRecord.UpdateRequest(existing.uid)
                            .setPassword(request.password)
                            .setDisplayName(request.fullName)
                    )
                } catch (ignored: Exception) {
                    logger.warn("Could not update Firebase Auth user {}: {}", existing.uid, ignored.message)
                }
                existing.uid
            } else {
                logger.warn("Firebase Auth user was not created ({}); using Firestore only.", e.message)
                ""
            }
        }
    }

    fun getProfile(userId: String): AuthResponse {
        val user = userRepository.findById(userId)
            ?: throw IllegalArgumentException("Užívateľ v databáze neexistuje – prihlásenie nie je platné")
        return AuthResponse(
            token = "",
            userId = user.id,
            email = user.email,
            fullName = user.fullName,
            totalElo = user.totalElo,
            currentRank = user.currentRank
        )
    }

    fun login(request: LoginRequest): AuthResponse {
        val user = userRepository.findByEmail(normalizeEmail(request.email))
            ?: userRepository.findByEmail(request.email.trim()) // staršie účty uložené s veľkými písmenami
            ?: throw IllegalArgumentException("Neplatný e-mail alebo heslo")

        // Užívateľ doplnený z Firebase Authentication nemá náš BCrypt hash.
        // Ak sa má prihlasovať cez appku, musí urobiť registráciu cez backend.
        if (user.authProvider == AuthProvider.FIREBASE.name && user.passwordHash == null) {
            throw IllegalArgumentException(
                "Účet je vo Firebase Authentication. Zaregistruj sa znova v appke, " +
                    "aby sa nastavilo heslo aj pre prihlásenie v appke."
            )
        }

        if (user.passwordHash == null || !passwordEncoder.matches(request.password, user.passwordHash)) {
            throw IllegalArgumentException("Neplatný e-mail alebo heslo")
        }

        val token = jwtTokenProvider.createToken(user.id, user.email)
        return AuthResponse(
            token = token,
            userId = user.id,
            email = user.email,
            fullName = user.fullName,
            totalElo = user.totalElo,
            currentRank = user.currentRank
        )
    }

    fun googleAuth(request: GoogleAuthRequest): AuthResponse {
        val email = if (request.idToken.contains("@")) {
            request.idToken
        } else {
            val verifier = try {
                GoogleIdTokenVerifier.Builder(NetHttpTransport(), GsonFactory.getDefaultInstance())
                    .setAudience(Collections.singletonList("YOUR_GOOGLE_CLIENT_ID"))
                    .build()
            } catch (e: Exception) { null }

            val googleToken = try {
                verifier?.verify(request.idToken)
            } catch (e: Exception) { null }

            googleToken?.payload?.email ?: "google_user_${UUID.randomUUID().toString().take(8)}@habtrix.com"
        }

        val name = if (email.contains("@")) email.substringBefore("@") else "Google User"

        val user = userRepository.findByEmail(email) ?: userRepository.save(
            UserDocument(
                email = email,
                fullName = name,
                authProvider = AuthProvider.GOOGLE.name,
                fcmToken = request.fcmToken
            )
        )

        val token = jwtTokenProvider.createToken(user.id, user.email)
        return AuthResponse(
            token = token,
            userId = user.id,
            email = user.email,
            fullName = user.fullName,
            totalElo = user.totalElo,
            currentRank = user.currentRank
        )
    }
}

@Service
class FriendService(
    private val friendshipRepository: FriendshipRepository,
    private val userRepository: UserRepository,
    private val fcmNotificationService: FcmNotificationService
) {
    fun searchUsers(query: String, currentUserId: String): List<FriendUserDTO> {
        val users = userRepository.searchUsers(query, currentUserId)
        return users.map { user ->
            val friendship = friendshipRepository.findBetweenUsers(currentUserId, user.id)
            val status = friendship?.status ?: "NONE"
            FriendUserDTO(
                id = user.id,
                email = user.email,
                fullName = user.fullName,
                totalElo = user.totalElo,
                currentRank = user.currentRank,
                friendshipStatus = status
            )
        }
    }

    fun sendFriendRequest(currentUserId: String, targetUserId: String) {
        if (currentUserId == targetUserId) return
        val existing = friendshipRepository.findBetweenUsers(currentUserId, targetUserId)
        if (existing != null) return

        val friendship = FriendshipDocument(
            userId1 = currentUserId,
            userId2 = targetUserId,
            status = FriendshipStatus.PENDING.name,
            requestedBy = currentUserId
        )
        friendshipRepository.save(friendship)

        val targetUser = userRepository.findById(targetUserId)
        val senderUser = userRepository.findById(currentUserId)
        if (targetUser?.fcmToken != null && senderUser != null) {
            fcmNotificationService.sendNotification(
                targetUser.fcmToken!!,
                "Žiadosť o priateľstvo",
                "${senderUser.fullName} vám poslal žiadosť o priateľstvo!"
            )
        }
    }

    fun acceptFriendRequest(currentUserId: String, requestId: String) {
        val friendship = friendshipRepository.findById(requestId)
            ?: throw IllegalArgumentException("Žiadosť nenájdená")

        if (friendship.userId2 == currentUserId || friendship.userId1 == currentUserId) {
            val updated = friendship.copy(status = FriendshipStatus.ACCEPTED.name)
            friendshipRepository.save(updated)
        }
    }

    fun getFriendsList(currentUserId: String): List<FriendUserDTO> {
        val friendships = friendshipRepository.findByUserIdAndStatus(currentUserId, FriendshipStatus.ACCEPTED.name)
        return friendships.mapNotNull { f ->
            val friendId = if (f.userId1 == currentUserId) f.userId2 else f.userId1
            val friend = userRepository.findById(friendId)
            if (friend != null) {
                FriendUserDTO(
                    id = friend.id,
                    email = friend.email,
                    fullName = friend.fullName,
                    totalElo = friend.totalElo,
                    currentRank = friend.currentRank,
                    friendshipStatus = "ACCEPTED"
                )
            } else null
        }
    }
}

@Service
class LobbyService(
    private val lobbyRepository: LobbyRepository,
    private val lobbyMemberRepository: LobbyMemberRepository,
    private val lobbyHabitRepository: LobbyHabitRepository,
    private val userRepository: UserRepository
) {
    private val random = SecureRandom()

    private fun generateInviteCode(): String {
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
        val sb = StringBuilder(6)
        for (i in 0 until 6) {
            sb.append(chars[random.nextInt(chars.length)])
        }
        return sb.toString()
    }

    fun createLobby(currentUserId: String, request: CreateLobbyRequest): LobbyResponseDTO {
        val code = generateInviteCode()
        val lobby = LobbyDocument(
            name = request.name,
            inviteCode = code,
            ownerId = currentUserId
        )
        val savedLobby = lobbyRepository.save(lobby)

        val member = LobbyMemberDocument(
            lobbyId = savedLobby.id,
            userId = currentUserId,
            role = LobbyRole.OWNER.name
        )
        lobbyMemberRepository.save(member)

        return getLobbyDetails(savedLobby.id)
    }

    fun joinLobby(currentUserId: String, request: JoinLobbyRequest): LobbyResponseDTO {
        val lobby = lobbyRepository.findByInviteCode(request.inviteCode.uppercase())
            ?: throw IllegalArgumentException("Neplatný pozvánkový kód")

        if (!lobbyMemberRepository.existsByLobbyIdAndUserId(lobby.id, currentUserId)) {
            val member = LobbyMemberDocument(
                lobbyId = lobby.id,
                userId = currentUserId,
                role = LobbyRole.MEMBER.name
            )
            lobbyMemberRepository.save(member)
        }
        return getLobbyDetails(lobby.id)
    }

    fun getLobbyDetails(lobbyId: String): LobbyResponseDTO {
        val lobby = lobbyRepository.findById(lobbyId)
            ?: throw IllegalArgumentException("Lobby nenájdené")

        val memberEntities = lobbyMemberRepository.findByLobbyId(lobbyId)
        val memberDTOs = memberEntities.mapNotNull { m ->
            val u = userRepository.findById(m.userId)
            if (u != null) {
                FriendUserDTO(
                    id = u.id,
                    email = u.email,
                    fullName = u.fullName,
                    totalElo = u.totalElo,
                    currentRank = u.currentRank,
                    friendshipStatus = m.role
                )
            } else null
        }

        return LobbyResponseDTO(
            id = lobby.id,
            name = lobby.name,
            inviteCode = lobby.inviteCode,
            ownerId = lobby.ownerId,
            sharedElo = lobby.sharedElo,
            currentRank = lobby.currentRank,
            sharedStreak = lobby.sharedStreak,
            members = memberDTOs
        )
    }

    fun createLobbyHabit(lobbyId: String, request: CreateLobbyHabitRequest) {
        val habit = LobbyHabitDocument(
            lobbyId = lobbyId,
            name = request.name,
            type = request.type
        )
        lobbyHabitRepository.save(habit)
    }
}

@Service
class SyncService(
    private val userRepository: UserRepository,
    private val noteRepository: NoteRepository,
    private val habitConfirmRepository: HabitConfirmRepository,
    private val eloLogRepository: EloLogRepository,
    private val friendService: FriendService,
    private val lobbyService: LobbyService,
    private val lobbyMemberRepository: LobbyMemberRepository
) {
    fun processPushSync(userId: String, request: SyncPushRequest) {
        val user = userRepository.findById(userId) ?: return

        // Sync Notes
        request.notes.forEach { note ->
            val noteEntity = NoteDocument(
                id = note.id,
                userId = userId,
                title = note.title,
                content = note.content,
                timestamp = note.timestamp
            )
            noteRepository.save(noteEntity)
        }

        // Sync Confirms & Elo
        var addedElo = 0
        request.confirms.forEach { confirm ->
            val existing = habitConfirmRepository.findByHabitNameAndUserIdAndDate(confirm.habitName, userId, confirm.date)
            if (existing == null) {
                val confirmEntity = HabitConfirmDocument(
                    habitName = confirm.habitName,
                    userId = userId,
                    date = confirm.date,
                    eloEarned = confirm.eloEarned
                )
                habitConfirmRepository.save(confirmEntity)

                val log = EloLogDocument(
                    userId = userId,
                    habitName = confirm.habitName,
                    eloDelta = confirm.eloEarned,
                    timestamp = System.currentTimeMillis()
                )
                eloLogRepository.save(log)
                addedElo += confirm.eloEarned
            }
        }

        if (addedElo > 0) {
            val updatedUser = user.copy(totalElo = user.totalElo + addedElo)
            userRepository.save(updatedUser)
        }
    }

    fun processPullSync(userId: String): SyncPullResponse {
        val user = userRepository.findById(userId) ?: throw IllegalArgumentException("Užívateľ nenájdený")
        val friends = friendService.getFriendsList(userId)

        val lobbyMemberships = lobbyMemberRepository.findByUserId(userId)
        val lobbies = lobbyMemberships.map { lobbyService.getLobbyDetails(it.lobbyId) }

        return SyncPullResponse(
            totalElo = user.totalElo,
            currentRank = user.currentRank,
            lobbies = lobbies,
            friends = friends
        )
    }
}

@Service
class FcmNotificationService {

    fun sendNotification(token: String, title: String, body: String) {
        try {
            if (FirebaseApp.getApps().isNotEmpty()) {
                val message = Message.builder()
                    .setToken(token)
                    .setNotification(
                        Notification.builder()
                            .setTitle(title)
                            .setBody(body)
                            .build()
                    )
                    .build()
                FirebaseMessaging.getInstance().send(message)
            }
        } catch (e: Exception) {
            println("Failed to send FCM notification: ${e.message}")
        }
    }
}
