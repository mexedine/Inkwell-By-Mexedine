package com.inkwell

import android.app.Application
import androidx.lifecycle.ProcessLifecycleOwner
import com.inkwell.data.AppDatabase
import com.inkwell.data.ProjectRepository

class InkwellApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Initialize database
        AppDatabase.getDatabase(this)
    }

    companion object {
        lateinit var instance: InkwellApplication
            private set
    }

    init {
        instance = this
    }

    val projectRepository: ProjectRepository by lazy { ProjectRepository(this) }
}