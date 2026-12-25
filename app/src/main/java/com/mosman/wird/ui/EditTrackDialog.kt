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
import androidx.compose.runtime.mutableIntStateOf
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
import com.mosman.wird.domain.Mushaf
import com.mosman.wird.domain.ReadingTrack
import com.mosman.wird.domain.SurahIndex
import com.mosman.wird.domain.PickedPosition
import com.mosman.wird.domain.TrackEditChanges
import com.mosman.wird.domain.applyTrackEdit
import com.mosman.wird.ui.theme.LocalWirdColors
import com.mosman.wird.ui.theme.clayCard
import com.mosman.wird.ui.theme.clayPill
import java.time.DayOfWeek

/**
 * Dialog to configure or create a ReadingTrack (discipline, active days, start surah, daily target).
 */
@Composable
fun EditTrackDialog(
    track: ReadingTrack,
    canDelete: Boolean,
    existingTrackNames: List<String> = emptyList(),
    onSaveTrack: (ReadingTrack) -> Unit,
    onDeleteTrack: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalWirdColors.current
    val isDark = colors.isDark

    var name by remember { mutableStateOf(track.name) }
    val trimmedName = name.trim()
    val isNameDuplicate = trimmedName.isNotEmpty() && existingTrackNames.any { it.trim().equals(trimmedName, ignoreCase = true) }
    val isNameBlank = trimmedName.isEmpty()
    val isNameValid = !isNameBlank && !isNameDuplicate

    var type by remember { mutableStateOf(track.type) }
    var intention by remember {
        mutableStateOf(track.intention ?: "Build a daily Qur'an habit")
    }
    var isChangingOrder by remember { mutableStateOf(false) }

    var activeDays by remember { mutableStateOf(track.activeDays.ifEmpty { DayOfWeek.entries.toSet() }) }
    var startPage by remember { mutableIntStateOf(track.pageNumber) }
    var startSurahNumber by remember {
        mutableIntStateOf(track.startVerseSurah ?: SurahIndex.on(track.pageNumber).firstOrNull()?.number ?: 1)
    }
    var startAyahNumber by remember { mutableIntStateOf(track.startVerseAyah ?: 1) }
    var dailyUnits by remember { mutableIntStateOf(track.dailyUnits) }
    var isCustomTarget by remember { mutableStateOf(track.customTargetVerses != null) }
    var customVersesText by remember {
        mutableStateOf("${track.customTargetVerses ?: 10}")
    }
    var pickedStart by remember { mutableStateOf<PickedPosition?>(null) }
    var direction by remember { mutableStateOf(track.direction) }
    var repeats by remember { mutableStateOf(track.repeatSurah != null) }

    var showPositionPicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val daily = DayOfWeek.entries.toSet()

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
                        .heightIn(max = 620.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Reading Track Setup",
                            color = if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                        )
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

                    TrackNameField(
                        track = track,
                        name = name,
                        isNameDuplicate = isNameDuplicate,
                        isNameBlank = isNameBlank,
                        onNameChange = { name = it },
                    )

                    ReadingGoalField(
                        track = track,
                        type = type,
                        onTypeChange = { type = it },
                    )

                    IntentionField(
                        track = track,
                        intentionSuggestions = INTENTIONS,
                        intention = intention,
                        onIntentionChange = { intention = it },
                    )

                    RecitationDaysField(
                        activeDays = activeDays,
                        daily = daily,
                        onActiveDaysChange = { activeDays = it },
                    )

                    StartingPointField(
                        startPage = startPage,
                        startSurahNumber = startSurahNumber,
                        startAyahNumber = startAyahNumber,
                        onStartPageChange = { startPage = it },
                        onStartSurahNumberChange = { startSurahNumber = it },
                        onStartAyahNumberChange = { startAyahNumber = it },
                        onPickedStartChange = { pickedStart = it },
                        onShowPositionPickerChange = { showPositionPicker = it },
                    )

                    SurahIndex.byNumber(startSurahNumber)?.let { surah ->
                        RepeatSurahField(surah, repeats, onRepeatsChange = { repeats = it })
                    }

                    if (!repeats) {
                        DailyTargetField(
                            dailyUnits = dailyUnits,
                            isCustomTarget = isCustomTarget,
                            customVersesText = customVersesText,
                            onDailyUnitsChange = { dailyUnits = it },
                            onIsCustomTargetChange = { isCustomTarget = it },
                            onCustomVersesTextChange = { customVersesText = it },
                        )

                        ReadingOrderField(
                            isChangingOrder = isChangingOrder,
                            direction = direction,
                            onIsChangingOrderChange = { isChangingOrder = it },
                            onDirectionChange = { direction = it },
                        )
                    }

                    // Save and Delete Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (canDelete) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clayPill(
                                        backgroundColor = if (isDark) Color(0xFF381C1C) else Color(0xFFFCEBEB),
                                        elevation = 2.dp,
                                    )
                                    .clickable { showDeleteConfirm = true }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Delete",
                                    color = if (isDark) Color(0xFFFF8B8B) else Color(0xFFB52A2A),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(if (canDelete) 1.5f else 1f)
                                .clayPill(
                                    backgroundColor = if (isNameValid) {
                                        Color(0xFF2D6B52)
                                    } else {
                                        if (isDark) Color(0xFF1C2C23) else Color(0xFFD6DFD9)
                                    },
                                    elevation = if (isNameValid) 3.dp else 0.dp,
                                )
                                .clickable(enabled = isNameValid) {
                                    if (isNameValid) {
                                        val finalIntention = intention.trim().ifEmpty { "Build a daily Qur'an habit" }
                                        val changes = TrackEditChanges(
                                            name = trimmedName,
                                            type = type,
                                            intention = finalIntention,
                                            isCustomTarget = isCustomTarget,
                                            customTargetVerses = if (isCustomTarget) customVersesText.toIntOrNull() ?: 10 else null,
                                            dailyUnits = dailyUnits,
                                            activeDays = activeDays,
                                            direction = direction,
                                            pickedStart = pickedStart,
                                            repeatSurah = startSurahNumber.takeIf { repeats },
                                        )
                                        val updated = applyTrackEdit(track, changes)
                                        onSaveTrack(updated)
                                    }
                                }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "SAVE TRACK",
                                color = if (isNameValid) {
                                    Color.White
                                } else {
                                    if (isDark) Color(0xFF5A7265) else Color(0xFF8C9E94)
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPositionPicker) {
        TrackPositionPickerDialog(
            initialSurahNumber = startSurahNumber,
            initialAyahNumber = startAyahNumber,
            onPositionSelected = { surah, ayah, page ->
                startSurahNumber = surah.number
                startAyahNumber = ayah
                startPage = page
                pickedStart = PickedPosition(
                    unit = (page - 1) * Mushaf.UNITS_PER_PAGE,
                    verse = surah.number to ayah,
                )
                showPositionPicker = false
            },
            onDismiss = { showPositionPicker = false },
        )
    }

    if (showDeleteConfirm) {
        DeleteConfirmDialog(
            title = "Delete Reading Track",
            message = "Are you sure you want to delete \"${track.name}\"? This action cannot be undone.",
            onConfirm = {
                onDeleteTrack()
                showDeleteConfirm = false
                onDismiss()
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}

/**
 * Confirmation dialog before deleting a mode or track.
 */
@Composable
fun DeleteConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String = "Yes, Delete",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalWirdColors.current
    val isDark = colors.isDark

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(onClick = onDismiss)
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clayCard(
                        shape = RoundedCornerShape(24.dp),
                        backgroundColor = if (isDark) Color(0xFF1E1414) else Color.White,
                        highlightColor = Color.White.copy(alpha = if (isDark) 0.1f else 0.95f),
                        shadowColor = Color.Black.copy(alpha = 0.35f),
                        elevation = 16.dp,
                    )
                    .clickable(enabled = false) {}
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = title,
                        color = if (isDark) Color(0xFFFF8B8B) else Color(0xFFB52A2A),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    )

                    Text(
                        text = message,
                        color = if (isDark) Color(0xFFE4D5D5) else Color(0xFF4A3838),
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                    )

                    Spacer(Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clayPill(
                                    backgroundColor = if (isDark) Color(0xFF2A2222) else Color(0xFFEDE8DD),
                                    elevation = 2.dp,
                                )
                                .clickable(onClick = onDismiss)
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Keep It",
                                color = if (isDark) Color(0xFFE0D0D0) else Color(0xFF556C60),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clayPill(
                                    backgroundColor = Color(0xFFB52A2A),
                                    elevation = 3.dp,
                                )
                                .clickable(onClick = onConfirm)
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = confirmLabel,
                                textAlign = TextAlign.Center,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}
