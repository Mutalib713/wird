package com.mosman.wird.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.mosman.wird.audio.AudioState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.TextStyle
import com.mosman.wird.domain.Mushaf
import com.mosman.wird.domain.Surah
import com.mosman.wird.ui.theme.LocalWirdColors
import com.mosman.wird.ui.theme.Scale

/*
 * The bar that appears over the reading page when it is tapped, and the way back to today.
 */

/**
 * Where you are, and the ways out. Hidden until asked for; closes once you have chosen.
 *
 * Shaped after the app Mutalib actually reads in: the place you are on the left as a name
 * and a page, the actions as icons on the right. Icons rather than words *here* because
 * the bar now has a title to carry — two lines of prose plus two more of buttons would be
 * a paragraph sitting on a Qur'an page.
 *
 * "Today's portion" keeps its words. It is the one action that needs explaining, it only
 * appears when you have wandered off, and no glyph means "back to the bit you were
 * supposed to read".
 */
@Composable
internal fun ChromeBar(
    surah: String,
    page: Int,
    juz: Int,
    progress: com.mosman.wird.domain.Progress?,
    offToday: Boolean,
    isWirdSession: Boolean = true,
    onBrowseSurahs: (() -> Unit)? = null,
    onSettings: () -> Unit,
    audio: AudioState,
    onListen: () -> Unit,
    reciter: String = "",
    onChangeReciter: () -> Unit = {},
    dark: Boolean,
    onNightMode: () -> Unit,
    onBack: () -> Unit,
    translation: Boolean,
    onToggleTranslation: () -> Unit,
    bookmarked: Boolean,
    onToggleBookmark: () -> Unit,
    selectedSources: List<com.mosman.wird.data.TranslationSource> = com.mosman.wird.data.TranslationSource.entries,
    onSelectSources: (List<com.mosman.wird.data.TranslationSource>) -> Unit = {},
    onOpenTranslationDialog: () -> Unit = {},
    onSearch: (() -> Unit)? = null,
) {
    val colors = LocalWirdColors.current
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surfaceRaised)
            .safeDrawingPadding()
            .padding(horizontal = Scale.space3, vertical = Scale.space2),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Back button to return to Sūrahs or previous screen
        IconButton(
            onClick = onBack,
            modifier = Modifier.size(40.dp),
        ) {
            Icon(
                imageVector = WirdIcons.Back,
                contentDescription = "Back",
                tint = colors.onSurfaceRaised,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(4.dp))

        // Center: Surah title, page & juz, progress streak
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (surah.isNotEmpty()) "Surah $surah" else "Surah",
                color = colors.onSurfaceRaised,
                style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold),
            )
            Text(
                text = if (isWirdSession) {
                    if (offToday) {
                        if (juz > 0) "Page $page, Juz' $juz" else "Page $page"
                    } else {
                        if (juz > 0) "Today's Wird · Page $page, Juz' $juz" else "Today's Wird · Page $page"
                    }
                } else {
                    if (juz > 0) "Page $page, Juz' $juz" else "Page $page"
                },
                color = colors.onSurfaceRaised.copy(alpha = 0.75f),
                style = TextStyle(fontSize = 12.sp),
            )
            progress?.takeIf { isWirdSession && it.totalDaysRead > 0 }?.let { p ->
                Text(
                    text = streakLine(p),
                    color = colors.onSurfaceRaised,
                    style = TextStyle(fontSize = Scale.caption),
                )
            }
            audioLine(audio)?.let {
                Text(
                    text = it,
                    color = colors.onSurfaceRaised,
                    style = TextStyle(fontSize = Scale.caption),
                )
            }
        }

        // Right side: 1) Search icon, 2) Bookmark glyph, 3) Translation globe, 4) 3-lines menu
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (onSearch != null) {
                IconButton(
                    onClick = onSearch,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = WirdIcons.Search,
                        contentDescription = "Search",
                        tint = colors.onSurfaceRaised,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Bookmark Glyph (matches squircle vector style on home screen)
            IconButton(
                onClick = onToggleBookmark,
                modifier = Modifier.size(40.dp),
            ) {
                BookmarkGlyph(
                    filled = bookmarked,
                    tint = if (bookmarked) Color(0xFFC9A24B) else colors.onSurfaceRaised,
                    modifier = Modifier.size(20.dp),
                )
            }

            // Translation Globe Icon: 1-tap opens full translation picker dialog
            IconButton(
                onClick = onOpenTranslationDialog,
                modifier = Modifier.size(40.dp),
            ) {
                GlobeIcon(
                    tint = if (translation) Color(0xFFC9A24B) else colors.onSurfaceRaised,
                )
            }

            // 3-lines menu icon
            Box {
                IconButton(
                    onClick = { menuOpen = true },
                    modifier = Modifier.size(40.dp),
                ) {
                    HamburgerIcon(tint = colors.onSurfaceRaised)
                }

                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    containerColor = colors.surfaceRaised,
                ) {
                    DropdownMenuItem(
                        text = { Text("Night mode", color = colors.onSurfaceRaised) },
                        trailingIcon = {
                            Checkbox(
                                checked = dark,
                                onCheckedChange = { menuOpen = false; onNightMode() },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = colors.accent,
                                    uncheckedColor = colors.textSecondary,
                                    checkmarkColor = colors.surface,
                                ),
                            )
                        },
                        onClick = { menuOpen = false; onNightMode() },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (translation) "Mushaf" else "Translation",
                                color = colors.onSurfaceRaised,
                            )
                        },
                        onClick = { menuOpen = false; onToggleTranslation() },
                    )
                    if (onBrowseSurahs != null) {
                        DropdownMenuItem(
                            text = { Text("Browse Sūrahs & Juz'", color = colors.onSurfaceRaised) },
                            onClick = { menuOpen = false; onBrowseSurahs() },
                        )
                    }
                    if (reciter.isNotEmpty()) {
                        DropdownMenuItem(
                            text = { Text("Reciter: $reciter", color = colors.onSurfaceRaised) },
                            onClick = { menuOpen = false; onChangeReciter() },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Settings", color = colors.onSurfaceRaised) },
                        onClick = { menuOpen = false; onSettings() },
                    )
                }
            }
        }
    }
}

