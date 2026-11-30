package de.tagesfakt.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

data class Source(
    val title: String,
    val site: String,
    val url: String,
)

data class Fact(
    val category: String,
    /** Die Überschrift in der App. */
    val fact: String,
    /** Ein Satz unter der Überschrift. */
    val lead: String,
    /** Gekürzte Fassung fürs Widget (am besten unter 60 Zeichen). */
    val widget: String,
    /** Optionale Zusatzzeile fürs mittlere Widget. */
    val widgetSub: String,
    /** Die ausführliche Erklärung. */
    val text: String,
    val points: List<String>,
    val sources: List<Source>,
)

/**
 * Merkt sich die Favoriten als Liste von Tagen. Ein Tag zeigt immer denselben Fakt,
 * weil neue Fakten nur für kommende Tage dazukommen.
 */
class FavoritesStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("favorites", Context.MODE_PRIVATE)

    fun load(): Set<LocalDate> =
        prefs.getStringSet(KEY, emptySet()).orEmpty()
            .mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
            .toSet()

    fun save(dates: Set<LocalDate>) {
        prefs.edit().putStringSet(KEY, dates.map { it.toString() }.toSet()).apply()
    }

    private companion object {
        const val KEY = "dates"
    }
}

/** Ein Tag in der Verlaufsansicht der App. */
data class FactDay(
    val date: LocalDate,
    val fact: Fact,
    val relativeLabel: String,
    val dateLabel: String,
)

/**
 * Alle Fakten der App.
 *
 * - [dated]: Fakten aus dem Online-Feed, jeder fest einem Datum zugeordnet. Die haben Vorrang.
 * - [fallback]: Die mitgelieferten Fakten. Ab [startDate] kommt jeden Tag der nächste,
 *   danach geht es wieder von vorn los. Die springen nur ein, wenn der Feed für einen Tag nichts hat.
 */
class FactBook(
    val startDate: LocalDate,
    val fallback: List<Fact>,
    val dated: Map<LocalDate, Fact> = emptyMap(),
) {
    fun factFor(date: LocalDate): Fact {
        dated[date]?.let { return it }
        val offset = ChronoUnit.DAYS.between(startDate, date)
        val index = Math.floorMod(offset, fallback.size.toLong()).toInt()
        return fallback[index]
    }

    /** Die letzten [maxDays] Tage bis einschließlich [today], aber nie vor dem Startdatum. */
    fun daysUpTo(today: LocalDate, maxDays: Int = 7): List<FactDay> {
        val windowStart = today.minusDays((maxDays - 1).toLong())
        val earliest: LocalDate = if (windowStart.isBefore(startDate)) startDate else windowStart
        val from: LocalDate = if (earliest.isAfter(today)) today else earliest
        return generateSequence(from) { it.plusDays(1) }
            .takeWhile { !it.isAfter(today) }
            .map { date -> dayFor(date, today) }
            .toList()
    }

    fun dayFor(date: LocalDate, today: LocalDate): FactDay = FactDay(
        date = date,
        fact = factFor(date),
        relativeLabel = relativeLabel(date, today),
        dateLabel = LONG_DATE.format(date),
    )

    private fun relativeLabel(date: LocalDate, today: LocalDate): String =
        when (val diff = ChronoUnit.DAYS.between(date, today)) {
            0L -> "Heute"
            1L -> "Gestern"
            else -> "Vor $diff Tagen"
        }

    companion object {
        private val LONG_DATE: DateTimeFormatter =
            DateTimeFormatter.ofPattern("EEEE, d. MMMM", Locale.GERMAN)
        val SHORT_DATE: DateTimeFormatter =
            DateTimeFormatter.ofPattern("EE, d. MMM", Locale.GERMAN)
    }
}

/**
 * Lädt die mitgelieferten Fakten (assets/facts.json) plus den zuletzt heruntergeladenen
 * Online-Feed und hält beides im Speicher.
 */
object FactRepository {
    /** Hier legt die wöchentliche Fakten-Automatik neue Fakten ab. */
    const val FEED_URL = "https://raw.githubusercontent.com/kuraaaii/tagesfakt/main/facts/feed.json"
    private const val FEED_FILE = "feed.json"

    @Volatile
    private var cached: FactBook? = null

    fun get(context: Context): FactBook =
        cached ?: synchronized(this) {
            cached ?: load(context.applicationContext).also { cached = it }
        }

    /**
     * Holt den Feed von GitHub und speichert ihn fürs Offline-Lesen.
     * Gibt true zurück, wenn sich etwas geändert hat. Fehler (z. B. kein Internet) werden
     * geschluckt: Dann bleibt einfach der alte Stand.
     */
    suspend fun refresh(context: Context): Boolean = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val body = runCatching { download(FEED_URL) }.getOrNull() ?: return@withContext false
        // Nur speichern, wenn der Feed sauber lesbar ist.
        if (runCatching { parseFeed(body) }.isFailure) return@withContext false
        val file = File(appContext.filesDir, FEED_FILE)
        val old = if (file.exists()) file.readText(Charsets.UTF_8) else null
        if (old == body) return@withContext false
        val tmp = File(appContext.filesDir, "$FEED_FILE.tmp")
        tmp.writeText(body, Charsets.UTF_8)
        tmp.renameTo(file)
        synchronized(this@FactRepository) { cached = load(appContext) }
        true
    }

    private fun download(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 15_000
        connection.useCaches = false
        try {
            check(connection.responseCode == HttpURLConnection.HTTP_OK) { "HTTP ${connection.responseCode}" }
            return connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun load(context: Context): FactBook {
        val bundledJson = context.assets.open("facts.json")
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        val root = JSONObject(bundledJson)
        val fallback = root.getJSONArray("facts").mapObjects(::parseFact)
        require(fallback.isNotEmpty()) { "facts.json enthält keine Fakten" }

        val feedFile = File(context.filesDir, FEED_FILE)
        val dated = if (feedFile.exists()) {
            runCatching { parseFeed(feedFile.readText(Charsets.UTF_8)) }.getOrDefault(emptyMap())
        } else {
            emptyMap()
        }
        return FactBook(LocalDate.parse(root.getString("startDate")), fallback, dated)
    }

    private fun parseFeed(json: String): Map<LocalDate, Fact> =
        JSONObject(json).getJSONArray("facts")
            .mapObjects { obj -> LocalDate.parse(obj.getString("date")) to parseFact(obj) }
            .toMap()

    private fun parseFact(obj: JSONObject): Fact = Fact(
        category = obj.getString("category"),
        fact = obj.getString("fact"),
        lead = obj.optString("lead"),
        widget = obj.optString("widget").ifBlank { obj.getString("fact") },
        widgetSub = obj.optString("widgetSub"),
        text = obj.getString("text"),
        points = obj.optJSONArray("points").strings(),
        sources = obj.optJSONArray("sources")?.mapObjects { src ->
            Source(
                title = src.getString("title"),
                site = src.optString("site"),
                url = src.getString("url"),
            )
        }.orEmpty(),
    )

    private inline fun <T> JSONArray.mapObjects(transform: (JSONObject) -> T): List<T> =
        (0 until length()).map { transform(getJSONObject(it)) }

    private fun JSONArray?.strings(): List<String> =
        if (this == null) emptyList() else (0 until length()).map { getString(it) }
}
