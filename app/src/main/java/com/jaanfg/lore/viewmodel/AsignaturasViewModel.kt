package com.jaanfg.lore.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jaanfg.lore.model.AsignaturaLore
import com.jaanfg.lore.model.PropuestaMisionSyllabus
import com.jaanfg.lore.repository.AsignaturasRepository
import com.jaanfg.lore.util.OcrEscanerHelper
import com.jaanfg.lore.util.SyllabusParserHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlin.math.roundToInt

data class AsignaturasUiState(
    val asignaturas: List<AsignaturaLore> = emptyList(),
    val cargando: Boolean = false,
    val guardando: Boolean = false,
    val error: String? = null,
    val mensajeFeedback: String? = null,

    // Análisis de Syllabus PDF o Escaneado (OCR)
    val analizandoSyllabus: Boolean = false,
    val progresoSyllabus: Int = 0,
    val etiquetaProcesoSyllabus: String = "",
    val asignaturaSyllabusActiva: AsignaturaLore? = null,
    val nombreSyllabusAnalizado: String = "",
    val propuestasSyllabus: List<PropuestaMisionSyllabus> = emptyList(),
    val syllabusSinTextoDetectado: Boolean = false,
    val mostrarHojaPropuestas: Boolean = false
) {
    val cursando: List<AsignaturaLore>
        get() = asignaturas.filter { it.estaCursando }

    val cursadas: List<AsignaturaLore>
        get() = asignaturas.filter { !it.estaCursando }

    val nombresCursando: List<String>
        get() = cursando.map { it.nombre }.filter { it.isNotBlank() }.distinct()
}

