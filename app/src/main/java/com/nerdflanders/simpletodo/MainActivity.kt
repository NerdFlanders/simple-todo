package com.nerdflanders.simpletodo

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import com.nerdflanders.simpletodo.ui.ReminderViewModel
import com.nerdflanders.simpletodo.ui.TodoApp
import com.nerdflanders.simpletodo.ui.TodoTheme

class MainActivity : ComponentActivity() {
    private val viewModel: ReminderViewModel by viewModels()
    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.refresh()
        if (granted) enableAlerts()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null && intent.action == ACTION_SHOW_LIST) viewModel.showList(true)
        setContent { TodoTheme { TodoApp(viewModel, ::enableAlerts) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == ACTION_SHOW_LIST) viewModel.showList(true)
    }

    private fun enableAlerts() {
        val capability = (application as TodoApplication).delivery.capability()
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED -> {
                if (getPreferences(MODE_PRIVATE).getBoolean("notificationRequested", false) &&
                    !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
                ) {
                    openSettings(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
                } else {
                    getPreferences(MODE_PRIVATE).edit { putBoolean("notificationRequested", true) }
                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            !capability.notificationsEnabled -> openSettings(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
            )
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !capability.exact -> openSettings(
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:$packageName".toUri()),
            )
        }
    }

    private fun openSettings(intent: Intent) {
        try {
            startActivity(intent)
        } catch (error: ActivityNotFoundException) {
            Log.e("MainActivity", "System settings screen unavailable", error)
            Toast.makeText(this, "Settings unavailable. Enable alerts in Android app settings.", Toast.LENGTH_LONG).show()
        }
    }

    companion object {
        const val ACTION_SHOW_LIST = "com.nerdflanders.simpletodo.SHOW_LIST"
    }
}
