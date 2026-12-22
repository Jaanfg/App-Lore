package com.jaanfg.lore.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jaanfg.lore.model.ConfiguracionOraculo
import com.jaanfg.lore.model.ContextoOraculoUsuario
import com.jaanfg.lore.model.CronicaGrimorio
import com.jaanfg.lore.model.MisionSugeridaOraculo
import com.jaanfg.lore.model.PreguntaCombateIa
import com.jaanfg.lore.model.ProveedorOraculo
import com.jaanfg.lore.repository.OraculoIaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class OraculoUiState(
    val configuracion: ConfiguracionOraculo = ConfiguracionOraculo(),
    val esUsuarioPro: Boolean = false,
    val consultasUsadasHoy: Int = 0,
    val limiteDiarioGratis: Int = 3,

    // Enfoque guiado de 1 línea
    val enfoquePrompt: String = "",

    // Pestaña 1: Generación de misiones progresivas
    val generandoMisiones: Boolean = false,
    val misionesSugeridas: List<MisionSugeridaOraculo> = emptyList(),
    val fuenteUltimaGeneracion: String = "",
    val usoModoLocalUltimo: Boolean = false,
    val avisoFuente: String? = null,

    // Pestaña 2: Combate de Preguntas / Flashcards IA
    val generandoPreguntas: Boolean = false,
    val cronicaCombateTitulo: String = "",
    val preguntasCombate: List<PreguntaCombateIa> = emptyList(),
    val indicePreguntaActual: Int = 0,
    val opcionSeleccionada: Int? = null,
    val aciertosCombate: Int = 0,
    val combateEnCurso: Boolean = false,
    val combateTerminado: Boolean = false,
    val recompensaCombateOtorgada: Boolean = false,

    val mensajeFeedback: String? = null,
    val mensajeError: String? = null
) {
    val consultasRestantesHoy: Int
        get() = (limiteDiarioGratis - consultasUsadasHoy).coerceAtLeast(0)

    val puedeConsultarHoy: Boolean
        get() = esUsuarioPro ||
                configuracion.proveedor == ProveedorOraculo.OLLAMA_LOCAL ||
                configuracion.proveedor == ProveedorOraculo.SOLO_LOCAL ||
                consultasRestantesHoy > 0
}

