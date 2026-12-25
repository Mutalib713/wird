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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mosman.wird.data.AskGemini
import com.mosman.wird.data.DataOnDevice
import com.mosman.wird.domain.PrivacyPledge
import com.mosman.wird.ui.theme.clayCard
import com.mosman.wird.ui.theme.clayPill

/*
 * Settings > Privacy: what is on this phone, exporting it, and the promise about it.
 */

@Composable
internal fun PrivacySettings(
    onDevice: DataOnDevice?,
    onExport: () -> Unit,
    onDeleteRecordings: () -> Unit,
    exportNote: String?,
    onToolkitTour: () -> Unit,
    isDark: Boolean,
    onLeaveSettings: () -> Unit,
    onOpenDialog: (SettingsDialog) -> Unit,
    onBack: () -> Unit,
    versionName: String,
    asksGemini: Boolean,
    onAskGemini: (Boolean) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        SettingsSubTopBar(
            title = "Data & Privacy",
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
            ClaySection(title = "Advanced & Data") {
                ClaySettingRow(
                    title = "Export everything",
                    subtitle = exportNote ?: dataLabel(onDevice),
                    onClick = onExport,
                )

                if ((onDevice?.recordings ?: 0) > 0) {
                    ClaySettingRow(
                        title = "Clear audio recordings",
                        subtitle = "Free up ${megabytes(onDevice?.recordingBytes ?: 0)} · Keep text records",
                        onClick = onDeleteRecordings,
                    )
                }

                if (AskGemini.isBuiltIn) {
                    ClaySettingRow(
                        title = "Ask Gemini",
                        subtitle = if (asksGemini) "On. Open questions go to Google" else "Off. Nothing you type is sent",
                        onClick = { onAskGemini(!asksGemini) },
                        trailing = { ClaySwitch(checked = asksGemini, onCheckedChange = onAskGemini) },
                    )
                }

                ClaySettingRow(
                    title = PrivacyPledge.TITLE,
                    subtitle = PrivacyPledge.SUBTITLE,
                    onClick = { onOpenDialog(SettingsDialog.PRIVACY_PLEDGE) },
                )

                ClaySettingRow(
                    title = "App tour",
                    subtitle = "See the six steps around Home again",
                    onClick = {
                        onToolkitTour()
                        onLeaveSettings()
                    },
                )

                ClaySettingRow(
                    title = "About Wird",
                    subtitle = "v$versionName · Private, no account · No guilt",
                    onClick = { onOpenDialog(SettingsDialog.ABOUT_WIRD) },
                    showDivider = false,
                )
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
internal fun PrivacyPledgeDialog(
    isDark: Boolean,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = { onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable { onDismiss() }
                .padding(20.dp),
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
                    .padding(22.dp),
            ) {
                Column {
                    // The badge goes underneath when it would break a word of the title in two.
                    EndsRow {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = PrivacyPledge.TITLE,
                                color = if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.3).sp,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = PrivacyPledge.PROMISE,
                                color = if (isDark) Color(0xFF93DB7A) else Color(0xFF2D6B52),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clayPill(
                                    backgroundColor = if (isDark) Color(0xFF1A3828) else Color(0xFFE2F0E6),
                                    elevation = 1.dp,
                                )
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "100% ON-DEVICE",
                                color = if (isDark) Color(0xFF93DB7A) else Color(0xFF2D6B52),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            // The weight leaves room for the button below on a short screen.
                            .weight(1f, fill = false)
                            .heightIn(max = 420.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        (PrivacyPledge.ITEMS + listOfNotNull(PrivacyPledge.OPEN_QUESTIONS.takeIf { AskGemini.isBuiltIn })).forEach { item ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clayCard(
                                        shape = RoundedCornerShape(14.dp),
                                        backgroundColor = if (isDark) Color(0xFF192C23) else Color(0xFFF3EFE6),
                                        elevation = 1.dp,
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                Text(
                                    text = item.title,
                                    color = if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = item.description,
                                    color = if (isDark) Color(0xFFB0C4B8) else Color(0xFF4A6054),
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.5.sp,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clayPill(
                                backgroundColor = Color(0xFF2D6B52),
                                elevation = 3.dp,
                            )
                            .clickable { onDismiss() }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "I UNDERSTAND",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                        )
                    }
                }
            }
        }
    }
}
