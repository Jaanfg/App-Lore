package com.jaanfg.lore.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jaanfg.lore.audio.LocalLoreFeedback
import com.jaanfg.lore.audio.PatronHapticoLore
import com.jaanfg.lore.model.CronicaGrimorio
import com.jaanfg.lore.model.IdiomaLore
import com.jaanfg.lore.ui.theme.*
import com.jaanfg.lore.util.GrimorioDocumentoHelper
import com.jaanfg.lore.util.LibroEpubCargado
import com.jaanfg.lore.util.SesionPdfGrimorio
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

private sealed class HojaEpub {
    data class Portada(
        val titulo: String,
        val autor: String,
        val bitmap: Bitmap
    ) : HojaEpub()

    data class Texto(
        val indiceCapitulo: Int,
        val tituloCapitulo: String,
        val esInicioCapitulo: Boolean,
        val texto: String
    ) : HojaEpub()
}

private data class ResultadoPaginacionEpub(
    val hojas: List<HojaEpub>,
    val primeraHojaPorCapitulo: Map<Int, Int>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LectorGrimorioScreen(
    cronica: CronicaGrimorio?,
    onActualizarProgreso: (cronicaId: String, actual: Int, total: Int) -> Unit,
    onVolver: () -> Unit
) {
    val colores = LocalLoreColors.current
    val view = LocalView.current

    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = false
        }
    }

    if (cronica == null || !cronica.tieneDocumentoAdjunto) {
        FondoPergaminoLore {
            Scaffold(
                containerColor = Color.Transparent,
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = colores.superficie,
                            titleContentColor = colores.textoPrincipal
                        ),
                        navigationIcon = {
                            IconButton(onClick = onVolver) {
                                Icon(LoreIcons.Volver, loreTexto("Volver", "Back"), tint = colores.grimorio)
                            }
                        },
                        title = {
                            Text(
                                text = loreTexto("Lector del Grimorio", "Grimoire Reader"),
                                style = MaterialTheme.typography.titleLarge,
                                color = colores.textoPrincipal
                            )
                        }
                    )
                }
            ) { paddingValues ->
                EstadoMensajeLector(
                    titulo = loreTexto("Sin documento adjunto", "No attached document"),
                    detalle = loreTexto(
                        "Edita esta crónica o sube un archivo PDF/EPUB desde el Grimorio para leerlo aquí.",
                        "Edit this chronicle or upload a PDF/EPUB from the Grimoire to read it here."
                    ),
                    onVolver = onVolver,
                    modifier = Modifier.fillMaxSize().padding(paddingValues)
                )
            }
        }
        return
    }

    val archivoDisponible = remember(cronica.documentoRutaLocal) {
        GrimorioDocumentoHelper.existeArchivoLocal(cronica.documentoRutaLocal)
    }

    if (!archivoDisponible) {
        FondoPergaminoLore {
            Scaffold(
                containerColor = Color.Transparent,
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = colores.superficie,
                            titleContentColor = colores.textoPrincipal
                        ),
                        navigationIcon = {
                            IconButton(onClick = onVolver) {
                                Icon(LoreIcons.Volver, loreTexto("Volver", "Back"), tint = colores.grimorio)
                            }
                        },
                        title = {
                            Text(
                                text = cronica.documentoNombre.ifBlank { cronica.titulo },
                                style = MaterialTheme.typography.titleMedium,
                                color = colores.textoPrincipal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            ) { paddingValues ->
                EstadoMensajeLector(
                    titulo = loreTexto("Archivo no encontrado en este dispositivo", "File not found on this device"),
                    detalle = loreTexto(
                        "Los archivos PDF y EPUB se guardan en el celular donde los adjuntaste. Si cambiaste de dispositivo, vuelve a adjuntar \"${cronica.documentoNombre}\".",
                        "PDF and EPUB files are stored on the device where you attached them. Please re-attach \"${cronica.documentoNombre}\"."
                    ),
                    onVolver = onVolver,
                    modifier = Modifier.fillMaxSize().padding(paddingValues)
                )
            }
        }
        return
    }

    when (cronica.documentoTipo.uppercase()) {
        GrimorioDocumentoHelper.TIPO_PDF -> {
            LectorPdfContenido(
                cronica = cronica,
                onActualizarProgreso = onActualizarProgreso,
                onVolver = onVolver
            )
        }

        GrimorioDocumentoHelper.TIPO_EPUB -> {
            LectorEpubContenido(
                cronica = cronica,
                onActualizarProgreso = onActualizarProgreso,
                onVolver = onVolver
            )
        }

        else -> {
            FondoPergaminoLore {
                EstadoMensajeLector(
                    titulo = loreTexto("Formato no compatible", "Unsupported format"),
                    detalle = loreTexto("Solo se pueden abrir archivos PDF o EPUB.", "Only PDF or EPUB files can be opened."),
                    onVolver = onVolver,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LectorPdfContenido(
    cronica: CronicaGrimorio,
    onActualizarProgreso: (cronicaId: String, actual: Int, total: Int) -> Unit,
    onVolver: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val esIngles = LocalLoreIdioma.current == IdiomaLore.INGLES
    val feedback = LocalLoreFeedback.current
    val onActualizarProgresoActual by rememberUpdatedState(onActualizarProgreso)

    var sesionPdf by remember { mutableStateOf<SesionPdfGrimorio?>(null) }
    var cargandoDocumento by remember { mutableStateOf(true) }
    var porcentajeCarga by remember { mutableIntStateOf(0) }
    var errorCarga by remember { mutableStateOf<String?>(null) }

    var paginaActual by remember(cronica.id) { mutableIntStateOf(cronica.progresoLecturaActual.coerceAtLeast(0)) }
    var paginaSlider by remember(cronica.id) { mutableFloatStateOf(cronica.progresoLecturaActual.coerceAtLeast(0).toFloat()) }
    var arrastrandoSlider by remember { mutableStateOf(false) }

    var bitmapPagina by remember { mutableStateOf<Bitmap?>(null) }
    var renderizandoPagina by remember { mutableStateOf(false) }

    var escalaZoom by remember { mutableFloatStateOf(1f) }
    var desplazamiento by remember { mutableStateOf(Offset.Zero) }
    var mostrarIrAPagina by remember { mutableStateOf(false) }

    LaunchedEffect(cronica.documentoRutaLocal) {
        cargandoDocumento = true
        porcentajeCarga = 0
        errorCarga = null
        val resultado = GrimorioDocumentoHelper.abrirSesionPdf(cronica.documentoRutaLocal) { p ->
            porcentajeCarga = p
        }
        resultado.fold(
            onSuccess = { sesion ->
                sesionPdf = sesion
                val limite = (sesion.totalPaginas - 1).coerceAtLeast(0)
                val paginaValida = paginaActual.coerceIn(0, limite)
                paginaActual = paginaValida
                paginaSlider = paginaValida.toFloat()
                cargandoDocumento = false
            },
            onFailure = { err ->
                errorCarga = err.message ?: if (esIngles) "Could not open PDF." else "No se pudo abrir el PDF."
                cargandoDocumento = false
            }
        )
    }

    DisposableEffect(sesionPdf) {
        val sesionActiva = sesionPdf
        onDispose {
            bitmapPagina = null
            sesionActiva?.close()
        }
    }

    LaunchedEffect(paginaActual) {
        if (!arrastrandoSlider) {
            paginaSlider = paginaActual.toFloat()
        }
    }

    LaunchedEffect(sesionPdf, paginaActual) {
        val sesion = sesionPdf ?: return@LaunchedEffect
        renderizandoPagina = true
        escalaZoom = 1f
        desplazamiento = Offset.Zero
        bitmapPagina = sesion.renderizarPagina(paginaActual)
        renderizandoPagina = false
        onActualizarProgresoActual(cronica.id, paginaActual, sesion.totalPaginas)
    }

    val totalPaginas = sesionPdf?.totalPaginas ?: cronica.progresoLecturaTotal
    val paginaMostradaHumana = (if (arrastrandoSlider) paginaSlider.roundToInt() else paginaActual) + 1

    if (mostrarIrAPagina && totalPaginas > 0) {
        DialogoIrAPagina(
            paginaActualHumana = paginaActual + 1,
            totalPaginas = totalPaginas,
            onConfirmar = { paginaElegida ->
                paginaActual = (paginaElegida - 1).coerceIn(0, totalPaginas - 1)
                mostrarIrAPagina = false
            },
            onCerrar = { mostrarIrAPagina = false }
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
                                Icon(LoreIcons.Volver, loreTexto("Volver", "Back"), tint = colores.grimorio)
                            }
                        },
                        title = {
                            Column {
                                Text(
                                    text = cronica.documentoNombre.ifBlank { cronica.titulo },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colores.textoPrincipal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (totalPaginas > 0) {
                                    Text(
                                        text = loreTexto(
                                            "PDF · Hoja $paginaMostradaHumana de $totalPaginas",
                                            "PDF · Page $paginaMostradaHumana of $totalPaginas"
                                        ),
                                        style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                        color = colores.textoSecundario
                                    )
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = {
                                    escalaZoom = (escalaZoom - 0.25f).coerceIn(1f, 3.5f)
                                    if (escalaZoom <= 1f) desplazamiento = Offset.Zero
                                },
                                enabled = escalaZoom > 1f
                            ) {
                                Icon(Icons.Rounded.Remove, loreTexto("Alejar", "Zoom out"), tint = colores.grimorio)
                            }
                            Surface(
                                onClick = {
                                    escalaZoom = 1f
                                    desplazamiento = Offset.Zero
                                },
                                shape = CircleShape,
                                color = colores.grimorioSuave
                            ) {
                                Text(
                                    text = "${(escalaZoom * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colores.grimorio,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                            IconButton(
                                onClick = { escalaZoom = (escalaZoom + 0.25f).coerceIn(1f, 3.5f) },
                                enabled = escalaZoom < 3.5f
                            ) {
                                Icon(LoreIcons.Agregar, loreTexto("Acercar", "Zoom in"), tint = colores.grimorio)
                            }
                        }
                    )
                    HorizontalDivider(thickness = bordeSutil, color = colores.borde.copy(alpha = 0.7f))
                }
            },
            bottomBar = {
                if (!cargandoDocumento && errorCarga == null && totalPaginas > 0) {
                    Surface(color = colores.superficie, shadowElevation = 6.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                        ) {
                            HorizontalDivider(thickness = bordeSutil, color = colores.borde.copy(alpha = 0.7f))

                            if (totalPaginas > 1) {
                                Slider(
                                    value = paginaSlider.coerceIn(0f, (totalPaginas - 1).toFloat()),
                                    onValueChange = {
                                        arrastrandoSlider = true
                                        paginaSlider = it
                                    },
                                    onValueChangeFinished = {
                                        arrastrandoSlider = false
                                        paginaActual = paginaSlider.roundToInt().coerceIn(0, totalPaginas - 1)
                                    },
                                    valueRange = 0f..(totalPaginas - 1).toFloat(),
                                    colors = SliderDefaults.colors(
                                        thumbColor = colores.grimorio,
                                        activeTrackColor = colores.grimorio,
                                        inactiveTrackColor = colores.grimorioSuave
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (paginaActual > 0) {
                                            feedback.vibrar(PatronHapticoLore.LIGERO)
                                            paginaActual--
                                        }
                                    },
                                    enabled = paginaActual > 0,
                                    shape = CircleShape,
                                    border = BorderStroke(bordeSutil, colores.borde.copy(alpha = 0.75f)),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Icon(LoreIcons.FlechaIzquierda, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(loreTexto("Anterior", "Prev"), style = MaterialTheme.typography.labelMedium)
                                }

                                Surface(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { mostrarIrAPagina = true },
                                    shape = CircleShape,
                                    color = colores.grimorioSuave,
                                    border = BorderStroke(1.dp, colores.grimorio.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = "$paginaMostradaHumana / $totalPaginas",
                                        style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colores.grimorio,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        if (paginaActual < totalPaginas - 1) {
                                            feedback.vibrar(PatronHapticoLore.LIGERO)
                                            paginaActual++
                                        }
                                    },
                                    enabled = paginaActual < totalPaginas - 1,
                                    shape = CircleShape,
                                    border = BorderStroke(bordeSutil, colores.borde.copy(alpha = 0.75f)),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text(loreTexto("Siguiente", "Next"), style = MaterialTheme.typography.labelMedium)
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Icon(LoreIcons.FlechaDerecha, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(colores.fondo)
                    .clipToBounds(),
                contentAlignment = Alignment.Center
            ) {
                when {
                    cargandoDocumento -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(color = colores.grimorio)
                            Text(
                                text = loreTexto("Preparando lectura... $porcentajeCarga%", "Preparing reading... $porcentajeCarga%"),
                                style = MaterialTheme.typography.bodyMedium.conNumerosTabulares(),
                                color = colores.textoPrincipal
                            )
                        }
                    }

                    errorCarga != null -> {
                        EstadoMensajeLector(
                            titulo = loreTexto("No se pudo abrir el PDF", "Could not open PDF"),
                            detalle = errorCarga.orEmpty(),
                            onVolver = onVolver,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    else -> {
                        val bmp = bitmapPagina
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp)
                                .pointerInput(paginaActual) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        val nuevaEscala = (escalaZoom * zoom).coerceIn(1f, 3.5f)
                                        escalaZoom = nuevaEscala
                                        desplazamiento = if (nuevaEscala > 1f) {
                                            Offset(
                                                x = (desplazamiento.x + pan.x).coerceIn(-600f * nuevaEscala, 600f * nuevaEscala),
                                                y = (desplazamiento.y + pan.y).coerceIn(-800f * nuevaEscala, 800f * nuevaEscala)
                                            )
                                        } else {
                                            Offset.Zero
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (bmp != null) {
                                Surface(
                                    shape = RoundedCornerShape(LoreRadios.Campo),
                                    shadowElevation = 4.dp,
                                    color = Color.White,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer(
                                            scaleX = escalaZoom,
                                            scaleY = escalaZoom,
                                            translationX = desplazamiento.x,
                                            translationY = desplazamiento.y
                                        )
                                ) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = loreTexto("Hoja ${paginaActual + 1}", "Page ${paginaActual + 1}"),
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }

                            if (renderizandoPagina) {
                                CircularProgressIndicator(color = colores.grimorio)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun LectorEpubContenido(
    cronica: CronicaGrimorio,
    onActualizarProgreso: (cronicaId: String, actual: Int, total: Int) -> Unit,
    onVolver: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val esIngles = LocalLoreIdioma.current == IdiomaLore.INGLES
    val feedback = LocalLoreFeedback.current
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val onActualizarProgresoActual by rememberUpdatedState(onActualizarProgreso)
    val scope = rememberCoroutineScope()

    var libroCargado by remember { mutableStateOf<LibroEpubCargado?>(null) }
    var cargandoLibro by remember { mutableStateOf(true) }
    var porcentajeCarga by remember { mutableIntStateOf(0) }
    var errorCarga by remember { mutableStateOf<String?>(null) }

    var multiplicadorFuente by remember { mutableFloatStateOf(1f) }
    var mostrarIndice by remember { mutableStateOf(false) }
    var mostrarIrAHoja by remember { mutableStateOf(false) }

    var paginacion by remember { mutableStateOf<ResultadoPaginacionEpub?>(null) }
    var paginando by remember { mutableStateOf(false) }
    var posicionInicialAplicada by remember(cronica.id) { mutableStateOf(false) }
    var fraccionProgresoAlCambiarFuente by remember { mutableFloatStateOf(-1f) }

    LaunchedEffect(cronica.documentoRutaLocal) {
        cargandoLibro = true
        porcentajeCarga = 0
        errorCarga = null
        val resultado = GrimorioDocumentoHelper.leerEpub(File(cronica.documentoRutaLocal)) { p ->
            porcentajeCarga = (p * 0.80f).roundToInt().coerceIn(0, 80)
        }
        resultado.fold(
            onSuccess = { epub ->
                libroCargado = epub
                porcentajeCarga = 82
                cargandoLibro = false
            },
            onFailure = { err ->
                errorCarga = err.message ?: if (esIngles) "Could not open EPUB." else "No se pudo abrir el EPUB."
                cargandoLibro = false
            }
        )
    }

    val hojas = paginacion?.hojas.orEmpty()
    val totalHojas = hojas.size
    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { totalHojas.coerceAtLeast(1) }
    )

    LaunchedEffect(hojas.size) {
        if (hojas.isEmpty()) return@LaunchedEffect
        val destino = when {
            fraccionProgresoAlCambiarFuente >= 0f -> {
                val objetivo = (fraccionProgresoAlCambiarFuente * (hojas.size - 1)).roundToInt()
                fraccionProgresoAlCambiarFuente = -1f
                objetivo.coerceIn(0, hojas.lastIndex)
            }
            !posicionInicialAplicada -> {
                posicionInicialAplicada = true
                cronica.progresoLecturaActual.coerceIn(0, hojas.lastIndex)
            }
            else -> pagerState.currentPage.coerceIn(0, hojas.lastIndex)
        }
        if (pagerState.currentPage != destino) {
            pagerState.scrollToPage(destino)
        }
    }

    LaunchedEffect(pagerState.currentPage, totalHojas) {
        if (totalHojas > 0 && posicionInicialAplicada) {
            onActualizarProgresoActual(cronica.id, pagerState.currentPage, totalHojas)
        }
    }

    val hojaActualIndice = pagerState.currentPage.coerceIn(0, (totalHojas - 1).coerceAtLeast(0))
    val progresoHojas = if (totalHojas > 0) {
        ((hojaActualIndice + 1).toFloat() / totalHojas.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val tamanoBaseSp = 16.5f * multiplicadorFuente
    val interlineadoBaseSp = tamanoBaseSp * 1.50f

    if (mostrarIrAHoja && totalHojas > 0) {
        DialogoIrAPagina(
            paginaActualHumana = hojaActualIndice + 1,
            totalPaginas = totalHojas,
            onConfirmar = { hojaElegida ->
                mostrarIrAHoja = false
                scope.launch {
                    pagerState.animateScrollToPage((hojaElegida - 1).coerceIn(0, totalHojas - 1))
                }
            },
            onCerrar = { mostrarIrAHoja = false }
        )
    }

    if (mostrarIndice && libroCargado != null && paginacion != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val mapaCapAHoja = paginacion!!.primeraHojaPorCapitulo
        val hojaActual = hojas.getOrNull(hojaActualIndice)
        val capActivo = (hojaActual as? HojaEpub.Texto)?.indiceCapitulo ?: -1

        ModalBottomSheet(
            onDismissRequest = { mostrarIndice = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = LoreRadios.Hero, topEnd = LoreRadios.Hero),
            containerColor = colores.superficieElevada,
            contentColor = colores.textoPrincipal
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = loreTexto(
                        "Índice (${libroCargado!!.capitulos.size} capítulos · $totalHojas hojas)",
                        "Contents (${libroCargado!!.capitulos.size} chapters · $totalHojas pages)"
                    ),
                    style = MaterialTheme.typography.titleMedium.conNumerosTabulares(),
                    fontWeight = FontWeight.ExtraBold,
                    color = colores.textoPrincipal
                )
                HorizontalDivider(color = colores.borde.copy(alpha = 0.65f))
                LazyColumn(
                    modifier = Modifier.heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    if (libroCargado!!.portadaBitmap != null) {
                        item(key = "portada_indice") {
                            val enPortada = hojaActualIndice == 0
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(LoreRadios.Campo))
                                    .clickable {
                                        mostrarIndice = false
                                        scope.launch { pagerState.animateScrollToPage(0) }
                                    },
                                shape = RoundedCornerShape(LoreRadios.Campo),
                                color = if (enPortada) colores.acentoOroSuave else colores.superficieSutil,
                                border = BorderStroke(
                                    width = if (enPortada) bordeDestacado else bordeSutil,
                                    color = if (enPortada) colores.acentoOro else colores.borde.copy(alpha = 0.7f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = loreTexto("Portada", "Cover"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colores.textoPrincipal
                                    )
                                    Text(
                                        text = loreTexto("Hoja 1", "Page 1"),
                                        style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                        color = colores.grimorio
                                    )
                                }
                            }
                        }
                    }

                    items(libroCargado!!.capitulos, key = { it.indice }) { cap ->
                        val hojaInicioCap = mapaCapAHoja[cap.indice] ?: 0
                        val activo = cap.indice == capActivo
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(LoreRadios.Campo))
                                .clickable {
                                    mostrarIndice = false
                                    scope.launch {
                                        pagerState.animateScrollToPage(hojaInicioCap.coerceIn(0, (totalHojas - 1).coerceAtLeast(0)))
                                    }
                                },
                            shape = RoundedCornerShape(LoreRadios.Campo),
                            color = if (activo) colores.grimorioSuave else colores.superficieSutil,
                            border = BorderStroke(
                                width = if (activo) bordeDestacado else bordeSutil,
                                color = if (activo) colores.grimorio else colores.borde.copy(alpha = 0.7f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 13.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "${cap.indice + 1}.",
                                    style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                                    color = colores.grimorio
                                )
                                Text(
                                    text = cap.titulo,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (activo) FontWeight.Bold else FontWeight.Normal,
                                    color = colores.textoPrincipal,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = loreTexto("Hoja ${hojaInicioCap + 1}", "P. ${hojaInicioCap + 1}"),
                                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                    color = colores.textoSecundario
                                )
                            }
                        }
                    }
                }
            }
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
                                Icon(LoreIcons.Volver, loreTexto("Volver", "Back"), tint = colores.grimorio)
                            }
                        },
                        title = {
                            Column {
                                Text(
                                    text = libroCargado?.tituloLibro?.ifBlank { cronica.documentoNombre }
                                        ?: cronica.documentoNombre.ifBlank { cronica.titulo },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colores.textoPrincipal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (totalHojas > 0) {
                                    Text(
                                        text = loreTexto(
                                            "EPUB · Hoja ${hojaActualIndice + 1} de $totalHojas",
                                            "EPUB · Page ${hojaActualIndice + 1} of $totalHojas"
                                        ),
                                        style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                        color = colores.textoSecundario
                                    )
                                }
                            }
                        },
                        actions = {
                            TextButton(
                                onClick = {
                                    if (totalHojas > 1) {
                                        fraccionProgresoAlCambiarFuente = hojaActualIndice.toFloat() / (totalHojas - 1).toFloat()
                                    }
                                    multiplicadorFuente = (multiplicadorFuente - 0.1f).coerceIn(0.85f, 1.45f)
                                },
                                enabled = multiplicadorFuente > 0.85f && !cargandoLibro && !paginando,
                                contentPadding = PaddingValues(horizontal = 6.dp)
                            ) {
                                Text("A-", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = colores.grimorio)
                            }
                            TextButton(
                                onClick = {
                                    if (totalHojas > 1) {
                                        fraccionProgresoAlCambiarFuente = hojaActualIndice.toFloat() / (totalHojas - 1).toFloat()
                                    }
                                    multiplicadorFuente = (multiplicadorFuente + 0.1f).coerceIn(0.85f, 1.45f)
                                },
                                enabled = multiplicadorFuente < 1.45f && !cargandoLibro && !paginando,
                                contentPadding = PaddingValues(horizontal = 6.dp)
                            ) {
                                Text("A+", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = colores.grimorio)
                            }
                            if (libroCargado != null && paginacion != null) {
                                IconButton(onClick = { mostrarIndice = true }) {
                                    Icon(Icons.AutoMirrored.Rounded.List, loreTexto("Índice", "Contents"), tint = colores.grimorio)
                                }
                            }
                        }
                    )
                    HorizontalDivider(thickness = bordeSutil, color = colores.borde.copy(alpha = 0.7f))
                }
            },
            bottomBar = {
                if (!cargandoLibro && !paginando && errorCarga == null && totalHojas > 0) {
                    Surface(color = colores.superficie, shadowElevation = 6.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                        ) {
                            BarraProgresoLore(
                                progreso = progresoHojas,
                                alto = 4.dp,
                                colorIndicador = colores.acentoOro,
                                colorRiel = colores.borde.copy(alpha = 0.45f),
                                degradadoIndicador = Brush.horizontalGradient(listOf(colores.grimorio, colores.acentoOro))
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (hojaActualIndice > 0) {
                                            feedback.vibrar(PatronHapticoLore.LIGERO)
                                            scope.launch { pagerState.animateScrollToPage(hojaActualIndice - 1) }
                                        }
                                    },
                                    enabled = hojaActualIndice > 0,
                                    shape = CircleShape,
                                    border = BorderStroke(bordeSutil, colores.borde.copy(alpha = 0.75f)),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Icon(LoreIcons.FlechaIzquierda, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(loreTexto("Anterior", "Prev"), style = MaterialTheme.typography.labelMedium)
                                }

                                Surface(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { mostrarIrAHoja = true },
                                    shape = CircleShape,
                                    color = colores.grimorioSuave,
                                    border = BorderStroke(1.dp, colores.grimorio.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = loreTexto(
                                            "Hoja ${hojaActualIndice + 1} / $totalHojas",
                                            "Page ${hojaActualIndice + 1} / $totalHojas"
                                        ),
                                        style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colores.grimorio,
                                        modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp)
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        if (hojaActualIndice < totalHojas - 1) {
                                            feedback.vibrar(PatronHapticoLore.LIGERO)
                                            scope.launch { pagerState.animateScrollToPage(hojaActualIndice + 1) }
                                        }
                                    },
                                    enabled = hojaActualIndice < totalHojas - 1,
                                    shape = CircleShape,
                                    border = BorderStroke(bordeSutil, colores.borde.copy(alpha = 0.75f)),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text(loreTexto("Siguiente", "Next"), style = MaterialTheme.typography.labelMedium)
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Icon(LoreIcons.FlechaDerecha, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        ) { paddingValues ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                val anchoDisponibleDp = (maxWidth.value - 64f).coerceAtLeast(180f)
                val altoDisponibleDp = (maxHeight.value - 128f).coerceAtLeast(220f)

                LaunchedEffect(libroCargado, anchoDisponibleDp.roundToInt(), altoDisponibleDp.roundToInt(), multiplicadorFuente, fontScale) {
                    val epub = libroCargado ?: return@LaunchedEffect
                    paginando = true
                    paginacion = paginarLibroEnHojas(
                        libro = epub,
                        anchoTextoDp = anchoDisponibleDp,
                        altoTextoDp = altoDisponibleDp,
                        tamanoFuenteSp = tamanoBaseSp * fontScale,
                        interlineadoSp = interlineadoBaseSp * fontScale,
                        onProgreso = { p ->
                            porcentajeCarga = 82 + ((p / 100f) * 18f).roundToInt()
                        }
                    )
                    porcentajeCarga = 100
                    paginando = false
                }

                when {
                    cargandoLibro || paginando -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(color = colores.grimorio)
                                Text(
                                    text = loreTexto(
                                        "Preparando lectura... $porcentajeCarga%",
                                        "Preparing reading... $porcentajeCarga%"
                                    ),
                                    style = MaterialTheme.typography.bodyMedium.conNumerosTabulares(),
                                    color = colores.textoPrincipal
                                )
                            }
                        }
                    }

                    errorCarga != null -> {
                        EstadoMensajeLector(
                            titulo = loreTexto("No se pudo abrir el EPUB", "Could not open EPUB"),
                            detalle = errorCarga.orEmpty(),
                            onVolver = onVolver,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    hojas.isNotEmpty() -> {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            pageSpacing = 12.dp
                        ) { indiceHoja ->
                            val hoja = hojas[indiceHoja]
                            LoreExpressiveCard(
                                modifier = Modifier.fillMaxSize(),
                                radio = LoreRadios.Tarjeta,
                                elevacion = 3.dp
                            ) {
                                when (hoja) {
                                    is HojaEpub.Portada -> {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(20.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(LoreRadios.Campo),
                                                shadowElevation = 8.dp,
                                                border = BorderStroke(1.5.dp, colores.acentoOro),
                                                modifier = Modifier
                                                    .weight(1f, fill = false)
                                                    .fillMaxWidth(0.76f)
                                                    .heightIn(max = 380.dp)
                                            ) {
                                                Image(
                                                    bitmap = hoja.bitmap.asImageBitmap(),
                                                    contentDescription = hoja.titulo,
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(16.dp))
                                            Text(
                                                text = hoja.titulo,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = colores.textoPrincipal,
                                                textAlign = TextAlign.Center,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (hoja.autor.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = hoja.autor,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = colores.textoSecundario,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(14.dp))
                                            Surface(shape = CircleShape, color = colores.grimorioSuave) {
                                                Text(
                                                    text = loreTexto("Desliza hacia la izquierda para leer →", "Swipe left to start reading →"),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = colores.grimorio,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }

                                    is HojaEpub.Texto -> {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 18.dp, vertical = 16.dp),
                                            verticalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                if (hoja.esInicioCapitulo) {
                                                    Surface(
                                                        shape = RoundedCornerShape(LoreRadios.Campo),
                                                        color = colores.grimorioSuave,
                                                        border = BorderStroke(1.dp, colores.grimorio.copy(alpha = 0.45f)),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Text(
                                                            text = hoja.tituloCapitulo,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = colores.grimorio,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                                        )
                                                    }
                                                } else {
                                                    Text(
                                                        text = hoja.tituloCapitulo,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colores.textoSecundario,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }

                                                SelectionContainer {
                                                    Text(
                                                        text = hoja.texto,
                                                        fontSize = tamanoBaseSp.sp,
                                                        lineHeight = interlineadoBaseSp.sp,
                                                        color = colores.textoPrincipal,
                                                        overflow = TextOverflow.Clip
                                                    )
                                                }
                                            }

                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "${((indiceHoja + 1).toFloat() / totalHojas.toFloat() * 100f).roundToInt()}%",
                                                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                                    color = colores.textoSecundario
                                                )
                                                Text(
                                                    text = "${indiceHoja + 1} / $totalHojas",
                                                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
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
            }
        }
    }
}

private suspend fun paginarLibroEnHojas(
    libro: LibroEpubCargado,
    anchoTextoDp: Float,
    altoTextoDp: Float,
    tamanoFuenteSp: Float,
    interlineadoSp: Float,
    onProgreso: (Int) -> Unit
): ResultadoPaginacionEpub = withContext(Dispatchers.Default) {
    val hojas = mutableListOf<HojaEpub>()
    val primeraHojaPorCapitulo = mutableMapOf<Int, Int>()

    libro.portadaBitmap?.let { portada ->
        hojas.add(
            HojaEpub.Portada(
                titulo = libro.tituloLibro,
                autor = libro.autorLibro,
                bitmap = portada
            )
        )
    }

    val charsPorLinea = (anchoTextoDp / (tamanoFuenteSp * 0.57f)).toInt().coerceIn(22, 66)
    val lineasPorHojaBase = ((altoTextoDp / interlineadoSp).toInt() - 1).coerceIn(8, 36)
    val totalCapitulos = libro.capitulos.size.coerceAtLeast(1)

    libro.capitulos.forEachIndexed { idxCap, capitulo ->
        primeraHojaPorCapitulo[capitulo.indice] = hojas.size
        val lineasCapitulo = envolverTextoEnLineas(capitulo.contenido, charsPorLinea)
        if (lineasCapitulo.isEmpty()) return@forEachIndexed

        var cursor = 0
        var primeraDelCapitulo = true
        while (cursor < lineasCapitulo.size) {
            val capacidad = if (primeraDelCapitulo) {
                (lineasPorHojaBase - 2).coerceAtLeast(6)
            } else {
                lineasPorHojaBase
            }
            val fin = (cursor + capacidad).coerceAtMost(lineasCapitulo.size)
            val textoHoja = lineasCapitulo.subList(cursor, fin).joinToString("\n").trim()
            if (textoHoja.isNotBlank()) {
                hojas.add(
                    HojaEpub.Texto(
                        indiceCapitulo = capitulo.indice,
                        tituloCapitulo = capitulo.titulo,
                        esInicioCapitulo = primeraDelCapitulo,
                        texto = textoHoja
                    )
                )
            }
            cursor = fin
            primeraDelCapitulo = false
        }

        val avance = (((idxCap + 1).toFloat() / totalCapitulos.toFloat()) * 100f).roundToInt()
        withContext(Dispatchers.Main) { onProgreso(avance) }
    }

    ResultadoPaginacionEpub(hojas = hojas, primeraHojaPorCapitulo = primeraHojaPorCapitulo)
}

private fun envolverTextoEnLineas(texto: String, maxCharsPorLinea: Int): List<String> {
    val resultado = mutableListOf<String>()
    val parrafos = texto.split('\n')

    for (parrafo in parrafos) {
        val limpio = parrafo.trim()
        if (limpio.isEmpty()) {
            if (resultado.isNotEmpty() && resultado.last().isNotEmpty()) {
                resultado.add("")
            }
            continue
        }

        val palabras = limpio.split(Regex("\\s+"))
        val lineaActual = StringBuilder()

        for (palabra in palabras) {
            if (lineaActual.isEmpty()) {
                if (palabra.length <= maxCharsPorLinea) {
                    lineaActual.append(palabra)
                } else {
                    var i = 0
                    while (i < palabra.length) {
                        val trozo = palabra.substring(i, (i + maxCharsPorLinea).coerceAtMost(palabra.length))
                        if (i + maxCharsPorLinea < palabra.length) {
                            resultado.add(trozo)
                        } else {
                            lineaActual.append(trozo)
                        }
                        i += maxCharsPorLinea
                    }
                }
            } else if (lineaActual.length + 1 + palabra.length <= maxCharsPorLinea) {
                lineaActual.append(' ').append(palabra)
            } else {
                resultado.add(lineaActual.toString())
                lineaActual.clear()
                lineaActual.append(palabra.take(maxCharsPorLinea))
            }
        }
        if (lineaActual.isNotEmpty()) {
            resultado.add(lineaActual.toString())
        }
    }

    return resultado
}

@Composable
private fun DialogoIrAPagina(
    paginaActualHumana: Int,
    totalPaginas: Int,
    onConfirmar: (Int) -> Unit,
    onCerrar: () -> Unit
) {
    val colores = LocalLoreColors.current
    var entrada by remember { mutableStateOf("$paginaActualHumana") }
    val numero = entrada.toIntOrNull()
    val valido = numero != null && numero in 1..totalPaginas

    AlertDialog(
        onDismissRequest = onCerrar,
        shape = RoundedCornerShape(LoreRadios.Hero),
        containerColor = colores.superficieElevada,
        title = {
            Text(
                text = loreTexto("Ir a la hoja", "Go to page"),
                style = MaterialTheme.typography.titleLarge,
                color = colores.textoPrincipal
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = loreTexto(
                        "Ingresa un número entre 1 y $totalPaginas:",
                        "Enter a page number between 1 and $totalPaginas:"
                    ),
                    style = MaterialTheme.typography.bodySmall.conNumerosTabulares(),
                    color = colores.textoSecundario
                )
                OutlinedTextField(
                    value = entrada,
                    onValueChange = { entrada = it.filter { c -> c.isDigit() }.take(5) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Go
                    ),
                    keyboardActions = KeyboardActions(
                        onGo = { if (valido) numero?.let(onConfirmar) }
                    ),
                    textStyle = MaterialTheme.typography.bodyLarge.conNumerosTabulares(),
                    shape = RoundedCornerShape(LoreRadios.Campo),
                    colors = loreTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            LoreExpressivePrimaryButton(
                texto = loreTexto("Ir", "Go"),
                enabled = valido,
                colorInicio = colores.grimorio,
                colorFin = colores.primarioHeroFin,
                colorContenido = Color.White,
                colorBordeDestacado = null,
                altura = 44.dp,
                onClick = { numero?.let(onConfirmar) }
            )
        },
        dismissButton = {
            TextButton(onClick = onCerrar) {
                Text(loreTexto("Cancelar", "Cancel"), color = colores.textoSecundario)
            }
        }
    )
}

@Composable
private fun EstadoMensajeLector(
    titulo: String,
    detalle: String,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    Box(
        modifier = modifier.padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        LoreExpressiveCard(
            modifier = Modifier.fillMaxWidth(),
            radio = LoreRadios.Hero,
            colorFondo = colores.superficieElevada,
            elevacion = 3.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(shape = CircleShape, color = colores.acentoOroSuave) {
                    Icon(LoreIcons.Advertencia, null, tint = colores.acentoOro, modifier = Modifier.padding(14.dp).size(32.dp))
                }
                Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = colores.textoPrincipal, textAlign = TextAlign.Center)
                Text(detalle, style = MaterialTheme.typography.bodySmall, color = colores.textoSecundario, textAlign = TextAlign.Center)
                LoreExpressivePrimaryButton(
                    texto = loreTexto("Volver al Grimorio", "Back to Grimoire"),
                    colorInicio = colores.grimorio,
                    colorFin = colores.primarioHeroFin,
                    colorContenido = Color.White,
                    colorBordeDestacado = null,
                    altura = 46.dp,
                    onClick = onVolver,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}