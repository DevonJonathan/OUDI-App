package com.example.oudi.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.example.oudi.ui.theme.OudiColors
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onSplashComplete: () -> Unit
) {
    LaunchedEffect(Unit) {
        delay(2000) // Show splash for 2 seconds
        onSplashComplete()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFE5C5C5)), // Darker/more muted pink
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "OU\nDI",
            fontSize = 72.sp,
            fontWeight = FontWeight.Black, // Changed to Black for more squared look
            color = Color(0xFF8B6B6B), // Darker brown-pink for text
            textAlign = TextAlign.Center,
            lineHeight = 64.sp, // Slightly tighter line height
            letterSpacing = 8.sp // Increased letter spacing for squared effect
        )
    }
}