package com.example.oudi.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.oudi.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.io.ByteArrayOutputStream
import androidx.compose.ui.res.painterResource

data class UserProfile(
    val userId: String = "",
    val username: String = "",
    val email: String = "",
    val bio: String = "Fashion enthusiast 💗",
    val styles: List<String> = emptyList(),
    val heightCm: Int = 0,
    val weightKg: Int = 0,
    val postsCount: Int = 0,
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val avatarUrl: String = ""
)

private object ProfileColors {
    val Background = Color(0xFFFBF9F7)
    val TextBrown = Color(0xFF6B4F4F)
    val TextGray = Color(0xFF9E8E8A)
    val AccentPink = Color(0xFFFF7B93)
    val CardPink = Color(0xFFFCE8EC)
    val ButtonBrown = Color(0xFFD3B8AE)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onNavigateBack: () -> Unit = {},
    onEditProfile: () -> Unit = {},
    onNavigateToDiary: () -> Unit = {},
    onLogout: () -> Unit = {}
) {
    var userProfile by remember { mutableStateOf<UserProfile?>(null) }
    var userPosts by remember { mutableStateOf<List<Post>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var isUploadingImage by remember { mutableStateOf(false) }
    var refreshTrigger by remember { mutableStateOf(0) } // ✅ ADD THIS

    val auth = FirebaseAuth.getInstance()
    val firestore = FirebaseFirestore.getInstance()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Image picker launcher
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            android.util.Log.d("ProfileScreen", "🖼️ Image selected: $uri")
            coroutineScope.launch {
                isUploadingImage = true
                uploadProfilePicture(
                    imageUri = it,
                    context = context,
                    firestore = firestore,
                    auth = auth,
                    onSuccess = { imageUrl ->
                        android.util.Log.d("ProfileScreen", "✅ Upload complete, updating UI")
                        userProfile = userProfile?.copy(avatarUrl = imageUrl)
                        isUploadingImage = false
                        refreshTrigger++ // ✅ Trigger refresh to reload data
                    },
                    onError = { error ->
                        android.util.Log.e("ProfileScreen", "❌ Upload failed: $error")
                        isUploadingImage = false
                    }
                )
            }
        }
    }

    // ✅ FIX: Reload profile when refreshTrigger changes
    LaunchedEffect(refreshTrigger) {
        android.util.Log.d("ProfileScreen", "🔄 Loading profile data (trigger: $refreshTrigger)")
        isLoading = true
        val profile = loadUserProfileData(firestore, auth)
        if (profile != null) {
            android.util.Log.d("ProfileScreen", "✅ Profile loaded, avatar URL: ${profile.avatarUrl}")
            val posts = loadUserPostsData(firestore, auth)
            userPosts = posts
            userProfile = profile.copy(postsCount = posts.size)
        } else {
            android.util.Log.e("ProfileScreen", "❌ Failed to load profile")
        }
        isLoading = false
    }


    // Logout Confirmation Dialog
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = {
                Text(
                    text = "Logout",
                    fontWeight = FontWeight.Bold,
                    color = ProfileColors.TextBrown
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to logout?",
                    color = ProfileColors.TextGray
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        onLogout()
                    }
                ) {
                    Text("Logout", color = ProfileColors.AccentPink, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancel", color = ProfileColors.TextGray)
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(16.dp)
        )
    }

    Scaffold(
        topBar = {
            ProfileTopAppBar(
                onNavigateBack = onNavigateBack,
                onNavigateToSettings = onEditProfile,
                onLogoutClick = { showLogoutDialog = true }
            )
        },
        containerColor = ProfileColors.Background
    ) { paddingValues ->
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ProfileColors.AccentPink)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    ProfileHeaderSection(
                        profile = userProfile,
                        onAvatarClick = { imagePickerLauncher.launch("image/*") },
                        isUploading = isUploadingImage
                    )
                    Spacer(modifier = Modifier.height(32.dp))
                }
                item {
                    PinsSection(posts = userPosts.take(5))
                    Spacer(modifier = Modifier.height(32.dp))
                }
                item {
                    MyDiarySection(onNavigateToDiary = onNavigateToDiary)
                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
        }
    }
}

