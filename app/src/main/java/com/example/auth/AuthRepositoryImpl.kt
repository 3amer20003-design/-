package com.example.auth

import android.app.Activity
import android.util.Log
import com.google.firebase.FirebaseException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class AuthRepositoryImpl : AuthRepository {
    private val _isLoggedIn = MutableStateFlow(false)
    override val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _currentUserPhone = MutableStateFlow<String?>(null)
    override val currentUserPhone: StateFlow<String?> = _currentUserPhone.asStateFlow()

    private val _isDemoMode = MutableStateFlow(true)
    override val isDemoMode: StateFlow<Boolean> = _isDemoMode.asStateFlow()

    override val isFirebaseSupported: Boolean
        get() = FirebaseManager.isAvailable()

    init {
        // Automatically set demo mode based on Firebase availability
        val available = FirebaseManager.isAvailable()
        _isDemoMode.value = !available
        
        Log.d("AuthRepositoryImpl", "Firebase supported: $available. Initial DemoMode: ${_isDemoMode.value}")
        if (available) {
            val auth = FirebaseManager.getAuth()
            val user = auth?.currentUser
            if (user != null) {
                _isLoggedIn.value = true
                _currentUserPhone.value = user.phoneNumber
            }
        }
    }

    override fun setDemoMode(enabled: Boolean) {
        if (enabled) {
            _isDemoMode.value = true
            // Reset state
            _isLoggedIn.value = false
            _currentUserPhone.value = null
            Log.d("AuthRepositoryImpl", "Demo Mode activated manually.")
        } else {
            if (isFirebaseSupported) {
                _isDemoMode.value = false
                val auth = FirebaseManager.getAuth()
                val user = auth?.currentUser
                if (user != null) {
                    _isLoggedIn.value = true
                    _currentUserPhone.value = user.phoneNumber
                } else {
                    _isLoggedIn.value = false
                    _currentUserPhone.value = null
                }
                Log.d("AuthRepositoryImpl", "Real Firebase Mode activated manually.")
            } else {
                Log.w("AuthRepositoryImpl", "Cannot disable demo mode: Firebase is not available.")
                _isDemoMode.value = true
            }
        }
    }

    override fun sendVerificationCode(
        activity: Activity,
        phoneNumber: String,
        onCodeSent: (verificationId: String, token: Any?) -> Unit,
        onVerificationCompleted: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        if (_isDemoMode.value) {
            // Simulated / Demo Phone Auth Flow
            CoroutineScope(Dispatchers.Main).launch {
                Log.d("AuthRepositoryImpl", "Sending verification code (DEMO) to $phoneNumber")
                // Simulate network latency
                delay(1200)
                
                // standard simulation verification ID
                onCodeSent("demo_verification_id_123456", null)
            }
        } else {
            // Real Firebase Phone Auth Flow
            val auth = FirebaseManager.getAuth() ?: run {
                onFailure(IllegalStateException("Firebase Auth is not available."))
                return
            }

            Log.d("AuthRepositoryImpl", "Sending verification code (REAL) to $phoneNumber")
            val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                    Log.d("AuthRepositoryImpl", "onVerificationCompleted: credential code: ${credential.smsCode}")
                    auth.signInWithCredential(credential)
                        .addOnSuccessListener { authResult ->
                            _isLoggedIn.value = true
                            _currentUserPhone.value = authResult.user?.phoneNumber
                            onVerificationCompleted()
                        }
                        .addOnFailureListener { e ->
                            onFailure(e)
                        }
                }

                override fun onVerificationFailed(e: FirebaseException) {
                    Log.e("AuthRepositoryImpl", "onVerificationFailed", e)
                    onFailure(e)
                }

                override fun onCodeSent(
                    verificationId: String,
                    token: PhoneAuthProvider.ForceResendingToken
                ) {
                    Log.d("AuthRepositoryImpl", "onCodeSent: $verificationId")
                    onCodeSent(verificationId, token)
                }
            }

            try {
                val options = PhoneAuthOptions.newBuilder(auth)
                    .setPhoneNumber(phoneNumber)
                    .setTimeout(60L, TimeUnit.SECONDS)
                    .setActivity(activity)
                    .setCallbacks(callbacks)
                    .build()

                PhoneAuthProvider.verifyPhoneNumber(options)
            } catch (e: Exception) {
                onFailure(e)
            }
        }
    }

    override fun verifyCode(
        verificationId: String,
        code: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        if (_isDemoMode.value) {
            // Simulated/Demo verify OTP
            CoroutineScope(Dispatchers.Main).launch {
                Log.d("AuthRepositoryImpl", "Verifying code (DEMO): $code")
                delay(1000)
                // For demonstration, let's accept '123456' as the correct code
                if (code == "123456") {
                    _isLoggedIn.value = true
                    _currentUserPhone.value = "+966501234567"
                    onSuccess()
                } else {
                    onFailure(IllegalArgumentException("الرمز غير صحيح"))
                }
            }
        } else {
            // Real Firebase verification
            val auth = FirebaseManager.getAuth() ?: run {
                onFailure(IllegalStateException("Firebase Auth is not available."))
                return
            }

            try {
                val credential = PhoneAuthProvider.getCredential(verificationId, code)
                auth.signInWithCredential(credential)
                    .addOnSuccessListener { authResult ->
                        _isLoggedIn.value = true
                        _currentUserPhone.value = authResult.user?.phoneNumber
                        onSuccess()
                    }
                    .addOnFailureListener { e ->
                        onFailure(e)
                    }
            } catch (e: Exception) {
                onFailure(e)
            }
        }
    }

    override fun signOut(onSuccess: () -> Unit) {
        if (_isDemoMode.value) {
            _isLoggedIn.value = false
            _currentUserPhone.value = null
            onSuccess()
        } else {
            val auth = FirebaseManager.getAuth()
            auth?.signOut()
            _isLoggedIn.value = false
            _currentUserPhone.value = null
            onSuccess()
        }
    }
}
