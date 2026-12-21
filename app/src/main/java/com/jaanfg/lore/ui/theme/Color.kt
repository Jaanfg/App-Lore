package com.jaanfg.lore.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Colores base y de estado compartidos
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

// Paleta de Pantalla de Carga (alineada al logo de Lore)
val LoreSplashCentro = Color(0xFF2D1B4E)
val LoreSplashFondo = Color(0xFF1A102B)
val LoreSplashBorde = Color(0xFF110A1E)
val LoreSplashOroInicio = Color(0xFFC9962B)
val LoreSplashOroBrillo = Color(0xFFF5CE62)
val LoreSplashTexto = Color(0xFFEBD9B4)

// Paleta Pergamino Medieval (Modo Claro)
val LorePergamino = Color(0xFFF4EFE6)
val LoreMarfil = Color(0xFFFCF9F2)
val LoreMarfilElevado = Color(0xFFFFFFFF)
val LorePergaminoSutil = Color(0xFFECE4D7)
val LoreBordePiedra = Color(0xFFD8CEBE)
val LorePurpuraReal = Color(0xFF4B2E83)
val LorePurpuraSuave = Color(0xFFEDE9FE)
val LoreOroMedieval = Color(0xFFD49B2A)
val LoreAmbarClaro = Color(0xFFFEF3C7)
val LoreTintaNoche = Color(0xFF1B1E36)
val LoreAceroPizarra = Color(0xFF5A6075)
val LoreVerdeBosque = Color(0xFF2E7D5B)
val LoreRojoLacre = Color(0xFFB83B3B)
val LoreAzulZafiro = Color(0xFF2D6DA3)
val LoreAzulZafiroSuave = Color(0xFFE1EFFA)
val LoreAmbarSuave = Color(0xFFFBF0D1)

// Paleta Modo Nocturno
val LoreNocheFondo = Color(0xFF1A1D2E)
val LoreNocheSuperficie = Color(0xFF24283E)
val LoreNocheSuperficieElevada = Color(0xFF2D324D)
val LoreNocheSuperficieSutil = Color(0xFF1F2337)
val LoreNocheBorde = Color(0xFF393F5E)
val LoreNochePurpura = Color(0xFF9D7FE0)
val LoreNochePurpuraHero = Color(0xFF3C246E)
val LoreNochePurpuraSuave = Color(0xFF312A4B)
val LoreNocheOro = Color(0xFFE6B84C)
val LoreNocheOroSuave = Color(0xFF3A3120)
val LoreNocheTexto = Color(0xFFF2EDE4)
val LoreNocheTextoSecundario = Color(0xFFB8BED4)
val LoreNocheExito = Color(0xFF4CC38A)
val LoreNocheExitoSuave = Color(0xFF1A352A)
val LoreNocheError = Color(0xFFE57373)
val LoreNocheErrorSuave = Color(0xFF3E1F24)
val LoreNocheInfo = Color(0xFF6BB3F0)
val LoreNocheInfoSuave = Color(0xFF1B2E45)

@Immutable
data class LoreColorPalette(
    val fondo: Color,
    val superficie: Color,
    val superficieElevada: Color,
    val superficieSutil: Color,
    val borde: Color,
    val primario: Color,
    val sobrePrimario: Color,
    val primarioSuave: Color,
    val primarioHero: Color,
    val sobrePrimarioHero: Color,
    val acentoOro: Color,
    val sobreAcentoOro: Color,
    val acentoOroSuave: Color,
    val textoPrincipal: Color,
    val textoSecundario: Color,
    val exito: Color,
    val exitoSuave: Color,
    val error: Color,
    val errorSuave: Color,
    val info: Color,
    val infoSuave: Color,
    val insigniaAlerta: Color,
    val sobreInsigniaAlerta: Color,
    val rangoBronce: Color,
    val rangoPlata: Color,
    val rangoOro: Color,
    val bordeGrosorDp: Float,
    val bordeSutilDp: Float,
    val bordeDestacadoDp: Float,
    val esModoNocturno: Boolean,
    val esAltoContraste: Boolean
)

