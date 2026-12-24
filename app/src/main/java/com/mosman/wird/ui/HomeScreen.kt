package com.mosman.wird.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mosman.wird.domain.Assignment
import com.mosman.wird.domain.DayLog
import com.mosman.wird.domain.Method
import com.mosman.wird.domain.ReadingTrack
import com.mosman.wird.domain.TrackScheduleMode
import com.mosman.wird.domain.Progress
import com.mosman.wird.ui.theme.LocalWirdColors
import com.mosman.wird.ui.theme.SetStatusBarAppearance
import java.time.LocalDate

/**
 * Home — the shape of a day.
 *
 * **Rebuilt 2026-08-19 from Mutalib's own comps**, four images with an explicit instruction
 * per image: image 1 is the base, image 2 gives the greeting and the check-in, image 3 gives
 * the numbers, and anything he did not name comes from image 1. His two rulings before a line
 * was written: **the pinned teal stays**, and the comps' warm cream ground and tinted tiles
 * come across. See PROFILE.md § 6e.
 *
 * **§ 5o's rule survives the restyle, in a different costume.** That port failed because it
 * read the design's *strings* and reproduced their order while losing everything that held
 * them apart. The rule it produced — *sections are separated by edges, not by empty space* —
 * still governs here. What changed is which edge: the old screen closed a section with a
 * full-bleed hairline, and the comps close each one inside its own bordered plate. Both are
 * edges. Neither is a gap.
 *
 * ⚠ **The tint on a plate is not the edge.** Measured before building: every tile fill in
 * § 6e is 1.01-1.05:1 against the card behind it, which is nothing at all. A tinted plate
 * with no border is an invisible plate. So every plate here carries a hairline, and every
 * tile carries a hairline plus a coloured icon — the icon is what actually distinguishes them.
 *
 * **Not taken from the comps, deliberately:** their bottom tab bar and their top-right gear.
 * His instruction, and it matches where those already live — § 5t put three tabs at the top
 * and Settings behind the overflow, so porting the comps' chrome would have shipped both twice.
 */
@Composable
fun HomeScreen(
    assignment: Assignment,
    /** The ayah a page portion starts at, when that is not the top of the page. */
    portionStart: Pair<Int, Int>?,
    progress: Progress?,
    doneMethod: Method?,
    recent: List<DayLog>,
    onOpenPage: () -> Unit,
    modifier: Modifier = Modifier,
    readerName: String? = null,
    onMarkRead: () -> Unit = {},
    onUndoMarkRead: (() -> Unit)? = null,
    onNavigateTab: (WirdTab) -> Unit = {},
    onOpenSurahs: () -> Unit = {},
    onOpenProgress: () -> Unit = { onNavigateTab(WirdTab.WIRD) },
    onOpenBookmarks: () -> Unit = {},
    activeTrack: ReadingTrack? = null,
    allTracks: List<ReadingTrack> = emptyList(),
    scheduleMode: TrackScheduleMode = TrackScheduleMode.AUTOMATIC,
    onSelectTrack: (ReadingTrack) -> Unit = {},
    onToggleScheduleMode: () -> Unit = {},
    onOpenSettings: (SettingsDialog?) -> Unit = {},
    tourSpots: TourSpots = remember { TourSpots() },
    scrollState: androidx.compose.foundation.ScrollState = androidx.compose.foundation.rememberScrollState(),
    today: LocalDate = LocalDate.now(),
) {
    val colors = LocalWirdColors.current
    val isDark = colors.isDark
    SetStatusBarAppearance(isLightBackground = !isDark)

    var showSwitchTrackSheet by remember { mutableStateOf(false) }

    val effectiveTracks = allTracks

    if (showSwitchTrackSheet) {
        SwitchTrackSheet(
            activeTrack = activeTrack,
            allTracks = effectiveTracks,
            scheduleMode = scheduleMode,
            onSelectTrack = {
                onSelectTrack(it)
                showSwitchTrackSheet = false
            },
            onToggleScheduleMode = onToggleScheduleMode,
            onCreateTrack = {
                showSwitchTrackSheet = false
                onOpenSettings(SettingsDialog.EDIT_TRACK)
            },
            onDismiss = { showSwitchTrackSheet = false },
        )
    }

    val dueTracks = remember(effectiveTracks, today) { effectiveTracks.filter { it.isDueToday(today) } }
    val doneTracksCount = dueTracks.count { it.isCompletedToday(today) }
    val totalDueTracksCount = dueTracks.size.coerceAtLeast(1)
    val donePct = ((doneTracksCount.toFloat() / totalDueTracksCount) * 100).toInt().coerceIn(0, 100)

    val isDone = doneMethod != null || activeTrack?.isCompletedToday(today) == true

    Box(modifier = modifier.fillMaxSize().background(colors.field)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState),
        ) {
            HomeHeader(
                readerName = readerName,
                activeTrack = activeTrack,
                onOpenSettings = { onOpenSettings(null) },
                tourSpots = tourSpots,
                today = today,
                onSwitchTrack = { showSwitchTrackSheet = true },
            )

            // Cards stack
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                TodayCard(
                    assignment = assignment,
                    portionStart = portionStart,
                    progress = progress,
                    doneMethod = doneMethod,
                    onOpenPage = onOpenPage,
                    onMarkRead = onMarkRead,
                    onUndoMarkRead = onUndoMarkRead,
                    tourSpots = tourSpots,
                    today = today,
                    dueTracks = dueTracks,
                    doneTracksCount = doneTracksCount,
                    totalDueTracksCount = totalDueTracksCount,
                    donePct = donePct,
                    isDone = isDone,
                )

                JourneyCard(
                    progress = progress,
                    recent = recent,
                    onOpenProgress = onOpenProgress,
                    modifier = Modifier.tourSpot(tourSpots, TourSpot.JOURNEY),
                )

                QuickAccess(
                    onOpenQuran = { onNavigateTab(WirdTab.QURAN) },
                    onOpenSurahs = onOpenSurahs,
                    onOpenBookmarks = onOpenBookmarks,
                    onOpenHistory = onOpenProgress,
                )

                // Bottom spacer for navigation bar clearance
                Spacer(Modifier.height(88.dp))
            }
        }
    }
}

// ---- words ----
