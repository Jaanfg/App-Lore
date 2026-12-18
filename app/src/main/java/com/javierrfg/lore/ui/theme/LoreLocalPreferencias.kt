package com.javierrfg.lore.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import com.javierrfg.lore.model.IdiomaLore
import com.javierrfg.lore.model.PreferenciasLore

val LocalLorePreferencias = compositionLocalOf { PreferenciasLore() }
val LocalLoreIdioma = staticCompositionLocalOf { IdiomaLore.ESPANOL }

@Composable
@ReadOnlyComposable
fun loreTexto(es: String, en: String): String {
    return if (LocalLoreIdioma.current == IdiomaLore.INGLES) en else es
}

@Composable
@ReadOnlyComposable
fun lorePlural(
    cantidad: Int,
    singularEs: String,
    pluralEs: String,
    singularEn: String,
    pluralEn: String
): String {
    val esIngles = LocalLoreIdioma.current == IdiomaLore.INGLES
    return if (esIngles) {
        if (cantidad == 1) "$cantidad $singularEn" else "$cantidad $pluralEn"
    } else {
        if (cantidad == 1) "$cantidad $singularEs" else "$cantidad $pluralEs"
    }
}