package com.mosman.wird.ui

import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mosman.wird.data.WirdStore
import com.mosman.wird.domain.AwayPeriod
import com.mosman.wird.domain.NudgeSchedule
import com.mosman.wird.domain.dayLabel
import com.mosman.wird.domain.label
import com.mosman.wird.nudge.NudgeDiagnostic
import com.mosman.wird.nudge.OemAdvice
import com.mosman.wird.ui.theme.clayPill
import com.mosman.wird.domain.ReadingTrack
import java.time.LocalDate
import com.mosman.wird.data.decodeSchedule

/*
 * Settings > Notifications: when to remind, and whether reminders can really appear.
 */

@Composable
internal fun NotificationSettings(
    schedule: NudgeSchedule,
    away: AwayPeriod?,
    notificationsOn: Boolean,
    onFixNotifications: () -> Unit,
    placeIsGuessed: Boolean,
    onUseLocation: () -> Unit,
    onResume: () -> Unit,
    activeTrack: ReadingTrack,
    store: WirdStore,
    isDark: Boolean,
    activeDialog: SettingsDialog?,
    onOpenDialog: (SettingsDialog) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize()) {
        SettingsSubTopBar(
            title = "Notifications",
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
            ClaySection(title = "Reminders") {
                // Without this, a reminder can be set and never seen.
                if (!notificationsOn) {
                    ClaySettingRow(
                        title = "Notifications are off",
                        subtitle = "Your reminders can't appear. Tap to turn them on",
                        onClick = onFixNotifications,
                    )
                }
                val activeTrackSchedule = activeTrack.reminderScheduleRaw?.let(::decodeSchedule) ?: schedule
                ClaySettingRow(
                    title = "Notification schedule",
                    subtitle = "${activeTrack.name}: ${activeTrackSchedule.label()}",
                    onClick = { onOpenDialog(SettingsDialog.REMINDER) },
                )

                // A refused location is never asked for again on its own, so this is the way back.
                if (placeIsGuessed) {
                    ClaySettingRow(
                        title = "Let Wird check where you are",
                        subtitle = "Prayer times need a rough location. It never leaves the phone",
                        onClick = onUseLocation,
                    )
                }

                if (away != null) {
                    ClaySettingRow(
                        title = "Paused while you're away",
                        subtitle = "Back ${dayLabel(away.returnsOn, LocalDate.now())} · tap to end",
                        onClick = onResume,
                    )
                }

                val advice = remember { OemAdvice.forThisPhone() }
                val diagnosticReport = remember(activeDialog) { NudgeDiagnostic.evaluate(context, store) }

                ClaySettingRow(
                    title = "Battery & background survival",
                    subtitle = "${advice.vendor} (${advice.systemSkin ?: "Android"}) · Step-by-step setup",
                    onClick = { onOpenDialog(SettingsDialog.BATTERY_OPT) },
                )

                ClaySettingRow(
                    title = "Did your last reminder ring?",
                    subtitle = diagnosticReport.headline,
                    trailing = {
                        val (badgeBg, badgeFg, badgeText) = when (diagnosticReport.overallStatus) {
                            NudgeDiagnostic.Status.OK -> Triple(
                                if (isDark) Color(0xFF1A3828) else Color(0xFFE2F0E6),
                                if (isDark) Color(0xFF93DB7A) else Color(0xFF2D6B52),
                                "OK",
                            )
                            NudgeDiagnostic.Status.WARNING -> Triple(
                                if (isDark) Color(0xFF382E18) else Color(0xFFFBF0D8),
                                if (isDark) Color(0xFFFFD166) else Color(0xFF8F6300),
                                "CHECK",
                            )
                            NudgeDiagnostic.Status.ERROR -> Triple(
                                if (isDark) Color(0xFF3A1C1C) else Color(0xFFFCE8E8),
                                if (isDark) Color(0xFFFF8B8B) else Color(0xFFB52A2A),
                                "ALERT",
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clayPill(backgroundColor = badgeBg, elevation = 1.dp)
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = badgeText,
                                color = badgeFg,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                            )
                        }
                    },
                    onClick = { onOpenDialog(SettingsDialog.REMINDER_DIAGNOSTIC) },
                    showDivider = false,
                )
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}
