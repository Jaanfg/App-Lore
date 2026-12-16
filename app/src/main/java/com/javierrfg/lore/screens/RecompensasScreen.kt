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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecompensasScreen(
    uiState: AppUiState,
    onVolver: () -> Unit
) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp
    val preferencias = LocalLorePreferencias.current
    val esNocturno = preferencias.modoNocturno
    val reducirAnimaciones = preferencias.reducirAnimaciones
    val feedback = LocalLoreFeedback.current

    var filtroActivo by remember { mutableStateOf(FiltroRecompensa.TODOS) }
    var animacionIniciada by remember { mutableStateOf(reducirAnimaciones) }
    LaunchedEffect(Unit) {
        animacionIniciada = true
    }

    val listaRecompensas = uiState.logros
    val totalObtenidas = listaRecompensas.count { it.obtenido }
    val totalBronce = listaRecompensas.count { it.rango == RangoTrofeo.BRONCE && it.obtenido }
    val metaBronce = listaRecompensas.count { it.rango == RangoTrofeo.BRONCE }
    val totalPlata = listaRecompensas.count { it.rango == RangoTrofeo.PLATA && it.obtenido }
    val metaPlata = listaRecompensas.count { it.rango == RangoTrofeo.PLATA }
    val totalOro = listaRecompensas.count { it.rango == RangoTrofeo.ORO && it.obtenido }
    val metaOro = listaRecompensas.count { it.rango == RangoTrofeo.ORO }

    val progresoTotal = if (listaRecompensas.isNotEmpty()) {
        totalObtenidas.toFloat() / listaRecompensas.size.toFloat()
    } else 0f

    val progresoTotalAnimado by animateFloatAsState(
        targetValue = if (animacionIniciada || reducirAnimaciones) progresoTotal.coerceIn(0f, 1f) else 0f,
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
                    HorizontalDivider(thickness = grosorBorde, color = colores.borde)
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
                // Tarjeta resumen de trofeos
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = colores.primario),
                    border = BorderStroke(2.dp, colores.acentoOro)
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
                                    color = colores.sobrePrimario
                                )
                            }
                            Text(
                                text = "$totalObtenidas / ${listaRecompensas.size}",
                                style = MaterialTheme.typography.titleMedium,
                                color = colores.acentoOro
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        LinearProgressIndicator(
                            progress = { progresoTotalAnimado },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(6.dp)),
                            color = colores.acentoOro,
                            trackColor = colores.sobrePrimario.copy(alpha = 0.25f)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            ResumenRangoTrofeo(
                                nombre = loreTexto("Bronce", "Bronze"),
                                obtenidos = totalBronce,
                                total = metaBronce,
                                colorTinte = Color(0xFFF59E0B),
                                colorTexto = colores.sobrePrimario
                            )
                            ResumenRangoTrofeo(
                                nombre = loreTexto("Plata", "Silver"),
                                obtenidos = totalPlata,
                                total = metaPlata,
                                colorTinte = Color(0xFFE2E8F0),
                                colorTexto = colores.sobrePrimario
                            )
                            ResumenRangoTrofeo(
                                nombre = loreTexto("Oro", "Gold"),
                                obtenidos = totalOro,
                                total = metaOro,
                                colorTinte = Color(0xFFFDE047),
                                colorTexto = colores.sobrePrimario
                            )
                        }
                    }
                }

                // Filtros por estado, origen y rango
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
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
                                selectedContainerColor = colores.primario,
                                selectedLabelColor = colores.sobrePrimario
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = seleccionado,
                                borderColor = colores.borde,
                                selectedBorderColor = colores.acentoOro,
                                borderWidth = grosorBorde,
                                selectedBorderWidth = grosorBorde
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
                    val listaMostrada = when (filtro) {
                        FiltroRecompensa.OBTENIDOS -> listaRecompensas.filter { it.obtenido }
                        FiltroRecompensa.FUTUROS -> listaRecompensas.filter { !it.obtenido }
                        FiltroRecompensa.TABLERO -> listaRecompensas.filter { it.categoria == CategoriaLogro.TABLERO }
                        FiltroRecompensa.ACADEMICO -> listaRecompensas.filter { it.categoria == CategoriaLogro.ACADEMICO }
                        FiltroRecompensa.BRONCE -> listaRecompensas.filter { it.rango == RangoTrofeo.BRONCE }
                        FiltroRecompensa.PLATA -> listaRecompensas.filter { it.rango == RangoTrofeo.PLATA }
                        FiltroRecompensa.ORO -> listaRecompensas.filter { it.rango == RangoTrofeo.ORO }
                        FiltroRecompensa.TODOS -> listaRecompensas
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
                                    border = BorderStroke(1.dp, colores.acentoOro)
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
                                    esNocturno = esNocturno,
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
            style = MaterialTheme.typography.labelMedium,
            color = colorTexto
        )
    }
}

@Composable
private fun TarjetaRecompensa(
    hito: LogroTrofeo,
    esNocturno: Boolean,
    reducirAnimaciones: Boolean
) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp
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

    val escalaTrofeo = remember { Animatable(1f) }

    val colorTrofeo = when (hito.rango) {
        RangoTrofeo.BRONCE -> if (esNocturno) Color(0xFFE09F5A) else RankBronze
        RangoTrofeo.PLATA -> if (esNocturno) Color(0xFFCBD5E1) else RankSilver
        RangoTrofeo.ORO -> colores.acentoOro
    }
    val esDeTablero = hito.categoria == CategoriaLogro.TABLERO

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
        colors = CardDefaults.cardColors(containerColor = colores.superficie),
        border = BorderStroke(
            width = if (hito.obtenido) (grosorBorde + 0.5.dp) else grosorBorde,
            color = if (hito.obtenido) colorTrofeo else colores.borde
        )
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
                            tint = if (hito.obtenido) colorTrofeo else colores.textoSecundario,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Column {
                        Text(
                            text = hito.titulo,
                            style = MaterialTheme.typography.titleSmall,
                            color = colores.textoPrincipal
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
                        color = colorTrofeo.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = hito.rango.etiqueta.uppercase(),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = colorTrofeo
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
                LinearProgressIndicator(
                    progress = { progresoAnimado },
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(6.dp)),
                    color = if (hito.obtenido) colorTrofeo else colores.primario,
                    trackColor = colores.borde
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
                        style = MaterialTheme.typography.labelSmall,
                        color = colores.textoSecundario
                    )
                }
            }
        }
    }
}