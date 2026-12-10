package com.javierrfg.lore.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.javierrfg.lore.model.CasillaTablero
import com.javierrfg.lore.model.CatalogoJefesCiudadela
import com.javierrfg.lore.model.EstadoTablero
import com.javierrfg.lore.model.EventoTablero
import com.javierrfg.lore.model.ItemTaberna
import com.javierrfg.lore.model.JefeCiudadela
import com.javierrfg.lore.model.MapaMedievalLore
import com.javierrfg.lore.model.TipoCasilla
import com.javierrfg.lore.repository.TableroRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.random.Random

data class TableroUiState(
    val estado: EstadoTablero = EstadoTablero(),
    val nivelJugador: Int = 1,
    val cargando: Boolean = false,
    val errorFirestore: String? = null,
    val ultimoDadoLanzado: Int? = null,
    val dadoFueReducidoPorPantano: Boolean = false,
    val eventoActivo: EventoTablero = EventoTablero.Ninguno,
    val mensajeBanner: String? = null,

    // Animacion de lanzamiento de dado y avance de ficha
    val animacionDadoActiva: Boolean = false,
    val dadoValorMostrado: Int = 1,
    val dadoTiroOriginal: Int? = null,
    val dadoFinalConfirmado: Boolean = false,
    val dadoEsCargado: Boolean = false,
    val dadoEsAtaqueJefe: Boolean = false,
    val moviendoFicha: Boolean = false,

    // Bloque de Enfoque opcional como complemento de estudio
    val enfoqueActivo: Boolean = false,
    val tituloBloqueActivo: String = "",
    val segundosTotalesEnfoque: Int = 0,
    val segundosRestantesEnfoque: Int = 0
) {
    val casillaActual: CasillaTablero
        get() = MapaMedievalLore.obtenerCasilla(estado.casillaActualId)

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

    private var uidActual: String = ""
    private var observacionJob: Job? = null
    private var enfoqueJob: Job? = null
    private var turnoJob: Job? = null

    fun establecerUsuario(uid: String) {
        if (uid == uidActual && observacionJob?.isActive == true) return
        uidActual = uid
        observacionJob?.cancel()
        enfoqueJob?.cancel()
        turnoJob?.cancel()

        if (uid.isBlank()) {
            _uiState.value = TableroUiState()
            return
        }

        iniciarObservacionTablero(uid)
    }

    fun actualizarNivelJugador(nivel: Int) {
        val nivelSeguro = nivel.coerceAtLeast(1)
        if (_uiState.value.nivelJugador == nivelSeguro) return
        _uiState.update { it.copy(nivelJugador = nivelSeguro) }
    }

    fun reintentarSincronizacion() {
        if (uidActual.isNotBlank()) {
            observacionJob?.cancel()
            iniciarObservacionTablero(uidActual)
        }
    }

    private fun iniciarObservacionTablero(uid: String) {
        observacionJob = viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, errorFirestore = null) }

            repository.observarEstadoTablero(uid).collect { resultado ->
                resultado.fold(
                    onSuccess = { estadoNube ->
                        _uiState.update { actual ->
                            if (actual.animacionDadoActiva || actual.moviendoFicha) {
                                actual.copy(cargando = false, errorFirestore = null)
                            } else {
                                actual.copy(
                                    estado = estadoNube,
                                    cargando = false,
                                    errorFirestore = null
                                )
                            }
                        }
                    },
                    onFailure = { error ->
                        _uiState.update {
                            it.copy(
                                cargando = false,
                                errorFirestore = error.message
                                    ?: "No se pudo sincronizar el tablero."
                            )
                        }
                    }
                )
            }
        }
    }

    // RECOMPENSA PRINCIPAL: MISIONES POR ASIGNATURA -> DADOS

    fun registrarRecompensaMision(
        dificultad: String,
        tituloMision: String
    ) {
        if (uidActual.isBlank()) return

        val dificultadNormalizada = dificultad.trim().lowercase()
        val (dadosBase, monedasBase) = when {
            dificultadNormalizada.contains("dif") ||
                    dificultadNormalizada.contains("alta") ||
                    dificultadNormalizada.contains("oro") ||
                    dificultadNormalizada.contains("jefe") ||
                    dificultadNormalizada.contains("epica") ||
                    dificultadNormalizada.contains("épica") -> 2 to 35

            dificultadNormalizada.contains("med") ||
                    dificultadNormalizada.contains("inter") ||
                    dificultadNormalizada.contains("plata") ||
                    dificultadNormalizada.contains("normal") -> 1 to 20

            else -> 1 to 10
        }

        val estado = _uiState.value.estado
        val hoy = LocalDate.now().toString()
        val dadosHoyPrevios = if (estado.fechaUltimoRegistroDia == hoy) estado.dadosGanadosHoy else 0
        val cupoDisponible = (MapaMedievalLore.TOPE_DADOS_DIARIOS - dadosHoyPrevios).coerceAtLeast(0)
        val dadosAcreditados = minOf(dadosBase, cupoDisponible)

        val nuevoEstado = estado.copy(
            dadosDisponibles = estado.dadosDisponibles + dadosAcreditados,
            dadosGanadosHoy = dadosHoyPrevios + dadosAcreditados,
            fechaUltimoRegistroDia = hoy,
            monedas = estado.monedas + monedasBase,
            ralentizado = false,
            misionesAportadas = estado.misionesAportadas + 1
        )

        val aviso = if (dadosAcreditados > 0) {
            "Misión \"$tituloMision\" completada: +$dadosAcreditados dado(s) y +$monedasBase monedas para tu tablero."
        } else {
            "Misión \"$tituloMision\" completada: +$monedasBase monedas (tope diario de ${MapaMedievalLore.TOPE_DADOS_DIARIOS} dados alcanzado)."
        }

        _uiState.update {
            it.copy(
                estado = nuevoEstado,
                mensajeBanner = aviso
            )
        }

        persistirEstadoEnNube(nuevoEstado)
    }

    // ANIMACION DE DADO Y AVANCE

    fun lanzarDado(usarDadoCargado: Boolean = false) {
        val actual = _uiState.value
        val estado = actual.estado

        if (
            actual.eventoActivo !is EventoTablero.Ninguno ||
            actual.animacionDadoActiva ||
            actual.moviendoFicha
        ) {
            return
        }

        val esAtaqueJefe = estado.casillaActualId == MapaMedievalLore.CASILLA_JEFE_ID

        if (usarDadoCargado) {
            if (estado.dadosCargados <= 0) {
                mostrarBanner("No tienes Dados Cargados. Puedes comprarlos en una Taberna.")
                return
            }
        } else {
            if (estado.dadosDisponibles <= 0) {
                val aviso = if (esAtaqueJefe) {
                    "Completa misiones en tus asignaturas o un bloque de enfoque para ganar dados y atacar."
                } else {
                    "Sin dados disponibles. Completa misiones de tus asignaturas o un bloque de enfoque."
                }
                mostrarBanner(aviso)
                return
            }
        }

        val tiroBase = if (usarDadoCargado) Random.nextInt(4, 7) else Random.nextInt(1, 7)
        val fueReducido = !esAtaqueJefe && estado.ralentizado
        val pasosFinales = if (fueReducido) (tiroBase / 2).coerceAtLeast(1) else tiroBase

        val estadoTrasConsumo = estado.copy(
            dadosDisponibles = if (usarDadoCargado) {
                estado.dadosDisponibles
            } else {
                (estado.dadosDisponibles - 1).coerceAtLeast(0)
            },
            dadosCargados = if (usarDadoCargado) {
                (estado.dadosCargados - 1).coerceAtLeast(0)
            } else {
                estado.dadosCargados
            },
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
            for (giro in 0 until 11) {
                var nuevaCara = if (usarDadoCargado) Random.nextInt(4, 7) else Random.nextInt(1, 7)
                if (nuevaCara == caraAnterior) {
                    nuevaCara = if (usarDadoCargado) {
                        if (nuevaCara == 6) 4 else nuevaCara + 1
                    } else {
                        (nuevaCara % 6) + 1
                    }
                }
                caraAnterior = nuevaCara
                _uiState.update { it.copy(dadoValorMostrado = nuevaCara) }
                delay(55L + (giro * 9L))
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

            delay(1150L)

            _uiState.update {
                it.copy(
                    animacionDadoActiva = false,
                    dadoFinalConfirmado = false
                )
            }

            if (esAtaqueJefe) {
                val danoBase = if (usarDadoCargado) 30 + (tiroBase * 3) else 15 + (tiroBase * 3)
                resolverAsaltoAlJefe(
                    estado = estadoTrasConsumo,
                    danoBase = danoBase,
                    fuente = "Dado ($tiroBase)"
                )
            } else {
                avanzarPasosAnimado(estadoTrasConsumo, pasosFinales)
            }
        }
    }

    private suspend fun avanzarPasosAnimado(estadoBase: EstadoTablero, pasos: Int) {
        var casillaId = estadoBase.casillaActualId
        var pasosRestantes = pasos
        var biomaMax = estadoBase.biomaMaximoAlcanzado

        _uiState.update {
            it.copy(
                estado = estadoBase,
                moviendoFicha = true
            )
        }

        while (pasosRestantes > 0) {
            val casilla = MapaMedievalLore.obtenerCasilla(casillaId)
            val siguientes = casilla.siguientes

            if (siguientes.isEmpty()) {
                break
            }

            if (siguientes.size > 1) {
                val estadoEnBifurcacion = estadoBase.copy(
                    casillaActualId = casillaId,
                    biomaMaximoAlcanzado = biomaMax
                )
                _uiState.update { it.copy(moviendoFicha = false) }
                actualizarYGuardar(
                    nuevoEstado = estadoEnBifurcacion,
                    nuevoEvento = EventoTablero.ElegirBifurcacion(
                        casillaOrigenId = casillaId,
                        opcionesIds = siguientes,
                        pasosRestantes = pasosRestantes
                    )
                )
                return
            }

            delay(230L)
            casillaId = siguientes.first()
            pasosRestantes--
            val casillaAlcanzada = MapaMedievalLore.obtenerCasilla(casillaId)
            biomaMax = maxOf(biomaMax, casillaAlcanzada.bioma.ordinal)

            _uiState.update { actual ->
                actual.copy(
                    estado = actual.estado.copy(
                        casillaActualId = casillaId,
                        biomaMaximoAlcanzado = biomaMax
                    )
                )
            }
        }

        delay(180L)
        _uiState.update { it.copy(moviendoFicha = false) }
        val estadoLlegada = estadoBase.copy(
            casillaActualId = casillaId,
            biomaMaximoAlcanzado = biomaMax
        )
        resolverCasillaDeLlegada(estadoLlegada)
    }

    fun seleccionarRutaBifurcacion(destinoId: Int) {
        val actual = _uiState.value
        val evento = actual.eventoActivo as? EventoTablero.ElegirBifurcacion ?: return
        val destino = MapaMedievalLore.obtenerCasilla(destinoId)
        var estado = actual.estado

        if (destino.requiereLlave) {
            if (estado.llaves <= 0) {
                mostrarBanner("Necesitas 1 Llave para abrir la Puerta Sellada. Elige la ruta del pantano.")
                return
            }
            estado = estado.copy(
                llaves = estado.llaves - 1,
                puertasSelladasAbiertas = estado.puertasSelladasAbiertas + 1
            )
            mostrarBanner("Usaste 1 Llave para desbloquear el atajo de la Puerta Sellada.")
        }

        val biomaMax = maxOf(estado.biomaMaximoAlcanzado, destino.bioma.ordinal)
        val estadoEnDestino = estado.copy(
            casillaActualId = destinoId,
            biomaMaximoAlcanzado = biomaMax
        )
        val pasosRestantes = (evento.pasosRestantes - 1).coerceAtLeast(0)

        _uiState.update {
            it.copy(
                estado = estadoEnDestino,
                eventoActivo = EventoTablero.Ninguno
            )
        }

        turnoJob?.cancel()
        turnoJob = viewModelScope.launch {
            if (pasosRestantes > 0) {
                avanzarPasosAnimado(estadoEnDestino, pasosRestantes)
            } else {
                delay(180L)
                resolverCasillaDeLlegada(estadoEnDestino)
            }
        }
    }

    private fun resolverCasillaDeLlegada(estado: EstadoTablero) {
        val casilla = MapaMedievalLore.obtenerCasilla(estado.casillaActualId)
        val estadoConBioma = estado.copy(
            biomaMaximoAlcanzado = maxOf(estado.biomaMaximoAlcanzado, casilla.bioma.ordinal)
        )

        when (casilla.tipo) {
            TipoCasilla.CAMINO_REAL -> {
                val nuevoEstado = estadoConBioma.copy(monedas = estadoConBioma.monedas + 10)
                actualizarYGuardar(
                    nuevoEstado = nuevoEstado,
                    nuevoEvento = EventoTablero.ResultadoCasilla(
                        titulo = casilla.nombre,
                        detalle = "Avance seguro por el Camino Real. Recibes +10 monedas.",
                        esPositivo = true
                    )
                )
            }

            TipoCasilla.PUERTA_SELLADA -> {
                val nuevoEstado = estadoConBioma.copy(monedas = estadoConBioma.monedas + 20)
                actualizarYGuardar(
                    nuevoEstado = nuevoEstado,
                    nuevoEvento = EventoTablero.ResultadoCasilla(
                        titulo = "Atajo Desbloqueado",
                        detalle = "Cruzaste la Puerta Sellada evitando las trampas del pantano. Ganas +20 monedas.",
                        esPositivo = true
                    )
                )
            }

            TipoCasilla.COFRE_GREMIO -> {
                val premio = Random.nextInt(4)
                val (nuevoEstado, textoPremio) = when (premio) {
                    0 -> estadoConBioma.copy(monedas = estadoConBioma.monedas + 45) to
                            "Abriste un Cofre del Gremio y encontraste +45 monedas."
                    1 -> estadoConBioma.copy(dadosDisponibles = estadoConBioma.dadosDisponibles + 1) to
                            "Encontraste un Dado de Aventura adicional (+1 Dado)."
                    2 -> estadoConBioma.copy(llaves = estadoConBioma.llaves + 1) to
                            "Encontraste una Llave Antigua (+1 Llave) para abrir puertas selladas."
                    else -> estadoConBioma.copy(
                        pociones = estadoConBioma.pociones + 1,
                        monedas = estadoConBioma.monedas + 20
                    ) to "Encontraste +1 Poción Purificadora y +20 monedas."
                }
                actualizarYGuardar(
                    nuevoEstado = nuevoEstado,
                    nuevoEvento = EventoTablero.ResultadoCasilla(
                        titulo = casilla.nombre,
                        detalle = textoPremio,
                        esPositivo = true
                    )
                )
            }

            TipoCasilla.TRAMPA_FOSO -> {
                if (estadoConBioma.escudos > 0) {
                    val nuevoEstado = estadoConBioma.copy(escudos = estadoConBioma.escudos - 1)
                    actualizarYGuardar(
                        nuevoEstado = nuevoEstado,
                        nuevoEvento = EventoTablero.ResultadoCasilla(
                            titulo = "Trampa Bloqueada",
                            detalle = "Tu Escudo del Gremio absorbió la Trampa de Foso. No retrocedes ni pierdes monedas.",
                            esPositivo = true
                        )
                    )
                } else {
                    val retroceso1 = casilla.anterior ?: estadoConBioma.casillaActualId
                    val retroceso2 = MapaMedievalLore.obtenerCasilla(retroceso1).anterior ?: retroceso1
                    val monedasPerdidas = minOf(20, estadoConBioma.monedas)
                    val nuevoEstado = estadoConBioma.copy(
                        casillaActualId = retroceso2,
                        monedas = estadoConBioma.monedas - monedasPerdidas
                    )
                    actualizarYGuardar(
                        nuevoEstado = nuevoEstado,
                        nuevoEvento = EventoTablero.ResultadoCasilla(
                            titulo = casilla.nombre,
                            detalle = "Caíste en una Trampa de Foso sin Escudo: retrocedes a ${MapaMedievalLore.obtenerCasilla(retroceso2).nombre} y pierdes $monedasPerdidas monedas. Tu progreso académico sigue intacto.",
                            esPositivo = false
                        )
                    )
                }
            }

            TipoCasilla.PANTANO_MALDICION -> {
                val nuevoEstado = estadoConBioma.copy(ralentizado = true)
                actualizarYGuardar(
                    nuevoEstado = nuevoEstado,
                    nuevoEvento = EventoTablero.ResultadoCasilla(
                        titulo = casilla.nombre,
                        detalle = "El Pantano aplica Ralentizado: tu próximo dado se reducirá a la mitad. Puedes limpiarlo con una Poción o completando una misión.",
                        esPositivo = false
                    )
                )
            }

            TipoCasilla.EMBOSCADA_BANDIDOS -> {
                actualizarYGuardar(
                    nuevoEstado = estadoConBioma,
                    nuevoEvento = EventoTablero.MinijuegoDuelo(
                        titulo = "Emboscada en ${casilla.nombre}",
                        nombreRival = "Bandido de la Distracción",
                        monedasEnJuego = 25,
                        esDueloEspecial = false
                    )
                )
            }

            TipoCasilla.CASILLA_DUELO -> {
                actualizarYGuardar(
                    nuevoEstado = estadoConBioma,
                    nuevoEvento = EventoTablero.MinijuegoDuelo(
                        titulo = "Desafío en ${casilla.nombre}",
                        nombreRival = "Guardián del Enfoque",
                        monedasEnJuego = 40,
                        esDueloEspecial = true
                    )
                )
            }

            TipoCasilla.TABERNA_MERCADER -> {
                actualizarYGuardar(
                    nuevoEstado = estadoConBioma,
                    nuevoEvento = EventoTablero.TabernaAbierta(casilla.nombre)
                )
            }

            TipoCasilla.CIUDADELA_JEFE -> {
                val jefe = CatalogoJefesCiudadela.obtenerJefeParaCampana(estadoConBioma.campanasCompletadas)
                val estadoSincronizado = estadoConBioma.copy(
                    vidaJefeMaxima = jefe.vidaMaxima,
                    vidaJefeActual = estadoConBioma.vidaJefeActual.coerceIn(1, jefe.vidaMaxima)
                )
                actualizarYGuardar(
                    nuevoEstado = estadoSincronizado,
                    nuevoEvento = EventoTablero.EncuentroJefe(
                        jefe = jefe,
                        vidaActual = estadoSincronizado.vidaJefeActual,
                        nivelJugador = _uiState.value.nivelJugador
                    )
                )
            }
        }
    }

    // RESULTADO DEL MINIJUEGO

    fun resolverResultadoMinijuego(
        ganoJugador: Boolean,
        monedasEnJuego: Int,
        esDueloEspecial: Boolean
    ) {
        val estado = _uiState.value.estado
        val (nuevoEstado, resultado) = if (ganoJugador) {
            val dadoExtra = if (esDueloEspecial) 1 else 0
            val detalle = if (esDueloEspecial) {
                "Victoria en el duelo. Recibes +$monedasEnJuego monedas y +1 Dado de Aventura."
            } else {
                "Repeliste la emboscada con éxito. Conservas tu camino y ganas +$monedasEnJuego monedas."
            }
            estado.copy(
                monedas = estado.monedas + monedasEnJuego,
                dadosDisponibles = estado.dadosDisponibles + dadoExtra,
                duelosGanados = estado.duelosGanados + 1
            ) to EventoTablero.ResultadoCasilla("Victoria en el Duelo", detalle, true)
        } else {
            val perdida = minOf(monedasEnJuego, estado.monedas)
            estado.copy(
                monedas = estado.monedas - perdida
            ) to EventoTablero.ResultadoCasilla(
                titulo = "Derrota en el Duelo",
                detalle = "El rival se llevó $perdida monedas del botín, pero tu progreso académico y casilla permanecen seguros.",
                esPositivo = false
            )
        }

        actualizarYGuardar(nuevoEstado, resultado)
    }

    // TABERNA, OBJETOS Y COMBATE EN LA CIUDADELA POR NIVEL

    fun abrirTabernaSiCorresponde() {
        val casilla = _uiState.value.casillaActual
        if (casilla.tipo == TipoCasilla.TABERNA_MERCADER) {
            _uiState.update { it.copy(eventoActivo = EventoTablero.TabernaAbierta(casilla.nombre)) }
        }
    }

    fun comprarEnTaberna(item: ItemTaberna) {
        val estado = _uiState.value.estado
        if (estado.monedas < item.costoMonedas) {
            mostrarBanner("Monedas insuficientes para comprar ${item.nombre}.")
            return
        }

        val nuevoEstado = when (item) {
            ItemTaberna.ESCUDO -> estado.copy(
                monedas = estado.monedas - item.costoMonedas,
                escudos = estado.escudos + 1
            )
            ItemTaberna.POCION -> estado.copy(
                monedas = estado.monedas - item.costoMonedas,
                pociones = estado.pociones + 1
            )
            ItemTaberna.LLAVE -> estado.copy(
                monedas = estado.monedas - item.costoMonedas,
                llaves = estado.llaves + 1
            )
            ItemTaberna.DADO_CARGADO -> estado.copy(
                monedas = estado.monedas - item.costoMonedas,
                dadosCargados = estado.dadosCargados + 1
            )
        }

        actualizarYGuardar(nuevoEstado, _uiState.value.eventoActivo)
        mostrarBanner("Compraste ${item.nombre}.")
    }

    fun usarPocionLimpiarPantano() {
        val estado = _uiState.value.estado
        if (!estado.ralentizado) {
            mostrarBanner("No tienes ninguna maldición activa que limpiar.")
            return
        }
        if (estado.pociones <= 0) {
            mostrarBanner("No tienes Pociones. Compra una en la Taberna o completa una misión.")
            return
        }

        val nuevoEstado = estado.copy(
            pociones = estado.pociones - 1,
            ralentizado = false
        )
        actualizarYGuardar(nuevoEstado, EventoTablero.Ninguno)
        mostrarBanner("Poción usada: estado Ralentizado eliminado.")
    }

    private fun resolverAsaltoAlJefe(
        estado: EstadoTablero,
        danoBase: Int,
        fuente: String
    ) {
        val nivelJugador = _uiState.value.nivelJugador
        val jefe = CatalogoJefesCiudadela.obtenerJefeParaCampana(estado.campanasCompletadas)
        val diferenciaNivel = jefe.nivelRequerido - nivelJugador

        // Caso 1: El Jefe supera al jugador por 3 o mas niveles -> derrota automatica y retirada
        if (diferenciaNivel >= CatalogoJefesCiudadela.MARGEN_DERROTA_AUTOMATICA) {
            val monedasPerdidas = minOf(15, estado.monedas)
            val casillaRetirada = MapaMedievalLore.obtenerCasilla(
                MapaMedievalLore.CASILLA_CAMPAMENTO_PRE_CIUDADELA_ID
            )
            val estadoRetirada = estado.copy(
                casillaActualId = casillaRetirada.id,
                monedas = estado.monedas - monedasPerdidas
            )
            actualizarYGuardar(
                nuevoEstado = estadoRetirada,
                nuevoEvento = EventoTablero.DerrotaPorNivel(
                    jefe = jefe,
                    nivelJugador = nivelJugador,
                    monedasPerdidas = monedasPerdidas,
                    casillaRetiradaNombre = casillaRetirada.nombre
                )
            )
            return
        }

        // Caso 2: 1 o 2 niveles debajo -> combate dificil
        val (danoFinal, notaNivel) = when {
            diferenciaNivel in 1..2 -> {
                val reducido = (danoBase * 0.6f).toInt().coerceAtLeast(8)
                reducido to "$fuente infligió $reducido de daño (reducido por estar en Nivel $nivelJugador frente a Nivel ${jefe.nivelRequerido})."
            }
            nivelJugador >= jefe.nivelRequerido + 2 -> {
                val potenciado = (danoBase * 1.15f).toInt()
                potenciado to "$fuente infligió $potenciado de daño (+15% de ventaja por tu nivel)."
            }
            else -> {
                danoBase to "$fuente infligió $danoBase de daño directo al Jefe."
            }
        }

        val vidaMaximaActual = jefe.vidaMaxima
        val vidaPrevia = estado.vidaJefeActual.coerceIn(1, vidaMaximaActual)
        val vidaRestante = (vidaPrevia - danoFinal).coerceAtLeast(0)

        if (vidaRestante == 0) {
            val nuevaCampanaCompletada = estado.campanasCompletadas + 1
            val siguienteJefe = CatalogoJefesCiudadela.obtenerJefeParaCampana(nuevaCampanaCompletada)
            val estadoVictoria = estado.copy(
                casillaActualId = MapaMedievalLore.CASILLA_INICIO_ID,
                monedas = estado.monedas + 120,
                llaves = estado.llaves + 1,
                dadosDisponibles = estado.dadosDisponibles + 1,
                vidaJefeActual = siguienteJefe.vidaMaxima,
                vidaJefeMaxima = siguienteJefe.vidaMaxima,
                campanasCompletadas = nuevaCampanaCompletada,
                ralentizado = false
            )
            actualizarYGuardar(
                nuevoEstado = estadoVictoria,
                nuevoEvento = EventoTablero.ResultadoCasilla(
                    titulo = "¡${jefe.nombre} Derrotado!",
                    detalle = "Conquistaste la Campaña #${jefe.campanaNumero}. Recibes +120 monedas, +1 Llave y +1 Dado. Próximo desafío: ${siguienteJefe.nombre} (Nivel ${siguienteJefe.nivelRequerido}).",
                    esPositivo = true
                )
            )
        } else {
            val estadoCombate = estado.copy(
                vidaJefeActual = vidaRestante,
                vidaJefeMaxima = vidaMaximaActual
            )
            actualizarYGuardar(
                nuevoEstado = estadoCombate,
                nuevoEvento = EventoTablero.EncuentroJefe(
                    jefe = jefe,
                    vidaActual = vidaRestante,
                    nivelJugador = nivelJugador,
                    ultimoGolpeDetalle = notaNivel
                )
            )
        }
    }

    // BLOQUES DE ENFOQUE

    fun iniciarBloqueEnfoque(
        titulo: String,
        duracionSegundos: Int,
        dadosRecompensa: Int,
        monedasRecompensa: Int,
        otorgaEscudo: Boolean,
        danoAlJefe: Int
    ) {
        if (_uiState.value.enfoqueActivo) return

        enfoqueJob?.cancel()
        enfoqueJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    enfoqueActivo = true,
                    tituloBloqueActivo = titulo,
                    segundosTotalesEnfoque = duracionSegundos,
                    segundosRestantesEnfoque = duracionSegundos
                )
            }

            var restantes = duracionSegundos
            while (restantes > 0) {
                delay(1000L)
                restantes--
                _uiState.update { it.copy(segundosRestantesEnfoque = restantes) }
            }

            completarBloqueEnfoque(
                titulo = titulo,
                dadosRecompensa = dadosRecompensa,
                monedasRecompensa = monedasRecompensa,
                otorgaEscudo = otorgaEscudo,
                danoAlJefe = danoAlJefe
            )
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
                mensajeBanner = "Bloque interrumpido antes de terminar. No se otorgaron dados."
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
            monedas = estado.monedas + monedasRecompensa,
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

        // Si esta en la Ciudadela y cumple nivel minimo (no derrota automatica), el bloque golpea al Jefe
        if (estadoActualizado.casillaActualId == MapaMedievalLore.CASILLA_JEFE_ID && !actual.esDerrotaAutomaticaPorNivel) {
            resolverAsaltoAlJefe(estadoActualizado, danoAlJefe, titulo)
            return
        }

        val avisoTope = if (dadosAcreditados < dadosRecompensa) {
            " (Tope diario de ${MapaMedievalLore.TOPE_DADOS_DIARIOS} dados alcanzado)."
        } else {
            "."
        }
        val avisoPantano = if (limpioMaldicion) " Además limpiaste el estado Ralentizado." else ""
        val avisoEscudo = if (otorgaEscudo) " +1 Escudo" else ""
        val avisoNivel = if (estadoActualizado.casillaActualId == MapaMedievalLore.CASILLA_JEFE_ID && actual.esDerrotaAutomaticaPorNivel) {
            " Completa misiones de tus asignaturas para subir de nivel antes de enfrentar a ${actual.jefeActual.nombre} (Nivel ${actual.jefeActual.nivelRequerido})."
        } else {
            ""
        }

        actualizarYGuardar(
            nuevoEstado = estadoActualizado,
            nuevoEvento = EventoTablero.ResultadoCasilla(
                titulo = "Bloque Completado",
                detalle = "Ganaste +$dadosAcreditados dado(s), +$monedasRecompensa monedas$avisoEscudo$avisoTope$avisoPantano$avisoNivel",
                esPositivo = true
            )
        )
    }

    // UTILIDADES Y PERSISTENCIA

    fun cerrarEvento() {
        _uiState.update { actual ->
            if (actual.eventoActivo is EventoTablero.ElegirBifurcacion) {
                actual
            } else {
                actual.copy(eventoActivo = EventoTablero.Ninguno)
            }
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
        nuevoEvento: EventoTablero
    ) {
        _uiState.update {
            it.copy(
                estado = nuevoEstado,
                eventoActivo = nuevoEvento
            )
        }
        persistirEstadoEnNube(nuevoEstado)
    }

    private fun persistirEstadoEnNube(estado: EstadoTablero) {
        if (uidActual.isNotBlank()) {
            viewModelScope.launch {
                val resultado = repository.guardarEstadoTablero(uidActual, estado)
                resultado.onFailure { error ->
                    _uiState.update {
                        it.copy(errorFirestore = error.message)
                    }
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