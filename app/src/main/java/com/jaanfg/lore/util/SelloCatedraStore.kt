package com.jaanfg.lore.util

import android.content.Context
import com.jaanfg.lore.model.EstadoSelloCatedra
import com.jaanfg.lore.model.MapaCampusHelper
import com.jaanfg.lore.model.ResultadoAccionCatedra
import com.jaanfg.lore.model.SedeClasesConfig
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

object SelloCatedraStore {

    private const val PREFS_NAME = "lore_sello_catedra_prefs"

    fun cargarEstado(
        context: Context,
        uid: String,
        latUsuario: Double? = null,
        lonUsuario: Double? = null
    ): EstadoSelloCatedra {
        if (uid.isBlank()) return EstadoSelloCatedra()

        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val sede = leerSede(prefs, uid)

        val ahora = TemporadaSemanalHelper.ahoraChile()
        val hoy = ahora.toLocalDate()
        val hoyIso = hoy.toString()
        val claveSemana = TemporadaSemanalHelper.claveSemanaActual(ahora)
        val mesActual = YearMonth.from(hoy).toString()

        val lunes = hoy.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val domingo = lunes.plusDays(6)

        val todasSelladas = prefs.getStringSet("selladas_$uid", emptySet())?.toSet().orEmpty()
        val todasJustificadas = prefs.getStringSet("justificadas_$uid", emptySet())?.toSet().orEmpty()

        val selladasSemana = todasSelladas.filter { esFechaEnRango(it, lunes, domingo) }.sorted()
        val justificadasSemana = todasJustificadas.filter { esFechaEnRango(it, lunes, domingo) }.sorted()

        val fechasCombinadas = (todasSelladas + todasJustificadas).toSet()
        val selloHoy = hoyIso in fechasCombinadas
        val racha = calcularRachaConsecutiva(fechasCombinadas, hoy)

        val bono3Semana = prefs.getString("bono3_semana_$uid", "").orEmpty() == claveSemana
        val botinSemana = prefs.getString("botin_semana_$uid", "").orEmpty() == claveSemana
        val justificativoMes = prefs.getString("justificativo_mes_$uid", "").orEmpty() == mesActual

        val totalMes = todasSelladas.count { it.startsWith(mesActual) }

        val distancia = if (sede != null && latUsuario != null && lonUsuario != null) {
            MapaCampusHelper.calcularDistanciaMetros(latUsuario, lonUsuario, sede.latitud, sede.longitud)
        } else {
            null
        }

        return EstadoSelloCatedra(
            sede = sede,
            claveSemana = claveSemana,
            fechasSelladasSemana = selladasSemana,
            fechasJustificadasSemana = justificadasSemana,
            selloHoyRealizado = selloHoy,
            rachaDiasSeguidos = racha,
            bonoTresDiasReclamadoSemana = bono3Semana,
            botinSemanalReclamado = botinSemana,
            justificativoProUsadoEsteMes = justificativoMes,
            distanciaASedeMetros = distancia,
            totalSellosHistoricos = todasSelladas.size,
            totalSellosMesActual = totalMes
        )
    }

    fun guardarSede(
        context: Context,
        uid: String,
        nombre: String,
        latitud: Double,
        longitud: Double,
        metaDiasSemana: Int
    ) {
        if (uid.isBlank()) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString("sede_nombre_$uid", nombre.trim().ifBlank { "Mi Sede de Clases" })
            .putString("sede_lat_$uid", latitud.toString())
            .putString("sede_lon_$uid", longitud.toString())
            .putInt("sede_meta_$uid", metaDiasSemana.coerceIn(3, 5))
            .apply()
    }

    fun actualizarMetaSemanal(context: Context, uid: String, nuevaMeta: Int) {
        if (uid.isBlank()) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt("sede_meta_$uid", nuevaMeta.coerceIn(3, 5)).apply()
    }

    fun registrarSelloDiario(
        context: Context,
        uid: String,
        latUsuario: Double?,
        lonUsuario: Double?,
        permitirModoDebug: Boolean = false
    ): ResultadoAccionCatedra {
        if (uid.isBlank()) {
            return ResultadoAccionCatedra(
                exitoso = false,
                mensajeEs = "Inicia sesión para sellar tu asistencia.",
                mensajeEn = "Sign in to stamp your attendance."
            )
        }

        val estadoActual = cargarEstado(context, uid, latUsuario, lonUsuario)
        val sede = estadoActual.sede ?: return ResultadoAccionCatedra(
            exitoso = false,
            mensajeEs = "Primero define tu Sede de Clases en el mapa.",
            mensajeEn = "Set your Campus / Class HQ on the map first."
        )

        if (estadoActual.selloHoyRealizado) {
            return ResultadoAccionCatedra(
                exitoso = false,
                mensajeEs = "Ya sellaste tu asistencia de hoy. ¡Vuelve mañana!",
                mensajeEn = "You already stamped today's attendance. See you tomorrow!"
            )
        }

        if (!estadoActual.estaEnSede && !permitirModoDebug) {
            val dist = estadoActual.distanciaASedeMetros
            val detalle = if (dist != null) {
                "Estás a ${MapaCampusHelper.formatearDistanciaCorta(dist, false)} de ${sede.nombre} (radio ${sede.radioMetros} m)."
            } else {
                "Activa tu ubicación para confirmar que estás en ${sede.nombre}."
            }
            return ResultadoAccionCatedra(
                exitoso = false,
                mensajeEs = detalle,
                mensajeEn = "Move within ${sede.radioMetros} m of ${sede.nombre} to stamp attendance."
            )
        }

        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val ahora = TemporadaSemanalHelper.ahoraChile()
        val hoy = ahora.toLocalDate()
        val hoyIso = hoy.toString()
        val claveSemana = TemporadaSemanalHelper.claveSemanaActual(ahora)

        val selladas = prefs.getStringSet("selladas_$uid", emptySet())?.toMutableSet() ?: mutableSetOf()
        val justificadas = prefs.getStringSet("justificadas_$uid", emptySet())?.toSet().orEmpty()
        selladas.add(hoyIso)

        val rachaNueva = calcularRachaConsecutiva(selladas + justificadas, hoy)
        val activaFuego3 = rachaNueva >= 3 && !estadoActual.bonoTresDiasReclamadoSemana

        val editor = prefs.edit().putStringSet("selladas_$uid", selladas)
        if (activaFuego3) {
            editor.putString("bono3_semana_$uid", claveSemana)
        }
        editor.apply()

        val monedasTotales = 25 + if (activaFuego3) 50 else 0
        val msgEs = if (activaFuego3) {
            "¡Sello de Cátedra + Fuego 3 días! +1 Dado, +40 XP y +75 monedas."
        } else {
            "¡Sello de Cátedra registrado! +1 Dado, +40 XP y +25 monedas."
        }
        val msgEn = if (activaFuego3) {
            "Attendance Stamp + 3-Day Fire! +1 Die, +40 XP, and +75 coins."
        } else {
            "Attendance stamped! +1 Die, +40 XP, and +25 coins."
        }

        return ResultadoAccionCatedra(
            exitoso = true,
            xpGanada = 40,
            monedasGanadas = monedasTotales,
            dadosGanados = 1,
            activoFuegoTresDias = activaFuego3,
            mensajeEs = msgEs,
            mensajeEn = msgEn
        )
    }

