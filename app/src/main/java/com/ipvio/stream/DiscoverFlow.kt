package com.ipvio.stream

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ipvio.stream.DiscoverFlowLogic as F
import com.ipvio.stream.DiscoverScreenLogic as S
import com.ipvio.stream.DiscoverScreenLogic.Choice
import kotlinx.coroutines.withContext

/*
 * T-377: the guided Discover flow. A short welcome screen, then one question per screen (genre, mood, time, type) under a
 * step rail that fills with the answers, then the results (DiscoverScreen.kt). Everything is centred. The rules: DESIGN.md
 * 4.1 (pills and chips, white focus), 4.3 (steps joined by a line), 4.5 (ghost posters while pictures load), section 3
 * (focus 1.04, 160 ms, no glow). The decisions live in DiscoverFlowLogic.
 */

/** Ease-out of the one authored motion of the flow: a new question slides in a little and fades up. */
private val EASE_OUT = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

/**
 * The welcome screen before the first question: a strip of real posters from the playlist, the title, one line on what
 * happens, "Let's go" (focused) and, when a choice is stored, "Same as last time" with the four answers under it. Below, one
 * line on how the profile learns, with the three actions that feed it as small marks.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DiscoverWelcome(on: Boolean, last: Choice?, onStart: () -> Unit, onLast: (Choice) -> Unit) {
    LaunchedEffect(Unit) { focusSoon(300) { runCatching { ContentFocus.req.requestFocus() }.getOrDefault(false) } }
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        WelcomePosters(on)
        Spacer(Modifier.height(dpx(34)))
        Text(
            F.WELCOME_TITLE, color = Tok.TextHi, fontSize = spx(54), lineHeight = spx(60), fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-1).sp, textAlign = TextAlign.Center, maxLines = 2
        )
        Spacer(Modifier.height(dpx(12)))
        Text(
            F.WELCOME_TEXT, color = Tok.TextMid, fontSize = spx(21), lineHeight = spx(30), textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = dpx(820))
        )
        Spacer(Modifier.height(dpx(30)))
        KeyGroup { group ->
            FlowRow(
                group,
                horizontalArrangement = Arrangement.spacedBy(dpx(16), Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(dpx(12))
            ) {
                // DESIGN.md 4.1 / B-134: the one main action is the accent pill; the second is a glass button
                HeroButton(F.START, AIcon.Right, true, Modifier.focusRequester(ContentFocus.req), 54) { onStart() }
                if (last != null) HeroButton(F.LAST_AGAIN, AIcon.History, false, Modifier, 54, showText = true) { onLast(last) }
            }
        }
        if (last != null) {
            Spacer(Modifier.height(dpx(12)))
            Text(
                raw = true, text = F.summary(last).joinToString("  ·  ") { Lang.tr(it) }, color = Tok.TextLow, fontSize = spx(17),
                textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = dpx(900))
            )
        }
        Spacer(Modifier.height(dpx(40)))
        Text(
            F.WELCOME_LEARN, color = Tok.TextLow, fontSize = spx(18), lineHeight = spx(26), textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = dpx(760))
        )
        Spacer(Modifier.height(dpx(14)))
        // The three actions on the results that teach Discover, as outline marks (not focusable: they only name the actions)
        Row(horizontalArrangement = Arrangement.spacedBy(dpx(12)), verticalAlignment = Alignment.CenterVertically) {
            Badge(S.MORE, fg = Tok.TextMid, icon = AIcon.Sparkle, iconTint = AccentMark)
            Badge(S.MY_LIST, fg = Tok.TextMid, icon = AIcon.Plus, iconTint = AccentMark)
            Badge(S.NOT_INTERESTED, fg = Tok.TextMid, icon = AIcon.EyeOff, iconTint = AccentMark)
        }
    }
}

/**
 * Seven posters of well rated titles from the playlist, fading to the edges. Private categories and adult titles (parental
 * control, as on Home) are left out. Until the candidate pool is ready, and for missing places, ghost posters (DESIGN.md 4.5).
 */
