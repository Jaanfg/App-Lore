package com.javierrfg.lore.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Constantes que mantengo del Hito 2 para compatibilidad con pantallas
val StudyPurplePrimary = Color(0xFF6D28D9)
val StudyPurpleDark = Color(0xFF4C1D95)
val StudyPurpleSoft = Color(0xFFEDE9FE)
val StudyAmberAccent = Color(0xFFF59E0B)
val StudyAmberSoft = Color(0xFFFEF3C7)

val SurfaceBackground = Color(0xFFF8FAFC)
val CardWhite = Color(0xFFFFFFFF)
val BorderSubtle = Color(0xFFE2E8F0)
val TextPrimary = Color(0xFF0F172A)
val TextSecondary = Color(0xFF475569)

val StatusSuccess = Color(0xFF059669)
val StatusSuccessSoft = Color(0xFFD1FAE5)
val StatusError = Color(0xFFDC2626)
val StatusErrorSoft = Color(0xFFFEE2E2)

val RankBronze = Color(0xFFB45309)
val RankSilver = Color(0xFF475569)
val RankGold = Color(0xFFD97706)

// Paleta Pergamino Medieval (Modo Claro)
val LorePergamino = Color(0xFFF4EFE6)
val LoreMarfil = Color(0xFFFCF9F2)
val LoreBordePiedra = Color(0xFFD8CEBE)
val LorePurpuraReal = Color(0xFF4B2E83)
val LoreOroMedieval = Color(0xFFD49B2A)
val LoreTintaNoche = Color(0xFF1B1E36)
val LoreAceroPizarra = Color(0xFF5A6075)
val LoreVerdeBosque = Color(0xFF2E7D5B)
val LoreRojoLacre = Color(0xFFB83B3B)
val LoreAzulZafiro = Color(0xFF2D6DA3)
val LoreAmbarSuave = Color(0xFFFBF0D1)

// Paleta Modo Nocturno
val LoreNocheFondo = Color(0xFF1A1D2E)
val LoreNocheSuperficie = Color(0xFF24283E)
val LoreNocheBorde = Color(0xFF393F5E)
val LoreNochePurpura = Color(0xFF8F6ED5)
val LoreNochePurpuraSuave = Color(0xFF312A4B)
val LoreNocheOro = Color(0xFFE6B84C)
val LoreNocheOroSuave = Color(0xFF3A3120)
val LoreNocheTexto = Color(0xFFF2EDE4)
val LoreNocheTextoSecundario = Color(0xFFB8BED4)
val LoreNocheExito = Color(0xFF4CC38A)
val LoreNocheExitoSuave = Color(0xFF1A352A)
val LoreNocheError = Color(0xFFE57373)
val LoreNocheErrorSuave = Color(0xFF3E1F24)

@Immutable
data class LoreColorPalette(
    val fondo: Color,
    val superficie: Color,
    val borde: Color,
    val primario: Color,
    val sobrePrimario: Color,
    val primarioSuave: Color,
    val acentoOro: Color,
    val sobreAcentoOro: Color,
    val acentoOroSuave: Color,
    val textoPrincipal: Color,
    val textoSecundario: Color,
    val exito: Color,
    val exitoSuave: Color,
    val error: Color,
    val errorSuave: Color,
    val bordeGrosorDp: Float
)

val LorePaletaClaro = LoreColorPalette(
    fondo = LorePergamino,
    superficie = LoreMarfil,
    borde = LoreBordePiedra,
    primario = LorePurpuraReal,
    sobrePrimario = Color.White,
    primarioSuave = StudyPurpleSoft,
    acentoOro = LoreOroMedieval,
    sobreAcentoOro = LoreTintaNoche,
    acentoOroSuave = LoreAmbarSuave,
    textoPrincipal = LoreTintaNoche,
    textoSecundario = LoreAceroPizarra,
    exito = LoreVerdeBosque,
    exitoSuave = StatusSuccessSoft,
    error = LoreRojoLacre,
    errorSuave = StatusErrorSoft,
    bordeGrosorDp = 1.5f
)

val LorePaletaClaroAltoContraste = LorePaletaClaro.copy(
    fondo = Color(0xFFFFFFFF),
    superficie = Color(0xFFFAF6EE),
    borde = LoreTintaNoche,
    primario = Color(0xFF351B6B),
    acentoOro = Color(0xFF9A6B00),
    sobreAcentoOro = Color.White,
    textoPrincipal = Color(0xFF000000),
    textoSecundario = Color(0xFF1F2438),
    error = Color(0xFF991B1B),
    bordeGrosorDp = 2.2f
)

val LorePaletaNocturno = LoreColorPalette(
    fondo = LoreNocheFondo,
    superficie = LoreNocheSuperficie,
    borde = LoreNocheBorde,
    primario = LoreNochePurpura,
    sobrePrimario = Color(0xFF120E1F),
    primarioSuave = LoreNochePurpuraSuave,
    acentoOro = LoreNocheOro,
    sobreAcentoOro = LoreTintaNoche,
    acentoOroSuave = LoreNocheOroSuave,
    textoPrincipal = LoreNocheTexto,
    textoSecundario = LoreNocheTextoSecundario,
    exito = LoreNocheExito,
    exitoSuave = LoreNocheExitoSuave,
    error = LoreNocheError,
    errorSuave = LoreNocheErrorSuave,
    bordeGrosorDp = 1.5f
)

val LorePaletaNocturnoAltoContraste = LorePaletaNocturno.copy(
    fondo = Color(0xFF0D0F1A),
    superficie = Color(0xFF171A2B),
    borde = Color(0xFFE6B84C),
    primario = Color(0xFFB49BFF),
    sobrePrimario = Color(0xFF0D0F1A),
    acentoOro = Color(0xFFFFD56B),
    textoPrincipal = Color(0xFFFFFFFF),
    textoSecundario = Color(0xFFE2E6F3),
    error = Color(0xFFFF8A8A),
    bordeGrosorDp = 2.2f
)

val LocalLoreColors = staticCompositionLocalOf { LorePaletaClaro }