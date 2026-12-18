package com.javierrfg.lore.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.javierrfg.lore.model.HazanaGremio
import com.javierrfg.lore.model.MensajeChatGremio
import com.javierrfg.lore.model.ResumenChatGremio
import com.javierrfg.lore.model.SolicitudAmistad
import com.javierrfg.lore.model.TipoHazana
import com.javierrfg.lore.model.UsuarioCercanoGremio
import com.javierrfg.lore.notifications.FcmTokenManager
import com.javierrfg.lore.notifications.PushNotificationSender
import com.javierrfg.lore.repository.GremioRepository
import com.javierrfg.lore.repository.ResultadoEnvioSolicitud
import com.javierrfg.lore.util.ProximidadGpsHelper
import com.javierrfg.lore.util.ResultadoGpsProximidad
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GremioUiState(
    val uidActual: String = "",
    val amigosUids: Set<String> = emptySet(),
    val todasLasHazanas: List<HazanaGremio> = emptyList(),
    val cargandoTablon: Boolean = false,
    val publicandoHazana: Boolean = false,
    val chats: List<ResumenChatGremio> = emptyList(),
    val cargandoChats: Boolean = false,
    val amigoChatActivoUid: String = "",
    val mensajesChatActivo: List<MensajeChatGremio> = emptyList(),
    val cargandoMensajes: Boolean = false,
    val enviandoMensaje: Boolean = false,
    val solicitudesRecibidas: List<SolicitudAmistad> = emptyList(),
    val solicitudesEnviadas: List<SolicitudAmistad> = emptyList(),
    val procesandoSolicitudId: String? = null,
    val usuariosCercanos: List<UsuarioCercanoGremio> = emptyList(),
    val escaneandoCercanos: Boolean = false,
    val escaneoCercanosRealizado: Boolean = false,
    val gpsRadarDesactivado: Boolean = false,
    val errorRadarGps: String? = null,
    val mensajeFeedback: String? = null,
    val mensajeError: String? = null
) {
    /**
     * Muestra solo tus hazañas y las de tus amigos para mantener el Tablón privado y relevante.
     */
    val hazanasVisibles: List<HazanaGremio>
        get() = todasLasHazanas.filter { it.autorUid == uidActual || it.autorUid in amigosUids }

    val totalMensajesNoLeidos: Int
        get() = if (uidActual.isBlank()) 0 else chats.sumOf { it.obtenerNoLeidos(uidActual) }

    val totalSolicitudesPendientes: Int
        get() = solicitudesRecibidas.size

    val totalNotificacionesGremio: Int
        get() = totalMensajesNoLeidos + totalSolicitudesPendientes

    fun obtenerNoLeidosCon(amigoUid: String): Int {
        if (uidActual.isBlank() || amigoUid.isBlank()) return 0
        return chats
            .firstOrNull { it.obtenerUidContraparte(uidActual) == amigoUid }
            ?.obtenerNoLeidos(uidActual)
            ?: 0
    }

    fun tieneSolicitudEnviadaA(uidDestino: String): Boolean {
        return solicitudesEnviadas.any { it.paraUid == uidDestino }
    }

    fun obtenerSolicitudEnviadaA(uidDestino: String): SolicitudAmistad? {
        return solicitudesEnviadas.firstOrNull { it.paraUid == uidDestino }
    }

    fun obtenerSolicitudRecibidaDe(uidOrigen: String): SolicitudAmistad? {
        return solicitudesRecibidas.firstOrNull { it.deUid == uidOrigen }
    }
}

