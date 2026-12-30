package io.github.ppgerard.mevsme

import android.app.Application
import android.content.res.Configuration
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.data.Backup
import io.github.ppgerard.mevsme.data.fillIfNew
import io.github.ppgerard.mevsme.gym.OpenReminder
import io.github.ppgerard.mevsme.gym.parseLibrary
import io.github.ppgerard.mevsme.run.completeRuns
import java.time.ZoneId
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class MeVsMeApp : Application() {
    val db by lazy {
        Backup(this).applyPending()
        AppDatabase.open(this)
    }

    private val scope = MainScope()
    private val order = Mutex()

    override fun onCreate() {
        super.onCreate()
        LanguageChoice(this).use()
        write { db.fillIfNew { parseLibrary(assets.open("exercises.txt").bufferedReader().use { it.readText() }) } }
        scope.launch { db.completeRuns(ZoneId.systemDefault()) }
        scope.launch { db.gym().observeOpenSession().distinctUntilChanged().collect { OpenReminder.follow(this@MeVsMeApp, it) } }
    }

    override fun onConfigurationChanged(new: Configuration) {
        super.onConfigurationChanged(new)
        LanguageChoice(this).use()
    }

    /** One change at a time, in the order they were asked, to its end even when the screen closes. */
    fun write(change: suspend () -> Unit) {
        scope.launch { order.withLock { change() } }
    }
}
