package com.example.habtrix.backend.controllers

import com.example.habtrix.backend.dto.AuthResponse
import com.example.habtrix.backend.dto.CreateLobbyHabitRequest
import com.example.habtrix.backend.dto.CreateLobbyRequest
import com.example.habtrix.backend.dto.FriendRequestByTagRequest
import com.example.habtrix.backend.dto.FriendRequestDTO
import com.example.habtrix.backend.dto.FriendUserDTO
import com.example.habtrix.backend.dto.GoogleAuthRequest
import com.example.habtrix.backend.dto.JoinLobbyRequest
import com.example.habtrix.backend.dto.LobbyResponseDTO
import com.example.habtrix.backend.dto.LoginRequest
import com.example.habtrix.backend.dto.MessageResponse
import com.example.habtrix.backend.dto.RegisterRequest
import com.example.habtrix.backend.dto.SyncPullResponse
import com.example.habtrix.backend.dto.SyncPushRequest
import com.example.habtrix.backend.services.AuthService
import com.example.habtrix.backend.services.FriendService
import com.example.habtrix.backend.services.LobbyService
import com.example.habtrix.backend.services.SyncService
import org.springframework.http.ResponseEntity
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/auth")
class AuthController(
    private val authService: AuthService
) {
    @PostMapping("/register")
    fun register(@RequestBody request: RegisterRequest): ResponseEntity<AuthResponse> {
        return ResponseEntity.ok(authService.register(request))
    }

    @PostMapping("/login")
    fun login(@RequestBody request: LoginRequest): ResponseEntity<AuthResponse> {
        return ResponseEntity.ok(authService.login(request))
    }

    @PostMapping("/google")
    fun googleAuth(@RequestBody request: GoogleAuthRequest): ResponseEntity<AuthResponse> {
        return ResponseEntity.ok(authService.googleAuth(request))
    }

    /** Overí, že token stále patrí existujúcemu užívateľovi vo Firestore. */
    @GetMapping("/me")
    fun me(): ResponseEntity<AuthResponse> {
        val userId = SecurityContextHolder.getContext().authentication?.principal as? String
            ?: throw IllegalArgumentException("Nie si prihlásený")
        return ResponseEntity.ok(authService.getProfile(userId))
    }
}

@RestController
@RequestMapping("/api/v1/friends")
class FriendsController(
    private val friendService: FriendService
) {
    private fun getCurrentUserId(): String {
        return SecurityContextHolder.getContext().authentication.principal as String
    }

    /** query = tag (jozko#4821) alebo časť mena. */
    @GetMapping("/search")
    fun searchUsers(@RequestParam query: String): ResponseEntity<List<FriendUserDTO>> {
        return ResponseEntity.ok(friendService.searchUsers(query, getCurrentUserId()))
    }

    @GetMapping("", "/list")
    fun getFriendsList(): ResponseEntity<List<FriendUserDTO>> {
        return ResponseEntity.ok(friendService.getFriendsList(getCurrentUserId()))
    }

    /** Prichádzajúce žiadosti, ktoré čakajú na moje prijatie. */
    @GetMapping("/requests")
    fun getIncomingRequests(): ResponseEntity<List<FriendRequestDTO>> {
        return ResponseEntity.ok(friendService.getIncomingRequests(getCurrentUserId()))
    }

    /** Pridanie podľa tagu: { "tag": "jozko#4821" } */
    @PostMapping("/request")
    fun sendFriendRequestByTag(@RequestBody request: FriendRequestByTagRequest): ResponseEntity<MessageResponse> {
        return ResponseEntity.ok(MessageResponse(friendService.sendFriendRequestByTag(getCurrentUserId(), request.tag)))
    }

    @PostMapping("/request/{targetUserId}")
    fun sendFriendRequest(@PathVariable targetUserId: String): ResponseEntity<MessageResponse> {
        return ResponseEntity.ok(MessageResponse(friendService.sendFriendRequest(getCurrentUserId(), targetUserId)))
    }

    @PostMapping("/accept/{requestId}")
    fun acceptFriendRequest(@PathVariable requestId: String): ResponseEntity<MessageResponse> {
        friendService.acceptFriendRequest(getCurrentUserId(), requestId)
        return ResponseEntity.ok(MessageResponse("Žiadosť prijatá"))
    }

    @PostMapping("/decline/{requestId}")
    fun declineFriendRequest(@PathVariable requestId: String): ResponseEntity<MessageResponse> {
        friendService.declineFriendRequest(getCurrentUserId(), requestId)
        return ResponseEntity.ok(MessageResponse("Žiadosť odmietnutá"))
    }

    @DeleteMapping("/{friendId}")
    fun removeFriend(@PathVariable friendId: String): ResponseEntity<MessageResponse> {
        friendService.removeFriend(getCurrentUserId(), friendId)
        return ResponseEntity.ok(MessageResponse("Priateľ odstránený"))
    }
}

@RestController
@RequestMapping("/api/v1/lobbies")
class LobbyController(
    private val lobbyService: LobbyService
) {
    private fun getCurrentUserId(): String {
        return SecurityContextHolder.getContext().authentication.principal as String
    }

    @PostMapping("/create")
    fun createLobby(@RequestBody request: CreateLobbyRequest): ResponseEntity<LobbyResponseDTO> {
        return ResponseEntity.ok(lobbyService.createLobby(getCurrentUserId(), request))
    }

    @PostMapping("/join")
    fun joinLobby(@RequestBody request: JoinLobbyRequest): ResponseEntity<LobbyResponseDTO> {
        return ResponseEntity.ok(lobbyService.joinLobby(getCurrentUserId(), request))
    }

    /** Moje lobby. */
    @GetMapping("", "/mine")
    fun getMyLobbies(): ResponseEntity<List<LobbyResponseDTO>> {
        return ResponseEntity.ok(lobbyService.getMyLobbies(getCurrentUserId()))
    }

    @GetMapping("/{lobbyId}")
    fun getLobbyDetails(@PathVariable lobbyId: String): ResponseEntity<LobbyResponseDTO> {
        return ResponseEntity.ok(lobbyService.getLobbyDetailsForMember(getCurrentUserId(), lobbyId))
    }

    @PostMapping("/{lobbyId}/habits")
    fun createLobbyHabit(
        @PathVariable lobbyId: String,
        @RequestBody request: CreateLobbyHabitRequest
    ): ResponseEntity<String> {
        lobbyService.requireMember(getCurrentUserId(), lobbyId)
        lobbyService.createLobbyHabit(lobbyId, request)
        return ResponseEntity.ok("Zdieľaný habit vytvorený")
    }
}

@RestController
@RequestMapping("/api/v1/sync")
class SyncController(
    private val syncService: SyncService
) {
    private fun getCurrentUserId(): String {
        return SecurityContextHolder.getContext().authentication.principal as String
    }

    @PostMapping("/push")
    fun pushSync(@RequestBody request: SyncPushRequest): ResponseEntity<String> {
        syncService.processPushSync(getCurrentUserId(), request)
        return ResponseEntity.ok("Synchronizácia úspešná")
    }

    @GetMapping("/pull")
    fun pullSync(): ResponseEntity<SyncPullResponse> {
        return ResponseEntity.ok(syncService.processPullSync(getCurrentUserId()))
    }
}
