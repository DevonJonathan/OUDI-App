package com.example.oudi

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.oudi.ui.screens.*
import com.example.oudi.ui.theme.OUDITheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class MainActivity : ComponentActivity() {

    // Modern, reliable permission launcher (supports Android 13+)
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        permissions.entries.forEach {
            android.util.Log.d("Permissions", "${it.key} = ${it.value}")
        }
        // App continues gracefully even if denied
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Request permissions as soon as app starts
        requestPermissionsProperly()

        setContent {
            OUDITheme {
                OudiApp()
            }
        }
    }

    private fun requestPermissionsProperly() {
        val permissionsNeeded = mutableListOf<String>()

        // Gallery: Android 13+ uses READ_MEDIA_IMAGES
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionsNeeded.add(Manifest.permission.READ_MEDIA_IMAGES)
        } else {
            permissionsNeeded.add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

        // Camera: Required for taking photos
        permissionsNeeded.add(Manifest.permission.CAMERA)

        // Only request what's not already granted
        val notGranted = permissionsNeeded.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (notGranted.isNotEmpty()) {
            permissionLauncher.launch(notGranted.toTypedArray())
        }
    }
}

@Composable
fun OudiApp() {
    val navController = rememberNavController()
    val auth = FirebaseAuth.getInstance()
    val firestore = FirebaseFirestore.getInstance()
    val currentUser = auth.currentUser

    var showSplash by remember { mutableStateOf(true) }
    var initialDestination by remember { mutableStateOf<String?>(null) }
    var isCheckingPreferences by remember { mutableStateOf(true) }
    val coroutineScope = rememberCoroutineScope()

    if (showSplash) {
        SplashScreen(
            onSplashComplete = { showSplash = false }
        )
        return
    }

    LaunchedEffect(currentUser) {
        coroutineScope.launch {
            try {
                if (currentUser != null) {
                    val preferencesCompleted = checkUserPreferencesCompleted(
                        userId = currentUser.uid,
                        firestore = firestore
                    )

                    initialDestination = if (preferencesCompleted) {
                        "dashboard"
                    } else {
                        "preferences"
                    }
                } else {
                    initialDestination = "login"
                }
            } catch (e: Exception) {
                initialDestination = "login"
            } finally {
                isCheckingPreferences = false
            }
        }
    }

    if (isCheckingPreferences) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    NavHost(
        navController = navController,
        startDestination = initialDestination ?: "login"
    ) {
        composable("login") {
            UpdatedLoginScreen(
                onNavigateToRegister = {
                    navController.navigate("register") {
                        popUpTo("login") { inclusive = true }
                    }
                },
                onNavigateToDashboard = {
                    coroutineScope.launch {
                        try {
                            val user = auth.currentUser
                            if (user != null) {
                                val preferencesCompleted = checkUserPreferencesCompleted(
                                    userId = user.uid,
                                    firestore = firestore
                                )

                                if (preferencesCompleted) {
                                    navController.navigate("dashboard") {
                                        popUpTo(0) { inclusive = true }
                                    }
                                } else {
                                    navController.navigate("preferences") {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                            }
                        } catch (e: Exception) {
                            navController.navigate("preferences") {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    }
                }
            )
        }

        composable("register") {
            RegisterScreen(
                onNavigateToLogin = {
                    navController.navigate("login") {
                        popUpTo("register") { inclusive = true }
                    }
                },
                onNavigateToDashboard = {
                    navController.navigate("preferences") {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable("preferences") {
            UserPreferencesScreen(
                onPreferencesCompleted = {
                    navController.navigate("dashboard") {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable("dashboard") {
            DashboardScreen(
                onLogout = {
                    try {
                        auth.signOut()
                        navController.navigate("login") {
                            popUpTo(0) { inclusive = true }
                        }
                    } catch (e: Exception) {
                        navController.navigate("login") {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                },
                onNavigateToChallenge = {
                    navController.navigate("challenge")
                },
                onNavigateToProfile = {
                    navController.navigate("profile")
                },
                onNavigateToFriends = {
                    navController.navigate("friends")
                }
            )
        }

        composable("challenge") {
            ChallengeScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable("friends") {
            FriendsScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable("profile") {
            ProfileScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onEditProfile = {
                    navController.navigate("preferences")
                },
                onNavigateToDiary = {
                    navController.navigate("diary")
                },
                onLogout = {
                    try {
                        auth.signOut()
                        navController.navigate("login") {
                            popUpTo(0) { inclusive = true }
                        }
                    } catch (e: Exception) {
                        navController.navigate("login") {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }
            )
        }

        composable("diary") {
            DiaryCalendarScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}