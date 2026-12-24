package com.mosman.wird.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mosman.wird.data.decodeSchedule
import com.mosman.wird.domain.reminderText
import com.mosman.wird.domain.repeatLabel
import com.mosman.wird.domain.NudgeSchedule
import com.mosman.wird.domain.Prayer
import com.mosman.wird.domain.ReadingTrack
import com.mosman.wird.ui.theme.LocalWirdColors

/*
 * The parts of the reminder pop-up (AdvancedReminderDialog), top to bottom.
 */

/** Whose reminder this is. Only shown when there is a choice. */
@Composable
internal fun ReminderTrackPicker(
    allTracks: List<ReadingTrack>,
    initialSchedule: NudgeSchedule,
    currentTrack: ReadingTrack,
    onCurrentTrackChange: (ReadingTrack) -> Unit,
    onTrackScheduleChange: (NudgeSchedule) -> Unit,
    onModeChange: (ReminderMode) -> Unit,
) {
    val colors = LocalWirdColors.current
    val isDark = colors.isDark

    // Track selector chips if more than 1 track exists
    if (allTracks.size > 1) {
        Spacer(Modifier.height(14.dp))
        Text(
            text = "CONFIGURE TRACK",
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDark) Color(0xFF7FA890) else Color(0xFF4A725D),
            letterSpacing = 0.8.sp,
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            allTracks.forEach { track ->
                val isSelected = track.id == currentTrack.id
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) {
                                if (isDark) Color(0xFF1E432F) else Color(0xFF245847)
                            } else {
                                if (isDark) Color(0xFF1A2E23) else Color(0xFFE4ECE6)
                            }
                        )
                        .clickable {
                            onCurrentTrackChange(track)
                            val sched = track.reminderScheduleRaw?.let(::decodeSchedule) ?: initialSchedule
                            onTrackScheduleChange(sched)
                            onModeChange(when (sched) {
                                is NudgeSchedule.AfterPrayers, is NudgeSchedule.AfterPrayer -> ReminderMode.AFTER_PRAYERS
                                is NudgeSchedule.AtClockTime -> ReminderMode.CLOCK_TIME
                                is NudgeSchedule.Off -> ReminderMode.OFF
                            })
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = track.name,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) Color.White else colors.textSecondary,
                    )
                }
            }
        }
    }

    Spacer(Modifier.height(16.dp))
}

/** After prayers, at a time, or off. */
@Composable
internal fun ReminderModePicker(
    mode: ReminderMode,
    onModeChange: (ReminderMode) -> Unit,
) {
    val colors = LocalWirdColors.current
    val isDark = colors.isDark

    // Mode segmented selector
    Text(
        text = "SCHEDULE TYPE",
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Bold,
        color = if (isDark) Color(0xFF7FA890) else Color(0xFF4A725D),
        letterSpacing = 0.8.sp,
    )
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isDark) Color(0xFF0F1E16) else Color(0xFFDFECE3))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf(
            ReminderMode.AFTER_PRAYERS to "After Prayers",
            ReminderMode.CLOCK_TIME to "Set Time",
            ReminderMode.OFF to "Off",
        ).forEach { (m, label) ->
            val isChosen = mode == m
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (isChosen) {
                            if (isDark) Color(0xFF1F4330) else Color(0xFF245847)
                        } else {
                            Color.Transparent
                        }
                    )
                    .clickable { onModeChange(m) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    fontSize = 11.5.sp,
                    fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Normal,
                    color = if (isChosen) Color.White else colors.textSecondary,
                )
            }
        }
    }

    Spacer(Modifier.height(16.dp))
}

