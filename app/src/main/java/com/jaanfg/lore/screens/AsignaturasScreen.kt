package com.jaanfg.lore.screens

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Unarchive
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.jaanfg.lore.data.Item
import com.jaanfg.lore.model.AsignaturaLore
import com.jaanfg.lore.model.ColoresAsignatura
import com.jaanfg.lore.model.ContextoPaywallPro
import com.jaanfg.lore.model.PropuestaMisionSyllabus
import com.jaanfg.lore.ui.theme.*
import com.jaanfg.lore.util.OcrEscanerHelper
import com.jaanfg.lore.util.OcrEscanerHelper.encontrarActivity
import com.jaanfg.lore.viewmodel.AsignaturasUiState
import java.util.Calendar

private enum class PestanaAsignaturas {
    CURSANDO,
    CURSADAS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsignaturasScreen(
    uiState: AsignaturasUiState,
    misionesUsuario: List<Item>,
    onGuardarAsignatura: (
        idExistente: String?,
        nombre: String,
        codigo: String,
        semestre: String,
        profesor: String,
        colorHex: Long,
        estado: String,
        notaFinal: String
    ) -> Unit,
    onCambiarEstado: (AsignaturaLore, String, String) -> Unit,
    onEliminarAsignatura: (AsignaturaLore) -> Unit,
    onProcesarSyllabusPdf: (AsignaturaLore, Uri) -> Unit,
    onProcesarSyllabusEscaneado: (AsignaturaLore, List<Uri>, Uri?) -> Unit = { _, _, _ -> },
    onRegistrarEscaneoOcr: () -> Unit = {},
    onAbrirPaywall: (ContextoPaywallPro) -> Unit = {},
    onErrorEscaner: (String) -> Unit = {},
    onAlternarPropuesta: (String) -> Unit,
    onActualizarPropuesta: (PropuestaMisionSyllabus) -> Unit,
    onAgregarPropuestaManual: () -> Unit,
    onEliminarPropuesta: (String) -> Unit,
    onConfirmarPropuestas: (AsignaturaLore, List<PropuestaMisionSyllabus>) -> Unit,
    onCerrarHojaPropuestas: () -> Unit,
    onLimpiarMensajes: () -> Unit,
    onReintentarCarga: () -> Unit,
    onVolver: () -> Unit
) {
    val colores = LocalLoreColors.current
    val planLore = LocalLorePlan.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val context = LocalContext.current

    var pestanaActiva by remember { mutableStateOf(PestanaAsignaturas.CURSANDO) }
    var mostrarDialogoFormulario by remember { mutableStateOf(false) }
    var asignaturaAEditar by remember { mutableStateOf<AsignaturaLore?>(null) }
    var asignaturaAEliminar by remember { mutableStateOf<AsignaturaLore?>(null) }
    var asignaturaParaArchivar by remember { mutableStateOf<AsignaturaLore?>(null) }
    var asignaturaObjetivoSyllabus by remember { mutableStateOf<AsignaturaLore?>(null) }
    var propuestaAEditar by remember { mutableStateOf<PropuestaMisionSyllabus?>(null) }

    val lanzadorSyllabusPdf = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val objetivo = asignaturaObjetivoSyllabus
        asignaturaObjetivoSyllabus = null
        if (uri != null && objetivo != null) {
            onProcesarSyllabusPdf(objetivo, uri)
        }
    }

    val lanzadorEscanerSyllabus = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { resultado ->
        val objetivo = asignaturaObjetivoSyllabus
        asignaturaObjetivoSyllabus = null
        if (resultado.resultCode == Activity.RESULT_OK && objetivo != null) {
            val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(resultado.data)
            val paginasUris = scanResult?.pages?.map { it.imageUri }.orEmpty()
            val pdfUri = scanResult?.pdf?.uri
            if (paginasUris.isNotEmpty()) {
                onRegistrarEscaneoOcr()
                onProcesarSyllabusEscaneado(objetivo, paginasUris, pdfUri)
            } else {
                onErrorEscaner("No se capturaron páginas del syllabus.")
            }
        }
    }

