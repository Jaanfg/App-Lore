package com.jaanfg.lore.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.jaanfg.lore.model.PropuestaMisionSyllabus
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlin.math.roundToInt

data class ResultadoAnalisisSyllabus(
    val rutaLocal: String,
    val nombreArchivo: String,
    val propuestas: List<PropuestaMisionSyllabus>,
    val sinTextoLegible: Boolean,
    val usoOcr: Boolean = false
)

object SyllabusParserHelper {

    private val localeChile: Locale = Locale.Builder().setLanguage("es").setRegion("CL").build()
    private val zonaChile: TimeZone = TimeZone.getTimeZone("America/Santiago")

    private val MESES_ES = mapOf(
        "enero" to 1, "ene" to 1,
        "febrero" to 2, "feb" to 2,
        "marzo" to 3, "mar" to 3,
        "abril" to 4, "abr" to 4,
        "mayo" to 5, "may" to 5,
        "junio" to 6, "jun" to 6,
        "julio" to 7, "jul" to 7,
        "agosto" to 8, "ago" to 8,
        "septiembre" to 9, "setiembre" to 9, "sep" to 9, "sept" to 9,
        "octubre" to 10, "oct" to 10,
        "noviembre" to 11, "nov" to 11,
        "diciembre" to 12, "dic" to 12
    )

    private val MESES_EN = mapOf(
        "january" to 1, "jan" to 1,
        "february" to 2, "feb" to 2,
        "march" to 3, "mar" to 3,
        "april" to 4, "apr" to 4,
        "may" to 5,
        "june" to 6, "jun" to 6,
        "july" to 7, "jul" to 7,
        "august" to 8, "aug" to 8,
        "september" to 9, "sep" to 9, "sept" to 9,
        "october" to 10, "oct" to 10,
        "november" to 11, "nov" to 11,
        "december" to 12, "dec" to 12
    )

    private val REGEX_FECHA_NUM = Regex(
        "\\b(0?[1-9]|[12]\\d|3[01])[/\\-.](0?[1-9]|1[0-2])(?:[/\\-.](20\\d{2}|\\d{2}))?\\b"
    )

    private val REGEX_FECHA_ES = Regex(
        "(?i)\\b(0?[1-9]|[12]\\d|3[01])\\s+(?:de\\s+)?(enero|febrero|marzo|abril|mayo|junio|julio|agosto|septiembre|setiembre|octubre|noviembre|diciembre|ene|feb|mar|abr|may|jun|jul|ago|sept|sep|oct|nov|dic)\\.?(?:\\s+(?:de\\s+|del\\s+)?(20\\d{2}))?\\b"
    )

    private val REGEX_FECHA_EN = Regex(
        "(?i)\\b(january|february|march|april|may|june|july|august|september|october|november|december|jan|feb|mar|apr|jun|jul|aug|sept|sep|oct|nov|dec)\\.?\\s+(0?[1-9]|[12]\\d|3[01])(?:st|nd|rd|th)?(?:,?\\s+(20\\d{2}))?\\b"
    )

    private val REGEX_PORCENTAJE = Regex("(\\d{1,3})\\s*%")

    private val PALABRAS_ORO = listOf(
        "examen", "certamen", "solemne", "global", "proyecto final",
        "entrega final", "defensa", "tesis", "evaluación final",
        "evaluacion final", "final exam", "midterm", "capstone"
    )

    private val PALABRAS_PLATA = listOf(
        "prueba", "control", "parcial", "ensayo", "informe", "laboratorio",
        "lab", "taller", "exposición", "exposicion", "presentación",
        "presentacion", "seminario", "trabajo", "evaluación", "evaluacion",
        "caso", "quiz", "paper", "report", "proyecto", "entrega"
    )

    private val PALABRAS_BRONCE = listOf(
        "tarea", "guía", "guia", "lectura", "actividad", "foro", "avance",
        "ejercicio", "práctica", "practica", "homework", "reading", "assignment"
    )

