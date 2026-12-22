package com.jaanfg.lore.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Colores base y de estado compartidos
val SurfaceBackground = Color(0xFFFAF6EE)
val CardWhite = Color(0xFFFFFFFF)
val BorderSubtle = Color(0xFFE6DED0)
val TextPrimary = Color(0xFF17132B)
val TextSecondary = Color(0xFF534E6B)

val StatusSuccess = Color(0xFF0D9488)
val StatusSuccessSoft = Color(0xFFDFF7F2)
val StatusError = Color(0xFFE11D48)
val StatusErrorSoft = Color(0xFFFFE9EF)

val RankBronze = Color(0xFFC25E1A)
val RankSilver = Color(0xFF526075)
val RankGold = Color(0xFFE5A000)

// Paleta de Pantalla de Carga (M3 Expressive alineada al logo de Lore)
val LoreSplashCentro = Color(0xFF341A8A)
val LoreSplashFondo = Color(0xFF17102E)
val LoreSplashBorde = Color(0xFF0C081A)
val LoreSplashOroInicio = Color(0xFFE5A000)
val LoreSplashOroBrillo = Color(0xFFFFD452)
val LoreSplashTexto = Color(0xFFF3E6C8)

// Paleta Pergamino Expressive (Modo Claro)
val LorePergamino = Color(0xFFFAF6EE)
val LoreMarfil = Color(0xFFFFFDF9)
val LoreMarfilElevado = Color(0xFFFFFFFF)
val LorePergaminoSutil = Color(0xFFF1EAE0)
val LoreBordePiedra = Color(0xFFE2D8C8)
val LorePurpuraReal = Color(0xFF5E35E8)
val LorePurpuraIndigoFin = Color(0xFF341A8A)
val LorePurpuraSuave = Color(0xFFEDE7FF)
val LoreOroMedieval = Color(0xFFE5A000)
val LoreOroElectrico = Color(0xFFFFB800)
val LoreAmbarClaro = Color(0xFFFFF3C4)
val LoreTintaNoche = Color(0xFF17132B)
val LoreAceroPizarra = Color(0xFF55506E)
val LoreVerdeBosque = Color(0xFF0D9488)
val LoreRojoLacre = Color(0xFFE11D48)
val LoreAzulZafiro = Color(0xFF2563EB)
val LoreAzulZafiroSuave = Color(0xFFE4EFFF)
val LoreAmbarSuave = Color(0xFFFFF4D6)

// Colores de dominio M3 Expressive (Claro)
val LoreLlamaCoral = Color(0xFFFF5A1F)
val LoreLlamaCoralSuave = Color(0xFFFFF0E8)
val LoreOraculoAmatista = Color(0xFF7C3AED)
val LoreOraculoCian = Color(0xFF06B6D4)
val LoreOraculoSuave = Color(0xFFE8F9FC)
val LoreGrimorioEsmeralda = Color(0xFF0D9488)
val LoreGrimorioSuave = Color(0xFFE6F7F4)
val LoreCombateRubi = Color(0xFFE11D48)
val LoreCombateSuave = Color(0xFFFFEAF0)

// Paleta Modo Nocturno (Obsidiana Profunda)
val LoreNocheFondo = Color(0xFF120E21)
val LoreNocheSuperficie = Color(0xFF1B1630)
val LoreNocheSuperficieElevada = Color(0xFF251F40)
val LoreNocheSuperficieSutil = Color(0xFF161228)
val LoreNocheBorde = Color(0xFF362E57)
val LoreNochePurpura = Color(0xFFA78BFA)
val LoreNochePurpuraHero = Color(0xFF5E35E8)
val LoreNochePurpuraHeroFin = Color(0xFF2B1373)
val LoreNochePurpuraSuave = Color(0xFF2A214A)
val LoreNocheOro = Color(0xFFFFC233)
val LoreNocheOroSuave = Color(0xFF382C14)
val LoreNocheTexto = Color(0xFFF6F2EA)
val LoreNocheTextoSecundario = Color(0xFFBEB7D6)
val LoreNocheExito = Color(0xFF34D399)
val LoreNocheExitoSuave = Color(0xFF123028)
val LoreNocheError = Color(0xFFFB7185)
val LoreNocheErrorSuave = Color(0xFF3D1724)
val LoreNocheInfo = Color(0xFF60A5FA)
val LoreNocheInfoSuave = Color(0xFF172745)

