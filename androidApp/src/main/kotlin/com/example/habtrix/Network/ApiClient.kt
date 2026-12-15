package com.example.habtrix.Network

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.habtrix.Data.Dataclasses.Note
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

data class AuthResult(
    val token: String,
    val userId: String,
    val email: String,
    val fullName: String,
    val totalElo: Int,
    val currentRank: String,
    /** Verejný tag na pridanie priateľa, napr. "jozko#4821". */
    val friendTag: String = ""
)

data class SyncConfirmData(
    val habitName: String,
    val date: String,
    val eloEarned: Int
)

object ApiClient {
    private const val TAG = "ApiClient"

    // 10.0.2.2 points to host machine's localhost from Android Emulator.
    // Replace with your local machine's IP address (e.g. http://192.168.1.X:8080) for physical device testing.
    var baseUrl = "http://10.0.2.2:8080"

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    /** UI callbacky (Toast, Compose stav) musia bežať na hlavnom vlákne. */
    private fun onMain(block: () -> Unit) {
        mainHandler.post(block)
    }

    private const val OFFLINE_PREFIX = "Server nedostupný"

    /** Z "HTTP 400: {\"error\":\"...\"}" spraví len "..." – presnú chybu zo servera. */
    private fun readableError(e: Exception): String {
        val raw = e.message ?: "Neznáma chyba"
        if (!raw.startsWith("HTTP ")) {
            // Server vôbec neodpovedal (nebeží, zlá IP, alebo chýba povolenie lokálnej siete).
            return "$OFFLINE_PREFIX ($baseUrl). Beží backend a má appka povolený prístup " +
                "k lokálnej sieti (Nastavenia → Aplikácie → Habtrix → Oprávnenia)? Detail: $raw"
        }
        val body = raw.substringAfter(": ", raw).trim()
        return try {
            JSONObject(body).optString("error", raw)
        } catch (_: Exception) {
            raw
        }
    }

    /** True, ak chyba vznikla preto, že server neodpovedal (nie že odmietol údaje). */
    fun isOfflineError(message: String): Boolean = message.startsWith(OFFLINE_PREFIX)

    fun getAuthToken(context: Context): String? {
        val prefs = context.getSharedPreferences("habtrix_auth_prefs", Context.MODE_PRIVATE)
        return prefs.getString("jwt_token", null)
    }