val LorePaletaClaro = LoreColorPalette(
    fondo = LorePergamino,
    superficie = LoreMarfil,
    superficieElevada = LoreMarfilElevado,
    superficieSutil = LorePergaminoSutil,
    borde = LoreBordePiedra,
    primario = LorePurpuraReal,
    sobrePrimario = Color.White,
    primarioSuave = LorePurpuraSuave,
    primarioHero = LorePurpuraReal,
    sobrePrimarioHero = Color.White,
    acentoOro = LoreOroMedieval,
    sobreAcentoOro = LoreTintaNoche,
    acentoOroSuave = LoreAmbarSuave,
    textoPrincipal = LoreTintaNoche,
    textoSecundario = LoreAceroPizarra,
    exito = LoreVerdeBosque,
    exitoSuave = StatusSuccessSoft,
    error = LoreRojoLacre,
    errorSuave = StatusErrorSoft,
    info = LoreAzulZafiro,
    infoSuave = LoreAzulZafiroSuave,
    insigniaAlerta = Color(0xFFD92D20),
    sobreInsigniaAlerta = Color.White,
    rangoBronce = RankBronze,
    rangoPlata = RankSilver,
    rangoOro = RankGold,
    bordeGrosorDp = 1.5f,
    bordeSutilDp = 1.0f,
    bordeDestacadoDp = 1.5f,
    esModoNocturno = false,
    esAltoContraste = false
)

val LorePaletaClaroAltoContraste = LorePaletaClaro.copy(
    fondo = Color(0xFFFFFFFF),
    superficie = Color(0xFFFAF6EE),
    superficieElevada = Color(0xFFFFFFFF),
    superficieSutil = Color(0xFFEDE6D8),
    borde = LoreTintaNoche,
    primario = Color(0xFF351B6B),
    primarioHero = Color(0xFF351B6B),
    sobrePrimarioHero = Color.White,
    acentoOro = Color(0xFF9A6B00),
    sobreAcentoOro = Color.White,
    textoPrincipal = Color(0xFF000000),
    textoSecundario = Color(0xFF1F2438),
    exito = Color(0xFF14532D),
    exitoSuave = Color(0xFFDCFCE7),
    error = Color(0xFF991B1B),
    errorSuave = Color(0xFFFEE2E2),
    info = Color(0xFF1D4ED8),
    infoSuave = Color(0xFFDBEAFE),
    insigniaAlerta = Color(0xFFB91C1C),
    rangoBronce = Color(0xFF92400E),
    rangoPlata = Color(0xFF1E293B),
    rangoOro = Color(0xFF9A6B00),
    bordeGrosorDp = 2.2f,
    bordeSutilDp = 2.0f,
    bordeDestacadoDp = 2.4f,
    esAltoContraste = true
)

val LorePaletaNocturno = LoreColorPalette(
    fondo = LoreNocheFondo,
    superficie = LoreNocheSuperficie,
    superficieElevada = LoreNocheSuperficieElevada,
    superficieSutil = LoreNocheSuperficieSutil,
    borde = LoreNocheBorde,
    primario = LoreNochePurpura,
    sobrePrimario = Color(0xFF120E1F),
    primarioSuave = LoreNochePurpuraSuave,
    primarioHero = LoreNochePurpuraHero,
    sobrePrimarioHero = Color(0xFFF8F4EC),
    acentoOro = LoreNocheOro,
    sobreAcentoOro = LoreTintaNoche,
    acentoOroSuave = LoreNocheOroSuave,
    textoPrincipal = LoreNocheTexto,
    textoSecundario = LoreNocheTextoSecundario,
    exito = LoreNocheExito,
    exitoSuave = LoreNocheExitoSuave,
    error = LoreNocheError,
    errorSuave = LoreNocheErrorSuave,
    info = LoreNocheInfo,
    infoSuave = LoreNocheInfoSuave,
    insigniaAlerta = Color(0xFFE53935),
    sobreInsigniaAlerta = Color.White,
    rangoBronce = Color(0xFFE08B4F),
    rangoPlata = Color(0xFFCBD5E1),
    rangoOro = Color(0xFFF3C653),
    bordeGrosorDp = 1.5f,
    bordeSutilDp = 1.0f,
    bordeDestacadoDp = 1.5f,
    esModoNocturno = true,
    esAltoContraste = false
)