/**
 * Option B: Elevated Clay Badge Pill shown when the user has flipped away from today's assigned Wird.
 * Features a tactile floating capsule, directional arrow badge pointing towards today's wird,
 * and smooth return jump on tap.
 */
@Composable
internal fun ReturnToWirdTopBanner(
    currentPage: Int,
    assignedPage: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalWirdColors.current
    val isBefore = currentPage < assignedPage

    Surface(
        modifier = modifier
            .wrapContentWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = colors.surfaceRaised,
        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.35f)),
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isBefore) {
                // When swiped backward (to page before today's wird), in RTL Mushaf today's wird is to the left
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Return to Today's Wird",
                        tint = colors.accent,
                        modifier = Modifier.size(14.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
            }

            Text(
                text = "Return to Today's Wird",
                color = colors.onSurfaceRaised,
                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "·",
                color = colors.onSurfaceRaised.copy(alpha = 0.45f),
                style = TextStyle(fontSize = 13.sp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Page $assignedPage",
                color = colors.accent,
                style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold),
            )

            if (!isBefore) {
                // When swiped forward (to page after today's wird), in RTL Mushaf today's wird is to the right
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Return to Today's Wird",
                        tint = colors.accent,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun GlobeIcon(
    tint: Color,
    modifier: Modifier = Modifier,
) {
    androidx.compose.foundation.Canvas(modifier = modifier.size(22.dp)) {
        val stroke = 1.8.dp.toPx()
        val r = size.minDimension * 0.40f
        val center = center
        drawCircle(color = tint, radius = r, center = center, style = Stroke(stroke))
        drawLine(color = tint, start = Offset(center.x - r, center.y), end = Offset(center.x + r, center.y), strokeWidth = stroke)
        val oval = Path().apply {
            addOval(Rect(center.x - r * 0.50f, center.y - r, center.x + r * 0.50f, center.y + r))
        }
        drawPath(oval, color = tint, style = Stroke(stroke))
    }
}

@Composable
private fun HamburgerIcon(
    tint: Color,
    modifier: Modifier = Modifier,
) {
    androidx.compose.foundation.Canvas(modifier = modifier.size(22.dp)) {
        val stroke = 2.dp.toPx()
        val w = size.width
        val h = size.height
        val startX = w * 0.20f
        val endX = w * 0.80f
        drawLine(tint, Offset(startX, h * 0.28f), Offset(endX, h * 0.28f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(startX, h * 0.50f), Offset(endX, h * 0.50f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(startX, h * 0.72f), Offset(endX, h * 0.72f), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

/** Streak, total days, and aloud ratio synchronized with the home screen stats. */
private fun streakLine(p: com.mosman.wird.domain.Progress): String {
    val streak = if (p.currentStreak == 1) "1-day streak" else "${p.currentStreak} in a row"
    val total = if (p.totalDaysRead == 1) "1 day read" else "${p.totalDaysRead} days read"
    val aloudRatio = if (p.totalDaysRead > 0) (p.recitedDays * 100) / p.totalDaysRead else 0
    return "$streak · $total · $aloudRatio% recited aloud"
}

/**
 * What the recitation is doing, or null when it is doing nothing.
 *
 * The download says how far along it is because on Ghanaian mobile data a page of audio
 * is a couple of megabytes and a silent wait reads as a hang. Playback names the ayah,
 * which is the one thing that makes a list of MP3s feel like a recitation.
 */
private fun audioLine(audio: AudioState): String? = when (audio) {
    is AudioState.Idle -> null
    // The bar names the ayah and says which of how many, so a second line saying the same
    // thing under the page would be the same fact twice in two shapes.
    is AudioState.Paused -> null
    is AudioState.Fetching -> null
    is AudioState.Playing -> {
        // "Ya-Sin 28", not "36:28". The reader knows the surah by name — that is the
        // question setup asks them, and it is how the header names the portion.
        val surah = audio.verseKey.substringBefore(':').toIntOrNull()
            ?.let { com.mosman.wird.domain.SurahIndex.byNumber(it)?.name }
        val ayah = audio.verseKey.substringAfter(':')
        val where = if (surah != null) "$surah $ayah" else audio.verseKey
        "Playing $where · ${audio.index + 1} of ${audio.total}"
    }
    is AudioState.Failed -> audio.reason
}

@Composable
private fun BarIcon(icon: ImageVector, label: String, onClick: () -> Unit) {
    val colors = LocalWirdColors.current
    IconButton(
        onClick = onClick,
        modifier = Modifier.defaultMinSize(minWidth = Scale.minTarget, minHeight = Scale.minTarget),
    ) {
        // The label is the screen-reader name. An icon with no name is a button nobody
        // using TalkBack can identify.
        Icon(imageVector = icon, contentDescription = label, tint = colors.onSurfaceRaised)
    }
}

@Composable
private fun BookmarkRibbonIcon(
    filled: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    androidx.compose.foundation.Canvas(modifier = modifier.size(22.dp)) {
        val path = Path().apply {
            moveTo(size.width * 0.28f, size.height * 0.12f)
            lineTo(size.width * 0.72f, size.height * 0.12f)
            lineTo(size.width * 0.72f, size.height * 0.88f)
            lineTo(size.width * 0.50f, size.height * 0.68f)
            lineTo(size.width * 0.28f, size.height * 0.88f)
            close()
        }
        if (filled) {
            drawPath(path, color = tint, style = Fill)
        } else {
            drawPath(
                path,
                color = tint,
                style = Stroke(
                    width = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                )
            )
        }
    }
}
