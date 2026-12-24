package com.mosman.wird.ui

import android.provider.Settings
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mosman.wird.data.ReadingMode
import com.mosman.wird.data.WirdStore
import com.mosman.wird.domain.NudgeSchedule
import com.mosman.wird.domain.ReadingDirection
import com.mosman.wird.domain.ReadingPlan
import com.mosman.wird.domain.amountLabel
import com.mosman.wird.domain.label
import com.mosman.wird.domain.ReadingTrack
import com.mosman.wird.domain.TrackScheduleMode

/*
 * Settings > Reading: tracks, where you are, how much a day, and translations.
 */

@Composable
internal fun ReadingSettings(
    plan: ReadingPlan,
    schedule: NudgeSchedule,
    readingMode: ReadingMode,
    direction: ReadingDirection,
    currentPositionLabel: String,
    readingTracks: List<ReadingTrack>,
    activeTrack: ReadingTrack,
    trackScheduleMode: TrackScheduleMode,
    ayahTextSize: Int,
    selectedTrans: String,
    store: WirdStore,
    isDark: Boolean,
    onOpenDialog: (SettingsDialog) -> Unit,
    onBack: () -> Unit,
    onOpenScreen: (SettingsSubScreen) -> Unit,
    onAyahTextSizeChange: (Int) -> Unit,
) {
    // All of one sūrah every time leaves no amount, order or weekly schedule to set. The track editor turns it off.
    val repeats = activeTrack.repeatSurah != null
    var ayahBeforeTrans by remember { mutableStateOf(store.ayahBeforeTranslation) }
    var customAyahTextSizeEnabled by remember { mutableStateOf(store.customAyahTextSizeEnabled) }

    Column(modifier = Modifier.fillMaxSize()) {
        SettingsSubTopBar(
            title = "Reading Preferences",
            onBack = { onBack() },
            isDark = isDark,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // 1. Reading Tracks & Schedules
            ClaySection(title = "Reading Tracks & Schedules") {
                val tracksCount = readingTracks.size
                val tracksSummary = if (tracksCount == 0) {
                    "No tracks yet · Tap to add your first track"
                } else {
                    "$tracksCount track${if (tracksCount != 1) "s" else ""} (${readingTracks.joinToString(", ") { it.name }}) · Manage & edit"
                }
                ClaySettingRow(
                    title = "Reading tracks",
                    subtitle = tracksSummary,
                    onClick = { onOpenDialog(SettingsDialog.MANAGE_TRACKS) },
                )

                ClaySettingRow(
                    title = "Schedule mode",
                    subtitle = if (trackScheduleMode == TrackScheduleMode.AUTOMATIC) {
                        "Automatic · Switches tracks by day of week"
                    } else {
                        "Manual · You choose the active track"
                    },
                    onClick = { onOpenDialog(SettingsDialog.SCHEDULE_MODE) },
                    showDivider = false,
                )
            }

            // 2. Reading Preferences
            ClaySection(title = "Reading Preferences") {
                ClaySettingRow(
                    title = "Starting point",
                    subtitle = currentPositionLabel,
                    onClick = { onOpenScreen(SettingsSubScreen.POSITION_PICKER) },
                )

                ClaySettingRow(
                    title = "Daily reading target",
                    subtitle = when {
                        repeats -> activeTrack.amountLabel()
                        else -> activeTrack.customTargetVerses?.let { "$it verses a day" } ?: amountLabel(plan.defaultUnits)
                    },
                    onClick = if (repeats) null else ({ onOpenDialog(SettingsDialog.DAILY_TARGET) }),
                )

                ClaySettingRow(
                    title = "Reading goal",
                    subtitle = modeLabel(readingMode),
                    onClick = { onOpenDialog(SettingsDialog.READING_METHOD) },
                )

                if (!repeats) {
                    ClaySettingRow(
                        title = "Reading order",
                        subtitle = directionLabel(direction),
                        onClick = { onOpenDialog(SettingsDialog.READING_DIRECTION) },
                    )

                    ClaySettingRow(
                        title = "Weekly reading schedule",
                        subtitle = weeklyScheduleLabel(plan),
                        onClick = { onOpenDialog(SettingsDialog.WEEKLY_SCHEDULE) },
                    )
                }

                ClaySettingRow(
                    title = "Adjust ayah font size",
                    subtitle = if (customAyahTextSizeEnabled) "Custom ($ayahTextSize sp)" else "Default (fits full 15 lines on screen)",
                    trailing = {
                        ClaySwitch(
                            checked = customAyahTextSizeEnabled,
                            onCheckedChange = {
                                customAyahTextSizeEnabled = it
                                store.customAyahTextSizeEnabled = it
                            },
                        )
                    },
                    showDivider = !customAyahTextSizeEnabled,
                )

                if (customAyahTextSizeEnabled) {
                    SliderSubBox {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Ayah font size",
                                color = if (isDark) Color(0xFF8FA597) else Color(0xFF2D5A46),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (ayahTextSize != 24) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (isDark) Color(0xFF1E382B) else Color(0xFFD6EDE0))
                                            .clickable {
                                                onAyahTextSizeChange(24)
                                                store.ayahTextSize = 24
                                            }
                                            .padding(horizontal = 8.dp, vertical = 3.dp),
                                    ) {
                                        Text(
                                            text = "Reset to default",
                                            color = if (isDark) Color(0xFF86E39D) else Color(0xFF1E5B42),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                                Text(
                                    text = if (ayahTextSize == 24) "$ayahTextSize sp (default)" else "$ayahTextSize sp",
                                    color = Color(0xFF2D6B52),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        Slider(
                            value = ayahTextSize.toFloat(),
                            onValueChange = {
                                val size = it.toInt()
                                onAyahTextSizeChange(size)
                                store.ayahTextSize = size
                            },
                            valueRange = 18f..32f,
                            steps = 13,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color(0xFF2D6B52),
                                inactiveTrackColor = if (isDark) Color(0xFF1E2E25) else Color(0xFFE2DDD0),
                            ),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (ayahTextSize <= 24) "18–24 sp fits full 15-line page on one screen without scrolling (like Quran for Android)." else "Larger Arabic text (scroll to read full page).",
                            color = if (isDark) Color(0xFF93DB7A) else Color(0xFF2D6B52),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(Modifier.height(10.dp))
                        // Live Arabic preview box
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isDark) Color(0xFF16271F) else Color(0xFFEAE5D8))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                                fontSize = ayahTextSize.sp,
                                color = if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D),
                                textAlign = TextAlign.Center,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isDark) Color(0xFF1A3326) else Color(0xFFDCEDE3))
                                .clickable { onOpenDialog(SettingsDialog.PAGE_PREVIEW) }
                                .padding(vertical = 10.dp, horizontal = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Preview Sample 15-Line Page",
                                    color = if (isDark) Color(0xFF93DB7A) else Color(0xFF245847),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = if (isDark) Color(0xFF93DB7A) else Color(0xFF245847),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 3. Translation Preferences
            ClaySection(title = "Translation Preferences") {
                ClaySettingRow(
                    title = "Translations",
                    subtitle = "Shows: " + (com.mosman.wird.data.TranslationSource.entries.firstOrNull { it.name == selectedTrans }?.label
                        ?: "English, Hausa and transliteration"),
                    onClick = { onOpenDialog(SettingsDialog.TRANSLATIONS) },
                )

                ClaySettingRow(
                    title = "Ayah before translation",
                    subtitle = "Show ayah in Arabic above the translation",
                    trailing = {
                        ClaySwitch(
                            checked = ayahBeforeTrans,
                            onCheckedChange = {
                                ayahBeforeTrans = it
                                store.ayahBeforeTranslation = it
                            },
                        )
                    },
                    showDivider = false,
                )
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}
