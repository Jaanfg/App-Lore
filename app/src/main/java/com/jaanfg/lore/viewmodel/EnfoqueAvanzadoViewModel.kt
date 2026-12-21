package com.jaanfg.lore.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jaanfg.lore.nfc.EventoLecturaNfc
import com.jaanfg.lore.nfc.NfcLoreHelper
import com.jaanfg.lore.nfc.PartyRaidHceBridge
import com.jaanfg.lore.repository.PresenciaEstudioRepository
import com.jaanfg.lore.repository.PresenciaEstudioVivo
import com.jaanfg.lore.service.EnfoqueForegroundService
import com.jaanfg.lore.service.EstadoServicioEnfoque
import com.jaanfg.lore.util.ModoEscudoRealHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EnfoqueAvanzadoUiState(
    val servicio: EstadoServicioEnfoque = EstadoServicioEnfoque(),
    val companerosEnVivo: List<PresenciaEstudioVivo> = emptyList(),
    val compartirPresenciaVivo: Boolean = true,
    val usarEscudoRealDnd: Boolean = false,
    val permisoEscudoRealConcedido: Boolean = false,

    // Capa NFC opcional
    val soportaNfc: Boolean = false,
    val nfcEncendido: Boolean = false,
    val tagLlaveMazmorra: String = "",
    val esperandoVincularLlave: Boolean = false,
    val modoAnfitrionPartyRaid: Boolean = false,
    val lectorNfcActivo: Boolean = false,

    val mensajeFeedback: String? = null,
    val mensajeError: String? = null
)

