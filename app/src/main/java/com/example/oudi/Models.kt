package com.example.oudi.ui.screens

data class Post(
    val id: String = "",
    val userId: String = "",
    val username: String = "",
    val userAvatar: String = "",
    val imageUrl: String = "",
    val imageBase64: String = "",
    val caption: String = "",
    val timestamp: Long = 0L,
    val likes: Int = 0,
    val isLiked: Boolean = false,
    val ratings: Map<String, Float> = emptyMap(),
    val averageRating: Float = 0f,
    val totalRatings: Int = 0,
    val theme: String = "",           // NEW: Theme tag (e.g., "Hip-Hop", "Minimalist")
    val shoppingLink: String = ""     // NEW: Optional shopping link
)