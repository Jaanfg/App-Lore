package com.jaanfg.lore.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import com.jaanfg.lore.model.PreferenciasLore
import com.jaanfg.lore.model.TemaVisualLore

@Composable
fun LoreTheme(
    preferencias: PreferenciasLore = PreferenciasLore(),
    content: @Composable () -> Unit
) {
    val paletaLore = when (preferencias.temaVisual) {
        TemaVisualLore.OBSIDIANA_DORADA -> {
            if (preferencias.altoContraste) {
                LorePaletaObsidianaDoradaAltoContraste
            } else {
                LorePaletaObsidianaDorada
            }
        }

        TemaVisualLore.BOSQUE_ELFICO -> when {
            preferencias.modoNocturno && preferencias.altoContraste -> LorePaletaBosqueNocturnoAltoContraste
            preferencias.modoNocturno -> LorePaletaBosqueNocturno
            preferencias.altoContraste -> LorePaletaBosqueClaroAltoContraste
            else -> LorePaletaBosqueClaro
        }

        TemaVisualLore.CLASICO -> when {
            preferencias.modoNocturno && preferencias.altoContraste -> LorePaletaNocturnoAltoContraste
            preferencias.modoNocturno -> LorePaletaNocturno
            preferencias.altoContraste -> LorePaletaClaroAltoContraste
            else -> LorePaletaClaro
        }
    }

    val colorScheme = remember(paletaLore) {
        if (paletaLore.esModoNocturno) {
            darkColorScheme(
                primary = paletaLore.primario,
                onPrimary = paletaLore.sobrePrimario,
                primaryContainer = paletaLore.primarioSuave,
                onPrimaryContainer = paletaLore.textoPrincipal,
                secondary = paletaLore.acentoOro,
                onSecondary = paletaLore.sobreAcentoOro,
                secondaryContainer = paletaLore.acentoOroSuave,
                onSecondaryContainer = paletaLore.textoPrincipal,
                tertiary = paletaLore.grimorio,
                onTertiary = paletaLore.sobreGrimorio,
                tertiaryContainer = paletaLore.grimorioSuave,
                onTertiaryContainer = paletaLore.textoPrincipal,
                background = paletaLore.fondo,
                onBackground = paletaLore.textoPrincipal,
                surface = paletaLore.superficie,
                onSurface = paletaLore.textoPrincipal,
                surfaceVariant = paletaLore.superficieSutil,
                onSurfaceVariant = paletaLore.textoSecundario,
                surfaceContainerLowest = paletaLore.fondo,
                surfaceContainerLow = paletaLore.superficieSutil,
                surfaceContainer = paletaLore.superficie,
                surfaceContainerHigh = paletaLore.superficieElevada,
                surfaceContainerHighest = paletaLore.superficieElevada,
                outline = paletaLore.borde,
                outlineVariant = paletaLore.borde.copy(alpha = 0.6f),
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
                tertiary = paletaLore.grimorio,
                onTertiary = paletaLore.sobreGrimorio,
                tertiaryContainer = paletaLore.grimorioSuave,
                onTertiaryContainer = paletaLore.textoPrincipal,
                background = paletaLore.fondo,
                onBackground = paletaLore.textoPrincipal,
                surface = paletaLore.superficie,
                onSurface = paletaLore.textoPrincipal,
                surfaceVariant = paletaLore.superficieSutil,
                onSurfaceVariant = paletaLore.textoSecundario,
                surfaceContainerLowest = paletaLore.superficieElevada,
                surfaceContainerLow = paletaLore.superficie,
                surfaceContainer = paletaLore.fondo,
                surfaceContainerHigh = paletaLore.superficieSutil,
                surfaceContainerHighest = paletaLore.superficieSutil,
                outline = paletaLore.borde,
                outlineVariant = paletaLore.borde.copy(alpha = 0.55f),
                error = paletaLore.error,
                onError = paletaLore.sobrePrimario,
                errorContainer = paletaLore.errorSuave,
                onErrorContainer = paletaLore.error
            )
        }
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        DisposableEffect(view, paletaLore.esModoNocturno, paletaLore.fondo) {
            val window = view.context.encontrarActivityTheme()?.window
            if (window != null) {
                if (Build.VERSION.SDK_INT < 35) {
                    @Suppress("DEPRECATION")
                    window.statusBarColor = paletaLore.fondo.toArgb()
                    @Suppress("DEPRECATION")
                    window.navigationBarColor = paletaLore.fondo.toArgb()
                }
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !paletaLore.esModoNocturno
                controller.isAppearanceLightNavigationBars = !paletaLore.esModoNocturno
            }
            onDispose { }
        }
    }

    val densidadActual = LocalDensity.current
    val densidadEscalada = remember(
        densidadActual.density,
        densidadActual.fontScale,
        preferencias.escalaTexto
    ) {
        Density(
            density = densidadActual.density,
            fontScale = (densidadActual.fontScale * preferencias.escalaTexto.factor).coerceIn(0.85f, 1.85f)
        )
    }

    CompositionLocalProvider(
        LocalLorePreferencias provides preferencias,
        LocalLoreIdioma provides preferencias.idioma,
        LocalLoreColors provides paletaLore,
        LocalDensity provides densidadEscalada
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = LoreShapes,
            content = content
        )
    }
}

private tailrec fun Context.encontrarActivityTheme(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.encontrarActivityTheme()
    else -> null
}