class EnfoqueAvanzadoViewModel(
    private val presenciaRepo: PresenciaEstudioRepository = PresenciaEstudioRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(EnfoqueAvanzadoUiState())
    val uiState: StateFlow<EnfoqueAvanzadoUiState> = _uiState.asStateFlow()

    private var uidActual: String = ""
    private var nombreActual: String = ""
    private var inicialesActuales: String = "L"
    private var presenciaJob: Job? = null
    private var ultimoCompletadoProcesado: Long = 0L

    init {
        viewModelScope.launch {
            EnfoqueForegroundService.estado.collect { estadoSrv ->
                val antesActivo = _uiState.value.servicio.activo
                _uiState.update { it.copy(servicio = estadoSrv) }

                if (antesActivo && !estadoSrv.activo && uidActual.isNotBlank()) {
                    presenciaRepo.desactivarPresencia(uidActual)
                }
            }
        }
    }

    fun establecerContextoUsuario(
        context: Context,
        uid: String,
        nombreVisible: String,
        iniciales: String
    ) {
        nombreActual = nombreVisible.ifBlank { "Aventurero" }
        inicialesActuales = iniciales.ifBlank { "L" }
        refrescarCapacidadesDispositivo(context)

        if (uid == uidActual && presenciaJob?.isActive == true) return
        uidActual = uid
        presenciaJob?.cancel()

        if (uid.isBlank()) {
            PartyRaidHceBridge.emisionActiva = false
            _uiState.update { it.copy(companerosEnVivo = emptyList(), modoAnfitrionPartyRaid = false) }
            return
        }

        presenciaJob = viewModelScope.launch {
            presenciaRepo.observarEstudiantesEnVivo().collect { lista ->
                _uiState.update { it.copy(companerosEnVivo = lista) }
            }
        }
    }

    fun refrescarCapacidadesDispositivo(context: Context) {
        val permisoDnd = ModoEscudoRealHelper.tienePermisoNoMolestar(context)
        val soportaNfc = NfcLoreHelper.soportaNfc(context)
        val nfcEncendido = NfcLoreHelper.nfcEstaEncendido(context)
        val tagGuardado = NfcLoreHelper.obtenerTagLlaveGuardado(context)

        _uiState.update { state ->
            state.copy(
                permisoEscudoRealConcedido = permisoDnd,
                usarEscudoRealDnd = if (permisoDnd) state.usarEscudoRealDnd else false,
                soportaNfc = soportaNfc,
                nfcEncendido = nfcEncendido,
                tagLlaveMazmorra = tagGuardado
            )
        }
    }

    fun cambiarCompartirPresencia(activo: Boolean) {
        _uiState.update { it.copy(compartirPresenciaVivo = activo) }
    }

    fun cambiarUsarEscudoReal(context: Context, activo: Boolean) {
        if (activo && !ModoEscudoRealHelper.tienePermisoNoMolestar(context)) {
            ModoEscudoRealHelper.abrirAjustesPermisoNoMolestar(context)
            _uiState.update {
                it.copy(
                    mensajeFeedback = "Concede permiso de No Molestar a Lore y vuelve para activar Escudo Real."
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                permisoEscudoRealConcedido = ModoEscudoRealHelper.tienePermisoNoMolestar(context),
                usarEscudoRealDnd = activo
            )
        }
    }

    fun iniciarBloqueVivo(
        context: Context,
        titulo: String,
        asignatura: String,
        duracionSegundos: Int,
        esPartyRaid: Boolean = false,
        companeroRaid: String = ""
    ) {
        val state = _uiState.value
        val usarDnd = state.usarEscudoRealDnd && ModoEscudoRealHelper.tienePermisoNoMolestar(context)

        EnfoqueForegroundService.iniciar(
            context = context,
            titulo = titulo,
            asignatura = asignatura,
            duracionSegundos = duracionSegundos,
            usarEscudoReal = usarDnd,
            esPartyRaid = esPartyRaid,
            companeroRaid = companeroRaid
        )

        if (state.compartirPresenciaVivo && uidActual.isNotBlank()) {
            viewModelScope.launch {
                presenciaRepo.publicarPresenciaActiva(
                    uid = uidActual,
                    nombreVisible = nombreActual,
                    iniciales = inicialesActuales,
                    asignatura = asignatura,
                    tituloBloque = if (esPartyRaid && companeroRaid.isNotBlank()) "Party Raid con $companeroRaid" else titulo,
                    duracionSegundos = duracionSegundos
                )
            }
        }
    }

    fun detenerBloqueVivo(context: Context) {
        EnfoqueForegroundService.detener(context)
        if (uidActual.isNotBlank()) {
            viewModelScope.launch { presenciaRepo.desactivarPresencia(uidActual) }
        }
    }

    fun consumirRecompensaSiCompletado(onAcreditar: (minutos: Int, fuePartyRaid: Boolean) -> Unit) {
        val srv = _uiState.value.servicio
        if (srv.completadoId > 0L && srv.completadoId != ultimoCompletadoProcesado) {
            ultimoCompletadoProcesado = srv.completadoId
            onAcreditar(srv.minutosCompletadosUltimo, srv.ultimoFuePartyRaid)
            val bonoTexto = if (srv.ultimoFuePartyRaid) " (con bono cooperativo Party Raid)" else ""
            _uiState.update {
                it.copy(mensajeFeedback = "¡Bloque de enfoque completado$bonoTexto! Recompensa acreditada.")
            }
        }
    }

    fun iniciarVinculacionLlaveMazmorra() {
        PartyRaidHceBridge.emisionActiva = false
        _uiState.update {
            it.copy(
                modoAnfitrionPartyRaid = false,
                esperandoVincularLlave = true,
                lectorNfcActivo = true,
                mensajeFeedback = "Acerca ahora tu sticker o tarjeta NFC para vincular tu Llave de Mazmorra."
            )
        }
    }

    fun activarEscuchaNfcParaIniciar() {
        PartyRaidHceBridge.emisionActiva = false
        _uiState.update {
            it.copy(
                modoAnfitrionPartyRaid = false,
                esperandoVincularLlave = false,
                lectorNfcActivo = true,
                mensajeFeedback = "Acerca tu Llave NFC o el teléfono de un amigo en modo Anfitrión Party Raid."
            )
        }
    }

    fun alternarModoAnfitrionPartyRaid(activar: Boolean) {
        PartyRaidHceBridge.uidAnfitrion = uidActual
        PartyRaidHceBridge.nombreAnfitrion = nombreActual
        PartyRaidHceBridge.emisionActiva = activar
        _uiState.update {
            it.copy(
                modoAnfitrionPartyRaid = activar,
                lectorNfcActivo = if (activar) false else it.lectorNfcActivo,
                esperandoVincularLlave = false,
                mensajeFeedback = if (activar) {
                    "Modo Anfitrión Party Raid activo: acerca la espalda de tu teléfono al de tu compañero."
                } else {
                    "Modo Anfitrión Party Raid desactivado."
                }
            )
        }
    }

    fun desvincularLlaveMazmorra(context: Context) {
        NfcLoreHelper.borrarTagLlave(context)
        _uiState.update {
            it.copy(
                tagLlaveMazmorra = "",
                esperandoVincularLlave = false,
                lectorNfcActivo = false,
                mensajeFeedback = "Llave de Mazmorra desvinculada."
            )
        }
    }

    fun cancelarEscuchaNfc() {
        _uiState.update {
            it.copy(
                esperandoVincularLlave = false,
                lectorNfcActivo = false
            )
        }
    }

    fun procesarEventoNfc(
        context: Context,
        evento: EventoLecturaNfc,
        asignaturaActiva: String
    ) {
        val state = _uiState.value
        when (evento) {
            is EventoLecturaNfc.LlaveMazmorra -> {
                if (state.esperandoVincularLlave || state.tagLlaveMazmorra.isBlank()) {
                    NfcLoreHelper.guardarTagLlave(context, evento.tagIdHex)
                    _uiState.update {
                        it.copy(
                            tagLlaveMazmorra = evento.tagIdHex,
                            esperandoVincularLlave = false,
                            lectorNfcActivo = false,
                            mensajeFeedback = "Llave de Mazmorra vinculada (${evento.tagIdHex.take(11)})."
                        )
                    }
                } else if (state.tagLlaveMazmorra.equals(evento.tagIdHex, ignoreCase = true)) {
                    _uiState.update {
                        it.copy(
                            lectorNfcActivo = false,
                            mensajeFeedback = "¡Llave de Mazmorra reconocida! Iniciando bloque de 25 min."
                        )
                    }
                    iniciarBloqueVivo(
                        context = context,
                        titulo = "Mazmorra NFC (25 min)",
                        asignatura = asignaturaActiva,
                        duracionSegundos = 25 * 60
                    )
                } else {
                    _uiState.update {
                        it.copy(
                            lectorNfcActivo = false,
                            mensajeError = "Esa etiqueta NFC no coincide con tu Llave de Mazmorra guardada."
                        )
                    }
                }
            }

            is EventoLecturaNfc.PartyRaidDetectado -> {
                _uiState.update {
                    it.copy(
                        lectorNfcActivo = false,
                        esperandoVincularLlave = false,
                        mensajeFeedback = "⚔️ ¡Party Raid NFC iniciada con ${evento.nombreAmigo}!"
                    )
                }
                iniciarBloqueVivo(
                    context = context,
                    titulo = "Party Raid (25 min)",
                    asignatura = asignaturaActiva,
                    duracionSegundos = 25 * 60,
                    esPartyRaid = true,
                    companeroRaid = evento.nombreAmigo
                )
            }
        }
    }

    fun limpiarMensajes() {
        _uiState.update { it.copy(mensajeFeedback = null, mensajeError = null) }
    }

    override fun onCleared() {
        PartyRaidHceBridge.emisionActiva = false
        super.onCleared()
    }
}