    fun reclamarBotinSemanal(context: Context, uid: String): ResultadoAccionCatedra {
        if (uid.isBlank()) return ResultadoAccionCatedra(exitoso = false)
        val estado = cargarEstado(context, uid)
        if (!estado.puedeReclamarBotinSemanal) {
            return ResultadoAccionCatedra(
                exitoso = false,
                mensajeEs = "Aún te faltan días para completar tu meta semanal (${estado.diasCumplidosSemana}/${estado.metaSemanal}).",
                mensajeEn = "Complete your weekly goal first (${estado.diasCumplidosSemana}/${estado.metaSemanal})."
            )
        }

        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString("botin_semana_$uid", estado.claveSemana).apply()

        return ResultadoAccionCatedra(
            exitoso = true,
            xpGanada = 150,
            dadosGanados = 2,
            llavesGanadas = 1,
            mensajeEs = "¡Semana Invicta en Campus! Recibiste +1 Llave, +2 Dados y +150 XP.",
            mensajeEn = "Undefeated Campus Week! Earned +1 Key, +2 Dice, and +150 XP."
        )
    }

    fun aplicarJustificativoPro(context: Context, uid: String): ResultadoAccionCatedra {
        if (uid.isBlank()) return ResultadoAccionCatedra(exitoso = false)
        val estado = cargarEstado(context, uid)
        if (!estado.puedeUsarJustificativoPro) {
            return ResultadoAccionCatedra(
                exitoso = false,
                mensajeEs = if (estado.justificativoProUsadoEsteMes) {
                    "Ya usaste tu Justificativo de Cátedra Pro de este mes."
                } else {
                    "Tu asistencia de hoy ya está protegida o tu meta semanal está completa."
                },
                mensajeEn = if (estado.justificativoProUsadoEsteMes) {
                    "You already used this month's Pro Attendance Pass."
                } else {
                    "Today is already stamped or your weekly goal is complete."
                }
            )
        }

        val ahora = TemporadaSemanalHelper.ahoraChile()
        val hoy = ahora.toLocalDate()
        val hoyIso = hoy.toString()
        val mesActual = YearMonth.from(hoy).toString()

        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val justificadas = prefs.getStringSet("justificadas_$uid", emptySet())?.toMutableSet() ?: mutableSetOf()
        justificadas.add(hoyIso)

        prefs.edit()
            .putStringSet("justificadas_$uid", justificadas)
            .putString("justificativo_mes_$uid", mesActual)
            .apply()

        return ResultadoAccionCatedra(
            exitoso = true,
            mensajeEs = "Justificativo Pro aplicado: tu semana invicta de asistencia quedó protegida hoy.",
            mensajeEn = "Pro Attendance Pass applied: your weekly streak is protected today."
        )
    }

    private fun leerSede(prefs: android.content.SharedPreferences, uid: String): SedeClasesConfig? {
        val lat = prefs.getString("sede_lat_$uid", null)?.toDoubleOrNull() ?: return null
        val lon = prefs.getString("sede_lon_$uid", null)?.toDoubleOrNull() ?: return null
        val nombre = prefs.getString("sede_nombre_$uid", "Mi Sede de Clases").orEmpty()
        val meta = prefs.getInt("sede_meta_$uid", 4).coerceIn(3, 5)
        return SedeClasesConfig(
            nombre = nombre,
            latitud = lat,
            longitud = lon,
            metaDiasSemana = meta,
            radioMetros = 350
        )
    }

    private fun esFechaEnRango(iso: String, inicio: LocalDate, fin: LocalDate): Boolean {
        val fecha = runCatching { LocalDate.parse(iso) }.getOrNull() ?: return false
        return !fecha.isBefore(inicio) && !fecha.isAfter(fin)
    }

    private fun calcularRachaConsecutiva(fechasIso: Set<String>, hoy: LocalDate): Int {
        if (fechasIso.isEmpty()) return 0
        var cursor = if (hoy.toString() in fechasIso) hoy else hoy.minusDays(1)
        var racha = 0
        while (cursor.toString() in fechasIso) {
            racha++
            cursor = cursor.minusDays(1)
        }
        return racha
    }
}