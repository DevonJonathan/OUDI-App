package com.example.oudi.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import com.example.oudi.ui.theme.OudiColors
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreen(
    onNavigateToLogin: () -> Unit = {},
    onNavigateToDashboard: () -> Unit = {}
) {
    var email by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    var showVerificationDialog by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    val auth = FirebaseAuth.getInstance()

    // Email Verification Success Dialog
    if (showVerificationDialog) {
        AlertDialog(
            onDismissRequest = {
                showVerificationDialog = false
                onNavigateToLogin()
            },
            icon = {
                Icon(
                    Icons.Default.Email,
                    contentDescription = null,
                    tint = OudiColors.CoralPink,
                    modifier = Modifier.size(48.dp)
                )
            },
            title = {
                Text(
                    text = "Verify Your Email",
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
            },
            text = {
                Text(
                    text = "We've sent a verification link to $email. Please check your inbox and verify your email before logging in.",
                    textAlign = TextAlign.Center,
                    color = Color.Gray
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showVerificationDialog = false
                        onNavigateToLogin()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OudiColors.CoralPink
                    )
                ) {
                    Text("OK", color = Color.White)
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }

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
        // Decorative circles
        Box(
            modifier = Modifier
                .size(200.dp)
                .offset(x = (-50).dp, y = (-50).dp)
                .clip(CircleShape)
                .background(OudiColors.White.copy(alpha = 0.1f))
        )

        Box(
            modifier = Modifier
                .size(150.dp)
                .offset(x = 250.dp, y = (-30).dp)
                .clip(CircleShape)
                .background(OudiColors.White.copy(alpha = 0.1f))
        )

        Box(
            modifier = Modifier
                .size(180.dp)
                .offset(x = (-30).dp, y = 600.dp)
                .clip(CircleShape)
                .background(OudiColors.White.copy(alpha = 0.1f))
        )

        Box(
            modifier = Modifier
                .size(120.dp)
                .offset(x = 280.dp, y = 650.dp)
                .clip(CircleShape)
                .background(OudiColors.White.copy(alpha = 0.1f))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // OUDI Logo
            Text(
                text = "OU\nDI",
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold,
                color = OudiColors.White,
                textAlign = TextAlign.Center,
                lineHeight = 48.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Sign up",
                fontSize = 28.sp,
                fontWeight = FontWeight.Medium,
                color = OudiColors.White
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Email Field
            OudiTextField(
                value = email,
                onValueChange = { email = it },
                placeholder = "Email",
                leadingIcon = Icons.Default.Email,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Username Field
            OudiTextField(
                value = username,
                onValueChange = { username = it },
                placeholder = "Username",
                leadingIcon = Icons.Default.Person
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Password Field
            OudiTextField(
                value = password,
                onValueChange = { password = it },
                placeholder = "Create Password",
                leadingIcon = Icons.Default.Lock,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Confirm Password Field
            OudiTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it },
                placeholder = "Confirm Password",
                leadingIcon = Icons.Default.Lock,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Error Message
            if (errorMessage.isNotEmpty()) {
                Text(
                    text = errorMessage,
                    color = Color.Red,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
            }

            // OK Button
            Button(
                onClick = {
                    when {
                        email.isBlank() -> errorMessage = "Email is required"
                        username.isBlank() -> errorMessage = "Username is required"
                        password.isBlank() -> errorMessage = "Password is required"
                        password != confirmPassword -> errorMessage = "Passwords don't match"
                        password.length < 6 -> errorMessage = "Password must be at least 6 characters"
                        else -> {
                            isLoading = true
                            errorMessage = ""
                            coroutineScope.launch {
                                try {
                                    auth.createUserWithEmailAndPassword(email, password)
                                        .addOnCompleteListener { task ->
                                            isLoading = false
                                            if (task.isSuccessful) {
                                                // Send verification email
                                                val user = auth.currentUser
                                                user?.sendEmailVerification()
                                                    ?.addOnCompleteListener { emailTask ->
                                                        if (emailTask.isSuccessful) {
                                                            android.util.Log.d("Register", "Verification email sent")
                                                            showVerificationDialog = true
                                                        } else {
                                                            android.util.Log.e("Register", "Failed to send verification email", emailTask.exception)
                                                            errorMessage = "Account created but failed to send verification email"
                                                        }
                                                    }
                                            } else {
                                                errorMessage = task.exception?.message ?: "Registration failed"
                                            }
                                        }
                                } catch (e: Exception) {
                                    isLoading = false
                                    errorMessage = e.message ?: "Registration failed"
                                }
                            }
                        }
                    }
                },
                modifier = Modifier
                    .width(120.dp)
                    .height(48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OudiColors.White
                ),
                shape = RoundedCornerShape(24.dp),
                enabled = !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = OudiColors.CoralPink,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Text(
                        text = "OK",
                        color = OudiColors.CoralPink,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Navigation to Login
            TextButton(
                onClick = onNavigateToLogin
            ) {
                Text(
                    text = "Already have an account? Login",
                    color = OudiColors.White,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OudiTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingIcon: ImageVector,
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation = androidx.compose.ui.text.input.VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = {
            Text(
                text = placeholder,
                color = OudiColors.TextGray.copy(alpha = 0.7f)
            )
        },
        leadingIcon = {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = OudiColors.TextGray.copy(alpha = 0.7f)
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = OudiColors.PaleRose.copy(alpha = 0.9f),
            focusedContainerColor = OudiColors.White,
            unfocusedBorderColor = Color.Transparent,
            focusedBorderColor = OudiColors.White,
            cursorColor = OudiColors.CoralPink,
            focusedTextColor = OudiColors.TextGray,
            unfocusedTextColor = OudiColors.TextGray
        ),
        shape = RoundedCornerShape(28.dp),
        singleLine = true,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions
    )
}