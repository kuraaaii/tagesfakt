package de.tagesfakt.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.tagesfakt.app.data.Fact
import de.tagesfakt.app.data.FactDay
import de.tagesfakt.app.data.Source
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale
import kotlin.math.absoluteValue

/** Weiche Feder ohne Nachfedern fürs Blättern per Pfeil, Punkt oder „Zu heute“. */
private val PageSpring = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMediumLow,
)

@Composable
fun TodayTab(
    days: List<FactDay>,
    favorites: Set<LocalDate>,
    onToggleFavorite: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lastIndex = days.lastIndex
    val pagerState = rememberPagerState(initialPage = lastIndex) { days.size }
    val scope = rememberCoroutineScope()

    // Die Einblend-Animation läuft nur einmal beim Öffnen der App (nicht nach Drehen usw.).
    var introPlayed by rememberSaveable { mutableStateOf(false) }
    val playIntro = remember { !introPlayed }
    val revealedPages = remember { mutableSetOf<Int>() }
    LaunchedEffect(Unit) { introPlayed = true }

    val goTo: (Int) -> Unit = { target ->
        scope.launch {
            pagerState.animateScrollToPage(
                page = target.coerceIn(0, lastIndex),
                animationSpec = PageSpring,
            )
        }
    }
    val current = pagerState.currentPage

    Column(
        modifier
            .fillMaxSize()
            .background(Palette.Background)
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            )
    ) {
        TopBar(showToday = current != lastIndex, onToday = { goTo(lastIndex) })
        DayNavigator(
            days = days,
            current = current,
            onPrev = { goTo(current - 1) },
            onNext = { goTo(current + 1) },
        )
        if (days.size > 1) {
            PageDots(pagerState = pagerState, days = days, onPick = goTo)
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            beyondViewportPageCount = 1,
            key = { days[it].date.toEpochDay() },
        ) { page ->
            val day = days[page]
            FactPage(
                day = day,
                isFavorite = day.date in favorites,
                onToggleFavorite = { onToggleFavorite(day.date) },
                playIntro = playIntro && page == lastIndex && revealedPages.add(page),
                modifier = Modifier.graphicsLayer {
                    // 0 = Seite steht mittig, 1 = Seite ist eine volle Breite weg.
                    val distance = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                        .absoluteValue
                        .coerceIn(0f, 1f)
                    alpha = mix(1f, 0.25f, distance)
                    val scale = mix(1f, 0.94f, distance)
                    scaleX = scale
                    scaleY = scale
                },
            )
        }
    }
}

@Composable
private fun TopBar(showToday: Boolean, onToday: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(60.dp)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Palette.Accent)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = "Tagesfakt",
            fontFamily = Grotesk,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            letterSpacing = (-0.2).sp,
        )
        Spacer(Modifier.weight(1f))
        AnimatedVisibility(
            visible = showToday,
            enter = fadeIn(tween(220)) +
                scaleIn(spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium), initialScale = 0.8f),
            exit = fadeOut(tween(150)) + scaleOut(tween(150), targetScale = 0.8f),
            label = "today-button",
        ) {
            PillButton(text = "Zu heute", onClick = onToday)
        }
    }
}

@Composable
private fun DayNavigator(
    days: List<FactDay>,
    current: Int,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        RoundButton(enabled = current > 0, description = "Vorheriger Tag", onClick = onPrev) {
            Chevron(pointsLeft = true)
        }
        AnimatedContent(
            targetState = current,
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center,
            transitionSpec = {
                val forward = targetState > initialState
                val enter = slideInHorizontally(tween(340, easing = EmphasizedDecelerate)) { width ->
                    if (forward) width / 4 else -width / 4
                } + fadeIn(tween(260, delayMillis = 40))
                val exit = slideOutHorizontally(tween(200, easing = EmphasizedAccelerate)) { width ->
                    if (forward) -width / 4 else width / 4
                } + fadeOut(tween(140))
                (enter togetherWith exit).using(SizeTransform(clip = false))
            },
            label = "day-label",
        ) { index ->
            val day = days[index.coerceIn(0, days.lastIndex)]
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = day.relativeLabel.uppercase(Locale.GERMAN),
                    color = Palette.Accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                )
                Spacer(Modifier.height(3.dp))
                Text(text = day.dateLabel, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
        }
        RoundButton(enabled = current < days.lastIndex, description = "Nächster Tag", onClick = onNext) {
            Chevron(pointsLeft = false)
        }
    }
}

