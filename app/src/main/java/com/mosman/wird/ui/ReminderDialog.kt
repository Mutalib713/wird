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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Notifications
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mosman.wird.data.decodeSchedule
import com.mosman.wird.domain.NudgeSchedule
import com.mosman.wird.domain.Prayer
import com.mosman.wird.domain.ReadingTrack
import com.mosman.wird.ui.theme.LocalWirdColors
import com.mosman.wird.ui.theme.clayCard
import com.mosman.wird.ui.theme.clayPill
import java.time.LocalTime

internal enum class ReminderMode {
    AFTER_PRAYERS,
    CLOCK_TIME,
    OFF
}

/**
 * Prompt dialog shown immediately upon creating a new reading track,
 * allowing the user to either customize its notification schedule right away
 * or keep the current default schedule.
 */
@Composable
fun TrackReminderPromptDialog(
    track: ReadingTrack,
    onCustomize: () -> Unit,
    onKeepCurrent: () -> Unit,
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
                .padding(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clayCard(
                        backgroundColor = if (isDark) Color(0xFF14241C) else Color(0xFFFAF7EE),
                        shape = RoundedCornerShape(24.dp),
                        elevation = 6.dp,
                    )
                    .clickable(enabled = false) {}
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color(0xFF1C3A29) else Color(0xFFD6EDE0)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = null,
                            tint = if (isDark) Color(0xFF86E39D) else Color(0xFF245847),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Reminders for ${track.name}",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Track created! Would you like to customize notification reminders for this track or keep your current schedule?",
                        fontSize = 12.5.sp,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(20.dp))

                    // Customize Button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clayPill(
                                backgroundColor = if (isDark) Color(0xFF1E4531) else Color(0xFF245847),
                                elevation = 3.dp,
                            )
                            .clickable(onClick = onCustomize)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Customize Notification",
                            textAlign = TextAlign.Center,
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // Keep Current Button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isDark) Color(0xFF162A1F) else Color(0xFFE4EDE5))
                            .clickable(onClick = onKeepCurrent)
                            .padding(horizontal = 16.dp, vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Keep Current Schedule",
                            textAlign = TextAlign.Center,
                            color = colors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Advanced tactile modal dialog for configuring per-track reminders.
 *
 * Supports:
 * - Switching tracks directly at the top.
 * - Multi-prayer selection with 10, 15, 30 min presets and Custom minutes.
 * - Fixed clock time with Once, 1 hr, 2 hrs, 3 hrs presets and Custom hours repeat nag.
 * - Silence mode (Off).
 * - Real-time notification preview card showing the exact Surah and Ayahs to recite.
 */
@Composable
fun AdvancedReminderDialog(
    initialTrack: ReadingTrack,
    allTracks: List<ReadingTrack>,
    initialSchedule: NudgeSchedule,
    onSave: (ReadingTrack, NudgeSchedule) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val colors = LocalWirdColors.current
    val isDark = colors.isDark

    var currentTrack by remember { mutableStateOf(initialTrack) }

    // Resolve active schedule for currentTrack
    var trackSchedule by remember(currentTrack.id) {
        mutableStateOf(currentTrack.reminderScheduleRaw?.let(::decodeSchedule) ?: initialSchedule)
    }

    var mode by remember(trackSchedule) {
        mutableStateOf(
            when (trackSchedule) {
                is NudgeSchedule.AfterPrayers, is NudgeSchedule.AfterPrayer -> ReminderMode.AFTER_PRAYERS
                is NudgeSchedule.AtClockTime -> ReminderMode.CLOCK_TIME
                is NudgeSchedule.Off -> ReminderMode.OFF
            }
        )
    }

    // After Prayers state
    var selectedPrayers by remember(trackSchedule) {
        mutableStateOf(
            when (val s = trackSchedule) {
                is NudgeSchedule.AfterPrayers -> s.prayers
                is NudgeSchedule.AfterPrayer -> setOf(s.prayer)
                else -> setOf(Prayer.FAJR, Prayer.MAGHRIB)
            }
        )
    }
    var offsetMinutes by remember(trackSchedule) {
        mutableIntStateOf(
            when (val s = trackSchedule) {
                is NudgeSchedule.AfterPrayers -> s.offsetMinutes
                is NudgeSchedule.AfterPrayer -> s.offsetMinutes
                else -> 15
            }
        )
    }
    var isCustomOffset by remember(trackSchedule) {
        mutableStateOf(offsetMinutes !in listOf(10, 15, 30))
    }

    // Clock Time state
    var clockHour by remember(trackSchedule) {
        mutableIntStateOf(
            when (val s = trackSchedule) {
                is NudgeSchedule.AtClockTime -> s.time.hour
                else -> 14 // 2:00 PM
            }
        )
    }
    var clockMinute by remember(trackSchedule) {
        mutableIntStateOf(
            when (val s = trackSchedule) {
                is NudgeSchedule.AtClockTime -> s.time.minute
                else -> 0
            }
        )
    }
    var repeatInterval by remember(trackSchedule) {
        mutableIntStateOf(
            when (val s = trackSchedule) {
                is NudgeSchedule.AtClockTime -> s.repeatIntervalMinutes
                else -> 0
            }
        )
    }
    var isCustomRepeat by remember(trackSchedule) {
        mutableStateOf(repeatInterval !in listOf(0, 60, 120, 180))
    }
    // What the reader types for a custom repeat, in minutes.
    var customRepeatText by remember(trackSchedule) {
        mutableStateOf(if (repeatInterval > 0) repeatInterval.toString() else "45")
    }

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
                        backgroundColor = if (isDark) Color(0xFF14241C) else Color(0xFFFAF7EE),
                        shape = RoundedCornerShape(24.dp),
                        elevation = 6.dp,
                    )
                    .clickable(enabled = false) {}
                    .padding(20.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                ) {
                    // Header with Bell Icon and Close
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (isDark) Color(0xFF1C3A29) else Color(0xFFD6EDE0)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = null,
                                    tint = if (isDark) Color(0xFF86E39D) else Color(0xFF245847),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Track Reminders",
                                    color = colors.textPrimary,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "Independent notification schedule",
                                    color = colors.textSecondary,
                                    fontSize = 11.5.sp,
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(if (isDark) Color(0xFF1E3326) else Color(0xFFE4EDE5))
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    ReminderTrackPicker(
                        allTracks = allTracks,
                        initialSchedule = initialSchedule,
                        currentTrack = currentTrack,
                        onCurrentTrackChange = { currentTrack = it },
                        onTrackScheduleChange = { trackSchedule = it },
                        onModeChange = { mode = it },
                    )

                    ReminderModePicker(
                        mode = mode,
                        onModeChange = { mode = it },
                    )

                    when (mode) {
                        ReminderMode.AFTER_PRAYERS -> AfterPrayersOptions(
                            selectedPrayers = selectedPrayers,
                            offsetMinutes = offsetMinutes,
                            isCustomOffset = isCustomOffset,
                            onSelectedPrayersChange = { selectedPrayers = it },
                            onOffsetMinutesChange = { offsetMinutes = it },
                            onIsCustomOffsetChange = { isCustomOffset = it },
                        )

                        ReminderMode.CLOCK_TIME -> ClockTimeOptions(
                            clockHour = clockHour,
                            clockMinute = clockMinute,
                            repeatInterval = repeatInterval,
                            isCustomRepeat = isCustomRepeat,
                            customRepeatText = customRepeatText,
                            onClockHourChange = { clockHour = it },
                            onClockMinuteChange = { clockMinute = it },
                            onRepeatIntervalChange = { repeatInterval = it },
                            onIsCustomRepeatChange = { isCustomRepeat = it },
                            onCustomRepeatTextChange = { customRepeatText = it },
                        )

                        ReminderMode.OFF -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isDark) Color(0xFF1B261F) else Color(0xFFE8EFEA))
                                    .padding(14.dp),
                            ) {
                                Text(
                                    text = "Reminders are paused for '${currentTrack.name}'. You will not receive any daily notifications for this track.",
                                    fontSize = 12.sp,
                                    color = colors.textSecondary,
                                    lineHeight = 17.sp,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    ReminderPreview(
                        currentTrack = currentTrack,
                        mode = mode,
                        selectedPrayers = selectedPrayers,
                        offsetMinutes = offsetMinutes,
                        clockHour = clockHour,
                        clockMinute = clockMinute,
                        repeatInterval = repeatInterval,
                    )

                    // Save / Apply Button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clayPill(
                                backgroundColor = if (isDark) Color(0xFF1E4531) else Color(0xFF245847),
                                elevation = 3.dp,
                            )
                            .clickable {
                                val computedSchedule: NudgeSchedule = when (mode) {
                                    ReminderMode.AFTER_PRAYERS -> {
                                        val finalPrayers = if (selectedPrayers.isEmpty()) setOf(Prayer.MAGHRIB) else selectedPrayers
                                        NudgeSchedule.AfterPrayers(finalPrayers, offsetMinutes)
                                    }
                                    ReminderMode.CLOCK_TIME -> {
                                        val validTime = LocalTime.of(clockHour.coerceIn(0, 23), clockMinute.coerceIn(0, 59))
                                        NudgeSchedule.AtClockTime(validTime, repeatInterval)
                                    }
                                    ReminderMode.OFF -> NudgeSchedule.Off
                                }
                                onSave(currentTrack, computedSchedule)
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Save Reminder Schedule",
                            textAlign = TextAlign.Center,
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
