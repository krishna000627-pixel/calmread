package com.calmread.app

import android.app.Application
import com.calmread.app.data.local.CalmReadDatabase
import com.calmread.app.data.local.PreferencesStore
import com.calmread.app.data.repository.CalmReadRepository

class CalmReadApp : Application() {
    lateinit var repository: CalmReadRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val database = CalmReadDatabase.getInstance(this)
        val prefs = PreferencesStore(this)
        repository = CalmReadRepository(database, prefs)
    }
}
