package com.mosman.wird.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mosman.wird.domain.ReadingTrack
import com.mosman.wird.ui.theme.LocalWirdColors
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField

/*
 * The top of Home.
 */

/** The lake, the greeting, Settings, and the button that switches track. */
@Composable
internal fun HomeHeader(
    readerName: String?,
    activeTrack: ReadingTrack?,
    onOpenSettings: () -> Unit,
    tourSpots: TourSpots,
    today: LocalDate,
    onSwitchTrack: () -> Unit,
) {
    Box(Modifier.fillMaxWidth()) {
        LakePicture()
        // At least this tall, so the track button sits on the water. With large text it grows instead of overlapping.
        Column(Modifier.heightIn(min = 254.dp), verticalArrangement = Arrangement.SpaceBetween) {
            LakeGreeting(readerName, date = remember(today) { dateLine(today) })
            TrackButton(
                name = activeTrack?.name ?: "Daily Reading",
                onClick = onSwitchTrack,
                modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 16.dp).tourSpot(tourSpots, TourSpot.TRACK),
            )
        }
        SettingsButton(onOpenSettings, Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 8.dp, end = 16.dp))
    }
}

@Composable
private fun SettingsButton(onClick: () -> Unit, modifier: Modifier) {
    val colors = LocalWirdColors.current
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(colors.card.copy(alpha = 0.85f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(WirdIcons.Gear, contentDescription = "Settings", tint = colors.ink, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun TrackButton(name: String, onClick: () -> Unit, modifier: Modifier) {
    val colors = LocalWirdColors.current
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(23.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.heightIn(min = 46.dp),
    ) {
        Row(
            modifier = Modifier.heightIn(min = 46.dp).padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(28.dp).background(colors.chip, CircleShape), contentAlignment = Alignment.Center) {
                Icon(WirdIcons.Quran, contentDescription = null, tint = colors.icon, modifier = Modifier.size(16.dp))
            }
            Text(
                text = name,
                modifier = Modifier.weight(1f, fill = false),
                color = colors.ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(WirdIcons.ChevronDown, contentDescription = "Switch Track", tint = colors.ink2, modifier = Modifier.size(16.dp))
        }
    }
}

/** Today in words, with the Hijri date when the phone can work it out. */
private fun dateLine(today: LocalDate): String {
    return try {
        val hijri = HijrahDate.from(today)
        val dayName = today.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault())
        val day = hijri.get(ChronoField.DAY_OF_MONTH)
        val monthName = when (hijri.get(ChronoField.MONTH_OF_YEAR)) {
            1 -> "Muḥarram"
            2 -> "Ṣafar"
            3 -> "Rabīʿ al-Awwal"
            4 -> "Rabīʿ al-Thānī"
            5 -> "Jumādā al-Ūlā"
            6 -> "Jumādā al-Ākhirah"
            7 -> "Rajab"
            8 -> "Shaʿbān"
            9 -> "Ramaḍān"
            10 -> "Shawwāl"
            11 -> "Dhū al-Qaʿdah"
            12 -> "Dhū al-Ḥijjah"
            else -> "Hijri"
        }
        val year = hijri.get(ChronoField.YEAR)
        "$dayName · $day $monthName $year"
    } catch (_: Exception) {
        val formatter = DateTimeFormatter.ofPattern("EEEE · d MMMM yyyy")
        today.format(formatter)
    }
}