val LorePaletaNocturnoAltoContraste = LorePaletaNocturno.copy(
    fondo = Color(0xFF0D0F1A),
    superficie = Color(0xFF171A2B),
    superficieElevada = Color(0xFF20253C),
    superficieSutil = Color(0xFF131626),
    borde = Color(0xFFE6B84C),
    primario = Color(0xFFB49BFF),
    sobrePrimario = Color(0xFF0D0F1A),
    primarioHero = Color(0xFF2E175E),
    sobrePrimarioHero = Color(0xFFFFFFFF),
    acentoOro = Color(0xFFFFD56B),
    sobreAcentoOro = Color(0xFF0D0F1A),
    textoPrincipal = Color(0xFFFFFFFF),
    textoSecundario = Color(0xFFE2E6F3),
    exito = Color(0xFF6EE7B7),
    exitoSuave = Color(0xFF0F2F22),
    error = Color(0xFFFF8A8A),
    errorSuave = Color(0xFF451A1F),
    info = Color(0xFF93C5FD),
    infoSuave = Color(0xFF172554),
    insigniaAlerta = Color(0xFFEF4444),
    rangoBronce = Color(0xFFF5A962),
    rangoPlata = Color(0xFFE2E8F0),
    rangoOro = Color(0xFFFFD56B),
    bordeGrosorDp = 2.2f,
    bordeSutilDp = 2.0f,
    bordeDestacadoDp = 2.4f,
    esAltoContraste = true
)

// =========================================================================
// TEMAS EXCLUSIVOS LORE PRO: OBSIDIANA DORADA Y BOSQUE ÉLFICO
// =========================================================================

val LorePaletaObsidianaDorada = LoreColorPalette(
    fondo = Color(0xFF0B0B0E),
    superficie = Color(0xFF15151A),
    superficieElevada = Color(0xFF1F1E25),
    superficieSutil = Color(0xFF111116),
    borde = Color(0xFF3D3422),
    primario = Color(0xFFF5C451),
    sobrePrimario = Color(0xFF120F07),
    primarioSuave = Color(0xFF2A2213),
    primarioHero = Color(0xFF1D1810),
    sobrePrimarioHero = Color(0xFFFFF8E7),
    acentoOro = Color(0xFFFFD166),
    sobreAcentoOro = Color(0xFF120F07),
    acentoOroSuave = Color(0xFF342A15),
    textoPrincipal = Color(0xFFFAF6EE),
    textoSecundario = Color(0xFFCBBFA6),
    exito = Color(0xFF52D196),
    exitoSuave = Color(0xFF142B21),
    error = Color(0xFFFF7B7B),
    errorSuave = Color(0xFF38191D),
    info = Color(0xFF7CC0F5),
    infoSuave = Color(0xFF16273B),
    insigniaAlerta = Color(0xFFEF4444),
    sobreInsigniaAlerta = Color.White,
    rangoBronce = Color(0xFFE08B4F),
    rangoPlata = Color(0xFFD6DCE5),
    rangoOro = Color(0xFFFFD166),
    bordeGrosorDp = 1.5f,
    bordeSutilDp = 1.0f,
    bordeDestacadoDp = 1.6f,
    esModoNocturno = true,
    esAltoContraste = false
)

val LorePaletaObsidianaDoradaAltoContraste = LorePaletaObsidianaDorada.copy(
    fondo = Color(0xFF000000),
    superficie = Color(0xFF101014),
    superficieElevada = Color(0xFF1A1920),
    superficieSutil = Color(0xFF0B0B0E),
    borde = Color(0xFFFFD166),
    primario = Color(0xFFFFD76E),
    sobrePrimario = Color(0xFF000000),
    primarioHero = Color(0xFF1E170A),
    sobrePrimarioHero = Color(0xFFFFFFFF),
    acentoOro = Color(0xFFFFDE7D),
    sobreAcentoOro = Color(0xFF000000),
    textoPrincipal = Color(0xFFFFFFFF),
    textoSecundario = Color(0xFFEAE2CE),
    bordeGrosorDp = 2.2f,
    bordeSutilDp = 2.0f,
    bordeDestacadoDp = 2.4f,
    esAltoContraste = true
)