// Colores de dominio M3 Expressive (Nocturno)
val LoreNocheLlama = Color(0xFFFF7847)
val LoreNocheLlamaSuave = Color(0xFF3B1D14)
val LoreNocheOraculoInicio = Color(0xFF8B5CF6)
val LoreNocheOraculoFin = Color(0xFF22D3EE)
val LoreNocheOraculoSuave = Color(0xFF142D3B)
val LoreNocheGrimorio = Color(0xFF2DD4BF)
val LoreNocheGrimorioSuave = Color(0xFF112E2C)
val LoreNocheCombate = Color(0xFFFB7185)
val LoreNocheCombateSuave = Color(0xFF3D1724)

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
    val primarioHeroFin: Color,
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
    // Tokens de dominio M3 Expressive
    val rachaLlama: Color,
    val sobreRachaLlama: Color,
    val rachaLlamaSuave: Color,
    val oraculoInicio: Color,
    val oraculoFin: Color,
    val oraculoSuave: Color,
    val sobreOraculo: Color,
    val grimorio: Color,
    val grimorioSuave: Color,
    val sobreGrimorio: Color,
    val combate: Color,
    val combateSuave: Color,
    val sobreCombate: Color,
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
    primarioHeroFin = LorePurpuraIndigoFin,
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
    insigniaAlerta = Color(0xFFE11D48),
    sobreInsigniaAlerta = Color.White,
    rangoBronce = RankBronze,
    rangoPlata = RankSilver,
    rangoOro = RankGold,
    rachaLlama = LoreLlamaCoral,
    sobreRachaLlama = Color.White,
    rachaLlamaSuave = LoreLlamaCoralSuave,
    oraculoInicio = LoreOraculoAmatista,
    oraculoFin = LoreOraculoCian,
    oraculoSuave = LoreOraculoSuave,
    sobreOraculo = Color.White,
    grimorio = LoreGrimorioEsmeralda,
    grimorioSuave = LoreGrimorioSuave,
    sobreGrimorio = Color.White,
    combate = LoreCombateRubi,
    combateSuave = LoreCombateSuave,
    sobreCombate = Color.White,
    bordeGrosorDp = 1.2f,
    bordeSutilDp = 1.0f,
    bordeDestacadoDp = 1.6f,
    esModoNocturno = false,
    esAltoContraste = false
)

