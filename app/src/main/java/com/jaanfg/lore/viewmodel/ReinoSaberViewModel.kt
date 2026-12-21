package com.jaanfg.lore.viewmodel

import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestore
import com.jaanfg.lore.model.DatosLoreWrapped
import com.jaanfg.lore.model.DivisionLiga
import com.jaanfg.lore.model.JefeMundialEstado
import com.jaanfg.lore.model.PaletaLoreWrapped
import com.jaanfg.lore.model.ParticipanteLiga
import com.jaanfg.lore.model.PerfilPublicoUsuario
import com.jaanfg.lore.repository.ReinoSaberRepository
import com.jaanfg.lore.util.EstadoVentanaJefeMundial
import com.jaanfg.lore.util.LoreWrappedGenerator
import com.jaanfg.lore.util.TemporadaSemanalHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.ZoneId

data class ReinoSaberUiState(
    val jefeMundial: JefeMundialEstado = JefeMundialEstado(),
    val ventanaJefe: EstadoVentanaJefeMundial = TemporadaSemanalHelper.evaluarVentanaJefeMundial(),
    val cargandoJefe: Boolean = false,
    val atacandoJefe: Boolean = false,
    val reclamandoBotinJefe: Boolean = false,
    val ataquesRealizadosHoy: Int = 0,
    val limiteAtaquesDiarios: Int = 3,

    val claveSemanaLiga: String = TemporadaSemanalHelper.claveSemanaActual(),
    val participantesLiga: List<ParticipanteLiga> = emptyList(),
    val divisionActual: DivisionLiga = DivisionLiga.BRONCE,
    val enviandoToqueUid: String? = null,

    val generandoWrapped: Boolean = false,
    val paletaWrappedSeleccionada: PaletaLoreWrapped = PaletaLoreWrapped.PERGAMINO_CLASICO,

    val mensajeFeedback: String? = null,
    val mensajeError: String? = null
) {
    val ataquesRestantesHoy: Int
        get() = (limiteAtaquesDiarios - ataquesRealizadosHoy).coerceAtLeast(0)
}

