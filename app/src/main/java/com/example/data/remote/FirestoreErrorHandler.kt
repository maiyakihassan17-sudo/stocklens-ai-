package com.example.data.remote

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType {
    CREATE,
    UPDATE,
    DELETE,
    LIST,
    GET,
    WRITE
}

object FirestoreErrorHandler {
    private const val TAG = "FirestoreError"

    fun extractFirestoreException(error: Throwable): FirebaseFirestoreException? {
        return generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
    }

    fun handleFirestoreError(
        error: Throwable,
        operationType: OperationType,
        path: String?
    ): Nothing {
        val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        val providerArray = JSONArray().apply {
            currentUser?.providerData?.forEach { info ->
                put(
                    JSONObject().apply {
                        put("providerId", info.providerId)
                        put("displayName", info.displayName ?: JSONObject.NULL)
                        put("email", info.email ?: JSONObject.NULL)
                    }
                )
            }
        }
        val authInfo = JSONObject().apply {
            put("userId", currentUser?.uid ?: JSONObject.NULL)
            put("email", currentUser?.email ?: JSONObject.NULL)
            put("emailVerified", currentUser?.isEmailVerified ?: false)
            put("providerInfo", providerArray)
        }
        val payload = JSONObject().apply {
            put("error", error.localizedMessage ?: error.javaClass.simpleName)
            put("operationType", operationType.name.lowercase())
            put("path", path ?: JSONObject.NULL)
            put("authInfo", authInfo)
        }
        Log.e(TAG, "Firestore Error: $payload", error)
        throw IllegalStateException("Cloud sync error during ${operationType.name.lowercase()}: ${error.localizedMessage ?: "Permission or network issue"}", error)
    }
}
