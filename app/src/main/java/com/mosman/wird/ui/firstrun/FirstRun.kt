package com.mosman.wird.ui.firstrun

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.mosman.wird.domain.FirstTrack
import com.mosman.wird.domain.Question
import com.mosman.wird.ui.theme.LocalWirdColors
import com.mosman.wird.ui.theme.SetStatusBarAppearance

/*
 * The first time Wird opens: seven screens about the app, nine questions that make the first track,
 * the microphone, and "Your Wird is ready". Home and its tour come after.
 *
 * From Mutalib's images of 7 October 2026. The working design is design-source/new-look/prototype.
 */

/** Every screen in order. Next is one down, Back is one up. */
private enum class Step(val question: Question? = null) {
    WELCOME, TRACKS, SEVERAL_TRACKS, WHOLE_QURAN, CONSISTENCY, COMPANION, READY,
    NAME(Question.NAME), GOAL(Question.GOAL), DAYS(Question.DAYS), ORDER(Question.ORDER),
    START(Question.START), AMOUNT(Question.AMOUNT), INTENTION(Question.INTENTION),
    REMINDER(Question.REMINDER), REVIEW(Question.REVIEW),
    MICROPHONE, CREATED;

    val next: Step get() = entries[ordinal + 1]
    val previous: Step get() = entries[ordinal - 1]
}

/** Where the reader asked to land when they finished. */
enum class FirstStop { HOME, WIRD_TAB }

@Composable
fun FirstRun(onDone: (track: FirstTrack, readerName: String, goTo: FirstStop) -> Unit) {
    var step by rememberSaveable { mutableStateOf(Step.WELCOME) }
    var answers by rememberSaveable { mutableStateOf(FirstTrack()) }
    var readerName by rememberSaveable { mutableStateOf("") }
    var editing by rememberSaveable { mutableStateOf(false) }
    var micAllowed by rememberSaveable { mutableStateOf<Boolean?>(null) }

    val askMicrophone = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        micAllowed = granted
        step = Step.CREATED
    }

    fun next() {
        step = if (editing) Step.REVIEW else step.next
        editing = false
    }

    fun back() {
        step = if (editing) Step.REVIEW else step.previous
        editing = false
    }

    BackHandler(enabled = step != Step.WELCOME) { back() }
    SetStatusBarAppearance(isLightBackground = !LocalWirdColors.current.isDark)

    val asking = Asking(answers, { answers = it }, editing, ::next, ::back)
    val skip = { step = Step.READY }

    Crossfade(step, animationSpec = tween(200), label = "first_run") { shown ->
        when (shown) {
            Step.WELCOME -> WelcomeScreen(::next, skip)
            Step.TRACKS -> TracksIntro(::next, skip)
            Step.SEVERAL_TRACKS -> SeveralTracksIntro(::next, skip)
            Step.WHOLE_QURAN -> WholeQuranIntro(::next, skip)
            Step.CONSISTENCY -> ConsistencyIntro(::next, skip)
            Step.COMPANION -> CompanionIntro(::next, skip)
            Step.READY -> ReadyScreen(readerName, { readerName = it }, ::next, onDefaults = {
                answers = FirstTrack()
                step = Step.MICROPHONE
            })
            Step.NAME -> NameQuestion(asking)
            Step.GOAL -> GoalQuestion(asking)
            Step.DAYS -> DaysQuestion(asking)
            Step.ORDER -> OrderQuestion(asking)
            Step.START -> StartQuestion(asking)
            Step.AMOUNT -> AmountQuestion(asking)
            Step.INTENTION -> IntentionQuestion(asking)
            Step.REMINDER -> ReminderQuestion(asking)
            Step.REVIEW -> ReviewQuestion(asking) { question ->
                editing = true
                step = Step.entries.first { it.question == question }
            }
            Step.MICROPHONE -> MicrophoneScreen(
                onAllow = { askMicrophone.launch(Manifest.permission.RECORD_AUDIO) },
                onLater = ::next,
            )
            Step.CREATED -> ReadyToStartScreen(
                answers = answers,
                micAllowed = micAllowed,
                onHome = { onDone(answers, readerName, FirstStop.HOME) },
                onWird = { onDone(answers, readerName, FirstStop.WIRD_TAB) },
            )
        }
    }
}
