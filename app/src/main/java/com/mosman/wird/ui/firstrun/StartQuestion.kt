package com.mosman.wird.ui.firstrun

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mosman.wird.domain.Question
import com.mosman.wird.domain.ReadingDirection
import com.mosman.wird.domain.StartBy
import com.mosman.wird.domain.SurahIndex
import com.mosman.wird.ui.SurahJumpSheet
import com.mosman.wird.ui.WirdIcons
import com.mosman.wird.ui.hairlineCard
import com.mosman.wird.ui.theme.LocalWirdColors

/** An-Nās, An-Naba', Al-Fātiḥah, Al-Kahf and Yā-Sīn: where people most often begin. */
private val QUICK_PICKS = listOf(114, 78, 1, 18, 36)

/** Where the track begins: a sūrah, a page, or one exact verse. */
@Composable
internal fun StartQuestion(asking: Asking) {
    val answers = asking.answers
    var choosingSurah by remember { mutableStateOf(false) }
    fun chooseSurah(number: Int, by: StartBy) =
        asking.onAnswer(answers.copy(startBy = by, surah = number, ayah = 1, startChosen = true))

    QuestionPage(
        Question.START, asking,
        title = "Where would you like to begin?",
        hint = if (answers.direction == ReadingDirection.TOWARDS_FATIHAH) {
            "Reading toward Al-Fātiḥah, most people start at An-Nās."
        } else {
            "Reading toward An-Nās, most people start at Al-Fātiḥah."
        },
    ) {
        StartByTabs(answers.startBy) { by ->
            // Changing to pages keeps the place already picked.
            asking.onAnswer(answers.copy(startBy = by, page = answers.startPage ?: answers.page, startChosen = true))
        }
        if (answers.startBy == StartBy.PAGE) {
            FieldRow {
                NumberField(answers.page, { asking.onAnswer(answers.copy(page = it, startChosen = true)) }, "Page", maxDigits = 3)
                Text("of 604", color = LocalWirdColors.current.ink2, fontSize = 15.sp)
            }
        } else {
            SurahBox(answers.surah) { choosingSurah = true }
        }
        if (answers.startBy == StartBy.VERSE) {
            FieldRow {
                Text("Verse", color = LocalWirdColors.current.ink2, fontSize = 15.sp)
                NumberField(answers.ayah, { asking.onAnswer(answers.copy(ayah = it, startChosen = true)) }, "Verse", maxDigits = 3)
                Text("of ${SurahIndex.byNumber(answers.surah)?.verses}", color = LocalWirdColors.current.ink2, fontSize = 15.sp)
            }
        }
        OverLine("Quick picks", Modifier.padding(top = 20.dp, bottom = 10.dp))
        QuickPicks(chosen = answers.surah.takeIf { answers.startBy == StartBy.SURAH }) { chooseSurah(it, StartBy.SURAH) }
        answers.startPage?.let { StartResult(it, answers.startLabel()) }
    }

    if (choosingSurah) {
        SurahJumpSheet(
            onDismiss = { choosingSurah = false },
            onPick = {
                choosingSurah = false
                chooseSurah(it.number, answers.startBy)
            },
            title = "Start at which sūrah?",
            note = "Your track begins here. You can change it later.",
        )
    }
}

@Composable
private fun StartByTabs(chosen: StartBy, onChoose: (StartBy) -> Unit) {
    val colors = LocalWirdColors.current
    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp).background(colors.chip, CircleShape).padding(4.dp)) {
        StartBy.entries.forEach { by ->
            val on = by == chosen
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(CircleShape)
                    .background(if (on) colors.card else colors.chip)
                    .selectable(selected = on, role = Role.Tab) { onChoose(by) },
                contentAlignment = Alignment.Center,
            ) {
                Text(by.label, color = if (on) colors.ink else colors.ink2, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun SurahBox(number: Int, onOpen: () -> Unit) {
    val colors = LocalWirdColors.current
    val shape = RoundedCornerShape(14.dp)
    val name = SurahIndex.byNumber(number)?.name
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(colors.card)
            .border(1.dp, colors.ink2, shape)
            .clickable(role = Role.Button, onClickLabel = "Choose another sūrah", onClick = onOpen)
            .semantics { contentDescription = "Sūrah: $number. $name" }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text("$number. $name", color = colors.ink, fontSize = 16.sp)
        Icon(WirdIcons.ChevronDown, contentDescription = null, tint = colors.icon, modifier = Modifier.size(20.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickPicks(chosen: Int?, onPick: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        QUICK_PICKS.mapNotNull(SurahIndex::byNumber).forEach { surah ->
            PickChip("${surah.name} · p. ${surah.firstPage}", surah.number == chosen) { onPick(surah.number) }
        }
    }
}

@Composable
private fun StartResult(page: Int, verse: String) {
    Column(Modifier.fillMaxWidth().padding(top = 16.dp).hairlineCard().padding(horizontal = 16.dp, vertical = 14.dp)) {
        SmallText("You'll start on page $page")
        Text(verse, Modifier.padding(top = 2.dp), LocalWirdColors.current.ink, fontSize = 15.sp, lineHeight = 21.sp)
    }
}
