package com.mosman.wird.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mosman.wird.domain.Surah
import com.mosman.wird.ui.theme.LocalWirdColors
import com.mosman.wird.ui.theme.clayCard

/*
 * The switch in the track editor for a track that reads one sūrah again and again.
 */

/** While it is on, the track has no daily amount and no reading order: it is always all of [surah]. */
@Composable
internal fun RepeatSurahField(surah: Surah, repeats: Boolean, onRepeatsChange: (Boolean) -> Unit) {
    val colors = LocalWirdColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clayCard(shape = RoundedCornerShape(14.dp), backgroundColor = colors.field, elevation = 1.dp)
            .toggleable(repeats, role = Role.Switch, onValueChange = onRepeatsChange)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Repeat this sūrah", color = colors.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(
                text = if (repeats) {
                    "All ${surah.verses} verses of ${surah.name}, each day this track is due."
                } else {
                    "For one you read again and again, like Al-Kahf on Fridays."
                },
                color = colors.ink2,
                fontSize = 12.sp,
                lineHeight = 16.sp,
            )
        }
        // The whole row is the switch, so TalkBack shouldn't find a second one inside it.
        ClaySwitch(repeats, onRepeatsChange, Modifier.clearAndSetSemantics {})
    }
}