/** Which prayers, and how long after them. */
@Composable
internal fun AfterPrayersOptions(
    selectedPrayers: Set<Prayer>,
    offsetMinutes: Int,
    isCustomOffset: Boolean,
    onSelectedPrayersChange: (Set<Prayer>) -> Unit,
    onOffsetMinutesChange: (Int) -> Unit,
    onIsCustomOffsetChange: (Boolean) -> Unit,
) {
    val colors = LocalWirdColors.current
    val isDark = colors.isDark

    // Section: Select prayers
    Text(
        text = "SELECT PRAYERS",
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Bold,
        color = if (isDark) Color(0xFF7FA890) else Color(0xFF4A725D),
        letterSpacing = 0.8.sp,
    )
    Spacer(Modifier.height(6.dp))
    Text(
        text = "Wird calculates offline prayer times for your location and nudges you after the selected prayers.",
        fontSize = 11.sp,
        color = colors.textSecondary,
        lineHeight = 15.sp,
    )
    Spacer(Modifier.height(8.dp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Prayer.entries.forEach { prayer ->
            val isChecked = prayer in selectedPrayers
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isChecked) {
                            if (isDark) Color(0xFF1E432F) else Color(0xFF2D6B52)
                        } else {
                            if (isDark) Color(0xFF1B2F23) else Color(0xFFE4EDE5)
                        }
                    )
                    .clickable {
                        onSelectedPrayersChange(if (isChecked) {
                            if (selectedPrayers.size > 1) selectedPrayers - prayer else selectedPrayers
                        } else {
                            selectedPrayers + prayer
                        })
                    }
                    .padding(horizontal = 11.dp, vertical = 8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isChecked) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                    }
                    Text(
                        text = prayer.label,
                        fontSize = 12.sp,
                        fontWeight = if (isChecked) FontWeight.Bold else FontWeight.Medium,
                        color = if (isChecked) Color.White else colors.textSecondary,
                    )
                }
            }
        }
    }

    Spacer(Modifier.height(14.dp))

    // Delay offset selector with 10, 15, 30, and Custom
    Text(
        text = "DELAY AFTER PRAYER",
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Bold,
        color = if (isDark) Color(0xFF7FA890) else Color(0xFF4A725D),
        letterSpacing = 0.8.sp,
    )
    Spacer(Modifier.height(8.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        listOf(10, 15, 30).forEach { mins ->
            val isSelected = !isCustomOffset && offsetMinutes == mins
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (isSelected) {
                            if (isDark) Color(0xFF86E39D) else Color(0xFF245847)
                        } else {
                            if (isDark) Color(0xFF1B2F23) else Color(0xFFE4EDE5)
                        }
                    )
                    .clickable {
                        onOffsetMinutesChange(mins)
                        onIsCustomOffsetChange(false)
                    }
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "+$mins min",
                    fontSize = 11.5.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) {
                        if (isDark) Color(0xFF0C2417) else Color.White
                    } else {
                        colors.textSecondary
                    },
                )
            }
        }

        // Custom Chip
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (isCustomOffset) {
                        if (isDark) Color(0xFF86E39D) else Color(0xFF245847)
                    } else {
                        if (isDark) Color(0xFF1B2F23) else Color(0xFFE4EDE5)
                    }
                )
                .clickable { onIsCustomOffsetChange(true) }
                .padding(vertical = 7.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Custom",
                fontSize = 11.5.sp,
                fontWeight = if (isCustomOffset) FontWeight.Bold else FontWeight.Medium,
                color = if (isCustomOffset) {
                    if (isDark) Color(0xFF0C2417) else Color.White
                } else {
                    colors.textSecondary
                },
            )
        }
    }

    // Custom delay stepper when Custom is chosen
    if (isCustomOffset) {
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (isDark) Color(0xFF102017) else Color(0xFFE5EDE6))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Custom delay:",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (isDark) Color(0xFF1D3B2B) else Color(0xFFD3E4D7))
                    .clickable {
                        onOffsetMinutesChange((offsetMinutes - 5).coerceAtLeast(1))
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("-", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "$offsetMinutes min",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                )
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (isDark) Color(0xFF1D3B2B) else Color(0xFFD3E4D7))
                        .clickable {
                            onOffsetMinutesChange((offsetMinutes + 5).coerceAtMost(180))
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("+", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                }
            }
        }
    }
}