val LorePaletaBosqueClaro = LoreColorPalette(
    fondo = Color(0xFFF1F5F0),
    superficie = Color(0xFFFAFDF9),
    superficieElevada = Color(0xFFFFFFFF),
    superficieSutil = Color(0xFFE4EDE5),
    borde = Color(0xFFC1D4C4),
    primario = Color(0xFF1B5E43),
    sobrePrimario = Color.White,
    primarioSuave = Color(0xFFDCF2E7),
    primarioHero = Color(0xFF12402E),
    sobrePrimarioHero = Color(0xFFF5FBF7),
    acentoOro = Color(0xFFC8962E),
    sobreAcentoOro = Color(0xFF10241B),
    acentoOroSuave = Color(0xFFF7EDD2),
    textoPrincipal = Color(0xFF10241B),
    textoSecundario = Color(0xFF425E51),
    exito = Color(0xFF1E7B54),
    exitoSuave = Color(0xFFD4F5E6),
    error = LoreRojoLacre,
    errorSuave = StatusErrorSoft,
    info = Color(0xFF1E6B8C),
    infoSuave = Color(0xFFDFF1FA),
    insigniaAlerta = Color(0xFFD92D20),
    sobreInsigniaAlerta = Color.White,
    rangoBronce = RankBronze,
    rangoPlata = RankSilver,
    rangoOro = RankGold,
    bordeGrosorDp = 1.5f,
    bordeSutilDp = 1.0f,
    bordeDestacadoDp = 1.5f,
    esModoNocturno = false,
    esAltoContraste = false
)

val LorePaletaBosqueClaroAltoContraste = LorePaletaBosqueClaro.copy(
    fondo = Color(0xFFFFFFFF),
    superficie = Color(0xFFF4FAF5),
    superficieElevada = Color(0xFFFFFFFF),
    borde = Color(0xFF10241B),
    primario = Color(0xFF0E452F),
    primarioHero = Color(0xFF0E452F),
    acentoOro = Color(0xFF8F6300),
    sobreAcentoOro = Color.White,
    textoPrincipal = Color(0xFF000000),
    textoSecundario = Color(0xFF153024),
    bordeGrosorDp = 2.2f,
    bordeSutilDp = 2.0f,
    bordeDestacadoDp = 2.4f,
    esAltoContraste = true
)

val LorePaletaBosqueNocturno = LoreColorPalette(
    fondo = Color(0xFF0C1914),
    superficie = Color(0xFF13261F),
    superficieElevada = Color(0xFF1B342B),
    superficieSutil = Color(0xFF10201A),
    borde = Color(0xFF2B4D3F),
    primario = Color(0xFF5EEAD4),
    sobrePrimario = Color(0xFF061913),
    primarioSuave = Color(0xFF17382D),
    primarioHero = Color(0xFF0E3024),
    sobrePrimarioHero = Color(0xFFF0FDF8),
    acentoOro = Color(0xFFE6BE5A),
    sobreAcentoOro = Color(0xFF0A1914),
    acentoOroSuave = Color(0xFF332D1B),
    textoPrincipal = Color(0xFFEDF8F3),
    textoSecundario = Color(0xFFA7C9BA),
    exito = Color(0xFF5CE0A8),
    exitoSuave = Color(0xFF123325),
    error = Color(0xFFFF8080),
    errorSuave = Color(0xFF3B1A1F),
    info = Color(0xFF7DD3FC),
    infoSuave = Color(0xFF142D3E),
    insigniaAlerta = Color(0xFFEF4444),
    sobreInsigniaAlerta = Color.White,
    rangoBronce = Color(0xFFE08B4F),
    rangoPlata = Color(0xFFCBD5E1),
    rangoOro = Color(0xFFF3C653),
    bordeGrosorDp = 1.5f,
    bordeSutilDp = 1.0f,
    bordeDestacadoDp = 1.5f,
    esModoNocturno = true,
    esAltoContraste = false
)

val LorePaletaBosqueNocturnoAltoContraste = LorePaletaBosqueNocturno.copy(
    fondo = Color(0xFF050F0B),
    superficie = Color(0xFF0E1F18),
    superficieElevada = Color(0xFF162E25),
    borde = Color(0xFF5EEAD4),
    primario = Color(0xFF7BF2DE),
    sobrePrimario = Color(0xFF000000),
    primarioHero = Color(0xFF0A291E),
    sobrePrimarioHero = Color(0xFFFFFFFF),
    acentoOro = Color(0xFFFFD56B),
    sobreAcentoOro = Color(0xFF000000),
    textoPrincipal = Color(0xFFFFFFFF),
    textoSecundario = Color(0xFFD4ECE1),
    bordeGrosorDp = 2.2f,
    bordeSutilDp = 2.0f,
    bordeDestacadoDp = 2.4f,
    esAltoContraste = true
)

val LocalLoreColors = staticCompositionLocalOf { LorePaletaClaro }