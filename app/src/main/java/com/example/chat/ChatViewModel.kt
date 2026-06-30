package com.example.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.auth.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class ChatViewModel(
    private val chatRepository: ChatRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _users = MutableStateFlow<List<UserProfile>>(emptyList())
    val users: StateFlow<List<UserProfile>> = _users.asStateFlow()

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    init {
        loadUsers()
    }

    private fun loadUsers() {
        val currentUserId = authRepository.currentUserPhone.value ?: "demo_user"
        viewModelScope.launch {
            chatRepository.getAllUsers(currentUserId).collectLatest { userList ->
                _users.value = userList
            }
        }
    }

    fun saveUser(name: String) {
        val currentUserId = authRepository.currentUserPhone.value ?: return
        viewModelScope.launch {
            chatRepository.saveUser(currentUserId, currentUserId, name)
        }
    }

    fun loadMessages(otherUserId: String) {
        val currentUserId = authRepository.currentUserPhone.value ?: "demo_user"
        viewModelScope.launch {
            chatRepository.getMessages(currentUserId, otherUserId).collectLatest { messageList ->
                _messages.value = messageList
            }
        }
    }

    fun sendMessage(otherUserId: String, text: String) {
        if (text.isBlank()) return
        val currentUserId = authRepository.currentUserPhone.value ?: "demo_user"
        viewModelScope.launch {
            chatRepository.sendMessage(currentUserId, otherUserId, text)
        }
    }
}
