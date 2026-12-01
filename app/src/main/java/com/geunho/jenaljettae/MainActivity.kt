package com.geunho.jenaljettae

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.geunho.jenaljettae.app.MainTabScreen
import com.geunho.jenaljettae.data.notification.ReminderPermissions
import com.geunho.jenaljettae.data.notification.ReminderScheduler

// MARK: - Main Activity | 앱 실행 및 시스템 화면 설정
class MainActivity : ComponentActivity() {
    private var notificationItems by mutableStateOf<List<String>?>(null)
    private val requestNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        ReminderScheduler.refresh(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        window.isNavigationBarContrastEnforced = false

        val permissions = ReminderPermissions(this)
        permissions.ensureChannel()
        readNotificationIntent(intent)
        val preferences = getPreferences(MODE_PRIVATE)
        if (Build.VERSION.SDK_INT >= 33 && !permissions.canDisplay() && !preferences.getBoolean("notification_permission_requested", false)) {
            preferences.edit().putBoolean("notification_permission_requested", true).apply()
            requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            MainTabScreen(notificationItems = notificationItems, onNotificationHandled = { notificationItems = null })
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readNotificationIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        ReminderScheduler.refresh(applicationContext)
    }

    private fun readNotificationIntent(intent: Intent) {
        val ids = intent.getStringArrayListExtra(ReminderScheduler.EXTRA_ITEM_IDS) ?: return
        notificationItems = ids.distinct().takeIf { it.isNotEmpty() }
        intent.removeExtra(ReminderScheduler.EXTRA_ITEM_IDS)
    }
}
