package com.mosman.wird.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mosman.wird.domain.Mushaf
import com.mosman.wird.domain.label
import com.mosman.wird.ui.theme.LocalWirdColors
import com.mosman.wird.ui.theme.clayCard
import com.mosman.wird.ui.theme.clayPill

/*
 * Choosing how much to read a day, and confirming what that means.
 */

internal fun amountLabel(units: Int): String = when {
    units == 1 -> "Half a page"
    units == 2 -> "One page"
    units == 4 -> "Two pages"
    units % 2 == 0 -> "${units / 2} pages"
    else -> "${units / 2}½ pages"
}

private enum class DailyTargetStage {
    SELECTION,
    CONFIRMATION,
}

@Composable
internal fun DailyTargetDialog(
    currentUnits: Int,
    onSelect: (units: Int, verses: Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalWirdColors.current
    val isDark = colors.isDark
    val gold = Color(0xFFC9A24B)

    var stage by remember { mutableStateOf(DailyTargetStage.SELECTION) }
    val isStandardPreset = currentUnits in listOf(1, 2, 4)
    var isCustom by remember { mutableStateOf(!isStandardPreset) }
    var selectedUnits by remember { mutableIntStateOf(currentUnits) }
    var pendingUnits by remember { mutableIntStateOf(currentUnits) }
    var pendingVerses by remember { mutableStateOf<Int?>(null) }
    var customMode by remember { mutableStateOf("pages") } // "pages" or "verses"
    var customInputText by remember {
        mutableStateOf(
            if (!isStandardPreset) {
                if (currentUnits % 2 == 0) "${currentUnits / 2}" else "$currentUnits"
            } else "3"
        )
    }

    BackHandler(enabled = stage == DailyTargetStage.CONFIRMATION) {
        stage = DailyTargetStage.SELECTION
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.5f))
                .clickable(onClick = onDismiss)
                .padding(24.dp),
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
                when (stage) {
                    DailyTargetStage.SELECTION -> {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Daily reading portion",
                                color = if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D),
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.3).sp,
                                modifier = Modifier.padding(bottom = 6.dp),
                            )
                            Text(
                                text = "Choose how much you read each day, or set a custom amount.",
                                color = colors.textSecondary,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                modifier = Modifier.padding(bottom = 16.dp),
                            )

                            // Presets list
                            val presets = listOf(
                                1 to ("Half a page" to "Light daily portion"),
                                2 to ("1 page" to "Recommended daily portion"),
                                4 to ("2 pages" to "Faster completion pace"),
                            )

                            presets.forEach { (units, textPair) ->
                                val (label, desc) = textPair
                                val isSelected = !isCustom && selectedUnits == units
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .clayCard(
                                            shape = RoundedCornerShape(14.dp),
                                            backgroundColor = if (isSelected) {
                                                if (isDark) Color(0xFF1D3528) else Color(0xFFE8F1EC)
                                            } else {
                                                if (isDark) Color(0xFF18221D) else Color(0xFFF5F1E8)
                                            },
                                            elevation = if (isSelected) 2.dp else 1.dp,
                                            strokeWidth = if (isSelected) 1.5.dp else 1.dp,
                                        )
                                        .clickable {
                                            isCustom = false
                                            selectedUnits = units
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = label,
                                            color = if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D),
                                            fontSize = 14.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = desc,
                                            color = colors.textSecondary,
                                            fontSize = 11.5.sp,
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = gold,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }

                            // Custom Option
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clayCard(
                                        shape = RoundedCornerShape(14.dp),
                                        backgroundColor = if (isCustom) {
                                            if (isDark) Color(0xFF1D3528) else Color(0xFFE8F1EC)
                                        } else {
                                            if (isDark) Color(0xFF18221D) else Color(0xFFF5F1E8)
                                        },
                                        elevation = if (isCustom) 2.dp else 1.dp,
                                        strokeWidth = if (isCustom) 1.5.dp else 1.dp,
                                    )
                                    .clickable {
                                        isCustom = true
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Custom",
                                        color = if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D),
                                        fontSize = 14.sp,
                                        fontWeight = if (isCustom) FontWeight.Bold else FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = "Set your own number of pages or verses",
                                        color = colors.textSecondary,
                                        fontSize = 11.5.sp,
                                    )
                                }
                                if (isCustom) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = gold,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }

                            // Expanded Custom Input Area
                            if (isCustom) {
                                Spacer(Modifier.height(10.dp))
                                EndsRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clayCard(
                                            shape = RoundedCornerShape(14.dp),
                                            backgroundColor = if (isDark) Color(0xFF18221D) else Color(0xFFF5EFE3),
                                            elevation = 1.dp,
                                        )
                                        .padding(12.dp),
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .clayPill(
                                                    backgroundColor = if (customMode == "pages") colors.accent else Color.Transparent,
                                                    elevation = if (customMode == "pages") 2.dp else 0.dp,
                                                )
                                                .clickable { customMode = "pages"; customInputText = "3" }
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                        ) {
                                            Text(
                                                text = "Pages",
                                                color = if (customMode == "pages") Color.White else colors.textSecondary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clayPill(
                                                    backgroundColor = if (customMode == "verses") colors.accent else Color.Transparent,
                                                    elevation = if (customMode == "verses") 2.dp else 0.dp,
                                                )
                                                .clickable { customMode = "verses"; customInputText = "15" }
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                        ) {
                                            Text(
                                                text = "Verses",
                                                color = if (customMode == "verses") Color.White else colors.textSecondary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .width(60.dp)
                                                .clayCard(
                                                    shape = RoundedCornerShape(8.dp),
                                                    backgroundColor = if (isDark) Color(0xFF0F1A14) else Color(0xFFFFFFFF),
                                                    elevation = 1.dp,
                                                )
                                                .padding(horizontal = 8.dp, vertical = 6.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            BasicTextField(
                                                value = customInputText,
                                                onValueChange = { customInputText = it.filter { ch -> ch.isDigit() }.take(3) },
                                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                                                ),
                                                textStyle = TextStyle(
                                                    color = if (isDark) gold else Color(0xFF8E6900),
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    textAlign = TextAlign.Center,
                                                ),
                                                singleLine = true,
                                            )
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = customMode,
                                            fontSize = 12.sp,
                                            color = colors.textSecondary,
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clayPill(
                                            backgroundColor = if (isDark) Color(0xFF1E2E25) else Color(0xFFEDE8DD),
                                            elevation = 2.dp,
                                        )
                                        .clickable(onClick = onDismiss)
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "Cancel",
                                        color = colors.textSecondary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .clayPill(
                                            backgroundColor = colors.accent,
                                            elevation = 3.dp,
                                        )
                                        .clickable {
                                            val calculatedUnits = if (!isCustom) {
                                                selectedUnits
                                            } else {
                                                val num = customInputText.toIntOrNull() ?: 1
                                                if (customMode == "pages") {
                                                    (num * 2).coerceIn(1, 40)
                                                } else {
                                                    when {
                                                        num <= 5 -> 1
                                                        num <= 10 -> 2
                                                        num <= 20 -> 4
                                                        else -> ((num / 10) * 2).coerceIn(1, 40)
                                                    }
                                                }
                                            }
                                            pendingUnits = calculatedUnits
                                            pendingVerses = if (isCustom && customMode == "verses") {
                                                (customInputText.toIntOrNull() ?: 10).coerceAtLeast(1)
                                            } else {
                                                null
                                            }
                                            stage = DailyTargetStage.CONFIRMATION
                                        }
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = "Continue",
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    DailyTargetStage.CONFIRMATION -> {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Confirm daily portion",
                                color = if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D),
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.3).sp,
                                modifier = Modifier.padding(bottom = 6.dp),
                            )
                            Text(
                                text = "Review your new recitation commitment before updating your habit plan.",
                                color = colors.textSecondary,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                modifier = Modifier.padding(bottom = 16.dp),
                            )

                            // Current vs New Comparison Card
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clayCard(
                                        shape = RoundedCornerShape(18.dp),
                                        backgroundColor = if (isDark) Color(0xFF18221D) else Color(0xFFF5F1E8),
                                        elevation = 1.dp,
                                    )
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "CURRENT",
                                        maxLines = 1,
                                        autoSize = shrinkToFit(10.5.sp),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                        color = colors.textSecondary,
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = amountLabel(currentUnits),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D),
                                    )
                                }

                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Changes to",
                                    tint = gold,
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp)
                                        .size(20.dp),
                                )

                                Column(
                                    modifier = Modifier.weight(1.2f),
                                    horizontalAlignment = Alignment.End,
                                ) {
                                    Text(
                                        text = "NEW PORTION",
                                        maxLines = 1,
                                        autoSize = shrinkToFit(10.5.sp),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp,
                                        color = if (isDark) Color(0xFF8ED676) else Color(0xFF245847),
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = pendingVerses?.let { if (it == 1) "1 verse" else "$it verses" } ?: amountLabel(pendingUnits),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) gold else Color(0xFF8E6900),
                                    )
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            // Pace & Habit Projection Card
                            val pagesPerDay = pendingUnits / 2.0
                            val estDays = pendingVerses?.let { v -> kotlin.math.max(1, (6236 + v - 1) / v) } ?: kotlin.math.max(1, (Mushaf.PAGES / pagesPerDay).toInt())
                            val estMonths = kotlin.math.max(1, kotlin.math.round(estDays / 30.4).toInt())

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clayCard(
                                        shape = RoundedCornerShape(16.dp),
                                        backgroundColor = if (isDark) Color(0xFF13201A) else Color(0xFFEAF2ED),
                                        elevation = 1.dp,
                                    )
                                    .padding(14.dp),
                            ) {
                                Text(
                                    text = "HABIT PROJECTION",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.sp,
                                    color = if (isDark) Color(0xFF8ED676) else Color(0xFF245847),
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = if (pendingUnits == currentUnits && pendingVerses == null) {
                                        "You selected your active daily portion. Your recitation schedule and pace will continue without changes."
                                    } else if (estDays <= 365) {
                                        "At this pace, completing one full Khatmah (all 604 pages) takes approximately $estDays days (~$estMonths months)."
                                    } else {
                                        val years = String.format(java.util.Locale.US, "%.1f", estDays / 365.25)
                                        "At this pace, completing one full Khatmah (all 604 pages) takes approximately $years years (~$estDays days)."
                                    },
                                    fontSize = 12.5.sp,
                                    lineHeight = 17.sp,
                                    color = if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D),
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = if (isDark) Color(0xFF8ED676) else Color(0xFF245847),
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "Streak, bookmarks, and completed records stay intact.",
                                        fontSize = 11.5.sp,
                                        color = colors.textSecondary,
                                    )
                                }
                            }

                            Spacer(Modifier.height(18.dp))

                            // Bottom Buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clayPill(
                                            backgroundColor = if (isDark) Color(0xFF1E2E25) else Color(0xFFEDE8DD),
                                            elevation = 2.dp,
                                        )
                                        .clickable { stage = DailyTargetStage.SELECTION }
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = null,
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Text(
                                            text = "Back",
                                            color = colors.textSecondary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .clayPill(
                                            backgroundColor = colors.accent,
                                            elevation = 3.dp,
                                        )
                                        .clickable {
                                            onSelect(pendingUnits, pendingVerses)
                                            onDismiss()
                                        }
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Text(
                                            text = "Confirm Portion",
                                            color = Color.White,
                                            fontSize = 13.sp,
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
    }
}
