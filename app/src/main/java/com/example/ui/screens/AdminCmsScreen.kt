package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MediaAsset
import com.example.ui.theme.CardNavy
import com.example.ui.theme.PrimaryGold
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminCmsScreen(
    mediaAssets: List<MediaAsset>,
    onUploadFile: (String, String, String) -> Unit,
    onApproveAsset: (String) -> Unit
) {
    var newFileName by remember { mutableStateOf("") }
    var newFileType by remember { mutableStateOf("Video") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Admin CMS & AI Content Studio", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceNavy)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Upload Center Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CardNavy),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.CloudUpload, contentDescription = "Upload", tint = PrimaryGold)
                            Text("Upload Educational Material", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = newFileName,
                            onValueChange = { newFileName = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("File name (e.g. Price_Action_Setup.mp4)") },
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PrimaryGold,
                                unfocusedBorderColor = TextMuted,
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite
                            ),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                if (newFileName.isNotBlank()) {
                                    onUploadFile(newFileName, newFileType, "45 MB")
                                    newFileName = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGold),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Upload & Trigger Gemini AI Analysis", color = SurfaceNavy, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Text("Media Library & AI Processing Queue", fontWeight = FontWeight.Bold, color = PrimaryGold, fontSize = 18.sp)
            }

            items(mediaAssets) { asset ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SurfaceNavy),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = asset.fileName, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Surface(
                                color = when(asset.processingStatus) {
                                    "Published" -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)
                                    "Approved" -> PrimaryGold.copy(alpha = 0.2f)
                                    else -> MaterialTheme.colorScheme.error.copy(alpha = 0.2f)
                                },
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = asset.processingStatus,
                                    color = when(asset.processingStatus) {
                                        "Published" -> MaterialTheme.colorScheme.secondary
                                        "Approved" -> PrimaryGold
                                        else -> MaterialTheme.colorScheme.error
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = "Type: ${asset.fileType} • Size: ${asset.fileSize} • Uploaded: ${asset.uploadDate}", color = TextMuted, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = "AI Summary: ${asset.aiSummary}", color = TextWhite, fontSize = 13.sp)

                        if (asset.processingStatus == "Analysis Completed" || asset.processingStatus == "Approved") {
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { onApproveAsset(asset.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGold),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Verified, contentDescription = "Approve", tint = SurfaceNavy)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Approve & Publish Lesson", color = SurfaceNavy, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
