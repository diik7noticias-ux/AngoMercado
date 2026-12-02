package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ThemeModePreference
import com.example.ui.AngoMercadoApp
import com.example.ui.AngoMercadoViewModel
import com.example.ui.theme.AngoMercadoTheme
import com.example.util.LocalNotificationHelper

class MainActivity : FragmentActivity() {

    private val appViewModel: AngoMercadoViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        dispatchNotificationIntent(intent)
        setContent {
            val themeMode by appViewModel.themeModeState.collectAsStateWithLifecycle()
            val darkTheme = when (themeMode) {
                ThemeModePreference.LIGHT -> false
                ThemeModePreference.DARK -> true
                else -> isSystemInDarkTheme()
            }
            LaunchedEffect(Unit) {
                dispatchNotificationIntent(intent)
            }
            AngoMercadoTheme(darkTheme = darkTheme) {
                AngoMercadoApp(viewModel = appViewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        dispatchNotificationIntent(intent)
    }

    private fun dispatchNotificationIntent(intent: Intent?) {
        if (intent == null) return
        val targetId = intent.getStringExtra(LocalNotificationHelper.EXTRA_TARGET_PRODUCT_ID)
        val openComments = intent.getBooleanExtra(LocalNotificationHelper.EXTRA_OPEN_COMMENTS, false)
        val notifId = intent.getStringExtra(LocalNotificationHelper.EXTRA_NOTIFICATION_ID)
        if (!targetId.isNullOrBlank() || !notifId.isNullOrBlank()) {
            appViewModel.handleDeepLinkIntent(
                targetProductId = targetId,
                openComments = openComments,
                notificationId = notifId,
            )
            intent.removeExtra(LocalNotificationHelper.EXTRA_TARGET_PRODUCT_ID)
            intent.removeExtra(LocalNotificationHelper.EXTRA_OPEN_COMMENTS)
            intent.removeExtra(LocalNotificationHelper.EXTRA_NOTIFICATION_ID)
        }
    }
}
