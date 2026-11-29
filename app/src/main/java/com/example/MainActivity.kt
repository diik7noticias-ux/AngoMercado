package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ThemeModePreference
import com.example.ui.AngoMercadoApp
import com.example.ui.AngoMercadoViewModel
import com.example.ui.theme.AngoMercadoTheme

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val appViewModel: AngoMercadoViewModel = viewModel()
            val themeMode by appViewModel.themeModeState.collectAsStateWithLifecycle()
            val darkTheme = when (themeMode) {
                ThemeModePreference.LIGHT -> false
                ThemeModePreference.DARK -> true
                else -> isSystemInDarkTheme()
            }
            AngoMercadoTheme(darkTheme = darkTheme) {
                AngoMercadoApp(viewModel = appViewModel)
            }
        }
    }
}
