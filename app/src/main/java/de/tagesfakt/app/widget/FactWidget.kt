package de.tagesfakt.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import de.tagesfakt.app.MainActivity
import de.tagesfakt.app.R
import de.tagesfakt.app.data.Fact
import de.tagesfakt.app.data.FactBook
import de.tagesfakt.app.data.FactRepository
import java.time.LocalDate
import java.util.Locale

/**
 * Homescreen-Widget mit dem gekürzten Fakt des Tages.
 * Je nach Größe: klein (2×2), mittel (4×2), hoch (4×2 mit Zusatzzeile) oder schmal (4×1).
 * Ein Tipp aufs Widget öffnet die App.
 */
class FactWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(SMALL, SLIM, MEDIUM, TALL))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val book = FactRepository.get(context)
        provideContent {
            val today = LocalDate.now()
            WidgetContent(fact = book.factFor(today), today = today)
        }
    }

    companion object {
        private val SMALL = DpSize(110.dp, 110.dp)
        private val SLIM = DpSize(250.dp, 40.dp)
        private val MEDIUM = DpSize(250.dp, 110.dp)
        private val TALL = DpSize(250.dp, 180.dp)
    }
}

class FactWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FactWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        MidnightUpdater.ensureScheduled(context)
    }
}

private val Accent = Color(0xFFF2B84B)
private val AccentText = fixed(0xFFF2B84B)
private val TextPrimary = fixed(0xFFEDEDEA)
private val TextLead = fixed(0xFFB9BBC1)
private val TextMuted = fixed(0xFFA0A3AB)

/** Das Widget ist immer dunkel, egal ob das Handy im hellen oder dunklen Modus ist. */
private fun fixed(argb: Long) = ColorProvider(day = Color(argb), night = Color(argb))

@Composable
private fun WidgetContent(fact: Fact, today: LocalDate) {
    val size = LocalSize.current
    Box(
        GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.widget_background))
            .cornerRadius(24.dp)
            .clickable(actionStartActivity<MainActivity>())
    ) {
        when {
            size.height < 90.dp -> SlimLayout(fact)
            size.width < 200.dp -> SmallLayout(fact)
            else -> MediumLayout(fact, today, showSub = size.height >= 150.dp)
        }
    }
}

@Composable
private fun AccentDot() {
    Box(
        GlanceModifier
            .size(8.dp)
            .cornerRadius(2.dp)
            .background(Accent)
    ) {}
}

@Composable
private fun MediumLayout(fact: Fact, today: LocalDate, showSub: Boolean) {
    Column(
        GlanceModifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AccentDot()
            Spacer(GlanceModifier.width(8.dp))
            Text(
                text = "Tagesfakt · ${fact.category}",
                style = TextStyle(color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight(),
            )
            Text(
                text = FactBook.SHORT_DATE.format(today),
                style = TextStyle(color = TextMuted, fontSize = 12.sp),
                maxLines = 1,
            )
        }
        Spacer(GlanceModifier.defaultWeight())
        Text(
            text = fact.widget,
            style = TextStyle(color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold),
            maxLines = if (showSub) 3 else 2,
        )
        if (showSub && fact.widgetSub.isNotBlank()) {
            Spacer(GlanceModifier.height(6.dp))
            Text(
                text = fact.widgetSub,
                style = TextStyle(color = TextLead, fontSize = 13.sp),
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun SmallLayout(fact: Fact) {
    Column(
        GlanceModifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AccentDot()
            Spacer(GlanceModifier.width(7.dp))
            Text(
                text = "HEUTE",
                style = TextStyle(color = AccentText, fontSize = 11.sp, fontWeight = FontWeight.Bold),
            )
        }
        Spacer(GlanceModifier.defaultWeight())
        Text(
            text = fact.widget,
            style = TextStyle(color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold),
            maxLines = 4,
        )
        Spacer(GlanceModifier.height(6.dp))
        Text(
            text = fact.category,
            style = TextStyle(color = TextMuted, fontSize = 11.sp),
            maxLines = 1,
        )
    }
}

@Composable
private fun SlimLayout(fact: Fact) {
    Row(
        GlanceModifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            GlanceModifier
                .width(4.dp)
                .height(32.dp)
                .cornerRadius(2.dp)
                .background(Accent)
        ) {}
        Spacer(GlanceModifier.width(12.dp))
        Column(GlanceModifier.defaultWeight()) {
            Text(
                text = "HEUTE · ${fact.category.uppercase(Locale.GERMAN)}",
                style = TextStyle(color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
            Text(
                text = fact.widget,
                style = TextStyle(color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
        }
    }
}
