package com.example.oudi.ui.screens

import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.oudi.ui.theme.OudiColors
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*
import coil.compose.AsyncImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryCalendarScreen(
    onNavigateBack: () -> Unit = {}
) {
    var allUserPosts by remember { mutableStateOf<List<Post>>(emptyList()) }
    var selectedDate by remember { mutableStateOf<Date?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var refreshTrigger by remember { mutableStateOf(0) }
    var currentMonth by remember { mutableStateOf(Calendar.getInstance()) }

    val auth = FirebaseAuth.getInstance()
    val firestore = FirebaseFirestore.getInstance()
    val lifecycleOwner = LocalLifecycleOwner.current

    // AUTO-REFRESH: Reload posts when screen becomes visible
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                Log.d("DiaryCalendar", "📱 SCREEN RESUMED - AUTO REFRESH")
                refreshTrigger++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Load posts every time refreshTrigger changes
    LaunchedEffect(refreshTrigger) {
        try {
            Log.d("DiaryCalendar", "🔥 LOADING USER POSTS")
            isLoading = true
            errorMessage = null
            loadUserDiaryPosts(
                firestore = firestore,
                auth = auth,
                onPostsLoaded = { posts ->
                    allUserPosts = posts
                    isLoading = false
                    Log.d("DiaryCalendar", "✅ LOADED ${posts.size} posts")
                },
                onError = { msg ->
                    isLoading = false
                    errorMessage = msg
                    Log.e("DiaryCalendar", "❌ Failed to load posts: $msg")
                }
            )
        } catch (e: Exception) {
            Log.e("DiaryCalendar", "❌ EXCEPTION LOADING POSTS", e)
            isLoading = false
            errorMessage = "Failed to load diary: ${e.message}"
        }
    }

    // Filter posts by selected date
    val filteredPosts = remember(allUserPosts, selectedDate) {
        if (selectedDate != null) {
            val calendar = Calendar.getInstance().apply {
                time = selectedDate!!
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startOfDay = calendar.timeInMillis
            val endOfDay = startOfDay + (24 * 60 * 60 * 1000) - 1

            allUserPosts.filter { post ->
                post.timestamp in startOfDay..endOfDay
            }
        } else {
            allUserPosts
        }
    }

    // Get dates that have posts
    val datesWithPosts = remember(allUserPosts) {
        allUserPosts.map { post ->
            val calendar = Calendar.getInstance().apply {
                timeInMillis = post.timestamp
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            calendar.time
        }.toSet()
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
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = OudiColors.CoralPink
                        )
                    }

                    Text(
                        text = "MY DIARY",
                        fontWeight = FontWeight.Bold,
                        color = OudiColors.CoralPink,
                        fontSize = 20.sp,
                        letterSpacing = 1.sp
                    )

                    IconButton(
                        onClick = { refreshTrigger++ },
                        enabled = !isLoading
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            tint = if (isLoading) Color.Gray else OudiColors.CoralPink
                        )
                    }
                }
            }
        },
        containerColor = Color(0xFFFAF9F8)
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when {
                isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            CircularProgressIndicator(
                                color = OudiColors.CoralPink
                            )
                            Text(
                                text = "Loading your diary...",
                                color = Color.Gray,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                allUserPosts.isEmpty() -> {
                    EmptyDiaryMessage(
                        errorMessage = errorMessage,
                        onRetry = { refreshTrigger++ }
                    )
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Calendar Section
                        item {
                            CalendarCard(
                                currentMonth = currentMonth,
                                datesWithPosts = datesWithPosts,
                                selectedDate = selectedDate,
                                onDateSelected = { date -> selectedDate = date },
                                onMonthChanged = { newMonth -> currentMonth = newMonth },
                                onClearSelection = { selectedDate = null }
                            )
                        }

                        // Posts count header
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (selectedDate != null) {
                                        "Posts on ${SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(selectedDate)}"
                                    } else {
                                        "All Posts (${filteredPosts.size})"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black,
                                    fontSize = 16.sp
                                )

                                if (selectedDate != null) {
                                    TextButton(onClick = { selectedDate = null }) {
                                        Text(
                                            "Show All",
                                            color = OudiColors.CoralPink,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            }
                        }

                        // Posts list
                        if (filteredPosts.isEmpty() && selectedDate != null) {
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(
                                        containerColor = OudiColors.PaleRose.copy(alpha = 0.3f)
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(32.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            Icons.Default.CalendarToday,
                                            contentDescription = null,
                                            tint = Color.Gray,
                                            modifier = Modifier.size(48.dp)
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Text(
                                            text = "No posts on this date",
                                            color = Color.Gray,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            }
                        }

                        items(filteredPosts) { post ->
                            DiaryPostCard(post = post)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CalendarCard(
    currentMonth: Calendar,
    datesWithPosts: Set<Date>,
    selectedDate: Date?,
    onDateSelected: (Date) -> Unit,
    onMonthChanged: (Calendar) -> Unit,
    onClearSelection: () -> Unit
) {
    val monthFormat = SimpleDateFormat("MMMM yyyy", Locale.getDefault())

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Month navigation
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    val newMonth = currentMonth.clone() as Calendar
                    newMonth.add(Calendar.MONTH, -1)
                    onMonthChanged(newMonth)
                }) {
                    Icon(
                        Icons.Default.ChevronLeft,
                        contentDescription = "Previous month",
                        tint = OudiColors.CoralPink
                    )
                }

                Text(
                    text = monthFormat.format(currentMonth.time),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = Color.Black
                )

                IconButton(onClick = {
                    val newMonth = currentMonth.clone() as Calendar
                    newMonth.add(Calendar.MONTH, 1)
                    onMonthChanged(newMonth)
                }) {
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = "Next month",
                        tint = OudiColors.CoralPink
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Weekday headers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { day ->
                    Text(
                        text = day,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Gray,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Calendar grid
            CalendarGrid(
                currentMonth = currentMonth,
                datesWithPosts = datesWithPosts,
                selectedDate = selectedDate,
                onDateSelected = onDateSelected
            )
        }
    }
}

@Composable
fun CalendarGrid(
    currentMonth: Calendar,
    datesWithPosts: Set<Date>,
    selectedDate: Date?,
    onDateSelected: (Date) -> Unit
) {
    val firstDayOfMonth = (currentMonth.clone() as Calendar).apply {
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val lastDayOfMonth = (currentMonth.clone() as Calendar).apply {
        set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
    }

    val firstDayOfWeek = firstDayOfMonth.get(Calendar.DAY_OF_WEEK) - 1
    val daysInMonth = lastDayOfMonth.get(Calendar.DAY_OF_MONTH)

    val totalCells = ((firstDayOfWeek + daysInMonth + 6) / 7) * 7

    LazyVerticalGrid(
        columns = GridCells.Fixed(7),
        modifier = Modifier
            .fillMaxWidth()
            .height(((totalCells / 7) * 48).dp),
        userScrollEnabled = false
    ) {
        items(totalCells) { index ->
            if (index < firstDayOfWeek || index >= firstDayOfWeek + daysInMonth) {
                // Empty cell
                Box(modifier = Modifier.size(40.dp))
            } else {
                val dayOfMonth = index - firstDayOfWeek + 1
                val date = (currentMonth.clone() as Calendar).apply {
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.time

                val hasPost = datesWithPosts.contains(date)
                val isSelected = selectedDate?.let {
                    val selectedCal = Calendar.getInstance().apply { time = it }
                    val dateCal = Calendar.getInstance().apply { time = date }
                    selectedCal.get(Calendar.YEAR) == dateCal.get(Calendar.YEAR) &&
                            selectedCal.get(Calendar.DAY_OF_YEAR) == dateCal.get(Calendar.DAY_OF_YEAR)
                } ?: false

                CalendarDayCell(
                    day = dayOfMonth,
                    hasPost = hasPost,
                    isSelected = isSelected,
                    onClick = { onDateSelected(date) }
                )
            }
        }
    }
}

@Composable
fun CalendarDayCell(
    day: Int,
    hasPost: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(
                when {
                    isSelected -> OudiColors.CoralPink
                    hasPost -> OudiColors.PaleRose
                    else -> Color.Transparent
                }
            )
            .border(
                width = if (hasPost && !isSelected) 1.dp else 0.dp,
                color = if (hasPost && !isSelected) OudiColors.CoralPink else Color.Transparent,
                shape = CircleShape
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = day.toString(),
            fontSize = 14.sp,
            fontWeight = if (hasPost || isSelected) FontWeight.Bold else FontWeight.Normal,
            color = when {
                isSelected -> Color.White
                hasPost -> OudiColors.CoralPink
                else -> Color.Black
            }
        )
    }
}

@Composable
fun DiaryPostCard(post: Post) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // User info row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(OudiColors.PaleRose),
                    contentAlignment = Alignment.Center
                ) {
                    if (post.userAvatar.isNotEmpty()) {
                        Base64ImageSafe(
                            base64String = post.userAvatar,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = "Profile",
                            tint = OudiColors.CoralPink,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = post.username,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                        fontSize = 14.sp
                    )
                    Text(
                        text = formatDiaryTimeAgo(post.timestamp),
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Post image
            if (post.imageUrl.isNotEmpty()) {
                AsyncImage(
                    model = post.imageUrl,
                    contentDescription = "Post image",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
            } else if (post.imageBase64.isNotEmpty()) {
                Base64ImageSafe(
                    base64String = post.imageBase64,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Caption
            if (post.caption.isNotEmpty()) {
                Text(
                    text = post.caption,
                    fontSize = 14.sp,
                    color = Color.Black,
                    lineHeight = 20.sp
                )
            }

            // Theme tag
            if (post.theme.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "#${post.theme}",
                    fontSize = 12.sp,
                    color = OudiColors.CoralPink,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Stats row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Default.Favorite,
                        contentDescription = "Likes",
                        tint = if (post.isLiked) OudiColors.CoralPink else Color.Gray,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "${post.likes}",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = "Rating",
                        tint = Color(0xFFFFC107),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = String.format("%.1f", post.averageRating),
                        fontSize = 12.sp,
                        color = Color.Gray,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "(${post.totalRatings})",
                        fontSize = 11.sp,
                        color = Color.Gray.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}

@Composable
fun Base64ImageSafe(
    base64String: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val bitmap = remember(base64String) {
        try {
            if (base64String.isBlank()) {
                Log.e("Base64ImageSafe", "Base64 string is empty")
                return@remember null
            }
            val cleanBase64 = if (base64String.startsWith("data:image")) {
                base64String.substringAfter("base64,")
            } else {
                base64String
            }
            val imageBytes = Base64.decode(cleanBase64, Base64.DEFAULT)
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = false
                inSampleSize = 2
            }
            BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, options)
        } catch (e: Exception) {
            Log.e("Base64ImageSafe", "Error decoding image: ${e.message}", e)
            null
        }
    }

    bitmap?.let {
        Image(
            bitmap = it.asImageBitmap(),
            contentDescription = "Post image",
            modifier = modifier,
            contentScale = contentScale
        )
    } ?: run {
        Box(
            modifier = modifier
                .background(Color.Gray.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Default.BrokenImage,
                    contentDescription = null,
                    tint = Color.Gray,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = "Image unavailable",
                    color = Color.Gray,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
fun EmptyDiaryMessage(
    errorMessage: String? = null,
    onRetry: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            if (errorMessage != null) Icons.Default.ErrorOutline else Icons.Default.CalendarToday,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = if (errorMessage != null) Color.Red.copy(alpha = 0.6f) else OudiColors.CoralPink.copy(alpha = 0.5f)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = errorMessage?.takeIf { it.isNotBlank() } ?: "No posts in your diary yet",
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = if (errorMessage != null) Color.Red else Color.Gray,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = if (errorMessage != null) "Please try again" else "Start capturing your fashion moments!",
            fontSize = 14.sp,
            color = Color.Gray,
            textAlign = TextAlign.Center
        )

        if (onRetry != null) {
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(
                    containerColor = OudiColors.CoralPink
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .height(48.dp)
                    .widthIn(min = 120.dp)
            ) {
                Icon(
                    Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Retry",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private fun formatDiaryTimeAgo(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp
    return when {
        diff < 60 * 1000 -> "Just now"
        diff < 60 * 60 * 1000 -> "${(diff / (60 * 1000))}m ago"
        diff < 24 * 60 * 60 * 1000 -> "${(diff / (60 * 60 * 1000))}h ago"
        else -> "${(diff / (24 * 60 * 60 * 1000))}d ago"
    }
}

private suspend fun loadUserDiaryPosts(
    firestore: FirebaseFirestore,
    auth: FirebaseAuth,
    onPostsLoaded: (List<Post>) -> Unit,
    onError: (String) -> Unit = {}
) {
    try {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            Log.e("LoadUserPosts", "❌ User not logged in")
            onError("Please log in to view your diary")
            onPostsLoaded(emptyList())
            return
        }

        Log.d("LoadUserPosts", "🔥 FETCHING POSTS FROM FIRESTORE")
        Log.d("LoadUserPosts", "User ID: $userId")

        val snapshot = firestore.collection("posts")
            .whereEqualTo("userId", userId)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .get()
            .await()

        Log.d("LoadUserPosts", "✅ Query successful")
        Log.d("LoadUserPosts", "Documents found: ${snapshot.documents.size}")

        val posts = snapshot.documents.mapNotNull { doc ->
            try {
                @Suppress("UNCHECKED_CAST")
                val ratingsMap = doc.get("ratings") as? Map<String, Double> ?: emptyMap()
                val ratings = ratingsMap.mapValues { it.value.toFloat() }
                val avgRating = if (ratings.isNotEmpty()) {
                    ratings.values.sum() / ratings.size.toFloat()
                } else 0f

                val timestamp = doc.getLong("timestamp")
                if (timestamp == null) {
                    Log.e("LoadUserPosts", "Skipping post ${doc.id} with null timestamp")
                    return@mapNotNull null
                }

                Log.d("LoadUserPosts", "📄 Parsing document: ${doc.id}")

                Post(
                    id = doc.id,
                    userId = doc.getString("userId") ?: "",
                    username = doc.getString("username") ?: "Unknown",
                    userAvatar = doc.getString("userAvatar") ?: "",
                    imageUrl = doc.getString("imageUrl") ?: "",
                    imageBase64 = doc.getString("imageBase64") ?: "",
                    caption = doc.getString("caption") ?: "",
                    timestamp = timestamp,
                    likes = doc.getLong("likes")?.toInt() ?: 0,
                    isLiked = false,
                    ratings = ratings,
                    averageRating = avgRating,
                    totalRatings = ratings.size,
                    theme = doc.getString("theme") ?: "",
                    shoppingLink = doc.getString("shoppingLink") ?: ""
                )
            } catch (e: Exception) {
                Log.e("LoadUserPosts", "❌ Error parsing document ${doc.id}", e)
                null
            }
        }

        Log.d("LoadUserPosts", "✅ Successfully parsed: ${posts.size} posts")
        onPostsLoaded(posts)
    } catch (e: Exception) {
        Log.e("LoadUserPosts", "❌ FIRESTORE ERROR", e)
        onError(e.message ?: "Unknown error")
        onPostsLoaded(emptyList())
    }
}  