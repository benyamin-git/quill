package com.benyamin.quill

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import com.benyamin.quill.notify.EXTRA_CODE
import com.benyamin.quill.notify.EXTRA_THREAD_ID
import com.benyamin.quill.notify.copySensitiveCode
import com.benyamin.quill.permissions.PermissionMonitor
import com.benyamin.quill.permissions.PermissionStatus
import com.benyamin.quill.ui.QuillApp
import com.benyamin.quill.ui.guide.GuideItem
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val container: AppContainer
        get() = (application as QuillApplication).container

    private val permissionMonitor: PermissionMonitor
        get() = container.permissions
    private val permissionStatus = mutableStateOf(
        PermissionStatus(
            defaultSms = false,
            sms = false,
            notifications = false,
            contacts = false,
            battery = false,
        ),
    )
    private val requestedPermissions = mutableStateOf<Set<GuideItem>>(emptySet())
    private var pendingPermission: GuideItem? = null

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        pendingPermission?.let { item ->
            requestedPermissions.value = requestedPermissions.value + item
        }
        pendingPermission = null
        refreshPermissions()
    }

    private val roleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        refreshPermissions()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        requestedPermissions.value = savedInstanceState
            ?.getStringArrayList(KEY_REQUESTED)
            ?.mapNotNull { name -> GuideItem.entries.firstOrNull { it.name == name } }
            ?.toSet()
            ?: emptySet()
        pendingPermission = savedInstanceState
            ?.getString(KEY_PENDING)
            ?.let { name -> GuideItem.entries.firstOrNull { it.name == name } }
        refreshPermissions()
        copyExternalCode(intent)
        if (savedInstanceState == null) {
            handleSendTo(intent)
            handleOpenThread(intent)
        }
        setContent {
            QuillApp(
                container = container,
                onCopyCode = ::copyCode,
                status = permissionStatus.value,
                requested = requestedPermissions.value,
                onRequest = ::requestPermissions,
                onOpenSettings = ::openPermissionSettings,
                onDefaultSms = ::openDefaultSms,
            )
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPermissions()
        container.appScope.launch {
            // A permission granted in the guide must be usable before the first
            // backfill runs; refreshing also clears the cache when revoked.
            container.contacts.refresh()
            container.backfiller.runIfNeeded()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putStringArrayList(
            KEY_REQUESTED,
            ArrayList(requestedPermissions.value.map { it.name }),
        )
        outState.putString(KEY_PENDING, pendingPermission?.name)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        copyExternalCode(intent)
        handleSendTo(intent)
        handleOpenThread(intent)
    }

    private fun refreshPermissions() {
        permissionStatus.value = permissionMonitor.status()
    }

    private fun requestPermissions(item: GuideItem) {
        if (item == GuideItem.DEFAULT_SMS) {
            requestDefaultSms()
            return
        }
        if (item.permissions.isEmpty()) {
            openPermissionSettings(item)
            return
        }
        pendingPermission = item
        permissionLauncher.launch(item.permissions.toTypedArray())
    }

    private fun requestDefaultSms() {
        val intent = container.smsRole.requestIntent()
        if (intent == null) {
            openDefaultApps()
            return
        }
        try {
            roleLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            openDefaultApps()
        }
    }

    private fun openDefaultSms() {
        if (container.smsRole.isHeld()) {
            openDefaultApps()
        } else {
            requestDefaultSms()
        }
    }

    private fun openDefaultApps() {
        try {
            startActivity(container.smsRole.openDefaultApps())
        } catch (_: ActivityNotFoundException) {
            openAppSettings()
        }
    }

    private fun openAppSettings() {
        startActivity(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:$packageName"),
            ),
        )
    }

    private fun openPermissionSettings(item: GuideItem) {
        val intent = if (item == GuideItem.BATTERY) {
            Intent(
                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:$packageName"),
            )
        } else {
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:$packageName"),
            )
        }
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            openAppSettings()
        }
    }

    private fun copyExternalCode(intent: Intent?) {
        intent?.getStringExtra(EXTRA_CODE)?.let(::copyCode)
    }

    /** sms:/smsto:/mms:/mmsto: links latch a target for the messenger UI. */
    private fun handleSendTo(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SENDTO) return
        val data = intent.data ?: return
        val scheme = data.scheme?.lowercase() ?: return
        if (scheme !in SEND_TO_SCHEMES) return
        val address = data.schemeSpecificPart
            .removePrefix("//")
            .substringBefore('?')
            .substringBefore(';')
            .substringBefore(',')
            .trim()
        if (address.isEmpty()) return
        val body = intent.getStringExtra("sms_body")
            ?: intent.getStringExtra(Intent.EXTRA_TEXT)
            ?: data.getQueryParameter("body")
        container.composeRequest.value = ComposeRequest(
            address = address,
            body = body?.takeIf { it.isNotBlank() },
        )
    }

    /** A message-card tap latches the thread for the messenger UI. */
    private fun handleOpenThread(intent: Intent?) {
        val source = intent ?: return
        val threadId = source.getLongExtra(EXTRA_THREAD_ID, -1L)
        if (threadId <= 0L) return
        source.removeExtra(EXTRA_THREAD_ID)
        container.openThread.value = threadId
    }

    private fun copyCode(code: String) {
        copySensitiveCode(code)
    }

    private companion object {
        const val KEY_REQUESTED = "requested_permissions"
        const val KEY_PENDING = "pending_permission"
        val SEND_TO_SCHEMES = setOf("sms", "smsto", "mms", "mmsto")
    }
}
