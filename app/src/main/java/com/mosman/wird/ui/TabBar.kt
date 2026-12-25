package com.mosman.wird.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mosman.wird.ui.theme.LocalWirdColors

/**
 * The four tabs in the new look (PROFILE § 5bj, PLAN task 28).
 * Four tabs: Home · Qur'an · Companion · Wird.
 * Settings opens from the gear on Home.
 */
enum class WirdTab(val label: String) {
    HOME("Home"),
    QURAN("Qur'an"),
    COMPANION("Companion"),
    WIRD("Wird"),
}

/**
 * The bottom navigation bar for Wird's new look.
 * Fixed 4 tabs with pill-shaped active indicator, vector icons, and label.
 */
@Composable
fun WirdBottomBar(
    current: WirdTab,
    onPick: (WirdTab) -> Unit,
    tourSpots: TourSpots,
    modifier: Modifier = Modifier,
) {
    val colors = LocalWirdColors.current
    androidx.compose.material3.Surface(
        modifier = modifier
            .padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
            .fillMaxWidth(),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(32.dp),
        color = colors.card,
        shadowElevation = 10.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.rule),
    ) {
        // Four words share one line, so they stop growing at 1.3 times. Past that "Companion" breaks in two.
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(1.3f))) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WirdTab.entries.forEach { tab ->
                    val selected = tab == current
                    val icon = when (tab) {
                        WirdTab.HOME -> WirdIcons.Home
                        WirdTab.QURAN -> WirdIcons.Quran
                        WirdTab.COMPANION -> WirdIcons.Chat
                        WirdTab.WIRD -> WirdIcons.Leaf
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                when (tab) {
                                    WirdTab.QURAN -> Modifier.tourSpot(tourSpots, TourSpot.QURAN)
                                    WirdTab.COMPANION -> Modifier.tourSpot(tourSpots, TourSpot.COMPANION)
                                    else -> Modifier
                                },
                            )
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                            .clickable { onPick(tab) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 56.dp, height = 30.dp)
                                .background(
                                    color = if (selected) colors.chip else Color.Transparent,
                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(15.dp),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = tab.label,
                                tint = if (selected) colors.icon else colors.ink2,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        androidx.compose.foundation.layout.Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            color = if (selected) colors.ink else colors.ink2,
                            autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 11.sp, stepSize = 0.5.sp),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 4.dp),  // the rounded corner would clip it
                        )
                    }
                }
            }
        }
    }
}
