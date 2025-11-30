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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import com.example.oudi.ui.theme.OudiColors

data class UserPreferences(
    val styles: List<String> = emptyList(),
    val heightCm: Int = 170,
    val weightKg: Int = 60,
    val isCompleted: Boolean = false
)

@Composable
fun UserPreferencesScreen(
    onPreferencesCompleted: () -> Unit
) {
    var currentStep by remember { mutableStateOf(0) }
    var selectedStyles by remember { mutableStateOf(setOf<String>()) }
    var heightCm by remember { mutableStateOf(170) }
    var weightKg by remember { mutableStateOf(60) }
    var isLoading by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    val auth = FirebaseAuth.getInstance()
    val firestore = FirebaseFirestore.getInstance()

    val styleOptions = listOf(
        "Retro", "Hip Hop", "Minimalist", "Boho",
        "Y2K", "Streetwear", "Indie", "Cottagecore"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        OudiColors.CoralPink,
                        OudiColors.LightCoral
                    )
                )
            )
    ) {
        when (currentStep) {
            0 -> StylePreferenceStep(
                selectedStyles = selectedStyles,
                styleOptions = styleOptions,
                onStyleToggle = { style ->
                    selectedStyles = if (selectedStyles.contains(style)) {
                        selectedStyles - style
                    } else {
                        selectedStyles + style
                    }
                },
                onNext = { currentStep = 1 },
                hasSelection = selectedStyles.isNotEmpty()
            )

            1 -> HeightPreferenceStep(
                heightCm = heightCm,
                onHeightChange = { heightCm = it },
                onNext = { currentStep = 2 },
                onBack = { currentStep = 0 }
            )

            2 -> WeightPreferenceStep(
                weightKg = weightKg,
                onWeightChange = { weightKg = it },
                onBack = { currentStep = 1 },
                onComplete = {
                    coroutineScope.launch {
                        isLoading = true
                        saveUserPreferences(
                            styles = selectedStyles.toList(),
                            heightCm = heightCm,
                            weightKg = weightKg,
                            auth = auth,
                            firestore = firestore,
                            onSuccess = {
                                isLoading = false
                                onPreferencesCompleted()
                            },
                            onError = {
                                isLoading = false
                                onPreferencesCompleted()
                            }
                        )
                    }
                },
                isLoading = isLoading
            )
        }

        // Progress indicator
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(32.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            repeat(3) { index ->
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (index <= currentStep)
                                OudiColors.White
                            else
                                OudiColors.White.copy(alpha = 0.4f)
                        )
                )
            }
        }
    }
}

