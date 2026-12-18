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
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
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
    onVolver: () -> Unit,
    onCambiarSoloLeibles: (Boolean) -> Unit = {}
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val esIngles = LocalLoreIdioma.current == IdiomaLore.INGLES
    val focusManager = LocalFocusManager.current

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
    var resultadosExpandidos by remember(cronicaAEditar?.id) {
        mutableStateOf(true)
    }
    var libroSeleccionado by remember(cronicaAEditar?.id) {
        mutableStateOf(
            if (cronicaAEditar != null && cronicaAEditar.libroTitulo.isNotBlank()) {
                LibroReferencia(
                    claveApi = cronicaAEditar.libroClaveApi,
                    titulo = cronicaAEditar.libroTitulo,
                    autor = cronicaAEditar.libroAutor,
                    anioPublicacion = cronicaAEditar.libroAnio,
                    coverId = cronicaAEditar.libroCoverId,
                    iaId = cronicaAEditar.libroIaId,
                    accesoEbook = cronicaAEditar.libroAccesoEbook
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

    // Errores de validación
    var errorTitulo by remember { mutableStateOf<String?>(null) }
    var errorAsignatura by remember { mutableStateOf<String?>(null) }
    var errorNotas by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(cronicaAEditar?.id) {
        onPrecargarGps(cronicaAEditar?.latitud, cronicaAEditar?.longitud)
    }

    // Reabre la lista cuando llega una nueva búsqueda
    LaunchedEffect(uiState.resultadosLibros) {
        if (uiState.resultadosLibros.isNotEmpty()) {
            resultadosExpandidos = true
        }
    }

    // Autocompleta el nombre del lugar detectado por Geocoder si el campo estaba vacío
    LaunchedEffect(uiState.lugarGpsSugerido) {
        if (uiState.lugarGpsSugerido.isNotBlank() && nombreSantuario.isBlank()) {
            nombreSantuario = uiState.lugarGpsSugerido
        }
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
            val rutaConservada = if (guardadoConfirmado.value) documentoRutaLocal else ""
            rutasTemporalesImportadas
                .filter { it.isNotBlank() && it != rutaOriginalGuardada && it != rutaConservada }
                .forEach { GrimorioDocumentoHelper.eliminarArchivoLocal(it) }
            onLimpiarEstadoFormulario()
        }
    }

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
                                    imageVector = LoreIcons.Volver,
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
                                color = colores.textoPrincipal
                            )
                        }
                    )
                    HorizontalDivider(thickness = bordeSutil, color = colores.borde)
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {

                // 1. BIBLIOGRAFÍA (Open Library)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colores.superficie),
                    border = BorderStroke(bordeSutil, colores.borde)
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = LoreIcons.Libro,
                                    contentDescription = null,
                                    tint = colores.primario
                                )
                                Text(
                                    text = loreTexto("Bibliografía", "Bibliography"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colores.textoPrincipal
                                )
                            }

                            FilterChip(
                                selected = uiState.soloLibrosLeibles,
                                onClick = { onCambiarSoloLeibles(!uiState.soloLibrosLeibles) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = loreTexto("Solo leíbles", "Readable only"),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = colores.superficieSutil,
                                    labelColor = colores.textoSecundario,
                                    iconColor = colores.primario,
                                    selectedContainerColor = colores.primarioHero,
                                    selectedLabelColor = colores.sobrePrimarioHero,
                                    selectedLeadingIconColor = colores.acentoOro
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = uiState.soloLibrosLeibles,
                                    borderColor = colores.borde,
                                    selectedBorderColor = colores.acentoOro,
                                    borderWidth = bordeSutil,
                                    selectedBorderWidth = bordeDestacado
                                )
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = consultaLibro,
                                onValueChange = { consultaLibro = it },
                                label = { Text(loreTexto("Buscar libro o tema", "Search book or topic")) },
                                placeholder = {
                                    Text(loreTexto("Ej: Clean Code, Cálculo...", "E.g.: Clean Code, Calculus..."))
                                },
                                trailingIcon = if (consultaLibro.isNotBlank()) {
                                    {
                                        IconButton(onClick = { consultaLibro = "" }) {
                                            Icon(
                                                imageVector = LoreIcons.Cerrar,
                                                contentDescription = loreTexto("Limpiar", "Clear"),
                                                tint = colores.textoSecundario
                                            )
                                        }
                                    }
                                } else null,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences,
                                    imeAction = ImeAction.Search
                                ),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        focusManager.clearFocus()
                                        onBuscarLibros(consultaLibro)
                                    }
                                ),
                                shape = RoundedCornerShape(12.dp),
                                colors = loreTextFieldColors(),
                                modifier = Modifier.weight(1f)
                            )

                            Button(
                                onClick = {
                                    focusManager.clearFocus()
                                    onBuscarLibros(consultaLibro)
                                },
                                enabled = !uiState.buscandoLibros,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colores.primarioHero,
                                    contentColor = colores.sobrePrimarioHero
                                ),
                                border = BorderStroke(bordeDestacado, colores.acentoOro),
                                contentPadding = PaddingValues(horizontal = 14.dp),
                                modifier = Modifier.height(56.dp)
                            ) {
                                Icon(
                                    imageVector = LoreIcons.Buscar,
                                    contentDescription = loreTexto("Buscar libros", "Search books")
                                )
                            }
                        }

                        libroSeleccionado?.let { libro ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = colores.acentoOroSuave,
                                border = BorderStroke(bordeDestacado, colores.acentoOro)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    PortadaLibroOpenLibrary(
                                        urlPortada = libro.urlPortada,
                                        ancho = 40.dp,
                                        alto = 56.dp
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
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
                                            color = colores.textoPrincipal,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val infoLibro = buildString {
                                            append(libro.autor)
                                            if (libro.anioPublicacion != null) {
                                                append(" • ${libro.anioPublicacion}")
                                            }
                                        }
                                        Text(
                                            text = infoLibro,
                                            style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                            color = colores.textoSecundario,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (libro.tieneLecturaOnline) {
                                            Text(
                                                text = if (libro.esLecturaLibre) {
                                                    loreTexto("Disponible para lectura libre", "Available for free reading")
                                                } else {
                                                    loreTexto("Disponible por préstamo web", "Available for web borrow")
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = colores.exito
                                            )
                                        }
                                    }
                                    IconButton(onClick = { libroSeleccionado = null }) {
                                        Icon(
                                            imageVector = LoreIcons.Cerrar,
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
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.5.dp,
                                        color = colores.primario
                                    )
                                    Text(
                                        text = loreTexto(
                                            "Consultando Open Library...",
                                            "Searching Open Library..."
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colores.textoPrincipal
                                    )
                                }
                            }

                            uiState.errorApi != null -> {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AvisoEstadoLore(mensaje = uiState.errorApi, esError = true)
                                    if (uiState.ultimaConsultaApi.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = onReintentarBusqueda,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(bordeDestacado, colores.error),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colores.error)
                                        ) {
                                            Icon(
                                                imageVector = LoreIcons.Reintentar,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = loreTexto("Reintentar búsqueda", "Retry search"),
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }
                                }
                            }

                            uiState.busquedaApiRealizada && uiState.resultadosLibros.isEmpty() -> {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    color = colores.primarioSuave,
                                    border = BorderStroke(bordeSutil, colores.borde)
                                ) {
                                    Text(
                                        text = if (uiState.soloLibrosLeibles) {
                                            loreTexto(
                                                "No hay libros leíbles online para \"${uiState.ultimaConsultaApi}\". Prueba desactivando \"Solo leíbles\".",
                                                "No online-readable books found for \"${uiState.ultimaConsultaApi}\". Try turning off \"Readable only\"."
                                            )
                                        } else {
                                            loreTexto(
                                                "No se encontraron libros para \"${uiState.ultimaConsultaApi}\". Prueba con otra palabra clave.",
                                                "No books found for \"${uiState.ultimaConsultaApi}\". Try another keyword."
                                            )
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colores.textoSecundario,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            uiState.resultadosLibros.isNotEmpty() -> {
                                if (!resultadosExpandidos) {
                                    TextButton(
                                        onClick = { resultadosExpandidos = true },
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                                    ) {
                                        Text(
                                            text = loreTexto(
                                                "Ver otros resultados (${uiState.resultadosLibros.size})",
                                                "Show other results (${uiState.resultadosLibros.size})"
                                            ),
                                            style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                                            color = colores.primario
                                        )
                                    }
                                } else {
                                    Text(
                                        text = loreTexto(
                                            "Toca un libro para vincularlo (${uiState.resultadosLibros.size}):",
                                            "Tap a book to link it (${uiState.resultadosLibros.size}):"
                                        ),
                                        style = MaterialTheme.typography.labelMedium.conNumerosTabulares(),
                                        color = colores.primario
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        uiState.resultadosLibros.take(6).forEach { libro ->
                                            val seleccionado =
                                                libroSeleccionado?.claveApi == libro.claveApi &&
                                                        libro.claveApi.isNotBlank()
                                            val formaFila = RoundedCornerShape(12.dp)
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(formaFila)
                                                    .clickable {
                                                        libroSeleccionado = libro
                                                        resultadosExpandidos = false
                                                        if (titulo.isBlank()) {
                                                            titulo = if (esIngles) {
                                                                "Notes: ${libro.titulo}"
                                                            } else {
                                                                "Apuntes: ${libro.titulo}"
                                                            }
                                                            errorTitulo = null
                                                        }
                                                    },
                                                shape = formaFila,
                                                color = if (seleccionado) colores.acentoOroSuave else colores.superficieSutil,
                                                border = BorderStroke(
                                                    width = if (seleccionado) bordeDestacado else bordeSutil,
                                                    color = if (seleccionado) colores.acentoOro else colores.borde
                                                )
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    PortadaLibroOpenLibrary(
                                                        urlPortada = libro.urlPortada,
                                                        ancho = 38.dp,
                                                        alto = 52.dp
                                                    )
                                                    Column(
                                                        modifier = Modifier.weight(1f),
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
                                                            style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                                            color = colores.textoSecundario,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        if (libro.tieneLecturaOnline) {
                                                            Text(
                                                                text = if (libro.esLecturaLibre) {
                                                                    loreTexto("Lectura libre", "Free to read")
                                                                } else {
                                                                    loreTexto("Préstamo web", "Web borrow")
                                                                },
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (libro.esLecturaLibre) colores.exito else colores.primario
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. MATERIAL PDF / EPUB
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colores.superficie),
                    border = BorderStroke(bordeSutil, colores.borde)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Description,
                                contentDescription = null,
                                tint = colores.primario
                            )
                            Text(
                                text = loreTexto("Material PDF / EPUB", "PDF / EPUB Material"),
                                style = MaterialTheme.typography.titleMedium,
                                color = colores.textoPrincipal
                            )
                        }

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
                                containerColor = colores.primarioHero,
                                contentColor = colores.sobrePrimarioHero
                            ),
                            border = BorderStroke(bordeDestacado, colores.acentoOro),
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
                                    style = MaterialTheme.typography.labelLarge
                                )
                            } else {
                                Icon(Icons.Rounded.UploadFile, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (documentoRutaLocal.isNotBlank()) {
                                        loreTexto("Cambiar archivo PDF o EPUB", "Replace PDF or EPUB file")
                                    } else {
                                        loreTexto("Adjuntar PDF o EPUB", "Attach PDF or EPUB")
                                    },
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        if (documentoRutaLocal.isNotBlank()) {
                            val textoUnidades = if (documentoTipo == GrimorioDocumentoHelper.TIPO_PDF) {
                                lorePlural(progresoLecturaTotal, "página", "páginas", "page", "pages")
                            } else {
                                lorePlural(progresoLecturaTotal, "capítulo", "capítulos", "chapter", "chapters")
                            }

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = colores.exitoSuave,
                                border = BorderStroke(bordeDestacado, colores.exito)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = colores.primarioHero
                                    ) {
                                        Text(
                                            text = documentoTipo.ifBlank { "DOC" },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = colores.sobrePrimarioHero,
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
                                                style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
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
                                            imageVector = LoreIcons.Cerrar,
                                            contentDescription = loreTexto("Quitar documento", "Remove document"),
                                            tint = colores.textoPrincipal
                                        )
                                    }
                                }
                            }
                        }

                        if (errorDocumento != null) {
                            AvisoEstadoLore(mensaje = errorDocumento.orEmpty(), esError = true)
                        }
                    }
                }

                // 3. UBICACIÓN DE ESTUDIO (GPS + Geocoder)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colores.superficie),
                    border = BorderStroke(bordeSutil, colores.borde)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = LoreIcons.Ubicacion,
                                contentDescription = null,
                                tint = colores.primario
                            )
                            Text(
                                text = loreTexto("Ubicación de estudio", "Study Location"),
                                style = MaterialTheme.typography.titleMedium,
                                color = colores.textoPrincipal
                            )
                        }

                        OutlinedTextField(
                            value = nombreSantuario,
                            onValueChange = { nombreSantuario = it },
                            label = { Text(loreTexto("Nombre del lugar", "Place name")) },
                            placeholder = {
                                Text(loreTexto("Ej: Biblioteca, Escritorio...", "E.g.: Library, Desk..."))
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            ),
                            shape = RoundedCornerShape(12.dp),
                            colors = loreTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                focusManager.clearFocus()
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
                                containerColor = colores.primarioHero,
                                contentColor = colores.sobrePrimarioHero
                            ),
                            border = BorderStroke(bordeDestacado, colores.acentoOro),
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
                                    text = loreTexto("Obteniendo ubicación GPS...", "Getting GPS location..."),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            } else {
                                Icon(Icons.Rounded.MyLocation, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (uiState.latitudCapturada != null) {
                                        loreTexto("Actualizar ubicación GPS", "Update GPS location")
                                    } else {
                                        loreTexto("Capturar ubicación GPS", "Capture GPS location")
                                    },
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        if (uiState.latitudCapturada != null && uiState.longitudCapturada != null) {
                            val lat = uiState.latitudCapturada
                            val lon = uiState.longitudCapturada
                            val textoCoord = String.format(Locale.US, "%.5f, %.5f", lat, lon)

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = colores.exitoSuave,
                                border = BorderStroke(bordeDestacado, colores.exito)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = LoreIcons.Completado,
                                        contentDescription = null,
                                        tint = colores.exito
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = loreTexto("Coordenadas vinculadas", "Coordinates linked"),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = colores.textoPrincipal
                                        )
                                        Text(
                                            text = textoCoord,
                                            style = MaterialTheme.typography.bodySmall.conNumerosTabulares(),
                                            color = colores.textoPrincipal
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            abrirUbicacionEnMapa(
                                                context = context,
                                                latitud = lat,
                                                longitud = lon,
                                                etiqueta = nombreSantuario.ifBlank { titulo }
                                            )
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Map,
                                            contentDescription = loreTexto("Ver en mapa", "View on map"),
                                            tint = colores.primario
                                        )
                                    }
                                    IconButton(onClick = { onPrecargarGps(null, null) }) {
                                        Icon(
                                            imageVector = LoreIcons.Cerrar,
                                            contentDescription = loreTexto("Quitar ubicación", "Remove location"),
                                            tint = colores.textoPrincipal
                                        )
                                    }
                                }
                            }
                        }

                        if (uiState.errorGps != null) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = colores.errorSuave,
                                border = BorderStroke(bordeDestacado, colores.error)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocationOff,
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

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                lanzadorPermisoGps.launch(
                                                    arrayOf(
                                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                                    )
                                                )
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(bordeDestacado, colores.error),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colores.error)
                                        ) {
                                            Icon(LoreIcons.Reintentar, null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(loreTexto("Reintentar", "Retry"), style = MaterialTheme.typography.labelMedium)
                                        }

                                        if (uiState.gpsDesactivado) {
                                            OutlinedButton(
                                                onClick = {
                                                    runCatching {
                                                        context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                                    }
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(bordeDestacado, colores.error),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colores.error)
                                            ) {
                                                Icon(Icons.Rounded.Settings, null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(loreTexto("Ajustes GPS", "GPS Settings"), style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. DATOS DE LA CRÓNICA
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colores.superficie),
                    border = BorderStroke(bordeSutil, colores.borde)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = loreTexto("Datos de la crónica", "Chronicle Details"),
                            style = MaterialTheme.typography.titleMedium,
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
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            ),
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
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            ),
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
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences
                            ),
                            shape = RoundedCornerShape(12.dp),
                            colors = loreTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (uiState.errorGuardado != null) {
                            AvisoEstadoLore(mensaje = uiState.errorGuardado, esError = true)
                        }

                        Button(
                            onClick = {
                                focusManager.clearFocus()
                                val tituloLimpio = titulo.trim()
                                val asignaturaLimpia = asignatura.trim()
                                val notasLimpias = notas.trim()

                                errorTitulo = when {
                                    tituloLimpio.isBlank() -> if (esIngles) "Title is required." else "El título es obligatorio."
                                    tituloLimpio.length < 3 -> if (esIngles) "Enter at least 3 characters." else "Ingresa al menos 3 caracteres."
                                    else -> null
                                }
                                errorAsignatura = if (asignaturaLimpia.isBlank()) {
                                    if (esIngles) "Enter the subject." else "Indica la asignatura."
                                } else null
                                errorNotas = if (notasLimpias.isBlank()) {
                                    if (esIngles) "Add your notes or summary." else "Agrega tus apuntes o resumen."
                                } else null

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
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colores.primarioHero,
                                contentColor = colores.sobrePrimarioHero
                            ),
                            border = BorderStroke(bordeDestacado, colores.acentoOro),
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
                                    text = loreTexto("Guardando...", "Saving..."),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            } else {
                                Icon(LoreIcons.Guardar, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (esEdicion) {
                                        loreTexto("Actualizar crónica", "Update chronicle")
                                    } else {
                                        loreTexto("Guardar crónica", "Save chronicle")
                                    },
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}