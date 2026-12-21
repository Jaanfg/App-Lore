package com.jaanfg.lore.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jaanfg.lore.data.Item
import com.jaanfg.lore.data.ProgresoUsuario
import com.jaanfg.lore.model.MisionSugeridaOraculo
import com.jaanfg.lore.model.OfertaTiendaGremio
import com.jaanfg.lore.model.PropuestaMisionSyllabus
import com.jaanfg.lore.repository.AppRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

private data class CalculoNivel(
    val nivel: Int,
    val xpEnNivelActual: Int,
    val xpParaSiguienteNivel: Int,
    val progresoNivel: Float
)

private data class MetricasTableroLogros(
    val biomaMaximoAlcanzado: Int = 0,
    val duelosGanados: Int = 0,
    val puertasSelladasAbiertas: Int = 0,
    val campanasCompletadas: Int = 0,
    val misionesAportadas: Int = 0,
    val sincronizado: Boolean = false
)

private data class SnapshotObservacionApp(
    val misiones: List<Item>,
    val progreso: ProgresoUsuario,
    val metricasTablero: MetricasTableroLogros,
    val fechasRescatadas: Set<String>
)

class AppViewModel(private val repository: AppRepository) : ViewModel() {

    companion object {
        const val TITULO_INICIAL_UNIVERSAL = "Iniciado del Saber"

        private val TITULOS_LEGACY_INFORMATICA = setOf(
            "Aprendiz del Código",
            "Paladín del Código",
            "Arquitecto del Código"
        )

        private val TITULOS_POR_NIVEL = setOf(
            "Iniciado del Saber",
            "Explorador Curioso",
            "Erudito del Pergamino",
            "Estratega Constante",
            "Guardián del Conocimiento",
            "Sabio de la Torre",
            "Maestro de Crónicas",
            "Leyenda de Lore"
        )

        fun tituloUniversalPorNivel(nivel: Int): String = when {
            nivel <= 1 -> "Iniciado del Saber"
            nivel == 2 -> "Explorador Curioso"
            nivel == 3 -> "Erudito del Pergamino"
            nivel == 4 -> "Estratega Constante"
            nivel == 5 -> "Guardián del Conocimiento"
            nivel == 6 -> "Sabio de la Torre"
            nivel == 7 -> "Maestro de Crónicas"
            else -> "Leyenda de Lore"
        }
    }

    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private val _metricasTablero = MutableStateFlow(MetricasTableroLogros())
    private val _fechasRescatadas = MutableStateFlow<Set<String>>(emptySet())
    private val progresoMutex = Mutex()

    private val localeChile: Locale = Locale.Builder().setLanguage("es").setRegion("CL").build()
    private val zonaChile: TimeZone = TimeZone.getTimeZone("America/Santiago")

    private var userIdActual: String = ""
    private var observacionJob: Job? = null
    private var esUsuarioPro: Boolean = false

    private val idsLogrosNotificados = mutableSetOf<Int>()
    private val colaNotificacionesLogros = ArrayDeque<LogroTrofeo>()
    private var primeraCargaAcademica = true
    private var primeraCargaTablero = true
    private var nivelAnteriorRegistrado: Int? = null

    fun actualizarEstadoPro(esPro: Boolean) {
        esUsuarioPro = esPro
    }

    fun cargarFechasRescatadas(fechas: Set<String>) {
        val limpias = fechas.map { it.trim() }.filter { it.isNotBlank() }.toSet()
        if (_fechasRescatadas.value != limpias) {
            _fechasRescatadas.value = limpias
        }
    }

    fun acreditarEscudosMensualesPro(cantidad: Int = 2) {
        if (userIdActual.isBlank() || cantidad <= 0) return
        viewModelScope.launch {
            progresoMutex.withLock {
                val progreso = repository.obtenerProgresoActual(userIdActual)
                repository.guardarProgreso(
                    progreso.copy(escudosRacha = progreso.escudosRacha + cantidad)
                )
            }
            _uiState.update {
                it.copy(
                    mensajeRecompensa = "Bono mensual Lore Pro: +$cantidad Escudos de Racha acreditados en tu inventario."
                )
            }
        }
    }

    fun rescatarRacha24h(
        fechaAyerFaltante: String,
        esPro: Boolean,
        onRescateExitoso: (String) -> Unit
    ) {
        val fechaLimpia = fechaAyerFaltante.trim()
        if (userIdActual.isBlank() || fechaLimpia.isBlank()) return

        viewModelScope.launch {
            var rescatada = false
            var mensajeFinal = ""

            progresoMutex.withLock {
                val progreso = repository.obtenerProgresoActual(userIdActual)
                if (!esPro && progreso.escudosRacha <= 0) {
                    mensajeFinal = "Necesitas un Escudo de Racha o activar Lore Pro para rescatar tu racha."
                    return@withLock
                }

                if (progreso.escudosRacha > 0) {
                    repository.guardarProgreso(
                        progreso.copy(escudosRacha = (progreso.escudosRacha - 1).coerceAtLeast(0))
                    )
                    mensajeFinal = if (esPro) {
                        "¡Racha rescatada con Lore Pro! Se utilizó 1 Escudo de Racha."
                    } else {
                        "¡Racha rescatada! Se utilizó 1 Escudo de Racha de tu inventario."
                    }
                } else {
                    // Rescate de cortesía incluido para miembros Lore Pro dentro de la ventana de 24 h
                    mensajeFinal = "¡Racha rescatada con el beneficio de protección 24 h de Lore Pro!"
                }
                rescatada = true
            }

            if (rescatada) {
                _fechasRescatadas.update { it + fechaLimpia }
                onRescateExitoso(fechaLimpia)
            }

            if (mensajeFinal.isNotBlank()) {
                _uiState.update { it.copy(mensajeRecompensa = mensajeFinal) }
            }
        }
    }

