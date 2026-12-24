package com.mosman.wird.ui.firstrun

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mosman.wird.domain.DailyAmount
import com.mosman.wird.domain.FirstTrack
import com.mosman.wird.domain.Question
import com.mosman.wird.domain.ReadingDirection
import com.mosman.wird.domain.TrackType
import com.mosman.wird.domain.arrowLabel
import com.mosman.wird.ui.INTENTIONS
import com.mosman.wird.ui.PlainButton
import com.mosman.wird.ui.WirdIcons
import com.mosman.wird.ui.hairlineCard
import com.mosman.wird.ui.theme.LocalWirdColors
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

/*
 * The questions with a short list of answers: name, goal, days, order, amount, intention, and the
 * review of them all. Where to start and the reminder have files of their own.
 */

@Composable
internal fun NameQuestion(asking: Asking) = QuestionPage(
    Question.NAME, asking,
    title = "Give your track a name",
    hint = "You'll see it on Home and in reminders. Leave it empty and it's called ${FirstTrack.DEFAULT_NAME}.",
) {
    val name = asking.answers.name
    AnswerField(
        value = name,
        onChange = { asking.onAnswer(asking.answers.copy(name = it)) },
        label = "Track name",
        placeholder = FirstTrack.DEFAULT_NAME,
        maxLength = FirstTrack.MAX_NAME,
    )
    SmallText("${name.length}/${FirstTrack.MAX_NAME}", Modifier.fillMaxWidth().padding(top = 6.dp), TextAlign.End)
}

@Composable
internal fun GoalQuestion(asking: Asking) = QuestionPage(
    Question.GOAL, asking,
    title = "What are you hoping to do with this track?",
    hint = "This decides how the track talks to you, not what you can open.",
) {
    TrackType.entries.forEach { type ->
        OptionCard(
            title = type.label,
            chosen = asking.answers.type == type,
            onChoose = { asking.onAnswer(asking.answers.copy(type = type)) },
            detail = type.description,
            icon = type.firstRunIcon(),
            aside = type.arabicLabel,
        )
    }
}

internal fun TrackType.firstRunIcon() = when (this) {
    TrackType.TILAWAH -> WirdIcons.Quran
    TrackType.HIFZ -> WirdIcons.Bookmark
    TrackType.REVISION -> WirdIcons.Repeat
}

@Composable
internal fun DaysQuestion(asking: Asking) = QuestionPage(
    Question.DAYS, asking,
    title = "When do you want to work on this track?",
    hint = "On other days it stays quiet: no portion and no reminder.",
) {
    val answers = asking.answers
    OptionCard("Every day", answers.everyDay, { asking.onAnswer(answers.copy(everyDay = true)) })
    OptionCard(
        title = "Specific days",
        chosen = !answers.everyDay,
        onChoose = { asking.onAnswer(answers.copy(everyDay = false)) },
        detail = answers.days.size.let { if (it == 1) "1 day a week" else "$it days a week" }.takeIf { !answers.everyDay },
    )
    if (!answers.everyDay) {
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            DayOfWeek.entries.forEach { day ->
                DayButton(day, day in answers.days) { on ->
                    asking.onAnswer(answers.copy(days = if (on) answers.days + day else answers.days - day))
                }
            }
        }
    }
}

