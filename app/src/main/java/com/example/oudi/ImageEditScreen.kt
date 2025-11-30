package com.example.oudi.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.oudi.ui.theme.OudiColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageEditScreen(
    imageUri: Uri,
    currentChallenge: Challenge? = null,
    onNavigateBack: () -> Unit,
    onPost: (caption: String, location: String?, shoppingLinks: List<String>) -> Unit
) {
    var caption by remember { mutableStateOf("") }
    var isLocationEnabled by remember { mutableStateOf(false) }
    var locationName by remember { mutableStateOf("Sundown, SD") }
    var shoppingLinks by remember { mutableStateOf(listOf<String>()) }
    var showLocationDialog by remember { mutableStateOf(false) }
    var showAddLinkDialog by remember { mutableStateOf(false) }

    // Location Dialog
    if (showLocationDialog) {
        LocationSettingsDialog(
            isLocationOn = isLocationEnabled,
            locationName = locationName,
            onToggleLocation = { isLocationEnabled = it },
            onDismiss = { showLocationDialog = false }
        )
    }

    // Add Shopping Link Dialog
    if (showAddLinkDialog) {
        AddShoppingLinkDialog(
            existingLinks = shoppingLinks,
            onLinksUpdated = { shoppingLinks = it },
            onDismiss = { showAddLinkDialog = false }
        )
    }

    Scaffold(
        topBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.White,
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Cancel",
                            tint = Color.Black
                        )
                    }

                    Text(
                        text = "OUDI",
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                        fontSize = 20.sp,
                        letterSpacing = 1.sp
                    )

                    TextButton(
                        onClick = {
                            onPost(
                                caption,
                                if (isLocationEnabled) locationName else null,
                                shoppingLinks
                            )
                        }
                    ) {
                        Text(
                            "Post",
                            color = OudiColors.CoralPink,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                }
            }
        },
        containerColor = Color.White
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Image Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                AsyncImage(
                    model = imageUri,
                    contentDescription = "Captured image",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }

            // Bottom Controls Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(16.dp)
            ) {
                // Caption Input
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    placeholder = {
                        Text(
                            "Add a caption...",
                            color = Color.Gray
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = OudiColors.CoralPink,
                        unfocusedBorderColor = Color.Gray.copy(alpha = 0.3f),
                        cursorColor = OudiColors.CoralPink
                    ),
                    shape = RoundedCornerShape(12.dp),
                    maxLines = 3
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Action Buttons Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Location Button
                    ActionButton(
                        icon = Icons.Default.LocationOn,
                        label = if (isLocationEnabled) locationName else "Add location",
                        isActive = isLocationEnabled,
                        onClick = { showLocationDialog = true }
                    )

                    // Shopping Link Button
                    ActionButton(
                        icon = Icons.Default.ShoppingBag,
                        label = if (shoppingLinks.isEmpty()) "Add link" else "${shoppingLinks.size} link(s)",
                        isActive = shoppingLinks.isNotEmpty(),
                        onClick = { showAddLinkDialog = true }
                    )
                }

                // Challenge Theme Display (if exists)
                if (currentChallenge != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = OudiColors.PaleRose.copy(alpha = 0.5f)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Style,
                                contentDescription = "Theme",
                                tint = OudiColors.CoralPink,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Challenge: ${currentChallenge.theme}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = OudiColors.CoralPink
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(
                    if (isActive) OudiColors.CoralPink.copy(alpha = 0.1f)
                    else Color.Gray.copy(alpha = 0.1f)
                )
                .border(
                    width = 2.dp,
                    color = if (isActive) OudiColors.CoralPink else Color.Gray.copy(alpha = 0.3f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (isActive) OudiColors.CoralPink else Color.Gray,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = if (isActive) OudiColors.CoralPink else Color.Gray,
            fontWeight = if (isActive) FontWeight.Medium else FontWeight.Normal
        )
    }
}

@Composable
fun LocationSettingsDialog(
    isLocationOn: Boolean,
    locationName: String,
    onToggleLocation: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    text = "Location Settings",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Location On Option
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleLocation(true) }
                        .background(
                            if (isLocationOn) OudiColors.PaleRose.copy(alpha = 0.3f)
                            else Color.Transparent,
                            RoundedCornerShape(12.dp)
                        )
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = "Location On",
                        tint = if (isLocationOn) OudiColors.CoralPink else Color.Gray,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Location On",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isLocationOn) Color.Black else Color.Gray
                        )
                        if (isLocationOn) {
                            Text(
                                text = locationName,
                                fontSize = 14.sp,
                                color = Color.Gray
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Location Off Option
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleLocation(false) }
                        .background(
                            if (!isLocationOn) OudiColors.PaleRose.copy(alpha = 0.3f)
                            else Color.Transparent,
                            RoundedCornerShape(12.dp)
                        )
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.LocationOff,
                        contentDescription = "Location Off",
                        tint = if (!isLocationOn) OudiColors.CoralPink else Color.Gray,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Location Off",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (!isLocationOn) Color.Black else Color.Gray
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OudiColors.CoralPink
                    ),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Text("Done", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun AddShoppingLinkDialog(
    existingLinks: List<String>,
    onLinksUpdated: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var topLink by remember { mutableStateOf(existingLinks.getOrNull(0) ?: "") }
    var bottomLink by remember { mutableStateOf(existingLinks.getOrNull(1) ?: "") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.padding(24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Add Shopping Links",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.Gray)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Top Link
                OutlinedTextField(
                    value = topLink,
                    onValueChange = { topLink = it },
                    placeholder = { Text("Put the link here...", color = Color.Gray) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.ShoppingBag,
                            contentDescription = null,
                            tint = OudiColors.CoralPink
                        )
                    },
                    label = { Text("Top", fontSize = 12.sp, color = Color.Gray) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = OudiColors.CoralPink,
                        unfocusedBorderColor = Color.Gray.copy(alpha = 0.3f),
                        cursorColor = OudiColors.CoralPink
                    ),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Bottom Link
                OutlinedTextField(
                    value = bottomLink,
                    onValueChange = { bottomLink = it },
                    placeholder = { Text("Put the link here...", color = Color.Gray) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.ShoppingBag,
                            contentDescription = null,
                            tint = OudiColors.CoralPink
                        )
                    },
                    label = { Text("Bottom", fontSize = 12.sp, color = Color.Gray) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = OudiColors.CoralPink,
                        unfocusedBorderColor = Color.Gray.copy(alpha = 0.3f),
                        cursorColor = OudiColors.CoralPink
                    ),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        val links = listOfNotNull(
                            topLink.takeIf { it.isNotBlank() },
                            bottomLink.takeIf { it.isNotBlank() }
                        )
                        onLinksUpdated(links)
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OudiColors.CoralPink
                    ),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Text("Save Links", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}