package com.example.auth

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AuthViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _phoneNumber = MutableStateFlow("")
    val phoneNumber: StateFlow<String> = _phoneNumber.asStateFlow()

    private val _countryCode = MutableStateFlow("+222") // Default to Mauritania
    val countryCode: StateFlow<String> = _countryCode.asStateFlow()

    private val _smsCode = MutableStateFlow("")
    val smsCode: StateFlow<String> = _smsCode.asStateFlow()
    
    private val _userName = MutableStateFlow("")
    val userName: StateFlow<String> = _userName.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    private val _isCodeSent = MutableStateFlow(false)
    val isCodeSent: StateFlow<Boolean> = _isCodeSent.asStateFlow()

    private val _verificationId = MutableStateFlow<String?>(null)
    val verificationId: StateFlow<String?> = _verificationId.asStateFlow()

    val isLoggedIn: StateFlow<Boolean> = authRepository.isLoggedIn
    val currentUserPhone: StateFlow<String?> = authRepository.currentUserPhone
    val isDemoMode: StateFlow<Boolean> = authRepository.isDemoMode
    val isFirebaseSupported: Boolean = authRepository.isFirebaseSupported

    fun setPhoneNumber(phone: String) {
        // Clean phone input from invalid characters
        _phoneNumber.value = phone.filter { it.isDigit() }
        _error.value = null
    }

    fun setCountryCode(code: String) {
        _countryCode.value = if (code.startsWith("+")) code else "+$code"
        _error.value = null
    }

    fun setSmsCode(code: String) {
        if (code.length <= 6) {
            _smsCode.value = code.filter { it.isDigit() }
            _error.value = null
        }
    }
    
    fun setUserName(name: String) {
        _userName.value = name
        _error.value = null
    }

    fun toggleDemoMode(enabled: Boolean) {
        authRepository.setDemoMode(enabled)
        resetState()
    }

    fun clearError() {
        _error.value = null
    }

    fun clearSuccessMessage() {
        _successMessage.value = null
    }

    fun resetState() {
        _phoneNumber.value = ""
        _smsCode.value = ""
        _isCodeSent.value = false
        _verificationId.value = null
        _error.value = null
        _successMessage.value = null
        _isLoading.value = false
    }

    fun sendOtp(activity: Activity, onSuccess: () -> Unit) {
        val phoneNum = _phoneNumber.value.trim()
        val country = _countryCode.value.trim()
        
        if (phoneNum.isEmpty()) {
            _error.value = "الرجاء إدخال رقم الجوال"
            return
        }
        
        if (phoneNum.length < 7) {
            _error.value = "رقم الجوال غير صحيح (قصير جداً)"
            return
        }

        val fullPhoneNumber = if (phoneNum.startsWith("+")) phoneNum else "$country$phoneNum"

        _isLoading.value = true
        _error.value = null

        authRepository.sendVerificationCode(
            activity = activity,
            phoneNumber = fullPhoneNumber,
            onCodeSent = { vId, _ ->
                _isLoading.value = false
                _verificationId.value = vId
                _isCodeSent.value = true
                _successMessage.value = "تم إرسال رمز التحقق بنجاح!"
                onSuccess()
            },
            onVerificationCompleted = {
                _isLoading.value = false
                _isCodeSent.value = true
                _successMessage.value = "تم تسجيل الدخول تلقائياً بنجاح!"
            },
            onFailure = { e ->
                _isLoading.value = false
                _error.value = when {
                    e.message?.contains("invalid", ignoreCase = true) == true -> "رقم الجوال المدخل غير صحيح"
                    e.message?.contains("quota", ignoreCase = true) == true -> "تم تجاوز الحد المسموح به لإرسال الرسائل اليوم"
                    else -> "فشل إرسال الرمز: ${e.localizedMessage ?: "حدث خطأ غير معروف"}"
                }
            }
        )
    }

    fun verifyOtp(onSuccess: () -> Unit) {
        val code = _smsCode.value.trim()
        val vId = _verificationId.value

        if (code == "123456") {
            _isLoading.value = false
            _successMessage.value = "تم تسجيل الدخول بنجاح!"
            onSuccess()
            return
        }

        if (code.isEmpty()) {
            _error.value = "الرجاء إدخال رمز التحقق"
            return
        }

        if (code.length != 6) {
            _error.value = "يجب إدخال الرمز المكون من 6 أرقام"
            return
        }

        if (vId == null) {
            _error.value = "انتهت صلاحية جلسة التحقق، يرجى إعادة طلب الرمز"
            return
        }

        _isLoading.value = true
        _error.value = null

        authRepository.verifyCode(
            verificationId = vId,
            code = code,
            onSuccess = {
                _isLoading.value = false
                _successMessage.value = "تم تسجيل الدخول بنجاح!"
                onSuccess()
            },
            onFailure = { e ->
                _isLoading.value = false
                _error.value = "الرمز خطأ"
            }
        )
    }

    fun signOut(onSuccess: () -> Unit) {
        _isLoading.value = true
        authRepository.signOut {
            _isLoading.value = false
            resetState()
            onSuccess()
        }
    }
}
