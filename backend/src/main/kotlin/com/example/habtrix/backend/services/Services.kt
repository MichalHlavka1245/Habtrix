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
import com.example.habtrix.backend.entities.HabitConfirmDocument
import com.example.habtrix.backend.entities.LobbyDocument
import com.example.habtrix.backend.entities.LobbyHabitDocument
import com.example.habtrix.backend.entities.LobbyMemberDocument
import com.example.habtrix.backend.entities.LobbyRole
import com.example.habtrix.backend.entities.NoteDocument
import com.example.habtrix.backend.entities.UserDocument
import com.example.habtrix.backend.repositories.EloLogRepository
import com.example.habtrix.backend.repositories.HabitConfirmRepository
import com.example.habtrix.backend.repositories.LobbyHabitRepository
import com.example.habtrix.backend.repositories.LobbyMemberRepository
import com.example.habtrix.backend.repositories.LobbyRepository
import com.example.habtrix.backend.repositories.NoteRepository
import com.example.habtrix.backend.repositories.UserRepository
import com.example.habtrix.backend.security.JwtTokenProvider
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserRecord
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.Message
import com.google.firebase.messaging.Notification
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import java.security.SecureRandom

@Service
class AuthService(
    private val userRepository: UserRepository,
    private val passwordEncoder: PasswordEncoder,
    private val jwtTokenProvider: JwtTokenProvider,
    private val friendTagService: FriendTagService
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

        return authResponse(savedUser, token)
    }

    /**
     * Best-effort: ak je v konzole zapnutý Email/Password provider, user sa objaví
     * v Authentication. Ak nie, registrácia stále prebehne do Firestore.
     */
    private fun normalizeEmail(email: String): String = email.trim().lowercase()

    /** Každá odpoveď nesie aj friendTag – starší užívatelia ho dostanú pri prvom prihlásení. */
    private fun authResponse(user: UserDocument, token: String): AuthResponse {
        val tagged = friendTagService.ensureTag(user)
        return AuthResponse(
            token = token,
            userId = tagged.id,
            email = tagged.email,
            fullName = tagged.fullName,
            totalElo = tagged.totalElo,
            currentRank = tagged.currentRank,
            friendTag = tagged.friendTag.orEmpty()
        )
    }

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
        return authResponse(user, "")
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
        return authResponse(user, token)
    }

    /**
     * Prihlásenie cez Google. Appka sa prihlási Google účtom do Firebase Authentication
     * a pošle sem Firebase ID token. Backend ho overí cez Firebase Admin SDK (podpis,
     * projekt, expirácia) – bez platného tokenu sa nikto neprihlási.
     */
    fun googleAuth(request: GoogleAuthRequest): AuthResponse {
        val decoded = try {
            FirebaseAuth.getInstance().verifyIdToken(request.idToken, true)
        } catch (e: Exception) {
            logger.warn("Google sign-in rejected: {}", e.message)
            throw IllegalArgumentException("Neplatné Google prihlásenie – skús to znova")
        }

        val provider = (decoded.claims["firebase"] as? Map<*, *>)?.get("sign_in_provider") as? String
        if (provider != "google.com") {
            throw IllegalArgumentException("Token nepochádza z Google prihlásenia")
        }
        val email = decoded.email?.let { normalizeEmail(it) }
            ?: throw IllegalArgumentException("Google účet nemá e-mail")
        if (!decoded.isEmailVerified) {
            throw IllegalArgumentException("E-mail Google účtu nie je overený")
        }

        val existing = userRepository.findById(decoded.uid) ?: userRepository.findByEmail(email)
        val user = if (existing != null) {
            // Rovnaký e-mail registrovaný heslom = ten istý človek (Google e-mail overil).
            val updated = existing.copy(fcmToken = request.fcmToken ?: existing.fcmToken)
            if (updated != existing) userRepository.save(updated) else existing
        } else {
            userRepository.save(
                UserDocument(
                    id = decoded.uid, // rovnaké id ako v Firebase Authentication
                    email = email,
                    fullName = decoded.name?.takeIf { it.isNotBlank() } ?: email.substringBefore('@'),
                    profilePictureUrl = decoded.picture,
                    authProvider = AuthProvider.GOOGLE.name,
                    fcmToken = request.fcmToken
                )
            ).also { logger.info("Registered Google user {} in Firestore", it.id) }
        }

        val token = jwtTokenProvider.createToken(user.id, user.email)
        return authResponse(user, token)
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
        val name = request.name.trim()
        if (name.isBlank()) throw IllegalArgumentException("Zadaj názov lobby")
        if (name.length > 40) throw IllegalArgumentException("Názov lobby môže mať najviac 40 znakov")
        var code = generateInviteCode()
        while (lobbyRepository.findByInviteCode(code) != null) code = generateInviteCode()
        val lobby = LobbyDocument(
            name = name,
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
        val lobby = lobbyRepository.findByInviteCode(request.inviteCode.trim().uppercase())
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
                    email = "", // ostatní členovia vidia len tag, nie e-mail
                    fullName = u.fullName,
                    totalElo = u.totalElo,
                    currentRank = u.currentRank,
                    friendshipStatus = m.role,
                    friendTag = u.friendTag.orEmpty()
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

    /** Lobby, v ktorých je užívateľ členom (vlastník alebo pripojený cez kód). */
    fun getMyLobbies(currentUserId: String): List<LobbyResponseDTO> =
        lobbyMemberRepository.findByUserId(currentUserId)
            .sortedByDescending { it.joinedAt }
            .mapNotNull { m -> runCatching { getLobbyDetails(m.lobbyId) }.getOrNull() }

    /** Detail vidia len členovia lobby. */
    fun getLobbyDetailsForMember(currentUserId: String, lobbyId: String): LobbyResponseDTO {
        requireMember(currentUserId, lobbyId)
        return getLobbyDetails(lobbyId)
    }

    fun requireMember(currentUserId: String, lobbyId: String) {
        if (!lobbyMemberRepository.existsByLobbyIdAndUserId(lobbyId, currentUserId)) {
            throw IllegalArgumentException("Nie si členom tohto lobby")
        }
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
