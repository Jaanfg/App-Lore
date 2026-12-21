package com.jaanfg.lore.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.jaanfg.lore.model.ContextoPaywallPro
import com.jaanfg.lore.model.CronicaGrimorio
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
    onCambiarSoloLeibles: (Boolean) -> Unit = {}
) {
    val colores = LocalLoreColors.current
    val planLore = LocalLorePlan.current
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
    var progresoImportacion by remember { mutableIntStateOf(0) }
    var etiquetaProcesoDoc by remember { mutableStateOf("") }
    var mensajeExitoOcr by remember { mutableStateOf<String?>(null) }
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

    val lanzadorDocumento = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            importandoDocumento = true
            progresoImportacion = 0
            etiquetaProcesoDoc = if (esIngles) "Importing document..." else "Importando documento..."
            mensajeExitoOcr = null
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
            mensajeExitoOcr = null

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
                // Solo descuenta cuota mensual cuando el OCR termina sin fallo técnico
                onRegistrarEscaneoOcr()
                if (textoDetectado.isNotBlank()) {
                    mensajeExitoOcr = if (esIngles) {
                        "OCR complete: text added to your notes (${paginasUris.size} pages scanned)."
                    } else {
                        "OCR completado: texto agregado a tus apuntes (${paginasUris.size} hojas escaneadas)."
                    }
                } else {
                    mensajeExitoOcr = if (esIngles) {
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

    // Pregunta al adjuntar PDF/EPUB: ¿Lectura libre o vincular a esta crónica?
    docRecienImportado?.let { importado ->
        AlertDialog(
            onDismissRequest = { docRecienImportado = null },
            containerColor = colores.superficieElevada,
            icon = {
                Icon(
                    imageVector = if (importado.tipo == GrimorioDocumentoHelper.TIPO_PDF) LoreIcons.Pdf else LoreIcons.Libro,
                    contentDescription = null,
                    tint = colores.acentoOro,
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
                        color = colores.primario,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = loreTexto(
                            "Puedes guardarlo al instante como lectura libre (sin asignatura obligatoria) o vincularlo a esta crónica con tus apuntes.",
                            "Save it right away as free reading (no subject required) or link it to this chronicle with your notes."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.textoSecundario
                    )
                }
            },
            confirmButton = {
                Button(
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
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colores.primarioHero,
                        contentColor = colores.sobrePrimarioHero
                    ),
                    border = BorderStroke(1.dp, colores.acentoOro)
                ) {
                    Text(loreTexto("Lectura libre", "Free reading"), style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        esLecturaLibre = false
                        docRecienImportado = null
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(bordeSutil, colores.borde)
                ) {
                    Text(loreTexto("Vincular a crónica", "Link to chronicle"), color = colores.textoPrincipal)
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
                // 1. MATERIAL PDF / EPUB (ILIMITADO) Y ESCÁNER OCR DE PIZARRAS (5/MES GRATIS O PRO)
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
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
                                    text = loreTexto("Documentos y Escáner OCR", "Documents & OCR Scanner"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colores.textoPrincipal
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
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
                                    .clip(RoundedCornerShape(8.dp))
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
                                    fontWeight = FontWeight.Bold,
                                    color = if (!planLore.puedeUsarOcr) colores.error else colores.textoPrincipal,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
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
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (documentoRutaLocal.isNotBlank()) {
                                        loreTexto("Cambiar archivo", "Replace file")
                                    } else {
                                        loreTexto("PDF / EPUB", "PDF / EPUB")
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            OutlinedButton(
                                onClick = lanzarEscaneoPizarra,
                                enabled = !importandoDocumento,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    bordeDestacado,
                                    if (planLore.puedeUsarOcr) colores.primario else colores.acentoOro
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = if (planLore.puedeUsarOcr) colores.primario else colores.acentoOro
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (planLore.puedeUsarOcr) Icons.Rounded.DocumentScanner else Icons.Rounded.WorkspacePremium,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (planLore.puedeUsarOcr) {
                                        loreTexto("Escanear OCR", "Scan OCR")
                                    } else {
                                        loreTexto("OCR · Lore Pro", "OCR · Lore Pro")
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Text(
                            text = if (planLore.esPro) {
                                loreTexto(
                                    "PDF/EPUB locales y escáner OCR de pizarras ilimitados con Lore Pro.",
                                    "Unlimited local PDF/EPUB files and whiteboard OCR scanning with Lore Pro."
                                )
                            } else {
                                loreTexto(
                                    "PDF y EPUB locales ilimitados. Te quedan ${planLore.escaneosOcrRestantesMes} de ${planLore.limiteOcrMensualGratis} escaneos OCR gratuitos este mes.",
                                    "Local PDF & EPUB files are unlimited. You have ${planLore.escaneosOcrRestantesMes} of ${planLore.limiteOcrMensualGratis} free OCR scans left this month."
                                )
                            },
                            style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                            color = colores.textoSecundario
                        )

                        // Barra de porcentaje 0% a 100% durante importación o lectura OCR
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
                                        color = colores.primario
                                    )
                                }
                                BarraProgresoLore(
                                    progreso = (progresoImportacion / 100f).coerceIn(0f, 1f),
                                    alto = 8.dp,
                                    colorIndicador = colores.acentoOro,
                                    colorRiel = colores.primarioSuave
                                )
                            }
                        }

                        if (mensajeExitoOcr != null) {
                            AvisoEstadoLore(mensaje = mensajeExitoOcr.orEmpty(), esError = false)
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
                                shape = RoundedCornerShape(12.dp),
                                color = colores.exitoSuave,
                                border = BorderStroke(bordeDestacado, colores.exito)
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
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = colores.primarioHero
                                        ) {
                                            Text(
                                                text = documentoTipo.ifBlank { "DOC" },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = colores.sobrePrimarioHero,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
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

                // 2. BIBLIOGRAFÍA (Open Library)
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
                                    Text(loreTexto("Ej: Anatomía, Historia, Novela...", "E.g.: Anatomy, History, Novel..."))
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
                                        text = loreTexto("Consultando Open Library...", "Searching Open Library..."),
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
                                                "No se encontraron libros para \"${uiState.ultimaConsultaApi}\".",
                                                "No books found for \"${uiState.ultimaConsultaApi}\"."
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
                                                            titulo = libro.titulo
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
                            Icon(LoreIcons.Ubicacion, null, tint = colores.primario)
                            Text(
                                text = loreTexto("Ubicación (opcional)", "Location (optional)"),
                                style = MaterialTheme.typography.titleMedium,
                                color = colores.textoPrincipal
                            )
                        }

                        OutlinedTextField(
                            value = nombreSantuario,
                            onValueChange = { nombreSantuario = it },
                            label = { Text(loreTexto("Nombre del lugar", "Place name")) },
                            placeholder = {
                                Text(loreTexto("Ej: Biblioteca, Café, Escritorio...", "E.g.: Library, Cafe, Desk..."))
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
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colores.acentoOro)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(loreTexto("Obteniendo ubicación GPS...", "Getting GPS location..."), style = MaterialTheme.typography.labelLarge)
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
                                shape = RoundedCornerShape(12.dp),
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
                                                    runCatching { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }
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

                // 4. DATOS DE LA CRÓNICA O LECTURA LIBRE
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = loreTexto("Detalles", "Details"),
                                style = MaterialTheme.typography.titleMedium,
                                color = colores.textoPrincipal
                            )
                            FilterChip(
                                selected = esLecturaLibre,
                                onClick = {
                                    esLecturaLibre = !esLecturaLibre
                                    if (esLecturaLibre) {
                                        errorAsignatura = null
                                        errorNotas = null
                                    }
                                },
                                label = {
                                    Text(
                                        text = loreTexto("Lectura libre", "Free reading"),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = colores.superficieSutil,
                                    labelColor = colores.textoSecundario,
                                    selectedContainerColor = colores.acentoOroSuave,
                                    selectedLabelColor = colores.textoPrincipal
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = esLecturaLibre,
                                    borderColor = colores.borde,
                                    selectedBorderColor = colores.acentoOro,
                                    borderWidth = bordeSutil,
                                    selectedBorderWidth = bordeDestacado
                                )
                            )
                        }

                        if (esLecturaLibre) {
                            Text(
                                text = loreTexto(
                                    "Modo lectura libre: no necesitas vincular asignatura ni escribir apuntes.",
                                    "Free reading mode: subject and notes are optional."
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = colores.primario
                            )
                        }

                        OutlinedTextField(
                            value = titulo,
                            onValueChange = {
                                titulo = it
                                errorTitulo = null
                            },
                            label = { Text(loreTexto("Título *", "Title *")) },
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
                                                    asignatura = ramo
                                                    errorAsignatura = null
                                                },
                                                label = {
                                                    Text(
                                                        text = ramo,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    containerColor = colores.superficieSutil,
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
                                val asignaturaLimpia = if (esLecturaLibre) "" else asignatura.trim()
                                val notasLimpias = notas.trim()
                                val tieneArchivo = documentoRutaLocal.isNotBlank()

                                errorTitulo = when {
                                    tituloLimpio.isBlank() -> if (esIngles) "Title is required." else "El título es obligatorio."
                                    tituloLimpio.length < 3 -> if (esIngles) "Enter at least 3 characters." else "Ingresa al menos 3 caracteres."
                                    else -> null
                                }
                                errorAsignatura = if (!esLecturaLibre && !tieneArchivo && asignaturaLimpia.isBlank()) {
                                    if (esIngles) "Enter the subject or enable Free reading." else "Indica la asignatura o activa Lectura libre."
                                } else null
                                errorNotas = if (!esLecturaLibre && !tieneArchivo && notasLimpias.isBlank()) {
                                    if (esIngles) "Add your notes or attach a document." else "Agrega tus apuntes o adjunta un documento."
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
                                Text(loreTexto("Guardando...", "Saving..."), style = MaterialTheme.typography.labelLarge)
                            } else {
                                Icon(LoreIcons.Guardar, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (esEdicion) {
                                        loreTexto("Actualizar crónica", "Update chronicle")
                                    } else if (esLecturaLibre) {
                                        loreTexto("Guardar lectura", "Save book")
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