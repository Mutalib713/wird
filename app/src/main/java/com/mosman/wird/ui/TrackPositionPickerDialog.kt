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
import com.mosman.wird.domain.Mushaf
import com.mosman.wird.domain.ReadingTrack
import com.mosman.wird.domain.Surah
import com.mosman.wird.domain.SurahIndex
import com.mosman.wird.mushaf.MushafRepository
import com.mosman.wird.ui.theme.LocalWirdColors
import com.mosman.wird.ui.theme.clayCard
import com.mosman.wird.ui.theme.clayPill
import kotlinx.coroutines.launch

/*
 * Choosing the surah and ayah a track starts from.
 */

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
