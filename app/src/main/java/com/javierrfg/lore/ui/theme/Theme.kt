package com.javierrfg.lore.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import com.javierrfg.lore.model.PreferenciasLore

@Composable
fun StudyQuestTheme(
    preferencias: PreferenciasLore = PreferenciasLore(),
    content: @Composable () -> Unit
) {
    val paletaLore = when {
        preferencias.modoNocturno && preferencias.altoContraste -> LorePaletaNocturnoAltoContraste
        preferencias.modoNocturno -> LorePaletaNocturno
        preferencias.altoContraste -> LorePaletaClaroAltoContraste
        else -> LorePaletaClaro
    }

    val colorScheme = if (preferencias.modoNocturno) {
        darkColorScheme(
            primary = paletaLore.primario,
            onPrimary = paletaLore.sobrePrimario,
            primaryContainer = paletaLore.primarioSuave,
            onPrimaryContainer = paletaLore.textoPrincipal,
            secondary = paletaLore.acentoOro,
            onSecondary = paletaLore.sobreAcentoOro,
            secondaryContainer = paletaLore.acentoOroSuave,
            onSecondaryContainer = paletaLore.textoPrincipal,
            tertiary = paletaLore.exito,
            onTertiary = paletaLore.fondo,
            background = paletaLore.fondo,
            onBackground = paletaLore.textoPrincipal,
            surface = paletaLore.superficie,
            onSurface = paletaLore.textoPrincipal,
            surfaceVariant = paletaLore.primarioSuave,
            onSurfaceVariant = paletaLore.textoSecundario,
            outline = paletaLore.borde,
            error = paletaLore.error,
            onError = paletaLore.fondo,
            errorContainer = paletaLore.errorSuave,
            onErrorContainer = paletaLore.error
        )
    } else {
        lightColorScheme(
            primary = paletaLore.primario,
            onPrimary = paletaLore.sobrePrimario,
            primaryContainer = paletaLore.primarioSuave,
            onPrimaryContainer = paletaLore.textoPrincipal,
            secondary = paletaLore.acentoOro,
            onSecondary = paletaLore.sobreAcentoOro,
            secondaryContainer = paletaLore.acentoOroSuave,
            onSecondaryContainer = paletaLore.textoPrincipal,
            tertiary = paletaLore.exito,
            onTertiary = paletaLore.sobrePrimario,
            background = paletaLore.fondo,
            onBackground = paletaLore.textoPrincipal,
            surface = paletaLore.superficie,
            onSurface = paletaLore.textoPrincipal,
            surfaceVariant = paletaLore.acentoOroSuave,
            onSurfaceVariant = paletaLore.textoSecundario,
            outline = paletaLore.borde,
            error = paletaLore.error,
            onError = paletaLore.sobrePrimario,
            errorContainer = paletaLore.errorSuave,
            onErrorContainer = paletaLore.error
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        @Suppress("DEPRECATION")
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = paletaLore.fondo.toArgb()
            window.navigationBarColor = paletaLore.fondo.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !preferencias.modoNocturno
            controller.isAppearanceLightNavigationBars = !preferencias.modoNocturno
        }
    }

    val densidadActual = LocalDensity.current
    val densidadEscalada = Density(
        density = densidadActual.density,
        fontScale = (densidadActual.fontScale * preferencias.escalaTexto.factor).coerceIn(0.85f, 1.85f)
    )

    CompositionLocalProvider(
        LocalLorePreferencias provides preferencias,
        LocalLoreColors provides paletaLore,
        LocalDensity provides densidadEscalada
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}