val LorePaletaClaroAltoContraste = LorePaletaClaro.copy(
    fondo = Color(0xFFFFFFFF),
    superficie = Color(0xFFFAF6EE),
    superficieElevada = Color(0xFFFFFFFF),
    superficieSutil = Color(0xFFEDE6D8),
    borde = LoreTintaNoche,
    primario = Color(0xFF39199E),
    primarioHero = Color(0xFF39199E),
    primarioHeroFin = Color(0xFF1F0D5C),
    sobrePrimarioHero = Color.White,
    acentoOro = Color(0xFF9A6700),
    sobreAcentoOro = Color.White,
    textoPrincipal = Color(0xFF000000),
    textoSecundario = Color(0xFF1F2438),
    exito = Color(0xFF0F5C4E),
    exitoSuave = Color(0xFFD1FAF0),
    error = Color(0xFF9F1239),
    errorSuave = Color(0xFFFFE4E6),
    info = Color(0xFF1D4ED8),
    infoSuave = Color(0xFFDBEAFE),
    insigniaAlerta = Color(0xFFBE123C),
    rangoBronce = Color(0xFF92400E),
    rangoPlata = Color(0xFF1E293B),
    rangoOro = Color(0xFF9A6700),
    rachaLlama = Color(0xFFC23A0B),
    oraculoInicio = Color(0xFF5B21B6),
    oraculoFin = Color(0xFF0E7490),
    grimorio = Color(0xFF0F5C4E),
    combate = Color(0xFF9F1239),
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
    sobrePrimario = Color(0xFF120E21),
    primarioSuave = LoreNochePurpuraSuave,
    primarioHero = LoreNochePurpuraHero,
    primarioHeroFin = LoreNochePurpuraHeroFin,
    sobrePrimarioHero = Color(0xFFFFFFFF),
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
    insigniaAlerta = Color(0xFFF43F5E),
    sobreInsigniaAlerta = Color.White,
    rangoBronce = Color(0xFFEC9958),
    rangoPlata = Color(0xFFCBD5E1),
    rangoOro = Color(0xFFFFCA45),
    rachaLlama = LoreNocheLlama,
    sobreRachaLlama = Color(0xFF1A0A04),
    rachaLlamaSuave = LoreNocheLlamaSuave,
    oraculoInicio = LoreNocheOraculoInicio,
    oraculoFin = LoreNocheOraculoFin,
    oraculoSuave = LoreNocheOraculoSuave,
    sobreOraculo = Color.White,
    grimorio = LoreNocheGrimorio,
    grimorioSuave = LoreNocheGrimorioSuave,
    sobreGrimorio = Color(0xFF061E1C),
    combate = LoreNocheCombate,
    combateSuave = LoreNocheCombateSuave,
    sobreCombate = Color(0xFF21070E),
    bordeGrosorDp = 1.2f,
    bordeSutilDp = 1.0f,
    bordeDestacadoDp = 1.6f,
    esModoNocturno = true,
    esAltoContraste = false
)

val LorePaletaNocturnoAltoContraste = LorePaletaNocturno.copy(
    fondo = Color(0xFF090714),
    superficie = Color(0xFF141026),
    superficieElevada = Color(0xFF1E1838),
    superficieSutil = Color(0xFF100C1F),
    borde = Color(0xFFFFC233),
    primario = Color(0xFFC4B5FD),
    sobrePrimario = Color(0xFF090714),
    primarioHero = Color(0xFF4C22C7),
    primarioHeroFin = Color(0xFF220E63),
    sobrePrimarioHero = Color(0xFFFFFFFF),
    acentoOro = Color(0xFFFFD866),
    sobreAcentoOro = Color(0xFF090714),
    textoPrincipal = Color(0xFFFFFFFF),
    textoSecundario = Color(0xFFE6E1F5),
    exito = Color(0xFF6EE7B7),
    exitoSuave = Color(0xFF0F2F22),
    error = Color(0xFFFF8FA3),
    errorSuave = Color(0xFF451220),
    info = Color(0xFF93C5FD),
    infoSuave = Color(0xFF172554),
    insigniaAlerta = Color(0xFFFF4D6D),
    rangoBronce = Color(0xFFF5A962),
    rangoPlata = Color(0xFFE2E8F0),
    rangoOro = Color(0xFFFFD866),
    rachaLlama = Color(0xFFFF8F66),
    grimorio = Color(0xFF5EEAD4),
    combate = Color(0xFFFF8FA3),
    bordeGrosorDp = 2.2f,
    bordeSutilDp = 2.0f,
    bordeDestacadoDp = 2.4f,
    esAltoContraste = true
)

// =========================================================================
// TEMAS EXCLUSIVOS LORE PRO: OBSIDIANA DORADA Y BOSQUE ÉLFICO
// =========================================================================