    val iniciarEscaneoSyllabus: (AsignaturaLore) -> Unit = { ramo ->
        if (!planLore.puedeUsarOcr) {
            onAbrirPaywall(ContextoPaywallPro.LIMITE_OCR)
        } else {
            val activity = context.encontrarActivity()
            if (activity == null) {
                onErrorEscaner("No se pudo iniciar el escáner en esta pantalla.")
            } else {
                asignaturaObjetivoSyllabus = ramo
                val scanner = GmsDocumentScanning.getClient(OcrEscanerHelper.crearOpcionesEscaner(maxPaginas = 8))
                scanner.getStartScanIntent(activity)
                    .addOnSuccessListener { intentSender ->
                        lanzadorEscanerSyllabus.launch(IntentSenderRequest.Builder(intentSender).build())
                    }
                    .addOnFailureListener { err ->
                        asignaturaObjetivoSyllabus = null
                        onErrorEscaner(err.localizedMessage ?: "No se pudo abrir el escáner de Google ML Kit.")
                    }
            }
        }
    }

    val listaMostrada = when (pestanaActiva) {
        PestanaAsignaturas.CURSANDO -> uiState.cursando
        PestanaAsignaturas.CURSADAS -> uiState.cursadas
    }

    // Diálogo de análisis de Syllabus (0% - 100%)
    if (uiState.analizandoSyllabus) {
        AlertDialog(
            onDismissRequest = {},
            containerColor = colores.superficieElevada,
            icon = { Icon(LoreIcons.MagiaIa, null, tint = colores.acentoOro) },
            title = {
                Text(
                    text = loreTexto("Analizando syllabus", "Analyzing syllabus"),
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
                            text = uiState.etiquetaProcesoSyllabus.ifBlank {
                                loreTexto("Buscando evaluaciones y fechas...", "Detecting exams and dates...")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colores.textoSecundario,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${uiState.progresoSyllabus}%",
                            style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                            color = colores.primario
                        )
                    }
                    BarraProgresoLore(
                        progreso = (uiState.progresoSyllabus / 100f).coerceIn(0f, 1f),
                        alto = 9.dp,
                        colorIndicador = colores.acentoOro,
                        colorRiel = colores.primarioSuave
                    )
                }
            },
            confirmButton = {}
        )
    }

    // Diálogo crear / editar asignatura
    if (mostrarDialogoFormulario) {
        DialogoFormularioAsignatura(
            asignatura = asignaturaAEditar,
            estadoInicialPorDefecto = if (pestanaActiva == PestanaAsignaturas.CURSADAS) {
                AsignaturaLore.ESTADO_CURSADA
            } else {
                AsignaturaLore.ESTADO_CURSANDO
            },
            guardando = uiState.guardando,
            onGuardar = { id, nombre, codigo, semestre, profesor, colorHex, estado, nota ->
                onGuardarAsignatura(id, nombre, codigo, semestre, profesor, colorHex, estado, nota)
                mostrarDialogoFormulario = false
                asignaturaAEditar = null
            },
            onCerrar = {
                mostrarDialogoFormulario = false
                asignaturaAEditar = null
            }
        )
    }

    // Diálogo archivar a Cursadas (con nota opcional)
    asignaturaParaArchivar?.let { ramo ->
        var notaTexto by remember(ramo.id) { mutableStateOf(ramo.notaFinal) }
        AlertDialog(
            onDismissRequest = { asignaturaParaArchivar = null },
            containerColor = colores.superficieElevada,
            icon = { Icon(Icons.Rounded.Archive, null, tint = colores.primario) },
            title = {
                Text(
                    text = loreTexto("Marcar como cursada", "Mark as completed"),
                    style = MaterialTheme.typography.titleLarge,
                    color = colores.textoPrincipal
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = loreTexto(
                            "\"${ramo.nombre}\" pasará a tu historial de asignaturas cursadas.",
                            "\"${ramo.nombre}\" will move to your completed subjects history."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.textoSecundario
                    )
                    OutlinedTextField(
                        value = notaTexto,
                        onValueChange = { notaTexto = it.take(10) },
                        label = { Text(loreTexto("Nota final (opcional)", "Final grade (optional)")) },
                        placeholder = { Text(loreTexto("Ej: 6.2 o Aprobada", "E.g.: 6.2 or Passed")) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = loreTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCambiarEstado(ramo, AsignaturaLore.ESTADO_CURSADA, notaTexto)
                        asignaturaParaArchivar = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colores.primarioHero,
                        contentColor = colores.sobrePrimarioHero
                    )
                ) {
                    Text(loreTexto("Mover a Cursadas", "Move to Completed"), style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { asignaturaParaArchivar = null }) {
                    Text(loreTexto("Cancelar", "Cancel"), color = colores.textoSecundario)
                }
            }
        )
    }

    // Diálogo eliminar asignatura
    asignaturaAEliminar?.let { ramo ->
        AlertDialog(
            onDismissRequest = { asignaturaAEliminar = null },
            containerColor = colores.superficieElevada,
            icon = { Icon(LoreIcons.Eliminar, null, tint = colores.error) },
            title = {
                Text(
                    text = loreTexto("Eliminar asignatura", "Delete subject"),
                    style = MaterialTheme.typography.titleLarge,
                    color = colores.textoPrincipal
                )
            },
            text = {
                Text(
                    text = textoConNegrita(
                        loreTexto(
                            "¿Seguro que deseas eliminar **\"${ramo.nombre}\"**? Las misiones que ya creaste en el Tablero se mantendrán intactas.",
                            "Delete **\"${ramo.nombre}\"**? Any quests already created on your Board will remain intact."
                        ),
                        colores.textoPrincipal
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colores.textoSecundario
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEliminarAsignatura(ramo)
                        asignaturaAEliminar = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colores.error, contentColor = Color.White)
                ) {
                    Text(loreTexto("Eliminar", "Delete"), style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { asignaturaAEliminar = null },
                    border = BorderStroke(bordeSutil, colores.borde)
                ) {
                    Text(loreTexto("Cancelar", "Cancel"), color = colores.textoPrincipal)
                }
            }
        )
    }

    // Diálogo editar una propuesta individual del syllabus
    propuestaAEditar?.let { prop ->
        DialogoEditarPropuestaSyllabus(
            propuesta = prop,
            onGuardar = { editada ->
                onActualizarPropuesta(editada)
                propuestaAEditar = null
            },
            onCerrar = { propuestaAEditar = null }
        )
    }

    // Hoja de propuestas detectadas del Syllabus -> crear misiones en el Tablero
    if (uiState.mostrarHojaPropuestas && uiState.asignaturaSyllabusActiva != null) {
        val ramoActivo = uiState.asignaturaSyllabusActiva
        val seleccionadas = uiState.propuestasSyllabus.filter { it.seleccionada }
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(
            onDismissRequest = onCerrarHojaPropuestas,
            sheetState = sheetState,
            containerColor = colores.superficieElevada,
            contentColor = colores.textoPrincipal
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = loreTexto("Misiones del Syllabus", "Syllabus Quests"),
                            style = MaterialTheme.typography.titleLarge,
                            color = colores.textoPrincipal
                        )
                        Text(
                            text = "${ramoActivo.nombre} · ${uiState.nombreSyllabusAnalizado}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colores.textoSecundario,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(onClick = onAgregarPropuestaManual) {
                        Icon(LoreIcons.Agregar, null, tint = colores.primario, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(loreTexto("Añadir", "Add"), color = colores.primario)
                    }
                }

                if (uiState.syllabusSinTextoDetectado) {
                    AvisoEstadoLore(
                        mensaje = loreTexto(
                            "No se pudo reconocer texto claro en las páginas. Puedes añadir las evaluaciones manualmente abajo o volver a escanear con mejor luz.",
                            "No clear text was recognized on these pages. Add evaluations manually below or scan again with better lighting."
                        ),
                        esError = false
                    )
                } else if (uiState.propuestasSyllabus.isEmpty()) {
                    AvisoEstadoLore(
                        mensaje = loreTexto(
                            "No se detectaron fechas explícitas en el syllabus. Toca \"Añadir\" para agregar evaluaciones manualmente.",
                            "No explicit dates were detected in the syllabus. Tap \"Add\" to add evaluations manually."
                        ),
                        esError = false
                    )
                } else {
                    Text(
                        text = loreTexto(
                            "Marca las evaluaciones que quieres enviar al Tablero de Misiones (toca editar para ajustar fecha o título):",
                            "Check the evaluations to send to your Quests Board (tap edit to adjust date or title):"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.textoSecundario
                    )
                }

                if (uiState.propuestasSyllabus.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 340.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(uiState.propuestasSyllabus, key = { it.idTemporal }) { prop ->
                            val colorRango = when {
                                prop.dificultad.contains("Oro", ignoreCase = true) -> colores.rangoOro
                                prop.dificultad.contains("Plata", ignoreCase = true) -> colores.rangoPlata
                                else -> colores.rangoBronce
                            }
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = if (prop.seleccionada) colores.superficie else colores.superficieSutil.copy(alpha = 0.6f),
                                border = BorderStroke(
                                    width = if (prop.seleccionada) 1.5.dp else bordeSutil,
                                    color = if (prop.seleccionada) colores.primario.copy(alpha = 0.6f) else colores.borde
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Checkbox(
                                        checked = prop.seleccionada,
                                        onCheckedChange = { onAlternarPropuesta(prop.idTemporal) }
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = prop.titulo,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colores.textoPrincipal,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = prop.fechaEntrega,
                                                style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                                fontWeight = FontWeight.Bold,
                                                color = colores.primario
                                            )
                                            Text("·", color = colores.textoSecundario)
                                            Text(
                                                text = prop.dificultad.substringBefore(" "),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = colorRango
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { propuestaAEditar = prop },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(LoreIcons.Editar, loreTexto("Editar", "Edit"), tint = colores.primario, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { onEliminarPropuesta(prop.idTemporal) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(LoreIcons.Eliminar, loreTexto("Quitar", "Remove"), tint = colores.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = { onConfirmarPropuestas(ramoActivo, seleccionadas) },
                    enabled = seleccionadas.isNotEmpty(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colores.primarioHero,
                        contentColor = colores.sobrePrimarioHero
                    ),
                    border = if (seleccionadas.isNotEmpty()) BorderStroke(bordeDestacado, colores.acentoOro) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(LoreIcons.Misiones, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = loreTexto(
                            "Crear ${lorePlural(seleccionadas.size, "misión", "misiones", "quest", "quests")} en el Tablero",
                            "Create ${lorePlural(seleccionadas.size, "misión", "misiones", "quest", "quests")} on Board"
                        ),
                        style = MaterialTheme.typography.labelLarge.conNumerosTabulares()
                    )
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
                            IconButton(onClick = {
                                onLimpiarMensajes()
                                onVolver()
                            }) {
                                Icon(LoreIcons.Volver, loreTexto("Volver", "Back"), tint = colores.primario)
                            }
                        },
                        title = {
                            Text(
                                text = loreTexto("Asignaturas del Semestre", "Semester Subjects"),
                                style = MaterialTheme.typography.titleLarge,
                                color = colores.textoPrincipal
                            )
                        }
                    )
                    HorizontalDivider(thickness = bordeSutil, color = colores.borde)
                }
            },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = {
                        asignaturaAEditar = null
                        mostrarDialogoFormulario = true
                    },
                    containerColor = colores.primarioHero,
                    contentColor = colores.sobrePrimarioHero,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.border(bordeDestacado, colores.acentoOro, RoundedCornerShape(16.dp)),
                    icon = { Icon(LoreIcons.Agregar, null) },
                    text = { Text(loreTexto("Nueva asignatura", "Add subject"), style = MaterialTheme.typography.labelLarge) }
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
                // Pestañas: Cursando vs. Cursadas
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(13.dp),
                    color = colores.superficieSutil,
                    border = BorderStroke(bordeSutil, colores.borde)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            Triple(PestanaAsignaturas.CURSANDO, loreTexto("Cursando", "Current"), uiState.cursando.size),
                            Triple(PestanaAsignaturas.CURSADAS, loreTexto("Cursadas", "Completed"), uiState.cursadas.size)
                        ).forEach { (tab, etiqueta, cantidad) ->
                            val seleccionada = pestanaActiva == tab
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (seleccionada) colores.primarioHero else Color.Transparent)
                                    .then(
                                        if (seleccionada) Modifier.border(1.dp, colores.acentoOro, RoundedCornerShape(10.dp))
                                        else Modifier
                                    )
                                    .clickable { pestanaActiva = tab }
                                    .padding(vertical = 9.dp, horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$etiqueta ($cantidad)",
                                    style = MaterialTheme.typography.labelMedium.conNumerosTabulares(),
                                    fontWeight = if (seleccionada) FontWeight.Bold else FontWeight.Medium,
                                    color = if (seleccionada) colores.sobrePrimarioHero else colores.textoSecundario,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Indicador de cuota mensual OCR (Opción A: 5/mes Gratis, ilimitado en Lore Pro)
                if (pestanaActiva == PestanaAsignaturas.CURSANDO) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !planLore.esPro) {
                                onAbrirPaywall(ContextoPaywallPro.LIMITE_OCR)
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = if (planLore.esPro) colores.acentoOroSuave else colores.superficie,
                        border = BorderStroke(
                            width = if (!planLore.puedeUsarOcr) bordeDestacado else bordeSutil,
                            color = when {
                                planLore.esPro -> colores.acentoOro
                                !planLore.puedeUsarOcr -> colores.error
                                else -> colores.borde
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (planLore.esPro) Icons.Rounded.WorkspacePremium else Icons.Rounded.DocumentScanner,
                                contentDescription = null,
                                tint = if (planLore.esPro) colores.acentoOro else if (planLore.puedeUsarOcr) colores.primario else colores.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = when {
                                    planLore.esPro -> loreTexto(
                                        "Lore Pro · Escáner OCR ilimitado",
                                        "Lore Pro · Unlimited OCR Scanner"
                                    )
                                    planLore.puedeUsarOcr -> loreTexto(
                                        "Escaneos OCR este mes: ${planLore.escaneosOcrRestantesMes}/${planLore.limiteOcrMensualGratis} disponibles",
                                        "OCR scans this month: ${planLore.escaneosOcrRestantesMes}/${planLore.limiteOcrMensualGratis} left"
                                    )
                                    else -> loreTexto(
                                        "Límite mensual OCR alcanzado (5/5) · Syllabus PDF sigue libre",
                                        "Monthly OCR limit reached (5/5) · PDF upload stays free"
                                    )
                                },
                                style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                color = if (!planLore.puedeUsarOcr) colores.error else colores.textoPrincipal,
                                modifier = Modifier.weight(1f)
                            )
                            if (!planLore.esPro) {
                                Surface(
                                    shape = RoundedCornerShape(7.dp),
                                    color = colores.acentoOro
                                ) {
                                    Text(
                                        text = "PRO",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colores.sobreAcentoOro,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (uiState.mensajeFeedback != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = colores.acentoOroSuave,
                        border = BorderStroke(bordeDestacado, colores.acentoOro)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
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
                            IconButton(onClick = onLimpiarMensajes, modifier = Modifier.size(26.dp)) {
                                Icon(LoreIcons.Cerrar, loreTexto("Cerrar", "Close"), tint = colores.textoPrincipal, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                if (uiState.error != null) {
                    AvisoEstadoLore(mensaje = uiState.error, esError = true)
                    TextButton(onClick = onReintentarCarga) {
                        Text(loreTexto("Reintentar", "Retry"), color = colores.primario)
                    }
                }

                when {
                    uiState.cargando -> {
                        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = colores.primario)
                        }
                    }

                    listaMostrada.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = colores.superficie),
                                border = BorderStroke(bordeSutil, colores.borde)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(shape = RoundedCornerShape(14.dp), color = colores.primarioSuave) {
                                        Icon(
                                            imageVector = LoreIcons.Asignatura,
                                            contentDescription = null,
                                            tint = colores.primario,
                                            modifier = Modifier.padding(14.dp).size(32.dp)
                                        )
                                    }
                                    Text(
                                        text = if (pestanaActiva == PestanaAsignaturas.CURSANDO) {
                                            loreTexto("Sin asignaturas en curso", "No current subjects")
                                        } else {
                                            loreTexto("Aún no tienes asignaturas cursadas", "No completed subjects yet")
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colores.textoPrincipal,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = if (pestanaActiva == PestanaAsignaturas.CURSANDO) {
                                            loreTexto(
                                                "Agrega los ramos de tu semestre para subir o escanear su syllabus y generar misiones automáticamente en tu Tablero.",
                                                "Add your semester subjects to upload or scan a syllabus and automatically generate quests on your Board."
                                            )
                                        } else {
                                            loreTexto(
                                                "Cuando termines un semestre, archiva aquí tus asignaturas aprobadas para mantener limpio tu historial.",
                                                "When you finish a semester, archive completed subjects here to keep a clean academic history."
                                            )
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colores.textoSecundario,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 88.dp)
                        ) {
                            items(listaMostrada, key = { it.id }) { ramo ->
                                val misionesDelRamo = remember(misionesUsuario, ramo.nombre) {
                                    misionesUsuario.filter {
                                        it.asignatura.trim().equals(ramo.nombre.trim(), ignoreCase = true)
                                    }
                                }
                                TarjetaAsignaturaSemestre(
                                    asignatura = ramo,
                                    totalMisiones = misionesDelRamo.size,
                                    completadas = misionesDelRamo.count { it.completada },
                                    ocrDisponible = planLore.puedeUsarOcr,
                                    onSubirSyllabusPdf = {
                                        asignaturaObjetivoSyllabus = ramo
                                        lanzadorSyllabusPdf.launch(arrayOf("application/pdf"))
                                    },
                                    onEscanearSyllabus = { iniciarEscaneoSyllabus(ramo) },
                                    onEditar = {
                                        asignaturaAEditar = ramo
                                        mostrarDialogoFormulario = true
                                    },
                                    onCambiarEstadoClick = {
                                        if (ramo.estaCursando) {
                                            asignaturaParaArchivar = ramo
                                        } else {
                                            onCambiarEstado(ramo, AsignaturaLore.ESTADO_CURSANDO, ramo.notaFinal)
                                        }
                                    },
                                    onEliminar = { asignaturaAEliminar = ramo }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaAsignaturaSemestre(
    asignatura: AsignaturaLore,
    totalMisiones: Int,
    completadas: Int,
    ocrDisponible: Boolean,
    onSubirSyllabusPdf: () -> Unit,
    onEscanearSyllabus: () -> Unit,
    onEditar: () -> Unit,
    onCambiarEstadoClick: () -> Unit,
    onEliminar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val colorRamo = Color(asignatura.colorHex)
    var menuAbierto by remember { mutableStateOf(false) }

    val progreso = if (totalMisiones > 0) (completadas.toFloat() / totalMisiones.toFloat()).coerceIn(0f, 1f) else 0f

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colores.superficie),
        border = BorderStroke(bordeSutil, if (asignatura.estaCursando) colorRamo.copy(alpha = 0.55f) else colores.borde),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(colorRamo.copy(alpha = 0.18f))
                        .border(1.5.dp, colorRamo, RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(LoreIcons.Asignatura, null, tint = colorRamo, modifier = Modifier.size(21.dp))
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = asignatura.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        color = colores.textoPrincipal,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val meta = listOf(
                        asignatura.codigo.takeIf { it.isNotBlank() },
                        asignatura.semestre.takeIf { it.isNotBlank() },
                        asignatura.profesor.takeIf { it.isNotBlank() }
                    ).filterNotNull().joinToString(" · ")
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelSmall,
                            color = colores.textoSecundario,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (!asignatura.estaCursando && asignatura.notaFinal.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colores.exitoSuave,
                        border = BorderStroke(1.dp, colores.exito)
                    ) {
                        Text(
                            text = asignatura.notaFinal,
                            style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                            fontWeight = FontWeight.Bold,
                            color = colores.exito,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Box {
                    IconButton(onClick = { menuAbierto = true }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.MoreVert, loreTexto("Opciones", "Options"), tint = colores.textoSecundario)
                    }
                    DropdownMenu(
                        expanded = menuAbierto,
                        onDismissRequest = { menuAbierto = false },
                        containerColor = colores.superficieElevada
                    ) {
                        DropdownMenuItem(
                            text = { Text(loreTexto("Editar asignatura", "Edit subject"), color = colores.textoPrincipal) },
                            leadingIcon = { Icon(LoreIcons.Editar, null, tint = colores.primario) },
                            onClick = { menuAbierto = false; onEditar() }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (asignatura.estaCursando) {
                                        loreTexto("Marcar como cursada", "Mark as completed")
                                    } else {
                                        loreTexto("Volver a cursando", "Move to current")
                                    },
                                    color = colores.textoPrincipal
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    if (asignatura.estaCursando) Icons.Rounded.Archive else Icons.Rounded.Unarchive,
                                    null,
                                    tint = colores.primario
                                )
                            },
                            onClick = { menuAbierto = false; onCambiarEstadoClick() }
                        )
                        HorizontalDivider(color = colores.borde)
                        DropdownMenuItem(
                            text = { Text(loreTexto("Eliminar", "Delete"), color = colores.error) },
                            leadingIcon = { Icon(LoreIcons.Eliminar, null, tint = colores.error) },
                            onClick = { menuAbierto = false; onEliminar() }
                        )
                    }
                }
            }

            // Progreso de misiones vinculadas a esta asignatura
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (totalMisiones == 0) {
                            loreTexto("Sin misiones vinculadas", "No linked quests yet")
                        } else {
                            loreTexto("$completadas de $totalMisiones misiones completadas", "$completadas of $totalMisiones quests completed")
                        },
                        style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                        color = colores.textoSecundario
                    )
                    if (asignatura.tieneSyllabus) {
                        Text(
                            text = loreTexto("Syllabus cargado", "Syllabus loaded"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colores.exito
                        )
                    }
                }
                BarraProgresoLore(
                    progreso = progreso,
                    alto = 6.dp,
                    colorIndicador = colorRamo,
                    colorRiel = colorRamo.copy(alpha = 0.16f)
                )
            }

            // Acciones de Syllabus -> Misiones: Subir PDF o Escanear con cámara OCR
            if (asignatura.estaCursando) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onSubirSyllabusPdf,
                        shape = RoundedCornerShape(11.dp),
                        border = BorderStroke(1.2.dp, colorRamo),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colorRamo),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.UploadFile, null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = loreTexto("Syllabus PDF", "Syllabus PDF"),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = onEscanearSyllabus,
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (ocrDisponible) colorRamo else colores.acentoOro,
                            contentColor = if (ocrDisponible) Color.White else colores.sobreAcentoOro
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (ocrDisponible) Icons.Rounded.DocumentScanner else Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (ocrDisponible) {
                                loreTexto("Escanear OCR", "Scan OCR")
                            } else {
                                loreTexto("OCR · Pro", "OCR · Pro")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DialogoFormularioAsignatura(
    asignatura: AsignaturaLore?,
    estadoInicialPorDefecto: String,
    guardando: Boolean,
    onGuardar: (String?, String, String, String, String, Long, String, String) -> Unit,
    onCerrar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val focusManager = LocalFocusManager.current
    val semestreSugerido = remember {
        val cal = Calendar.getInstance()
        val periodo = if (cal.get(Calendar.MONTH) < 6) 1 else 2
        "${cal.get(Calendar.YEAR)}-$periodo"
    }

    var nombre by remember(asignatura?.id) { mutableStateOf(asignatura?.nombre.orEmpty()) }
    var codigo by remember(asignatura?.id) { mutableStateOf(asignatura?.codigo.orEmpty()) }
    var semestre by remember(asignatura?.id) { mutableStateOf(asignatura?.semestre?.ifBlank { semestreSugerido } ?: semestreSugerido) }
    var profesor by remember(asignatura?.id) { mutableStateOf(asignatura?.profesor.orEmpty()) }
    var colorHex by remember(asignatura?.id) { mutableLongStateOf(asignatura?.colorHex ?: ColoresAsignatura.paleta.first()) }
    var estado by remember(asignatura?.id) { mutableStateOf(asignatura?.estado ?: estadoInicialPorDefecto) }
    var notaFinal by remember(asignatura?.id) { mutableStateOf(asignatura?.notaFinal.orEmpty()) }
    var errorNombre by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onCerrar) {
        Card(
            modifier = Modifier.fillMaxWidth().imePadding(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficieElevada),
            border = BorderStroke(colores.bordeDestacadoDp.dp, colores.acentoOro)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (asignatura == null) loreTexto("Nueva Asignatura", "New Subject") else loreTexto("Editar Asignatura", "Edit Subject"),
                    style = MaterialTheme.typography.titleLarge,
                    color = colores.textoPrincipal
                )

                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it; errorNombre = null },
                    label = { Text(loreTexto("Nombre de la asignatura *", "Subject name *")) },
                    placeholder = { Text(loreTexto("Ej: Anatomía, Cálculo II, Derecho Civil...", "E.g.: Anatomy, Calculus II, Civil Law...")) },
                    isError = errorNombre != null,
                    supportingText = errorNombre?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                    shape = RoundedCornerShape(12.dp),
                    colors = loreTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = codigo,
                        onValueChange = { codigo = it.take(16) },
                        label = { Text(loreTexto("Código", "Code")) },
                        placeholder = { Text("Ej: BIO-102") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                        shape = RoundedCornerShape(12.dp),
                        colors = loreTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = semestre,
                        onValueChange = { semestre = it.take(18) },
                        label = { Text(loreTexto("Semestre", "Term")) },
                        placeholder = { Text(semestreSugerido) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        shape = RoundedCornerShape(12.dp),
                        colors = loreTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = profesor,
                    onValueChange = { profesor = it.take(50) },
                    label = { Text(loreTexto("Docente (opcional)", "Instructor (optional)")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    shape = RoundedCornerShape(12.dp),
                    colors = loreTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (estado == AsignaturaLore.ESTADO_CURSADA) {
                    OutlinedTextField(
                        value = notaFinal,
                        onValueChange = { notaFinal = it.take(10) },
                        label = { Text(loreTexto("Nota final (opcional)", "Final grade (optional)")) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = loreTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text(
                    text = loreTexto("Color de la asignatura:", "Subject color:"),
                    style = MaterialTheme.typography.labelMedium,
                    color = colores.textoPrincipal
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ColoresAsignatura.paleta.forEach { hex ->
                        val seleccionado = colorHex == hex
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .then(
                                    if (seleccionado) Modifier.border(2.5.dp, colores.textoPrincipal, CircleShape)
                                    else Modifier
                                )
                                .clickable { colorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (seleccionado) {
                                Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onCerrar) {
                        Text(loreTexto("Cancelar", "Cancel"), color = colores.textoSecundario)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val limpio = nombre.trim()
                            if (limpio.length < 2) {
                                errorNombre = "Ingresa al menos 2 caracteres."
                                return@Button
                            }
                            onGuardar(asignatura?.id, limpio, codigo, semestre, profesor, colorHex, estado, notaFinal)
                        },
                        enabled = !guardando,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colores.primarioHero,
                            contentColor = colores.sobrePrimarioHero
                        ),
                        border = BorderStroke(1.dp, colores.acentoOro)
                    ) {
                        Text(loreTexto("Guardar", "Save"), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun DialogoEditarPropuestaSyllabus(
    propuesta: PropuestaMisionSyllabus,
    onGuardar: (PropuestaMisionSyllabus) -> Unit,
    onCerrar: () -> Unit
) {
    val colores = LocalLoreColors.current
    var titulo by remember(propuesta.idTemporal) { mutableStateOf(propuesta.titulo) }
    var fecha by remember(propuesta.idTemporal) { mutableStateOf(propuesta.fechaEntrega) }
    var dificultad by remember(propuesta.idTemporal) { mutableStateOf(propuesta.dificultad) }
    var descripcion by remember(propuesta.idTemporal) { mutableStateOf(propuesta.descripcion) }

    val opciones = listOf("Bronce (Fácil)", "Plata (Media)", "Oro (Difícil)")

    AlertDialog(
        onDismissRequest = onCerrar,
        containerColor = colores.superficieElevada,
        title = { Text(loreTexto("Ajustar misión", "Edit quest"), style = MaterialTheme.typography.titleLarge, color = colores.textoPrincipal) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = titulo,
                    onValueChange = { titulo = it },
                    label = { Text(loreTexto("Título *", "Title *")) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = loreTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = fecha,
                    onValueChange = { fecha = it },
                    label = { Text(loreTexto("Fecha (dd-m-aaaa) *", "Date (dd-m-yyyy) *")) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = loreTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    opciones.forEach { op ->
                        val activa = dificultad == op
                        FilterChip(
                            selected = activa,
                            onClick = { dificultad = op },
                            label = {
                                Text(
                                    text = op.substringBefore(" "),
                                    style = MaterialTheme.typography.labelSmall,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                OutlinedTextField(
                    value = descripcion,
                    onValueChange = { descripcion = it },
                    label = { Text(loreTexto("Descripción", "Description")) },
                    minLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    colors = loreTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (titulo.trim().length >= 3 && fecha.trim().length >= 6) {
                        onGuardar(
                            propuesta.copy(
                                titulo = titulo.trim(),
                                fechaEntrega = fecha.trim(),
                                dificultad = dificultad,
                                descripcion = descripcion.trim().ifBlank { "Evaluación del syllabus." }
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colores.primarioHero,
                    contentColor = colores.sobrePrimarioHero
                )
            ) {
                Text(loreTexto("Guardar", "Save"), style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) {
                Text(loreTexto("Cancelar", "Cancel"), color = colores.textoSecundario)
            }
        }
    )
}