@Composable
private fun DayButton(day: DayOfWeek, on: Boolean, onChange: (Boolean) -> Unit) {
    val colors = LocalWirdColors.current
    val name = day.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(if (on) colors.action else colors.chip)
            .toggleable(on, role = Role.Checkbox, onValueChange = onChange)
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        Text(name.take(1), color = if (on) colors.onAction else colors.ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
internal fun OrderQuestion(asking: Asking) = QuestionPage(
    Question.ORDER, asking,
    title = "Which way will you read?",
    hint = "You can switch direction later without losing your place.",
) {
    @Composable
    fun way(direction: ReadingDirection, detail: String, tag: String? = null) = OptionCard(
        title = direction.arrowLabel(),
        chosen = asking.answers.direction == direction,
        onChoose = { asking.onAnswer(asking.answers.withDirection(direction)) },
        detail = detail,
        tag = tag,
    )
    way(
        ReadingDirection.TOWARDS_FATIHAH,
        "From the end toward the beginning. The usual madrasa order in Ghana and West Africa.",
        tag = "Default",
    )
    way(ReadingDirection.TOWARDS_NAS, "From the beginning toward the end, for a full khatmah.")
}

@Composable
internal fun AmountQuestion(asking: Asking) {
    val answers = asking.answers
    val days = if (answers.everyDay) "" else " Paces count the days you picked."
    QuestionPage(
        Question.AMOUNT, asking,
        title = "How much would you like to do each day?",
        hint = "Small and steady beats big and rare. You can change it any time.$days",
    ) {
        DailyAmount.entries.forEach { amount ->
            val chosen = answers.amount == amount
            val pace = answers.paceFor(amount)?.let { "At this pace, the whole Qur'an in $it" }
            OptionCard(
                title = amount.label,
                chosen = chosen,
                onChoose = { asking.onAnswer(answers.copy(amount = amount)) },
                detail = if (amount == DailyAmount.VERSES && !chosen) "Type how many" else pace,
            )
        }
        if (answers.amount == DailyAmount.VERSES) {
            UnderOption {
                FieldRow {
                    NumberField(answers.verses, { asking.onAnswer(answers.copy(verses = it)) }, "Verses a day")
                    Text("verses a day", color = LocalWirdColors.current.ink2, fontSize = 15.sp)
                }
            }
        }
        NoteRow(WirdIcons.Info, "Paces assume you finish on every day you picked.")
    }
}

@Composable
internal fun IntentionQuestion(asking: Asking) {
    val answers = asking.answers
    fun choose(intention: String?) = asking.onAnswer(answers.copy(intention = intention))
    val ownWords = answers.intention?.takeIf { it !in INTENTIONS }
    QuestionPage(
        Question.INTENTION, asking,
        title = "What are you hoping to achieve with this track?",
        hint = "Optional. It shows on your track, as a reminder of why you started.",
        secondary = "Skip this one",
        onSecondary = {
            choose(null)
            asking.onNext()
        },
    ) {
        INTENTIONS.forEach { OptionCard(it, answers.intention == it, { choose(it) }) }
        OptionCard("Something else", ownWords != null, { if (ownWords == null) choose("") })
        ownWords?.let {
            AnswerField(it, ::choose, "Your intention", placeholder = "In your own words", maxLength = FirstTrack.MAX_INTENTION)
        }
    }
}

/** Every answer, each with an Edit that goes back to its question. */
@Composable
internal fun ReviewQuestion(asking: Asking, onEdit: (Question) -> Unit) = QuestionPage(
    Question.REVIEW, asking,
    title = "Here's your Wird",
    hint = "Check it over. Tap Edit to change anything.",
    next = "Start my Wird",
) {
    val answers = asking.answers
    val rows = listOf(
        AnswerSaid(Question.NAME, WirdIcons.Quran, "Name", answers.trackName),
        AnswerSaid(Question.GOAL, answers.type.firstRunIcon(), "Reading goal", "${answers.type.label} · ${answers.type.arabicLabel}"),
        AnswerSaid(Question.DAYS, WirdIcons.Calendar, "Active days", answers.daysLabel()),
        AnswerSaid(Question.ORDER, WirdIcons.Repeat, "Reading order", answers.direction.arrowLabel()),
        AnswerSaid(Question.START, WirdIcons.Bookmark, "Starting point", "Page ${answers.startPage}: ${answers.startLabel()}"),
        AnswerSaid(Question.AMOUNT, WirdIcons.Sheet, "Each day", answers.amountLabel()),
        AnswerSaid(Question.INTENTION, WirdIcons.Leaf, "Intention", answers.intention ?: "None"),
        AnswerSaid(Question.REMINDER, WirdIcons.Bell, "Reminder", answers.reminderLabel()),
    )
    Column(Modifier.hairlineCard(RoundedCornerShape(18.dp))) {
        rows.forEachIndexed { i, row ->
            if (i > 0) RowRule()
            AnswerRow(row.icon, row.label, row.answer) {
                PlainButton(
                    text = "Edit",
                    onClick = { onEdit(row.question) },
                    modifier = Modifier.semantics { contentDescription = "Edit ${row.label.lowercase()}" },
                    ink = LocalWirdColors.current.icon,
                )
            }
        }
    }
}

private class AnswerSaid(
    val question: Question,
    val icon: ImageVector,
    val label: String,
    val answer: String,
)

@Composable
internal fun RowRule() {
    Box(Modifier.fillMaxWidth().heightIn(min = 1.dp).background(LocalWirdColors.current.rule))
}