val LorePaletaObsidianaDorada = LoreColorPalette(
    fondo = Color(0xFF0A0A0E),
    superficie = Color(0xFF14141A),
    superficieElevada = Color(0xFF1E1D26),
    superficieSutil = Color(0xFF101015),
    borde = Color(0xFF3E3422),
    primario = Color(0xFFFFC845),
    sobrePrimario = Color(0xFF120E05),
    primarioSuave = Color(0xFF2B2211),
    primarioHero = Color(0xFF241B0E),
    primarioHeroFin = Color(0xFF120E09),
    sobrePrimarioHero = Color(0xFFFFF8E7),
    acentoOro = Color(0xFFFFD45A),
    sobreAcentoOro = Color(0xFF120E05),
    acentoOroSuave = Color(0xFF352A14),
    textoPrincipal = Color(0xFFFAF6EE),
    textoSecundario = Color(0xFFCBBFA6),
    exito = Color(0xFF4ADE80),
    exitoSuave = Color(0xFF122B1E),
    error = Color(0xFFFB7185),
    errorSuave = Color(0xFF381620),
    info = Color(0xFF60A5FA),
    infoSuave = Color(0xFF15253B),
    insigniaAlerta = Color(0xFFF43F5E),
    sobreInsigniaAlerta = Color.White,
    rangoBronce = Color(0xFFE08B4F),
    rangoPlata = Color(0xFFD6DCE5),
    rangoOro = Color(0xFFFFD45A),
    rachaLlama = Color(0xFFFF7A45),
    sobreRachaLlama = Color(0xFF140904),
    rachaLlamaSuave = Color(0xFF361D12),
    oraculoInicio = Color(0xFFD99B26),
    oraculoFin = Color(0xFF22D3EE),
    oraculoSuave = Color(0xFF142A33),
    sobreOraculo = Color.White,
    grimorio = Color(0xFF2DD4BF),
    grimorioSuave = Color(0xFF102A27),
    sobreGrimorio = Color(0xFF061B19),
    combate = Color(0xFFFB7185),
    combateSuave = Color(0xFF381620),
    sobreCombate = Color(0xFF1F070E),
    bordeGrosorDp = 1.3f,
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
    borde = Color(0xFFFFD45A),
    primario = Color(0xFFFFDE73),
    sobrePrimario = Color(0xFF000000),
    primarioHero = Color(0xFF22190A),
    primarioHeroFin = Color(0xFF0A0804),
    sobrePrimarioHero = Color(0xFFFFFFFF),
    acentoOro = Color(0xFFFFE082),
    sobreAcentoOro = Color(0xFF000000),
    textoPrincipal = Color(0xFFFFFFFF),
    textoSecundario = Color(0xFFEAE2CE),
    bordeGrosorDp = 2.2f,
    bordeSutilDp = 2.0f,
    bordeDestacadoDp = 2.4f,
    esAltoContraste = true
)

val LorePaletaBosqueClaro = LoreColorPalette(
    fondo = Color(0xFFF2F7F3),
    superficie = Color(0xFFFAFDFB),
    superficieElevada = Color(0xFFFFFFFF),
    superficieSutil = Color(0xFFE3EFE6),
    borde = Color(0xFFC0D6C6),
    primario = Color(0xFF157A56),
    sobrePrimario = Color.White,
    primarioSuave = Color(0xFFD8F5E8),
    primarioHero = Color(0xFF126849),
    primarioHeroFin = Color(0xFF0A3D2C),
    sobrePrimarioHero = Color(0xFFF5FBF7),
    acentoOro = Color(0xFFD9981E),
    sobreAcentoOro = Color(0xFF10241B),
    acentoOroSuave = Color(0xFFFFF2D6),
    textoPrincipal = Color(0xFF0F241B),
    textoSecundario = Color(0xFF3E5E50),
    exito = Color(0xFF168058),
    exitoSuave = Color(0xFFD4F5E6),
    error = LoreRojoLacre,
    errorSuave = StatusErrorSoft,
    info = Color(0xFF1D6FA3),
    infoSuave = Color(0xFFDFF1FA),
    insigniaAlerta = Color(0xFFE11D48),
    sobreInsigniaAlerta = Color.White,
    rangoBronce = RankBronze,
    rangoPlata = RankSilver,
    rangoOro = RankGold,
    rachaLlama = LoreLlamaCoral,
    sobreRachaLlama = Color.White,
    rachaLlamaSuave = LoreLlamaCoralSuave,
    oraculoInicio = Color(0xFF0D9488),
    oraculoFin = Color(0xFF06B6D4),
    oraculoSuave = Color(0xFFE4F8FA),
    sobreOraculo = Color.White,
    grimorio = Color(0xFF157A56),
    grimorioSuave = Color(0xFFDDF5EA),
    sobreGrimorio = Color.White,
    combate = LoreCombateRubi,
    combateSuave = LoreCombateSuave,
    sobreCombate = Color.White,
    bordeGrosorDp = 1.2f,
    bordeSutilDp = 1.0f,
    bordeDestacadoDp = 1.6f,
    esModoNocturno = false,
    esAltoContraste = false
)