@Composable
private fun WelcomePosters(on: Boolean) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val items by produceState(emptyList<Item>(), on) {
        val pool = runCatching { DiscoverPool.get(ctx, on) }.getOrNull() ?: return@produceState
        val keys = PrivateCats.keys
        val par = PrivateCats.parental
        val adultOff = Parental.adultOffHome
        val ids = withContext(kotlinx.coroutines.Dispatchers.Default) {
            val ok = pool.filter { c ->
                !c.restricted && !S.restricted(c.isTv, c.group, c.title, keys, par) && !(adultOff && ParentalLogic.isAdult(c.group, c.title))
            }
            F.welcomePicks(ok)
        }
        value = withContext(BgWork.io) { DiscoverPool.items(ids) }
    }
    val n = F.WELCOME_POSTERS
    Row(horizontalArrangement = Arrangement.spacedBy(dpx(14)), verticalAlignment = Alignment.CenterVertically) {
        for (i in 0 until n) {
            val a = F.posterAlpha(i, n)
            // The middle poster is a little larger: the strip reads as a fan without any tilt
            val big = i == (n - 1) / 2
            val w = if (big) dpx(132) else dpx(112)
            Box(Modifier.width(w).height(w * 1.5f).graphicsLayer { alpha = a }) {
                val item = items.getOrNull(F.pickForSlot(i, n))
                if (item == null) Box(Modifier.fillMaxSize().ghostOutline())
                else WelcomePoster(item)
            }
        }
    }
}