    private fun ProgresoUsuario.esVacioPorDefecto(): Boolean {
        val tituloLimpio = tituloHeroe.trim()
        return monedas == 0 &&
                llaves == 0 &&
                xpExtra == 0 &&
                cofresAbiertos == 0 &&
                escudosRacha == 0 &&
                (tituloLimpio.isBlank() ||
                        tituloLimpio == TITULO_INICIAL_UNIVERSAL ||
                        tituloLimpio in TITULOS_LEGACY_INFORMATICA) &&
                !tutorialVisto &&
                !tutorialCompletado
    }

    private fun resolverTituloVisible(tituloGuardado: String, nivel: Int): String {
        val limpio = tituloGuardado.trim()
        return if (limpio.isBlank() || limpio in TITULOS_LEGACY_INFORMATICA || limpio in TITULOS_POR_NIVEL) {
            tituloUniversalPorNivel(nivel)
        } else {
            limpio
        }
    }

    fun establecerUsuario(uid: String, correo: String) {
        if (uid == userIdActual && observacionJob?.isActive == true) return
        userIdActual = uid
        observacionJob?.cancel()

        idsLogrosNotificados.clear()
        colaNotificacionesLogros.clear()
        primeraCargaAcademica = true
        primeraCargaTablero = true
        nivelAnteriorRegistrado = null
        _metricasTablero.value = MetricasTableroLogros()
        _fechasRescatadas.value = emptySet()
        _uiState.value = AppUiState()

        if (uid.isBlank()) return

        observacionJob = viewModelScope.launch {
            val progresoLocalInicial = repository.obtenerProgresoSiExiste(uid)
            val misionesLocalesIniciales = repository.obtenerMisionesLocalesUnaVez(uid)
            val respaldoNube = repository.descargarRespaldoNube(uid)

            if (respaldoNube != null) {
                if (misionesLocalesIniciales.isEmpty() && respaldoNube.misiones.isNotEmpty()) {
                    repository.restaurarMisionesLocales(respaldoNube.misiones)
                }
                if (respaldoNube.progreso != null &&
                    (progresoLocalInicial == null || progresoLocalInicial.esVacioPorDefecto())
                ) {
                    val progresoNormalizado = if (respaldoNube.progreso.tituloHeroe in TITULOS_LEGACY_INFORMATICA) {
                        respaldoNube.progreso.copy(tituloHeroe = TITULO_INICIAL_UNIVERSAL)
                    } else {
                        respaldoNube.progreso
                    }
                    repository.guardarProgresoSoloLocal(progresoNormalizado)
                }
            }

            val progresoFinal = repository.obtenerProgresoSiExiste(uid)
            val misionesFinales = repository.obtenerMisionesLocalesUnaVez(uid)

            if (progresoFinal == null) {
                repository.guardarProgreso(
                    ProgresoUsuario(
                        userId = uid,
                        tituloHeroe = TITULO_INICIAL_UNIVERSAL
                    )
                )
            } else if (progresoFinal.tituloHeroe in TITULOS_LEGACY_INFORMATICA) {
                repository.guardarProgreso(progresoFinal.copy(tituloHeroe = TITULO_INICIAL_UNIVERSAL))
            } else if (respaldoNube?.progreso == null) {
                repository.respaldarProgresoEnNube(progresoFinal)
            }

            if (misionesFinales.isNotEmpty() && (respaldoNube == null || respaldoNube.misiones.isEmpty())) {
                repository.respaldarMisionesEnNube(misionesFinales)
            }

            combine(
                repository.obtenerMisionesPorUsuario(uid),
                repository.observarProgreso(uid),
                _metricasTablero,
                _fechasRescatadas
            ) { listaMisiones, progreso, metricasTablero, fechasRescatadas ->
                SnapshotObservacionApp(
                    misiones = listaMisiones,
                    progreso = progreso ?: ProgresoUsuario(userId = uid, tituloHeroe = TITULO_INICIAL_UNIVERSAL),
                    metricasTablero = metricasTablero,
                    fechasRescatadas = fechasRescatadas
                )
            }.collect { snap ->
                actualizarEstado(
                    listaMisiones = snap.misiones,
                    progreso = snap.progreso,
                    metricasTablero = snap.metricasTablero,
                    fechasRescatadas = snap.fechasRescatadas
                )
            }
        }
    }

    suspend fun eliminarDatosLocalesUsuario(uid: String) {
        if (uid.isBlank()) return
        observacionJob?.cancel()
        progresoMutex.withLock {
            repository.eliminarDatosLocalesUsuario(uid)
        }
        if (uid == userIdActual) {
            userIdActual = ""
            esUsuarioPro = false
            idsLogrosNotificados.clear()
            colaNotificacionesLogros.clear()
            primeraCargaAcademica = true
            primeraCargaTablero = true
            nivelAnteriorRegistrado = null
            _metricasTablero.value = MetricasTableroLogros()
            _fechasRescatadas.value = emptySet()
            _uiState.value = AppUiState()
        }
    }

