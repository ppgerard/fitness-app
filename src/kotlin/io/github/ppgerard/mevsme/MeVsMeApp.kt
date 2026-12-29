package io.github.ppgerard.mevsme

import android.app.Application
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.data.fillIfNew
import io.github.ppgerard.mevsme.gym.parseLibrary
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

class MeVsMeApp : Application() {
    val db by lazy { AppDatabase.open(this) }

    override fun onCreate() {
        super.onCreate()
        MainScope().launch {
            db.fillIfNew { parseLibrary(assets.open("exercises.txt").bufferedReader().use { it.readText() }) }
        }
    }
}
