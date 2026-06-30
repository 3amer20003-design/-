package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.auth.AuthRepositoryImpl
import com.example.auth.FirebaseManager
import com.example.auth.AuthViewModel
import com.example.chat.ChatRepository
import com.example.chat.ChatViewModel
import com.example.ui.ChatScreen
import com.example.ui.HomeScreen
import com.example.ui.LoginScreen
import com.example.ui.ProfileSetupScreen
import com.example.ui.VerifyScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    
    private lateinit var authViewModel: AuthViewModel
    private lateinit var chatViewModel: ChatViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Safely initialize Firebase Manager
        FirebaseManager.initialize(applicationContext)
        
        // Instantiate Repositories & ViewModels
        val authRepository = AuthRepositoryImpl()
        authViewModel = AuthViewModel(authRepository)
        
        val chatRepository = ChatRepository()
        chatViewModel = ChatViewModel(chatRepository, authRepository)
        
        enableEdgeToEdge()
        
        setContent {
            MyApplicationTheme {
                val navController = rememberNavController()
                val isLoggedIn by authViewModel.isLoggedIn.collectAsState()
                
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    // Decide start destination based on current login state
                    val startDestination = if (isLoggedIn) "home" else "login"
                    
                    NavHost(
                        navController = navController,
                        startDestination = startDestination,
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable("login") {
                            LoginScreen(
                                viewModel = authViewModel,
                                onNavigateToVerify = {
                                    navController.navigate("verify")
                                }
                            )
                        }
                        
                        composable("verify") {
                            VerifyScreen(
                                viewModel = authViewModel,
                                onNavigateBack = {
                                    navController.popBackStack()
                                },
                                onNavigateToHome = {
                                    navController.navigate("profile_setup") {
                                        popUpTo("login") { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable("profile_setup") {
                            ProfileSetupScreen(
                                viewModel = authViewModel,
                                chatViewModel = chatViewModel,
                                onNavigateToHome = {
                                    navController.navigate("home") {
                                        popUpTo("profile_setup") { inclusive = true }
                                    }
                                }
                            )
                        }
                        
                        composable("home") {
                            HomeScreen(
                                viewModel = authViewModel,
                                chatViewModel = chatViewModel,
                                onNavigateToChat = { otherUserId, otherUserName ->
                                    navController.navigate("chat/$otherUserId/$otherUserName")
                                },
                                onNavigateToLogin = {
                                    navController.navigate("login") {
                                        popUpTo("home") { inclusive = true }
                                    }
                                }
                            )
                        }
                        
                        composable("chat/{otherUserId}/{otherUserName}") { backStackEntry ->
                            val otherUserId = backStackEntry.arguments?.getString("otherUserId") ?: ""
                            val otherUserName = backStackEntry.arguments?.getString("otherUserName") ?: "مستخدم"
                            ChatScreen(
                                chatViewModel = chatViewModel,
                                otherUserId = otherUserId,
                                otherUserName = otherUserName,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