@Composable
fun StylePreferenceStep(
    selectedStyles: Set<String>,
    styleOptions: List<String>,
    onStyleToggle: (String) -> Unit,
    onNext: () -> Unit,
    hasSelection: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(60.dp))

        Text(
            text = "What is your style?",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = OudiColors.White,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(32.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(styleOptions) { style ->
                StyleOptionItem(
                    style = style,
                    isSelected = selectedStyles.contains(style),
                    onToggle = { onStyleToggle(style) }
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = onNext,
            enabled = hasSelection,
            modifier = Modifier
                .width(120.dp)
                .height(48.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = OudiColors.White,
                disabledContainerColor = OudiColors.White.copy(alpha = 0.5f)
            ),
            shape = RoundedCornerShape(24.dp)
        ) {
            Text(
                text = "Next",
                color = if (hasSelection) OudiColors.CoralPink else OudiColors.CoralPink.copy(alpha = 0.5f),
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }

        Spacer(modifier = Modifier.height(80.dp))
    }
}

@Composable
fun StyleOptionItem(
    style: String,
    isSelected: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .border(
                    2.dp,
                    OudiColors.White,
                    RoundedCornerShape(4.dp)
                )
                .background(
                    if (isSelected) OudiColors.White else Color.Transparent,
                    RoundedCornerShape(4.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    tint = OudiColors.CoralPink,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Text(
            text = style,
            fontSize = 18.sp,
            color = OudiColors.White,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun HeightPreferenceStep(
    heightCm: Int,
    onHeightChange: (Int) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(60.dp))

        Text(
            text = "How tall are you?",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = OudiColors.White,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(60.dp))

        Icon(
            Icons.Default.Person,
            contentDescription = null,
            tint = OudiColors.White,
            modifier = Modifier.size(120.dp)
        )

        Spacer(modifier = Modifier.height(40.dp))

        // Height display in cm
        Text(
            text = "$heightCm cm",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = OudiColors.White
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Height slider (140cm to 220cm)
        Column {
            Text(
                text = "Height",
                fontSize = 16.sp,
                color = OudiColors.White,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Slider(
                value = heightCm.toFloat(),
                onValueChange = { onHeightChange(it.toInt()) },
                valueRange = 140f..220f,
                colors = SliderDefaults.colors(
                    thumbColor = OudiColors.White,
                    activeTrackColor = OudiColors.White,
                    inactiveTrackColor = OudiColors.White.copy(alpha = 0.3f)
                )
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Button(
                onClick = onBack,
                modifier = Modifier
                    .width(120.dp)
                    .height(48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OudiColors.White.copy(alpha = 0.2f)
                ),
                shape = RoundedCornerShape(24.dp)
            ) {
                Text(
                    text = "Back",
                    color = OudiColors.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }

            Button(
                onClick = onNext,
                modifier = Modifier
                    .width(120.dp)
                    .height(48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OudiColors.White
                ),
                shape = RoundedCornerShape(24.dp)
            ) {
                Text(
                    text = "Next",
                    color = OudiColors.CoralPink,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(80.dp))
    }
}

@Composable
fun WeightPreferenceStep(
    weightKg: Int,
    onWeightChange: (Int) -> Unit,
    onBack: () -> Unit,
    onComplete: () -> Unit,
    isLoading: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(60.dp))

        Text(
            text = "How much do you weigh?",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = OudiColors.White,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(60.dp))

        Icon(
            Icons.Default.Person,
            contentDescription = null,
            tint = OudiColors.White,
            modifier = Modifier.size(120.dp)
        )

        Spacer(modifier = Modifier.height(40.dp))

        // Weight display in kg
        Text(
            text = "$weightKg kg",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = OudiColors.White
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Weight slider (40kg to 150kg)
        Slider(
            value = weightKg.toFloat(),
            onValueChange = { onWeightChange(it.toInt()) },
            valueRange = 40f..150f,
            colors = SliderDefaults.colors(
                thumbColor = OudiColors.White,
                activeTrackColor = OudiColors.White,
                inactiveTrackColor = OudiColors.White.copy(alpha = 0.3f)
            )
        )

        Spacer(modifier = Modifier.weight(1f))

        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Button(
                onClick = onBack,
                enabled = !isLoading,
                modifier = Modifier
                    .width(120.dp)
                    .height(48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OudiColors.White.copy(alpha = 0.2f)
                ),
                shape = RoundedCornerShape(24.dp)
            ) {
                Text(
                    text = "Back",
                    color = OudiColors.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }

            Button(
                onClick = onComplete,
                enabled = !isLoading,
                modifier = Modifier
                    .width(120.dp)
                    .height(48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OudiColors.White
                ),
                shape = RoundedCornerShape(24.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = OudiColors.CoralPink,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Text(
                        text = "Complete",
                        color = OudiColors.CoralPink,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(80.dp))
    }
}

suspend fun saveUserPreferences(
    styles: List<String>,
    heightCm: Int,
    weightKg: Int,
    auth: FirebaseAuth,
    firestore: FirebaseFirestore,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    try {
        val currentUser = auth.currentUser ?: throw Exception("User not logged in")
        val userId = currentUser.uid

        val preferences = hashMapOf(
            "userId" to userId,
            "styles" to styles,
            "heightCm" to heightCm,
            "weightKg" to weightKg,
            "preferencesCompleted" to true,
            "createdAt" to System.currentTimeMillis()
        )

        firestore.collection("userPreferences")
            .document(userId)
            .set(preferences)
            .await()

        onSuccess()
    } catch (e: Exception) {
        onError(e.message ?: "Failed to save preferences")
    }
}

suspend fun checkUserPreferencesCompleted(
    userId: String,
    firestore: FirebaseFirestore
): Boolean {
    return try {
        val doc = firestore.collection("userPreferences")
            .document(userId)
            .get()
            .await()

        doc.exists() && doc.getBoolean("preferencesCompleted") == true
    } catch (e: Exception) {
        false
    }
}