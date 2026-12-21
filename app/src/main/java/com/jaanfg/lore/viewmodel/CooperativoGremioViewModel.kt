package com.jaanfg.lore.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jaanfg.lore.model.MisionGrupalIaGremio
import com.jaanfg.lore.model.RaidCooperativaGremio
import com.jaanfg.lore.repository.CooperativoGremioRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CooperativoGremioUiState(
    val raids: List<RaidCooperativaGremio> = emptyList(),
    val misionesGrupales: List<MisionGrupalIaGremio> = emptyList(),
    val procesandoAccion: Boolean = false,
    val mensajeFeedback: String? = null,
    val mensajeError: String? = null
)

class CooperativoGremioViewModel(
    private val repository: CooperativoGremioRepository = CooperativoGremioRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(CooperativoGremioUiState())
    val uiState: StateFlow<CooperativoGremioUiState> = _uiState.asStateFlow()

    private var uidActual: String = ""
    private var nombreActual: String = ""
    private var amigosActualesUids: List<String> = emptyList()
    private var raidsJob: Job? = null
    private var misionesJob: Job? = null

    fun establecerContextoUsuario(
        uid: String,
        nombreVisible: String,
        amigosUids: List<String>
    ) {
        nombreActual = nombreVisible.ifBlank { "Aventurero" }
        amigosActualesUids = amigosUids

        if (uid == uidActual && raidsJob?.isActive == true && misionesJob?.isActive == true) {
            return
        }

        uidActual = uid
        raidsJob?.cancel()
        misionesJob?.cancel()

        if (uid.isBlank()) {
            _uiState.value = CooperativoGremioUiState()
            return
        }

        raidsJob = viewModelScope.launch {
            repository.observarRaids(uid).collect { listaRaids ->
                _uiState.update { it.copy(raids = listaRaids) }
            }
        }

        misionesJob = viewModelScope.launch {
            repository.observarMisionesGrupales(uid).collect { listaMisiones ->
                _uiState.update { it.copy(misionesGrupales = listaMisiones) }
            }
        }
    }

    fun crearRaid(titulo: String, asignatura: String) {
        if (uidActual.isBlank() || _uiState.value.procesandoAccion) return
        if (titulo.trim().length < 3) return

        viewModelScope.launch {
            _uiState.update { it.copy(procesandoAccion = true, mensajeError = null) }
            repository.crearRaidCooperativa(
                titulo = titulo,
                asignatura = asignatura,
                creadorUid = uidActual,
                creadorNombre = nombreActual,
                amigosUids = amigosActualesUids
            ).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            procesandoAccion = false,
                            mensajeFeedback = "Raid \"${titulo.trim()}\" creada para tu Gremio."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            procesandoAccion = false,
                            mensajeError = err.message ?: "No se pudo crear la Raid cooperativa."
                        )
                    }
                }
            )
        }
    }

    fun atacarRaid(
        raid: RaidCooperativaGremio,
        nivelJugador: Int,
        rachaDias: Int,
        bonoMultiplicador: Float = 1f
    ) {
        if (uidActual.isBlank() || _uiState.value.procesandoAccion || raid.derrotada) return
        val danoBase = (95 + (nivelJugador * 16) + (rachaDias * 10)).coerceIn(100, 380)
        val dano = (danoBase * bonoMultiplicador.coerceAtLeast(1f)).toInt()
        val sufijoBono = if (bonoMultiplicador > 1f) " (Golpe Territorial +25%)" else ""

        viewModelScope.launch {
            _uiState.update { it.copy(procesandoAccion = true, mensajeError = null) }
            repository.atacarRaid(
                raidId = raid.id,
                uid = uidActual,
                nombreVisible = nombreActual,
                dano = dano
            ).fold(
                onSuccess = { fueGolpeFinal ->
                    val msg = if (fueGolpeFinal) {
                        "¡Golpe final de $dano HP$sufijoBono! Derrotaron \"${raid.titulo}\". Reclama tu botín."
                    } else {
                        "¡Aportaste $dano HP de daño$sufijoBono en \"${raid.titulo}\"!"
                    }
                    _uiState.update {
                        it.copy(procesandoAccion = false, mensajeFeedback = msg)
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            procesandoAccion = false,
                            mensajeError = err.message ?: "No se pudo registrar tu ataque."
                        )
                    }
                }
            )
        }
    }

    fun reclamarBotinRaid(
        raid: RaidCooperativaGremio,
        onAcreditarRecompensa: (xp: Int, monedas: Int, tituloRaid: String) -> Unit
    ) {
        if (uidActual.isBlank() || _uiState.value.procesandoAccion) return
        if (!raid.derrotada || uidActual in raid.recompensasReclamadasUids) return

        viewModelScope.launch {
            _uiState.update { it.copy(procesandoAccion = true, mensajeError = null) }
            repository.marcarBotinRaidReclamado(raid.id, uidActual).fold(
                onSuccess = {
                    onAcreditarRecompensa(raid.recompensaXp, raid.recompensaMonedas, raid.titulo)
                    _uiState.update {
                        it.copy(
                            procesandoAccion = false,
                            mensajeFeedback = "¡Botín de Raid reclamado! +${raid.recompensaXp} XP y +${raid.recompensaMonedas} monedas."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            procesandoAccion = false,
                            mensajeError = err.message ?: "No se pudo reclamar el botín de la Raid."
                        )
                    }
                }
            )
        }
    }

    fun crearMisionGrupal(
        titulo: String,
        descripcion: String,
        asignatura: String
    ) {
        if (uidActual.isBlank() || _uiState.value.procesandoAccion) return
        if (titulo.trim().length < 3) return

        viewModelScope.launch {
            _uiState.update { it.copy(procesandoAccion = true, mensajeError = null) }
            repository.crearMisionGrupal(
                titulo = titulo,
                descripcion = descripcion,
                asignatura = asignatura,
                creadorUid = uidActual,
                creadorNombre = nombreActual,
                amigosUids = amigosActualesUids
            ).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            procesandoAccion = false,
                            mensajeFeedback = "Misión grupal \"${titulo.trim()}\" publicada para tu equipo."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            procesandoAccion = false,
                            mensajeError = err.message ?: "No se pudo crear la misión grupal."
                        )
                    }
                }
            )
        }
    }

    fun completarMisionGrupal(
        mision: MisionGrupalIaGremio,
        onAcreditarRecompensa: (xp: Int, tituloMision: String) -> Unit
    ) {
        if (uidActual.isBlank() || _uiState.value.procesandoAccion) return
        if (mision.yaCompletadaPor(uidActual)) return

        viewModelScope.launch {
            _uiState.update { it.copy(procesandoAccion = true, mensajeError = null) }
            repository.marcarMisionGrupalCompletada(mision.id, uidActual).fold(
                onSuccess = {
                    onAcreditarRecompensa(mision.recompensaXp, mision.titulo)
                    _uiState.update {
                        it.copy(
                            procesandoAccion = false,
                            mensajeFeedback = "¡Misión grupal completada! +${mision.recompensaXp} XP."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            procesandoAccion = false,
                            mensajeError = err.message ?: "No se pudo completar la misión grupal."
                        )
                    }
                }
            )
        }
    }

    fun limpiarMensajes() {
        _uiState.update { it.copy(mensajeFeedback = null, mensajeError = null) }
    }
}