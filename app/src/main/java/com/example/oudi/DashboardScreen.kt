package com.example.oudi.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.oudi.ui.theme.OudiColors
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Locale
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.res.painterResource
import com.example.oudi.R
import com.google.firebase.firestore.DocumentSnapshot

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onLogout: () -> Unit,
    onNavigateToChallenge: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onNavigateToFriends: () -> Unit = {}  // ✅ ADD THIS PARAMETER
) {
    var posts by remember { mutableStateOf<List<Post>>(emptyList()) }
    var showCreatePost by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var currentChallenge by remember { mutableStateOf<Challenge?>(null) }
    var timeUntilNext by remember { mutableStateOf("") }
    var refreshTrigger by remember { mutableStateOf(0) }

    val auth = FirebaseAuth.getInstance()
    val firestore = FirebaseFirestore.getInstance()
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    // AUTO-REFRESH: Reload posts when screen becomes visible
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                android.util.Log.d("Dashboard", "📱 SCREEN RESUMED - AUTO REFRESH")
                refreshTrigger++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Load posts when refreshTrigger changes
    LaunchedEffect(refreshTrigger) {
        android.util.Log.d("Dashboard", "📄 Loading posts... (trigger: $refreshTrigger)")
        isLoading = true
        loadPosts(firestore, auth) { loadedPosts ->
            posts = loadedPosts
            isLoading = false
            android.util.Log.d("Dashboard", "✅ Loaded ${loadedPosts.size} posts")
        }

        loadChallengeForDashboard(
            firestore = firestore,
            auth = auth,
            onChallengeLoaded = { challenge ->
                currentChallenge = challenge
            }
        )
    }

    // Challenge countdown timer
    LaunchedEffect(currentChallenge) {
        while (currentChallenge != null) {
            val now = System.currentTimeMillis()
            val remaining = currentChallenge!!.expiresAt - now

            if (remaining <= 0) {
                currentChallenge = null
                break
            }

            val hours = remaining / (1000 * 60 * 60)
            val minutes = (remaining % (1000 * 60 * 60)) / (1000 * 60)
            val seconds = (remaining % (1000 * 60)) / 1000
            timeUntilNext = String.format("%02d:%02d:%02d", hours, minutes, seconds)

            delay(1000)
        }
    }

    if (showCreatePost) {
        CreatePostDialog(
            onDismiss = { showCreatePost = false },
            currentChallenge = currentChallenge,
            onPostCreated = { newPost ->
                // Add new post to the beginning
                posts = listOf(newPost) + posts
                showCreatePost = false

                android.util.Log.d("Dashboard", "✅ Post created - triggering refresh")
                // Force reload to ensure sync across app
                refreshTrigger++

                if (currentChallenge != null && !currentChallenge!!.isCompleted) {
                    coroutineScope.launch {
                        markChallengeCompleted(
                            challengeId = currentChallenge!!.id,
                            firestore = firestore
                        )
                        currentChallenge = currentChallenge!!.copy(isCompleted = true)
                    }
                }
            }
        )
    }

    Scaffold(
        topBar = {
            OudiTopAppBar(
                onNavigateToProfile = onNavigateToProfile,
                onNavigateToFriends = onNavigateToFriends
            )
        },
        bottomBar = {
            OudiBottomNavigationBar(
                currentRoute = "dashboard", // Indicate we're on dashboard
                onDashboardClick = { /* Already on dashboard */ },
                onCameraClick = { showCreatePost = true },
                onChallengeClick = onNavigateToChallenge
            )
        },
        containerColor = Color(0xFFFAF9F8)
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 80.dp)
        ) {
            if (currentChallenge != null && !currentChallenge!!.isCompleted) {
                item {
                    ChallengeBanner(
                        challenge = currentChallenge!!,
                        timeUntilNext = timeUntilNext,
                        onClick = onNavigateToChallenge
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }

            if (isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = OudiColors.CoralPink)
                    }
                }
            } else if (posts.isEmpty()) {
                item {
                    EmptyFeedMessage()
                }
            } else {
                items(posts) { post ->
                    PostCard(
                        post = post,
                        onLikeToggle = {
                            coroutineScope.launch {
                                toggleLike(post.id, firestore, auth)
                                loadPosts(firestore, auth) { loadedPosts ->
                                    posts = loadedPosts
                                }
                            }
                        },
                        onRate = { rating ->
                            coroutineScope.launch {
                                submitRating(post.id, rating, firestore)
                                loadPosts(firestore, auth) { loadedPosts ->
                                    posts = loadedPosts
                                }
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
fun OudiTopAppBar(
    onNavigateToProfile: () -> Unit,
    onNavigateToFriends: () -> Unit  // ✅ ADD THIS PARAMETER
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onNavigateToProfile) {
                Icon(
                    Icons.Filled.Person,
                    contentDescription = "Profile",
                    tint = Color(0xFF55432C)
                )
            }

            Text(
                text = "OUDI",
                fontWeight = FontWeight.Bold,
                color = Color(0xFF55432C),
                fontSize = 20.sp,
                letterSpacing = 1.sp
            )

            IconButton(onClick = onNavigateToFriends) {  // ✅ UPDATE THIS
                Icon(
                    Icons.Filled.People,
                    contentDescription = "Friends",
                    tint = Color(0xFF55432C)
                )
            }
        }
    }
}

@Composable
fun OudiBottomNavigationBar(
    currentRoute: String = "dashboard",
    onDashboardClick: () -> Unit = {},
    onCameraClick: () -> Unit,
    onChallengeClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            shape = RoundedCornerShape(32.dp),
            color = Color.White,
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Dashboard icon (leftmost)
                IconButton(onClick = onDashboardClick) {
                    Icon(
                        Icons.Filled.GridView,
                        contentDescription = "Dashboard",
                        tint = if (currentRoute == "dashboard")
                            Color(0xFF55432C)
                        else
                            Color(0xFF55432C),
                        modifier = Modifier.size(if (currentRoute == "dashboard") 28.dp else 24.dp)
                    )
                }

                // Camera icon (middle)
                IconButton(onClick = onCameraClick) {
                    Icon(
                        Icons.Filled.CameraAlt,
                        contentDescription = "Create Post",
                        tint = Color(0xFF55432C), // Camera always highlighted
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Challenge icon (rightmost)
                IconButton(onClick = onChallengeClick) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_target),
                        contentDescription = "Challenge",
                        tint = Color(0xFF55432C),
                        modifier = Modifier.size(if (currentRoute == "challenge") 28.dp else 24.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ChallengeBanner(
    challenge: Challenge,
    timeUntilNext: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        color = OudiColors.CoralPink,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Today's Challenge: ${challenge.theme}",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Time left: $timeUntilNext",
                color = Color.White,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
fun PostCard(
    post: Post,
    onLikeToggle: () -> Unit,
    onRate: (Float) -> Unit
) {
    var showOptionsMenu by remember { mutableStateOf(false) }
    var showReportSuccess by remember { mutableStateOf(false) }

    // Report success snackbar
    if (showReportSuccess) {
        LaunchedEffect(Unit) {
            kotlinx.coroutines.delay(2000)
            showReportSuccess = false
        }
    }

    // Show options menu
    if (showOptionsMenu) {
        PostOptionsMenu(
            post = post,
            onDismiss = { showOptionsMenu = false },
            onReportSubmitted = {
                showReportSuccess = true
            }
        )
    }

    // Main container column
    Column(modifier = Modifier.fillMaxWidth()) {

        // CARD - Contains ONLY header and image
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Pink header section
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = OudiColors.PaleRose,
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFCE8EC)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.Person,
                                    contentDescription = "Profile",
                                    tint = OudiColors.CoralPink,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column {
                                Text(
                                    text = post.username,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = Color.Black
                                )
                                Text(
                                    text = formatTimeAgo(post.timestamp),
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )
                            }
                        }

                        IconButton(onClick = { showOptionsMenu = true }) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = "More options",
                                tint = Color.Gray
                            )
                        }
                    }
                }

                // Image section
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.75f)
                ) {
                    if (post.imageUrl.isNotEmpty()) {
                        AsyncImage(
                            model = post.imageUrl,
                            contentDescription = "Post image",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else if (post.imageBase64.isNotEmpty()) {
                        Base64ImageDisplay(
                            base64String = post.imageBase64,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }

                    if (post.shoppingLink.isNotEmpty()) {
                        val context = androidx.compose.ui.platform.LocalContext.current

                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp)
                        ) {
                            Surface(
                                modifier = Modifier.size(40.dp),
                                shape = CircleShape,
                                color = Color.White,
                                shadowElevation = 4.dp
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clickable {
                                            try {
                                                // ✅ FIX: Ensure URL has proper scheme
                                                val url = if (post.shoppingLink.startsWith("http://") ||
                                                    post.shoppingLink.startsWith("https://")) {
                                                    post.shoppingLink
                                                } else {
                                                    "https://${post.shoppingLink}"  // Add https:// prefix
                                                }

                                                android.util.Log.d("ShoppingLink", "Opening URL: $url")

                                                val intent = android.content.Intent(
                                                    android.content.Intent.ACTION_VIEW,
                                                    android.net.Uri.parse(url)
                                                )
                                                context.startActivity(intent)
                                            } catch (e: Exception) {
                                                android.util.Log.e("ShoppingLink", "Failed to open link: ${post.shoppingLink}", e)
                                            }
                                        }
                                ) {
                                    Icon(
                                        Icons.Default.ShoppingBag,
                                        contentDescription = "Shopping link",
                                        tint = Color.Black,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Theme tag overlay
                    if (post.theme.isNotEmpty()) {
                        var isThemeRevealed by remember { mutableStateOf(false) }

                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(16.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color.White,
                                shadowElevation = 2.dp,
                                modifier = Modifier.clickable { isThemeRevealed = !isThemeRevealed }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (isThemeRevealed) {
                                        // Show theme text + icon
                                        Text(
                                            text = post.theme,
                                            color = Color.Black,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }

                                    // Always show target icon
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_target),
                                        contentDescription = null,
                                        tint = Color.Unspecified,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        // END OF CARD

        // Caption OUTSIDE card
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = post.caption,
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal,
            color = Color.Black,
            lineHeight = 20.sp,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        // Star rating OUTSIDE card
        Spacer(modifier = Modifier.height(12.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            StarRatingBar(
                rating = post.averageRating,
                onRatingChanged = { newRating -> onRate(newRating) }
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Rate the look!",
                fontSize = 12.sp,
                color = Color.Gray
            )
        }

        // Report success message
        if (showReportSuccess) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                color = Color(0xFF4CAF50).copy(alpha = 0.1f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFF4CAF50),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Report submitted successfully",
                        color = Color(0xFF4CAF50),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun StarRatingBar(
    rating: Float,
    onRatingChanged: (Float) -> Unit
) {
    var selectedRating by remember { mutableFloatStateOf(rating) }

    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 1..5) {
            val isFull = i <= selectedRating
            val isHalf = i - 0.5f == selectedRating
            val isEmpty = i > selectedRating && i - 0.5f > selectedRating

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val isLeftHalf = offset.x < size.width / 2
                            val newRating = if (isLeftHalf) {
                                i - 0.5f
                            } else {
                                i.toFloat()
                            }
                            selectedRating = newRating
                            onRatingChanged(newRating)
                        }
                    }
            ) {
                Icon(
                    imageVector = when {
                        isFull -> Icons.Default.Star
                        isHalf -> Icons.Default.StarHalf
                        else -> Icons.Default.StarBorder
                    },
                    contentDescription = "Star $i",
                    tint = Color(0xFFFFC107),
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
fun EmptyFeedMessage() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Default.PhotoLibrary,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = OudiColors.CoralPink.copy(alpha = 0.5f)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "No posts yet",
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            color = Color.Gray
        )

        Text(
            text = "Be the first to share!",
            fontSize = 14.sp,
            color = Color.Gray
        )
    }
}

fun formatTimeAgo(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp
    return when {
        diff < 60 * 1000 -> "Just now"
        diff < 60 * 60 * 1000 -> "${(diff / (60 * 1000))}m ago"
        diff < 24 * 60 * 60 * 1000 -> "${(diff / (60 * 60 * 1000))}h ago"
        else -> "${(diff / (24 * 60 * 60 * 1000))}d ago"
    }
}

suspend fun loadPosts(
    firestore: FirebaseFirestore,
    auth: FirebaseAuth,
    onPostsLoaded: (List<Post>) -> Unit
) {
    try {
        val currentUserId = auth.currentUser?.uid ?: ""

        val snapshot = firestore.collection("posts")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .get()
            .await()

        val posts = snapshot.documents.mapNotNull { doc ->
            try {
                val likedBy = (doc.get("likedBy") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                val ratingsMap = doc.get("ratings") as? Map<String, Double> ?: emptyMap()
                val ratings = ratingsMap.mapValues { (_, value) -> value.toFloat() }
                val avgRating = if (ratings.isNotEmpty()) {
                    ratings.values.average().toFloat()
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
                    isLiked = likedBy.contains(currentUserId),
                    ratings = ratings,
                    averageRating = avgRating,
                    totalRatings = ratings.size,
                    theme = doc.getString("theme") ?: "",
                    shoppingLink = doc.getString("shoppingLink") ?: ""
                )
            } catch (e: Exception) {
                android.util.Log.e("LoadPosts", "Error parsing post", e)
                null
            }
        }

        onPostsLoaded(posts)
    } catch (e: Exception) {
        android.util.Log.e("LoadPosts", "Error loading posts", e)
        onPostsLoaded(emptyList())
    }
}

suspend fun submitRating(postId: String, rating: Float, firestore: FirebaseFirestore) {
    try {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return

        firestore.collection("posts").document(postId)
            .update("ratings.$userId", rating)
            .await()
    } catch (e: Exception) {
        android.util.Log.e("Rating", "Error submitting rating", e)
    }
}

suspend fun toggleLike(postId: String, firestore: FirebaseFirestore, auth: FirebaseAuth) {
    try {
        val userId = auth.currentUser?.uid ?: return
        val postRef = firestore.collection("posts").document(postId)

        firestore.runTransaction { transaction ->
            val snapshot = transaction.get(postRef)
            val likes = snapshot.getLong("likes")?.toInt() ?: 0
            val likedBy = (snapshot.get("likedBy") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()

            if (likedBy.contains(userId)) {
                transaction.update(postRef, "likes", likes - 1)
                transaction.update(postRef, "likedBy", likedBy - userId)
            } else {
                transaction.update(postRef, "likes", likes + 1)
                transaction.update(postRef, "likedBy", likedBy + userId)
            }
        }.await()
    } catch (e: Exception) {
        android.util.Log.e("Like", "Error toggling like", e)
    }
}

suspend fun markChallengeCompleted(challengeId: String, firestore: FirebaseFirestore) {
    try {
        firestore.collection("challenges")
            .document(challengeId)
            .update("isCompleted", true)
            .await()
    } catch (e: Exception) {
        android.util.Log.e("Challenge", "Error marking challenge completed", e)
    }
}

suspend fun loadChallengeForDashboard(
    firestore: FirebaseFirestore,
    auth: FirebaseAuth,
    onChallengeLoaded: (Challenge?) -> Unit
) {
    try {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            onChallengeLoaded(null)
            return
        }

        val now = System.currentTimeMillis()

        val snapshot = firestore.collection("challenges")
            .whereEqualTo("userId", userId)
            .get()
            .await()

        val challenge = snapshot.documents
            .mapNotNull { doc ->
                val expiresAt = doc.getLong("expiresAt") ?: 0L
                val timestamp = doc.getLong("timestamp") ?: 0L

                if (expiresAt > now) {
                    doc to timestamp
                } else {
                    doc.reference.delete()
                    null
                }
            }
            .maxByOrNull { it.second }
            ?.first
            ?.let { doc ->
                Challenge(
                    id = doc.id,
                    userId = doc.getString("userId") ?: "",
                    theme = doc.getString("theme") ?: "",
                    timestamp = doc.getLong("timestamp") ?: 0L,
                    expiresAt = doc.getLong("expiresAt") ?: 0L,
                    isCompleted = doc.getBoolean("isCompleted") ?: false
                )
            }

        onChallengeLoaded(challenge)
    } catch (e: Exception) {
        android.util.Log.e("Challenge", "Error loading challenge", e)
        onChallengeLoaded(null)
    }
}