/** The time, and how often to repeat until it is done. */
@Composable
internal fun ClockTimeOptions(
    clockHour: Int,
    clockMinute: Int,
    repeatInterval: Int,
    isCustomRepeat: Boolean,
    customRepeatText: String,
    onClockHourChange: (Int) -> Unit,
    onClockMinuteChange: (Int) -> Unit,
    onRepeatIntervalChange: (Int) -> Unit,
    onIsCustomRepeatChange: (Boolean) -> Unit,
    onCustomRepeatTextChange: (String) -> Unit,
) {
    val colors = LocalWirdColors.current
    val isDark = colors.isDark

    // Section: Clock time picker
    Text(
        text = "SET CLOCK TIME",
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Bold,
        color = if (isDark) Color(0xFF7FA890) else Color(0xFF4A725D),
        letterSpacing = 0.8.sp,
    )
    Spacer(Modifier.height(8.dp))

    // Time stepper row
    val displayHour12 = when (val h = clockHour % 12) {
        0 -> 12
        else -> h
    }
    val isPm = clockHour >= 12

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (isDark) Color(0xFF102017) else Color(0xFFE5EDE6))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Hour steppers
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color(0xFF1D3B2B) else Color(0xFFD3E4D7))
                    .clickable {
                        onClockHourChange(if (clockHour == 0) 23 else clockHour - 1)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text("-", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = "%02d".format(displayHour12),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
            )
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color(0xFF1D3B2B) else Color(0xFFD3E4D7))
                    .clickable {
                        onClockHourChange((clockHour + 1) % 24)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text("+", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
            }
        }

        Text(":", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)

        // Minute steppers
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color(0xFF1D3B2B) else Color(0xFFD3E4D7))
                    .clickable {
                        onClockMinuteChange((clockMinute - 5 + 60) % 60)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text("-", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = "%02d".format(clockMinute),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
            )
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color(0xFF1D3B2B) else Color(0xFFD3E4D7))
                    .clickable {
                        onClockMinuteChange((clockMinute + 5) % 60)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text("+", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
            }
        }

        // AM/PM Toggle
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(if (isDark) Color(0xFF1E432F) else Color(0xFF245847))
                .clickable {
                    onClockHourChange(if (isPm) clockHour - 12 else clockHour + 12)
                }
                .padding(horizontal = 10.dp, vertical = 7.dp),
        ) {
            Text(
                text = if (isPm) "PM" else "AM",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
        }
    }

    Spacer(Modifier.height(14.dp))

    // Repeat until recited chips with Custom
    Text(
        text = "REPEAT IF NOT RECITED TODAY",
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Bold,
        color = if (isDark) Color(0xFF7FA890) else Color(0xFF4A725D),
        letterSpacing = 0.8.sp,
    )
    Spacer(Modifier.height(6.dp))
    Text(
        text = "If you have not yet completed today's portion for this track, Wird can gently re-remind you at intervals.",
        fontSize = 11.sp,
        color = colors.textSecondary,
        lineHeight = 15.sp,
    )
    Spacer(Modifier.height(8.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        listOf(
            0 to "Once",
            60 to "1 hr",
            120 to "2 hrs",
            180 to "3 hrs",
        ).forEach { (rep, label) ->
            val isSelected = !isCustomRepeat && repeatInterval == rep
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (isSelected) {
                            if (isDark) Color(0xFF86E39D) else Color(0xFF245847)
                        } else {
                            if (isDark) Color(0xFF1B2F23) else Color(0xFFE4EDE5)
                        }
                    )
                    .clickable {
                        onRepeatIntervalChange(rep)
                        onIsCustomRepeatChange(false)
                    }
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) {
                        if (isDark) Color(0xFF0C2417) else Color.White
                    } else {
                        colors.textSecondary
                    },
                )
            }
        }

        // Custom Repeat Chip
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (isCustomRepeat) {
                        if (isDark) Color(0xFF86E39D) else Color(0xFF245847)
                    } else {
                        if (isDark) Color(0xFF1B2F23) else Color(0xFFE4EDE5)
                    }
                )
                .clickable {
                    onIsCustomRepeatChange(true)
                    onRepeatIntervalChange((customRepeatText.toIntOrNull() ?: 45).coerceIn(5, 720))
                }
                .padding(vertical = 7.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Custom",
                fontSize = 11.sp,
                fontWeight = if (isCustomRepeat) FontWeight.Bold else FontWeight.Medium,
                color = if (isCustomRepeat) {
                    if (isDark) Color(0xFF0C2417) else Color.White
                } else {
                    colors.textSecondary
                },
            )
        }
    }

    // Custom repeat stepper when Custom is chosen
    if (isCustomRepeat) {
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (isDark) Color(0xFF102017) else Color(0xFFE5EDE6))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Repeat every",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                // A typed number of minutes, 5 to 720 (12 hours).
                androidx.compose.foundation.text.BasicTextField(
                    value = customRepeatText,
                    onValueChange = { text ->
                        val digits = text.filter { it.isDigit() }.take(3)
                        onCustomRepeatTextChange(digits)
                        digits.toIntOrNull()?.let { onRepeatIntervalChange(it.coerceIn(5, 720)) }
                    },
                    singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                    ),
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    ),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(colors.textPrimary),
                    modifier = Modifier
                        .width(64.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isDark) Color(0xFF1D3B2B) else Color(0xFFD3E4D7))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "minutes",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary,
                )
            }
        }
    }
}

