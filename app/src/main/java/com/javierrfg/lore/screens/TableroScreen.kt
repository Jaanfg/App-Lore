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
import java.util.Locale

private val ColorVerdeBosque = Color(0xFF2E7D5B)
private val ColorVerdeBosqueNoche = Color(0xFF4CC38A)
private val ColorRojoLacre = Color(0xFFB83B3B)
private val ColorRojoLacreNoche = Color(0xFFE57373)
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
    val colorAcentoClaro: Color,
    val colorAcentoNoche: Color,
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
    GeometriaBioma(BiomaTablero.ALDEA_INICIO, 1, R.drawable.bioma_aldea_inicio, ColorVerdeBosque, ColorVerdeBosqueNoche, ColorZonaAldea, ColorZonaAldeaNoche, 0.dp, 786.dp, 12.dp, 174.dp, 744.dp, 0.035f, 0.252f),
    GeometriaBioma(BiomaTablero.BOSQUE_SUSURROS, 2, R.drawable.bioma_bosque_susurros, ColorVerdeBosque, ColorVerdeBosqueNoche, ColorZonaBosque, ColorZonaBosqueNoche, 786.dp, 1506.dp, 796.dp, 964.dp, 1464.dp, 0.292f, 0.506f),
    GeometriaBioma(BiomaTablero.PANTANO_MALDITO, 3, R.drawable.bioma_pantano_maldito, LorePurpuraReal, LoreNochePurpura, ColorZonaPantano, ColorZonaPantanoNoche, 1506.dp, 2326.dp, 1516.dp, 1684.dp, 2284.dp, 0.542f, 0.782f),
    GeometriaBioma(BiomaTablero.CIUDADELA_JEFE, 4, R.drawable.bioma_ciudadela_jefe, ColorRojoLacre, ColorRojoLacreNoche, ColorZonaCiudadela, ColorZonaCiudadelaNoche, 2326.dp, ALTURA_TOTAL_TABLERO, 2336.dp, 2504.dp, 2944.dp, 0.815f, 0.972f)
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
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp
    val preferencias = LocalLorePreferencias.current
    val esNocturno = preferencias.modoNocturno
    val reducirAnimaciones = preferencias.reducirAnimaciones
    val colorAzul = if (esNocturno) ColorAzulZafiroNoche else ColorAzulZafiro
    val feedback = LocalLoreFeedback.current
    val feedbackActual by rememberUpdatedState(feedback)

    val estado = uiState.estado
    val casillaActual = uiState.casillaActual
    val jefeActual = uiState.jefeActual
    val scrollMapa = rememberScrollState()
    val densidad = LocalDensity.current

    var casillaInspeccionada by remember { mutableStateOf<CasillaTablero?>(null) }
    var mostrarSelectorEnfoque by remember { mutableStateOf(false) }
    var casillaAnteriorId by remember { mutableIntStateOf(estado.casillaActualId) }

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
        }
    }

    LaunchedEffect(estado.casillaActualId, reducirAnimaciones) {
        if (estado.casillaActualId != casillaAnteriorId) {
            casillaAnteriorId = estado.casillaActualId
            feedback.vibrar(PatronHapticoLore.LIGERO)
        }
        val centroCasillaPx = with(densidad) { calcularCentroYCasillaDp(casillaActual).toPx() }
        val objetivoPx = (centroCasillaPx - 360f).toInt().coerceAtLeast(0)
        if (reducirAnimaciones) scrollMapa.scrollTo(objetivoPx) else scrollMapa.animateScrollTo(objetivoPx)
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
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = colores.superficie, titleContentColor = colores.textoPrincipal),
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
                            IconButton(onClick = onReintentarSync) {
                                Icon(LoreIcons.Reintentar, loreTexto("Sincronizar tablero", "Sync board"), tint = colores.primario)
                            }
                        }
                    )
                    HorizontalDivider(thickness = grosorBorde, color = colores.borde)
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
                        border = BorderStroke(grosorBorde, colores.acentoOro)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(uiState.mensajeBanner, style = MaterialTheme.typography.labelMedium, color = colores.textoPrincipal, modifier = Modifier.weight(1f))
                            IconButton(onClick = onLimpiarBanner, modifier = Modifier.size(24.dp)) {
                                Icon(LoreIcons.Cerrar, loreTexto("Cerrar aviso", "Close notice"), tint = colores.textoPrincipal, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                if (uiState.errorFirestore != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = colores.errorSuave,
                        border = BorderStroke(grosorBorde, colores.error)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(uiState.errorFirestore, style = MaterialTheme.typography.bodySmall, color = colores.error, modifier = Modifier.weight(1f))
                            TextButton(onClick = onReintentarSync) {
                                Text(loreTexto("Reintentar", "Retry"), style = MaterialTheme.typography.labelLarge, color = colores.error)
                            }
                        }
                    }
                }

                if (uiState.enfoqueActivo) {
                    TarjetaEnfoqueActivo(
                        titulo = uiState.tituloBloqueActivo,
                        segundosRestantes = uiState.segundosRestantesEnfoque,
                        segundosTotales = uiState.segundosTotalesEnfoque,
                        onCancelar = {
                            enfoqueCanceladoManual = true
                            feedback.vibrar(PatronHapticoLore.ERROR)
                            onCancelarEnfoque()
                        }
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
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = colores.superficie),
                    border = BorderStroke(grosorBorde + 0.5.dp, colores.borde),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    if (uiState.cargando) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                CircularProgressIndicator(color = colores.primario)
                                Text(loreTexto("Cargando mapa de campaña...", "Loading campaign map..."), style = MaterialTheme.typography.bodyMedium, color = colores.textoPrincipal)
                            }
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize().verticalScroll(scrollMapa)) {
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
            containerColor = colores.superficie,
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
                    colors = ButtonDefaults.buttonColors(containerColor = colores.primario, contentColor = colores.sobrePrimario)
                ) {
                    Text(loreTexto("Continuar", "Continue"), style = MaterialTheme.typography.labelLarge)
                }
            }
        )
    }

    casillaInspeccionada?.let { casilla ->
        val colorCasilla = colorTipoCasilla(casilla.tipo)
        AlertDialog(
            onDismissRequest = { casillaInspeccionada = null },
            containerColor = colores.superficie,
            title = {
                Column {
                    Text(
                        text = loreTexto("Casilla #${casilla.id + 1} • ${casilla.bioma.titulo}", "Tile #${casilla.id + 1} • ${casilla.bioma.titulo}"),
                        style = MaterialTheme.typography.labelSmall,
                        color = colores.primario
                    )
                    Text(casilla.nombre, style = MaterialTheme.typography.titleLarge, color = colores.textoPrincipal)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(shape = RoundedCornerShape(8.dp), color = colorCasilla.copy(alpha = 0.16f)) {
                        Text(casilla.tipo.titulo, style = MaterialTheme.typography.labelMedium, color = colorCasilla, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                    Text(casilla.tipo.descripcion, style = MaterialTheme.typography.bodyMedium, color = colores.textoPrincipal)
                    if (casilla.tipo == TipoCasilla.CIUDADELA_JEFE) {
                        Text(
                            text = textoConNegrita(
                                texto = loreTexto(
                                    "Jefe actual: **${jefeActual.nombre}** (Nivel requerido: **${jefeActual.nivelRequerido}** • Tú eres **Nivel ${uiState.nivelJugador}**).",
                                    "Current boss: **${jefeActual.nombre}** (Required level: **${jefeActual.nivelRequerido}** • Your level: **${uiState.nivelJugador}**)."
                                ),
                                colorDestacado = if (uiState.esDerrotaAutomaticaPorNivel) colores.error else colores.primario
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colores.textoPrincipal
                        )
                    }
                    if (casilla.requiereLlave) {
                        Text(
                            text = loreTexto("Requisito táctico: consume 1 Llave del Santuario para abrir este atajo.", "Tactical requirement: uses 1 Sanctuary Key to unlock this shortcut."),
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

@Composable
private fun MapaGrafoInteractivo(
    casillaActualId: Int,
    jefeActual: JefeCiudadela,
    reducirAnimaciones: Boolean,
    onTocarCasilla: (CasillaTablero) -> Unit
) {
    val colores = LocalLoreColors.current
    val esNocturno = LocalLorePreferencias.current.modoNocturno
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

    BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(ALTURA_TOTAL_TABLERO)) {
        val anchoTotal = maxWidth

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            geometriaBiomas.forEach { geo ->
                val yIni = geo.yInicioZona.toPx()
                val yFin = geo.yFinZona.toPx()
                drawRect(
                    color = if (esNocturno) geo.colorSuperficieNoche else geo.colorSuperficieClaro,
                    topLeft = Offset(0f, yIni),
                    size = Size(w, yFin - yIni)
                )
                if (geo.numeroZona > 1) {
                    drawLine(colores.borde, Offset(0f, yIni), Offset(w, yIni), strokeWidth = 3f)
                }
            }

            casillas.forEach { origen ->
                val pInicio = Offset(origen.x * w, calcularCentroYCasillaDp(origen).toPx())
                origen.siguientes.forEach { destinoId ->
                    val destino = MapaMedievalLore.obtenerCasilla(destinoId)
                    val pFin = Offset(destino.x * w, calcularCentroYCasillaDp(destino).toPx())
                    val esAtajoLlave = destino.requiereLlave || origen.requiereLlave

                    drawLine(
                        color = if (esAtajoLlave) colorAzul.copy(alpha = 0.85f) else colorBordeCamino.copy(alpha = 0.65f),
                        start = pInicio, end = pFin, strokeWidth = 22f, cap = StrokeCap.Round
                    )
                    drawLine(
                        color = if (esAtajoLlave) colores.acentoOroSuave else colorPiedra,
                        start = pInicio, end = pFin, strokeWidth = 14f, cap = StrokeCap.Round
                    )
                    drawLine(
                        color = if (esAtajoLlave) colores.acentoOro else colores.borde,
                        start = pInicio, end = pFin, strokeWidth = 3.5f, cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 14f))
                    )
                }
            }
        }

        geometriaBiomas.forEach { geo ->
            val subtituloPersonalizado = if (geo.bioma == BiomaTablero.CIUDADELA_JEFE) {
                loreTexto("${jefeActual.nombre} • Nivel requerido: ${jefeActual.nivelRequerido}", "${jefeActual.nombre} • Required level: ${jefeActual.nivelRequerido}")
            } else geo.bioma.subtitulo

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

            val posX = ((anchoTotal * casilla.x) - (anchoLoseta / 2f)).coerceIn(6.dp, (anchoTotal - anchoLoseta - 6.dp).coerceAtLeast(6.dp))
            val posY = (calcularCentroYCasillaDp(casilla) - (altoLoseta / 2f)).coerceIn(6.dp, (ALTURA_TOTAL_TABLERO - altoLoseta - 6.dp).coerceAtLeast(6.dp))

            LosetaJuegoMesa(
                casilla = casilla,
                esActual = esActual,
                etiquetaPersonalizada = if (esCiudadela) loreTexto("JEFE NV.${jefeActual.nivelRequerido}", "BOSS LV.${jefeActual.nivelRequerido}") else null,
                ancho = anchoLoseta,
                alto = altoLoseta,
                onClick = { onTocarCasilla(casilla) },
                modifier = Modifier.offset(x = posX, y = posY).zIndex(if (esActual) 4f else 3f)
            )
        }

        val casillaFicha = MapaMedievalLore.obtenerCasilla(casillaActualId)
        val altoLosetaFicha = if (casillaFicha.tipo == TipoCasilla.CIUDADELA_JEFE) 76.dp else 64.dp
        val anchoFicha = 38.dp
        val altoFicha = 44.dp
        val fichaX = ((anchoTotal * casillaFicha.x) - (anchoFicha / 2f)).coerceIn(4.dp, (anchoTotal - anchoFicha - 4.dp).coerceAtLeast(4.dp))
        val fichaY = (calcularCentroYCasillaDp(casillaFicha) - (altoLosetaFicha / 2f) - 22.dp).coerceAtLeast(4.dp)

        FichaJugadorTablero(
            escala = reboteFicha.value,
            modifier = Modifier.offset(x = fichaX, y = fichaY).size(width = anchoFicha, height = altoFicha).zIndex(5f)
        )
    }
}

@Composable
private fun EncabezadoBiomaMaterial(geometria: GeometriaBioma, subtitulo: String, modifier: Modifier = Modifier) {
    val colores = LocalLoreColors.current
    val esNocturno = LocalLorePreferencias.current.modoNocturno
    val colorAcento = if (esNocturno) geometria.colorAcentoNoche else geometria.colorAcentoClaro

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(colores.bordeGrosorDp.dp + 0.3.dp, colorAcento),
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
                modifier = Modifier.fillMaxSize().background(
                    Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.08f), Color.Black.copy(alpha = 0.25f), LoreTintaNoche.copy(alpha = 0.88f)))
                )
            )
            Surface(
                modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
                shape = RoundedCornerShape(8.dp),
                color = colores.superficie.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, colorAcento)
            ) {
                Text(
                    text = loreTexto("BIOMA ${geometria.numeroZona}", "BIOME ${geometria.numeroZona}"),
                    style = MaterialTheme.typography.labelSmall,
                    color = colorAcento,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Column(modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
                Text(geometria.bioma.titulo, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitulo, style = MaterialTheme.typography.labelSmall, color = StudyAmberSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
    val esNocturno = LocalLorePreferencias.current.modoNocturno
    val colorTipo = colorTipoCasilla(casilla.tipo)
    val formaLoseta = RoundedCornerShape(14.dp)

    val colorBaseVolumen = if (esActual) colores.acentoOro else colorTipo
    val colorFondoCara = when {
        esActual -> colores.primario
        casilla.tipo == TipoCasilla.COFRE_GREMIO -> if (esNocturno) colores.acentoOroSuave else Color(0xFFFFF8E6)
        casilla.tipo == TipoCasilla.CIUDADELA_JEFE -> if (esNocturno) colores.errorSuave else Color(0xFFFFF0EE)
        casilla.tipo == TipoCasilla.TABERNA_MERCADER -> if (esNocturno) Color(0xFF1E2D40) else Color(0xFFEFF6FC)
        else -> colores.superficie
    }
    val colorBorde = if (esActual) colores.acentoOro else colorTipo
    val colorIcono = if (esActual) colores.acentoOro else colorTipo
    val colorTexto = if (esActual) colores.sobrePrimario else colores.textoPrincipal

    Box(
        modifier = modifier.size(ancho, alto).clip(formaLoseta).background(colorBaseVolumen).clickable { onClick() }.padding(bottom = 4.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxSize().clip(formaLoseta).background(colorFondoCara)
                .border(if (esActual) 2.5.dp else colores.bordeGrosorDp.dp + 0.3.dp, colorBorde, formaLoseta)
        ) {
            Box(
                modifier = Modifier.align(Alignment.TopStart).padding(4.dp).clip(RoundedCornerShape(6.dp))
                    .background(if (esActual) colores.acentoOro else colorTipo).padding(horizontal = 5.dp, vertical = 1.dp)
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
                Icon(LoreIcons.Llave, loreTexto("Requiere llave", "Requires key"), tint = colores.acentoOro, modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(13.dp))
            }

            Column(
                modifier = Modifier.fillMaxSize().padding(top = 13.dp, bottom = 3.dp, start = 4.dp, end = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(iconoTipoCasilla(casilla.tipo), casilla.nombre, tint = colorIcono, modifier = Modifier.size(if (casilla.tipo == TipoCasilla.CIUDADELA_JEFE) 25.dp else 21.dp))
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
    Column(modifier = modifier.scale(escala), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Top) {
        Box(
            modifier = Modifier.size(34.dp).clip(CircleShape).background(colores.primario).border(2.5.dp, colores.acentoOro, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(LoreIcons.Perfil, loreTexto("Tu ficha", "Your pawn"), tint = colores.sobrePrimario, modifier = Modifier.size(20.dp))
        }
        Box(
            modifier = Modifier.offset(y = (-2).dp).size(12.dp, 7.dp)
                .clip(RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
                .background(colores.acentoOro)
                .border(1.dp, colores.textoPrincipal, RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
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
    val grosorBorde = colores.bordeGrosorDp.dp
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
    val colorFondoDado = if (esDadoCargado) colores.acentoOroSuave else colores.fondo
    val colorPuntos = if (esDadoCargado) colores.textoPrincipal else colores.primario

    Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficie),
            border = BorderStroke(grosorBorde + 0.5.dp, if (confirmado) colores.acentoOro else colorMarco),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp),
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

                Box(modifier = Modifier.size(110.dp).scale(escala.value).rotate(rotacion.value), contentAlignment = Alignment.Center) {
                    DadoMedievalCanvas(
                        valor = valorMostrado,
                        colorFondo = colorFondoDado,
                        colorBorde = if (confirmado) colores.acentoOro else colorMarco,
                        colorPuntos = colorPuntos,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (!confirmado) {
                    Text(loreTexto("Lanzando dado...", "Rolling die..."), style = MaterialTheme.typography.titleLarge, color = colores.textoPrincipal, textAlign = TextAlign.Center)
                } else {
                    Text(
                        text = loreTexto("¡Salió un $valorMostrado!", "You rolled a $valorMostrado!"),
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (esDadoCargado) colores.acentoOro else colores.primario,
                        textAlign = TextAlign.Center
                    )
                    val subtituloResultado = when {
                        esAtaqueJefe -> loreTexto("Resolviendo choque contra el Jefe...", "Resolving clash against the Boss...")
                        fueReducidoPorPantano -> loreTexto("Ralentizado: avanzas $pasosFinales casilla(s)", "Slowed: moving $pasosFinales tile(s)")
                        pasosFinales == 1 -> loreTexto("Avanzas 1 casilla", "Moving 1 tile")
                        else -> loreTexto("Avanzas $pasosFinales casillas", "Moving $pasosFinales tiles")
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (fueReducidoPorPantano) colores.errorSuave else colores.acentoOroSuave,
                        border = BorderStroke(1.dp, if (fueReducidoPorPantano) colores.error else colores.acentoOro)
                    ) {
                        Text(
                            text = subtituloResultado,
                            style = MaterialTheme.typography.labelLarge,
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

        drawRoundRect(colorFondo, Offset(margen, margen), Size(lado, lado), CornerRadius(radioEsquina, radioEsquina))
        drawRoundRect(colorBorde, Offset(margen, margen), Size(lado, lado), CornerRadius(radioEsquina, radioEsquina), style = Stroke(width = 7f))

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
private fun PanelEstadoTablero(uiState: TableroUiState, onUsarPocion: () -> Unit) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp
    val esNocturno = LocalLorePreferencias.current.modoNocturno
    val colorAzul = if (esNocturno) ColorAzulZafiroNoche else ColorAzulZafiro
    val estado = uiState.estado
    val casilla = uiState.casillaActual

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = colores.superficie),
        border = BorderStroke(grosorBorde, colores.borde)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = loreTexto("Casilla ${casilla.id + 1} / ${MapaMedievalLore.casillas.size} • ${casilla.nombre}", "Tile ${casilla.id + 1} / ${MapaMedievalLore.casillas.size} • ${casilla.nombre}"),
                        style = MaterialTheme.typography.titleSmall,
                        color = colores.textoPrincipal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val detalleDado = when {
                        uiState.ultimoDadoLanzado == null -> loreTexto(
                            "Dados hoy: ${uiState.dadosGanadosHoyActualizados}/${MapaMedievalLore.TOPE_DADOS_DIARIOS} • Bolsa compartida",
                            "Dice today: ${uiState.dadosGanadosHoyActualizados}/${MapaMedievalLore.TOPE_DADOS_DIARIOS} • Shared pouch"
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
                    Text(detalleDado, style = MaterialTheme.typography.labelSmall, color = colores.textoSecundario)
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(shape = RoundedCornerShape(10.dp), color = colores.acentoOroSuave, border = BorderStroke(1.dp, colores.acentoOro)) {
                    Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(LoreIcons.Moneda, null, tint = colores.acentoOro, modifier = Modifier.size(16.dp))
                        Text("${uiState.monedasCompartidas}", style = MaterialTheme.typography.labelLarge, color = colores.textoPrincipal)
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ChipRecurso(LoreIcons.Dados, "${estado.dadosDisponibles}", loreTexto("Dados", "Dice"), colores.primario, Modifier.weight(1f))
                ChipRecurso(LoreIcons.Xp, "${estado.dadosCargados}", loreTexto("Carg.", "Load."), colores.acentoOro, Modifier.weight(1f))
                ChipRecurso(LoreIcons.Gremio, "${estado.escudos}", loreTexto("Tramp.", "Trap"), colorAzul, Modifier.weight(1f))
                ChipRecurso(LoreIcons.Pocion, "${estado.pociones}", loreTexto("Poc.", "Pot."), colores.exito, Modifier.weight(1f))
                ChipRecurso(LoreIcons.Llave, "${uiState.llavesCompartidas}", loreTexto("Llaves", "Keys"), colores.textoPrincipal, Modifier.weight(1f))
            }

            if (estado.ralentizado) {
                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp), color = colores.errorSuave, border = BorderStroke(grosorBorde, colores.error)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(loreTexto("Ralentizado: próximo dado a la mitad", "Slowed: next die roll is halved"), style = MaterialTheme.typography.labelSmall, color = colores.error, modifier = Modifier.weight(1f))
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
    Surface(modifier = modifier, shape = RoundedCornerShape(10.dp), color = colores.fondo, border = BorderStroke(1.dp, colores.borde)) {
        Column(modifier = Modifier.padding(vertical = 5.dp, horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Icon(icono, etiqueta, tint = color, modifier = Modifier.size(14.dp))
                Text(cantidad, style = MaterialTheme.typography.labelLarge, color = colores.textoPrincipal)
            }
            Text(etiqueta, fontSize = 10.sp, color = colores.textoSecundario, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
    val grosorBorde = colores.bordeGrosorDp.dp
    val estado = uiState.estado
    val enTaberna = uiState.casillaActual.tipo == TipoCasilla.TABERNA_MERCADER
    val bloqueado = uiState.eventoActivo !is EventoTablero.Ninguno || uiState.enfoqueActivo || uiState.animacionDadoActiva || uiState.moviendoFicha

    Surface(color = colores.superficie, shadowElevation = 8.dp) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = grosorBorde, color = colores.borde)
            Column(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val esPeligroCiudadela = uiState.estaEnCiudadela && uiState.esDerrotaAutomaticaPorNivel
                    Button(
                        onClick = onLanzarDadoNormal,
                        enabled = !bloqueado && estado.dadosDisponibles > 0,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (esPeligroCiudadela) colores.error else colores.primario,
                            contentColor = if (esPeligroCiudadela) colores.fondo else colores.sobrePrimario
                        ),
                        border = BorderStroke(grosorBorde, colores.acentoOro),
                        modifier = Modifier.weight(1.6f).height(48.dp)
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
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = onAbrirEnfoque,
                        enabled = !uiState.enfoqueActivo && !uiState.animacionDadoActiva && !uiState.moviendoFicha,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = colores.fondo, contentColor = colores.textoSecundario),
                        border = BorderStroke(grosorBorde, colores.borde),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(0.85f).height(48.dp)
                    ) {
                        Icon(LoreIcons.Temporizador, null, tint = colores.primario, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(loreTexto("Enfoque", "Focus"), style = MaterialTheme.typography.labelMedium, color = colores.textoPrincipal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                if (estado.dadosCargados > 0 || enTaberna) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (estado.dadosCargados > 0) {
                            OutlinedButton(
                                onClick = onLanzarDadoCargado,
                                enabled = !bloqueado,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(grosorBorde, colores.acentoOro),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(LoreIcons.Xp, null, tint = colores.acentoOro, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(loreTexto("Dado Cargado (${estado.dadosCargados})", "Loaded Die (${estado.dadosCargados})"), style = MaterialTheme.typography.labelLarge, color = colores.textoPrincipal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        if (enTaberna) {
                            OutlinedButton(
                                onClick = onAbrirTaberna,
                                enabled = !bloqueado,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(grosorBorde, colores.primario),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(LoreIcons.Taberna, null, tint = colores.primario, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(loreTexto("Abrir Taberna", "Open Tavern"), style = MaterialTheme.typography.labelLarge, color = colores.primario, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaEnfoqueActivo(titulo: String, segundosRestantes: Int, segundosTotales: Int, onCancelar: () -> Unit) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp
    val tiempoFormateado = String.format(Locale.US, "%02d:%02d", segundosRestantes / 60, segundosRestantes % 60)
    val progreso = if (segundosTotales > 0) (segundosTotales - segundosRestantes).toFloat() / segundosTotales.toFloat() else 0f

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = colores.primario),
        border = BorderStroke(grosorBorde, colores.acentoOro)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(loreTexto("SESIÓN DE ENFOQUE ACTIVA", "ACTIVE FOCUS SESSION"), style = MaterialTheme.typography.labelSmall, color = colores.acentoOro)
                    Text(titulo, style = MaterialTheme.typography.titleSmall, color = colores.sobrePrimario)
                }
                Text(tiempoFormateado, style = MaterialTheme.typography.headlineSmall, color = colores.acentoOro)
            }
            LinearProgressIndicator(
                progress = { progreso },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(6.dp)),
                color = colores.acentoOro,
                trackColor = colores.sobrePrimario.copy(alpha = 0.25f)
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onCancelar) {
                    Text(loreTexto("Abandonar bloque", "Abandon block"), style = MaterialTheme.typography.labelLarge, color = colores.acentoOro)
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
    val grosorBorde = colores.bordeGrosorDp.dp
    val vidaSegura = vidaActual.coerceIn(0, jefe.vidaMaxima)
    val progresoVida = if (jefe.vidaMaxima > 0) vidaSegura.toFloat() / jefe.vidaMaxima.toFloat() else 0f

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = colores.errorSuave),
        border = BorderStroke(grosorBorde, colores.error)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    Icon(LoreIcons.Racha, null, tint = colores.error)
                    Column {
                        Text(loreTexto("${jefe.nombre} (Nv. ${jefe.nivelRequerido})", "${jefe.nombre} (Lv. ${jefe.nivelRequerido})"), style = MaterialTheme.typography.titleSmall, color = colores.error)
                        Text(jefe.titulo, style = MaterialTheme.typography.labelSmall, color = colores.textoPrincipal)
                    }
                }
                Text("$vidaSegura / ${jefe.vidaMaxima} HP", style = MaterialTheme.typography.labelLarge, color = colores.textoPrincipal)
            }
            LinearProgressIndicator(
                progress = { progresoVida },
                modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(6.dp)),
                color = colores.error,
                trackColor = colores.borde
            )
            val (textoEstadoNivel, colorEstadoNivel) = when {
                esDerrotaAutomatica -> loreTexto("Peligro (Nv. $nivelJugador vs. Nv. ${jefe.nivelRequerido}): completa misiones antes de atacar.", "Danger (Lv. $nivelJugador vs. Lv. ${jefe.nivelRequerido}): complete quests before attacking.") to colores.error
                esCombateDificil -> loreTexto("Combate difícil (Nv. $nivelJugador vs. Nv. ${jefe.nivelRequerido}): resiste 40% del daño.", "Hard battle (Lv. $nivelJugador vs. Lv. ${jefe.nivelRequerido}): resists 40% damage.") to colores.acentoOro
                else -> loreTexto("Nivel listo (Nv. $nivelJugador vs. Nv. ${jefe.nivelRequerido}): lanza Dados para atacar.", "Level ready (Lv. $nivelJugador vs. Lv. ${jefe.nivelRequerido}): roll Dice to attack.") to colores.exito
            }
            Text(textoEstadoNivel, style = MaterialTheme.typography.labelSmall, color = colorEstadoNivel)
        }
    }
}

@Composable
private fun DialogoBifurcacion(evento: EventoTablero.ElegirBifurcacion, llavesDisponibles: Int, onElegirRuta: (Int) -> Unit) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp
    val esNocturno = LocalLorePreferencias.current.modoNocturno
    val colorAzul = if (esNocturno) ColorAzulZafiroNoche else ColorAzulZafiro

    Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficie),
            border = BorderStroke(grosorBorde + 0.5.dp, colores.primario)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(LoreIcons.Bifurcacion, null, tint = colores.primario)
                    Text(loreTexto("Elige tu Ruta", "Choose Your Path"), style = MaterialTheme.typography.titleLarge, color = colores.textoPrincipal)
                }
                Text(
                    text = textoConNegrita(
                        loreTexto("Te quedan **${evento.pasosRestantes} paso(s)**. Elige un sendero:", "You have **${evento.pasosRestantes} step(s)** left. Choose a path:"),
                        colores.textoPrincipal
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colores.textoSecundario
                )
                evento.opcionesIds.forEach { destinoId ->
                    val destino = MapaMedievalLore.obtenerCasilla(destinoId)
                    val bloqueadaPorLlave = destino.requiereLlave && llavesDisponibles <= 0
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable(enabled = !bloqueadaPorLlave) { onElegirRuta(destinoId) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (bloqueadaPorLlave) colores.borde.copy(alpha = 0.35f) else colores.fondo,
                        border = BorderStroke(grosorBorde, if (destino.requiereLlave) colorAzul else colores.primario)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(iconoTipoCasilla(destino.tipo), null, tint = colorTipoCasilla(destino.tipo), modifier = Modifier.size(20.dp))
                                Text(destino.nombre, style = MaterialTheme.typography.titleSmall, color = colores.textoPrincipal)
                            }
                            Text(destino.tipo.descripcion, style = MaterialTheme.typography.bodySmall, color = colores.textoSecundario)
                            if (destino.requiereLlave) {
                                Text(
                                    text = if (bloqueadaPorLlave) loreTexto("Bloqueada: necesitas 1 Llave (tienes 0)", "Locked: requires 1 Key (you have 0)")
                                    else loreTexto("Atajo disponible: consume 1 Llave (tienes $llavesDisponibles)", "Shortcut available: uses 1 Key (you have $llavesDisponibles)"),
                                    style = MaterialTheme.typography.labelSmall,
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
    val grosorBorde = colores.bordeGrosorDp.dp

    Dialog(onDismissRequest = onCerrar) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficie),
            border = BorderStroke(grosorBorde + 0.5.dp, colores.acentoOro)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        Icon(LoreIcons.Taberna, null, tint = colores.primario)
                        Text(nombreTaberna, style = MaterialTheme.typography.titleMedium, color = colores.textoPrincipal)
                    }
                    Surface(shape = RoundedCornerShape(8.dp), color = colores.acentoOroSuave, border = BorderStroke(1.dp, colores.acentoOro)) {
                        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(LoreIcons.Moneda, null, tint = colores.acentoOro, modifier = Modifier.size(14.dp))
                            Text("$monedasActuales", style = MaterialTheme.typography.labelMedium, color = colores.textoPrincipal)
                        }
                    }
                }

                Text(
                    text = loreTexto("Objetos tácticos para el tablero (usa tus monedas del Santuario).", "Tactical board items (uses your Sanctuary coins)."),
                    style = MaterialTheme.typography.labelSmall,
                    color = colores.textoSecundario
                )

                ItemTaberna.entries.forEach { item ->
                    val cantidadActual = when (item) {
                        ItemTaberna.ESCUDO -> escudos
                        ItemTaberna.POCION -> pociones
                        ItemTaberna.DADO_CARGADO -> dadosCargados
                    }
                    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = colores.fondo, border = BorderStroke(1.dp, colores.borde)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(loreTexto("${item.nombre} (Tienes: $cantidadActual)", "${item.nombre} (Owned: $cantidadActual)"), style = MaterialTheme.typography.labelLarge, color = colores.textoPrincipal)
                                Text(item.descripcion, style = MaterialTheme.typography.labelSmall, color = colores.textoSecundario)
                            }
                            Button(
                                onClick = { onComprar(item) },
                                enabled = monedasActuales >= item.costoMonedas,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colores.primario, contentColor = colores.sobrePrimario),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("${item.costoMonedas}", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                OutlinedButton(onClick = onCerrar, shape = RoundedCornerShape(10.dp), border = BorderStroke(grosorBorde, colores.borde), modifier = Modifier.fillMaxWidth()) {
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

    AlertDialog(
        onDismissRequest = onCerrar,
        containerColor = colores.superficie,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(LoreIcons.Racha, null, tint = colores.error)
                Text(loreTexto("${evento.jefe.nombre} • Nv. ${evento.jefe.nivelRequerido}", "${evento.jefe.nombre} • Lv. ${evento.jefe.nivelRequerido}"), style = MaterialTheme.typography.titleLarge, color = colores.error)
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
                    style = MaterialTheme.typography.bodyMedium,
                    color = colores.textoSecundario
                )
            }
        },
        confirmButton = {
            Button(onClick = onCerrar, colors = ButtonDefaults.buttonColors(containerColor = colores.error, contentColor = colores.fondo)) {
                Text(if (esPeligro) loreTexto("Entendido", "Understood") else loreTexto("Preparar Asalto", "Prepare Assault"), style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}

@Composable
private fun DialogoDerrotaPorNivel(evento: EventoTablero.DerrotaPorNivel, onCerrar: () -> Unit) {
    val colores = LocalLoreColors.current
    AlertDialog(
        onDismissRequest = onCerrar,
        containerColor = colores.superficie,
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
                        loreTexto("**${evento.jefe.nombre}** (Nv. **${evento.jefe.nivelRequerido}**) superó tu **Nivel ${evento.nivelJugador}**.", "**${evento.jefe.nombre}** (Lv. **${evento.jefe.nivelRequerido}**) overpowered your **Level ${evento.nivelJugador}**."),
                        colores.textoPrincipal
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colores.textoSecundario
                )
                Surface(shape = RoundedCornerShape(10.dp), color = colores.primarioSuave, border = BorderStroke(1.dp, colores.primario.copy(alpha = 0.5f))) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(LoreIcons.Asignatura, null, tint = colores.primario)
                        Text(
                            text = textoConNegrita(
                                loreTexto("Retrocedes a **${evento.casillaRetiradaNombre}** (**-${evento.monedasPerdidas} monedas**). Tu XP y entregas siguen intactas.", "Fall back to **${evento.casillaRetiradaNombre}** (**-${evento.monedasPerdidas} coins**). Your XP and assignments remain safe."),
                                colores.textoPrincipal
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colores.textoSecundario
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onCerrar, colors = ButtonDefaults.buttonColors(containerColor = colores.primario, contentColor = colores.sobrePrimario)) {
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
    val grosorBorde = colores.bordeGrosorDp.dp
    val esNocturno = LocalLorePreferencias.current.modoNocturno
    val colorAzul = if (esNocturno) ColorAzulZafiroNoche else ColorAzulZafiro

    val tituloEstandar = loreTexto("Bloque Estándar (25 min)", "Standard Block (25 min)")
    val tituloProfundo = loreTexto("Bloque Profundo (50 min)", "Deep Block (50 min)")
    val tituloDemo = loreTexto("Bloque Demo (10 seg)", "Demo Block (10 sec)")

    Dialog(onDismissRequest = onCerrar) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficie),
            border = BorderStroke(grosorBorde + 0.5.dp, colores.acentoOro)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(LoreIcons.Temporizador, null, tint = colores.primario)
                    Text(
                        text = if (estaEnCiudadela) loreTexto("Estudio Libre en Ciudadela", "Free Study in Citadel") else loreTexto("Estudio Libre (Opcional)", "Free Study (Optional)"),
                        style = MaterialTheme.typography.titleMedium,
                        color = colores.textoPrincipal
                    )
                }
                Text(
                    text = textoConNegrita(
                        loreTexto("Hoy llevas **$dadosGanadosHoy / ${MapaMedievalLore.TOPE_DADOS_DIARIOS}** dados diarios.", "Today you have earned **$dadosGanadosHoy / ${MapaMedievalLore.TOPE_DADOS_DIARIOS}** daily dice."),
                        colores.textoPrincipal
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colores.textoSecundario
                )

                OpcionBloqueEnfoque(tituloEstandar, loreTexto("+1 Dado • +25 monedas • 35 daño al Jefe", "+1 Die • +25 coins • 35 Boss damage"), colores.primario) {
                    onSeleccionarBloque(tituloEstandar, 25 * 60, 1, 25, false, 35)
                }
                OpcionBloqueEnfoque(tituloProfundo, loreTexto("+2 Dados • +60 monedas • +1 Escudo de Trampa • 75 daño", "+2 Dice • +60 coins • +1 Trap Shield • 75 damage"), colores.acentoOro) {
                    onSeleccionarBloque(tituloProfundo, 50 * 60, 2, 60, true, 75)
                }
                OpcionBloqueEnfoque(loreTexto("Demo de Evaluación (10 seg)", "Evaluation Demo (10 sec)"), loreTexto("Solo para demostración en vivo: +1 Dado • +15 monedas • 30 daño", "Live demo only: +1 Die • +15 coins • 30 damage"), colorAzul) {
                    onSeleccionarBloque(tituloDemo, 10, 1, 15, false, 30)
                }

                OutlinedButton(onClick = onCerrar, shape = RoundedCornerShape(10.dp), border = BorderStroke(grosorBorde, colores.borde), modifier = Modifier.fillMaxWidth()) {
                    Text(loreTexto("Cancelar", "Cancel"), style = MaterialTheme.typography.labelLarge, color = colores.textoPrincipal)
                }
            }
        }
    }
}

@Composable
private fun OpcionBloqueEnfoque(titulo: String, detalle: String, colorBorde: Color, onClick: () -> Unit) {
    val colores = LocalLoreColors.current
    Surface(modifier = Modifier.fillMaxWidth().clickable { onClick() }, shape = RoundedCornerShape(12.dp), color = colores.fondo, border = BorderStroke(colores.bordeGrosorDp.dp, colorBorde)) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleSmall, color = colores.textoPrincipal)
            Text(detalle, style = MaterialTheme.typography.labelSmall, color = colores.textoSecundario)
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
    val esNocturno = LocalLorePreferencias.current.modoNocturno
    val colorAzul = if (esNocturno) ColorAzulZafiroNoche else ColorAzulZafiro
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