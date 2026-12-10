package com.javierrfg.lore.screens

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.javierrfg.lore.model.CronicaGrimorio
import com.javierrfg.lore.model.LibroReferencia
import com.javierrfg.lore.ui.theme.*
import com.javierrfg.lore.viewmodel.GrimorioUiState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GrimorioFormularioScreen(
    uiState: GrimorioUiState,
    cronicaAEditar: CronicaGrimorio?,
    onBuscarLibros: (String) -> Unit,
    onReintentarBusqueda: () -> Unit,
    onCapturarGps: () -> Unit,
    onPermisoGpsDenegado: () -> Unit,
    onPrecargarGps: (Double?, Double?) -> Unit,
    onGuardar: (
        idExistente: String?,
        titulo: String,
        asignatura: String,
        notas: String,
        nombreSantuario: String,
        libro: LibroReferencia?,
        latitud: Double?,
        longitud: Double?,
        fechaCreacionOriginal: Long
    ) -> Unit,
    onLimpiarEstadoFormulario: () -> Unit,
    onVolver: () -> Unit
) {
    val context = LocalContext.current
    val esEdicion = cronicaAEditar != null

    // Campos del formulario
    var titulo by remember(cronicaAEditar?.id) {
        mutableStateOf(cronicaAEditar?.titulo.orEmpty())
    }
    var asignatura by remember(cronicaAEditar?.id) {
        mutableStateOf(cronicaAEditar?.asignatura.orEmpty())
    }
    var notas by remember(cronicaAEditar?.id) {
        mutableStateOf(cronicaAEditar?.notas.orEmpty())
    }
    var nombreSantuario by remember(cronicaAEditar?.id) {
        mutableStateOf(cronicaAEditar?.nombreSantuario.orEmpty())
    }
    var consultaLibro by remember(cronicaAEditar?.id) {
        mutableStateOf("")
    }
    var libroSeleccionado by remember(cronicaAEditar?.id) {
        mutableStateOf(
            if (cronicaAEditar != null && cronicaAEditar.libroTitulo.isNotBlank()) {
                LibroReferencia(
                    claveApi = cronicaAEditar.libroClaveApi,
                    titulo = cronicaAEditar.libroTitulo,
                    autor = cronicaAEditar.libroAutor,
                    anioPublicacion = cronicaAEditar.libroAnio
                )
            } else {
                null
            }
        )
    }

    // Errores de validacion local
    var errorTitulo by remember { mutableStateOf<String?>(null) }
    var errorAsignatura by remember { mutableStateOf<String?>(null) }
    var errorNotas by remember { mutableStateOf<String?>(null) }

    // Precarga coordenadas existentes cuando estamos editando
    LaunchedEffect(cronicaAEditar?.id) {
        onPrecargarGps(cronicaAEditar?.latitud, cronicaAEditar?.longitud)
    }

    // Navega atras automaticamente cuando Firestore confirma el guardado
    LaunchedEffect(uiState.guardadoExitoso) {
        if (uiState.guardadoExitoso) {
            onLimpiarEstadoFormulario()
            onVolver()
        }
    }

    DisposableEffect(Unit) {
        onDispose { onLimpiarEstadoFormulario() }
    }

    // Lanzador oficial de permisos de ubicacion
    val lanzadorPermisoGps = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permisos ->
        val permisoConcedido =
            permisos[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                    permisos[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        if (permisoConcedido) {
            onCapturarGps()
        } else {
            onPermisoGpsDenegado()
        }
    }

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
                            Text(
                                text = if (esEdicion) "Editar Crónica" else "Nueva Crónica",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = LoreTintaNoche
                            )
                        }
                    )
                    HorizontalDivider(thickness = 1.5.dp, color = LoreBordePiedra)
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                // BLOQUE 1: BUSQUEDA REAL EN API EXTERNA (Open Library)

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = LoreMarfil),
                    border = BorderStroke(1.5.dp, LoreBordePiedra)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = null,
                                tint = LorePurpuraReal
                            )
                            Text(
                                text = "1. Bibliografía Real (Open Library)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = LoreTintaNoche
                            )
                        }

                        Text(
                            text = "Busca un libro real sobre tu asignatura y vincúlalo a esta crónica.",
                            style = MaterialTheme.typography.bodySmall,
                            color = LoreAceroPizarra
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = consultaLibro,
                                onValueChange = { consultaLibro = it },
                                label = { Text("Ej: Kotlin, Cálculo, Bases de datos") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = { onBuscarLibros(consultaLibro) }
                                ),
                                shape = RoundedCornerShape(12.dp),
                                colors = loreTextFieldColors(),
                                modifier = Modifier.weight(1f)
                            )

                            Button(
                                onClick = { onBuscarLibros(consultaLibro) },
                                enabled = !uiState.buscandoLibros,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LorePurpuraReal,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Buscar libros"
                                )
                            }
                        }

                        // Libro actualmente vinculado
                        libroSeleccionado?.let { libro ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = StudyAmberSoft,
                                border = BorderStroke(1.5.dp, LoreOroMedieval)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = StatusSuccess
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Libro vinculado",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = LorePurpuraReal
                                        )
                                        Text(
                                            text = libro.titulo,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = LoreTintaNoche
                                        )
                                        val infoLibro = buildString {
                                            append(libro.autor)
                                            if (libro.anioPublicacion != null) {
                                                append(" • ${libro.anioPublicacion}")
                                            }
                                            if (libro.claveApi.isNotBlank()) {
                                                append(" • ${libro.claveApi}")
                                            }
                                        }
                                        Text(
                                            text = infoLibro,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LoreAceroPizarra
                                        )
                                    }
                                    IconButton(onClick = { libroSeleccionado = null }) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Quitar libro",
                                            tint = LoreTintaNoche
                                        )
                                    }
                                }
                            }
                        }

                        // Estados de la consulta API: Carga, Error + Reintentar, Vacio o Resultados
                        when {
                            uiState.buscandoLibros -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.5.dp,
                                        color = LorePurpuraReal
                                    )
                                    Text(
                                        text = "Consultando catálogo de Open Library...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LoreTintaNoche
                                    )
                                }
                            }

                            uiState.errorApi != null -> {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    color = StatusErrorSoft,
                                    border = BorderStroke(1.dp, StatusError.copy(alpha = 0.4f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = uiState.errorApi,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = StatusError,
                                            fontWeight = FontWeight.Medium
                                        )
                                        if (uiState.ultimaConsultaApi.isNotBlank()) {
                                            OutlinedButton(
                                                onClick = onReintentarBusqueda,
                                                border = BorderStroke(1.dp, StatusError),
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    contentColor = StatusError
                                                )
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Refresh,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Reintentar", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }

                            uiState.busquedaApiRealizada && uiState.resultadosLibros.isEmpty() -> {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    color = LorePurpuraReal.copy(alpha = 0.06f),
                                    border = BorderStroke(1.dp, LoreBordePiedra)
                                ) {
                                    Text(
                                        text = "No se encontraron libros para \"${uiState.ultimaConsultaApi}\". Prueba con otra palabra clave.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LoreAceroPizarra,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            uiState.resultadosLibros.isNotEmpty() -> {
                                Text(
                                    text = "Toca un resultado para vincularlo (${uiState.resultadosLibros.size} encontrados):",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = LorePurpuraReal
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    uiState.resultadosLibros.take(6).forEach { libro ->
                                        val seleccionado =
                                            libroSeleccionado?.claveApi == libro.claveApi &&
                                                    libro.claveApi.isNotBlank()
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    libroSeleccionado = libro
                                                    if (titulo.isBlank()) {
                                                        titulo = "Apuntes: ${libro.titulo}"
                                                        errorTitulo = null
                                                    }
                                                },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (seleccionado) StudyAmberSoft else Color.White,
                                            border = BorderStroke(
                                                width = if (seleccionado) 1.5.dp else 1.dp,
                                                color = if (seleccionado) LoreOroMedieval else LoreBordePiedra
                                            )
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = libro.titulo,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = LoreTintaNoche,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                val subtitulo = buildString {
                                                    append(libro.autor)
                                                    if (libro.anioPublicacion != null) {
                                                        append(" (${libro.anioPublicacion})")
                                                    }
                                                }
                                                Text(
                                                    text = subtitulo,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = LoreAceroPizarra
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // BLOQUE 2: HARDWARE GPS (Ubicacion del Santuario)

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = LoreMarfil),
                    border = BorderStroke(1.5.dp, LoreBordePiedra)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = LorePurpuraReal
                            )
                            Text(
                                text = "2. Santuario de Estudio (GPS)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = LoreTintaNoche
                            )
                        }

                        OutlinedTextField(
                            value = nombreSantuario,
                            onValueChange = { nombreSantuario = it },
                            label = { Text("Nombre del lugar (Ej: Biblioteca, Escritorio)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = loreTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                lanzadorPermisoGps.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            },
                            enabled = !uiState.capturandoGps,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LorePurpuraReal,
                                contentColor = Color.White
                            ),
                            border = BorderStroke(1.2.dp, LoreOroMedieval),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (uiState.capturandoGps) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = LoreOroMedieval
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Obteniendo coordenadas GPS...", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Default.MyLocation, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (uiState.latitudCapturada != null) {
                                        "Actualizar ubicación GPS"
                                    } else {
                                        "Capturar ubicación GPS actual"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Coordenadas obtenidas
                        if (uiState.latitudCapturada != null && uiState.longitudCapturada != null) {
                            val textoCoord = String.format(
                                Locale.US,
                                "Latitud: %.5f  |  Longitud: %.5f",
                                uiState.latitudCapturada,
                                uiState.longitudCapturada
                            )
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = StatusSuccess.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, StatusSuccess.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = StatusSuccess
                                    )
                                    Column {
                                        Text(
                                            text = "Coordenadas GPS vinculadas",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = LoreTintaNoche
                                        )
                                        Text(
                                            text = textoCoord,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = LoreTintaNoche
                                        )
                                    }
                                }
                            }
                        }

                        // Error controlado de GPS (permiso denegado, GPS apagado o sin señal)
                        if (uiState.errorGps != null) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = StatusErrorSoft,
                                border = BorderStroke(1.dp, StatusError.copy(alpha = 0.4f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LocationOff,
                                            contentDescription = null,
                                            tint = StatusError,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = uiState.errorGps,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = StatusError,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }

                                    if (uiState.gpsDesactivado) {
                                        OutlinedButton(
                                            onClick = {
                                                try {
                                                    context.startActivity(
                                                        Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                                                    )
                                                } catch (_: Exception) {
                                                    // Evita cierre inesperado si el dispositivo bloquea ajustes
                                                }
                                            },
                                            border = BorderStroke(1.dp, StatusError),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                contentColor = StatusError
                                            )
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Settings,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Abrir ajustes de ubicación", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // BLOQUE 3: DATOS DE LA CRONICA (Guardado en Cloud Firestore)

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = LoreMarfil),
                    border = BorderStroke(1.5.dp, LoreBordePiedra)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "3. Datos de la Crónica",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = LoreTintaNoche
                        )

                        OutlinedTextField(
                            value = titulo,
                            onValueChange = {
                                titulo = it
                                errorTitulo = null
                            },
                            label = { Text("Título de la crónica *") },
                            isError = errorTitulo != null,
                            supportingText = errorTitulo?.let { msg -> { Text(msg) } },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = loreTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = asignatura,
                            onValueChange = {
                                asignatura = it
                                errorAsignatura = null
                            },
                            label = { Text("Asignatura *") },
                            isError = errorAsignatura != null,
                            supportingText = errorAsignatura?.let { msg -> { Text(msg) } },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = loreTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = notas,
                            onValueChange = {
                                notas = it
                                errorNotas = null
                            },
                            label = { Text("Resumen o apuntes clave *") },
                            isError = errorNotas != null,
                            supportingText = errorNotas?.let { msg -> { Text(msg) } },
                            minLines = 3,
                            maxLines = 6,
                            shape = RoundedCornerShape(12.dp),
                            colors = loreTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (uiState.errorGuardado != null) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = StatusErrorSoft,
                                border = BorderStroke(1.dp, StatusError.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = StatusError
                                    )
                                    Text(
                                        text = uiState.errorGuardado,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StatusError,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                val tituloLimpio = titulo.trim()
                                val asignaturaLimpia = asignatura.trim()
                                val notasLimpias = notas.trim()

                                errorTitulo = when {
                                    tituloLimpio.isBlank() -> "El título es obligatorio."
                                    tituloLimpio.length < 3 -> "Ingresa al menos 3 caracteres."
                                    else -> null
                                }
                                errorAsignatura = if (asignaturaLimpia.isBlank()) {
                                    "Indica la asignatura."
                                } else {
                                    null
                                }
                                errorNotas = if (notasLimpias.isBlank()) {
                                    "Agrega tus apuntes o resumen."
                                } else {
                                    null
                                }

                                if (errorTitulo == null && errorAsignatura == null && errorNotas == null) {
                                    onGuardar(
                                        cronicaAEditar?.id,
                                        tituloLimpio,
                                        asignaturaLimpia,
                                        notasLimpias,
                                        nombreSantuario.trim(),
                                        libroSeleccionado,
                                        uiState.latitudCapturada,
                                        uiState.longitudCapturada,
                                        cronicaAEditar?.fechaCreacion ?: 0L
                                    )
                                }
                            },
                            enabled = !uiState.guardando,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LorePurpuraReal,
                                contentColor = Color.White
                            ),
                            border = BorderStroke(1.5.dp, LoreOroMedieval),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            if (uiState.guardando) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.5.dp,
                                    color = LoreOroMedieval
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Guardando en la nube...", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Default.Save, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (esEdicion) {
                                        "Actualizar Crónica en Firestore"
                                    } else {
                                        "Guardar Crónica en Firestore"
                                    },
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}