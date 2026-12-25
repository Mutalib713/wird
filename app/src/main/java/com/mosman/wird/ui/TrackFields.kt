package com.mosman.wird.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mosman.wird.domain.Mushaf
import com.mosman.wird.domain.ReadingDirection
import com.mosman.wird.domain.ReadingTrack
import com.mosman.wird.domain.SurahIndex
import com.mosman.wird.domain.startOfPage
import com.mosman.wird.domain.PickedPosition
import com.mosman.wird.domain.TrackType
import com.mosman.wird.domain.unitsLabel
import com.mosman.wird.ui.theme.LocalWirdColors
import com.mosman.wird.ui.theme.clayCard
import com.mosman.wird.ui.theme.clayPill
import java.time.DayOfWeek

/*
 * The fields of the track editor (EditTrackDialog), top to bottom.
 */

/** What the track is called. Two tracks can't share a name. */
@Composable
internal fun TrackNameField(
    track: ReadingTrack,
    name: String,
    isNameDuplicate: Boolean,
    isNameBlank: Boolean,
    onNameChange: (String) -> Unit,
) {
    val isDark = LocalWirdColors.current.isDark

    // Field 1: Track Name
    Column {
        Text(
            text = "TRACK NAME",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDark) Color(0xFF8FA597) else Color(0xFF245847),
        )
        Spacer(Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clayCard(
                    shape = RoundedCornerShape(12.dp),
                    backgroundColor = if (isDark) Color(0xFF13201A) else Color(0xFFF3EFE6),
                    elevation = 1.dp,
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            BasicTextField(
                value = name,
                onValueChange = { onNameChange(it) },
                singleLine = true,
                textStyle = TextStyle(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D),
                ),
                cursorBrush = SolidColor(if (isDark) Color(0xFF8ED676) else Color(0xFF245847)),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (isNameDuplicate) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "A track with this name already exists",
                color = if (isDark) Color(0xFFFF8B8B) else Color(0xFFC0392B),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
        } else if (isNameBlank) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Track name cannot be blank",
                color = if (isDark) Color(0xFFFF8B8B) else Color(0xFFC0392B),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/** What the track is for. */
@Composable
internal fun ReadingGoalField(
    track: ReadingTrack,
    type: TrackType,
    onTypeChange: (TrackType) -> Unit,
) {
    val isDark = LocalWirdColors.current.isDark

    // Field 2: READING GOAL (Renamed from DISCIPLINE, rectangular clay cards, duplicate removed)
    Column {
        Text(
            text = "READING GOAL",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDark) Color(0xFF8FA597) else Color(0xFF245847),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = "What is the purpose of this track?",
            fontSize = 11.5.sp,
            color = if (isDark) Color(0xFF8FA597) else Color(0xFF4B5551),
        )
        Spacer(Modifier.height(6.dp))
        // Under each other when large text would break "Memorize" in the middle.
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            maxItemsInEachRow = if (isBigText()) 1 else TrackType.entries.size,
        ) {
            TrackType.entries.forEach { t ->
                val isSelected = type == t
                val cardShape = RoundedCornerShape(14.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clayCard(
                            shape = cardShape,
                            backgroundColor = if (isSelected) {
                                if (isDark) Color(0xFF1E3A2E) else Color(0xFFDCEDE3)
                            } else {
                                if (isDark) Color(0xFF13201A) else Color(0xFFFAF7EE)
                            },
                            elevation = if (isSelected) 3.dp else 1.dp,
                        )
                        .then(
                            if (isSelected) {
                                Modifier.border(
                                    width = 2.dp,
                                    color = if (isDark) Color(0xFF8ED676) else Color(0xFF245847),
                                    shape = cardShape,
                                )
                            } else {
                                Modifier.border(
                                    width = 1.dp,
                                    color = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF245847).copy(alpha = 0.12f),
                                    shape = cardShape,
                                )
                            }
                        )
                        .clickable { onTypeChange(t) }
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = t.englishLabel,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) {
                                if (isDark) Color(0xFF8ED676) else Color(0xFF245847)
                            } else {
                                if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D)
                            },
                        )
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = t.arabicLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDark) Color(0xFF8ED676) else Color(0xFF245847),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = t.description,
                            fontSize = 9.5.sp,
                            lineHeight = 12.sp,
                            textAlign = TextAlign.Center,
                            color = if (isDark) Color(0xFF8FA597) else Color(0xFF4B5551),
                        )
                    }
                }
            }
        }
    }
}

