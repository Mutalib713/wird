package com.mosman.wird.ui

import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.mosman.wird.ui.theme.LocalWirdColors
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier

/*
 * The old Home's overflow menu. Nothing opens it: Settings has its own button on Home now.
 */

/**
 * Home's overflow menu.
 *
 * **This is where the More tab went.** PROFILE.md § 5t — Settings was never a destination
 * you visit alongside your wird; it is a drawer you open, change one thing in, and leave.
 * It was spending a quarter of the navigation bar.
 *
 * Two items, both real and both wired to state that already existed. Modelled on the
 * reference Mutalib sent: Quran for Android's overflow carries a night-mode *checkbox*,
 * toggled where you are rather than buried three taps into settings.
 */
@Composable
fun HomeMenu(
    dark: Boolean,
    onNightMode: () -> Unit,
    onBookmarks: () -> Unit,
    onSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalWirdColors.current
    DropdownMenu(
        expanded = true,
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceRaised,
    ) {
        DropdownMenuItem(
            text = { Text("Bookmarks & Recents", color = colors.onSurfaceRaised) },
            leadingIcon = {
                BookmarkGlyph(
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp),
                )
            },
            onClick = onBookmarks,
        )
        DropdownMenuItem(
            text = { Text("Night mode", color = colors.onSurfaceRaised) },
            trailingIcon = {
                Checkbox(
                    checked = dark,
                    onCheckedChange = { onNightMode() },
                    colors = CheckboxDefaults.colors(
                        checkedColor = colors.accent,
                        uncheckedColor = colors.textSecondary,
                        checkmarkColor = colors.surface,
                    ),
                )
            },
            onClick = onNightMode,
        )
        DropdownMenuItem(
            text = { Text("Settings", color = colors.onSurfaceRaised) },
            onClick = onSettings,
        )
    }
}
