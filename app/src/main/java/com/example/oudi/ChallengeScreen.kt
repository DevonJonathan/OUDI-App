package com.example.oudi.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlin.random.Random
import com.example.oudi.ui.theme.OudiColors
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import com.example.oudi.R
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.BoxScope


data class Challenge(
    val id: String = "",
    val userId: String = "",
    val theme: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val expiresAt: Long = System.currentTimeMillis() + (24 * 60 * 60 * 1000),
    val isCompleted: Boolean = false
)

@Composable
fun ChallengeScreen(
    onNavigateBack: () -> Unit = {},
    onNavigateToCamera: () -> Unit = {}  // ✅ ADD THIS
) {
    var isSpinning by remember { mutableStateOf(false) }
    var currentChallenge by remember { mutableStateOf<Challenge?>(null) }
    var timeUntilNextSpin by remember { mutableStateOf("") }
    var isLoadingChallenge by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val coroutineScope = rememberCoroutineScope()
    val auth = FirebaseAuth.getInstance()
    val firestore = FirebaseFirestore.getInstance()

    val themes = listOf(
        "Minimalist",
        "Retro",
        "Y2K",
        "Hip Hop",
        "Boho",
        "Street",
        "Indie",
        "Cottage"
    )

    val themeColors = listOf(
        Color(0xFFE8B4BC),
        Color(0xFF9B8B7E),
        Color(0xFFF5CAD1),
        Color(0xFFB5A397),
        Color(0xFFEDC1C9),
        Color(0xFF9B8B7E),
        Color(0xFFE8B4BC),
        Color(0xFFAD9D91)
    )

    LaunchedEffect(Unit) {
        android.util.Log.d("ChallengeScreen", "Loading challenge...")
        loadTodayChallenge(
            firestore = firestore,
            auth = auth,
            onChallengeLoaded = { challenge ->
                currentChallenge = challenge
                isLoadingChallenge = false
                errorMessage = null
                android.util.Log.d("ChallengeScreen", "Challenge loaded: ${challenge?.theme ?: "null"}")
                android.util.Log.d("ChallengeScreen", "canSpin state: ${challenge == null}")
            },
            onError = { error ->
                isLoadingChallenge = false
                errorMessage = error
                android.util.Log.e("ChallengeScreen", "Error loading challenge: $error")
            }
        )
    }

    LaunchedEffect(currentChallenge) {
        val challenge = currentChallenge
        if (challenge != null) {
            android.util.Log.d("ChallengeScreen", "Starting timer for challenge: ${challenge.theme}")

            while (true) {
                val now = System.currentTimeMillis()
                val remaining = challenge.expiresAt - now

                if (remaining <= 0) {
                    android.util.Log.d("ChallengeScreen", "Challenge expired, reloading...")
                    loadTodayChallenge(
                        firestore = firestore,
                        auth = auth,
                        onChallengeLoaded = { newChallenge ->
                            currentChallenge = newChallenge
                            android.util.Log.d("ChallengeScreen", "New challenge loaded: ${newChallenge?.theme ?: "null"}")
                        },
                        onError = { error ->
                            android.util.Log.e("ChallengeScreen", "Error reloading challenge: $error")
                            errorMessage = error
                        }
                    )
                    break
                }

                val hours = remaining / (1000 * 60 * 60)
                val minutes = (remaining % (1000 * 60 * 60)) / (1000 * 60)
                val seconds = (remaining % (1000 * 60)) / 1000
                timeUntilNextSpin = String.format("%02d:%02d:%02d", hours, minutes, seconds)

                delay(1000)

                if (currentChallenge != challenge) {
                    android.util.Log.d("ChallengeScreen", "Challenge changed, stopping timer")
                    break
                }
            }
        } else {
            android.util.Log.d("ChallengeScreen", "No active challenge, timer not started")
        }
    }

    val canSpin = !isLoadingChallenge && currentChallenge == null && !isSpinning

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Top Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = OudiColors.CoralPink,
                shadowElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = "Back",
                            tint = Color.White,
                            modifier = Modifier.rotate(180f)
                        )
                    }

                    Text(
                        text = "CHALLENGE",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 18.sp,
                        letterSpacing = 2.sp
                    )

                    Box(modifier = Modifier.size(48.dp))
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White)
                    .padding(24.dp)
                    .padding(bottom = 80.dp), // ✅ ADD PADDING FOR BOTTOM NAV
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!canSpin && currentChallenge != null) {
                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "NEXT CHALLENGE IN",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = OudiColors.CoralPink,
                        letterSpacing = 1.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = timeUntilNextSpin,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = OudiColors.CoralPink
                    )

                    Spacer(modifier = Modifier.height(32.dp))
                } else {
                    Spacer(modifier = Modifier.height(60.dp))
                }

                if (errorMessage != null) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color.Red.copy(alpha = 0.1f)
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = errorMessage!!,
                            color = Color.Red,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (isLoadingChallenge) {
                    Box(
                        modifier = Modifier.size(300.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = OudiColors.CoralPink)
                    }
                } else {
                    SpinWheel(
                        themes = themes,
                        colors = themeColors,
                        isSpinning = isSpinning,
                        canSpin = canSpin,
                        onResult = { selectedTheme ->
                            android.util.Log.d("ChallengeScreen", "Wheel stopped on: $selectedTheme")
                            coroutineScope.launch {
                                android.util.Log.d("ChallengeScreen", "Saving new challenge: $selectedTheme")
                                saveChallenge(
                                    theme = selectedTheme,
                                    firestore = firestore,
                                    auth = auth,
                                    onSuccess = { challenge ->
                                        currentChallenge = challenge
                                        errorMessage = null
                                        android.util.Log.d("ChallengeScreen", "Challenge saved successfully: ${challenge.id}")
                                    },
                                    onError = { error ->
                                        errorMessage = "Failed to save challenge: $error"
                                        android.util.Log.e("ChallengeScreen", "Failed to save challenge: $error")
                                    }
                                )
                            }
                        },
                        onSpinStateChange = { spinning ->
                            isSpinning = spinning
                            android.util.Log.d("ChallengeScreen", "Spin state changed: $spinning")
                        }
                    )
                }

                Spacer(modifier = Modifier.height(40.dp))

                Text(
                    text = "Theme of the day!",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = OudiColors.CoralPink
                )

                Spacer(modifier = Modifier.height(16.dp))

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = OudiColors.PaleRose
                    ),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = currentChallenge?.theme ?: "Spin the wheel!",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = OudiColors.CoralPink
                        )
                    }
                }

                if (!canSpin && currentChallenge != null) {
                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OudiColors.PaleRose
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            "OK",
                            color = OudiColors.CoralPink,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                }
            }
        }

        // ✅ ADD BOTTOM NAVIGATION
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
        ) {
            OudiBottomNavigationBar(
                currentRoute = "challenge",
                onDashboardClick = onNavigateBack,
                onCameraClick = onNavigateToCamera,
                onChallengeClick = { /* Already on challenge */ }
            )
        }
    }
}

