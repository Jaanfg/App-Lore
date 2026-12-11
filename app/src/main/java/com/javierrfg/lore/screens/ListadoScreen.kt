package com.javierrfg.lore.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.javierrfg.lore.components.ItemCard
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

    val filtros = listOf(
        OpcionFiltroMision("Todas", "Todas", "All"),
        OpcionFiltroMision("Pendientes", "Pendientes", "Pending"),
        OpcionFiltroMision("Completadas", "Completadas", "Completed"),
        OpcionFiltroMision("Oro", "Oro", "Gold"),
        OpcionFiltroMision("Plata", "Plata", "Silver"),
        OpcionFiltroMision("Bronce", "Bronce", "Bronze")
    )

    Scaffold(
        containerColor = colores.fondo,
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
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = loreTexto("Volver", "Back"),
                                tint = colores.primario
                            )
                        }
                    },
                    title = {
                        Text(
                            text = loreTexto("Tablero de Misiones", "Quests Board"),
                            fontWeight = FontWeight.ExtraBold,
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
                contentColor = colores.sobrePrimario
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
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
            // Buscador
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
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = colores.primario
                    )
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
            // Filtros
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
                                fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Medium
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
                    Text(
                        text = loreTexto(
                            "No hay misiones que coincidan",
                            "No matching quests found"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colores.textoSecundario
                    )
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