class AsignaturasViewModel(
    private val repository: AsignaturasRepository = AsignaturasRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AsignaturasUiState())
    val uiState: StateFlow<AsignaturasUiState> = _uiState.asStateFlow()

    private var uidActual: String = ""
    private var observacionJob: Job? = null

    fun establecerUsuario(uid: String) {
        if (uid == uidActual && observacionJob?.isActive == true) return
        uidActual = uid
        observacionJob?.cancel()

        if (uid.isBlank()) {
            _uiState.value = AsignaturasUiState()
            return
        }

        iniciarObservacion(uid)
    }

    fun reintentarCarga() {
        if (uidActual.isNotBlank()) {
            observacionJob?.cancel()
            iniciarObservacion(uidActual)
        }
    }

    private fun iniciarObservacion(uid: String) {
        observacionJob = viewModelScope.launch {
            _uiState.update { it.copy(cargando = it.asignaturas.isEmpty(), error = null) }
            repository.observarAsignaturas(uid).collect { resultado ->
                resultado.fold(
                    onSuccess = { lista ->
                        _uiState.update {
                            it.copy(
                                asignaturas = lista,
                                cargando = false,
                                error = null
                            )
                        }
                    },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(
                                cargando = false,
                                error = err.message ?: "No se pudieron cargar tus asignaturas."
                            )
                        }
                    }
                )
            }
        }
    }

    fun guardarAsignatura(
        idExistente: String?,
        nombre: String,
        codigo: String,
        semestre: String,
        profesor: String,
        colorHex: Long,
        estado: String,
        notaFinal: String
    ) {
        if (uidActual.isBlank() || _uiState.value.guardando) return
        val existente = idExistente?.let { id -> _uiState.value.asignaturas.find { it.id == id } }

        viewModelScope.launch {
            _uiState.update { it.copy(guardando = true, error = null) }
            val registro = (existente ?: AsignaturaLore()).copy(
                id = existente?.id.orEmpty(),
                uidUsuario = uidActual,
                nombre = nombre.trim(),
                codigo = codigo.trim(),
                semestre = semestre.trim(),
                profesor = profesor.trim(),
                colorHex = colorHex,
                estado = estado,
                notaFinal = notaFinal.trim()
            )

            val resultado = if (existente == null) {
                repository.crearAsignatura(uidActual, registro).map { Unit }
            } else {
                repository.actualizarAsignatura(uidActual, registro)
            }

            resultado.fold(
                onSuccess = {
                    val msg = if (existente == null) "Asignatura guardada." else "Asignatura actualizada."
                    _uiState.update { it.copy(guardando = false, mensajeFeedback = msg) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(guardando = false, error = err.message ?: "No se pudo guardar la asignatura.")
                    }
                }
            )
        }
    }

    fun cambiarEstadoAsignatura(asignatura: AsignaturaLore, nuevoEstado: String, notaFinal: String = asignatura.notaFinal) {
        if (uidActual.isBlank()) return
        viewModelScope.launch {
            val actualizada = asignatura.copy(
                estado = nuevoEstado,
                notaFinal = if (nuevoEstado == AsignaturaLore.ESTADO_CURSADA) notaFinal.trim() else asignatura.notaFinal
            )
            repository.actualizarAsignatura(uidActual, actualizada).fold(
                onSuccess = {
                    val msg = if (nuevoEstado == AsignaturaLore.ESTADO_CURSADA) {
                        "\"${asignatura.nombre}\" movida a Cursadas."
                    } else {
                        "\"${asignatura.nombre}\" devuelta a Cursando."
                    }
                    _uiState.update { it.copy(mensajeFeedback = msg) }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(error = err.message ?: "No se pudo actualizar el estado.") }
                }
            )
        }
    }

    fun eliminarAsignatura(asignatura: AsignaturaLore) {
        if (uidActual.isBlank()) return
        viewModelScope.launch {
            repository.eliminarAsignatura(uidActual, asignatura.id).fold(
                onSuccess = {
                    if (asignatura.syllabusRutaLocal.isNotBlank()) {
                        SyllabusParserHelper.eliminarSyllabusLocal(asignatura.syllabusRutaLocal)
                    }
                    _uiState.update { it.copy(mensajeFeedback = "Asignatura eliminada.") }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(error = err.message ?: "No se pudo eliminar la asignatura.") }
                }
            )
        }
    }

    fun procesarSyllabusPdf(context: Context, asignatura: AsignaturaLore, uri: Uri) {
        if (uidActual.isBlank() || _uiState.value.analizandoSyllabus) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    analizandoSyllabus = true,
                    progresoSyllabus = 0,
                    etiquetaProcesoSyllabus = "Analizando PDF y detectando fechas...",
                    error = null
                )
            }

            val resultado = SyllabusParserHelper.importarYAnalizarSyllabus(
                context = context,
                uid = uidActual,
                nombreAsignatura = asignatura.nombre,
                uri = uri,
                onProgreso = { p -> _uiState.update { it.copy(progresoSyllabus = p) } }
            )

            resultado.fold(
                onSuccess = { analisis ->
                    val rutaAnterior = asignatura.syllabusRutaLocal
                    val actualizada = asignatura.copy(
                        syllabusNombre = analisis.nombreArchivo,
                        syllabusRutaLocal = analisis.rutaLocal
                    )
                    repository.actualizarAsignatura(uidActual, actualizada)
                    if (rutaAnterior.isNotBlank() && rutaAnterior != analisis.rutaLocal) {
                        SyllabusParserHelper.eliminarSyllabusLocal(rutaAnterior)
                    }

                    _uiState.update {
                        it.copy(
                            analizandoSyllabus = false,
                            progresoSyllabus = 100,
                            etiquetaProcesoSyllabus = "",
                            asignaturaSyllabusActiva = actualizada,
                            nombreSyllabusAnalizado = analisis.nombreArchivo,
                            propuestasSyllabus = analisis.propuestas,
                            syllabusSinTextoDetectado = analisis.sinTextoLegible,
                            mostrarHojaPropuestas = true
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            analizandoSyllabus = false,
                            progresoSyllabus = 0,
                            etiquetaProcesoSyllabus = "",
                            error = err.message ?: "No se pudo leer el syllabus."
                        )
                    }
                }
            )
        }
    }

    fun procesarSyllabusEscaneado(
        context: Context,
        asignatura: AsignaturaLore,
        paginasUris: List<Uri>,
        pdfUri: Uri?
    ) {
        if (uidActual.isBlank() || _uiState.value.analizandoSyllabus) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    analizandoSyllabus = true,
                    progresoSyllabus = 4,
                    etiquetaProcesoSyllabus = "Leyendo texto con OCR on-device...",
                    error = null
                )
            }

            var rutaLocalFinal = asignatura.syllabusRutaLocal
            var nombreFinal = "Syllabus escaneado"

            if (pdfUri != null) {
                SyllabusParserHelper.copiarPdfEscaneado(context, uidActual, pdfUri, asignatura.nombre)
                    .onSuccess { (ruta, nombre) ->
                        val rutaAnterior = asignatura.syllabusRutaLocal
                        rutaLocalFinal = ruta
                        nombreFinal = nombre
                        if (rutaAnterior.isNotBlank() && rutaAnterior != ruta) {
                            SyllabusParserHelper.eliminarSyllabusLocal(rutaAnterior)
                        }
                    }
            }

            val ocrResultado = OcrEscanerHelper.extraerTextoDeImagenes(
                context = context,
                uris = paginasUris,
                onProgreso = { p ->
                    val escalado = 10 + ((p / 100f) * 82f).roundToInt()
                    _uiState.update { it.copy(progresoSyllabus = escalado.coerceIn(10, 92)) }
                }
            )

            ocrResultado.fold(
                onSuccess = { textoOcr ->
                    val propuestas = if (textoOcr.length >= 15) {
                        SyllabusParserHelper.extraerPropuestasDesdeTexto(textoOcr, asignatura.nombre)
                    } else {
                        emptyList()
                    }

                    val actualizada = asignatura.copy(
                        syllabusNombre = nombreFinal,
                        syllabusRutaLocal = rutaLocalFinal
                    )
                    repository.actualizarAsignatura(uidActual, actualizada)

                    _uiState.update {
                        it.copy(
                            analizandoSyllabus = false,
                            progresoSyllabus = 100,
                            etiquetaProcesoSyllabus = "",
                            asignaturaSyllabusActiva = actualizada,
                            nombreSyllabusAnalizado = nombreFinal,
                            propuestasSyllabus = propuestas,
                            syllabusSinTextoDetectado = textoOcr.length < 15,
                            mostrarHojaPropuestas = true
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            analizandoSyllabus = false,
                            progresoSyllabus = 0,
                            etiquetaProcesoSyllabus = "",
                            error = err.message ?: "No se pudo leer el escaneo con OCR."
                        )
                    }
                }
            )
        }
    }

    fun registrarErrorExterno(mensaje: String) {
        _uiState.update { it.copy(error = mensaje) }
    }

    fun alternarSeleccionPropuesta(idTemporal: String) {
        _uiState.update { state ->
            state.copy(
                propuestasSyllabus = state.propuestasSyllabus.map { item ->
                    if (item.idTemporal == idTemporal) item.copy(seleccionada = !item.seleccionada) else item
                }
            )
        }
    }

    fun actualizarPropuesta(actualizada: PropuestaMisionSyllabus) {
        _uiState.update { state ->
            state.copy(
                propuestasSyllabus = state.propuestasSyllabus.map { item ->
                    if (item.idTemporal == actualizada.idTemporal) actualizada else item
                }
            )
        }
    }

    fun agregarPropuestaManual() {
        val asignatura = _uiState.value.asignaturaSyllabusActiva ?: return
        val localeChile = Locale.Builder().setLanguage("es").setRegion("CL").build()
        val cal = Calendar.getInstance(TimeZone.getTimeZone("America/Santiago"), localeChile).apply {
            add(Calendar.DAY_OF_YEAR, 7)
        }
        val fechaSugerida = String.format(
            localeChile,
            "%02d-%d-%04d",
            cal.get(Calendar.DAY_OF_MONTH),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.YEAR)
        )
        val numero = _uiState.value.propuestasSyllabus.size + 1
        val nueva = PropuestaMisionSyllabus(
            idTemporal = UUID.randomUUID().toString(),
            titulo = "Evaluación $numero",
            fechaEntrega = fechaSugerida,
            dificultad = "Plata (Media)",
            descripcion = "Evaluación planificada para ${asignatura.nombre}.",
            seleccionada = true
        )
        _uiState.update { it.copy(propuestasSyllabus = it.propuestasSyllabus + nueva) }
    }

    fun eliminarPropuesta(idTemporal: String) {
        _uiState.update { state ->
            state.copy(propuestasSyllabus = state.propuestasSyllabus.filterNot { it.idTemporal == idTemporal })
        }
    }

    fun registrarMisionesGeneradasExito(cantidad: Int, nombreAsignatura: String) {
        val texto = if (cantidad == 1) {
            "Se creó 1 misión para \"$nombreAsignatura\" en el Tablero."
        } else {
            "Se crearon $cantidad misiones para \"$nombreAsignatura\" en el Tablero."
        }
        _uiState.update {
            it.copy(
                mostrarHojaPropuestas = false,
                asignaturaSyllabusActiva = null,
                propuestasSyllabus = emptyList(),
                syllabusSinTextoDetectado = false,
                mensajeFeedback = texto
            )
        }
    }

    fun cerrarHojaPropuestas() {
        _uiState.update {
            it.copy(
                mostrarHojaPropuestas = false,
                asignaturaSyllabusActiva = null,
                propuestasSyllabus = emptyList(),
                syllabusSinTextoDetectado = false
            )
        }
    }

    fun limpiarMensajes() {
        _uiState.update { it.copy(mensajeFeedback = null, error = null) }
    }
}