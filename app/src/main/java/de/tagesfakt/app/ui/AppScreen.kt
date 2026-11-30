package de.tagesfakt.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.tagesfakt.app.data.FactBook
import de.tagesfakt.app.data.FavoritesStore
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale

private enum class Tab { Today, Favorites }

/** Die ganze App: Tab „Heute“ oder „Favoriten“, unten die Tab-Leiste. */
@Composable
fun AppScreen(book: FactBook, today: LocalDate) {
    val context = LocalContext.current
    val store = remember { FavoritesStore(context) }
    var favorites by remember { mutableStateOf(store.load()) }
    val toggleFavorite: (LocalDate) -> Unit = { date ->
        favorites = if (date in favorites) favorites - date else favorites + date
        store.save(favorites)
    }

    var tab by rememberSaveable { mutableStateOf(Tab.Today) }
    // Merkt sich Blätter- und Scroll-Position pro Tab, auch wenn er gerade nicht sichtbar ist.
    val stateHolder = rememberSaveableStateHolder()
    val days = remember(book, today) { book.daysUpTo(today) }

    BackHandler(enabled = tab != Tab.Today) { tab = Tab.Today }

    Column(
        Modifier
            .fillMaxSize()
            .background(Palette.Background)
    ) {
        AnimatedContent(
            targetState = tab,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            transitionSpec = {
                (fadeIn(tween(240, delayMillis = 40)) +
                    scaleIn(tween(320, easing = EmphasizedDecelerate), initialScale = 0.97f))
                    .togetherWith(fadeOut(tween(140)))
            },
            label = "tab",
        ) { current ->
            stateHolder.SaveableStateProvider(current.name) {
                when (current) {
                    Tab.Today -> TodayTab(
                        days = days,
                        favorites = favorites,
                        onToggleFavorite = toggleFavorite,
                    )
                    Tab.Favorites -> FavoritesTab(
                        book = book,
                        today = today,
                        favorites = favorites,
                        onToggleFavorite = toggleFavorite,
                    )
                }
            }
        }
        BottomBar(
            tab = tab,
            favoriteCount = favorites.size,
            onSelect = { tab = it },
        )
    }
}

@Composable
private fun FavoritesTab(
    book: FactBook,
    today: LocalDate,
    favorites: Set<LocalDate>,
    onToggleFavorite: (LocalDate) -> Unit,
) {
    // Geöffneter Favorit als ISO-Datum (String, damit es Drehen und Tab-Wechsel übersteht).
    var openIso by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler(enabled = openIso != null) { openIso = null }

    AnimatedContent(
        targetState = openIso,
        transitionSpec = {
            val opening = targetState != null
            (slideInHorizontally(tween(320, easing = EmphasizedDecelerate)) { w -> if (opening) w / 3 else -w / 3 } +
                fadeIn(tween(240)))
                .togetherWith(
                    slideOutHorizontally(tween(220, easing = EmphasizedAccelerate)) { w -> if (opening) -w / 4 else w / 4 } +
                        fadeOut(tween(160))
                )
        },
        label = "favorite-detail",
    ) { iso ->
        if (iso == null) {
            FavoritesList(
                book = book,
                favorites = favorites,
                onOpen = { openIso = it.toString() },
            )
        } else {
            val date = LocalDate.parse(iso)
            FavoriteDetail(
                book = book,
                date = date,
                today = today,
                isFavorite = date in favorites,
                onToggleFavorite = { onToggleFavorite(date) },
                onBack = { openIso = null },
            )
        }
    }
}

@Composable
private fun FavoritesList(
    book: FactBook,
    favorites: Set<LocalDate>,
    onOpen: (LocalDate) -> Unit,
) {
    val sorted = remember(favorites) { favorites.sortedDescending() }
    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 22.dp, bottom = 8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = "Favoriten",
                fontFamily = Grotesk,
                fontWeight = FontWeight.SemiBold,
                fontSize = 32.sp,
                letterSpacing = (-0.6).sp,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = if (sorted.size == 1) "1 Fakt" else "${sorted.size} Fakten",
                color = Palette.Muted,
                fontSize = 13.sp,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }

        if (sorted.isEmpty()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 40.dp, vertical = 72.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                StarIcon(filled = false, color = Palette.DotIdle, modifier = Modifier.size(40.dp))
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Noch keine Favoriten. Tipp beim Fakt auf den Stern, dann landet er hier.",
                    color = Palette.Muted,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(sorted, key = { it.toEpochDay() }) { date ->
                    FavoriteCard(
                        book = book,
                        date = date,
                        onClick = { onOpen(date) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoriteCard(
    book: FactBook,
    date: LocalDate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fact = book.factFor(date)
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .fillMaxWidth()
            .pressScale(interaction, pressedScale = 0.98f)
            .clip(shape)
            .background(Palette.Surface)
            .border(1.dp, Palette.Border, shape)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onClickLabel = "Fakt öffnen",
                onClick = onClick,
            )
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = fact.category.uppercase(Locale.GERMAN),
                color = Palette.Accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.7.sp,
                modifier = Modifier.weight(1f),
            )
            Text(text = FactBook.SHORT_DATE.format(date), color = Palette.Muted, fontSize = 12.sp)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = fact.fact,
            fontFamily = Grotesk,
            fontWeight = FontWeight.SemiBold,
            fontSize = 19.sp,
            lineHeight = 24.sp,
        )
    }
}

