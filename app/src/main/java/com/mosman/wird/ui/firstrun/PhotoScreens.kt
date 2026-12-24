package com.mosman.wird.ui.firstrun

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mosman.wird.R
import com.mosman.wird.ui.PlainButton
import com.mosman.wird.ui.PrimaryButton
import com.mosman.wird.ui.WirdIcons
import com.mosman.wird.ui.theme.LocalWirdColors
import com.mosman.wird.ui.theme.PaletteTokens
import com.mosman.wird.ui.theme.SetStatusBarAppearance

/*
 * The first screen and the last one before the questions, each over a photo of the Ghana National
 * Mosque. Credits are on the About page and in design-source/new-look/CREDITS.md.
 */

/** The mosque at sunset, melting into deep green. The same in light and dark mode. */
@Composable
internal fun WelcomeScreen(onNext: () -> Unit, onSkip: () -> Unit) {
    val night = PaletteTokens.deep
    val dawn = PaletteTokens.cream
    SetStatusBarAppearance(isLightBackground = false)
    Box(Modifier.fillMaxSize().background(night)) {
        // Tall enough to run on behind the heading, and lined up to its right, to keep the minaret off the logo.
        Box(Modifier.fillMaxWidth().fillMaxHeight(0.68f)) {
            Image(
                painter = painterResource(R.drawable.welcome_sunset),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopEnd,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to night.copy(alpha = 0.3f),
                        0.3f to night.copy(alpha = 0f),
                        0.6f to night.copy(alpha = 0f),
                        0.86f to night.copy(alpha = 0.88f),
                        1f to night,
                    ),
                ),
            )
            Brand(dawn, Modifier.statusBarsPadding())
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .padding(bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Heading("Build a lasting connection with the Qur'an.", 34.sp, dawn)
            BodyText("A small portion each day, sized to your life. Wird keeps your place and keeps count.", color = dawn.copy(alpha = 0.86f))
            Dots(0, INTRO_SCREENS, dawn, dawn.copy(alpha = 0.35f), Modifier.padding(top = 20.dp, bottom = 14.dp))
            PrimaryButton("See how it works", onNext, Modifier.fillMaxWidth(), background = dawn, ink = night)
            PlainButton("Skip the introduction", onSkip, Modifier.fillMaxWidth(), ink = dawn.copy(alpha = 0.86f))
        }
    }
}

/** The mosque by day, what comes next, and a name to greet them by. */
@Composable
internal fun ReadyScreen(readerName: String, onName: (String) -> Unit, onNext: () -> Unit, onDefaults: () -> Unit) {
    val colors = LocalWirdColors.current
    Column(Modifier.fillMaxSize().background(colors.field)) {
        // The photo scrolls with the words, so the keyboard can't push the name box off a small phone.
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Box(Modifier.fillMaxWidth().height(270.dp)) {
                Image(
                    painter = painterResource(R.drawable.ready_day),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    colorFilter = if (colors.isDark) NIGHT_PHOTO else null,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(120.dp)
                        .background(Brush.verticalGradient(listOf(colors.field.copy(alpha = 0f), colors.field))),
                )
                Brand(colors.ink, Modifier.statusBarsPadding())
            }
            Column(Modifier.padding(horizontal = 24.dp)) {
                Heading("Let's create your first reading track.")
                BodyText("Eight short questions: what you'll read, when, where you start and how much each day. You can change any answer later.")
                OverLine("What should we call you?")
                AnswerField(
                    value = readerName,
                    onChange = onName,
                    label = "Your name",
                    placeholder = "Your name (optional)",
                    maxLength = 30,
                    capitals = KeyboardCapitalization.Words,
                )
                SmallText("Only used to greet you. It stays on this phone.", Modifier.padding(top = 6.dp, bottom = 16.dp))
            }
        }
        Column(
            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)).padding(horizontal = 24.dp).padding(top = 8.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            IntroDots(INTRO_SCREENS - 1)
            PrimaryButton("Create my reading track", onNext, Modifier.fillMaxWidth())
            PlainButton("Use the defaults instead", onDefaults, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun Brand(ink: Color, modifier: Modifier) {
    Row(
        modifier = modifier.padding(start = 24.dp, top = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(WirdIcons.Leaf, contentDescription = null, tint = ink, modifier = Modifier.size(26.dp))
        Text("Wird", color = ink, fontFamily = FontFamily.Serif, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** The day photo at night: 55% as bright and a little less colourful. */
private val NIGHT_PHOTO = ColorFilter.colorMatrix(
    ColorMatrix().apply {
        setToSaturation(0.8f)
        timesAssign(ColorMatrix().apply { setToScale(0.55f, 0.55f, 0.55f, 1f) })
    },
)
