package com.jaanfg.lore.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jaanfg.lore.audio.EfectoSonidoLore
import com.jaanfg.lore.audio.LocalLoreFeedback
import com.jaanfg.lore.audio.PatronHapticoLore
import com.jaanfg.lore.ui.theme.*
import com.jaanfg.lore.viewmodel.AppUiState
import com.jaanfg.lore.viewmodel.CategoriaLogro
import com.jaanfg.lore.viewmodel.LogroTrofeo
import com.jaanfg.lore.viewmodel.RangoTrofeo
import kotlinx.coroutines.launch

private enum class EstadoFiltroLogro(val es: String, val en: String) {
    TODOS("Todos", "All"),
    OBTENIDOS("Obtenidos", "Unlocked"),
    PENDIENTES("Pendientes", "Locked")
}

private enum class FiltroSecundarioLogro(val es: String, val en: String) {
    TODOS("Todo", "Any"),
    ACADEMICO("Académico", "Academic"),
    TABLERO("Tablero", "Board"),
    ORO("Oro", "Gold"),
    PLATA("Plata", "Silver"),
    BRONCE("Bronce", "Bronze")
}

private data class ResumenTrofeos(
    val total: Int,
    val obtenidos: Int,
    val bronceObtenidos: Int,
    val bronceMeta: Int,
    val plataObtenidos: Int,
    val plataMeta: Int,
    val oroObtenidos: Int,
    val oroMeta: Int
) {
    val progresoTotal: Float
        get() = if (total > 0) obtenidos.toFloat() / total.toFloat() else 0f
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecompensasScreen(
    uiState: AppUiState,
    onVolver: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val reducirAnimaciones = LocalLorePreferencias.current.reducirAnimaciones
    val feedback = LocalLoreFeedback.current

    var estadoActivo by remember { mutableStateOf(EstadoFiltroLogro.TODOS) }
    var filtroSecundario by remember { mutableStateOf(FiltroSecundarioLogro.TODOS) }
    var animacionIniciada by remember { mutableStateOf(reducirAnimaciones) }
    LaunchedEffect(Unit) {
        animacionIniciada = true
    }

    val listaRecompensas = uiState.logros
    val resumen = remember(listaRecompensas) {
        var obtenidos = 0
        var bronceObt = 0
        var bronceMeta = 0
        var plataObt = 0
        var plataMeta = 0
        var oroObt = 0
        var oroMeta = 0

        for (logro in listaRecompensas) {
            if (logro.obtenido) obtenidos++
            when (logro.rango) {
                RangoTrofeo.BRONCE -> {
                    bronceMeta++
                    if (logro.obtenido) bronceObt++
                }
                RangoTrofeo.PLATA -> {
                    plataMeta++
                    if (logro.obtenido) plataObt++
                }
                RangoTrofeo.ORO -> {
                    oroMeta++
                    if (logro.obtenido) oroObt++
                }
            }
        }

        ResumenTrofeos(
            total = listaRecompensas.size,
            obtenidos = obtenidos,
            bronceObtenidos = bronceObt,
            bronceMeta = bronceMeta,
            plataObtenidos = plataObt,
            plataMeta = plataMeta,
            oroObtenidos = oroObt,
            oroMeta = oroMeta
        )
    }

    val progresoTotalAnimado by animateFloatAsState(
        targetValue = if (animacionIniciada || reducirAnimaciones) resumen.progresoTotal.coerceIn(0f, 1f) else 0f,
        animationSpec = if (reducirAnimaciones) snap() else tween(700, easing = FastOutSlowInEasing),
        label = "progresoTotalTrofeos"
    )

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
                                Icon(
                                    imageVector = LoreIcons.Volver,
                                    contentDescription = loreTexto("Volver", "Back"),
                                    tint = colores.primario
                                )
                            }
                        },
                        title = {
                            Text(
                                text = loreTexto("Logros", "Achievements"),
                                style = MaterialTheme.typography.titleLarge,
                                color = colores.textoPrincipal
                            )
                        }
                    )
                    HorizontalDivider(thickness = bordeSutil, color = colores.borde)
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Tarjeta resumen Hero de trofeos
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = colores.primarioHero),
                    border = BorderStroke(bordeDestacado, colores.acentoOro),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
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
                                    imageVector = LoreIcons.Trofeo,
                                    contentDescription = null,
                                    tint = colores.acentoOro,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = loreTexto("Vitrina de Trofeos", "Trophy Showcase"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colores.sobrePrimarioHero
                                )
                            }
                            Text(
                                text = "${resumen.obtenidos} / ${resumen.total}",
                                style = MaterialTheme.typography.titleMedium.conNumerosTabulares(),
                                color = colores.acentoOro
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        BarraProgresoLore(
                            progreso = progresoTotalAnimado,
                            alto = 9.dp,
                            colorIndicador = colores.acentoOro,
                            colorRiel = colores.sobrePrimarioHero.copy(alpha = 0.24f)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ResumenRangoTrofeo(
                                nombre = loreTexto("Bronce", "Bronze"),
                                obtenidos = resumen.bronceObtenidos,
                                total = resumen.bronceMeta,
                                colorTinte = LorePaletaNocturno.rangoBronce,
                                colorTexto = colores.sobrePrimarioHero,
                                modifier = Modifier.weight(1f)
                            )
                            ResumenRangoTrofeo(
                                nombre = loreTexto("Plata", "Silver"),
                                obtenidos = resumen.plataObtenidos,
                                total = resumen.plataMeta,
                                colorTinte = LorePaletaNocturno.rangoPlata,
                                colorTexto = colores.sobrePrimarioHero,
                                modifier = Modifier.weight(1f)
                            )
                            ResumenRangoTrofeo(
                                nombre = loreTexto("Oro", "Gold"),
                                obtenidos = resumen.oroObtenidos,
                                total = resumen.oroMeta,
                                colorTinte = LorePaletaNocturno.rangoOro,
                                colorTexto = colores.sobrePrimarioHero,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 1. Selector segmentado de Estado (nunca se recorta)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(13.dp),
                    color = colores.superficieSutil,
                    border = BorderStroke(bordeSutil, colores.borde)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        EstadoFiltroLogro.entries.forEach { estado ->
                            val seleccionado = estadoActivo == estado
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (seleccionado) colores.primarioHero else Color.Transparent)
                                    .then(
                                        if (seleccionado) {
                                            Modifier.border(1.dp, colores.acentoOro, RoundedCornerShape(10.dp))
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable {
                                        estadoActivo = estado
                                        feedback.feedbackEvento(
                                            EfectoSonidoLore.CLIC_BOTON,
                                            PatronHapticoLore.LIGERO,
                                            0.5f
                                        )
                                    }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = loreTexto(estado.es, estado.en),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Medium,
                                    color = if (seleccionado) colores.sobrePrimarioHero else colores.textoSecundario,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // 2. Chips combinables de Origen / Rango sin cortes
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(FiltroSecundarioLogro.entries, key = { it.name }) { filtro ->
                        val seleccionado = filtroSecundario == filtro
                        FilterChip(
                            selected = seleccionado,
                            onClick = {
                                filtroSecundario = filtro
                                feedback.feedbackEvento(
                                    EfectoSonidoLore.CLIC_BOTON,
                                    PatronHapticoLore.LIGERO,
                                    0.5f
                                )
                            },
                            label = {
                                Text(
                                    text = loreTexto(filtro.es, filtro.en),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = colores.superficie,
                                labelColor = colores.textoPrincipal,
                                selectedContainerColor = colores.primarioHero,
                                selectedLabelColor = colores.sobrePrimarioHero
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = seleccionado,
                                borderColor = colores.borde,
                                selectedBorderColor = colores.acentoOro,
                                borderWidth = bordeSutil,
                                selectedBorderWidth = bordeDestacado
                            )
                        )
                    }
                }

                AnimatedContent(
                    targetState = Pair(estadoActivo, filtroSecundario),
                    modifier = Modifier.weight(1f),
                    transitionSpec = {
                        if (reducirAnimaciones) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                        }
                    },
                    label = "contenidoFiltroTrofeos"
                ) { (estado, secundario) ->
                    val listaMostrada = remember(listaRecompensas, estado, secundario) {
                        listaRecompensas.filter { logro ->
                            val cumpleEstado = when (estado) {
                                EstadoFiltroLogro.TODOS -> true
                                EstadoFiltroLogro.OBTENIDOS -> logro.obtenido
                                EstadoFiltroLogro.PENDIENTES -> !logro.obtenido
                            }
                            val cumpleSecundario = when (secundario) {
                                FiltroSecundarioLogro.TODOS -> true
                                FiltroSecundarioLogro.ACADEMICO -> logro.categoria == CategoriaLogro.ACADEMICO
                                FiltroSecundarioLogro.TABLERO -> logro.categoria == CategoriaLogro.TABLERO
                                FiltroSecundarioLogro.ORO -> logro.rango == RangoTrofeo.ORO
                                FiltroSecundarioLogro.PLATA -> logro.rango == RangoTrofeo.PLATA
                                FiltroSecundarioLogro.BRONCE -> logro.rango == RangoTrofeo.BRONCE
                            }
                            cumpleEstado && cumpleSecundario
                        }
                    }

                    if (listaMostrada.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = colores.acentoOroSuave,
                                    border = BorderStroke(bordeSutil, colores.acentoOro)
                                ) {
                                    Icon(
                                        imageVector = LoreIcons.Trofeo,
                                        contentDescription = null,
                                        tint = colores.acentoOro,
                                        modifier = Modifier
                                            .padding(12.dp)
                                            .size(28.dp)
                                    )
                                }
                                Text(
                                    text = loreTexto(
                                        "No hay logros con esos filtros.",
                                        "No achievements match those filters."
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colores.textoSecundario
                                )
                                TextButton(
                                    onClick = {
                                        estadoActivo = EstadoFiltroLogro.TODOS
                                        filtroSecundario = FiltroSecundarioLogro.TODOS
                                    }
                                ) {
                                    Text(
                                        text = loreTexto("Ver todos", "Show all"),
                                        color = colores.primario,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 16.dp)
                        ) {
                            items(listaMostrada, key = { it.id }) { hito ->
                                TarjetaRecompensa(
                                    hito = hito,
                                    reducirAnimaciones = reducirAnimaciones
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
private fun ResumenRangoTrofeo(
    nombre: String,
    obtenidos: Int,
    total: Int,
    colorTinte: Color,
    colorTexto: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = colorTexto.copy(alpha = 0.10f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = LoreIcons.Trofeo,
                contentDescription = null,
                tint = colorTinte,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "$nombre $obtenidos/$total",
                style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                color = colorTexto,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TarjetaRecompensa(
    hito: LogroTrofeo,
    reducirAnimaciones: Boolean
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val feedback = LocalLoreFeedback.current
    val scope = rememberCoroutineScope()

    var barraIniciada by remember(hito.id) { mutableStateOf(reducirAnimaciones) }
    LaunchedEffect(hito.id) {
        barraIniciada = true
    }

    val progresoAnimado by animateFloatAsState(
        targetValue = if (barraIniciada || reducirAnimaciones) hito.porcentaje.coerceIn(0f, 1f) else 0f,
        animationSpec = if (reducirAnimaciones) snap() else tween(550, easing = FastOutSlowInEasing),
        label = "progresoTrofeo_${hito.id}"
    )

    val escalaTrofeo = remember(hito.id) { Animatable(1f) }

    val colorTrofeo = when (hito.rango) {
        RangoTrofeo.BRONCE -> colores.rangoBronce
        RangoTrofeo.PLATA -> colores.rangoPlata
        RangoTrofeo.ORO -> colores.rangoOro
    }
    val esDeTablero = hito.categoria == CategoriaLogro.TABLERO
    val colorContenedor = if (hito.obtenido) colores.superficie else colores.superficieSutil

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable {
                if (hito.obtenido) {
                    feedback.feedbackEvento(EfectoSonidoLore.TROFEO, PatronHapticoLore.EXITO)
                    if (!reducirAnimaciones) {
                        scope.launch {
                            escalaTrofeo.snapTo(1f)
                            escalaTrofeo.animateTo(
                                targetValue = 1.22f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                            escalaTrofeo.animateTo(1f, animationSpec = tween(180))
                        }
                    }
                } else {
                    feedback.vibrar(PatronHapticoLore.LIGERO)
                }
            },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colorContenedor),
        border = BorderStroke(
            width = if (hito.obtenido) bordeDestacado else bordeSutil,
            color = if (hito.obtenido) colorTrofeo else colores.borde
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (hito.obtenido) 2.dp else 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .scale(escalaTrofeo.value)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (hito.obtenido) colorTrofeo.copy(alpha = 0.18f)
                            else colores.borde.copy(alpha = 0.35f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (hito.obtenido) LoreIcons.Trofeo else LoreIcons.Bloqueado,
                        contentDescription = loreTexto(
                            "Trofeo de ${hito.rango.etiqueta}",
                            "${hito.rango.etiqueta} trophy"
                        ),
                        tint = if (hito.obtenido) colorTrofeo else colores.textoSecundario.copy(alpha = 0.75f),
                        modifier = Modifier.size(25.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val etiquetaCategoria = if (esDeTablero) {
                        loreTexto("Tablero", "Board")
                    } else {
                        loreTexto("Académico", "Academic")
                    }
                    Text(
                        text = "${hito.rango.etiqueta.uppercase()} · ${etiquetaCategoria.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (hito.obtenido) colorTrofeo else colores.textoSecundario
                    )
                    Text(
                        text = hito.titulo,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (hito.obtenido) colores.textoPrincipal else colores.textoPrincipal.copy(alpha = 0.85f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = hito.requisito,
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.textoSecundario
                    )
                }
            }

            if (hito.premioDescripcion.isNotBlank() && !hito.premioDescripcion.equals(hito.requisito, ignoreCase = true)) {
                Text(
                    text = hito.premioDescripcion,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (hito.obtenido) colorTrofeo else colores.textoSecundario
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BarraProgresoLore(
                    progreso = progresoAnimado,
                    modifier = Modifier.weight(1f),
                    alto = 8.dp,
                    colorIndicador = if (hito.obtenido) colorTrofeo else colores.primario,
                    colorRiel = colores.borde.copy(alpha = 0.65f)
                )

                val progresoMostrado = hito.progresoActual.coerceAtMost(hito.meta)
                if (hito.obtenido) {
                    Icon(
                        imageVector = LoreIcons.Completado,
                        contentDescription = loreTexto("Completado", "Completed"),
                        tint = colores.exito,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text(
                        text = "$progresoMostrado / ${hito.meta}",
                        style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                        color = colores.textoSecundario
                    )
                }
            }
        }
    }
}