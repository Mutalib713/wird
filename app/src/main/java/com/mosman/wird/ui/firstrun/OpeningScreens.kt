package com.mosman.wird.ui.firstrun

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mosman.wird.R
import com.mosman.wird.ui.LakeGreeting
import com.mosman.wird.ui.LakePicture
import com.mosman.wird.ui.PlainButton
import com.mosman.wird.ui.PrimaryButton
import com.mosman.wird.ui.WirdIcons
import com.mosman.wird.ui.theme.LocalWirdColors
import com.mosman.wird.ui.theme.PaletteTokens

/*
 * The first screen and the last one before the questions, both on the lake that Home has.
 */

/** The lake close up, with the app's name in the sky. */
@Composable
internal fun WelcomeScreen(onNext: () -> Unit, onSkip: () -> Unit) {
    val colors = LocalWirdColors.current
    BoxWithConstraints(Modifier.fillMaxSize().background(colors.field)) {
        Image(
            painter = painterResource(if (colors.isDark) R.drawable.lake_tall_night else R.drawable.lake_tall_day),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.BottomEnd,
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.67f),
        )
        Brand(small = maxHeight < 700.dp, Modifier.align(Alignment.TopCenter).statusBarsPadding())
        // The words bring their own background, so they stay readable when large text pushes them up over the lake.
        val fade = 48.dp
        val ground = Brush.verticalGradient(
            listOf(colors.field.copy(alpha = 0f), colors.field),
            endY = with(LocalDensity.current) { fade.toPx() },
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .background(ground)
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, top = fade, end = 24.dp)
                .navigationBarsPadding()
                .padding(bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Heading("Build a lasting connection with the Qur'an.", 34.sp)
            BodyText("A small portion each day, sized to your life. Wird keeps your place and keeps count.", Modifier.padding(bottom = 12.dp))
            IntroDots(0)
            PrimaryButton("See how it works", onNext, Modifier.fillMaxWidth())
            PlainButton("Skip the introduction", onSkip, Modifier.fillMaxWidth(), ink = colors.ink)
        }
    }
}

/** What comes next, and a name to greet them by. The name appears in the sky as they type, where Home shows it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReadyScreen(readerName: String, onName: (String) -> Unit, onNext: () -> Unit, onDefaults: () -> Unit) {
    val colors = LocalWirdColors.current
    val scroll = rememberScrollState()
    // While the keyboard is open, only the question and the main button stay, so the name in the sky is in view too.
    val typing = WindowInsets.isImeVisible
    Column(Modifier.fillMaxSize().background(colors.field)) {
        // The picture scrolls with the words, so the keyboard can't push the name box off a small phone.
        Column(Modifier.weight(1f).verticalScroll(scroll)) {
            Box(Modifier.fillMaxWidth().heightIn(min = 300.dp)) {
                LakePicture()
                // Fades as it scrolls up, so it never runs into the clock.
                LakeGreeting(readerName, Modifier.graphicsLayer { alpha = (1f - scroll.value / 40.dp.toPx()).coerceIn(0f, 1f) })
            }
            Column(Modifier.padding(horizontal = 24.dp)) {
                AnimatedVisibility(visible = !typing) {
                    Column {
                        Heading("Let's create your first reading track.")
                        BodyText("Eight short questions: what you'll read, when, where you start and how much each day. You can change any answer later.")
                    }
                }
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
            if (!typing) IntroDots(INTRO_SCREENS - 1)
            PrimaryButton("Create my reading track", onNext, Modifier.fillMaxWidth())
            if (!typing) PlainButton("Use the defaults instead", onDefaults, Modifier.fillMaxWidth(), ink = colors.ink)
        }
    }
}

/** The leaf and the name. Smaller on a short screen, so it stays clear of the sun. */
@Composable
private fun Brand(small: Boolean, modifier: Modifier) {
    val colors = LocalWirdColors.current
    Column(modifier.padding(top = if (small) 12.dp else 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            imageVector = WirdIcons.Leaf,
            contentDescription = null,
            tint = if (colors.isDark) PaletteTokens.nightGoldText else colors.ink,
            modifier = Modifier.size(if (small) 40.dp else 60.dp),
        )
        Text("Wird", color = colors.ink, fontFamily = FontFamily.Serif, fontSize = if (small) 32.sp else 44.sp, fontWeight = FontWeight.SemiBold)
    }
}
