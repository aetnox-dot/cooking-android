package com.aetnox.cooking.ui.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import com.aetnox.cooking.ui.theme.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.aetnox.cooking.ui.theme.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import kotlinx.coroutines.delay

object MediaViewerUtils {

    fun isVideoUri(uriStr: String, context: Context): Boolean {
        if (uriStr.isBlank()) return false
        val lower = uriStr.lowercase()
        if (lower.endsWith(".mp4") || lower.endsWith(".mkv") || lower.endsWith(".mov") ||
            lower.endsWith(".3gp") || lower.endsWith(".webm") || lower.endsWith(".avi")
        ) {
            return true
        }
        return try {
            val type = context.contentResolver.getType(Uri.parse(uriStr))
            type?.startsWith("video") == true
        } catch (e: Exception) {
            false
        }
    }

    fun openMediaInSystemApp(context: Context, uriStr: String) {
        try {
            val uri = Uri.parse(uriStr)
            val isVideo = isVideoUri(uriStr, context)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, if (isVideo) "video/*" else "image/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val title = if (isVideo) AppLocaleManager.tr("Воспроизвести видео", "Play video") else AppLocaleManager.tr("Просмотр фото", "View photo")
            context.startActivity(Intent.createChooser(intent, title))
        } catch (e: Exception) {
            // handle error
        }
    }

    fun saveUriToInternalStorage(context: Context, uri: Uri): String {
        val uriStr = uri.toString()
        if (uriStr.isBlank() || uriStr.startsWith("/") || uriStr.startsWith("file://")) {
            return uriStr
        }
        return try {
            val storageDir = java.io.File(context.filesDir, "recipe_media").apply {
                if (!exists()) mkdirs()
            }
            val isVideo = isVideoUri(uriStr, context)
            val ext = if (isVideo) ".mp4" else ".jpg"
            val destFile = java.io.File(storageDir, "media_${System.currentTimeMillis()}_${(1000..9999).random()}$ext")

            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                destFile.outputStream().use { outputStream ->
                    inputStream.copyTo(outputStream)
                }
            }
            destFile.absolutePath
        } catch (e: Exception) {
            uriStr
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun FullscreenMediaDialog(
    uriStr: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isVideo = MediaViewerUtils.isVideoUri(uriStr, context)
    var savedPositionMs by rememberSaveable(uriStr) { mutableLongStateOf(0L) }
    var savedPlayWhenReady by rememberSaveable(uriStr) { mutableStateOf(true) }

    val exoPlayer = remember(uriStr, isVideo) {
        if (isVideo) {
            ExoPlayer.Builder(context).build().apply {
                val mediaItem = MediaItem.fromUri(Uri.parse(uriStr))
                setMediaItem(mediaItem)
                if (savedPositionMs > 0L) {
                    seekTo(savedPositionMs)
                }
                playWhenReady = savedPlayWhenReady
                prepare()
            }
        } else {
            null
        }
    }

    if (exoPlayer != null) {
        LaunchedEffect(exoPlayer) {
            while (true) {
                delay(1000L)
                savedPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            }
        }

        LifecycleStartEffect(exoPlayer) {
            if (savedPlayWhenReady && !exoPlayer.isPlaying) {
                exoPlayer.playWhenReady = true
            }
            onStopOrDispose {
                savedPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                savedPlayWhenReady = exoPlayer.playWhenReady
                exoPlayer.pause()
            }
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = if (exoPlayer != null) {
            object : Player.Listener {
                override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                    savedPlayWhenReady = playWhenReady
                }

                override fun onPositionDiscontinuity(
                    oldPosition: Player.PositionInfo,
                    newPosition: Player.PositionInfo,
                    reason: Int
                ) {
                    savedPositionMs = newPosition.positionMs.coerceAtLeast(0L)
                }
            }.also { exoPlayer.addListener(it) }
        } else {
            null
        }
        onDispose {
            if (exoPlayer != null) {
                savedPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                savedPlayWhenReady = exoPlayer.playWhenReady
                if (listener != null) {
                    exoPlayer.removeListener(listener)
                }
                exoPlayer.release()
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            if (isVideo && exoPlayer != null) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = true
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                AsyncImage(
                    model = uriStr,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .background(Color.Black.copy(alpha = 0.6f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = AppLocaleManager.tr("Закрыть", "Close"),
                    tint = Color.White
                )
            }
        }
    }
}
