package com.example.workspace

import android.app.Application
import com.example.workspace.data.AppContainer

class WorkspaceApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
