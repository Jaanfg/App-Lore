package com.javierrfg.lore.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.ForkRight
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import java.util.Locale

private val ColorVerdeBosque = Color(0xFF2E7D5B)
private val ColorRojoLacre = Color(0xFFB83B3B)
private val ColorAzulZafiro = Color(0xFF2D6DA3)
private val ColorPiedraCamino = Color(0xFFEDE2CE)
private val ColorBordeCamino = Color(0xFF5A4B3A)

private val ColorZonaAldea = Color(0xFFF6F1E5)
private val ColorZonaBosque = Color(0xFFEAF2EC)
private val ColorZonaPantano = Color(0xFFEEEAF4)
private val ColorZonaCiudadela = Color(0xFFF5EAE8)

private val ALTO_HEADER_BIOMA = 116.dp
private val ALTURA_TOTAL_TABLERO = 3030.dp

private data class GeometriaBioma(
    val bioma: BiomaTablero,
    val numeroZona: Int,
    val resBanner: Int,
    val colorAcento: Color,
    val colorSuperficie: Color,
    val yInicioZona: Dp,
    val yFinZona: Dp,
    val yHeader: Dp,
    val yInicioCasillas: Dp,
    val yFinCasillas: Dp,
    val rawYMin: Float,
    val rawYMax: Float
)

private val geometriaBiomas = listOf(
    GeometriaBioma(
        bioma = BiomaTablero.ALDEA_INICIO,
        numeroZona = 1,
        resBanner = R.drawable.bioma_aldea_inicio,
        colorAcento = ColorVerdeBosque,
        colorSuperficie = ColorZonaAldea,
        yInicioZona = 0.dp,
        yFinZona = 786.dp,
        yHeader = 12.dp,
        yInicioCasillas = 174.dp,
        yFinCasillas = 744.dp,
        rawYMin = 0.035f,
        rawYMax = 0.252f
    ),
    GeometriaBioma(
        bioma = BiomaTablero.BOSQUE_SUSURROS,
        numeroZona = 2,
        resBanner = R.drawable.bioma_bosque_susurros,
        colorAcento = ColorVerdeBosque,
        colorSuperficie = ColorZonaBosque,
        yInicioZona = 786.dp,
        yFinZona = 1506.dp,
        yHeader = 796.dp,
        yInicioCasillas = 964.dp,
        yFinCasillas = 1464.dp,
        rawYMin = 0.292f,
        rawYMax = 0.506f
    ),
    GeometriaBioma(
        bioma = BiomaTablero.PANTANO_MALDITO,
        numeroZona = 3,
        resBanner = R.drawable.bioma_pantano_maldito,
        colorAcento = LorePurpuraReal,
        colorSuperficie = ColorZonaPantano,
        yInicioZona = 1506.dp,
        yFinZona = 2326.dp,
        yHeader = 1516.dp,
        yInicioCasillas = 1684.dp,
        yFinCasillas = 2284.dp,
        rawYMin = 0.542f,
        rawYMax = 0.782f
    ),
    GeometriaBioma(
        bioma = BiomaTablero.CIUDADELA_JEFE,
        numeroZona = 4,
        resBanner = R.drawable.bioma_ciudadela_jefe,
        colorAcento = ColorRojoLacre,
        colorSuperficie = ColorZonaCiudadela,
        yInicioZona = 2326.dp,
        yFinZona = ALTURA_TOTAL_TABLERO,
        yHeader = 2336.dp,
        yInicioCasillas = 2504.dp,
        yFinCasillas = 2944.dp,
        rawYMin = 0.815f,
        rawYMax = 0.972f
    )
)