    fun abrirTutorialManual() {
        _uiState.update { it.copy(tutorialAbiertoManualmente = true) }
    }

    fun saltarTutorial() {
        _uiState.update { it.copy(tutorialVisto = true, tutorialAbiertoManualmente = false) }
        if (userIdActual.isBlank()) return
        viewModelScope.launch {
            progresoMutex.withLock {
                val progreso = repository.obtenerProgresoActual(userIdActual)
                if (!progreso.tutorialVisto) {
                    repository.guardarProgreso(progreso.copy(tutorialVisto = true))
                }
            }
        }
    }

    fun completarTutorial(onPrimeraVezCompletado: () -> Unit) {
        _uiState.update { it.copy(tutorialVisto = true, tutorialAbiertoManualmente = false) }
        if (userIdActual.isBlank()) return
        viewModelScope.launch {
            var esPrimeraVez = false
            progresoMutex.withLock {
                val progreso = repository.obtenerProgresoActual(userIdActual)
                esPrimeraVez = !progreso.tutorialCompletado
                if (!progreso.tutorialVisto || !progreso.tutorialCompletado) {
                    repository.guardarProgreso(
                        progreso.copy(
                            tutorialVisto = true,
                            tutorialCompletado = true
                        )
                    )
                }
            }
            if (esPrimeraVez) {
                onPrimeraVezCompletado()
            }
        }
    }

    suspend fun aplicarMovimientoTablero(deltaMonedas: Int, deltaLlaves: Int) {
        if (userIdActual.isBlank() || (deltaMonedas == 0 && deltaLlaves == 0)) return
        progresoMutex.withLock {
            val progreso = repository.obtenerProgresoActual(userIdActual)
            repository.guardarProgreso(
                progreso.copy(
                    monedas = (progreso.monedas + deltaMonedas).coerceAtLeast(0),
                    llaves = (progreso.llaves + deltaLlaves).coerceAtLeast(0)
                )
            )
        }
    }

    fun sincronizarMetricasTablero(
        biomaMaximoAlcanzado: Int,
        duelosGanados: Int,
        puertasSelladasAbiertas: Int,
        campanasCompletadas: Int,
        misionesAportadas: Int
    ) {
        val nuevasMetricas = MetricasTableroLogros(
            biomaMaximoAlcanzado = biomaMaximoAlcanzado,
            duelosGanados = duelosGanados,
            puertasSelladasAbiertas = puertasSelladasAbiertas,
            campanasCompletadas = campanasCompletadas,
            misionesAportadas = misionesAportadas,
            sincronizado = true
        )
        if (_metricasTablero.value == nuevasMetricas) return
        _metricasTablero.value = nuevasMetricas
    }

    private fun calcularNivelProgresivo(xpTotal: Int): CalculoNivel {
        var nivel = 1
        var xpRestante = xpTotal.coerceAtLeast(0)
        var xpRequerida = 500
        while (xpRestante >= xpRequerida) {
            xpRestante -= xpRequerida
            nivel++
            xpRequerida = 500 + (nivel - 1) * 250
        }
        val porcentaje = (xpRestante.toFloat() / xpRequerida.toFloat()).coerceIn(0f, 1f)
        return CalculoNivel(nivel, xpRestante, xpRequerida, porcentaje)
    }

