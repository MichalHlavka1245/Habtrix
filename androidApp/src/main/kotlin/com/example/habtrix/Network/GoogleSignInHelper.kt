package com.example.habtrix.Network

import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Užívateľ zavrel výber účtu – nie je to chyba, len nič nerobíme. */
class GoogleSignInCancelled : Exception("Prihlásenie cez Google bolo zrušené")

/**
 * Google prihlásenie:
 *  1. Credential Manager ukáže výber Google účtu a vráti Google ID token,
 *  2. ten sa prihlási do Firebase Authentication (užívateľ sa objaví v konzole),
 *  3. vráti sa Firebase ID token, ktorý backend overí cez Firebase Admin SDK.
 */
object GoogleSignInHelper {
    private const val TAG = "GoogleSignIn"

    /** Web client ID vygenerovaný pluginom google-services z google-services.json. */
    fun webClientId(context: Context): String? {
        val id = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        return if (id == 0) null else context.getString(id).takeIf { it.isNotBlank() }
    }

    /** [activityContext] musí byť Activity (LocalContext v Compose), inak sa výber účtu nezobrazí. */
    suspend fun signInForFirebaseIdToken(activityContext: Context): String {
        val webClientId = webClientId(activityContext)
            ?: throw IllegalStateException(
                "Chýba Web client ID. Vo Firebase Console pridaj SHA-1 appky, zapni Google " +
                    "providera a stiahni nový google-services.json do androidApp/."
            )

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(webClientId).build())
            .build()

        val result = try {
            CredentialManager.create(activityContext).getCredential(activityContext, request)
        } catch (e: GetCredentialCancellationException) {
            throw GoogleSignInCancelled()
        } catch (e: NoCredentialException) {
            throw IllegalStateException("Na zariadení nie je prihlásený žiadny Google účet", e)
        } catch (e: GetCredentialException) {
            Log.w(TAG, "getCredential failed: ${e.type} ${e.message}", e)
            throw IllegalStateException("Google prihlásenie zlyhalo: ${e.message ?: e.type}", e)
        }

        val credential = result.credential
        if (credential !is CustomCredential ||
            credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            throw IllegalStateException("Neočakávaný typ prihlasovacích údajov: ${credential.type}")
        }
        val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken

        val auth = FirebaseAuth.getInstance()
        val authResult = auth.signInWithCredential(GoogleAuthProvider.getCredential(googleIdToken, null)).await()
        val user = authResult.user ?: throw IllegalStateException("Firebase nevrátil užívateľa")
        return user.getIdToken(true).await().token
            ?: throw IllegalStateException("Firebase nevrátil ID token")
    }

    fun signOut() {
        FirebaseAuth.getInstance().signOut()
    }

    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
        addOnCompleteListener { task ->
            val error = task.exception
            when {
                error != null -> cont.resumeWithException(error)
                task.isCanceled -> cont.resumeWithException(IllegalStateException("Úloha bola zrušená"))
                else -> cont.resume(task.result)
            }
        }
    }
}
