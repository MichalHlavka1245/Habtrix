package com.example.habtrix.Network

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

object ApiClient {
    // 10.0.2.2 points to host machine's localhost from Android Emulator.
    // Replace with your local machine's IP address (e.g. http://192.168.1.X:8080) for physical device testing.
    var baseUrl = "http://10.0.2.2:8080"

    private val executor = Executors.newSingleThreadExecutor()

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
        onSuccess: (token: String) -> Unit,
        onError: (message: String) -> Unit
    ) {
        executor.execute {
            try {
                val json = JSONObject().apply {
                    put("email", email)
                    put("password", pass)
                }
                val response = sendPostRequest("/api/v1/auth/login", json.toString(), null)
                val respJson = JSONObject(response)
                val token = respJson.getString("token")
                onSuccess(token)
            } catch (e: Exception) {
                onError(e.message ?: "Chyba prihlásenia")
            }
        }
    }

    fun register(
        email: String,
        pass: String,
        fullName: String,
        onSuccess: (token: String) -> Unit,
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
                val respJson = JSONObject(response)
                val token = respJson.getString("token")
                onSuccess(token)
            } catch (e: Exception) {
                onError(e.message ?: "Chyba registrácie")
            }
        }
    }

    fun googleAuth(
        idToken: String,
        onSuccess: (token: String) -> Unit,
        onError: (message: String) -> Unit
    ) {
        executor.execute {
            try {
                val json = JSONObject().apply {
                    put("idToken", idToken)
                }
                val response = sendPostRequest("/api/v1/auth/google", json.toString(), null)
                val respJson = JSONObject(response)
                val token = respJson.getString("token")
                onSuccess(token)
            } catch (e: Exception) {
                onError(e.message ?: "Chyba Google prihlásenia")
            }
        }
    }

    fun searchFriends(
        token: String,
        query: String,
        onSuccess: (JSONArray) -> Unit,
        onError: (String) -> Unit
    ) {
        executor.execute {
            try {
                val response = sendGetRequest("/api/v1/friends/search?query=$query", token)
                val jsonArray = JSONArray(response)
                onSuccess(jsonArray)
            } catch (e: Exception) {
                onError(e.message ?: "Chyba vyhľadávania")
            }
        }
    }

    fun getFriendsList(
        token: String,
        onSuccess: (JSONArray) -> Unit,
        onError: (String) -> Unit
    ) {
        executor.execute {
            try {
                val response = sendGetRequest("/api/v1/friends", token)
                val jsonArray = JSONArray(response)
                onSuccess(jsonArray)
            } catch (e: Exception) {
                onError(e.message ?: "Chyba načítania priateľov")
            }
        }
    }

    fun sendFriendRequest(
        token: String,
        targetUserId: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        executor.execute {
            try {
                sendPostRequest("/api/v1/friends/request/$targetUserId", "", token)
                onSuccess()
            } catch (e: Exception) {
                onError(e.message ?: "Chyba odoslania žiadosti")
            }
        }
    }

    fun createLobby(
        token: String,
        name: String,
        onSuccess: (JSONObject) -> Unit,
        onError: (String) -> Unit
    ) {
        executor.execute {
            try {
                val json = JSONObject().apply { put("name", name) }
                val response = sendPostRequest("/api/v1/lobbies/create", json.toString(), token)
                onSuccess(JSONObject(response))
            } catch (e: Exception) {
                onError(e.message ?: "Chyba vytvorenia lobby")
            }
        }
    }

    fun joinLobby(
        token: String,
        code: String,
        onSuccess: (JSONObject) -> Unit,
        onError: (String) -> Unit
    ) {
        executor.execute {
            try {
                val json = JSONObject().apply { put("inviteCode", code) }
                val response = sendPostRequest("/api/v1/lobbies/join", json.toString(), token)
                onSuccess(JSONObject(response))
            } catch (e: Exception) {
                onError(e.message ?: "Chyba pripojenia do lobby")
            }
        }
    }

    private fun sendPostRequest(endpoint: String, body: String, token: String?): String {
        val url = URL(baseUrl + endpoint)
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("Content-Type", "application/json")
        conn.setRequestProperty("Accept", "application/json")
        if (token != null) {
            conn.setRequestProperty("Authorization", "Bearer $token")
        }
        conn.doOutput = true
        conn.connectTimeout = 5000
        conn.readTimeout = 5000

        OutputStreamWriter(conn.outputStream).use { writer ->
            writer.write(body)
            writer.flush()
        }

        val responseCode = conn.responseCode
        val stream = if (responseCode in 200..299) conn.inputStream else conn.errorStream
        val response = BufferedReader(InputStreamReader(stream)).use { it.readText() }

        if (responseCode !in 200..299) {
            throw Exception("HTTP $responseCode: $response")
        }
        return response
    }

    private fun sendGetRequest(endpoint: String, token: String): String {
        val url = URL(baseUrl + endpoint)
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.setRequestProperty("Accept", "application/json")
        conn.setRequestProperty("Authorization", "Bearer $token")
        conn.connectTimeout = 5000
        conn.readTimeout = 5000

        val responseCode = conn.responseCode
        val stream = if (responseCode in 200..299) conn.inputStream else conn.errorStream
        val response = BufferedReader(InputStreamReader(stream)).use { it.readText() }

        if (responseCode !in 200..299) {
            throw Exception("HTTP $responseCode: $response")
        }
        return response
    }
}
