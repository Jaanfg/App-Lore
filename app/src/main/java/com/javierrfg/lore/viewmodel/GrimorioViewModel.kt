package com.javierrfg.lore.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.javierrfg.lore.data.location.ResultadoUbicacion
import com.javierrfg.lore.model.CronicaGrimorio
import com.javierrfg.lore.model.LibroReferencia
import com.javierrfg.lore.repository.GrimorioRepository
import com.javierrfg.lore.util.GrimorioDocumentoHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GrimorioUiState(
    // Estado de Cloud Firestore
    val cronicas: List<CronicaGrimorio> = emptyList(),
    val cargandoCronicas: Boolean = false,
    val errorFirestore: String? = null,
    val guardando: Boolean = false,
    val guardadoExitoso: Boolean = false,
    val errorGuardado: String? = null,
    val mensajeFeedback: String? = null,

    // Estado de API externa
    val ultimaConsultaApi: String = "",
    val buscandoLibros: Boolean = false,
    val busquedaApiRealizada: Boolean = false,
    val resultadosLibros: List<LibroReferencia> = emptyList(),
    val errorApi: String? = null,

    // Estado de Hardware
    val capturandoGps: Boolean = false,
    val latitudCapturada: Double? = null,
    val longitudCapturada: Double? = null,
    val permisoGpsDenegado: Boolean = false,
    val gpsDesactivado: Boolean = false,
    val errorGps: String? = null
)

class GrimorioViewModel(
    private val repository: GrimorioRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(GrimorioUiState())
    val uiState: StateFlow<GrimorioUiState> = _uiState.asStateFlow()

    private var uidActual: String = ""
    private var observacionJob: Job? = null

    fun establecerUsuario(uid: String) {
        if (uid == uidActual && observacionJob?.isActive == true) return
        uidActual = uid
        observacionJob?.cancel()

        if (uid.isBlank()) {
            _uiState.value = GrimorioUiState()
            return
        }

        iniciarObservacionCronicas(uid)
    }

    fun reintentarCargarCronicas() {
        if (uidActual.isNotBlank()) {
            observacionJob?.cancel()
            iniciarObservacionCronicas(uidActual)
        }
    }

    private fun iniciarObservacionCronicas(uid: String) {
        observacionJob = viewModelScope.launch {
            _uiState.update { it.copy(cargandoCronicas = true, errorFirestore = null) }

            repository.observarCronicas(uid).collect { resultado ->
                resultado.fold(
                    onSuccess = { lista ->
                        _uiState.update {
                            it.copy(
                                cronicas = lista,
                                cargandoCronicas = false,
                                errorFirestore = null
                            )
                        }
                    },
                    onFailure = { error ->
                        _uiState.update {
                            it.copy(
                                cargandoCronicas = false,
                                errorFirestore = error.message
                                    ?: "No se pudo conectar con Cloud Firestore."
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

    // CONSUMO DE API EXTERNA

    fun buscarLibros(consulta: String) {
        val termino = consulta.trim()
        if (termino.isBlank()) {
            _uiState.update {
                it.copy(
                    errorApi = "Escribe un tema, asignatura o título para buscar en la biblioteca.",
                    busquedaApiRealizada = false,
                    resultadosLibros = emptyList()
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    ultimaConsultaApi = termino,
                    buscandoLibros = true,
                    errorApi = null,
                    busquedaApiRealizada = false
                )
            }

            val resultado = repository.buscarLibrosEnApi(termino)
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

    fun reintentarBusquedaLibros() {
        val consultaPrevia = _uiState.value.ultimaConsultaApi
        if (consultaPrevia.isNotBlank()) {
            buscarLibros(consultaPrevia)
        }
    }

    // HARDWARE GPS

    fun capturarUbicacionGps() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    capturandoGps = true,
                    errorGps = null,
                    permisoGpsDenegado = false,
                    gpsDesactivado = false
                )
            }

            when (val resultado = repository.capturarUbicacionActual()) {
                is ResultadoUbicacion.Exito -> {
                    _uiState.update {
                        it.copy(
                            capturandoGps = false,
                            latitudCapturada = resultado.latitud,
                            longitudCapturada = resultado.longitud,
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
                errorGps = null,
                permisoGpsDenegado = false,
                gpsDesactivado = false
            )
        }
    }

    // CLOUD FIRESTORE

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
        if (uidActual.isBlank()) {
            _uiState.update {
                it.copy(errorGuardado = "No hay sesión activa para guardar en la nube.")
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
                        "Crónica guardada en Cloud Firestore."
                    } else {
                        "Crónica actualizada en Cloud Firestore."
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
                                ?: "No se pudo guardar en Cloud Firestore."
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
                        it.copy(mensajeFeedback = "Crónica eliminada de la nube.")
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
        _uiState.update {
            it.copy(
                ultimaConsultaApi = "",
                buscandoLibros = false,
                busquedaApiRealizada = false,
                resultadosLibros = emptyList(),
                errorApi = null,
                capturandoGps = false,
                latitudCapturada = null,
                longitudCapturada = null,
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