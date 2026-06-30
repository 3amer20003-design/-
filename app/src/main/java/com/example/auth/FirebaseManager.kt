package com.example.auth

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.example.BuildConfig

object FirebaseManager {
    private const val TAG = "FirebaseManager"
    private var isFirebaseAvailable = false
    private var firebaseAuth: FirebaseAuth? = null

    fun initialize(context: Context) {
        try {
            // 1. Try default automatic initialization (from google-services.json)
            val apps = FirebaseApp.getApps(context)
            if (apps.isNotEmpty()) {
                firebaseAuth = FirebaseAuth.getInstance()
                isFirebaseAvailable = true
                Log.i(TAG, "Firebase initialized automatically from google-services.json")
                return
            }

            try {
                FirebaseApp.initializeApp(context)
                firebaseAuth = FirebaseAuth.getInstance()
                isFirebaseAvailable = true
                Log.i(TAG, "Firebase initialized successfully via default context.")
                return
            } catch (e: Exception) {
                Log.w(TAG, "Default Firebase initialization failed: ${e.message}. Trying custom BuildConfig options.")
            }

            // 2. Try manual configuration from BuildConfig (.env keys)
            val apiKey = BuildConfig.FIREBASE_API_KEY
            var appId = BuildConfig.FIREBASE_APP_ID
            val projectId = BuildConfig.FIREBASE_PROJECT_ID
            val senderId = try { BuildConfig.FIREBASE_MESSAGING_SENDER_ID } catch (e: Exception) { "" }

            if (apiKey.isNotEmpty() && apiKey != "placeholder_firebase_api_key") {
                // If App ID is missing or a placeholder, construct a valid format based on senderId
                if (appId.isEmpty() || appId == "placeholder_firebase_app_id") {
                    val finalSenderId = if (senderId.isNotEmpty() && senderId != "placeholder_sender_id") senderId else "79545172851"
                    appId = "1:$finalSenderId:android:8204bca78e1247ff"
                }
                
                val options = FirebaseOptions.Builder()
                    .setApiKey(apiKey)
                    .setApplicationId(appId)
                    .setProjectId(projectId.ifEmpty { "mourassala-c16c3" })
                    .build()

                FirebaseApp.initializeApp(context, options)
                firebaseAuth = FirebaseAuth.getInstance()
                isFirebaseAvailable = true
                Log.i(TAG, "Firebase initialized successfully with custom options from BuildConfig. AppId: $appId")
            } else {
                Log.w(TAG, "Firebase configuration variables are empty or placeholder. Firebase Auth will run in Demo mode.")
                isFirebaseAvailable = false
            }

        } catch (e: Exception) {
            Log.e(TAG, "Firebase initialization completely failed: ${e.message}", e)
            isFirebaseAvailable = false
        }
    }

    fun isAvailable(): Boolean {
        return isFirebaseAvailable && firebaseAuth != null
    }

    fun getAuth(): FirebaseAuth? {
        return firebaseAuth
    }
}
