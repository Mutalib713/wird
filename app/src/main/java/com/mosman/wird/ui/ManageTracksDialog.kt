package com.mosman.wird.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mosman.wird.domain.ReadingTrack
import com.mosman.wird.ui.theme.LocalWirdColors
import com.mosman.wird.ui.theme.clayCard
import com.mosman.wird.ui.theme.clayPill

/*
 * The list of reading tracks in Settings: edit, add, delete.
 */

/**
 * Dialog for managing recitation tracks (Option C).
 */
@Composable
fun ManageTracksDialog(
    tracks: List<ReadingTrack>,
    onEditTrack: (ReadingTrack) -> Unit,
    onAddNewTrack: () -> Unit,
    onDeleteTrack: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalWirdColors.current
    val isDark = colors.isDark
    var trackPendingDelete by remember { mutableStateOf<ReadingTrack?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(onClick = onDismiss)
                .padding(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clayCard(
                        shape = RoundedCornerShape(26.dp),
                        backgroundColor = if (isDark) Color(0xFF14221B) else Color.White,
                        highlightColor = Color.White.copy(alpha = if (isDark) 0.1f else 0.95f),
                        shadowColor = Color.Black.copy(alpha = 0.35f),
                        elevation = 16.dp,
                    )
                    .clickable(enabled = false) {}
                    .padding(22.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 560.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = "Recitation Tracks",
                                color = if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Manage your parallel recitation journeys",
                                color = if (isDark) Color(0xFF8ED676) else Color(0xFF245847),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close",
                                tint = if (isDark) Color(0xFF8FA597) else Color(0xFF4B5551),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    Text(
                        text = "Tracks let you maintain parallel reading disciplines (e.g. daily Tilāwah, memorization, and revision).",
                        color = if (isDark) Color(0xFF9CAFA4) else Color(0xFF6A7C73),
                        fontSize = 12.sp,
                        lineHeight = 16.5.sp,
                    )

                    // Track Cards
                    if (tracks.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clayCard(
                                    shape = RoundedCornerShape(16.dp),
                                    backgroundColor = if (isDark) Color(0xFF13201A) else Color(0xFFF3EFE6),
                                    elevation = 1.dp,
                                )
                                .padding(16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "No tracks configured yet. Add your first track below.",
                                color = if (isDark) Color(0xFF8FA597) else Color(0xFF4B5551),
                                fontSize = 12.5.sp,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        tracks.forEach { track ->
                            val trackBg = if (isDark) Color(0xFF16251E) else Color(0xFFF7F4EB)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clayCard(
                                        shape = RoundedCornerShape(16.dp),
                                        backgroundColor = trackBg,
                                        elevation = 2.dp,
                                    )
                                    .clickable { onEditTrack(track) }
                                    .padding(14.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        TrackTypeGlyph(
                                            type = track.type,
                                            tint = if (isDark) Color(0xFF8ED676) else Color(0xFF245847),
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = track.name,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(if (isDark) Color(0xFF1E3A2E) else Color(0xFFE3EDE6)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            EditPencilGlyph(
                                                tint = if (isDark) Color(0xFF8ED676) else Color(0xFF245847),
                                                modifier = Modifier.size(11.dp),
                                            )
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .clayPill(
                                                backgroundColor = if (isDark) Color(0xFF1A3828) else Color(0xFFE2F0E6),
                                                elevation = 1.dp,
                                            )
                                            .padding(horizontal = 8.dp, vertical = 3.dp),
                                    ) {
                                        Text(
                                            text = "${track.currentStreak}d streak",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDark) Color(0xFF8ED676) else Color(0xFF245847),
                                        )
                                    }
                                }

                                Spacer(Modifier.height(4.dp))
                                val surah = track.surahName()
                                val posDesc = if (surah.isNotEmpty()) "$surah · Page ${track.pageNumber}" else "Page ${track.pageNumber}"
                                val intentionPart = if (!track.intention.isNullOrBlank()) " · ${track.intention}" else ""
                                Text(
                                    text = "${track.type.englishLabel} (${track.type.arabicLabel}) · ${track.scheduleLabel()} · $posDesc$intentionPart",
                                    fontSize = 11.5.sp,
                                    color = if (isDark) Color(0xFF8FA597) else Color(0xFF4B5551),
                                )

                                Spacer(Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clayPill(
                                                backgroundColor = if (isDark) Color(0xFF192821) else Color(0xFFEAE5D9),
                                                elevation = 1.dp,
                                            )
                                            .clickable { onEditTrack(track) }
                                            .padding(vertical = 7.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "Edit Track",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isDark) Color(0xFF8ED676) else Color(0xFF245847),
                                        )
                                    }

                                    if (tracks.size > 1) {
                                        Box(
                                            modifier = Modifier
                                                .clayPill(
                                                    backgroundColor = if (isDark) Color(0xFF381C1C) else Color(0xFFFCEBEB),
                                                    elevation = 1.dp,
                                                )
                                                .clickable { trackPendingDelete = track }
                                                .padding(horizontal = 12.dp, vertical = 7.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = "Delete",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isDark) Color(0xFFFF8B8B) else Color(0xFFB52A2A),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Add Track Button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clayPill(
                                backgroundColor = if (isDark) Color(0xFF1E3A2E) else Color(0xFFDCEDE3),
                                elevation = 2.dp,
                            )
                            .clickable(onClick = onAddNewTrack)
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "+ ADD NEW TRACK",
                            color = if (isDark) Color(0xFF8ED676) else Color(0xFF245847),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                        )
                    }

                    // Done Button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clayPill(
                                backgroundColor = Color(0xFF2D6B52),
                                elevation = 3.dp,
                            )
                            .clickable(onClick = onDismiss)
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "DONE",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                        )
                    }
                }
            }
        }
    }

    trackPendingDelete?.let { track ->
        DeleteConfirmDialog(
            title = "Delete Reading Track",
            message = "Are you sure you want to delete \"${track.name}\"? This action cannot be undone.",
            onConfirm = {
                onDeleteTrack(track.id)
                trackPendingDelete = null
            },
            onDismiss = { trackPendingDelete = null },
        )
    }
}
