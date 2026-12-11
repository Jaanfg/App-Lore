package com.javierrfg.lore.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import com.javierrfg.lore.model.IdiomaLore
import com.javierrfg.lore.model.PreferenciasLore

val LocalLorePreferencias = compositionLocalOf { PreferenciasLore() }

@Composable
@ReadOnlyComposable
fun loreTexto(es: String, en: String): String {
    return if (LocalLorePreferencias.current.idioma == IdiomaLore.INGLES) en else es
}