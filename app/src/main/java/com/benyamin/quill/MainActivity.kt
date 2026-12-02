package com.benyamin.quill

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.benyamin.quill.notify.EXTRA_CODE
import com.benyamin.quill.notify.copySensitiveCode
import com.benyamin.quill.ui.QuillApp

class MainActivity : ComponentActivity() {
    private val container: AppContainer
        get() = (application as QuillApplication).container

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        copyExternalCode(intent)
        setContent {
            QuillApp(container, onCopyCode = ::copyCode)
        }
    }

    override fun onResume() {
        super.onResume()
        container.backfiller.runIfNeeded()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        copyExternalCode(intent)
    }

    private fun copyExternalCode(intent: Intent?) {
        intent?.getStringExtra(EXTRA_CODE)?.let(::copyCode)
    }

    private fun copyCode(code: String) {
        copySensitiveCode(code)
    }
}
