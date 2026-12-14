package com.example.ui.vault

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.pdf.PdfRenderer
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.ParcelFileDescriptor
import android.widget.VideoView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Note
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CropRotate
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NavigateBefore
import androidx.compose.material.icons.filled.NavigateNext
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.RotateLeft
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.DecryptedVaultItem
import com.example.data.VaultItemType
import com.example.ui.theme.VaultTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.charset.StandardCharsets

/**
 * Full-screen immersive viewer for original decrypted vault items.
 * Allows viewing photos, videos, audios, documents, and notes in their true original form,
 * with comprehensive editing features for photos and documents.
 */
@Composable
fun ItemViewerDialog(
    item: DecryptedVaultItem,
    tempPreviewFile: File?,
    onDismiss: () -> Unit,
    onShowDetails: () -> Unit,
    onExportItem: () -> Unit,
    onShredItem: () -> Unit,
    onRepairAudio: (item: DecryptedVaultItem) -> Unit = {},
    onSaveEditedPhoto: (item: DecryptedVaultItem, editedBitmap: Bitmap, saveAsCopy: Boolean) -> Unit = { _, _, _ -> },
    onSaveEditedDocument: (item: DecryptedVaultItem, newContent: String, saveAsCopy: Boolean) -> Unit = { _, _, _ -> }
) {
    val colors = VaultTheme.colors
    var showControlsOverlay by remember { mutableStateOf(true) }
    var isEditing by remember { mutableStateOf(false) }

    val isBinaryOrPdfDoc = remember(item) {
        val lower = item.plainName.lowercase()
        val mime = item.plainMimeType.lowercase()
        lower.endsWith(".pdf") || mime.contains("pdf") || isBinaryArchiveFile(lower, mime)
    }

    val isEditable = item.entity.itemType == VaultItemType.PHOTO ||
            (item.entity.itemType == VaultItemType.DOCUMENT && !isBinaryOrPdfDoc) ||
            item.entity.itemType == VaultItemType.NOTE

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
        ) {
            // Main Media Content Area (Full Screen)
            val toggleControls = {
                if (!isEditing) {
                    showControlsOverlay = !showControlsOverlay
                }
            }
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                when (item.entity.itemType) {
                    VaultItemType.PHOTO -> {
                        PhotoViewerWithEditor(
                            item = item,
                            tempPreviewFile = tempPreviewFile,
                            isEditing = isEditing,
                            showControls = showControlsOverlay,
                            onToggleControls = toggleControls,
                            onExitEditing = { isEditing = false },
                            onSaveEditedPhoto = { editedBitmap, saveAsCopy ->
                                onSaveEditedPhoto(item, editedBitmap, saveAsCopy)
                                isEditing = false
                            }
                        )
                    }
                    VaultItemType.VIDEO -> {
                        VideoPlayerFullScreen(
                            videoFile = tempPreviewFile,
                            onToggleControls = toggleControls
                        )
                    }
                    VaultItemType.AUDIO -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable { toggleControls() },
                            contentAlignment = Alignment.Center
                        ) {
                            AudioPlayerFullScreen(
                                item = item,
                                audioFile = tempPreviewFile,
                                onRepairAudio = onRepairAudio
                            )
                        }
                    }
                    VaultItemType.DOCUMENT -> {
                        DocumentViewerWithEditor(
                            item = item,
                            docFile = tempPreviewFile,
                            isEditing = isEditing,
                            showControls = showControlsOverlay,
                            onToggleControls = toggleControls,
                            onExitEditing = { isEditing = false },
                            onSaveEditedDocument = { newContent, saveAsCopy ->
                                onSaveEditedDocument(item, newContent, saveAsCopy)
                                isEditing = false
                            }
                        )
                    }
                    VaultItemType.NOTE -> {
                        NoteViewerWithEditor(
                            item = item,
                            isEditing = isEditing,
                            showControls = showControlsOverlay,
                            onToggleControls = toggleControls,
                            onExitEditing = { isEditing = false },
                            onSaveEditedNote = { newContent, saveAsCopy ->
                                onSaveEditedDocument(item, newContent, saveAsCopy)
                                isEditing = false
                            }
                        )
                    }
                }
            }

            // Top Control Bar Overlay (Toggleable)
            AnimatedVisibility(
                visible = showControlsOverlay && !isEditing,
                enter = fadeIn() + slideInVertically(initialOffsetY = { -it }),
                exit = fadeOut() + slideOutVertically(targetOffsetY = { -it }),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    colors.surface.copy(alpha = 0.96f),
                                    colors.surface.copy(alpha = 0.72f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 24.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceElevated.copy(alpha = 0.85f))
                                    .border(1.dp, colors.outline, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = colors.textPrimary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = item.plainName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${item.formattedSize} • ${item.entity.itemType.name} (Original Form)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.primaryGlow
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isEditable) {
                                IconButton(
                                    onClick = { isEditing = true },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(colors.primaryAccent.copy(alpha = 0.16f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit Item",
                                        tint = colors.primaryAccent
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                            }

                            IconButton(
                                onClick = onExportItem,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceElevated.copy(alpha = 0.85f))
                                    .border(1.dp, colors.outline, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = "Export to Storage",
                                    tint = colors.emerald
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))

                            IconButton(
                                onClick = onShowDetails,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceElevated.copy(alpha = 0.85f))
                                    .border(1.dp, colors.outline, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = "Details",
                                    tint = colors.textSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))

                            IconButton(
                                onClick = onShredItem,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(colors.rose.copy(alpha = 0.16f))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteForever,
                                    contentDescription = "Secure Shred",
                                    tint = colors.rose
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/* =====================================================================
 * FULL SCREEN VIDEO PLAYER
 * ===================================================================== */
@Composable
private fun VideoPlayerFullScreen(
    videoFile: File?,
    onToggleControls: () -> Unit
) {
    val colors = VaultTheme.colors
    if (videoFile == null || !videoFile.exists()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator(color = colors.primaryAccent, modifier = Modifier.size(42.dp))
            Spacer(modifier = Modifier.height(14.dp))
            Text("Decrypting original video...", color = colors.textMuted, fontSize = 14.sp)
        }
        return
    }

    var isPlaying by remember { mutableStateOf(true) }
    var duration by remember { mutableIntStateOf(1) }
    var currentPosition by remember { mutableIntStateOf(0) }
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            videoViewRef?.let { vv ->
                try {
                    if (vv.isPlaying) {
                        currentPosition = vv.currentPosition
                        duration = vv.duration.coerceAtLeast(1)
                    }
                } catch (_: Exception) {}
            }
            delay(250)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = { context ->
                VideoView(context).apply {
                    setVideoPath(videoFile.absolutePath)
                    setOnPreparedListener { mp ->
                        mp.isLooping = true
                        duration = mp.duration.coerceAtLeast(1)
                        start()
                        isPlaying = true
                    }
                    setOnCompletionListener {
                        isPlaying = false
                        currentPosition = 0
                    }
                    videoViewRef = this
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .clickable { onToggleControls() }
        )

        // Bottom Media Controls
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, colors.surface.copy(alpha = 0.94f))
                    )
                )
                .padding(horizontal = 20.dp, vertical = 24.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatDuration(currentPosition),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.primaryAccent
                    )
                    Text(
                        text = formatDuration(duration),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                }

                Slider(
                    value = currentPosition.toFloat(),
                    onValueChange = { newPos ->
                        currentPosition = newPos.toInt()
                        videoViewRef?.seekTo(newPos.toInt())
                    },
                    valueRange = 0f..duration.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = colors.primaryAccent,
                        activeTrackColor = colors.primaryAccent,
                        inactiveTrackColor = colors.outline
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val newPos = (currentPosition - 10000).coerceAtLeast(0)
                            videoViewRef?.seekTo(newPos)
                            currentPosition = newPos
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.FastRewind,
                            contentDescription = "Rewind 10s",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    IconButton(
                        onClick = {
                            videoViewRef?.let { vv ->
                                if (isPlaying) {
                                    vv.pause()
                                    isPlaying = false
                                } else {
                                    vv.start()
                                    isPlaying = true
                                }
                            }
                        },
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(colors.primaryAccent)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = colors.onPrimaryAccent,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    IconButton(
                        onClick = {
                            val newPos = (currentPosition + 10000).coerceAtMost(duration)
                            videoViewRef?.seekTo(newPos)
                            currentPosition = newPos
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.FastForward,
                            contentDescription = "Forward 10s",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }
    }
}

/* =====================================================================
 * FULL SCREEN AUDIO PLAYER
 * ===================================================================== */
@Composable
private fun AudioPlayerFullScreen(
    item: DecryptedVaultItem,
    audioFile: File?,
    onRepairAudio: (item: DecryptedVaultItem) -> Unit = {}
) {
    var isPlaying by remember { mutableStateOf(false) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var currentPosition by remember { mutableIntStateOf(0) }
    var duration by remember { mutableIntStateOf(1) }
    var isReady by remember { mutableStateOf(false) }
    var playbackError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(audioFile) {
        if (audioFile != null && audioFile.exists() && audioFile.length() > 0) {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
            }
            try {
                player.setDataSource(audioFile.absolutePath)
                player.prepare()
                duration = player.duration.coerceAtLeast(1)
                isReady = true
                playbackError = null
                mediaPlayer = player
                player.setOnCompletionListener {
                    isPlaying = false
                    currentPosition = 0
                }
            } catch (e: Exception) {
                // Secondary fallback attempt: FileDescriptor via FileInputStream
                try {
                    java.io.FileInputStream(audioFile).use { fis ->
                        val p2 = MediaPlayer().apply {
                            setAudioAttributes(
                                AudioAttributes.Builder()
                                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                    .setUsage(AudioAttributes.USAGE_MEDIA)
                                    .build()
                            )
                        }
                        p2.setDataSource(fis.fd)
                        p2.prepare()
                        duration = p2.duration.coerceAtLeast(1)
                        isReady = true
                        playbackError = null
                        mediaPlayer = p2
                        p2.setOnCompletionListener {
                            isPlaying = false
                            currentPosition = 0
                        }
                    }
                } catch (e2: Exception) {
                    isReady = false
                    playbackError = "Unreadable audio container format (${e2.localizedMessage ?: "Corrupted audio bytes"})."
                }
            }
        } else {
            isReady = false
        }
        onDispose {
            try {
                mediaPlayer?.stop()
                mediaPlayer?.release()
            } catch (_: Exception) {}
        }
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            mediaPlayer?.let { player ->
                if (player.isPlaying) {
                    currentPosition = player.currentPosition
                }
            }
            delay(200)
        }
    }

    val colors = VaultTheme.colors
    val discGradient = if (colors.isDark) {
        if (isPlaying) listOf(Color(0xFF9333EA), Color(0xFF1E1B4B)) else listOf(Color(0xFF6B21A8), Color(0xFF1E1B4B))
    } else {
        if (isPlaying) listOf(colors.primaryAccent.copy(alpha = 0.25f), colors.violet.copy(alpha = 0.14f))
        else listOf(colors.surfaceElevated, colors.surfaceVariant)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (audioFile == null) {
            CircularProgressIndicator(
                color = colors.primaryAccent,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Decrypting encrypted audio stream...",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.primaryGlow
            )
        } else {
            // Glowing audio waveform disc
            Box(
                modifier = Modifier
                    .size(160.dp)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(colors = discGradient))
                    .border(2.dp, if (isPlaying) colors.primaryAccent else colors.outline, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.GraphicEq,
                    contentDescription = null,
                    tint = if (isPlaying) colors.primaryAccent else colors.textSecondary,
                    modifier = Modifier.size(72.dp)
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = item.plainName,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Original Audio Decrypted • ${item.formattedSize}",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.primaryGlow
            )

            Spacer(modifier = Modifier.height(28.dp))

            if (playbackError != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceElevated,
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.rose.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .padding(bottom = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = playbackError ?: "Playback error",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.rose,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { onRepairAudio(item) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primaryAccent,
                                contentColor = colors.onPrimaryAccent
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Repair & Re-encode Audio",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            } else {
                // Progress Slider
                Slider(
                    value = currentPosition.toFloat(),
                    onValueChange = {
                        currentPosition = it.toInt()
                        mediaPlayer?.seekTo(it.toInt())
                    },
                    valueRange = 0f..duration.toFloat(),
                    enabled = isReady,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.primaryAccent,
                        activeTrackColor = colors.primaryAccent,
                        inactiveTrackColor = colors.outline
                    ),
                    modifier = Modifier.fillMaxWidth(0.9f)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(0.9f),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatDuration(currentPosition),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.primaryAccent
                    )
                    Text(
                        text = formatDuration(duration),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Player controls
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val p = mediaPlayer ?: return@IconButton
                            val newPos = (currentPosition - 10000).coerceAtLeast(0)
                            p.seekTo(newPos)
                            currentPosition = newPos
                        },
                        enabled = isReady
                    ) {
                        Icon(
                            imageVector = Icons.Default.FastRewind,
                            contentDescription = "Rewind 10s",
                            tint = if (isReady) colors.textPrimary else colors.textMuted,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            val player = mediaPlayer ?: return@IconButton
                            if (isPlaying) {
                                player.pause()
                                isPlaying = false
                            } else {
                                player.start()
                                isPlaying = true
                            }
                        },
                        enabled = isReady,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(if (isReady) colors.primaryAccent else colors.surfaceElevated)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = if (isReady) colors.onPrimaryAccent else colors.textMuted,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            val p = mediaPlayer ?: return@IconButton
                            val newPos = (currentPosition + 10000).coerceAtMost(duration)
                            p.seekTo(newPos)
                            currentPosition = newPos
                        },
                        enabled = isReady
                    ) {
                        Icon(
                            imageVector = Icons.Default.FastForward,
                            contentDescription = "Forward 10s",
                            tint = if (isReady) colors.textPrimary else colors.textMuted,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }
        }
    }
}

/* =====================================================================
 * PHOTO VIEWER & IMAGE EDITOR
 * ===================================================================== */
enum class PhotoFilterPreset(val displayName: String) {
    ORIGINAL("Original"),
    GRAYSCALE("B&W"),
    SEPIA("Sepia"),
    VIVID("Vivid"),
    CYBER_NEON("Cyber Neon"),
    INVERT("Invert")
}

/* =====================================================================
 * REUSABLE ZOOMABLE VIEWPORT & FLOATING ZOOM CONTROLS
 * ===================================================================== */
@Composable
private fun ZoomableViewport(
    resetKey: Any?,
    showControls: Boolean,
    onToggleControls: () -> Unit,
    minScale: Float = 1f,
    maxScale: Float = 8f,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var scale by remember(resetKey) { mutableFloatStateOf(1f) }
    var offset by remember(resetKey) { mutableStateOf(Offset.Zero) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }

    fun clampOffset(candidate: Offset, targetScale: Float): Offset {
        if (targetScale <= 1f || viewportSize.width == 0 || viewportSize.height == 0) {
            return Offset.Zero
        }
        val maxX = (viewportSize.width * (targetScale - 1f)) / 2f
        val maxY = (viewportSize.height * (targetScale - 1f)) / 2f
        return Offset(
            x = candidate.x.coerceIn(-maxX, maxX),
            y = candidate.y.coerceIn(-maxY, maxY)
        )
    }

    fun updateScale(newScale: Float) {
        val clamped = newScale.coerceIn(minScale, maxScale)
        scale = clamped
        offset = clampOffset(offset, clamped)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { viewportSize = it }
            .pointerInput(resetKey) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    val oldScale = scale
                    val newScale = (oldScale * zoom).coerceIn(minScale, maxScale)
                    if (newScale > 1f) {
                        val scaleChange = newScale / oldScale
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val focalShift = (centroid - center) * (1f - scaleChange)
                        val candidate = (offset * scaleChange) + focalShift + pan
                        scale = newScale
                        offset = clampOffset(candidate, newScale)
                    } else {
                        scale = 1f
                        offset = Offset.Zero
                    }
                }
            }
            .pointerInput(resetKey) {
                detectTapGestures(
                    onTap = { onToggleControls() },
                    onDoubleTap = { tapOffset ->
                        val nextScale = when {
                            scale < 1.8f -> 2.5f
                            scale < 4.2f -> 5.0f
                            else -> 1f
                        }
                        if (nextScale <= 1f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val targetOffset = (center - tapOffset) * (nextScale - 1f)
                            scale = nextScale
                            offset = clampOffset(targetOffset, nextScale)
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                },
            contentAlignment = Alignment.Center
        ) {
            content()
        }

        AnimatedVisibility(
            visible = showControls || scale > 1.01f,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 20.dp)
        ) {
            FloatingZoomControlsBar(
                zoomPercent = (scale * 100).toInt(),
                canZoomOut = scale > minScale + 0.01f,
                canZoomIn = scale < maxScale - 0.01f,
                onZoomOut = { updateScale(scale / 1.4f) },
                onReset = {
                    scale = 1f
                    offset = Offset.Zero
                },
                onZoomIn = { updateScale(scale * 1.4f) }
            )
        }
    }
}

@Composable
private fun FloatingZoomControlsBar(
    zoomPercent: Int,
    canZoomOut: Boolean,
    canZoomIn: Boolean,
    onZoomOut: () -> Unit,
    onReset: () -> Unit,
    onZoomIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VaultTheme.colors
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colors.surface.copy(alpha = 0.92f),
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
        shadowElevation = 6.dp,
        modifier = modifier.testTag("viewer_zoom_controls")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(
                onClick = onZoomOut,
                enabled = canZoomOut,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("btn_zoom_out")
            ) {
                Icon(
                    imageVector = Icons.Default.ZoomOut,
                    contentDescription = "Zoom Out",
                    tint = if (canZoomOut) colors.textPrimary else colors.textMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
            TextButton(
                onClick = onReset,
                modifier = Modifier.testTag("btn_zoom_reset")
            ) {
                Text(
                    text = "$zoomPercent%",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    ),
                    color = if (zoomPercent != 100) colors.primaryAccent else colors.textPrimary
                )
            }
            IconButton(
                onClick = onZoomIn,
                enabled = canZoomIn,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("btn_zoom_in")
            ) {
                Icon(
                    imageVector = Icons.Default.ZoomIn,
                    contentDescription = "Zoom In",
                    tint = if (canZoomIn) colors.primaryAccent else colors.textMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun PhotoViewerWithEditor(
    item: DecryptedVaultItem,
    tempPreviewFile: File?,
    isEditing: Boolean,
    showControls: Boolean,
    onToggleControls: () -> Unit,
    onExitEditing: () -> Unit,
    onSaveEditedPhoto: (editedBitmap: Bitmap, saveAsCopy: Boolean) -> Unit
) {
    val colors = VaultTheme.colors
    if (tempPreviewFile == null || !tempPreviewFile.exists()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator(color = colors.primaryAccent, modifier = Modifier.size(40.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Text("Decrypting full photo...", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
        }
        return
    }

    val decodedBitmap = remember(tempPreviewFile) {
        try {
            com.example.util.ImageOrientationUtils.decodeBitmapWithCorrectOrientation(
                file = tempPreviewFile,
                maxDimension = 3072
            )
        } catch (_: Throwable) {
            null
        }
    }

    if (!isEditing) {
        // Full-screen zoomable image viewer (pinch up to 8x, double-tap focal zoom, pan, and +/- controls)
        ZoomableViewport(
            resetKey = tempPreviewFile.absolutePath,
            showControls = showControls,
            onToggleControls = onToggleControls,
            minScale = 1f,
            maxScale = 8f
        ) {
            if (decodedBitmap != null) {
                Image(
                    bitmap = decodedBitmap.asImageBitmap(),
                    contentDescription = "Original Photo",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            } else {
                AsyncImage(
                    model = tempPreviewFile,
                    contentDescription = "Original Photo",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }
        }
    } else {
        // Image Editing Mode
        PhotoEditorControls(
            imageFile = tempPreviewFile,
            onExit = onExitEditing,
            onSave = onSaveEditedPhoto
        )
    }
}

@Composable
private fun PhotoEditorControls(
    imageFile: File,
    onExit: () -> Unit,
    onSave: (Bitmap, Boolean) -> Unit
) {
    val colors = VaultTheme.colors
    var rotationDegrees by remember { mutableFloatStateOf(0f) }
    var flipH by remember { mutableStateOf(false) }
    var flipV by remember { mutableStateOf(false) }
    var brightness by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(0f) }
    var saturation by remember { mutableFloatStateOf(1f) }
    var selectedFilter by remember { mutableStateOf(PhotoFilterPreset.ORIGINAL) }
    var showSaveDialog by remember { mutableStateOf(false) }

    val baseBitmap = remember(imageFile) {
        com.example.util.ImageOrientationUtils.decodeBitmapWithCorrectOrientation(
            file = imageFile,
            maxDimension = 2048
        )
    }

    if (baseBitmap == null) {
        Text("Cannot load photo for editing", color = colors.rose)
        return
    }

    val previewBitmap = remember(
        rotationDegrees, flipH, flipV, brightness, contrast, saturation, selectedFilter
    ) {
        createEditedBitmap(
            sourceBitmap = baseBitmap,
            rotationDegrees = rotationDegrees,
            flipH = flipH,
            flipV = flipV,
            brightness = brightness,
            contrast = contrast,
            saturation = saturation,
            filter = selectedFilter
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Top Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onExit) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Cancel", tint = colors.textSecondary)
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text("Image Editor", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            }

            Button(
                onClick = { showSaveDialog = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryAccent,
                    contentColor = colors.onPrimaryAccent
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(imageVector = Icons.Default.Save, contentDescription = null, tint = colors.onPrimaryAccent, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save", color = colors.onPrimaryAccent, fontWeight = FontWeight.Bold)
            }
        }

        // Live preview
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = previewBitmap.asImageBitmap(),
                contentDescription = "Edited Preview",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        }

        // Control Sliders and Tools
        Surface(
            color = colors.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                // Quick Transform Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    IconButton(onClick = { rotationDegrees = (rotationDegrees - 90f) % 360f }) {
                        Icon(imageVector = Icons.Default.RotateLeft, contentDescription = "Rotate Left", tint = colors.primaryAccent)
                    }
                    IconButton(onClick = { rotationDegrees = (rotationDegrees + 90f) % 360f }) {
                        Icon(imageVector = Icons.Default.RotateRight, contentDescription = "Rotate Right", tint = colors.primaryAccent)
                    }
                    IconButton(onClick = { flipH = !flipH }) {
                        Icon(imageVector = Icons.Default.Flip, contentDescription = "Flip Horizontal", tint = if (flipH) colors.emerald else colors.textSecondary)
                    }
                    IconButton(onClick = {
                        rotationDegrees = 0f
                        flipH = false
                        flipV = false
                        brightness = 0f
                        contrast = 0f
                        saturation = 1f
                        selectedFilter = PhotoFilterPreset.ORIGINAL
                    }) {
                        Icon(imageVector = Icons.Default.RestartAlt, contentDescription = "Reset", tint = colors.rose)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Filter Presets Carousel
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PhotoFilterPreset.values().forEach { filter ->
                        val isSelected = selectedFilter == filter
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) colors.primaryAccent else colors.surfaceElevated,
                            border = androidx.compose.foundation.BorderStroke(1.dp, if (isSelected) colors.primaryAccent else colors.outline),
                            modifier = Modifier.clickable { selectedFilter = filter }
                        ) {
                            Text(
                                text = filter.displayName,
                                color = if (isSelected) colors.onPrimaryAccent else colors.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Adjustment Sliders
                Text("Brightness: ${brightness.toInt()}", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                Slider(
                    value = brightness,
                    onValueChange = { brightness = it },
                    valueRange = -100f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.primaryAccent,
                        activeTrackColor = colors.primaryAccent,
                        inactiveTrackColor = colors.outline
                    )
                )

                Text("Contrast: ${contrast.toInt()}", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                Slider(
                    value = contrast,
                    onValueChange = { contrast = it },
                    valueRange = -100f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.primaryAccent,
                        activeTrackColor = colors.primaryAccent,
                        inactiveTrackColor = colors.outline
                    )
                )
            }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Photo Changes", fontWeight = FontWeight.Bold, color = colors.textPrimary) },
            text = { Text("Choose how you want to save your edited photo in the encrypted vault.", color = colors.textSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        showSaveDialog = false
                        onSave(previewBitmap, false)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryAccent,
                        contentColor = colors.onPrimaryAccent
                    )
                ) {
                    Text("Overwrite in Vault", color = colors.onPrimaryAccent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        showSaveDialog = false
                        onSave(previewBitmap, true)
                    },
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.primaryAccent)
                ) {
                    Text("Save as Copy", color = colors.primaryAccent, fontWeight = FontWeight.Bold)
                }
            },
            containerColor = colors.surface
        )
    }
}

private fun createEditedBitmap(
    sourceBitmap: Bitmap,
    rotationDegrees: Float,
    flipH: Boolean,
    flipV: Boolean,
    brightness: Float,
    contrast: Float,
    saturation: Float,
    filter: PhotoFilterPreset
): Bitmap {
    val matrix = Matrix().apply {
        postRotate(rotationDegrees)
        postScale(if (flipH) -1f else 1f, if (flipV) -1f else 1f)
    }
    val transformed = Bitmap.createBitmap(
        sourceBitmap,
        0, 0,
        sourceBitmap.width, sourceBitmap.height,
        matrix,
        true
    )

    val cm = ColorMatrix()
    when (filter) {
        PhotoFilterPreset.ORIGINAL -> {}
        PhotoFilterPreset.GRAYSCALE -> cm.setSaturation(0f)
        PhotoFilterPreset.SEPIA -> {
            cm.set(floatArrayOf(
                0.393f, 0.769f, 0.189f, 0f, 0f,
                0.349f, 0.686f, 0.168f, 0f, 0f,
                0.272f, 0.534f, 0.131f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            ))
        }
        PhotoFilterPreset.INVERT -> {
            cm.set(floatArrayOf(
                -1f, 0f, 0f, 0f, 255f,
                0f, -1f, 0f, 0f, 255f,
                0f, 0f, -1f, 0f, 255f,
                0f, 0f, 0f, 1f, 0f
            ))
        }
        PhotoFilterPreset.VIVID -> {
            val vivid = ColorMatrix().apply { setSaturation(1.6f) }
            cm.postConcat(vivid)
        }
        PhotoFilterPreset.CYBER_NEON -> {
            cm.set(floatArrayOf(
                0.1f, 0.2f, 0.3f, 0f, 0f,
                0.2f, 0.9f, 0.4f, 0f, 10f,
                0.3f, 0.8f, 1.2f, 0f, 30f,
                0f, 0f, 0f, 1f, 0f
            ))
        }
    }

    if (saturation != 1f && filter != PhotoFilterPreset.GRAYSCALE) {
        val satMatrix = ColorMatrix().apply { setSaturation(saturation) }
        cm.postConcat(satMatrix)
    }

    val contrastScale = (contrast + 100f) / 100f
    val contrastTranslate = (-0.5f * contrastScale + 0.5f) * 255f
    cm.postConcat(ColorMatrix(floatArrayOf(
        contrastScale, 0f, 0f, 0f, contrastTranslate,
        0f, contrastScale, 0f, 0f, contrastTranslate,
        0f, 0f, contrastScale, 0f, contrastTranslate,
        0f, 0f, 0f, 1f, 0f
    )))

    if (brightness != 0f) {
        cm.postConcat(ColorMatrix(floatArrayOf(
            1f, 0f, 0f, 0f, brightness,
            0f, 1f, 0f, 0f, brightness,
            0f, 0f, 1f, 0f, brightness,
            0f, 0f, 0f, 1f, 0f
        )))
    }

    val resultBitmap = Bitmap.createBitmap(transformed.width, transformed.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(resultBitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        colorFilter = ColorMatrixColorFilter(cm)
    }
    canvas.drawBitmap(transformed, 0f, 0f, paint)
    if (transformed != sourceBitmap) transformed.recycle()
    return resultBitmap
}

/* =====================================================================
 * DOCUMENT VIEWER & DOCUMENT EDITOR (WITH PDF RENDERER)
 * ===================================================================== */
@Composable
private fun DocumentViewerWithEditor(
    item: DecryptedVaultItem,
    docFile: File?,
    isEditing: Boolean,
    showControls: Boolean,
    onToggleControls: () -> Unit,
    onExitEditing: () -> Unit,
    onSaveEditedDocument: (newContent: String, saveAsCopy: Boolean) -> Unit
) {
    val colors = VaultTheme.colors
    if (docFile == null || !docFile.exists()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator(color = colors.primaryAccent, modifier = Modifier.size(40.dp))
            Spacer(modifier = Modifier.height(14.dp))
            Text("Decrypting original document...", color = colors.textMuted, fontSize = 14.sp)
        }
        return
    }

    val isImage = remember(item, docFile) {
        val lower = item.plainName.lowercase()
        item.plainMimeType.startsWith("image/") ||
                lower.endsWith(".jpg") || lower.endsWith(".jpeg") ||
                lower.endsWith(".png") || lower.endsWith(".webp") ||
                lower.endsWith(".gif") || lower.endsWith(".bmp")
    }

    if (isImage) {
        PhotoViewerWithEditor(
            item = item,
            tempPreviewFile = docFile,
            isEditing = isEditing,
            showControls = showControls,
            onToggleControls = onToggleControls,
            onExitEditing = onExitEditing,
            onSaveEditedPhoto = { _, _ -> onExitEditing() }
        )
        return
    }

    // Verify both extension/mime and actual binary '%PDF-' header
    val isPdf = remember(item, docFile) {
        val hasPdfExtension = item.plainName.endsWith(".pdf", ignoreCase = true) ||
                item.plainMimeType.contains("pdf", ignoreCase = true)
        if (!hasPdfExtension || docFile.length() < 5) {
            false
        } else {
            try {
                java.io.FileInputStream(docFile).use { fis ->
                    val header = ByteArray(5)
                    val read = fis.read(header)
                    read >= 4 && header[0] == '%'.code.toByte() && header[1] == 'P'.code.toByte() &&
                            header[2] == 'D'.code.toByte() && header[3] == 'F'.code.toByte()
                }
            } catch (_: Exception) {
                false
            }
        }
    }

    val isBinaryArchive = remember(item) {
        isBinaryArchiveFile(item.plainName.lowercase(), item.plainMimeType.lowercase())
    }

    var forceTextFallback by remember { mutableStateOf(false) }

    if (isPdf && !forceTextFallback) {
        PdfDocumentViewer(
            pdfFile = docFile,
            showControls = showControls,
            onToggleControls = onToggleControls,
            onPdfCorruptFallback = {
                forceTextFallback = true
            }
        )
    } else if (isBinaryArchive) {
        BinaryArchiveViewer(
            item = item,
            archiveFile = docFile,
            showControls = showControls,
            onToggleControls = onToggleControls
        )
    } else {
        TextDocumentViewerAndEditor(
            item = item,
            docFile = docFile,
            isEditing = isEditing,
            showControls = showControls,
            onToggleControls = onToggleControls,
            onExitEditing = onExitEditing,
            onSave = onSaveEditedDocument
        )
    }
}

private fun isBinaryArchiveFile(lowerName: String, lowerMime: String): Boolean {
    val archiveExts = listOf(".zip", ".rar", ".7z", ".tar", ".gz", ".tgz", ".bz2", ".xz", ".apk", ".jar", ".iso", ".dmg", ".exe", ".bin", ".db", ".sqlite")
    if (archiveExts.any { lowerName.endsWith(it) }) return true
    return lowerMime.contains("zip") ||
            lowerMime.contains("compressed") ||
            lowerMime.contains("archive") ||
            lowerMime.contains("android.package-archive") ||
            lowerMime == "application/octet-stream"
}

@Composable
private fun BinaryArchiveViewer(
    item: DecryptedVaultItem,
    archiveFile: File,
    showControls: Boolean,
    onToggleControls: () -> Unit
) {
    val colors = VaultTheme.colors
    val isZip = remember(item) {
        item.plainName.lowercase().endsWith(".zip") || item.plainMimeType.lowercase().contains("zip")
    }
    var zipEntries by remember(archiveFile) { mutableStateOf<List<String>?>(null) }
    var totalEntryCount by remember(archiveFile) { mutableIntStateOf(0) }
    var isScanningZip by remember(archiveFile) { mutableStateOf(isZip) }
    var textZoom by remember(archiveFile) { mutableFloatStateOf(1f) }

    LaunchedEffect(archiveFile, isZip) {
        if (!isZip) {
            isScanningZip = false
            return@LaunchedEffect
        }
        isScanningZip = true
        val (count, preview) = withContext<Pair<Int, List<String>>>(Dispatchers.IO) {
            try {
                java.util.zip.ZipFile(archiveFile).use { zip ->
                    val list = mutableListOf<String>()
                    var total = 0
                    val entries = zip.entries()
                    while (entries.hasMoreElements()) {
                        val entry = entries.nextElement()
                        total++
                        if (list.size < 50) {
                            list.add(entry.name)
                        }
                    }
                    Pair(total, list.toList())
                }
            } catch (_: Throwable) {
                Pair(0, emptyList())
            }
        }
        totalEntryCount = count
        zipEntries = preview
        isScanningZip = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .pointerInput(archiveFile) {
                detectTransformGestures { _, _, zoom, _ ->
                    if (zoom != 1f) {
                        textZoom = (textZoom * zoom).coerceIn(0.8f, 2.5f)
                    }
                }
            }
            .pointerInput(archiveFile) {
                detectTapGestures(onTap = { onToggleControls() })
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(72.dp))
            Surface(
                shape = CircleShape,
                color = colors.primaryAccent.copy(alpha = 0.14f),
                border = androidx.compose.foundation.BorderStroke(1.dp, colors.primaryAccent.copy(alpha = 0.4f)),
                modifier = Modifier.size(84.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = "Archive File",
                        tint = colors.primaryAccent,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = item.plainName,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${item.formattedSize} • ${item.plainMimeType}",
                style = MaterialTheme.typography.labelMedium,
                color = colors.primaryGlow
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Encrypted with chunked AES-256-GCM. Use the Export button above to save a decrypted copy to device storage.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            if (isZip) {
                Spacer(modifier = Modifier.height(20.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .padding(16.dp)
                            .horizontalScroll(rememberScrollState())
                    ) {
                        if (isScanningZip) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    color = colors.primaryAccent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Reading ZIP archive index...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        } else if (totalEntryCount > 0) {
                            Text(
                                text = "ARCHIVE CONTENTS ($totalEntryCount entries)",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.primaryAccent
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            zipEntries.orEmpty().forEach { entryName ->
                                Text(
                                    text = "• $entryName",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = (12.5f * textZoom).sp,
                                        lineHeight = (18f * textZoom).sp
                                    ),
                                    color = colors.textPrimary,
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                            }
                            if (totalEntryCount > (zipEntries?.size ?: 0)) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "...and ${totalEntryCount - (zipEntries?.size ?: 0)} more entries",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted
                                )
                            }
                        } else {
                            Text(
                                text = "ZIP archive verified and decrypted (${item.formattedSize}).",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(80.dp))
        }

        if (isZip) {
            AnimatedVisibility(
                visible = showControls || textZoom != 1f,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 20.dp)
            ) {
                FloatingZoomControlsBar(
                    zoomPercent = (textZoom * 100).toInt(),
                    canZoomOut = textZoom > 0.85f,
                    canZoomIn = textZoom < 2.45f,
                    onZoomOut = { textZoom = (textZoom - 0.2f).coerceIn(0.8f, 2.5f) },
                    onReset = { textZoom = 1f },
                    onZoomIn = { textZoom = (textZoom + 0.2f).coerceIn(0.8f, 2.5f) }
                )
            }
        }
    }
}

/**
 * Native PDF Page Renderer using Android's PdfRenderer with crisp high-DPI zoom & pan
 */
@Composable
private fun PdfDocumentViewer(
    pdfFile: File,
    showControls: Boolean,
    onToggleControls: () -> Unit,
    onPdfCorruptFallback: () -> Unit = {}
) {
    var renderer by remember { mutableStateOf<PdfRenderer?>(null) }
    var pageCount by remember { mutableIntStateOf(0) }
    var currentPageIndex by remember { mutableIntStateOf(0) }
    var pageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var renderError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(pdfFile) {
        var pfd: ParcelFileDescriptor? = null
        var r: PdfRenderer? = null
        try {
            pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
            if (pfd != null) {
                r = PdfRenderer(pfd)
                renderer = r
                pageCount = r.pageCount
                currentPageIndex = 0
            } else {
                renderError = "Could not access PDF descriptor"
                isLoading = false
            }
        } catch (e: Exception) {
            renderError = "Failed to parse PDF document (${e.localizedMessage ?: "Invalid structure"})."
            isLoading = false
            onPdfCorruptFallback()
        }
        onDispose {
            try { r?.close() } catch (_: Exception) {}
            try { pfd?.close() } catch (_: Exception) {}
        }
    }

    LaunchedEffect(renderer, currentPageIndex) {
        val r = renderer ?: return@LaunchedEffect
        if (currentPageIndex in 0 until pageCount) {
            isLoading = true
            withContext(Dispatchers.IO) {
                try {
                    val page = r.openPage(currentPageIndex)
                    val maxDim = maxOf(page.width, page.height).coerceAtLeast(1)
                    // High-DPI scale for crystal-clear zoomed text without exceeding safe bitmap memory
                    val renderScale = (2400f / maxDim).coerceIn(2f, 3.5f)
                    val width = (page.width * renderScale).toInt().coerceAtLeast(1)
                    val height = (page.height * renderScale).toInt().coerceAtLeast(1)
                    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(android.graphics.Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    page.close()
                    pageBitmap = bmp
                    isLoading = false
                } catch (_: Exception) {
                    isLoading = false
                }
            }
        }
    }

    val colors = VaultTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surfaceVariant),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(color = colors.primaryAccent)
            } else if (pageBitmap != null) {
                ZoomableViewport(
                    resetKey = "${pdfFile.absolutePath}_$currentPageIndex",
                    showControls = showControls,
                    onToggleControls = onToggleControls,
                    minScale = 1f,
                    maxScale = 8f,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                ) {
                    Image(
                        bitmap = pageBitmap!!.asImageBitmap(),
                        contentDescription = "PDF Page ${currentPageIndex + 1}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = null,
                        tint = colors.rose,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = renderError ?: "Unable to render PDF document",
                        color = colors.textPrimary,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "File may be encrypted with a password or formatted as non-standard PDF.",
                        color = colors.textMuted,
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onPdfCorruptFallback,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryAccent,
                            contentColor = colors.onPrimaryAccent
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "View as Text / Hex Stream",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // PDF Page Navigation Bar
        if (pageCount > 0) {
            Surface(
                color = colors.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { if (currentPageIndex > 0) currentPageIndex-- },
                        enabled = currentPageIndex > 0
                    ) {
                        Icon(
                            imageVector = Icons.Default.NavigateBefore,
                            contentDescription = "Previous Page",
                            tint = if (currentPageIndex > 0) colors.primaryAccent else colors.textMuted
                        )
                    }

                    Text(
                        text = "Page ${currentPageIndex + 1} of $pageCount",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )

                    IconButton(
                        onClick = { if (currentPageIndex < pageCount - 1) currentPageIndex++ },
                        enabled = currentPageIndex < pageCount - 1
                    ) {
                        Icon(
                            imageVector = Icons.Default.NavigateNext,
                            contentDescription = "Next Page",
                            tint = if (currentPageIndex < pageCount - 1) colors.primaryAccent else colors.textMuted
                        )
                    }
                }
            }
        }
    }
}

/**
 * Text & Code Document Viewer & Interactive Editor with pinch-to-zoom & crisp font scaling
 */
@Composable
private fun TextDocumentViewerAndEditor(
    item: DecryptedVaultItem,
    docFile: File?,
    isEditing: Boolean,
    showControls: Boolean,
    onToggleControls: () -> Unit,
    onExitEditing: () -> Unit,
    onSave: (String, Boolean) -> Unit
) {
    val initialText = remember(docFile) {
        if (docFile != null && docFile.exists() && docFile.length() < 512 * 1024) {
            try {
                docFile.readText(StandardCharsets.UTF_8)
            } catch (_: Exception) {
                "// [Binary or Non-UTF8 Document: ${docFile.length()} bytes]"
            }
        } else {
            "// Document content (${item.formattedSize})"
        }
    }

    var editedText by remember(initialText) { mutableStateOf(initialText) }
    LaunchedEffect(initialText) {
        editedText = initialText
    }
    var textZoom by remember(docFile) { mutableFloatStateOf(1f) }
    var showSaveDialog by remember { mutableStateOf(false) }

    val colors = VaultTheme.colors
    if (!isEditing) {
        // Read-only full-screen zoomable document reader (pinch or +/- buttons scale crisp vector text)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .pointerInput(docFile) {
                    detectTransformGestures { _, _, zoom, _ ->
                        if (zoom != 1f) {
                            textZoom = (textZoom * zoom).coerceIn(0.75f, 3.5f)
                        }
                    }
                }
                .pointerInput(docFile) {
                    detectTapGestures(
                        onTap = { onToggleControls() },
                        onDoubleTap = {
                            textZoom = if (textZoom > 1.2f) 1f else 1.8f
                        }
                    )
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(modifier = Modifier.height(64.dp))
                Text(
                    text = "DOCUMENT: ${item.plainName.uppercase()}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.primaryAccent
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = initialText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = (13.5f * textZoom).sp,
                        lineHeight = (20.5f * textZoom).sp
                    ),
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(84.dp))
            }

            AnimatedVisibility(
                visible = showControls || textZoom != 1f,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 20.dp)
            ) {
                FloatingZoomControlsBar(
                    zoomPercent = (textZoom * 100).toInt(),
                    canZoomOut = textZoom > 0.78f,
                    canZoomIn = textZoom < 3.45f,
                    onZoomOut = { textZoom = (textZoom - 0.25f).coerceIn(0.75f, 3.5f) },
                    onReset = { textZoom = 1f },
                    onZoomIn = { textZoom = (textZoom + 0.25f).coerceIn(0.75f, 3.5f) }
                )
            }
        }
    } else {
        // Interactive Document Editor
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onExitEditing) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Cancel", tint = colors.textSecondary)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Document Editor", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                }

                Button(
                    onClick = { showSaveDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryAccent,
                        contentColor = colors.onPrimaryAccent
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.Save, contentDescription = null, tint = colors.onPrimaryAccent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save", color = colors.onPrimaryAccent, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Stats bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${editedText.length} characters • ${editedText.split("\\s+".toRegex()).size} words",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
                TextButton(onClick = { editedText = initialText }) {
                    Text("Revert", color = colors.rose, fontSize = 11.sp)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Editor Field
            OutlinedTextField(
                value = editedText,
                onValueChange = { editedText = it },
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primaryAccent,
                    unfocusedBorderColor = colors.outline,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary,
                    cursorColor = colors.primaryAccent,
                    focusedContainerColor = colors.surface,
                    unfocusedContainerColor = colors.surface
                ),
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                ),
                shape = RoundedCornerShape(10.dp)
            )
        }

        if (showSaveDialog) {
            AlertDialog(
                onDismissRequest = { showSaveDialog = false },
                title = { Text("Save Document Changes", fontWeight = FontWeight.Bold, color = colors.textPrimary) },
                text = { Text("Save edited text directly into the vault (AES-256-GCM encrypted)?", color = colors.textSecondary) },
                confirmButton = {
                    Button(
                        onClick = {
                            showSaveDialog = false
                            onSave(editedText, false)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryAccent,
                            contentColor = colors.onPrimaryAccent
                        )
                    ) {
                        Text("Overwrite in Vault", color = colors.onPrimaryAccent, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = {
                            showSaveDialog = false
                            onSave(editedText, true)
                        },
                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.primaryAccent)
                    ) {
                        Text("Save as Copy", color = colors.primaryAccent, fontWeight = FontWeight.Bold)
                    }
                },
                containerColor = colors.surface
            )
        }
    }
}

/* =====================================================================
 * NOTE VIEWER & NOTE EDITOR
 * ===================================================================== */
@Composable
private fun NoteViewerWithEditor(
    item: DecryptedVaultItem,
    isEditing: Boolean,
    showControls: Boolean,
    onToggleControls: () -> Unit,
    onExitEditing: () -> Unit,
    onSaveEditedNote: (newContent: String, saveAsCopy: Boolean) -> Unit
) {
    val colors = VaultTheme.colors
    val initialNote = item.plainContent ?: ""
    var editedNote by remember(initialNote) { mutableStateOf(initialNote) }
    var showSaveDialog by remember { mutableStateOf(false) }
    val clipboardManager = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    var textZoom by remember(item.entity.id) { mutableFloatStateOf(1f) }

    if (!isEditing) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .pointerInput(item.entity.id) {
                    detectTransformGestures { _, _, zoom, _ ->
                        if (zoom != 1f) {
                            textZoom = (textZoom * zoom).coerceIn(0.75f, 3.5f)
                        }
                    }
                }
                .pointerInput(item.entity.id) {
                    detectTapGestures(
                        onTap = { onToggleControls() },
                        onDoubleTap = {
                            textZoom = if (textZoom > 1.2f) 1f else 1.8f
                        }
                    )
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(modifier = Modifier.height(64.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CONFIDENTIAL NOTE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.emerald
                    )
                    TextButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(initialNote))
                            copied = true
                        }
                    ) {
                        Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, tint = colors.emerald, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (copied) "Copied!" else "Copy", color = colors.emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = initialNote,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = (16f * textZoom).sp,
                        lineHeight = (24f * textZoom).sp
                    ),
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(84.dp))
            }

            AnimatedVisibility(
                visible = showControls || textZoom != 1f,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 20.dp)
            ) {
                FloatingZoomControlsBar(
                    zoomPercent = (textZoom * 100).toInt(),
                    canZoomOut = textZoom > 0.78f,
                    canZoomIn = textZoom < 3.45f,
                    onZoomOut = { textZoom = (textZoom - 0.25f).coerceIn(0.75f, 3.5f) },
                    onReset = { textZoom = 1f },
                    onZoomIn = { textZoom = (textZoom + 0.25f).coerceIn(0.75f, 3.5f) }
                )
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onExitEditing) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Cancel", tint = colors.textSecondary)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Edit Note", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                }

                Button(
                    onClick = { showSaveDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.emerald,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.Save, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = editedNote,
                onValueChange = { editedNote = it },
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.emerald,
                    unfocusedBorderColor = colors.outline,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary,
                    cursorColor = colors.emerald,
                    focusedContainerColor = colors.surface,
                    unfocusedContainerColor = colors.surface
                ),
                shape = RoundedCornerShape(10.dp)
            )
        }

        if (showSaveDialog) {
            AlertDialog(
                onDismissRequest = { showSaveDialog = false },
                title = { Text("Save Encrypted Note", fontWeight = FontWeight.Bold, color = colors.textPrimary) },
                text = { Text("Save changes directly to this note or create a copy in the vault?", color = colors.textSecondary) },
                confirmButton = {
                    Button(
                        onClick = {
                            showSaveDialog = false
                            onSaveEditedNote(editedNote, false)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.emerald,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Overwrite in Vault", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = {
                            showSaveDialog = false
                            onSaveEditedNote(editedNote, true)
                        },
                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.emerald)
                    ) {
                        Text("Save as Copy", color = colors.emerald, fontWeight = FontWeight.Bold)
                    }
                },
                containerColor = colors.surface
            )
        }
    }
}

private fun formatDuration(millis: Int): String {
    val totalSeconds = (millis / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(java.util.Locale.US, "%02d:%02d", minutes, seconds)
}
