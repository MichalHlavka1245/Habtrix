package com.example.habtrix.backend.services

import com.example.habtrix.backend.entities.AuthProvider
import com.example.habtrix.backend.entities.UserDocument
import com.example.habtrix.backend.repositories.UserRepository
import com.google.firebase.auth.FirebaseAuth
import org.slf4j.LoggerFactory
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.context.event.EventListener
import org.springframework.stereotype.Service

/**
 * Firebase Authentication a Firestore sú dve samostatné služby – zapnutie Email/Password
 * providera samo o sebe nevytvorí dokument v kolekcii `users`.
 *
 * Táto služba pri štarte backendu prejde všetkých užívateľov z Firebase Authentication
 * a tých, ktorí v Firestore ešte nemajú profil, doplní (backfill). Register() cez backend
 * už nových užívateľov zapisuje do oboch miest, takže ide najmä o užívateľov vytvorených
 * priamo v Firebase Console alebo staré účty z čias, keď bol provider vypnutý.
 */
@Service
class FirebaseAuthSyncService(
    private val userRepository: UserRepository,
    private val friendTagService: FriendTagService
) {
    private val logger = LoggerFactory.getLogger(FirebaseAuthSyncService::class.java)

    @EventListener(ApplicationReadyEvent::class)
    fun syncAuthUsersToFirestore() {
        var created = 0
        var skipped = 0
        var failed = 0

        try {
            val page = FirebaseAuth.getInstance().listUsers(null, 1000)
            for (record in page.iterateAll()) {
                val email = record.email
                if (email.isNullOrBlank()) {
                    skipped++
                    continue
                }

                try {
                    val normalizedEmail = email.trim()
                    val alreadyInFirestore = userRepository.findById(record.uid) != null ||
                        userRepository.findByEmail(normalizedEmail) != null

                    if (alreadyInFirestore) {
                        skipped++
                        continue
                    }

                    userRepository.save(
                        UserDocument(
                            id = record.uid, // rovnaké id ako v Authentication
                            email = normalizedEmail,
                            fullName = record.displayName?.takeIf { it.isNotBlank() }
                                ?: normalizedEmail.substringBefore('@'),
                            authProvider = AuthProvider.FIREBASE.name,
                            passwordHash = null
                        )
                    )
                    created++
                    logger.info(
                        "Backfilled Firebase Auth user {} -> Firestore users/{}",
                        normalizedEmail,
                        record.uid
                    )
                } catch (e: Exception) {
                    failed++
                    logger.warn(
                        "Could not backfill Firebase Auth user {} ({}): {}",
                        email,
                        record.uid,
                        e.message
                    )
                }
            }
        } catch (e: Exception) {
            logger.error("Firebase Auth -> Firestore sync failed: {}", e.message, e)
            return
        }

        logger.info(
            "Firebase Auth -> Firestore sync finished: created={}, skipped={}, failed={}",
            created,
            skipped,
            failed
        )
    }

    /** Starší užívatelia z čias pred tagmi dostanú friendTag hneď pri štarte backendu. */
    @EventListener(ApplicationReadyEvent::class)
    fun backfillFriendTags() {
        try {
            val missing = userRepository.findAll().filter { it.friendTag.isNullOrBlank() }
            missing.forEach { friendTagService.ensureTag(it) }
            logger.info("Friend tags backfill finished: assigned={}", missing.size)
        } catch (e: Exception) {
            logger.error("Friend tags backfill failed: {}", e.message, e)
        }
    }
}
