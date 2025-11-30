package com.example.oudi.ui.screens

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.oudi.ui.theme.OudiColors
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

@Composable
fun PostOptionsMenu(
    post: Post,
    onDismiss: () -> Unit,
    onReportSubmitted: () -> Unit = {}
) {
    var showReportDialog by remember { mutableStateOf(false) }

    if (showReportDialog) {
        ReportPostDialog(
            post = post,
            onDismiss = {
                showReportDialog = false
                onDismiss()
            },
            onReportSubmitted = {
                showReportDialog = false
                onDismiss()
                onReportSubmitted()
            }
        )
    } else {
        Dialog(onDismissRequest = onDismiss) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    // Report option
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showReportDialog = true }
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Flag,
                            contentDescription = "Report",
                            tint = Color.Red,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = "Report",
                            fontSize = 16.sp,
                            color = Color.Red,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Divider(color = Color.Gray.copy(alpha = 0.2f))

                    // Cancel option
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onDismiss() }
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Cancel",
                            tint = Color.Gray,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = "Cancel",
                            fontSize = 16.sp,
                            color = Color.Gray,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ReportPostDialog(
    post: Post,
    onDismiss: () -> Unit,
    onReportSubmitted: () -> Unit
) {
    var selectedReason by remember { mutableStateOf("") }
    var customReason by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    val reportReasons = listOf(
        "Spam",
        "Hate speech or symbols",
        "Inappropriate content",
        "Violence or dangerous organizations",
        "Bullying or harassment",
        "Sale of illegal or regulated goods",
        "Intellectual property violation",
        "False information",
        "I just don't like it"
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = OudiColors.PaleRose)
        ) {
            Column(
                modifier = Modifier.padding(24.dp)
            ) {
                // Header
                Text(
                    text = "Why report is problematic?",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Report reasons
                reportReasons.forEach { reason ->
                    ReportReasonItem(
                        reason = reason,
                        isSelected = selectedReason == reason,
                        onClick = {
                            selectedReason = reason
                            errorMessage = ""
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Custom reason input
                OutlinedTextField(
                    value = customReason,
                    onValueChange = {
                        customReason = it
                        errorMessage = ""
                    },
                    placeholder = {
                        Text("Inappropriate caption", color = Color.Gray)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = Color.White,
                        focusedContainerColor = Color.White,
                        unfocusedBorderColor = Color.Transparent,
                        focusedBorderColor = OudiColors.CoralPink,
                        cursorColor = OudiColors.CoralPink
                    ),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Helper text
                Text(
                    text = "That not for me",
                    fontSize = 12.sp,
                    color = Color.Gray
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Error message
                if (errorMessage.isNotEmpty()) {
                    Text(
                        text = errorMessage,
                        color = Color.Red,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Cancel button
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.Transparent,
                            contentColor = Color.Gray
                        ),
                        border = ButtonDefaults.outlinedButtonBorder.copy(
                            width = 1.dp,
                            brush = androidx.compose.ui.graphics.SolidColor(Color.Gray)
                        )
                    ) {
                        Text("Cancel", fontWeight = FontWeight.Medium)
                    }

                    // Submit button
                    Button(
                        onClick = {
                            val finalReason = if (customReason.isNotEmpty()) {
                                customReason
                            } else if (selectedReason.isNotEmpty()) {
                                selectedReason
                            } else {
                                ""
                            }

                            if (finalReason.isEmpty()) {
                                errorMessage = "Please select or enter a reason"
                                return@Button
                            }

                            isSubmitting = true
                            submitReport(
                                postId = post.id,
                                postOwnerId = post.userId,
                                reason = finalReason,
                                onSuccess = {
                                    isSubmitting = false
                                    onReportSubmitted()
                                },
                                onError = { error ->
                                    isSubmitting = false
                                    errorMessage = error
                                }
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OudiColors.CoralPink
                        ),
                        enabled = !isSubmitting
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Text(
                                "Submit",
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReportReasonItem(
    reason: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .background(
                color = if (isSelected) OudiColors.CoralPink.copy(alpha = 0.1f) else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = isSelected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(
                selectedColor = OudiColors.CoralPink,
                unselectedColor = Color.Gray
            )
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = reason,
            fontSize = 14.sp,
            color = if (isSelected) Color.Black else Color.Gray,
            fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal
        )
    }
}

fun submitReport(
    postId: String,
    postOwnerId: String,
    reason: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    val auth = FirebaseAuth.getInstance()
    val firestore = FirebaseFirestore.getInstance()

    val reporterId = auth.currentUser?.uid
    if (reporterId == null) {
        onError("You must be logged in to report")
        return
    }

    val reportData = hashMapOf(
        "postId" to postId,
        "postOwnerId" to postOwnerId,
        "reporterId" to reporterId,
        "reason" to reason,
        "timestamp" to System.currentTimeMillis(),
        "status" to "pending"
    )

    firestore.collection("reports")
        .add(reportData)
        .addOnSuccessListener {
            android.util.Log.d("Report", "Report submitted successfully")
            onSuccess()
        }
        .addOnFailureListener { e ->
            android.util.Log.e("Report", "Error submitting report", e)
            onError(e.message ?: "Failed to submit report")
        }
}