    private fun actualizarEstado(
        listaMisiones: List<Item>,
        progreso: ProgresoUsuario,
        metricasTablero: MetricasTableroLogros,
        fechasRescatadas: Set<String>
    ) {
        val xpMisiones = listaMisiones.filter { it.completada }.sumOf { it.xpOtorgada }
        val xpTotal = (xpMisiones + progreso.xpExtra).coerceAtLeast(0)
        val calculoNivel = calcularNivelProgresivo(xpTotal)

        val nivel = calculoNivel.nivel
        val tituloVisible = resolverTituloVisible(progreso.tituloHeroe, nivel)
        val completadas = listaMisiones.count { it.completada }
        val pendientes = listaMisiones.count { !it.completada }
        val jefesDerrotados = listaMisiones.count { it.jefeDerrotado }
        val (rachaCalculada, aseguradaHoy) = calcularRachaAutomatica(listaMisiones, fechasRescatadas)

        val logrosCalculados = construirLogros(
            totalMisiones = listaMisiones.size,
            totalCompletadas = completadas,
            jefesDerrotados = jefesDerrotados,
            cofresAbiertos = progreso.cofresAbiertos,
            xpTotal = xpTotal,
            rachaDias = rachaCalculada,
            nivelActual = nivel,
            tutorialCompletado = progreso.tutorialCompletado,
            metricasTablero = metricasTablero
        )

        var nuevoNivelAlcanzado: Int? = null
        val logrosAcademicos = logrosCalculados.filter { it.categoria == CategoriaLogro.ACADEMICO }
        val logrosTablero = logrosCalculados.filter { it.categoria == CategoriaLogro.TABLERO }

        if (primeraCargaAcademica) {
            logrosAcademicos.filter { it.obtenido }.forEach { idsLogrosNotificados.add(it.id) }
            nivelAnteriorRegistrado = nivel
            primeraCargaAcademica = false
        } else {
            logrosAcademicos
                .filter { it.obtenido && !idsLogrosNotificados.contains(it.id) }
                .forEach { logro ->
                    idsLogrosNotificados.add(logro.id)
                    colaNotificacionesLogros.addLast(logro)
                }
            if (nivelAnteriorRegistrado != null && nivel > nivelAnteriorRegistrado!!) {
                nuevoNivelAlcanzado = nivel
            }
            nivelAnteriorRegistrado = nivel
        }

        if (metricasTablero.sincronizado) {
            if (primeraCargaTablero) {
                logrosTablero.filter { it.obtenido }.forEach { idsLogrosNotificados.add(it.id) }
                primeraCargaTablero = false
            } else {
                logrosTablero
                    .filter { it.obtenido && !idsLogrosNotificados.contains(it.id) }
                    .forEach { logro ->
                        idsLogrosNotificados.add(logro.id)
                        colaNotificacionesLogros.addLast(logro)
                    }
            }
        }

        _uiState.update { estadoActual ->
            val filtradas = aplicarFiltros(listaMisiones, estadoActual.textoBusqueda, estadoActual.filtroSeleccionado)
            val notificacionActiva = estadoActual.notificacionLogro ?: colaNotificacionesLogros.removeFirstOrNull()

            estadoActual.copy(
                misiones = listaMisiones,
                misionesFiltradas = filtradas,
                xpTotal = xpTotal,
                nivelActual = nivel,
                xpEnNivelActual = calculoNivel.xpEnNivelActual,
                xpParaSiguienteNivel = calculoNivel.xpParaSiguienteNivel,
                progresoNivel = calculoNivel.progresoNivel,
                totalCompletadas = completadas,
                totalPendientes = pendientes,
                rachaDias = rachaCalculada,
                rachaAseguradaHoy = aseguradaHoy,
                monedas = progreso.monedas,
                llaves = progreso.llaves,
                cofresAbiertos = progreso.cofresAbiertos,
                escudosRacha = progreso.escudosRacha,
                tituloHeroe = tituloVisible,
                logros = logrosCalculados,
                notificacionLogro = notificacionActiva,
                notificacionNivel = nuevoNivelAlcanzado ?: estadoActual.notificacionNivel,
                progresoCargado = true,
                tutorialVisto = progreso.tutorialVisto,
                tutorialCompletado = progreso.tutorialCompletado
            )
        }
    }

    private fun construirLogros(
        totalMisiones: Int,
        totalCompletadas: Int,
        jefesDerrotados: Int,
        cofresAbiertos: Int,
        xpTotal: Int,
        rachaDias: Int,
        nivelActual: Int,
        tutorialCompletado: Boolean,
        metricasTablero: MetricasTableroLogros
    ): List<LogroTrofeo> = listOf(
        LogroTrofeo(16, "Tutorial Completado", "Completa el tutorial interactivo de bienvenida", "Primera Chispa", RangoTrofeo.BRONCE, if (tutorialCompletado) 1 else 0, 1, CategoriaLogro.ACADEMICO),
        LogroTrofeo(1, "Primer Paso Académico", "Registra tu primera misión por asignatura", "Inicio del Aventurero", RangoTrofeo.BRONCE, totalMisiones, 1, CategoriaLogro.ACADEMICO),
        LogroTrofeo(2, "Primera Entrega Cumplida", "Completa 1 misión académica", "Cumplimiento Inicial", RangoTrofeo.BRONCE, totalCompletadas, 1, CategoriaLogro.ACADEMICO),
        LogroTrofeo(3, "Cazador de Jefes", "Derrota a 1 jefe mediante Batalla de Enfoque", "Primera Victoria", RangoTrofeo.BRONCE, jefesDerrotados, 1, CategoriaLogro.ACADEMICO),
        LogroTrofeo(4, "Explorador del Gremio", "Abre tu primer Cofre del Gremio en el perfil", "Rango de Gremio", RangoTrofeo.PLATA, cofresAbiertos, 1, CategoriaLogro.ACADEMICO),
        LogroTrofeo(5, "Ascenso a Nivel 2", "Alcanza 500 XP acumulados", "Estudiante Avanzado", RangoTrofeo.PLATA, xpTotal, 500, CategoriaLogro.ACADEMICO),
        LogroTrofeo(6, "Constancia Activa", "Alcanza una racha de 3 días consecutivos", "Disciplina Semestral", RangoTrofeo.PLATA, rachaDias, 3, CategoriaLogro.ACADEMICO),
        LogroTrofeo(7, "Maestro Cazador", "Derrota a 3 jefes en Batalla de Enfoque", "Dominio del Enfoque", RangoTrofeo.ORO, jefesDerrotados, 3, CategoriaLogro.ACADEMICO),
        LogroTrofeo(8, "Cumplidor Destacado", "Completa 5 misiones académicas", "Constancia en Entregas", RangoTrofeo.ORO, totalCompletadas, 5, CategoriaLogro.ACADEMICO),
        LogroTrofeo(9, "Aventurero Consolidado", "Alcanza el Nivel 5", "Rango de Nivel 5", RangoTrofeo.ORO, nivelActual, 5, CategoriaLogro.ACADEMICO),
        LogroTrofeo(10, "Explorador del Bosque", "Llega al Bosque de los Susurros en el Tablero", "Travesía Iniciada", RangoTrofeo.BRONCE, metricasTablero.biomaMaximoAlcanzado, 1, CategoriaLogro.TABLERO),
        LogroTrofeo(11, "Motor de Campaña", "Aporta dados al tablero completando 2 misiones de tus ramos", "Estudio en Marcha", RangoTrofeo.BRONCE, metricasTablero.misionesAportadas, 2, CategoriaLogro.TABLERO),
        LogroTrofeo(12, "Invicto en Duelos", "Gana 2 duelos o emboscadas de dados en el Tablero", "Mano Firme", RangoTrofeo.PLATA, metricasTablero.duelosGanados, 2, CategoriaLogro.TABLERO),
        LogroTrofeo(13, "Maestro de la Puerta Sellada", "Abre 1 Puerta Sellada usando una Llave en el Pantano Maldito", "Estratega del Atajo", RangoTrofeo.PLATA, metricasTablero.puertasSelladasAbiertas, 1, CategoriaLogro.TABLERO),
        LogroTrofeo(14, "Asedio a la Ciudadela", "Llega a la Ciudadela del Jefe en el Tablero", "Frontera del Trono", RangoTrofeo.ORO, metricasTablero.biomaMaximoAlcanzado, 3, CategoriaLogro.TABLERO),
        LogroTrofeo(15, "Conquistador de la Ciudadela", "Derrota a 1 Jefe de la Ciudadela y completa una campaña", "Leyenda del Tablero", RangoTrofeo.ORO, metricasTablero.campanasCompletadas, 1, CategoriaLogro.TABLERO)
    )

