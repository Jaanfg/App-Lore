package com.javierrfg.lore.screens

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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.javierrfg.lore.audio.EfectoSonidoLore
import com.javierrfg.lore.audio.LocalLoreFeedback
import com.javierrfg.lore.audio.PatronHapticoLore
import com.javierrfg.lore.ui.theme.*
import com.javierrfg.lore.viewmodel.AppUiState
import com.javierrfg.lore.viewmodel.CategoriaLogro
import com.javierrfg.lore.viewmodel.LogroTrofeo
import com.javierrfg.lore.viewmodel.RangoTrofeo
import kotlinx.coroutines.launch

private enum class FiltroRecompensa(val es: String, val en: String) {
    TODOS("Todos", "All"),
    OBTENIDOS("Obtenidos", "Unlocked"),
    FUTUROS("Futuros", "Locked"),
    TABLERO("Tablero", "Board"),
    ACADEMICO("Académico", "Academic"),
    BRONCE("Bronce", "Bronze"),
    PLATA("Plata", "Silver"),
    ORO("Oro", "Gold")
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

    var filtroActivo by remember { mutableStateOf(FiltroRecompensa.TODOS) }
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Tarjeta resumen Hero de trofeos
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = colores.primarioHero),
                    border = BorderStroke(bordeDestacado, colores.acentoOro),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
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
                            alto = 10.dp,
                            colorIndicador = colores.acentoOro,
                            colorRiel = colores.sobrePrimarioHero.copy(alpha = 0.24f)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            ResumenRangoTrofeo(
                                nombre = loreTexto("Bronce", "Bronze"),
                                obtenidos = resumen.bronceObtenidos,
                                total = resumen.bronceMeta,
                                colorTinte = LorePaletaNocturno.rangoBronce,
                                colorTexto = colores.sobrePrimarioHero
                            )
                            ResumenRangoTrofeo(
                                nombre = loreTexto("Plata", "Silver"),
                                obtenidos = resumen.plataObtenidos,
                                total = resumen.plataMeta,
                                colorTinte = LorePaletaNocturno.rangoPlata,
                                colorTexto = colores.sobrePrimarioHero
                            )
                            ResumenRangoTrofeo(
                                nombre = loreTexto("Oro", "Gold"),
                                obtenidos = resumen.oroObtenidos,
                                total = resumen.oroMeta,
                                colorTinte = LorePaletaNocturno.rangoOro,
                                colorTexto = colores.sobrePrimarioHero
                            )
                        }
                    }
                }

                // Filtros por estado, origen y rango
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(end = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(FiltroRecompensa.entries) { filtro ->
                        val seleccionado = filtroActivo == filtro
                        FilterChip(
                            selected = seleccionado,
                            onClick = {
                                filtroActivo = filtro
                                feedback.feedbackEvento(
                                    EfectoSonidoLore.CLIC_BOTON,
                                    PatronHapticoLore.LIGERO,
                                    0.55f
                                )
                            },
                            label = {
                                Text(
                                    text = loreTexto(filtro.es, filtro.en),
                                    style = MaterialTheme.typography.labelMedium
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
                    targetState = filtroActivo,
                    modifier = Modifier.weight(1f),
                    transitionSpec = {
                        if (reducirAnimaciones) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                        }
                    },
                    label = "contenidoFiltroTrofeos"
                ) { filtro ->
                    val listaMostrada = remember(listaRecompensas, filtro) {
                        when (filtro) {
                            FiltroRecompensa.OBTENIDOS -> listaRecompensas.filter { it.obtenido }
                            FiltroRecompensa.FUTUROS -> listaRecompensas.filter { !it.obtenido }
                            FiltroRecompensa.TABLERO -> listaRecompensas.filter { it.categoria == CategoriaLogro.TABLERO }
                            FiltroRecompensa.ACADEMICO -> listaRecompensas.filter { it.categoria == CategoriaLogro.ACADEMICO }
                            FiltroRecompensa.BRONCE -> listaRecompensas.filter { it.rango == RangoTrofeo.BRONCE }
                            FiltroRecompensa.PLATA -> listaRecompensas.filter { it.rango == RangoTrofeo.PLATA }
                            FiltroRecompensa.ORO -> listaRecompensas.filter { it.rango == RangoTrofeo.ORO }
                            FiltroRecompensa.TODOS -> listaRecompensas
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
                                        "Aún no tienes logros en esta categoría.",
                                        "You don't have achievements in this category yet."
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colores.textoSecundario
                                )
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
    colorTexto: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = LoreIcons.Trofeo,
            contentDescription = null,
            tint = colorTinte,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = "$nombre: $obtenidos/$total",
            style = MaterialTheme.typography.labelMedium.conNumerosTabulares(),
            color = colorTexto
        )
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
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
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Column {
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

                Spacer(modifier = Modifier.width(8.dp))

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (hito.obtenido) colorTrofeo.copy(alpha = 0.18f) else colores.borde.copy(alpha = 0.32f)
                    ) {
                        Text(
                            text = hito.rango.etiqueta.uppercase(),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hito.obtenido) colorTrofeo else colores.textoSecundario
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (esDeTablero) colores.primarioSuave else colores.acentoOroSuave
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = if (esDeTablero) LoreIcons.Dados else LoreIcons.Asignatura,
                                contentDescription = null,
                                tint = if (esDeTablero) colores.primario else colores.acentoOro,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = if (esDeTablero) {
                                    loreTexto("TABLERO", "BOARD")
                                } else {
                                    loreTexto("ACADÉMICO", "ACADEMIC")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (esDeTablero) colores.primario else colores.textoPrincipal
                            )
                        }
                    }
                }
            }

            Text(
                text = hito.premioDescripcion,
                style = MaterialTheme.typography.labelMedium,
                color = if (hito.obtenido) colorTrofeo else colores.textoSecundario
            )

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