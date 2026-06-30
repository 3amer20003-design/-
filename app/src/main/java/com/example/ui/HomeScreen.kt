package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.auth.AuthViewModel
import com.example.chat.ChatViewModel
import com.example.chat.UserProfile
import com.example.ui.theme.Emerald600

data class Chat(val id: String, val name: String, val lastMessage: String, val time: String, val unreadCount: Int)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: AuthViewModel,
    chatViewModel: ChatViewModel,
    onNavigateToChat: (String, String) -> Unit,
    onNavigateToLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val userName by viewModel.userName.collectAsState()
    val users by chatViewModel.users.collectAsState()
    val context = LocalContext.current
    
    var deviceContacts by remember { mutableStateOf<List<String>>(emptyList()) }
    var hasContactsPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_CONTACTS
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        hasContactsPermission = isGranted
    }

    LaunchedEffect(hasContactsPermission) {
        if (!hasContactsPermission) {
            try {
                launcher.launch(Manifest.permission.READ_CONTACTS)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        } else {
            // Load contacts
            val contacts = mutableListOf<String>()
            try {
                val cursor = context.contentResolver.query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                    null,
                    null,
                    null
                )
                cursor?.use {
                    val numberIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    while (it.moveToNext()) {
                        val num = it.getString(numberIndex).replace("\\s|-".toRegex(), "")
                        contacts.add(num)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            deviceContacts = contacts
        }
    }

    // Filter users: show users whose phone number matches a device contact (or show all if demo mode)
    val displayedUsers = users.filter { user ->
        val userNum = user.phoneNumber.replace("\\s|-".toRegex(), "")
        deviceContacts.any { contact -> 
            contact.endsWith(userNum) || userNum.endsWith(contact) 
        } || deviceContacts.isEmpty() // Fallback if no contacts found
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            containerColor = Color.White,
            modifier = modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "مراسلة",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    },
                    actions = {
                        IconButton(onClick = { /* TODO */ }) {
                            Icon(Icons.Default.Search, contentDescription = "بحث", tint = Color.White)
                        }
                        var expanded by remember { mutableStateOf(false) }
                        Box {
                            IconButton(onClick = { expanded = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "خيارات إضافية", tint = Color.White)
                            }
                            DropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("تسجيل خروج") },
                                    onClick = {
                                        expanded = false
                                        viewModel.signOut(onNavigateToLogin)
                                    }
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Emerald600)
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { /* TODO: New Chat */ },
                    containerColor = Emerald600,
                    contentColor = Color.White
                ) {
                    Icon(Icons.Default.Add, contentDescription = "محادثة جديدة")
                }
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (displayedUsers.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                            Text("لا يوجد مستخدمين آخرين مسجلين في التطبيق.", color = Color.Gray)
                        }
                    }
                } else {
                    items(displayedUsers) { user ->
                        ChatItem(user = user, onClick = { onNavigateToChat(user.id, user.name.ifEmpty { user.phoneNumber }) })
                        HorizontalDivider(color = Color(0xFFF1F5F9))
                    }
                }
            }
        }
    }
}

@Composable
fun ChatItem(user: UserProfile, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Avatar
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(Color(0xFFE2E8F0)),
            contentAlignment = Alignment.Center
        ) {
            val displayName = user.name.ifEmpty { user.phoneNumber }
            Text(
                text = displayName.take(1),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF64748B)
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        // Name and Message
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = user.name.ifEmpty { user.phoneNumber },
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E293B)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "انقر لبدء المحادثة...",
                fontSize = 14.sp,
                color = Color(0xFF64748B),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Time and Unread Badge
        Column(
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = "",
                fontSize = 12.sp,
                color = Color(0xFF94A3B8),
                fontWeight = FontWeight.Normal
            )
        }
    }
}