/** One poster of the welcome strip: the TMDB poster, else the provider's cover; a ghost outline while nothing has loaded. */
@Composable
private fun WelcomePoster(item: Item) {
    val m = rememberMeta(item)
    val url = m?.poster?.let { cardPoster(it) } ?: item.logo?.takeIf { it.isNotBlank() }
    val shape = RoundedCornerShape(DS.RadiusCard)
    Box(Modifier.fillMaxSize().clip(shape).ghostOutline()) {
        if (url != null) ArtImage(url, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
}

/**
 * One question of the picker: the step rail, the question and its answers as chips, centred. OK on a chip stores the answer
 * and goes to the next question; on the last question the results are computed ([onPick] gets done = true). The chosen
 * answer has the focus when the question opens. [forward] says from which side the question slides in.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DiscoverQuestion(choice: Choice, step: Int, forward: Boolean, busy: Boolean, coverage: Int?, onPick: (Choice, Boolean) -> Unit) {
    LaunchedEffect(step) { focusSoon(300) { runCatching { ContentFocus.req.requestFocus() }.getOrDefault(false) } }
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        StepRail(step, choice)
        Spacer(Modifier.height(dpx(48)))
        // key(step): every question is a new block with its own entrance; the old one is gone at once (hard cut, DESIGN.md 3)
        key(step) {
            val enter = remember { Animatable(if (Look.motion == 0) 1f else 0f) }
            LaunchedEffect(Unit) { if (enter.value < 1f) enter.animateTo(1f, tween(260, easing = EASE_OUT)) }
            val shift = with(LocalDensity.current) { dpx(36).toPx() } * (if (forward) 1f else -1f)
            Column(
                Modifier.fillMaxWidth().graphicsLayer {
                    val v = enter.value
                    alpha = 0.3f + 0.7f * v
                    translationX = (1f - v) * shift
                },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    F.QUESTIONS[step], color = Tok.TextHi, fontSize = spx(46), lineHeight = spx(54), fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.8).sp, textAlign = TextAlign.Center, maxLines = 2
                )
                Spacer(Modifier.height(dpx(34)))
                FlowRow(
                    Modifier.widthIn(max = dpx(1300)),
                    horizontalArrangement = Arrangement.spacedBy(dpx(16), Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(dpx(16))
                ) {
                    val last = S.nextStep(step) == null
                    @Composable
                    fun <T> chips(values: List<T>, selected: T, label: (T) -> String, pick: (T) -> Choice) {
                        for (v in values) {
                            val sel = v == selected
                            ChoiceChip(label(v), sel, if (sel) Modifier.focusRequester(ContentFocus.req) else Modifier) { onPick(pick(v), last) }
                        }
                    }
                    when (step) {
                        // One question per screen: every genre fits, so no "Show more" (T-275i) is needed here
                        0 -> chips(S.genreRow(true, choice.genre).first, choice.genre, S::genreText) { choice.copy(genre = it) }
                        1 -> chips(DiscoverLogic.Mood.values().toList(), choice.mood, S::moodText) { choice.copy(mood = it) }
                        2 -> chips(DiscoverLogic.TimeSlot.values().toList(), choice.time, S::timeText) { choice.copy(time = it) }
                        else -> chips(DiscoverLogic.ContentType.values().toList(), choice.type, S::typeText) { choice.copy(type = it) }
                    }
                }
            }
        }
        Spacer(Modifier.height(dpx(40)))
        // The room is kept so nothing jumps when it shows
        Box(Modifier.height(dpx(40)), contentAlignment = Alignment.Center) {
            if (busy) LoadingCircle(dpx(34))
        }
        coverage?.takeIf { S.lowCoverage(it) }?.let {
            Spacer(Modifier.height(dpx(10)))
            Text(raw = true, text = Lang.tr(S.COVERAGE_LABEL) + ": $it %", color = Accent2, fontSize = DS.TextHint, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(S.COVERAGE_LOW, color = Tok.TextLow, fontSize = DS.TextHint, textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = dpx(820)))
        }
        // DESIGN.md 4.3 key hints: grey text at the bottom. Touch screens use the system Back and need no hint.
        if (!isTouch() && step > 0) {
            Spacer(Modifier.height(dpx(18)))
            Text(F.HINT_BACK, color = Tok.TextLow, fontSize = DS.TextHint, textAlign = TextAlign.Center)
        }
    }
}

/** Width of one node of the step rail (circle, label and the line halves to its neighbours). */
private val RAIL_NODE get() = dpx(190)
private val RAIL_DOT get() = dpx(40)

/**
 * DESIGN.md 4.3 Steps: four numbers joined by a line. An answered step is an accent circle with its answer under it (so the
 * choice so far is always in view); the current one has a white ring; the next ones are hairline circles. Not focusable:
 * Back walks the questions.
 */
@Composable
private fun StepRail(current: Int, choice: Choice) {
    Row(verticalAlignment = Alignment.Top) {
        for (i in 0 until S.STEPS) {
            val st = F.railState(i, current)
            Box(Modifier.width(RAIL_NODE)) {
                val y = RAIL_DOT / 2
                if (i > 0) Box(Modifier.align(Alignment.TopStart).offset(y = y).width(RAIL_NODE / 2).height(1.dp).background(if (i <= current) AccentMark else DS.GlassLine))
                if (i < S.STEPS - 1) Box(Modifier.align(Alignment.TopEnd).offset(y = y).width(RAIL_NODE / 2).height(1.dp).background(if (i < current) AccentMark else DS.GlassLine))
                Column(Modifier.align(Alignment.TopCenter), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(RAIL_DOT).clip(CircleShape)
                            .background(if (st == F.RailState.DONE) AccentMark else Bg)
                            .border(if (st == F.RailState.CURRENT) 2.dp else DS.Line, when (st) {
                                F.RailState.DONE -> AccentMark
                                F.RailState.CURRENT -> Color.White
                                F.RailState.NEXT -> DS.GlassLine
                            }, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (st == F.RailState.DONE) AppIcon(AIcon.Check, OnAccent, size = dpx(18))
                        else Text(raw = true, text = (i + 1).toString(), color = if (st == F.RailState.CURRENT) Tok.TextHi else Tok.TextLow, fontSize = spx(18), fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(dpx(10)))
                    Text(
                        F.railLabel(i, current, choice),
                        color = when (st) {
                            F.RailState.DONE -> Accent2
                            F.RailState.CURRENT -> Tok.TextHi
                            F.RailState.NEXT -> Tok.TextLow
                        },
                        fontSize = spx(17), fontWeight = if (st == F.RailState.NEXT) FontWeight.Normal else FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = RAIL_NODE - dpx(16))
                    )
                }
            }
        }
    }
}

/** Minimum width of an answer chip: four fit in a row of the question, so the rows line up (longer labels grow, none is cut). */
private val CHIP_MIN_WIDTH get() = dpx(230)

/**
 * One answer of a question: a solid key, the focus fills it with the deep accent colour. The chosen
 * answer has an accent line, accent text and a dot in the left padding, so the label stays centred and nothing moves when the choice
 * changes (B-429). Larger than before: one question fills the screen, so the chips are read from the sofa.
 */
@Composable
private fun ChoiceChip(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val sc by animateFloatAsState(if (f) focusScale(1.04f) else 1f, focusTween(), label = "choiceChip")
    val shape = RoundedCornerShape(DS.RadiusKey)
    FocusInkScope(f) {
        Box(
            modifier.widthIn(min = CHIP_MIN_WIDTH).focusZoom { sc }
                .clip(shape).background(focusFill(f, Surf2)).focusOutline(f, shape).keyEdge()
                .border(if (selected && !f) 2.dp else DS.Line, if (f) Accent2 else if (selected) AccentMark else Color.Transparent, shape)
                .onFocusChanged { f = it.isFocused }.clickable(onClick = onClick)
                .touchTarget().heightIn(min = dpx(76)).padding(horizontal = dpx(30)),
            contentAlignment = Alignment.Center
        ) {
            if (selected) Box(Modifier.align(Alignment.CenterStart).offset(x = -dpx(16)).size(dpx(9)).clip(CircleShape).background(if (f) focusInk() else AccentMark))
        Text(text, color = if (selected && !f) Accent2 else Tok.TextHi, fontSize = spx(23), fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}
