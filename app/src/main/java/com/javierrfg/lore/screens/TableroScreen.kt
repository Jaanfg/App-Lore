package com.javierrfg.lore.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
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
import com.javierrfg.lore.R
import com.javierrfg.lore.audio.EfectoSonidoLore
import com.javierrfg.lore.audio.LocalLoreFeedback
import com.javierrfg.lore.audio.PatronHapticoLore
import com.javierrfg.lore.components.DueloDadosDialog
import com.javierrfg.lore.model.BiomaTablero
import com.javierrfg.lore.model.CasillaTablero
import com.javierrfg.lore.model.CatalogoJefesCiudadela
import com.javierrfg.lore.model.EventoTablero
import com.javierrfg.lore.model.ItemTaberna
import com.javierrfg.lore.model.JefeCiudadela
import com.javierrfg.lore.model.MapaMedievalLore
import com.javierrfg.lore.model.TipoCasilla
import com.javierrfg.lore.ui.theme.*
import com.javierrfg.lore.viewmodel.TableroUiState
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

private val ColorAzulZafiro = Color(0xFF2D6DA3)
private val ColorAzulZafiroNoche = Color(0xFF63A4E0)

private val ColorPiedraCamino = Color(0xFFEDE2CE)
private val ColorBordeCamino = Color(0xFF5A4B3A)
private val ColorPiedraCaminoNoche = Color(0xFF2E344D)
private val ColorBordeCaminoNoche = Color(0xFF545E85)

private val ColorZonaAldea = Color(0xFFF6F1E5)
private val ColorZonaBosque = Color(0xFFEAF2EC)
private val ColorZonaPantano = Color(0xFFEEEAF4)
private val ColorZonaCiudadela = Color(0xFFF5EAE8)

private val ColorZonaAldeaNoche = Color(0xFF1D2132)
private val ColorZonaBosqueNoche = Color(0xFF19242A)
private val ColorZonaPantanoNoche = Color(0xFF221E33)
private val ColorZonaCiudadelaNoche = Color(0xFF2A1D26)

private val ALTO_HEADER_BIOMA = 116.dp
private val ALTURA_TOTAL_TABLERO = 3030.dp