val LorePaletaBosqueClaroAltoContraste = LorePaletaBosqueClaro.copy(
    fondo = Color(0xFFFFFFFF),
    superficie = Color(0xFFF4FAF5),
    superficieElevada = Color(0xFFFFFFFF),
    borde = Color(0xFF0F241B),
    primario = Color(0xFF0B4F36),
    primarioHero = Color(0xFF0B4F36),
    primarioHeroFin = Color(0xFF062E1F),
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
    fondo = Color(0xFF0A1712),
    superficie = Color(0xFF12251E),
    superficieElevada = Color(0xFF1A332A),
    superficieSutil = Color(0xFF0E1E18),
    borde = Color(0xFF2A4D40),
    primario = Color(0xFF5EEAD4),
    sobrePrimario = Color(0xFF051A13),
    primarioSuave = Color(0xFF16382C),
    primarioHero = Color(0xFF0F4A37),
    primarioHeroFin = Color(0xFF07291E),
    sobrePrimarioHero = Color(0xFFF0FDF8),
    acentoOro = Color(0xFFFFC54D),
    sobreAcentoOro = Color(0xFF0A1914),
    acentoOroSuave = Color(0xFF332C18),
    textoPrincipal = Color(0xFFEDF8F3),
    textoSecundario = Color(0xFFA7C9BA),
    exito = Color(0xFF4ADE80),
    exitoSuave = Color(0xFF113323),
    error = Color(0xFFFB7185),
    errorSuave = Color(0xFF3B1822),
    info = Color(0xFF7DD3FC),
    infoSuave = Color(0xFF142D3E),
    insigniaAlerta = Color(0xFFF43F5E),
    sobreInsigniaAlerta = Color.White,
    rangoBronce = Color(0xFFE08B4F),
    rangoPlata = Color(0xFFCBD5E1),
    rangoOro = Color(0xFFFFCA45),
    rachaLlama = LoreNocheLlama,
    sobreRachaLlama = Color(0xFF1A0A04),
    rachaLlamaSuave = LoreNocheLlamaSuave,
    oraculoInicio = Color(0xFF2DD4BF),
    oraculoFin = Color(0xFF38BDF8),
    oraculoSuave = Color(0xFF112E38),
    sobreOraculo = Color(0xFF05181C),
    grimorio = Color(0xFF5EEAD4),
    grimorioSuave = Color(0xFF133329),
    sobreGrimorio = Color(0xFF051A13),
    combate = LoreNocheCombate,
    combateSuave = LoreNocheCombateSuave,
    sobreCombate = Color(0xFF21070E),
    bordeGrosorDp = 1.2f,
    bordeSutilDp = 1.0f,
    bordeDestacadoDp = 1.6f,
    esModoNocturno = true,
    esAltoContraste = false
)

val LorePaletaBosqueNocturnoAltoContraste = LorePaletaBosqueNocturno.copy(
    fondo = Color(0xFF040D0A),
    superficie = Color(0xFF0D1E17),
    superficieElevada = Color(0xFF162E25),
    borde = Color(0xFF5EEAD4),
    primario = Color(0xFF7BF2DE),
    sobrePrimario = Color(0xFF000000),
    primarioHero = Color(0xFF0A3A2A),
    primarioHeroFin = Color(0xFF051F16),
    sobrePrimarioHero = Color(0xFFFFFFFF),
    acentoOro = Color(0xFFFFD866),
    sobreAcentoOro = Color(0xFF000000),
    textoPrincipal = Color(0xFFFFFFFF),
    textoSecundario = Color(0xFFD4ECE1),
    bordeGrosorDp = 2.2f,
    bordeSutilDp = 2.0f,
    bordeDestacadoDp = 2.4f,
    esAltoContraste = true
)

val LocalLoreColors = staticCompositionLocalOf { LorePaletaClaro }