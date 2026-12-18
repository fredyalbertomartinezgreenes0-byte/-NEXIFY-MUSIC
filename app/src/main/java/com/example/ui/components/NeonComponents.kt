package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.TrackEntity
import com.example.ui.BannerSeverity
import com.example.ui.StatusBanner
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonError
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonSuccess
import com.example.ui.theme.NeonWarning
import com.example.ui.theme.NexifyBlack
import com.example.ui.theme.NexifyObsidian
import com.example.ui.theme.NexifySurface
import com.example.ui.theme.NexifySurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NexifyAmbientBackground(
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val infinite = rememberInfiniteTransition(label = "ambient_glow")
  val drift by
    infinite.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 9000, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "glow_drift",
    )

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(NexifyBlack)
        .drawBehind {
          val w = size.width
          val h = size.height
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(NeonBlue.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(w * (0.15f + 0.1f * drift), h * 0.12f),
                radius = w * 0.72f,
              ),
            center = Offset(w * (0.15f + 0.1f * drift), h * 0.12f),
            radius = w * 0.72f,
          )
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(NeonPurple.copy(alpha = 0.20f), Color.Transparent),
                center = Offset(w * (0.85f - 0.1f * drift), h * 0.82f),
                radius = w * 0.75f,
              ),
            center = Offset(w * (0.85f - 0.1f * drift), h * 0.82f),
            radius = w * 0.75f,
          )
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(NeonCyan.copy(alpha = 0.10f), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.48f),
                radius = w * 0.6f,
              ),
            center = Offset(w * 0.5f, h * 0.48f),
            radius = w * 0.6f,
          )
        }
  ) {
    content()
  }
}

@Composable
fun NeonGlassCard(
  modifier: Modifier = Modifier,
  borderColors: List<Color> = listOf(NeonCyan.copy(alpha = 0.55f), NeonPurple.copy(alpha = 0.45f)),
  containerColor: Color = NexifySurface.copy(alpha = 0.88f),
  cornerRadius: Dp = 20.dp,
  content: @Composable ColumnScope.() -> Unit,
) {
  Surface(
    modifier =
      modifier.border(
        width = 1.dp,
        brush = Brush.linearGradient(colors = borderColors),
        shape = RoundedCornerShape(cornerRadius),
      ),
    shape = RoundedCornerShape(cornerRadius),
    color = containerColor,
    tonalElevation = 4.dp,
  ) {
    Column(content = content)
  }
}

@Composable
fun NeonAlbumArt(
  coverArtPath: String?,
  isPlaying: Boolean,
  size: Dp,
  modifier: Modifier = Modifier,
  circular: Boolean = false,
) {
  val infinite = rememberInfiniteTransition(label = "art_pulse")
  val pulse by
    infinite.animateFloat(
      initialValue = 0.96f,
      targetValue = 1.03f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "pulse",
    )
  val rotation by
    infinite.animateFloat(
      initialValue = 0f,
      targetValue = 360f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 14000, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "disc_rotation",
    )

  val shape = if (circular) CircleShape else RoundedCornerShape(16.dp)
  val artFile = coverArtPath?.let { File(it) }?.takeIf { it.exists() }

  Box(
    modifier =
      modifier
        .size(size)
        .graphicsLayer {
          if (isPlaying) {
            scaleX = pulse
            scaleY = pulse
            if (circular) rotationZ = rotation
          }
        }
        .clip(shape)
        .background(
          Brush.linearGradient(
            colors = listOf(NexifySurfaceElevated, Color(0xFF171133), NexifyObsidian)
          )
        )
        .border(
          width = 1.5.dp,
          brush = Brush.linearGradient(colors = listOf(NeonCyan, NeonBlue, NeonPurple)),
          shape = shape,
        ),
    contentAlignment = Alignment.Center,
  ) {
    if (artFile != null) {
      AsyncImage(
        model = artFile,
        contentDescription = "Portada de la canción",
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Crop,
      )
    } else {
      Icon(
        imageVector = Icons.Filled.Headphones,
        contentDescription = "Portada musical predeterminada",
        tint = NeonCyan,
        modifier = Modifier.size(size * 0.48f),
      )
    }
  }
}

