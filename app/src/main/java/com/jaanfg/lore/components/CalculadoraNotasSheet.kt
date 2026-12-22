package com.jaanfg.lore.components

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jaanfg.lore.audio.EfectoSonidoLore
import com.jaanfg.lore.audio.LocalLoreFeedback
import com.jaanfg.lore.audio.PatronHapticoLore
import com.jaanfg.lore.model.IdiomaLore
import com.jaanfg.lore.screens.BarraProgresoLore
import com.jaanfg.lore.screens.loreTextFieldColors
import com.jaanfg.lore.ui.theme.*
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

private const val PREFS_CALC_NOTAS = "lore_calc_notas_v1"

private enum class ModoCalculadoraNotas {
    SIMPLE,
    PONDERADO,
    ESCALA
}

private enum class SistemaEscalaNotas(
    val min: Double,
    val aprobacion: Double,
    val max: Double,
    val etiquetaEs: String,
    val etiquetaEn: String
) {
    CHILE_1_7(1.0, 4.0, 7.0, "1.0 – 7.0", "1.0 – 7.0"),
    ESCALA_0_100(0.0, 60.0, 100.0, "0 – 100", "0 – 100")
}

internal data class FilaEvaluacionUi(
    val id: Int,
    val nombre: String,
    val notaTexto: String,
    val pesoTexto: String
)

internal data class EntradaEscalaNota(
    val puntaje: Double,
    val nota: Double,
    val aprobado: Boolean
)

/**
 * Permite consultar el promedio guardado de una asignatura desde las tarjetas de AsignaturasScreen.
 */
