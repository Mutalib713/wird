package com.mosman.wird.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.mosman.wird.ui.theme.clayCard
import com.mosman.wird.ui.theme.clayPill
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.mosman.wird.audio.AudioState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.TextStyle
import com.mosman.wird.domain.Surah
import com.mosman.wird.ui.theme.LocalWirdColors

/*
 * The sound controls that float over the reading page.
 */

/** Everything about sound that floats over the page: the player, the play button, the download, the reciters. */
@Composable
internal fun BoxScope.AudioControls(
    listening: PageListening,
    surah: String,
    page: Int,
    offToday: Boolean,
    chromeShown: Boolean,
    recording: Boolean,
    aboveToolbar: Boolean,
    showReciterPicker: Boolean,
    onShowReciterPicker: (Boolean) -> Unit,
    onPlay: () -> Unit,
    onManageOfflineVoices: () -> Unit,
) {
    val audio = listening.audio

    // **The controls sit over the page while something is playing, and vanish when it
    // stops.** His ask, 2026-08-19. Drawn last so it lands above the mushaf, aligned to
    // the bottom because that is where a thumb already is and § 5e keeps the top of the
    // page clear of chrome.
    ListenBar(
        audio = audio,
        repeatEach = listening.repeatEach,
        repeatRange = listening.repeatRange,
        reciter = listening.reciter,
        onChangeReciter = { onShowReciterPicker(true) },
        onPlayPause = listening::playPause,
        onPrevious = listening::previous,
        onNext = listening::next,
        onRepeat = listening::cycleRepeatEach,
        onRepeatRange = listening::cycleRepeatRange,
        onStop = listening::stop,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .safeDrawingPadding()
            .padding(bottom = if (aboveToolbar) 76.dp else 16.dp, start = 16.dp, end = 16.dp)
            .zIndex(2f),
    )

    // Floating audio player dock when chrome is shown and audio is idle
    AnimatedVisibility(
        visible = chromeShown && !recording && (audio is AudioState.Idle || audio is AudioState.Failed),
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .safeDrawingPadding()
            .padding(bottom = if (aboveToolbar) 76.dp else 16.dp, start = 16.dp, end = 16.dp)
            .zIndex(2f),
        enter = fadeIn() + slideInVertically { it },
        exit = fadeOut() + slideOutVertically { it },
    ) {
        AudioDockIdle(
            surah = surah,
            page = page,
            offToday = offToday,
            reciter = listening.reciter,
            isMenuOpen = showReciterPicker,
            onPlay = onPlay,
            onChangeReciter = { onShowReciterPicker(!showReciterPicker) },
        )
    }

    // Floating audio player dock when downloading recitation
    AnimatedVisibility(
        visible = !recording && audio is AudioState.Fetching,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .safeDrawingPadding()
            .padding(bottom = if (aboveToolbar) 76.dp else 16.dp, start = 16.dp, end = 16.dp)
            .zIndex(3f),
        enter = fadeIn() + slideInVertically { it },
        exit = fadeOut() + slideOutVertically { it },
    ) {
        (audio as? AudioState.Fetching)?.let { fetching ->
            AudioDockDownloading(
                audio = fetching,
                onCancel = listening::stop,
            )
        }
    }

    // Anchored Reciter Pop-Down Menu above audio dock
    AnimatedVisibility(
        visible = showReciterPicker,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .safeDrawingPadding()
            // Over the player rather than above it at big text sizes, where the list needs the room.
            .padding(bottom = if (isBigText()) 16.dp else if (aboveToolbar) 140.dp else 80.dp, start = 16.dp, end = 16.dp)
            .zIndex(10f),
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
    ) {
        ReciterPopDownMenu(
            selected = listening.reciter,
            onSelect = {
                listening.chooseReciter(it)
                onShowReciterPicker(false)
            },
            onDismiss = { onShowReciterPicker(false) },
            onManageOfflineVoices = {
                onShowReciterPicker(false)
                onManageOfflineVoices()
            },
        )
    }

    if (showReciterPicker) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(9f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { onShowReciterPicker(false) },
                ),
        )
    }
}

/**
 * Floating Audio Dock shown when chrome is open and audio is idle.
 */
