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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mosman.wird.domain.LifeSpace
import com.mosman.wird.domain.Mushaf
import com.mosman.wird.domain.ReadingTrack
import com.mosman.wird.domain.Surah
import com.mosman.wird.domain.SurahIndex
import com.mosman.wird.domain.PickedPosition
import com.mosman.wird.domain.TrackEditChanges
import com.mosman.wird.domain.applyTrackEdit
import com.mosman.wird.mushaf.MushafRepository
import com.mosman.wird.ui.theme.LocalWirdColors
import com.mosman.wird.ui.theme.clayCard
import com.mosman.wird.ui.theme.clayPill
import java.time.DayOfWeek
import kotlinx.coroutines.launch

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
    val intentionSuggestions = listOf(
        "Build a daily Qur'an habit",
        "Read consistently",
        "Memorize new verses",
        "Review what I've memorized",
        "Complete more of the Qur'an",
        "Stay connected",
    )
    var intention by remember {
        mutableStateOf(track.intention ?: "Build a daily Qur'an habit")
    }
    var isChangingOrder by remember { mutableStateOf(false) }

    var activeDays by remember { mutableStateOf(track.activeDays.ifEmpty { DayOfWeek.entries.toSet() }) }
    var startPage by remember { mutableIntStateOf(track.pageNumber) }
    var startSurahNumber by remember {
        mutableStateOf(track.startVerseSurah ?: SurahIndex.on(track.pageNumber).firstOrNull()?.number ?: 1)
    }
    var startAyahNumber by remember { mutableIntStateOf(track.startVerseAyah ?: 1) }
    var dailyUnits by remember { mutableIntStateOf(track.dailyUnits) }
    var isCustomTarget by remember { mutableStateOf(track.customTargetVerses != null) }
    var customVersesText by remember {
        mutableStateOf("${track.customTargetVerses ?: 10}")
    }
    var pickedStart by remember { mutableStateOf<PickedPosition?>(null) }
    var direction by remember { mutableStateOf(track.direction) }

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
                        intentionSuggestions = intentionSuggestions,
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

/**
 * Searchable modal picker for choosing Sūrah and starting Ayah for a ReadingTrack.
 */
