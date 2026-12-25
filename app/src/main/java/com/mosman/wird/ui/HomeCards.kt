package com.mosman.wird.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mosman.wird.R
import com.mosman.wird.domain.Assignment
import com.mosman.wird.domain.DayLog
import com.mosman.wird.domain.Method
import com.mosman.wird.domain.Progress
import com.mosman.wird.domain.ReadingTrack
import com.mosman.wird.domain.amountLabel
import com.mosman.wird.domain.doneTodayLabel
import com.mosman.wird.domain.title
import com.mosman.wird.ui.theme.LocalWirdColors
import java.time.LocalDate

/*
 * The cards on Home, top to bottom.
 */

/** Today's portion: what it is, how long it takes, and the two ways to finish it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TodayCard(
    assignment: Assignment,
    portionStart: Pair<Int, Int>?,
    progress: Progress?,
    doneMethod: Method?,
    onOpenPage: () -> Unit,
    onMarkRead: () -> Unit,
    onUndoMarkRead: (() -> Unit)?,
    tourSpots: TourSpots,
    today: LocalDate,
    dueTracks: List<ReadingTrack>,
    doneTracksCount: Int,
    totalDueTracksCount: Int,
    donePct: Int,
    isDone: Boolean,
) {
    val colors = LocalWirdColors.current
    val isDark = colors.isDark

    // TODAY'S WIRD CARD
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.rule),
        modifier = Modifier.fillMaxWidth().tourSpot(tourSpots, TourSpot.PORTION),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Title and streak. The streak drops to its own line when large text leaves no room beside the title.
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = WirdIcons.Crescent,
                        contentDescription = null,
                        tint = colors.icon,
                        modifier = Modifier.size(17.dp),
                    )
                    Text(
                        text = "Today's Wird",
                        style = TextStyle(
                            fontFamily = FontFamily.Serif,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.ink,
                        ),
                    )
                }
                val streak = progress?.currentStreak ?: 0
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isDark) Color(0xFF261D14) else Color(0xFFFBF4EA))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_fire_emoji),
                            contentDescription = "Streak",
                            modifier = Modifier.size(18.dp),
                        )
                        Column {
                            Text(
                                text = streak.toString(),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.ink,
                                lineHeight = 16.sp,
                            )
                            Text(
                                text = "day streak",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.ink2,
                                lineHeight = 11.sp,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Portion text
            Text(
                text = assignment.title(portionStart),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = colors.ink,
            )

            Spacer(Modifier.height(2.dp))

            // Page text
            val pStart = assignment.startPage
            val pEnd = assignment.endPage
            val pageLine = if (pStart == pEnd) "Page $pStart" else "Page $pStart → Page $pEnd"
            Text(
                text = pageLine,
                fontSize = 13.sp,
                color = colors.ink2,
            )

            Spacer(Modifier.height(10.dp))

            // How much it is
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.field)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = WirdIcons.Quran,
                        contentDescription = null,
                        tint = colors.ink2,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = assignment.amountLabel(),
                        fontSize = 12.sp,
                        color = colors.ink,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Progress bar row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = doneTodayLabel(doneTracksCount, dueTracks.size),
                    modifier = Modifier.weight(1f),
                    fontSize = 12.sp,
                    color = colors.ink2,
                )
                Text(
                    text = "$donePct%",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.ink2,
                )
            }

            Spacer(Modifier.height(6.dp))

            // Progress track
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(colors.field),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (totalDueTracksCount > 0) (doneTracksCount.toFloat() / totalDueTracksCount).coerceIn(0f, 1f) else 0f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(colors.action),
                )
            }

            // Done line with Undo if completed
            if (isDone) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .background(colors.action, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = WirdIcons.Check,
                            contentDescription = null,
                            tint = colors.onAction,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (doneMethod == Method.RECITED) "Recited today" else "Marked as read",
                        fontSize = 15.sp,
                        color = colors.ink,
                    )
                    Spacer(Modifier.weight(1f))
                    onUndoMarkRead?.let { undo ->
                        TextButton(
                            onClick = undo,
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "Undo",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.action,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // The two ways to finish. Both as tall as the taller one, when large text puts the words on two lines.
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).tourSpot(tourSpots, TourSpot.FINISH),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Never "Verify": the check can't promise that (PROFILE § 5be).
                PrimaryButton("Recite & Review", onOpenPage, Modifier.weight(1.3f).fillMaxHeight(), icon = WirdIcons.Mic)
                if (!isDone) QuietButton("Mark Done", onMarkRead, Modifier.weight(1f).fillMaxHeight(), icon = WirdIcons.Check)
            }
        }
    }
}

/** The streak, the days read and how often they were recited. */
@Composable
internal fun JourneyCard(
    progress: Progress?,
    recent: List<DayLog>,
    onOpenProgress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalWirdColors.current

    // YOUR JOURNEY CARD
    val totalDaysRead = progress?.totalDaysRead ?: 0
    val recitedDays = recent.count { it.method == Method.RECITED }
    val reciteRate = if (totalDaysRead > 0) ((recitedDays.toFloat() / totalDaysRead) * 100).toInt().coerceIn(0, 100) else 0

    Card(
        onClick = onOpenProgress,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.rule),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(colors.disc, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = WirdIcons.Compass,
                            contentDescription = null,
                            tint = colors.icon,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Text(
                        text = "Your Journey",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.ink,
                    )
                }
                Icon(
                    imageVector = WirdIcons.ChevronRight,
                    contentDescription = null,
                    tint = colors.ink2,
                    modifier = Modifier.size(18.dp),
                )
            }

            Spacer(Modifier.height(14.dp))

            val streak = progress?.currentStreak ?: 0

            Row(modifier = Modifier.fillMaxWidth()) {
                JourneyFigure("$streak", "Day streak", Modifier.weight(1f)) {
                    Image(
                        painter = painterResource(R.drawable.ic_fire_emoji),
                        contentDescription = "Streak",
                        modifier = Modifier.size(17.dp),
                    )
                }
                JourneyDivider(Modifier.align(Alignment.CenterVertically))
                JourneyFigure("$totalDaysRead", "Total days", Modifier.weight(1f).padding(start = 10.dp)) {
                    Icon(
                        imageVector = WirdIcons.Calendar,
                        contentDescription = null,
                        tint = colors.icon,
                        modifier = Modifier.size(14.dp),
                    )
                }
                JourneyDivider(Modifier.align(Alignment.CenterVertically))
                JourneyFigure("$reciteRate%", "Recite rate", Modifier.weight(1f).padding(start = 10.dp)) {
                    Icon(
                        imageVector = WirdIcons.Award,
                        contentDescription = null,
                        tint = colors.icon,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun JourneyFigure(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
) {
    val colors = LocalWirdColors.current
    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .background(colors.disc, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                icon()
            }
            Text(
                text = value,
                maxLines = 1,
                autoSize = shrinkToFit(19.sp),
                fontSize = 19.sp,
                // Fixed, so a figure that had to shrink still lines up with the ones beside it.
                lineHeight = 23.sp,
                fontWeight = FontWeight.Bold,
                color = colors.ink,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = colors.ink2,
        )
    }
}

@Composable
private fun JourneyDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .width(1.dp)
            .height(36.dp)
            .background(LocalWirdColors.current.rule),
    )
}

/** Four shortcuts under the cards. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun QuickAccess(
    onOpenQuran: () -> Unit,
    onOpenSurahs: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
) {
    Text(
        text = "Quick access",
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium,
        color = LocalWirdColors.current.ink,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
    )

    // Four across, or two by two when large text would break "Bookmarks" in the middle.
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        maxItemsInEachRow = if (isBigText()) 2 else 4,
    ) {
        QuickTile("Qur'an", WirdIcons.Quran, onOpenQuran, Modifier.weight(1f))
        QuickTile("Sūrahs", WirdIcons.Sheet, onOpenSurahs, Modifier.weight(1f))
        QuickTile("Bookmarks", WirdIcons.Bookmark, onOpenBookmarks, Modifier.weight(1f))
        QuickTile("History", WirdIcons.History, onOpenHistory, Modifier.weight(1f))
    }
}

@Composable
private fun QuickTile(label: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalWirdColors.current
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.rule),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(min = 84.dp).padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(colors.disc, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.icon,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.height(5.dp))
            Text(
                text = label,
                autoSize = shrinkToFit(12.sp),
                maxLines = 1,
                color = colors.ink2,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}
