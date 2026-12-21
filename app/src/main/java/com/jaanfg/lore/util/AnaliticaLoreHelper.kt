package com.jaanfg.lore.util

import com.jaanfg.lore.data.Item
import com.jaanfg.lore.model.CronicaGrimorio
import kotlin.math.roundToInt

data class MetricaAsignaturaAnalitica(
    val nombre: String,
    val completadas: Int,
    val totales: Int,
    val jefesDerrotados: Int,
    val xpAcumulada: Int,
    val porcentajeCumplimiento: Int
) {
    val progreso: Float
        get() = if (totales > 0) (completadas.toFloat() / totales.toFloat()).coerceIn(0f, 1f) else 0f
}

data class MetricaSantuarioAnalitica(
    val nombre: String,
    val totalCronicas: Int,
    val documentosAdjuntos: Int,
    val tieneGps: Boolean
)

data class ResumenAnaliticaLore(
    val totalMisiones: Int = 0,
    val misionesCompletadas: Int = 0,
    val tasaCumplimientoPct: Int = 0,
    val jefesDerrotados: Int = 0,
    val xpPromedioPorMision: Int = 0,
    val totalCronicas: Int = 0,
    val porAsignatura: List<MetricaAsignaturaAnalitica> = emptyList(),
    val porSantuario: List<MetricaSantuarioAnalitica> = emptyList()
) {
    val asignaturaLider: String
        get() = porAsignatura.firstOrNull()?.nombre.orEmpty()

    val santuarioFavorito: String
        get() = porSantuario.firstOrNull()?.nombre.orEmpty()
}

object AnaliticaLoreHelper {

    fun calcular(
        misiones: List<Item>,
        cronicas: List<CronicaGrimorio>
    ): ResumenAnaliticaLore {
        val total = misiones.size
        val completadasLista = misiones.filter { it.completada }
        val completadas = completadasLista.size
        val tasa = if (total > 0) ((completadas * 100f) / total).roundToInt().coerceIn(0, 100) else 0
        val jefes = misiones.count { it.jefeDerrotado }

        val xpTotalMisiones = completadasLista.sumOf {
            if (it.xpOtorgada > 0) it.xpOtorgada else it.recompensaXp
        }
        val xpPromedio = if (completadas > 0) (xpTotalMisiones.toFloat() / completadas).roundToInt() else 0

        val porAsignatura = misiones
            .filter { it.asignatura.isNotBlank() }
            .groupBy { it.asignatura.trim().lowercase() }
            .values
            .map { grupo ->
                val nombreVisible = grupo.first().asignatura.trim()
                val compGrupo = grupo.count { it.completada }
                val totGrupo = grupo.size
                val jefesGrupo = grupo.count { it.jefeDerrotado }
                val xpGrupo = grupo
                    .filter { it.completada }
                    .sumOf { if (it.xpOtorgada > 0) it.xpOtorgada else it.recompensaXp }
                val pctGrupo = if (totGrupo > 0) ((compGrupo * 100f) / totGrupo).roundToInt().coerceIn(0, 100) else 0

                MetricaAsignaturaAnalitica(
                    nombre = nombreVisible,
                    completadas = compGrupo,
                    totales = totGrupo,
                    jefesDerrotados = jefesGrupo,
                    xpAcumulada = xpGrupo,
                    porcentajeCumplimiento = pctGrupo
                )
            }
            .sortedWith(
                compareByDescending<MetricaAsignaturaAnalitica> { it.xpAcumulada }
                    .thenByDescending { it.completadas }
                    .thenBy { it.nombre.lowercase() }
            )

        val porSantuario = cronicas
            .filter { it.nombreSantuario.isNotBlank() }
            .groupBy { it.nombreSantuario.trim().lowercase() }
            .values
            .map { grupo ->
                val nombreLugar = grupo.first().nombreSantuario.trim()
                val docs = grupo.count { it.tieneDocumentoAdjunto }
                val conGps = grupo.any { it.latitud != null && it.longitud != null }
                MetricaSantuarioAnalitica(
                    nombre = nombreLugar,
                    totalCronicas = grupo.size,
                    documentosAdjuntos = docs,
                    tieneGps = conGps
                )
            }
            .sortedWith(
                compareByDescending<MetricaSantuarioAnalitica> { it.totalCronicas }
                    .thenByDescending { it.documentosAdjuntos }
                    .thenBy { it.nombre.lowercase() }
            )

        return ResumenAnaliticaLore(
            totalMisiones = total,
            misionesCompletadas = completadas,
            tasaCumplimientoPct = tasa,
            jefesDerrotados = jefes,
            xpPromedioPorMision = xpPromedio,
            totalCronicas = cronicas.size,
            porAsignatura = porAsignatura,
            porSantuario = porSantuario
        )
    }
}