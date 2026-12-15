package com.example.habtrix.backend.services

import com.example.habtrix.backend.dto.FriendRequestDTO
import com.example.habtrix.backend.dto.FriendUserDTO
import com.example.habtrix.backend.entities.FriendshipDocument
import com.example.habtrix.backend.entities.FriendshipStatus
import com.example.habtrix.backend.entities.UserDocument
import com.example.habtrix.backend.repositories.FriendshipRepository
import com.example.habtrix.backend.repositories.UserRepository
import org.springframework.stereotype.Service

/**
 * Priatelia. Žiadosť = dokument vo `friendships`:
 *  userId1 = odosielateľ, userId2 = príjemca, status PENDING -> ACCEPTED.
 * Prijať alebo odmietnuť ju môže len príjemca.
 */
@Service
class FriendService(
    private val friendshipRepository: FriendshipRepository,
    private val userRepository: UserRepository,
    private val friendTagService: FriendTagService,
    private val fcmNotificationService: FcmNotificationService
) {

    /** Hľadanie podľa tagu (`jozko#4821`, presná zhoda) alebo podľa mena (aspoň 2 znaky). */
    fun searchUsers(query: String, currentUserId: String): List<FriendUserDTO> {
        val q = query.trim()
        if (q.contains('#')) {
            val tag = friendTagService.normalize(q)
                ?: throw IllegalArgumentException("Tag má tvar meno#1234")
            val user = userRepository.findByFriendTag(tag) ?: return emptyList()
            return if (user.id == currentUserId) emptyList() else listOf(toDto(user, currentUserId))
        }
        if (q.length < 2) throw IllegalArgumentException("Zadaj aspoň 2 znaky alebo celý tag (meno#1234)")

        val needle = q.lowercase()
        return userRepository.findAll()
            .filter { it.id != currentUserId && it.fullName.lowercase().contains(needle) }
            .take(MAX_SEARCH_RESULTS)
            .map { toDto(it, currentUserId) }
    }

    fun sendFriendRequestByTag(currentUserId: String, rawTag: String): String {
        val tag = friendTagService.normalize(rawTag)
            ?: throw IllegalArgumentException("Tag má tvar meno#1234")
        val target = userRepository.findByFriendTag(tag)
            ?: throw IllegalArgumentException("Užívateľ s tagom $tag neexistuje")
        return sendFriendRequest(currentUserId, target.id)
    }

    /** Vráti správu pre užívateľa. Ak nám ten druhý už poslal žiadosť, rovno ju prijme. */
    fun sendFriendRequest(currentUserId: String, targetUserId: String): String {
        if (currentUserId == targetUserId) throw IllegalArgumentException("Seba nemôžeš pridať medzi priateľov")
        val target = userRepository.findById(targetUserId)
            ?: throw IllegalArgumentException("Užívateľ neexistuje")

        val existing = friendshipRepository.findBetweenUsers(currentUserId, targetUserId)
        when {
            existing == null -> Unit
            existing.status == FriendshipStatus.ACCEPTED.name ->
                throw IllegalArgumentException("S ${target.fullName} už ste priatelia")
            existing.status == FriendshipStatus.PENDING.name && existing.userId1 == currentUserId ->
                throw IllegalArgumentException("Žiadosť pre ${target.fullName} už čaká na prijatie")
            existing.status == FriendshipStatus.PENDING.name -> {
                friendshipRepository.save(existing.copy(status = FriendshipStatus.ACCEPTED.name))
                return "Ty a ${target.fullName} ste teraz priatelia"
            }
            // DECLINED / BLOCKED – starý záznam zahodíme a pošleme novú žiadosť.
            else -> friendshipRepository.delete(existing.id)
        }

        friendshipRepository.save(
            FriendshipDocument(
                userId1 = currentUserId,
                userId2 = targetUserId,
                status = FriendshipStatus.PENDING.name,
                requestedBy = currentUserId
            )
        )

        val sender = userRepository.findById(currentUserId)
        val fcmToken = target.fcmToken
        if (fcmToken != null && sender != null) {
            fcmNotificationService.sendNotification(
                fcmToken,
                "Žiadosť o priateľstvo",
                "${sender.fullName} vám poslal žiadosť o priateľstvo!"
            )
        }
        return "Žiadosť pre ${target.fullName} odoslaná"
    }

    fun getIncomingRequests(currentUserId: String): List<FriendRequestDTO> =
        friendshipRepository.findPendingIncoming(currentUserId)
            .sortedByDescending { it.createdAt }
            .mapNotNull { request ->
                val sender = userRepository.findById(request.userId1) ?: return@mapNotNull null
                FriendRequestDTO(
                    requestId = request.id,
                    from = toDto(sender, currentUserId, knownFriendship = request),
                    createdAt = request.createdAt
                )
            }

    fun acceptFriendRequest(currentUserId: String, requestId: String) {
        val request = pendingRequestForRecipient(currentUserId, requestId)
        friendshipRepository.save(request.copy(status = FriendshipStatus.ACCEPTED.name))
    }

    fun declineFriendRequest(currentUserId: String, requestId: String) {
        val request = pendingRequestForRecipient(currentUserId, requestId)
        friendshipRepository.delete(request.id)
    }

    fun removeFriend(currentUserId: String, friendId: String) {
        val friendship = friendshipRepository.findBetweenUsers(currentUserId, friendId)
            ?: throw IllegalArgumentException("Tento užívateľ nie je medzi tvojimi priateľmi")
        friendshipRepository.delete(friendship.id)
    }

    fun getFriendsList(currentUserId: String): List<FriendUserDTO> {
        val friendships = friendshipRepository.findByUserIdAndStatus(currentUserId, FriendshipStatus.ACCEPTED.name)
        return friendships.mapNotNull { f ->
            val friendId = if (f.userId1 == currentUserId) f.userId2 else f.userId1
            userRepository.findById(friendId)?.let { toDto(it, currentUserId, knownFriendship = f) }
        }.sortedByDescending { it.totalElo }
    }

    private fun pendingRequestForRecipient(currentUserId: String, requestId: String): FriendshipDocument {
        val request = friendshipRepository.findById(requestId)
            ?: throw IllegalArgumentException("Žiadosť nenájdená")
        if (request.userId2 != currentUserId) {
            throw IllegalArgumentException("Túto žiadosť môže prijať alebo odmietnuť len ten, komu bola poslaná")
        }
        if (request.status != FriendshipStatus.PENDING.name) {
            throw IllegalArgumentException("Žiadosť už bola vybavená")
        }
        return request
    }

    private fun toDto(
        user: UserDocument,
        currentUserId: String,
        knownFriendship: FriendshipDocument? = null
    ): FriendUserDTO {
        val tagged = friendTagService.ensureTag(user)
        val friendship = knownFriendship ?: friendshipRepository.findBetweenUsers(currentUserId, user.id)
        val status = when {
            friendship == null -> "NONE"
            friendship.status == FriendshipStatus.ACCEPTED.name -> "ACCEPTED"
            friendship.status == FriendshipStatus.PENDING.name && friendship.userId1 == currentUserId -> "PENDING_SENT"
            friendship.status == FriendshipStatus.PENDING.name -> "PENDING_RECEIVED"
            else -> "NONE"
        }
        return FriendUserDTO(
            id = tagged.id,
            email = if (status == "ACCEPTED") tagged.email else "",
            fullName = tagged.fullName,
            totalElo = tagged.totalElo,
            currentRank = tagged.currentRank,
            friendshipStatus = status,
            friendTag = tagged.friendTag.orEmpty(),
            requestId = friendship?.id?.takeIf { status != "NONE" }
        )
    }

    companion object {
        private const val MAX_SEARCH_RESULTS = 20
    }
}
