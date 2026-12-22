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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jaanfg.lore.audio.EfectoSonidoLore
import com.jaanfg.lore.audio.LocalLoreFeedback
import com.jaanfg.lore.audio.PatronHapticoLore
import com.jaanfg.lore.model.IdiomaLore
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

private enum class CategoriaFiltroLogro(val es: String, val en: String) {
    TODAS("Todo", "All"),
    ACADEMICO("Estudio", "Study"),
    TABLERO("Tablero", "Board")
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
    val esIngles = LocalLoreIdioma.current == IdiomaLore.INGLES
    val reducirAnimaciones = LocalLorePreferencias.current.reducirAnimaciones
    val feedback = LocalLoreFeedback.current

    var estadoActivo by remember { mutableStateOf(EstadoFiltroLogro.TODOS) }
    var categoriaActiva by remember { mutableStateOf(CategoriaFiltroLogro.TODAS) }
    var rangoActivo by remember { mutableStateOf<RangoTrofeo?>(null) }

    var animacionIniciada by remember { mutableStateOf(reducirAnimaciones) }
    LaunchedEffect(Unit) { animacionIniciada = true }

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
                                text = loreTexto("Vitrina de Trofeos", "Trophy Showcase"),
                                style = MaterialTheme.typography.titleLarge,
                                color = colores.textoPrincipal
                            )
                        }
                    )
                    HorizontalDivider(thickness = bordeSutil, color = colores.borde.copy(alpha = 0.7f))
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
                // Hero Expressive (28 dp) con 3 píldoras metálicas interactivas que filtran por rango
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(LoreRadios.Hero))
                        .background(Brush.linearGradient(listOf(colores.primarioHero, colores.primarioHeroFin)))
                        .border(bordeDestacado, colores.acentoOro.copy(alpha = 0.85f), RoundedCornerShape(LoreRadios.Hero))
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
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
                                    text = loreTexto("Progreso de Logros", "Achievement Progress"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colores.sobrePrimarioHero
                                )
                            }
                            Text(
                                text = "${resumen.obtenidos} / ${resumen.total}",
                                style = MaterialTheme.typography.titleLarge.conNumerosTabulares(),
                                color = colores.acentoOro
                            )
                        }

                        BarraProgresoLore(
                            progreso = progresoTotalAnimado,
                            alto = 9.dp,
                            colorIndicador = colores.acentoOro,
                            colorRiel = colores.sobrePrimarioHero.copy(alpha = 0.24f),
                            degradadoIndicador = Brush.horizontalGradient(listOf(colores.acentoOro, LoreOroElectrico))
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ResumenRangoTrofeoInteractivo(
                                nombre = loreTexto("Bronce", "Bronze"),
                                obtenidos = resumen.bronceObtenidos,
                                total = resumen.bronceMeta,
                                colorTinte = LorePaletaNocturno.rangoBronce,
                                colorTexto = colores.sobrePrimarioHero,
                                activo = rangoActivo == RangoTrofeo.BRONCE,
                                onClick = {
                                    feedback.vibrar(PatronHapticoLore.LIGERO)
                                    rangoActivo = if (rangoActivo == RangoTrofeo.BRONCE) null else RangoTrofeo.BRONCE
                                },
                                modifier = Modifier.weight(1f)
                            )
                            ResumenRangoTrofeoInteractivo(
                                nombre = loreTexto("Plata", "Silver"),
                                obtenidos = resumen.plataObtenidos,
                                total = resumen.plataMeta,
                                colorTinte = LorePaletaNocturno.rangoPlata,
                                colorTexto = colores.sobrePrimarioHero,
                                activo = rangoActivo == RangoTrofeo.PLATA,
                                onClick = {
                                    feedback.vibrar(PatronHapticoLore.LIGERO)
                                    rangoActivo = if (rangoActivo == RangoTrofeo.PLATA) null else RangoTrofeo.PLATA
                                },
                                modifier = Modifier.weight(1f)
                            )
                            ResumenRangoTrofeoInteractivo(
                                nombre = loreTexto("Oro", "Gold"),
                                obtenidos = resumen.oroObtenidos,
                                total = resumen.oroMeta,
                                colorTinte = LorePaletaNocturno.rangoOro,
                                colorTexto = colores.sobrePrimarioHero,
                                activo = rangoActivo == RangoTrofeo.ORO,
                                onClick = {
                                    feedback.vibrar(PatronHapticoLore.LIGERO)
                                    rangoActivo = if (rangoActivo == RangoTrofeo.ORO) null else RangoTrofeo.ORO
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text(
                            text = if (rangoActivo == null) {
                                loreTexto("Toca Bronce, Plata u Oro para filtrar por metal.", "Tap Bronze, Silver, or Gold to filter by tier.")
                            } else {
                                loreTexto("Filtrando por ${rangoActivo!!.etiqueta} · Toca de nuevo para ver todos", "Filtering by ${rangoActivo!!.etiqueta} · Tap again to clear")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = colores.sobrePrimarioHero.copy(alpha = 0.78f)
                        )
                    }
                }

                // 1. Connected Button Group de Estado
                LoreConnectedButtonGroup(
                    opciones = EstadoFiltroLogro.entries,
                    seleccionada = estadoActivo,
                    etiqueta = { estado -> if (esIngles) estado.en else estado.es },
                    onSeleccionar = { estado ->
                        estadoActivo = estado
                        feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.LIGERO, 0.5f)
                    },
                    colorActivoFondo = colores.primarioHero,
                    colorActivoTexto = colores.sobrePrimarioHero
                )

                // 2. Fila única y limpia de categoría (sin repetir metales)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoriaFiltroLogro.entries.forEach { cat ->
                        val seleccionada = categoriaActiva == cat
                        FilterChip(
                            selected = seleccionada,
                            onClick = {
                                categoriaActiva = cat
                                feedback.vibrar(PatronHapticoLore.LIGERO)
                            },
                            shape = CircleShape,
                            label = {
                                Text(
                                    text = loreTexto(cat.es, cat.en),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (seleccionada) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = colores.superficie,
                                labelColor = colores.textoPrincipal,
                                selectedContainerColor = colores.primarioSuave,
                                selectedLabelColor = colores.primario
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = seleccionada,
                                borderColor = colores.borde.copy(alpha = 0.7f),
                                selectedBorderColor = colores.primario,
                                borderWidth = bordeSutil,
                                selectedBorderWidth = 1.5.dp
                            )
                        )
                    }
                }

                AnimatedContent(
                    targetState = Triple(estadoActivo, categoriaActiva, rangoActivo),
                    modifier = Modifier.weight(1f),
                    transitionSpec = {
                        if (reducirAnimaciones) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                        }
                    },
                    label = "contenidoFiltroTrofeos"
                ) { (estado, categoria, rango) ->
                    val listaMostrada = remember(listaRecompensas, estado, categoria, rango) {
                        listaRecompensas.filter { logro ->
                            val cumpleEstado = when (estado) {
                                EstadoFiltroLogro.TODOS -> true
                                EstadoFiltroLogro.OBTENIDOS -> logro.obtenido
                                EstadoFiltroLogro.PENDIENTES -> !logro.obtenido
                            }
                            val cumpleCategoria = when (categoria) {
                                CategoriaFiltroLogro.TODAS -> true
                                CategoriaFiltroLogro.ACADEMICO -> logro.categoria == CategoriaLogro.ACADEMICO
                                CategoriaFiltroLogro.TABLERO -> logro.categoria == CategoriaLogro.TABLERO
                            }
                            val cumpleRango = rango == null || logro.rango == rango
                            cumpleEstado && cumpleCategoria && cumpleRango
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
                                    shape = CircleShape,
                                    color = colores.acentoOroSuave,
                                    border = BorderStroke(bordeSutil, colores.acentoOro)
                                ) {
                                    Icon(
                                        imageVector = LoreIcons.Trofeo,
                                        contentDescription = null,
                                        tint = colores.acentoOro,
                                        modifier = Modifier.padding(14.dp).size(28.dp)
                                    )
                                }
                                Text(
                                    text = loreTexto(
                                        "No hay trofeos con esos filtros.",
                                        "No trophies match those filters."
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colores.textoSecundario
                                )
                                TextButton(
                                    onClick = {
                                        estadoActivo = EstadoFiltroLogro.TODOS
                                        categoriaActiva = CategoriaFiltroLogro.TODAS
                                        rangoActivo = null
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
                            contentPadding = PaddingValues(bottom = 20.dp)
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
private fun ResumenRangoTrofeoInteractivo(
    nombre: String,
    obtenidos: Int,
    total: Int,
    colorTinte: Color,
    colorTexto: Color,
    activo: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = CircleShape,
        color = if (activo) colorTinte.copy(alpha = 0.28f) else colorTexto.copy(alpha = 0.11f),
        border = if (activo) BorderStroke(1.5.dp, colorTinte) else BorderStroke(1.dp, colorTexto.copy(alpha = 0.18f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 7.dp),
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
                fontWeight = if (activo) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = colorTexto,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun iconoDeLogro(hito: LogroTrofeo): ImageVector {
    val t = "${hito.id} ${hito.titulo} ${hito.requisito}".lowercase()
    return when {
        t.contains("racha") || t.contains("días") || t.contains("fuego") -> LoreIcons.Racha
        t.contains("cofre") -> LoreIcons.Cofre
        t.contains("jefe") || t.contains("duelo") || t.contains("combate") -> LoreIcons.EspadaRaid
        t.contains("dado") || t.contains("tablero") || t.contains("bioma") || t.contains("campaña") -> LoreIcons.Dados
        t.contains("puerta") || t.contains("llave") -> LoreIcons.Llave
        t.contains("nivel") || t.contains("xp") -> LoreIcons.Estrellas
        hito.categoria == CategoriaLogro.TABLERO -> LoreIcons.Tablero
        else -> LoreIcons.Trofeo
    }
}

@Composable
private fun TarjetaRecompensa(
    hito: LogroTrofeo,
    reducirAnimaciones: Boolean
) {
    val colores = LocalLoreColors.current
    val feedback = LocalLoreFeedback.current
    val scope = rememberCoroutineScope()

    var barraIniciada by remember(hito.id) { mutableStateOf(reducirAnimaciones) }
    LaunchedEffect(hito.id) { barraIniciada = true }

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
    val iconoReal = remember(hito.id, hito.categoria) { iconoDeLogro(hito) }

    LoreExpressiveCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(LoreRadios.Tarjeta))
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
        colorFondo = if (hito.obtenido) colores.superficie else colores.superficie,
        destacada = hito.obtenido,
        colorBordeDestacado = colorTrofeo,
        elevacion = if (hito.obtenido) 2.dp else 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Medalla con el ícono real de la hazaña + micro-candado si está bloqueada
                Box(modifier = Modifier.size(50.dp).scale(escalaTrofeo.value)) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(
                                if (hito.obtenido) colorTrofeo.copy(alpha = 0.22f)
                                else colorTrofeo.copy(alpha = 0.10f)
                            )
                            .border(
                                width = if (hito.obtenido) 2.dp else 1.dp,
                                color = if (hito.obtenido) colorTrofeo else colorTrofeo.copy(alpha = 0.35f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = iconoReal,
                            contentDescription = loreTexto(
                                "Trofeo de ${hito.rango.etiqueta}",
                                "${hito.rango.etiqueta} trophy"
                            ),
                            tint = if (hito.obtenido) colorTrofeo else colorTrofeo.copy(alpha = 0.55f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    if (!hito.obtenido) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(19.dp)
                                .clip(CircleShape)
                                .background(colores.superficieElevada)
                                .border(1.dp, colores.borde, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = LoreIcons.Bloqueado,
                                contentDescription = null,
                                tint = colores.textoSecundario,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val etiquetaCategoria = if (esDeTablero) {
                        loreTexto("Tablero", "Board")
                    } else {
                        loreTexto("Estudio", "Study")
                    }
                    Text(
                        text = "${hito.rango.etiqueta.uppercase()} · ${etiquetaCategoria.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (hito.obtenido) colorTrofeo else colorTrofeo.copy(alpha = 0.75f)
                    )
                    Text(
                        text = hito.titulo,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = colores.textoPrincipal,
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

            // Chip explícito del premio/título desbloqueable
            if (hito.premioDescripcion.isNotBlank() && !hito.premioDescripcion.equals(hito.requisito, ignoreCase = true)) {
                Surface(
                    shape = CircleShape,
                    color = if (hito.obtenido) colorTrofeo.copy(alpha = 0.16f) else colores.superficieSutil,
                    border = BorderStroke(
                        1.dp,
                        if (hito.obtenido) colorTrofeo.copy(alpha = 0.5f) else colores.borde.copy(alpha = 0.6f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = LoreIcons.InsigniaNivel,
                            contentDescription = null,
                            tint = if (hito.obtenido) colorTrofeo else colores.textoSecundario,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = hito.premioDescripcion,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (hito.obtenido) colorTrofeo else colores.textoSecundario,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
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
                    colorRiel = colores.borde.copy(alpha = 0.45f)
                )

                val progresoMostrado = hito.progresoActual.coerceAtMost(hito.meta)
                if (hito.obtenido) {
                    Icon(
                        imageVector = LoreIcons.Completado,
                        contentDescription = loreTexto("Completado", "Completed"),
                        tint = colores.exito,
                        modifier = Modifier.size(19.dp)
                    )
                } else {
                    Text(
                        text = "$progresoMostrado / ${hito.meta}",
                        style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                        fontWeight = FontWeight.Bold,
                        color = colores.textoSecundario
                    )
                }
            }
        }
    }
}