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
import androidx.compose.material.icons.rounded.Calculate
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
import com.jaanfg.lore.audio.EfectoSonidoLore
import com.jaanfg.lore.audio.LocalLoreFeedback
import com.jaanfg.lore.audio.PatronHapticoLore
import com.jaanfg.lore.components.CalculadoraNotasSheet
import com.jaanfg.lore.components.CalculadoraNotasStore
import com.jaanfg.lore.data.Item
import com.jaanfg.lore.model.AsignaturaLore
import com.jaanfg.lore.model.ColoresAsignatura
import com.jaanfg.lore.model.ContextoPaywallPro
import com.jaanfg.lore.model.IdiomaLore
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
    val esIngles = LocalLoreIdioma.current == IdiomaLore.INGLES
    val feedback = LocalLoreFeedback.current
    val context = LocalContext.current

    var pestanaActiva by remember { mutableStateOf(PestanaAsignaturas.CURSANDO) }
    var mostrarDialogoFormulario by remember { mutableStateOf(false) }
    var asignaturaAEditar by remember { mutableStateOf<AsignaturaLore?>(null) }
    var asignaturaAEliminar by remember { mutableStateOf<AsignaturaLore?>(null) }
    var asignaturaParaArchivar by remember { mutableStateOf<AsignaturaLore?>(null) }
    var asignaturaObjetivoSyllabus by remember { mutableStateOf<AsignaturaLore?>(null) }
    var propuestaAEditar by remember { mutableStateOf<PropuestaMisionSyllabus?>(null) }

    // Calculadora de Notas y Escala (global o enfocada en un ramo)
    var mostrarCalculadora by remember { mutableStateOf(false) }
    var asignaturaCalculadora by remember { mutableStateOf<AsignaturaLore?>(null) }
    var versionPromedios by remember { mutableIntStateOf(0) }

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
                        onErrorEscaner(err.localizedMessage ?: "No se pudo abrir el escáner de Google.")
                    }
            }
        }
    }

    val listaMostrada = when (pestanaActiva) {
        PestanaAsignaturas.CURSANDO -> uiState.cursando
        PestanaAsignaturas.CURSADAS -> uiState.cursadas
    }

    if (mostrarCalculadora) {
        val ramoCalc = asignaturaCalculadora
        CalculadoraNotasSheet(
            clavePersistencia = ramoCalc?.id ?: "general",
            tituloAsignatura = ramoCalc?.nombre,
            colorAcento = ramoCalc?.let { Color(it.colorHex) } ?: colores.primario,
            onCambioResumen = { versionPromedios++ },
            onCerrar = {
                mostrarCalculadora = false
                asignaturaCalculadora = null
            }
        )
    }

    // Diálogo de análisis de Syllabus (0% - 100%)
    if (uiState.analizandoSyllabus) {
        AlertDialog(
            onDismissRequest = {},
            shape = RoundedCornerShape(LoreRadios.Hero),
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

    // Diálogo crear / editar asignatura (sin código del ramo)
    if (mostrarDialogoFormulario) {
        DialogoFormularioAsignatura(
            asignatura = asignaturaAEditar,
            estadoInicialPorDefecto = if (pestanaActiva == PestanaAsignaturas.CURSADAS) {
                AsignaturaLore.ESTADO_CURSADA
            } else {
                AsignaturaLore.ESTADO_CURSANDO
            },
            guardando = uiState.guardando,
            onGuardar = { id, nombre, semestre, profesor, colorHex, estado, nota ->
                onGuardarAsignatura(id, nombre, "", semestre, profesor, colorHex, estado, nota)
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
        val promedioCalc = remember(ramo.id, versionPromedios) {
            CalculadoraNotasStore.obtenerPromedioGuardado(context, ramo.id).orEmpty()
        }
        var notaTexto by remember(ramo.id) { mutableStateOf(ramo.notaFinal.ifBlank { promedioCalc }) }
        AlertDialog(
            onDismissRequest = { asignaturaParaArchivar = null },
            shape = RoundedCornerShape(LoreRadios.Hero),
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
                        shape = RoundedCornerShape(LoreRadios.Campo),
                        colors = loreTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                LoreExpressivePrimaryButton(
                    texto = loreTexto("Mover a Cursadas", "Move to Completed"),
                    altura = 44.dp,
                    onClick = {
                        onCambiarEstado(ramo, AsignaturaLore.ESTADO_CURSADA, notaTexto)
                        asignaturaParaArchivar = null
                    }
                )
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
            shape = RoundedCornerShape(LoreRadios.Hero),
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
                            "¿Seguro que deseas eliminar **\"${ramo.nombre}\"**? Las misiones que ya creaste se mantendrán intactas.",
                            "Delete **\"${ramo.nombre}\"**? Any quests already created will remain intact."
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
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = colores.error, contentColor = Color.White)
                ) {
                    Text(loreTexto("Eliminar", "Delete"), style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { asignaturaAEliminar = null }) {
                    Text(loreTexto("Cancelar", "Cancel"), color = colores.textoSecundario)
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

    // Hoja de propuestas detectadas del Syllabus -> crear misiones
    if (uiState.mostrarHojaPropuestas && uiState.asignaturaSyllabusActiva != null) {
        val ramoActivo = uiState.asignaturaSyllabusActiva
        val seleccionadas = uiState.propuestasSyllabus.filter { it.seleccionada }
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(
            onDismissRequest = onCerrarHojaPropuestas,
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = LoreRadios.Hero, topEnd = LoreRadios.Hero),
            containerColor = colores.superficieElevada,
            contentColor = colores.textoPrincipal
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 24.dp),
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
                            "Marca las evaluaciones que quieres enviar a Misiones (toca editar para ajustar fecha o título):",
                            "Check the evaluations to add to Quests (tap edit to adjust date or title):"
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
                                shape = RoundedCornerShape(LoreRadios.Campo),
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

                LoreExpressivePrimaryButton(
                    texto = loreTexto(
                        "Agregar ${lorePlural(seleccionadas.size, "misión", "misiones", "quest", "quests")}",
                        "Add ${lorePlural(seleccionadas.size, "misión", "misiones", "quest", "quests")}"
                    ),
                    icono = LoreIcons.Misiones,
                    enabled = seleccionadas.isNotEmpty(),
                    onClick = { onConfirmarPropuestas(ramoActivo, seleccionadas) },
                    modifier = Modifier.fillMaxWidth()
                )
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
                                text = loreTexto("Asignaturas", "Subjects"),
                                style = MaterialTheme.typography.titleLarge,
                                color = colores.textoPrincipal
                            )
                        },
                        actions = {
                            FilledTonalButton(
                                onClick = {
                                    feedback.vibrar(PatronHapticoLore.LIGERO)
                                    asignaturaCalculadora = null
                                    mostrarCalculadora = true
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = colores.acentoOroSuave,
                                    contentColor = colores.textoPrincipal
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.padding(end = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Calculate,
                                    contentDescription = null,
                                    tint = colores.acentoOro,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = loreTexto("Notas / Escala", "Grades"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    )
                    HorizontalDivider(thickness = bordeSutil, color = colores.borde.copy(alpha = 0.7f))
                }
            },
            floatingActionButton = {
                if (listaMostrada.isNotEmpty()) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.LIGERO, 0.55f)
                            asignaturaAEditar = null
                            mostrarDialogoFormulario = true
                        },
                        containerColor = colores.primarioHero,
                        contentColor = colores.sobrePrimarioHero,
                        shape = CircleShape,
                        modifier = Modifier.border(1.4.dp, colores.acentoOro, CircleShape),
                        icon = { Icon(LoreIcons.Agregar, null) },
                        text = { Text(loreTexto("Nuevo ramo", "Add subject"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold) }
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
                // Connected Button Group: Cursando vs Cursadas
                LoreConnectedButtonGroup(
                    opciones = PestanaAsignaturas.entries,
                    seleccionada = pestanaActiva,
                    etiqueta = { tab ->
                        when (tab) {
                            PestanaAsignaturas.CURSANDO ->
                                if (esIngles) "Current (${uiState.cursando.size})" else "Cursando (${uiState.cursando.size})"
                            PestanaAsignaturas.CURSADAS ->
                                if (esIngles) "Completed (${uiState.cursadas.size})" else "Cursadas (${uiState.cursadas.size})"
                        }
                    },
                    onSeleccionar = {
                        feedback.vibrar(PatronHapticoLore.LIGERO)
                        pestanaActiva = it
                    },
                    colorActivoFondo = colores.primarioHero,
                    colorActivoTexto = colores.sobrePrimarioHero
                )

                // Indicador de cuota mensual OCR
                if (pestanaActiva == PestanaAsignaturas.CURSANDO) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .clickable(enabled = !planLore.esPro) {
                                onAbrirPaywall(ContextoPaywallPro.LIMITE_OCR)
                            },
                        shape = CircleShape,
                        color = if (planLore.esPro) colores.acentoOroSuave else colores.superficie,
                        border = BorderStroke(
                            width = if (!planLore.puedeUsarOcr) bordeDestacado else bordeSutil,
                            color = when {
                                planLore.esPro -> colores.acentoOro
                                !planLore.puedeUsarOcr -> colores.error
                                else -> colores.borde.copy(alpha = 0.7f)
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 9.dp),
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
                                        "Escaneos OCR este mes: ${planLore.escaneosOcrRestantesMes}/${planLore.limiteOcrMensualGratis}",
                                        "OCR scans this month: ${planLore.escaneosOcrRestantesMes}/${planLore.limiteOcrMensualGratis}"
                                    )
                                    else -> loreTexto(
                                        "Límite OCR mensual alcanzado · PDF sigue libre",
                                        "Monthly OCR limit reached · PDF upload stays free"
                                    )
                                },
                                style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                fontWeight = FontWeight.Bold,
                                color = if (!planLore.puedeUsarOcr) colores.error else colores.textoPrincipal,
                                modifier = Modifier.weight(1f)
                            )
                            if (!planLore.esPro) {
                                Surface(shape = CircleShape, color = colores.acentoOro) {
                                    Text(
                                        text = "PRO",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colores.sobreAcentoOro,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (uiState.mensajeFeedback != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(LoreRadios.Campo),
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
                            LoreExpressiveCard(
                                modifier = Modifier.fillMaxWidth(),
                                radio = LoreRadios.Hero,
                                colorFondo = colores.superficie,
                                elevacion = 2.dp
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(26.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(shape = CircleShape, color = colores.grimorioSuave) {
                                        Icon(
                                            imageVector = LoreIcons.Asignatura,
                                            contentDescription = null,
                                            tint = colores.grimorio,
                                            modifier = Modifier.padding(16.dp).size(34.dp)
                                        )
                                    }
                                    Text(
                                        text = if (pestanaActiva == PestanaAsignaturas.CURSANDO) {
                                            loreTexto("Sin asignaturas en curso", "No current subjects")
                                        } else {
                                            loreTexto("Aún no tienes ramos cursados", "No completed subjects yet")
                                        },
                                        style = MaterialTheme.typography.titleLarge,
                                        color = colores.textoPrincipal,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = if (pestanaActiva == PestanaAsignaturas.CURSANDO) {
                                            loreTexto(
                                                "Agrega los ramos de tu semestre para calcular promedios, simular notas y escanear tu syllabus.",
                                                "Add your semester subjects to calculate grades, simulate finals, and scan your syllabus."
                                            )
                                        } else {
                                            loreTexto(
                                                "Cuando termines un semestre, archiva aquí tus ramos aprobados con su nota final.",
                                                "When you finish a semester, archive completed subjects here with their final grade."
                                            )
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colores.textoSecundario,
                                        textAlign = TextAlign.Center
                                    )
                                    if (pestanaActiva == PestanaAsignaturas.CURSANDO) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        LoreExpressivePrimaryButton(
                                            texto = loreTexto("Agregar mi primer ramo", "Add my first subject"),
                                            icono = LoreIcons.Agregar,
                                            onClick = {
                                                asignaturaAEditar = null
                                                mostrarDialogoFormulario = true
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 92.dp)
                        ) {
                            items(listaMostrada, key = { it.id }) { ramo ->
                                val misionesDelRamo = remember(misionesUsuario, ramo.nombre) {
                                    misionesUsuario.filter {
                                        it.asignatura.trim().equals(ramo.nombre.trim(), ignoreCase = true)
                                    }
                                }
                                val promedioGuardado = remember(ramo.id, versionPromedios) {
                                    CalculadoraNotasStore.obtenerPromedioGuardado(context, ramo.id)
                                }
                                TarjetaAsignaturaSemestre(
                                    asignatura = ramo,
                                    totalMisiones = misionesDelRamo.size,
                                    completadas = misionesDelRamo.count { it.completada },
                                    promedioGuardado = promedioGuardado,
                                    ocrDisponible = planLore.puedeUsarOcr,
                                    onAbrirCalculadora = {
                                        feedback.vibrar(PatronHapticoLore.LIGERO)
                                        asignaturaCalculadora = ramo
                                        mostrarCalculadora = true
                                    },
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
    promedioGuardado: String?,
    ocrDisponible: Boolean,
    onAbrirCalculadora: () -> Unit,
    onSubirSyllabusPdf: () -> Unit,
    onEscanearSyllabus: () -> Unit,
    onEditar: () -> Unit,
    onCambiarEstadoClick: () -> Unit,
    onEliminar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val colorRamo = Color(asignatura.colorHex)
    var menuAbierto by remember { mutableStateOf(false) }

    val progreso = if (totalMisiones > 0) (completadas.toFloat() / totalMisiones.toFloat()).coerceIn(0f, 1f) else 0f
    val fondoTonal = if (colores.esModoNocturno) {
        colores.superficie
    } else {
        colorRamo.copy(alpha = 0.06f)
    }

    LoreExpressiveCard(
        modifier = Modifier.fillMaxWidth(),
        radio = LoreRadios.Tarjeta,
        colorFondo = colores.superficie,
        destacada = asignatura.estaCursando,
        colorBordeDestacado = colorRamo.copy(alpha = 0.55f),
        elevacion = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(fondoTonal)
                .padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colorRamo.copy(alpha = 0.18f))
                        .border(1.5.dp, colorRamo, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(LoreIcons.Asignatura, null, tint = colorRamo, modifier = Modifier.size(22.dp))
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = asignatura.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        color = colores.textoPrincipal,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    val meta = listOf(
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

                val notaBadge = if (!asignatura.estaCursando && asignatura.notaFinal.isNotBlank()) {
                    asignatura.notaFinal
                } else {
                    promedioGuardado?.let { loreTexto("Prom $it", "Avg $it") }
                }
                if (!notaBadge.isNullOrBlank()) {
                    Surface(
                        onClick = onAbrirCalculadora,
                        shape = CircleShape,
                        color = colores.grimorioSuave,
                        border = BorderStroke(1.dp, colores.grimorio)
                    ) {
                        Text(
                            text = notaBadge,
                            style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                            fontWeight = FontWeight.ExtraBold,
                            color = colores.grimorio,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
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
                            text = { Text(loreTexto("Calculadora de notas", "Grade calculator"), color = colores.textoPrincipal) },
                            leadingIcon = { Icon(Icons.Rounded.Calculate, null, tint = colores.acentoOro) },
                            onClick = { menuAbierto = false; onAbrirCalculadora() }
                        )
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

            // Progreso de misiones vinculadas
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
                            text = loreTexto("Syllabus ✓", "Syllabus ✓"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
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

            // Acciones en píldoras: Notas + Syllabus PDF + Escanear OCR
            if (asignatura.estaCursando) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    FilledTonalButton(
                        onClick = onAbrirCalculadora,
                        shape = CircleShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = colores.acentoOroSuave,
                            contentColor = colores.textoPrincipal
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Calculate, null, tint = colores.acentoOro, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = loreTexto("Notas", "Grades"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = onSubirSyllabusPdf,
                        shape = CircleShape,
                        border = BorderStroke(1.2.dp, colorRamo),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colorRamo),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.UploadFile, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "PDF",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }

                    Button(
                        onClick = onEscanearSyllabus,
                        shape = CircleShape,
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
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (ocrDisponible) "OCR" else "Pro",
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

@Composable
private fun DialogoFormularioAsignatura(
    asignatura: AsignaturaLore?,
    estadoInicialPorDefecto: String,
    guardando: Boolean,
    onGuardar: (String?, String, String, String, Long, String, String) -> Unit,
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
    var semestre by remember(asignatura?.id) { mutableStateOf(asignatura?.semestre?.ifBlank { semestreSugerido } ?: semestreSugerido) }
    var profesor by remember(asignatura?.id) { mutableStateOf(asignatura?.profesor.orEmpty()) }
    var colorHex by remember(asignatura?.id) { mutableLongStateOf(asignatura?.colorHex ?: ColoresAsignatura.paleta.first()) }
    var estado by remember(asignatura?.id) { mutableStateOf(asignatura?.estado ?: estadoInicialPorDefecto) }
    var notaFinal by remember(asignatura?.id) { mutableStateOf(asignatura?.notaFinal.orEmpty()) }
    var errorNombre by remember { mutableStateOf<String?>(null) }

    val filasColores = remember { ColoresAsignatura.paleta.chunked(4) }

    Dialog(onDismissRequest = onCerrar) {
        Card(
            modifier = Modifier.fillMaxWidth().imePadding(),
            shape = RoundedCornerShape(LoreRadios.Hero),
            colors = CardDefaults.cardColors(containerColor = colores.superficieElevada),
            border = BorderStroke(colores.bordeDestacadoDp.dp, colores.acentoOro)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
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
                    placeholder = { Text(loreTexto("Ej: Bases de Datos, Cálculo II...", "E.g.: Databases, Calculus II...")) },
                    isError = errorNombre != null,
                    supportingText = errorNombre?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                    shape = RoundedCornerShape(LoreRadios.Campo),
                    colors = loreTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = semestre,
                    onValueChange = { semestre = it.take(18) },
                    label = { Text(loreTexto("Semestre", "Term")) },
                    placeholder = { Text(semestreSugerido) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                    shape = RoundedCornerShape(LoreRadios.Campo),
                    colors = loreTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = profesor,
                    onValueChange = { profesor = it.take(50) },
                    label = { Text(loreTexto("Docente (opcional)", "Instructor (optional)")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    shape = RoundedCornerShape(LoreRadios.Campo),
                    colors = loreTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (estado == AsignaturaLore.ESTADO_CURSADA) {
                    OutlinedTextField(
                        value = notaFinal,
                        onValueChange = { notaFinal = it.take(10) },
                        label = { Text(loreTexto("Nota final (opcional)", "Final grade (optional)")) },
                        singleLine = true,
                        shape = RoundedCornerShape(LoreRadios.Campo),
                        colors = loreTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text(
                    text = loreTexto("Color de la asignatura:", "Subject color:"),
                    style = MaterialTheme.typography.labelMedium,
                    color = colores.textoPrincipal
                )

                // Grilla 2x4 centrada y respirable
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    filasColores.forEach { fila ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            fila.forEach { hex ->
                                val seleccionado = colorHex == hex
                                val tono = Color(hex)
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .then(
                                            if (seleccionado) Modifier.border(2.5.dp, tono, CircleShape)
                                            else Modifier
                                        )
                                        .padding(4.dp)
                                        .clip(CircleShape)
                                        .background(tono)
                                        .clickable { colorHex = hex },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (seleccionado) {
                                        Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onCerrar) {
                        Text(loreTexto("Cancelar", "Cancel"), color = colores.textoSecundario)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    LoreExpressivePrimaryButton(
                        texto = loreTexto("Guardar", "Save"),
                        enabled = !guardando,
                        cargando = guardando,
                        altura = 44.dp,
                        onClick = {
                            val limpio = nombre.trim()
                            if (limpio.length < 2) {
                                errorNombre = "Ingresa al menos 2 caracteres."
                                return@LoreExpressivePrimaryButton
                            }
                            onGuardar(asignatura?.id, limpio, semestre, profesor, colorHex, estado, notaFinal)
                        }
                    )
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
        shape = RoundedCornerShape(LoreRadios.Hero),
        containerColor = colores.superficieElevada,
        title = { Text(loreTexto("Ajustar misión", "Edit quest"), style = MaterialTheme.typography.titleLarge, color = colores.textoPrincipal) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = titulo,
                    onValueChange = { titulo = it },
                    label = { Text(loreTexto("Título *", "Title *")) },
                    singleLine = true,
                    shape = RoundedCornerShape(LoreRadios.Campo),
                    colors = loreTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = fecha,
                    onValueChange = { fecha = it },
                    label = { Text(loreTexto("Fecha (dd-m-aaaa) *", "Date (dd-m-yyyy) *")) },
                    singleLine = true,
                    shape = RoundedCornerShape(LoreRadios.Campo),
                    colors = loreTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                LoreConnectedButtonGroup(
                    opciones = opciones,
                    seleccionada = dificultad,
                    etiqueta = { it.substringBefore(" ") },
                    onSeleccionar = { dificultad = it },
                    colorActivoFondo = colores.primarioHero,
                    colorActivoTexto = colores.sobrePrimarioHero
                )
                OutlinedTextField(
                    value = descripcion,
                    onValueChange = { descripcion = it },
                    label = { Text(loreTexto("Descripción", "Description")) },
                    minLines = 2,
                    shape = RoundedCornerShape(LoreRadios.Campo),
                    colors = loreTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            LoreExpressivePrimaryButton(
                texto = loreTexto("Guardar", "Save"),
                altura = 44.dp,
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
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onCerrar) {
                Text(loreTexto("Cancelar", "Cancel"), color = colores.textoSecundario)
            }
        }
    )
}