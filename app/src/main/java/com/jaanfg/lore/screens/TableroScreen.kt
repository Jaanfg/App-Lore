package com.jaanfg.lore.screens

import android.content.pm.ApplicationInfo
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.jaanfg.lore.R
import com.jaanfg.lore.audio.EfectoSonidoLore
import com.jaanfg.lore.audio.LocalLoreFeedback
import com.jaanfg.lore.audio.PatronHapticoLore
import com.jaanfg.lore.components.DueloDadosDialog
import com.jaanfg.lore.model.BiomaTablero
import com.jaanfg.lore.model.CasillaTablero
import com.jaanfg.lore.model.CatalogoJefesCiudadela
import com.jaanfg.lore.model.EventoTablero
import com.jaanfg.lore.model.ItemTaberna
import com.jaanfg.lore.model.JefeCiudadela
import com.jaanfg.lore.model.MapaMedievalLore
import com.jaanfg.lore.model.TipoCasilla
import com.jaanfg.lore.ui.theme.*
import com.jaanfg.lore.viewmodel.TableroUiState
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

// Paleta cartográfica y semántica por tipo de casilla
private val ColorAzulZafiro = Color(0xFF2463A6)
private val ColorAzulZafiroNoche = Color(0xFF6BA8E8)

private val ColorPiedraCamino = Color(0xFFEDE1C8)
private val ColorBordeCamino = Color(0xFF5D4C38)
private val ColorPiedraCaminoNoche = Color(0xFF2E344D)
private val ColorBordeCaminoNoche = Color(0xFF5A6590)

private val ColorZonaAldea = Color(0xFFF5EFE0)
private val ColorZonaBosque = Color(0xFFE7F0E7)
private val ColorZonaPantano = Color(0xFFECE7F4)
private val ColorZonaCiudadela = Color(0xFFF3E6E3)

private val ColorZonaAldeaNoche = Color(0xFF1B1F2E)
private val ColorZonaBosqueNoche = Color(0xFF162328)
private val ColorZonaPantanoNoche = Color(0xFF1F1B30)
private val ColorZonaCiudadelaNoche = Color(0xFF291A22)

private val ALTO_HEADER_REGION = 112.dp
private val ALTURA_TOTAL_TABLERO = 3030.dp

private data class EstiloCasillaTablero(
    val acento: Color,
    val fondoCara: Color,
    val icono: ImageVector
)

private data class GeometriaRegion(
    val bioma: BiomaTablero,
    val orden: Int,
    val resBanner: Int,
    val iconoRegion: ImageVector,
    val colorSuperficieClaro: Color,
    val colorSuperficieNoche: Color,
    val yInicioZona: Dp,
    val yFinZona: Dp,
    val yHeader: Dp,
    val yInicioCasillas: Dp,
    val yFinCasillas: Dp,
    val rawYMin: Float,
    val rawYMax: Float
)

private val geometriaRegiones = listOf(
    GeometriaRegion(BiomaTablero.ALDEA_INICIO, 1, R.drawable.bioma_aldea_inicio, LoreIcons.Inicio, ColorZonaAldea, ColorZonaAldeaNoche, 0.dp, 786.dp, 12.dp, 174.dp, 744.dp, 0.035f, 0.252f),
    GeometriaRegion(BiomaTablero.BOSQUE_SUSURROS, 2, R.drawable.bioma_bosque_susurros, LoreIcons.Explorar, ColorZonaBosque, ColorZonaBosqueNoche, 786.dp, 1506.dp, 796.dp, 964.dp, 1464.dp, 0.292f, 0.506f),
    GeometriaRegion(BiomaTablero.PANTANO_MALDITO, 3, R.drawable.bioma_pantano_maldito, LoreIcons.Pantano, ColorZonaPantano, ColorZonaPantanoNoche, 1506.dp, 2326.dp, 1516.dp, 1684.dp, 2284.dp, 0.542f, 0.782f),
    GeometriaRegion(BiomaTablero.CIUDADELA_JEFE, 4, R.drawable.bioma_ciudadela_jefe, LoreIcons.Racha, ColorZonaCiudadela, ColorZonaCiudadelaNoche, 2326.dp, ALTURA_TOTAL_TABLERO, 2336.dp, 2504.dp, 2944.dp, 0.815f, 0.972f)
)

private fun calcularCentroYCasillaDp(casilla: CasillaTablero): Dp {
    val geo = geometriaRegiones.first { it.bioma == casilla.bioma }
    val rangoRaw = (geo.rawYMax - geo.rawYMin).coerceAtLeast(0.001f)
    val t = ((casilla.y - geo.rawYMin) / rangoRaw).coerceIn(0f, 1f)
    return geo.yInicioCasillas + (geo.yFinCasillas - geo.yInicioCasillas) * t
}

@Composable
private fun colorAcentoRegion(bioma: BiomaTablero): Color {
    val colores = LocalLoreColors.current
    return when (bioma) {
        BiomaTablero.ALDEA_INICIO -> colores.acentoOro
        BiomaTablero.BOSQUE_SUSURROS -> colores.exito
        BiomaTablero.PANTANO_MALDITO -> colores.primario
        BiomaTablero.CIUDADELA_JEFE -> colores.error
    }
}