@Composable
fun NeonEqualizerBars(
  isPlaying: Boolean,
  modifier: Modifier = Modifier,
  barCount: Int = 5,
) {
  val infinite = rememberInfiniteTransition(label = "eq")
  val phase by
    infinite.animateFloat(
      initialValue = 0f,
      targetValue = (Math.PI * 2).toFloat(),
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1100, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "eq_phase",
    )

  Canvas(modifier = modifier) {
    val gap = 3.dp.toPx()
    val totalGap = gap * (barCount - 1)
    val barWidth = ((size.width - totalGap) / barCount).coerceAtLeast(2.dp.toPx())
    for (i in 0 until barCount) {
      val ratio =
        if (isPlaying) {
          val wave = kotlin.math.sin(phase + i * 1.15f) * 0.5f + 0.5f
          0.25f + wave * 0.75f
        } else {
          0.22f + (i % 3) * 0.1f
        }
      val barHeight = size.height * ratio
      val x = i * (barWidth + gap)
      val y = size.height - barHeight
      val color =
        when (i % 3) {
          0 -> NeonCyan
          1 -> NeonBlue
          else -> NeonPurple
        }
      drawRoundRect(
        color = color,
        topLeft = Offset(x, y),
        size = Size(barWidth, barHeight),
        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
      )
    }
  }
}

@Composable
fun StatusBannerCard(
  banner: StatusBanner?,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  AnimatedVisibility(
    visible = banner != null,
    enter = fadeIn() + slideInVertically { -it / 2 },
    exit = fadeOut() + slideOutVertically { -it / 2 },
    modifier = modifier,
  ) {
    if (banner != null) {
      val accent =
        when (banner.severity) {
          BannerSeverity.SUCCESS -> NeonSuccess
          BannerSeverity.INFO -> NeonCyan
          BannerSeverity.WARNING -> NeonWarning
          BannerSeverity.ERROR -> NeonError
        }
      val icon =
        when (banner.severity) {
          BannerSeverity.SUCCESS -> Icons.Filled.CheckCircle
          BannerSeverity.INFO -> Icons.Filled.Info
          BannerSeverity.WARNING -> Icons.Filled.Warning
          BannerSeverity.ERROR -> Icons.Filled.Error
        }

      Surface(
        modifier =
          Modifier.fillMaxWidth()
            .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        color = NexifySurfaceElevated.copy(alpha = 0.96f),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = banner.title,
            tint = accent,
            modifier = Modifier.size(24.dp),
          )
          Spacer(Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = banner.title,
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = banner.message,
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("dismiss_banner_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Cerrar aviso",
              tint = TextSecondary,
            )
          }
        }
      }
    }
  }
}

@Composable
fun DeleteConfirmationDialog(
  track: TrackEntity?,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  if (track == null) return
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = NexifySurfaceElevated,
    titleContentColor = TextPrimary,
    textContentColor = TextSecondary,
    icon = {
      Icon(
        imageVector = Icons.Filled.DeleteForever,
        contentDescription = null,
        tint = NeonError,
        modifier = Modifier.size(34.dp),
      )
    },
    title = {
      Text(
        text = stringResource(R.string.confirm_delete_title),
        style = MaterialTheme.typography.headlineSmall,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "\"${track.title}\" (${track.originalFileName})",
          style = MaterialTheme.typography.titleMedium,
          color = NeonCyan,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = stringResource(R.string.confirm_delete_message),
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )
      }
    },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors = ButtonDefaults.buttonColors(containerColor = NeonError, contentColor = TextPrimary),
        modifier = Modifier.minimumInteractiveComponentSize().testTag("confirm_delete_button"),
      ) {
        Text(stringResource(R.string.action_delete))
      }
    },
    dismissButton = {
      OutlinedButton(
        onClick = onDismiss,
        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
        modifier = Modifier.minimumInteractiveComponentSize().testTag("cancel_delete_button"),
      ) {
        Text(stringResource(R.string.action_cancel), color = TextPrimary)
      }
    },
  )
}

fun formatDuration(durationMs: Long): String {
  if (durationMs <= 0L) return "0:00"
  val totalSeconds = durationMs / 1000L
  val hours = totalSeconds / 3600L
  val minutes = (totalSeconds % 3600L) / 60L
  val seconds = totalSeconds % 60L
  return if (hours > 0) {
    String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
  } else {
    String.format(Locale.US, "%d:%02d", minutes, seconds)
  }
}

fun formatBytes(bytes: Long): String {
  if (bytes <= 0L) return "0 MB"
  val kb = bytes / 1024.0
  val mb = kb / 1024.0
  val gb = mb / 1024.0
  return when {
    gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
    mb >= 1.0 -> String.format(Locale.US, "%.2f MB", mb)
    else -> String.format(Locale.US, "%.0f KB", kb)
  }
}

fun formatImportDate(timestampMillis: Long): String {
  val formatter = SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("es-ES"))
  return formatter.format(Date(timestampMillis))
}
