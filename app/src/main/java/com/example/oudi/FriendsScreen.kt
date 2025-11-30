package com.example.oudi.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.oudi.ui.theme.OudiColors
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FriendsScreen(
    onNavigateBack: () -> Unit = {}
) {
    var allUsers by remember { mutableStateOf<List<SimpleUser>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    val firestore = FirebaseFirestore.getInstance()
    val auth = FirebaseAuth.getInstance()
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        isLoading = true
        allUsers = loadAllUsers(firestore, auth)
        isLoading = false
    }

    Scaffold(
        topBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.White,
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = OudiColors.CoralPink
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "FIND FRIENDS",
                        fontWeight = FontWeight.Bold,
                        color = OudiColors.CoralPink,
                        fontSize = 20.sp
                    )
                }
            }
        },
        containerColor = Color(0xFFFAF9F8)
    ) { paddingValues ->
        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = OudiColors.CoralPink)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(allUsers) { user ->
                    UserCard(
                        user = user,
                        onFollowClick = {
                            coroutineScope.launch {
                                followUser(user.userId, firestore, auth)
                                allUsers = loadAllUsers(firestore, auth)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun UserCard(
    user: SimpleUser,
    onFollowClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(OudiColors.PaleRose),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = null,
                        tint = OudiColors.CoralPink,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = user.username,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "${user.followersCount} followers",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
            }

            Button(
                onClick = onFollowClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (user.isFollowing) Color.Gray else OudiColors.CoralPink
                ),
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp)
            ) {
                Text(
                    text = if (user.isFollowing) "Following" else "Follow",
                    color = Color.White,
                    fontSize = 14.sp
                )
            }
        }
    }
}

data class SimpleUser(
    val userId: String,
    val username: String,
    val followersCount: Int,
    val isFollowing: Boolean
)

suspend fun loadAllUsers(
    firestore: FirebaseFirestore,
    auth: FirebaseAuth
): List<SimpleUser> {
    return try {
        val currentUserId = auth.currentUser?.uid ?: return emptyList()

        val usersSnapshot = firestore.collection("users").get().await()

        usersSnapshot.documents.mapNotNull { doc ->
            if (doc.id == currentUserId) return@mapNotNull null

            SimpleUser(
                userId = doc.id,
                username = doc.getString("username") ?: "User",
                followersCount = doc.getLong("followersCount")?.toInt() ?: 0,
                isFollowing = false
            )
        }
    } catch (e: Exception) {
        emptyList()
    }
}

suspend fun followUser(
    targetUserId: String,
    firestore: FirebaseFirestore,
    auth: FirebaseAuth
) {
    try {
        val currentUserId = auth.currentUser?.uid ?: return

        firestore.collection("users")
            .document(targetUserId)
            .update("followersCount", com.google.firebase.firestore.FieldValue.increment(1))
            .await()

    } catch (e: Exception) {
        android.util.Log.e("Friends", "Error following user", e)
    }
}