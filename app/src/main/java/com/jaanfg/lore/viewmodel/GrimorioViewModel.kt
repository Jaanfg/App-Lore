package com.jaanfg.lore.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jaanfg.lore.data.location.ResultadoUbicacion
import com.jaanfg.lore.model.CronicaGrimorio
import com.jaanfg.lore.model.FiltroBibliografia
import com.jaanfg.lore.model.LibroReferencia
import com.jaanfg.lore.repository.GrimorioRepository
import com.jaanfg.lore.util.DocumentoImportadoGrimorio
import com.jaanfg.lore.util.GrimorioDocumentoHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GrimorioUiState(
    val cronicas: List<CronicaGrimorio> = emptyList(),
    val cargandoCronicas: Boolean = false,
    val sincronizandoCronicas: Boolean = false,
    val errorFirestore: String? = null,
    val guardando: Boolean = false,
    val guardadoExitoso: Boolean = false,
    val errorGuardado: String? = null,
    val mensajeFeedback: String? = null,

    // Estado de búsqueda bibliográfica multi-fuente
    val ultimaConsultaApi: String = "",
    val filtroBibliografia: FiltroBibliografia = FiltroBibliografia.TODO,
    val soloLibrosLeibles: Boolean = false,
    val buscandoLibros: Boolean = false,
    val busquedaApiRealizada: Boolean = false,
    val resultadosLibros: List<LibroReferencia> = emptyList(),
    val errorApi: String? = null,

    // Estado de Hardware GPS en el formulario
    val capturandoGps: Boolean = false,
    val latitudCapturada: Double? = null,
    val longitudCapturada: Double? = null,
    val lugarGpsSugerido: String = "",
    val permisoGpsDenegado: Boolean = false,
    val gpsDesactivado: Boolean = false,
    val errorGps: String? = null,

    // Estado de Santuario actual en el listado del Grimorio
    val actualizandoUbicacionActual: Boolean = false,
    val ubicacionActualLat: Double? = null,
    val ubicacionActualLon: Double? = null,
    val lugarActualDetectado: String = "",
    val errorUbicacionActual: String? = null
)