    fun descartarNotificacionLogro() {
        val siguiente = colaNotificacionesLogros.removeFirstOrNull()
        _uiState.update { it.copy(notificacionLogro = siguiente) }
    }

    fun descartarNotificacionNivel() {
        _uiState.update { it.copy(notificacionNivel = null) }
    }

    fun cerrarAnimacionLlave() {
        _uiState.update { it.copy(animacionLlaveActiva = false) }
    }

    fun cerrarAnimacionCofre() {
        _uiState.update { it.copy(resultadoCofreAnimado = null) }
    }

    private fun crearFormatoFechaChile(): SimpleDateFormat =
        SimpleDateFormat("dd-M-yyyy", localeChile).apply { timeZone = zonaChile }

    private fun obtenerFechaHoy(): String =
        crearFormatoFechaChile().format(Calendar.getInstance(zonaChile, localeChile).time)

    private fun calcularRachaAutomatica(
        listaMisiones: List<Item>,
        fechasRescatadas: Set<String>
    ): Pair<Int, Boolean> {
        val fechasUnicas = (
                listaMisiones
                    .filter { it.completada && it.fechaCompletada.isNotBlank() }
                    .map { it.fechaCompletada.trim() } +
                        fechasRescatadas
                ).toSet()

        val formato = crearFormatoFechaChile()
        val calendario = Calendar.getInstance(zonaChile, localeChile)
        val hoyTexto = formato.format(calendario.time)
        val aseguradaHoy = fechasUnicas.contains(hoyTexto)

        if (!aseguradaHoy) calendario.add(Calendar.DAY_OF_YEAR, -1)

        var diasConsecutivos = 0
        while (fechasUnicas.contains(formato.format(calendario.time))) {
            diasConsecutivos++
            calendario.add(Calendar.DAY_OF_YEAR, -1)
        }
        return Pair(diasConsecutivos, aseguradaHoy)
    }

    fun actualizarBusqueda(nuevoTexto: String) {
        _uiState.update { estado ->
            estado.copy(
                textoBusqueda = nuevoTexto,
                misionesFiltradas = aplicarFiltros(estado.misiones, nuevoTexto, estado.filtroSeleccionado)
            )
        }
    }

    fun seleccionarFiltro(filtro: String) {
        _uiState.update { estado ->
            estado.copy(
                filtroSeleccionado = filtro,
                misionesFiltradas = aplicarFiltros(estado.misiones, estado.textoBusqueda, filtro)
            )
        }
    }

    private fun aplicarFiltros(lista: List<Item>, busqueda: String, filtro: String): List<Item> {
        return lista.filter { mision ->
            val coincideTexto = busqueda.isBlank() ||
                    mision.titulo.contains(busqueda, ignoreCase = true) ||
                    mision.asignatura.contains(busqueda, ignoreCase = true)
            val coincideFiltro = when (filtro) {
                "Pendientes" -> !mision.completada
                "Completadas" -> mision.completada
                "Oro" -> mision.dificultad.contains("Oro", ignoreCase = true)
                "Plata" -> mision.dificultad.contains("Plata", ignoreCase = true)
                "Bronce" -> mision.dificultad.contains("Bronce", ignoreCase = true)
                else -> true
            }
            coincideTexto && coincideFiltro
        }
    }

