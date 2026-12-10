package com.javierrfg.lore.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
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
    var cronicaAEliminar by remember { mutableStateOf<CronicaGrimorio?>(null) }

    FondoPergaminoLore {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = LoreMarfil,
                            titleContentColor = LoreTintaNoche
                        ),
                        navigationIcon = {
                            IconButton(onClick = onVolver) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Volver",
                                    tint = LorePurpuraReal
                                )
                            }
                        },
                        title = {
                            Column {
                                Text(
                                    text = "Grimorio de Estudio",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = LoreTintaNoche
                                )
                                Text(
                                    text = "Bibliografía real, GPS y respaldo en la nube",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LoreAceroPizarra
                                )
                            }
                        },
                        actions = {
                            IconButton(onClick = onReintentarCarga) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Actualizar crónicas",
                                    tint = LorePurpuraReal
                                )
                            }
                        }
                    )
                    HorizontalDivider(thickness = 1.5.dp, color = LoreBordePiedra)
                }
            },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = onNuevaCronica,
                    containerColor = LorePurpuraReal,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Nueva Crónica", fontWeight = FontWeight.Bold) }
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
                // Banner informativo de sincronizacion
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = LoreMarfil),
                    border = BorderStroke(1.5.dp, LoreBordePiedra)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDone,
                            contentDescription = null,
                            tint = LorePurpuraReal,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Archivo personal en Cloud Firestore",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = LoreTintaNoche
                            )
                            Text(
                                text = "${uiState.cronicas.size} crónica(s) sincronizada(s) con tu cuenta",
                                style = MaterialTheme.typography.bodySmall,
                                color = LoreAceroPizarra
                            )
                        }
                    }
                }

                // Mensaje temporal de exito (crear, editar o eliminar)
                if (uiState.mensajeFeedback != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = StudyAmberSoft,
                        border = BorderStroke(1.5.dp, LoreOroMedieval)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = uiState.mensajeFeedback,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = LoreTintaNoche,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onLimpiarFeedback,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Cerrar aviso",
                                    tint = LoreTintaNoche,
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
                        colors = CardDefaults.cardColors(containerColor = StatusErrorSoft),
                        border = BorderStroke(1.5.dp, StatusError.copy(alpha = 0.45f))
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
                                    imageVector = Icons.Default.CloudOff,
                                    contentDescription = null,
                                    tint = StatusError
                                )
                                Text(
                                    text = "Error de conexión con la nube",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = StatusError
                                )
                            }
                            Text(
                                text = uiState.errorFirestore,
                                style = MaterialTheme.typography.bodySmall,
                                color = LoreTintaNoche
                            )
                            OutlinedButton(
                                onClick = onReintentarCarga,
                                border = BorderStroke(1.dp, StatusError),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = StatusError
                                )
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Reintentar conexión", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Contenido principal: Carga, Vacio o Listado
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
                                CircularProgressIndicator(color = LorePurpuraReal)
                                Text(
                                    text = "Consultando tu Grimorio en la nube...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = LoreTintaNoche,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    uiState.cronicas.isEmpty() -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = LoreMarfil),
                            border = BorderStroke(1.5.dp, LoreBordePiedra)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = null,
                                    tint = LoreOroMedieval,
                                    modifier = Modifier.size(48.dp)
                                )
                                Text(
                                    text = "Tu Grimorio aún está vacío",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = LoreTintaNoche
                                )
                                Text(
                                    text = "Crea tu primera crónica vinculando un libro real desde Open Library y registrando tu santuario de estudio con GPS.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = LoreAceroPizarra
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Button(
                                    onClick = onNuevaCronica,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = LorePurpuraReal,
                                        contentColor = Color.White
                                    ),
                                    border = BorderStroke(1.5.dp, LoreOroMedieval)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Crear primera crónica", fontWeight = FontWeight.Bold)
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

    // Dialogo de confirmacion antes de eliminar en Firestore
    cronicaAEliminar?.let { seleccionada ->
        AlertDialog(
            onDismissRequest = { cronicaAEliminar = null },
            containerColor = LoreMarfil,
            title = {
                Text(
                    text = "Eliminar crónica",
                    fontWeight = FontWeight.ExtraBold,
                    color = LoreTintaNoche
                )
            },
            text = {
                Text(
                    text = "¿Seguro que deseas eliminar \"${seleccionada.titulo}\" de Cloud Firestore? Esta acción no se puede deshacer.",
                    color = LoreTintaNoche
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEliminarCronica(seleccionada.id)
                        cronicaAEliminar = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StatusError,
                        contentColor = Color.White
                    )
                ) {
                    Text("Eliminar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { cronicaAEliminar = null },
                    border = BorderStroke(1.dp, LoreBordePiedra)
                ) {
                    Text("Cancelar", color = LoreTintaNoche)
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
    val formatoFecha = remember {
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.forLanguageTag("es-CL"))
    }
    val textoFecha = if (cronica.fechaActualizacion > 0L) {
        formatoFecha.format(Date(cronica.fechaActualizacion))
    } else {
        "Reciente"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = LoreMarfil),
        border = BorderStroke(1.5.dp, LoreBordePiedra),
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
                    color = StudyPurpleSoft
                ) {
                    Text(
                        text = cronica.asignatura.ifBlank { "General" },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = LorePurpuraReal,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = textoFecha,
                    style = MaterialTheme.typography.labelSmall,
                    color = LoreAceroPizarra
                )
            }

            Text(
                text = cronica.titulo,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = LoreTintaNoche
            )

            Text(
                text = cronica.notas,
                style = MaterialTheme.typography.bodyMedium,
                color = LoreTintaNoche.copy(alpha = 0.85f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            // Libro vinculado desde la API externa
            if (cronica.libroTitulo.isNotBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = StudyAmberSoft,
                    border = BorderStroke(1.dp, LoreOroMedieval)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = LorePurpuraReal,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cronica.libroTitulo,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = LoreTintaNoche,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val detalleAutor = buildString {
                                append(cronica.libroAutor.ifBlank { "Autor desconocido" })
                                if (cronica.libroAnio != null) {
                                    append(" • ${cronica.libroAnio}")
                                }
                            }
                            Text(
                                text = detalleAutor,
                                style = MaterialTheme.typography.labelSmall,
                                color = LoreAceroPizarra
                            )
                        }
                    }
                }
            }

            // Coordenadas GPS vinculadas desde hardware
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
                    color = LorePurpuraReal.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, LorePurpuraReal.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = StatusSuccess,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cronica.nombreSantuario.ifBlank { "Santuario de estudio registrado" },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = LoreTintaNoche
                            )
                            Text(
                                text = coordenadasTexto,
                                style = MaterialTheme.typography.labelSmall,
                                color = LoreAceroPizarra
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = LoreBordePiedra)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onSolicitarEliminar,
                    colors = ButtonDefaults.textButtonColors(contentColor = StatusError)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Eliminar", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.width(8.dp))

                OutlinedButton(
                    onClick = onEditar,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.2.dp, LorePurpuraReal),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = LorePurpuraReal)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Editar", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}