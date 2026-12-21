package com.jaanfg.lore.util

import com.jaanfg.lore.data.Item
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.util.Locale

data class EstadoVentanaJefeMundial(
    val activo: Boolean = false,
    val claveSemana: String = "",
    val tituloTemporadaEs: String = "",
    val tituloTemporadaEn: String = "",
    val horasRestantes: Int = 0,
    val mensajeEstadoEs: String = "",
    val mensajeEstadoEn: String = ""
)

data class EstadoUrgenciaRacha(
    val enUrgencia: Boolean = false,
    val minutosParaMedianoche: Int = 0,
    val horasParaMedianoche: Int = 0
)

object TemporadaSemanalHelper {

    val ZONA_CHILE: ZoneId = ZoneId.of("America/Santiago")

    private val FORMATO_DMY = DateTimeFormatter.ofPattern("d-M-yyyy", Locale.US)
    private val FORMATO_DMY_BARRA = DateTimeFormatter.ofPattern("d/M/yyyy", Locale.US)
    private val FORMATO_ISO = DateTimeFormatter.ISO_LOCAL_DATE

    private val TITULOS_TEMPORADA_ES = listOf(
        "Vanguardia del Alba",
        "Centinela de la Torre",
        "Azote de la Ciudadela",
        "Heraldo del Pergamino",
        "Guardián del Equinoccio",
        "Cazador de Colosos",
        "Campeón del Bastión",
        "Soberano del Saber"
    )

    private val TITULOS_TEMPORADA_EN = listOf(
        "Dawn Vanguard",
        "Tower Sentinel",
        "Citadel Bane",
        "Scroll Herald",
        "Equinox Warden",
        "Colossus Slayer",
        "Bastion Champion",
        "Lore Sovereign"
    )

    fun ahoraChile(): ZonedDateTime = ZonedDateTime.now(ZONA_CHILE)

    /**
     * Devuelve la clave ISO semanal (lunes a domingo), por ejemplo "2026-W52".
     */
    fun claveSemanaActual(ahora: ZonedDateTime = ahoraChile()): String {
        val fecha = ahora.toLocalDate()
        val weekFields = WeekFields.ISO
        val semana = fecha.get(weekFields.weekOfWeekBasedYear())
        val anioSemana = fecha.get(weekFields.weekBasedYear())
        return String.format(Locale.US, "%04d-W%02d", anioSemana, semana)
    }

    /**
     * Calcula la XP ganada estrictamente entre lunes y domingo de la semana actual.
     */
    fun calcularXpSemanal(
        misiones: List<Item>,
        ahora: ZonedDateTime = ahoraChile()
    ): Int {
        val hoy = ahora.toLocalDate()
        val lunes = hoy.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val domingo = lunes.plusDays(6)

        return misiones
            .filter { it.completada && it.fechaCompletada.isNotBlank() }
            .sumOf { mision ->
                val fecha = parsearFechaMision(mision.fechaCompletada)
                if (fecha != null && !fecha.isBefore(lunes) && !fecha.isAfter(domingo)) {
                    if (mision.xpOtorgada > 0) mision.xpOtorgada else mision.recompensaXp
                } else {
                    0
                }
            }
            .coerceAtLeast(0)
    }

    /**
     * Evalúa si el Jefe Mundial está activo (viernes 00:00 a domingo 23:59)
     * y genera el título irrepetible de la semana.
     */
    fun evaluarVentanaJefeMundial(ahora: ZonedDateTime = ahoraChile()): EstadoVentanaJefeMundial {
        val fecha = ahora.toLocalDate()
        val dia = fecha.dayOfWeek
        val weekFields = WeekFields.ISO
        val numeroSemana = fecha.get(weekFields.weekOfWeekBasedYear())
        val clave = claveSemanaActual(ahora)

        val idxTitulo = (numeroSemana - 1).mod(TITULOS_TEMPORADA_ES.size)
        val tituloEs = "${TITULOS_TEMPORADA_ES[idxTitulo]} · S$numeroSemana"
        val tituloEn = "${TITULOS_TEMPORADA_EN[idxTitulo]} · W$numeroSemana"

        val esFinDeSemana = dia == DayOfWeek.FRIDAY || dia == DayOfWeek.SATURDAY || dia == DayOfWeek.SUNDAY

        return if (esFinDeSemana) {
            val cierre = fecha
                .with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
                .plusDays(1)
                .atStartOfDay(ZONA_CHILE)
            val horasRestantes = Duration.between(ahora, cierre).toHours().toInt().coerceAtLeast(1)

            EstadoVentanaJefeMundial(
                activo = true,
                claveSemana = clave,
                tituloTemporadaEs = tituloEs,
                tituloTemporadaEn = tituloEn,
                horasRestantes = horasRestantes,
                mensajeEstadoEs = "Asedio activo (viernes a domingo) · Cierra en ${horasRestantes}h",
                mensajeEstadoEn = "Siege active (Fri–Sun) · Closes in ${horasRestantes}h"
            )
        } else {
            val apertura = fecha
                .with(TemporalAdjusters.next(DayOfWeek.FRIDAY))
                .atStartOfDay(ZONA_CHILE)
            val horasParaAbrir = Duration.between(ahora, apertura).toHours().toInt().coerceAtLeast(1)

            EstadoVentanaJefeMundial(
                activo = false,
                claveSemana = clave,
                tituloTemporadaEs = tituloEs,
                tituloTemporadaEn = tituloEn,
                horasRestantes = horasParaAbrir,
                mensajeEstadoEs = "El Jefe Mundial despierta el viernes (en ${horasParaAbrir}h)",
                mensajeEstadoEn = "World Boss awakens on Friday (in ${horasParaAbrir}h)"
            )
        }
    }

    /**
     * Marca urgencia cuando faltan menos de 3 horas para medianoche y el usuario
     * tiene una racha activa aún sin asegurar hoy.
     */
    fun evaluarUrgenciaRacha(
        rachaDias: Int,
        rachaAseguradaHoy: Boolean,
        ahora: ZonedDateTime = ahoraChile()
    ): EstadoUrgenciaRacha {
        val medianoche = ahora.toLocalDate().plusDays(1).atStartOfDay(ZONA_CHILE)
        val minutosRestantes = Duration.between(ahora, medianoche).toMinutes().toInt().coerceIn(0, 1440)
        val horasRestantes = ((minutosRestantes + 59) / 60).coerceIn(0, 24)
        val enUrgencia = !rachaAseguradaHoy && rachaDias > 0 && minutosRestantes in 1..180

        return EstadoUrgenciaRacha(
            enUrgencia = enUrgencia,
            minutosParaMedianoche = minutosRestantes,
            horasParaMedianoche = horasRestantes
        )
    }

    fun parsearFechaMision(texto: String): LocalDate? {
        val limpio = texto.trim()
        if (limpio.isBlank()) return null
        return runCatching { LocalDate.parse(limpio, FORMATO_DMY) }.getOrNull()
            ?: runCatching { LocalDate.parse(limpio, FORMATO_DMY_BARRA) }.getOrNull()
            ?: runCatching { LocalDate.parse(limpio, FORMATO_ISO) }.getOrNull()
    }
}