private fun calcularCentroYCasillaDp(casilla: CasillaTablero): Dp {
    val geo = geometriaBiomas.first { it.bioma == casilla.bioma }
    val rangoRaw = (geo.rawYMax - geo.rawYMin).coerceAtLeast(0.001f)
    val t = ((casilla.y - geo.rawYMin) / rangoRaw).coerceIn(0f, 1f)
    return geo.yInicioCasillas + (geo.yFinCasillas - geo.yInicioCasillas) * t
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
    val estado = uiState.estado
    val casillaActual = uiState.casillaActual
    val jefeActual = uiState.jefeActual
    val scrollMapa = rememberScrollState()
    val densidad = LocalDensity.current

    var casillaInspeccionada by remember { mutableStateOf<CasillaTablero?>(null) }
    var mostrarSelectorEnfoque by remember { mutableStateOf(false) }

    LaunchedEffect(estado.casillaActualId) {
        val centroCasillaPx = with(densidad) { calcularCentroYCasillaDp(casillaActual).toPx() }
        val objetivoPx = (centroCasillaPx - 360f).toInt().coerceAtLeast(0)
        scrollMapa.animateScrollTo(objetivoPx)
    }

    FondoPergaminoLore {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = LoreMarfil,
                            titleContentColor = LoreTintaNoche
                        ),
                        navigationIcon = {
                            IconButton(onClick = onVolver) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Volver",
                                    tint = LorePurpuraReal
                                )
                            }
                        },
                        title = {
                            Column {
                                Text(
                                    text = "Tablero Medieval",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = LoreTintaNoche
                                )
                                Text(
                                    text = "Tú: Nv. ${uiState.nivelJugador} • Jefe: Nv. ${jefeActual.nivelRequerido} (${jefeActual.nombre})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (uiState.esDerrotaAutomaticaPorNivel) ColorRojoLacre else LoreAceroPizarra,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        actions = {
                            IconButton(onClick = onReintentarSync) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Sincronizar tablero",
                                    tint = LorePurpuraReal
                                )
                            }
                        }
                    )
                    HorizontalDivider(thickness = 1.5.dp, color = LoreBordePiedra)
                }
            },
            bottomBar = {
                BarraControlesTablero(
                    uiState = uiState,
                    onLanzarDadoNormal = { onLanzarDado(false) },
                    onLanzarDadoCargado = { onLanzarDado(true) },
                    onAbrirEnfoque = { mostrarSelectorEnfoque = true },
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
                    onUsarPocion = onUsarPocion
                )

                if (uiState.mensajeBanner != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = StudyAmberSoft,
                        border = BorderStroke(1.2.dp, LoreOroMedieval)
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
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = LoreTintaNoche,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onLimpiarBanner,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Cerrar aviso",
                                    tint = LoreTintaNoche,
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
                        color = StatusErrorSoft,
                        border = BorderStroke(1.dp, StatusError.copy(alpha = 0.45f))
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
                                color = StatusError,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onReintentarSync) {
                                Text("Reintentar", color = StatusError, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (uiState.enfoqueActivo) {
                    TarjetaEnfoqueActivo(
                        titulo = uiState.tituloBloqueActivo,
                        segundosRestantes = uiState.segundosRestantesEnfoque,
                        segundosTotales = uiState.segundosTotalesEnfoque,
                        onCancelar = onCancelarEnfoque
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
                    colors = CardDefaults.cardColors(containerColor = LoreMarfil),
                    border = BorderStroke(2.dp, LoreBordePiedra),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    if (uiState.cargando) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(color = LorePurpuraReal)
                                Text(
                                    text = "Cargando mapa de campaña...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = LoreTintaNoche
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(scrollMapa)
                        ) {
                            MapaGrafoInteractivo(
                                casillaActualId = estado.casillaActualId,
                                jefeActual = jefeActual,
                                onTocarCasilla = { casillaInspeccionada = it }
                            )
                        }
                    }
                }
            }
        }
    }

    if (uiState.animacionDadoActiva) {
        DialogoAnimacionDado(
            valorMostrado = uiState.dadoValorMostrado,
            pasosFinales = uiState.ultimoDadoLanzado ?: uiState.dadoValorMostrado,
            confirmado = uiState.dadoFinalConfirmado,
            esDadoCargado = uiState.dadoEsCargado,
            fueReducidoPorPantano = uiState.dadoFueReducidoPorPantano,
            esAtaqueJefe = uiState.dadoEsAtaqueJefe
        )
    }

    when (val evento = uiState.eventoActivo) {
        EventoTablero.Ninguno -> Unit

        is EventoTablero.ElegirBifurcacion -> {
            DialogoBifurcacion(
                evento = evento,
                llavesDisponibles = estado.llaves,
                onElegirRuta = onSeleccionarBifurcacion
            )
        }

        is EventoTablero.MinijuegoDuelo -> {
            DueloDadosDialog(
                evento = evento,
                onResultado = { ganoJugador ->
                    onResolverMinijuego(
                        ganoJugador,
                        evento.monedasEnJuego,
                        evento.esDueloEspecial
                    )
                }
            )
        }

        is EventoTablero.TabernaAbierta -> {
            DialogoTaberna(
                nombreTaberna = evento.nombreTaberna,
                monedasActuales = estado.monedas,
                escudos = estado.escudos,
                pociones = estado.pociones,
                llaves = estado.llaves,
                dadosCargados = estado.dadosCargados,
                onComprar = onComprarEnTaberna,
                onCerrar = onCerrarEvento
            )
        }

        is EventoTablero.EncuentroJefe -> {
            DialogoEncuentroJefe(
                evento = evento,
                onCerrar = onCerrarEvento
            )
        }

        is EventoTablero.DerrotaPorNivel -> {
            DialogoDerrotaPorNivel(
                evento = evento,
                onCerrar = onCerrarEvento
            )
        }

        is EventoTablero.ResultadoCasilla -> {
            AlertDialog(
                onDismissRequest = onCerrarEvento,
                containerColor = LoreMarfil,
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (evento.esPositivo) Icons.Default.CheckCircle else Icons.Default.Warning,
                            contentDescription = null,
                            tint = if (evento.esPositivo) ColorVerdeBosque else ColorRojoLacre
                        )
                        Text(
                            text = evento.titulo,
                            fontWeight = FontWeight.ExtraBold,
                            color = LoreTintaNoche
                        )
                    }
                },
                text = {
                    Text(
                        text = evento.detalle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = LoreTintaNoche
                    )
                },
                confirmButton = {
                    Button(
                        onClick = onCerrarEvento,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LorePurpuraReal,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Continuar", fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    }

    casillaInspeccionada?.let { casilla ->
        AlertDialog(
            onDismissRequest = { casillaInspeccionada = null },
            containerColor = LoreMarfil,
            title = {
                Column {
                    Text(
                        text = "Casilla #${casilla.id + 1} • ${casilla.bioma.titulo}",
                        style = MaterialTheme.typography.labelSmall,
                        color = LorePurpuraReal,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = casilla.nombre,
                        fontWeight = FontWeight.ExtraBold,
                        color = LoreTintaNoche
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colorTipoCasilla(casilla.tipo).copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = casilla.tipo.titulo,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colorTipoCasilla(casilla.tipo),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = casilla.tipo.descripcion,
                        style = MaterialTheme.typography.bodyMedium,
                        color = LoreTintaNoche
                    )
                    if (casilla.tipo == TipoCasilla.CIUDADELA_JEFE) {
                        Text(
                            text = "Jefe actual: ${jefeActual.nombre} (Nivel requerido: ${jefeActual.nivelRequerido} • Tú eres Nivel ${uiState.nivelJugador}).",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = if (uiState.esDerrotaAutomaticaPorNivel) ColorRojoLacre else LorePurpuraReal
                        )
                    }
                    if (casilla.requiereLlave) {
                        Text(
                            text = "Requisito táctico: consume 1 Llave para habilitar este atajo.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = ColorAzulZafiro
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { casillaInspeccionada = null }) {
                    Text("Entendido", color = LorePurpuraReal, fontWeight = FontWeight.Bold)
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
                onIniciarBloqueEnfoque(titulo, segundos, dados, monedas, escudo, danoJefe)
            },
            onCerrar = { mostrarSelectorEnfoque = false }
        )
    }
}

@Composable
private fun MapaGrafoInteractivo(
    casillaActualId: Int,
    jefeActual: JefeCiudadela,
    onTocarCasilla: (CasillaTablero) -> Unit
) {
    val casillas = MapaMedievalLore.casillas
    val reboteFicha = remember { Animatable(1f) }

    LaunchedEffect(casillaActualId) {
        reboteFicha.snapTo(0.80f)
        reboteFicha.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(ALTURA_TOTAL_TABLERO)
    ) {
        val anchoTotal = maxWidth

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width

            geometriaBiomas.forEach { geo ->
                val yIni = geo.yInicioZona.toPx()
                val yFin = geo.yFinZona.toPx()
                drawRect(
                    color = geo.colorSuperficie,
                    topLeft = Offset(0f, yIni),
                    size = Size(w, yFin - yIni)
                )

                if (geo.numeroZona > 1) {
                    drawLine(
                        color = LoreBordePiedra,
                        start = Offset(0f, yIni),
                        end = Offset(w, yIni),
                        strokeWidth = 3f
                    )
                }
            }

            casillas.forEach { origen ->
                val pInicio = Offset(
                    x = origen.x * w,
                    y = calcularCentroYCasillaDp(origen).toPx()
                )
                origen.siguientes.forEach { destinoId ->
                    val destino = MapaMedievalLore.obtenerCasilla(destinoId)
                    val pFin = Offset(
                        x = destino.x * w,
                        y = calcularCentroYCasillaDp(destino).toPx()
                    )
                    val esAtajoLlave = destino.requiereLlave || origen.requiereLlave

                    drawLine(
                        color = if (esAtajoLlave) ColorAzulZafiro.copy(alpha = 0.85f)
                        else ColorBordeCamino.copy(alpha = 0.58f),
                        start = pInicio,
                        end = pFin,
                        strokeWidth = 22f,
                        cap = StrokeCap.Round
                    )

                    drawLine(
                        color = if (esAtajoLlave) StudyAmberSoft else ColorPiedraCamino,
                        start = pInicio,
                        end = pFin,
                        strokeWidth = 14f,
                        cap = StrokeCap.Round
                    )

                    drawLine(
                        color = if (esAtajoLlave) LoreOroMedieval else LoreBordePiedra,
                        start = pInicio,
                        end = pFin,
                        strokeWidth = 3.5f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 14f))
                    )
                }
            }
        }

        geometriaBiomas.forEach { geo ->
            val subtituloPersonalizado = if (geo.bioma == BiomaTablero.CIUDADELA_JEFE) {
                "${jefeActual.nombre} • Nivel requerido: ${jefeActual.nivelRequerido}"
            } else {
                geo.bioma.subtitulo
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

            val centroX = anchoTotal * casilla.x
            val centroY = calcularCentroYCasillaDp(casilla)

            val posX = (centroX - (anchoLoseta / 2f))
                .coerceIn(6.dp, (anchoTotal - anchoLoseta - 6.dp).coerceAtLeast(6.dp))
            val posY = (centroY - (altoLoseta / 2f))
                .coerceIn(6.dp, (ALTURA_TOTAL_TABLERO - altoLoseta - 6.dp).coerceAtLeast(6.dp))

            LosetaJuegoMesa(
                casilla = casilla,
                esActual = esActual,
                etiquetaPersonalizada = if (esCiudadela) "JEFE NV.${jefeActual.nivelRequerido}" else null,
                ancho = anchoLoseta,
                alto = altoLoseta,
                onClick = { onTocarCasilla(casilla) },
                modifier = Modifier
                    .offset(x = posX, y = posY)
                    .zIndex(if (esActual) 4f else 3f)
            )
        }

        val casillaFicha = MapaMedievalLore.obtenerCasilla(casillaActualId)
        val esCiudadelaFicha = casillaFicha.tipo == TipoCasilla.CIUDADELA_JEFE
        val altoLosetaFicha = if (esCiudadelaFicha) 76.dp else 64.dp
        val anchoFicha = 38.dp
        val altoFicha = 44.dp

        val fichaX = ((anchoTotal * casillaFicha.x) - (anchoFicha / 2f))
            .coerceIn(4.dp, (anchoTotal - anchoFicha - 4.dp).coerceAtLeast(4.dp))
        val fichaY = (calcularCentroYCasillaDp(casillaFicha) - (altoLosetaFicha / 2f) - 22.dp)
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
private fun EncabezadoBiomaMaterial(
    geometria: GeometriaBioma,
    subtitulo: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.8.dp, geometria.colorAcento),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = geometria.resBanner),
                contentDescription = geometria.bioma.titulo,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.08f),
                                Color.Black.copy(alpha = 0.25f),
                                LoreTintaNoche.copy(alpha = 0.86f)
                            )
                        )
                    )
            )

            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                shape = RoundedCornerShape(8.dp),
                color = LoreMarfil.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, geometria.colorAcento)
            ) {
                Text(
                    text = "BIOMA ${geometria.numeroZona}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = geometria.colorAcento,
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
                    text = geometria.bioma.titulo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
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
    val colorTipo = colorTipoCasilla(casilla.tipo)
    val formaLoseta = RoundedCornerShape(14.dp)

    val colorBaseVolumen = if (esActual) LoreOroMedieval else colorTipo
    val colorFondoCara = when {
        esActual -> LorePurpuraReal
        casilla.tipo == TipoCasilla.COFRE_GREMIO -> Color(0xFFFFF8E6)
        casilla.tipo == TipoCasilla.CIUDADELA_JEFE -> Color(0xFFFFF0EE)
        casilla.tipo == TipoCasilla.TABERNA_MERCADER -> Color(0xFFEFF6FC)
        else -> LoreMarfil
    }
    val colorBorde = if (esActual) LoreOroMedieval else colorTipo
    val colorIcono = if (esActual) LoreOroMedieval else colorTipo
    val colorTexto = if (esActual) Color.White else LoreTintaNoche

    Box(
        modifier = modifier
            .size(width = ancho, height = alto)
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
                    width = if (esActual) 2.5.dp else 1.8.dp,
                    color = colorBorde,
                    shape = formaLoseta
                )
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (esActual) LoreOroMedieval else colorTipo)
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(
                    text = "${casilla.id + 1}",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (esActual) LoreTintaNoche else Color.White
                )
            }

            if (casilla.requiereLlave) {
                Icon(
                    imageVector = Icons.Default.Key,
                    contentDescription = "Requiere llave",
                    tint = LoreOroMedieval,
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
private fun FichaJugadorTablero(
    escala: Float,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.scale(escala),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(LorePurpuraReal)
                .border(2.5.dp, LoreOroMedieval, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = "Tu ficha",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
        Box(
            modifier = Modifier
                .offset(y = (-2).dp)
                .size(width = 12.dp, height = 7.dp)
                .clip(RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
                .background(LoreOroMedieval)
                .border(
                    width = 1.dp,
                    color = LoreTintaNoche,
                    shape = RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp)
                )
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
    esAtaqueJefe: Boolean
) {
    val rotacion = remember { Animatable(0f) }
    val escala = remember { Animatable(0.88f) }

    LaunchedEffect(valorMostrado, confirmado) {
        if (!confirmado) {
            val anguloDestino = if (valorMostrado % 2 == 0) 18f else -18f
            rotacion.animateTo(anguloDestino, animationSpec = tween(55))
            escala.snapTo(0.95f)
        } else {
            rotacion.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
            escala.animateTo(
                targetValue = 1.16f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
            escala.animateTo(1f, animationSpec = tween(160))
        }
    }

    val colorMarco = if (esDadoCargado) LoreOroMedieval else LorePurpuraReal
    val colorFondoDado = if (esDadoCargado) StudyAmberSoft else Color.White
    val colorPuntos = if (esDadoCargado) LoreTintaNoche else LorePurpuraReal

    Dialog(
        onDismissRequest = { /* Espera a que termine el tiro */ },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = LoreMarfil),
            border = BorderStroke(2.dp, if (confirmado) LoreOroMedieval else colorMarco),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (esDadoCargado) StudyAmberSoft else StudyPurpleSoft,
                    border = BorderStroke(1.dp, colorMarco)
                ) {
                    Text(
                        text = when {
                            esAtaqueJefe && esDadoCargado -> "ASALTO CON DADO CARGADO"
                            esAtaqueJefe -> "ASALTO AL JEFE"
                            esDadoCargado -> "DADO CARGADO (4 - 6)"
                            else -> "DADO DE AVENTURA"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (esDadoCargado) LoreTintaNoche else LorePurpuraReal,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .scale(escala.value)
                        .rotate(rotacion.value),
                    contentAlignment = Alignment.Center
                ) {
                    DadoMedievalCanvas(
                        valor = valorMostrado,
                        colorFondo = colorFondoDado,
                        colorBorde = if (confirmado) LoreOroMedieval else colorMarco,
                        colorPuntos = colorPuntos,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (!confirmado) {
                    Text(
                        text = "Lanzando dado...",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = LoreTintaNoche,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Preparando tu movimiento en el tablero",
                        style = MaterialTheme.typography.bodySmall,
                        color = LoreAceroPizarra,
                        textAlign = TextAlign.Center
                    )
                } else {
                    Text(
                        text = "¡Salió un $valorMostrado!",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (esDadoCargado) LoreOroMedieval else LorePurpuraReal,
                        textAlign = TextAlign.Center
                    )

                    val subtituloResultado = when {
                        esAtaqueJefe -> "Resolviendo choque contra el Jefe..."
                        fueReducidoPorPantano -> "Efecto Ralentizado: avanzas $pasosFinales casilla(s)"
                        pasosFinales == 1 -> "Avanzas 1 casilla en el tablero"
                        else -> "Avanzas $pasosFinales casillas en el tablero"
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (fueReducidoPorPantano) StatusErrorSoft else StudyAmberSoft,
                        border = BorderStroke(
                            1.dp,
                            if (fueReducidoPorPantano) ColorRojoLacre.copy(alpha = 0.5f) else LoreOroMedieval
                        )
                    ) {
                        Text(
                            text = subtituloResultado,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (fueReducidoPorPantano) ColorRojoLacre else LoreTintaNoche,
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
            style = Stroke(width = 7f)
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
            4 -> listOf(
                Offset(izq, arr), Offset(der, arr),
                Offset(izq, aba), Offset(der, aba)
            )
            5 -> listOf(
                Offset(izq, arr), Offset(der, arr),
                Offset(centro, med),
                Offset(izq, aba), Offset(der, aba)
            )
            else -> listOf(
                Offset(izq, arr), Offset(der, arr),
                Offset(izq, med), Offset(der, med),
                Offset(izq, aba), Offset(der, aba)
            )
        }

        posiciones.forEach { punto ->
            drawCircle(
                color = colorPuntos,
                radius = radioPunto,
                center = punto
            )
        }
    }
}

@Composable
private fun PanelEstadoTablero(
    uiState: TableroUiState,
    onUsarPocion: () -> Unit
) {
    val estado = uiState.estado
    val casilla = uiState.casillaActual

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = LoreMarfil),
        border = BorderStroke(1.5.dp, LoreBordePiedra)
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
                        text = "Casilla ${casilla.id + 1} / ${MapaMedievalLore.casillas.size} • ${casilla.nombre}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = LoreTintaNoche
                    )
                    val detalleDado = when {
                        uiState.ultimoDadoLanzado == null ->
                            "Dados hoy: ${uiState.dadosGanadosHoyActualizados}/${MapaMedievalLore.TOPE_DADOS_DIARIOS} (completa misiones de tus ramos)"
                        uiState.dadoFueReducidoPorPantano ->
                            "Último tiro: ${uiState.dadoTiroOriginal ?: uiState.ultimoDadoLanzado} → ${uiState.ultimoDadoLanzado} (Pantano)"
                        else ->
                            "Último tiro: ${uiState.ultimoDadoLanzado} • Hoy: ${uiState.dadosGanadosHoyActualizados}/${MapaMedievalLore.TOPE_DADOS_DIARIOS} dados"
                    }
                    Text(
                        text = detalleDado,
                        style = MaterialTheme.typography.labelSmall,
                        color = LoreAceroPizarra
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = StudyAmberSoft,
                    border = BorderStroke(1.dp, LoreOroMedieval)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MonetizationOn,
                            contentDescription = null,
                            tint = LoreOroMedieval,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${estado.monedas}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = LoreTintaNoche
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ChipRecurso(Icons.Default.Casino, "${estado.dadosDisponibles}", "Dados", LorePurpuraReal, Modifier.weight(1f))
                ChipRecurso(Icons.Default.Bolt, "${estado.dadosCargados}", "Carg.", LoreOroMedieval, Modifier.weight(1f))
                ChipRecurso(Icons.Default.Shield, "${estado.escudos}", "Esc.", ColorAzulZafiro, Modifier.weight(1f))
                ChipRecurso(Icons.Default.Science, "${estado.pociones}", "Poc.", ColorVerdeBosque, Modifier.weight(1f))
                ChipRecurso(Icons.Default.Key, "${estado.llaves}", "Llave", LoreTintaNoche, Modifier.weight(1f))
            }

            if (estado.ralentizado) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = StatusErrorSoft,
                    border = BorderStroke(1.dp, ColorRojoLacre.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Ralentizado: próximo dado a la mitad",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = ColorRojoLacre,
                            modifier = Modifier.weight(1f)
                        )
                        if (estado.pociones > 0) {
                            TextButton(
                                onClick = onUsarPocion,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Text(
                                    text = "Usar Poción",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ColorVerdeBosque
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
private fun ChipRecurso(
    icono: ImageVector,
    cantidad: String,
    etiqueta: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        border = BorderStroke(1.dp, LoreBordePiedra)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 5.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = icono,
                    contentDescription = etiqueta,
                    tint = color,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = cantidad,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = LoreTintaNoche
                )
            }
            Text(
                text = etiqueta,
                fontSize = 10.sp,
                color = LoreAceroPizarra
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
    val estado = uiState.estado
    val enTaberna = uiState.casillaActual.tipo == TipoCasilla.TABERNA_MERCADER
    val bloqueado = uiState.eventoActivo !is EventoTablero.Ninguno ||
            uiState.enfoqueActivo ||
            uiState.animacionDadoActiva ||
            uiState.moviendoFicha

    Surface(
        color = LoreMarfil,
        shadowElevation = 8.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.5.dp, color = LoreBordePiedra)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onLanzarDadoNormal,
                        enabled = !bloqueado && estado.dadosDisponibles > 0,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (uiState.estaEnCiudadela && uiState.esDerrotaAutomaticaPorNivel) {
                                ColorRojoLacre
                            } else {
                                LorePurpuraReal
                            },
                            contentColor = Color.White
                        ),
                        border = BorderStroke(1.5.dp, LoreOroMedieval),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                uiState.animacionDadoActiva -> "Lanzando..."
                                uiState.moviendoFicha -> "Avanzando..."
                                uiState.estaEnCiudadela -> "Atacar (${estado.dadosDisponibles})"
                                else -> "Lanzar (${estado.dadosDisponibles})"
                            },
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    OutlinedButton(
                        onClick = onAbrirEnfoque,
                        enabled = !uiState.enfoqueActivo && !uiState.animacionDadoActiva && !uiState.moviendoFicha,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = StudyAmberSoft,
                            contentColor = LoreTintaNoche
                        ),
                        border = BorderStroke(1.5.dp, LoreOroMedieval),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Enfoque", fontWeight = FontWeight.ExtraBold)
                    }
                }

                if (estado.dadosCargados > 0 || enTaberna) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (estado.dadosCargados > 0) {
                            OutlinedButton(
                                onClick = onLanzarDadoCargado,
                                enabled = !bloqueado,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.2.dp, LoreOroMedieval),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = null,
                                    tint = LoreOroMedieval,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Dado Cargado (${estado.dadosCargados})",
                                    color = LoreTintaNoche,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (enTaberna) {
                            OutlinedButton(
                                onClick = onAbrirTaberna,
                                enabled = !bloqueado,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.2.dp, LorePurpuraReal),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Storefront,
                                    contentDescription = null,
                                    tint = LorePurpuraReal,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Abrir Taberna",
                                    color = LorePurpuraReal,
                                    fontWeight = FontWeight.Bold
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
    onCancelar: () -> Unit
) {
    val minutos = segundosRestantes / 60
    val segundos = segundosRestantes % 60
    val tiempoFormateado = String.format(Locale.US, "%02d:%02d", minutos, segundos)
    val progreso = if (segundosTotales > 0) {
        (segundosTotales - segundosRestantes).toFloat() / segundosTotales.toFloat()
    } else {
        0f
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = LorePurpuraReal),
        border = BorderStroke(1.5.dp, LoreOroMedieval)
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
                        text = "SESIÓN DE ENFOQUE ACTIVA",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudyAmberSoft,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = titulo,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = tiempoFormateado,
                    style = MaterialTheme.typography.headlineSmall,
                    color = LoreOroMedieval,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            LinearProgressIndicator(
                progress = { progreso },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(6.dp)),
                color = LoreOroMedieval,
                trackColor = Color.White.copy(alpha = 0.25f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onCancelar) {
                    Text(
                        text = "Abandonar bloque",
                        color = StudyAmberSoft,
                        fontWeight = FontWeight.Bold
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
    val vidaSegura = vidaActual.coerceIn(0, jefe.vidaMaxima)
    val progresoVida = if (jefe.vidaMaxima > 0) vidaSegura.toFloat() / jefe.vidaMaxima.toFloat() else 0f

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = StatusErrorSoft),
        border = BorderStroke(1.5.dp, ColorRojoLacre)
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
                    Icon(
                        imageVector = Icons.Default.LocalFireDepartment,
                        contentDescription = null,
                        tint = ColorRojoLacre
                    )
                    Column {
                        Text(
                            text = "${jefe.nombre} (Nv. ${jefe.nivelRequerido})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = ColorRojoLacre
                        )
                        Text(
                            text = jefe.titulo,
                            style = MaterialTheme.typography.labelSmall,
                            color = LoreTintaNoche
                        )
                    }
                }
                Text(
                    text = "$vidaSegura / ${jefe.vidaMaxima} HP",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = LoreTintaNoche
                )
            }

            LinearProgressIndicator(
                progress = { progresoVida },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(6.dp)),
                color = ColorRojoLacre,
                trackColor = LoreBordePiedra
            )

            val (textoEstadoNivel, colorEstadoNivel) = when {
                esDerrotaAutomatica ->
                    "Peligro: eres Nivel $nivelJugador frente a Nivel ${jefe.nivelRequerido}. Si atacas ahora, te derrotará con facilidad. Completa misiones de tus asignaturas para subir de nivel." to ColorRojoLacre
                esCombateDificil ->
                    "Combate difícil (Nivel $nivelJugador vs. Nivel ${jefe.nivelRequerido}): el Jefe resiste 40% de tu daño." to LoreOroMedieval
                else ->
                    "Nivel adecuado (Nivel $nivelJugador vs. Nivel ${jefe.nivelRequerido}): lanza Dados o completa bloques para derrotarlo." to ColorVerdeBosque
            }

            Text(
                text = textoEstadoNivel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = colorEstadoNivel
            )
        }
    }
}

@Composable
private fun DialogoBifurcacion(
    evento: EventoTablero.ElegirBifurcacion,
    llavesDisponibles: Int,
    onElegirRuta: (Int) -> Unit
) {
    Dialog(
        onDismissRequest = { /* Debe elegir una ruta */ },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = LoreMarfil),
            border = BorderStroke(2.dp, LorePurpuraReal)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ForkRight,
                        contentDescription = null,
                        tint = LorePurpuraReal
                    )
                    Text(
                        text = "Elige tu Ruta",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = LoreTintaNoche
                    )
                }

                Text(
                    text = "Llegaste a una bifurcación con ${evento.pasosRestantes} paso(s) restante(s). Decide qué sendero tomar:",
                    style = MaterialTheme.typography.bodySmall,
                    color = LoreAceroPizarra
                )

                evento.opcionesIds.forEach { destinoId ->
                    val destino = MapaMedievalLore.obtenerCasilla(destinoId)
                    val bloqueadaPorLlave = destino.requiereLlave && llavesDisponibles <= 0

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !bloqueadaPorLlave) {
                                onElegirRuta(destinoId)
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = if (bloqueadaPorLlave) LoreBordePiedra.copy(alpha = 0.35f) else Color.White,
                        border = BorderStroke(
                            width = 1.5.dp,
                            color = if (destino.requiereLlave) ColorAzulZafiro else LorePurpuraReal
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = iconoTipoCasilla(destino.tipo),
                                    contentDescription = null,
                                    tint = colorTipoCasilla(destino.tipo),
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = destino.nombre,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = LoreTintaNoche
                                )
                            }
                            Text(
                                text = destino.tipo.descripcion,
                                style = MaterialTheme.typography.bodySmall,
                                color = LoreAceroPizarra
                            )
                            if (destino.requiereLlave) {
                                Text(
                                    text = if (bloqueadaPorLlave) {
                                        "Bloqueada: necesitas 1 Llave (tienes 0)"
                                    } else {
                                        "Atajo disponible: consume 1 Llave (tienes $llavesDisponibles)"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (bloqueadaPorLlave) ColorRojoLacre else ColorAzulZafiro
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
    llaves: Int,
    dadosCargados: Int,
    onComprar: (ItemTaberna) -> Unit,
    onCerrar: () -> Unit
) {
    Dialog(onDismissRequest = onCerrar) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = LoreMarfil),
            border = BorderStroke(2.dp, LoreOroMedieval)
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Storefront,
                            contentDescription = null,
                            tint = LorePurpuraReal
                        )
                        Text(
                            text = nombreTaberna,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = LoreTintaNoche
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = StudyAmberSoft,
                        border = BorderStroke(1.dp, LoreOroMedieval)
                    ) {
                        Text(
                            text = "$monedasActuales mon.",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = LoreTintaNoche,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                ItemTaberna.entries.forEach { item ->
                    val cantidadActual = when (item) {
                        ItemTaberna.ESCUDO -> escudos
                        ItemTaberna.POCION -> pociones
                        ItemTaberna.LLAVE -> llaves
                        ItemTaberna.DADO_CARGADO -> dadosCargados
                    }
                    val puedeComprar = monedasActuales >= item.costoMonedas

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, LoreBordePiedra)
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
                                    text = "${item.nombre} (Tienes: $cantidadActual)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = LoreTintaNoche
                                )
                                Text(
                                    text = item.descripcion,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LoreAceroPizarra
                                )
                            }
                            Button(
                                onClick = { onComprar(item) },
                                enabled = puedeComprar,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LorePurpuraReal,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("${item.costoMonedas}", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onCerrar,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, LoreBordePiedra),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Salir de la Taberna", color = LoreTintaNoche, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DialogoEncuentroJefe(
    evento: EventoTablero.EncuentroJefe,
    onCerrar: () -> Unit
) {
    val diferencia = (evento.jefe.nivelRequerido - evento.nivelJugador).coerceAtLeast(0)
    val esPeligro = diferencia >= CatalogoJefesCiudadela.MARGEN_DERROTA_AUTOMATICA

    AlertDialog(
        onDismissRequest = onCerrar,
        containerColor = LoreMarfil,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.LocalFireDepartment,
                    contentDescription = null,
                    tint = ColorRojoLacre
                )
                Text(
                    text = "${evento.jefe.nombre} • Nv. ${evento.jefe.nivelRequerido}",
                    fontWeight = FontWeight.ExtraBold,
                    color = ColorRojoLacre
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                evento.ultimoGolpeDetalle?.let { golpe ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = StudyAmberSoft,
                        border = BorderStroke(1.dp, LoreOroMedieval)
                    ) {
                        Text(
                            text = golpe,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = LoreTintaNoche,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                Text(
                    text = if (esPeligro) {
                        "Vida del Jefe: ${evento.vidaActual}/${evento.jefe.vidaMaxima} HP.\n\nEstás en Nivel ${evento.nivelJugador}, muy por debajo de Nivel ${evento.jefe.nivelRequerido}. Si lo atacas ahora te derrotará fácilmente. Completa misiones de tus asignaturas para subir de nivel antes del asalto."
                    } else {
                        "Vida del Jefe: ${evento.vidaActual}/${evento.jefe.vidaMaxima} HP (Campaña #${evento.jefe.campanaNumero}).\n\nTu nivel actual es ${evento.nivelJugador}. Lanza tus Dados para agotar su barra de vida y conquistar la Ciudadela."
                    },
                    color = LoreTintaNoche
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onCerrar,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ColorRojoLacre,
                    contentColor = Color.White
                )
            ) {
                Text(if (esPeligro) "Entendido" else "Preparar Asalto", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun DialogoDerrotaPorNivel(
    evento: EventoTablero.DerrotaPorNivel,
    onCerrar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCerrar,
        containerColor = LoreMarfil,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = ColorRojoLacre
                )
                Text(
                    text = "Superado por Nivel",
                    fontWeight = FontWeight.ExtraBold,
                    color = ColorRojoLacre
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${evento.jefe.nombre} (Nivel ${evento.jefe.nivelRequerido}) bloqueó tu ataque y te derrotó con facilidad porque estás en Nivel ${evento.nivelJugador}.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = LoreTintaNoche
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = StudyPurpleSoft,
                    border = BorderStroke(1.dp, LorePurpuraReal.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = null,
                            tint = LorePurpuraReal
                        )
                        Text(
                            text = "Retrocedes a ${evento.casillaRetiradaNombre} (-${evento.monedasPerdidas} monedas). Tu XP y entregas siguen intactas: completa misiones de tus asignaturas para subir de nivel y volver más fuerte.",
                            style = MaterialTheme.typography.bodySmall,
                            color = LoreTintaNoche
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onCerrar,
                colors = ButtonDefaults.buttonColors(
                    containerColor = LorePurpuraReal,
                    contentColor = Color.White
                )
            ) {
                Text("Volver a Prepararme", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun DialogoSelectorBloqueEnfoque(
    dadosGanadosHoy: Int,
    estaEnCiudadela: Boolean,
    onSeleccionarBloque: (
        titulo: String,
        duracionSegundos: Int,
        dadosRecompensa: Int,
        monedasRecompensa: Int,
        otorgaEscudo: Boolean,
        danoAlJefe: Int
    ) -> Unit,
    onCerrar: () -> Unit
) {
    Dialog(onDismissRequest = onCerrar) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = LoreMarfil),
            border = BorderStroke(2.dp, LoreOroMedieval)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (estaEnCiudadela) "Estudio Libre en Ciudadela" else "Estudio Libre (Complemento)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = LoreTintaNoche
                )
                Text(
                    text = "Recuerda que completar misiones de tus asignaturas también entrega dados. Hoy llevas $dadosGanadosHoy / ${MapaMedievalLore.TOPE_DADOS_DIARIOS} dados diarios.",
                    style = MaterialTheme.typography.bodySmall,
                    color = LoreAceroPizarra
                )

                OpcionBloqueEnfoque(
                    titulo = "Bloque Estándar (25 min)",
                    detalle = "+1 Dado • +25 monedas • 35 daño al Jefe",
                    colorBorde = LorePurpuraReal,
                    onClick = {
                        onSeleccionarBloque("Bloque Estándar (25 min)", 25 * 60, 1, 25, false, 35)
                    }
                )

                OpcionBloqueEnfoque(
                    titulo = "Bloque Profundo (50 min)",
                    detalle = "+2 Dados • +60 monedas • +1 Escudo • 75 daño al Jefe",
                    colorBorde = LoreOroMedieval,
                    onClick = {
                        onSeleccionarBloque("Bloque Profundo (50 min)", 50 * 60, 2, 60, true, 75)
                    }
                )

                OpcionBloqueEnfoque(
                    titulo = "Demo de Evaluación (10 seg)",
                    detalle = "Solo para demostración en vivo: +1 Dado • +15 monedas • 30 daño",
                    colorBorde = ColorAzulZafiro,
                    onClick = {
                        onSeleccionarBloque("Bloque Demo (10 seg)", 10, 1, 15, false, 30)
                    }
                )

                OutlinedButton(
                    onClick = onCerrar,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, LoreBordePiedra),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cancelar", color = LoreTintaNoche)
                }
            }
        }
    }
}

@Composable
private fun OpcionBloqueEnfoque(
    titulo: String,
    detalle: String,
    colorBorde: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(1.5.dp, colorBorde)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = LoreTintaNoche
            )
            Text(
                text = detalle,
                style = MaterialTheme.typography.labelSmall,
                color = LoreAceroPizarra
            )
        }
    }
}

private fun etiquetaCortaCasilla(tipo: TipoCasilla): String = when (tipo) {
    TipoCasilla.CAMINO_REAL -> "Camino"
    TipoCasilla.COFRE_GREMIO -> "Cofre"
    TipoCasilla.PUERTA_SELLADA -> "Puerta"
    TipoCasilla.TRAMPA_FOSO -> "Trampa"
    TipoCasilla.PANTANO_MALDICION -> "Pantano"
    TipoCasilla.EMBOSCADA_BANDIDOS -> "Bandidos"
    TipoCasilla.TABERNA_MERCADER -> "Taberna"
    TipoCasilla.CASILLA_DUELO -> "Duelo"
    TipoCasilla.CIUDADELA_JEFE -> "JEFE"
}

private fun colorTipoCasilla(tipo: TipoCasilla): Color = when (tipo) {
    TipoCasilla.CAMINO_REAL -> ColorVerdeBosque
    TipoCasilla.COFRE_GREMIO -> LoreOroMedieval
    TipoCasilla.PUERTA_SELLADA -> ColorAzulZafiro
    TipoCasilla.TRAMPA_FOSO -> ColorRojoLacre
    TipoCasilla.PANTANO_MALDICION -> LorePurpuraReal
    TipoCasilla.EMBOSCADA_BANDIDOS -> ColorRojoLacre
    TipoCasilla.TABERNA_MERCADER -> ColorAzulZafiro
    TipoCasilla.CASILLA_DUELO -> LorePurpuraReal
    TipoCasilla.CIUDADELA_JEFE -> ColorRojoLacre
}

private fun iconoTipoCasilla(tipo: TipoCasilla): ImageVector = when (tipo) {
    TipoCasilla.CAMINO_REAL -> Icons.Default.Explore
    TipoCasilla.COFRE_GREMIO -> Icons.Default.CardGiftcard
    TipoCasilla.PUERTA_SELLADA -> Icons.Default.Lock
    TipoCasilla.TRAMPA_FOSO -> Icons.Default.Warning
    TipoCasilla.PANTANO_MALDICION -> Icons.Default.WaterDrop
    TipoCasilla.EMBOSCADA_BANDIDOS -> Icons.Default.Bolt
    TipoCasilla.TABERNA_MERCADER -> Icons.Default.Storefront
    TipoCasilla.CASILLA_DUELO -> Icons.Default.Star
    TipoCasilla.CIUDADELA_JEFE -> Icons.Default.Flag
}