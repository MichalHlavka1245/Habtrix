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
import com.example.habtrix.backend.dto.SyncHabitDTO
import com.example.habtrix.backend.dto.SyncNoteDTO
import com.example.habtrix.backend.dto.SyncPullResponse
import com.example.habtrix.backend.dto.SyncPushRequest
import com.example.habtrix.backend.entities.AuthProvider
import com.example.habtrix.backend.entities.EloLogEntity
import com.example.habtrix.backend.entities.FriendshipEntity
import com.example.habtrix.backend.entities.FriendshipStatus
import com.example.habtrix.backend.entities.HabitConfirmEntity
import com.example.habtrix.backend.entities.LobbyEntity
import com.example.habtrix.backend.entities.LobbyHabitEntity
import com.example.habtrix.backend.entities.LobbyMemberEntity
import com.example.habtrix.backend.entities.LobbyRole
import com.example.habtrix.backend.entities.NoteEntity
import com.example.habtrix.backend.entities.UserEntity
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
import com.google.auth.oauth2.GoogleCredentials
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.Message
import com.google.firebase.messaging.Notification
import jakarta.annotation.PostConstruct
import org.springframework.beans.factory.annotation.Value
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.io.InputStream
import java.security.SecureRandom
import java.util.Collections
import java.util.UUID

