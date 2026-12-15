package com.example.habtrix.Data.Models

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import com.example.habtrix.Data.Database.HabtrixDatabaseHelper
import com.example.habtrix.Data.Database.LocalUser
import com.example.habtrix.Network.ApiClient
import com.example.habtrix.Network.AuthResult
import com.example.habtrix.Network.GoogleSignInHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

// MVI State
data class UserAuthState(
    val isLoggedIn: Boolean = false,
    val isLoading: Boolean = false,
    val userId: String? = null,
    val email: String? = null,
    val fullName: String? = null,
    val totalElo: Int = 0,
    val currentRank: String = "Bronze 1",
    val errorMessage: String? = null,
    /** Informácia o offline/lokálnom overení (zobrazí sa zeleno). */
    val notice: String? = null,
    val registrationCompleted: Boolean = false
)

// MVI Intent
sealed class UserAuthIntent {
    data class Login(val email: String, val pass: String) : UserAuthIntent()
    data class Register(val email: String, val pass: String, val fullName: String) : UserAuthIntent()
    /** [idToken] = Firebase ID token po prihlásení Google účtom (overí ho backend). */
    data class GoogleAuth(val idToken: String) : UserAuthIntent()
    object GoogleStarted : UserAuthIntent()
    data class GoogleFailed(val message: String?) : UserAuthIntent()
    object Logout : UserAuthIntent()
    object CheckAuthStatus : UserAuthIntent()
}

class UserModel(private val context: Context) {
    private val dbHelper = HabtrixDatabaseHelper(context.applicationContext)
    private val _state = MutableStateFlow(UserAuthState())
    val state: StateFlow<UserAuthState> = _state.asStateFlow()

    init {
        processIntent(UserAuthIntent.CheckAuthStatus)
    }

    fun processIntent(intent: UserAuthIntent) {
        when (intent) {
            is UserAuthIntent.CheckAuthStatus -> checkAuthStatus()
            is UserAuthIntent.Login -> performLogin(intent.email, intent.pass)
            is UserAuthIntent.Register -> performRegister(intent.email, intent.pass, intent.fullName)
            is UserAuthIntent.GoogleAuth -> performGoogleAuth(intent.idToken)
            is UserAuthIntent.GoogleStarted ->
                _state.value = _state.value.copy(isLoading = true, errorMessage = null, notice = null)
            is UserAuthIntent.GoogleFailed ->
                _state.value = _state.value.copy(isLoading = false, errorMessage = intent.message)
            is UserAuthIntent.Logout -> performLogout()
        }
    }

    private fun checkAuthStatus() {
        val token = ApiClient.getAuthToken(context)
        if (token.isNullOrBlank()) {
            _state.value = UserAuthState(isLoggedIn = false)
            return
        }

        val localUser = dbHelper.getLocalUser()
        _state.value = _state.value.copy(
            isLoggedIn = true,
            userId = localUser?.id,
            email = localUser?.email,
            fullName = localUser?.fullName,
            totalElo = localUser?.totalElo ?: 0,
            currentRank = localUser?.currentRank ?: "Bronze 1",
            notice = if (token.startsWith("offline_")) "Offline režim – overené z lokálnej databázy" else null
        )

        if (token.startsWith("offline_")) {
            Log.d("UserModel", "Offline token – Firestore sa neoveruje")
            return
        }

        // Overíme voči Firestore, či je účet stále platný (starý token nesmie zostať "prihlásený").
        ApiClient.getCurrentUser(
            token = token,
            onSuccess = { result ->
                saveUserLocally(result)
                _state.value = _state.value.copy(
                    isLoggedIn = true,
                    userId = result.userId,
                    email = result.email,
                    fullName = result.fullName,
                    totalElo = result.totalElo,
                    currentRank = result.currentRank
                )
            },
            onError = { message ->
                Log.w("UserModel", "Token verification failed: $message")
                if (message.contains("HTTP 40")) {
                    ApiClient.clearAuthToken(context)
                    _state.value = UserAuthState(isLoggedIn = false, errorMessage = message)
                }
            }
        )
    }