suspend fun loadTodayChallenge(
    firestore: FirebaseFirestore,
    auth: FirebaseAuth,
    onChallengeLoaded: (Challenge?) -> Unit,
    onError: (String) -> Unit = {}
) {
    try {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            android.util.Log.e("Challenge", "User not logged in")
            onError("User not logged in")
            onChallengeLoaded(null)
            return
        }

        val now = System.currentTimeMillis()
        android.util.Log.d("Challenge", "Loading challenge for user: $userId at timestamp: $now")

        val snapshot = firestore.collection("challenges")
            .whereEqualTo("userId", userId)
            .get()
            .await()

        android.util.Log.d("Challenge", "Found ${snapshot.documents.size} total challenges")

        var deletedCount = 0
        val validChallenges = snapshot.documents.mapNotNull { doc ->
            val expiresAt = doc.getLong("expiresAt") ?: 0L
            val timestamp = doc.getLong("timestamp") ?: 0L

            if (expiresAt > now) {
                doc to timestamp
            } else {
                // Delete expired challenge
                try {
                    doc.reference.delete()
                    deletedCount++
                    android.util.Log.d("Challenge", "Deleted expired challenge: ${doc.id}")
                } catch (e: Exception) {
                    android.util.Log.e("Challenge", "Failed to delete challenge: ${doc.id}", e)
                }
                null
            }
        }

        if (deletedCount > 0) {
            android.util.Log.d("Challenge", "Deleted $deletedCount expired challenge(s)")
        }

        val challenge = validChallenges
            .maxByOrNull { it.second }
            ?.first
            ?.let { doc ->
                android.util.Log.d("Challenge", "Valid challenge found: ${doc.id}")
                Challenge(
                    id = doc.id,
                    userId = doc.getString("userId") ?: "",
                    theme = doc.getString("theme") ?: "",
                    timestamp = doc.getLong("timestamp") ?: 0L,
                    expiresAt = doc.getLong("expiresAt") ?: 0L,
                    isCompleted = doc.getBoolean("isCompleted") ?: false
                )
            }

        if (challenge == null) {
            android.util.Log.d("Challenge", "No valid challenge found")
        }

        onChallengeLoaded(challenge)
    } catch (e: Exception) {
        android.util.Log.e("Challenge", "Error loading challenge", e)
        onError(e.message ?: "Unknown error loading challenge")
        onChallengeLoaded(null)
    }
}

suspend fun saveChallenge(
    theme: String,
    firestore: FirebaseFirestore,
    auth: FirebaseAuth,
    onSuccess: (Challenge) -> Unit,
    onError: (String) -> Unit = {}
) {
    try {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            android.util.Log.e("Challenge", "Cannot save: User not logged in")
            onError("User not logged in")
            return
        }

        val now = System.currentTimeMillis()
        val expiresAt = now + (24 * 60 * 60 * 1000)

        android.util.Log.d("Challenge", "Saving challenge - Theme: $theme, ExpiresAt: $expiresAt")

        val challengeData = hashMapOf(
            "userId" to userId,
            "theme" to theme,
            "timestamp" to now,
            "expiresAt" to expiresAt,
            "isCompleted" to false
        )

        val docRef = firestore.collection("challenges")
            .add(challengeData)
            .await()

        android.util.Log.d("Challenge", "Challenge saved with ID: ${docRef.id}")

        onSuccess(
            Challenge(
                id = docRef.id,
                userId = userId,
                theme = theme,
                timestamp = now,
                expiresAt = expiresAt,
                isCompleted = false
            )
        )
    } catch (e: Exception) {
        android.util.Log.e("Challenge", "Error saving challenge", e)
        onError(e.message ?: "Unknown error saving challenge")
    }
}

