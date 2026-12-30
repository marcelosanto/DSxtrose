package com.capixabaapps.dsxtrose

import android.app.Application
import com.capixabaapps.dsxtrose.core.BiosManager
import com.capixabaapps.dsxtrose.data.DsperateRepository
import com.capixabaapps.dsxtrose.data.db.DsperateDatabase
import com.capixabaapps.dsxtrose.data.prefs.AppPreferences
import com.capixabaapps.dsxtrose.input.GamepadInputManager

class AppContainer(application: Application) {
    private val database = DsperateDatabase.getInstance(application)
    val preferences = AppPreferences(application)
    val repository = DsperateRepository(
        context = application,
        romDao = database.romDao(),
        cheatDao = database.cheatDao(),
        saveStateDao = database.saveStateDao(),
    )
    val gamepadManager = GamepadInputManager(application)
    val biosManager = BiosManager(application)
}

class DsperateApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