    fun saveAuthToken(context: Context, token: String) {
        val prefs = context.getSharedPreferences("habtrix_auth_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString("jwt_token", token).apply()
    }

    fun clearAuthToken(context: Context) {
        val prefs = context.getSharedPreferences("habtrix_auth_prefs", Context.MODE_PRIVATE)
        prefs.edit().remove("jwt_token").apply()
    }

    fun login(
        email: String,
        pass: String,
        onSuccess: (AuthResult) -> Unit,
        onError: (message: String) -> Unit
    ) {
        executor.execute {
            try {
                val json = JSONObject().apply {
                    put("email", email)
                    put("password", pass)
                }
                val response = sendPostRequest("/api/v1/auth/login", json.toString(), null)
                onSuccess(parseAuthResult(JSONObject(response)))
            } catch (e: Exception) {
                Log.e(TAG, "login failed: ${e.message}", e)
                onError(readableError(e))
            }
        }
    }

    fun register(
        email: String,
        pass: String,
        fullName: String,
        onSuccess: (AuthResult) -> Unit,
        onError: (message: String) -> Unit
    ) {
        executor.execute {
            try {
                val json = JSONObject().apply {
                    put("email", email)
                    put("password", pass)
                    put("fullName", fullName)
                }
                val response = sendPostRequest("/api/v1/auth/register", json.toString(), null)
                onSuccess(parseAuthResult(JSONObject(response)))
            } catch (e: Exception) {
                Log.e(TAG, "register failed: ${e.message}", e)
                onError(readableError(e))
            }
        }
    }

    fun googleAuth(
        idToken: String,
        onSuccess: (AuthResult) -> Unit,
        onError: (message: String) -> Unit
    ) {
        executor.execute {
            try {
                val json = JSONObject().apply {
                    put("idToken", idToken)
                }
                val response = sendPostRequest("/api/v1/auth/google", json.toString(), null)
                onSuccess(parseAuthResult(JSONObject(response)))
            } catch (e: Exception) {
                Log.e(TAG, "googleAuth failed: ${e.message}", e)
                onError(readableError(e))
            }
        }
    }

    /** Validates that the saved JWT still belongs to a user that exists in Firestore. */
    fun getCurrentUser(
        token: String,
        onSuccess: (AuthResult) -> Unit,
        onError: (message: String) -> Unit
    ) {
        executor.execute {
            try {
                val response = sendGetRequest("/api/v1/auth/me", token)
                onSuccess(parseAuthResult(JSONObject(response)))
            } catch (e: Exception) {
                Log.e(TAG, "getCurrentUser failed: ${e.message}", e)
                onError(readableError(e))
            }
        }
    }

    // ---------------- Priatelia ----------------
    // Všetky callbacky nižšie sa volajú na hlavnom vlákne.

    /** [query] = tag ("jozko#4821") alebo časť mena. */
    fun searchFriends(
        token: String,
        query: String,
        onSuccess: (JSONArray) -> Unit,
        onError: (String) -> Unit
    ) = runForUi(onSuccess, onError) {
        val encodedQuery = java.net.URLEncoder.encode(query, "UTF-8")
        JSONArray(sendGetRequest("/api/v1/friends/search?query=$encodedQuery", token))
    }

    fun getFriendsList(
        token: String,
        onSuccess: (JSONArray) -> Unit,
        onError: (String) -> Unit
    ) = runForUi(onSuccess, onError) {
        JSONArray(sendGetRequest("/api/v1/friends", token))
    }

    /** Žiadosti, ktoré mi poslali iní a čakajú na prijatie. */
    fun getIncomingFriendRequests(
        token: String,
        onSuccess: (JSONArray) -> Unit,
        onError: (String) -> Unit
    ) = runForUi(onSuccess, onError) {
        JSONArray(sendGetRequest("/api/v1/friends/requests", token))
    }

    fun sendFriendRequest(
        token: String,
        targetUserId: String,
        onSuccess: (message: String) -> Unit,
        onError: (String) -> Unit
    ) = runForUi(onSuccess, onError) {
        messageOf(sendPostRequest("/api/v1/friends/request/$targetUserId", "", token))
    }

    fun sendFriendRequestByTag(
        token: String,
        tag: String,
        onSuccess: (message: String) -> Unit,
        onError: (String) -> Unit
    ) = runForUi(onSuccess, onError) {
        val body = JSONObject().put("tag", tag).toString()
        messageOf(sendPostRequest("/api/v1/friends/request", body, token))
    }

    fun acceptFriendRequest(
        token: String,
        requestId: String,
        onSuccess: (message: String) -> Unit,
        onError: (String) -> Unit
    ) = runForUi(onSuccess, onError) {
        messageOf(sendPostRequest("/api/v1/friends/accept/$requestId", "", token))
    }

    fun declineFriendRequest(
        token: String,
        requestId: String,
        onSuccess: (message: String) -> Unit,
        onError: (String) -> Unit
    ) = runForUi(onSuccess, onError) {
        messageOf(sendPostRequest("/api/v1/friends/decline/$requestId", "", token))
    }

    fun removeFriend(
        token: String,
        friendId: String,
        onSuccess: (message: String) -> Unit,
        onError: (String) -> Unit
    ) = runForUi(onSuccess, onError) {
        messageOf(sendRequest("DELETE", "/api/v1/friends/$friendId", null, token))
    }

    // ---------------- Lobby ----------------

    fun createLobby(
        token: String,
        name: String,
        onSuccess: (JSONObject) -> Unit,
        onError: (String) -> Unit
    ) = runForUi(onSuccess, onError) {
        val json = JSONObject().apply { put("name", name) }
        JSONObject(sendPostRequest("/api/v1/lobbies/create", json.toString(), token))
    }

    fun joinLobby(
        token: String,
        code: String,
        onSuccess: (JSONObject) -> Unit,
        onError: (String) -> Unit
    ) = runForUi(onSuccess, onError) {
        val json = JSONObject().apply { put("inviteCode", code) }
        JSONObject(sendPostRequest("/api/v1/lobbies/join", json.toString(), token))
    }

    /** Lobby, v ktorých som členom. */
    fun getMyLobbies(
        token: String,
        onSuccess: (JSONArray) -> Unit,
        onError: (String) -> Unit
    ) = runForUi(onSuccess, onError) {
        JSONArray(sendGetRequest("/api/v1/lobbies", token))
    }

    fun getLobbyDetails(
        token: String,
        lobbyId: String,
        onSuccess: (JSONObject) -> Unit,
        onError: (String) -> Unit
    ) = runForUi(onSuccess, onError) {
        JSONObject(sendGetRequest("/api/v1/lobbies/$lobbyId", token))
    }

    /** Spustí [call] na pozadí a výsledok/chybu doručí na hlavné vlákno. */
    private fun <T> runForUi(
        onSuccess: (T) -> Unit,
        onError: (String) -> Unit,
        call: () -> T
    ) {
        executor.execute {
            try {
                val result = call()
                onMain { onSuccess(result) }
            } catch (e: Exception) {
                Log.e(TAG, "request failed: ${e.message}", e)
                val message = readableError(e)
                onMain { onError(message) }
            }
        }
    }

    private fun messageOf(response: String): String =
        try {
            JSONObject(response).optString("message", response)
        } catch (_: Exception) {
            response
        }

    /** Writes the local Room/SQLite data to Firestore through the backend sync endpoint. */
    fun pushSync(
        token: String,
        notes: List<Note>,
        confirms: List<SyncConfirmData>,
        onSuccess: () -> Unit,
        onError: (message: String) -> Unit
    ) {
        executor.execute {
            try {
                val body = JSONObject().apply {
                    put("habits", JSONArray())
                    put("notes", JSONArray(notes.map { it.toJson() }))
                    put("confirms", JSONArray(confirms.map { confirm ->
                        JSONObject()
                            .put("habitName", confirm.habitName)
                            .put("date", confirm.date)
                            .put("eloEarned", confirm.eloEarned)
                    }))
                }.toString()
                sendPostRequest("/api/v1/sync/push", body, token)
                onSuccess()
            } catch (e: Exception) {
                onError(e.message ?: "Chyba synchronizácie s Firestore")
            }
        }
    }

    private fun parseAuthResult(json: JSONObject) = AuthResult(
        token = json.getString("token"),
        userId = json.getString("userId"),
        email = json.getString("email"),
        fullName = json.getString("fullName"),
        totalElo = json.optInt("totalElo", 0),
        currentRank = json.optString("currentRank", "Bronze 1"),
        friendTag = json.optString("friendTag", "")
    )

    private fun sendPostRequest(endpoint: String, body: String, token: String?): String {
        Log.d(TAG, "POST $baseUrl$endpoint")
        val url = URL(baseUrl + endpoint)
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("Content-Type", "application/json")
        conn.setRequestProperty("Accept", "application/json")
        if (token != null) {
            conn.setRequestProperty("Authorization", "Bearer $token")
        }
        conn.doOutput = true
        conn.connectTimeout = 10000
        conn.readTimeout = 20000

        OutputStreamWriter(conn.outputStream).use { writer ->
            writer.write(body)
            writer.flush()
        }

        val responseCode = conn.responseCode
        val stream = if (responseCode in 200..299) conn.inputStream else conn.errorStream
        val response = BufferedReader(InputStreamReader(stream)).use { it.readText() }

        if (responseCode !in 200..299) {
            Log.e(TAG, "HTTP $responseCode $endpoint -> $response")
            throw Exception("HTTP $responseCode: $response")
        }
        return response
    }

    private fun sendRequest(method: String, endpoint: String, body: String?, token: String): String {
        Log.d(TAG, "$method $baseUrl$endpoint")
        val conn = URL(baseUrl + endpoint).openConnection() as HttpURLConnection
        conn.requestMethod = method
        conn.setRequestProperty("Accept", "application/json")
        conn.setRequestProperty("Authorization", "Bearer $token")
        conn.connectTimeout = 10000
        conn.readTimeout = 20000
        if (body != null) {
            conn.setRequestProperty("Content-Type", "application/json")
            conn.doOutput = true
            OutputStreamWriter(conn.outputStream).use { it.write(body) }
        }
        val responseCode = conn.responseCode
        val stream = if (responseCode in 200..299) conn.inputStream else conn.errorStream
        val response = stream?.let { BufferedReader(InputStreamReader(it)).use { r -> r.readText() } }.orEmpty()
        if (responseCode !in 200..299) {
            Log.e(TAG, "HTTP $responseCode $endpoint -> $response")
            throw Exception("HTTP $responseCode: $response")
        }
        return response
    }

    private fun sendGetRequest(endpoint: String, token: String): String {
        Log.d(TAG, "GET $baseUrl$endpoint")
        val url = URL(baseUrl + endpoint)
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.setRequestProperty("Accept", "application/json")
        conn.setRequestProperty("Authorization", "Bearer $token")
        conn.connectTimeout = 10000
        conn.readTimeout = 20000

        val responseCode = conn.responseCode
        val stream = if (responseCode in 200..299) conn.inputStream else conn.errorStream
        val response = BufferedReader(InputStreamReader(stream)).use { it.readText() }

        if (responseCode !in 200..299) {
            Log.e(TAG, "HTTP $responseCode $endpoint -> $response")
            throw Exception("HTTP $responseCode: $response")
        }
        return response
    }
}