    fun guardarMision(
        idExistente: Int?,
        titulo: String,
        asignatura: String,
        dificultad: String,
        descripcion: String,
        fechaEntrega: String,
        completadaActual: Boolean = false
    ) {
        if (userIdActual.isBlank()) return
        val xpCalculada = when {
            dificultad.contains("Oro", ignoreCase = true) -> 500
            dificultad.contains("Plata", ignoreCase = true) -> 300
            else -> 150
        }

        viewModelScope.launch {
            if (idExistente == null || idExistente == 0) {
                repository.insertarMision(
                    Item(
                        userId = userIdActual,
                        titulo = titulo.trim(),
                        asignatura = asignatura.trim(),
                        dificultad = dificultad,
                        recompensaXp = xpCalculada,
                        descripcion = descripcion.trim(),
                        fechaEntrega = fechaEntrega.trim(),
                        completada = false
                    )
                )
            } else {
                val existente = obtenerMisionLocal(idExistente)
                val misionEditada = existente?.copy(
                    titulo = titulo.trim(),
                    asignatura = asignatura.trim(),
                    dificultad = dificultad,
                    recompensaXp = xpCalculada,
                    descripcion = descripcion.trim(),
                    fechaEntrega = fechaEntrega.trim()
                ) ?: Item(
                    id = idExistente,
                    userId = userIdActual,
                    titulo = titulo.trim(),
                    asignatura = asignatura.trim(),
                    dificultad = dificultad,
                    recompensaXp = xpCalculada,
                    descripcion = descripcion.trim(),
                    fechaEntrega = fechaEntrega.trim(),
                    completada = completadaActual
                )
                repository.actualizarMision(misionEditada)
            }
        }
    }

    fun guardarMisionesDesdeSyllabus(
        nombreAsignatura: String,
        propuestas: List<PropuestaMisionSyllabus>
    ) {
        if (userIdActual.isBlank() || propuestas.isEmpty()) return
        val ramoLimpio = nombreAsignatura.trim()
        viewModelScope.launch {
            propuestas.filter { it.seleccionada }.forEach { propuesta ->
                val xpCalculada = when {
                    propuesta.dificultad.contains("Oro", ignoreCase = true) -> 500
                    propuesta.dificultad.contains("Plata", ignoreCase = true) -> 300
                    else -> 150
                }
                repository.insertarMision(
                    Item(
                        userId = userIdActual,
                        titulo = propuesta.titulo.trim(),
                        asignatura = ramoLimpio,
                        dificultad = propuesta.dificultad,
                        recompensaXp = xpCalculada,
                        descripcion = propuesta.descripcion.trim().ifBlank { "Evaluación del syllabus." },
                        fechaEntrega = propuesta.fechaEntrega.trim(),
                        completada = false
                    )
                )
            }
        }
    }

    fun guardarMisionesDesdeOraculo(sugerencias: List<MisionSugeridaOraculo>) {
        if (userIdActual.isBlank() || sugerencias.isEmpty()) return
        viewModelScope.launch {
            sugerencias.filter { it.seleccionada }.forEach { sugerida ->
                val xpCalculada = when {
                    sugerida.dificultad.contains("Oro", ignoreCase = true) -> 500
                    sugerida.dificultad.contains("Plata", ignoreCase = true) -> 300
                    else -> 150
                }
                repository.insertarMision(
                    Item(
                        userId = userIdActual,
                        titulo = sugerida.titulo.trim(),
                        asignatura = sugerida.asignatura.trim().ifBlank { "Estudio General" },
                        dificultad = sugerida.dificultad,
                        recompensaXp = xpCalculada,
                        descripcion = sugerida.descripcion.trim().ifBlank { "Misión sugerida por el Oráculo." },
                        fechaEntrega = sugerida.fechaEntrega.trim(),
                        completada = false
                    )
                )
            }
        }
    }

    fun registrarRecompensaCombateOraculo(aciertos: Int) {
        if (userIdActual.isBlank() || aciertos <= 0) return
        val multiplicadorPro = if (esUsuarioPro) 1.25f else 1f
        val xpGanada = (aciertos * 35 * multiplicadorPro).toInt()
        val monedasGanadas = (aciertos * 12 * multiplicadorPro).toInt()
        viewModelScope.launch {
            progresoMutex.withLock {
                val progreso = repository.obtenerProgresoActual(userIdActual)
                repository.guardarProgreso(
                    progreso.copy(
                        xpExtra = progreso.xpExtra + xpGanada,
                        monedas = progreso.monedas + monedasGanadas
                    )
                )
            }
        }
    }

    fun registrarRecompensaEnfoqueVivo(minutos: Int, fuePartyRaid: Boolean) {
        if (userIdActual.isBlank()) return
        val xpBase = (minutos * 4).coerceIn(30, 220)
        val monedasBase = (minutos * 2).coerceIn(15, 100)
        val multiplicadorRaid = if (fuePartyRaid) 1.5f else 1f
        val multiplicadorPro = if (esUsuarioPro) 1.25f else 1f
        val xpFinal = (xpBase * multiplicadorRaid * multiplicadorPro).roundToInt()
        val monedasFinal = (monedasBase * multiplicadorRaid * multiplicadorPro).roundToInt()

        val etiquetaPro = if (esUsuarioPro) " · +25% Lore Pro" else ""
        val mensaje = if (fuePartyRaid) {
            "Party Raid completada (+50% bono$etiquetaPro): +$xpFinal XP y +$monedasFinal monedas."
        } else {
            "Sesión de Enfoque en Vivo completada$etiquetaPro: +$xpFinal XP y +$monedasFinal monedas."
        }

        viewModelScope.launch {
            progresoMutex.withLock {
                val progreso = repository.obtenerProgresoActual(userIdActual)
                repository.guardarProgreso(
                    progreso.copy(
                        xpExtra = progreso.xpExtra + xpFinal,
                        monedas = progreso.monedas + monedasFinal
                    )
                )
            }
            _uiState.update { it.copy(mensajeRecompensa = mensaje) }
        }
    }

