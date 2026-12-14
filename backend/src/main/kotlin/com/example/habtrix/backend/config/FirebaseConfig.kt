package com.example.habtrix.backend.config

import com.google.auth.oauth2.GoogleCredentials
import com.google.auth.oauth2.ServiceAccountCredentials
import com.google.cloud.firestore.Firestore
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.cloud.FirestoreClient
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.io.Resource
import org.springframework.core.io.support.PathMatchingResourcePatternResolver
import java.io.InputStream
import java.net.URI
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths

/**
 * Initializes FirebaseApp + Firestore from a service account JSON.
 *
 * Credentials lookup order:
 *  1. `firebase.config-path` / FIREBASE_CONFIG_PATH (classpath:, file: or plain filesystem path)
 *  2. `*firebase-adminsdk*.json` in backend/src/main/resources (git-ignored)
 *  3. Application Default Credentials (GOOGLE_APPLICATION_CREDENTIALS env var)
 *
 * If neither is available the application fails fast with a readable error instead of
 * silently falling back to a fake token (which used to fail later with obscure gRPC errors).
 */
@Configuration
class FirebaseConfig(
    @Value("\${firebase.config-path:}") private val firebaseConfigPath: String,
    @Value("\${firebase.project-id:}") private val configuredProjectId: String
) {
    private val logger = LoggerFactory.getLogger(FirebaseConfig::class.java)

    @Bean
    fun firebaseApp(): FirebaseApp {
        FirebaseApp.getApps().firstOrNull()?.let { return it }

        val credentials = loadCredentials()
        val projectId = configuredProjectId.ifBlank {
            (credentials as? ServiceAccountCredentials)?.projectId
                ?: System.getenv("GOOGLE_CLOUD_PROJECT")
                ?: System.getenv("GCLOUD_PROJECT")
                ?: throw IllegalStateException(
                    "Firebase project id is not configured. Set 'firebase.project-id' in application.yml " +
                        "or use a service account JSON that contains project_id."
                )
        }

        val options = FirebaseOptions.builder()
            .setCredentials(credentials)
            .setProjectId(projectId)
            .build()

        logger.info("Initializing FirebaseApp for project '{}'", projectId)
        return FirebaseApp.initializeApp(options)
    }

    @Bean
    fun firestore(firebaseApp: FirebaseApp): Firestore = FirestoreClient.getFirestore(firebaseApp)

    private fun loadCredentials(): GoogleCredentials {
        if (firebaseConfigPath.isNotBlank()) {
            val stream = openStream(firebaseConfigPath)
                ?: throw IllegalStateException(
                    "Firebase service account file '$firebaseConfigPath' was not found. " +
                        "Put the service account JSON into backend/src/main/resources/ and update " +
                        "'firebase.config-path' in application.yml, or set the FIREBASE_CONFIG_PATH " +
                        "environment variable to an absolute path."
                )
            stream.use { input ->
                logger.info("Loading Firebase credentials from {}", firebaseConfigPath)
                return GoogleCredentials.fromStream(input)
            }
        }

        // Service account JSON stiahnutý z Firebase Console (Project settings -> Service accounts)
        // a vložený do backend/src/main/resources/ (je v .gitignore, do gitu sa nedostane).
        findBundledServiceAccount()?.let { resource ->
            resource.inputStream.use { input ->
                logger.info("Loading Firebase credentials from classpath:{}", resource.filename)
                return GoogleCredentials.fromStream(input)
            }
        }

        return try {
            logger.info("No service account JSON found, trying Application Default Credentials...")
            GoogleCredentials.getApplicationDefault()
        } catch (e: Exception) {
            throw IllegalStateException(
                "No Firebase credentials found. Put the service account JSON (*firebase-adminsdk*.json) " +
                    "into backend/src/main/resources/, set FIREBASE_CONFIG_PATH, or set GOOGLE_APPLICATION_CREDENTIALS.",
                e
            )
        }
    }

    private fun findBundledServiceAccount(): Resource? {
        val resolver = PathMatchingResourcePatternResolver(javaClass.classLoader)
        val matches = try {
            resolver.getResources("classpath*:*firebase-adminsdk*.json")
                .filter { it.exists() && it.isReadable }
                .sortedBy { it.filename }
        } catch (e: Exception) {
            logger.warn("Could not scan classpath for a Firebase service account: {}", e.message)
            emptyList()
        }
        if (matches.size > 1) {
            logger.warn(
                "Found {} service account files, using '{}'. Set FIREBASE_CONFIG_PATH to choose another.",
                matches.size,
                matches.first().filename
            )
        }
        return matches.firstOrNull()
    }

    private fun openStream(location: String): InputStream? {
        return when {
            location.startsWith("classpath:") -> {
                val resource = location.removePrefix("classpath:").removePrefix("/")
                javaClass.classLoader.getResourceAsStream(resource)
            }
            location.startsWith("file:") -> {
                val path = Paths.get(URI.create(location))
                if (Files.isReadable(path)) Files.newInputStream(path) else null
            }
            else -> {
                val path: Path = Paths.get(location)
                if (Files.isReadable(path)) Files.newInputStream(path) else null
            }
        }
    }
}
