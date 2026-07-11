package com.example.workspace

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.workspace.core.designsystem.LocalReduceMotion
import com.example.workspace.core.model.ThemePreference
import com.example.workspace.ui.theme.WorkspaceTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as WorkspaceApplication).container
        setContent {
            val settings = container.settingsRepository.settings.collectAsStateWithLifecycle(
                initialValue = com.example.workspace.core.model.Settings(),
            ).value
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (settings.themePreference) {
                ThemePreference.System -> systemDark
                ThemePreference.Light -> false
                ThemePreference.Dark -> true
            }
            WorkspaceTheme(darkTheme = darkTheme) {
                CompositionLocalProvider(LocalReduceMotion provides settings.reduceMotion) {
                    WorkspaceApp(container = container)
                }
            }
        }
    }
}
