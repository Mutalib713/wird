package com.mosman.wird.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mosman.wird.data.AskGemini
import com.mosman.wird.data.WirdStore
import com.mosman.wird.domain.AskReply
import com.mosman.wird.domain.Sources
import com.mosman.wird.domain.hasPersonalDetails
import com.mosman.wird.ui.theme.LocalWirdColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/*
 * Open questions to Gemini, from the Companion. Off until the reader has read the notice and said yes.
 */

/** [say] adds a line from Wird to the conversation. */
@Stable
internal class OpenQuestions(
    private val store: WirdStore,
    private val scope: CoroutineScope,
    private val say: (text: String, sources: Sources?) -> Unit,
) {
    /** Null while this is off. */
    var installId by mutableStateOf(store.askGeminiId)
        private set

    /** The question that is waiting for the notice to be answered. "" when Settings opened the notice. */
    var waitingForYes by mutableStateOf<String?>(null)
        private set

    var isAsking by mutableStateOf(false)
        private set

    fun ask(question: String) {
        val id = installId
        when {
            hasPersonalDetails(question) -> say(HAS_DETAILS, null)
            id == null -> waitingForYes = question
            isAsking -> say("Still on your last question. One moment.", null)
            else -> scope.launch {
                isAsking = true
                when (val reply = AskGemini.ask(question, id)) {
                    is AskReply.Problem -> say(reply.said, null)
                    is AskReply.Answered -> say(reply.answer, Sources(reply.verses, reply.hadith))
                }
                isAsking = false
            }
        }
    }

    fun openNotice() {
        waitingForYes = ""
    }

    fun turnOn() {
        installId = AskGemini.newInstallId().also { store.askGeminiId = it }
        val question = waitingForYes
        waitingForYes = null
        if (!question.isNullOrEmpty()) ask(question)
    }

    fun turnOff() {
        installId = null
        store.askGeminiId = null
    }

    fun notNow() {
        val question = waitingForYes
        waitingForYes = null
        if (!question.isNullOrEmpty()) say("That's fine. Nothing was sent. You can turn this on in Settings, under Data & Privacy.", null)
    }

    private companion object {
        const val HAS_DETAILS = "I haven't sent that. It looks like it has a phone number or an email address in it, " +
            "and Google keeps what it's sent. Take that out and ask me again."
    }
}

/**
 * What the reader agrees to. PROFILE § 5bi: the question goes to Google, Google may use it, people there may
 * read it. The age is Google's rule for this service, not Wird's.
 */
@Composable
internal fun OpenQuestionsNoticeDialog(questions: OpenQuestions) {
    if (questions.waitingForYes == null) return
    val colors = LocalWirdColors.current
    var isAdult by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = questions::notNow,
        containerColor = colors.card,
        title = { Text("Ask Gemini?", color = colors.ink, fontFamily = FontFamily.Serif) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(
                    "Open questions are answered by Gemini, Google's AI. This is the one part of Wird that sends your words anywhere.",
                    "Only the question you type is sent, with a random number for this phone. Your reading, recordings and chat stay here.",
                    "Google may use your question to improve its products, and people there may read it. Leave out names, numbers and anything private.",
                    "It can be wrong. Every answer shows its verses, so you can check. For rulings, ask a scholar you trust.",
                ).forEach { Text(it, color = colors.ink, fontSize = 14.sp, lineHeight = 20.sp) }
                Row(
                    modifier = Modifier.heightIn(min = 48.dp).toggleable(isAdult, role = Role.Checkbox) { isAdult = it },
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = isAdult,
                        onCheckedChange = null,
                        colors = CheckboxDefaults.colors(
                            checkedColor = colors.action,
                            uncheckedColor = colors.ink2,
                            checkmarkColor = colors.onAction,
                        ),
                    )
                    Text("I'm 18 or older. Google asks for this.", Modifier.weight(1f), colors.ink, fontSize = 14.sp)
                }
            }
        },
        confirmButton = { PrimaryButton("Turn it on", questions::turnOn, enabled = isAdult) },
        dismissButton = { PlainButton("Not now", questions::notNow) },
    )
}
