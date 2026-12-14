package com.example.habtrix.Data.Repositories

import android.content.Context
import android.util.Log
import com.example.habtrix.Data.Database.HabtrixDatabaseHelper
import com.example.habtrix.Network.ApiClient

/**
 * Mirrors local Room/SQLite data (notes + confirmed habits) into Firestore via the backend.
 * The backend de-duplicates confirms and replaces notes by id, so pushing all rows is safe.
 */
object FirestoreSync {
    private const val TAG = "FirestoreSync"

    fun pushNow(context: Context) {
        val token = ApiClient.getAuthToken(context)
        if (token.isNullOrBlank()) return // user is not logged in yet

        val db = HabtrixDatabaseHelper(context.applicationContext)
        ApiClient.pushSync(
            token = token,
            notes = db.getAllNotes(),
            confirms = db.getSyncConfirms(),
            onSuccess = { Log.d(TAG, "Local data mirrored to Firestore") },
            onError = { message -> Log.w(TAG, "Firestore sync failed: $message") }
        )
    }
}