private data class GeometriaBioma(
    val bioma: BiomaTablero,
    val numeroZona: Int,
    val resBanner: Int,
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

private val geometriaBiomas = listOf(
    GeometriaBioma(BiomaTablero.ALDEA_INICIO, 1, R.drawable.bioma_aldea_inicio, ColorZonaAldea, ColorZonaAldeaNoche, 0.dp, 786.dp, 12.dp, 174.dp, 744.dp, 0.035f, 0.252f),
    GeometriaBioma(BiomaTablero.BOSQUE_SUSURROS, 2, R.drawable.bioma_bosque_susurros, ColorZonaBosque, ColorZonaBosqueNoche, 786.dp, 1506.dp, 796.dp, 964.dp, 1464.dp, 0.292f, 0.506f),
    GeometriaBioma(BiomaTablero.PANTANO_MALDITO, 3, R.drawable.bioma_pantano_maldito, ColorZonaPantano, ColorZonaPantanoNoche, 1506.dp, 2326.dp, 1516.dp, 1684.dp, 2284.dp, 0.542f, 0.782f),
    GeometriaBioma(BiomaTablero.CIUDADELA_JEFE, 4, R.drawable.bioma_ciudadela_jefe, ColorZonaCiudadela, ColorZonaCiudadelaNoche, 2326.dp, ALTURA_TOTAL_TABLERO, 2336.dp, 2504.dp, 2944.dp, 0.815f, 0.972f)
)

private fun calcularCentroYCasillaDp(casilla: CasillaTablero): Dp {
    val geo = geometriaBiomas.first { it.bioma == casilla.bioma }
    val rangoRaw = (geo.rawYMax - geo.rawYMin).coerceAtLeast(0.001f)
    val t = ((casilla.y - geo.rawYMin) / rangoRaw).coerceIn(0f, 1f)
    return geo.yInicioCasillas + (geo.yFinCasillas - geo.yInicioCasillas) * t
}

@Composable
private fun colorAcentoBioma(bioma: BiomaTablero): Color {
    val colores = LocalLoreColors.current
    return when (bioma) {
        BiomaTablero.ALDEA_INICIO, BiomaTablero.BOSQUE_SUSURROS -> colores.exito
        BiomaTablero.PANTANO_MALDITO -> colores.primario
        BiomaTablero.CIUDADELA_JEFE -> colores.error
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
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val estado = uiState.estado
    val casillaActual = uiState.casillaActual
    val jefeActual = uiState.jefeActual
    val scrollMapa = rememberScrollState()
    val densidad = LocalDensity.current

    var casillaInspeccionada by remember { mutableStateOf<CasillaTablero?>(null) }
    var mostrarSelectorEnfoque by remember { mutableStateOf(false) }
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
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PanelEstadoTablero(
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
                    border = BorderStroke(bordeSutil, colores.borde),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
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
                                MapaGrafoInteractivo(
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
        val colorCasilla = colorTipoCasilla(casilla.tipo)
        val biomaTitulo = loreTexto(casilla.bioma.titulo, casilla.bioma.tituloEn)
        val tipoTitulo = loreTexto(casilla.tipo.titulo, casilla.tipo.tituloEn)
        val tipoDescripcion = loreTexto(casilla.tipo.descripcion, casilla.tipo.descripcionEn)
        val nombreJefe = loreTexto(jefeActual.nombre, jefeActual.nombreEn)

        AlertDialog(
            onDismissRequest = { casillaInspeccionada = null },
            containerColor = colores.superficieElevada,
            title = {
                Column {
                    Text(
                        text = loreTexto(
                            "Casilla #${casilla.id + 1} • $biomaTitulo",
                            "Tile #${casilla.id + 1} • $biomaTitulo"
                        ),
                        style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                        color = colores.primario
                    )
                    Text(casilla.nombre, style = MaterialTheme.typography.titleLarge, color = colores.textoPrincipal)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(shape = RoundedCornerShape(8.dp), color = colorCasilla.copy(alpha = 0.16f)) {
                        Text(
                            text = tipoTitulo,
                            style = MaterialTheme.typography.labelMedium,
                            color = colorCasilla,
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

private data class ZonaBiomaCache(
    val numeroZona: Int,
    val colorFondo: Color,
    val yIni: Float,
    val alto: Float
)

@Composable
private fun MapaGrafoInteractivo(
    casillaActualId: Int,
    jefeActual: JefeCiudadela,
    reducirAnimaciones: Boolean,
    onTocarCasilla: (CasillaTablero) -> Unit
) {
    val colores = LocalLoreColors.current
    val esNocturno = colores.esModoNocturno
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

        // Fondo de biomas y caminos cacheados con medidas escalables en dp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = size.width
                    val zonas = geometriaBiomas.map { geo ->
                        val yIni = geo.yInicioZona.toPx()
                        val yFin = geo.yFinZona.toPx()
                        ZonaBiomaCache(
                            numeroZona = geo.numeroZona,
                            colorFondo = if (esNocturno) geo.colorSuperficieNoche else geo.colorSuperficieClaro,
                            yIni = yIni,
                            alto = yFin - yIni
                        )
                    }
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

                    val trazoSeparador = 1.2.dp.toPx()
                    val trazoBordeCamino = 8.dp.toPx()
                    val trazoRellenoCamino = 5.dp.toPx()
                    val trazoPunteado = 1.3.dp.toPx()
                    val efectoPunteado = PathEffect.dashPathEffect(floatArrayOf(4.5.dp.toPx(), 5.dp.toPx()))
                    val colorBordeDivisor = colores.borde
                    val colorAtajoExterior = colorAzul.copy(alpha = 0.85f)
                    val colorCaminoExterior = colorBordeCamino.copy(alpha = 0.65f)
                    val colorAtajoInterior = colores.acentoOroSuave
                    val colorGuionAtajo = colores.acentoOro

                    onDrawBehind {
                        zonas.forEach { zona ->
                            drawRect(
                                color = zona.colorFondo,
                                topLeft = Offset(0f, zona.yIni),
                                size = Size(w, zona.alto)
                            )
                            if (zona.numeroZona > 1) {
                                drawLine(
                                    color = colorBordeDivisor,
                                    start = Offset(0f, zona.yIni),
                                    end = Offset(w, zona.yIni),
                                    strokeWidth = trazoSeparador
                                )
                            }
                        }

                        segmentos.forEach { seg ->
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

        geometriaBiomas.forEach { geo ->
            val nombreJefe = loreTexto(jefeActual.nombre, jefeActual.nombreEn)
            val subtituloPersonalizado = if (geo.bioma == BiomaTablero.CIUDADELA_JEFE) {
                loreTexto(
                    "$nombreJefe • Nivel requerido: ${jefeActual.nivelRequerido}",
                    "$nombreJefe • Required level: ${jefeActual.nivelRequerido}"
                )
            } else {
                loreTexto(geo.bioma.subtitulo, geo.bioma.subtituloEn)
            }

            EncabezadoBiomaMaterial(
                geometria = geo,
                subtitulo = subtituloPersonalizado,
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = geo.yHeader)
                    .padding(horizontal = 12.dp)
                    .height(ALTO_HEADER_BIOMA)
                    .zIndex(2f)
            )
        }

        casillas.forEach { casilla ->
            val esActual = casilla.id == casillaActualId
            val esCiudadela = casilla.tipo == TipoCasilla.CIUDADELA_JEFE
            val anchoLoseta = if (esCiudadela) 92.dp else 70.dp
            val altoLoseta = if (esCiudadela) 76.dp else 64.dp

            val posX = ((anchoTotal * casilla.x) - (anchoLoseta / 2f))
                .coerceIn(6.dp, (anchoTotal - anchoLoseta - 6.dp).coerceAtLeast(6.dp))
            val posY = (calcularCentroYCasillaDp(casilla) - (altoLoseta / 2f))
                .coerceIn(6.dp, (ALTURA_TOTAL_TABLERO - altoLoseta - 6.dp).coerceAtLeast(6.dp))

            if (esActual) {
                Box(
                    modifier = Modifier
                        .offset(x = posX - 5.dp, y = posY - 5.dp)
                        .size(anchoLoseta + 10.dp, altoLoseta + 10.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(colores.acentoOro.copy(alpha = 0.24f))
                        .border(1.5.dp, colores.acentoOro.copy(alpha = 0.72f), RoundedCornerShape(18.dp))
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
            .coerceIn(4.dp, (anchoTotal - anchoFicha - 4.dp).coerceAtLeast(4.dp))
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
private fun EncabezadoBiomaMaterial(geometria: GeometriaBioma, subtitulo: String, modifier: Modifier = Modifier) {
    val colores = LocalLoreColors.current
    val colorAcento = colorAcentoBioma(geometria.bioma)
    val tituloBioma = loreTexto(geometria.bioma.titulo, geometria.bioma.tituloEn)

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(colores.bordeDestacadoDp.dp, colorAcento),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = geometria.resBanner),
                contentDescription = tituloBioma,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.08f),
                                Color.Black.copy(alpha = 0.25f),
                                LoreTintaNoche.copy(alpha = 0.88f)
                            )
                        )
                    )
            )
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                shape = RoundedCornerShape(8.dp),
                color = colores.superficie.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, colorAcento)
            ) {
                Text(
                    text = loreTexto("BIOMA ${geometria.numeroZona}", "BIOME ${geometria.numeroZona}"),
                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                    color = colorAcento,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = tituloBioma,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitulo,
                    style = MaterialTheme.typography.labelSmall,
                    color = StudyAmberSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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
    val colorTipo = colorTipoCasilla(casilla.tipo)
    val formaLoseta = RoundedCornerShape(14.dp)

    val colorBaseVolumen = if (esActual) colores.acentoOro else colorTipo
    val colorFondoCara = when {
        esActual -> colores.primarioHero
        casilla.tipo == TipoCasilla.COFRE_GREMIO -> if (esNocturno) colores.acentoOroSuave else Color(0xFFFFF8E6)
        casilla.tipo == TipoCasilla.CIUDADELA_JEFE -> if (esNocturno) colores.errorSuave else Color(0xFFFFF0EE)
        casilla.tipo == TipoCasilla.TABERNA_MERCADER -> if (esNocturno) Color(0xFF1E2D40) else Color(0xFFEFF6FC)
        else -> colores.superficie
    }
    val colorBorde = if (esActual) colores.acentoOro else colorTipo
    val colorIcono = if (esActual) colores.acentoOro else colorTipo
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
                    width = if (esActual) 2.2.dp else colores.bordeSutilDp.dp + 0.4.dp,
                    color = colorBorde,
                    shape = formaLoseta
                )
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (esActual) colores.acentoOro else colorTipo)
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
                    imageVector = iconoTipoCasilla(casilla.tipo),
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
private fun PanelEstadoTablero(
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
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = loreTexto(
                            "Casilla ${casilla.id + 1} / ${MapaMedievalLore.casillas.size} • ${casilla.nombre}",
                            "Tile ${casilla.id + 1} / ${MapaMedievalLore.casillas.size} • ${casilla.nombre}"
                        ),
                        style = MaterialTheme.typography.titleSmall.conNumerosTabulares(),
                        color = colores.textoPrincipal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val detalleDado = when {
                        uiState.ultimoDadoLanzado == null -> loreTexto(
                            "Dados hoy: ${uiState.dadosGanadosHoyActualizados}/${MapaMedievalLore.TOPE_DADOS_DIARIOS}",
                            "Dice today: ${uiState.dadosGanadosHoyActualizados}/${MapaMedievalLore.TOPE_DADOS_DIARIOS}"
                        )
                        uiState.dadoFueReducidoPorPantano -> loreTexto(
                            "Último tiro: ${uiState.dadoTiroOriginal ?: uiState.ultimoDadoLanzado} → ${uiState.ultimoDadoLanzado} (Pantano)",
                            "Last roll: ${uiState.dadoTiroOriginal ?: uiState.ultimoDadoLanzado} → ${uiState.ultimoDadoLanzado} (Swamp)"
                        )
                        else -> loreTexto(
                            "Último tiro: ${uiState.ultimoDadoLanzado} • Hoy: ${uiState.dadosGanadosHoyActualizados}/${MapaMedievalLore.TOPE_DADOS_DIARIOS}",
                            "Last roll: ${uiState.ultimoDadoLanzado} • Today: ${uiState.dadosGanadosHoyActualizados}/${MapaMedievalLore.TOPE_DADOS_DIARIOS}"
                        )
                    }
                    Text(
                        text = detalleDado,
                        style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                        color = colores.textoSecundario,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colores.acentoOroSuave,
                    border = BorderStroke(1.dp, colores.acentoOro)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(LoreIcons.Moneda, null, tint = colores.acentoOro, modifier = Modifier.size(16.dp))
                        Text(
                            text = "${uiState.monedasCompartidas}",
                            style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                            color = colores.textoPrincipal
                        )
                    }
                }
            }

            // Mini barra de progreso de la campaña hacia la Ciudadela
            BarraProgresoLore(
                progreso = progresoAnimado,
                alto = 4.dp,
                colorIndicador = colores.acentoOro,
                colorRiel = colores.borde.copy(alpha = 0.55f)
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ChipRecurso(LoreIcons.Dados, "${estado.dadosDisponibles}", loreTexto("Dados", "Dice"), colores.primario, Modifier.weight(1f))
                ChipRecurso(LoreIcons.Xp, "${estado.dadosCargados}", loreTexto("Cargado", "Loaded"), colores.acentoOro, Modifier.weight(1f))
                ChipRecurso(LoreIcons.Gremio, "${estado.escudos}", loreTexto("Escudo", "Shield"), colorAzul, Modifier.weight(1f))
                ChipRecurso(LoreIcons.Pocion, "${estado.pociones}", loreTexto("Poción", "Potion"), colores.exito, Modifier.weight(1f))
                ChipRecurso(LoreIcons.Llave, "${uiState.llavesCompartidas}", loreTexto("Llaves", "Keys"), colores.textoPrincipal, Modifier.weight(1f))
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
                            .padding(horizontal = 10.dp, vertical = 6.dp),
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
                            TextButton(onClick = onUsarPocion, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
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
private fun ChipRecurso(icono: ImageVector, cantidad: String, etiqueta: String, color: Color, modifier: Modifier = Modifier) {
    val colores = LocalLoreColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = colores.superficieSutil,
        border = BorderStroke(colores.bordeSutilDp.dp, colores.borde)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 5.dp, horizontal = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Icon(icono, etiqueta, tint = color, modifier = Modifier.size(14.dp))
                Text(
                    text = cantidad,
                    style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                    color = colores.textoPrincipal
                )
            }
            Text(
                text = etiqueta,
                fontSize = 10.sp,
                color = colores.textoSecundario,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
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

    Surface(color = colores.superficie, shadowElevation = 8.dp) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = bordeSutil, color = colores.borde)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            .height(48.dp)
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
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(0.85f)
                            .height(48.dp)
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
                                else -> colores.primario
                            }
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(iconoTipoCasilla(destino.tipo), null, tint = colorTipoCasilla(destino.tipo), modifier = Modifier.size(20.dp))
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
    onSeleccionarBloque: (String, Int, Int, Int, Boolean, Int) -> Unit,
    onCerrar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val colorAzul = if (colores.esModoNocturno) ColorAzulZafiroNoche else ColorAzulZafiro

    val tituloEstandar = loreTexto("Bloque Estándar (25 min)", "Standard Block (25 min)")
    val tituloProfundo = loreTexto("Bloque Profundo (50 min)", "Deep Block (50 min)")
    val tituloExpres = loreTexto("Bloque Exprés (10 seg · Prueba)", "Express Block (10 sec · Test)")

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
                OpcionBloqueEnfoque(
                    titulo = tituloExpres,
                    detalle = loreTexto("Sesión corta de prueba: +1 Dado • +15 monedas • 30 daño", "Short test session: +1 Die • +15 coins • 30 damage"),
                    colorBorde = colorAzul
                ) {
                    onSeleccionarBloque(tituloExpres, 10, 1, 15, false, 30)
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

@Composable
private fun colorTipoCasilla(tipo: TipoCasilla): Color {
    val colores = LocalLoreColors.current
    val colorAzul = if (colores.esModoNocturno) ColorAzulZafiroNoche else ColorAzulZafiro
    return when (tipo) {
        TipoCasilla.CAMINO_REAL -> colores.exito
        TipoCasilla.COFRE_GREMIO -> colores.acentoOro
        TipoCasilla.PUERTA_SELLADA -> colorAzul
        TipoCasilla.TRAMPA_FOSO -> colores.error
        TipoCasilla.PANTANO_MALDICION -> colores.primario
        TipoCasilla.EMBOSCADA_BANDIDOS -> colores.error
        TipoCasilla.TABERNA_MERCADER -> colorAzul
        TipoCasilla.CASILLA_DUELO -> colores.primario
        TipoCasilla.CIUDADELA_JEFE -> colores.error
    }
}

private fun iconoTipoCasilla(tipo: TipoCasilla): ImageVector = when (tipo) {
    TipoCasilla.CAMINO_REAL -> LoreIcons.Explorar
    TipoCasilla.COFRE_GREMIO -> LoreIcons.Cofre
    TipoCasilla.PUERTA_SELLADA -> LoreIcons.Bloqueado
    TipoCasilla.TRAMPA_FOSO -> LoreIcons.Advertencia
    TipoCasilla.PANTANO_MALDICION -> LoreIcons.Pantano
    TipoCasilla.EMBOSCADA_BANDIDOS -> LoreIcons.Xp
    TipoCasilla.TABERNA_MERCADER -> LoreIcons.Taberna
    TipoCasilla.CASILLA_DUELO -> LoreIcons.Estrella
    TipoCasilla.CIUDADELA_JEFE -> LoreIcons.Meta
}