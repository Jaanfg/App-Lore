package com.jaanfg.lore.viewmodel

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jaanfg.lore.model.EstadoSelloCatedra
import com.jaanfg.lore.model.FiltroMapaReino
import com.jaanfg.lore.model.ResultadoAccionCatedra
import com.jaanfg.lore.model.SeleccionMapaReino
import com.jaanfg.lore.util.SelloCatedraStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

data class MapaReinoUiState(
    val latUsuario: Double? = null,
    val lonUsuario: Double? = null,
    val obteniendoUbicacion: Boolean = false,
    val gpsDesactivado: Boolean = false,
    val permisoUbicacionDenegado: Boolean = false,
    val filtroActivo: FiltroMapaReino = FiltroMapaReino.TODOS,
    val mostrarCalorPro: Boolean = false,
    val seleccionActual: SeleccionMapaReino? = null,
    val estadoCatedra: EstadoSelloCatedra = EstadoSelloCatedra(),
    val objetivoCamara: Pair<Double, Double>? = null,
    val zoomObjetivo: Double = 15.2,
    val versionCamara: Int = 0,
    val mensajeFeedback: String? = null,
    val mensajeError: String? = null
)

class MapaReinoViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(MapaReinoUiState())
    val uiState: StateFlow<MapaReinoUiState> = _uiState.asStateFlow()

    private var uidActual: String = ""

    fun establecerUsuario(context: Context, uid: String) {
        if (uid == uidActual && uid.isNotBlank()) {
            refrescarEstadoCatedra(context)
            return
        }
        uidActual = uid
        if (uid.isBlank()) {
            _uiState.value = MapaReinoUiState()
            return
        }

        val estadoCatedra = SelloCatedraStore.cargarEstado(
            context = context,
            uid = uid,
            latUsuario = _uiState.value.latUsuario,
            lonUsuario = _uiState.value.lonUsuario
        )
        val sede = estadoCatedra.sede
        _uiState.update { state ->
            state.copy(
                estadoCatedra = estadoCatedra,
                objetivoCamara = state.objetivoCamara ?: sede?.let { it.latitud to it.longitud },
                versionCamara = if (state.objetivoCamara == null && sede != null) state.versionCamara + 1 else state.versionCamara
            )
        }
    }

    fun aplicarFiltroInicial(filtro: FiltroMapaReino) {
        _uiState.update { it.copy(filtroActivo = filtro) }
    }

    fun cambiarFiltro(filtro: FiltroMapaReino) {
        _uiState.update { it.copy(filtroActivo = filtro) }
    }

    fun alternarMapaCalorPro(esPro: Boolean, onAbrirPaywall: () -> Unit) {
        if (!esPro) {
            onAbrirPaywall()
            return
        }
        _uiState.update { it.copy(mostrarCalorPro = !it.mostrarCalorPro) }
    }

    fun desactivarCalorSiNoEsPro(esPro: Boolean) {
        if (!esPro && _uiState.value.mostrarCalorPro) {
            _uiState.update { it.copy(mostrarCalorPro = false) }
        }
    }

    fun seleccionarElemento(seleccion: SeleccionMapaReino) {
        val coordenadas = when (seleccion) {
            is SeleccionMapaReino.Santuario -> seleccion.pin.latitud to seleccion.pin.longitud
            is SeleccionMapaReino.Aventurero -> seleccion.aura.latitud to seleccion.aura.longitud
            is SeleccionMapaReino.Sede -> seleccion.config.latitud to seleccion.config.longitud
        }
        _uiState.update {
            it.copy(
                seleccionActual = seleccion,
                objetivoCamara = coordenadas,
                zoomObjetivo = 16.2,
                versionCamara = it.versionCamara + 1
            )
        }
    }

    fun cerrarSeleccion() {
        _uiState.update { it.copy(seleccionActual = null) }
    }

    fun centrarEnCoordenadas(lat: Double, lon: Double, zoom: Double = 15.8) {
        _uiState.update {
            it.copy(
                objetivoCamara = lat to lon,
                zoomObjetivo = zoom,
                versionCamara = it.versionCamara + 1
            )
        }
    }

    fun registrarPermisoUbicacionDenegado() {
        _uiState.update {
            it.copy(
                obteniendoUbicacion = false,
                permisoUbicacionDenegado = true,
                mensajeError = "Permiso de ubicación denegado. Igual puedes explorar tus Santuarios guardados."
            )
        }
    }

    fun actualizarUbicacionActual(
        context: Context,
        centrarCamara: Boolean = true,
        onUbicacionObtenida: ((Double, Double) -> Unit)? = null
    ) {
        val appContext = context.applicationContext
        if (!tienePermisoUbicacion(appContext)) {
            registrarPermisoUbicacionDenegado()
            return
        }

        val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (locationManager == null) {
            _uiState.update { it.copy(mensajeError = "No se pudo acceder al servicio de ubicación.") }
            return
        }

        val gpsActivo = runCatching { locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)
        val redActiva = runCatching { locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)
        if (!gpsActivo && !redActiva) {
            _uiState.update {
                it.copy(
                    obteniendoUbicacion = false,
                    gpsDesactivado = true,
                    mensajeError = "Activa el GPS del teléfono para ubicarte en el mapa y sellar asistencia."
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    obteniendoUbicacion = true,
                    gpsDesactivado = false,
                    permisoUbicacionDenegado = false,
                    mensajeError = null
                )
            }

            val ubicacion = obtenerMejorUbicacion(appContext, locationManager, gpsActivo, redActiva)
            if (ubicacion != null) {
                val lat = ubicacion.latitude
                val lon = ubicacion.longitude
                val catedraActualizada = SelloCatedraStore.cargarEstado(appContext, uidActual, lat, lon)
                _uiState.update { state ->
                    state.copy(
                        latUsuario = lat,
                        lonUsuario = lon,
                        obteniendoUbicacion = false,
                        estadoCatedra = catedraActualizada,
                        objetivoCamara = if (centrarCamara) (lat to lon) else state.objetivoCamara,
                        zoomObjetivo = if (centrarCamara) 16.0 else state.zoomObjetivo,
                        versionCamara = if (centrarCamara) state.versionCamara + 1 else state.versionCamara
                    )
                }
                onUbicacionObtenida?.invoke(lat, lon)
            } else {
                _uiState.update {
                    it.copy(
                        obteniendoUbicacion = false,
                        mensajeError = "No se obtuvo señal GPS todavía. Intenta cerca de una ventana o al aire libre."
                    )
                }
            }
        }
    }

    fun guardarSedeClases(
        context: Context,
        nombre: String,
        latitud: Double,
        longitud: Double,
        metaDiasSemana: Int
    ) {
        if (uidActual.isBlank()) return
        SelloCatedraStore.guardarSede(
            context = context,
            uid = uidActual,
            nombre = nombre,
            latitud = latitud,
            longitud = longitud,
            metaDiasSemana = metaDiasSemana
        )
        val actualizado = SelloCatedraStore.cargarEstado(
            context = context,
            uid = uidActual,
            latUsuario = _uiState.value.latUsuario,
            lonUsuario = _uiState.value.lonUsuario
        )
        _uiState.update {
            it.copy(
                estadoCatedra = actualizado,
                objetivoCamara = latitud to longitud,
                zoomObjetivo = 16.0,
                versionCamara = it.versionCamara + 1,
                mensajeFeedback = "Sede \"${actualizado.sede?.nombre}\" guardada (meta: ${actualizado.metaSemanal} días/sem).",
                mensajeError = null
            )
        }
    }

    fun sellarAsistenciaHoy(
        context: Context,
        permitirModoDebug: Boolean,
        onRecompensa: (ResultadoAccionCatedra) -> Unit
    ) {
        if (uidActual.isBlank()) return
        val resultado = SelloCatedraStore.registrarSelloDiario(
            context = context,
            uid = uidActual,
            latUsuario = _uiState.value.latUsuario,
            lonUsuario = _uiState.value.lonUsuario,
            permitirModoDebug = permitirModoDebug
        )
        refrescarEstadoCatedra(context)
        if (resultado.exitoso) {
            onRecompensa(resultado)
            _uiState.update { it.copy(mensajeFeedback = resultado.mensajeEs, mensajeError = null) }
        } else {
            _uiState.update { it.copy(mensajeError = resultado.mensajeEs) }
        }
    }

    fun reclamarBotinSemanal(
        context: Context,
        onRecompensa: (ResultadoAccionCatedra) -> Unit
    ) {
        if (uidActual.isBlank()) return
        val resultado = SelloCatedraStore.reclamarBotinSemanal(context, uidActual)
        refrescarEstadoCatedra(context)
        if (resultado.exitoso) {
            onRecompensa(resultado)
            _uiState.update { it.copy(mensajeFeedback = resultado.mensajeEs, mensajeError = null) }
        } else {
            _uiState.update { it.copy(mensajeError = resultado.mensajeEs) }
        }
    }

    fun usarJustificativoPro(
        context: Context,
        esPro: Boolean,
        onAbrirPaywall: () -> Unit
    ) {
        if (!esPro) {
            onAbrirPaywall()
            return
        }
        if (uidActual.isBlank()) return
        val resultado = SelloCatedraStore.aplicarJustificativoPro(context, uidActual)
        refrescarEstadoCatedra(context)
        if (resultado.exitoso) {
            _uiState.update { it.copy(mensajeFeedback = resultado.mensajeEs, mensajeError = null) }
        } else {
            _uiState.update { it.copy(mensajeError = resultado.mensajeEs) }
        }
    }

    fun refrescarEstadoCatedra(context: Context) {
        if (uidActual.isBlank()) return
        val actualizado = SelloCatedraStore.cargarEstado(
            context = context,
            uid = uidActual,
            latUsuario = _uiState.value.latUsuario,
            lonUsuario = _uiState.value.lonUsuario
        )
        _uiState.update { it.copy(estadoCatedra = actualizado) }
    }

    fun limpiarMensajes() {
        _uiState.update { it.copy(mensajeFeedback = null, mensajeError = null) }
    }

    private fun tienePermisoUbicacion(context: Context): Boolean {
        val fino = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val aproximado = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fino || aproximado
    }

    private suspend fun obtenerMejorUbicacion(
        context: Context,
        manager: LocationManager,
        gpsActivo: Boolean,
        redActiva: Boolean
    ): Location? {
        if (!tienePermisoUbicacion(context)) return null

        val proveedorPreferido = if (gpsActivo) LocationManager.GPS_PROVIDER else LocationManager.NETWORK_PROVIDER

        // En Android 11+ (API 30+) solicitamos lectura fresca con timeout seguro
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val fresca = withTimeoutOrNull(6500L) {
                suspendCancellableCoroutine<Location?> { cont ->
                    try {
                        manager.getCurrentLocation(
                            proveedorPreferido,
                            null,
                            ContextCompat.getMainExecutor(context)
                        ) { loc ->
                            if (cont.isActive) cont.resume(loc)
                        }
                    } catch (_: SecurityException) {
                        if (cont.isActive) cont.resume(null)
                    } catch (_: Exception) {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
            if (fresca != null) return fresca
        }

        // Respaldo inmediato: última ubicación conocida más precisa entre proveedores disponibles
        val candidatos = listOfNotNull(
            if (gpsActivo) LocationManager.GPS_PROVIDER else null,
            if (redActiva) LocationManager.NETWORK_PROVIDER else null,
            LocationManager.PASSIVE_PROVIDER
        )

        var mejor: Location? = null
        for (proveedor in candidatos) {
            val loc = try {
                manager.getLastKnownLocation(proveedor)
            } catch (_: SecurityException) {
                null
            } catch (_: Exception) {
                null
            }
            if (loc != null) {
                if (mejor == null || loc.time > mejor.time || loc.accuracy < mejor.accuracy) {
                    mejor = loc
                }
            }
        }
        return mejor
    }
}