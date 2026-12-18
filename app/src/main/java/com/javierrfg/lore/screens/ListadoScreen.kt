package com.javierrfg.lore.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.unit.dp
import com.javierrfg.lore.components.ItemCard
import com.javierrfg.lore.notifications.FechasMisionesHelper
import com.javierrfg.lore.ui.theme.*
import com.javierrfg.lore.viewmodel.AppUiState

private data class OpcionFiltroMision(
    val clave: String,
    val es: String,
    val en: String
)

private val FiltrosMisiones = listOf(
    OpcionFiltroMision("Todas", "Todas", "All"),
    OpcionFiltroMision("Pendientes", "Pendientes", "Pending"),
    OpcionFiltroMision("Completadas", "Completadas", "Completed"),
    OpcionFiltroMision("Oro", "Oro", "Gold"),
    OpcionFiltroMision("Plata", "Plata", "Silver"),
    OpcionFiltroMision("Bronce", "Bronce", "Bronze")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListadoScreen(
    uiState: AppUiState,
    onBuscarCambio: (String) -> Unit,
    onFiltroSeleccionado: (String) -> Unit,
    onSeleccionarMision: (Int) -> Unit,
    onIrAFormulario: () -> Unit,
    onVolver: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val focusManager = LocalFocusManager.current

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
            containerColor = colores.superficieElevada,
            icon = {
                Icon(
                    imageVector = LoreIcons.Advertencia,
                    contentDescription = loreTexto("Alerta", "Alert"),
                    tint = colores.error,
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
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        shape = RoundedCornerShape(10.dp),
                        color = colores.errorSuave,
                        border = BorderStroke(1.dp, colores.error.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            misionesAtrasadas.take(3).forEach { mision ->
                                Text(
                                    text = "• ${mision.titulo} (${mision.fechaEntrega})",
                                    style = MaterialTheme.typography.bodySmall.conNumerosTabulares(),
                                    fontWeight = FontWeight.Bold,
                                    color = colores.error
                                )
                            }
                            if (misionesAtrasadas.size > 3) {
                                Text(
                                    text = loreTexto(
                                        "y ${misionesAtrasadas.size - 3} más...",
                                        "and ${misionesAtrasadas.size - 3} more..."
                                    ),
                                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                    color = colores.error
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { mostrarAlertaAtrasadas = false },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colores.primarioHero,
                        contentColor = colores.sobrePrimarioHero
                    )
                ) {
                    Text(
                        text = loreTexto("Continuar", "Continue"),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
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
                                text = loreTexto("Tablero de Misiones", "Quests Board"),
                                style = MaterialTheme.typography.titleLarge,
                                color = colores.textoPrincipal
                            )
                        }
                    )
                    HorizontalDivider(thickness = bordeSutil, color = colores.borde)
                }
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = onIrAFormulario,
                    containerColor = colores.primarioHero,
                    contentColor = colores.sobrePrimarioHero,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.border(
                        width = bordeDestacado,
                        color = colores.acentoOro,
                        shape = RoundedCornerShape(16.dp)
                    )
                ) {
                    Icon(
                        imageVector = LoreIcons.Agregar,
                        contentDescription = loreTexto("Nueva Misión", "New Quest")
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
                OutlinedTextField(
                    value = uiState.textoBusqueda,
                    onValueChange = onBuscarCambio,
                    placeholder = {
                        Text(
                            text = loreTexto(
                                "Buscar por título o asignatura...",
                                "Search by title or subject..."
                            )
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
                    shape = RoundedCornerShape(14.dp),
                    colors = loreTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(end = 6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(FiltrosMisiones, key = { it.clave }) { filtro ->
                        val seleccionado = uiState.filtroSeleccionado == filtro.clave
                        FilterChip(
                            selected = seleccionado,
                            onClick = { onFiltroSeleccionado(filtro.clave) },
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

                Spacer(modifier = Modifier.height(8.dp))

                if (uiState.misionesFiltradas.isEmpty()) {
                    val sinMisionesRegistradas = uiState.misiones.isEmpty()
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(horizontal = 24.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = colores.primarioSuave,
                                border = BorderStroke(bordeSutil, colores.borde)
                            ) {
                                Icon(
                                    imageVector = if (sinMisionesRegistradas) LoreIcons.Misiones else LoreIcons.SinResultados,
                                    contentDescription = null,
                                    tint = colores.primario,
                                    modifier = Modifier
                                        .padding(14.dp)
                                        .size(30.dp)
                                )
                            }
                            Text(
                                text = if (sinMisionesRegistradas) {
                                    loreTexto("Tu tablero aún está vacío", "Your quest board is empty")
                                } else {
                                    loreTexto("No hay misiones que coincidan", "No matching quests found")
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = colores.textoPrincipal,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (sinMisionesRegistradas) {
                                    loreTexto(
                                        "Crea tu primera misión académica para desafiar a un jefe y ganar XP, llaves y monedas.",
                                        "Create your first academic quest to challenge a boss and earn XP, keys, and coins."
                                    )
                                } else {
                                    loreTexto(
                                        "Prueba con otro término de búsqueda o restablece los filtros activos.",
                                        "Try another search term or reset your active filters."
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colores.textoSecundario,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            if (sinMisionesRegistradas) {
                                Button(
                                    onClick = onIrAFormulario,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colores.primarioHero,
                                        contentColor = colores.sobrePrimarioHero
                                    ),
                                    border = BorderStroke(bordeDestacado, colores.acentoOro)
                                ) {
                                    Icon(LoreIcons.Agregar, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = loreTexto("Crear primera misión", "Create first quest"),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        focusManager.clearFocus()
                                        onBuscarCambio("")
                                        onFiltroSeleccionado("Todas")
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(bordeDestacado, colores.primario)
                                ) {
                                    Icon(LoreIcons.Reintentar, null, tint = colores.primario, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = loreTexto("Limpiar búsqueda y filtros", "Clear search and filters"),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colores.primario
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 84.dp)
                    ) {
                        items(uiState.misionesFiltradas, key = { it.id }) { mision ->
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