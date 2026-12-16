package com.javierrfg.lore.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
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
    val grosorBorde = colores.bordeGrosorDp.dp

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
        AlertDialog(
            onDismissRequest = { mostrarAlertaAtrasadas = false },
            containerColor = colores.superficie,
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
                        text = if (misionesAtrasadas.size == 1) {
                            loreTexto(
                                "Tienes 1 misión atrasada por cumplir.",
                                "You have 1 overdue quest pending."
                            )
                        } else {
                            loreTexto(
                                "Tienes ${misionesAtrasadas.size} misiones atrasadas por cumplir.",
                                "You have ${misionesAtrasadas.size} overdue quests pending."
                            )
                        },
                        style = MaterialTheme.typography.bodyMedium,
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
                                    style = MaterialTheme.typography.bodySmall,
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
                                    style = MaterialTheme.typography.labelSmall,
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
                        containerColor = colores.primario,
                        contentColor = colores.sobrePrimario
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

    val filtros = listOf(
        OpcionFiltroMision("Todas", "Todas", "All"),
        OpcionFiltroMision("Pendientes", "Pendientes", "Pending"),
        OpcionFiltroMision("Completadas", "Completadas", "Completed"),
        OpcionFiltroMision("Oro", "Oro", "Gold"),
        OpcionFiltroMision("Plata", "Plata", "Silver"),
        OpcionFiltroMision("Bronce", "Bronce", "Bronze")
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
                                text = loreTexto("Tablero de Misiones", "Quests Board"),
                                style = MaterialTheme.typography.titleLarge,
                                color = colores.textoPrincipal
                            )
                        }
                    )
                    HorizontalDivider(thickness = grosorBorde, color = colores.borde)
                }
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = onIrAFormulario,
                    containerColor = colores.primario,
                    contentColor = colores.sobrePrimario,
                    shape = RoundedCornerShape(14.dp)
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
                            ),
                            color = colores.textoSecundario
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
                    } else {
                        null
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colores.superficie,
                        unfocusedContainerColor = colores.superficie,
                        focusedBorderColor = colores.primario,
                        unfocusedBorderColor = colores.borde,
                        focusedTextColor = colores.textoPrincipal,
                        unfocusedTextColor = colores.textoPrincipal,
                        cursorColor = colores.primario
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(filtros) { filtro ->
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

                Spacer(modifier = Modifier.height(8.dp))

                if (uiState.misionesFiltradas.isEmpty()) {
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
                                color = colores.primarioSuave,
                                border = BorderStroke(1.dp, colores.borde)
                            ) {
                                Icon(
                                    imageVector = LoreIcons.SinResultados,
                                    contentDescription = null,
                                    tint = colores.primario,
                                    modifier = Modifier
                                        .padding(12.dp)
                                        .size(28.dp)
                                )
                            }
                            Text(
                                text = loreTexto(
                                    "No hay misiones que coincidan",
                                    "No matching quests found"
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                color = colores.textoSecundario
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 80.dp)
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