// ChallengeScreen.kt - REPLACE THE SpinWheel @Composable FUNCTION

// ChallengeScreen.kt - REPLACE THE SpinWheel @Composable FUNCTION

@Composable
fun SpinWheel(
    themes: List<String>,
    colors: List<Color>,
    isSpinning: Boolean,
    canSpin: Boolean,
    onResult: (String) -> Unit,
    onSpinStateChange: (Boolean) -> Unit
) {
    var rotation by remember { mutableFloatStateOf(0f) }
    var targetRotation by remember { mutableFloatStateOf(0f) }
    var selectedTheme by remember { mutableStateOf("") }

    val animatedRotation by animateFloatAsState(
        targetValue = targetRotation,
        animationSpec = tween(
            durationMillis = 4000,
            easing = FastOutSlowInEasing
        ),
        finishedListener = {
            if (isSpinning) {
                onSpinStateChange(false)
                android.util.Log.d("SpinWheel", "Landed on: $selectedTheme")
                onResult(selectedTheme)
            }
        },
        label = "wheel_rotation"
    )

    Box(
        modifier = Modifier.size(320.dp),
        contentAlignment = Alignment.Center
    ) {
        // Outer shadow
        Box(
            modifier = Modifier
                .size(290.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.1f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        // ⭐ PNG WHEEL IMAGE (rotates)
        Image(
            painter = painterResource(id = R.drawable.wheel_image), // Your PNG file
            contentDescription = "Spin Wheel",
            modifier = Modifier
                .size(280.dp)
                .rotate(animatedRotation),
            contentScale = ContentScale.Fit
        )

        // POINTER/ARROW at top (fixed, doesn't rotate)
        Canvas(
            modifier = Modifier
                .size(280.dp)
                .align(Alignment.TopCenter)
                .offset(y = (-10).dp)
        ) {
            val arrowPath = androidx.compose.ui.graphics.Path().apply {
                moveTo(size.width / 2, 0f)
                lineTo(size.width / 2 - 20f, 40f)
                lineTo(size.width / 2 + 20f, 40f)
                close()
            }

            // Arrow shadow
            drawPath(
                path = arrowPath,
                color = Color.Black.copy(alpha = 0.3f),
                style = androidx.compose.ui.graphics.drawscope.Fill
            )

            // Arrow fill
            drawPath(
                path = arrowPath,
                color = Color(0xFFFF6B6B),
                style = androidx.compose.ui.graphics.drawscope.Fill
            )

            // Arrow outline
            drawPath(
                path = arrowPath,
                color = Color.White,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f)
            )
        }

        // Center SPIN button (fixed, doesn't rotate)
        Button(
            onClick = {
                if (canSpin && !isSpinning) {
                    android.util.Log.d("SpinWheel", "Starting spin from rotation: $rotation")
                    onSpinStateChange(true)

                    // 🎯 PRE-SELECT THE WINNER
                    val winnerIndex = Random.nextInt(themes.size)
                    selectedTheme = themes[winnerIndex]

                    android.util.Log.d("SpinWheel", "Pre-selected winner: $selectedTheme (index $winnerIndex)")

                    // Calculate rotation to land on winner
                    val segmentAngle = 360f / themes.size

                    // IMPORTANT: Adjust this based on your PNG wheel layout
                    // If your wheel starts at 12 o'clock (top), use 270°
                    // If it starts at 3 o'clock (right), use 0°
                    val targetSegmentCenter = winnerIndex * segmentAngle + (segmentAngle / 2)

                    // Add multiple full spins
                    val fullSpins = Random.nextInt(5, 8)
                    val extraRotation = fullSpins * 360f

                    // Point at top = 270°
                    val adjustmentNeeded = 270f - targetSegmentCenter

                    targetRotation = rotation + extraRotation + adjustmentNeeded
                    rotation = targetRotation

                    android.util.Log.d("SpinWheel", "Target rotation: $targetRotation")
                }
            },
            modifier = Modifier
                .size(100.dp)
                .align(Alignment.Center),
            enabled = canSpin && !isSpinning,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White,
                disabledContainerColor = Color.White.copy(alpha = 0.7f)
            ),
            shape = CircleShape,
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 4.dp,
                pressedElevation = 2.dp,
                disabledElevation = 0.dp
            ),
            contentPadding = PaddingValues(0.dp)
        ) {
            Text(
                text = if (canSpin) "SPIN" else "LOCKED",
                color = if (canSpin) Color(0xFF9B8B7E) else Color.Gray,
                fontWeight = FontWeight.Bold,
                fontSize = if (canSpin) 20.sp else 16.sp,
                letterSpacing = 2.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