class ReinoSaberViewModel(
    private val repository: ReinoSaberRepository = ReinoSaberRepository(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : ViewModel() {

    companion object {
        private const val PREFS_REINO = "lore_reino_saber_prefs"
        private val ZONA_CHILE: ZoneId = ZoneId.of("America/Santiago")
    }

    private val _uiState = MutableStateFlow(ReinoSaberUiState())
    val uiState: StateFlow<ReinoSaberUiState> = _uiState.asStateFlow()

    private var uidActual: String = ""
    private var observacionJefeJob: Job? = null
    private var cargaLigaSemanalJob: Job? = null

    fun establecerUsuario(context: Context, uid: String) {
        if (uid == uidActual && observacionJefeJob?.isActive == true) return
        uidActual = uid
        observacionJefeJob?.cancel()
        cargaLigaSemanalJob?.cancel()

        if (uid.isBlank()) {
            _uiState.value = ReinoSaberUiState()
            return
        }

        cargarAtaquesHoy(context, uid)
        refrescarVentanaTemporada()
        iniciarObservacionJefeMundial()
    }

    fun refrescarVentanaTemporada() {
        _uiState.update {
            it.copy(
                claveSemanaLiga = TemporadaSemanalHelper.claveSemanaActual(),
                ventanaJefe = TemporadaSemanalHelper.evaluarVentanaJefeMundial()
            )
        }
    }

    private fun iniciarObservacionJefeMundial() {
        observacionJefeJob = viewModelScope.launch {
            _uiState.update { it.copy(cargandoJefe = true) }
            repository.observarJefeMundial().collect { resultado ->
                resultado.fold(
                    onSuccess = { jefe ->
                        _uiState.update {
                            it.copy(
                                jefeMundial = jefe,
                                ventanaJefe = TemporadaSemanalHelper.evaluarVentanaJefeMundial(),
                                cargandoJefe = false
                            )
                        }
                    },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(
                                cargandoJefe = false,
                                mensajeError = err.message
                            )
                        }
                    }
                )
            }
        }
    }

    fun seleccionarPaletaWrapped(paleta: PaletaLoreWrapped) {
        _uiState.update { it.copy(paletaWrappedSeleccionada = paleta) }
    }

    fun actualizarLigaSemanal(
        context: Context,
        uidPropio: String,
        nombrePropio: String,
        usuarioPropio: String,
        fotoPropia: String,
        inicialesPropias: String,
        nivelPropio: Int,
        xpPropia: Int,
        rachaPropia: Int,
        amigos: List<PerfilPublicoUsuario>,
        xpSemanalPropia: Int = 0
    ) {
        if (uidPropio.isBlank()) return
        val hoy = LocalDate.now(ZONA_CHILE).toString()
        val claveSemana = TemporadaSemanalHelper.claveSemanaActual()
        val prefs = context.applicationContext.getSharedPreferences(PREFS_REINO, Context.MODE_PRIVATE)

        val propio = ParticipanteLiga(
            uid = uidPropio,
            nombreVisible = nombrePropio.ifBlank { "Tú" },
            nombreUsuario = usuarioPropio,
            fotoUrl = fotoPropia,
            iniciales = inicialesPropias.ifBlank { "L" },
            nivel = nivelPropio,
            xpTotal = xpPropia,
            rachaDias = rachaPropia,
            esUsuarioPropio = true,
            toqueEnviadoHoy = false,
            xpSemanal = xpSemanalPropia.coerceAtLeast(0)
        )

        val xpPreviosPorUid = _uiState.value.participantesLiga.associate { it.uid to it.xpSemanal }

        fun construirListaOrdenada(mapaXpSemanalAmigos: Map<String, Int>): List<ParticipanteLiga> {
            val listaAmigos = amigos.map { amigo ->
                val claveToque = "toque_${uidPropio}_${amigo.uid}_$hoy"
                ParticipanteLiga(
                    uid = amigo.uid,
                    nombreVisible = amigo.etiquetaPrincipal,
                    nombreUsuario = amigo.nombreUsuario,
                    fotoUrl = amigo.fotoUrl,
                    iniciales = amigo.iniciales,
                    nivel = amigo.nivelActual.coerceAtLeast(1),
                    xpTotal = amigo.xpTotal.coerceAtLeast(0),
                    rachaDias = amigo.rachaDias.coerceAtLeast(0),
                    esUsuarioPropio = false,
                    toqueEnviadoHoy = prefs.getBoolean(claveToque, false),
                    xpSemanal = (mapaXpSemanalAmigos[amigo.uid] ?: 0).coerceAtLeast(0)
                )
            }
            return (listOf(propio) + listaAmigos)
                .distinctBy { it.uid }
                .sortedWith(
                    compareByDescending<ParticipanteLiga> { it.xpSemanal }
                        .thenByDescending { it.rachaDias }
                        .thenByDescending { it.xpTotal }
                )
        }

        // Actualización inmediata con caché actual + refresco de XP semanal real de amigos en Firestore
        _uiState.update {
            it.copy(
                claveSemanaLiga = claveSemana,
                participantesLiga = construirListaOrdenada(xpPreviosPorUid),
                divisionActual = DivisionLiga.desdeXpSemanal(xpSemanalPropia),
                ventanaJefe = TemporadaSemanalHelper.evaluarVentanaJefeMundial()
            )
        }

        if (amigos.isEmpty()) return

        cargaLigaSemanalJob?.cancel()
        cargaLigaSemanalJob = viewModelScope.launch {
            val mapaXpSemanal = mutableMapOf<String, Int>()
            amigos.forEach { amigo ->
                val xpAmigoSemana = runCatching {
                    val doc = firestore.collection("usuarios_publicos")
                        .document(amigo.uid)
                        .get()
                        .await()
                    val semanaDoc = doc.getString("semanaXpClave").orEmpty()
                    if (semanaDoc == claveSemana) {
                        (doc.getLong("xpSemanal") ?: 0L).toInt().coerceAtLeast(0)
                    } else {
                        0
                    }
                }.getOrDefault(0)
                mapaXpSemanal[amigo.uid] = xpAmigoSemana
            }

            _uiState.update {
                it.copy(
                    claveSemanaLiga = claveSemana,
                    participantesLiga = construirListaOrdenada(mapaXpSemanal),
                    divisionActual = DivisionLiga.desdeXpSemanal(xpSemanalPropia)
                )
            }
        }
    }

    fun enviarToqueRacha(
        context: Context,
        amigo: ParticipanteLiga,
        nombreEmisor: String
    ) {
        if (uidActual.isBlank() || amigo.esUsuarioPropio || amigo.toqueEnviadoHoy) return
        if (_uiState.value.enviandoToqueUid != null) return

        viewModelScope.launch {
            _uiState.update { it.copy(enviandoToqueUid = amigo.uid, mensajeError = null) }
            val resultado = repository.enviarToqueRachaFcm(
                paraUid = amigo.uid,
                nombreEmisor = nombreEmisor,
                rachaAmigo = amigo.rachaDias
            )

            val hoy = LocalDate.now(ZONA_CHILE).toString()
            val prefs = context.applicationContext.getSharedPreferences(PREFS_REINO, Context.MODE_PRIVATE)
            prefs.edit().putBoolean("toque_${uidActual}_${amigo.uid}_$hoy", true).apply()

            val enviadoRemoto = resultado.getOrDefault(false)
            val msg = if (enviadoRemoto) {
                "¡Toque de racha enviado a ${amigo.nombreVisible}! 🔥"
            } else {
                "Toque de racha registrado para ${amigo.nombreVisible}."
            }

            _uiState.update { state ->
                state.copy(
                    enviandoToqueUid = null,
                    participantesLiga = state.participantesLiga.map { p ->
                        if (p.uid == amigo.uid) p.copy(toqueEnviadoHoy = true) else p
                    },
                    mensajeFeedback = msg
                )
            }
        }
    }

    fun atacarJefeMundial(
        context: Context,
        nombreVisible: String,
        nivelJugador: Int,
        rachaDias: Int
    ) {
        val state = _uiState.value
        if (uidActual.isBlank() || state.atacandoJefe || state.jefeMundial.derrotado) return

        val ventanaActual = TemporadaSemanalHelper.evaluarVentanaJefeMundial()
        val esDebug = (context.applicationContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (!ventanaActual.activo && !esDebug) {
            _uiState.update {
                it.copy(
                    ventanaJefe = ventanaActual,
                    mensajeError = "El Jefe Mundial solo se habilita de viernes a domingo. ${ventanaActual.mensajeEstadoEs}."
                )
            }
            return
        }

        if (state.ataquesRestantesHoy <= 0) {
            _uiState.update {
                it.copy(mensajeError = "Ya usaste tus ${state.limiteAtaquesDiarios} ataques de hoy. Mañana se recargan.")
            }
            return
        }

        val dano = (85 + (nivelJugador * 18) + (rachaDias * 12)).coerceIn(90, 420)

        viewModelScope.launch {
            _uiState.update { it.copy(atacandoJefe = true, ventanaJefe = ventanaActual, mensajeError = null) }
            repository.atacarJefeMundial(uidActual, nombreVisible, dano).fold(
                onSuccess = { jefeActualizado ->
                    incrementarAtaquesHoy(context, uidActual)
                    val msg = if (jefeActualizado.derrotado) {
                        "¡Golpe final de $dano de daño! El Jefe Mundial ha caído. Reclama tu botín y tu título de temporada."
                    } else {
                        "¡Infligiste $dano de daño al Jefe Mundial!"
                    }
                    _uiState.update {
                        it.copy(
                            atacandoJefe = false,
                            jefeMundial = jefeActualizado,
                            mensajeFeedback = msg
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            atacandoJefe = false,
                            mensajeError = err.message ?: "No se pudo atacar al Jefe Mundial."
                        )
                    }
                }
            )
        }
    }

    fun reclamarBotinJefeMundial(onAcreditarRecompensa: () -> Unit) {
        val state = _uiState.value
        if (uidActual.isBlank() || state.reclamandoBotinJefe) return
        if (!state.jefeMundial.derrotado || uidActual in state.jefeMundial.recompensasReclamadasUids) return

        val tituloTemporada = state.ventanaJefe.tituloTemporadaEs
        viewModelScope.launch {
            _uiState.update { it.copy(reclamandoBotinJefe = true, mensajeError = null) }
            repository.marcarRecompensaJefeReclamada(uidActual).fold(
                onSuccess = {
                    onAcreditarRecompensa()
                    _uiState.update {
                        it.copy(
                            reclamandoBotinJefe = false,
                            mensajeFeedback = "¡Botín reclamado! +250 XP, +150 monedas y título irrepetible \"$tituloTemporada\"."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            reclamandoBotinJefe = false,
                            mensajeError = err.message
                        )
                    }
                }
            )
        }
    }

    fun compartirLoreWrapped(
        context: Context,
        datos: DatosLoreWrapped,
        esPro: Boolean = false
    ) {
        if (_uiState.value.generandoWrapped) return
        val paletaElegida = _uiState.value.paletaWrappedSeleccionada
        val paletaFinal = if (esPro || !paletaElegida.soloPro) {
            paletaElegida
        } else {
            PaletaLoreWrapped.PERGAMINO_CLASICO
        }

        viewModelScope.launch {
            _uiState.update { it.copy(generandoWrapped = true, mensajeError = null) }
            LoreWrappedGenerator.generarYCompartirWrapped(
                context = context,
                datos = datos,
                paleta = paletaFinal,
                esPro = esPro
            ).fold(
                onSuccess = {
                    val detallePro = if (esPro) " sin marca de agua" else ""
                    _uiState.update {
                        it.copy(
                            generandoWrapped = false,
                            mensajeFeedback = "Tarjeta Lore Wrapped 9:16$detallePro lista para compartir."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            generandoWrapped = false,
                            mensajeError = err.message ?: "No se pudo compartir la tarjeta."
                        )
                    }
                }
            )
        }
    }

    private fun cargarAtaquesHoy(context: Context, uid: String) {
        val hoy = LocalDate.now(ZONA_CHILE).toString()
        val prefs = context.applicationContext.getSharedPreferences(PREFS_REINO, Context.MODE_PRIVATE)
        val fechaGuardada = prefs.getString("ataques_fecha_$uid", "").orEmpty()
        val cantidad = if (fechaGuardada == hoy) prefs.getInt("ataques_cant_$uid", 0) else 0
        _uiState.update { it.copy(ataquesRealizadosHoy = cantidad) }
    }

    private fun incrementarAtaquesHoy(context: Context, uid: String) {
        val hoy = LocalDate.now(ZONA_CHILE).toString()
        val prefs = context.applicationContext.getSharedPreferences(PREFS_REINO, Context.MODE_PRIVATE)
        val nuevaCantidad = _uiState.value.ataquesRealizadosHoy + 1
        prefs.edit()
            .putString("ataques_fecha_$uid", hoy)
            .putInt("ataques_cant_$uid", nuevaCantidad)
            .apply()
        _uiState.update { it.copy(ataquesRealizadosHoy = nuevaCantidad) }
    }

    fun limpiarMensajes() {
        _uiState.update { it.copy(mensajeFeedback = null, mensajeError = null) }
    }
}