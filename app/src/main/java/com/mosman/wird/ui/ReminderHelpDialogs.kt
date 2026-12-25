package com.mosman.wird.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mosman.wird.data.WirdStore
import com.mosman.wird.nudge.NudgeDiagnostic
import com.mosman.wird.nudge.OemAdvice
import com.mosman.wird.ui.theme.clayCard
import com.mosman.wird.ui.theme.clayPill

/*
 * Two pop-ups for a reminder that did not ring: battery settings, and what went wrong last time.
 */

@Composable
internal fun BatteryHelpDialog(
    isDark: Boolean,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current

    val advice = remember { OemAdvice.forThisPhone() }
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
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
            ) {
                Column {
                    // The badge goes underneath when it would break a word of the title in two.
                    EndsRow {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Background Survival",
                                color = if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.3).sp,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${advice.vendor} · ${advice.systemSkin ?: "Android"}",
                                color = Color(0xFF2D6B52),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clayPill(
                                    backgroundColor = if (advice.known) {
                                        if (isDark) Color(0xFF382E18) else Color(0xFFFBF0D8)
                                    } else {
                                        if (isDark) Color(0xFF1A3828) else Color(0xFFE2F0E6)
                                    },
                                    elevation = 1.dp,
                                )
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = if (advice.known) "STRICT OEM" else "STANDARD",
                                color = if (advice.known) {
                                    if (isDark) Color(0xFFFFD166) else Color(0xFF8F6300)
                                } else {
                                    if (isDark) Color(0xFF93DB7A) else Color(0xFF2D6B52)
                                },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Text(
                        text = if (advice.known) {
                            "Phones from ${advice.vendor} aggressively freeze background apps to save battery. Follow these steps so your daily reminder and prayer-time alarms ring on time:"
                        } else {
                            "Your phone usually allows background alarms. If your reminder ever misses, set Wird's battery usage to 'Unrestricted':"
                        },
                        color = if (isDark) Color(0xFFB0C4B8) else Color(0xFF4A6054),
                        fontSize = 13.sp,
                        lineHeight = 18.5.sp,
                    )

                    Spacer(Modifier.height(14.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        advice.steps.forEachIndexed { index, step ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clayCard(
                                        shape = RoundedCornerShape(14.dp),
                                        backgroundColor = if (isDark) Color(0xFF192C23) else Color(0xFFF3EFE6),
                                        elevation = 1.dp,
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clayPill(backgroundColor = Color(0xFF2D6B52), elevation = 1.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        maxLines = 1,
                                        autoSize = shrinkToFit(11.sp),
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = step,
                                    color = if (isDark) Color(0xFFE4E9E5) else Color(0xFF1E3F32),
                                    fontSize = 12.5.sp,
                                    lineHeight = 17.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    // Both as tall as the taller one, when large text puts the words on two lines.
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clayPill(
                                    backgroundColor = if (isDark) Color(0xFF1E2E25) else Color(0xFFEDE8DD),
                                    elevation = 2.dp,
                                )
                                .clickable {
                                    onDismiss()
                                    context.startActivity(OemAdvice.createAppDetailsIntent(context))
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "APP INFO",
                                textAlign = TextAlign.Center,
                                color = if (isDark) Color(0xFFB0C4B8) else Color(0xFF556C60),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1.3f)
                                .fillMaxHeight()
                                .clayPill(
                                    backgroundColor = Color(0xFF2D6B52),
                                    elevation = 3.dp,
                                )
                                .clickable {
                                    onDismiss()
                                    context.startActivity(OemAdvice.createBatterySettingsIntent(context))
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "OPEN SETTINGS",
                                textAlign = TextAlign.Center,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ReminderCheckDialog(
    store: WirdStore,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onOpenDialog: (SettingsDialog) -> Unit,
) {
    val context = LocalContext.current

    val report = remember { NudgeDiagnostic.evaluate(context, store) }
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
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Reminder Diagnostics",
                                color = if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.3).sp,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = report.headline,
                                color = when (report.overallStatus) {
                                    NudgeDiagnostic.Status.OK -> if (isDark) Color(0xFF93DB7A) else Color(0xFF2D6B52)
                                    NudgeDiagnostic.Status.WARNING -> if (isDark) Color(0xFFFFD166) else Color(0xFF8F6300)
                                    NudgeDiagnostic.Status.ERROR -> if (isDark) Color(0xFFFF8B8B) else Color(0xFFB52A2A)
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = report.explanation,
                        color = if (isDark) Color(0xFFB0C4B8) else Color(0xFF4A6054),
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                    )

                    Spacer(Modifier.height(14.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        report.checks.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clayCard(
                                        shape = RoundedCornerShape(14.dp),
                                        backgroundColor = if (isDark) Color(0xFF192C23) else Color(0xFFF3EFE6),
                                        elevation = 1.dp,
                                    )
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val dotColor = when (item.status) {
                                    NudgeDiagnostic.Status.OK -> Color(0xFF2D6B52)
                                    NudgeDiagnostic.Status.WARNING -> Color(0xFFD48B00)
                                    NudgeDiagnostic.Status.ERROR -> Color(0xFFC0392B)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(dotColor),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        color = if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = item.detail,
                                        color = if (isDark) Color(0xFF8FA597) else Color(0xFF4B5551),
                                        fontSize = 11.5.sp,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    // Both as tall as the taller one, when large text puts the words on two lines.
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clayPill(
                                    backgroundColor = if (isDark) Color(0xFF1E2E25) else Color(0xFFEDE8DD),
                                    elevation = 2.dp,
                                )
                                .clickable { onDismiss() }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "CLOSE",
                                color = if (isDark) Color(0xFFB0C4B8) else Color(0xFF556C60),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        if (report.overallStatus != NudgeDiagnostic.Status.OK) {
                            Box(
                                modifier = Modifier
                                    .weight(1.3f)
                                    .fillMaxHeight()
                                    .clayPill(
                                        backgroundColor = Color(0xFF2D6B52),
                                        elevation = 3.dp,
                                    )
                                    .clickable {
                                        onOpenDialog(SettingsDialog.BATTERY_OPT)
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "FIX SETTINGS",
                                    textAlign = TextAlign.Center,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
