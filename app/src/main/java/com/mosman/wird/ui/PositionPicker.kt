package com.mosman.wird.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mosman.wird.data.WirdStore
import com.mosman.wird.ui.theme.clayCard

/*
 * Choosing where you are in the Qur'an, by surah and then by page.
 */

@Composable
internal fun PositionPicker(
    onPositionChanged: (Pair<Int, Int>?, Int) -> Unit,
    surahTranslated: Boolean,
    positionSearchActive: Boolean,
    positionQuery: String,
    positionFocusRequester: FocusRequester,
    pickingPageForSurah: Int?,
    store: WirdStore,
    isDark: Boolean,
    onBack: () -> Unit,
    onCurrentPositionLabelChange: (String) -> Unit,
    onPositionSearchActiveChange: (Boolean) -> Unit,
    onPositionQueryChange: (String) -> Unit,
    onPickingPageForSurahChange: (Int?) -> Unit,
) {
    if (pickingPageForSurah != null) {
        FullMushafPagePicker(
            initialPage = pickingPageForSurah!!,
            onAyahPicked = { surahNum, ayahNum, page ->
                val newVerse = surahNum to ayahNum
                store.positionPage = page
                store.startVerse = newVerse
                onCurrentPositionLabelChange(positionLabelFor(newVerse, page))
                onPositionChanged(newVerse, page)
                onPickingPageForSurahChange(null)
                onBack()
                onPositionSearchActiveChange(false)
                onPositionQueryChange("")
            },
            onClose = {
                onPickingPageForSurahChange(null)
            },
        )
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            if (!positionSearchActive) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clayCard(
                                    shape = CircleShape,
                                    backgroundColor = if (isDark) Color(0xFF16251E) else Color.White,
                                    highlightColor = Color.White.copy(alpha = if (isDark) 0.15f else 0.95f),
                                    shadowColor = if (isDark) Color.Black.copy(alpha = 0.5f) else Color(0xFF8C7D6B).copy(alpha = 0.22f),
                                    elevation = 3.dp,
                                )
                                .clickable { onBack() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to settings",
                                tint = if (isDark) Color(0xFF93DB7A) else Color(0xFF1E3F32),
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        Spacer(Modifier.width(14.dp))

                        Column {
                            Text(
                                text = "Starting Point",
                                color = if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.5).sp,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Select any Sūrah to pick starting page & ayah",
                                color = if (isDark) Color(0xFF8FA597) else Color(0xFF4B5551),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }

                    // Tactile Clay Search Button
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clayCard(
                                shape = CircleShape,
                                backgroundColor = if (isDark) Color(0xFF16251E) else Color.White,
                                highlightColor = Color.White.copy(alpha = if (isDark) 0.15f else 0.95f),
                                shadowColor = if (isDark) Color.Black.copy(alpha = 0.5f) else Color(0xFF8C7D6B).copy(alpha = 0.22f),
                                elevation = 3.dp,
                            )
                            .clickable { onPositionSearchActiveChange(true) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search Sūrah",
                            tint = if (isDark) Color(0xFF93DB7A) else Color(0xFF1E3F32),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            } else {
                // Active Search Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp)
                            .clayCard(
                                shape = RoundedCornerShape(999.dp),
                                backgroundColor = if (isDark) Color(0xFF13201A) else Color.White,
                                highlightColor = Color.White.copy(alpha = if (isDark) 0.15f else 0.95f),
                                shadowColor = if (isDark) Color.Black.copy(alpha = 0.5f) else Color(0xFF8C7D6B).copy(alpha = 0.2f),
                                elevation = 3.dp,
                            )
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = Color(0xFF50A773),
                                modifier = Modifier.size(19.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (positionQuery.isEmpty()) {
                                    Text(
                                        text = "Search by name or number...",
                                        color = if (isDark) Color(0xFF6E8276) else Color(0xFF8C7D6B),
                                        fontSize = 13.5.sp,
                                    )
                                }
                                BasicTextField(
                                    value = positionQuery,
                                    onValueChange = { onPositionQueryChange(it) },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        fontSize = 14.sp,
                                        color = if (isDark) Color(0xFFE4E9E5) else Color(0xFF17382D),
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    cursorBrush = SolidColor(Color(0xFF50A773)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(positionFocusRequester),
                                )
                            }
                            if (positionQuery.isNotEmpty()) {
                                Text(
                                    text = "Clear",
                                    color = if (isDark) Color(0xFF93DB7A) else Color(0xFF50A773),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clickable { onPositionQueryChange("") }
                                        .padding(start = 6.dp, end = 2.dp),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(10.dp))

                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clayCard(
                                shape = CircleShape,
                                backgroundColor = if (isDark) Color(0xFF16251E) else Color.White,
                                highlightColor = Color.White.copy(alpha = if (isDark) 0.15f else 0.95f),
                                shadowColor = if (isDark) Color.Black.copy(alpha = 0.5f) else Color(0xFF8C7D6B).copy(alpha = 0.22f),
                                elevation = 3.dp,
                            )
                            .clickable {
                                onPositionSearchActiveChange(false)
                                onPositionQueryChange("")
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close search",
                            tint = if (isDark) Color(0xFF8FA597) else Color(0xFF4B5551),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                if (positionQuery.isNotBlank()) {
                    val matchCount = remember(positionQuery) { searchSurahs(positionQuery).size }
                    Text(
                        text = if (matchCount == 1) "1 MATCH FOUND" else "$matchCount MATCHES FOUND",
                        color = if (isDark) Color(0xFF8FA597) else Color(0xFF6A7C73),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            SurahList(
                onPick = { surah ->
                    onPickingPageForSurahChange(surah.firstPage)
                },
                onOpenPage = { page ->
                    onPickingPageForSurahChange(page)
                },
                showTranslatedName = surahTranslated,
                searchQuery = if (positionSearchActive) positionQuery else "",
                contentPadding = PaddingValues(bottom = 32.dp),
            )
        }
    }
}