/** Die Punkte folgen dem Finger beim Wischen: Breite und Farbe werden stufenlos überblendet. */
@Composable
private fun PageDots(pagerState: PagerState, days: List<FactDay>, onPick: (Int) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        days.forEachIndexed { index, day ->
            Box(
                Modifier
                    .size(width = 30.dp, height = 32.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Tab,
                        onClickLabel = "${day.relativeLabel} anzeigen",
                    ) { onPick(index) }
                    .semantics { contentDescription = "${day.relativeLabel}, ${day.dateLabel}" }
                    .drawBehind {
                        val position = pagerState.currentPage + pagerState.currentPageOffsetFraction
                        val active = (1f - (position - index).absoluteValue).coerceIn(0f, 1f)
                        val h = 6.dp.toPx()
                        val w = mix(6.dp.toPx(), 20.dp.toPx(), active)
                        drawRoundRect(
                            color = lerp(Palette.DotIdle, Palette.Accent, active),
                            topLeft = Offset((size.width - w) / 2f, (size.height - h) / 2f),
                            size = Size(w, h),
                            cornerRadius = CornerRadius(h / 2f),
                        )
                    }
            )
        }
    }
}

@Composable
internal fun FactPage(
    day: FactDay,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    playIntro: Boolean,
    modifier: Modifier = Modifier,
) {
    val fact = day.fact
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(top = 18.dp, bottom = 40.dp)
    ) {
        Reveal(order = 0, play = playIntro) { FactHeader(fact, isFavorite, onToggleFavorite) }
        Spacer(Modifier.height(28.dp))
        Reveal(order = 1, play = playIntro) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Palette.Border)
            )
        }
        Spacer(Modifier.height(28.dp))
        Reveal(order = 2, play = playIntro) { Explanation(fact) }
        if (fact.sources.isNotEmpty()) {
            Spacer(Modifier.height(32.dp))
            Reveal(order = 3, play = playIntro) { Sources(fact.sources) }
        }
    }
}

/** Blendet einen Abschnitt gestaffelt von unten ein, aber nur wenn [play] beim ersten Anzeigen true ist. */
@Composable
private fun Reveal(order: Int, play: Boolean, content: @Composable () -> Unit) {
    val visibleState = remember { MutableTransitionState(!play).apply { targetState = true } }
    val offsetPx = with(LocalDensity.current) { 28.dp.roundToPx() }
    val delay = 60 + 90 * order
    AnimatedVisibility(
        visibleState = visibleState,
        enter = fadeIn(tween(480, delayMillis = delay, easing = EmphasizedDecelerate)) +
            slideInVertically(tween(620, delayMillis = delay, easing = EmphasizedDecelerate)) { offsetPx },
        exit = ExitTransition.None,
        label = "reveal",
    ) {
        content()
    }
}

@Composable
private fun FactHeader(fact: Fact, isFavorite: Boolean, onToggleFavorite: () -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = fact.category.uppercase(Locale.GERMAN),
                color = Palette.Accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Palette.AccentChip)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
            Spacer(Modifier.weight(1f))
            StarButton(checked = isFavorite, onToggle = onToggleFavorite)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = fact.fact,
            fontFamily = Grotesk,
            fontWeight = FontWeight.SemiBold,
            fontSize = 34.sp,
            lineHeight = 38.sp,
            letterSpacing = (-0.6).sp,
            modifier = Modifier.semantics { heading() },
        )
        if (fact.lead.isNotBlank()) {
            Spacer(Modifier.height(14.dp))
            Text(text = fact.lead, color = Palette.TextLead, fontSize = 17.sp, lineHeight = 25.sp)
        }
    }
}

