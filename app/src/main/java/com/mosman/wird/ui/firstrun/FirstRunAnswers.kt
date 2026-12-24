package com.mosman.wird.ui.firstrun

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mosman.wird.ui.CardShape
import com.mosman.wird.ui.theme.LocalWirdColors

/*
 * What the reader answers with in the first-time questions: cards, chips and boxes to type in.
 */

/** One answer out of several. [aside] sits small beside the title, and [tag] in gold after it. */
@Composable
internal fun OptionCard(
    title: String,
    chosen: Boolean,
    onChoose: () -> Unit,
    detail: String? = null,
    icon: ImageVector? = null,
    aside: String? = null,
    tag: String? = null,
) {
    val colors = LocalWirdColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .heightIn(min = 64.dp)
            .clip(CardShape)
            .background(colors.card)
            .border(if (chosen) 2.dp else 1.dp, if (chosen) colors.mark else colors.rule, CardShape)
            .selectable(selected = chosen, role = Role.RadioButton, onClick = onChoose)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) DiscIcon(icon) else RadioMark(chosen)
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f, fill = false), colors.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                aside?.let { SmallText(it, Modifier.padding(start = 6.dp)) }
                tag?.let {
                    Text(
                        text = it,
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .background(colors.tile, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        color = colors.goldText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
            detail?.let { Text(it, Modifier.padding(top = 3.dp), colors.ink2, fontSize = 14.sp, lineHeight = 20.sp) }
        }
        if (icon != null) RadioMark(chosen)
    }
}

@Composable
private fun RadioMark(chosen: Boolean) {
    val colors = LocalWirdColors.current
    Box(
        modifier = Modifier.size(22.dp).border(2.dp, if (chosen) colors.mark else colors.ink2, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (chosen) Box(Modifier.size(12.dp).background(colors.mark, CircleShape))
    }
}

/** A small rounded button that stays pressed. */
@Composable
internal fun PickChip(text: String, chosen: Boolean, onClick: () -> Unit) {
    val colors = LocalWirdColors.current
    Box(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .clip(CircleShape)
            .background(if (chosen) colors.action else colors.chip)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { selected = chosen }
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (chosen) colors.onAction else colors.ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

/** A box to type in. */
@Composable
internal fun AnswerField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    maxLength: Int = Int.MAX_VALUE,
    capitals: KeyboardCapitalization = KeyboardCapitalization.Sentences,
) {
    FirstRunField(
        value, { onChange(it.take(maxLength)) }, label, modifier.fillMaxWidth(), placeholder,
        KeyboardOptions(capitalization = capitals, imeAction = ImeAction.Done),
    )
}

/** A box for a number. An empty box is null, never 0. */
@Composable
internal fun NumberField(value: Int?, onChange: (Int?) -> Unit, label: String, maxDigits: Int = 4) {
    FirstRunField(
        value = value?.toString().orEmpty(),
        onChange = { typed -> onChange(typed.filter(Char::isDigit).take(maxDigits).toIntOrNull()) },
        label = label,
        modifier = Modifier.width(104.dp),
        placeholder = "",
        keyboard = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        align = TextAlign.Center,
    )
}

@Composable
private fun FirstRunField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier,
    placeholder: String,
    keyboard: KeyboardOptions,
    align: TextAlign = TextAlign.Start,
) {
    val colors = LocalWirdColors.current
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = TextStyle(fontSize = 16.sp, textAlign = align),
        placeholder = { Text(placeholder, color = colors.ink2, fontSize = 16.sp) },
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = keyboard,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = colors.ink,
            unfocusedTextColor = colors.ink,
            focusedContainerColor = colors.card,
            unfocusedContainerColor = colors.card,
            focusedBorderColor = colors.mark,
            unfocusedBorderColor = colors.ink2,
            cursorColor = colors.mark,
        ),
        modifier = modifier.semantics { contentDescription = label },
    )
}

/** Words on both sides of a small field: "Verse [255] of 286". */
@Composable
internal fun FieldRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.padding(top = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/**
 * What hangs under a chosen option, lined up with its words. It scrolls itself into view: on a small phone
 * it can open below the edge of the screen, and the tap would seem to have done nothing.
 */
@Composable
internal fun UnderOption(content: @Composable ColumnScope.() -> Unit) {
    val intoView = remember { BringIntoViewRequester() }
    LaunchedEffect(Unit) { intoView.bringIntoView() }
    Column(Modifier.bringIntoViewRequester(intoView).fillMaxWidth().padding(start = 36.dp, bottom = 14.dp), content = content)
}
