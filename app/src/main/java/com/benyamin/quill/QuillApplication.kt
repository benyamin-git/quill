package com.benyamin.quill

import android.app.Application
import kotlinx.coroutines.launch

class QuillApplication : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.notifier.createChannels()
        container.appScope.launch { container.contacts.refresh() }
    }
}
