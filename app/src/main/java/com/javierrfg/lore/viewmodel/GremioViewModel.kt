package com.javierrfg.lore.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.javierrfg.lore.model.HazanaGremio
import com.javierrfg.lore.model.MensajeChatGremio
import com.javierrfg.lore.model.ResumenChatGremio
import com.javierrfg.lore.model.TipoHazana
import com.javierrfg.lore.repository.GremioRepository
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
    val mensajeFeedback: String? = null,
    val mensajeError: String? = null
) {
    /**
     * Muestra solo tus hazañas y las de tus amigos para mantener el Tablón privado y relevante.
     */
    val hazanasVisibles: List<HazanaGremio>
        get() = todasLasHazanas.filter { it.autorUid == uidActual || it.autorUid in amigosUids }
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

    private val clavesAutoPublicadas = mutableSetOf<String>()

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
            tablonJob?.cancel()
            chatsJob?.cancel()
            mensajesJob?.cancel()
            clavesAutoPublicadas.clear()
            _uiState.value = GremioUiState()
            return
        }

        if (uid == uidActual && tablonJob?.isActive == true) {
            _uiState.update { it.copy(amigosUids = amigosSet) }
            return
        }

        uidActual = uid
        clavesAutoPublicadas.clear()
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

    fun publicarHazanaManual(titulo: String, detalle: String) {
        if (uidActual.isBlank()) return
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
        val yaAplaudio = hazana.aplausosUids.contains(uidActual)
        viewModelScope.launch {
            repository.alternarAplauso(hazana.id, uidActual, yaAplaudio)
                .onFailure { err ->
                    _uiState.update {
                        it.copy(mensajeError = err.localizedMessage ?: "No se pudo registrar tu reacción.")
                    }
                }
        }
    }

    fun eliminarHazana(hazanaId: String) {
        if (uidActual.isBlank() || hazanaId.isBlank()) return
        viewModelScope.launch {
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
        }
    }

    fun abrirChatConAmigo(amigoUid: String) {
        if (uidActual.isBlank() || amigoUid.isBlank()) return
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

    fun cerrarChatActivo() {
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
        viewModelScope.launch {
            _uiState.update { it.copy(enviandoMensaje = true, mensajeError = null) }
            val res = repository.enviarMensajeChat(
                uidEmisor = uidActual,
                nombreEmisor = nombreAutorActual,
                uidReceptor = amigoUid,
                texto = texto
            )
            res.fold(
                onSuccess = {
                    _uiState.update { it.copy(enviandoMensaje = false) }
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