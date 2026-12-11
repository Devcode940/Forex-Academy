package com.example.ui.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MediaAsset
import com.example.ui.theme.CardNavy
import com.example.ui.theme.PrimaryGold
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import java.util.Locale

private val ALLOWED_MEDIA_EXTENSIONS = setOf("mp4", "mov", "webm", "pdf", "pptx", "docx", "csv", "png", "jpg", "jpeg")
private val MEDIA_TYPES = listOf("Video", "PDF", "Image", "Strategy", "Document")

private data class PickedFile(
    val uri: Uri,
    val name: String,
    val sizeBytes: Long?,
    val mimeType: String?
)

private fun isAllowedMediaFileName(name: String): Boolean {
    val trimmed = name.trim()
    if (trimmed.isEmpty() || trimmed.length > 255) return false
    if (trimmed.contains("..") || trimmed.contains("/") || trimmed.contains("\\")) return false
    val ext = trimmed.substringAfterLast('.', missingDelimiterValue = "").lowercase()
    return ext in ALLOWED_MEDIA_EXTENSIONS
}

private fun formatBytes(bytes: Long?): String {
    if (bytes == null || bytes < 0) return "Unknown size"
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.US, "%.2f GB", gb)
}

private fun queryPickedFile(context: Context, uri: Uri): PickedFile {
    var name = "selected_file"
    var size: Long? = null
    val mimeType = context.contentResolver.getType(uri)
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (cursor.moveToFirst()) {
                if (nameIndex >= 0) name = cursor.getString(nameIndex) ?: name
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) size = cursor.getLong(sizeIndex)
            }
        }
    }
    return PickedFile(uri = uri, name = name, sizeBytes = size, mimeType = mimeType)
}

private fun inferMediaType(fileName: String, mimeType: String?): String {
    val ext = fileName.substringAfterLast('.', "").lowercase()
    return when {
        mimeType?.startsWith("video/") == true || ext in setOf("mp4", "mov", "webm") -> "Video"
        mimeType == "application/pdf" || ext == "pdf" -> "PDF"
        mimeType?.startsWith("image/") == true || ext in setOf("png", "jpg", "jpeg") -> "Image"
        ext in setOf("csv") -> "Strategy"
        else -> "Document"
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminCmsScreen(
    mediaAssets: List<MediaAsset>,
    remoteEnabled: Boolean,
    onUploadFile: (String, String, String, String) -> Unit,
    onApproveAsset: (String) -> Unit
) {
    val context = LocalContext.current
    var pickedFile by remember { mutableStateOf<PickedFile?>(null) }
    var selectedType by remember { mutableStateOf("Video") }
    var uploadError by remember { mutableStateOf<String?>(null) }

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            // Persist read permission when possible so the URI remains usable after restart.
            context.contentResolver.takePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val picked = queryPickedFile(context, uri)
        pickedFile = picked
        selectedType = inferMediaType(picked.name, picked.mimeType)
        uploadError = null
    }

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

                        OutlinedButton(
                            onClick = { documentPicker.launch(arrayOf("*/*")) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.AttachFile, contentDescription = "Pick file", tint = PrimaryGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Select file from device", color = TextWhite)
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        val selected = pickedFile
                        if (selected != null) {
                            Text("Selected file", color = TextMuted, fontSize = 12.sp)
                            Text(selected.name, color = TextWhite, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(
                                "${formatBytes(selected.sizeBytes)} • ${selected.mimeType ?: "unknown type"}",
                                color = TextMuted,
                                fontSize = 12.sp
                            )
                        } else {
                            Text(
                                "No file selected. Choose a real file to register it for processing.",
                                color = TextMuted,
                                fontSize = 12.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Media type", color = TextMuted, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                            MEDIA_TYPES.forEach { type ->
                                FilterChip(
                                    selected = selectedType == type,
                                    onClick = { selectedType = type },
                                    label = { Text(type, fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PrimaryGold.copy(alpha = 0.2f),
                                        selectedLabelColor = PrimaryGold,
                                        containerColor = SurfaceNavy,
                                        labelColor = TextMuted
                                    )
                                )
                            }
                        }

                        if (uploadError != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(uploadError!!, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                val file = pickedFile
                                when {
                                    file == null -> uploadError = "Select a file first."
                                    !isAllowedMediaFileName(file.name) -> uploadError =
                                        "Unsupported or invalid file name. Use an allowed extension and no path separators."
                                    (file.sizeBytes ?: 0L) > 250L * 1024L * 1024L -> uploadError =
                                        "File is too large for local processing (max 250 MB)."
                                    else -> {
                                        onUploadFile(file.name.trim(), selectedType, formatBytes(file.sizeBytes), file.uri.toString())
                                        pickedFile = null
                                        uploadError = null
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGold),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Save & Run AI Analysis", color = SurfaceNavy, fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            if (remoteEnabled) {
                                "Uploads go to the course-media bucket and are registered in the academy library, then queued for AI analysis."
                            } else {
                                "No backend is configured, so this file is stored on this device only and cannot be shared with learners."
                            },
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            item {
                Text("Media Library & AI Processing Queue", fontWeight = FontWeight.Bold, color = PrimaryGold, fontSize = 18.sp)
            }

            items(mediaAssets, key = { it.id }) { asset ->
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
                            val (statusColor, statusBg) = when (asset.processingStatus) {
                                "Published" -> MaterialTheme.colorScheme.secondary to MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)
                                "Approved" -> PrimaryGold to PrimaryGold.copy(alpha = 0.2f)
                                "Analysis Completed" -> MaterialTheme.colorScheme.tertiary to MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f)
                                "Uploaded", "Processing", "Stored locally" -> PrimaryGold to PrimaryGold.copy(alpha = 0.15f)
                                "Validation Failed", "Rejected" -> MaterialTheme.colorScheme.error to MaterialTheme.colorScheme.error.copy(alpha = 0.2f)
                                else -> TextMuted to CardNavy
                            }
                            Surface(
                                color = statusBg,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = asset.processingStatus,
                                    color = statusColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = "Type: ${asset.fileType} • Size: ${asset.fileSize} • Uploaded: ${asset.uploadDate}", color = TextMuted, fontSize = 12.sp)
                        if (asset.sourceUri.isNotBlank()) {
                            Text(text = "Source: local device file", color = TextMuted, fontSize = 11.sp)
                        }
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
