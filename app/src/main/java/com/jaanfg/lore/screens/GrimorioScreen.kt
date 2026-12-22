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
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jaanfg.lore.audio.EfectoSonidoLore
import com.jaanfg.lore.audio.LocalLoreFeedback
import com.jaanfg.lore.audio.PatronHapticoLore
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
    EN_ESTE_LUGAR("Cerca de mí", "Near here")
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
    onAbrirMapaSantuarios: () -> Unit = {},
    onPracticarConIa: (CronicaGrimorio) -> Unit = {}
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val esIngles = LocalLoreIdioma.current == IdiomaLore.INGLES
    val feedback = LocalLoreFeedback.current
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
            shape = RoundedCornerShape(LoreRadios.Hero),
            containerColor = colores.superficieElevada,
            icon = { Icon(Icons.Rounded.UploadFile, null, tint = colores.grimorio) },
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
                            color = colores.grimorio
                        )
                    }
                    BarraProgresoLore(
                        progreso = (progresoImportacionRapida / 100f).coerceIn(0f, 1f),
                        alto = 9.dp,
                        colorIndicador = colores.grimorio,
                        colorRiel = colores.grimorioSuave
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
            shape = RoundedCornerShape(LoreRadios.Hero),
            containerColor = colores.superficieElevada,
            icon = {
                Icon(
                    imageVector = if (doc.tipo == GrimorioDocumentoHelper.TIPO_PDF) LoreIcons.Pdf else LoreIcons.Libro,
                    contentDescription = null,
                    tint = colores.grimorio,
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
                                "Puedes guardarlo al instante como lectura libre o vincularlo a una crónica de estudio.",
                                "Save it right away as free reading or link it to a study chronicle."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colores.textoSecundario
                        )

                        LoreExpressivePrimaryButton(
                            texto = loreTexto("Lectura libre", "Free reading"),
                            icono = Icons.AutoMirrored.Rounded.MenuBook,
                            colorInicio = colores.grimorio,
                            colorFin = colores.primarioHeroFin,
                            colorContenido = Color.White,
                            colorBordeDestacado = null,
                            altura = 46.dp,
                            onClick = {
                                val listo = doc
                                documentoPendienteDestino = null
                                onGuardarLecturaLibre(listo)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (uiState.cronicas.isNotEmpty()) {
                            LoreExpressiveTonalButton(
                                texto = loreTexto("Vincular a una crónica", "Link to a chronicle"),
                                colorFondo = colores.primarioSuave,
                                colorContenido = colores.primario,
                                colorBorde = colores.primario.copy(alpha = 0.45f),
                                altura = 46.dp,
                                leadingContent = {
                                    Icon(LoreIcons.Grimorio, null, tint = colores.primario, modifier = Modifier.size(18.dp))
                                },
                                onClick = { eligiendoCronicaParaVincular = true },
                                modifier = Modifier.fillMaxWidth()
                            )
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
                                    .clip(RoundedCornerShape(LoreRadios.Campo))
                                    .clickable {
                                        val listo = doc
                                        documentoPendienteDestino = null
                                        eligiendoCronicaParaVincular = false
                                        onVincularDocumentoACronica(cronica.id, listo)
                                    },
                                shape = RoundedCornerShape(LoreRadios.Campo),
                                color = colores.superficieSutil,
                                border = BorderStroke(bordeSutil, colores.borde.copy(alpha = 0.7f))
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
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = loreTexto("Grimorio", "Grimoire"),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = colores.textoPrincipal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (totalCronicas > 0) {
                                    LoreDomainBadge(
                                        texto = "$totalCronicas",
                                        colorFondo = colores.grimorioSuave,
                                        colorContenido = colores.grimorio
                                    )
                                }
                            }
                        },
                        actions = {
                            FilledTonalButton(
                                onClick = {
                                    feedback.vibrar(PatronHapticoLore.LIGERO)
                                    onAbrirMapaSantuarios()
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = colores.grimorioSuave,
                                    contentColor = colores.grimorio
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Map,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = loreTexto("Atlas", "Atlas"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            IconButton(
                                onClick = onReintentarCarga,
                                enabled = !uiState.sincronizandoCronicas && !uiState.cargandoCronicas
                            ) {
                                if (uiState.sincronizandoCronicas) {
                                    CircularProgressIndicator(
                                        color = colores.grimorio,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = LoreIcons.Reintentar,
                                        contentDescription = loreTexto("Actualizar crónicas", "Refresh chronicles"),
                                        tint = colores.grimorio
                                    )
                                }
                            }
                        }
                    )
                    HorizontalDivider(thickness = bordeSutil, color = colores.borde.copy(alpha = 0.7f))
                }
            },
            floatingActionButton = {
                if (mostrarFab) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.LIGERO, 0.55f)
                            onNuevaCronica()
                        },
                        containerColor = colores.grimorio,
                        contentColor = Color.White,
                        shape = CircleShape,
                        modifier = Modifier.border(1.3.dp, colores.acentoOro.copy(alpha = 0.75f), CircleShape),
                        icon = { Icon(LoreIcons.Agregar, contentDescription = null) },
                        text = {
                            Text(
                                text = loreTexto("Nueva Crónica", "New Chronicle"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Barra resumen limpia + botón único para subir PDF/EPUB
                LoreExpressiveCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(shape = CircleShape, color = colores.grimorioSuave) {
                            Icon(
                                imageVector = LoreIcons.Grimorio,
                                contentDescription = null,
                                tint = colores.grimorio,
                                modifier = Modifier.padding(8.dp).size(19.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = textoContador,
                                style = MaterialTheme.typography.titleSmall.conNumerosTabulares(),
                                color = colores.textoPrincipal
                            )
                            Text(
                                text = if (uiState.lugarActualDetectado.isNotBlank()) {
                                    loreTexto(
                                        "Santuario: ${uiState.lugarActualDetectado}",
                                        "Sanctuary: ${uiState.lugarActualDetectado}"
                                    )
                                } else {
                                    loreTexto("PDF/EPUB ilimitados en tu equipo", "Unlimited local PDF & EPUB")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (uiState.lugarActualDetectado.isNotBlank()) colores.grimorio else colores.textoSecundario,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (uiState.actualizandoUbicacionActual) {
                            CircularProgressIndicator(
                                color = colores.grimorio,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            FilledTonalButton(
                                onClick = {
                                    feedback.vibrar(PatronHapticoLore.LIGERO)
                                    lanzadorImportarRapido.launch(
                                        arrayOf(
                                            "application/pdf",
                                            "application/epub+zip",
                                            "application/octet-stream"
                                        )
                                    )
                                },
                                enabled = !importandoRapido && !uiState.guardando,
                                shape = CircleShape,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = colores.acentoOroSuave,
                                    contentColor = colores.textoPrincipal
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Icon(Icons.Rounded.UploadFile, null, tint = colores.acentoOro, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = loreTexto("Subir PDF", "Add PDF"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                if (errorImportacionRapida != null) {
                    AvisoEstadoLore(mensaje = errorImportacionRapida.orEmpty(), esError = true)
                }

                // Filtros rápidos en píldoras Esmeralda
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
                                    feedback.vibrar(PatronHapticoLore.LIGERO)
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
                                shape = CircleShape,
                                leadingIcon = when (filtro) {
                                    FiltroGrimorio.EN_ESTE_LUGAR -> {
                                        { Icon(Icons.Rounded.MyLocation, null, modifier = Modifier.size(15.dp)) }
                                    }
                                    FiltroGrimorio.LECTURAS -> {
                                        { Icon(Icons.AutoMirrored.Rounded.MenuBook, null, modifier = Modifier.size(15.dp)) }
                                    }
                                    else -> null
                                },
                                label = {
                                    Text(
                                        text = loreTexto(filtro.es, filtro.en),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (seleccionado) FontWeight.ExtraBold else FontWeight.SemiBold
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = colores.superficie,
                                    labelColor = colores.textoPrincipal,
                                    iconColor = colores.grimorio,
                                    selectedContainerColor = colores.grimorio,
                                    selectedLabelColor = Color.White,
                                    selectedLeadingIconColor = Color.White
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = seleccionado,
                                    borderColor = colores.borde.copy(alpha = 0.7f),
                                    selectedBorderColor = colores.grimorio,
                                    borderWidth = bordeSutil,
                                    selectedBorderWidth = 1.5.dp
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
                        shape = RoundedCornerShape(LoreRadios.Campo),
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
                    LoreExpressiveCard(
                        modifier = Modifier.fillMaxWidth(),
                        colorFondo = colores.errorSuave,
                        destacada = true,
                        colorBordeDestacado = colores.error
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
                                shape = CircleShape,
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
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(color = colores.grimorio)
                                Text(
                                    text = loreTexto("Cargando tu Grimorio...", "Loading your Grimoire..."),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colores.textoPrincipal
                                )
                            }
                        }
                    }

                    uiState.cronicas.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            LoreExpressiveCard(
                                modifier = Modifier.fillMaxWidth(),
                                radio = LoreRadios.Hero,
                                elevacion = 2.dp
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(26.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(shape = CircleShape, color = colores.grimorioSuave) {
                                        Icon(
                                            imageVector = LoreIcons.Grimorio,
                                            contentDescription = null,
                                            tint = colores.grimorio,
                                            modifier = Modifier.padding(16.dp).size(36.dp)
                                        )
                                    }
                                    Text(
                                        text = loreTexto("Tu biblioteca de estudio", "Your study library"),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = colores.textoPrincipal,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = textoConNegrita(
                                            texto = loreTexto(
                                                "Guarda **PDF / EPUB**, escanea pizarras con **OCR** o crea crónicas para practicar con el **Oráculo IA**.",
                                                "Save **PDF / EPUB** books, scan whiteboards with **OCR**, or write study chronicles to practice with the **AI Oracle**."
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
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        LoreExpressiveTonalButton(
                                            texto = loreTexto("PDF / EPUB", "PDF / EPUB"),
                                            colorFondo = colores.grimorioSuave,
                                            colorContenido = colores.grimorio,
                                            colorBorde = colores.grimorio.copy(alpha = 0.45f),
                                            altura = 48.dp,
                                            leadingContent = {
                                                Icon(Icons.Rounded.UploadFile, null, tint = colores.grimorio, modifier = Modifier.size(18.dp))
                                            },
                                            onClick = {
                                                lanzadorImportarRapido.launch(
                                                    arrayOf("application/pdf", "application/epub+zip", "application/octet-stream")
                                                )
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                        LoreExpressivePrimaryButton(
                                            texto = loreTexto("Crónica", "Chronicle"),
                                            icono = LoreIcons.Agregar,
                                            colorInicio = colores.grimorio,
                                            colorFin = colores.primarioHeroFin,
                                            colorContenido = Color.White,
                                            colorBordeDestacado = null,
                                            altura = 48.dp,
                                            onClick = onNuevaCronica,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    cronicasVisibles.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(horizontal = 24.dp)
                            ) {
                                Surface(shape = CircleShape, color = colores.grimorioSuave) {
                                    Icon(
                                        imageVector = if (filtroActivo == FiltroGrimorio.EN_ESTE_LUGAR) {
                                            LoreIcons.Ubicacion
                                        } else {
                                            LoreIcons.SinResultados
                                        },
                                        contentDescription = null,
                                        tint = colores.grimorio,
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
                                TextButton(onClick = { filtroActivo = FiltroGrimorio.TODAS }) {
                                    Text(loreTexto("Ver todas las crónicas", "Show all chronicles"), style = MaterialTheme.typography.labelLarge, color = colores.grimorio)
                                }
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(bottom = 92.dp),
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
                                    onAbrirMapaSantuario = onAbrirMapaSantuarios,
                                    onPracticarConIa = { onPracticarConIa(cronica) },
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
            shape = RoundedCornerShape(LoreRadios.Hero),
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
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = colores.error, contentColor = Color.White)
                ) {
                    Text(loreTexto("Eliminar", "Delete"), style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { cronicaAEliminar = null }) {
                    Text(loreTexto("Cancelar", "Cancel"), style = MaterialTheme.typography.labelLarge, color = colores.textoSecundario)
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
    onAbrirMapaSantuario: () -> Unit,
    onPracticarConIa: () -> Unit,
    onEditar: () -> Unit,
    onSolicitarEliminar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val context = LocalContext.current
    val feedback = LocalLoreFeedback.current
    val colorToolbarTabs = colores.primarioHero.toArgb()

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
    val santuarioPorDefecto = loreTexto("Santuario de estudio", "Study sanctuary")
    val puedePracticarIa = cronica.notas.isNotBlank() || cronica.tieneDocumentoAdjunto

    LoreExpressiveCard(
        modifier = Modifier.fillMaxWidth(),
        radio = LoreRadios.Tarjeta,
        elevacion = 2.dp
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
                LoreDomainBadge(
                    texto = etiquetaCategoria,
                    icono = if (esLecturaLibre) LoreIcons.Libro else LoreIcons.Asignatura,
                    colorFondo = if (esLecturaLibre) colores.acentoOroSuave else colores.grimorioSuave,
                    colorContenido = if (esLecturaLibre) colores.textoPrincipal else colores.grimorio,
                    modifier = Modifier.weight(1f, fill = false)
                )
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
                fontWeight = FontWeight.ExtraBold,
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

            // Documento local PDF / EPUB con miniatura de portada y progreso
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
                val interaccionDoc = remember { MutableInteractionSource() }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .loreSpringPress(interaccionDoc, escalaPresionado = 0.985f)
                        .clip(RoundedCornerShape(LoreRadios.Campo))
                        .clickable(interactionSource = interaccionDoc, indication = ripple(), onClick = onAbrirLector),
                    shape = RoundedCornerShape(LoreRadios.Campo),
                    color = colores.grimorioSuave.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, colores.grimorio.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(11.dp),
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
                                    shape = CircleShape,
                                    color = colores.grimorio
                                ) {
                                    Text(
                                        text = cronica.documentoTipo.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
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
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colores.grimorio,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.MenuBook, null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(loreTexto("Leer", "Read"), style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        if (cronica.progresoLecturaTotal > 0) {
                            BarraProgresoLore(
                                progreso = cronica.porcentajeLectura,
                                alto = 5.dp,
                                colorIndicador = colores.grimorio,
                                colorRiel = colores.superficie
                            )
                        }
                    }
                }
            }

            // Libro desde Open Library -> se abre in-app con Chrome Custom Tabs
            if (cronica.libroTitulo.isNotBlank()) {
                val urlDestino = if (cronica.tieneLecturaOnline) {
                    cronica.urlLecturaOnline
                } else {
                    cronica.urlOpenLibrary
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(LoreRadios.Campo))
                        .clickable(enabled = urlDestino.isNotBlank()) {
                            abrirUrlExterna(context, urlDestino, colorToolbarTabs)
                        },
                    shape = RoundedCornerShape(LoreRadios.Campo),
                    color = colores.acentoOroSuave,
                    border = BorderStroke(1.dp, colores.acentoOro.copy(alpha = 0.8f))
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
                                    onClick = { abrirUrlExterna(context, urlDestino, colorToolbarTabs) },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colores.primarioHero,
                                        contentColor = colores.sobrePrimarioHero
                                    ),
                                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp)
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

            // Santuario GPS -> conectado directo al Atlas Vivo interno de Lore
            if (cronica.latitud != null && cronica.longitud != null) {
                val nombreLugar = cronica.nombreSantuario.ifBlank { santuarioPorDefecto }
                val estaAqui = distanciaMetros != null && distanciaMetros <= RADIO_ESTAS_AQUI_METROS

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(LoreRadios.Campo))
                        .clickable {
                            feedback.vibrar(PatronHapticoLore.LIGERO)
                            onAbrirMapaSantuario()
                        },
                    shape = RoundedCornerShape(LoreRadios.Campo),
                    color = if (estaAqui) colores.grimorioSuave else colores.superficieSutil,
                    border = BorderStroke(1.dp, if (estaAqui) colores.grimorio else colores.borde.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(LoreIcons.Ubicacion, null, tint = colores.grimorio, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = nombreLugar,
                                style = MaterialTheme.typography.labelLarge,
                                color = colores.textoPrincipal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (distanciaMetros != null) {
                                    formatearDistanciaSantuario(distanciaMetros, esIngles)
                                } else {
                                    loreTexto("Ver santuario en Atlas Vivo", "View sanctuary on Live Atlas")
                                },
                                style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                fontWeight = if (estaAqui) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (estaAqui) colores.grimorio else colores.textoSecundario
                            )
                        }

                        FilledTonalButton(
                            onClick = {
                                feedback.vibrar(PatronHapticoLore.LIGERO)
                                onAbrirMapaSantuario()
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = colores.grimorioSuave,
                                contentColor = colores.grimorio
                            ),
                            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 5.dp)
                        ) {
                            Icon(Icons.Rounded.Map, null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(loreTexto("Atlas", "Atlas"), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            HorizontalDivider(color = colores.borde.copy(alpha = 0.6f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (puedePracticarIa) {
                    FilledTonalButton(
                        onClick = {
                            feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.LIGERO, 0.6f)
                            onPracticarConIa()
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = colores.oraculoSuave,
                            contentColor = colores.oraculoInicio
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(LoreIcons.MagiaIa, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = loreTexto("Practicar IA", "AI Practice"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(4.dp))
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(onClick = onSolicitarEliminar) {
                        Icon(
                            imageVector = LoreIcons.Eliminar,
                            contentDescription = loreTexto("Eliminar", "Delete"),
                            tint = colores.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    OutlinedButton(
                        onClick = onEditar,
                        shape = CircleShape,
                        border = BorderStroke(1.2.dp, colores.grimorio),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colores.grimorio),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(LoreIcons.Editar, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(loreTexto("Editar", "Edit"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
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
                .clip(RoundedCornerShape(10.dp))
                .background(colores.superficie)
                .border(1.dp, colores.borde, RoundedCornerShape(10.dp))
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
                .clip(RoundedCornerShape(10.dp))
                .background(colores.superficie)
                .border(1.dp, colores.borde, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (tipo.equals(GrimorioDocumentoHelper.TIPO_PDF, ignoreCase = true)) LoreIcons.Pdf else LoreIcons.Libro,
                contentDescription = null,
                tint = colores.grimorio,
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
            .clip(RoundedCornerShape(10.dp))
            .background(colores.superficie)
            .border(1.dp, colores.borde, RoundedCornerShape(10.dp)),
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

/**
 * Abre enlaces externos (como Open Library / Internet Archive) en Chrome Custom Tabs
 * sin expulsar al estudiante de Lore, con fallback automático al navegador del sistema.
 */
internal fun abrirUrlExterna(
    context: Context,
    url: String,
    colorToolbarArgb: Int? = null
) {
    if (url.isBlank()) return
    val uri = Uri.parse(url)
    val abiertoEnCustomTab = runCatching {
        val builder = CustomTabsIntent.Builder().setShowTitle(true)
        if (colorToolbarArgb != null) {
            val params = CustomTabColorSchemeParams.Builder()
                .setToolbarColor(colorToolbarArgb)
                .build()
            builder.setDefaultColorSchemeParams(params)
        }
        builder.build().launchUrl(context, uri)
        true
    }.getOrDefault(false)

    if (!abiertoEnCustomTab) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        }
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