@Composable
private fun estiloTipoCasilla(tipo: TipoCasilla): EstiloCasillaTablero {
    val esNocturno = LocalLoreColors.current.esModoNocturno
    return when (tipo) {
        TipoCasilla.CAMINO_REAL -> EstiloCasillaTablero(
            acento = if (esNocturno) Color(0xFF5CCB8A) else Color(0xFF2E7D52),
            fondoCara = if (esNocturno) Color(0xFF1A2D24) else Color(0xFFEAF6EE),
            icono = LoreIcons.Explorar
        )
        TipoCasilla.COFRE_GREMIO -> EstiloCasillaTablero(
            acento = if (esNocturno) Color(0xFFF2C14E) else Color(0xFFC2820A),
            fondoCara = if (esNocturno) Color(0xFF332915) else Color(0xFFFFF6DB),
            icono = LoreIcons.Cofre
        )
        TipoCasilla.PUERTA_SELLADA -> EstiloCasillaTablero(
            acento = if (esNocturno) ColorAzulZafiroNoche else ColorAzulZafiro,
            fondoCara = if (esNocturno) Color(0xFF192638) else Color(0xFFE6F0FB),
            icono = LoreIcons.Bloqueado
        )
        TipoCasilla.TRAMPA_FOSO -> EstiloCasillaTablero(
            acento = if (esNocturno) Color(0xFFFF8F4D) else Color(0xFFC85312),
            fondoCara = if (esNocturno) Color(0xFF342117) else Color(0xFFFFEFE6),
            icono = LoreIcons.Advertencia
        )
        TipoCasilla.PANTANO_MALDICION -> EstiloCasillaTablero(
            acento = if (esNocturno) Color(0xFFB085F5) else Color(0xFF6B42A6),
            fondoCara = if (esNocturno) Color(0xFF261E38) else Color(0xFFF1EAFB),
            icono = LoreIcons.Pantano
        )
        TipoCasilla.EMBOSCADA_BANDIDOS -> EstiloCasillaTablero(
            acento = if (esNocturno) Color(0xFFFF6B6B) else Color(0xFFC62828),
            fondoCara = if (esNocturno) Color(0xFF351B20) else Color(0xFFFDEAEA),
            icono = LoreIcons.EspadaRaid
        )
        TipoCasilla.TABERNA_MERCADER -> EstiloCasillaTablero(
            acento = if (esNocturno) Color(0xFF4FD1C5) else Color(0xFF0E7C7B),
            fondoCara = if (esNocturno) Color(0xFF162C2E) else Color(0xFFE5F6F5),
            icono = LoreIcons.Taberna
        )
        TipoCasilla.CASILLA_DUELO -> EstiloCasillaTablero(
            acento = if (esNocturno) Color(0xFFF06CA8) else Color(0xFF9C276B),
            fondoCara = if (esNocturno) Color(0xFF321B2B) else Color(0xFFFAECF4),
            icono = LoreIcons.Trofeo
        )
        TipoCasilla.CIUDADELA_JEFE -> EstiloCasillaTablero(
            acento = if (esNocturno) Color(0xFFFF5A5F) else Color(0xFF991B1B),
            fondoCara = if (esNocturno) Color(0xFF3B181E) else Color(0xFFFCE6E6),
            icono = LoreIcons.Racha
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TableroScreen(
    uiState: TableroUiState,
    onLanzarDado: (usarDadoCargado: Boolean) -> Unit,
    onSeleccionarBifurcacion: (Int) -> Unit,
    onResolverMinijuego: (ganoJugador: Boolean, monedasEnJuego: Int, esDueloEspecial: Boolean) -> Unit,
    onComprarEnTaberna: (ItemTaberna) -> Unit,
    onAbrirTaberna: () -> Unit,
    onUsarPocion: () -> Unit,
    onIniciarBloqueEnfoque: (
        titulo: String,
        duracionSegundos: Int,
        dadosRecompensa: Int,
        monedasRecompensa: Int,
        otorgaEscudo: Boolean,
        danoAlJefe: Int
    ) -> Unit,
    onCancelarEnfoque: () -> Unit,
    onCerrarEvento: () -> Unit,
    onLimpiarBanner: () -> Unit,
    onReintentarSync: () -> Unit,
    onVolver: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val esNocturno = colores.esModoNocturno
    val reducirAnimaciones = LocalLorePreferencias.current.reducirAnimaciones
    val colorAzul = if (esNocturno) ColorAzulZafiroNoche else ColorAzulZafiro
    val feedback = LocalLoreFeedback.current
    val feedbackActual by rememberUpdatedState(feedback)
    val context = LocalContext.current
    val esCompilacionDebug = remember(context) {
        (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val estado = uiState.estado
    val casillaActual = uiState.casillaActual
    val jefeActual = uiState.jefeActual
    val scrollMapa = rememberScrollState()
    val densidad = LocalDensity.current

    var casillaInspeccionada by remember { mutableStateOf<CasillaTablero?>(null) }
    var mostrarSelectorEnfoque by remember { mutableStateOf(false) }
    var mostrarLeyendaMapa by remember { mutableStateOf(false) }
    var mostrarConfirmacionCancelarEnfoque by remember { mutableStateOf(false) }
    var casillaAnteriorId by remember { mutableIntStateOf(estado.casillaActualId) }

    // Mantiene la pantalla encendida solo mientras corre un Bloque de Enfoque
    DisposableEffect(view, uiState.enfoqueActivo) {
        view.keepScreenOn = uiState.enfoqueActivo
        onDispose {
            view.keepScreenOn = false
        }
    }

    // Vibración garantizada cuando el temporizador del Bloque de Enfoque llega a 00:00
    var enfoqueEstabaActivo by remember { mutableStateOf(false) }
    var enfoqueCanceladoManual by remember { mutableStateOf(false) }
    var vibracionEnfoqueDisparada by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.enfoqueActivo, uiState.segundosRestantesEnfoque) {
        if (uiState.enfoqueActivo) {
            enfoqueEstabaActivo = true
            enfoqueCanceladoManual = false
            if (uiState.segundosRestantesEnfoque > 0) {
                vibracionEnfoqueDisparada = false
            } else if (!vibracionEnfoqueDisparada) {
                vibracionEnfoqueDisparada = true
                feedbackActual.vibrarFinTemporizador()
            }
        } else {
            if (enfoqueEstabaActivo && !enfoqueCanceladoManual && !vibracionEnfoqueDisparada) {
                vibracionEnfoqueDisparada = true
                feedbackActual.vibrarFinTemporizador()
            }
            enfoqueEstabaActivo = false
            mostrarConfirmacionCancelarEnfoque = false
        }
    }

    val objetivoScrollFichaPx = remember(casillaActual.id, densidad) {
        val centroCasillaPx = with(densidad) { calcularCentroYCasillaDp(casillaActual).toPx() }
        (centroCasillaPx - 360f).toInt().coerceAtLeast(0)
    }

    val lejosDeMiFicha by remember(objetivoScrollFichaPx, uiState.cargando) {
        derivedStateOf {
            !uiState.cargando && abs(scrollMapa.value - objetivoScrollFichaPx) > 260
        }
    }

    LaunchedEffect(estado.casillaActualId, reducirAnimaciones) {
        if (estado.casillaActualId != casillaAnteriorId) {
            casillaAnteriorId = estado.casillaActualId
            feedback.vibrar(PatronHapticoLore.LIGERO)
        }
        if (reducirAnimaciones) {
            scrollMapa.scrollTo(objetivoScrollFichaPx)
        } else {
            scrollMapa.animateScrollTo(objetivoScrollFichaPx)
        }
    }

    LaunchedEffect(uiState.eventoActivo) {
        when (val evento = uiState.eventoActivo) {
            EventoTablero.Ninguno -> Unit
            is EventoTablero.ElegirBifurcacion -> feedback.vibrar(PatronHapticoLore.LIGERO)
            is EventoTablero.MinijuegoDuelo -> feedback.vibrar(PatronHapticoLore.IMPACTO)
            is EventoTablero.TabernaAbierta -> feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.LIGERO, 0.7f)
            is EventoTablero.EncuentroJefe -> feedback.feedbackEvento(EfectoSonidoLore.GOLPE_JEFE, PatronHapticoLore.IMPACTO)
            is EventoTablero.DerrotaPorNivel -> feedback.feedbackEvento(EfectoSonidoLore.DERROTA, PatronHapticoLore.ERROR)
            is EventoTablero.ResultadoCasilla -> when {
                evento.titulo.contains("Cofre", ignoreCase = true) -> feedback.feedbackEvento(EfectoSonidoLore.COFRE_ABRIR, PatronHapticoLore.EXITO)
                evento.esPositivo -> feedback.feedbackEvento(EfectoSonidoLore.VICTORIA, PatronHapticoLore.EXITO, 0.8f)
                else -> feedback.feedbackEvento(EfectoSonidoLore.DERROTA, PatronHapticoLore.ERROR)
            }
        }
    }

    FondoPergaminoLore {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = colores.superficie,
                            titleContentColor = colores.textoPrincipal
                        ),
                        navigationIcon = {
                            IconButton(onClick = onVolver) {
                                Icon(LoreIcons.Volver, loreTexto("Volver", "Back"), tint = colores.primario)
                            }
                        },
                        title = {
                            Text(
                                text = loreTexto("Tablero Medieval", "Medieval Board"),
                                style = MaterialTheme.typography.titleLarge,
                                color = colores.textoPrincipal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        actions = {
                            IconButton(onClick = { mostrarLeyendaMapa = true }) {
                                Icon(
                                    imageVector = LoreIcons.Info,
                                    contentDescription = loreTexto("Leyenda del mapa", "Map legend"),
                                    tint = colores.acentoOro
                                )
                            }
                            IconButton(
                                onClick = onReintentarSync,
                                enabled = !uiState.sincronizando && !uiState.cargando
                            ) {
                                if (uiState.sincronizando) {
                                    CircularProgressIndicator(
                                        color = colores.primario,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = LoreIcons.Reintentar,
                                        contentDescription = loreTexto("Sincronizar tablero", "Sync board"),
                                        tint = colores.primario
                                    )
                                }
                            }
                        }
                    )
                    HorizontalDivider(thickness = bordeSutil, color = colores.borde)
                }
            },
            bottomBar = {
                BarraControlesTablero(
                    uiState = uiState,
                    onLanzarDadoNormal = { onLanzarDado(false) },
                    onLanzarDadoCargado = { onLanzarDado(true) },
                    onAbrirEnfoque = {
                        feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.LIGERO, 0.6f)
                        mostrarSelectorEnfoque = true
                    },
                    onAbrirTaberna = onAbrirTaberna
                )
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PanelEstadoTableroCompacto(
                    uiState = uiState,
                    reducirAnimaciones = reducirAnimaciones,
                    onUsarPocion = {
                        feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.EXITO, 0.75f)
                        onUsarPocion()
                    }
                )

                if (uiState.mensajeBanner != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = colores.acentoOroSuave,
                        border = BorderStroke(bordeDestacado, colores.acentoOro)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = uiState.mensajeBanner,
                                style = MaterialTheme.typography.labelMedium,
                                color = colores.textoPrincipal,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onLimpiarBanner, modifier = Modifier.size(24.dp)) {
                                Icon(
                                    imageVector = LoreIcons.Cerrar,
                                    contentDescription = loreTexto("Cerrar aviso", "Close notice"),
                                    tint = colores.textoPrincipal,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                if (uiState.errorFirestore != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = colores.errorSuave,
                        border = BorderStroke(bordeDestacado, colores.error)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = uiState.errorFirestore,
                                style = MaterialTheme.typography.bodySmall,
                                color = colores.error,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onReintentarSync) {
                                Text(
                                    text = loreTexto("Reintentar", "Retry"),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colores.error
                                )
                            }
                        }
                    }
                }

                if (uiState.enfoqueActivo) {
                    TarjetaEnfoqueActivo(
                        titulo = uiState.tituloBloqueActivo,
                        segundosRestantes = uiState.segundosRestantesEnfoque,
                        segundosTotales = uiState.segundosTotalesEnfoque,
                        onSolicitarCancelar = { mostrarConfirmacionCancelarEnfoque = true }
                    )
                }

                if (uiState.estaEnCiudadela) {
                    TarjetaJefeCiudadela(
                        jefe = jefeActual,
                        vidaActual = estado.vidaJefeActual,
                        nivelJugador = uiState.nivelJugador,
                        esDerrotaAutomatica = uiState.esDerrotaAutomaticaPorNivel,
                        esCombateDificil = uiState.esCombateDificilPorNivel
                    )
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = colores.superficie),
                    border = BorderStroke(bordeDestacado, colores.acentoOro.copy(alpha = 0.55f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    if (uiState.cargando) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(color = colores.primario)
                                Text(
                                    text = loreTexto("Cargando mapa de campaña...", "Loading campaign map..."),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colores.textoPrincipal
                                )
                            }
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(scrollMapa)
                            ) {
                                MapaGrafoCartografico(
                                    casillaActualId = estado.casillaActualId,
                                    jefeActual = jefeActual,
                                    reducirAnimaciones = reducirAnimaciones,
                                    onTocarCasilla = {
                                        feedback.vibrar(PatronHapticoLore.LIGERO)
                                        casillaInspeccionada = it
                                    }
                                )
                            }

                            // Acceso rápido para recentrar el mapa sobre la ficha del jugador
                            androidx.compose.animation.AnimatedVisibility(
                                visible = lejosDeMiFicha,
                                enter = if (reducirAnimaciones) EnterTransition.None else fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.9f),
                                exit = if (reducirAnimaciones) ExitTransition.None else fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.9f),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(12.dp)
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable {
                                            feedback.vibrar(PatronHapticoLore.LIGERO)
                                            scope.launch {
                                                if (reducirAnimaciones) {
                                                    scrollMapa.scrollTo(objetivoScrollFichaPx)
                                                } else {
                                                    scrollMapa.animateScrollTo(objetivoScrollFichaPx)
                                                }
                                            }
                                        },
                                    shape = RoundedCornerShape(20.dp),
                                    color = colores.primarioHero,
                                    border = BorderStroke(bordeDestacado, colores.acentoOro),
                                    shadowElevation = 6.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = LoreIcons.Perfil,
                                            contentDescription = loreTexto("Ir a mi ficha", "Go to my pawn"),
                                            tint = colores.acentoOro,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = loreTexto("Mi ficha", "My pawn"),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colores.sobrePrimarioHero
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (mostrarLeyendaMapa) {
        DialogoLeyendaTablero(onCerrar = { mostrarLeyendaMapa = false })
    }

    if (mostrarConfirmacionCancelarEnfoque && uiState.enfoqueActivo) {
        AlertDialog(
            onDismissRequest = { mostrarConfirmacionCancelarEnfoque = false },
            containerColor = colores.superficieElevada,
            icon = { Icon(LoreIcons.Advertencia, null, tint = colores.error) },
            title = {
                Text(
                    text = loreTexto("¿Abandonar sesión de enfoque?", "Abandon focus session?"),
                    style = MaterialTheme.typography.titleLarge,
                    color = colores.textoPrincipal
                )
            },
            text = {
                Text(
                    text = loreTexto(
                        "Si cancelas ahora perderás el progreso de este bloque y no recibirás sus dados ni monedas.",
                        "If you cancel now you will lose this block's progress and won't receive its dice or coins."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colores.textoSecundario
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        mostrarConfirmacionCancelarEnfoque = false
                        enfoqueCanceladoManual = true
                        feedback.vibrar(PatronHapticoLore.ERROR)
                        onCancelarEnfoque()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colores.error,
                        contentColor = Color.White
                    )
                ) {
                    Text(loreTexto("Sí, abandonar", "Yes, abandon"), style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { mostrarConfirmacionCancelarEnfoque = false },
                    border = BorderStroke(bordeSutil, colores.borde)
                ) {
                    Text(loreTexto("Seguir enfocado", "Stay focused"), style = MaterialTheme.typography.labelLarge, color = colores.textoPrincipal)
                }
            }
        )
    }

    if (uiState.animacionDadoActiva) {
        DialogoAnimacionDado(
            valorMostrado = uiState.dadoValorMostrado,
            pasosFinales = uiState.ultimoDadoLanzado ?: uiState.dadoValorMostrado,
            confirmado = uiState.dadoFinalConfirmado,
            esDadoCargado = uiState.dadoEsCargado,
            fueReducidoPorPantano = uiState.dadoFueReducidoPorPantano,
            esAtaqueJefe = uiState.dadoEsAtaqueJefe,
            reducirAnimaciones = reducirAnimaciones
        )
    }

    when (val evento = uiState.eventoActivo) {
        EventoTablero.Ninguno -> Unit

        is EventoTablero.ElegirBifurcacion -> DialogoBifurcacion(
            evento = evento,
            llavesDisponibles = uiState.llavesCompartidas,
            onElegirRuta = { destinoId ->
                feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.LIGERO)
                onSeleccionarBifurcacion(destinoId)
            }
        )

        is EventoTablero.MinijuegoDuelo -> DueloDadosDialog(
            evento = evento,
            onResultado = { ganoJugador -> onResolverMinijuego(ganoJugador, evento.monedasEnJuego, evento.esDueloEspecial) }
        )

        is EventoTablero.TabernaAbierta -> DialogoTaberna(
            nombreTaberna = evento.nombreTaberna,
            monedasActuales = uiState.monedasCompartidas,
            escudos = estado.escudos,
            pociones = estado.pociones,
            dadosCargados = estado.dadosCargados,
            onComprar = { item ->
                feedback.feedbackEvento(EfectoSonidoLore.COFRE_ABRIR, PatronHapticoLore.EXITO, 0.75f)
                onComprarEnTaberna(item)
            },
            onCerrar = onCerrarEvento
        )

        is EventoTablero.EncuentroJefe -> DialogoEncuentroJefe(evento = evento, onCerrar = onCerrarEvento)
        is EventoTablero.DerrotaPorNivel -> DialogoDerrotaPorNivel(evento = evento, onCerrar = onCerrarEvento)

        is EventoTablero.ResultadoCasilla -> AlertDialog(
            onDismissRequest = onCerrarEvento,
            containerColor = colores.superficieElevada,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = if (evento.esPositivo) LoreIcons.Completado else LoreIcons.Advertencia,
                        contentDescription = null,
                        tint = if (evento.esPositivo) colores.exito else colores.error
                    )
                    Text(evento.titulo, style = MaterialTheme.typography.titleLarge, color = colores.textoPrincipal)
                }
            },
            text = { Text(evento.detalle, style = MaterialTheme.typography.bodyMedium, color = colores.textoPrincipal) },
            confirmButton = {
                Button(
                    onClick = onCerrarEvento,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colores.primarioHero,
                        contentColor = colores.sobrePrimarioHero
                    )
                ) {
                    Text(loreTexto("Continuar", "Continue"), style = MaterialTheme.typography.labelLarge)
                }
            }
        )
    }

    casillaInspeccionada?.let { casilla ->
        val estilo = estiloTipoCasilla(casilla.tipo)
        val regionTitulo = loreTexto(casilla.bioma.titulo, casilla.bioma.tituloEn)
        val tipoTitulo = loreTexto(casilla.tipo.titulo, casilla.tipo.tituloEn)
        val tipoDescripcion = loreTexto(casilla.tipo.descripcion, casilla.tipo.descripcionEn)
        val nombreJefe = loreTexto(jefeActual.nombre, jefeActual.nombreEn)

        AlertDialog(
            onDismissRequest = { casillaInspeccionada = null },
            containerColor = colores.superficieElevada,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = estilo.fondoCara,
                        border = BorderStroke(1.5.dp, estilo.acento)
                    ) {
                        Icon(
                            imageVector = estilo.icono,
                            contentDescription = null,
                            tint = estilo.acento,
                            modifier = Modifier.padding(8.dp).size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = loreTexto(
                                "Casilla #${casilla.id + 1} • $regionTitulo",
                                "Tile #${casilla.id + 1} • $regionTitulo"
                            ),
                            style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                            color = colores.primario
                        )
                        Text(casilla.nombre, style = MaterialTheme.typography.titleMedium, color = colores.textoPrincipal)
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = estilo.fondoCara,
                        border = BorderStroke(1.dp, estilo.acento.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = tipoTitulo,
                            style = MaterialTheme.typography.labelMedium,
                            color = estilo.acento,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(tipoDescripcion, style = MaterialTheme.typography.bodyMedium, color = colores.textoPrincipal)
                    if (casilla.tipo == TipoCasilla.CIUDADELA_JEFE) {
                        Text(
                            text = textoConNegrita(
                                texto = loreTexto(
                                    "Jefe actual: **$nombreJefe** (Nivel requerido: **${jefeActual.nivelRequerido}** • Tú eres **Nivel ${uiState.nivelJugador}**).",
                                    "Current boss: **$nombreJefe** (Required level: **${jefeActual.nivelRequerido}** • Your level: **${uiState.nivelJugador}**)."
                                ),
                                colorDestacado = if (uiState.esDerrotaAutomaticaPorNivel) colores.error else colores.primario
                            ),
                            style = MaterialTheme.typography.bodySmall.conNumerosTabulares(),
                            color = colores.textoPrincipal
                        )
                    }
                    if (casilla.requiereLlave) {
                        Text(
                            text = loreTexto(
                                "Requisito táctico: consume 1 Llave del Santuario para abrir este atajo.",
                                "Tactical requirement: uses 1 Sanctuary Key to unlock this shortcut."
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = colorAzul
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { casillaInspeccionada = null }) {
                    Text(loreTexto("Entendido", "Got it"), style = MaterialTheme.typography.labelLarge, color = colores.primario)
                }
            }
        )
    }

    if (mostrarSelectorEnfoque) {
        DialogoSelectorBloqueEnfoque(
            dadosGanadosHoy = uiState.dadosGanadosHoyActualizados,
            estaEnCiudadela = uiState.estaEnCiudadela,
            mostrarBloqueExpres = esCompilacionDebug,
            onSeleccionarBloque = { titulo, segundos, dados, monedas, escudo, danoJefe ->
                mostrarSelectorEnfoque = false
                feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.IMPACTO, 0.7f)
                onIniciarBloqueEnfoque(titulo, segundos, dados, monedas, escudo, danoJefe)
            },
            onCerrar = { mostrarSelectorEnfoque = false }
        )
    }
}