@Composable
private fun ProfileTopAppBar(
    onNavigateBack: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onLogoutClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ProfileColors.Background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onNavigateBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = ProfileColors.TextBrown
                )
            }
            Text(
                text = "PROFILE",
                color = ProfileColors.TextBrown,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
            Row {
                IconButton(onClick = onNavigateToSettings) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = ProfileColors.TextBrown
                    )
                }
                IconButton(onClick = onLogoutClick) {
                    Icon(
                        Icons.Default.Logout,
                        contentDescription = "Logout",
                        tint = ProfileColors.AccentPink
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileHeaderSection(
    profile: UserProfile?,
    onAvatarClick: () -> Unit = {},
    isUploading: Boolean = false
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier.clickable { onAvatarClick() }
            ) {
                // Profile picture
                if (profile?.avatarUrl.isNullOrEmpty()) {
                    // Default avatar
                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .clip(CircleShape)
                            .border(3.dp, ProfileColors.AccentPink, CircleShape)
                            .background(ProfileColors.CardPink),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = "Profile Picture",
                            tint = ProfileColors.AccentPink,
                            modifier = Modifier.size(60.dp)
                        )
                    }
                } else {
                    AsyncImage(
                        model = profile.avatarUrl,
                        contentDescription = "Profile Picture",
                        modifier = Modifier
                            .size(120.dp)
                            .clip(CircleShape)
                            .border(3.dp, ProfileColors.AccentPink, CircleShape),
                        contentScale = ContentScale.Crop,
                        placeholder = painterResource(id = android.R.drawable.ic_menu_report_image),
                        error = painterResource(id = android.R.drawable.ic_menu_report_image)
                    )
                }

                // Upload indicator
                if (isUploading) {
                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.5f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Color.White)
                    }
                }

                // Camera icon overlay
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 4.dp, y = 4.dp)
                        .size(32.dp)
                        .background(ProfileColors.AccentPink, CircleShape)
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.CameraAlt,
                        contentDescription = "Change photo",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Streak badge
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = 12.dp),
                color = Color.White,
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "🔥",
                        fontSize = 16.sp
                    )
                    Text(
                        text = "2",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = ProfileColors.AccentPink
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = profile?.username ?: "username",
            color = ProfileColors.TextBrown,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                Icons.Default.Favorite,
                contentDescription = null,
                tint = ProfileColors.TextGray,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "${profile?.heightCm ?: 0} cm - ${profile?.weightKg ?: 0} kg",
                color = ProfileColors.TextGray,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun PinsSection(posts: List<Post>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "PINS",
            color = ProfileColors.TextBrown,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
        if (posts.isEmpty()) {
            Text(
                text = "No pins to show.",
                color = ProfileColors.TextGray,
                fontSize = 14.sp,
                modifier = Modifier.padding(vertical = 16.dp)
            )
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(posts) { post ->
                    if (post.imageUrl.isNotEmpty()) {
                        AsyncImage(
                            model = post.imageUrl,
                            contentDescription = "Pinned Post",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(100.dp, 150.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    } else if (post.imageBase64.isNotEmpty()) {
                        Base64ImageDisplay(
                            base64String = post.imageBase64,
                            modifier = Modifier
                                .size(100.dp, 150.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MyDiarySection(onNavigateToDiary: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "MY DIARY",
            color = ProfileColors.TextBrown,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = ProfileColors.CardPink)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "RECENTS",
                    color = ProfileColors.TextBrown.copy(alpha = 0.8f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(6) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .background(Color.White, RoundedCornerShape(12.dp))
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(6) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .background(Color.White, RoundedCornerShape(12.dp))
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onNavigateToDiary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ProfileColors.ButtonBrown,
                        contentColor = Color.White
                    )
                ) {
                    Text(text = "VIEW MY DIARY", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

suspend fun loadUserProfileData(
    firestore: FirebaseFirestore,
    auth: FirebaseAuth
): UserProfile? {
    return try {
        val currentUser = auth.currentUser ?: return null
        val userId = currentUser.uid

        val prefsDoc = firestore.collection("userPreferences")
            .document(userId)
            .get()
            .await()
        val prefs = prefsDoc.toObject(UserPreferences::class.java) ?: UserPreferences()

        val userDoc = firestore.collection("users")
            .document(userId)
            .get()
            .await()

        UserProfile(
            userId = userId,
            username = userDoc.getString("username") ?: currentUser.email?.substringBefore("@") ?: "User",
            email = currentUser.email ?: "",
            bio = userDoc.getString("bio") ?: "Fashion enthusiast 💗",
            styles = prefs.styles,
            heightCm = prefs.heightCm,
            weightKg = prefs.weightKg,
            postsCount = 0,
            followersCount = userDoc.getLong("followersCount")?.toInt() ?: 0,
            followingCount = userDoc.getLong("followingCount")?.toInt() ?: 0,
            avatarUrl = userDoc.getString("avatarUrl") ?: ""
        )
    } catch (e: Exception) {
        android.util.Log.e("ProfileScreen", "Error loading user profile", e)
        null
    }
}

suspend fun loadUserPostsData(
    firestore: FirebaseFirestore,
    auth: FirebaseAuth
): List<Post> {
    return try {
        val currentUser = auth.currentUser ?: return emptyList()
        val userId = currentUser.uid

        val snapshot = firestore.collection("posts")
            .whereEqualTo("userId", userId)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .get()
            .await()

        snapshot.documents.mapNotNull { doc ->
            try {
                val ratingsMap = doc.get("ratings") as? Map<String, Double> ?: emptyMap()
                val ratings = ratingsMap.mapValues { it.value.toFloat() }
                val avgRating = if (ratings.isNotEmpty()) {
                    ratings.values.sum() / ratings.size.toFloat()
                } else 0f

                Post(
                    id = doc.id,
                    userId = doc.getString("userId") ?: "",
                    username = doc.getString("username") ?: "Unknown",
                    userAvatar = doc.getString("userAvatar") ?: "",
                    imageUrl = doc.getString("imageUrl") ?: "",
                    imageBase64 = doc.getString("imageBase64") ?: "",
                    caption = doc.getString("caption") ?: "",
                    timestamp = doc.getLong("timestamp") ?: 0L,
                    likes = doc.getLong("likes")?.toInt() ?: 0,
                    isLiked = false,
                    ratings = ratings,
                    averageRating = avgRating,
                    totalRatings = ratings.size
                )
            } catch (e: Exception) {
                android.util.Log.e("ProfileScreen", "Error parsing post", e)
                null
            }
        }
    } catch (e: Exception) {
        android.util.Log.e("ProfileScreen", "Error loading user posts", e)
        emptyList()
    }
}

// Replace the uploadProfilePicture function in ProfileScreen.kt with this:

suspend fun uploadProfilePicture(
    imageUri: Uri,
    context: Context,
    firestore: FirebaseFirestore,
    auth: FirebaseAuth,
    onSuccess: (String) -> Unit,
    onError: (String) -> Unit
) {
    try {
        val userId = auth.currentUser?.uid ?: throw Exception("User not logged in")

        android.util.Log.d("ProfilePic", "========================================")
        android.util.Log.d("ProfilePic", "📸 Starting profile picture upload")
        android.util.Log.d("ProfilePic", "User ID: $userId")
        android.util.Log.d("ProfilePic", "Image URI: $imageUri")

        // ✅ Upload to Firebase Storage
        val imageUrl = com.example.oudi.utils.StorageHelper.uploadProfilePicture(
            imageUri = imageUri,
            context = context,
            userId = userId
        )

        android.util.Log.d("ProfilePic", "✅ Upload successful")
        android.util.Log.d("ProfilePic", "Image URL: $imageUrl")

        // ✅ Check if user document exists
        val userDoc = firestore.collection("users").document(userId).get().await()

        if (userDoc.exists()) {
            // Update existing document
            android.util.Log.d("ProfilePic", "📝 Updating existing user document")
            firestore.collection("users")
                .document(userId)
                .update("avatarUrl", imageUrl)
                .await()
        } else {
            // Create new document
            android.util.Log.d("ProfilePic", "🆕 Creating new user document")
            val username = auth.currentUser?.email?.substringBefore("@") ?: "User"
            firestore.collection("users")
                .document(userId)
                .set(hashMapOf(
                    "username" to username,
                    "avatarUrl" to imageUrl,
                    "bio" to "Fashion enthusiast 💗",
                    "followersCount" to 0,
                    "followingCount" to 0
                ))
                .await()
        }

        android.util.Log.d("ProfilePic", "✅ Firestore updated successfully")
        android.util.Log.d("ProfilePic", "========================================")

        // ✅ Return the URL (not base64)
        onSuccess(imageUrl)

    } catch (e: Exception) {
        android.util.Log.e("ProfilePic", "========================================")
        android.util.Log.e("ProfilePic", "❌ Error uploading profile picture", e)
        android.util.Log.e("ProfilePic", "Error message: ${e.message}")
        android.util.Log.e("ProfilePic", "========================================")
        onError(e.message ?: "Failed to upload image")
    }
}