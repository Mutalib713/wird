package com.mosman.wird.ui.firstrun

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mosman.wird.domain.FirstTrack
import com.mosman.wird.domain.Question
import com.mosman.wird.ui.PlainButton
import com.mosman.wird.ui.PrimaryButton
import com.mosman.wird.ui.WirdIcons
import com.mosman.wird.ui.theme.LocalWirdColors

/*
 * The frames the first-time screens sit in. What scrolls is in the middle, and the buttons stay put
 * at the bottom, above the keyboard.
 */

@Composable
internal fun FirstRunPage(
    buttons: @Composable ColumnScope.() -> Unit,
    top: @Composable ColumnScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().background(LocalWirdColors.current.field).safeDrawingPadding()) {
        top()
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 4.dp, bottom = 16.dp),
            content = content,
        )
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 8.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = buttons,
        )
    }
}

/** An intro screen: Skip at the top, dots and Continue at the bottom. */
@Composable
internal fun IntroPage(at: Int, onNext: () -> Unit, onSkip: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    FirstRunPage(
        top = { PlainButton("Skip", onSkip, Modifier.align(Alignment.End).padding(end = 12.dp)) },
        buttons = {
            IntroDots(at)
            PrimaryButton("Continue", onNext, Modifier.fillMaxWidth())
        },
        content = content,
    )
}

@Composable
internal fun IntroDots(at: Int) {
    val colors = LocalWirdColors.current
    Dots(at, INTRO_SCREENS, colors.mark, colors.ink2.copy(alpha = 0.35f), Modifier.padding(top = 8.dp, bottom = 12.dp))
}

/** The welcome, five screens about the app, and the start of the questions. */
internal const val INTRO_SCREENS = 7

/** What a question needs to know about where it is, and what its buttons do. */
internal class Asking(
    val answers: FirstTrack,
    val onAnswer: (FirstTrack) -> Unit,
    /** Changing one answer from the review, so Next goes back there. */
    val editing: Boolean,
    val onNext: () -> Unit,
    val onBack: () -> Unit,
)

/** A setup question, with the answers so far under the progress bar and what is wrong at the end. */
@Composable
internal fun QuestionPage(
    question: Question,
    asking: Asking,
    title: String,
    hint: String,
    next: String = if (asking.editing) "Save and go back" else "Next",
    secondary: String = "Back",
    onSecondary: () -> Unit = asking.onBack,
    content: @Composable ColumnScope.() -> Unit,
) {
    val problem = asking.answers.problemWith(question)
    FirstRunPage(
        top = { QuestionTop(question, asking) },
        buttons = {
            PrimaryButton(next, asking.onNext, Modifier.fillMaxWidth(), enabled = problem == null)
            PlainButton(secondary, onSecondary, Modifier.fillMaxWidth())
        },
    ) {
        Box(Modifier.padding(top = 14.dp)) { Heading(title, 25.sp) }
        Text(
            text = hint,
            modifier = Modifier.padding(top = 8.dp, bottom = 18.dp),
            color = LocalWirdColors.current.ink2,
            fontSize = 15.sp,
            lineHeight = 22.sp,
        )
        content()
        problem?.let { ProblemRow(it) }
    }
}

@Composable
private fun QuestionTop(question: Question, asking: Asking) {
    val colors = LocalWirdColors.current
    val step = question.ordinal
    val steps = Question.entries.size
    Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp).heightIn(min = 52.dp), contentAlignment = Alignment.Center) {
        IconButton(onClick = asking.onBack, modifier = Modifier.align(Alignment.CenterStart)) {
            Icon(WirdIcons.Back, contentDescription = "Back", tint = colors.ink)
        }
        Text(
            text = if (question == Question.REVIEW) "Your Wird" else "Create reading track",
            color = colors.ink,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 6.dp)
            .semantics { contentDescription = "Step ${step + 1} of $steps" },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        repeat(steps) { i ->
            Box(Modifier.weight(1f).height(4.dp).background(if (i <= step) colors.mark else colors.chip, CircleShape))
        }
    }
    val said = asking.answers.saidBefore(question)
    Text(
        text = if (said.isEmpty()) {
            buildAnnotatedString { append("Step ${step + 1} of $steps") }
        } else {
            buildAnnotatedString {
                withStyle(SpanStyle(color = colors.ink, fontWeight = FontWeight.Medium)) { append(said.first()) }
                said.drop(1).forEach { append(" · $it") }
            }
        },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 4.dp),
        color = colors.ink2,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        textAlign = TextAlign.Start,
    )
}