@Composable
private fun Explanation(fact: Fact) {
    Column {
        SectionLabel("Die Erklärung")
        Spacer(Modifier.height(14.dp))
        Text(text = fact.text, color = Palette.TextBody, fontSize = 16.sp, lineHeight = 26.sp)
        if (fact.points.isNotEmpty()) {
            Spacer(Modifier.height(18.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                fact.points.forEach { point ->
                    Row {
                        Box(
                            Modifier
                                .padding(top = 9.dp)
                                .size(6.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Palette.Accent)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(text = point, color = Palette.TextBody, fontSize = 15.sp, lineHeight = 23.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun Sources(sources: List<Source>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel("Quellen")
        Spacer(Modifier.height(2.dp))
        sources.forEach { SourceCard(it) }
    }
}

@Composable
private fun SourceCard(source: Source) {
    val uriHandler = LocalUriHandler.current
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .pressScale(interaction, pressedScale = 0.98f)
            .clip(shape)
            .background(Palette.Surface)
            .border(1.dp, Palette.Border, shape)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onClickLabel = "Quelle öffnen",
            ) { runCatching { uriHandler.openUri(source.url) } }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = source.title, fontSize = 14.sp, fontWeight = FontWeight.Medium, lineHeight = 20.sp)
            if (source.site.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(text = source.site, color = Palette.Muted, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.width(12.dp))
        ExternalArrow()
    }
}

@Composable
internal fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(Locale.GERMAN),
        color = Palette.Muted,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.sp,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun PillButton(text: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(18.dp)
    Box(
        Modifier
            .pressScale(interaction)
            .height(36.dp)
            .clip(shape)
            .background(Palette.Surface)
            .border(1.dp, Palette.BorderStrong, shape)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun RoundButton(
    enabled: Boolean,
    description: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val alpha by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.3f,
        animationSpec = tween(220),
        label = "button-alpha",
    )
    Box(
        Modifier
            .pressScale(interaction, pressedScale = 0.9f)
            .graphicsLayer { this.alpha = alpha }
            .size(44.dp)
            .clip(CircleShape)
            .background(Palette.Surface)
            .border(1.dp, Palette.BorderStrong, CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
                onClickLabel = description,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        icon()
    }
}

/** Kleiner Federeffekt beim Drücken. */
@Composable
internal fun Modifier.pressScale(
    interaction: MutableInteractionSource,
    pressedScale: Float = 0.94f,
): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "press-scale",
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
internal fun Chevron(pointsLeft: Boolean) {
    Canvas(Modifier.size(20.dp)) {
        val s = size.minDimension
        val path = Path().apply {
            if (pointsLeft) {
                moveTo(s * 0.62f, s * 0.24f)
                lineTo(s * 0.36f, s * 0.5f)
                lineTo(s * 0.62f, s * 0.76f)
            } else {
                moveTo(s * 0.38f, s * 0.24f)
                lineTo(s * 0.64f, s * 0.5f)
                lineTo(s * 0.38f, s * 0.76f)
            }
        }
        drawPath(
            path = path,
            color = Palette.Text,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
private fun ExternalArrow() {
    Canvas(Modifier.size(18.dp)) {
        val s = size.minDimension
        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            moveTo(s * 0.29f, s * 0.71f)
            lineTo(s * 0.71f, s * 0.29f)
            moveTo(s * 0.38f, s * 0.29f)
            lineTo(s * 0.71f, s * 0.29f)
            lineTo(s * 0.71f, s * 0.62f)
        }
        drawPath(path = path, color = Palette.Muted, style = stroke)
    }
}

private fun mix(start: Float, stop: Float, fraction: Float): Float = start + (stop - start) * fraction
