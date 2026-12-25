package com.mosman.wird.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mosman.wird.ui.theme.LocalWirdColors

/*
 * The new look's three buttons: the main one, the quiet one beside it, and a plain text one.
 */

@Composable
internal fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    background: Color = LocalWirdColors.current.action,
    ink: Color = LocalWirdColors.current.onAction,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = background,
            contentColor = ink,
            disabledContainerColor = background.copy(alpha = 0.45f),
            disabledContentColor = ink.copy(alpha = 0.7f),
        ),
        contentPadding = PaddingValues(horizontal = if (icon == null) 18.dp else 10.dp, vertical = 6.dp),
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, modifier = Modifier.padding(end = 8.dp).size(18.dp))
        ButtonText(text)
    }
}

@Composable
internal fun QuietButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    val colors = LocalWirdColors.current
    PrimaryButton(text, onClick, modifier, icon = icon, background = colors.chip, ink = colors.ink)
}

@Composable
internal fun PlainButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    ink: Color = LocalWirdColors.current.ink2,
) {
    TextButton(
        onClick = onClick,
        colors = ButtonDefaults.textButtonColors(contentColor = ink),
        modifier = modifier.heightIn(min = 48.dp),
    ) { ButtonText(text) }
}

@Composable
private fun ButtonText(text: String) {
    Text(text, fontSize = 15.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
}
