package com.javierrfg.lore.viewmodel

import com.javierrfg.lore.data.Item

enum class RangoTrofeo(val etiqueta: String) {
    BRONCE("Bronce"),
    PLATA("Plata"),
    ORO("Oro")
}

enum class CategoriaLogro(val etiqueta: String) {
    ACADEMICO("Académico"),
    TABLERO("Tablero")
}

data class LogroTrofeo(
    val id: Int,
    val titulo: String,
    val requisito: String,
    val premioDescripcion: String,
    val rango: RangoTrofeo,
    val progresoActual: Int,
    val meta: Int,
    val categoria: CategoriaLogro = CategoriaLogro.ACADEMICO
) {
    val obtenido: Boolean
        get() = progresoActual >= meta

    val porcentaje: Float
        get() = (progresoActual.toFloat() / meta.toFloat()).coerceIn(0f, 1f)
}

data class AppUiState(
    val misiones: List<Item> = emptyList(),
    val misionesFiltradas: List<Item> = emptyList(),
    val textoBusqueda: String = "",
    val filtroSeleccionado: String = "Todas",
    val xpTotal: Int = 0,
    val nivelActual: Int = 1,
    val xpEnNivelActual: Int = 0,
    val xpParaSiguienteNivel: Int = 500,
    val progresoNivel: Float = 0f,
    val totalCompletadas: Int = 0,
    val totalPendientes: Int = 0,
    val rachaDias: Int = 0,
    val rachaAseguradaHoy: Boolean = false,
    val monedas: Int = 0,
    val llaves: Int = 0,
    val cofresAbiertos: Int = 0,
    val escudosRacha: Int = 0,
    val tituloHeroe: String = "Aprendiz del Código",
    val mensajeRecompensa: String? = null,
    val logros: List<LogroTrofeo> = emptyList(),
    val notificacionLogro: LogroTrofeo? = null,
    val notificacionNivel: Int? = null,
    val animacionLlaveActiva: Boolean = false,
    val resultadoCofreAnimado: String? = null,
    val progresoCargado: Boolean = false,
    val tutorialVisto: Boolean = false,
    val tutorialCompletado: Boolean = false,
    val tutorialAbiertoManualmente: Boolean = false
)