/** Ready-made reasons for a track, offered when it is made and when it is edited. */
internal val INTENTIONS = listOf(
    "Build a daily Qur'an habit",
    "Read consistently",
    "Memorize new verses",
    "Review what I've memorized",
    "Complete more of the Qur'an",
    "Stay connected to the Qur'an",
    "Personal khatmah",
)

/** Why, in the reader's own words, with a few to start from. */
@Composable
internal fun IntentionField(
    track: ReadingTrack,
    intentionSuggestions: List<String>,
    intention: String,
    onIntentionChange: (String) -> Unit,
) {
    val isDark = LocalWirdColors.current.isDark

    // Field 3: YOUR INTENTION (Editable text box + quick suggestion chips)
    Column {
        Text(
            text = "YOUR INTENTION",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDark) Color(0xFF8FA597) else Color(0xFF245847),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = "What are you hoping to achieve with this track?",
            fontSize = 11.5.sp,
            color = if (isDark) Color(0xFF8FA597) else Color(0xFF4B5551),
        )
        Spacer(Modifier.height(8.dp))

        // Direct Editable Text Box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clayCard(
                    shape = RoundedCornerShape(12.dp),
                    backgroundColor = if (isDark) Color(0xFF13201A) else Color.White,
                    elevation = 1.dp,
                )
                .border(
                    width = 1.5.dp,
                    color = if (isDark) Color(0xFF8ED676).copy(alpha = 0.4f) else Color(0xFF245847).copy(alpha = 0.25f),
                    shape = RoundedCornerShape(12.dp),
                )
                .padding(horizontal = 14.dp, vertical = 11.dp),
        ) {
            if (intention.isEmpty()) {
                Text(
                    text = "Type your intention or tap a suggestion below...",
                    color = if (isDark) Color(0xFF5D7569) else Color(0xFFA0B0A6),
                    fontSize = 13.sp,
                )
            }
            BasicTextField(
                value = intention,
                onValueChange = { onIntentionChange(it) },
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

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Tap to select or fill:",
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isDark) Color(0xFF8FA597) else Color(0xFF4B5551),
        )
        Spacer(Modifier.height(4.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            intentionSuggestions.chunked(if (isBigText()) 1 else 2).forEach { rowChips ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    rowChips.forEach { chipText ->
                        val isChipSelected = intention.trim().equals(chipText.trim(), ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (isChipSelected) {
                                        Color(0xFF245847)
                                    } else {
                                        if (isDark) Color(0xFF13201A) else Color(0xFFFAF7EE)
                                    }
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isChipSelected) {
                                        Color(0xFF245847)
                                    } else {
                                        if (isDark) Color.White.copy(alpha = 0.1f) else Color(0xFF245847).copy(alpha = 0.16f)
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                )
                                .clickable { onIntentionChange(chipText) }
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (isChipSelected) "✓ $chipText" else chipText,
                                fontSize = 10.5.sp,
                                fontWeight = if (isChipSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isChipSelected) Color.White else (if (isDark) Color(0xFF8ED676) else Color(0xFF245847)),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Which days of the week it is due. */
@Composable
internal fun RecitationDaysField(
    activeDays: Set<DayOfWeek>,
    daily: Set<DayOfWeek>,
    onActiveDaysChange: (Set<DayOfWeek>) -> Unit,
) {
    val isDark = LocalWirdColors.current.isDark

    // Field 4: RECITATION DAYS (7 circular beads, NO "Every day" button, with dynamic days off helper)
    Column {
        Text(
            text = "RECITATION DAYS",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDark) Color(0xFF8FA597) else Color(0xFF245847),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = "Which days do you want to read?",
            fontSize = 11.5.sp,
            color = if (isDark) Color(0xFF8FA597) else Color(0xFF4B5551),
        )
        Spacer(Modifier.height(8.dp))

        val daysList = listOf(
            "M" to DayOfWeek.MONDAY,
            "T" to DayOfWeek.TUESDAY,
            "W" to DayOfWeek.WEDNESDAY,
            "T" to DayOfWeek.THURSDAY,
            "F" to DayOfWeek.FRIDAY,
            "S" to DayOfWeek.SATURDAY,
            "S" to DayOfWeek.SUNDAY,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            daysList.forEach { (char, dow) ->
                val isSelected = dow in activeDays
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clayPill(
                            shape = CircleShape,
                            backgroundColor = if (isSelected) {
                                if (isDark) Color(0xFF1E3A2E) else Color(0xFF245847)
                            } else {
                                if (isDark) Color(0xFF13201A) else Color(0xFFF3EFE6)
                            },
                            elevation = if (isSelected) 3.dp else 1.dp,
                        )
                        .clickable {
                            onActiveDaysChange(if (isSelected) {
                                if (activeDays.size > 1) activeDays - dow else activeDays
                            } else {
                                activeDays + dow
                            })
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = char,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) {
                            Color.White
                        } else {
                            if (isDark) Color(0xFF8FA597) else Color(0xFF8C7D6B)
                        },
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        val offDays = DayOfWeek.entries.filter { it !in activeDays }
        val daysOffNote = if (offDays.isEmpty()) {
            "All 7 days active · Reminders will sound daily"
        } else {
            val offNames = offDays.joinToString(", ") { it.name.lowercase().replaceFirstChar(Char::uppercase) }
            "Days off: $offNames · Reminders won't disturb you"
        }
        Text(
            text = daysOffNote,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = if (isDark) Color(0xFF8FA597) else Color(0xFF4B5551),
        )
    }
}

/** Where the next portion starts. */
@Composable
internal fun StartingPointField(
    startPage: Int,
    startSurahNumber: Int,
    startAyahNumber: Int,
    onStartPageChange: (Int) -> Unit,
    onStartSurahNumberChange: (Int) -> Unit,
    onStartAyahNumberChange: (Int) -> Unit,
    onPickedStartChange: (PickedPosition?) -> Unit,
    onShowPositionPickerChange: (Boolean) -> Unit,
) {
    val isDark = LocalWirdColors.current.isDark

    // Field 5: STARTING POINT (Renamed from READING POSITION)
    fun pickPage(page: Int) {
        val start = startOfPage(page)
        onStartPageChange(page)
        start.verse?.let { (surah, ayah) ->
            onStartSurahNumberChange(surah)
            onStartAyahNumberChange(ayah)
        }
        onPickedStartChange(start)
    }

    val surahObj = SurahIndex.byNumber(startSurahNumber)
    val surahDisplay = surahObj?.name ?: (SurahIndex.on(startPage).firstOrNull()?.name ?: "Unknown")
    Column {
        EndsRow {
            Text(
                text = "STARTING POINT",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (isDark) Color(0xFF8FA597) else Color(0xFF245847),
            )
            Text(
                text = "Page $startPage of 604",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (isDark) Color(0xFF8ED676) else Color(0xFF245847),
            )
        }
        Spacer(Modifier.height(6.dp))

        // Tappable card to open rich Sūrah & Ayah position picker
        EndsRow(
            modifier = Modifier
                .fillMaxWidth()
                .clayCard(
                    shape = RoundedCornerShape(14.dp),
                    backgroundColor = if (isDark) Color(0xFF13201A) else Color(0xFFF3EFE6),
                    elevation = 2.dp,
                )
                .clickable { onShowPositionPickerChange(true) }
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Column {
                Text(
                    text = "$surahDisplay · Verse $startAyahNumber",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Tap to choose Sūrah & starting verse",
                    fontSize = 11.5.sp,
                    color = if (isDark) Color(0xFF8ED676) else Color(0xFF245847),
                )
            }
            Text(
                text = "Change ›",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (isDark) Color(0xFF8ED676) else Color(0xFF245847),
            )
        }

        Spacer(Modifier.height(8.dp))

        // Page nudge - / +
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clayPill(
                        backgroundColor = if (isDark) Color(0xFF1A3828) else Color(0xFFE2F0E6),
                        elevation = 1.dp,
                    )
                    .clickable { pickPage((startPage - 1).coerceAtLeast(1)) },
                contentAlignment = Alignment.Center,
            ) {
                Text("-", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color(0xFF8ED676) else Color(0xFF245847))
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
                Text(
                    text = "Page $startPage",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D),
                )
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clayPill(
                        backgroundColor = if (isDark) Color(0xFF1A3828) else Color(0xFFE2F0E6),
                        elevation = 1.dp,
                    )
                    .clickable { pickPage((startPage + 1).coerceAtMost(Mushaf.PAGES)) },
                contentAlignment = Alignment.Center,
            ) {
                Text("+", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color(0xFF8ED676) else Color(0xFF245847))
            }
        }
    }
}

/** How much a day, in pages or in verses. */
@Composable
internal fun DailyTargetField(
    dailyUnits: Int,
    isCustomTarget: Boolean,
    customVersesText: String,
    onDailyUnitsChange: (Int) -> Unit,
    onIsCustomTargetChange: (Boolean) -> Unit,
    onCustomVersesTextChange: (String) -> Unit,
) {
    val isDark = LocalWirdColors.current.isDark

    // Field 6: DAILY TARGET (Supports Custom Verses)
    Column {
        Text(
            text = "DAILY TARGET",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDark) Color(0xFF8FA597) else Color(0xFF245847),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = "How much do you want to read each day?",
            fontSize = 11.5.sp,
            color = if (isDark) Color(0xFF8FA597) else Color(0xFF4B5551),
        )
        Spacer(Modifier.height(6.dp))
        // Two on a line when large text leaves no room for them all on one.
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            maxItemsInEachRow = if (isBigText()) 2 else Int.MAX_VALUE,
        ) {
            val targetOptions = remember(dailyUnits) {
                buildList {
                    add("½ page" to 1)
                    add("1 page" to 2)
                    add("2 pages" to 4)
                    if (dailyUnits !in listOf(1, 2, 4)) {
                        add(unitsLabel(dailyUnits) to dailyUnits)
                    }
                }
            }
            targetOptions.forEach { (label, units) ->
                val isSelected = !isCustomTarget && dailyUnits == units
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clayPill(
                            backgroundColor = if (isSelected) {
                                if (isDark) Color(0xFF1E3A2E) else Color(0xFFDCEDE3)
                            } else {
                                if (isDark) Color(0xFF13201A) else Color(0xFFF3EFE6)
                            },
                            elevation = if (isSelected) 2.dp else 1.dp,
                        )
                        .clickable {
                            onDailyUnitsChange(units)
                            onIsCustomTargetChange(false)
                        }
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) {
                            if (isDark) Color(0xFF8ED676) else Color(0xFF245847)
                        } else {
                            if (isDark) Color(0xFF8FA597) else Color(0xFF4B5551)
                        },
                    )
                }
            }

            // Custom Target Pill
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clayPill(
                        backgroundColor = if (isCustomTarget) {
                            if (isDark) Color(0xFF1E3A2E) else Color(0xFFDCEDE3)
                        } else {
                            if (isDark) Color(0xFF13201A) else Color(0xFFF3EFE6)
                        },
                        elevation = if (isCustomTarget) 2.dp else 1.dp,
                    )
                    .clickable { onIsCustomTargetChange(true) }
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Custom",
                    fontSize = 11.sp,
                    fontWeight = if (isCustomTarget) FontWeight.Bold else FontWeight.Medium,
                    color = if (isCustomTarget) {
                        if (isDark) Color(0xFF8ED676) else Color(0xFF245847)
                    } else {
                        if (isDark) Color(0xFF8FA597) else Color(0xFF4B5551)
                    },
                )
            }
        }

        // Custom Verses input row
        if (isCustomTarget) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clayCard(
                        shape = RoundedCornerShape(12.dp),
                        backgroundColor = if (isDark) Color(0xFF14241B) else Color(0xFFF5EFE3),
                        elevation = 1.dp,
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Custom target",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D),
                    )
                    Text(
                        text = "Number of verses:",
                        fontSize = 11.sp,
                        color = if (isDark) Color(0xFF8FA597) else Color(0xFF4B5551),
                    )
                }
                Box(
                    modifier = Modifier
                        .width(72.dp)
                        .clayCard(
                            shape = RoundedCornerShape(8.dp),
                            backgroundColor = if (isDark) Color(0xFF0F1A14) else Color.White,
                            elevation = 1.dp,
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicTextField(
                        value = customVersesText,
                        onValueChange = { text ->
                            val digits = text.filter(Char::isDigit).take(3)
                            onCustomVersesTextChange(digits)
                            val count = digits.toIntOrNull() ?: 10
                            onDailyUnitsChange(when {
                                count <= 5 -> 1
                                count <= 10 -> 2
                                count <= 20 -> 4
                                else -> ((count / 10) * 2).coerceIn(1, 40)
                            })
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = TextStyle(
                            color = if (isDark) Color(0xFF8ED676) else Color(0xFF245847),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        ),
                        singleLine = true,
                    )
                }
            }
        }
    }
}

