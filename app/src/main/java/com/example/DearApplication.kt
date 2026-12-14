package com.example

import android.app.Application
import com.example.data.local.DearDatabase
import com.example.data.local.PrefsStore
import com.example.data.repository.DearRepository
import com.example.util.NetworkMonitor

class DearApplication : Application() {
    lateinit var database: DearDatabase
        private set
    lateinit var prefsStore: PrefsStore
        private set
    lateinit var repository: DearRepository
        private set
    lateinit var networkMonitor: NetworkMonitor
        private set

    override fun onCreate() {
        super.onCreate()
        database = DearDatabase.getInstance(this)
        prefsStore = PrefsStore(this)
        repository = DearRepository(this, database.dearDao(), prefsStore)
        networkMonitor = NetworkMonitor(this)
    }
}
