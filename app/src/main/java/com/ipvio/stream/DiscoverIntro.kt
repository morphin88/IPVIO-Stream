package com.ipvio.stream

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import com.ipvio.stream.DiscoverIntroLogic as I

/**
 * T-275g: the first-run intro of IPVIO Discover (plan section 4, point 3): the empty-state picture, a title, three short
 * lines (what it does, what it learns from, that it is optional) and three pills "Turn on Discover", "Customize",
 * "Skip for now". No dialog. Shown inside the Discover screen ([DiscoverScreen], no stored choice yet) and, full screen, as
 * the setup step for new users ([DiscoverSetupStep]). [first] goes on "Turn on Discover".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiscoverIntro(first: Modifier = Modifier, onAnswer: (I.Answer) -> Unit) {
    Column(
        Modifier.widthIn(max = dpx(900)),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(dpx(10))
    ) {
        // DESIGN.md 4.5 Empty: ghost posters with the icon; the first line is its text
        EmptyState(AIcon.Sparkle, I.TITLE, I.WHAT)
        for (line in I.LINES.drop(1)) {
            Text(line, color = Tok.TextLow, fontSize = spx(19), lineHeight = spx(27), textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = dpx(24)))
        }
        // DESIGN.md 4.1: pills, glass at rest, white focus; the first answer has the focus. Wraps on a narrow phone screen.
        FlowRow(
            Modifier.padding(top = dpx(18)),
            horizontalArrangement = Arrangement.spacedBy(dpx(14), Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(dpx(12))
        ) {
            PillButton(I.label(I.Answer.TURN_ON), first, icon = AIcon.Sparkle) { onAnswer(I.Answer.TURN_ON) }
            PillButton(I.label(I.Answer.CUSTOMIZE), icon = AIcon.Gear) { onAnswer(I.Answer.CUSTOMIZE) }
            PillButton(I.label(I.Answer.SKIP)) { onAnswer(I.Answer.SKIP) }
        }
    }
}

/** Stores the answer [a] in the existing main switch `on` of `ipvio_discover` and tells the menu and the screen. */
fun discoverAnswer(ctx: android.content.Context, a: I.Answer) {
    DiscoverStore.setFlag(ctx, DiscoverPrefsLogic.K_ON, I.storedOn(a))
    DiscoverGate.changed()
}

/**
 * T-275g: the setup step for new users after the first playlist ([I.askInSetup], decided in `MainActivity`). Full screen
 * on the page background (DESIGN.md 4.6 vignette, as "Add playlist"); Back counts as "Skip for now". [onDone] gets the
 * answer after it was stored; "Customize" then opens Settings > Discover (the caller switches the tab).
 */
@Composable
fun DiscoverSetupStep(onDone: (I.Answer) -> Unit) {
    val ctx = LocalContext.current
    val first = remember { FocusRequester() }
    val answer: (I.Answer) -> Unit = { a -> discoverAnswer(ctx, a); onDone(a) }
    BackHandler { answer(I.BACK) }
    LaunchedEffect(Unit) { focusSoon(FocusSwapLogic.waitMs(150)) { runCatching { first.requestFocus() }.getOrDefault(false) } }
    Box(
        Modifier.fillMaxSize()
            .background(Bg)
            .background(Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.35f)), radius = 1400f))
            .padding(horizontal = DS.PageX, vertical = DS.PageY),
        contentAlignment = Alignment.Center
    ) {
        DiscoverIntro(Modifier.focusRequester(first), answer)
    }
}
