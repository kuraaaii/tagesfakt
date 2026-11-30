package de.tagesfakt.app

import android.app.Application
import de.tagesfakt.app.widget.MidnightUpdater

class TagesfaktApp : Application() {
    override fun onCreate() {
        super.onCreate()
        MidnightUpdater.ensureScheduled(this)
    }
}
