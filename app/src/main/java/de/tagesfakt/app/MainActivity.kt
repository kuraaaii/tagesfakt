package de.tagesfakt.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.lifecycleScope
import de.tagesfakt.app.data.FactRepository
import de.tagesfakt.app.ui.FactScreen
import de.tagesfakt.app.ui.TagesfaktTheme
import de.tagesfakt.app.widget.FactWidget
import kotlinx.coroutines.launch
import java.time.LocalDate

class MainActivity : ComponentActivity() {

    /** Wird in onResume aktualisiert, damit nach Mitternacht automatisch der neue Fakt kommt. */
    private var today by mutableStateOf(LocalDate.now())
    private var book by mutableStateOf<de.tagesfakt.app.data.FactBook?>(null)
    private var refreshedFor: LocalDate? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        book = FactRepository.get(this)

        setContent {
            TagesfaktTheme {
                val date = today
                val currentBook = book ?: FactRepository.get(this)
                key(date) {
                    FactScreen(days = remember(date, currentBook) { currentBook.daysUpTo(date) })
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val now = LocalDate.now()
        if (now != today) today = now
        // Einmal pro Tag beim Öffnen: neue Fakten holen und das Widget nachziehen.
        if (refreshedFor != now) {
            refreshedFor = now
            lifecycleScope.launch {
                if (FactRepository.refresh(applicationContext)) {
                    book = FactRepository.get(applicationContext)
                }
                runCatching { FactWidget().updateAll(applicationContext) }
            }
        }
    }
}
