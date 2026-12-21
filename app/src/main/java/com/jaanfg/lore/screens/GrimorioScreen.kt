package com.jaanfg.lore.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jaanfg.lore.data.location.ProveedorUbicacionGps
import com.jaanfg.lore.model.CronicaGrimorio
import com.jaanfg.lore.model.IdiomaLore
import com.jaanfg.lore.ui.theme.*
import com.jaanfg.lore.util.DocumentoImportadoGrimorio
import com.jaanfg.lore.util.GrimorioDocumentoHelper
import com.jaanfg.lore.viewmodel.GrimorioUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private enum class FiltroGrimorio(val es: String, val en: String) {
    TODAS("Todas", "All"),
    LECTURAS("Lecturas", "Books & PDFs"),
    CON_GPS("Con GPS", "With GPS"),
    EN_ESTE_LUGAR("En este lugar", "Near here")
}

private const val RADIO_SANTUARIO_ACTUAL_METROS = 500f
private const val RADIO_ESTAS_AQUI_METROS = 150f

private val FormatoFechaCronica: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
private val CachePortadasOpenLibrary = object : LruCache<String, Bitmap>(24) {}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GrimorioScreen(
    uiState: GrimorioUiState,
    uidUsuario: String = "",
    onNuevaCronica: () -> Unit,
    onEditarCronica: (String) -> Unit,
    onAbrirLector: (String) -> Unit,
    onEliminarCronica: (String) -> Unit,
    onReintentarCarga: () -> Unit,
    onLimpiarFeedback: () -> Unit,
    onVolver: () -> Unit,
    onActualizarUbicacionActual: () -> Unit = {},
    onPermisoUbicacionActualDenegado: () -> Unit = {},
    onLimpiarErrorUbicacionActual: () -> Unit = {},
    onGuardarLecturaLibre: (DocumentoImportadoGrimorio) -> Unit = {},
    onVincularDocumentoACronica: (String, DocumentoImportadoGrimorio) -> Unit = { _, _ -> },
    onAbrirMapaSantuarios: () -> Unit = {}
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val esIngles = LocalLoreIdioma.current == IdiomaLore.INGLES
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var cronicaAEliminar by remember { mutableStateOf<CronicaGrimorio?>(null) }
    var filtroActivo by remember { mutableStateOf(FiltroGrimorio.TODAS) }

    // Importación rápida de PDF/EPUB desde la portada del Grimorio
    var importandoRapido by remember { mutableStateOf(false) }
    var progresoImportacionRapida by remember { mutableIntStateOf(0) }
    var errorImportacionRapida by remember { mutableStateOf<String?>(null) }
    var documentoPendienteDestino by remember { mutableStateOf<DocumentoImportadoGrimorio?>(null) }
    var eligiendoCronicaParaVincular by remember { mutableStateOf(false) }

    val lanzadorImportarRapido = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            importandoRapido = true
            progresoImportacionRapida = 0
            errorImportacionRapida = null
            val resultado = GrimorioDocumentoHelper.importarDocumentoDesdeUri(
                context = context,
                uid = uidUsuario,
                uri = uri,
                onProgreso = { p -> progresoImportacionRapida = p }
            )
            resultado.fold(
                onSuccess = { doc ->
                    importandoRapido = false
                    documentoPendienteDestino = doc
                    eligiendoCronicaParaVincular = false
                },
                onFailure = { err ->
                    importandoRapido = false
                    progresoImportacionRapida = 0
                    errorImportacionRapida = err.message ?: if (esIngles) {
                        "Only valid PDF or EPUB files are supported."
                    } else {
                        "Solo se admiten archivos PDF o EPUB válidos."
                    }
                }
            )
        }
    }

    val lanzadorPermisoUbicacion = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permisos ->
        val concedido =
            permisos[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                    permisos[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (concedido) {
            filtroActivo = FiltroGrimorio.EN_ESTE_LUGAR
            onActualizarUbicacionActual()
        } else {
            onPermisoUbicacionActualDenegado()
        }
    }

    val distanciasPorCronica = remember(
        uiState.cronicas,
        uiState.ubicacionActualLat,
        uiState.ubicacionActualLon
    ) {
        val latActual = uiState.ubicacionActualLat
        val lonActual = uiState.ubicacionActualLon
        if (latActual == null || lonActual == null) {
            emptyMap()
        } else {
            uiState.cronicas.mapNotNull { cronica ->
                val cLat = cronica.latitud
                val cLon = cronica.longitud
                if (cLat != null && cLon != null) {
                    cronica.id to ProveedorUbicacionGps.calcularDistanciaMetros(latActual, lonActual, cLat, cLon)
                } else {
                    null
                }
            }.toMap()
        }
    }

    val cronicasVisibles = remember(uiState.cronicas, filtroActivo, distanciasPorCronica) {
        when (filtroActivo) {
            FiltroGrimorio.TODAS -> uiState.cronicas
            FiltroGrimorio.LECTURAS -> uiState.cronicas.filter { it.tieneDocumentoAdjunto || it.libroTitulo.isNotBlank() }
            FiltroGrimorio.CON_GPS -> uiState.cronicas.filter { it.tieneUbicacionGps }
            FiltroGrimorio.EN_ESTE_LUGAR -> {
                if (distanciasPorCronica.isEmpty()) {
                    uiState.cronicas.filter { it.tieneUbicacionGps }
                } else {
                    uiState.cronicas
                        .filter { (distanciasPorCronica[it.id] ?: Float.MAX_VALUE) <= RADIO_SANTUARIO_ACTUAL_METROS }
                        .sortedBy { distanciasPorCronica[it.id] ?: Float.MAX_VALUE }
                }
            }
        }
    }

    val totalCronicas = uiState.cronicas.size
    val textoContador = lorePlural(
        cantidad = totalCronicas,
        singularEs = "crónica guardada",
        pluralEs = "crónicas guardadas",
        singularEn = "saved chronicle",
        pluralEn = "saved chronicles"
    )
    val mostrarFab = uiState.cronicas.isNotEmpty() || uiState.cargandoCronicas

    // Diálogo de barra de progreso 0%–100% mientras se importa desde Grimorio
    if (importandoRapido) {
        AlertDialog(
            onDismissRequest = {},
            containerColor = colores.superficieElevada,
            icon = { Icon(Icons.Rounded.UploadFile, null, tint = colores.acentoOro) },
            title = {
                Text(
                    text = loreTexto("Importando documento", "Importing document"),
                    style = MaterialTheme.typography.titleLarge,
                    color = colores.textoPrincipal
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = loreTexto("Copiando archivo y portada...", "Copying file and cover..."),
                            style = MaterialTheme.typography.bodySmall,
                            color = colores.textoSecundario
                        )
                        Text(
                            text = "$progresoImportacionRapida%",
                            style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                            color = colores.primario
                        )
                    }
                    BarraProgresoLore(
                        progreso = (progresoImportacionRapida / 100f).coerceIn(0f, 1f),
                        alto = 9.dp,
                        colorIndicador = colores.acentoOro,
                        colorRiel = colores.primarioSuave
                    )
                }
            },
            confirmButton = {}
        )
    }

    // Diálogo: ¿Lectura libre o vincular a una crónica?
    documentoPendienteDestino?.let { doc ->
        AlertDialog(
            onDismissRequest = {
                GrimorioDocumentoHelper.eliminarArchivoLocal(doc.rutaLocal)
                documentoPendienteDestino = null
                eligiendoCronicaParaVincular = false
            },
            containerColor = colores.superficieElevada,
            icon = {
                Icon(
                    imageVector = if (doc.tipo == GrimorioDocumentoHelper.TIPO_PDF) LoreIcons.Pdf else LoreIcons.Libro,
                    contentDescription = null,
                    tint = colores.acentoOro,
                    modifier = Modifier.size(30.dp)
                )
            },
            title = {
                Text(
                    text = if (eligiendoCronicaParaVincular) {
                        loreTexto("Elige una crónica", "Choose a chronicle")
                    } else {
                        loreTexto("¿Cómo deseas guardarlo?", "How do you want to save it?")
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = colores.textoPrincipal
                )
            },
            text = {
                if (!eligiendoCronicaParaVincular) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PortadaDocumentoLocal(
                                rutaLocal = doc.rutaLocal,
                                tipo = doc.tipo,
                                ancho = 42.dp,
                                alto = 58.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = doc.tituloSugerido.ifBlank { doc.nombreVisible },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colores.textoPrincipal,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${doc.tipo} · ${lorePlural(doc.totalUnidades, "hoja", "hojas", "page", "pages")}",
                                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                    color = colores.textoSecundario
                                )
                            }
                        }

                        Text(
                            text = loreTexto(
                                "Puedes abrirlo como lectura libre sin asignatura, o vincularlo a una crónica de estudio.",
                                "Save it as free reading without a subject, or link it to a study chronicle."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colores.textoSecundario
                        )

                        Button(
                            onClick = {
                                val listo = doc
                                documentoPendienteDestino = null
                                onGuardarLecturaLibre(listo)
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colores.primarioHero,
                                contentColor = colores.sobrePrimarioHero
                            ),
                            border = BorderStroke(1.dp, colores.acentoOro),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.MenuBook, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(loreTexto("Lectura libre (sin asignatura)", "Free reading (no subject)"), style = MaterialTheme.typography.labelLarge)
                        }

                        if (uiState.cronicas.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { eligiendoCronicaParaVincular = true },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(bordeDestacado, colores.primario),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(LoreIcons.Grimorio, null, tint = colores.primario, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = loreTexto("Vincular a una crónica", "Link to a chronicle"),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colores.primario
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(uiState.cronicas, key = { it.id }) { cronica ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        val listo = doc
                                        documentoPendienteDestino = null
                                        eligiendoCronicaParaVincular = false
                                        onVincularDocumentoACronica(cronica.id, listo)
                                    },
                                shape = RoundedCornerShape(10.dp),
                                color = colores.superficieSutil,
                                border = BorderStroke(bordeSutil, colores.borde)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = cronica.titulo,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colores.textoPrincipal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = cronica.asignatura.ifBlank { loreTexto("Lectura libre", "Free reading") },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colores.textoSecundario
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = {
                        if (eligiendoCronicaParaVincular) {
                            eligiendoCronicaParaVincular = false
                        } else {
                            GrimorioDocumentoHelper.eliminarArchivoLocal(doc.rutaLocal)
                            documentoPendienteDestino = null
                        }
                    }
                ) {
                    Text(
                        text = if (eligiendoCronicaParaVincular) loreTexto("Atrás", "Back") else loreTexto("Cancelar", "Cancel"),
                        color = colores.textoSecundario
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
                                text = loreTexto("Grimorio", "Grimoire"),
                                style = MaterialTheme.typography.titleLarge,
                                color = colores.textoPrincipal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        actions = {
                            IconButton(onClick = onAbrirMapaSantuarios) {
                                Icon(
                                    imageVector = Icons.Rounded.Map,
                                    contentDescription = loreTexto("Mapa de Santuarios", "Sanctuaries Map"),
                                    tint = colores.primario
                                )
                            }
                            IconButton(
                                onClick = {
                                    lanzadorImportarRapido.launch(
                                        arrayOf(
                                            "application/pdf",
                                            "application/epub+zip",
                                            "application/octet-stream"
                                        )
                                    )
                                },
                                enabled = !importandoRapido && !uiState.guardando
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.UploadFile,
                                    contentDescription = loreTexto("Importar PDF o EPUB", "Import PDF or EPUB"),
                                    tint = colores.acentoOro
                                )
                            }
                            IconButton(
                                onClick = onReintentarCarga,
                                enabled = !uiState.sincronizandoCronicas && !uiState.cargandoCronicas
                            ) {
                                if (uiState.sincronizandoCronicas) {
                                    CircularProgressIndicator(
                                        color = colores.primario,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = LoreIcons.Reintentar,
                                        contentDescription = loreTexto("Actualizar crónicas", "Refresh chronicles"),
                                        tint = colores.primario
                                    )
                                }
                            }
                        }
                    )
                    HorizontalDivider(thickness = bordeSutil, color = colores.borde)
                }
            },
            floatingActionButton = {
                if (mostrarFab) {
                    ExtendedFloatingActionButton(
                        onClick = onNuevaCronica,
                        containerColor = colores.primarioHero,
                        contentColor = colores.sobrePrimarioHero,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.border(
                            width = bordeDestacado,
                            color = colores.acentoOro,
                            shape = RoundedCornerShape(16.dp)
                        ),
                        icon = { Icon(LoreIcons.Agregar, contentDescription = null) },
                        text = {
                            Text(
                                text = loreTexto("Nueva Crónica", "New Chronicle"),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    )
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Barra resumen + acceso visible al Lector PDF/EPUB
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = colores.superficie,
                    border = BorderStroke(bordeSutil, colores.borde)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = LoreIcons.Grimorio,
                            contentDescription = null,
                            tint = colores.primario,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = textoContador,
                                style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                                color = colores.textoPrincipal
                            )
                            if (uiState.lugarActualDetectado.isNotBlank()) {
                                Text(
                                    text = loreTexto(
                                        "Lugar actual: ${uiState.lugarActualDetectado}",
                                        "Current place: ${uiState.lugarActualDetectado}"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colores.exito,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (uiState.actualizandoUbicacionActual) {
                            CircularProgressIndicator(
                                color = colores.primario,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            FilledTonalButton(
                                onClick = {
                                    lanzadorImportarRapido.launch(
                                        arrayOf(
                                            "application/pdf",
                                            "application/epub+zip",
                                            "application/octet-stream"
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = colores.acentoOroSuave,
                                    contentColor = colores.textoPrincipal
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.UploadFile, null, tint = colores.acentoOro, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = loreTexto("Subir PDF/EPUB", "Add PDF/EPUB"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                if (errorImportacionRapida != null) {
                    AvisoEstadoLore(mensaje = errorImportacionRapida.orEmpty(), esError = true)
                }

                // Filtros rápidos
                if (uiState.cronicas.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(FiltroGrimorio.entries, key = { it.name }) { filtro ->
                            val seleccionado = filtroActivo == filtro
                            FilterChip(
                                selected = seleccionado,
                                onClick = {
                                    onLimpiarErrorUbicacionActual()
                                    if (filtro == FiltroGrimorio.EN_ESTE_LUGAR) {
                                        lanzadorPermisoUbicacion.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    } else {
                                        filtroActivo = filtro
                                    }
                                },
                                leadingIcon = when (filtro) {
                                    FiltroGrimorio.EN_ESTE_LUGAR -> {
                                        {
                                            Icon(Icons.Rounded.MyLocation, null, modifier = Modifier.size(15.dp))
                                        }
                                    }
                                    FiltroGrimorio.LECTURAS -> {
                                        {
                                            Icon(Icons.AutoMirrored.Rounded.MenuBook, null, modifier = Modifier.size(15.dp))
                                        }
                                    }
                                    else -> null
                                },
                                label = {
                                    Text(
                                        text = loreTexto(filtro.es, filtro.en),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = colores.superficie,
                                    labelColor = colores.textoPrincipal,
                                    iconColor = colores.primario,
                                    selectedContainerColor = colores.primarioHero,
                                    selectedLabelColor = colores.sobrePrimarioHero,
                                    selectedLeadingIconColor = colores.acentoOro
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

                if (uiState.errorUbicacionActual != null) {
                    AvisoEstadoLore(mensaje = uiState.errorUbicacionActual, esError = true)
                }

                if (uiState.mensajeFeedback != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = colores.acentoOroSuave,
                        border = BorderStroke(bordeDestacado, colores.acentoOro)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(LoreIcons.Completado, null, tint = colores.acentoOro, modifier = Modifier.size(18.dp))
                            Text(
                                text = uiState.mensajeFeedback,
                                style = MaterialTheme.typography.labelMedium,
                                color = colores.textoPrincipal,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onLimpiarFeedback, modifier = Modifier.size(28.dp)) {
                                Icon(LoreIcons.Cerrar, loreTexto("Cerrar aviso", "Close notice"), tint = colores.textoPrincipal, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                if (uiState.errorFirestore != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = colores.errorSuave),
                        border = BorderStroke(bordeDestacado, colores.error)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(LoreIcons.SinConexion, null, tint = colores.error)
                                Text(loreTexto("Error de conexión", "Connection error"), style = MaterialTheme.typography.titleSmall, color = colores.error)
                            }
                            Text(uiState.errorFirestore, style = MaterialTheme.typography.bodySmall, color = colores.textoPrincipal)
                            OutlinedButton(
                                onClick = onReintentarCarga,
                                border = BorderStroke(bordeDestacado, colores.error),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colores.error)
                            ) {
                                Icon(LoreIcons.Reintentar, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(loreTexto("Reintentar", "Retry"), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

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
                                    text = loreTexto("Cargando tu Grimorio...", "Loading your Grimoire..."),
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
                            border = BorderStroke(bordeSutil, colores.borde)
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
                                        modifier = Modifier.padding(14.dp).size(36.dp)
                                    )
                                }
                                Text(
                                    text = loreTexto("Tu Grimorio aún está vacío", "Your Grimoire is still empty"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colores.textoPrincipal,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = textoConNegrita(
                                        texto = loreTexto(
                                            "Sube tus libros **PDF / EPUB** o crea crónicas de estudio con **Open Library**.",
                                            "Upload **PDF / EPUB** books or create study chronicles with **Open Library**."
                                        ),
                                        colorDestacado = colores.textoPrincipal
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colores.textoSecundario,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            lanzadorImportarRapido.launch(
                                                arrayOf("application/pdf", "application/epub+zip", "application/octet-stream")
                                            )
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(bordeDestacado, colores.primario),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.UploadFile, null, tint = colores.primario, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(loreTexto("PDF / EPUB", "PDF / EPUB"), style = MaterialTheme.typography.labelLarge, color = colores.primario)
                                    }
                                    Button(
                                        onClick = onNuevaCronica,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colores.primarioHero,
                                            contentColor = colores.sobrePrimarioHero
                                        ),
                                        border = BorderStroke(bordeDestacado, colores.acentoOro),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(LoreIcons.Agregar, null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(loreTexto("Crónica", "Chronicle"), style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }

                    cronicasVisibles.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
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
                                        imageVector = if (filtroActivo == FiltroGrimorio.EN_ESTE_LUGAR) {
                                            LoreIcons.Ubicacion
                                        } else {
                                            LoreIcons.SinResultados
                                        },
                                        contentDescription = null,
                                        tint = colores.primario,
                                        modifier = Modifier.padding(14.dp).size(28.dp)
                                    )
                                }
                                Text(
                                    text = if (filtroActivo == FiltroGrimorio.EN_ESTE_LUGAR) {
                                        loreTexto("Sin crónicas registradas cerca de aquí", "No chronicles logged near here")
                                    } else {
                                        loreTexto("No hay crónicas en este filtro", "No chronicles match this filter")
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colores.textoPrincipal,
                                    textAlign = TextAlign.Center
                                )
                                OutlinedButton(
                                    onClick = { filtroActivo = FiltroGrimorio.TODAS },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(bordeDestacado, colores.primario)
                                ) {
                                    Text(loreTexto("Ver todas las crónicas", "Show all chronicles"), style = MaterialTheme.typography.labelLarge, color = colores.primario)
                                }
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = cronicasVisibles,
                                key = { it.id }
                            ) { cronica ->
                                TarjetaCronicaGrimorio(
                                    cronica = cronica,
                                    distanciaMetros = distanciasPorCronica[cronica.id],
                                    esIngles = esIngles,
                                    onAbrirLector = { onAbrirLector(cronica.id) },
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

    cronicaAEliminar?.let { seleccionada ->
        AlertDialog(
            onDismissRequest = { cronicaAEliminar = null },
            containerColor = colores.superficieElevada,
            titleContentColor = colores.textoPrincipal,
            textContentColor = colores.textoSecundario,
            icon = { Icon(LoreIcons.Eliminar, null, tint = colores.error) },
            title = { Text(loreTexto("Eliminar crónica", "Delete chronicle"), style = MaterialTheme.typography.titleLarge, color = colores.textoPrincipal) },
            text = {
                Text(
                    text = textoConNegrita(
                        texto = loreTexto(
                            "¿Seguro que deseas eliminar **\"${seleccionada.titulo}\"**? Esta acción no se puede deshacer.",
                            "Are you sure you want to delete **\"${seleccionada.titulo}\"**? This action cannot be undone."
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
                    colors = ButtonDefaults.buttonColors(containerColor = colores.error, contentColor = Color.White)
                ) {
                    Text(loreTexto("Eliminar", "Delete"), style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { cronicaAEliminar = null },
                    border = BorderStroke(bordeSutil, colores.borde)
                ) {
                    Text(loreTexto("Cancelar", "Cancel"), style = MaterialTheme.typography.labelLarge, color = colores.textoPrincipal)
                }
            }
        )
    }
}

@Composable
private fun TarjetaCronicaGrimorio(
    cronica: CronicaGrimorio,
    distanciaMetros: Float?,
    esIngles: Boolean,
    onAbrirLector: () -> Unit,
    onEditar: () -> Unit,
    onSolicitarEliminar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val context = LocalContext.current

    val textoReciente = loreTexto("Reciente", "Recent")
    val textoFecha = remember(cronica.fechaActualizacion, textoReciente) {
        if (cronica.fechaActualizacion > 0L) {
            Instant.ofEpochMilli(cronica.fechaActualizacion)
                .atZone(ZoneId.systemDefault())
                .format(FormatoFechaCronica)
        } else {
            textoReciente
        }
    }
    val esLecturaLibre = cronica.asignatura.isBlank()
    val etiquetaCategoria = if (esLecturaLibre) {
        loreTexto("Lectura libre", "Free reading")
    } else {
        cronica.asignatura
    }
    val autorDesconocido = loreTexto("Autor desconocido", "Unknown author")
    val santuarioPorDefecto = loreTexto("Lugar de estudio", "Study spot")

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colores.superficie),
        border = BorderStroke(bordeSutil, colores.borde),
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
                    color = if (esLecturaLibre) colores.acentoOroSuave else colores.primarioSuave,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (esLecturaLibre) LoreIcons.Libro else LoreIcons.Asignatura,
                            contentDescription = null,
                            tint = if (esLecturaLibre) colores.acentoOro else colores.primario,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = etiquetaCategoria,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (esLecturaLibre) colores.textoPrincipal else colores.primario,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = textoFecha,
                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                    color = colores.textoSecundario
                )
            }

            Text(
                text = cronica.titulo,
                style = MaterialTheme.typography.titleMedium,
                color = colores.textoPrincipal
            )

            if (cronica.notas.isNotBlank()) {
                Text(
                    text = cronica.notas,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colores.textoSecundario,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Documento local PDF / EPUB con miniatura de portada y progreso por hojas
            if (cronica.tieneDocumentoAdjunto) {
                val disponibleLocal = remember(cronica.documentoRutaLocal) {
                    GrimorioDocumentoHelper.existeArchivoLocal(cronica.documentoRutaLocal)
                }
                val porcentaje = (cronica.porcentajeLectura * 100f).roundToInt()
                val etiquetaProgreso = if (cronica.progresoLecturaTotal > 0) {
                    loreTexto(
                        "Hoja ${cronica.progresoLecturaActual + 1} de ${cronica.progresoLecturaTotal} ($porcentaje%)",
                        "Page ${cronica.progresoLecturaActual + 1} of ${cronica.progresoLecturaTotal} ($porcentaje%)"
                    )
                } else {
                    loreTexto("Listo para leer", "Ready to read")
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onAbrirLector),
                    shape = RoundedCornerShape(12.dp),
                    color = colores.primarioSuave,
                    border = BorderStroke(1.dp, colores.primario.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PortadaDocumentoLocal(
                                rutaLocal = cronica.documentoRutaLocal,
                                tipo = cronica.documentoTipo,
                                urlRespaldo = cronica.urlPortadaLibro,
                                ancho = 44.dp,
                                alto = 62.dp
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = colores.primarioHero
                                ) {
                                    Text(
                                        text = cronica.documentoTipo.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colores.sobrePrimarioHero,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = cronica.documentoNombre.ifBlank { cronica.titulo },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colores.textoPrincipal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (disponibleLocal) {
                                        etiquetaProgreso
                                    } else {
                                        loreTexto("Adjunto en otro dispositivo", "Attached on another device")
                                    },
                                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                    color = colores.textoSecundario
                                )
                            }
                            Button(
                                onClick = onAbrirLector,
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colores.primarioHero,
                                    contentColor = colores.sobrePrimarioHero
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.MenuBook, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(loreTexto("Leer", "Read"), style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        if (cronica.progresoLecturaTotal > 0) {
                            BarraProgresoLore(
                                progreso = cronica.porcentajeLectura,
                                alto = 5.dp,
                                colorIndicador = colores.primario,
                                colorRiel = colores.superficie
                            )
                        }
                    }
                }
            }

            // Libro desde Open Library (mantiene siempre la portada en miniatura)
            if (cronica.libroTitulo.isNotBlank()) {
                val urlDestino = if (cronica.tieneLecturaOnline) {
                    cronica.urlLecturaOnline
                } else {
                    cronica.urlOpenLibrary
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = urlDestino.isNotBlank()) {
                            abrirUrlExterna(context, urlDestino)
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = colores.acentoOroSuave,
                    border = BorderStroke(1.dp, colores.acentoOro)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PortadaLibroOpenLibrary(
                            urlPortada = cronica.urlPortadaLibro,
                            ancho = 42.dp,
                            alto = 58.dp
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = cronica.libroTitulo,
                                style = MaterialTheme.typography.labelLarge,
                                color = colores.textoPrincipal,
                                maxLines = 2,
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
                                style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                color = colores.textoSecundario,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (urlDestino.isNotBlank()) {
                            if (cronica.tieneLecturaOnline) {
                                Button(
                                    onClick = { abrirUrlExterna(context, urlDestino) },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colores.primarioHero,
                                        contentColor = colores.sobrePrimarioHero
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.MenuBook, null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(loreTexto("Leer", "Read"), style = MaterialTheme.typography.labelMedium)
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInNew,
                                    contentDescription = loreTexto("Ver en Open Library", "View on Open Library"),
                                    tint = colores.primario,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Santuario GPS
            if (cronica.latitud != null && cronica.longitud != null) {
                val nombreLugar = cronica.nombreSantuario.ifBlank { santuarioPorDefecto }
                val coordenadasTexto = String.format(Locale.US, "%.5f, %.5f", cronica.latitud, cronica.longitud)
                val estaAqui = distanciaMetros != null && distanciaMetros <= RADIO_ESTAS_AQUI_METROS

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            abrirUbicacionEnMapa(context, cronica.latitud, cronica.longitud, nombreLugar)
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = if (estaAqui) colores.exitoSuave else colores.superficieSutil,
                    border = BorderStroke(1.dp, if (estaAqui) colores.exito else colores.borde)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(LoreIcons.Ubicacion, null, tint = colores.exito, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(nombreLugar, style = MaterialTheme.typography.labelLarge, color = colores.textoPrincipal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(coordenadasTexto, style = MaterialTheme.typography.labelSmall.conNumerosTabulares(), color = colores.textoSecundario)
                            if (distanciaMetros != null) {
                                Text(
                                    text = formatearDistanciaSantuario(distanciaMetros, esIngles),
                                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                    fontWeight = FontWeight.Bold,
                                    color = if (estaAqui) colores.exito else colores.primario
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { abrirUbicacionEnMapa(context, cronica.latitud, cronica.longitud, nombreLugar) },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, colores.primario.copy(alpha = 0.6f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.Map, null, tint = colores.primario, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(loreTexto("Mapa", "Map"), style = MaterialTheme.typography.labelSmall, color = colores.primario)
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
                    Icon(LoreIcons.Eliminar, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(loreTexto("Eliminar", "Delete"), style = MaterialTheme.typography.labelLarge)
                }

                Spacer(modifier = Modifier.width(8.dp))

                OutlinedButton(
                    onClick = onEditar,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(bordeDestacado, colores.primario),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colores.primario)
                ) {
                    Icon(LoreIcons.Editar, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(loreTexto("Editar", "Edit"), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
internal fun PortadaDocumentoLocal(
    rutaLocal: String,
    tipo: String,
    urlRespaldo: String = "",
    ancho: Dp,
    alto: Dp
) {
    val colores = LocalLoreColors.current
    var bitmapLocal by remember(rutaLocal) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(rutaLocal, tipo) {
        if (rutaLocal.isNotBlank()) {
            bitmapLocal = GrimorioDocumentoHelper.obtenerPortadaDocumento(rutaLocal, tipo)
        }
    }

    val bmp = bitmapLocal
    if (bmp != null) {
        Box(
            modifier = Modifier
                .size(width = ancho, height = alto)
                .clip(RoundedCornerShape(8.dp))
                .background(colores.superficie)
                .border(1.dp, colores.borde, RoundedCornerShape(8.dp))
        ) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else if (urlRespaldo.isNotBlank()) {
        PortadaLibroOpenLibrary(urlPortada = urlRespaldo, ancho = ancho, alto = alto)
    } else {
        Box(
            modifier = Modifier
                .size(width = ancho, height = alto)
                .clip(RoundedCornerShape(8.dp))
                .background(colores.superficie)
                .border(1.dp, colores.borde, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (tipo.equals(GrimorioDocumentoHelper.TIPO_PDF, ignoreCase = true)) LoreIcons.Pdf else LoreIcons.Libro,
                contentDescription = null,
                tint = colores.primario,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
internal fun PortadaLibroOpenLibrary(
    urlPortada: String,
    ancho: Dp,
    alto: Dp
) {
    val colores = LocalLoreColors.current
    var bitmap by remember(urlPortada) {
        mutableStateOf(if (urlPortada.isNotBlank()) CachePortadasOpenLibrary.get(urlPortada) else null)
    }

    LaunchedEffect(urlPortada) {
        if (urlPortada.isBlank() || bitmap != null) return@LaunchedEffect
        val descargado = withContext(Dispatchers.IO) {
            runCatching {
                val conexion = (URL(urlPortada).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 6_000
                    readTimeout = 6_000
                    setRequestProperty("User-Agent", "LoreAndroidApp/1.0 (com.jaanfg.lore)")
                }
                try {
                    if (conexion.responseCode in 200..299) {
                        conexion.inputStream.use { stream -> BitmapFactory.decodeStream(stream) }
                    } else {
                        null
                    }
                } finally {
                    conexion.disconnect()
                }
            }.getOrNull()
        }
        if (descargado != null) {
            CachePortadasOpenLibrary.put(urlPortada, descargado)
            bitmap = descargado
        }
    }

    Box(
        modifier = Modifier
            .size(width = ancho, height = alto)
            .clip(RoundedCornerShape(8.dp))
            .background(colores.superficie)
            .border(1.dp, colores.borde, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center
    ) {
        val img = bitmap
        if (img != null) {
            Image(
                bitmap = img.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = LoreIcons.Libro,
                contentDescription = null,
                tint = colores.primario,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

internal fun abrirUrlExterna(context: Context, url: String) {
    if (url.isBlank()) return
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}

internal fun abrirUbicacionEnMapa(
    context: Context,
    latitud: Double,
    longitud: Double,
    etiqueta: String
) {
    val etiquetaCodificada = Uri.encode(etiqueta.ifBlank { "Lugar Lore" })
    val uriGeo = Uri.parse("geo:$latitud,$longitud?q=$latitud,$longitud($etiquetaCodificada)")
    val abierto = runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, uriGeo))
        true
    }.getOrDefault(false)

    if (!abierto) {
        abrirUrlExterna(context, "https://www.google.com/maps/search/?api=1&query=$latitud,$longitud")
    }
}

private fun formatearDistanciaSantuario(metros: Float, esIngles: Boolean): String {
    val metrosRedondeados = metros.roundToInt().coerceAtLeast(1)
    return when {
        metros <= RADIO_ESTAS_AQUI_METROS -> {
            if (esIngles) "You are here ($metrosRedondeados m)" else "Estás aquí ($metrosRedondeados m)"
        }
        metros < 1000f -> {
            if (esIngles) "$metrosRedondeados m away" else "A $metrosRedondeados m"
        }
        else -> {
            val km = String.format(Locale.US, "%.1f", metros / 1000f)
            if (esIngles) "$km km away" else "A $km km"
        }
    }
}