/** The notification as it will look. */
@Composable
internal fun ReminderPreview(
    currentTrack: ReadingTrack,
    mode: ReminderMode,
    selectedPrayers: Set<Prayer>,
    offsetMinutes: Int,
    clockHour: Int,
    clockMinute: Int,
    repeatInterval: Int,
) {
    val colors = LocalWirdColors.current
    val isDark = colors.isDark

    // Notification Preview Card
    if (mode != ReminderMode.OFF) {
        Text(
            text = "NOTIFICATION PREVIEW",
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDark) Color(0xFF7FA890) else Color(0xFF4A725D),
            letterSpacing = 0.8.sp,
        )
        Spacer(Modifier.height(6.dp))

        val recitationPortionText = remember(currentTrack) { currentTrack.reminderText(java.time.LocalDate.now()) }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .border(
                    width = 1.dp,
                    color = if (isDark) Color(0xFF2C4A38) else Color(0xFFC8DEC9),
                    shape = RoundedCornerShape(12.dp),
                )
                .background(if (isDark) Color(0xFF0F1E16) else Color(0xFFF1F6F2))
                .padding(12.dp),
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color(0xFF86E39D) else Color(0xFF245847)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("W", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Your Daily Wird · ${currentTrack.name}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = recitationPortionText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary,
                )
                Spacer(Modifier.height(3.dp))
                val timingLabel = when (mode) {
                    ReminderMode.AFTER_PRAYERS -> {
                        val pList = selectedPrayers.sortedBy { it.ordinal }.joinToString(", ") { it.label }
                        "Scheduled $offsetMinutes min after $pList"
                    }
                    ReminderMode.CLOCK_TIME -> {
                        val repLabel = if (repeatInterval > 0) " · Repeats every ${repeatLabel(repeatInterval)} if unread" else ""
                        "Scheduled for %02d:%02d%s".format(
                            clockHour,
                            clockMinute,
                            repLabel,
                        )
                    }
                    ReminderMode.OFF -> ""
                }
                Text(
                    text = timingLabel,
                    fontSize = 10.5.sp,
                    color = colors.textSecondary,
                )
            }
        }
        Spacer(Modifier.height(18.dp))
    }
}
