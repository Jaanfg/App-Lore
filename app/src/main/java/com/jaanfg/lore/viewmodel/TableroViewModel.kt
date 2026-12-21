package com.jaanfg.lore.viewmodel

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jaanfg.lore.model.CasillaTablero
import com.jaanfg.lore.model.CatalogoJefesCiudadela
import com.jaanfg.lore.model.EstadoTablero
import com.jaanfg.lore.model.EventoTablero
import com.jaanfg.lore.model.ItemTaberna
import com.jaanfg.lore.model.JefeCiudadela
import com.jaanfg.lore.model.MapaMedievalLore
import com.jaanfg.lore.model.MovimientoEconomiaTablero
import com.jaanfg.lore.model.TipoCasilla
import com.jaanfg.lore.repository.TableroRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicLong
import kotlin.random.Random

data class TableroUiState(
    val estado: EstadoTablero = EstadoTablero(),
    val nivelJugador: Int = 1,
    val monedasCompartidas: Int = 0,
    val llavesCompartidas: Int = 0,
    val movimientosEconomiaPendientes: List<MovimientoEconomiaTablero> = emptyList(),
    val cargando: Boolean = false,
    val sincronizando: Boolean = false,
    val errorFirestore: String? = null,
    val ultimoDadoLanzado: Int? = null,
    val dadoFueReducidoPorPantano: Boolean = false,
    val eventoActivo: EventoTablero = EventoTablero.Ninguno,
    val mensajeBanner: String? = null,

    val animacionDadoActiva: Boolean = false,
    val dadoValorMostrado: Int = 1,
    val dadoTiroOriginal: Int? = null,
    val dadoFinalConfirmado: Boolean = false,
    val dadoEsCargado: Boolean = false,
    val dadoEsAtaqueJefe: Boolean = false,
    val moviendoFicha: Boolean = false,

    val enfoqueActivo: Boolean = false,
    val tituloBloqueActivo: String = "",
    val segundosTotalesEnfoque: Int = 0,
    val segundosRestantesEnfoque: Int = 0
) {
    val casillaActual: CasillaTablero
        get() = MapaMedievalLore.obtenerCasilla(estado.casillaActualId)

    val progresoCampana: Float
        get() = (estado.casillaActualId.toFloat() / MapaMedievalLore.CASILLA_JEFE_ID.toFloat())
            .coerceIn(0f, 1f)

    val dadosGanadosHoyActualizados: Int
        get() {
            val hoy = LocalDate.now().toString()
            return if (estado.fechaUltimoRegistroDia == hoy) estado.dadosGanadosHoy else 0
        }

    val estaEnCiudadela: Boolean
        get() = estado.casillaActualId == MapaMedievalLore.CASILLA_JEFE_ID

    val jefeActual: JefeCiudadela
        get() = CatalogoJefesCiudadela.obtenerJefeParaCampana(estado.campanasCompletadas)

    val diferenciaNivelJefe: Int
        get() = (jefeActual.nivelRequerido - nivelJugador).coerceAtLeast(0)

    val esDerrotaAutomaticaPorNivel: Boolean
        get() = diferenciaNivelJefe >= CatalogoJefesCiudadela.MARGEN_DERROTA_AUTOMATICA

    val esCombateDificilPorNivel: Boolean
        get() = diferenciaNivelJefe in 1 until CatalogoJefesCiudadela.MARGEN_DERROTA_AUTOMATICA
}