@Composable
private fun FavoriteDetail(
    book: FactBook,
    date: LocalDate,
    today: LocalDate,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit,
) {
    val day = remember(book, date, today) { book.dayFor(date, today) }
    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val interaction = remember { MutableInteractionSource() }
            Row(
                Modifier
                    .pressScale(interaction)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(
                        interactionSource = interaction,
                        indication = LocalIndication.current,
                        role = Role.Button,
                        onClick = onBack,
                    )
                    .padding(start = 4.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Chevron(pointsLeft = true)
                Spacer(Modifier.width(4.dp))
                Text(text = "Favoriten", fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = day.dateLabel,
                color = Palette.Muted,
                fontSize = 13.sp,
                modifier = Modifier.padding(end = 12.dp),
            )
        }
        FactPage(
            day = day,
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite,
            playIntro = false,
        )
    }
}

@Composable
private fun BottomBar(tab: Tab, favoriteCount: Int, onSelect: (Tab) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFF101114))
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Palette.Border)
        )
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 6.dp)
        ) {
            TabItem(
                label = "Heute",
                selected = tab == Tab.Today,
                onClick = { onSelect(Tab.Today) },
                modifier = Modifier.weight(1f),
            ) { color -> CalendarIcon(color) }
            TabItem(
                label = if (favoriteCount > 0) "Favoriten ($favoriteCount)" else "Favoriten",
                selected = tab == Tab.Favorites,
                onClick = { onSelect(Tab.Favorites) },
                modifier = Modifier.weight(1f),
            ) { color -> StarIcon(filled = false, color = color, modifier = Modifier.size(22.dp)) }
        }
        Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}

@Composable
private fun TabItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable (Color) -> Unit,
) {
    val color by animateColorAsState(
        targetValue = if (selected) Palette.Accent else Palette.Muted,
        animationSpec = tween(220),
        label = "tab-color",
    )
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier
            .height(56.dp)
            .pressScale(interaction, pressedScale = 0.92f)
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Tab,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        icon(color)
        Spacer(Modifier.height(4.dp))
        Text(text = label, color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Stern zum Favorisieren: füllt sich mit kleinem Federsprung. */
@Composable
internal fun StarButton(checked: Boolean, onToggle: () -> Unit) {
    val scope = rememberCoroutineScope()
    val bounce = remember { Animatable(1f) }
    Box(
        Modifier
            .offset(x = 10.dp)
            .size(44.dp)
            .clip(CircleShape)
            .toggleable(
                value = checked,
                role = Role.Checkbox,
                onValueChange = {
                    onToggle()
                    scope.launch {
                        bounce.snapTo(0.6f)
                        bounce.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMedium))
                    }
                },
            )
            .semantics {
                contentDescription = if (checked) "Aus Favoriten entfernen" else "Zu Favoriten hinzufügen"
            },
        contentAlignment = Alignment.Center,
    ) {
        val fill by animateColorAsState(
            targetValue = if (checked) Palette.Accent else Palette.Accent.copy(alpha = 0f),
            animationSpec = tween(180),
            label = "star-fill",
        )
        val stroke by animateColorAsState(
            targetValue = if (checked) Palette.Accent else Palette.Muted,
            animationSpec = tween(180),
            label = "star-stroke",
        )
        Canvas(
            Modifier
                .size(24.dp)
                .graphicsLayer {
                    scaleX = bounce.value
                    scaleY = bounce.value
                }
        ) {
            val path = starPath(size.minDimension)
            drawPath(path, fill)
            drawPath(path, stroke, style = Stroke(width = 1.8.dp.toPx(), join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun StarIcon(filled: Boolean, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val path = starPath(size.minDimension)
        if (filled) drawPath(path, color)
        drawPath(path, color, style = Stroke(width = 1.8.dp.toPx(), join = StrokeJoin.Round))
    }
}

@Composable
private fun CalendarIcon(color: Color) {
    Canvas(Modifier.size(22.dp)) {
        val s = size.minDimension / 24f
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = color,
            topLeft = androidx.compose.ui.geometry.Offset(4 * s, 5 * s),
            size = androidx.compose.ui.geometry.Size(16 * s, 15 * s),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3 * s),
            style = stroke,
        )
        val lines = Path().apply {
            moveTo(4 * s, 10 * s); lineTo(20 * s, 10 * s)
            moveTo(9 * s, 3 * s); lineTo(9 * s, 7 * s)
            moveTo(15 * s, 3 * s); lineTo(15 * s, 7 * s)
        }
        drawPath(lines, color, style = stroke)
    }
}

/** Fünfzackiger Stern, aus demselben 24er-Raster wie im Design. */
private fun starPath(size: Float): Path {
    val points = floatArrayOf(
        12f, 3.5f, 14.6f, 8.8f, 20.5f, 9.7f, 16.2f, 13.8f, 17.2f, 19.6f,
        12f, 16.9f, 6.8f, 19.6f, 7.8f, 13.8f, 3.5f, 9.7f, 9.4f, 8.8f,
    )
    val k = size / 24f
    return Path().apply {
        moveTo(points[0] * k, points[1] * k)
        var i = 2
        while (i < points.size) {
            lineTo(points[i] * k, points[i + 1] * k)
            i += 2
        }
        close()
    }
}
