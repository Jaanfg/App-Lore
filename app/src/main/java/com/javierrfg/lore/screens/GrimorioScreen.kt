package com.javierrfg.lore.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.javierrfg.lore.model.CronicaGrimorio
import com.javierrfg.lore.ui.theme.*
import com.javierrfg.lore.viewmodel.GrimorioUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GrimorioScreen(
    uiState: GrimorioUiState,
    onNuevaCronica: () -> Unit,
    onEditarCronica: (String) -> Unit,
    onEliminarCronica: (String) -> Unit,
    onReintentarCarga: () -> Unit,
    onLimpiarFeedback: () -> Unit,
    onVolver: () -> Unit
) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp

    var cronicaAEliminar by remember { mutableStateOf<CronicaGrimorio?>(null) }

    val totalCronicas = uiState.cronicas.size
    val textoContadorSincronizado = if (totalCronicas == 1) {
        loreTexto("**1 crónica** sincronizada", "**1 chronicle** synced")
    } else {
        loreTexto("**$totalCronicas crónicas** sincronizadas", "**$totalCronicas chronicles** synced")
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
                                text = loreTexto("Grimorio de Estudio", "Study Grimoire"),
                                style = MaterialTheme.typography.titleLarge,
                                color = colores.textoPrincipal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        actions = {
                            IconButton(onClick = onReintentarCarga) {
                                Icon(
                                    imageVector = LoreIcons.Reintentar,
                                    contentDescription = loreTexto("Actualizar crónicas", "Refresh chronicles"),
                                    tint = colores.primario
                                )
                            }
                        }
                    )
                    HorizontalDivider(thickness = grosorBorde, color = colores.borde)
                }
            },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = onNuevaCronica,
                    containerColor = colores.primario,
                    contentColor = colores.sobrePrimario,
                    shape = RoundedCornerShape(14.dp),
                    icon = { Icon(LoreIcons.Agregar, contentDescription = null) },
                    text = {
                        Text(
                            text = loreTexto("Nueva Crónica", "New Chronicle"),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                )
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Barra compacta de sincronización
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = colores.superficie,
                    border = BorderStroke(grosorBorde, colores.borde)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = LoreIcons.NubeOk,
                            contentDescription = null,
                            tint = colores.primario,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = textoConNegrita(
                                texto = textoContadorSincronizado,
                                colorDestacado = colores.textoPrincipal
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colores.textoSecundario
                        )
                    }
                }

                // Mensaje temporal de éxito (crear, editar o eliminar)
                if (uiState.mensajeFeedback != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = colores.acentoOroSuave,
                        border = BorderStroke(grosorBorde, colores.acentoOro)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = LoreIcons.Completado,
                                contentDescription = null,
                                tint = colores.acentoOro,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = uiState.mensajeFeedback,
                                style = MaterialTheme.typography.labelMedium,
                                color = colores.textoPrincipal,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onLimpiarFeedback,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = LoreIcons.Cerrar,
                                    contentDescription = loreTexto("Cerrar aviso", "Close notice"),
                                    tint = colores.textoPrincipal,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Estado de error de Firestore con reintento
                if (uiState.errorFirestore != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = colores.errorSuave),
                        border = BorderStroke(grosorBorde, colores.error)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = LoreIcons.SinConexion,
                                    contentDescription = null,
                                    tint = colores.error
                                )
                                Text(
                                    text = loreTexto(
                                        "Error de conexión con la nube",
                                        "Cloud connection error"
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colores.error
                                )
                            }
                            Text(
                                text = uiState.errorFirestore,
                                style = MaterialTheme.typography.bodySmall,
                                color = colores.textoPrincipal
                            )
                            OutlinedButton(
                                onClick = onReintentarCarga,
                                border = BorderStroke(grosorBorde, colores.error),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = colores.error
                                )
                            ) {
                                Icon(LoreIcons.Reintentar, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = loreTexto("Reintentar conexión", "Retry connection"),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }

                // Contenido principal: Carga, Vacío o Listado
                when {
                    uiState.cargandoCronicas -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(color = colores.primario)
                                Text(
                                    text = loreTexto(
                                        "Consultando tu Grimorio en la nube...",
                                        "Loading your Grimoire from the cloud..."
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colores.textoPrincipal
                                )
                            }
                        }
                    }

                    uiState.cronicas.isEmpty() -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = colores.superficie),
                            border = BorderStroke(grosorBorde, colores.borde)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = colores.acentoOroSuave,
                                    border = BorderStroke(1.dp, colores.acentoOro)
                                ) {
                                    Icon(
                                        imageVector = LoreIcons.Grimorio,
                                        contentDescription = null,
                                        tint = colores.acentoOro,
                                        modifier = Modifier
                                            .padding(14.dp)
                                            .size(36.dp)
                                    )
                                }
                                Text(
                                    text = loreTexto(
                                        "Tu Grimorio aún está vacío",
                                        "Your Grimoire is still empty"
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colores.textoPrincipal,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = textoConNegrita(
                                        texto = loreTexto(
                                            "Crea tu primera crónica vinculando un libro desde **Open Library**.",
                                            "Create your first chronicle by linking a book from **Open Library**."
                                        ),
                                        colorDestacado = colores.textoPrincipal
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colores.textoSecundario,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Button(
                                    onClick = onNuevaCronica,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colores.primario,
                                        contentColor = colores.sobrePrimario
                                    ),
                                    border = BorderStroke(grosorBorde, colores.acentoOro)
                                ) {
                                    Icon(LoreIcons.Agregar, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = loreTexto("Crear primera crónica", "Create first chronicle"),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(bottom = 84.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = uiState.cronicas,
                                key = { it.id }
                            ) { cronica ->
                                TarjetaCronicaGrimorio(
                                    cronica = cronica,
                                    onEditar = { onEditarCronica(cronica.id) },
                                    onSolicitarEliminar = { cronicaAEliminar = cronica }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Diálogo de confirmación antes de eliminar en Firestore
    cronicaAEliminar?.let { seleccionada ->
        AlertDialog(
            onDismissRequest = { cronicaAEliminar = null },
            containerColor = colores.superficie,
            titleContentColor = colores.textoPrincipal,
            textContentColor = colores.textoSecundario,
            icon = {
                Icon(
                    imageVector = LoreIcons.Eliminar,
                    contentDescription = null,
                    tint = colores.error
                )
            },
            title = {
                Text(
                    text = loreTexto("Eliminar crónica", "Delete chronicle"),
                    style = MaterialTheme.typography.titleLarge,
                    color = colores.textoPrincipal
                )
            },
            text = {
                Text(
                    text = textoConNegrita(
                        texto = loreTexto(
                            "¿Seguro que deseas eliminar **\"${seleccionada.titulo}\"** de Cloud Firestore? Esta acción no se puede deshacer.",
                            "Are you sure you want to delete **\"${seleccionada.titulo}\"** from Cloud Firestore? This action cannot be undone."
                        ),
                        colorDestacado = colores.textoPrincipal
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colores.textoSecundario
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEliminarCronica(seleccionada.id)
                        cronicaAEliminar = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colores.error,
                        contentColor = colores.fondo
                    )
                ) {
                    Text(
                        text = loreTexto("Eliminar", "Delete"),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { cronicaAEliminar = null },
                    border = BorderStroke(grosorBorde, colores.borde)
                ) {
                    Text(
                        text = loreTexto("Cancelar", "Cancel"),
                        style = MaterialTheme.typography.labelLarge,
                        color = colores.textoPrincipal
                    )
                }
            }
        )
    }
}

@Composable
private fun TarjetaCronicaGrimorio(
    cronica: CronicaGrimorio,
    onEditar: () -> Unit,
    onSolicitarEliminar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp

    val formatoFecha = remember {
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.forLanguageTag("es-CL"))
    }
    val textoReciente = loreTexto("Reciente", "Recent")
    val textoFecha = if (cronica.fechaActualizacion > 0L) {
        formatoFecha.format(Date(cronica.fechaActualizacion))
    } else {
        textoReciente
    }
    val etiquetaGeneral = loreTexto("General", "General")
    val autorDesconocido = loreTexto("Autor desconocido", "Unknown author")
    val santuarioPorDefecto = loreTexto("Santuario de estudio registrado", "Study sanctuary logged")

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colores.superficie),
        border = BorderStroke(grosorBorde, colores.borde),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colores.primarioSuave
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = LoreIcons.Asignatura,
                            contentDescription = null,
                            tint = colores.primario,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = cronica.asignatura.ifBlank { etiquetaGeneral },
                            style = MaterialTheme.typography.labelMedium,
                            color = colores.primario,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = textoFecha,
                    style = MaterialTheme.typography.labelSmall,
                    color = colores.textoSecundario
                )
            }

            Text(
                text = cronica.titulo,
                style = MaterialTheme.typography.titleMedium,
                color = colores.textoPrincipal
            )

            Text(
                text = cronica.notas,
                style = MaterialTheme.typography.bodyMedium,
                color = colores.textoSecundario,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            // Libro desde Open Library
            if (cronica.libroTitulo.isNotBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = colores.acentoOroSuave,
                    border = BorderStroke(1.dp, colores.acentoOro)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = LoreIcons.Libro,
                            contentDescription = null,
                            tint = colores.primario,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cronica.libroTitulo,
                                style = MaterialTheme.typography.labelLarge,
                                color = colores.textoPrincipal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val detalleAutor = buildString {
                                append(cronica.libroAutor.ifBlank { autorDesconocido })
                                if (cronica.libroAnio != null) {
                                    append(" • ${cronica.libroAnio}")
                                }
                            }
                            Text(
                                text = detalleAutor,
                                style = MaterialTheme.typography.labelSmall,
                                color = colores.textoSecundario
                            )
                        }
                    }
                }
            }

            // Coordenadas GPS
            if (cronica.latitud != null && cronica.longitud != null) {
                val coordenadasTexto = String.format(
                    Locale.US,
                    "Lat: %.5f  |  Lon: %.5f",
                    cronica.latitud,
                    cronica.longitud
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = colores.primarioSuave,
                    border = BorderStroke(1.dp, colores.primario.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = LoreIcons.Ubicacion,
                            contentDescription = null,
                            tint = colores.exito,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cronica.nombreSantuario.ifBlank { santuarioPorDefecto },
                                style = MaterialTheme.typography.labelLarge,
                                color = colores.textoPrincipal
                            )
                            Text(
                                text = coordenadasTexto,
                                style = MaterialTheme.typography.labelSmall,
                                color = colores.textoSecundario
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = colores.borde)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onSolicitarEliminar,
                    colors = ButtonDefaults.textButtonColors(contentColor = colores.error)
                ) {
                    Icon(
                        imageVector = LoreIcons.Eliminar,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = loreTexto("Eliminar", "Delete"),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                OutlinedButton(
                    onClick = onEditar,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(grosorBorde, colores.primario),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colores.primario)
                ) {
                    Icon(
                        imageVector = LoreIcons.Editar,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = loreTexto("Editar", "Edit"),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}