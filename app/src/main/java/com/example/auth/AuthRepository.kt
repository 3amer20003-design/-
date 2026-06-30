package com.example.auth

import android.app.Activity
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val isLoggedIn: StateFlow<Boolean>
    val currentUserPhone: StateFlow<String?>
    val isDemoMode: StateFlow<Boolean>
    val isFirebaseSupported: Boolean

    fun setDemoMode(enabled: Boolean)

    fun sendVerificationCode(
        activity: Activity,
        phoneNumber: String,
        onCodeSent: (verificationId: String, token: Any?) -> Unit,
        onVerificationCompleted: () -> Unit,
        onFailure: (Exception) -> Unit
    )

    fun verifyCode(
        verificationId: String,
        code: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    )

    fun signOut(onSuccess: () -> Unit)
}
