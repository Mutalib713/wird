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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import com.mosman.wird.R
import com.mosman.wird.domain.ReadingTrack
import com.mosman.wird.ui.theme.LocalWirdColors
import java.time.LocalDate
import java.time.LocalTime
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField

/*
 * The top of Home.
 */

/** The mosque photo, the greeting, Settings, and the button that switches track. */
@Composable
internal fun HomeHeader(
    readerName: String?,
    activeTrack: ReadingTrack?,
    onOpenSettings: () -> Unit,
    tourSpots: TourSpots,
    today: LocalDate,
    onSwitchTrack: () -> Unit,
) {
    val colors = LocalWirdColors.current
    val isDark = colors.isDark
    val currentHour = remember { LocalTime.now().hour }
    val photoRes = if (isDark || currentHour >= 18 || currentHour < 5) {
        R.drawable.header_sunset
    } else {
        R.drawable.header_day
    }
    val hijriText = remember(today) { dateLine(today) }

    // Photographic Mosque Header (Ghana National Mosque)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp),
    ) {
        Image(
            painter = painterResource(id = photoRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Veil gradient: warm cream in light mode, deep slate green in dark mode
        val veilBrush = remember(isDark) {
            if (isDark) {
                Brush.horizontalGradient(
                    0.0f to Color(0xDC182724),
                    0.50f to Color(0x80182724),
                    0.82f to Color(0x14182724),
                    1.0f to Color.Transparent,
                )
            } else {
                Brush.horizontalGradient(
                    0.0f to Color(0xF2F7F0DC),
                    0.45f to Color(0xA6F7F0DC),
                    0.78f to Color(0x10F7F0DC),
                    1.0f to Color.Transparent,
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(veilBrush),
        )

        // Fade to bottom field ground
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        1.0f to colors.field,
                    )
                ),
        )

        // Greeting content — lowered with generous top padding
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = 20.dp, top = 36.dp, end = 68.dp),
        ) {
            // With no name given, the greeting stands alone. It used to call them "Reader".
            val name = readerName?.takeIf { it.isNotBlank() }
            if (name != null) {
                Text(
                    text = "Assalamu Alaikum,",
                    fontSize = 15.sp,
                    color = colors.ink2,
                )
                Spacer(Modifier.height(2.dp))
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = name ?: "Assalamu Alaikum",
                    style = TextStyle(
                        fontFamily = FontFamily.Serif,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.ink,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = WirdIcons.Leaf,
                    contentDescription = null,
                    tint = colors.action,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = hijriText,
                fontSize = 13.sp,
                color = colors.ink2,
            )
        }

        // Settings gear button at top right
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 8.dp, end = 16.dp)
                .size(46.dp)
                .clip(CircleShape)
                .background(colors.card.copy(alpha = 0.85f))
                .clickable { onOpenSettings() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = WirdIcons.Gear,
                contentDescription = "Settings",
                tint = colors.ink,
                modifier = Modifier.size(22.dp),
            )
        }

        // Track chip button at bottom left
        Card(
            onClick = onSwitchTrack,
            shape = RoundedCornerShape(23.dp),
            colors = CardDefaults.cardColors(containerColor = colors.card),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, bottom = 10.dp)
                .height(46.dp)
                .tourSpot(tourSpots, TourSpot.TRACK),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(colors.chip, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = WirdIcons.Quran,
                        contentDescription = null,
                        tint = colors.action,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = activeTrack?.name ?: "Daily Reading",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = WirdIcons.ChevronDown,
                    contentDescription = "Switch Track",
                    tint = colors.ink2,
                    modifier = Modifier.size(16.dp),
                )
            }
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
