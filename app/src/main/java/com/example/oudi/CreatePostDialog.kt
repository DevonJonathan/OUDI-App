package com.example.oudi.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.oudi.ui.theme.OudiColors
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun CreatePostDialog(
    onDismiss: () -> Unit,
    onPostCreated: (Post) -> Unit,
    currentChallenge: Challenge? = null
) {
    // Use separate state for each screen
    var currentScreen by remember { mutableStateOf<CreatePostScreen>(CreatePostScreen.ImageSource) }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    android.util.Log.d("CreatePost", "📄 CreatePostDialog recomposing - currentScreen: $currentScreen")

    // Camera launcher
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        android.util.Log.d("CreatePost", "📸 CAMERA CALLBACK FIRED!")
        android.util.Log.d("CreatePost", "Bitmap received: ${bitmap != null}")

        if (bitmap != null) {
            val uri = saveBitmapToCache(bitmap, context)
            android.util.Log.d("CreatePost", "URI created: $uri")

            if (uri != null) {
                selectedImageUri = uri
                currentScreen = CreatePostScreen.ImageEdit
                android.util.Log.d("CreatePost", "✅ Switched to ImageEdit screen")
            } else {
                android.util.Log.e("CreatePost", "❌ Failed to create URI")
            }
        } else {
            android.util.Log.d("CreatePost", "Camera cancelled by user")
        }
    }

    // Gallery launcher
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        android.util.Log.d("CreatePost", "🖼️ GALLERY CALLBACK FIRED!")
        android.util.Log.d("CreatePost", "URI received: $uri")

        if (uri != null) {
            selectedImageUri = uri
            currentScreen = CreatePostScreen.ImageEdit
            android.util.Log.d("CreatePost", "✅ Switched to ImageEdit screen")
        } else {
            android.util.Log.d("CreatePost", "Gallery cancelled by user")
        }
    }

    // Monitor screen changes
    LaunchedEffect(currentScreen) {
        android.util.Log.d("CreatePost", "🎬 Screen changed to: $currentScreen")
        android.util.Log.d("CreatePost", "📸 selectedImageUri: $selectedImageUri")
    }

    // **FIX: Use DialogProperties to prevent dismissal and ensure proper rendering**
    Dialog(
        onDismissRequest = {
            // Only dismiss if we're on the source selection screen
            if (currentScreen == CreatePostScreen.ImageSource) {
                android.util.Log.d("CreatePost", "❌ User dismissed from source screen")
                onDismiss()
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = currentScreen == CreatePostScreen.ImageSource,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false // This ensures full screen rendering
        )
    ) {
        // Render based on screen
        when (currentScreen) {
            CreatePostScreen.ImageSource -> {
                android.util.Log.d("CreatePost", "📋 Rendering ImageSourceDialog")
                ImageSourceDialog(
                    onDismiss = {
                        android.util.Log.d("CreatePost", "❌ User dismissed")
                        onDismiss()
                    },
                    onCameraSelected = {
                        android.util.Log.d("CreatePost", "📸 Camera clicked - launching camera")
                        try {
                            cameraLauncher.launch(null)
                            android.util.Log.d("CreatePost", "Camera launcher invoked")
                        } catch (e: Exception) {
                            android.util.Log.e("CreatePost", "Camera launch failed", e)
                        }
                    },
                    onGallerySelected = {
                        android.util.Log.d("CreatePost", "🖼️ Gallery clicked - launching gallery")
                        try {
                            galleryLauncher.launch("image/*")
                            android.util.Log.d("CreatePost", "Gallery launcher invoked")
                        } catch (e: Exception) {
                            android.util.Log.e("CreatePost", "Gallery launch failed", e)
                        }
                    }
                )
            }

            CreatePostScreen.ImageEdit -> {
                android.util.Log.d("CreatePost", "🎨 Rendering ImageEditScreen with URI: $selectedImageUri")

                if (selectedImageUri != null) {
                    // **FIX: Wrap in Box with full size to ensure proper rendering**
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.White)
                    ) {
                        ImageEditScreen(
                            imageUri = selectedImageUri!!,
                            currentChallenge = currentChallenge,
                            onNavigateBack = {
                                android.util.Log.d("CreatePost", "⬅️ Back pressed")
                                currentScreen = CreatePostScreen.ImageSource
                                selectedImageUri = null
                            },
                            onPost = { caption, location, shoppingLinks ->
                                android.util.Log.d("CreatePost", "📮 Post pressed")
                                coroutineScope.launch {
                                    try {
                                        createPostWithMetadata(
                                            caption = caption,
                                            imageUri = selectedImageUri,
                                            theme = currentChallenge?.theme ?: "",
                                            location = location,
                                            shoppingLinks = shoppingLinks,
                                            context = context,
                                            onSuccess = { post ->
                                                android.util.Log.d("CreatePost", "✅ Post created")
                                                onPostCreated(post)
                                                onDismiss()
                                            },
                                            onError = { error ->
                                                android.util.Log.e("CreatePost", "❌ Error: $error")
                                            }
                                        )
                                    } catch (e: Exception) {
                                        android.util.Log.e("CreatePost", "Exception creating post", e)
                                    }
                                }
                            }
                        )
                    }
                } else {
                    android.util.Log.e("CreatePost", "⚠️ ERROR: In ImageEdit screen but URI is null!")
                    // Fallback to source selection
                    LaunchedEffect(Unit) {
                        currentScreen = CreatePostScreen.ImageSource
                    }
                }
            }
        }
    }
}

