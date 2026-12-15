package com.example.habtrix.backend.services

import com.example.habtrix.backend.entities.UserDocument
import com.example.habtrix.backend.repositories.UserRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.security.SecureRandom
import java.text.Normalizer

/**
 * Každý profil má verejný tag v tvare `meno#1234` (napr. "jozko#4821").
 * Podľa neho sa dá človek nájsť a pridať medzi priateľov bez toho, aby sa
 * ukazoval jeho e-mail. Tag sa ukladá malými písmenami a je unikátny.
 */
@Service
class FriendTagService(
    private val userRepository: UserRepository
) {
    private val logger = LoggerFactory.getLogger(FriendTagService::class.java)
    private val random = SecureRandom()

    /** Vráti užívateľa s tagom – ak ho ešte nemá, vygeneruje a uloží ho. */
    fun ensureTag(user: UserDocument): UserDocument {
        if (!user.friendTag.isNullOrBlank() || user.id.isBlank()) return user
        val updated = user.copy(friendTag = generateUniqueTag(user.fullName, user.email))
        userRepository.save(updated)
        logger.info("Assigned friend tag {} to user {}", updated.friendTag, updated.id)
        return updated
    }

    /** "  @Jožko#4821 " -> "jozko#4821"; null, ak to nevyzerá ako tag. */
    fun normalize(raw: String): String? {
        val cleaned = stripDiacritics(raw.trim().removePrefix("@")).lowercase().replace(" ", "")
        return cleaned.takeIf { TAG_REGEX.matches(it) }
    }

    fun generateUniqueTag(fullName: String, email: String): String {
        val base = slug(fullName).ifBlank { slug(email.substringBefore('@')) }.ifBlank { "hrac" }
        repeat(30) {
            val candidate = "$base#${1000 + random.nextInt(9000)}"
            if (userRepository.findByFriendTag(candidate) == null) return candidate
        }
        // Veľmi časté meno – predĺžime číslo.
        while (true) {
            val candidate = "$base#${100000 + random.nextInt(900000)}"
            if (userRepository.findByFriendTag(candidate) == null) return candidate
        }
    }

    private fun slug(text: String): String =
        stripDiacritics(text).lowercase().filter { it in 'a'..'z' || it in '0'..'9' }.take(MAX_BASE_LENGTH)

    private fun stripDiacritics(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")

    companion object {
        private const val MAX_BASE_LENGTH = 12
        private val TAG_REGEX = Regex("^[a-z0-9]{1,$MAX_BASE_LENGTH}#[0-9]{4,6}$")
    }
}