class GremioViewModel(
    private val repository: GremioRepository = GremioRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(GremioUiState())
    val uiState: StateFlow<GremioUiState> = _uiState.asStateFlow()

    private var uidActual: String = ""
    private var nombreAutorActual: String = ""
    private var usuarioAutorActual: String = ""
    private var fotoAutorActual: String = ""

    private var tablonJob: Job? = null
    private var chatsJob: Job? = null
    private var mensajesJob: Job? = null
    private var solicitudesRecibidasJob: Job? = null
    private var solicitudesEnviadasJob: Job? = null
    private var escaneoRadarJob: Job? = null

    private val clavesAutoPublicadas = mutableSetOf<String>()
    private val aplausosEnCurso = mutableSetOf<String>()
    private val hazanasEliminando = mutableSetOf<String>()

    override fun onCleared() {
        FcmTokenManager.chatAbiertoConUid = ""
        super.onCleared()
    }

    fun establecerContextoUsuario(
        uid: String,
        nombreVisible: String,
        nombreUsuario: String,
        fotoUrl: String,
        amigosUids: List<String>
    ) {
        nombreAutorActual = nombreVisible.trim().ifBlank {
            if (nombreUsuario.isNotBlank()) "@$nombreUsuario" else "Aventurero"
        }
        usuarioAutorActual = nombreUsuario.trim()
        fotoAutorActual = fotoUrl.trim()

        val amigosSet = amigosUids.toSet()

        if (uid.isBlank()) {
            uidActual = ""
            FcmTokenManager.chatAbiertoConUid = ""
            tablonJob?.cancel()
            chatsJob?.cancel()
            mensajesJob?.cancel()
            solicitudesRecibidasJob?.cancel()
            solicitudesEnviadasJob?.cancel()
            escaneoRadarJob?.cancel()
            clavesAutoPublicadas.clear()
            aplausosEnCurso.clear()
            hazanasEliminando.clear()
            _uiState.value = GremioUiState()
            return
        }

        if (uid == uidActual && tablonJob?.isActive == true) {
            _uiState.update { it.copy(amigosUids = amigosSet) }
            return
        }

        uidActual = uid
        clavesAutoPublicadas.clear()
        aplausosEnCurso.clear()
        hazanasEliminando.clear()
        _uiState.update {
            it.copy(
                uidActual = uid,
                amigosUids = amigosSet,
                cargandoTablon = true,
                cargandoChats = true,
                mensajeError = null
            )
        }

        iniciarObservacionTablon()
        iniciarObservacionChats(uid)
        iniciarObservacionSolicitudes(uid)
    }

    private fun iniciarObservacionTablon() {
        tablonJob?.cancel()
        tablonJob = viewModelScope.launch {
            repository.observarHazanas().collect { resultado ->
                resultado.fold(
                    onSuccess = { lista ->
                        _uiState.update {
                            it.copy(
                                todasLasHazanas = lista,
                                cargandoTablon = false,
                                mensajeError = null
                            )
                        }
                    },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(
                                cargandoTablon = false,
                                mensajeError = err.localizedMessage ?: "No se pudo sincronizar el Tablón."
                            )
                        }
                    }
                )
            }
        }
    }

    private fun iniciarObservacionChats(uid: String) {
        chatsJob?.cancel()
        chatsJob = viewModelScope.launch {
            repository.observarChatsUsuario(uid).collect { resultado ->
                resultado.fold(
                    onSuccess = { lista ->
                        _uiState.update {
                            it.copy(
                                chats = lista,
                                cargandoChats = false
                            )
                        }
                        val activo = _uiState.value.amigoChatActivoUid
                        if (activo.isNotBlank()) {
                            val sinLeerEnActivo = lista
                                .firstOrNull { it.obtenerUidContraparte(uid) == activo }
                                ?.obtenerNoLeidos(uid) ?: 0
                            if (sinLeerEnActivo > 0) {
                                marcarChatComoLeido(activo)
                            }
                        }
                    },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(
                                cargandoChats = false,
                                mensajeError = err.localizedMessage ?: "No se pudieron cargar tus chats."
                            )
                        }
                    }
                )
            }
        }
    }

    private fun iniciarObservacionSolicitudes(uid: String) {
        solicitudesRecibidasJob?.cancel()
        solicitudesRecibidasJob = viewModelScope.launch {
            repository.observarSolicitudesRecibidas(uid).collect { resultado ->
                resultado.fold(
                    onSuccess = { lista ->
                        _uiState.update { it.copy(solicitudesRecibidas = lista) }
                    },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(mensajeError = err.localizedMessage ?: "No se pudieron cargar las solicitudes.")
                        }
                    }
                )
            }
        }

        solicitudesEnviadasJob?.cancel()
        solicitudesEnviadasJob = viewModelScope.launch {
            repository.observarSolicitudesEnviadas(uid).collect { resultado ->
                resultado.fold(
                    onSuccess = { lista ->
                        _uiState.update { it.copy(solicitudesEnviadas = lista) }
                    },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(mensajeError = err.localizedMessage ?: "No se pudieron cargar tus solicitudes enviadas.")
                        }
                    }
                )
            }
        }
    }

    fun publicarHazanaManual(titulo: String, detalle: String) {
        if (uidActual.isBlank() || _uiState.value.publicandoHazana) return
        val tituloLimpio = titulo.trim()
        val detalleLimpio = detalle.trim()
        if (tituloLimpio.length < 3) {
            _uiState.update { it.copy(mensajeError = "Escribe al menos 3 caracteres para tu publicación.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(publicandoHazana = true, mensajeError = null) }
            val res = repository.publicarHazana(
                autorUid = uidActual,
                autorNombre = nombreAutorActual,
                autorUsuario = usuarioAutorActual,
                autorFotoUrl = fotoAutorActual,
                tipo = TipoHazana.NOTA,
                titulo = tituloLimpio,
                detalle = detalleLimpio
            )
            res.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            publicandoHazana = false,
                            mensajeFeedback = "Hazaña publicada en el Tablón del Gremio."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            publicandoHazana = false,
                            mensajeError = err.localizedMessage ?: "No se pudo publicar en el Tablón."
                        )
                    }
                }
            )
        }
    }

    fun publicarHazanaAutomatica(
        claveUnica: String,
        tipo: TipoHazana,
        titulo: String,
        detalle: String
    ) {
        if (uidActual.isBlank()) return
        if (!clavesAutoPublicadas.add("${uidActual}_$claveUnica")) return

        viewModelScope.launch {
            repository.publicarHazana(
                autorUid = uidActual,
                autorNombre = nombreAutorActual,
                autorUsuario = usuarioAutorActual,
                autorFotoUrl = fotoAutorActual,
                tipo = tipo,
                titulo = titulo,
                detalle = detalle
            )
        }
    }

    fun alternarAplauso(hazana: HazanaGremio) {
        if (uidActual.isBlank() || hazana.id.isBlank()) return
        if (!aplausosEnCurso.add(hazana.id)) return
        val yaAplaudio = hazana.aplausosUids.contains(uidActual)

        viewModelScope.launch {
            try {
                repository.alternarAplauso(hazana.id, uidActual, yaAplaudio)
                    .onFailure { err ->
                        _uiState.update {
                            it.copy(mensajeError = err.localizedMessage ?: "No se pudo registrar tu reacción.")
                        }
                    }
            } finally {
                aplausosEnCurso.remove(hazana.id)
            }
        }
    }

    fun eliminarHazana(hazanaId: String) {
        if (uidActual.isBlank() || hazanaId.isBlank()) return
        if (!hazanasEliminando.add(hazanaId)) return

        viewModelScope.launch {
            try {
                repository.eliminarHazana(hazanaId).fold(
                    onSuccess = {
                        _uiState.update { it.copy(mensajeFeedback = "Publicación eliminada del Tablón.") }
                    },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(mensajeError = err.localizedMessage ?: "No se pudo eliminar la publicación.")
                        }
                    }
                )
            } finally {
                hazanasEliminando.remove(hazanaId)
            }
        }
    }

    // RADAR DE CAMPUS (PROXIMIDAD GPS)

    fun escanearAventurerosCercanos(
        context: Context,
        compartirUbicacionPropia: Boolean,
        onUbicacionPropiaCapturada: (Double, Double) -> Unit = { _, _ -> }
    ) {
        if (uidActual.isBlank()) return
        if (_uiState.value.escaneandoCercanos && !compartirUbicacionPropia) return

        val appContext = context.applicationContext
        escaneoRadarJob?.cancel()
        escaneoRadarJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    escaneandoCercanos = true,
                    gpsRadarDesactivado = false,
                    errorRadarGps = null
                )
            }

            when (val gps = ProximidadGpsHelper.capturarUbicacionAproximada(appContext)) {
                is ResultadoGpsProximidad.Exito -> {
                    if (compartirUbicacionPropia) {
                        onUbicacionPropiaCapturada(gps.latitudAproximada, gps.longitudAproximada)
                    }

                    val res = repository.buscarUsuariosCercanos(
                        uidPropio = uidActual,
                        latPropia = gps.latitudAproximada,
                        lonPropia = gps.longitudAproximada
                    )
                    res.fold(
                        onSuccess = { lista ->
                            _uiState.update {
                                it.copy(
                                    usuariosCercanos = lista,
                                    escaneandoCercanos = false,
                                    escaneoCercanosRealizado = true,
                                    gpsRadarDesactivado = false,
                                    errorRadarGps = null
                                )
                            }
                        },
                        onFailure = { err ->
                            _uiState.update {
                                it.copy(
                                    escaneandoCercanos = false,
                                    gpsRadarDesactivado = false,
                                    errorRadarGps = err.localizedMessage ?: "No se pudieron buscar usuarios cercanos."
                                )
                            }
                        }
                    )
                }

                ResultadoGpsProximidad.SinPermiso -> {
                    _uiState.update {
                        it.copy(
                            escaneandoCercanos = false,
                            gpsRadarDesactivado = false,
                            errorRadarGps = "Concede el permiso de ubicación para usar el Radar de Campus."
                        )
                    }
                }

                ResultadoGpsProximidad.GpsDesactivado -> {
                    _uiState.update {
                        it.copy(
                            escaneandoCercanos = false,
                            gpsRadarDesactivado = true,
                            errorRadarGps = "Activa el GPS de tu teléfono para buscar compañeros cercanos."
                        )
                    }
                }

                ResultadoGpsProximidad.NoDisponible -> {
                    _uiState.update {
                        it.copy(
                            escaneandoCercanos = false,
                            gpsRadarDesactivado = false,
                            errorRadarGps = "No se pudo obtener señal GPS en este momento. Intenta de nuevo."
                        )
                    }
                }

                is ResultadoGpsProximidad.Error -> {
                    _uiState.update {
                        it.copy(
                            escaneandoCercanos = false,
                            gpsRadarDesactivado = false,
                            errorRadarGps = gps.mensaje
                        )
                    }
                }
            }
        }
    }

    fun registrarErrorPermisoRadarGps() {
        _uiState.update {
            it.copy(
                escaneandoCercanos = false,
                gpsRadarDesactivado = false,
                errorRadarGps = "Permiso de ubicación rechazado. Actívalo para descubrir compañeros cercanos."
            )
        }
    }

    fun limpiarErrorRadarGps() {
        _uiState.update { it.copy(errorRadarGps = null, gpsRadarDesactivado = false) }
    }

    // SOLICITUDES DE AMISTAD

    fun enviarSolicitudAmistad(
        paraUid: String,
        paraNombre: String,
        paraUsuario: String,
        paraFotoUrl: String
    ) {
        if (uidActual.isBlank() || paraUid.isBlank()) return
        if (paraUid in _uiState.value.amigosUids) return
        if (_uiState.value.procesandoSolicitudId != null) return

        viewModelScope.launch {
            _uiState.update { it.copy(procesandoSolicitudId = paraUid, mensajeError = null) }
            val res = repository.enviarSolicitudAmistad(
                deUid = uidActual,
                deNombre = nombreAutorActual,
                deUsuario = usuarioAutorActual,
                deFotoUrl = fotoAutorActual,
                paraUid = paraUid,
                paraNombre = paraNombre,
                paraUsuario = paraUsuario,
                paraFotoUrl = paraFotoUrl
            )
            res.fold(
                onSuccess = { resultado ->
                    val mensaje = if (resultado == ResultadoEnvioSolicitud.YA_EXISTE_SOLICITUD_RECIBIDA) {
                        "Esta persona ya te envió una solicitud de amistad."
                    } else {
                        viewModelScope.launch {
                            PushNotificationSender.enviarNotificacionSolicitudAmistad(
                                paraUid = paraUid,
                                nombreEmisor = nombreAutorActual
                            )
                        }
                        "Solicitud de amistad enviada."
                    }
                    _uiState.update {
                        it.copy(
                            procesandoSolicitudId = null,
                            mensajeFeedback = mensaje
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            procesandoSolicitudId = null,
                            mensajeError = err.localizedMessage ?: "No se pudo enviar la solicitud de amistad."
                        )
                    }
                }
            )
        }
    }

    fun aceptarSolicitudAmistad(
        solicitud: SolicitudAmistad,
        onAmistadMutuaConfirmada: () -> Unit = {}
    ) {
        if (uidActual.isBlank() || solicitud.id.isBlank()) return
        if (_uiState.value.procesandoSolicitudId != null) return

        viewModelScope.launch {
            _uiState.update { it.copy(procesandoSolicitudId = solicitud.id, mensajeError = null) }
            repository.aceptarSolicitudAmistad(solicitud).fold(
                onSuccess = {
                    onAmistadMutuaConfirmada()
                    viewModelScope.launch {
                        PushNotificationSender.enviarNotificacionSolicitudAceptada(
                            paraUid = solicitud.deUid,
                            nombreAceptador = nombreAutorActual
                        )
                    }
                    _uiState.update {
                        it.copy(
                            procesandoSolicitudId = null,
                            mensajeFeedback = "Aceptaste la solicitud de ${solicitud.deNombre.ifBlank { "@${solicitud.deUsuario}" }}."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            procesandoSolicitudId = null,
                            mensajeError = err.localizedMessage ?: "No se pudo aceptar la solicitud."
                        )
                    }
                }
            )
        }
    }

    fun rechazarOCancelarSolicitud(solicitudId: String, esCancelacionPropia: Boolean) {
        if (uidActual.isBlank() || solicitudId.isBlank()) return
        if (_uiState.value.procesandoSolicitudId != null) return

        viewModelScope.launch {
            _uiState.update { it.copy(procesandoSolicitudId = solicitudId, mensajeError = null) }
            repository.eliminarSolicitudAmistad(solicitudId).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            procesandoSolicitudId = null,
                            mensajeFeedback = if (esCancelacionPropia) {
                                "Solicitud de amistad cancelada."
                            } else {
                                "Solicitud de amistad rechazada."
                            }
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            procesandoSolicitudId = null,
                            mensajeError = err.localizedMessage ?: "No se pudo actualizar la solicitud."
                        )
                    }
                }
            )
        }
    }

    // CHATS

    fun abrirChatConAmigo(amigoUid: String) {
        if (uidActual.isBlank() || amigoUid.isBlank()) return
        FcmTokenManager.chatAbiertoConUid = amigoUid
        marcarChatComoLeido(amigoUid)

        if (_uiState.value.amigoChatActivoUid == amigoUid && mensajesJob?.isActive == true) return

        mensajesJob?.cancel()
        _uiState.update {
            it.copy(
                amigoChatActivoUid = amigoUid,
                mensajesChatActivo = emptyList(),
                cargandoMensajes = true,
                mensajeError = null
            )
        }

        mensajesJob = viewModelScope.launch {
            repository.observarMensajesChat(uidActual, amigoUid).collect { resultado ->
                resultado.fold(
                    onSuccess = { mensajes ->
                        _uiState.update {
                            it.copy(
                                mensajesChatActivo = mensajes,
                                cargandoMensajes = false
                            )
                        }
                        if (mensajes.lastOrNull()?.autorUid == amigoUid) {
                            marcarChatComoLeido(amigoUid)
                        }
                    },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(
                                cargandoMensajes = false,
                                mensajeError = err.localizedMessage ?: "No se pudieron cargar los mensajes."
                            )
                        }
                    }
                )
            }
        }
    }

    fun marcarChatComoLeido(amigoUid: String) {
        if (uidActual.isBlank() || amigoUid.isBlank()) return
        viewModelScope.launch {
            repository.marcarChatComoLeido(uidActual, amigoUid)
        }
    }

    fun cerrarChatActivo() {
        FcmTokenManager.chatAbiertoConUid = ""
        mensajesJob?.cancel()
        _uiState.update {
            it.copy(
                amigoChatActivoUid = "",
                mensajesChatActivo = emptyList(),
                cargandoMensajes = false
            )
        }
    }

    fun enviarMensajeChat(amigoUid: String, texto: String) {
        if (uidActual.isBlank() || amigoUid.isBlank() || texto.isBlank()) return
        if (_uiState.value.enviandoMensaje) return
        val textoLimpio = texto.trim()

        viewModelScope.launch {
            _uiState.update { it.copy(enviandoMensaje = true, mensajeError = null) }
            val res = repository.enviarMensajeChat(
                uidEmisor = uidActual,
                nombreEmisor = nombreAutorActual,
                uidReceptor = amigoUid,
                texto = textoLimpio
            )
            res.fold(
                onSuccess = {
                    _uiState.update { it.copy(enviandoMensaje = false) }
                    viewModelScope.launch {
                        PushNotificationSender.enviarNotificacionChat(
                            paraUid = amigoUid,
                            nombreEmisor = nombreAutorActual,
                            textoMensaje = textoLimpio
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            enviandoMensaje = false,
                            mensajeError = err.localizedMessage ?: "No se pudo enviar el mensaje."
                        )
                    }
                }
            )
        }
    }

    fun limpiarMensajesEstado() {
        _uiState.update { it.copy(mensajeFeedback = null, mensajeError = null) }
    }
}