class TableroViewModel(
    private val repository: TableroRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TableroUiState())
    val uiState: StateFlow<TableroUiState> = _uiState.asStateFlow()

    private val contadorMovimientos = AtomicLong(0L)
    private var uidActual: String = ""
    private var observacionJob: Job? = null
    private var enfoqueJob: Job? = null
    private var turnoJob: Job? = null
    private var dadoBienvenidaPendiente: Boolean = false
    private var estadoInicialCargado: Boolean = false
    private var ultimoToqueEconomiaMs: Long = 0L

    private fun permitirAccionEconomia(cooldownMs: Long = 350L): Boolean {
        val ahora = SystemClock.elapsedRealtime()
        if (ahora - ultimoToqueEconomiaMs < cooldownMs) return false
        ultimoToqueEconomiaMs = ahora
        return true
    }

    fun establecerUsuario(uid: String) {
        if (uid == uidActual && observacionJob?.isActive == true) return
        uidActual = uid
        observacionJob?.cancel()
        enfoqueJob?.cancel()
        turnoJob?.cancel()
        dadoBienvenidaPendiente = false
        estadoInicialCargado = false
        ultimoToqueEconomiaMs = 0L

        if (uid.isBlank()) {
            _uiState.value = TableroUiState()
            return
        }
        iniciarObservacionTablero(uid, esReintentoManual = false)
    }

    fun otorgarDadoBienvenidaTutorial() {
        if (uidActual.isBlank()) return
        val actual = _uiState.value
        if (actual.cargando || actual.estado.uidUsuario.isBlank()) {
            dadoBienvenidaPendiente = true
            return
        }
        aplicarDadoBienvenida(actual.estado)
    }
    fun otorgarDadosSelloCatedra(cantidad: Int, motivo: String) {
        if (uidActual.isBlank() || cantidad <= 0) return
        val actual = _uiState.value
        val nuevoEstado = actual.estado.copy(
            dadosDisponibles = actual.estado.dadosDisponibles + cantidad
        )
        val textoDados = if (cantidad == 1) "1 dado" else "$cantidad dados"
        _uiState.update {
            it.copy(
                estado = nuevoEstado,
                mensajeBanner = "$motivo: +$textoDados para el Tablero."
            )
        }
        persistirEstadoEnNube(nuevoEstado)
    }

    private fun aplicarDadoBienvenida(estadoBase: EstadoTablero) {
        val nuevoEstado = estadoBase.copy(
            dadosDisponibles = estadoBase.dadosDisponibles + 1
        )
        estadoInicialCargado = true
        _uiState.update {
            it.copy(
                estado = nuevoEstado,
                cargando = false,
                sincronizando = false,
                errorFirestore = null,
                mensajeBanner = "¡Tutorial completado! Recibiste +1 Dado de bienvenida para el Tablero."
            )
        }
        persistirEstadoEnNube(nuevoEstado)
    }

    fun actualizarNivelJugador(nivel: Int) {
        val nivelSeguro = nivel.coerceAtLeast(1)
        if (_uiState.value.nivelJugador == nivelSeguro) return
        _uiState.update { it.copy(nivelJugador = nivelSeguro) }
    }

    fun sincronizarEconomiaCompartida(monedas: Int, llaves: Int) {
        val monedasSeguras = monedas.coerceAtLeast(0)
        val llavesSeguras = llaves.coerceAtLeast(0)
        _uiState.update { actual ->
            if (actual.movimientosEconomiaPendientes.isNotEmpty()) {
                actual
            } else if (actual.monedasCompartidas == monedasSeguras && actual.llavesCompartidas == llavesSeguras) {
                actual
            } else {
                actual.copy(monedasCompartidas = monedasSeguras, llavesCompartidas = llavesSeguras)
            }
        }
    }

    fun marcarMovimientoEconomiaAplicado(idMovimiento: Long) {
        _uiState.update { actual ->
            actual.copy(
                movimientosEconomiaPendientes = actual.movimientosEconomiaPendientes
                    .filterNot { it.id == idMovimiento }
            )
        }
    }

    fun reintentarSincronizacion() {
        if (uidActual.isBlank()) return
        observacionJob?.cancel()
        iniciarObservacionTablero(uidActual, esReintentoManual = true)
    }

    private fun iniciarObservacionTablero(uid: String, esReintentoManual: Boolean) {
        val mostrarCargaCompleta = !estadoInicialCargado && _uiState.value.estado.uidUsuario.isBlank()
        observacionJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    cargando = mostrarCargaCompleta,
                    sincronizando = !mostrarCargaCompleta && esReintentoManual,
                    errorFirestore = null
                )
            }
            repository.observarEstadoTablero(uid).collect { resultado ->
                resultado.fold(
                    onSuccess = { estadoNube ->
                        estadoInicialCargado = true
                        if (dadoBienvenidaPendiente) {
                            dadoBienvenidaPendiente = false
                            aplicarDadoBienvenida(estadoNube)
                        } else {
                            _uiState.update { actual ->
                                if (actual.animacionDadoActiva || actual.moviendoFicha) {
                                    actual.copy(
                                        cargando = false,
                                        sincronizando = false,
                                        errorFirestore = null
                                    )
                                } else {
                                    actual.copy(
                                        estado = estadoNube,
                                        cargando = false,
                                        sincronizando = false,
                                        errorFirestore = null
                                    )
                                }
                            }
                        }
                    },
                    onFailure = { error ->
                        _uiState.update {
                            it.copy(
                                cargando = false,
                                sincronizando = false,
                                errorFirestore = error.message ?: "No se pudo sincronizar el tablero."
                            )
                        }
                    }
                )
            }
        }
    }

    fun registrarRecompensaMision(dificultad: String, tituloMision: String) {
        if (uidActual.isBlank()) return
        val dif = dificultad.trim().lowercase()
        val dadosBase = when {
            dif.contains("dif") || dif.contains("alta") || dif.contains("oro") ||
                    dif.contains("jefe") || dif.contains("epica") || dif.contains("épica") -> 2
            else -> 1
        }

        val actual = _uiState.value
        val estado = actual.estado
        val hoy = LocalDate.now().toString()
        val dadosHoyPrevios = if (estado.fechaUltimoRegistroDia == hoy) estado.dadosGanadosHoy else 0
        val cupoDisponible = (MapaMedievalLore.TOPE_DADOS_DIARIOS - dadosHoyPrevios).coerceAtLeast(0)
        val dadosAcreditados = minOf(dadosBase, cupoDisponible)

        val nuevoEstado = estado.copy(
            dadosDisponibles = estado.dadosDisponibles + dadosAcreditados,
            dadosGanadosHoy = dadosHoyPrevios + dadosAcreditados,
            fechaUltimoRegistroDia = hoy,
            monedas = actual.monedasCompartidas,
            llaves = actual.llavesCompartidas,
            ralentizado = false,
            misionesAportadas = estado.misionesAportadas + 1
        )

        val aviso = if (dadosAcreditados > 0) {
            val textoDados = if (dadosAcreditados == 1) "1 dado" else "$dadosAcreditados dados"
            "Misión \"$tituloMision\": +$textoDados para el Tablero."
        } else {
            "Tope diario de ${MapaMedievalLore.TOPE_DADOS_DIARIOS} dados alcanzado."
        }

        _uiState.update { it.copy(estado = nuevoEstado, mensajeBanner = aviso) }
        persistirEstadoEnNube(nuevoEstado)
    }

    fun lanzarDado(usarDadoCargado: Boolean = false) {
        val actual = _uiState.value
        val estado = actual.estado

        if (actual.eventoActivo !is EventoTablero.Ninguno ||
            actual.enfoqueActivo ||
            actual.animacionDadoActiva ||
            actual.moviendoFicha
        ) {
            return
        }

        val esAtaqueJefe = estado.casillaActualId == MapaMedievalLore.CASILLA_JEFE_ID

        if (usarDadoCargado) {
            if (estado.dadosCargados <= 0) {
                mostrarBanner("Sin Dados Cargados. Cómpralos en una Taberna.")
                return
            }
        } else if (estado.dadosDisponibles <= 0) {
            mostrarBanner(
                if (esAtaqueJefe) "Completa misiones para ganar dados y atacar al Jefe."
                else "Sin dados. Completa misiones de tus ramos para avanzar."
            )
            return
        }

        val tiroBase = if (usarDadoCargado) Random.nextInt(4, 7) else Random.nextInt(1, 7)
        val fueReducido = !esAtaqueJefe && estado.ralentizado
        val pasosFinales = if (fueReducido) (tiroBase / 2).coerceAtLeast(1) else tiroBase

        val estadoTrasConsumo = estado.copy(
            dadosDisponibles = if (usarDadoCargado) estado.dadosDisponibles else (estado.dadosDisponibles - 1).coerceAtLeast(0),
            dadosCargados = if (usarDadoCargado) (estado.dadosCargados - 1).coerceAtLeast(0) else estado.dadosCargados,
            ralentizado = if (esAtaqueJefe) estado.ralentizado else false
        )

        turnoJob?.cancel()
        turnoJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    animacionDadoActiva = true,
                    dadoFinalConfirmado = false,
                    dadoEsCargado = usarDadoCargado,
                    dadoEsAtaqueJefe = esAtaqueJefe,
                    dadoTiroOriginal = null,
                    dadoFueReducidoPorPantano = false
                )
            }

            var caraAnterior = 0
            for (giro in 0 until 7) {
                var nuevaCara = if (usarDadoCargado) Random.nextInt(4, 7) else Random.nextInt(1, 7)
                if (nuevaCara == caraAnterior) {
                    nuevaCara = if (usarDadoCargado) (if (nuevaCara == 6) 4 else nuevaCara + 1) else (nuevaCara % 6) + 1
                }
                caraAnterior = nuevaCara
                _uiState.update { it.copy(dadoValorMostrado = nuevaCara) }
                delay(38L + (giro * 6L))
            }

            _uiState.update {
                it.copy(
                    dadoValorMostrado = tiroBase,
                    dadoTiroOriginal = tiroBase,
                    dadoFinalConfirmado = true,
                    ultimoDadoLanzado = pasosFinales,
                    dadoFueReducidoPorPantano = fueReducido
                )
            }

            delay(520L)
            _uiState.update { it.copy(animacionDadoActiva = false, dadoFinalConfirmado = false) }

            if (esAtaqueJefe) {
                val danoBase = if (usarDadoCargado) 30 + (tiroBase * 3) else 15 + (tiroBase * 3)
                resolverAsaltoAlJefe(estadoTrasConsumo, danoBase, "Dado ($tiroBase)")
            } else {
                avanzarPasosAnimado(estadoTrasConsumo, pasosFinales)
            }
        }
    }

    private suspend fun avanzarPasosAnimado(estadoBase: EstadoTablero, pasos: Int) {
        var casillaId = estadoBase.casillaActualId
        var pasosRestantes = pasos
        var biomaMax = estadoBase.biomaMaximoAlcanzado

        _uiState.update { it.copy(estado = estadoBase, moviendoFicha = true) }

        while (pasosRestantes > 0) {
            val casilla = MapaMedievalLore.obtenerCasilla(casillaId)
            val siguientes = casilla.siguientes
            if (siguientes.isEmpty()) break

            if (siguientes.size > 1) {
                val estadoEnBifurcacion = estadoBase.copy(casillaActualId = casillaId, biomaMaximoAlcanzado = biomaMax)
                _uiState.update { it.copy(moviendoFicha = false) }
                actualizarYGuardar(
                    nuevoEstado = estadoEnBifurcacion,
                    nuevoEvento = EventoTablero.ElegirBifurcacion(casillaId, siguientes, pasosRestantes)
                )
                return
            }

            delay(150L)
            casillaId = siguientes.first()
            pasosRestantes--
            biomaMax = maxOf(biomaMax, MapaMedievalLore.obtenerCasilla(casillaId).bioma.ordinal)

            _uiState.update { actual ->
                actual.copy(estado = actual.estado.copy(casillaActualId = casillaId, biomaMaximoAlcanzado = biomaMax))
            }
        }

        delay(100L)
        _uiState.update { it.copy(moviendoFicha = false) }
        resolverCasillaDeLlegada(estadoBase.copy(casillaActualId = casillaId, biomaMaximoAlcanzado = biomaMax))
    }

    fun seleccionarRutaBifurcacion(destinoId: Int) {
        val actual = _uiState.value
        if (actual.moviendoFicha || actual.animacionDadoActiva) return
        val evento = actual.eventoActivo as? EventoTablero.ElegirBifurcacion ?: return
        if (destinoId !in evento.opcionesIds) return

        val destino = MapaMedievalLore.obtenerCasilla(destinoId)
        var estado = actual.estado
        var deltaLlaves = 0

        if (destino.requiereLlave) {
            if (actual.llavesCompartidas <= 0) {
                mostrarBanner("Necesitas 1 Llave para el atajo. Toma la ruta del pantano.")
                return
            }
            deltaLlaves = -1
            estado = estado.copy(puertasSelladasAbiertas = estado.puertasSelladasAbiertas + 1)
            mostrarBanner("Usaste 1 Llave para abrir la Puerta Sellada.")
        }

        val biomaMax = maxOf(estado.biomaMaximoAlcanzado, destino.bioma.ordinal)
        val estadoEnDestino = estado.copy(casillaActualId = destinoId, biomaMaximoAlcanzado = biomaMax)
        val pasosRestantes = (evento.pasosRestantes - 1).coerceAtLeast(0)

        actualizarYGuardar(estadoEnDestino, EventoTablero.Ninguno, deltaLlaves = deltaLlaves)

        turnoJob?.cancel()
        turnoJob = viewModelScope.launch {
            val estadoActualizado = _uiState.value.estado
            if (pasosRestantes > 0) {
                avanzarPasosAnimado(estadoActualizado, pasosRestantes)
            } else {
                delay(100L)
                resolverCasillaDeLlegada(estadoActualizado)
            }
        }
    }

    private fun resolverCasillaDeLlegada(estado: EstadoTablero) {
        val actual = _uiState.value
        val casilla = MapaMedievalLore.obtenerCasilla(estado.casillaActualId)
        val estadoConBioma = estado.copy(biomaMaximoAlcanzado = maxOf(estado.biomaMaximoAlcanzado, casilla.bioma.ordinal))

        when (casilla.tipo) {
            TipoCasilla.CAMINO_REAL -> actualizarYGuardar(
                estadoConBioma,
                EventoTablero.ResultadoCasilla(casilla.nombre, "Camino despejado. Recibes +10 monedas.", true),
                deltaMonedas = 10
            )

            TipoCasilla.PUERTA_SELLADA -> actualizarYGuardar(
                estadoConBioma,
                EventoTablero.ResultadoCasilla("Atajo Desbloqueado", "Cruzaste sin trampas. Recibes +20 monedas.", true),
                deltaMonedas = 20
            )

            TipoCasilla.COFRE_GREMIO -> when (Random.nextInt(4)) {
                0 -> actualizarYGuardar(
                    estadoConBioma,
                    EventoTablero.ResultadoCasilla(casilla.nombre, "Botín del cofre: +45 monedas.", true),
                    deltaMonedas = 45
                )
                1 -> actualizarYGuardar(
                    estadoConBioma.copy(dadosDisponibles = estadoConBioma.dadosDisponibles + 1),
                    EventoTablero.ResultadoCasilla(casilla.nombre, "Botín del cofre: +1 Dado de Aventura.", true)
                )
                2 -> actualizarYGuardar(
                    estadoConBioma,
                    EventoTablero.ResultadoCasilla(casilla.nombre, "Botín del cofre: +1 Llave (compartida con el Santuario).", true),
                    deltaLlaves = 1
                )
                else -> actualizarYGuardar(
                    estadoConBioma.copy(pociones = estadoConBioma.pociones + 1),
                    EventoTablero.ResultadoCasilla(casilla.nombre, "Botín del cofre: +1 Poción y +20 monedas.", true),
                    deltaMonedas = 20
                )
            }

            TipoCasilla.TRAMPA_FOSO -> {
                if (estadoConBioma.escudos > 0) {
                    actualizarYGuardar(
                        estadoConBioma.copy(escudos = estadoConBioma.escudos - 1),
                        EventoTablero.ResultadoCasilla("Trampa Bloqueada", "Tu Escudo de Trampa evitó la caída y protegió tus monedas.", true)
                    )
                } else {
                    val retroceso1 = casilla.anterior ?: estadoConBioma.casillaActualId
                    val retroceso2 = MapaMedievalLore.obtenerCasilla(retroceso1).anterior ?: retroceso1
                    val monedasPerdidas = minOf(20, actual.monedasCompartidas)
                    actualizarYGuardar(
                        estadoConBioma.copy(casillaActualId = retroceso2),
                        EventoTablero.ResultadoCasilla(
                            casilla.nombre,
                            "Retrocedes a ${MapaMedievalLore.obtenerCasilla(retroceso2).nombre} (-$monedasPerdidas monedas). Tu estudio sigue intacto.",
                            false
                        ),
                        deltaMonedas = -monedasPerdidas
                    )
                }
            }

            TipoCasilla.PANTANO_MALDICION -> actualizarYGuardar(
                estadoConBioma.copy(ralentizado = true),
                EventoTablero.ResultadoCasilla(
                    casilla.nombre,
                    "Ralentizado: próximo dado a la mitad. Límpialo con Poción o completando una misión.",
                    false
                )
            )

            TipoCasilla.EMBOSCADA_BANDIDOS -> actualizarYGuardar(
                estadoConBioma,
                EventoTablero.MinijuegoDuelo("Emboscada en ${casilla.nombre}", "Bandido de la Distracción", 25, false)
            )

            TipoCasilla.CASILLA_DUELO -> actualizarYGuardar(
                estadoConBioma,
                EventoTablero.MinijuegoDuelo("Desafío en ${casilla.nombre}", "Guardián del Enfoque", 40, true)
            )

            TipoCasilla.TABERNA_MERCADER -> actualizarYGuardar(
                estadoConBioma,
                EventoTablero.TabernaAbierta(casilla.nombre)
            )

            TipoCasilla.CIUDADELA_JEFE -> {
                val jefe = CatalogoJefesCiudadela.obtenerJefeParaCampana(estadoConBioma.campanasCompletadas)
                val estadoSincronizado = estadoConBioma.copy(
                    vidaJefeMaxima = jefe.vidaMaxima,
                    vidaJefeActual = estadoConBioma.vidaJefeActual.coerceIn(1, jefe.vidaMaxima)
                )
                actualizarYGuardar(
                    estadoSincronizado,
                    EventoTablero.EncuentroJefe(jefe, estadoSincronizado.vidaJefeActual, actual.nivelJugador)
                )
            }
        }
    }

    fun resolverResultadoMinijuego(ganoJugador: Boolean, monedasEnJuego: Int, esDueloEspecial: Boolean) {
        val actual = _uiState.value
        if (actual.eventoActivo !is EventoTablero.MinijuegoDuelo) return
        val estado = actual.estado
        if (ganoJugador) {
            val dadoExtra = if (esDueloEspecial) 1 else 0
            val detalle = if (esDueloEspecial) "Victoria: +$monedasEnJuego monedas y +1 Dado."
            else "Emboscada superada: +$monedasEnJuego monedas."
            actualizarYGuardar(
                estado.copy(dadosDisponibles = estado.dadosDisponibles + dadoExtra, duelosGanados = estado.duelosGanados + 1),
                EventoTablero.ResultadoCasilla("Victoria en el Duelo", detalle, true),
                deltaMonedas = monedasEnJuego
            )
        } else {
            val perdida = minOf(monedasEnJuego, actual.monedasCompartidas)
            actualizarYGuardar(
                estado,
                EventoTablero.ResultadoCasilla("Derrota en el Duelo", "Perdiste $perdida monedas. Tu casilla y estudio siguen intactos.", false),
                deltaMonedas = -perdida
            )
        }
    }

    fun abrirTabernaSiCorresponde() {
        val actual = _uiState.value
        if (actual.eventoActivo !is EventoTablero.Ninguno || actual.enfoqueActivo || actual.moviendoFicha) return
        val casilla = actual.casillaActual
        if (casilla.tipo == TipoCasilla.TABERNA_MERCADER) {
            _uiState.update { it.copy(eventoActivo = EventoTablero.TabernaAbierta(casilla.nombre)) }
        }
    }

    fun comprarEnTaberna(item: ItemTaberna) {
        val actual = _uiState.value
        if (actual.eventoActivo !is EventoTablero.TabernaAbierta) return
        if (!permitirAccionEconomia()) return

        val estado = actual.estado
        if (actual.monedasCompartidas < item.costoMonedas) {
            mostrarBanner("Monedas insuficientes para ${item.nombre}.")
            return
        }

        val nuevoEstado = when (item) {
            ItemTaberna.ESCUDO -> estado.copy(escudos = estado.escudos + 1)
            ItemTaberna.POCION -> estado.copy(pociones = estado.pociones + 1)
            ItemTaberna.DADO_CARGADO -> estado.copy(dadosCargados = estado.dadosCargados + 1)
        }

        actualizarYGuardar(nuevoEstado, actual.eventoActivo, deltaMonedas = -item.costoMonedas)
        mostrarBanner("Compraste ${item.nombre} (-${item.costoMonedas} monedas).")
    }

    fun usarPocionLimpiarPantano() {
        if (!permitirAccionEconomia()) return
        val estado = _uiState.value.estado
        if (!estado.ralentizado) {
            mostrarBanner("No tienes ninguna maldición activa.")
            return
        }
        if (estado.pociones <= 0) {
            mostrarBanner("Sin Pociones. Cómpralas en la Taberna o completa una misión.")
            return
        }
        actualizarYGuardar(estado.copy(pociones = estado.pociones - 1, ralentizado = false), EventoTablero.Ninguno)
        mostrarBanner("Poción usada: Ralentizado eliminado.")
    }

    private fun resolverAsaltoAlJefe(
        estado: EstadoTablero,
        danoBase: Int,
        fuente: String,
        monedasExtraPrevias: Int = 0
    ) {
        val actual = _uiState.value
        val nivelJugador = actual.nivelJugador
        val jefe = CatalogoJefesCiudadela.obtenerJefeParaCampana(estado.campanasCompletadas)
        val diferenciaNivel = jefe.nivelRequerido - nivelJugador

        if (diferenciaNivel >= CatalogoJefesCiudadela.MARGEN_DERROTA_AUTOMATICA) {
            val monedasDisponibles = (actual.monedasCompartidas + monedasExtraPrevias).coerceAtLeast(0)
            val monedasPerdidas = minOf(15, monedasDisponibles)
            val casillaRetirada = MapaMedievalLore.obtenerCasilla(MapaMedievalLore.CASILLA_CAMPAMENTO_PRE_CIUDADELA_ID)
            actualizarYGuardar(
                estado.copy(casillaActualId = casillaRetirada.id),
                EventoTablero.DerrotaPorNivel(jefe, nivelJugador, monedasPerdidas, casillaRetirada.nombre),
                deltaMonedas = monedasExtraPrevias - monedasPerdidas
            )
            return
        }

        val (danoFinal, notaNivel) = when {
            diferenciaNivel in 1..2 -> {
                val reducido = (danoBase * 0.6f).toInt().coerceAtLeast(8)
                reducido to "$fuente infligió $reducido de daño (reducido por nivel)."
            }
            nivelJugador >= jefe.nivelRequerido + 2 -> {
                val potenciado = (danoBase * 1.15f).toInt()
                potenciado to "$fuente infligió $potenciado de daño (+15% por nivel)."
            }
            else -> danoBase to "$fuente infligió $danoBase de daño directo."
        }

        val vidaMaximaActual = jefe.vidaMaxima
        val vidaRestante = (estado.vidaJefeActual.coerceIn(1, vidaMaximaActual) - danoFinal).coerceAtLeast(0)

        if (vidaRestante == 0) {
            val nuevaCampanaCompletada = estado.campanasCompletadas + 1
            val siguienteJefe = CatalogoJefesCiudadela.obtenerJefeParaCampana(nuevaCampanaCompletada)
            actualizarYGuardar(
                estado.copy(
                    casillaActualId = MapaMedievalLore.CASILLA_INICIO_ID,
                    dadosDisponibles = estado.dadosDisponibles + 1,
                    vidaJefeActual = siguienteJefe.vidaMaxima,
                    vidaJefeMaxima = siguienteJefe.vidaMaxima,
                    campanasCompletadas = nuevaCampanaCompletada,
                    ralentizado = false
                ),
                EventoTablero.ResultadoCasilla(
                    "¡${jefe.nombre} Derrotado!",
                    "Campaña #${jefe.campanaNumero} completada: +120 monedas, +1 Llave y +1 Dado. Siguiente: ${siguienteJefe.nombre} (Nv. ${siguienteJefe.nivelRequerido}).",
                    true
                ),
                deltaMonedas = monedasExtraPrevias + 120,
                deltaLlaves = 1
            )
        } else {
            actualizarYGuardar(
                estado.copy(vidaJefeActual = vidaRestante, vidaJefeMaxima = vidaMaximaActual),
                EventoTablero.EncuentroJefe(jefe, vidaRestante, nivelJugador, notaNivel),
                deltaMonedas = monedasExtraPrevias
            )
        }
    }

    fun iniciarBloqueEnfoque(
        titulo: String,
        duracionSegundos: Int,
        dadosRecompensa: Int,
        monedasRecompensa: Int,
        otorgaEscudo: Boolean,
        danoAlJefe: Int
    ) {
        if (_uiState.value.enfoqueActivo) return
        val duracionSegura = duracionSegundos.coerceAtLeast(1)
        val instanteFinMs = SystemClock.elapsedRealtime() + (duracionSegura * 1000L)

        enfoqueJob?.cancel()
        enfoqueJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    enfoqueActivo = true,
                    tituloBloqueActivo = titulo,
                    segundosTotalesEnfoque = duracionSegura,
                    segundosRestantesEnfoque = duracionSegura
                )
            }

            while (true) {
                val restanteMs = instanteFinMs - SystemClock.elapsedRealtime()
                if (restanteMs <= 0L) break
                val segundosRestantes = ((restanteMs + 999L) / 1000L).toInt().coerceAtLeast(1)
                _uiState.update { actual ->
                    if (actual.segundosRestantesEnfoque == segundosRestantes) actual
                    else actual.copy(segundosRestantesEnfoque = segundosRestantes)
                }
                delay(minOf(250L, restanteMs))
            }

            _uiState.update { it.copy(segundosRestantesEnfoque = 0) }
            completarBloqueEnfoque(titulo, dadosRecompensa, monedasRecompensa, otorgaEscudo, danoAlJefe)
        }
    }

    fun cancelarBloqueEnfoque() {
        if (!_uiState.value.enfoqueActivo) return
        enfoqueJob?.cancel()
        _uiState.update {
            it.copy(
                enfoqueActivo = false,
                tituloBloqueActivo = "",
                segundosTotalesEnfoque = 0,
                segundosRestantesEnfoque = 0,
                mensajeBanner = "Bloque cancelado. No se otorgaron dados."
            )
        }
    }

    private fun completarBloqueEnfoque(
        titulo: String,
        dadosRecompensa: Int,
        monedasRecompensa: Int,
        otorgaEscudo: Boolean,
        danoAlJefe: Int
    ) {
        val actual = _uiState.value
        val estado = actual.estado
        val hoy = LocalDate.now().toString()
        val dadosHoyPrevios = if (estado.fechaUltimoRegistroDia == hoy) estado.dadosGanadosHoy else 0
        val cupoDisponible = (MapaMedievalLore.TOPE_DADOS_DIARIOS - dadosHoyPrevios).coerceAtLeast(0)
        val dadosAcreditados = minOf(dadosRecompensa, cupoDisponible)

        val limpioMaldicion = estado.ralentizado
        val estadoActualizado = estado.copy(
            dadosDisponibles = estado.dadosDisponibles + dadosAcreditados,
            dadosGanadosHoy = dadosHoyPrevios + dadosAcreditados,
            fechaUltimoRegistroDia = hoy,
            escudos = estado.escudos + if (otorgaEscudo) 1 else 0,
            ralentizado = false,
            bloquesEnfoqueCompletados = estado.bloquesEnfoqueCompletados + 1
        )

        _uiState.update {
            it.copy(
                enfoqueActivo = false,
                tituloBloqueActivo = "",
                segundosTotalesEnfoque = 0,
                segundosRestantesEnfoque = 0
            )
        }

        if (estadoActualizado.casillaActualId == MapaMedievalLore.CASILLA_JEFE_ID && !actual.esDerrotaAutomaticaPorNivel) {
            resolverAsaltoAlJefe(estadoActualizado, danoAlJefe, titulo, monedasRecompensa)
            return
        }

        val textoDados = if (dadosAcreditados == 1) "1 dado" else "$dadosAcreditados dados"
        val avisoTope = if (dadosAcreditados < dadosRecompensa) " (tope diario)." else "."
        val avisoPantano = if (limpioMaldicion) " Ralentizado limpio." else ""
        val avisoEscudo = if (otorgaEscudo) " +1 Escudo" else ""
        val avisoNivel = if (estadoActualizado.casillaActualId == MapaMedievalLore.CASILLA_JEFE_ID && actual.esDerrotaAutomaticaPorNivel) {
            " Sube a Nivel ${actual.jefeActual.nivelRequerido} completando misiones."
        } else ""

        actualizarYGuardar(
            estadoActualizado,
            EventoTablero.ResultadoCasilla(
                "Bloque Completado",
                "+$textoDados, +$monedasRecompensa monedas$avisoEscudo$avisoTope$avisoPantano$avisoNivel",
                true
            ),
            deltaMonedas = monedasRecompensa
        )
    }

    fun cerrarEvento() {
        _uiState.update { actual ->
            if (actual.eventoActivo is EventoTablero.ElegirBifurcacion) actual
            else actual.copy(eventoActivo = EventoTablero.Ninguno)
        }
    }

    fun limpiarMensajeBanner() {
        _uiState.update { it.copy(mensajeBanner = null) }
    }

    private fun mostrarBanner(mensaje: String) {
        _uiState.update { it.copy(mensajeBanner = mensaje) }
    }

    private fun actualizarYGuardar(
        nuevoEstado: EstadoTablero,
        nuevoEvento: EventoTablero,
        deltaMonedas: Int = 0,
        deltaLlaves: Int = 0
    ) {
        val idMovimiento = if (deltaMonedas != 0 || deltaLlaves != 0) {
            contadorMovimientos.incrementAndGet()
        } else {
            0L
        }

        val estadoConfirmado = _uiState.updateAndGet { actual ->
            val nuevasMonedas = (actual.monedasCompartidas + deltaMonedas).coerceAtLeast(0)
            val nuevasLlaves = (actual.llavesCompartidas + deltaLlaves).coerceAtLeast(0)
            val estadoConEconomia = nuevoEstado.copy(monedas = nuevasMonedas, llaves = nuevasLlaves)
            val nuevosMovimientos = if (idMovimiento != 0L) {
                actual.movimientosEconomiaPendientes + MovimientoEconomiaTablero(
                    id = idMovimiento,
                    deltaMonedas = deltaMonedas,
                    deltaLlaves = deltaLlaves
                )
            } else {
                actual.movimientosEconomiaPendientes
            }
            actual.copy(
                estado = estadoConEconomia,
                monedasCompartidas = nuevasMonedas,
                llavesCompartidas = nuevasLlaves,
                movimientosEconomiaPendientes = nuevosMovimientos,
                eventoActivo = nuevoEvento
            )
        }

        persistirEstadoEnNube(estadoConfirmado.estado)
    }

    private fun persistirEstadoEnNube(estado: EstadoTablero) {
        if (uidActual.isNotBlank()) {
            viewModelScope.launch {
                val resultado = repository.guardarEstadoTablero(uidActual, estado)
                resultado.onFailure { error ->
                    _uiState.update { it.copy(errorFirestore = error.message) }
                }
            }
        }
    }
}

class TableroViewModelFactory(
    private val repository: TableroRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TableroViewModel::class.java)) {
            return TableroViewModel(repository) as T
        }
        throw IllegalArgumentException("ViewModel desconocido: ${modelClass.name}")
    }
}