@Composable
fun TrackPositionPickerDialog(
    initialSurahNumber: Int,
    initialAyahNumber: Int,
    onPositionSelected: (surah: Surah, ayah: Int, page: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val repo = remember { MushafRepository(context) }
    val coroutineScope = rememberCoroutineScope()
    val colors = LocalWirdColors.current
    val isDark = colors.isDark

    var currentStep by remember { mutableIntStateOf(1) } // 1: Choose Surah, 2: Choose Ayah
    var selectedSurah by remember { mutableStateOf(SurahIndex.byNumber(initialSurahNumber) ?: SurahIndex.all.first()) }
    var selectedAyah by remember { mutableIntStateOf(initialAyahNumber) }
    var ayahText by remember { mutableStateOf(initialAyahNumber.toString()) }
    var targetPage by remember { mutableIntStateOf(selectedSurah.firstPage) }
    var searchQuery by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(onClick = onDismiss)
                .padding(16.dp),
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
                    .padding(20.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 580.dp),
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (currentStep == 2) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .clickable { currentStep = 1 },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back to Surahs",
                                        tint = if (isDark) Color(0xFF8ED676) else Color(0xFF245847),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(
                                text = if (currentStep == 1) "Choose Starting Sūrah" else "Choose Starting Verse",
                                color = if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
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

                    Spacer(Modifier.height(12.dp))

                    if (currentStep == 1) {
                        // Search bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clayCard(
                                    shape = RoundedCornerShape(12.dp),
                                    backgroundColor = if (isDark) Color(0xFF13201A) else Color(0xFFF3EFE6),
                                    elevation = 1.dp,
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = if (isDark) Color(0xFF8FA597) else Color(0xFF4B5551),
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search by name or number...",
                                        color = if (isDark) Color(0xFF5D7569) else Color(0xFFA0B0A6),
                                        fontSize = 13.sp,
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D),
                                    ),
                                    cursorBrush = SolidColor(if (isDark) Color(0xFF8ED676) else Color(0xFF245847)),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear",
                                    tint = if (isDark) Color(0xFF8FA597) else Color(0xFF4B5551),
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { searchQuery = "" },
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        // Surah list
                        Box(modifier = Modifier.weight(1f)) {
                            SurahList(
                                searchQuery = searchQuery,
                                onPick = { surah ->
                                    selectedSurah = surah
                                    selectedAyah = 1
                                    ayahText = "1"
                                    targetPage = surah.firstPage
                                    currentStep = 2
                                },
                            )
                        }
                    } else {
                        // Step 2: Pick Ayah in selected Sūrah
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            // Selected Surah info banner
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clayCard(
                                        shape = RoundedCornerShape(16.dp),
                                        backgroundColor = if (isDark) Color(0xFF1A3828) else Color(0xFFE2F0E6),
                                        elevation = 2.dp,
                                    )
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(
                                        text = "${selectedSurah.number}. ${selectedSurah.name}",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D),
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${selectedSurah.verses} verses · Page ${selectedSurah.firstPage}",
                                        fontSize = 12.sp,
                                        color = if (isDark) Color(0xFF8ED676) else Color(0xFF245847),
                                    )
                                }
                                Text(
                                    text = selectedSurah.meaning,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isDark) Color(0xFFC0D3C9) else Color(0xFF436556),
                                )
                            }

                            // Ayah selector
                            Column {
                                Text(
                                    text = "STARTING AYAH NUMBER",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) Color(0xFF8FA597) else Color(0xFF245847),
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clayPill(
                                                backgroundColor = if (isDark) Color(0xFF1A3828) else Color(0xFFE2F0E6),
                                                elevation = 1.dp,
                                            )
                                            .clickable {
                                                val prev = (selectedAyah - 1).coerceAtLeast(1)
                                                selectedAyah = prev
                                                ayahText = prev.toString()
                                                coroutineScope.launch {
                                                    repo.pageOfVerse(selectedSurah.number, prev)?.let { p ->
                                                        targetPage = p
                                                    }
                                                }
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text("-", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color(0xFF8ED676) else Color(0xFF245847))
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clayCard(
                                                shape = RoundedCornerShape(12.dp),
                                                backgroundColor = if (isDark) Color(0xFF13201A) else Color(0xFFF3EFE6),
                                                elevation = 1.dp,
                                            )
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        BasicTextField(
                                            value = ayahText,
                                            onValueChange = { input ->
                                                ayahText = input.filter(Char::isDigit).take(3)
                                                val a = ayahText.toIntOrNull()
                                                if (a != null && a in 1..selectedSurah.verses) {
                                                    selectedAyah = a
                                                    coroutineScope.launch {
                                                        repo.pageOfVerse(selectedSurah.number, a)?.let { p ->
                                                            targetPage = p
                                                        }
                                                    }
                                                }
                                            },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            textStyle = TextStyle(
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D),
                                                textAlign = TextAlign.Center,
                                            ),
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clayPill(
                                                backgroundColor = if (isDark) Color(0xFF1A3828) else Color(0xFFE2F0E6),
                                                elevation = 1.dp,
                                            )
                                            .clickable {
                                                val next = (selectedAyah + 1).coerceAtMost(selectedSurah.verses)
                                                selectedAyah = next
                                                ayahText = next.toString()
                                                coroutineScope.launch {
                                                    repo.pageOfVerse(selectedSurah.number, next)?.let { p ->
                                                        targetPage = p
                                                    }
                                                }
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text("+", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color(0xFF8ED676) else Color(0xFF245847))
                                    }
                                }

                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Verse $selectedAyah of ${selectedSurah.verses} · Calculated Mushaf Page $targetPage",
                                    fontSize = 11.5.sp,
                                    color = if (isDark) Color(0xFF8FA597) else Color(0xFF4B5551),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }

                            Spacer(Modifier.height(8.dp))

                            // Confirm Button
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clayPill(
                                        backgroundColor = Color(0xFF2D6B52),
                                        elevation = 3.dp,
                                    )
                                    .clickable {
                                        onPositionSelected(selectedSurah, selectedAyah, targetPage)
                                    }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "CONFIRM STARTING POINT",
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
        }
    }
}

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

/** Backwards-compatible overload for ManageTracksDialog with space parameter */
@Composable
fun ManageTracksDialog(
    space: LifeSpace,
    onEditTrack: (ReadingTrack) -> Unit,
    onAddNewTrack: () -> Unit,
    onDeleteTrack: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    ManageTracksDialog(
        tracks = space.tracks,
        onEditTrack = onEditTrack,
        onAddNewTrack = onAddNewTrack,
        onDeleteTrack = onDeleteTrack,
        onDismiss = onDismiss,
    )
}