object CalculadoraNotasStore {
    fun obtenerPromedioGuardado(context: Context, claveId: String): String? {
        if (claveId.isBlank()) return null
        return runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_CALC_NOTAS, Context.MODE_PRIVATE)
            prefs.getString("prom_$claveId", null)?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    internal fun guardarEstadoAsignatura(
        context: Context,
        claveId: String,
        filas: List<FilaEvaluacionUi>,
        promedioResumen: String?
    ) {
        if (claveId.isBlank()) return
        runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_CALC_NOTAS, Context.MODE_PRIVATE)
            val serializado = filas.joinToString(";;") { fila ->
                val nom = fila.nombre.replace("|", " ").replace(";;", " ")
                val not = fila.notaTexto.replace("|", "").replace(";;", "")
                val pes = fila.pesoTexto.replace("|", "").replace(";;", "")
                "$nom|$not|$pes"
            }
            prefs.edit()
                .putString("filas_$claveId", serializado)
                .apply {
                    if (promedioResumen.isNullOrBlank()) remove("prom_$claveId")
                    else putString("prom_$claveId", promedioResumen)
                }
                .apply()
        }
    }

    internal fun cargarFilasAsignatura(context: Context, claveId: String): List<FilaEvaluacionUi>? {
        if (claveId.isBlank()) return null
        return runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_CALC_NOTAS, Context.MODE_PRIVATE)
            val raw = prefs.getString("filas_$claveId", null).orEmpty()
            if (raw.isBlank()) return null
            raw.split(";;").mapIndexedNotNull { idx, item ->
                val partes = item.split("|")
                if (partes.size >= 3) {
                    FilaEvaluacionUi(
                        id = idx + 1,
                        nombre = partes[0],
                        notaTexto = partes[1],
                        pesoTexto = partes[2]
                    )
                } else null
            }.takeIf { it.isNotEmpty() }
        }.getOrNull()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculadoraNotasSheet(
    clavePersistencia: String = "general",
    tituloAsignatura: String? = null,
    colorAcento: Color = LocalLoreColors.current.primario,
    onCambioResumen: () -> Unit = {},
    onCerrar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val esIngles = LocalLoreIdioma.current == IdiomaLore.INGLES
    val feedback = LocalLoreFeedback.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var modoActivo by remember { mutableStateOf(ModoCalculadoraNotas.PONDERADO) }
    var sistema by remember { mutableStateOf(SistemaEscalaNotas.CHILE_1_7) }

    val filasIniciales = remember(clavePersistencia, esIngles) {
        CalculadoraNotasStore.cargarFilasAsignatura(context, clavePersistencia) ?: listOf(
            FilaEvaluacionUi(1, if (esIngles) "Exam 1" else "Certamen 1", "", "25"),
            FilaEvaluacionUi(2, if (esIngles) "Exam 2" else "Certamen 2", "", "25"),
            FilaEvaluacionUi(3, if (esIngles) "Lab / Quiz" else "Control / Lab", "", "20")
        )
    }
    var filas by remember(clavePersistencia) { mutableStateOf(filasIniciales) }
    var siguienteId by remember(clavePersistencia) {
        mutableIntStateOf((filasIniciales.maxOfOrNull { it.id } ?: 3) + 1)
    }
    var metaAprobacionTexto by remember(sistema) {
        mutableStateOf(if (sistema == SistemaEscalaNotas.CHILE_1_7) "4.0" else "60")
    }

    // Estado del generador de Escala de Notas 1.0 - 7.0
    var puntajeMaxTexto by remember { mutableStateOf("40") }
    var exigenciaTexto by remember { mutableStateOf("60") }
    var usarMedioPunto by remember { mutableStateOf(false) }
    var puntajeBuscadoTexto by remember { mutableStateOf("") }

    // Cálculos en vivo para Promedio Simple y Ponderado
    val notasValidasSimple = remember(filas, sistema) {
        filas.mapNotNull { parsearNumeroDecimal(it.notaTexto)?.takeIf { n -> n in sistema.min..sistema.max } }
    }
    val promedioSimple = remember(notasValidasSimple) {
        if (notasValidasSimple.isEmpty()) null else notasValidasSimple.average()
    }

    val paresPonderados = remember(filas, sistema) {
        filas.mapNotNull { fila ->
            val nota = parsearNumeroDecimal(fila.notaTexto)?.takeIf { it in sistema.min..sistema.max }
            val peso = parsearNumeroDecimal(fila.pesoTexto)?.takeIf { it > 0.0 }
            if (nota != null && peso != null) nota to peso else null
        }
    }
    val pesoEvaluado = remember(paresPonderados) { paresPonderados.sumOf { it.second } }
    val pesoDeclaradoTotal = remember(filas) {
        filas.sumOf { parsearNumeroDecimal(it.pesoTexto)?.coerceAtLeast(0.0) ?: 0.0 }
    }
    val aporteAcumulado = remember(paresPonderados) {
        paresPonderados.sumOf { (nota, peso) -> nota * (peso / 100.0) }
    }
    val promedioPonderadoActual = remember(paresPonderados, pesoEvaluado) {
        if (pesoEvaluado <= 0.0) null else (aporteAcumulado / (pesoEvaluado / 100.0))
    }

    // Persistencia automática por asignatura
    LaunchedEffect(filas, promedioPonderadoActual, promedioSimple, modoActivo, sistema) {
        val promedioParaGuardar = when (modoActivo) {
            ModoCalculadoraNotas.SIMPLE -> promedioSimple
            else -> promedioPonderadoActual ?: promedioSimple
        }
        val resumenStr = promedioParaGuardar?.let { formatearNota(it, sistema) }
        CalculadoraNotasStore.guardarEstadoAsignatura(context, clavePersistencia, filas, resumenStr)
        onCambioResumen()
    }

    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = LoreRadios.Hero, topEnd = LoreRadios.Hero),
        containerColor = colores.fondo,
        contentColor = colores.textoPrincipal
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Cabecera
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(shape = CircleShape, color = colorAcento.copy(alpha = 0.16f)) {
                        Icon(
                            imageVector = Icons.Rounded.Calculate,
                            contentDescription = null,
                            tint = colorAcento,
                            modifier = Modifier.padding(9.dp).size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = loreTexto("Calculadora de Notas", "Grade Calculator"),
                            style = MaterialTheme.typography.titleLarge,
                            color = colores.textoPrincipal
                        )
                        Text(
                            text = tituloAsignatura?.takeIf { it.isNotBlank() }
                                ?: loreTexto("Promedio normal, ponderado y escala 1.0–7.0", "Simple, weighted average & 1.0–7.0 scale"),
                            style = MaterialTheme.typography.labelSmall,
                            color = colores.textoSecundario,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                FilledTonalIconButton(
                    onClick = onCerrar,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = colores.superficieSutil,
                        contentColor = colores.textoSecundario
                    ),
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(LoreIcons.Cerrar, loreTexto("Cerrar", "Close"), modifier = Modifier.size(18.dp))
                }
            }

            // Selector de modo M3 Expressive
            LoreConnectedButtonGroup(
                opciones = ModoCalculadoraNotas.entries,
                seleccionada = modoActivo,
                etiqueta = { modo ->
                    when (modo) {
                        ModoCalculadoraNotas.SIMPLE -> if (esIngles) "Simple" else "Normal"
                        ModoCalculadoraNotas.PONDERADO -> if (esIngles) "Weighted %" else "Porcentaje %"
                        ModoCalculadoraNotas.ESCALA -> if (esIngles) "Scale" else "Escala"
                    }
                },
                onSeleccionar = {
                    feedback.vibrar(PatronHapticoLore.LIGERO)
                    modoActivo = it
                },
                colorActivoFondo = colores.primarioHero,
                colorActivoTexto = colores.sobrePrimarioHero
            )

            when (modoActivo) {
                ModoCalculadoraNotas.SIMPLE -> {
                    SeccionPromedioNormal(
                        sistema = sistema,
                        onCambiarSistema = { sistema = it },
                        filas = filas,
                        promedio = promedioSimple,
                        metaTexto = metaAprobacionTexto,
                        onCambiarMeta = { metaAprobacionTexto = it },
                        onActualizarFila = { editada ->
                            filas = filas.map { if (it.id == editada.id) editada else it }
                        },
                        onEliminarFila = { id ->
                            if (filas.size > 1) filas = filas.filterNot { it.id == id }
                        },
                        onAgregarFila = {
                            feedback.vibrar(PatronHapticoLore.LIGERO)
                            val n = filas.size + 1
                            filas = filas + FilaEvaluacionUi(
                                id = siguienteId++,
                                nombre = if (esIngles) "Grade $n" else "Nota $n",
                                notaTexto = "",
                                pesoTexto = "20"
                            )
                        },
                        onLimpiar = {
                            filas = listOf(
                                FilaEvaluacionUi(siguienteId++, if (esIngles) "Grade 1" else "Nota 1", "", "25"),
                                FilaEvaluacionUi(siguienteId++, if (esIngles) "Grade 2" else "Nota 2", "", "25")
                            )
                        },
                        esIngles = esIngles
                    )
                }

                ModoCalculadoraNotas.PONDERADO -> {
                    SeccionPromedioPonderado(
                        sistema = sistema,
                        onCambiarSistema = { sistema = it },
                        filas = filas,
                        promedioActual = promedioPonderadoActual,
                        aporteAcumulado = aporteAcumulado,
                        pesoEvaluado = pesoEvaluado,
                        pesoDeclaradoTotal = pesoDeclaradoTotal,
                        metaTexto = metaAprobacionTexto,
                        onCambiarMeta = { metaAprobacionTexto = it },
                        onActualizarFila = { editada ->
                            filas = filas.map { if (it.id == editada.id) editada else it }
                        },
                        onEliminarFila = { id ->
                            if (filas.size > 1) filas = filas.filterNot { it.id == id }
                        },
                        onAgregarFila = {
                            feedback.vibrar(PatronHapticoLore.LIGERO)
                            val n = filas.size + 1
                            val restante = (100.0 - pesoDeclaradoTotal).coerceIn(5.0, 50.0).toInt()
                            filas = filas + FilaEvaluacionUi(
                                id = siguienteId++,
                                nombre = if (esIngles) "Eval $n" else "Evaluación $n",
                                notaTexto = "",
                                pesoTexto = "$restante"
                            )
                        },
                        onLimpiar = {
                            filas = listOf(
                                FilaEvaluacionUi(siguienteId++, if (esIngles) "Exam 1" else "Certamen 1", "", "30"),
                                FilaEvaluacionUi(siguienteId++, if (esIngles) "Exam 2" else "Certamen 2", "", "30"),
                                FilaEvaluacionUi(siguienteId++, if (esIngles) "Final Exam" else "Examen / Lab", "", "40")
                            )
                        },
                        esIngles = esIngles
                    )
                }

                ModoCalculadoraNotas.ESCALA -> {
                    SeccionEscalaNotasChile(
                        puntajeMaxTexto = puntajeMaxTexto,
                        onCambiarPuntajeMax = { puntajeMaxTexto = it },
                        exigenciaTexto = exigenciaTexto,
                        onCambiarExigencia = { exigenciaTexto = it },
                        usarMedioPunto = usarMedioPunto,
                        onCambiarMedioPunto = { usarMedioPunto = it },
                        puntajeBuscadoTexto = puntajeBuscadoTexto,
                        onCambiarPuntajeBuscado = { puntajeBuscadoTexto = it },
                        esIngles = esIngles
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectorSistemaNotasRow(
    sistema: SistemaEscalaNotas,
    onCambiar: (SistemaEscalaNotas) -> Unit,
    esIngles: Boolean
) {
    val colores = LocalLoreColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = loreTexto("Escala:", "Scale:"),
            style = MaterialTheme.typography.labelMedium,
            color = colores.textoSecundario
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SistemaEscalaNotas.entries.forEach { opcion ->
                val activa = opcion == sistema
                Surface(
                    onClick = { onCambiar(opcion) },
                    shape = CircleShape,
                    color = if (activa) colores.primarioSuave else colores.superficieSutil,
                    border = BorderStroke(
                        1.2.dp,
                        if (activa) colores.primario else colores.borde.copy(alpha = 0.65f)
                    )
                ) {
                    Text(
                        text = if (esIngles) opcion.etiquetaEn else opcion.etiquetaEs,
                        style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                        fontWeight = if (activa) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (activa) colores.primario else colores.textoSecundario,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SeccionPromedioNormal(
    sistema: SistemaEscalaNotas,
    onCambiarSistema: (SistemaEscalaNotas) -> Unit,
    filas: List<FilaEvaluacionUi>,
    promedio: Double?,
    metaTexto: String,
    onCambiarMeta: (String) -> Unit,
    onActualizarFila: (FilaEvaluacionUi) -> Unit,
    onEliminarFila: (Int) -> Unit,
    onAgregarFila: () -> Unit,
    onLimpiar: () -> Unit,
    esIngles: Boolean
) {
    val colores = LocalLoreColors.current
    val meta = parsearNumeroDecimal(metaTexto)?.coerceIn(sistema.min, sistema.max) ?: sistema.aprobacion
    val cantidadValidas = filas.count { parsearNumeroDecimal(it.notaTexto)?.let { n -> n in sistema.min..sistema.max } == true }
    val sumaActual = filas.mapNotNull { parsearNumeroDecimal(it.notaTexto)?.takeIf { n -> n in sistema.min..sistema.max } }.sum()
    val notaSiguienteNecesaria = if (cantidadValidas > 0) {
        meta * (cantidadValidas + 1) - sumaActual
    } else null

    SelectorSistemaNotasRow(sistema = sistema, onCambiar = onCambiarSistema, esIngles = esIngles)

    // Tarjeta Hero de resultado
    val aprobado = promedio != null && promedio >= meta
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(LoreRadios.Hero))
            .background(
                Brush.linearGradient(
                    when {
                        promedio == null -> listOf(colores.primarioHero, colores.primarioHeroFin)
                        aprobado -> listOf(colores.grimorio, colores.primarioHeroFin)
                        else -> listOf(colores.rachaLlama, colores.combate)
                    }
                )
            )
            .border(1.4.dp, colores.acentoOro.copy(alpha = 0.7f), RoundedCornerShape(LoreRadios.Hero))
            .padding(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = loreTexto("PROMEDIO SIMPLE", "SIMPLE AVERAGE"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Text(
                        text = promedio?.let { formatearNota(it, sistema) } ?: "--",
                        style = MaterialTheme.typography.displaySmall.conNumerosTabulares(),
                        color = Color.White
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.18f)
                ) {
                    Text(
                        text = when {
                            promedio == null -> loreTexto("Ingresa notas", "Enter grades")
                            aprobado -> loreTexto("Aprobando ✓", "Passing ✓")
                            else -> loreTexto("Bajo meta", "Below target")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            if (notaSiguienteNecesaria != null) {
                val textoMeta = formatearNota(meta, sistema)
                val mensajeSimulador = when {
                    notaSiguienteNecesaria <= sistema.min -> loreTexto(
                        "¡Colchón seguro! Incluso con ${formatearNota(sistema.min, sistema)} en tu próxima nota te mantienes sobre $textoMeta.",
                        "Safe margin! Even with ${formatearNota(sistema.min, sistema)} next, you stay above $textoMeta."
                    )
                    notaSiguienteNecesaria <= sistema.max -> loreTexto(
                        "Para quedar en $textoMeta tras la próxima nota necesitas un ${formatearNota(notaSiguienteNecesaria, sistema)}.",
                        "To reach $textoMeta on your next grade, you need ${formatearNota(notaSiguienteNecesaria, sistema)}."
                    )
                    else -> loreTexto(
                        "Necesitarías ${formatearNota(notaSiguienteNecesaria, sistema)} en la siguiente nota (supera el máximo ${formatearNota(sistema.max, sistema)}).",
                        "You would need ${formatearNota(notaSiguienteNecesaria, sistema)} next (above max ${formatearNota(sistema.max, sistema)})."
                    )
                }
                Text(
                    text = mensajeSimulador,
                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                    color = Color.White.copy(alpha = 0.92f)
                )
            }
        }
    }

    // Meta objetivo rápida
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = loreTexto("Nota objetivo:", "Target grade:"),
            style = MaterialTheme.typography.labelMedium,
            color = colores.textoPrincipal
        )
        val presets = if (sistema == SistemaEscalaNotas.CHILE_1_7) listOf("4.0", "5.0", "5.5", "6.0") else listOf("60", "75", "85", "90")
        Row(
            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            presets.forEach { preset ->
                val activa = metaTexto == preset
                Surface(
                    onClick = { onCambiarMeta(preset) },
                    shape = CircleShape,
                    color = if (activa) colores.acentoOro else colores.superficieSutil
                ) {
                    Text(
                        text = preset,
                        style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                        fontWeight = FontWeight.ExtraBold,
                        color = if (activa) colores.sobreAcentoOro else colores.textoSecundario,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }

    // Lista de notas simples
    LoreExpressiveCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            filas.forEach { fila ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = fila.nombre,
                        onValueChange = { onActualizarFila(fila.copy(nombre = it.take(24))) },
                        label = { Text(loreTexto("Evaluación", "Item")) },
                        singleLine = true,
                        shape = RoundedCornerShape(LoreRadios.Campo),
                        colors = loreTextFieldColors(),
                        modifier = Modifier.weight(1.3f)
                    )
                    OutlinedTextField(
                        value = fila.notaTexto,
                        onValueChange = { entrada ->
                            val limpio = limpiarEntradaDecimal(entrada)
                            onActualizarFila(fila.copy(notaTexto = limpio))
                        },
                        label = { Text(loreTexto("Nota", "Grade")) },
                        placeholder = { Text(if (sistema == SistemaEscalaNotas.CHILE_1_7) "5.5" else "80") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                        textStyle = MaterialTheme.typography.bodyMedium.conNumerosTabulares(),
                        shape = RoundedCornerShape(LoreRadios.Campo),
                        colors = loreTextFieldColors(),
                        modifier = Modifier.weight(0.85f)
                    )
                    IconButton(
                        onClick = { onEliminarFila(fila.id) },
                        enabled = filas.size > 1,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = loreTexto("Quitar", "Remove"),
                            tint = if (filas.size > 1) colores.error else colores.textoSecundario.copy(alpha = 0.35f)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LoreExpressiveTonalButton(
                    texto = loreTexto("Agregar nota", "Add grade"),
                    colorFondo = colores.primarioSuave,
                    colorContenido = colores.primario,
                    colorBorde = colores.primario.copy(alpha = 0.4f),
                    altura = 44.dp,
                    leadingContent = { Icon(Icons.Rounded.Add, null, tint = colores.primario, modifier = Modifier.size(18.dp)) },
                    onClick = onAgregarFila,
                    modifier = Modifier.weight(1f)
                )
                FilledTonalIconButton(
                    onClick = onLimpiar,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = colores.superficieSutil,
                        contentColor = colores.textoSecundario
                    ),
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, loreTexto("Reiniciar", "Reset"))
                }
            }
        }
    }
}

@Composable
private fun SeccionPromedioPonderado(
    sistema: SistemaEscalaNotas,
    onCambiarSistema: (SistemaEscalaNotas) -> Unit,
    filas: List<FilaEvaluacionUi>,
    promedioActual: Double?,
    aporteAcumulado: Double,
    pesoEvaluado: Double,
    pesoDeclaradoTotal: Double,
    metaTexto: String,
    onCambiarMeta: (String) -> Unit,
    onActualizarFila: (FilaEvaluacionUi) -> Unit,
    onEliminarFila: (Int) -> Unit,
    onAgregarFila: () -> Unit,
    onLimpiar: () -> Unit,
    esIngles: Boolean
) {
    val colores = LocalLoreColors.current
    val meta = parsearNumeroDecimal(metaTexto)?.coerceIn(sistema.min, sistema.max) ?: sistema.aprobacion
    val porcentajeRestante = (100.0 - pesoEvaluado).coerceAtLeast(0.0)
    val excedeCien = pesoEvaluado > 100.01 || pesoDeclaradoTotal > 100.01

    val notaNecesariaRestante = remember(aporteAcumulado, porcentajeRestante, meta, pesoEvaluado) {
        if (pesoEvaluado <= 0.0 || porcentajeRestante <= 0.01) null
        else (meta - aporteAcumulado) / (porcentajeRestante / 100.0)
    }

    SelectorSistemaNotasRow(sistema = sistema, onCambiar = onCambiarSistema, esIngles = esIngles)

    // Tarjeta Hero de Promedio Ponderado + "¿Qué nota necesito?"
    val yaAprobadoDefinitivo = aporteAcumulado >= meta - 0.001
    val aprobadoActual = promedioActual != null && promedioActual >= meta

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(LoreRadios.Hero))
            .background(
                Brush.linearGradient(
                    when {
                        promedioActual == null -> listOf(colores.primarioHero, colores.primarioHeroFin)
                        yaAprobadoDefinitivo || aprobadoActual -> listOf(colores.grimorio, colores.primarioHeroFin)
                        else -> listOf(colores.rachaLlama, colores.combate)
                    }
                )
            )
            .border(1.4.dp, colores.acentoOro.copy(alpha = 0.75f), RoundedCornerShape(LoreRadios.Hero))
            .padding(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = loreTexto("PROMEDIO PONDERADO", "WEIGHTED AVERAGE"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Text(
                        text = promedioActual?.let { formatearNota(it, sistema) } ?: "--",
                        style = MaterialTheme.typography.displaySmall.conNumerosTabulares(),
                        color = Color.White
                    )
                }

                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.18f)) {
                        Text(
                            text = "${pesoEvaluado.toInt()}% / 100%",
                            style = MaterialTheme.typography.labelMedium.conNumerosTabulares(),
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                        )
                    }
                    if (pesoEvaluado > 0.0) {
                        Text(
                            text = loreTexto(
                                "Acumulado: ${formatearNota(aporteAcumulado, sistema)}",
                                "Accumulated: ${formatearNota(aporteAcumulado, sistema)}"
                            ),
                            style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                            color = Color.White.copy(alpha = 0.90f)
                        )
                    }
                }
            }

            BarraProgresoLore(
                progreso = (pesoEvaluado / 100.0).toFloat().coerceIn(0f, 1f),
                alto = 7.dp,
                colorIndicador = colores.acentoOro,
                colorRiel = Color.White.copy(alpha = 0.24f)
            )

            // Mensaje clave de "Nota que necesito para aprobar"
            if (pesoEvaluado > 0.0 && !excedeCien) {
                Surface(
                    shape = RoundedCornerShape(LoreRadios.Campo),
                    color = Color.Black.copy(alpha = 0.22f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val textoMeta = formatearNota(meta, sistema)
                    val mensaje = when {
                        porcentajeRestante <= 0.01 -> {
                            if (aprobadoActual) {
                                loreTexto("¡100% evaluado! Ramo aprobado con ${formatearNota(promedioActual ?: 0.0, sistema)}.", "100% graded! Passed with ${formatearNota(promedioActual ?: 0.0, sistema)}.")
                            } else {
                                loreTexto("100% evaluado con promedio ${formatearNota(promedioActual ?: 0.0, sistema)} (meta $textoMeta).", "100% graded with ${formatearNota(promedioActual ?: 0.0, sistema)} (target $textoMeta).")
                            }
                        }
                        notaNecesariaRestante != null && notaNecesariaRestante <= sistema.min -> {
                            loreTexto(
                                "¡Ramo asegurado! Ya cumples el $textoMeta incluso con ${formatearNota(sistema.min, sistema)} en el ${porcentajeRestante.toInt()}% restante.",
                                "Secured! You already reach $textoMeta even with ${formatearNota(sistema.min, sistema)} on the remaining ${porcentajeRestante.toInt()}%."
                            )
                        }
                        notaNecesariaRestante != null && notaNecesariaRestante <= sistema.max -> {
                            loreTexto(
                                "Necesitas un ${formatearNota(notaNecesariaRestante, sistema)} en el ${porcentajeRestante.toInt()}% restante para lograr $textoMeta.",
                                "You need ${formatearNota(notaNecesariaRestante, sistema)} on the remaining ${porcentajeRestante.toInt()}% to reach $textoMeta."
                            )
                        }
                        else -> {
                            val maxAlcanzable = aporteAcumulado + sistema.max * (porcentajeRestante / 100.0)
                            loreTexto(
                                "Con ${formatearNota(sistema.max, sistema)} en el ${porcentajeRestante.toInt()}% restante alcanzas ${formatearNota(maxAlcanzable, sistema)} (no alcanza $textoMeta sin examen).",
                                "With ${formatearNota(sistema.max, sistema)} on the remaining ${porcentajeRestante.toInt()}% you reach ${formatearNota(maxAlcanzable, sistema)}."
                            )
                        }
                    }
                    Text(
                        text = mensaje,
                        style = MaterialTheme.typography.labelMedium.conNumerosTabulares(),
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }

    if (excedeCien) {
        Surface(
            shape = RoundedCornerShape(LoreRadios.Campo),
            color = colores.errorSuave,
            border = BorderStroke(1.dp, colores.error),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = loreTexto(
                    "La suma de porcentajes (${pesoDeclaradoTotal.toInt()}%) supera el 100%. Ajusta los pesos.",
                    "Total weights (${pesoDeclaradoTotal.toInt()}%) exceed 100%. Adjust percentages."
                ),
                style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                fontWeight = FontWeight.Bold,
                color = colores.error,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
            )
        }
    }

    // Meta objetivo rápida
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = loreTexto("Aprobar / Meta:", "Target:"),
            style = MaterialTheme.typography.labelMedium,
            color = colores.textoPrincipal
        )
        val presets = if (sistema == SistemaEscalaNotas.CHILE_1_7) listOf("4.0", "5.0", "5.5", "6.0") else listOf("60", "75", "85", "90")
        Row(
            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            presets.forEach { preset ->
                val activa = metaTexto == preset
                Surface(
                    onClick = { onCambiarMeta(preset) },
                    shape = CircleShape,
                    color = if (activa) colores.acentoOro else colores.superficieSutil
                ) {
                    Text(
                        text = preset,
                        style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                        fontWeight = FontWeight.ExtraBold,
                        color = if (activa) colores.sobreAcentoOro else colores.textoSecundario,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }

    // Tabla editable de evaluaciones ponderadas
    LoreExpressiveCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            filas.forEach { fila ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = fila.nombre,
                        onValueChange = { onActualizarFila(fila.copy(nombre = it.take(22))) },
                        label = { Text(loreTexto("Eval.", "Item")) },
                        singleLine = true,
                        shape = RoundedCornerShape(LoreRadios.Campo),
                        colors = loreTextFieldColors(),
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = fila.notaTexto,
                        onValueChange = { onActualizarFila(fila.copy(notaTexto = limpiarEntradaDecimal(it))) },
                        label = { Text(loreTexto("Nota", "Grade")) },
                        placeholder = { Text(if (sistema == SistemaEscalaNotas.CHILE_1_7) "5.2" else "82") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                        textStyle = MaterialTheme.typography.bodyMedium.conNumerosTabulares(),
                        shape = RoundedCornerShape(LoreRadios.Campo),
                        colors = loreTextFieldColors(),
                        modifier = Modifier.weight(0.75f)
                    )
                    OutlinedTextField(
                        value = fila.pesoTexto,
                        onValueChange = { entrada ->
                            val limpio = entrada.filter { it.isDigit() }.take(3)
                            onActualizarFila(fila.copy(pesoTexto = limpio))
                        },
                        label = { Text("%") },
                        placeholder = { Text("25") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                        textStyle = MaterialTheme.typography.bodyMedium.conNumerosTabulares(),
                        shape = RoundedCornerShape(LoreRadios.Campo),
                        colors = loreTextFieldColors(),
                        modifier = Modifier.weight(0.62f)
                    )
                    IconButton(
                        onClick = { onEliminarFila(fila.id) },
                        enabled = filas.size > 1,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = loreTexto("Quitar", "Remove"),
                            tint = if (filas.size > 1) colores.error else colores.textoSecundario.copy(alpha = 0.35f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LoreExpressiveTonalButton(
                    texto = loreTexto("Añadir evaluación", "Add evaluation"),
                    colorFondo = colores.primarioSuave,
                    colorContenido = colores.primario,
                    colorBorde = colores.primario.copy(alpha = 0.4f),
                    altura = 44.dp,
                    leadingContent = { Icon(Icons.Rounded.Add, null, tint = colores.primario, modifier = Modifier.size(18.dp)) },
                    onClick = onAgregarFila,
                    modifier = Modifier.weight(1f)
                )
                FilledTonalIconButton(
                    onClick = onLimpiar,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = colores.superficieSutil,
                        contentColor = colores.textoSecundario
                    ),
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, loreTexto("Reiniciar", "Reset"))
                }
            }
        }
    }
}

@Composable
private fun SeccionEscalaNotasChile(
    puntajeMaxTexto: String,
    onCambiarPuntajeMax: (String) -> Unit,
    exigenciaTexto: String,
    onCambiarExigencia: (String) -> Unit,
    usarMedioPunto: Boolean,
    onCambiarMedioPunto: (Boolean) -> Unit,
    puntajeBuscadoTexto: String,
    onCambiarPuntajeBuscado: (String) -> Unit,
    esIngles: Boolean
) {
    val colores = LocalLoreColors.current
    val feedback = LocalLoreFeedback.current

    val puntajeMax = (parsearNumeroDecimal(puntajeMaxTexto) ?: 40.0).coerceIn(1.0, 500.0)
    val exigencia = (parsearNumeroDecimal(exigenciaTexto) ?: 60.0).coerceIn(10.0, 95.0)
    val puntajeCorte = puntajeMax * (exigencia / 100.0)

    val puntajeBuscado = parsearNumeroDecimal(puntajeBuscadoTexto)?.takeIf { it in 0.0..puntajeMax }
    val notaBuscada = remember(puntajeBuscado, puntajeMax, exigencia) {
        puntajeBuscado?.let { calcularNotaEscalaChilena(it, puntajeMax, exigencia) }
    }

    val tablaEscala = remember(puntajeMax, exigencia, usarMedioPunto) {
        val paso = if (usarMedioPunto && puntajeMax <= 120.0) 0.5 else 1.0
        val lista = mutableListOf<EntradaEscalaNota>()
        var p = 0.0
        while (p <= puntajeMax + 0.0001) {
            val puntajeSeguro = p.coerceAtMost(puntajeMax)
            val nota = calcularNotaEscalaChilena(puntajeSeguro, puntajeMax, exigencia)
            lista.add(
                EntradaEscalaNota(
                    puntaje = puntajeSeguro,
                    nota = nota,
                    aprobado = nota >= 4.0
                )
            )
            p += paso
        }
        lista
    }

    // Configuración de la escala
    LoreExpressiveCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = puntajeMaxTexto,
                    onValueChange = { onCambiarPuntajeMax(it.filter { c -> c.isDigit() }.take(3)) },
                    label = { Text(loreTexto("Puntaje máx.", "Max points")) },
                    placeholder = { Text("40") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    textStyle = MaterialTheme.typography.bodyMedium.conNumerosTabulares(),
                    shape = RoundedCornerShape(LoreRadios.Campo),
                    colors = loreTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = exigenciaTexto,
                    onValueChange = { onCambiarExigencia(it.filter { c -> c.isDigit() }.take(2)) },
                    label = { Text(loreTexto("Exigencia %", "Pass %")) },
                    placeholder = { Text("60") },
                    suffix = { Text("%", color = colores.textoSecundario) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    textStyle = MaterialTheme.typography.bodyMedium.conNumerosTabulares(),
                    shape = RoundedCornerShape(LoreRadios.Campo),
                    colors = loreTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }

            // Presets de exigencia y puntaje
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("50", "60", "70").forEach { ex ->
                        val activa = exigenciaTexto == ex
                        Surface(
                            onClick = {
                                feedback.vibrar(PatronHapticoLore.LIGERO)
                                onCambiarExigencia(ex)
                            },
                            shape = CircleShape,
                            color = if (activa) colores.primarioHero else colores.superficieSutil
                        ) {
                            Text(
                                text = "$ex%",
                                style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                fontWeight = FontWeight.ExtraBold,
                                color = if (activa) colores.sobrePrimarioHero else colores.textoSecundario,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                FilterChip(
                    selected = usarMedioPunto,
                    onClick = {
                        feedback.vibrar(PatronHapticoLore.LIGERO)
                        onCambiarMedioPunto(!usarMedioPunto)
                    },
                    shape = CircleShape,
                    label = {
                        Text(
                            text = loreTexto("Paso 0.5", "0.5 step"),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                )
            }

            // Buscador rápido: "¿Qué nota es mi puntaje?"
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = puntajeBuscadoTexto,
                    onValueChange = { onCambiarPuntajeBuscado(limpiarEntradaDecimal(it)) },
                    label = { Text(loreTexto("Tu puntaje (opcional)", "Your score (optional)")) },
                    placeholder = { Text(String.format(Locale.US, "%.0f", puntajeCorte)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    textStyle = MaterialTheme.typography.bodyMedium.conNumerosTabulares(),
                    shape = RoundedCornerShape(LoreRadios.Campo),
                    colors = loreTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )

                Surface(
                    shape = RoundedCornerShape(LoreRadios.Campo),
                    color = when {
                        notaBuscada == null -> colores.superficieSutil
                        notaBuscada >= 4.0 -> colores.grimorioSuave
                        else -> colores.errorSuave
                    },
                    border = BorderStroke(
                        1.4.dp,
                        when {
                            notaBuscada == null -> colores.borde
                            notaBuscada >= 4.0 -> colores.grimorio
                            else -> colores.error
                        }
                    ),
                    modifier = Modifier.padding(top = 6.dp).height(54.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = notaBuscada?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
                            style = MaterialTheme.typography.titleLarge.conNumerosTabulares(),
                            fontWeight = FontWeight.ExtraBold,
                            color = when {
                                notaBuscada == null -> colores.textoSecundario
                                notaBuscada >= 4.0 -> colores.grimorio
                                else -> colores.error
                            }
                        )
                        Text(
                            text = loreTexto("Nota", "Grade"),
                            style = MaterialTheme.typography.labelSmall,
                            color = colores.textoSecundario
                        )
                    }
                }
            }

            // Resumen de puntaje de corte (4.0)
            Surface(
                shape = RoundedCornerShape(LoreRadios.Chip),
                color = colores.acentoOroSuave,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = loreTexto(
                        "Corte para 4.0 (${exigencia.toInt()}%): ${formatearPuntaje(puntajeCorte)} de ${formatearPuntaje(puntajeMax)} pts",
                        "Pass 4.0 cutoff (${exigencia.toInt()}%): ${formatearPuntaje(puntajeCorte)} / ${formatearPuntaje(puntajeMax)} pts"
                    ),
                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                    fontWeight = FontWeight.ExtraBold,
                    color = colores.textoPrincipal,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
        }
    }

    // Tabla en 2 columnas (fácil de escanear en celular)
    LoreExpressiveCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = loreTexto("Tabla de Escala 1.0 – 7.0", "Grade Scale Table 1.0 – 7.0"),
                    style = MaterialTheme.typography.titleSmall,
                    color = colores.textoPrincipal
                )
                Text(
                    text = "${tablaEscala.size} ${if (esIngles) "rows" else "valores"}",
                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                    color = colores.textoSecundario
                )
            }

            val pares = remember(tablaEscala) { tablaEscala.chunked(2) }
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                pares.forEach { par ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        par.forEach { entrada ->
                            val esCorte = abs(entrada.nota - 4.0) < 0.05
                            val esBuscado = puntajeBuscado != null && abs(entrada.puntaje - puntajeBuscado) < 0.25
                            CeldaEscalaNota(
                                entrada = entrada,
                                esCorte = esCorte,
                                esBuscado = esBuscado,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (par.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CeldaEscalaNota(
    entrada: EntradaEscalaNota,
    esCorte: Boolean,
    esBuscado: Boolean,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    val fondo = when {
        esBuscado -> colores.primarioSuave
        esCorte -> colores.acentoOroSuave
        entrada.aprobado -> colores.grimorioSuave.copy(alpha = 0.55f)
        else -> colores.superficieSutil
    }
    val borde = when {
        esBuscado -> BorderStroke(1.6.dp, colores.primario)
        esCorte -> BorderStroke(1.4.dp, colores.acentoOro)
        else -> null
    }
    val colorNota = when {
        esBuscado -> colores.primario
        entrada.aprobado -> colores.grimorio
        else -> colores.error
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(LoreRadios.Chip),
        color = fondo,
        border = borde
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${formatearPuntaje(entrada.puntaje)} pts",
                style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                color = colores.textoSecundario
            )
            Text(
                text = String.format(Locale.US, "%.1f", entrada.nota),
                style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                fontWeight = FontWeight.ExtraBold,
                color = colorNota
            )
        }
    }
}

private fun calcularNotaEscalaChilena(
    puntaje: Double,
    puntajeMax: Double,
    exigenciaPct: Double,
    notaMin: Double = 1.0,
    notaAprob: Double = 4.0,
    notaMax: Double = 7.0
): Double {
    val p = puntaje.coerceIn(0.0, puntajeMax)
    val pCorte = puntajeMax * (exigenciaPct / 100.0)
    val cruda = if (p < pCorte) {
        notaMin + (notaAprob - notaMin) * (p / pCorte)
    } else {
        notaAprob + (notaMax - notaAprob) * ((p - pCorte) / (puntajeMax - pCorte))
    }
    return (round(cruda * 10.0) / 10.0).coerceIn(notaMin, notaMax)
}

private fun limpiarEntradaDecimal(entrada: String): String {
    val normalizada = entrada.replace(',', '.')
    var puntoVisto = false
    return buildString {
        for (c in normalizada) {
            when {
                c.isDigit() -> append(c)
                c == '.' && !puntoVisto -> {
                    puntoVisto = true
                    append(c)
                }
            }
            if (length >= 5) break
        }
    }
}

private fun parsearNumeroDecimal(texto: String): Double? {
    val limpio = texto.trim().replace(',', '.')
    return limpio.toDoubleOrNull()
}

private fun formatearNota(valor: Double, sistema: SistemaEscalaNotas): String {
    return if (sistema == SistemaEscalaNotas.CHILE_1_7) {
        String.format(Locale.US, "%.1f", valor)
    } else {
        String.format(Locale.US, "%.1f", valor)
    }
}

private fun formatearPuntaje(valor: Double): String {
    return if (abs(valor - round(valor)) < 0.01) {
        "${round(valor).toInt()}"
    } else {
        String.format(Locale.US, "%.1f", valor)
    }
}