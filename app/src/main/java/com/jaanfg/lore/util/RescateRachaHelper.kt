package com.jaanfg.lore.util

import com.jaanfg.lore.data.Item
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class EstadoRescateRacha(
    val elegible: Boolean = false,
    val rachaPerdidaDias: Int = 0,
    val horasRestantesVentana: Int = 0,
    val fechaAyerFaltante: String = ""
)

object RescateRachaHelper {

    private val localeChile: Locale = Locale.Builder().setLanguage("es").setRegion("CL").build()
    private val zonaChile: TimeZone = TimeZone.getTimeZone("America/Santiago")

    const val MINIMO_DIAS_RESCATE = 5

    private fun formatoFecha(): SimpleDateFormat =
        SimpleDateFormat("dd-M-yyyy", localeChile).apply { timeZone = zonaChile }

    /**
     * Evalúa si el usuario rompió ayer una racha de al menos [minimoDias] días.
     * Si ayer faltó pero anteayer tenía una racha >= [minimoDias], queda elegible hoy (ventana de 24 h).
     */
    fun evaluarVentanaRescate(
        misiones: List<Item>,
        yaRescatadaHoy: Boolean,
        minimoDias: Int = MINIMO_DIAS_RESCATE
    ): EstadoRescateRacha {
        if (yaRescatadaHoy) return EstadoRescateRacha()

        val fechasUnicas = misiones
            .filter { it.completada && it.fechaCompletada.isNotBlank() }
            .map { it.fechaCompletada.trim() }
            .toSet()

        if (fechasUnicas.isEmpty()) return EstadoRescateRacha()

        val formato = formatoFecha()
        val calHoy = Calendar.getInstance(zonaChile, localeChile)
        val hoyTexto = formato.format(calHoy.time)

        val calAyer = (calHoy.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
        val ayerTexto = formato.format(calAyer.time)

        // Si ya estudió hoy o ayer, la racha NO está rota
        if (fechasUnicas.contains(hoyTexto) || fechasUnicas.contains(ayerTexto)) {
            return EstadoRescateRacha()
        }

        // Cuenta cuántos días consecutivos llevaba hasta anteayer
        val calCursor = (calHoy.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -2) }
        var diasPrevios = 0
        while (fechasUnicas.contains(formato.format(calCursor.time))) {
            diasPrevios++
            calCursor.add(Calendar.DAY_OF_YEAR, -1)
        }

        if (diasPrevios < minimoDias) {
            return EstadoRescateRacha()
        }

        val horasRestantes = (24 - calHoy.get(Calendar.HOUR_OF_DAY)).coerceIn(1, 24)
        return EstadoRescateRacha(
            elegible = true,
            rachaPerdidaDias = diasPrevios,
            horasRestantesVentana = horasRestantes,
            fechaAyerFaltante = ayerTexto
        )
    }
}