private data class SegmentoCaminoCache(
    val inicio: Offset,
    val fin: Offset,
    val esAtajoLlave: Boolean
)

private data class ZonaRegionCache(
    val orden: Int,
    val colorFondo: Color,
    val yIni: Float,
    val alto: Float
)

private data class RosaVientosCache(
    val centro: Offset,
    val radioExterior: Float,
    val radioInterior: Float,
    val estrellaPrincipal: Path,
    val estrellaSecundaria: Path
)

private fun construirRosaVientos(centro: Offset, radio: Float): RosaVientosCache {
    fun crearEstrella4(rotacionGrados: Double, rLargo: Float, rCorto: Float): Path {
        val path = Path()
        for (i in 0 until 8) {
            val angulo = (rotacionGrados + i * 45.0) * PI / 180.0
            val r = if (i % 2 == 0) rLargo else rCorto
            val x = centro.x + (r * cos(angulo)).toFloat()
            val y = centro.y + (r * sin(angulo)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }
    return RosaVientosCache(
        centro = centro,
        radioExterior = radio,
        radioInterior = radio * 0.56f,
        estrellaPrincipal = crearEstrella4(-90.0, radio * 0.94f, radio * 0.22f),
        estrellaSecundaria = crearEstrella4(-45.0, radio * 0.64f, radio * 0.16f)
    )
}

@Composable
private fun MapaGrafoCartografico(
    casillaActualId: Int,
    jefeActual: JefeCiudadela,
    reducirAnimaciones: Boolean,
    onTocarCasilla: (CasillaTablero) -> Unit
) {
    val colores = LocalLoreColors.current
    val esNocturno = colores.esModoNocturno
    val esAltoContraste = colores.esAltoContraste
    val colorAzul = if (esNocturno) ColorAzulZafiroNoche else ColorAzulZafiro
    val colorPiedra = if (esNocturno) ColorPiedraCaminoNoche else ColorPiedraCamino
    val colorBordeCamino = if (esNocturno) ColorBordeCaminoNoche else ColorBordeCamino

    val casillas = MapaMedievalLore.casillas
    val reboteFicha = remember { Animatable(1f) }

    LaunchedEffect(casillaActualId, reducirAnimaciones) {
        if (reducirAnimaciones) {
            reboteFicha.snapTo(1f)
        } else {
            reboteFicha.snapTo(0.84f)
            reboteFicha.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(ALTURA_TOTAL_TABLERO)
    ) {
        val anchoTotal = maxWidth

        // Fondo cartográfico medieval + caminos cacheados con drawWithCache (cero asignaciones por frame)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height

                    val zonas = geometriaRegiones.map { geo ->
                        val yIni = geo.yInicioZona.toPx()
                        val yFin = geo.yFinZona.toPx()
                        ZonaRegionCache(
                            orden = geo.orden,
                            colorFondo = if (esNocturno) geo.colorSuperficieNoche else geo.colorSuperficieClaro,
                            yIni = yIni,
                            alto = yFin - yIni
                        )
                    }

                    // Transiciones suaves entre regiones
                    val transiciones = zonas.zipWithNext { sup, inf ->
                        val altoBlend = 36.dp.toPx()
                        val yTop = (inf.yIni - altoBlend / 2f).coerceAtLeast(0f)
                        Triple(
                            yTop,
                            altoBlend,
                            Brush.verticalGradient(
                                colors = listOf(sup.colorFondo, inf.colorFondo),
                                startY = yTop,
                                endY = yTop + altoBlend
                            )
                        )
                    }

                    // Segmentos del camino medieval
                    val segmentos = buildList {
                        casillas.forEach { origen ->
                            val pInicio = Offset(origen.x * w, calcularCentroYCasillaDp(origen).toPx())
                            origen.siguientes.forEach { destinoId ->
                                val destino = MapaMedievalLore.obtenerCasilla(destinoId)
                                val pFin = Offset(destino.x * w, calcularCentroYCasillaDp(destino).toPx())
                                add(
                                    SegmentoCaminoCache(
                                        inicio = pInicio,
                                        fin = pFin,
                                        esAtajoLlave = destino.requiereLlave || origen.requiereLlave
                                    )
                                )
                            }
                        }
                    }

                    // Elementos cartográficos (cuadrícula, rosas de los vientos y anillos topográficos)
                    val pasoCuadriculaY = 148.dp.toPx()
                    val lineasHorizontales = buildList {
                        var y = pasoCuadriculaY
                        while (y < h) {
                            add(y)
                            y += pasoCuadriculaY
                        }
                    }
                    val lineasVerticales = listOf(w * 0.25f, w * 0.50f, w * 0.75f)

                    val rosasVientos = listOf(
                        construirRosaVientos(Offset(w * 0.84f, 230.dp.toPx()), 42.dp.toPx()),
                        construirRosaVientos(Offset(w * 0.16f, 2760.dp.toPx()), 46.dp.toPx())
                    )

                    val anillosTopograficos = listOf(
                        Triple(Offset(w * 0.15f, 480.dp.toPx()), 68.dp.toPx(), 42.dp.toPx()),
                        Triple(Offset(w * 0.85f, 1180.dp.toPx()), 76.dp.toPx(), 48.dp.toPx()),
                        Triple(Offset(w * 0.50f, 1980.dp.toPx()), 84.dp.toPx(), 54.dp.toPx()),
                        Triple(Offset(w * 0.84f, 2560.dp.toPx()), 66.dp.toPx(), 40.dp.toPx())
                    )

                    val trazoSombraCamino = 11.dp.toPx()
                    val trazoBordeCamino = 9.dp.toPx()
                    val trazoRellenoCamino = 5.5.dp.toPx()
                    val trazoPunteado = 1.4.dp.toPx()
                    val efectoPunteado = PathEffect.dashPathEffect(floatArrayOf(4.5.dp.toPx(), 5.dp.toPx()))
                    val efectoTopografico = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx()))
                    val strokeFino = Stroke(width = 1.dp.toPx())
                    val strokeTopo = Stroke(width = 1.1.dp.toPx(), pathEffect = efectoTopografico)
                    val insetMarco1 = 4.dp.toPx()
                    val insetMarco2 = 8.dp.toPx()
                    val cornerMarco = CornerRadius(14.dp.toPx(), 14.dp.toPx())

                    val colorTintaCartografia = if (esNocturno) {
                        colores.acentoOro.copy(alpha = if (esAltoContraste) 0.04f else 0.11f)
                    } else {
                        Color(0xFF6B5335).copy(alpha = if (esAltoContraste) 0.04f else 0.11f)
                    }
                    val colorCuadricula = colorTintaCartografia.copy(alpha = colorTintaCartografia.alpha * 0.55f)
                    val colorSombra = Color.Black.copy(alpha = if (esNocturno) 0.25f else 0.10f)
                    val colorBordeDivisor = colores.borde
                    val colorAtajoExterior = colorAzul.copy(alpha = 0.88f)
                    val colorCaminoExterior = colorBordeCamino.copy(alpha = 0.72f)
                    val colorAtajoInterior = colores.acentoOroSuave
                    val colorGuionAtajo = colores.acentoOro

                    onDrawBehind {
                        // 1. Regiones base
                        zonas.forEach { zona ->
                            drawRect(
                                color = zona.colorFondo,
                                topLeft = Offset(0f, zona.yIni),
                                size = Size(w, zona.alto)
                            )
                        }

                        // 2. Transición suave entre regiones
                        transiciones.forEach { (yTop, altoBlend, brush) ->
                            drawRect(
                                brush = brush,
                                topLeft = Offset(0f, yTop),
                                size = Size(w, altoBlend)
                            )
                        }

                        // 3. Decoración cartográfica sutil (cuadrícula, anillos y rosa de los vientos)
                        if (!esAltoContraste) {
                            lineasHorizontales.forEach { y ->
                                drawLine(colorCuadricula, Offset(insetMarco2, y), Offset(w - insetMarco2, y), strokeWidth = 1f)
                            }
                            lineasVerticales.forEach { x ->
                                drawLine(colorCuadricula, Offset(x, insetMarco2), Offset(x, h - insetMarco2), strokeWidth = 1f)
                            }

                            anillosTopograficos.forEach { (centro, r1, r2) ->
                                drawCircle(colorTintaCartografia, radius = r1, center = centro, style = strokeTopo)
                                drawCircle(colorTintaCartografia, radius = r2, center = centro, style = strokeFino)
                            }

                            rosasVientos.forEach { rosa ->
                                drawCircle(colorTintaCartografia, radius = rosa.radioExterior, center = rosa.centro, style = strokeFino)
                                drawCircle(colorTintaCartografia, radius = rosa.radioInterior, center = rosa.centro, style = strokeTopo)
                                drawPath(rosa.estrellaSecundaria, color = colorTintaCartografia, style = strokeFino)
                                drawPath(rosa.estrellaPrincipal, color = colorTintaCartografia.copy(alpha = colorTintaCartografia.alpha * 1.15f))
                            }
                        }

                        // 4. Doble marco cartográfico interior
                        drawRoundRect(
                            color = colorTintaCartografia,
                            topLeft = Offset(insetMarco1, insetMarco1),
                            size = Size(w - insetMarco1 * 2f, h - insetMarco1 * 2f),
                            cornerRadius = cornerMarco,
                            style = strokeFino
                        )
                        drawRoundRect(
                            color = colorCuadricula,
                            topLeft = Offset(insetMarco2, insetMarco2),
                            size = Size(w - insetMarco2 * 2f, h - insetMarco2 * 2f),
                            cornerRadius = cornerMarco,
                            style = strokeTopo
                        )

                        // 5. Caminos y atajos con sombra y textura
                        segmentos.forEach { seg ->
                            val offsetSombra = Offset(0f, 2.dp.toPx())
                            drawLine(
                                color = colorSombra,
                                start = seg.inicio + offsetSombra,
                                end = seg.fin + offsetSombra,
                                strokeWidth = trazoSombraCamino,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = if (seg.esAtajoLlave) colorAtajoExterior else colorCaminoExterior,
                                start = seg.inicio,
                                end = seg.fin,
                                strokeWidth = trazoBordeCamino,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = if (seg.esAtajoLlave) colorAtajoInterior else colorPiedra,
                                start = seg.inicio,
                                end = seg.fin,
                                strokeWidth = trazoRellenoCamino,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = if (seg.esAtajoLlave) colorGuionAtajo else colorBordeDivisor,
                                start = seg.inicio,
                                end = seg.fin,
                                strokeWidth = trazoPunteado,
                                cap = StrokeCap.Round,
                                pathEffect = efectoPunteado
                            )
                        }
                    }
                }
        )

        // Encabezados de región sin la palabra "Bioma"
        geometriaRegiones.forEach { geo ->
            val nombreJefe = loreTexto(jefeActual.nombre, jefeActual.nombreEn)
            val subtituloPersonalizado = if (geo.bioma == BiomaTablero.CIUDADELA_JEFE) {
                loreTexto(
                    "$nombreJefe • Nivel requerido: ${jefeActual.nivelRequerido}",
                    "$nombreJefe • Required level: ${jefeActual.nivelRequerido}"
                )
            } else {
                loreTexto(geo.bioma.subtitulo, geo.bioma.subtituloEn)
            }

            EncabezadoRegionCartografico(
                geometria = geo,
                subtitulo = subtituloPersonalizado,
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = geo.yHeader)
                    .padding(horizontal = 14.dp)
                    .height(ALTO_HEADER_REGION)
                    .zIndex(2f)
            )
        }

        // Casillas diferenciadas por color, fondo teñido e ícono propio
        casillas.forEach { casilla ->
            val esActual = casilla.id == casillaActualId
            val esCiudadela = casilla.tipo == TipoCasilla.CIUDADELA_JEFE
            val anchoLoseta = if (esCiudadela) 94.dp else 72.dp
            val altoLoseta = if (esCiudadela) 76.dp else 64.dp

            val posX = ((anchoTotal * casilla.x) - (anchoLoseta / 2f))
                .coerceIn(8.dp, (anchoTotal - anchoLoseta - 8.dp).coerceAtLeast(8.dp))
            val posY = (calcularCentroYCasillaDp(casilla) - (altoLoseta / 2f))
                .coerceIn(8.dp, (ALTURA_TOTAL_TABLERO - altoLoseta - 8.dp).coerceAtLeast(8.dp))

            if (esActual) {
                Box(
                    modifier = Modifier
                        .offset(x = posX - 5.dp, y = posY - 5.dp)
                        .size(anchoLoseta + 10.dp, altoLoseta + 10.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(colores.acentoOro.copy(alpha = 0.25f))
                        .border(1.8.dp, colores.acentoOro.copy(alpha = 0.82f), RoundedCornerShape(18.dp))
                        .zIndex(3.5f)
                )
            }

            LosetaJuegoMesa(
                casilla = casilla,
                esActual = esActual,
                etiquetaPersonalizada = if (esCiudadela) {
                    loreTexto("JEFE NV.${jefeActual.nivelRequerido}", "BOSS LV.${jefeActual.nivelRequerido}")
                } else null,
                ancho = anchoLoseta,
                alto = altoLoseta,
                onClick = { onTocarCasilla(casilla) },
                modifier = Modifier
                    .offset(x = posX, y = posY)
                    .zIndex(if (esActual) 4f else 3f)
            )
        }

        val casillaFicha = MapaMedievalLore.obtenerCasilla(casillaActualId)
        val altoLosetaFicha = if (casillaFicha.tipo == TipoCasilla.CIUDADELA_JEFE) 76.dp else 64.dp
        val anchoFicha = 38.dp
        val altoFicha = 42.dp
        val fichaX = ((anchoTotal * casillaFicha.x) - (anchoFicha / 2f))
            .coerceIn(6.dp, (anchoTotal - anchoFicha - 6.dp).coerceAtLeast(6.dp))
        val fichaY = (calcularCentroYCasillaDp(casillaFicha) - (altoLosetaFicha / 2f) - 34.dp)
            .coerceAtLeast(4.dp)

        FichaJugadorTablero(
            escala = reboteFicha.value,
            modifier = Modifier
                .offset(x = fichaX, y = fichaY)
                .size(width = anchoFicha, height = altoFicha)
                .zIndex(5f)
        )
    }
}

