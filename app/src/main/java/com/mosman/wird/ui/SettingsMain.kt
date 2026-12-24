package com.mosman.wird.ui

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mosman.wird.data.ThemeMode
import com.mosman.wird.data.WirdStore
import com.mosman.wird.domain.Surah

/*
 * The first Settings screen: the list of sections, with the look and screen switches under it.
 */

@Composable
internal fun SettingsMain(
    theme: ThemeMode,
    onTheme: (ThemeMode) -> Unit,
    onBack: () -> Unit,
    surahTranslated: Boolean,
    store: WirdStore,
    isDark: Boolean,
    onOpenDialog: (SettingsDialog) -> Unit,
    onOpenScreen: (SettingsSubScreen) -> Unit,
    onSurahTranslatedChange: (Boolean) -> Unit,
    versionName: String,
) {
    var lockOrientation by remember { mutableStateOf(store.lockOrientation) }
    var landscapeOrientation by remember { mutableStateOf(store.landscapeOrientation) }
    var keepAwake by remember { mutableStateOf(store.keepScreenAwake) }
    var nightTextBrightness by remember { mutableIntStateOf(store.nightTextBrightness) }
    var nightBgBrightness by remember { mutableIntStateOf(store.nightBgBrightness) }

    NewLookSettingsMain(
        onBack = onBack,
        onOpenReading = { onOpenScreen(SettingsSubScreen.READING) },
        onOpenNotifications = { onOpenScreen(SettingsSubScreen.NOTIFICATIONS) },
        onOpenAudio = { onOpenScreen(SettingsSubScreen.AUDIO_DOWNLOADS) },
        onOpenPrivacy = { onOpenScreen(SettingsSubScreen.DATA_PRIVACY) },
        onOpenAbout = { onOpenDialog(SettingsDialog.ABOUT_WIRD) },
        versionName = "Version $versionName",
        displayContent = {
            ClaySection(title = "Display") {
                ClaySettingRow(
                    title = "Lock screen orientation",
                    subtitle = if (lockOrientation) "Screen orientation is locked" else "Screen rotates freely with device orientation",
                    trailing = {
                        ClaySwitch(
                            checked = lockOrientation,
                            onCheckedChange = {
                                lockOrientation = it
                                store.lockOrientation = it
                            },
                        )
                    },
                )

                ClaySettingRow(
                    title = "Landscape orientation",
                    subtitle = if (!lockOrientation) "Unlock device rotation above to choose orientation" else if (landscapeOrientation) "Locked to Landscape mode" else "Locked to Portrait mode",
                    enabled = lockOrientation,
                    trailing = {
                        ClaySwitch(
                            checked = landscapeOrientation,
                            enabled = lockOrientation,
                            onCheckedChange = {
                                landscapeOrientation = it
                                store.landscapeOrientation = it
                            },
                        )
                    },
                )

                ClaySettingRow(
                    title = "Surah translated name",
                    subtitle = "Show English translation beside surah name",
                    trailing = {
                        ClaySwitch(
                            checked = surahTranslated,
                            onCheckedChange = {
                                onSurahTranslatedChange(it)
                                store.surahTranslatedName = it
                            },
                        )
                    },
                )

                ClaySettingRow(
                    title = "Keep screen awake",
                    subtitle = "Prevent screen timeout while reading or reciting",
                    trailing = {
                        ClaySwitch(
                            checked = keepAwake,
                            onCheckedChange = {
                                keepAwake = it
                                store.keepScreenAwake = it
                            },
                        )
                    },
                )

                ClaySettingRow(
                    title = "Theme",
                    subtitle = themeLabel(theme),
                    onClick = { onOpenDialog(SettingsDialog.THEME) },
                )

                val nightOn = theme == ThemeMode.DARK
                ClaySettingRow(
                    title = "Night mode",
                    subtitle = "Use dark background and light fonts",
                    trailing = {
                        ClaySwitch(
                            checked = nightOn,
                            onCheckedChange = { on ->
                                onTheme(if (on) ThemeMode.DARK else ThemeMode.LIGHT)
                            },
                        )
                    },
                    showDivider = nightOn,
                )

                AnimatedVisibility(visible = nightOn) {
                    Column(modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)) {
                        SliderSubBox {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Text brightness",
                                    color = if (isDark) Color(0xFF8FA597) else Color(0xFF2D5A46),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "$nightTextBrightness / 255",
                                    color = Color(0xFF2D6B52),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Slider(
                                value = nightTextBrightness.toFloat(),
                                onValueChange = {
                                    nightTextBrightness = it.toInt()
                                    store.nightTextBrightness = nightTextBrightness
                                },
                                valueRange = 50f..255f,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = Color(0xFF2D6B52),
                                    inactiveTrackColor = if (isDark) Color(0xFF1E2E25) else Color(0xFFE2DDD0),
                                ),
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(nightBgBrightness, nightBgBrightness, nightBgBrightness))
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    text = "Preview text contrast",
                                    color = Color(nightTextBrightness, nightTextBrightness, nightTextBrightness),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Background brightness",
                                    color = if (isDark) Color(0xFF8FA597) else Color(0xFF2D5A46),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = if (nightBgBrightness == 0) "Deep Black" else "$nightBgBrightness / 255",
                                    color = Color(0xFF2D6B52),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Slider(
                                value = nightBgBrightness.toFloat(),
                                onValueChange = {
                                    nightBgBrightness = it.toInt()
                                    store.nightBgBrightness = nightBgBrightness
                                },
                                valueRange = 0f..100f,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = Color(0xFF2D6B52),
                                    inactiveTrackColor = if (isDark) Color(0xFF1E2E25) else Color(0xFFE2DDD0),
                                ),
                            )
                        }
                    }
                }
            }
        },
    )
}
