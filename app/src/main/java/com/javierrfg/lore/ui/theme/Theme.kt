package com.javierrfg.lore.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val StudyQuestColorScheme = lightColorScheme(
    primary = StudyPurplePrimary,
    onPrimary = Color.White,
    primaryContainer = StudyPurpleSoft,
    onPrimaryContainer = StudyPurpleDark,
    secondary = StudyAmberAccent,
    onSecondary = TextPrimary,
    secondaryContainer = StudyAmberSoft,
    onSecondaryContainer = TextPrimary,
    tertiary = StatusSuccess,
    onTertiary = Color.White,
    background = SurfaceBackground,
    onBackground = TextPrimary,
    surface = CardWhite,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle,
    error = StatusError,
    onError = Color.White,
    errorContainer = StatusErrorSoft,
    onErrorContainer = StatusError
)

@Composable
fun StudyQuestTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        @Suppress("DEPRECATION")
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = LorePergamino.toArgb()
            window.navigationBarColor = LorePergamino.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = true
            controller.isAppearanceLightNavigationBars = true
        }
    }

    MaterialTheme(
        colorScheme = StudyQuestColorScheme,
        content = content
    )
}