class OraculoViewModel(
    private val repository: OraculoIaRepository = OraculoIaRepository()
) : ViewModel() {

    companion object {
        private const val PREFS_ORACULO = "lore_oraculo_prefs"
        private const val KEY_PROVEEDOR = "proveedor"
        private const val KEY_URL_PROXY = "url_proxy"
        private const val KEY_URL_OLLAMA = "url_ollama"
        private const val KEY_MODELO_OLLAMA = "modelo_ollama"
        private const val KEY_FECHA_CUOTA = "fecha_cuota"
        private const val KEY_USOS_HOY = "usos_hoy"
    }

    private val _uiState = MutableStateFlow(OraculoUiState())
    val uiState: StateFlow<OraculoUiState> = _uiState.asStateFlow()

    private var configuracionCargada = false

    fun actualizarEstadoPro(esPro: Boolean) {
        if (_uiState.value.esUsuarioPro == esPro) return
        _uiState.update { it.copy(esUsuarioPro = esPro) }
    }

    fun actualizarEnfoquePrompt(texto: String) {
        _uiState.update { it.copy(enfoquePrompt = texto.take(140)) }
    }

    fun cargarPreferenciasSiFalta(context: Context) {
        if (configuracionCargada) return
        configuracionCargada = true
        val prefs = context.applicationContext.getSharedPreferences(PREFS_ORACULO, Context.MODE_PRIVATE)
        val proveedorNombre = prefs.getString(KEY_PROVEEDOR, ProveedorOraculo.CLOUD_PROXY.name)
        val proveedor = runCatching { ProveedorOraculo.valueOf(proveedorNombre.orEmpty()) }
            .getOrDefault(ProveedorOraculo.CLOUD_PROXY)

        val defecto = ConfiguracionOraculo()
        val config = ConfiguracionOraculo(
            proveedor = proveedor,
            urlProxy = prefs.getString(KEY_URL_PROXY, defecto.urlProxy).orEmpty().ifBlank { defecto.urlProxy },
            urlOllama = prefs.getString(KEY_URL_OLLAMA, defecto.urlOllama).orEmpty().ifBlank { defecto.urlOllama },
            modeloOllama = prefs.getString(KEY_MODELO_OLLAMA, defecto.modeloOllama).orEmpty().ifBlank { defecto.modeloOllama }
        )

        val hoy = LocalDate.now().toString()
        val fechaGuardada = prefs.getString(KEY_FECHA_CUOTA, "").orEmpty()
        val usosHoy = if (fechaGuardada == hoy) prefs.getInt(KEY_USOS_HOY, 0) else 0

        _uiState.update {
            it.copy(
                configuracion = config,
                consultasUsadasHoy = usosHoy
            )
        }
    }

    fun guardarConfiguracion(context: Context, nuevaConfig: ConfiguracionOraculo) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_ORACULO, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_PROVEEDOR, nuevaConfig.proveedor.name)
            .putString(KEY_URL_PROXY, nuevaConfig.urlProxy.trim())
            .putString(KEY_URL_OLLAMA, nuevaConfig.urlOllama.trim())
            .putString(KEY_MODELO_OLLAMA, nuevaConfig.modeloOllama.trim())
            .apply()

        _uiState.update {
            it.copy(
                configuracion = nuevaConfig,
                mensajeFeedback = "Motor del Oráculo actualizado."
            )
        }
    }

    private fun registrarUsoCuotaSiCorresponde(context: Context, usoRemotoCloud: Boolean) {
        if (!usoRemotoCloud || _uiState.value.esUsuarioPro) return
        val hoy = LocalDate.now().toString()
        val prefs = context.applicationContext.getSharedPreferences(PREFS_ORACULO, Context.MODE_PRIVATE)
        val fechaGuardada = prefs.getString(KEY_FECHA_CUOTA, "").orEmpty()
        val usosPrevios = if (fechaGuardada == hoy) prefs.getInt(KEY_USOS_HOY, 0) else 0
        val nuevosUsos = usosPrevios + 1

        prefs.edit()
            .putString(KEY_FECHA_CUOTA, hoy)
            .putInt(KEY_USOS_HOY, nuevosUsos)
            .apply()

        _uiState.update { it.copy(consultasUsadasHoy = nuevosUsos) }
    }

    fun generarMisionesProgresivas(
        context: Context,
        contextoUsuario: ContextoOraculoUsuario,
        enfoqueExtra: String = ""
    ) {
        cargarPreferenciasSiFalta(context)
        val actual = _uiState.value
        if (actual.generandoMisiones) return
        if (!actual.puedeConsultarHoy) {
            _uiState.update {
                it.copy(
                    mensajeError = "Alcanzaste tus ${actual.limiteDiarioGratis} consultas diarias gratis. Mejora a Lore Pro para acceso ilimitado o vuelve mañana."
                )
            }
            return
        }

        val enfoqueFinal = enfoqueExtra.trim()
            .ifBlank { actual.enfoquePrompt.trim() }
            .ifBlank { contextoUsuario.enfoquePrompt.trim() }
        val contextoEnriquecido = contextoUsuario.copy(enfoquePrompt = enfoqueFinal)

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    generandoMisiones = true,
                    mensajeError = null,
                    avisoFuente = null
                )
            }

            val resultado = repository.generarMisionesProgresivas(
                contexto = contextoEnriquecido,
                config = actual.configuracion
            )

            val fueRemotoCloud = !actual.esUsuarioPro &&
                    actual.configuracion.proveedor == ProveedorOraculo.CLOUD_PROXY &&
                    !resultado.usoRespaldoLocal
            registrarUsoCuotaSiCorresponde(context, fueRemotoCloud)

            val modoLocal = resultado.usoRespaldoLocal || actual.configuracion.proveedor == ProveedorOraculo.SOLO_LOCAL
            val aviso = if (modoLocal) {
                "Modo rápido local activo"
            } else {
                "Generado con ${resultado.fuenteUsada}"
            }

            _uiState.update {
                it.copy(
                    generandoMisiones = false,
                    misionesSugeridas = resultado.datos,
                    fuenteUltimaGeneracion = resultado.fuenteUsada,
                    usoModoLocalUltimo = modoLocal,
                    avisoFuente = aviso
                )
            }
        }
    }

    fun alternarSeleccionMision(idTemporal: String) {
        _uiState.update { state ->
            state.copy(
                misionesSugeridas = state.misionesSugeridas.map { item ->
                    if (item.idTemporal == idTemporal) item.copy(seleccionada = !item.seleccionada) else item
                }
            )
        }
    }

    fun registrarMisionesAgregadas(cantidad: Int) {
        val msg = if (cantidad == 1) {
            "Se agregó 1 misión a tu lista de Misiones."
        } else {
            "Se agregaron $cantidad misiones a tu lista de Misiones."
        }
        _uiState.update {
            it.copy(
                misionesSugeridas = emptyList(),
                mensajeFeedback = msg
            )
        }
    }

    fun iniciarCombatePreguntas(
        context: Context,
        cronica: CronicaGrimorio
    ) {
        cargarPreferenciasSiFalta(context)
        val actual = _uiState.value
        if (actual.generandoPreguntas) return
        if (!actual.puedeConsultarHoy) {
            _uiState.update {
                it.copy(
                    mensajeError = "Alcanzaste tus ${actual.limiteDiarioGratis} consultas diarias gratis. Mejora a Lore Pro para practicar sin límites."
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    generandoPreguntas = true,
                    mensajeError = null,
                    avisoFuente = null,
                    combateEnCurso = false,
                    combateTerminado = false,
                    recompensaCombateOtorgada = false
                )
            }

            val resultado = repository.generarPreguntasCombate(
                context = context,
                cronica = cronica,
                config = actual.configuracion
            )

            val fueRemotoCloud = !actual.esUsuarioPro &&
                    actual.configuracion.proveedor == ProveedorOraculo.CLOUD_PROXY &&
                    !resultado.usoRespaldoLocal
            registrarUsoCuotaSiCorresponde(context, fueRemotoCloud)

            val modoLocal = resultado.usoRespaldoLocal || actual.configuracion.proveedor == ProveedorOraculo.SOLO_LOCAL
            val aviso = if (modoLocal) {
                "Modo rápido local activo"
            } else {
                "Generado con ${resultado.fuenteUsada}"
            }

            _uiState.update {
                it.copy(
                    generandoPreguntas = false,
                    cronicaCombateTitulo = cronica.titulo.ifBlank { cronica.documentoNombre },
                    preguntasCombate = resultado.datos,
                    indicePreguntaActual = 0,
                    opcionSeleccionada = null,
                    aciertosCombate = 0,
                    combateEnCurso = resultado.datos.isNotEmpty(),
                    combateTerminado = false,
                    recompensaCombateOtorgada = false,
                    fuenteUltimaGeneracion = resultado.fuenteUsada,
                    usoModoLocalUltimo = modoLocal,
                    avisoFuente = aviso
                )
            }
        }
    }

    fun responderPregunta(indiceOpcion: Int) {
        val state = _uiState.value
        if (!state.combateEnCurso || state.opcionSeleccionada != null) return
        val pregunta = state.preguntasCombate.getOrNull(state.indicePreguntaActual) ?: return
        val acerto = indiceOpcion == pregunta.indiceCorrecto

        _uiState.update {
            it.copy(
                opcionSeleccionada = indiceOpcion,
                aciertosCombate = if (acerto) it.aciertosCombate + 1 else it.aciertosCombate
            )
        }
    }

    fun avanzarPregunta(onCombateFinalizado: (aciertos: Int, total: Int, titulo: String) -> Unit) {
        val state = _uiState.value
        if (!state.combateEnCurso || state.opcionSeleccionada == null) return
        val siguiente = state.indicePreguntaActual + 1
        if (siguiente < state.preguntasCombate.size) {
            _uiState.update {
                it.copy(
                    indicePreguntaActual = siguiente,
                    opcionSeleccionada = null
                )
            }
        } else {
            val yaOtorgada = state.recompensaCombateOtorgada
            _uiState.update {
                it.copy(
                    combateEnCurso = false,
                    combateTerminado = true,
                    recompensaCombateOtorgada = true
                )
            }
            if (!yaOtorgada) {
                onCombateFinalizado(
                    state.aciertosCombate,
                    state.preguntasCombate.size,
                    state.cronicaCombateTitulo
                )
            }
        }
    }

    fun reiniciarCombate() {
        _uiState.update {
            it.copy(
                preguntasCombate = emptyList(),
                indicePreguntaActual = 0,
                opcionSeleccionada = null,
                aciertosCombate = 0,
                combateEnCurso = false,
                combateTerminado = false,
                recompensaCombateOtorgada = false
            )
        }
    }

    fun limpiarMensajes() {
        _uiState.update { it.copy(mensajeFeedback = null, mensajeError = null) }
    }
}