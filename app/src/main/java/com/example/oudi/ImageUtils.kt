package com.example.oudi.ui.screens

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage  // ✅ ADD THIS IMPORT

@Composable
fun Base64ImageDisplay(
    base64String: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    // ✅ QUICK FIX: If it's a URL, use AsyncImage instead
    if (base64String.startsWith("http")) {
        AsyncImage(
            model = base64String,
            contentDescription = "Image",
            modifier = modifier,
            contentScale = contentScale
        )
        return
    }

    // Process image data outside composable scope
    val bitmap = remember(base64String) {
        try {
            // Remove data:image prefix if present
            val cleanBase64 = if (base64String.startsWith("data:image")) {
                base64String.substringAfter("base64,")
            } else {
                base64String
            }

            // Decode base64 string to byte array
            val imageBytes = Base64.decode(cleanBase64, Base64.DEFAULT)

            // Convert byte array to bitmap
            BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
        } catch (e: Exception) {
            android.util.Log.e("Base64Image", "Error decoding image", e)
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
    }
}