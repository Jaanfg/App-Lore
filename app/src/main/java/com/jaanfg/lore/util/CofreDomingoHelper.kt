package com.jaanfg.lore.util

import android.content.Context
import com.jaanfg.lore.data.Item
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.util.Locale

data class EstadoCofreDomingo(
    val diasActivosSemana: List<Boolean> = List(7) { false }, // Lunes(0) .. Domingo(6)
    val indiceDiaHoy: Int = 0,                                // 0..6
    val diasCumplidos: Int = 0,
    val metaDias: Int = 5,
    val yaReclamadoEstaSemana: Boolean = false,
    val claveSemana: String = ""
) {
    val progreso: Float
        get() = (diasCumplidos.toFloat() / metaDias.toFloat()).coerceIn(0f, 1f)

    val desbloqueado: Boolean
        get() = diasCumplidos >= metaDias

    val puedeReclamar: Boolean
        get() = desbloqueado && !yaReclamadoEstaSemana

    val diasFaltantes: Int
        get() = (metaDias - diasCumplidos).coerceAtLeast(0)
}

object CofreDomingoHelper {

    private const val PREFS_FOMO = "lore_fomo_semanal_prefs"
    private const val META_DIAS_SEMANA = 5
    private val ZONA_CHILE: ZoneId = ZoneId.of("America/Santiago")

    fun calcularEstadoSemana(
        context: Context,
        uid: String,
        misiones: List<Item>
    ): EstadoCofreDomingo {
        val hoy = LocalDate.now(ZONA_CHILE)
        val lunes = hoy.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val indiceHoy = (hoy.dayOfWeek.value - 1).coerceIn(0, 6)

        val fechasCompletadas = misiones
            .asSequence()
            .filter { it.completada && it.fechaCompletada.isNotBlank() }
            .mapNotNull { parsearFechaLore(it.fechaCompletada) }
            .toSet()

        val diasActivos = (0 until 7).map { offset ->
            val diaSemana = lunes.plusDays(offset.toLong())
            fechasCompletadas.contains(diaSemana)
        }

        val claveSemana = obtenerClaveSemana(hoy)
        val yaReclamado = if (uid.isBlank()) {
            false
        } else {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_FOMO, Context.MODE_PRIVATE)
            prefs.getBoolean(clavePref(uid, claveSemana), false)
        }

        return EstadoCofreDomingo(
            diasActivosSemana = diasActivos,
            indiceDiaHoy = indiceHoy,
            diasCumplidos = diasActivos.count { it },
            metaDias = META_DIAS_SEMANA,
            yaReclamadoEstaSemana = yaReclamado,
            claveSemana = claveSemana
        )
    }

    fun marcarReclamadoEstaSemana(context: Context, uid: String): Boolean {
        if (uid.isBlank()) return false
        val claveSemana = obtenerClaveSemana(LocalDate.now(ZONA_CHILE))
        val prefs = context.applicationContext.getSharedPreferences(PREFS_FOMO, Context.MODE_PRIVATE)
        val key = clavePref(uid, claveSemana)
        if (prefs.getBoolean(key, false)) return false
        prefs.edit().putBoolean(key, true).apply()
        return true
    }

    fun horasHastaMedianoche(): Int {
        val ahora = ZonedDateTime.now(ZONA_CHILE)
        val medianoche = ahora.toLocalDate().plusDays(1).atStartOfDay(ZONA_CHILE)
        val minutos = java.time.Duration.between(ahora, medianoche).toMinutes().coerceAtLeast(1)
        return ((minutos + 59) / 60).toInt().coerceIn(1, 24)
    }

    private fun obtenerClaveSemana(fecha: LocalDate): String {
        val wf = WeekFields.ISO
        val semana = fecha.get(wf.weekOfWeekBasedYear())
        val anioSemana = fecha.get(wf.weekBasedYear())
        return String.format(Locale.US, "%04d-W%02d", anioSemana, semana)
    }

    private fun clavePref(uid: String, claveSemana: String): String =
        "cofre_domingo_${uid}_$claveSemana"

    private fun parsearFechaLore(fechaTexto: String): LocalDate? {
        val partes = fechaTexto.trim().split("-")
        if (partes.size != 3) return null
        val dia = partes[0].toIntOrNull() ?: return null
        val mes = partes[1].toIntOrNull() ?: return null
        val anio = partes[2].toIntOrNull() ?: return null
        return runCatching { LocalDate.of(anio, mes, dia) }.getOrNull()
    }
}