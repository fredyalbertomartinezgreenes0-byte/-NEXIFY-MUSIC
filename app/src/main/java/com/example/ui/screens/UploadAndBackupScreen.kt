package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.preferences.PlayerSettings
import com.example.ui.NexifyUiState
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.StatusBannerCard
import com.example.ui.components.formatBytes
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonSuccess
import com.example.ui.theme.NexifyBlack
import com.example.ui.theme.NexifySurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UploadAndBackupScreen(
  uiState: NexifyUiState,
  onBack: () -> Unit,
  onImportSongs: (List<Uri>) -> Unit,
  onImportVideos: (List<Uri>) -> Unit,
  onImportZip: (Uri) -> Unit,
  onExportBackup: (Uri) -> Unit,
  onRestoreBackup: (Uri) -> Unit,
  onChangeTrackLimit: (Int) -> Unit,
  onDismissBanner: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val audioPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
      if (uris.isNotEmpty()) {
        onImportSongs(uris)
      }
    }

  // Zero-permission Android Photo Picker for gallery MP4 & video clips
  val galleryVideoPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickMultipleVisualMedia(16)
    ) { uris ->
      if (uris.isNotEmpty()) {
        onImportVideos(uris)
      }
    }

  // SAF document picker for MP4 / MKV / WEBM / MOV / 3GP files in Downloads or Files
  val fileVideoPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
      if (uris.isNotEmpty()) {
        onImportVideos(uris)
      }
    }

  val zipPickerLauncher =
    rememberLauncherForActivityResult(contract = ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        onImportZip(uri)
      }
    }

  val restoreBackupLauncher =
    rememberLauncherForActivityResult(contract = ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        onRestoreBackup(uri)
      }
    }

  val exportBackupLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
      if (uri != null) {
        onExportBackup(uri)
      }
    }

  val isBusy = uiState.importProgress.isActive
  val scrollState = rememberScrollState()

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
      modifier =
        Modifier.widthIn(max = 860.dp)
          .fillMaxSize()
          .verticalScroll(scrollState)
          .padding(horizontal = 18.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Top Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("upload_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.nav_back),
            tint = NeonCyan,
          )
        }
        Spacer(Modifier.width(8.dp))
        Column {
          Text(
            text = stringResource(R.string.menu_upload_title),
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
          )
          Text(
            text = "Música, Videos MP4 y Copias ZIP permanentes",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )
        }
      }

      StatusBannerCard(banner = uiState.statusBanner, onDismiss = onDismissBanner)

      // Live Import/Export Progress Card
      AnimatedVisibility(
        visible = uiState.importProgress.isActive || uiState.importProgress.totalCount > 0
      ) {
        val progress = uiState.importProgress
        NeonGlassCard(
          modifier = Modifier.fillMaxWidth(),
          borderColors = listOf(NeonCyan, NeonPurple),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = progress.modeLabel.ifBlank { "Procesando" },
                style = MaterialTheme.typography.titleMedium,
                color = NeonCyan,
              )
              if (progress.totalCount > 0) {
                Text(
                  text = "${progress.processedCount}/${progress.totalCount}",
                  style = MaterialTheme.typography.labelLarge,
                  color = TextPrimary,
                )
              }
            }
            if (progress.currentFileName.isNotBlank() && progress.isActive) {
              Text(
                text = progress.currentFileName,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            if (progress.isActive && progress.totalCount == 0) {
              LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = NeonCyan,
                trackColor = NexifySurfaceElevated,
              )
            } else {
              LinearProgressIndicator(
                progress = { progress.fraction },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = NeonCyan,
                trackColor = NexifySurfaceElevated,
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              Text(
                text = "Guardados: ${progress.importedCount}",
                style = MaterialTheme.typography.labelSmall,
                color = NeonSuccess,
              )
              if (progress.duplicateCount > 0) {
                Text(
                  text = "Duplicados omitidos: ${progress.duplicateCount}",
                  style = MaterialTheme.typography.labelSmall,
                  color = NeonCyan,
                )
              }
            }
          }
        }
      }

      // Upload Audio & ZIP Card
      NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Text(
            text = "Importar Música y Archivos ZIP",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
          )
          Text(
            text =
              "Las canciones se copian completas al almacenamiento privado de NEXIFY MUSIC sin duplicar archivos repetidos.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )

          Button(
            onClick = {
              audioPickerLauncher.launch(
                arrayOf(
                  "audio/mpeg",
                  "audio/mp3",
                  "audio/wav",
                  "audio/x-wav",
                  "audio/ogg",
                  "application/ogg",
                  "audio/mp4",
                  "audio/x-m4a",
                  "audio/aac",
                  "audio/*",
                )
              )
            },
            enabled = !isBusy,
            modifier =
              Modifier.fillMaxWidth().height(64.dp).testTag("upload_individual_songs_button"),
            shape = RoundedCornerShape(16.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = NeonCyan,
                contentColor = NexifyBlack,
              ),
          ) {
            Icon(
              imageVector = Icons.Filled.AudioFile,
              contentDescription = null,
              modifier = Modifier.size(26.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.Start) {
              Text(
                text = "Subir Canciones Individuales",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "MP3, WAV, OGG, M4A, AAC",
                style = MaterialTheme.typography.labelSmall,
                color = NexifyBlack.copy(alpha = 0.8f),
              )
            }
          }

          Button(
            onClick = {
              zipPickerLauncher.launch(
                arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")
              )
            },
            enabled = !isBusy,
            modifier = Modifier.fillMaxWidth().height(64.dp).testTag("upload_zip_button"),
            shape = RoundedCornerShape(16.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = NeonBlue,
                contentColor = TextPrimary,
              ),
          ) {
            Icon(
              imageVector = Icons.Filled.FolderZip,
              contentDescription = null,
              modifier = Modifier.size(26.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.Start) {
              Text(
                text = "Subir Archivo ZIP",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Extrae canciones y videos MP4 automáticamente",
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary.copy(alpha = 0.85f),
              )
            }
          }
        }
      }

      // Upload Videos MP4 & More Card
      NeonGlassCard(
        modifier = Modifier.fillMaxWidth(),
        borderColors = listOf(NeonPurple, NeonCyan),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Text(
            text = "Subir Videos MP4 y Más",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
          )
          Text(
            text =
              "Guarda videos MP4, MKV, WEBM, MOV o 3GP desde tu galería o descargas. Se reproducen con video en pantalla o solo audio en segundo plano.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )

          Button(
            onClick = {
              galleryVideoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
              )
            },
            enabled = !isBusy,
            modifier =
              Modifier.fillMaxWidth().height(64.dp).testTag("upload_gallery_videos_button"),
            shape = RoundedCornerShape(16.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = NeonPurple,
                contentColor = TextPrimary,
              ),
          ) {
            Icon(
              imageVector = Icons.Filled.VideoLibrary,
              contentDescription = null,
              modifier = Modifier.size(26.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.Start) {
              Text(
                text = "Subir Videos de Galería",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Selector rápido de galería • MP4 y clips",
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary.copy(alpha = 0.85f),
              )
            }
          }

          OutlinedButton(
            onClick = {
              fileVideoPickerLauncher.launch(
                arrayOf(
                  "video/mp4",
                  "video/x-m4v",
                  "video/x-matroska",
                  "video/webm",
                  "video/quicktime",
                  "video/3gpp",
                  "video/*",
                )
              )
            },
            enabled = !isBusy,
            border = BorderStroke(1.5.dp, Brush.horizontalGradient(listOf(NeonPurple, NeonCyan))),
            shape = RoundedCornerShape(16.dp),
            modifier =
              Modifier.fillMaxWidth().height(60.dp).testTag("upload_file_videos_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Movie,
              contentDescription = null,
              tint = NeonCyan,
              modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.Start) {
              Text(
                text = "Subir Videos desde Archivos",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
              )
              Text(
                text = "MP4, MKV, WEBM, MOV, 3GP",
                style = MaterialTheme.typography.labelSmall,
                color = NeonCyan,
              )
            }
          }
        }
      }

      // Storage Telemetry & Expandable Capacity Card
      NeonGlassCard(
        modifier = Modifier.fillMaxWidth(),
        borderColors = listOf(NeonBlue.copy(alpha = 0.55f), NeonPurple.copy(alpha = 0.55f)),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.SdStorage,
              contentDescription = null,
              tint = NeonCyan,
              modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
              text = "Espacio y Capacidad de Biblioteca",
              style = MaterialTheme.typography.titleLarge,
              color = TextPrimary,
            )
          }

          val limitText =
            if (uiState.maxTrackLimit == PlayerSettings.UNLIMITED_TRACKS) "Ilimitado"
            else "${uiState.maxTrackLimit} archivos"
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            StorageMetricBox(
              label = "Ocupado",
              value = formatBytes(uiState.totalStorageBytes),
              modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(10.dp))
            StorageMetricBox(
              label = "Libre en dispositivo",
              value = formatBytes(uiState.availableDeviceBytes),
              modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(10.dp))
            StorageMetricBox(
              label = "Archivos",
              value =
                if (uiState.maxTrackLimit == PlayerSettings.UNLIMITED_TRACKS)
                  "${uiState.totalTracksCount}"
                else "${uiState.totalTracksCount}/${uiState.maxTrackLimit}",
              modifier = Modifier.weight(1f),
            )
          }

          Text(
            text = "Capacidad máxima configurada: $limitText (inicial: 16, ampliable)",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            val options =
              listOf(
                16 to "16 (Inicial)",
                32 to "32",
                64 to "64",
                128 to "128",
                PlayerSettings.UNLIMITED_TRACKS to "Ilimitado",
              )
            options.forEach { (limit, label) ->
              val selected = uiState.maxTrackLimit == limit
              FilterChip(
                selected = selected,
                onClick = { onChangeTrackLimit(limit) },
                label = { Text(label) },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = NeonPurple.copy(alpha = 0.28f),
                    selectedLabelColor = NeonCyan,
                    labelColor = TextSecondary,
                  ),
                border =
                  FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = NeonBlue.copy(alpha = 0.4f),
                    selectedBorderColor = NeonCyan,
                  ),
                modifier = Modifier.minimumInteractiveComponentSize(),
              )
            }
          }
        }
      }

      // Backup & Restore ZIP Card
      NeonGlassCard(
        modifier = Modifier.fillMaxWidth(),
        borderColors = listOf(NeonPurple.copy(alpha = 0.65f), NeonCyan.copy(alpha = 0.45f)),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.Shield,
              contentDescription = null,
              tint = NeonPurple,
              modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
              text = "Copias de Seguridad (.ZIP)",
              style = MaterialTheme.typography.titleLarge,
              color = TextPrimary,
            )
          }
          Text(
            text =
              "Exporta todas tus canciones, videos MP4 y favoritos en un único archivo ZIP, o restaura una copia sin borrar lo que ya tienes.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            OutlinedButton(
              onClick = {
                val filename = "nexify_backup_${System.currentTimeMillis() / 1000}.zip"
                exportBackupLauncher.launch(filename)
              },
              enabled = !isBusy && uiState.totalTracksCount > 0,
              border = BorderStroke(1.5.dp, Brush.horizontalGradient(listOf(NeonCyan, NeonBlue))),
              shape = RoundedCornerShape(16.dp),
              modifier =
                Modifier.weight(1f).height(58.dp).testTag("export_backup_button"),
            ) {
              Icon(Icons.Filled.Backup, contentDescription = null, tint = NeonCyan)
              Spacer(Modifier.width(8.dp))
              Text(
                text = "Exportar ZIP",
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }

            OutlinedButton(
              onClick = {
                restoreBackupLauncher.launch(
                  arrayOf(
                    "application/zip",
                    "application/x-zip-compressed",
                    "application/octet-stream",
                  )
                )
              },
              enabled = !isBusy,
              border = BorderStroke(1.5.dp, Brush.horizontalGradient(listOf(NeonPurple, NeonCyan))),
              shape = RoundedCornerShape(16.dp),
              modifier =
                Modifier.weight(1f).height(58.dp).testTag("restore_backup_button"),
            ) {
              Icon(Icons.Filled.Restore, contentDescription = null, tint = NeonPurple)
              Spacer(Modifier.width(8.dp))
              Text(
                text = "Restaurar ZIP",
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      Spacer(Modifier.height(16.dp))
    }
  }
}

@Composable
private fun StorageMetricBox(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(14.dp))
        .background(NexifySurfaceElevated.copy(alpha = 0.75f))
        .padding(horizontal = 10.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = TextSecondary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.titleMedium,
      color = NeonCyan,
      fontWeight = FontWeight.Bold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