    private val TODAS_PALABRAS_EVAL = PALABRAS_ORO + PALABRAS_PLATA + PALABRAS_BRONCE

    private data class FechaDetectada(
        val dia: Int,
        val mes: Int,
        val anio: Int,
        val textoOriginal: String
    ) {
        fun aFormatoLore(): String = String.format(localeChile, "%02d-%d-%04d", dia, mes, anio)
        fun claveOrden(): Int = anio * 10_000 + mes * 100 + dia
    }

    suspend fun importarYAnalizarSyllabus(
        context: Context,
        uid: String,
        nombreAsignatura: String,
        uri: Uri,
        onProgreso: (Int) -> Unit = {}
    ): Result<ResultadoAnalisisSyllabus> = withContext(Dispatchers.IO) {
        var ultimo = -1
        suspend fun reportar(p: Int) {
            val seguro = p.coerceIn(0, 100)
            if (seguro != ultimo) {
                ultimo = seguro
                withContext(Dispatchers.Main) { onProgreso(seguro) }
            }
        }

        try {
            reportar(4)
            val (nombreOriginal, tamanoBytes) = obtenerNombreYTamano(context, uri)
            val mime = context.contentResolver.getType(uri).orEmpty().lowercase(Locale.ROOT)
            val esPdf = mime == "application/pdf" || nombreOriginal.lowercase(Locale.ROOT).endsWith(".pdf")
            if (!esPdf) {
                return@withContext Result.failure(
                    IllegalArgumentException("Selecciona un syllabus en formato PDF o usa el botón Escanear.")
                )
            }

            val uidSeguro = uid.ifBlank { "local" }.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val carpeta = File(context.filesDir, "lore_syllabi/$uidSeguro").apply { mkdirs() }
            val archivoDestino = File(carpeta, "syllabus_${System.currentTimeMillis()}.pdf")

            val input = context.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(IllegalStateException("No se pudo abrir el archivo PDF."))

            var copiados = 0L
            val buffer = ByteArray(16 * 1024)
            input.use { entrada ->
                archivoDestino.outputStream().use { salida ->
                    while (true) {
                        val leidos = entrada.read(buffer)
                        if (leidos == -1) break
                        salida.write(buffer, 0, leidos)
                        copiados += leidos
                        val avance = if (tamanoBytes > 0L) {
                            6 + ((copiados.toFloat() / tamanoBytes.toFloat()) * 38f).roundToInt()
                        } else {
                            (10 + (copiados / (64 * 1024L)).toInt() * 6).coerceAtMost(42)
                        }
                        reportar(avance.coerceIn(6, 44))
                    }
                }
            }

            if (!archivoDestino.exists() || archivoDestino.length() == 0L) {
                archivoDestino.delete()
                return@withContext Result.failure(IllegalStateException("El archivo seleccionado está vacío."))
            }

            reportar(50)
            PDFBoxResourceLoader.init(context.applicationContext)

            val textoExtraido = PDDocument.load(archivoDestino).use { documento ->
                val stripper = PDFTextStripper().apply {
                    sortByPosition = true
                }
                reportar(64)
                stripper.getText(documento).orEmpty()
            }

            var textoFinal = textoExtraido.trim()
            var usoOcr = false

            // Respaldo automático con ML Kit OCR si el PDF era escaneado sin texto seleccionable
            if (textoFinal.length < 20) {
                usoOcr = true
                val ocrRes = OcrEscanerHelper.extraerTextoDePdfEscaneado(
                    archivoPdf = archivoDestino,
                    maxPaginas = 12,
                    onProgreso = { pOcr ->
                        val escalado = 66 + ((pOcr / 100f) * 28f).roundToInt()
                        onProgreso(escalado.coerceIn(66, 94))
                    }
                )
                textoFinal = ocrRes.getOrDefault("").trim()
            }

            reportar(95)
            val propuestas = if (textoFinal.length >= 20) {
                extraerPropuestasDesdeTexto(textoFinal, nombreAsignatura)
            } else {
                emptyList()
            }

            reportar(100)
            Result.success(
                ResultadoAnalisisSyllabus(
                    rutaLocal = archivoDestino.absolutePath,
                    nombreArchivo = nombreOriginal.ifBlank { "Syllabus.pdf" },
                    propuestas = propuestas,
                    sinTextoLegible = textoFinal.length < 20,
                    usoOcr = usoOcr
                )
            )
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "No se pudo analizar el syllabus PDF."))
        }
    }

    suspend fun copiarPdfEscaneado(
        context: Context,
        uid: String,
        pdfUri: Uri,
        nombreAsignatura: String
    ): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        try {
            val uidSeguro = uid.ifBlank { "local" }.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val carpeta = File(context.filesDir, "lore_syllabi/$uidSeguro").apply { mkdirs() }
            val archivoDestino = File(carpeta, "syllabus_ocr_${System.currentTimeMillis()}.pdf")

            val input = context.contentResolver.openInputStream(pdfUri)
                ?: return@withContext Result.failure(IllegalStateException("No se pudo guardar el PDF escaneado."))

            input.use { entrada ->
                archivoDestino.outputStream().use { salida ->
                    entrada.copyTo(salida)
                }
            }

            val nombreLimpio = "Syllabus_${nombreAsignatura.trim().replace(Regex("\\s+"), "_").take(24)}.pdf"
            Result.success(archivoDestino.absolutePath to nombreLimpio)
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "No se pudo copiar el escaneo."))
        }
    }

    fun eliminarSyllabusLocal(ruta: String) {
        if (ruta.isBlank()) return
        runCatching {
            val archivo = File(ruta)
            if (archivo.exists()) archivo.delete()
        }
    }

    fun extraerPropuestasDesdeTexto(
        texto: String,
        nombreAsignatura: String
    ): List<PropuestaMisionSyllabus> {
        val calActual = Calendar.getInstance(zonaChile, localeChile)
        val anioPorDefecto = calActual.get(Calendar.YEAR)

        val lineas = texto.lines()
            .map { it.replace(Regex("\\s+"), " ").trim() }
            .filter { it.isNotBlank() }

        val resultadosConOrden = mutableListOf<Pair<Int, PropuestaMisionSyllabus>>()
        val vistos = mutableSetOf<String>()

        lineas.forEachIndexed { idx, linea ->
            val fecha = detectarFechaEnLinea(linea, anioPorDefecto) ?: return@forEachIndexed

            val lineaAnterior = lineas.getOrNull(idx - 1).orEmpty()
            val lineaSiguiente = lineas.getOrNull(idx + 1).orEmpty()

            val tienePalabraEnLinea = contienePalabraEvaluacion(linea)
            val contexto = when {
                tienePalabraEnLinea -> linea
                contienePalabraEvaluacion(lineaAnterior) -> "$lineaAnterior $linea"
                contienePalabraEvaluacion(lineaSiguiente) -> "$linea $lineaSiguiente"
                else -> linea
            }

            val tieneClave = contienePalabraEvaluacion(contexto)
            val porcentaje = REGEX_PORCENTAJE.find(contexto)?.groupValues?.getOrNull(1)?.toIntOrNull()

            if (!tieneClave && porcentaje == null) return@forEachIndexed

            val titulo = limpiarTituloEvaluacion(contexto, fecha.textoOriginal, nombreAsignatura)
            val fechaStr = fecha.aFormatoLore()
            val claveUnica = "${fechaStr}_${titulo.lowercase(Locale.ROOT).take(28)}"
            if (!vistos.add(claveUnica)) return@forEachIndexed

            val dificultad = inferirDificultad(contexto, porcentaje)
            val descripcion = buildString {
                append("Evaluación extraída del syllabus de $nombreAsignatura")
                if (porcentaje != null && porcentaje in 1..100) {
                    append(" (Ponderación: $porcentaje%)")
                }
                append(".")
            }

            resultadosConOrden.add(
                fecha.claveOrden() to PropuestaMisionSyllabus(
                    idTemporal = UUID.randomUUID().toString(),
                    titulo = titulo,
                    fechaEntrega = fechaStr,
                    dificultad = dificultad,
                    descripcion = descripcion,
                    seleccionada = true
                )
            )
        }

        return resultadosConOrden
            .sortedBy { it.first }
            .map { it.second }
            .take(25)
    }

    private fun detectarFechaEnLinea(linea: String, anioPorDefecto: Int): FechaDetectada? {
        REGEX_FECHA_ES.find(linea)?.let { m ->
            val dia = m.groupValues[1].toIntOrNull() ?: return@let
            val mes = MESES_ES[m.groupValues[2].lowercase(Locale.ROOT)] ?: return@let
            val anio = m.groupValues[3].toIntOrNull() ?: anioPorDefecto
            if (dia in 1..31 && mes in 1..12) {
                return FechaDetectada(dia, mes, anio, m.value)
            }
        }

        REGEX_FECHA_EN.find(linea)?.let { m ->
            val mes = MESES_EN[m.groupValues[1].lowercase(Locale.ROOT)] ?: return@let
            val dia = m.groupValues[2].toIntOrNull() ?: return@let
            val anio = m.groupValues[3].toIntOrNull() ?: anioPorDefecto
            if (dia in 1..31 && mes in 1..12) {
                return FechaDetectada(dia, mes, anio, m.value)
            }
        }

        REGEX_FECHA_NUM.find(linea)?.let { m ->
            val dia = m.groupValues[1].toIntOrNull() ?: return@let
            val mes = m.groupValues[2].toIntOrNull() ?: return@let
            val anioRaw = m.groupValues[3].toIntOrNull()
            val anio = when {
                anioRaw == null -> anioPorDefecto
                anioRaw < 100 -> 2000 + anioRaw
                else -> anioRaw
            }
            if (dia in 1..31 && mes in 1..12 && anio in 2020..2035) {
                return FechaDetectada(dia, mes, anio, m.value)
            }
        }

        return null
    }

    private fun contienePalabraEvaluacion(texto: String): Boolean {
        val lower = texto.lowercase(Locale.ROOT)
        return TODAS_PALABRAS_EVAL.any { lower.contains(it) }
    }

    private fun inferirDificultad(contexto: String, porcentaje: Int?): String {
        val lower = contexto.lowercase(Locale.ROOT)
        return when {
            PALABRAS_ORO.any { lower.contains(it) } || (porcentaje != null && porcentaje >= 25) -> "Oro (Difícil)"
            PALABRAS_PLATA.any { lower.contains(it) } || (porcentaje != null && porcentaje >= 12) -> "Plata (Media)"
            else -> "Bronce (Fácil)"
        }
    }

    private fun limpiarTituloEvaluacion(
        contexto: String,
        fechaOriginal: String,
        nombreAsignatura: String
    ): String {
        val sinFecha = contexto
            .replace(fechaOriginal, " ", ignoreCase = true)
            .replace(REGEX_PORCENTAJE, " ")
            .replace(Regex("(?i)\\b(lunes|martes|mi[eé]rcoles|jueves|viernes|s[aá]bado|domingo|semana\\s*\\d+)\\b"), " ")
            .replace(Regex("[•·|:;\\-–—]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        val limpio = sinFecha.trim(',', '.', '(', ')')
        return if (limpio.length >= 4) {
            limpio.replaceFirstChar { it.uppercase() }.take(72)
        } else {
            "Evaluación de $nombreAsignatura"
        }
    }

    private fun obtenerNombreYTamano(context: Context, uri: Uri): Pair<String, Long> {
        var nombre = ""
        var tamano = -1L
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val colNombre = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (colNombre >= 0) nombre = cursor.getString(colNombre).orEmpty().trim()
                    val colTamano = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (colTamano >= 0 && !cursor.isNull(colTamano)) tamano = cursor.getLong(colTamano)
                }
            }
        }
        val nombreFinal = nombre.ifBlank {
            uri.lastPathSegment?.substringAfterLast('/')?.trim().orEmpty()
        }
        return nombreFinal to tamano
    }
}