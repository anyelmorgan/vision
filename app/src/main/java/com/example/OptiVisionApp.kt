package com.example

import android.app.Application
import com.example.data.database.OptiVisionDatabase
import com.example.data.repository.OptiVisionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class OptiVisionApp : Application() {
    val database: OptiVisionDatabase by lazy {
        OptiVisionDatabase.getInstance(this)
    }

    val repository: OptiVisionRepository by lazy {
        OptiVisionRepository(database)
    }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            repository.initializeAppData()
        }
    }
}
