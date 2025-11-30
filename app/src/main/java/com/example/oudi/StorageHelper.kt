package com.example.oudi.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageReference
import kotlinx.coroutines.tasks.await
import java.io.ByteArrayOutputStream
import java.util.UUID

object StorageHelper {

    private val storage: FirebaseStorage = FirebaseStorage.getInstance()

    /**
     * Upload post image to Firebase Storage
     * @param imageUri The image URI to upload
     * @param context Android context for content resolver
     * @return Download URL of uploaded image
     */
    suspend fun uploadPostImage(
        imageUri: Uri,
        context: Context
    ): String {
        return try {
            // Compress image
            val compressedImage = compressImage(imageUri, context, maxDimension = 4096, quality = 98)

            // Create unique filename
            val filename = "posts/${UUID.randomUUID()}.jpg"
            val storageRef: StorageReference = storage.reference.child(filename)

            android.util.Log.d("StorageHelper", "Uploading to: $filename")

            // Upload compressed image
            val uploadTask = storageRef.putBytes(compressedImage)
            uploadTask.await()

            // Get download URL
            val downloadUrl = storageRef.downloadUrl.await().toString()

            android.util.Log.d("StorageHelper", "✅ Upload successful: $downloadUrl")
            downloadUrl

        } catch (e: Exception) {
            android.util.Log.e("StorageHelper", "❌ Upload failed", e)
            throw Exception("Failed to upload image: ${e.message}")
        }
    }

    /**
     * Upload profile picture to Firebase Storage
     * @param imageUri The image URI to upload
     * @param context Android context
     * @param userId User ID for organizing files
     * @return Download URL of uploaded image
     */
    suspend fun uploadProfilePicture(
        imageUri: Uri,
        context: Context,
        userId: String
    ): String {
        return try {
            // Compress to smaller size for profile pics
            val compressedImage = compressImage(imageUri, context, maxDimension = 400, quality = 90)

            // Use userId for filename (overwrite old profile pic)
            val filename = "profiles/$userId.jpg"
            val storageRef: StorageReference = storage.reference.child(filename)

            android.util.Log.d("StorageHelper", "Uploading profile pic to: $filename")

            // Upload
            val uploadTask = storageRef.putBytes(compressedImage)
            uploadTask.await()

            // Get download URL
            val downloadUrl = storageRef.downloadUrl.await().toString()

            android.util.Log.d("StorageHelper", "✅ Profile pic uploaded: $downloadUrl")
            downloadUrl

        } catch (e: Exception) {
            android.util.Log.e("StorageHelper", "❌ Profile pic upload failed", e)
            throw Exception("Failed to upload profile picture: ${e.message}")
        }
    }

    /**
     * Delete image from Firebase Storage
     * @param imageUrl The full download URL of the image to delete
     */
    suspend fun deleteImage(imageUrl: String) {
        try {
            if (imageUrl.isEmpty() || !imageUrl.contains("firebase")) {
                return
            }
            val storageRef = storage.getReferenceFromUrl(imageUrl)
            storageRef.delete().await()
            android.util.Log.d("StorageHelper", "✅ Image deleted: $imageUrl")
        } catch (e: Exception) {
            android.util.Log.e("StorageHelper", "❌ Delete failed", e)
            // Don't throw - image might already be deleted
        }
    }

    /**
     * Compress image to reduce file size
     * @param imageUri Source image URI
     * @param context Android context
     * @param maxDimension Maximum width/height
     * @param quality JPEG quality (0-100)
     * @return Compressed image as byte array
     */
    private fun compressImage(
        imageUri: Uri,
        context: Context,
        maxDimension: Int,
        quality: Int
    ): ByteArray {
        // Decode original image
        val inputStream = context.contentResolver.openInputStream(imageUri)
        val originalBitmap = BitmapFactory.decodeStream(inputStream)
        inputStream?.close()

        if (originalBitmap == null) {
            throw Exception("Could not decode image")
        }

        // Calculate scaling
        val width = originalBitmap.width
        val height = originalBitmap.height
        val scale = kotlin.math.min(
            maxDimension.toFloat() / width,
            maxDimension.toFloat() / height
        )

        val scaledWidth = (width * scale).toInt()
        val scaledHeight = (height * scale).toInt()

        android.util.Log.d(
            "StorageHelper",
            "🖼️ Compressing: ${width}x${height} -> ${scaledWidth}x${scaledHeight}"
        )

        // Scale bitmap
        val scaledBitmap = Bitmap.createScaledBitmap(
            originalBitmap,
            scaledWidth,
            scaledHeight,
            true
        )

        // Compress to JPEG
        val outputStream = ByteArrayOutputStream()
        scaledBitmap.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)
        val imageBytes = outputStream.toByteArray()

        android.util.Log.d("StorageHelper", "✅ Compressed to ${imageBytes.size / 1024}KB")

        // Clean up
        originalBitmap.recycle()
        scaledBitmap.recycle()
        outputStream.close()

        return imageBytes
    }

    /**
     * Get file size without downloading
     */
    suspend fun getImageSize(imageUrl: String): Long {
        return try {
            val storageRef = storage.getReferenceFromUrl(imageUrl)
            val metadata = storageRef.metadata.await()
            metadata.sizeBytes
        } catch (e: Exception) {
            0L
        }
    }
}