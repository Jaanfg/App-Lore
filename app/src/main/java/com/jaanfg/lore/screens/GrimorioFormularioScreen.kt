package com.jaanfg.lore.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.jaanfg.lore.audio.EfectoSonidoLore
import com.jaanfg.lore.audio.LocalLoreFeedback
import com.jaanfg.lore.audio.PatronHapticoLore
import com.jaanfg.lore.data.remote.BibliotecaMultiFuenteClient
import com.jaanfg.lore.model.ContextoPaywallPro
import com.jaanfg.lore.model.CronicaGrimorio
import com.jaanfg.lore.model.FiltroBibliografia
import com.jaanfg.lore.model.FuenteBibliografia
import com.jaanfg.lore.model.IdiomaLore
import com.jaanfg.lore.model.LibroReferencia
import com.jaanfg.lore.ui.theme.*
import com.jaanfg.lore.util.DocumentoImportadoGrimorio
import com.jaanfg.lore.util.GrimorioDocumentoHelper
import com.jaanfg.lore.util.OcrEscanerHelper
import com.jaanfg.lore.util.OcrEscanerHelper.encontrarActivity
import com.jaanfg.lore.viewmodel.GrimorioUiState
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private enum class ModoCronicaForm {
    ESTUDIO,
    LECTURA_LIBRE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GrimorioFormularioScreen(
    uiState: GrimorioUiState,
    uidUsuario: String,
    cronicaAEditar: CronicaGrimorio?,
    asignaturasCursando: List<String> = emptyList(),
    onBuscarLibros: (String) -> Unit,
    onReintentarBusqueda: () -> Unit,
    onCapturarGps: () -> Unit,
    onPermisoGpsDenegado: () -> Unit,
    onPrecargarGps: (Double?, Double?) -> Unit,
    onRegistrarEscaneoOcr: () -> Unit = {},
    onAbrirPaywall: (ContextoPaywallPro) -> Unit = {},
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
    onCambiarSoloLeibles: (Boolean) -> Unit = {},
    onCambiarFiltroBibliografia: (FiltroBibliografia) -> Unit = {},
    onDescargarRecursoALector: (suspend (LibroReferencia, (Int) -> Unit) -> Result<DocumentoImportadoGrimorio>)? = null
) {
    val colores = LocalLoreColors.current
    val planLore = LocalLorePlan.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val esIngles = LocalLoreIdioma.current == IdiomaLore.INGLES
    val feedback = LocalLoreFeedback.current
    val focusManager = LocalFocusManager.current
    val colorToolbarTabs = colores.primarioHero.toArgb()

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
    var esLecturaLibre by remember(cronicaAEditar?.id) {
        mutableStateOf(
            cronicaAEditar != null &&
                    cronicaAEditar.tieneDocumentoAdjunto &&
                    cronicaAEditar.asignatura.isBlank()
        )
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
                    accesoEbook = cronicaAEditar.libroAccesoEbook,
                    fuente = cronicaAEditar.libroFuente.ifBlank { FuenteBibliografia.OPEN_LIBRARY.clave },
                    urlPortadaDirecta = cronicaAEditar.libroUrlPortada,
                    urlWebDirecta = cronicaAEditar.libroUrlWeb,
                    urlDescargaDirecta = cronicaAEditar.libroUrlDescarga,
                    formatoDescarga = cronicaAEditar.libroFormatoDescarga
                )
            } else {
                null
            }
        )
    }

    // Bloques avanzados colapsables
    var mostrarSeccionBibliografia by remember(cronicaAEditar?.id) {
        mutableStateOf(cronicaAEditar?.libroTitulo?.isNotBlank() == true)
    }
    var mostrarSeccionGps by remember(cronicaAEditar?.id) {
        mutableStateOf(
            cronicaAEditar?.latitud != null ||
                    cronicaAEditar?.nombreSantuario?.isNotBlank() == true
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
    var progresoImportacion by remember { mutableIntStateOf(0) }
    var etiquetaProcesoDoc by remember { mutableStateOf("") }
    var mensajeExitoDocumento by remember { mutableStateOf<String?>(null) }
    var errorDocumento by remember { mutableStateOf<String?>(null) }
    var docRecienImportado by remember { mutableStateOf<DocumentoImportadoGrimorio?>(null) }

    val rutasTemporalesImportadas = remember { mutableListOf<String>() }
    val guardadoConfirmado = remember { mutableStateOf(false) }

    // Errores de validación
    var errorTitulo by remember { mutableStateOf<String?>(null) }
    var errorAsignatura by remember { mutableStateOf<String?>(null) }
    var errorNotas by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(cronicaAEditar?.id) {
        onPrecargarGps(cronicaAEditar?.latitud, cronicaAEditar?.longitud)
    }

    LaunchedEffect(uiState.resultadosLibros) {
        if (uiState.resultadosLibros.isNotEmpty()) {
            mostrarSeccionBibliografia = true
            resultadosExpandidos = true
        }
    }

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

    // Importar directamente un EPUB de Gutendex o PDF Open Access de OpenAlex al lector local
    val importarDesdeBiblioteca: (LibroReferencia) -> Unit = { recurso ->
        if (!importandoDocumento) {
            focusManager.clearFocus()
            feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.LIGERO, 0.6f)
            scope.launch {
                importandoDocumento = true
                progresoImportacion = 5
                etiquetaProcesoDoc = if (esIngles) {
                    "Downloading ${recurso.formatoDescarga} to reader..."
                } else {
                    "Descargando ${recurso.formatoDescarga} al lector..."
                }
                mensajeExitoDocumento = null
                errorDocumento = null

                val resultado = if (onDescargarRecursoALector != null) {
                    onDescargarRecursoALector(recurso) { pct -> progresoImportacion = pct }
                } else {
                    BibliotecaMultiFuenteClient.descargarEImportarALector(
                        context = context,
                        uid = uidUsuario,
                        libro = recurso,
                        onProgreso = { pct -> progresoImportacion = pct }
                    )
                }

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
                        libroSeleccionado = recurso
                        resultadosExpandidos = false

                        if (titulo.isBlank()) {
                            titulo = recurso.titulo
                            errorTitulo = null
                        }
                        importandoDocumento = false
                        progresoImportacion = 100
                        mensajeExitoDocumento = if (esIngles) {
                            "${importado.tipo} imported to your local reader (${importado.totalUnidades} pages)."
                        } else {
                            "${importado.tipo} importado al lector local (${importado.totalUnidades} hojas)."
                        }
                        feedback.feedbackEvento(EfectoSonidoLore.VICTORIA, PatronHapticoLore.EXITO, 0.7f)
                    },
                    onFailure = { err ->
                        importandoDocumento = false
                        progresoImportacion = 0
                        errorDocumento = err.message ?: if (esIngles) {
                            "Could not download file directly. Open Preview instead."
                        } else {
                            "No se pudo descargar el archivo directo. Ábrelo en Vista previa."
                        }
                    }
                )
            }
        }
    }

    val lanzadorDocumento = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            importandoDocumento = true
            progresoImportacion = 0
            etiquetaProcesoDoc = if (esIngles) "Importing document..." else "Importando documento..."
            mensajeExitoDocumento = null
            errorDocumento = null
            val resultado = GrimorioDocumentoHelper.importarDocumentoDesdeUri(
                context = context,
                uid = uidUsuario,
                uri = uri,
                onProgreso = { porcentaje -> progresoImportacion = porcentaje }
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
                        titulo = importado.tituloSugerido
                            .ifBlank { importado.nombreVisible.substringBeforeLast('.') }
                            .ifBlank { importado.nombreVisible }
                        errorTitulo = null
                    }
                    importandoDocumento = false
                    if (!esEdicion) {
                        docRecienImportado = importado
                    }
                },
                onFailure = { err ->
                    errorDocumento = err.message ?: if (esIngles) {
                        "Only valid PDF or EPUB files are supported."
                    } else {
                        "Solo se admiten archivos PDF o EPUB válidos."
                    }
                    importandoDocumento = false
                    progresoImportacion = 0
                }
            )
        }
    }

    // Escáner ML Kit Document Scanner + OCR on-device para pizarras y guías
    val lanzadorEscanerOcr = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { resultado ->
        if (resultado.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(resultado.data)
        val paginasUris = scanResult?.pages?.map { it.imageUri }.orEmpty()
        val pdfUri = scanResult?.pdf?.uri
        if (paginasUris.isEmpty()) return@rememberLauncherForActivityResult

        scope.launch {
            importandoDocumento = true
            progresoImportacion = 5
            etiquetaProcesoDoc = if (esIngles) "Reading text with OCR..." else "Leyendo texto con OCR..."
            errorDocumento = null
            mensajeExitoDocumento = null

            val ocrRes = OcrEscanerHelper.extraerTextoDeImagenes(
                context = context,
                uris = paginasUris,
                onProgreso = { p ->
                    val factor = if (pdfUri != null) 0.70f else 0.95f
                    progresoImportacion = (p * factor).roundToInt().coerceIn(5, 95)
                }
            )

            val textoDetectado = ocrRes.getOrDefault("").trim()
            if (textoDetectado.isNotBlank()) {
                notas = if (notas.isBlank()) textoDetectado else "$notas\n\n$textoDetectado"
                errorNotas = null
                if (titulo.isBlank()) {
                    val primeraLinea = textoDetectado.lineSequence()
                        .map { it.trim() }
                        .firstOrNull { it.length >= 4 }
                        ?.take(58)
                    titulo = primeraLinea ?: if (esIngles) "Scanned notes" else "Apuntes escaneados"
                    errorTitulo = null
                }
            }

            if (pdfUri != null) {
                etiquetaProcesoDoc = if (esIngles) "Saving scanned PDF..." else "Guardando PDF escaneado..."
                val importRes = GrimorioDocumentoHelper.importarDocumentoDesdeUri(
                    context = context,
                    uid = uidUsuario,
                    uri = pdfUri,
                    onProgreso = { p ->
                        progresoImportacion = (70 + (p * 0.30f).roundToInt()).coerceIn(70, 100)
                    }
                )
                importRes.onSuccess { importado ->
                    if (documentoRutaLocal.isNotBlank() && documentoRutaLocal != rutaOriginalGuardada) {
                        GrimorioDocumentoHelper.eliminarArchivoLocal(documentoRutaLocal)
                    }
                    rutasTemporalesImportadas.add(importado.rutaLocal)
                    documentoNombre = if (titulo.isNotBlank()) "${titulo.take(32)}.pdf" else "Escaneo_OCR.pdf"
                    documentoTipo = importado.tipo
                    documentoRutaLocal = importado.rutaLocal
                    progresoLecturaActual = 0
                    progresoLecturaTotal = importado.totalUnidades
                }
            }

            progresoImportacion = 100
            importandoDocumento = false

            if (ocrRes.isFailure) {
                errorDocumento = ocrRes.exceptionOrNull()?.message
                    ?: if (esIngles) "OCR failed on scanned images." else "No se pudo leer el texto escaneado."
            } else {
                onRegistrarEscaneoOcr()
                mensajeExitoDocumento = if (textoDetectado.isNotBlank()) {
                    if (esIngles) {
                        "OCR complete: text added to your notes (${paginasUris.size} pages scanned)."
                    } else {
                        "OCR completado: texto agregado a tus apuntes (${paginasUris.size} hojas escaneadas)."
                    }
                } else {
                    if (esIngles) {
                        "Scan attached as PDF, though no readable text was detected."
                    } else {
                        "Escaneo adjuntado como PDF, aunque no se detectó texto legible."
                    }
                }
            }
        }
    }

    val lanzarEscaneoPizarra: () -> Unit = {
        focusManager.clearFocus()
        if (!planLore.puedeUsarOcr) {
            onAbrirPaywall(ContextoPaywallPro.LIMITE_OCR)
        } else {
            val activity = context.encontrarActivity()
            if (activity == null) {
                errorDocumento = if (esIngles) "Cannot launch scanner here." else "No se pudo iniciar el escáner en esta pantalla."
            } else {
                val scanner = GmsDocumentScanning.getClient(OcrEscanerHelper.crearOpcionesEscaner(maxPaginas = 12))
                scanner.getStartScanIntent(activity)
                    .addOnSuccessListener { intentSender ->
                        lanzadorEscanerOcr.launch(IntentSenderRequest.Builder(intentSender).build())
                    }
                    .addOnFailureListener { err ->
                        errorDocumento = err.localizedMessage
                            ?: if (esIngles) "Could not open document scanner." else "No se pudo abrir el escáner de documentos."
                    }
            }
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

    // Pregunta rápida al adjuntar PDF/EPUB desde el teléfono
    docRecienImportado?.let { importado ->
        AlertDialog(
            onDismissRequest = { docRecienImportado = null },
            shape = RoundedCornerShape(LoreRadios.Hero),
            containerColor = colores.superficieElevada,
            icon = {
                Icon(
                    imageVector = if (importado.tipo == GrimorioDocumentoHelper.TIPO_PDF) LoreIcons.Pdf else LoreIcons.Libro,
                    contentDescription = null,
                    tint = colores.grimorio,
                    modifier = Modifier.size(30.dp)
                )
            },
            title = {
                Text(
                    text = loreTexto("¿Cómo deseas usar este archivo?", "How do you want to use this file?"),
                    style = MaterialTheme.typography.titleLarge,
                    color = colores.textoPrincipal
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = importado.nombreVisible,
                        style = MaterialTheme.typography.titleSmall,
                        color = colores.grimorio,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = loreTexto(
                            "Guárdalo al instante como lectura libre o quédate aquí para añadir asignatura y apuntes.",
                            "Save right away as free reading or stay here to add a subject and notes."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.textoSecundario
                    )
                }
            },
            confirmButton = {
                LoreExpressivePrimaryButton(
                    texto = loreTexto("Lectura libre", "Free reading"),
                    colorInicio = colores.grimorio,
                    colorFin = colores.primarioHeroFin,
                    colorContenido = Color.White,
                    colorBordeDestacado = null,
                    altura = 44.dp,
                    onClick = {
                        esLecturaLibre = true
                        errorAsignatura = null
                        errorNotas = null
                        docRecienImportado = null
                        val tituloFinal = titulo.trim().ifBlank {
                            importado.tituloSugerido.ifBlank { importado.nombreVisible.substringBeforeLast('.') }
                        }
                        onGuardar(
                            null,
                            tituloFinal,
                            "",
                            notas.trim(),
                            nombreSantuario.trim(),
                            libroSeleccionado,
                            uiState.latitudCapturada,
                            uiState.longitudCapturada,
                            0L,
                            importado.nombreVisible,
                            importado.tipo,
                            importado.rutaLocal,
                            0,
                            importado.totalUnidades
                        )
                    }
                )
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        esLecturaLibre = false
                        docRecienImportado = null
                    }
                ) {
                    Text(loreTexto("Seguir editando", "Keep editing"), color = colores.textoPrincipal)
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
                                    tint = colores.grimorio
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
                    HorizontalDivider(thickness = bordeSutil, color = colores.borde.copy(alpha = 0.7f))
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
                // =========================================================================
                // 1. LO PRINCIPAL PRIMERO: TÍTULO, ASIGNATURA Y APUNTES
                // =========================================================================
                LoreExpressiveCard(
                    modifier = Modifier.fillMaxWidth(),
                    radio = LoreRadios.Hero,
                    elevacion = 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LoreConnectedButtonGroup(
                            opciones = ModoCronicaForm.entries,
                            seleccionada = if (esLecturaLibre) ModoCronicaForm.LECTURA_LIBRE else ModoCronicaForm.ESTUDIO,
                            etiqueta = { modo ->
                                when (modo) {
                                    ModoCronicaForm.ESTUDIO -> if (esIngles) "Study Note" else "Apunte / Crónica"
                                    ModoCronicaForm.LECTURA_LIBRE -> if (esIngles) "Free Reading" else "Lectura libre"
                                }
                            },
                            onSeleccionar = { modo ->
                                feedback.vibrar(PatronHapticoLore.LIGERO)
                                esLecturaLibre = modo == ModoCronicaForm.LECTURA_LIBRE
                                if (esLecturaLibre) {
                                    errorAsignatura = null
                                    errorNotas = null
                                }
                            },
                            colorActivoFondo = colores.grimorio,
                            colorActivoTexto = Color.White
                        )

                        OutlinedTextField(
                            value = titulo,
                            onValueChange = {
                                titulo = it
                                errorTitulo = null
                            },
                            label = { Text(loreTexto("Título *", "Title *")) },
                            placeholder = {
                                Text(
                                    loreTexto(
                                        "Ej: Resumen Unidad 2 o Paper de IA",
                                        "E.g.: Unit 2 Summary or AI Paper"
                                    )
                                )
                            },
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
                            shape = RoundedCornerShape(LoreRadios.Campo),
                            colors = loreTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (!esLecturaLibre) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = asignatura,
                                    onValueChange = {
                                        asignatura = it
                                        errorAsignatura = null
                                    },
                                    label = {
                                        Text(
                                            if (documentoRutaLocal.isNotBlank()) {
                                                loreTexto("Asignatura (opcional)", "Subject (optional)")
                                            } else {
                                                loreTexto("Asignatura *", "Subject *")
                                            }
                                        )
                                    },
                                    leadingIcon = { Icon(LoreIcons.Asignatura, null, tint = colores.grimorio) },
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
                                    shape = RoundedCornerShape(LoreRadios.Campo),
                                    colors = loreTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                if (asignaturasCursando.isNotEmpty()) {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        items(asignaturasCursando, key = { it }) { ramo ->
                                            val seleccionado = asignatura.trim().equals(ramo.trim(), ignoreCase = true)
                                            FilterChip(
                                                selected = seleccionado,
                                                onClick = {
                                                    feedback.vibrar(PatronHapticoLore.LIGERO)
                                                    asignatura = ramo
                                                    errorAsignatura = null
                                                },
                                                shape = CircleShape,
                                                label = {
                                                    Text(
                                                        text = ramo,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = if (seleccionado) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    containerColor = colores.grimorioSuave.copy(alpha = 0.65f),
                                                    labelColor = colores.textoPrincipal,
                                                    selectedContainerColor = colores.grimorio,
                                                    selectedLabelColor = Color.White
                                                ),
                                                border = FilterChipDefaults.filterChipBorder(
                                                    enabled = true,
                                                    selected = seleccionado,
                                                    borderColor = colores.grimorio.copy(alpha = 0.35f),
                                                    selectedBorderColor = colores.grimorio,
                                                    borderWidth = 1.dp,
                                                    selectedBorderWidth = 1.5.dp
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = notas,
                            onValueChange = {
                                notas = it
                                errorNotas = null
                            },
                            label = {
                                Text(
                                    if (esLecturaLibre || documentoRutaLocal.isNotBlank()) {
                                        loreTexto("Apuntes o texto OCR (opcional)", "Notes or OCR text (optional)")
                                    } else {
                                        loreTexto("Resumen o apuntes clave *", "Summary or key notes *")
                                    }
                                )
                            },
                            isError = errorNotas != null,
                            supportingText = errorNotas?.let { msg -> { Text(msg) } },
                            minLines = 3,
                            maxLines = 8,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            shape = RoundedCornerShape(LoreRadios.Campo),
                            colors = loreTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // =========================================================================
                // 2. DOCUMENTOS LOCALES (PDF / EPUB) Y ESCÁNER OCR DE PIZARRAS
                // =========================================================================
                LoreExpressiveCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Description, null, tint = colores.grimorio)
                                Text(
                                    text = loreTexto("PDF / EPUB y Escáner OCR", "PDF / EPUB & OCR Scanner"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colores.textoPrincipal
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = if (planLore.esPro) colores.acentoOroSuave else colores.superficieSutil,
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        planLore.esPro -> colores.acentoOro
                                        !planLore.puedeUsarOcr -> colores.error
                                        else -> colores.borde
                                    }
                                ),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(enabled = !planLore.esPro) {
                                        onAbrirPaywall(ContextoPaywallPro.LIMITE_OCR)
                                    }
                            ) {
                                Text(
                                    text = if (planLore.esPro) {
                                        "PRO · ∞ OCR"
                                    } else {
                                        "OCR ${planLore.escaneosOcrRestantesMes}/${planLore.limiteOcrMensualGratis}"
                                    },
                                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (!planLore.puedeUsarOcr) colores.error else colores.textoPrincipal,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LoreExpressiveTonalButton(
                                texto = if (documentoRutaLocal.isNotBlank()) {
                                    loreTexto("Cambiar archivo", "Replace file")
                                } else {
                                    loreTexto("PDF / EPUB", "PDF / EPUB")
                                },
                                enabled = !importandoDocumento,
                                colorFondo = colores.grimorioSuave,
                                colorContenido = colores.grimorio,
                                colorBorde = colores.grimorio.copy(alpha = 0.45f),
                                altura = 46.dp,
                                leadingContent = {
                                    Icon(Icons.Rounded.UploadFile, null, tint = colores.grimorio, modifier = Modifier.size(18.dp))
                                },
                                onClick = {
                                    lanzadorDocumento.launch(
                                        arrayOf(
                                            "application/pdf",
                                            "application/epub+zip",
                                            "application/octet-stream"
                                        )
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )

                            LoreExpressiveTonalButton(
                                texto = if (planLore.puedeUsarOcr) {
                                    loreTexto("Escanear OCR", "Scan OCR")
                                } else {
                                    loreTexto("OCR · Pro", "OCR · Pro")
                                },
                                enabled = !importandoDocumento,
                                colorFondo = if (planLore.puedeUsarOcr) colores.primarioSuave else colores.acentoOroSuave,
                                colorContenido = if (planLore.puedeUsarOcr) colores.primario else colores.textoPrincipal,
                                colorBorde = if (planLore.puedeUsarOcr) colores.primario.copy(alpha = 0.45f) else colores.acentoOro,
                                altura = 46.dp,
                                leadingContent = {
                                    Icon(
                                        imageVector = if (planLore.puedeUsarOcr) Icons.Rounded.DocumentScanner else Icons.Rounded.WorkspacePremium,
                                        contentDescription = null,
                                        tint = if (planLore.puedeUsarOcr) colores.primario else colores.acentoOro,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = lanzarEscaneoPizarra,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (importandoDocumento) {
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = etiquetaProcesoDoc.ifBlank { loreTexto("Procesando...", "Processing...") },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colores.textoSecundario
                                    )
                                    Text(
                                        text = "$progresoImportacion%",
                                        style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                        fontWeight = FontWeight.Bold,
                                        color = colores.grimorio
                                    )
                                }
                                BarraProgresoLore(
                                    progreso = (progresoImportacion / 100f).coerceIn(0f, 1f),
                                    alto = 8.dp,
                                    colorIndicador = colores.grimorio,
                                    colorRiel = colores.grimorioSuave
                                )
                            }
                        }

                        if (mensajeExitoDocumento != null) {
                            AvisoEstadoLore(mensaje = mensajeExitoDocumento.orEmpty(), esError = false)
                        }

                        if (documentoRutaLocal.isNotBlank()) {
                            val textoUnidades = lorePlural(
                                progresoLecturaTotal,
                                "hoja",
                                "hojas",
                                "page",
                                "pages"
                            )

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(LoreRadios.Campo),
                                color = colores.exitoSuave,
                                border = BorderStroke(1.2.dp, colores.exito)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    PortadaDocumentoLocal(
                                        rutaLocal = documentoRutaLocal,
                                        tipo = documentoTipo,
                                        urlRespaldo = libroSeleccionado?.urlPortada.orEmpty(),
                                        ancho = 42.dp,
                                        alto = 58.dp
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Surface(shape = CircleShape, color = colores.grimorio) {
                                            Text(
                                                text = documentoTipo.ifBlank { "DOC" },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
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

                // =========================================================================
                // 3. BIBLIOGRAFÍA MULTI-FUENTE (Google Books · OpenAlex · Gutendex)
                // =========================================================================
                LoreExpressiveCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(LoreRadios.Chip))
                                .clickable { mostrarSeccionBibliografia = !mostrarSeccionBibliografia }
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(LoreIcons.Libro, null, tint = colores.primario)
                                Column {
                                    Text(
                                        text = loreTexto("Bibliografía Multi-Fuente", "Multi-Source Bibliography"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colores.textoPrincipal
                                    )
                                    Text(
                                        text = libroSeleccionado?.titulo
                                            ?: loreTexto("Google Books · Papers OpenAlex · EPUB gratis", "Google Books · OpenAlex Papers · Free EPUB"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (libroSeleccionado != null) colores.primario else colores.textoSecundario,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (mostrarSeccionBibliografia) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = colores.textoSecundario
                            )
                        }

                        AnimatedVisibility(visible = mostrarSeccionBibliografia) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                HorizontalDivider(color = colores.borde.copy(alpha = 0.6f))

                                // Selector rápido: Todo · Libros · Papers · EPUB gratis
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(FiltroBibliografia.entries, key = { it.name }) { filtro ->
                                        val activo = uiState.filtroBibliografia == filtro
                                        val colorChip = when (filtro) {
                                            FiltroBibliografia.TODO -> colores.primarioHero
                                            FiltroBibliografia.LIBROS -> colores.primario
                                            FiltroBibliografia.PAPERS -> colores.oraculoInicio
                                            FiltroBibliografia.EPUB_GRATIS -> colores.grimorio
                                        }
                                        FilterChip(
                                            selected = activo,
                                            onClick = {
                                                feedback.vibrar(PatronHapticoLore.LIGERO)
                                                onCambiarFiltroBibliografia(filtro)
                                            },
                                            shape = CircleShape,
                                            label = {
                                                Text(
                                                    text = loreTexto(filtro.etiquetaEs, filtro.etiquetaEn),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (activo) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                    maxLines = 1
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                containerColor = colores.superficieSutil,
                                                labelColor = colores.textoPrincipal,
                                                selectedContainerColor = colorChip,
                                                selectedLabelColor = Color.White
                                            ),
                                            border = FilterChipDefaults.filterChipBorder(
                                                enabled = true,
                                                selected = activo,
                                                borderColor = colores.borde.copy(alpha = 0.7f),
                                                selectedBorderColor = colorChip,
                                                borderWidth = bordeSutil,
                                                selectedBorderWidth = 1.5.dp
                                            )
                                        )
                                    }
                                }

                                // Filtro adicional: Solo acceso libre / descargable
                                if (uiState.filtroBibliografia != FiltroBibliografia.EPUB_GRATIS) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        FilterChip(
                                            selected = uiState.soloLibrosLeibles,
                                            onClick = { onCambiarSoloLeibles(!uiState.soloLibrosLeibles) },
                                            shape = CircleShape,
                                            leadingIcon = {
                                                Icon(Icons.AutoMirrored.Rounded.MenuBook, null, modifier = Modifier.size(15.dp))
                                            },
                                            label = {
                                                Text(
                                                    text = loreTexto("Solo acceso abierto / leíble", "Open access / readable only"),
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
                                }

                                // Buscador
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
                                                when (uiState.filtroBibliografia) {
                                                    FiltroBibliografia.PAPERS -> loreTexto("Buscar paper, tema o DOI", "Search paper, topic, or DOI")
                                                    FiltroBibliografia.EPUB_GRATIS -> loreTexto("Buscar clásico EPUB gratis", "Search free EPUB classic")
                                                    else -> loreTexto("Buscar libro, autor o paper", "Search book, author, or paper")
                                                }
                                            )
                                        },
                                        placeholder = {
                                            Text(loreTexto("Ej: Clean Code, Machine Learning, Quijote...", "E.g.: Clean Code, Machine Learning..."))
                                        },
                                        trailingIcon = if (consultaLibro.isNotBlank()) {
                                            {
                                                IconButton(onClick = { consultaLibro = "" }) {
                                                    Icon(LoreIcons.Cerrar, loreTexto("Limpiar", "Clear"), tint = colores.textoSecundario)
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
                                        shape = RoundedCornerShape(LoreRadios.Campo),
                                        colors = loreTextFieldColors(),
                                        modifier = Modifier.weight(1f)
                                    )

                                    Button(
                                        onClick = {
                                            focusManager.clearFocus()
                                            onBuscarLibros(consultaLibro)
                                        },
                                        enabled = !uiState.buscandoLibros,
                                        shape = RoundedCornerShape(LoreRadios.Campo),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colores.primarioHero,
                                            contentColor = colores.sobrePrimarioHero
                                        ),
                                        contentPadding = PaddingValues(horizontal = 14.dp),
                                        modifier = Modifier.height(54.dp)
                                    ) {
                                        Icon(LoreIcons.Buscar, loreTexto("Buscar", "Search"))
                                    }
                                }

                                // Referencia seleccionada actualmente
                                libroSeleccionado?.let { libro ->
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(LoreRadios.Campo),
                                        color = colores.acentoOroSuave,
                                        border = BorderStroke(1.4.dp, colores.acentoOro)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(11.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                MiniaturaRecursoBibliografico(
                                                    libro = libro,
                                                    ancho = 42.dp,
                                                    alto = 58.dp
                                                )
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    BadgeFuenteBibliografia(fuente = libro.fuenteEnum)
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
                                                }
                                                IconButton(onClick = { libroSeleccionado = null }) {
                                                    Icon(LoreIcons.Cerrar, loreTexto("Quitar referencia", "Remove reference"), tint = colores.textoPrincipal)
                                                }
                                            }

                                            // Acciones sobre la referencia vinculada: Vista previa + Importar al lector
                                            if (libro.urlVistaWeb.isNotBlank() || libro.tieneDescargaDirecta) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    if (libro.urlVistaWeb.isNotBlank()) {
                                                        OutlinedButton(
                                                            onClick = { abrirUrlExterna(context, libro.urlVistaWeb, colorToolbarTabs) },
                                                            shape = CircleShape,
                                                            border = BorderStroke(1.1.dp, colores.primario),
                                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                            modifier = Modifier.weight(1f)
                                                        ) {
                                                            Icon(Icons.Rounded.OpenInNew, null, tint = colores.primario, modifier = Modifier.size(15.dp))
                                                            Spacer(modifier = Modifier.width(5.dp))
                                                            Text(
                                                                text = loreTexto("Vista previa", "Preview"),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                color = colores.primario,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                    if (libro.tieneDescargaDirecta) {
                                                        Button(
                                                            onClick = { importarDesdeBiblioteca(libro) },
                                                            enabled = !importandoDocumento,
                                                            shape = CircleShape,
                                                            colors = ButtonDefaults.buttonColors(
                                                                containerColor = colores.grimorio,
                                                                contentColor = Color.White
                                                            ),
                                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                            modifier = Modifier.weight(1.15f)
                                                        ) {
                                                            Icon(Icons.Rounded.Download, null, modifier = Modifier.size(15.dp))
                                                            Spacer(modifier = Modifier.width(5.dp))
                                                            Text(
                                                                text = loreTexto("Importar ${libro.formatoDescarga}", "Import ${libro.formatoDescarga}"),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Estado de resultados de búsqueda
                                when {
                                    uiState.buscandoLibros -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp, color = colores.primario)
                                            Text(
                                                text = when (uiState.filtroBibliografia) {
                                                    FiltroBibliografia.LIBROS -> loreTexto("Buscando en Google Books...", "Searching Google Books...")
                                                    FiltroBibliografia.PAPERS -> loreTexto("Buscando papers en OpenAlex...", "Searching OpenAlex papers...")
                                                    FiltroBibliografia.EPUB_GRATIS -> loreTexto("Buscando EPUBs en Gutendex...", "Searching Gutendex EPUBs...")
                                                    FiltroBibliografia.TODO -> loreTexto("Buscando en Google Books, OpenAlex y Gutendex...", "Searching Google Books, OpenAlex & Gutendex...")
                                                },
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
                                                    shape = CircleShape,
                                                    border = BorderStroke(bordeDestacado, colores.error),
                                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colores.error)
                                                ) {
                                                    Icon(LoreIcons.Reintentar, null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(loreTexto("Reintentar búsqueda", "Retry search"), style = MaterialTheme.typography.labelLarge)
                                                }
                                            }
                                        }
                                    }

                                    uiState.busquedaApiRealizada && uiState.resultadosLibros.isEmpty() -> {
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(LoreRadios.Campo),
                                            color = colores.primarioSuave,
                                            border = BorderStroke(bordeSutil, colores.borde)
                                        ) {
                                            Text(
                                                text = loreTexto(
                                                    "Sin resultados para \"${uiState.ultimaConsultaApi}\" en este filtro. Prueba cambiando a \"Todo\" o ajustando las palabras.",
                                                    "No results for \"${uiState.ultimaConsultaApi}\" in this filter. Try switching to \"All\"."
                                                ),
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
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                uiState.resultadosLibros.take(8).forEach { libro ->
                                                    val seleccionado =
                                                        libroSeleccionado?.claveApi == libro.claveApi &&
                                                                libro.claveApi.isNotBlank()
                                                    TarjetaResultadoBibliografia(
                                                        libro = libro,
                                                        seleccionado = seleccionado,
                                                        importandoDocumento = importandoDocumento,
                                                        onSeleccionar = {
                                                            feedback.vibrar(PatronHapticoLore.LIGERO)
                                                            libroSeleccionado = libro
                                                            resultadosExpandidos = false
                                                            if (titulo.isBlank()) {
                                                                titulo = libro.titulo
                                                                errorTitulo = null
                                                            }
                                                        },
                                                        onAbrirVistaPrevia = {
                                                            abrirUrlExterna(context, libro.urlVistaWeb, colorToolbarTabs)
                                                        },
                                                        onImportarALector = {
                                                            importarDesdeBiblioteca(libro)
                                                        }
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

                // =========================================================================
                // 4. UBICACIÓN / SANTUARIO GPS (OPCIONAL — COLAPSABLE)
                // =========================================================================
                LoreExpressiveCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(LoreRadios.Chip))
                                .clickable { mostrarSeccionGps = !mostrarSeccionGps }
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(LoreIcons.Ubicacion, null, tint = colores.grimorio)
                                Column {
                                    Text(
                                        text = loreTexto("Santuario GPS (opcional)", "GPS Sanctuary (optional)"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colores.textoPrincipal
                                    )
                                    Text(
                                        text = when {
                                            nombreSantuario.isNotBlank() -> nombreSantuario
                                            uiState.latitudCapturada != null -> loreTexto("Coordenadas vinculadas ✓", "Coordinates linked ✓")
                                            else -> loreTexto("Vincula el lugar para verlo en el Atlas Vivo", "Pin this spot to see it in Live Atlas")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (uiState.latitudCapturada != null) colores.grimorio else colores.textoSecundario,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (mostrarSeccionGps) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = colores.textoSecundario
                            )
                        }

                        AnimatedVisibility(visible = mostrarSeccionGps) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                HorizontalDivider(color = colores.borde.copy(alpha = 0.6f))

                                OutlinedTextField(
                                    value = nombreSantuario,
                                    onValueChange = { nombreSantuario = it },
                                    label = { Text(loreTexto("Nombre del lugar", "Place name")) },
                                    placeholder = {
                                        Text(loreTexto("Ej: Biblioteca, Café, Sala 302...", "E.g.: Library, Cafe, Room 302..."))
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Sentences,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                    shape = RoundedCornerShape(LoreRadios.Campo),
                                    colors = loreTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                LoreExpressiveTonalButton(
                                    texto = when {
                                        uiState.capturandoGps -> loreTexto("Obteniendo ubicación GPS...", "Getting GPS location...")
                                        uiState.latitudCapturada != null -> loreTexto("Actualizar ubicación GPS", "Update GPS location")
                                        else -> loreTexto("Capturar ubicación GPS", "Capture GPS location")
                                    },
                                    enabled = !uiState.capturandoGps,
                                    colorFondo = colores.grimorioSuave,
                                    colorContenido = colores.grimorio,
                                    colorBorde = colores.grimorio.copy(alpha = 0.45f),
                                    altura = 46.dp,
                                    leadingContent = {
                                        if (uiState.capturandoGps) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colores.grimorio)
                                        } else {
                                            Icon(Icons.Rounded.MyLocation, null, tint = colores.grimorio, modifier = Modifier.size(18.dp))
                                        }
                                    },
                                    onClick = {
                                        focusManager.clearFocus()
                                        lanzadorPermisoGps.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )

                                if (uiState.latitudCapturada != null && uiState.longitudCapturada != null) {
                                    val lat = uiState.latitudCapturada
                                    val lon = uiState.longitudCapturada
                                    val textoCoord = String.format(Locale.US, "%.5f, %.5f", lat, lon)

                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(LoreRadios.Campo),
                                        color = colores.exitoSuave,
                                        border = BorderStroke(1.2.dp, colores.exito)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(LoreIcons.Completado, null, tint = colores.exito)
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = loreTexto("Coordenadas vinculadas", "Coordinates linked"),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = colores.textoPrincipal
                                                )
                                                Text(textoCoord, style = MaterialTheme.typography.bodySmall.conNumerosTabulares(), color = colores.textoPrincipal)
                                            }
                                            IconButton(
                                                onClick = {
                                                    abrirUbicacionEnMapa(context, lat, lon, nombreSantuario.ifBlank { titulo })
                                                }
                                            ) {
                                                Icon(Icons.Rounded.Map, loreTexto("Ver en mapa", "View on map"), tint = colores.primario)
                                            }
                                            IconButton(onClick = { onPrecargarGps(null, null) }) {
                                                Icon(LoreIcons.Cerrar, loreTexto("Quitar ubicación", "Remove location"), tint = colores.textoPrincipal)
                                            }
                                        }
                                    }
                                }

                                if (uiState.errorGps != null) {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(LoreRadios.Campo),
                                        color = colores.errorSuave,
                                        border = BorderStroke(bordeDestacado, colores.error)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Icon(Icons.Rounded.LocationOff, null, tint = colores.error, modifier = Modifier.size(18.dp))
                                                Text(uiState.errorGps, style = MaterialTheme.typography.bodySmall, color = colores.error)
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
                                                    shape = CircleShape,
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
                                                            runCatching { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }
                                                        },
                                                        shape = CircleShape,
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
                    }
                }

                if (uiState.errorGuardado != null) {
                    AvisoEstadoLore(mensaje = uiState.errorGuardado, esError = true)
                }

                // =========================================================================
                // 5. BOTÓN GUARDAR PRINCIPAL
                // =========================================================================
                LoreExpressivePrimaryButton(
                    texto = when {
                        uiState.guardando -> loreTexto("Guardando...", "Saving...")
                        esEdicion -> loreTexto("Actualizar crónica", "Update chronicle")
                        esLecturaLibre -> loreTexto("Guardar lectura", "Save book")
                        else -> loreTexto("Guardar crónica", "Save chronicle")
                    },
                    icono = LoreIcons.Guardar,
                    enabled = !uiState.guardando && !importandoDocumento,
                    cargando = uiState.guardando,
                    colorInicio = colores.grimorio,
                    colorFin = colores.primarioHeroFin,
                    colorContenido = Color.White,
                    colorBordeDestacado = null,
                    onClick = {
                        focusManager.clearFocus()
                        val tituloLimpio = titulo.trim()
                        val asignaturaLimpia = if (esLecturaLibre) "" else asignatura.trim()
                        val notasLimpias = notas.trim()
                        val tieneArchivo = documentoRutaLocal.isNotBlank()

                        errorTitulo = when {
                            tituloLimpio.isBlank() -> if (esIngles) "Title is required." else "El título es obligatorio."
                            tituloLimpio.length < 3 -> if (esIngles) "Enter at least 3 characters." else "Ingresa al menos 3 caracteres."
                            else -> null
                        }
                        errorAsignatura = if (!esLecturaLibre && !tieneArchivo && asignaturaLimpia.isBlank()) {
                            if (esIngles) "Enter the subject or switch to Free reading." else "Indica la asignatura o cambia a Lectura libre."
                        } else null
                        errorNotas = if (!esLecturaLibre && !tieneArchivo && notasLimpias.isBlank()) {
                            if (esIngles) "Add your notes or attach a document." else "Agrega tus apuntes o adjunta un documento."
                        } else null

                        if (errorTitulo == null && errorAsignatura == null && errorNotas == null) {
                            feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.EXITO, 0.65f)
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
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun TarjetaResultadoBibliografia(
    libro: LibroReferencia,
    seleccionado: Boolean,
    importandoDocumento: Boolean,
    onSeleccionar: () -> Unit,
    onAbrirVistaPrevia: () -> Unit,
    onImportarALector: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val formaFila = RoundedCornerShape(LoreRadios.Campo)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(formaFila)
            .clickable(onClick = onSeleccionar),
        shape = formaFila,
        color = if (seleccionado) colores.acentoOroSuave else colores.superficieSutil,
        border = BorderStroke(
            width = if (seleccionado) bordeDestacado else bordeSutil,
            color = if (seleccionado) colores.acentoOro else colores.borde.copy(alpha = 0.7f)
        )
    ) {
        Column(
            modifier = Modifier.padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniaturaRecursoBibliografico(
                    libro = libro,
                    ancho = 40.dp,
                    alto = 56.dp
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    BadgeFuenteBibliografia(fuente = libro.fuenteEnum)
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
                        if (libro.editorialORevista.isNotBlank()) {
                            append(" · ${libro.editorialORevista}")
                        }
                    }
                    Text(
                        text = subtitulo,
                        style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                        color = colores.textoSecundario,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Botones rápidos: Vista previa (Chrome Custom Tabs) e Importar al lector (EPUB/PDF libre)
            if (libro.urlVistaWeb.isNotBlank() || libro.tieneDescargaDirecta) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (libro.urlVistaWeb.isNotBlank()) {
                        OutlinedButton(
                            onClick = onAbrirVistaPrevia,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, colores.primario.copy(alpha = 0.65f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                            modifier = Modifier.weight(1f).height(34.dp)
                        ) {
                            Icon(Icons.Rounded.OpenInNew, null, tint = colores.primario, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (libro.fuenteEnum == FuenteBibliografia.OPENALEX) {
                                    loreTexto("Ver artículo", "Open paper")
                                } else {
                                    loreTexto("Vista previa", "Preview")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colores.primario,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (libro.tieneDescargaDirecta) {
                        Button(
                            onClick = onImportarALector,
                            enabled = !importandoDocumento,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colores.grimorio,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                            modifier = Modifier.weight(1.25f).height(34.dp)
                        ) {
                            Icon(Icons.Rounded.Download, null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = loreTexto("Importar al lector", "Import to reader"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgeFuenteBibliografia(fuente: FuenteBibliografia) {
    val colores = LocalLoreColors.current
    val (fondo, texto) = when (fuente) {
        FuenteBibliografia.GOOGLE_BOOKS -> colores.primarioSuave to colores.primario
        FuenteBibliografia.OPENALEX -> colores.oraculoSuave to colores.oraculoInicio
        FuenteBibliografia.GUTENDEX -> colores.grimorioSuave to colores.grimorio
        FuenteBibliografia.OPEN_LIBRARY -> colores.acentoOroSuave to colores.textoPrincipal
    }
    Surface(shape = CircleShape, color = fondo) {
        Text(
            text = loreTexto(fuente.etiquetaEs, fuente.etiquetaEn),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = texto,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun MiniaturaRecursoBibliografico(
    libro: LibroReferencia,
    ancho: Dp,
    alto: Dp
) {
    val colores = LocalLoreColors.current
    if (libro.urlPortada.isNotBlank()) {
        PortadaLibroOpenLibrary(
            urlPortada = libro.urlPortada,
            ancho = ancho,
            alto = alto
        )
    } else {
        val esPaper = libro.fuenteEnum == FuenteBibliografia.OPENALEX
        val fondo = if (esPaper) colores.oraculoSuave else colores.primarioSuave
        val tinte = if (esPaper) colores.oraculoInicio else colores.primario
        Box(
            modifier = Modifier
                .size(width = ancho, height = alto)
                .clip(RoundedCornerShape(10.dp))
                .background(fondo)
                .border(1.dp, tinte.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (esPaper) Icons.Rounded.Article else LoreIcons.Libro,
                contentDescription = null,
                tint = tinte,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}