    private fun performLogin(email: String, pass: String) {
        _state.value = _state.value.copy(isLoading = true, errorMessage = null, notice = null)
        ApiClient.login(
            email = email,
            pass = pass,
            onSuccess = { result ->
                ApiClient.saveAuthToken(context, result.token)
                saveUserLocally(result, pass)
                _state.value = _state.value.copy(
                    isLoggedIn = true,
                    isLoading = false,
                    userId = result.userId,
                    email = result.email,
                    fullName = result.fullName,
                    totalElo = result.totalElo,
                    currentRank = result.currentRank
                )
            },
            onError = { serverError ->
                // Záložné overenie: len keď server vôbec neodpovedá a účet už bol predtým
                // overený serverom (pendingSync = false). Ak server povie "zlé heslo", platí to.
                val localUser = if (ApiClient.isOfflineError(serverError)) {
                    dbHelper.verifyLocalCredentials(email, pass)?.takeIf { !it.pendingSync }
                } else null
                if (localUser != null) {
                    Log.w("UserModel", "Fallback login via local DB for $email: $serverError")
                    showToast("Prihlásenie overené lokálne. Server: $serverError")
                    ApiClient.saveAuthToken(context, "offline_${UUID.randomUUID()}")
                    _state.value = _state.value.copy(
                        isLoggedIn = true,
                        isLoading = false,
                        errorMessage = null,
                        notice = "Prihlásenie overené z lokálnej databázy. Server: $serverError",
                        userId = localUser.id,
                        email = localUser.email,
                        fullName = localUser.fullName,
                        totalElo = localUser.totalElo,
                        currentRank = localUser.currentRank
                    )
                } else {
                    _state.value = _state.value.copy(
                        isLoading = false,
                        errorMessage = serverError
                    )
                }
            }
        )
    }

    private fun performRegister(email: String, pass: String, fullName: String) {
        _state.value = _state.value.copy(isLoading = true, errorMessage = null, notice = null)

        // Účet sa ukladá lokálne až potom, čo ho backend naozaj zapísal do Firestore.
        ApiClient.clearAuthToken(context)

        ApiClient.register(
            email = email,
            pass = pass,
            fullName = fullName,
            onSuccess = { result ->
                ApiClient.saveAuthToken(context, result.token)
                saveUserLocally(result, pass) // prepíše lokálny záznam reálnym Firestore UID
                _state.value = _state.value.copy(
                    // Registrácia sa zobrazí ako úspešná, ale do appky sa vstúpi až po prihlásení.
                    isLoggedIn = false,
                    isLoading = false,
                    registrationCompleted = true,
                    notice = null,
                    userId = result.userId,
                    email = result.email,
                    fullName = result.fullName,
                    totalElo = result.totalElo,
                    currentRank = result.currentRank
                )
            },
            onError = { serverError ->
                // Bez zápisu do Firestore registrácia NEPREBEHLA – neukazujeme falošný úspech.
                Log.w("UserModel", "Registration failed for $email: $serverError")
                _state.value = _state.value.copy(
                    isLoggedIn = false,
                    isLoading = false,
                    registrationCompleted = false,
                    errorMessage = "Registrácia sa nepodarila: $serverError",
                    notice = null
                )
            }
        )
    }

    private fun performGoogleAuth(idToken: String) {
        _state.value = _state.value.copy(isLoading = true, errorMessage = null)
        ApiClient.googleAuth(
            idToken = idToken,
            onSuccess = { result ->
                ApiClient.saveAuthToken(context, result.token)
                saveUserLocally(result)
                _state.value = _state.value.copy(
                    isLoggedIn = true,
                    isLoading = false,
                    userId = result.userId,
                    email = result.email,
                    fullName = result.fullName,
                    totalElo = result.totalElo,
                    currentRank = result.currentRank
                )
            },
            onError = { msg ->
                _state.value = _state.value.copy(
                    isLoading = false,
                    errorMessage = msg
                )
            }
        )
    }

    private fun performLogout() {
        ApiClient.clearAuthToken(context)
        GoogleSignInHelper.signOut()
        _state.value = UserAuthState(isLoggedIn = false)
    }

    private fun showToast(message: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }

    /**
     * Firestore (cez backend) je zdroj pravdy. Lokálna kópia obsahuje aj hash hesla,
     * aby bolo možné overiť registráciu/prihlásenie aj keď backend nie je dostupný.
     */
    private fun saveUserLocally(result: AuthResult, password: String? = null) {
        val existing = dbHelper.findLocalUserByEmail(result.email)
        val hash = password?.let { HabtrixDatabaseHelper.hashPassword(result.email, it) }
            ?: existing?.passwordHash
        dbHelper.saveUser(
            LocalUser(
                id = result.userId,
                email = result.email,
                fullName = result.fullName,
                totalElo = result.totalElo,
                currentRank = result.currentRank,
                passwordHash = hash,
                pendingSync = if (password != null) false else existing?.pendingSync ?: false
            )
        )
    }
}
