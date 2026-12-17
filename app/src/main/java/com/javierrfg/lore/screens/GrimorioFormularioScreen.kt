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
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.UploadFile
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
import com.javierrfg.lore.model.IdiomaLore
import com.javierrfg.lore.model.LibroReferencia
import com.javierrfg.lore.ui.theme.*
import com.javierrfg.lore.util.GrimorioDocumentoHelper
import com.javierrfg.lore.viewmodel.GrimorioUiState
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GrimorioFormularioScreen(
    uiState: GrimorioUiState,
    uidUsuario: String,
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
        fechaCreacionOriginal: Long,
        documentoNombre: String,
        documentoTipo: String,
        documentoRutaLocal: String,
        progresoLecturaActual: Int,
        progresoLecturaTotal: Int
    ) -> Unit,
    onLimpiarEstadoFormulario: () -> Unit,
    onVolver: () -> Unit
) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp
    val esIngles = LocalLorePreferencias.current.idioma == IdiomaLore.INGLES

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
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

    // Estado del documento local PDF / EPUB
    val rutaOriginalGuardada = remember(cronicaAEditar?.id) {
        cronicaAEditar?.documentoRutaLocal.orEmpty()
    }
    var documentoNombre by remember(cronicaAEditar?.id) {
        mutableStateOf(cronicaAEditar?.documentoNombre.orEmpty())
    }
    var documentoTipo by remember(cronicaAEditar?.id) {
        mutableStateOf(cronicaAEditar?.documentoTipo.orEmpty())
    }
    var documentoRutaLocal by remember(cronicaAEditar?.id) {
        mutableStateOf(cronicaAEditar?.documentoRutaLocal.orEmpty())
    }
    var progresoLecturaActual by remember(cronicaAEditar?.id) {
        mutableIntStateOf(cronicaAEditar?.progresoLecturaActual ?: 0)
    }
    var progresoLecturaTotal by remember(cronicaAEditar?.id) {
        mutableIntStateOf(cronicaAEditar?.progresoLecturaTotal ?: 0)
    }
    var importandoDocumento by remember { mutableStateOf(false) }
    var errorDocumento by remember { mutableStateOf<String?>(null) }

    val rutasTemporalesImportadas = remember { mutableListOf<String>() }
    val guardadoConfirmado = remember { mutableStateOf(false) }

    // Errores de validacion
    var errorTitulo by remember { mutableStateOf<String?>(null) }
    var errorAsignatura by remember { mutableStateOf<String?>(null) }
    var errorNotas by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(cronicaAEditar?.id) {
        onPrecargarGps(cronicaAEditar?.latitud, cronicaAEditar?.longitud)
    }

    LaunchedEffect(uiState.guardadoExitoso) {
        if (uiState.guardadoExitoso) {
            guardadoConfirmado.value = true
            onLimpiarEstadoFormulario()
            onVolver()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            // Si el usuario salió sin guardar, elimina archivos temporales importados en esta sesión
            val rutaConservada = if (guardadoConfirmado.value) documentoRutaLocal else ""
            rutasTemporalesImportadas
                .filter { it.isNotBlank() && it != rutaOriginalGuardada && it != rutaConservada }
                .forEach { GrimorioDocumentoHelper.eliminarArchivoLocal(it) }
            onLimpiarEstadoFormulario()
        }
    }

    // Selector nativo de documentos (PDF y EPUB)
    val lanzadorDocumento = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            importandoDocumento = true
            errorDocumento = null
            val resultado = GrimorioDocumentoHelper.importarDocumentoDesdeUri(
                context = context,
                uid = uidUsuario,
                uri = uri
            )
            resultado.fold(
                onSuccess = { importado ->
                    // Si ya había un temporal previo en esta edición, se limpia
                    if (documentoRutaLocal.isNotBlank() && documentoRutaLocal != rutaOriginalGuardada) {
                        GrimorioDocumentoHelper.eliminarArchivoLocal(documentoRutaLocal)
                    }
                    rutasTemporalesImportadas.add(importado.rutaLocal)
                    documentoNombre = importado.nombreVisible
                    documentoTipo = importado.tipo
                    documentoRutaLocal = importado.rutaLocal
                    progresoLecturaActual = 0
                    progresoLecturaTotal = importado.totalUnidades

                    if (titulo.isBlank()) {
                        titulo = importado.nombreVisible
                            .substringBeforeLast('.')
                            .ifBlank { importado.nombreVisible }
                        errorTitulo = null
                    }
                    importandoDocumento = false
                },
                onFailure = { err ->
                    errorDocumento = err.message ?: if (esIngles) {
                        "Only valid PDF or EPUB files are supported."
                    } else {
                        "Solo se admiten archivos PDF o EPUB válidos."
                    }
                    importandoDocumento = false
                }
            )
        }
    }

    // Permisos de ubicacion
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
                                text = if (esEdicion) {
                                    loreTexto("Editar Crónica", "Edit Chronicle")
                                } else {
                                    loreTexto("Nueva Crónica", "New Chronicle")
                                },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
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
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                // 1. BUSQUEDA REAL EN API EXTERNA
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colores.superficie),
                    border = BorderStroke(grosorBorde, colores.borde)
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
                                tint = colores.primario
                            )
                            Text(
                                text = loreTexto(
                                    "Bibliografía (Open Library)",
                                    "Bibliography (Open Library)"
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = colores.textoPrincipal
                            )
                        }

                        Text(
                            text = loreTexto(
                                "Busca un libro sobre tu asignatura y vincúlalo a esta crónica.",
                                "Search a book about your subject and link it to this chronicle."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colores.textoSecundario
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = consultaLibro,
                                onValueChange = { consultaLibro = it },
                                label = {
                                    Text(
                                        loreTexto(
                                            "",
                                            ""
                                        )
                                    )
                                },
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
                                    containerColor = colores.primario,
                                    contentColor = colores.sobrePrimario
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = loreTexto("Buscar libros", "Search books")
                                )
                            }
                        }

                        libroSeleccionado?.let { libro ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = colores.acentoOroSuave,
                                border = BorderStroke(grosorBorde, colores.acentoOro)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = colores.exito
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = loreTexto("Libro vinculado", "Linked book"),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colores.primario
                                        )
                                        Text(
                                            text = libro.titulo,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = colores.textoPrincipal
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
                                            color = colores.textoSecundario
                                        )
                                    }
                                    IconButton(onClick = { libroSeleccionado = null }) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = loreTexto("Quitar libro", "Remove book"),
                                            tint = colores.textoPrincipal
                                        )
                                    }
                                }
                            }
                        }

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
                                        color = colores.primario
                                    )
                                    Text(
                                        text = loreTexto(
                                            "Consultando catálogo de Open Library...",
                                            "Searching Open Library catalog..."
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colores.textoPrincipal
                                    )
                                }
                            }

                            uiState.errorApi != null -> {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    color = colores.errorSuave,
                                    border = BorderStroke(grosorBorde, colores.error)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = uiState.errorApi,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colores.error,
                                            fontWeight = FontWeight.Medium
                                        )
                                        if (uiState.ultimaConsultaApi.isNotBlank()) {
                                            OutlinedButton(
                                                onClick = onReintentarBusqueda,
                                                border = BorderStroke(grosorBorde, colores.error),
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    contentColor = colores.error
                                                )
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Refresh,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = loreTexto("Reintentar", "Retry"),
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            uiState.busquedaApiRealizada && uiState.resultadosLibros.isEmpty() -> {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    color = colores.primarioSuave,
                                    border = BorderStroke(1.dp, colores.borde)
                                ) {
                                    Text(
                                        text = loreTexto(
                                            "No se encontraron libros para \"${uiState.ultimaConsultaApi}\". Prueba con otra palabra clave.",
                                            "No books found for \"${uiState.ultimaConsultaApi}\". Try another keyword."
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colores.textoSecundario,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            uiState.resultadosLibros.isNotEmpty() -> {
                                Text(
                                    text = loreTexto(
                                        "Toca un resultado para vincularlo (${uiState.resultadosLibros.size} encontrados):",
                                        "Tap a result to link it (${uiState.resultadosLibros.size} found):"
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colores.primario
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
                                                        titulo = if (esIngles) {
                                                            "Notes: ${libro.titulo}"
                                                        } else {
                                                            "Apuntes: ${libro.titulo}"
                                                        }
                                                        errorTitulo = null
                                                    }
                                                },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (seleccionado) colores.acentoOroSuave else colores.fondo,
                                            border = BorderStroke(
                                                width = if (seleccionado) grosorBorde else 1.dp,
                                                color = if (seleccionado) colores.acentoOro else colores.borde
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
                                                    color = colores.textoPrincipal,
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
                                                    color = colores.textoSecundario
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. MATERIAL DE LECTURA LOCAL (PDF / EPUB)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colores.superficie),
                    border = BorderStroke(grosorBorde, colores.borde)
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
                                imageVector = Icons.Default.Description,
                                contentDescription = null,
                                tint = colores.primario
                            )
                            Text(
                                text = loreTexto(
                                    "Material de Lectura (PDF / EPUB)",
                                    "Reading Material (PDF / EPUB)"
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = colores.textoPrincipal
                            )
                        }

                        Text(
                            text = loreTexto(
                                "Adjunta un libro o apuntes en formato PDF o EPUB para leerlos directamente dentro del Grimorio.",
                                "Attach a book or study notes in PDF or EPUB format to read them right inside the Grimoire."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colores.textoSecundario
                        )

                        Button(
                            onClick = {
                                lanzadorDocumento.launch(
                                    arrayOf(
                                        "application/pdf",
                                        "application/epub+zip",
                                        "application/octet-stream"
                                    )
                                )
                            },
                            enabled = !importandoDocumento,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colores.primario,
                                contentColor = colores.sobrePrimario
                            ),
                            border = BorderStroke(grosorBorde, colores.acentoOro),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (importandoDocumento) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = colores.acentoOro
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = loreTexto("Importando documento...", "Importing document..."),
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Icon(Icons.Default.UploadFile, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (documentoRutaLocal.isNotBlank()) {
                                        loreTexto("Cambiar archivo PDF o EPUB", "Replace PDF or EPUB file")
                                    } else {
                                        loreTexto("Adjuntar PDF o EPUB", "Attach PDF or EPUB")
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (documentoRutaLocal.isNotBlank()) {
                            val textoUnidades = if (documentoTipo == GrimorioDocumentoHelper.TIPO_PDF) {
                                loreTexto("$progresoLecturaTotal páginas", "$progresoLecturaTotal pages")
                            } else {
                                loreTexto("$progresoLecturaTotal capítulos", "$progresoLecturaTotal chapters")
                            }

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = colores.exitoSuave,
                                border = BorderStroke(grosorBorde, colores.exito)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = colores.primario
                                    ) {
                                        Text(
                                            text = documentoTipo.ifBlank { "DOC" },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = colores.sobrePrimario,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = documentoNombre,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = colores.textoPrincipal,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (progresoLecturaTotal > 0) {
                                            Text(
                                                text = textoUnidades,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colores.textoSecundario
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            if (documentoRutaLocal != rutaOriginalGuardada) {
                                                GrimorioDocumentoHelper.eliminarArchivoLocal(documentoRutaLocal)
                                            }
                                            documentoNombre = ""
                                            documentoTipo = ""
                                            documentoRutaLocal = ""
                                            progresoLecturaActual = 0
                                            progresoLecturaTotal = 0
                                            errorDocumento = null
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = loreTexto("Quitar documento", "Remove document"),
                                            tint = colores.textoPrincipal
                                        )
                                    }
                                }
                            }
                        }

                        if (errorDocumento != null) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = colores.errorSuave,
                                border = BorderStroke(grosorBorde, colores.error)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = colores.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = errorDocumento.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colores.error,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. HARDWARE GPS (Ubicacion del Santuario)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colores.superficie),
                    border = BorderStroke(grosorBorde, colores.borde)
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
                                tint = colores.primario
                            )
                            Text(
                                text = loreTexto(
                                    "Santuario de Estudio",
                                    "Study Sanctuary"
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = colores.textoPrincipal
                            )
                        }

                        OutlinedTextField(
                            value = nombreSantuario,
                            onValueChange = { nombreSantuario = it },
                            label = {
                                Text(
                                    loreTexto(
                                        "Nombre del lugar (Ej: Biblioteca, Escritorio)",
                                        "Place name (E.g.: Library, Desk)"
                                    )
                                )
                            },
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
                                containerColor = colores.primario,
                                contentColor = colores.sobrePrimario
                            ),
                            border = BorderStroke(grosorBorde, colores.acentoOro),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (uiState.capturandoGps) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = colores.acentoOro
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = loreTexto(
                                        "Obteniendo coordenadas GPS...",
                                        "Getting GPS coordinates..."
                                    ),
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Icon(Icons.Default.MyLocation, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (uiState.latitudCapturada != null) {
                                        loreTexto("Actualizar ubicación GPS", "Update GPS location")
                                    } else {
                                        loreTexto("Capturar ubicación GPS actual", "Capture current GPS location")
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (uiState.latitudCapturada != null && uiState.longitudCapturada != null) {
                            val textoCoord = String.format(
                                Locale.US,
                                if (esIngles) "Latitude: %.5f  |  Longitude: %.5f" else "Latitud: %.5f  |  Longitud: %.5f",
                                uiState.latitudCapturada,
                                uiState.longitudCapturada
                            )
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = colores.exitoSuave,
                                border = BorderStroke(grosorBorde, colores.exito)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = colores.exito
                                    )
                                    Column {
                                        Text(
                                            text = loreTexto(
                                                "Coordenadas GPS vinculadas",
                                                "GPS coordinates linked"
                                            ),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = colores.textoPrincipal
                                        )
                                        Text(
                                            text = textoCoord,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colores.textoPrincipal
                                        )
                                    }
                                }
                            }
                        }

                        if (uiState.errorGps != null) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = colores.errorSuave,
                                border = BorderStroke(grosorBorde, colores.error)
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
                                            tint = colores.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = uiState.errorGps,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colores.error,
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
                                                }
                                            },
                                            border = BorderStroke(grosorBorde, colores.error),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                contentColor = colores.error
                                            )
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Settings,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = loreTexto(
                                                    "Abrir ajustes de ubicación",
                                                    "Open location settings"
                                                ),
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. DATOS DE LA CRONICA (Guardado en Cloud Firestore)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colores.superficie),
                    border = BorderStroke(grosorBorde, colores.borde)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = loreTexto("Datos de la Crónica", "Chronicle Details"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = colores.textoPrincipal
                        )

                        OutlinedTextField(
                            value = titulo,
                            onValueChange = {
                                titulo = it
                                errorTitulo = null
                            },
                            label = { Text(loreTexto("Título de la crónica *", "Chronicle title *")) },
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
                            label = { Text(loreTexto("Asignatura *", "Subject *")) },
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
                            label = { Text(loreTexto("Resumen o apuntes clave *", "Summary or key notes *")) },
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
                                color = colores.errorSuave,
                                border = BorderStroke(grosorBorde, colores.error)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = colores.error
                                    )
                                    Text(
                                        text = uiState.errorGuardado,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colores.error,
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
                                    tituloLimpio.isBlank() -> if (esIngles) {
                                        "Title is required."
                                    } else {
                                        "El título es obligatorio."
                                    }
                                    tituloLimpio.length < 3 -> if (esIngles) {
                                        "Enter at least 3 characters."
                                    } else {
                                        "Ingresa al menos 3 caracteres."
                                    }
                                    else -> null
                                }
                                errorAsignatura = if (asignaturaLimpia.isBlank()) {
                                    if (esIngles) "Enter the subject." else "Indica la asignatura."
                                } else {
                                    null
                                }
                                errorNotas = if (notasLimpias.isBlank()) {
                                    if (esIngles) "Add your notes or summary." else "Agrega tus apuntes o resumen."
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
                                        cronicaAEditar?.fechaCreacion ?: 0L,
                                        documentoNombre,
                                        documentoTipo,
                                        documentoRutaLocal,
                                        progresoLecturaActual,
                                        progresoLecturaTotal
                                    )
                                }
                            },
                            enabled = !uiState.guardando && !importandoDocumento,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colores.primario,
                                contentColor = colores.sobrePrimario
                            ),
                            border = BorderStroke(grosorBorde, colores.acentoOro),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            if (uiState.guardando) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.5.dp,
                                    color = colores.acentoOro
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = loreTexto("Guardando en la nube...", "Saving to the cloud..."),
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Icon(Icons.Default.Save, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (esEdicion) {
                                        loreTexto(
                                            "Actualizar Crónica en Firestore",
                                            "Update Chronicle in Firestore"
                                        )
                                    } else {
                                        loreTexto(
                                            "Guardar Crónica en Firestore",
                                            "Save Chronicle in Firestore"
                                        )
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