// Enum for screen states
enum class CreatePostScreen {
    ImageSource,
    ImageEdit
}

@Composable
fun ImageSourceDialog(
    onDismiss: () -> Unit,
    onCameraSelected: () -> Unit,
    onGallerySelected: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Select Image Source",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Camera option
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        android.util.Log.d("CreatePost", "🎯 Camera row clicked")
                        onCameraSelected()
                    }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(OudiColors.PaleRose, androidx.compose.foundation.shape.CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.CameraAlt,
                        contentDescription = "Camera",
                        tint = OudiColors.CoralPink,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Text(
                    text = "Take Photo",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.Black
                )
            }

            // Gallery option
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        android.util.Log.d("CreatePost", "🎯 Gallery row clicked")
                        onGallerySelected()
                    }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(OudiColors.PaleRose, androidx.compose.foundation.shape.CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Photo,
                        contentDescription = "Gallery",
                        tint = OudiColors.CoralPink,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Text(
                    text = "Choose from Gallery",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.Black
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Cancel button
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = "Cancel",
                    color = Color.Gray,
                    fontSize = 14.sp
                )
            }
        }
    }
}

private fun saveBitmapToCache(bitmap: Bitmap, context: Context): Uri? {
    return try {
        val filename = "temp_image_${System.currentTimeMillis()}.jpg"
        val file = java.io.File(context.cacheDir, filename)
        val outputStream = java.io.FileOutputStream(file)
        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, outputStream)
        outputStream.close()

        val uri = android.net.Uri.fromFile(file)
        android.util.Log.d("CreatePost", "💾 Bitmap saved to: $uri")
        uri
    } catch (e: Exception) {
        android.util.Log.e("CreatePost", "❌ Error saving bitmap", e)
        null
    }
}

suspend fun createPostWithMetadata(
    caption: String,
    imageUri: Uri?,
    theme: String,
    location: String?,
    shoppingLinks: List<String>,
    context: Context,
    onSuccess: (Post) -> Unit,
    onError: (String) -> Unit
) {
    try {
        val auth = FirebaseAuth.getInstance()
        val firestore = FirebaseFirestore.getInstance()

        val currentUser = auth.currentUser
        if (currentUser == null) {
            throw Exception("User not logged in")
        }

        val userId = currentUser.uid

        // Load username
        val userDoc = firestore.collection("users")
            .document(userId)
            .get()
            .await()

        val username = userDoc.getString("username") ?: currentUser.email?.substringBefore("@") ?: "User"

        var imageUrl = ""

        // Upload image to Firebase Storage
        if (imageUri != null) {
            imageUrl = com.example.oudi.utils.StorageHelper.uploadPostImage(
                imageUri = imageUri,
                context = context
            )
        }

        // Create post document
        val timestamp = System.currentTimeMillis()

        val postData = hashMapOf(
            "userId" to userId,
            "username" to username,
            "userAvatar" to "",
            "imageUrl" to imageUrl,
            "imageBase64" to "",
            "caption" to caption,
            "timestamp" to timestamp,
            "likes" to 0,
            "likedBy" to emptyList<String>(),
            "ratings" to emptyMap<String, Float>(),
            "theme" to theme,
            "shoppingLink" to shoppingLinks.joinToString(","),
            "location" to (location ?: "")
        )

        val docRef = firestore.collection("posts").add(postData).await()

        val newPost = Post(
            id = docRef.id,
            userId = userId,
            username = username,
            userAvatar = "",
            imageUrl = imageUrl,
            imageBase64 = "",
            caption = caption,
            timestamp = timestamp,
            likes = 0,
            isLiked = false,
            theme = theme,
            shoppingLink = shoppingLinks.joinToString(",")
        )

        onSuccess(newPost)

    } catch (e: Exception) {
        onError(e.message ?: "Failed to create post")
    }
}