@Composable
private fun AudioDockIdle(
    surah: String,
    onPlay: () -> Unit,
    onChangeReciter: () -> Unit,
    modifier: Modifier = Modifier,
    page: Int = 1,
    offToday: Boolean = false,
    reciter: String = "Abu Bakr al-Shatri",
    isMenuOpen: Boolean = false,
) {
    val colors = LocalWirdColors.current
    val isDark = colors.isDark

    // Smoothly animate arrow rotation (0° = pointing down, 180° = pointing upwards)
    val arrowRotation by animateFloatAsState(
        targetValue = if (isMenuOpen) 180f else 0f,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "reciterArrowRotation",
    )
    // Smoothly animate arrow moving upwards when menu opens
    val arrowOffsetY by animateDpAsState(
        targetValue = if (isMenuOpen) (-2.5).dp else 0.dp,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "reciterArrowOffsetY",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clayCard(
                shape = RoundedCornerShape(16.dp),
                backgroundColor = if (isDark) Color(0xFF1F2026) else Color(0xFFF9F6EE),
                elevation = 4.dp,
                highlightColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.6f),
                shadowColor = Color.Black.copy(alpha = 0.25f),
                strokeWidth = 1.dp,
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                // Play circular button
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clayPill(
                            shape = CircleShape,
                            backgroundColor = colors.accent,
                            elevation = 2.dp,
                        )
                        .clickable(onClick = onPlay),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Play recitation",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onChangeReciter),
                ) {
                    Text(
                        text = reciter,
                        color = colors.textPrimary,
                        style = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
                        maxLines = if (isBigText()) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (offToday) {
                            if (surah.isNotEmpty()) "Reciting Surah $surah · Page $page" else "Reciting Page $page"
                        } else {
                            if (surah.isNotEmpty()) "Reciting Surah $surah (Today's Wird)" else "Reciting Today's Wird"
                        },
                        color = colors.textSecondary,
                        style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Medium),
                        maxLines = if (isBigText()) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            // Dropdown chevron arrow on the right with smooth flip and upward animation
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clayPill(
                        shape = CircleShape,
                        backgroundColor = if (isDark) Color(0xFF282932) else Color(0xFFEDE7DA),
                        elevation = 1.dp,
                    )
                    .clickable(onClick = onChangeReciter),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = if (isMenuOpen) "Close reciter menu" else "Select reciter",
                    tint = colors.accent,
                    modifier = Modifier
                        .size(20.dp)
                        .offset { IntOffset(0, arrowOffsetY.roundToPx()) }
                        .rotate(arrowRotation),
                )
            }
        }
    }
}

/**
 * Modern downloading dock showing real-time megabytes progress and cancel button.
 */
@Composable
private fun AudioDockDownloading(
    audio: AudioState.Fetching,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalWirdColors.current
    val isDark = colors.isDark

    val progress = if (audio.totalBytes > 0) {
        (audio.bytesDownloaded.toFloat() / audio.totalBytes).coerceIn(0.04f, 1f)
    } else if (audio.total > 0) {
        (audio.done.toFloat() / audio.total).coerceIn(0.04f, 1f)
    } else {
        0.04f
    }

    val mbDone = String.format(java.util.Locale.US, "%.1f", audio.bytesDownloaded.toFloat() / (1024 * 1024))
    val mbTotal = String.format(java.util.Locale.US, "%.1f", audio.totalBytes.toFloat() / (1024 * 1024))

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clayCard(
                shape = RoundedCornerShape(18.dp),
                backgroundColor = if (isDark) Color(0xFF1F2026) else Color(0xFFF9F6EE),
                elevation = 4.dp,
                highlightColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.6f),
                shadowColor = Color.Black.copy(alpha = 0.25f),
                strokeWidth = 1.dp,
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    // "X" Cancel Button
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clayPill(
                                shape = CircleShape,
                                backgroundColor = if (isDark) Color(0xFF282932) else Color(0xFFEDE7DA),
                                elevation = 1.dp,
                            )
                            .clickable(onClick = onCancel),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cancel download",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(17.dp),
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Downloading recitation…",
                            color = colors.textPrimary,
                            style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = if (audio.totalBytes > 0) "$mbDone MB / $mbTotal MB" else "$mbDone MB",
                            color = colors.textSecondary,
                            style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Medium),
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Determinate Progress Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (isDark) Color(0xFF282932) else Color(0xFFE2DDD2)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction = progress)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.accent),
                )
            }
        }
    }
}

/**
 * Anchored Pop-Down Reciter Menu card.
 */
@Composable
private fun ReciterPopDownMenu(
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onManageOfflineVoices: () -> Unit = {},
) {
    val colors = LocalWirdColors.current
    val isDark = colors.isDark
    val reciters = listOf(
        DialogOption("Abu Bakr al-Shatri", "Abu Bakr al-Shatri", "Murattal · Hafs an Asim (Default)"),
        DialogOption("Mishary Rashid Alafasy", "Mishary Rashid Alafasy", "Murattal · Melodic & Clear"),
        DialogOption("Mahmoud Khalil Al-Husary", "Mahmoud Khalil Al-Husary", "Murattal · Master of Tajweed"),
        DialogOption("Abdul Basit Abdul Samad", "Abdul Basit Abdul Samad", "Murattal · Celebrated Egyptian Reciter"),
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clayCard(
                shape = RoundedCornerShape(20.dp),
                backgroundColor = if (isDark) Color(0xFF1F2026) else Color(0xFFFFFFFF),
                elevation = 8.dp,
                highlightColor = if (isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.85f),
                shadowColor = Color.Black.copy(alpha = 0.35f),
                strokeWidth = 1.dp,
            )
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "SELECT RECITER",
                    color = colors.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(24.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            reciters.forEach { option ->
                val isSelected = option.value == selected
                val itemBg = if (isSelected) {
                    if (isDark) Color(0xFF1A3828) else Color(0xFFEDF5F0)
                } else {
                    Color.Transparent
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(itemBg)
                        .clickable { onSelect(option.value) }
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = option.title,
                            color = if (isSelected) colors.accent else colors.textPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        )
                        option.description.let {
                            Text(
                                text = it,
                                color = colors.textSecondary,
                                fontSize = 11.sp,
                            )
                        }
                    }

                    if (isSelected) {
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = colors.hairline, thickness = 0.5.dp)
            Spacer(Modifier.height(4.dp))
            EndsRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        onDismiss()
                        onManageOfflineVoices()
                    }
                    .padding(horizontal = 8.dp, vertical = 8.dp),
            ) {
                Text(
                    text = "Download 114 Sūrahs offline",
                    color = colors.accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Audio Manager →",
                    color = colors.accent,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
