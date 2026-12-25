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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mosman.wird.domain.ReadingPlan
import com.mosman.wird.ui.theme.LocalWirdColors
import com.mosman.wird.ui.theme.clayCard
import com.mosman.wird.ui.theme.clayPill
import java.time.DayOfWeek

/*
 * Choosing a different amount for some days of the week.
 */

internal fun weeklyScheduleLabel(plan: ReadingPlan): String {
    val activeDays = DayOfWeek.entries.filter { plan.unitsOn(it) == plan.defaultUnits }
    if (activeDays.size == 7 || plan.weekdayUnits.isEmpty()) {
        return "Every day (${amountLabel(plan.defaultUnits).lowercase()})"
    }
    if (activeDays.isEmpty()) {
        return "Half a page every day"
    }
    val dayNames = activeDays.map { day ->
        when (day) {
            DayOfWeek.MONDAY -> "Mon"
            DayOfWeek.TUESDAY -> "Tue"
            DayOfWeek.WEDNESDAY -> "Wed"
            DayOfWeek.THURSDAY -> "Thu"
            DayOfWeek.FRIDAY -> "Fri"
            DayOfWeek.SATURDAY -> "Sat"
            DayOfWeek.SUNDAY -> "Sun"
        }
    }
    val daysStr = when {
        activeDays.size == 5 && activeDays.containsAll(listOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)) -> "Weekdays"
        activeDays.size == 2 && activeDays.containsAll(listOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)) -> "Weekends"
        else -> dayNames.joinToString(", ")
    }
    return "$daysStr (${amountLabel(plan.defaultUnits).lowercase()}) · Light on others"
}

@Composable
internal fun WeeklyScheduleDialog(
    plan: ReadingPlan,
    onPlan: (ReadingPlan) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalWirdColors.current
    val isDark = colors.isDark
    val initialActive = remember(plan) {
        val active = DayOfWeek.entries.filter { plan.unitsOn(it) == plan.defaultUnits }.toSet()
        if (active.isEmpty()) DayOfWeek.entries.toSet() else active
    }
    var activeDays by remember { mutableStateOf(initialActive) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.5f))
                .clickable(onClick = onDismiss)
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clayCard(
                        shape = RoundedCornerShape(28.dp),
                        backgroundColor = if (isDark) Color(0xFF14221B) else Color.White,
                        highlightColor = Color.White.copy(alpha = if (isDark) 0.1f else 0.95f),
                        shadowColor = Color.Black.copy(alpha = 0.35f),
                        elevation = 16.dp,
                    )
                    .clickable(enabled = false) {}
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
            ) {
                Column {
                    Text(
                        text = "Weekly reading schedule",
                        color = if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Select the days you read your full target (${amountLabel(plan.defaultUnits).lowercase()}). Unselected days receive a lighter half-page target so your habit stays steady without feeling overwhelmed.",
                        color = if (isDark) Color(0xFF8FA597) else Color(0xFF6A7C73),
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp,
                    )

                    Spacer(Modifier.height(18.dp))

                    // 7 Days chips in a row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        val days = listOf(
                            DayOfWeek.MONDAY to "M",
                            DayOfWeek.TUESDAY to "T",
                            DayOfWeek.WEDNESDAY to "W",
                            DayOfWeek.THURSDAY to "T",
                            DayOfWeek.FRIDAY to "F",
                            DayOfWeek.SATURDAY to "S",
                            DayOfWeek.SUNDAY to "S",
                        )
                        days.forEach { (day, letter) ->
                            val isSelected = day in activeDays
                            val chipBg = if (isSelected) {
                                Color(0xFF2D6B52)
                            } else {
                                if (isDark) Color(0xFF1B2E24) else Color(0xFFEDE8DD)
                            }
                            val chipFg = if (isSelected) {
                                Color.White
                            } else {
                                if (isDark) Color(0xFF8FA597) else Color(0xFF6A7C73)
                            }

                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(chipBg)
                                    .clickable {
                                        activeDays = if (isSelected) {
                                            if (activeDays.size > 1) activeDays - day else activeDays
                                        } else {
                                            activeDays + day
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = letter,
                                    color = chipFg,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Presets
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val allDays = DayOfWeek.entries.toSet()
                        val weekdays = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)
                        val weekends = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)

                        PresetPill(
                            title = "All 7 Days",
                            selected = activeDays == allDays,
                            isDark = isDark,
                            onClick = { activeDays = allDays },
                            modifier = Modifier.weight(1f),
                        )
                        PresetPill(
                            title = "Weekdays",
                            selected = activeDays == weekdays,
                            isDark = isDark,
                            onClick = { activeDays = weekdays },
                            modifier = Modifier.weight(1f),
                        )
                        PresetPill(
                            title = "Weekends",
                            selected = activeDays == weekends,
                            isDark = isDark,
                            onClick = { activeDays = weekends },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    // Summary
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isDark) Color(0xFF192C23) else Color(0xFFF3EFE6))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                    ) {
                        val lightDaysCount = 7 - activeDays.size
                        val summaryText = if (lightDaysCount == 0) {
                            "Full target (${amountLabel(plan.defaultUnits).lowercase()}) every single day."
                        } else {
                            "${activeDays.size} full days (${amountLabel(plan.defaultUnits).lowercase()}) · $lightDaysCount lighter days (half page)."
                        }
                        Text(
                            text = summaryText,
                            color = if (isDark) Color(0xFF93DB7A) else Color(0xFF2D6B52),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }

                    Spacer(Modifier.height(20.dp))

                    // Cancel & Save buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "CANCEL",
                            color = if (isDark) Color(0xFF8FA597) else Color(0xFF4B5551),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable(onClick = onDismiss)
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clayPill(
                                    backgroundColor = Color(0xFF2D6B52),
                                    elevation = 3.dp,
                                )
                                .clickable {
                                    val newWeekdayUnits = if (activeDays.size == 7) {
                                        emptyMap()
                                    } else {
                                        (DayOfWeek.entries - activeDays).associateWith { 1 }
                                    }
                                    onPlan(plan.copy(weekdayUnits = newWeekdayUnits))
                                    onDismiss()
                                }
                                .padding(horizontal = 20.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "SAVE",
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

@Composable
private fun PresetPill(
    title: String,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clayPill(
                backgroundColor = if (selected) Color(0xFF2D6B52) else (if (isDark) Color(0xFF1B2E24) else Color(0xFFEDE8DD)),
                elevation = if (selected) 2.dp else 1.dp,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = title,
            maxLines = 1,
            autoSize = shrinkToFit(11.sp),
            color = if (selected) Color.White else (if (isDark) Color(0xFF8FA597) else Color(0xFF6A7C73)),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
