package com.jaanfg.lore.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jaanfg.lore.audio.EfectoSonidoLore
import com.jaanfg.lore.audio.LocalLoreFeedback
import com.jaanfg.lore.audio.PatronHapticoLore
import com.jaanfg.lore.components.ItemCard
import com.jaanfg.lore.model.IdiomaLore
import com.jaanfg.lore.notifications.FechasMisionesHelper
import com.jaanfg.lore.ui.theme.*
import com.jaanfg.lore.viewmodel.AppUiState

private enum class EstadoFiltroMision(val clave: String, val es: String, val en: String) {
    TODAS("Todas", "Todas", "All"),
    PENDIENTES("Pendientes", "Pendientes", "Pending"),
    COMPLETADAS("Completadas", "Hechas", "Done")
}

private enum class RangoFiltroMision(val clave: String, val es: String, val en: String) {
    TODOS("Todos", "Todos", "All"),
    ORO("Oro", "Oro", "Gold"),
    PLATA("Plata", "Plata", "Silver"),
    BRONCE("Bronce", "Bronce", "Bronze")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListadoScreen(
    uiState: AppUiState,
    onBuscarCambio: (String) -> Unit,
    onFiltroSeleccionado: (String) -> Unit,
    onSeleccionarMision: (Int) -> Unit,
    onIrAFormulario: () -> Unit,
    onIrAAsignaturas: () -> Unit = {},
    onVolver: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val esIngles = LocalLoreIdioma.current == IdiomaLore.INGLES
    val feedback = LocalLoreFeedback.current
    val focusManager = LocalFocusManager.current

    var estadoActivo by remember {
        mutableStateOf(
            when (uiState.filtroSeleccionado) {
                "Pendientes" -> EstadoFiltroMision.PENDIENTES
                "Completadas" -> EstadoFiltroMision.COMPLETADAS
                else -> EstadoFiltroMision.TODAS
            }
        )
    }
    var rangoActivo by remember {
        mutableStateOf(
            when (uiState.filtroSeleccionado) {
                "Oro" -> RangoFiltroMision.ORO
                "Plata" -> RangoFiltroMision.PLATA
                "Bronce" -> RangoFiltroMision.BRONCE
                else -> RangoFiltroMision.TODOS
            }
        )
    }

    val misionesMostradas = remember(uiState.misiones, uiState.textoBusqueda, estadoActivo, rangoActivo) {
        val consulta = uiState.textoBusqueda.trim()
        uiState.misiones.filter { mision ->
            val cumpleEstado = when (estadoActivo) {
                EstadoFiltroMision.TODAS -> true
                EstadoFiltroMision.PENDIENTES -> !mision.completada
                EstadoFiltroMision.COMPLETADAS -> mision.completada
            }
            val cumpleRango = when (rangoActivo) {
                RangoFiltroMision.TODOS -> true
                RangoFiltroMision.ORO -> mision.dificultad.contains("Oro", ignoreCase = true)
                RangoFiltroMision.PLATA -> mision.dificultad.contains("Plata", ignoreCase = true)
                RangoFiltroMision.BRONCE -> mision.dificultad.contains("Bronce", ignoreCase = true)
            }
            val cumpleBusqueda = consulta.isBlank() ||
                    mision.titulo.contains(consulta, ignoreCase = true) ||
                    mision.asignatura.contains(consulta, ignoreCase = true) ||
                    mision.descripcion.contains(consulta, ignoreCase = true)
            cumpleEstado && cumpleRango && cumpleBusqueda
        }
    }

    val totalTodas = uiState.misiones.size
    val totalPendientes = remember(uiState.misiones) { uiState.misiones.count { !it.completada } }
    val totalCompletadas = totalTodas - totalPendientes
    val sinMisionesRegistradas = uiState.misiones.isEmpty()

    val misionesAtrasadas = remember(uiState.misiones) {
        uiState.misiones.filter { !it.completada && FechasMisionesHelper.estaAtrasada(it.fechaEntrega) }
    }
    var alertaMostradaEstaVisita by remember { mutableStateOf(false) }
    var mostrarAlertaAtrasadas by remember { mutableStateOf(false) }

    LaunchedEffect(misionesAtrasadas.size) {
        if (misionesAtrasadas.isNotEmpty() && !alertaMostradaEstaVisita) {
            mostrarAlertaAtrasadas = true
            alertaMostradaEstaVisita = true
        }
    }

    if (mostrarAlertaAtrasadas && misionesAtrasadas.isNotEmpty()) {
        val resumenAtrasadas = lorePlural(
            cantidad = misionesAtrasadas.size,
            singularEs = "misión atrasada",
            pluralEs = "misiones atrasadas",
            singularEn = "overdue quest",
            pluralEn = "overdue quests"
        )
        AlertDialog(
            onDismissRequest = { mostrarAlertaAtrasadas = false },
            shape = RoundedCornerShape(LoreRadios.Hero),
            containerColor = colores.superficieElevada,
            icon = {
                Icon(
                    imageVector = LoreIcons.Advertencia,
                    contentDescription = loreTexto("Alerta", "Alert"),
                    tint = colores.rachaLlama,
                    modifier = Modifier.size(34.dp)
                )
            },
            title = {
                Text(
                    text = loreTexto("Misiones atrasadas", "Overdue Quests"),
                    style = MaterialTheme.typography.titleLarge,
                    color = colores.textoPrincipal,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = loreTexto(
                            "Tienes $resumenAtrasadas por cumplir.",
                            "You have $resumenAtrasadas pending."
                        ),
                        style = MaterialTheme.typography.bodyMedium.conNumerosTabulares(),
                        color = colores.textoPrincipal
                    )

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(LoreRadios.Campo),
                        color = colores.rachaLlamaSuave,
                        border = BorderStroke(1.dp, colores.rachaLlama.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            misionesAtrasadas.take(3).forEach { mision ->
                                Text(
                                    text = "• ${mision.titulo} (${mision.fechaEntrega})",
                                    style = MaterialTheme.typography.bodySmall.conNumerosTabulares(),
                                    fontWeight = FontWeight.Bold,
                                    color = colores.rachaLlama
                                )
                            }
                            if (misionesAtrasadas.size > 3) {
                                Text(
                                    text = loreTexto(
                                        "y ${misionesAtrasadas.size - 3} más...",
                                        "and ${misionesAtrasadas.size - 3} more..."
                                    ),
                                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                    color = colores.rachaLlama
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                LoreExpressivePrimaryButton(
                    texto = loreTexto("Entendido", "Got it"),
                    altura = 44.dp,
                    onClick = { mostrarAlertaAtrasadas = false }
                )
            }
        )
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
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = loreTexto("Misiones", "Quests"),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = colores.textoPrincipal
                                )
                                if (totalPendientes > 0) {
                                    LoreDomainBadge(
                                        texto = "$totalPendientes",
                                        colorFondo = colores.primarioSuave,
                                        colorContenido = colores.primario
                                    )
                                }
                            }
                        },
                        actions = {
                            FilledTonalButton(
                                onClick = {
                                    feedback.vibrar(PatronHapticoLore.LIGERO)
                                    onIrAAsignaturas()
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = colores.grimorioSuave,
                                    contentColor = colores.grimorio
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.padding(end = 8.dp)
                            ) {
                                Icon(
                                    imageVector = LoreIcons.Asignatura,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = loreTexto("Ramos", "Subjects"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    )
                    HorizontalDivider(thickness = bordeSutil, color = colores.borde.copy(alpha = 0.7f))
                }
            },
            floatingActionButton = {
                if (!sinMisionesRegistradas) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.LIGERO, 0.55f)
                            onIrAFormulario()
                        },
                        containerColor = colores.primarioHero,
                        contentColor = colores.sobrePrimarioHero,
                        shape = CircleShape,
                        modifier = Modifier.border(
                            width = 1.4.dp,
                            color = colores.acentoOro,
                            shape = CircleShape
                        ),
                        icon = {
                            Icon(
                                imageVector = LoreIcons.Agregar,
                                contentDescription = loreTexto("Nueva misión", "New quest")
                            )
                        },
                        text = {
                            Text(
                                text = loreTexto("Nueva", "New"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    )
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                if (!sinMisionesRegistradas) {
                    OutlinedTextField(
                        value = uiState.textoBusqueda,
                        onValueChange = onBuscarCambio,
                        placeholder = {
                            Text(
                                text = loreTexto(
                                    "Buscar misión o asignatura...",
                                    "Search quest or subject..."
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = LoreIcons.Buscar,
                                contentDescription = null,
                                tint = colores.primario
                            )
                        },
                        trailingIcon = if (uiState.textoBusqueda.isNotBlank()) {
                            {
                                IconButton(onClick = { onBuscarCambio("") }) {
                                    Icon(
                                        imageVector = LoreIcons.Cerrar,
                                        contentDescription = loreTexto("Limpiar búsqueda", "Clear search"),
                                        tint = colores.textoSecundario
                                    )
                                }
                            }
                        } else null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                        shape = RoundedCornerShape(LoreRadios.Campo),
                        colors = loreTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Connected Button Group M3 Expressive para estado
                    LoreConnectedButtonGroup(
                        opciones = EstadoFiltroMision.entries,
                        seleccionada = estadoActivo,
                        etiqueta = { estado ->
                            val contador = when (estado) {
                                EstadoFiltroMision.TODAS -> totalTodas
                                EstadoFiltroMision.PENDIENTES -> totalPendientes
                                EstadoFiltroMision.COMPLETADAS -> totalCompletadas
                            }
                            val base = if (esIngles) estado.en else estado.es
                            "$base ($contador)"
                        },
                        onSeleccionar = { estado ->
                            feedback.vibrar(PatronHapticoLore.LIGERO)
                            estadoActivo = estado
                            onFiltroSeleccionado(estado.clave)
                        },
                        colorActivoFondo = colores.primarioHero,
                        colorActivoTexto = colores.sobrePrimarioHero
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Chips compactos de rango combinables
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(RangoFiltroMision.entries, key = { it.clave }) { rango ->
                            val seleccionado = rangoActivo == rango
                            val colorRango = when (rango) {
                                RangoFiltroMision.ORO -> colores.rangoOro
                                RangoFiltroMision.PLATA -> colores.rangoPlata
                                RangoFiltroMision.BRONCE -> colores.rangoBronce
                                RangoFiltroMision.TODOS -> colores.primario
                            }
                            FilterChip(
                                selected = seleccionado,
                                onClick = {
                                    feedback.vibrar(PatronHapticoLore.LIGERO)
                                    rangoActivo = rango
                                },
                                shape = CircleShape,
                                label = {
                                    Text(
                                        text = loreTexto(rango.es, rango.en),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (seleccionado) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                leadingIcon = if (rango != RangoFiltroMision.TODOS) {
                                    {
                                        Icon(
                                            imageVector = LoreIcons.Trofeo,
                                            contentDescription = null,
                                            tint = if (seleccionado) colores.sobrePrimarioHero else colorRango,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = colores.superficie,
                                    labelColor = colores.textoPrincipal,
                                    selectedContainerColor = colores.primarioHero,
                                    selectedLabelColor = colores.sobrePrimarioHero
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = seleccionado,
                                    borderColor = colores.borde.copy(alpha = 0.7f),
                                    selectedBorderColor = colores.acentoOro,
                                    borderWidth = bordeSutil,
                                    selectedBorderWidth = bordeDestacado
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                }

                if (misionesMostradas.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        LoreExpressiveCard(
                            modifier = Modifier.fillMaxWidth(),
                            radio = LoreRadios.Hero,
                            colorFondo = colores.superficie,
                            elevacion = 2.dp
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 28.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = colores.primarioSuave
                                ) {
                                    Icon(
                                        imageVector = if (sinMisionesRegistradas) LoreIcons.Misiones else LoreIcons.SinResultados,
                                        contentDescription = null,
                                        tint = colores.primario,
                                        modifier = Modifier
                                            .padding(16.dp)
                                            .size(34.dp)
                                    )
                                }
                                Text(
                                    text = if (sinMisionesRegistradas) {
                                        loreTexto("Aún no tienes misiones activas", "No active quests yet")
                                    } else {
                                        loreTexto("No hay misiones que coincidan", "No matching quests found")
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colores.textoPrincipal,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = if (sinMisionesRegistradas) {
                                        loreTexto(
                                            "Anota tu próximo certamen, control o entrega en 5 segundos para ganar XP, dados y monedas.",
                                            "Log your next exam, quiz, or assignment in 5 seconds to earn XP, dice, and coins."
                                        )
                                    } else {
                                        loreTexto(
                                            "Prueba con otro término de búsqueda o restablece los filtros activos.",
                                            "Try another search term or reset your active filters."
                                        )
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colores.textoSecundario,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                if (sinMisionesRegistradas) {
                                    LoreExpressivePrimaryButton(
                                        texto = loreTexto("Crear primera misión", "Create first quest"),
                                        icono = LoreIcons.Agregar,
                                        onClick = {
                                            feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.LIGERO, 0.55f)
                                            onIrAFormulario()
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                } else {
                                    LoreExpressiveTonalButton(
                                        texto = loreTexto("Limpiar filtros", "Clear filters"),
                                        colorFondo = colores.primarioSuave,
                                        colorContenido = colores.primario,
                                        colorBorde = colores.primario.copy(alpha = 0.45f),
                                        leadingContent = {
                                            Icon(LoreIcons.Reintentar, null, tint = colores.primario, modifier = Modifier.size(18.dp))
                                        },
                                        onClick = {
                                            focusManager.clearFocus()
                                            onBuscarCambio("")
                                            estadoActivo = EstadoFiltroMision.TODAS
                                            rangoActivo = RangoFiltroMision.TODOS
                                            onFiltroSeleccionado("Todas")
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(misionesMostradas, key = { it.id }) { mision ->
                            ItemCard(
                                mision = mision,
                                onVerDetalleClick = { idSeleccionado ->
                                    onSeleccionarMision(idSeleccionado)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}