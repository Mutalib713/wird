package com.mosman.wird.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Close
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.mosman.wird.ui.theme.clayCard
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mosman.wird.domain.Mushaf
import com.mosman.wird.ui.theme.LocalWirdColors

/*
 * Choosing which translations to read, from the reading page.
 */

@Composable
internal fun TranslationDialog(
    isTranslationActive: Boolean,
    selectedSources: List<com.mosman.wird.data.TranslationSource>,
    showAyahBeforeTranslation: Boolean,
    onToggleActive: (Boolean) -> Unit,
    onSelectSources: (List<com.mosman.wird.data.TranslationSource>) -> Unit,
    onToggleShowAyah: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalWirdColors.current
    val isDark = colors.isDark
    val cardBg = if (isDark) Color(0xFF16241E) else Color(0xFFF7F4EB)

    // Multi-select state: default to all 3 if empty, otherwise whatever is currently chosen
    var tempSelected by remember(selectedSources) {
        mutableStateOf(
            if (selectedSources.isEmpty()) {
                com.mosman.wird.data.TranslationSource.entries.toSet()
            } else {
                selectedSources.toSet()
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .padding(vertical = 16.dp)
                .fillMaxWidth(0.92f)
                .clayCard(
                    shape = RoundedCornerShape(24.dp),
                    backgroundColor = cardBg,
                    elevation = 8.dp,
                    strokeWidth = 1.dp,
                )
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        GlobeIcon(
                            tint = colors.accent,
                            modifier = Modifier.size(24.dp),
                        )
                        Text(
                            text = "Translation View",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) Color(0xFFE4E9E5) else Color(0xFF17382D),
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = "SELECT TRANSLATIONS",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.accent,
                    letterSpacing = 1.sp,
                )
                Text(
                    text = "Choose one or more to view side-by-side:",
                    fontSize = 11.5.sp,
                    color = if (isDark) Color(0xFF8FA597) else Color(0xFF6A7C73),
                    modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
                )

                com.mosman.wird.data.TranslationSource.entries.forEach { source ->
                    val isChecked = tempSelected.contains(source)
                    val sub = when (source) {
                        com.mosman.wird.data.TranslationSource.SAHEEH -> "Saheeh International (English)"
                        com.mosman.wird.data.TranslationSource.HAUSA -> "Abubakar Mahmud Gumi (Hausa)"
                        com.mosman.wird.data.TranslationSource.TRANSLITERATION -> "Phonetic transliteration by Quran.com"
                    }
                    TranslationCheckboxRow(
                        title = source.label,
                        subtitle = sub,
                        checked = isChecked,
                        onToggle = {
                            tempSelected = if (isChecked) {
                                if (tempSelected.size > 1) tempSelected - source else tempSelected
                            } else {
                                tempSelected + source
                            }
                        },
                    )
                    Spacer(Modifier.height(6.dp))
                }

                Spacer(Modifier.height(8.dp))

                // Toggle: Show Arabic text before translation
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleShowAyah(!showAyahBeforeTranslation) }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Show Arabic Ayah with English",
                        modifier = Modifier.weight(1f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isDark) Color(0xFFC7D3CB) else Color(0xFF2C4339),
                    )
                    Checkbox(
                        checked = showAyahBeforeTranslation,
                        onCheckedChange = { onToggleShowAyah(it) },
                        colors = CheckboxDefaults.colors(
                            checkedColor = colors.accent,
                            uncheckedColor = colors.textSecondary,
                            checkmarkColor = colors.surface,
                        ),
                    )
                }

                Spacer(Modifier.height(14.dp))

                // OK / Save Button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clayCard(
                            shape = RoundedCornerShape(14.dp),
                            backgroundColor = colors.accent,
                            elevation = 3.dp,
                        )
                        .clickable {
                            val finalList = if (tempSelected.isEmpty()) {
                                com.mosman.wird.data.TranslationSource.entries.toList()
                            } else {
                                com.mosman.wird.data.TranslationSource.entries.filter { tempSelected.contains(it) }
                            }
                            onSelectSources(finalList)
                            onToggleActive(true)
                            onDismiss()
                        }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "OK / Save",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }

                if (isTranslationActive) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Switch back to Mushaf View",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textSecondary,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .clickable {
                                onToggleActive(false)
                                onDismiss()
                            }
                            .padding(vertical = 4.dp, horizontal = 10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TranslationCheckboxRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    val colors = LocalWirdColors.current
    val isDark = colors.isDark
    val bg = if (checked) {
        if (isDark) Color(0xFF1F382B) else Color(0xFFE5EFE7)
    } else {
        if (isDark) Color(0xFF111E18) else Color(0xFFEFECE2)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clayCard(
                shape = RoundedCornerShape(12.dp),
                backgroundColor = bg,
                elevation = if (checked) 2.dp else 1.dp,
                strokeWidth = 1.dp,
            )
            .clickable(onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 13.5.sp,
                fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
                color = if (checked) colors.accent else if (isDark) Color(0xFFE4E9E5) else Color(0xFF17382D),
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = if (isDark) Color(0xFF8FA597) else Color(0xFF6A7C73),
            )
        }
        Checkbox(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(
                checkedColor = colors.accent,
                uncheckedColor = colors.textSecondary,
                checkmarkColor = colors.surface,
            ),
        )
    }
}