class GrimorioViewModel(
    private val repository: GrimorioRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(GrimorioUiState())
    val uiState: StateFlow<GrimorioUiState> = _uiState.asStateFlow()

    private var uidActual: String = ""
    private var cronicasInicialesCargadas: Boolean = false
    private var observacionJob: Job? = null
    private var busquedaJob: Job? = null
    private var gpsJob: Job? = null
    private var ubicacionListaJob: Job? = null

    fun establecerUsuario(uid: String) {
        if (uid == uidActual && observacionJob?.isActive == true) return
        uidActual = uid
        cronicasInicialesCargadas = false
        observacionJob?.cancel()
        busquedaJob?.cancel()
        gpsJob?.cancel()
        ubicacionListaJob?.cancel()

        if (uid.isBlank()) {
            _uiState.value = GrimorioUiState()
            return
        }

        iniciarObservacionCronicas(uid, esReintentoManual = false)
    }

    fun reintentarCargarCronicas() {
        if (uidActual.isNotBlank()) {
            observacionJob?.cancel()
            iniciarObservacionCronicas(uidActual, esReintentoManual = true)
        }
    }

    private fun iniciarObservacionCronicas(uid: String, esReintentoManual: Boolean) {
        val mostrarCargaCompleta = !cronicasInicialesCargadas && _uiState.value.cronicas.isEmpty()
        observacionJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    cargandoCronicas = mostrarCargaCompleta,
                    sincronizandoCronicas = !mostrarCargaCompleta && esReintentoManual,
                    errorFirestore = null
                )
            }

            repository.observarCronicas(uid).collect { resultado ->
                resultado.fold(
                    onSuccess = { lista ->
                        cronicasInicialesCargadas = true
                        _uiState.update {
                            it.copy(
                                cronicas = lista,
                                cargandoCronicas = false,
                                sincronizandoCronicas = false,
                                errorFirestore = null
                            )
                        }
                    },
                    onFailure = { error ->
                        _uiState.update {
                            it.copy(
                                cargandoCronicas = false,
                                sincronizandoCronicas = false,
                                errorFirestore = error.message
                                    ?: "No se pudo cargar tu Grimorio."
                            )
                        }
                    }
                )
            }
        }
    }

    fun obtenerCronicaPorId(cronicaId: String): CronicaGrimorio? {
        return _uiState.value.cronicas.find { it.id == cronicaId }
    }

    // CONSUMO DE APIS MULTI-FUENTE (Google Books + OpenAlex + Gutendex)

    fun buscarLibros(consulta: String) {
        val termino = consulta.trim()
        if (termino.isBlank()) {
            busquedaJob?.cancel()
            _uiState.update {
                it.copy(
                    buscandoLibros = false,
                    errorApi = "Escribe un tema, autor, título o paper para buscar.",
                    busquedaApiRealizada = false,
                    resultadosLibros = emptyList()
                )
            }
            return
        }

        val soloLeibles = _uiState.value.soloLibrosLeibles
        val filtro = _uiState.value.filtroBibliografia
        busquedaJob?.cancel()
        busquedaJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    ultimaConsultaApi = termino,
                    buscandoLibros = true,
                    errorApi = null,
                    busquedaApiRealizada = false
                )
            }

            val resultado = repository.buscarLibrosEnApi(
                consulta = termino,
                soloLeibles = soloLeibles,
                filtro = filtro
            )
            resultado.fold(
                onSuccess = { libros ->
                    _uiState.update {
                        it.copy(
                            buscandoLibros = false,
                            busquedaApiRealizada = true,
                            resultadosLibros = libros,
                            errorApi = null
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            buscandoLibros = false,
                            busquedaApiRealizada = true,
                            resultadosLibros = emptyList(),
                            errorApi = error.message
                                ?: "Error de red al consultar la biblioteca externa."
                        )
                    }
                }
            )
        }
    }

    fun cambiarFiltroBibliografia(filtro: FiltroBibliografia) {
        if (_uiState.value.filtroBibliografia == filtro) return
        _uiState.update { it.copy(filtroBibliografia = filtro) }
        val consultaPrevia = _uiState.value.ultimaConsultaApi
        if (consultaPrevia.isNotBlank()) {
            buscarLibros(consultaPrevia)
        }
    }

    fun cambiarFiltroSoloLeibles(soloLeibles: Boolean) {
        if (_uiState.value.soloLibrosLeibles == soloLeibles) return
        _uiState.update { it.copy(soloLibrosLeibles = soloLeibles) }
        val consultaPrevia = _uiState.value.ultimaConsultaApi
        if (consultaPrevia.isNotBlank()) {
            buscarLibros(consultaPrevia)
        }
    }

    fun reintentarBusquedaLibros() {
        val consultaPrevia = _uiState.value.ultimaConsultaApi
        if (consultaPrevia.isNotBlank()) {
            buscarLibros(consultaPrevia)
        }
    }

    suspend fun descargarRecursoParaLector(
        context: Context,
        uid: String,
        libro: LibroReferencia,
        onProgreso: (Int) -> Unit = {}
    ): Result<DocumentoImportadoGrimorio> {
        return repository.descargarRecursoALector(
            context = context,
            uid = uid,
            libro = libro,
            onProgreso = onProgreso
        )
    }

    // HARDWARE GPS (Formulario de crónica)

    fun capturarUbicacionGps() {
        if (_uiState.value.capturandoGps) return
        gpsJob?.cancel()
        gpsJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    capturandoGps = true,
                    errorGps = null,
                    permisoGpsDenegado = false,
                    gpsDesactivado = false
                )
            }

            when (val resultado = repository.capturarUbicacionActual(incluirNombreLugar = true)) {
                is ResultadoUbicacion.Exito -> {
                    _uiState.update {
                        it.copy(
                            capturandoGps = false,
                            latitudCapturada = resultado.latitud,
                            longitudCapturada = resultado.longitud,
                            lugarGpsSugerido = resultado.lugarSugerido,
                            ubicacionActualLat = resultado.latitud,
                            ubicacionActualLon = resultado.longitud,
                            lugarActualDetectado = resultado.lugarSugerido.ifBlank { it.lugarActualDetectado },
                            errorGps = null
                        )
                    }
                }

                ResultadoUbicacion.SinPermiso -> {
                    _uiState.update {
                        it.copy(
                            capturandoGps = false,
                            permisoGpsDenegado = true,
                            errorGps = "No se otorgó permiso de ubicación. Concede el permiso para vincular tu santuario de estudio."
                        )
                    }
                }

                ResultadoUbicacion.GpsDesactivado -> {
                    _uiState.update {
                        it.copy(
                            capturandoGps = false,
                            gpsDesactivado = true,
                            errorGps = "El GPS del dispositivo está desactivado. Actívalo en ajustes y vuelve a intentar."
                        )
                    }
                }

                ResultadoUbicacion.NoDisponible -> {
                    _uiState.update {
                        it.copy(
                            capturandoGps = false,
                            errorGps = "No se pudo obtener señal GPS en este momento. Verifica tu ubicación y reintenta."
                        )
                    }
                }

                is ResultadoUbicacion.Error -> {
                    _uiState.update {
                        it.copy(
                            capturandoGps = false,
                            errorGps = resultado.mensaje
                        )
                    }
                }
            }
        }
    }

    fun registrarPermisoGpsDenegado() {
        _uiState.update {
            it.copy(
                capturandoGps = false,
                permisoGpsDenegado = true,
                gpsDesactivado = false,
                errorGps = "Permiso de ubicación rechazado. Puedes reintentar o continuar guardando tu crónica sin coordenadas."
            )
        }
    }

    fun precargarCoordenadas(latitud: Double?, longitud: Double?) {
        _uiState.update {
            it.copy(
                latitudCapturada = latitud,
                longitudCapturada = longitud,
                lugarGpsSugerido = "",
                errorGps = null,
                permisoGpsDenegado = false,
                gpsDesactivado = false
            )
        }
    }

    // HARDWARE GPS (Detección de Santuario actual en el listado)

    fun actualizarUbicacionActualGrimorio() {
        if (_uiState.value.actualizandoUbicacionActual) return
        ubicacionListaJob?.cancel()
        ubicacionListaJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    actualizandoUbicacionActual = true,
                    errorUbicacionActual = null
                )
            }

            when (val resultado = repository.capturarUbicacionActual(incluirNombreLugar = true)) {
                is ResultadoUbicacion.Exito -> {
                    _uiState.update {
                        it.copy(
                            actualizandoUbicacionActual = false,
                            ubicacionActualLat = resultado.latitud,
                            ubicacionActualLon = resultado.longitud,
                            lugarActualDetectado = resultado.lugarSugerido,
                            errorUbicacionActual = null
                        )
                    }
                }

                ResultadoUbicacion.SinPermiso -> {
                    _uiState.update {
                        it.copy(
                            actualizandoUbicacionActual = false,
                            errorUbicacionActual = "Activa el permiso de ubicación para filtrar crónicas de este lugar."
                        )
                    }
                }

                ResultadoUbicacion.GpsDesactivado -> {
                    _uiState.update {
                        it.copy(
                            actualizandoUbicacionActual = false,
                            errorUbicacionActual = "Activa el GPS del dispositivo para detectar tu santuario actual."
                        )
                    }
                }

                ResultadoUbicacion.NoDisponible -> {
                    _uiState.update {
                        it.copy(
                            actualizandoUbicacionActual = false,
                            errorUbicacionActual = "No se pudo obtener señal GPS en este momento."
                        )
                    }
                }

                is ResultadoUbicacion.Error -> {
                    _uiState.update {
                        it.copy(
                            actualizandoUbicacionActual = false,
                            errorUbicacionActual = resultado.mensaje
                        )
                    }
                }
            }
        }
    }

    fun registrarPermisoUbicacionGrimorioDenegado() {
        _uiState.update {
            it.copy(
                actualizandoUbicacionActual = false,
                errorUbicacionActual = "Permiso de ubicación rechazado. Puedes seguir viendo todas tus crónicas."
            )
        }
    }

    fun limpiarErrorUbicacionActual() {
        _uiState.update { it.copy(errorUbicacionActual = null) }
    }

    // PERSISTENCIA DE CRÓNICAS Y LECTURAS LIBRES

    fun guardarLecturaLibre(
        documento: DocumentoImportadoGrimorio,
        onCreada: (String) -> Unit = {}
    ) {
        if (_uiState.value.guardando) return
        if (uidActual.isBlank()) {
            _uiState.update { it.copy(errorFirestore = "No hay sesión activa para guardar la lectura.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(guardando = true, errorFirestore = null) }
            val tituloLimpio = documento.tituloSugerido
                .ifBlank { documento.nombreVisible.substringBeforeLast('.') }
                .ifBlank { documento.nombreVisible }

            val registro = CronicaGrimorio(
                uidUsuario = uidActual,
                titulo = tituloLimpio,
                asignatura = "",
                notas = "",
                documentoNombre = documento.nombreVisible,
                documentoTipo = documento.tipo,
                documentoRutaLocal = documento.rutaLocal,
                progresoLecturaActual = 0,
                progresoLecturaTotal = documento.totalUnidades.coerceAtLeast(0)
            )

            repository.crearCronica(uidActual, registro).fold(
                onSuccess = { nuevoId ->
                    _uiState.update {
                        it.copy(
                            guardando = false,
                            mensajeFeedback = "Lectura libre guardada."
                        )
                    }
                    onCreada(nuevoId)
                },
                onFailure = { error ->
                    GrimorioDocumentoHelper.eliminarArchivoLocal(documento.rutaLocal)
                    _uiState.update {
                        it.copy(
                            guardando = false,
                            errorFirestore = error.message ?: "No se pudo guardar la lectura."
                        )
                    }
                }
            )
        }
    }

    fun vincularDocumentoACronica(
        cronicaId: String,
        documento: DocumentoImportadoGrimorio,
        onVinculada: (String) -> Unit = {}
    ) {
        if (_uiState.value.guardando || uidActual.isBlank()) return
        val existente = obtenerCronicaPorId(cronicaId) ?: return
        val rutaAnterior = existente.documentoRutaLocal

        viewModelScope.launch {
            _uiState.update { it.copy(guardando = true, errorFirestore = null) }
            val actualizada = existente.copy(
                documentoNombre = documento.nombreVisible,
                documentoTipo = documento.tipo,
                documentoRutaLocal = documento.rutaLocal,
                progresoLecturaActual = 0,
                progresoLecturaTotal = documento.totalUnidades.coerceAtLeast(0)
            )

            repository.actualizarCronica(uidActual, actualizada).fold(
                onSuccess = {
                    if (rutaAnterior.isNotBlank() && rutaAnterior != documento.rutaLocal) {
                        GrimorioDocumentoHelper.eliminarArchivoLocal(rutaAnterior)
                    }
                    _uiState.update {
                        it.copy(
                            guardando = false,
                            mensajeFeedback = "Documento vinculado a \"${existente.titulo}\"."
                        )
                    }
                    onVinculada(cronicaId)
                },
                onFailure = { error ->
                    GrimorioDocumentoHelper.eliminarArchivoLocal(documento.rutaLocal)
                    _uiState.update {
                        it.copy(
                            guardando = false,
                            errorFirestore = error.message ?: "No se pudo vincular el documento."
                        )
                    }
                }
            )
        }
    }

    fun guardarCronica(
        idExistente: String?,
        titulo: String,
        asignatura: String,
        notas: String,
        nombreSantuario: String,
        libro: LibroReferencia?,
        latitud: Double?,
        longitud: Double?,
        fechaCreacionOriginal: Long = 0L,
        documentoNombre: String = "",
        documentoTipo: String = "",
        documentoRutaLocal: String = "",
        progresoLecturaActual: Int = 0,
        progresoLecturaTotal: Int = 0
    ) {
        if (_uiState.value.guardando) return
        if (uidActual.isBlank()) {
            _uiState.update {
                it.copy(errorGuardado = "No hay sesión activa para guardar la crónica.")
            }
            return
        }

        val rutaAnterior = idExistente?.let { obtenerCronicaPorId(it)?.documentoRutaLocal }.orEmpty()

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    guardando = true,
                    errorGuardado = null,
                    guardadoExitoso = false
                )
            }

            val registro = CronicaGrimorio(
                id = idExistente.orEmpty(),
                uidUsuario = uidActual,
                titulo = titulo.trim(),
                asignatura = asignatura.trim(),
                notas = notas.trim(),
                nombreSantuario = nombreSantuario.trim(),
                libroClaveApi = libro?.claveApi.orEmpty(),
                libroTitulo = libro?.titulo.orEmpty(),
                libroAutor = libro?.autor.orEmpty(),
                libroAnio = libro?.anioPublicacion,
                libroCoverId = libro?.coverId,
                libroIaId = libro?.iaId.orEmpty(),
                libroAccesoEbook = libro?.accesoEbook.orEmpty(),
                libroFuente = libro?.fuente.orEmpty(),
                libroUrlPortada = libro?.urlPortada.orEmpty(),
                libroUrlWeb = libro?.urlVistaWeb.orEmpty(),
                libroUrlDescarga = libro?.urlDescargaDirecta.orEmpty(),
                libroFormatoDescarga = libro?.formatoDescarga.orEmpty(),
                latitud = latitud,
                longitud = longitud,
                documentoNombre = documentoNombre.trim(),
                documentoTipo = documentoTipo.trim(),
                documentoRutaLocal = documentoRutaLocal.trim(),
                progresoLecturaActual = progresoLecturaActual.coerceAtLeast(0),
                progresoLecturaTotal = progresoLecturaTotal.coerceAtLeast(0),
                fechaCreacion = fechaCreacionOriginal
            )

            val resultado = if (idExistente.isNullOrBlank()) {
                repository.crearCronica(uidActual, registro).map { Unit }
            } else {
                repository.actualizarCronica(uidActual, registro)
            }

            resultado.fold(
                onSuccess = {
                    if (rutaAnterior.isNotBlank() && rutaAnterior != documentoRutaLocal) {
                        GrimorioDocumentoHelper.eliminarArchivoLocal(rutaAnterior)
                    }
                    val mensaje = if (idExistente.isNullOrBlank()) {
                        "Crónica guardada."
                    } else {
                        "Crónica actualizada."
                    }
                    _uiState.update {
                        it.copy(
                            guardando = false,
                            guardadoExitoso = true,
                            errorGuardado = null,
                            mensajeFeedback = mensaje
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            guardando = false,
                            guardadoExitoso = false,
                            errorGuardado = error.message
                                ?: "No se pudo guardar la crónica."
                        )
                    }
                }
            )
        }
    }

    fun actualizarProgresoLectura(cronicaId: String, actual: Int, total: Int) {
        if (uidActual.isBlank() || cronicaId.isBlank()) return
        val actualSeguro = actual.coerceAtLeast(0)
        val totalSeguro = total.coerceAtLeast(0)

        _uiState.update { state ->
            state.copy(
                cronicas = state.cronicas.map { cronica ->
                    if (cronica.id == cronicaId) {
                        cronica.copy(
                            progresoLecturaActual = actualSeguro,
                            progresoLecturaTotal = totalSeguro
                        )
                    } else {
                        cronica
                    }
                }
            )
        }

        viewModelScope.launch {
            repository.actualizarProgresoLectura(uidActual, cronicaId, actualSeguro, totalSeguro)
        }
    }

    fun eliminarCronica(cronicaId: String) {
        if (uidActual.isBlank()) return
        val rutaLocal = obtenerCronicaPorId(cronicaId)?.documentoRutaLocal.orEmpty()

        viewModelScope.launch {
            val resultado = repository.eliminarCronica(uidActual, cronicaId)
            resultado.fold(
                onSuccess = {
                    if (rutaLocal.isNotBlank()) {
                        GrimorioDocumentoHelper.eliminarArchivoLocal(rutaLocal)
                    }
                    _uiState.update {
                        it.copy(mensajeFeedback = "Crónica eliminada.")
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            errorFirestore = error.message
                                ?: "No se pudo eliminar la crónica."
                        )
                    }
                }
            )
        }
    }

    fun limpiarEstadoFormulario() {
        busquedaJob?.cancel()
        gpsJob?.cancel()
        _uiState.update {
            it.copy(
                ultimaConsultaApi = "",
                filtroBibliografia = FiltroBibliografia.TODO,
                soloLibrosLeibles = false,
                buscandoLibros = false,
                busquedaApiRealizada = false,
                resultadosLibros = emptyList(),
                errorApi = null,
                capturandoGps = false,
                latitudCapturada = null,
                longitudCapturada = null,
                lugarGpsSugerido = "",
                permisoGpsDenegado = false,
                gpsDesactivado = false,
                errorGps = null,
                guardando = false,
                guardadoExitoso = false,
                errorGuardado = null
            )
        }
    }

    fun limpiarMensajeFeedback() {
        _uiState.update { it.copy(mensajeFeedback = null) }
    }
}

class GrimorioViewModelFactory(
    private val repository: GrimorioRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(GrimorioViewModel::class.java)) {
            return GrimorioViewModel(repository) as T
        }
        throw IllegalArgumentException("ViewModel desconocido: ${modelClass.name}")
    }
}