    fun reclamarCofreDomingo() {
        if (userIdActual.isBlank()) return
        val mensaje = "Cofre del Domingo abierto: +200 XP, +100 monedas, +1 Llave y +1 Escudo de Racha."
        viewModelScope.launch {
            progresoMutex.withLock {
                val progreso = repository.obtenerProgresoActual(userIdActual)
                repository.guardarProgreso(
                    progreso.copy(
                        xpExtra = progreso.xpExtra + 200,
                        monedas = progreso.monedas + 100,
                        llaves = progreso.llaves + 1,
                        escudosRacha = progreso.escudosRacha + 1,
                        cofresAbiertos = progreso.cofresAbiertos + 1
                    )
                )
            }
            _uiState.update {
                it.copy(
                    mensajeRecompensa = mensaje,
                    resultadoCofreAnimado = mensaje
                )
            }
        }
    }

    fun reclamarBotinJefeMundial(tituloTemporada: String = "") {
        if (userIdActual.isBlank()) return
        val tituloLimpio = tituloTemporada.trim()
        val mensaje = if (tituloLimpio.isNotBlank()) {
            "Botín del Jefe Mundial: +250 XP, +150 monedas y título \"$tituloLimpio\"."
        } else {
            "Botín del Jefe Mundial: +250 XP y +150 monedas."
        }
        viewModelScope.launch {
            progresoMutex.withLock {
                val progreso = repository.obtenerProgresoActual(userIdActual)
                repository.guardarProgreso(
                    progreso.copy(
                        xpExtra = progreso.xpExtra + 250,
                        monedas = progreso.monedas + 150,
                        tituloHeroe = if (tituloLimpio.isNotBlank()) tituloLimpio else progreso.tituloHeroe
                    )
                )
            }
            _uiState.update {
                it.copy(
                    mensajeRecompensa = mensaje,
                    resultadoCofreAnimado = mensaje
                )
            }
        }
    }
    fun registrarRecompensaCooperativa(
        xp: Int,
        monedas: Int = 0,
        tituloEvento: String = ""
    ) {
        if (userIdActual.isBlank()) return
        val xpLimpio = xp.coerceAtLeast(0)
        val monedasLimpias = monedas.coerceAtLeast(0)
        val prefijo = if (tituloEvento.isNotBlank()) "$tituloEvento: " else "Recompensa cooperativa: "
        val detalleMonedas = if (monedasLimpias > 0) " y +$monedasLimpias monedas" else ""
        val mensaje = "$prefijo+$xpLimpio XP$detalleMonedas."

        viewModelScope.launch {
            progresoMutex.withLock {
                val progreso = repository.obtenerProgresoActual(userIdActual)
                repository.guardarProgreso(
                    progreso.copy(
                        xpExtra = progreso.xpExtra + xpLimpio,
                        monedas = progreso.monedas + monedasLimpias
                    )
                )
            }
            _uiState.update {
                it.copy(
                    mensajeRecompensa = mensaje,
                    resultadoCofreAnimado = if (monedasLimpias > 0) mensaje else it.resultadoCofreAnimado
                )
            }
        }
    }

    fun registrarVictoriaJefe(mision: Item, apuestaXp: Int) {
        if (userIdActual.isBlank() || mision.completada) return
        val monedasBase = when {
            mision.dificultad.contains("Oro", ignoreCase = true) -> 100
            mision.dificultad.contains("Plata", ignoreCase = true) -> 60
            else -> 30
        }
        val multiplicadorPro = if (esUsuarioPro) 1.25f else 1f
        val monedasGanadas = (monedasBase * multiplicadorPro).roundToInt()
        val xpFinal = (mision.recompensaXp * multiplicadorPro).roundToInt() + apuestaXp

        viewModelScope.launch {
            repository.actualizarMision(
                mision.copy(
                    completada = true,
                    jefeDerrotado = true,
                    xpOtorgada = xpFinal,
                    fechaCompletada = obtenerFechaHoy()
                )
            )
            progresoMutex.withLock {
                val progresoActual = repository.obtenerProgresoActual(userIdActual)
                repository.guardarProgreso(
                    progresoActual.copy(
                        monedas = progresoActual.monedas + monedasGanadas,
                        llaves = progresoActual.llaves + 1
                    )
                )
            }
            _uiState.update { it.copy(animacionLlaveActiva = true) }
        }
    }

    fun penalizarApuestaPerdida(apuestaXp: Int) {
        if (userIdActual.isBlank() || apuestaXp <= 0) return
        viewModelScope.launch {
            progresoMutex.withLock {
                val progresoActual = repository.obtenerProgresoActual(userIdActual)
                repository.guardarProgreso(
                    progresoActual.copy(xpExtra = progresoActual.xpExtra - apuestaXp)
                )
            }
        }
    }