@Composable
private fun EncabezadoRegionCartografico(
    geometria: GeometriaRegion,
    subtitulo: String,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    val colorAcento = colorAcentoRegion(geometria.bioma)
    val tituloRegion = loreTexto(geometria.bioma.titulo, geometria.bioma.tituloEn)

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(colores.bordeDestacadoDp.dp, colorAcento),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = geometria.resBanner),
                contentDescription = tituloRegion,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.06f),
                                Color.Black.copy(alpha = 0.28f),
                                LoreTintaNoche.copy(alpha = 0.90f)
                            )
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = LoreTintaNoche.copy(alpha = 0.78f),
                    border = BorderStroke(1.5.dp, colorAcento)
                ) {
                    Icon(
                        imageVector = geometria.iconoRegion,
                        contentDescription = null,
                        tint = colorAcento,
                        modifier = Modifier.padding(7.dp).size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tituloRegion,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitulo,
                        style = MaterialTheme.typography.labelSmall,
                        color = LoreAmbarClaro,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun LosetaJuegoMesa(
    casilla: CasillaTablero,
    esActual: Boolean,
    etiquetaPersonalizada: String?,
    ancho: Dp,
    alto: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    val esNocturno = colores.esModoNocturno
    val estilo = estiloTipoCasilla(casilla.tipo)
    val formaLoseta = RoundedCornerShape(14.dp)

    val colorBaseVolumen = if (esActual) colores.acentoOro else estilo.acento
    val colorFondoCara = if (esActual) colores.primarioHero else estilo.fondoCara
    val colorBorde = if (esActual) colores.acentoOro else estilo.acento
    val colorIcono = if (esActual) colores.acentoOro else estilo.acento
    val colorTexto = if (esActual) colores.sobrePrimarioHero else colores.textoPrincipal

    Box(
        modifier = modifier
            .size(ancho, alto)
            .clip(formaLoseta)
            .background(colorBaseVolumen)
            .clickable { onClick() }
            .padding(bottom = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(formaLoseta)
                .background(colorFondoCara)
                .border(
                    width = if (esActual) 2.2.dp else 1.5.dp,
                    color = colorBorde,
                    shape = formaLoseta
                )
        ) {
            // Número de casilla
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (esActual) colores.acentoOro else estilo.acento)
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(
                    text = "${casilla.id + 1}",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = when {
                        esActual -> colores.sobreAcentoOro
                        esNocturno -> colores.fondo
                        else -> Color.White
                    }
                )
            }

            if (casilla.requiereLlave) {
                Icon(
                    imageVector = LoreIcons.Llave,
                    contentDescription = loreTexto("Requiere llave", "Requires key"),
                    tint = colores.acentoOro,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(13.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 13.dp, bottom = 3.dp, start = 4.dp, end = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = estilo.icono,
                    contentDescription = casilla.nombre,
                    tint = colorIcono,
                    modifier = Modifier.size(if (casilla.tipo == TipoCasilla.CIUDADELA_JEFE) 25.dp else 21.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = etiquetaPersonalizada ?: etiquetaCortaCasilla(casilla.tipo),
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colorTexto,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun FichaJugadorTablero(escala: Float, modifier: Modifier = Modifier) {
    val colores = LocalLoreColors.current
    Column(
        modifier = modifier.scale(escala),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(colores.primarioHero)
                .border(2.5.dp, colores.acentoOro, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = LoreIcons.Perfil,
                contentDescription = loreTexto("Tu ficha", "Your pawn"),
                tint = colores.sobrePrimarioHero,
                modifier = Modifier.size(20.dp)
            )
        }
        Box(
            modifier = Modifier
                .offset(y = (-2).dp)
                .size(12.dp, 7.dp)
                .clip(RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
                .background(colores.acentoOro)
                .border(1.dp, colores.primarioHero, RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
        )
    }
}

@Composable
private fun PanelEstadoTableroCompacto(
    uiState: TableroUiState,
    reducirAnimaciones: Boolean,
    onUsarPocion: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val colorAzul = if (colores.esModoNocturno) ColorAzulZafiroNoche else ColorAzulZafiro
    val estado = uiState.estado
    val casilla = uiState.casillaActual

    val progresoAnimado by animateFloatAsState(
        targetValue = uiState.progresoCampana,
        animationSpec = if (reducirAnimaciones) snap() else tween(450, easing = FastOutSlowInEasing),
        label = "progresoCampanaTablero"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = colores.superficie),
        border = BorderStroke(bordeSutil, colores.borde)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Cabecera compacta: casilla actual + tope diario / último tiro
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "#${casilla.id + 1}/${MapaMedievalLore.casillas.size} · ${casilla.nombre}",
                    style = MaterialTheme.typography.titleSmall.conNumerosTabulares(),
                    color = colores.textoPrincipal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                val resumenTiro = when {
                    uiState.ultimoDadoLanzado != null && uiState.dadoFueReducidoPorPantano -> loreTexto(
                        "Tiro ${uiState.dadoTiroOriginal ?: uiState.ultimoDadoLanzado}→${uiState.ultimoDadoLanzado}",
                        "Roll ${uiState.dadoTiroOriginal ?: uiState.ultimoDadoLanzado}→${uiState.ultimoDadoLanzado}"
                    )
                    uiState.ultimoDadoLanzado != null -> loreTexto(
                        "Tiro ${uiState.ultimoDadoLanzado} · ${uiState.dadosGanadosHoyActualizados}/${MapaMedievalLore.TOPE_DADOS_DIARIOS}",
                        "Roll ${uiState.ultimoDadoLanzado} · ${uiState.dadosGanadosHoyActualizados}/${MapaMedievalLore.TOPE_DADOS_DIARIOS}"
                    )
                    else -> loreTexto(
                        "Hoy ${uiState.dadosGanadosHoyActualizados}/${MapaMedievalLore.TOPE_DADOS_DIARIOS}",
                        "Today ${uiState.dadosGanadosHoyActualizados}/${MapaMedievalLore.TOPE_DADOS_DIARIOS}"
                    )
                }
                Text(
                    text = resumenTiro,
                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                    color = colores.textoSecundario,
                    maxLines = 1
                )
            }

            // Mini barra de progreso hacia la Ciudadela
            BarraProgresoLore(
                progreso = progresoAnimado,
                alto = 4.dp,
                colorIndicador = colores.acentoOro,
                colorRiel = colores.borde.copy(alpha = 0.55f)
            )

            // Barra de inventario superior unificada en 1 sola fila
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChipRecursoLinea(
                    icono = LoreIcons.Moneda,
                    cantidad = "${uiState.monedasCompartidas}",
                    descripcion = loreTexto("Monedas", "Coins"),
                    color = colores.acentoOro,
                    destacado = true,
                    modifier = Modifier.weight(1.25f)
                )
                ChipRecursoLinea(
                    icono = LoreIcons.Dados,
                    cantidad = "${estado.dadosDisponibles}",
                    descripcion = loreTexto("Dados", "Dice"),
                    color = colores.primario,
                    modifier = Modifier.weight(1f)
                )
                ChipRecursoLinea(
                    icono = LoreIcons.Xp,
                    cantidad = "${estado.dadosCargados}",
                    descripcion = loreTexto("Dados cargados", "Loaded dice"),
                    color = colores.acentoOro,
                    modifier = Modifier.weight(1f)
                )
                ChipRecursoLinea(
                    icono = LoreIcons.Gremio,
                    cantidad = "${estado.escudos}",
                    descripcion = loreTexto("Escudos", "Shields"),
                    color = colorAzul,
                    modifier = Modifier.weight(1f)
                )
                ChipRecursoLinea(
                    icono = LoreIcons.Pocion,
                    cantidad = "${estado.pociones}",
                    descripcion = loreTexto("Pociones", "Potions"),
                    color = colores.exito,
                    modifier = Modifier.weight(1f)
                )
                ChipRecursoLinea(
                    icono = LoreIcons.Llave,
                    cantidad = "${uiState.llavesCompartidas}",
                    descripcion = loreTexto("Llaves", "Keys"),
                    color = colores.textoPrincipal,
                    modifier = Modifier.weight(1f)
                )
            }

            if (estado.ralentizado) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = colores.errorSuave,
                    border = BorderStroke(bordeDestacado, colores.error)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = loreTexto("Ralentizado: próximo dado a la mitad", "Slowed: next die roll is halved"),
                            style = MaterialTheme.typography.labelSmall,
                            color = colores.error,
                            modifier = Modifier.weight(1f)
                        )
                        if (estado.pociones > 0) {
                            TextButton(
                                onClick = onUsarPocion,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text(loreTexto("Usar Poción", "Use Potion"), style = MaterialTheme.typography.labelSmall, color = colores.exito)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChipRecursoLinea(
    icono: ImageVector,
    cantidad: String,
    descripcion: String,
    color: Color,
    destacado: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(9.dp),
        color = if (destacado) colores.acentoOroSuave else colores.superficieSutil,
        border = BorderStroke(
            width = if (destacado) 1.dp else colores.bordeSutilDp.dp,
            color = if (destacado) colores.acentoOro else colores.borde
        )
    ) {
        Row(
            modifier = Modifier.padding(vertical = 5.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icono, descripcion, tint = color, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = cantidad,
                style = MaterialTheme.typography.labelMedium.conNumerosTabulares(),
                fontWeight = FontWeight.Bold,
                color = colores.textoPrincipal,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun DialogoLeyendaTablero(onCerrar: () -> Unit) {
    val colores = LocalLoreColors.current
    AlertDialog(
        onDismissRequest = onCerrar,
        containerColor = colores.superficieElevada,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(LoreIcons.Tablero, null, tint = colores.acentoOro)
                Text(
                    text = loreTexto("Leyenda del Tablero", "Board Legend"),
                    style = MaterialTheme.typography.titleLarge,
                    color = colores.textoPrincipal
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TipoCasilla.entries.forEach { tipo ->
                    val estilo = estiloTipoCasilla(tipo)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = estilo.fondoCara,
                            border = BorderStroke(1.2.dp, estilo.acento)
                        ) {
                            Icon(
                                imageVector = estilo.icono,
                                contentDescription = null,
                                tint = estilo.acento,
                                modifier = Modifier.padding(6.dp).size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = loreTexto(tipo.titulo, tipo.tituloEn),
                                style = MaterialTheme.typography.labelLarge,
                                color = colores.textoPrincipal
                            )
                            Text(
                                text = loreTexto(tipo.descripcion, tipo.descripcionEn),
                                style = MaterialTheme.typography.labelSmall,
                                color = colores.textoSecundario
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onCerrar) {
                Text(loreTexto("Entendido", "Got it"), style = MaterialTheme.typography.labelLarge, color = colores.primario)
            }
        }
    )
}

@Composable
private fun DialogoAnimacionDado(
    valorMostrado: Int,
    pasosFinales: Int,
    confirmado: Boolean,
    esDadoCargado: Boolean,
    fueReducidoPorPantano: Boolean,
    esAtaqueJefe: Boolean,
    reducirAnimaciones: Boolean
) {
    val colores = LocalLoreColors.current
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val feedback = LocalLoreFeedback.current
    val rotacion = remember { Animatable(0f) }
    val escala = remember { Animatable(if (reducirAnimaciones) 1f else 0.88f) }

    LaunchedEffect(confirmado) {
        if (!confirmado) {
            feedback.feedbackEvento(EfectoSonidoLore.DADO_LANZAR, PatronHapticoLore.LIGERO)
        } else {
            when {
                esAtaqueJefe -> feedback.feedbackEvento(EfectoSonidoLore.GOLPE_JEFE, PatronHapticoLore.IMPACTO)
                fueReducidoPorPantano -> feedback.feedbackEvento(EfectoSonidoLore.DERROTA, PatronHapticoLore.ERROR, 0.75f)
                else -> feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.IMPACTO, 0.8f)
            }
        }
    }

    LaunchedEffect(valorMostrado, confirmado, reducirAnimaciones) {
        if (reducirAnimaciones) {
            rotacion.snapTo(0f)
            escala.snapTo(1f)
        } else if (!confirmado) {
            rotacion.animateTo(if (valorMostrado % 2 == 0) 16f else -16f, tween(42))
            escala.snapTo(0.95f)
        } else {
            rotacion.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
            escala.animateTo(1.14f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
            escala.animateTo(1f, tween(120))
        }
    }

    val colorMarco = if (esDadoCargado) colores.acentoOro else colores.primario
    val colorFondoDado = if (esDadoCargado) colores.acentoOroSuave else colores.superficieSutil
    val colorPuntos = if (esDadoCargado) colores.textoPrincipal else colores.primario

    Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficieElevada),
            border = BorderStroke(bordeDestacado, if (confirmado) colores.acentoOro else colorMarco),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (esDadoCargado) colores.acentoOroSuave else colores.primarioSuave,
                    border = BorderStroke(1.dp, colorMarco)
                ) {
                    Text(
                        text = when {
                            esAtaqueJefe && esDadoCargado -> loreTexto("ASALTO CON DADO CARGADO", "LOADED DIE ASSAULT")
                            esAtaqueJefe -> loreTexto("ASALTO AL JEFE", "BOSS ASSAULT")
                            esDadoCargado -> loreTexto("DADO CARGADO (4 - 6)", "LOADED DIE (4 - 6)")
                            else -> loreTexto("DADO DE AVENTURA", "ADVENTURE DIE")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (esDadoCargado) colores.textoPrincipal else colores.primario,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .scale(escala.value)
                        .rotate(rotacion.value),
                    contentAlignment = Alignment.Center
                ) {
                    DadoMedievalCanvas(
                        valor = valorMostrado,
                        colorFondo = colorFondoDado,
                        colorBorde = if (confirmado) colores.acentoOro else colorMarco,
                        colorPuntos = colorPuntos,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (!confirmado) {
                    Text(
                        text = loreTexto("Lanzando dado...", "Rolling die..."),
                        style = MaterialTheme.typography.titleLarge,
                        color = colores.textoPrincipal,
                        textAlign = TextAlign.Center
                    )
                } else {
                    Text(
                        text = loreTexto("¡Salió un $valorMostrado!", "You rolled a $valorMostrado!"),
                        style = MaterialTheme.typography.headlineMedium.conNumerosTabulares(),
                        color = if (esDadoCargado) colores.acentoOro else colores.primario,
                        textAlign = TextAlign.Center
                    )
                    val textoPasos = lorePlural(pasosFinales, "casilla", "casillas", "tile", "tiles")
                    val subtituloResultado = when {
                        esAtaqueJefe -> loreTexto("Resolviendo choque contra el Jefe...", "Resolving clash against the Boss...")
                        fueReducidoPorPantano -> loreTexto("Ralentizado: avanzas $textoPasos", "Slowed: moving $textoPasos")
                        else -> loreTexto("Avanzas $textoPasos", "Moving $textoPasos")
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (fueReducidoPorPantano) colores.errorSuave else colores.acentoOroSuave,
                        border = BorderStroke(1.dp, if (fueReducidoPorPantano) colores.error else colores.acentoOro)
                    ) {
                        Text(
                            text = subtituloResultado,
                            style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                            color = if (fueReducidoPorPantano) colores.error else colores.textoPrincipal,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DadoMedievalCanvas(
    valor: Int,
    colorFondo: Color,
    colorBorde: Color,
    colorPuntos: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val margen = size.minDimension * 0.06f
        val lado = size.minDimension - (margen * 2f)
        val radioEsquina = lado * 0.18f

        drawRoundRect(
            color = colorFondo,
            topLeft = Offset(margen, margen),
            size = Size(lado, lado),
            cornerRadius = CornerRadius(radioEsquina, radioEsquina)
        )
        drawRoundRect(
            color = colorBorde,
            topLeft = Offset(margen, margen),
            size = Size(lado, lado),
            cornerRadius = CornerRadius(radioEsquina, radioEsquina),
            style = Stroke(width = 2.6.dp.toPx())
        )

        val izq = margen + lado * 0.27f
        val centro = margen + lado * 0.50f
        val der = margen + lado * 0.73f
        val arr = margen + lado * 0.27f
        val med = margen + lado * 0.50f
        val aba = margen + lado * 0.73f
        val radioPunto = lado * 0.092f

        val posiciones = when (valor.coerceIn(1, 6)) {
            1 -> listOf(Offset(centro, med))
            2 -> listOf(Offset(izq, arr), Offset(der, aba))
            3 -> listOf(Offset(izq, arr), Offset(centro, med), Offset(der, aba))
            4 -> listOf(Offset(izq, arr), Offset(der, arr), Offset(izq, aba), Offset(der, aba))
            5 -> listOf(Offset(izq, arr), Offset(der, arr), Offset(centro, med), Offset(izq, aba), Offset(der, aba))
            else -> listOf(Offset(izq, arr), Offset(der, arr), Offset(izq, med), Offset(der, med), Offset(izq, aba), Offset(der, aba))
        }
        posiciones.forEach { drawCircle(colorPuntos, radioPunto, it) }
    }
}

@Composable
private fun BarraControlesTablero(
    uiState: TableroUiState,
    onLanzarDadoNormal: () -> Unit,
    onLanzarDadoCargado: () -> Unit,
    onAbrirEnfoque: () -> Unit,
    onAbrirTaberna: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val estado = uiState.estado
    val enTaberna = uiState.casillaActual.tipo == TipoCasilla.TABERNA_MERCADER
    val bloqueado = uiState.eventoActivo !is EventoTablero.Ninguno ||
            uiState.enfoqueActivo ||
            uiState.animacionDadoActiva ||
            uiState.moviendoFicha

    Surface(color = colores.superficie, shadowElevation = 6.dp) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = bordeSutil, color = colores.borde)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val esPeligroCiudadela = uiState.estaEnCiudadela && uiState.esDerrotaAutomaticaPorNivel
                    val puedeLanzar = !bloqueado && estado.dadosDisponibles > 0
                    Button(
                        onClick = onLanzarDadoNormal,
                        enabled = puedeLanzar,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (esPeligroCiudadela) colores.error else colores.primarioHero,
                            contentColor = if (esPeligroCiudadela) Color.White else colores.sobrePrimarioHero,
                            disabledContainerColor = colores.superficieSutil,
                            disabledContentColor = colores.textoSecundario.copy(alpha = 0.6f)
                        ),
                        border = BorderStroke(
                            if (puedeLanzar) bordeDestacado else bordeSutil,
                            if (puedeLanzar) colores.acentoOro else colores.borde
                        ),
                        modifier = Modifier
                            .weight(1.6f)
                            .height(46.dp)
                    ) {
                        Icon(LoreIcons.Dados, null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                uiState.animacionDadoActiva -> loreTexto("Lanzando...", "Rolling...")
                                uiState.moviendoFicha -> loreTexto("Avanzando...", "Moving...")
                                uiState.estaEnCiudadela -> loreTexto("Atacar (${estado.dadosDisponibles})", "Attack (${estado.dadosDisponibles})")
                                else -> loreTexto("Lanzar (${estado.dadosDisponibles})", "Roll (${estado.dadosDisponibles})")
                            },
                            style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = onAbrirEnfoque,
                        enabled = !uiState.enfoqueActivo && !uiState.animacionDadoActiva && !uiState.moviendoFicha,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = colores.superficieSutil,
                            contentColor = colores.textoPrincipal
                        ),
                        border = BorderStroke(bordeSutil, colores.borde),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(0.85f)
                            .height(46.dp)
                    ) {
                        Icon(LoreIcons.Temporizador, null, tint = colores.primario, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = loreTexto("Enfoque", "Focus"),
                            style = MaterialTheme.typography.labelMedium,
                            color = colores.textoPrincipal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (estado.dadosCargados > 0 || enTaberna) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (estado.dadosCargados > 0) {
                            OutlinedButton(
                                onClick = onLanzarDadoCargado,
                                enabled = !bloqueado,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(bordeDestacado, colores.acentoOro),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(LoreIcons.Xp, null, tint = colores.acentoOro, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = loreTexto("Dado Cargado (${estado.dadosCargados})", "Loaded Die (${estado.dadosCargados})"),
                                    style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                                    color = colores.textoPrincipal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (enTaberna) {
                            OutlinedButton(
                                onClick = onAbrirTaberna,
                                enabled = !bloqueado,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(bordeDestacado, colores.primario),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(LoreIcons.Taberna, null, tint = colores.primario, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = loreTexto("Abrir Taberna", "Open Tavern"),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colores.primario,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaEnfoqueActivo(
    titulo: String,
    segundosRestantes: Int,
    segundosTotales: Int,
    onSolicitarCancelar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val tiempoFormateado = String.format(Locale.US, "%02d:%02d", segundosRestantes / 60, segundosRestantes % 60)
    val progreso = if (segundosTotales > 0) (segundosTotales - segundosRestantes).toFloat() / segundosTotales.toFloat() else 0f

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = colores.primarioHero),
        border = BorderStroke(colores.bordeDestacadoDp.dp, colores.acentoOro)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = loreTexto("SESIÓN DE ENFOQUE ACTIVA", "ACTIVE FOCUS SESSION"),
                        style = MaterialTheme.typography.labelSmall,
                        color = colores.acentoOro
                    )
                    Text(
                        text = titulo,
                        style = MaterialTheme.typography.titleSmall,
                        color = colores.sobrePrimarioHero,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = tiempoFormateado,
                    style = MaterialTheme.typography.headlineSmall.conNumerosTabulares(),
                    color = colores.acentoOro
                )
            }
            BarraProgresoLore(
                progreso = progreso,
                alto = 8.dp,
                colorIndicador = colores.acentoOro,
                colorRiel = colores.sobrePrimarioHero.copy(alpha = 0.24f)
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(
                    onClick = onSolicitarCancelar,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = loreTexto("Abandonar bloque", "Abandon block"),
                        style = MaterialTheme.typography.labelLarge,
                        color = colores.acentoOro
                    )
                }
            }
        }
    }
}

@Composable
private fun TarjetaJefeCiudadela(
    jefe: JefeCiudadela,
    vidaActual: Int,
    nivelJugador: Int,
    esDerrotaAutomatica: Boolean,
    esCombateDificil: Boolean
) {
    val colores = LocalLoreColors.current
    val vidaSegura = vidaActual.coerceIn(0, jefe.vidaMaxima)
    val progresoVida = if (jefe.vidaMaxima > 0) vidaSegura.toFloat() / jefe.vidaMaxima.toFloat() else 0f
    val nombreJefe = loreTexto(jefe.nombre, jefe.nombreEn)
    val tituloJefe = loreTexto(jefe.titulo, jefe.tituloEn)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = colores.errorSuave),
        border = BorderStroke(colores.bordeDestacadoDp.dp, colores.error)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(LoreIcons.Racha, null, tint = colores.error)
                    Column {
                        Text(
                            text = loreTexto("$nombreJefe (Nv. ${jefe.nivelRequerido})", "$nombreJefe (Lv. ${jefe.nivelRequerido})"),
                            style = MaterialTheme.typography.titleSmall.conNumerosTabulares(),
                            color = colores.error
                        )
                        Text(tituloJefe, style = MaterialTheme.typography.labelSmall, color = colores.textoPrincipal)
                    }
                }
                Text(
                    text = "$vidaSegura / ${jefe.vidaMaxima} HP",
                    style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                    color = colores.textoPrincipal
                )
            }
            BarraProgresoLore(
                progreso = progresoVida,
                alto = 10.dp,
                colorIndicador = colores.error,
                colorRiel = colores.borde.copy(alpha = 0.65f)
            )
            val (textoEstadoNivel, colorEstadoNivel) = when {
                esDerrotaAutomatica -> loreTexto(
                    "Peligro (Nv. $nivelJugador vs. Nv. ${jefe.nivelRequerido}): completa misiones antes de atacar.",
                    "Danger (Lv. $nivelJugador vs. Lv. ${jefe.nivelRequerido}): complete quests before attacking."
                ) to colores.error
                esCombateDificil -> loreTexto(
                    "Combate difícil (Nv. $nivelJugador vs. Nv. ${jefe.nivelRequerido}): resiste 40% del daño.",
                    "Hard battle (Lv. $nivelJugador vs. Lv. ${jefe.nivelRequerido}): resists 40% damage."
                ) to colores.acentoOro
                else -> loreTexto(
                    "Nivel listo (Nv. $nivelJugador vs. Nv. ${jefe.nivelRequerido}): lanza Dados para atacar.",
                    "Level ready (Lv. $nivelJugador vs. Lv. ${jefe.nivelRequerido}): roll Dice to attack."
                ) to colores.exito
            }
            Text(
                text = textoEstadoNivel,
                style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                color = colorEstadoNivel
            )
        }
    }
}

@Composable
private fun DialogoBifurcacion(evento: EventoTablero.ElegirBifurcacion, llavesDisponibles: Int, onElegirRuta: (Int) -> Unit) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val colorAzul = if (colores.esModoNocturno) ColorAzulZafiroNoche else ColorAzulZafiro
    val pasosTexto = lorePlural(evento.pasosRestantes, "paso", "pasos", "step", "steps")

    Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficieElevada),
            border = BorderStroke(bordeDestacado, colores.primario)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(LoreIcons.Bifurcacion, null, tint = colores.primario)
                    Text(loreTexto("Elige tu Ruta", "Choose Your Path"), style = MaterialTheme.typography.titleLarge, color = colores.textoPrincipal)
                }
                Text(
                    text = textoConNegrita(
                        loreTexto("Te quedan **$pasosTexto**. Elige un sendero:", "You have **$pasosTexto** left. Choose a path:"),
                        colores.textoPrincipal
                    ),
                    style = MaterialTheme.typography.bodySmall.conNumerosTabulares(),
                    color = colores.textoSecundario
                )
                evento.opcionesIds.forEach { destinoId ->
                    val destino = MapaMedievalLore.obtenerCasilla(destinoId)
                    val estiloDestino = estiloTipoCasilla(destino.tipo)
                    val bloqueadaPorLlave = destino.requiereLlave && llavesDisponibles <= 0
                    val formaOpcion = RoundedCornerShape(14.dp)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(formaOpcion)
                            .clickable(enabled = !bloqueadaPorLlave) { onElegirRuta(destinoId) },
                        shape = formaOpcion,
                        color = if (bloqueadaPorLlave) colores.borde.copy(alpha = 0.35f) else colores.superficieSutil,
                        border = BorderStroke(
                            if (bloqueadaPorLlave) bordeSutil else bordeDestacado,
                            when {
                                bloqueadaPorLlave -> colores.borde
                                destino.requiereLlave -> colorAzul
                                else -> estiloDestino.acento
                            }
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(estiloDestino.icono, null, tint = estiloDestino.acento, modifier = Modifier.size(20.dp))
                                Text(destino.nombre, style = MaterialTheme.typography.titleSmall, color = colores.textoPrincipal)
                            }
                            Text(
                                text = loreTexto(destino.tipo.descripcion, destino.tipo.descripcionEn),
                                style = MaterialTheme.typography.bodySmall,
                                color = colores.textoSecundario
                            )
                            if (destino.requiereLlave) {
                                Text(
                                    text = if (bloqueadaPorLlave) {
                                        loreTexto("Bloqueada: necesitas 1 Llave (tienes 0)", "Locked: requires 1 Key (you have 0)")
                                    } else {
                                        loreTexto("Atajo disponible: consume 1 Llave (tienes $llavesDisponibles)", "Shortcut available: uses 1 Key (you have $llavesDisponibles)")
                                    },
                                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                    color = if (bloqueadaPorLlave) colores.error else colorAzul
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DialogoTaberna(
    nombreTaberna: String,
    monedasActuales: Int,
    escudos: Int,
    pociones: Int,
    dadosCargados: Int,
    onComprar: (ItemTaberna) -> Unit,
    onCerrar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp

    Dialog(onDismissRequest = onCerrar) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficieElevada),
            border = BorderStroke(bordeDestacado, colores.acentoOro)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(LoreIcons.Taberna, null, tint = colores.primario)
                        Text(nombreTaberna, style = MaterialTheme.typography.titleMedium, color = colores.textoPrincipal)
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colores.acentoOroSuave,
                        border = BorderStroke(1.dp, colores.acentoOro)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(LoreIcons.Moneda, null, tint = colores.acentoOro, modifier = Modifier.size(14.dp))
                            Text(
                                text = "$monedasActuales",
                                style = MaterialTheme.typography.labelMedium.conNumerosTabulares(),
                                color = colores.textoPrincipal
                            )
                        }
                    }
                }

                Text(
                    text = loreTexto(
                        "Objetos tácticos para el tablero (usa tus monedas del Santuario).",
                        "Tactical board items (uses your Sanctuary coins)."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = colores.textoSecundario
                )

                ItemTaberna.entries.forEach { item ->
                    val cantidadActual = when (item) {
                        ItemTaberna.ESCUDO -> escudos
                        ItemTaberna.POCION -> pociones
                        ItemTaberna.DADO_CARGADO -> dadosCargados
                    }
                    val puedeComprar = monedasActuales >= item.costoMonedas
                    val nombreItem = loreTexto(item.nombre, item.nombreEn)
                    val descripcionItem = loreTexto(item.descripcion, item.descripcionEn)

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = colores.superficieSutil,
                        border = BorderStroke(bordeSutil, colores.borde)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = loreTexto("$nombreItem (Tienes: $cantidadActual)", "$nombreItem (Owned: $cantidadActual)"),
                                    style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                                    color = colores.textoPrincipal
                                )
                                Text(descripcionItem, style = MaterialTheme.typography.labelSmall, color = colores.textoSecundario)
                            }
                            Button(
                                onClick = { onComprar(item) },
                                enabled = puedeComprar,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colores.primarioHero,
                                    contentColor = colores.sobrePrimarioHero,
                                    disabledContainerColor = colores.superficie,
                                    disabledContentColor = colores.textoSecundario.copy(alpha = 0.6f)
                                ),
                                border = if (puedeComprar) BorderStroke(1.dp, colores.acentoOro) else BorderStroke(bordeSutil, colores.borde),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = LoreIcons.Moneda,
                                    contentDescription = null,
                                    tint = if (puedeComprar) colores.acentoOro else colores.textoSecundario.copy(alpha = 0.5f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${item.costoMonedas}",
                                    style = MaterialTheme.typography.labelLarge.conNumerosTabulares()
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onCerrar,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(bordeSutil, colores.borde),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(loreTexto("Salir de la Taberna", "Leave Tavern"), style = MaterialTheme.typography.labelLarge, color = colores.textoPrincipal)
                }
            }
        }
    }
}

@Composable
private fun DialogoEncuentroJefe(evento: EventoTablero.EncuentroJefe, onCerrar: () -> Unit) {
    val colores = LocalLoreColors.current
    val diferencia = (evento.jefe.nivelRequerido - evento.nivelJugador).coerceAtLeast(0)
    val esPeligro = diferencia >= CatalogoJefesCiudadela.MARGEN_DERROTA_AUTOMATICA
    val nombreJefe = loreTexto(evento.jefe.nombre, evento.jefe.nombreEn)

    AlertDialog(
        onDismissRequest = onCerrar,
        containerColor = colores.superficieElevada,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(LoreIcons.Racha, null, tint = colores.error)
                Text(
                    text = loreTexto("$nombreJefe • Nv. ${evento.jefe.nivelRequerido}", "$nombreJefe • Lv. ${evento.jefe.nivelRequerido}"),
                    style = MaterialTheme.typography.titleLarge.conNumerosTabulares(),
                    color = colores.error
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                evento.ultimoGolpeDetalle?.let { golpe ->
                    Surface(shape = RoundedCornerShape(10.dp), color = colores.acentoOroSuave, border = BorderStroke(1.dp, colores.acentoOro)) {
                        Text(golpe, style = MaterialTheme.typography.labelMedium, color = colores.textoPrincipal, modifier = Modifier.padding(10.dp))
                    }
                }
                Text(
                    text = textoConNegrita(
                        texto = if (esPeligro) {
                            loreTexto(
                                "Vida: **${evento.vidaActual}/${evento.jefe.vidaMaxima} HP**.\n\nEstás en **Nivel ${evento.nivelJugador}** frente a **Nivel ${evento.jefe.nivelRequerido}**. Completa misiones de tus ramos antes de atacar.",
                                "HP: **${evento.vidaActual}/${evento.jefe.vidaMaxima} HP**.\n\nYou are **Level ${evento.nivelJugador}** vs. **Level ${evento.jefe.nivelRequerido}**. Complete quests before attacking."
                            )
                        } else {
                            loreTexto(
                                "Vida: **${evento.vidaActual}/${evento.jefe.vidaMaxima} HP** (Campaña #${evento.jefe.campanaNumero}).\n\nTu nivel es **${evento.nivelJugador}**. Lanza Dados para agotar su vida.",
                                "HP: **${evento.vidaActual}/${evento.jefe.vidaMaxima} HP** (Campaign #${evento.jefe.campanaNumero}).\n\nYour level is **${evento.nivelJugador}**. Roll Dice to defeat it."
                            )
                        },
                        colorDestacado = colores.textoPrincipal
                    ),
                    style = MaterialTheme.typography.bodyMedium.conNumerosTabulares(),
                    color = colores.textoSecundario
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onCerrar,
                colors = ButtonDefaults.buttonColors(containerColor = colores.error, contentColor = Color.White)
            ) {
                Text(if (esPeligro) loreTexto("Entendido", "Understood") else loreTexto("Preparar Asalto", "Prepare Assault"), style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}

@Composable
private fun DialogoDerrotaPorNivel(evento: EventoTablero.DerrotaPorNivel, onCerrar: () -> Unit) {
    val colores = LocalLoreColors.current
    val nombreJefe = loreTexto(evento.jefe.nombre, evento.jefe.nombreEn)

    AlertDialog(
        onDismissRequest = onCerrar,
        containerColor = colores.superficieElevada,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(LoreIcons.Advertencia, null, tint = colores.error)
                Text(loreTexto("Superado por Nivel", "Outleveled"), style = MaterialTheme.typography.titleLarge, color = colores.error)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = textoConNegrita(
                        loreTexto(
                            "**$nombreJefe** (Nv. **${evento.jefe.nivelRequerido}**) superó tu **Nivel ${evento.nivelJugador}**.",
                            "**$nombreJefe** (Lv. **${evento.jefe.nivelRequerido}**) overpowered your **Level ${evento.nivelJugador}**."
                        ),
                        colores.textoPrincipal
                    ),
                    style = MaterialTheme.typography.bodyMedium.conNumerosTabulares(),
                    color = colores.textoSecundario
                )
                Surface(shape = RoundedCornerShape(10.dp), color = colores.primarioSuave, border = BorderStroke(1.dp, colores.primario.copy(alpha = 0.5f))) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(LoreIcons.Asignatura, null, tint = colores.primario)
                        Text(
                            text = textoConNegrita(
                                loreTexto(
                                    "Retrocedes a **${evento.casillaRetiradaNombre}** (**-${evento.monedasPerdidas} monedas**). Tu XP y entregas siguen intactas.",
                                    "Fall back to **${evento.casillaRetiradaNombre}** (**-${evento.monedasPerdidas} coins**). Your XP and assignments remain safe."
                                ),
                                colores.textoPrincipal
                            ),
                            style = MaterialTheme.typography.bodySmall.conNumerosTabulares(),
                            color = colores.textoSecundario
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onCerrar,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colores.primarioHero,
                    contentColor = colores.sobrePrimarioHero
                )
            ) {
                Text(loreTexto("Volver a Prepararme", "Return & Prepare"), style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}

@Composable
private fun DialogoSelectorBloqueEnfoque(
    dadosGanadosHoy: Int,
    estaEnCiudadela: Boolean,
    mostrarBloqueExpres: Boolean,
    onSeleccionarBloque: (String, Int, Int, Int, Boolean, Int) -> Unit,
    onCerrar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val colorAzul = if (colores.esModoNocturno) ColorAzulZafiroNoche else ColorAzulZafiro

    val tituloEstandar = loreTexto("Bloque Estándar (25 min)", "Standard Block (25 min)")
    val tituloProfundo = loreTexto("Bloque Profundo (50 min)", "Deep Block (50 min)")
    val tituloExpres = loreTexto("Bloque Exprés (10 seg · Debug)", "Express Block (10 sec · Debug)")

    Dialog(onDismissRequest = onCerrar) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficieElevada),
            border = BorderStroke(bordeDestacado, colores.acentoOro)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(LoreIcons.Temporizador, null, tint = colores.primario)
                    Text(
                        text = if (estaEnCiudadela) loreTexto("Estudio Libre en Ciudadela", "Free Study in Citadel")
                        else loreTexto("Estudio Libre (Opcional)", "Free Study (Optional)"),
                        style = MaterialTheme.typography.titleMedium,
                        color = colores.textoPrincipal
                    )
                }
                Text(
                    text = textoConNegrita(
                        loreTexto(
                            "Hoy llevas **$dadosGanadosHoy / ${MapaMedievalLore.TOPE_DADOS_DIARIOS}** dados diarios.",
                            "Today you have earned **$dadosGanadosHoy / ${MapaMedievalLore.TOPE_DADOS_DIARIOS}** daily dice."
                        ),
                        colores.textoPrincipal
                    ),
                    style = MaterialTheme.typography.bodySmall.conNumerosTabulares(),
                    color = colores.textoSecundario
                )

                OpcionBloqueEnfoque(
                    titulo = tituloEstandar,
                    detalle = loreTexto("+1 Dado • +25 monedas • 35 daño al Jefe", "+1 Die • +25 coins • 35 Boss damage"),
                    colorBorde = colores.primario
                ) {
                    onSeleccionarBloque(tituloEstandar, 25 * 60, 1, 25, false, 35)
                }
                OpcionBloqueEnfoque(
                    titulo = tituloProfundo,
                    detalle = loreTexto("+2 Dados • +60 monedas • +1 Escudo • 75 daño", "+2 Dice • +60 coins • +1 Shield • 75 damage"),
                    colorBorde = colores.acentoOro
                ) {
                    onSeleccionarBloque(tituloProfundo, 50 * 60, 2, 60, true, 75)
                }
                if (mostrarBloqueExpres) {
                    OpcionBloqueEnfoque(
                        titulo = tituloExpres,
                        detalle = loreTexto("Solo modo prueba: +1 Dado • +15 monedas • 30 daño", "Debug only: +1 Die • +15 coins • 30 damage"),
                        colorBorde = colorAzul
                    ) {
                        onSeleccionarBloque(tituloExpres, 10, 1, 15, false, 30)
                    }
                }

                OutlinedButton(
                    onClick = onCerrar,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(bordeSutil, colores.borde),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(loreTexto("Cancelar", "Cancel"), style = MaterialTheme.typography.labelLarge, color = colores.textoPrincipal)
                }
            }
        }
    }
}

@Composable
private fun OpcionBloqueEnfoque(titulo: String, detalle: String, colorBorde: Color, onClick: () -> Unit) {
    val colores = LocalLoreColors.current
    val forma = RoundedCornerShape(12.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(forma)
            .clickable { onClick() },
        shape = forma,
        color = colores.superficieSutil,
        border = BorderStroke(colores.bordeSutilDp.dp, colorBorde)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleSmall.conNumerosTabulares(), color = colores.textoPrincipal)
            Text(detalle, style = MaterialTheme.typography.labelSmall.conNumerosTabulares(), color = colores.textoSecundario)
        }
    }
}

@Composable
private fun etiquetaCortaCasilla(tipo: TipoCasilla): String = when (tipo) {
    TipoCasilla.CAMINO_REAL -> loreTexto("Camino", "Road")
    TipoCasilla.COFRE_GREMIO -> loreTexto("Cofre", "Chest")
    TipoCasilla.PUERTA_SELLADA -> loreTexto("Puerta", "Gate")
    TipoCasilla.TRAMPA_FOSO -> loreTexto("Trampa", "Trap")
    TipoCasilla.PANTANO_MALDICION -> loreTexto("Pantano", "Swamp")
    TipoCasilla.EMBOSCADA_BANDIDOS -> loreTexto("Bandidos", "Bandits")
    TipoCasilla.TABERNA_MERCADER -> loreTexto("Taberna", "Tavern")
    TipoCasilla.CASILLA_DUELO -> loreTexto("Duelo", "Duel")
    TipoCasilla.CIUDADELA_JEFE -> loreTexto("JEFE", "BOSS")
}