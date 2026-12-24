package com.mosman.wird.ui.firstrun

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mosman.wird.ui.WirdIcons
import com.mosman.wird.ui.theme.LocalWirdColors

/*
 * The small pieces every first-time screen is made of: headings, cards, options, chips, fields.
 */

@Composable
internal fun Heading(text: String, size: TextUnit = 30.sp, color: Color = LocalWirdColors.current.ink, align: TextAlign? = null) {
    Text(
        text = text,
        fontFamily = FontFamily.Serif,
        fontSize = size,
        lineHeight = size * 1.22f,
        fontWeight = FontWeight.SemiBold,
        color = color,
        textAlign = align,
        modifier = Modifier.fillMaxWidth().semantics { heading() },
    )
}

@Composable
internal fun BodyText(text: String, modifier: Modifier = Modifier, color: Color = LocalWirdColors.current.ink2, align: TextAlign? = null) {
    Text(text, modifier.fillMaxWidth().padding(top = 12.dp), color, fontSize = 16.sp, lineHeight = 25.sp, textAlign = align)
}

@Composable
internal fun SmallText(text: String, modifier: Modifier = Modifier, align: TextAlign? = null) {
    Text(text, modifier, LocalWirdColors.current.ink2, fontSize = 13.sp, lineHeight = 18.sp, textAlign = align)
}

/** The small capitals over a group of things. */
@Composable
internal fun OverLine(text: String, modifier: Modifier = Modifier.padding(top = 24.dp, bottom = 10.dp)) {
    Text(
        text = text.uppercase(),
        modifier = modifier,
        color = LocalWirdColors.current.ink2,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
    )
}

internal val CardShape = RoundedCornerShape(16.dp)

/** The new look's card: cream or deep green with a hairline. */
@Composable
internal fun Modifier.firstRunCard(shape: Shape = CardShape): Modifier {
    val colors = LocalWirdColors.current
    return background(colors.card, shape).border(BorderStroke(1.dp, colors.rule), shape)
}

@Composable
internal fun DiscIcon(icon: ImageVector) {
    val colors = LocalWirdColors.current
    Box(Modifier.size(44.dp).background(colors.disc, CircleShape), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = colors.icon, modifier = Modifier.size(22.dp))
    }
}

/** An icon in a circle beside a title and a line or two about it. */
@Composable
internal fun ExampleCard(icon: ImageVector, title: String, detail: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp).firstRunCard().padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DiscIcon(icon)
        Column {
            Text(title, color = LocalWirdColors.current.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            SmallText(detail, Modifier.padding(top = 2.dp))
        }
    }
}

/** A remark with a small icon in front. */
@Composable
internal fun NoteRow(icon: ImageVector, text: String, modifier: Modifier = Modifier.padding(top = 14.dp)) {
    val colors = LocalWirdColors.current
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(icon, contentDescription = null, tint = colors.icon, modifier = Modifier.padding(top = 1.dp).size(18.dp))
        Text(text, color = colors.ink2, fontSize = 14.sp, lineHeight = 20.sp)
    }
}

/** What is wrong with the answer. TalkBack reads it out as soon as it appears. */
@Composable
internal fun ProblemRow(text: String) {
    val colors = LocalWirdColors.current
    Row(
        modifier = Modifier.padding(top = 10.dp).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(WirdIcons.Info, contentDescription = null, tint = colors.goldText, modifier = Modifier.size(18.dp))
        Text(text, color = colors.ink, fontSize = 14.sp, lineHeight = 19.sp)
    }
}

/** Which intro screen this is, out of how many. */
@Composable
internal fun Dots(at: Int, count: Int, on: Color, off: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.semantics { contentDescription = "Screen ${at + 1} of $count" },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        repeat(count) { i ->
            Box(Modifier.size(width = if (i == at) 20.dp else 6.dp, height = 6.dp).background(if (i == at) on else off, CircleShape))
        }
    }
}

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

/** What hangs under a chosen option, lined up with its words. */
@Composable
internal fun UnderOption(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(start = 36.dp, bottom = 14.dp), content = content)
}

/** One answer said back: an icon, what it is, and what they chose. */
@Composable
internal fun AnswerRow(icon: ImageVector, label: String, answer: String, trailing: @Composable () -> Unit = {}) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DiscIcon(icon)
        Column(Modifier.weight(1f)) {
            SmallText(label)
            Text(answer, color = LocalWirdColors.current.ink, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium)
        }
        trailing()
    }
}