    fun completarSinBatalla(mision: Item) {
        if (userIdActual.isBlank() || mision.completada) return
        val xpReducida = (mision.recompensaXp * 0.4f).toInt()
        val monedasBase = when {
            mision.dificultad.contains("Oro", ignoreCase = true) -> 35
            mision.dificultad.contains("Plata", ignoreCase = true) -> 20
            else -> 10
        }

        viewModelScope.launch {
            repository.actualizarMision(
                mision.copy(
                    completada = true,
                    jefeDerrotado = false,
                    xpOtorgada = xpReducida,
                    fechaCompletada = obtenerFechaHoy()
                )
            )
            progresoMutex.withLock {
                val progresoActual = repository.obtenerProgresoActual(userIdActual)
                repository.guardarProgreso(
                    progresoActual.copy(monedas = progresoActual.monedas + monedasBase)
                )
            }
        }
    }

    fun reabrirMision(mision: Item) {
        viewModelScope.launch {
            repository.actualizarMision(
                mision.copy(completada = false, jefeDerrotado = false, xpOtorgada = 0, fechaCompletada = "")
            )
        }
    }

    fun eliminarMision(mision: Item) {
        viewModelScope.launch { repository.eliminarMision(mision) }
    }

    fun abrirCofre() {
        if (userIdActual.isBlank()) return
        viewModelScope.launch {
            var mensajeResultado: String? = null
            var cofreAbierto = false

            progresoMutex.withLock {
                val progreso = repository.obtenerProgresoActual(userIdActual)
                if (progreso.llaves <= 0) {
                    mensajeResultado = "Necesitas al menos 1 llave para abrir un cofre."
                    return@withLock
                }

                val numeroCofre = progreso.cofresAbiertos + 1
                val (nuevoProgreso, mensaje) = when (numeroCofre % 3) {
                    1 -> {
                        val tituloNuevo = "Estratega Semestral"
                        progreso.copy(
                            llaves = progreso.llaves - 1,
                            cofresAbiertos = numeroCofre,
                            xpExtra = progreso.xpExtra + 120,
                            tituloHeroe = tituloNuevo
                        ) to "Obtuviste +120 XP y el título \"$tituloNuevo\"."
                    }
                    2 -> {
                        progreso.copy(
                            llaves = progreso.llaves - 1,
                            cofresAbiertos = numeroCofre,
                            monedas = progreso.monedas + 75
                        ) to "Obtuviste +75 monedas para la Tienda del Gremio."
                    }
                    else -> {
                        val tituloNuevo = "Maestro del Enfoque"
                        progreso.copy(
                            llaves = progreso.llaves - 1,
                            cofresAbiertos = numeroCofre,
                            xpExtra = progreso.xpExtra + 150,
                            escudosRacha = progreso.escudosRacha + 1,
                            tituloHeroe = tituloNuevo
                        ) to "Cofre épico: +150 XP, +1 Escudo de Racha y título \"$tituloNuevo\"."
                    }
                }

                repository.guardarProgreso(nuevoProgreso)
                mensajeResultado = mensaje
                cofreAbierto = true
            }

            mensajeResultado?.let { msg ->
                _uiState.update {
                    it.copy(
                        mensajeRecompensa = msg,
                        resultadoCofreAnimado = if (cofreAbierto) msg else it.resultadoCofreAnimado
                    )
                }
            }
        }
    }

    fun comprarOfertaTienda(oferta: OfertaTiendaGremio) {
        if (userIdActual.isBlank()) return
        viewModelScope.launch {
            var mensaje: String? = null
            progresoMutex.withLock {
                val progreso = repository.obtenerProgresoActual(userIdActual)
                if (progreso.monedas < oferta.costo) {
                    mensaje = "Monedas insuficientes. Necesitas ${oferta.costo} monedas."
                    return@withLock
                }
                val actualizado = progreso.copy(
                    monedas = progreso.monedas - oferta.costo,
                    escudosRacha = progreso.escudosRacha + oferta.escudosBonus,
                    llaves = progreso.llaves + oferta.llavesBonus,
                    xpExtra = progreso.xpExtra + oferta.xpBonus,
                    tituloHeroe = oferta.tituloDesbloqueado ?: progreso.tituloHeroe
                )
                repository.guardarProgreso(actualizado)
                mensaje = "Compraste \"${oferta.nombreEs}\" por ${oferta.costo} monedas."
            }
            mensaje?.let { msg -> _uiState.update { it.copy(mensajeRecompensa = msg) } }
        }
    }

    fun comprarEscudoRacha() {
        comprarOfertaTienda(
            OfertaTiendaGremio("escudo_racha", "Escudo de Racha", "Streak Shield", "", "", 350, escudosBonus = 1)
        )
    }

    fun comprarTituloMaestro() {
        comprarOfertaTienda(
            OfertaTiendaGremio("titulo_maestro_gremio", "Título: Maestro del Gremio", "Title: Guild Master", "", "", 600, tituloDesbloqueado = "Maestro del Gremio")
        )
    }

    fun limpiarMensajeRecompensa() {
        _uiState.update { it.copy(mensajeRecompensa = null) }
    }

    fun obtenerMisionLocal(id: Int): Item? = _uiState.value.misiones.find { it.id == id }
}