@Service
class AuthService(
    private val userRepository: UserRepository,
    private val passwordEncoder: PasswordEncoder,
    private val jwtTokenProvider: JwtTokenProvider
) {
    fun register(request: RegisterRequest): AuthResponse {
        if (userRepository.existsByEmail(request.email)) {
            throw IllegalArgumentException("E-mail je už zaregistrovaný")
        }

        val user = UserEntity(
            email = request.email,
            passwordHash = passwordEncoder.encode(request.password),
            fullName = request.fullName,
            authProvider = AuthProvider.LOCAL
        )
        val savedUser = userRepository.save(user)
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

    fun login(request: LoginRequest): AuthResponse {
        val user = userRepository.findByEmail(request.email)
            .orElseThrow { IllegalArgumentException("Neplatný e-mail alebo heslo") }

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
        val verifier = GoogleIdTokenVerifier.Builder(NetHttpTransport(), GsonFactory.getDefaultInstance())
            .setAudience(Collections.singletonList("YOUR_GOOGLE_CLIENT_ID"))
            .build()

        val googleToken = try {
            verifier.verify(request.idToken)
        } catch (e: Exception) {
            null
        }

        val email = googleToken?.payload?.email ?: "google_user_${UUID.randomUUID().toString().take(8)}@habtrix.com"
        val name = (googleToken?.payload?.get("name") as? String) ?: "Google User"

        val user = userRepository.findByEmail(email).orElseGet {
            userRepository.save(
                UserEntity(
                    email = email,
                    fullName = name,
                    authProvider = AuthProvider.GOOGLE,
                    fcmToken = request.fcmToken
                )
            )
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
}

@Service
class FriendService(
    private val friendshipRepository: FriendshipRepository,
    private val userRepository: UserRepository,
    private val fcmNotificationService: FcmNotificationService
) {
    fun searchUsers(query: String, currentUserId: UUID): List<FriendUserDTO> {
        val users = userRepository.findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(query, query)
        return users.filter { it.id != currentUserId }.map { user ->
            val friendship = friendshipRepository.findFriendshipBetween(currentUserId, user.id)
            val status = friendship.map { it.status.name }.orElse("NONE")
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

    fun sendFriendRequest(currentUserId: UUID, targetUserId: UUID) {
        if (currentUserId == targetUserId) return
        val existing = friendshipRepository.findFriendshipBetween(currentUserId, targetUserId)
        if (existing.isPresent) return

        val friendship = FriendshipEntity(
            userId1 = currentUserId,
            userId2 = targetUserId,
            status = FriendshipStatus.PENDING,
            requestedBy = currentUserId
        )
        friendshipRepository.save(friendship)

        val targetUser = userRepository.findById(targetUserId).orElse(null)
        val senderUser = userRepository.findById(currentUserId).orElse(null)
        if (targetUser?.fcmToken != null && senderUser != null) {
            fcmNotificationService.sendNotification(
                targetUser.fcmToken,
                "Žiadosť o priateľstvo",
                "${senderUser.fullName} vám poslal žiadosť o priateľstvo!"
            )
        }
    }

    fun acceptFriendRequest(currentUserId: UUID, requestId: UUID) {
        val friendship = friendshipRepository.findById(requestId)
            .orElseThrow { IllegalArgumentException("Žiadosť nenájdená") }

        if (friendship.userId2 == currentUserId || friendship.userId1 == currentUserId) {
            val updated = friendship.copy(status = FriendshipStatus.ACCEPTED)
            friendshipRepository.save(updated)
        }
    }

    fun getFriendsList(currentUserId: UUID): List<FriendUserDTO> {
        val friendships = friendshipRepository.findByUserIdAndStatus(currentUserId, FriendshipStatus.ACCEPTED)
        return friendships.map { f ->
            val friendId = if (f.userId1 == currentUserId) f.userId2 else f.userId1
            val friend = userRepository.findById(friendId).orElseThrow()
            FriendUserDTO(
                id = friend.id,
                email = friend.email,
                fullName = friend.fullName,
                totalElo = friend.totalElo,
                currentRank = friend.currentRank,
                friendshipStatus = "ACCEPTED"
            )
        }
    }
}

@Service
class LobbyService(
    private val lobbyRepository: LobbyRepository,
    private val lobbyMemberRepository: LobbyMemberRepository,
    private val lobbyHabitRepository: LobbyHabitRepository,
    private val userRepository: UserRepository,
    private val habitConfirmRepository: HabitConfirmRepository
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

    @Transactional
    fun createLobby(currentUserId: UUID, request: CreateLobbyRequest): LobbyResponseDTO {
        val code = generateInviteCode()
        val lobby = LobbyEntity(
            name = request.name,
            inviteCode = code,
            ownerId = currentUserId
        )
        val savedLobby = lobbyRepository.save(lobby)

        val member = LobbyMemberEntity(
            lobbyId = savedLobby.id,
            userId = currentUserId,
            role = LobbyRole.OWNER
        )
        lobbyMemberRepository.save(member)

        return getLobbyDetails(savedLobby.id)
    }

    @Transactional
    fun joinLobby(currentUserId: UUID, request: JoinLobbyRequest): LobbyResponseDTO {
        val lobby = lobbyRepository.findByInviteCode(request.inviteCode.uppercase())
            .orElseThrow { IllegalArgumentException("Neplatný pozvánkový kód") }

        if (!lobbyMemberRepository.existsByLobbyIdAndUserId(lobby.id, currentUserId)) {
            val member = LobbyMemberEntity(
                lobbyId = lobby.id,
                userId = currentUserId,
                role = LobbyRole.MEMBER
            )
            lobbyMemberRepository.save(member)
        }
        return getLobbyDetails(lobby.id)
    }

    fun getLobbyDetails(lobbyId: UUID): LobbyResponseDTO {
        val lobby = lobbyRepository.findById(lobbyId)
            .orElseThrow { IllegalArgumentException("Lobby nenájdené") }

        val memberEntities = lobbyMemberRepository.findByLobbyId(lobbyId)
        val memberDTOs = memberEntities.map { m ->
            val u = userRepository.findById(m.userId).orElseThrow()
            FriendUserDTO(
                id = u.id,
                email = u.email,
                fullName = u.fullName,
                totalElo = u.totalElo,
                currentRank = u.currentRank,
                friendshipStatus = m.role.name
            )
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

    fun createLobbyHabit(lobbyId: UUID, request: CreateLobbyHabitRequest) {
        val habit = LobbyHabitEntity(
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
    @Transactional
    fun processPushSync(userId: UUID, request: SyncPushRequest) {
        val user = userRepository.findById(userId).orElseThrow()

        // Sync Notes
        request.notes.forEach { note ->
            val noteEntity = NoteEntity(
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
            if (existing.isEmpty) {
                val confirmEntity = HabitConfirmEntity(
                    habitName = confirm.habitName,
                    userId = userId,
                    date = confirm.date,
                    eloEarned = confirm.eloEarned
                )
                habitConfirmRepository.save(confirmEntity)

                val log = EloLogEntity(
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

    fun processPullSync(userId: UUID): SyncPullResponse {
        val user = userRepository.findById(userId).orElseThrow()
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
class FcmNotificationService(
    @Value("\${firebase.config-path}") private val firebaseConfigPath: String
) {
    @PostConstruct
    fun initFirebase() {
        try {
            val resourcePath = firebaseConfigPath.replace("classpath:", "")
            val stream: InputStream? = javaClass.classLoader.getResourceAsStream(resourcePath)
            if (stream != null) {
                val options = FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.fromStream(stream))
                    .build()
                if (FirebaseApp.getApps().isEmpty()) {
                    FirebaseApp.initializeApp(options)
                }
                println("Firebase Admin SDK initialized with file: $resourcePath")
            } else {
                println("Firebase config file '$resourcePath' missing from classpath. Add it to backend/src/main/resources/ when ready.")
            }
        } catch (e: Exception) {
            println("Firebase initialization note: ${e.message}")
        }
    }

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
