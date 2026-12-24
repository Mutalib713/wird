package com.mosman.wird.ui

import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mosman.wird.audio.AudioQuality
import com.mosman.wird.audio.RecitationModel
import com.mosman.wird.data.WirdStore
import com.mosman.wird.mushaf.MushafProgress
import com.mosman.wird.domain.Mushaf
import com.mosman.wird.domain.Surah
import com.mosman.wird.domain.label
import com.mosman.wird.ui.theme.clayCard
import com.mosman.wird.ui.theme.clayPill

/*
 * Settings > Audio: streaming, sound quality, and the reciter (Audio Manager).
 */

@Composable
internal fun AudioSettings(
    model: RecitationModel?,
    fetchingModel: Pair<Long, Long>?,
    downloadedModels: List<RecitationModel>,
    cachedPages: Pair<Int, Long>,
    downloading: Pair<Int, Int>?,
    onDownloadAll: () -> Unit,
    audioQuality: AudioQuality,
    downloadAmount: String,
    selectedReciter: String,
    store: WirdStore,
    isDark: Boolean,
    liveMushafProgress: MushafProgress?,
    onOpenDialog: (SettingsDialog) -> Unit,
    onBack: () -> Unit,
    onOpenScreen: (SettingsSubScreen) -> Unit,
) {
    val context = LocalContext.current
    var streamingAudio by remember { mutableStateOf(store.streamingAudio) }
    val liveModelProgress by com.mosman.wird.mushaf.MushafDownloadService.modelProgress.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        SettingsSubTopBar(
            title = "Audio & Downloads",
            onBack = { onBack() },
            isDark = isDark,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            ClaySection(title = "Download Options") {
                ClaySettingRow(
                    title = "Streaming",
                    subtitle = "Stream audio instead of downloading",
                    trailing = {
                        ClaySwitch(
                            checked = streamingAudio,
                            onCheckedChange = {
                                streamingAudio = it
                                store.streamingAudio = it
                            },
                        )
                    },
                )

                ClaySettingRow(
                    title = "Download amount",
                    subtitle = "$downloadAmount · Preferred download portion",
                    onClick = { onOpenDialog(SettingsDialog.DOWNLOAD_AMOUNT) },
                )

                ClaySettingRow(
                    title = "Audio quality",
                    subtitle = "${audioQuality.label} · Abu Bakr al-Shatri",
                    onClick = { onOpenDialog(SettingsDialog.AUDIO_QUALITY) },
                )

                // Audio Manager: reciter voice downloads
                ClaySettingRow(
                    title = "Audio Manager",
                    subtitle = "$selectedReciter · Download voices & reciters",
                    onClick = { onOpenScreen(SettingsSubScreen.AUDIO_MANAGER) },
                )

                // Recitation checker model (separate AI speech listener setting)
                val modelStatusLabel = when {
                    fetchingModel != null -> {
                        val (done, total) = fetchingModel
                        if (total > 0) "Downloading, ${done * 100 / total}%" else "Downloading…"
                    }
                    model != null -> "${model.label} in use"
                    downloadedModels.isNotEmpty() -> "${downloadedModels.first().label} ready"
                    else -> "Whisper AI · On-device listener"
                }
                ClaySettingRow(
                    title = "Recitation checker model",
                    subtitle = "$modelStatusLabel · Speech recognition AI",
                    onClick = { onOpenDialog(SettingsDialog.RECITATION_CHECKER_MODEL) },
                )

                // Mushaf pages
                val (pages, bytes) = cachedPages
                val whole = Mushaf.PAGES
                val live = liveMushafProgress
                val liveModel = liveModelProgress
                val pagesSubtitle = if (downloading != null || live != null) {
                    val done = live?.done ?: downloading?.first ?: 0
                    val total = live?.total ?: downloading?.second ?: whole
                    val mbDone = String.format(java.util.Locale.US, "%.1f", (live?.bytesDownloaded ?: 0L).toFloat() / (1024 * 1024))
                    val mbTotal = String.format(java.util.Locale.US, "%.1f", (live?.totalBytes ?: com.mosman.wird.mushaf.MushafDownloadService.ESTIMATED_TOTAL_BYTES).toFloat() / (1024 * 1024))
                    "Downloading $done of $total pages · $mbDone / $mbTotal MB"
                } else if (liveModel != null) {
                    "Recitation checker is downloading · wait for it to finish"
                } else if (pages >= whole) {
                    "All 604 pages saved · they open without data (${megabytes(bytes)})"
                } else {
                    "$pages of $whole pages · ${megabytes(bytes)}"
                }
                ClaySettingRow(
                    title = "Mushaf pages",
                    subtitle = pagesSubtitle,
                    onClick = {
                        if (downloading != null || live != null) {
                            com.mosman.wird.mushaf.MushafDownloadService.stop(context)
                        } else if (liveModel != null) {
                            android.widget.Toast.makeText(context, "Recitation checker is currently downloading. Please wait for it to finish.", android.widget.Toast.LENGTH_SHORT).show()
                        } else if (pages < whole) {
                            onDownloadAll()
                        }
                    },
                    showDivider = false,
                )
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
internal fun AudioManager(
    downloadAmount: String,
    selectedReciter: String,
    store: WirdStore,
    isDark: Boolean,
    onOpenDialog: (SettingsDialog) -> Unit,
    onBack: () -> Unit,
    onDownloadAmountChange: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clayCard(
                        shape = CircleShape,
                        backgroundColor = if (isDark) Color(0xFF16251E) else Color.White,
                        highlightColor = Color.White.copy(alpha = if (isDark) 0.15f else 0.95f),
                        shadowColor = if (isDark) Color.Black.copy(alpha = 0.5f) else Color(0xFF8C7D6B).copy(alpha = 0.22f),
                        elevation = 3.dp,
                    )
                    .clickable { onBack() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to settings",
                    tint = if (isDark) Color(0xFF93DB7A) else Color(0xFF1E3F32),
                    modifier = Modifier.size(20.dp),
                )
            }

            Spacer(Modifier.width(14.dp))

            Column {
                Text(
                    text = "Audio Manager",
                    color = if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Reciter voices & offline audio",
                    color = if (isDark) Color(0xFF8FA597) else Color(0xFF4B5551),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        // Content list
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(top = 4.dp, bottom = 40.dp),
        ) {
            // Card 0: Download Amount Selector Card
            item {
                ClaySection(title = "Download Amount") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("Page", "Surah", "Juz").forEach { amt ->
                            val isSelected = downloadAmount == amt
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clayPill(
                                        backgroundColor = if (isSelected) Color(0xFF2D6B52) else (if (isDark) Color(0xFF1B2E24) else Color(0xFFEDE8DD)),
                                        elevation = if (isSelected) 3.dp else 1.dp,
                                    )
                                    .clickable {
                                        onDownloadAmountChange(amt)
                                        store.downloadAmount = amt
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = amt,
                                    color = if (isSelected) Color.White else (if (isDark) Color(0xFF8FA597) else Color(0xFF6A7C73)),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            // Card 1: Active Reciter Card
            item {
                ClaySection(title = "Selected Reciter") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = selectedReciter,
                                color = if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "Murattal · Hafs an Asim",
                                color = if (isDark) Color(0xFF8FA597) else Color(0xFF6A7C73),
                                fontSize = 12.sp,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clayPill(
                                    backgroundColor = Color(0xFF2D6B52),
                                    elevation = 3.dp,
                                )
                                .clickable { onOpenDialog(SettingsDialog.RECITER_PICKER) }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "CHANGE",
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                            )
                        }
                    }
                }
            }

            // ⚠ "Download all 114" and a GET button for each sūrah stood here. They only
            // changed their own labels: nothing was ever downloaded, and six sūrahs
            // said READY on every phone.
            item {
                ClaySection(title = "Offline audio") {
                    Text(
                        text = "Verses you play are saved on this phone, so they play again without " +
                            "internet. Each voice keeps about 50 MB, and the oldest go first. " +
                            "Nothing new is saved while Streaming is on.",
                        color = if (isDark) Color(0xFF8FA597) else Color(0xFF6A7C73),
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        modifier = Modifier.padding(vertical = 10.dp),
                    )
                }
            }
        }
    }
}
