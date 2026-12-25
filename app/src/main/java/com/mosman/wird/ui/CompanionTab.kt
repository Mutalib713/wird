package com.mosman.wird.ui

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import com.mosman.wird.data.AskGemini
import com.mosman.wird.domain.Speaker
import com.mosman.wird.domain.Turn
import com.mosman.wird.ui.theme.LocalWirdColors

/**
 * Companion tab in the new look (PROFILE § 5bj, PLAN task 28): ask something, pick a suggestion, or
 * go back to this track's conversation.
 */
@Composable
fun CompanionTab(
    turns: List<Turn>,
    trackName: String,
    onAsk: (String) -> Unit,
    onOpenChat: () -> Unit,
    onClearChat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalWirdColors.current
    var confirmingClear by remember { mutableStateOf(false) }
    // The app greets first, so a greeting alone is not a conversation yet.
    val lastAsked = turns.lastOrNull { it.who == Speaker.YOU }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.field)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        Spacer(Modifier.height(18.dp))
        Text(
            text = "Companion",
            style = TextStyle(
                fontFamily = FontFamily.Serif,
                fontSize = 30.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.ink,
            ),
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Ask questions, explore and understand the Qur'an better.",
            fontSize = 15.sp,
            color = colors.ink2,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(16.dp))
        AskBar(onAsk)
        Spacer(Modifier.height(20.dp))
        SectionLabel("Suggested", Modifier.padding(horizontal = 4.dp, vertical = 6.dp))
        Suggestions(onAsk)
        Spacer(Modifier.height(16.dp))
        if (!AskGemini.isBuiltIn) OpenQuestionsNotice()
        Spacer(Modifier.height(20.dp))
        RecentHeader(onClear = if (lastAsked != null) ({ confirmingClear = true }) else null)
        if (lastAsked != null) {
            ConversationCard(lastAsked, trackName, onOpenChat)
        } else {
            NoConversations()
        }
        Spacer(Modifier.height(80.dp))
    }

    if (confirmingClear) {
        ClearChatDialog(
            onConfirm = {
                confirmingClear = false
                onClearChat()
            },
            onDismiss = { confirmingClear = false },
        )
    }
}

private val SUGGESTIONS = listOf(
    "What does the Qur'an say about patience?",
    "Why is Surah Al-Kahf important?",
    "What does the Qur'an say about Jesus?",
    "Explain this ayah",
)

@Composable
private fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium,
        color = LocalWirdColors.current.ink,
        modifier = modifier,
    )
}

@Composable
private fun AskBar(onAsk: (String) -> Unit) {
    val colors = LocalWirdColors.current
    var typed by remember { mutableStateOf("") }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(colors.card)
            .padding(start = 16.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = WirdIcons.Search,
            contentDescription = null,
            tint = colors.ink2,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        BasicTextField(
            value = typed,
            onValueChange = { typed = it },
            singleLine = true,
            textStyle = TextStyle(fontSize = 15.sp, color = colors.ink),
            cursorBrush = SolidColor(colors.action),
            modifier = Modifier.weight(1f),
            decorationBox = { innerTextField ->
                if (typed.isEmpty()) {
                    Text("Ask a question...", color = colors.ink2, fontSize = 15.sp)
                }
                innerTextField()
            },
        )
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(colors.action)
                .clickable {
                    val asked = typed.trim()
                    if (asked.isNotEmpty()) {
                        onAsk(asked)
                        typed = ""
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = WirdIcons.Send,
                contentDescription = "Send",
                tint = colors.onAction,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun Suggestions(onAsk: (String) -> Unit) {
    val colors = LocalWirdColors.current
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        SUGGESTIONS.forEach { question ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = colors.card),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onAsk(question) },
            ) {
                Text(
                    text = question,
                    fontSize = 15.sp,
                    color = colors.ink,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                )
            }
        }
    }
}

/** Says plainly that open questions are not answered yet, before anyone asks one. */
@Composable
private fun OpenQuestionsNotice() {
    val colors = LocalWirdColors.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.tile),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = WirdIcons.Cloud,
                contentDescription = "Coming soon",
                tint = colors.goldText,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = "Open questions, like \"What does the Qur'an say about patience?\", come next. They will need the internet.",
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = colors.ink,
            )
        }
    }
}

/** [onClear] is null when there is nothing to clear. */
@Composable
private fun RecentHeader(onClear: (() -> Unit)?) {
    val colors = LocalWirdColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SectionLabel("Recent conversations")
        if (onClear != null) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onClear)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = WirdIcons.Trash,
                    contentDescription = "Clear",
                    tint = colors.ink2,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = "Clear",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.ink2,
                )
            }
        }
    }
}

/**
 * This track's own conversation: the last thing asked, and when.
 *
 * ⚠ Three invented ones used to stand here ("Patience in Islam, 3 days ago"), on every phone, for
 * people who had never asked anything.
 */
@Composable
private fun ConversationCard(lastAsked: Turn, trackName: String, onOpen: () -> Unit) {
    val colors = LocalWirdColors.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(colors.disc, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = WirdIcons.Chat,
                    contentDescription = "Conversation",
                    tint = colors.icon,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lastAsked.text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "$trackName · ${whenSaid(lastAsked.at)}",
                    fontSize = 13.sp,
                    color = colors.ink2,
                )
            }
            Icon(
                imageVector = WirdIcons.ChevronRight,
                contentDescription = "Open",
                tint = colors.ink2,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun NoConversations() {
    val colors = LocalWirdColors.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = "No recent conversations. Ask a question or pick a prompt above to start a fresh chat.",
            fontSize = 14.sp,
            color = colors.ink2,
            lineHeight = 20.sp,
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Composable
private fun ClearChatDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val colors = LocalWirdColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Clear recent conversations?",
                style = TextStyle(
                    fontFamily = FontFamily.Serif,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink,
                ),
            )
        },
        text = {
            Text(
                text = "Are you sure you want to clear your chat history? This will clear recent conversations and reset your active reflection session.",
                fontSize = 14.sp,
                color = colors.ink2,
                lineHeight = 20.sp,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = "Clear", color = colors.danger, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancel", color = colors.ink)
            }
        },
        containerColor = colors.card,
        shape = RoundedCornerShape(18.dp),
    )
}