/** Which way through the Qur'an: towards An-Nas or towards Al-Fatihah. */
@Composable
internal fun ReadingOrderField(
    isChangingOrder: Boolean,
    direction: ReadingDirection,
    onIsChangingOrderChange: (Boolean) -> Unit,
    onDirectionChange: (ReadingDirection) -> Unit,
) {
    val isDark = LocalWirdColors.current.isDark

    // Field 7: READING ORDER (Default with expandable Change option)
    Column {
        Text(
            text = "READING ORDER",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDark) Color(0xFF8FA597) else Color(0xFF245847),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = "Where do you want to start?",
            fontSize = 11.5.sp,
            color = if (isDark) Color(0xFF8FA597) else Color(0xFF4B5551),
        )
        Spacer(Modifier.height(6.dp))

        if (!isChangingOrder) {
            // Collapsed default card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clayCard(
                        shape = RoundedCornerShape(14.dp),
                        backgroundColor = if (isDark) Color(0xFF14241B) else Color(0xFFFAF7EE),
                        elevation = 1.dp,
                    )
                    .clickable { onIsChangingOrderChange(true) }
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (direction == ReadingDirection.TOWARDS_FATIHAH) {
                            "From An-Nās → Al-Fātiḥah (Default)"
                        } else {
                            "From Al-Fātiḥah → An-Nās"
                        },
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (direction == ReadingDirection.TOWARDS_FATIHAH) {
                            "Start from the end of the Qur'an and work toward the beginning."
                        } else {
                            "Start from the beginning and work toward the end."
                        },
                        fontSize = 11.sp,
                        color = if (isDark) Color(0xFF8FA597) else Color(0xFF4B5551),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isDark) Color(0xFF1E382B) else Color(0xFFE4EDE7))
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "Change ▾",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) Color(0xFF8ED676) else Color(0xFF245847),
                    )
                }
            }
        } else {
            // Expanded options matching sketch
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Option A: An-Nās → Al-Fātiḥah
                val isTowardsFatihah = direction == ReadingDirection.TOWARDS_FATIHAH
                val cardShapeA = RoundedCornerShape(14.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clayCard(
                            shape = cardShapeA,
                            backgroundColor = if (isTowardsFatihah) {
                                if (isDark) Color(0xFF1E3A2E) else Color(0xFFDCEDE3)
                            } else {
                                if (isDark) Color(0xFF13201A) else Color(0xFFFAF7EE)
                            },
                            elevation = if (isTowardsFatihah) 2.dp else 1.dp,
                        )
                        .then(
                            if (isTowardsFatihah) {
                                Modifier.border(
                                    width = 2.dp,
                                    color = if (isDark) Color(0xFF8ED676) else Color(0xFF245847),
                                    shape = cardShapeA,
                                )
                            } else {
                                Modifier.border(
                                    width = 1.dp,
                                    color = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF245847).copy(alpha = 0.12f),
                                    shape = cardShapeA,
                                )
                            }
                        )
                        .clickable {
                            onDirectionChange(ReadingDirection.TOWARDS_FATIHAH)
                            onIsChangingOrderChange(false)
                        }
                        .padding(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .border(
                                    width = 2.dp,
                                    color = if (isTowardsFatihah) {
                                        if (isDark) Color(0xFF8ED676) else Color(0xFF245847)
                                    } else {
                                        if (isDark) Color.White.copy(alpha = 0.25f) else Color(0xFF8C7D6B).copy(alpha = 0.4f)
                                    },
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isTowardsFatihah) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(if (isDark) Color(0xFF8ED676) else Color(0xFF245847)),
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "From An-Nās → Al-Fātiḥah",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D),
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Start from the end of the Qur'an and work toward the beginning. Common for memorization in West Africa.",
                                fontSize = 11.sp,
                                color = if (isDark) Color(0xFF8FA597) else Color(0xFF4B5551),
                                lineHeight = 15.sp,
                            )
                        }
                    }
                }

                // Option B: Al-Fātiḥah → An-Nās
                val isTowardsNas = direction == ReadingDirection.TOWARDS_NAS
                val cardShapeB = RoundedCornerShape(14.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clayCard(
                            shape = cardShapeB,
                            backgroundColor = if (isTowardsNas) {
                                if (isDark) Color(0xFF1E3A2E) else Color(0xFFDCEDE3)
                            } else {
                                if (isDark) Color(0xFF13201A) else Color(0xFFFAF7EE)
                            },
                            elevation = if (isTowardsNas) 2.dp else 1.dp,
                        )
                        .then(
                            if (isTowardsNas) {
                                Modifier.border(
                                    width = 2.dp,
                                    color = if (isDark) Color(0xFF8ED676) else Color(0xFF245847),
                                    shape = cardShapeB,
                                )
                            } else {
                                Modifier.border(
                                    width = 1.dp,
                                    color = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF245847).copy(alpha = 0.12f),
                                    shape = cardShapeB,
                                )
                            }
                        )
                        .clickable {
                            onDirectionChange(ReadingDirection.TOWARDS_NAS)
                            onIsChangingOrderChange(false)
                        }
                        .padding(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .border(
                                    width = 2.dp,
                                    color = if (isTowardsNas) {
                                        if (isDark) Color(0xFF8ED676) else Color(0xFF245847)
                                    } else {
                                        if (isDark) Color.White.copy(alpha = 0.25f) else Color(0xFF8C7D6B).copy(alpha = 0.4f)
                                    },
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isTowardsNas) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(if (isDark) Color(0xFF8ED676) else Color(0xFF245847)),
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "From Al-Fātiḥah → An-Nās",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D),
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Start from the beginning and work toward the end. Standard recitation sequence.",
                                fontSize = 11.sp,
                                color = if (isDark) Color(0xFF8FA597) else Color(0xFF4B5551),
                                lineHeight = 15.sp,
                            )
                        }
                    }
                }

                Text(
                    text = "You can change this order anytime.",
                    fontSize = 11.sp,
                    fontStyle = FontStyle.Italic,
                    color = if (isDark) Color(0xFF8FA597) else Color(0xFF4B5551),
                )
            }
        }
    }

    Spacer(Modifier.height(4.dp))
}
