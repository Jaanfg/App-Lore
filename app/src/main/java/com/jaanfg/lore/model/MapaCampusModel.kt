package com.jaanfg.lore.model

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

enum class FiltroMapaReino(val etiquetaEs: String, val etiquetaEn: String) {
    TODOS("Todo", "All"),
    SANTUARIOS("Santuarios", "Sanctuaries"),
    RADAR("Radar Vivo", "Live Radar")
}

data class SedeClasesConfig(
    val nombre: String = "",
    val latitud: Double = 0.0,
    val longitud: Double = 0.0,
    val metaDiasSemana: Int = 4, // 3, 4 o 5 días
    val radioMetros: Int = 350
)

data class EstadoSelloCatedra(
    val sede: SedeClasesConfig? = null,
    val claveSemana: String = "",
    val fechasSelladasSemana: List<String> = emptyList(),
    val fechasJustificadasSemana: List<String> = emptyList(),
    val selloHoyRealizado: Boolean = false,
    val rachaDiasSeguidos: Int = 0,
    val bonoTresDiasReclamadoSemana: Boolean = false,
    val botinSemanalReclamado: Boolean = false,
    val justificativoProUsadoEsteMes: Boolean = false,
    val distanciaASedeMetros: Int? = null,
    val totalSellosHistoricos: Int = 0,
    val totalSellosMesActual: Int = 0
) {
    val diasCumplidosSemana: Int
        get() = (fechasSelladasSemana + fechasJustificadasSemana).distinct().size

    val metaSemanal: Int
        get() = (sede?.metaDiasSemana ?: 4).coerceIn(3, 5)

    val progresoSemanal: Float
        get() = (diasCumplidosSemana.toFloat() / metaSemanal.toFloat()).coerceIn(0f, 1f)

    val estaEnSede: Boolean
        get() = sede != null &&
                distanciaASedeMetros != null &&
                distanciaASedeMetros <= sede.radioMetros

    val puedeSellarHoy: Boolean
        get() = estaEnSede && !selloHoyRealizado

    val puedeReclamarBotinSemanal: Boolean
        get() = sede != null &&
                diasCumplidosSemana >= metaSemanal &&
                !botinSemanalReclamado

    val puedeUsarJustificativoPro: Boolean
        get() = sede != null &&
                !justificativoProUsadoEsteMes &&
                !selloHoyRealizado &&
                diasCumplidosSemana < metaSemanal

    val fuegoTresDiasActivo: Boolean
        get() = rachaDiasSeguidos >= 3
}

data class ResultadoAccionCatedra(
    val exitoso: Boolean,
    val xpGanada: Int = 0,
    val monedasGanadas: Int = 0,
    val dadosGanados: Int = 0,
    val llavesGanadas: Int = 0,
    val activoFuegoTresDias: Boolean = false,
    val mensajeEs: String = "",
    val mensajeEn: String = ""
)

data class SantuarioMapaPin(
    val id: String,
    val nombre: String,
    val latitud: Double,
    val longitud: Double,
    val totalCronicas: Int,
    val documentosAdjuntos: Int,
    val asignaturas: List<String>,
    val ultimaCronicaId: String,
    val nivelBastion: Int,
    val puntosBastion: Int,
    val puntosParaSiguienteNivel: Int,
    val esLiderProductividad: Boolean,
    val esSedeClases: Boolean,
    val distanciaAlUsuarioMetros: Int?
) {
    val usuarioEnTerritorio: Boolean
        get() = distanciaAlUsuarioMetros != null && distanciaAlUsuarioMetros <= 250
}

data class AventureroMapaAura(
    val uid: String,
    val perfil: PerfilPublicoUsuario,
    val latitud: Double,
    val longitud: Double,
    val distanciaMetros: Int,
    val esProVisual: Boolean,
    val estudiandoAhora: Boolean = false,
    val asignaturaEnVivo: String = ""
)

sealed interface SeleccionMapaReino {
    data class Santuario(val pin: SantuarioMapaPin) : SeleccionMapaReino
    data class Aventurero(val aura: AventureroMapaAura) : SeleccionMapaReino
    data class Sede(val config: SedeClasesConfig) : SeleccionMapaReino
}

object MapaCampusHelper {

    // Punto por defecto (Chile central) si aún no hay GPS ni Santuarios guardados
    const val LAT_DEFECTO = -33.0472
    const val LON_DEFECTO = -71.6127

    fun construirPinesSantuarios(
        cronicas: List<CronicaGrimorio>,
        latUsuario: Double?,
        lonUsuario: Double?,
        sedeClases: SedeClasesConfig? = null
    ): List<SantuarioMapaPin> {
        val conCoordenadas = cronicas.filter { it.latitud != null && it.longitud != null }
        if (conCoordenadas.isEmpty()) return emptyList()

        val agrupados = conCoordenadas.groupBy { cronica ->
            val nombreNorm = cronica.nombreSantuario.trim().lowercase()
            if (nombreNorm.isNotBlank()) {
                nombreNorm
            } else {
                val latKey = ((cronica.latitud ?: 0.0) * 1000.0).roundToInt()
                val lonKey = ((cronica.longitud ?: 0.0) * 1000.0).roundToInt()
                "zona_${latKey}_$lonKey"
            }
        }

        val preliminares = agrupados.entries.map { (clave, grupo) ->
            val latProm = grupo.mapNotNull { it.latitud }.average()
            val lonProm = grupo.mapNotNull { it.longitud }.average()
            val nombreVisible = grupo.firstNotNullOfOrNull {
                it.nombreSantuario.trim().takeIf { s -> s.isNotBlank() }
            } ?: "Santuario sin nombre"
            val docs = grupo.count { it.tieneDocumentoAdjunto }
            val ramos = grupo.map { it.asignatura.trim() }.filter { it.isNotBlank() }.distinct()
            val puntos = grupo.size + (docs * 2)

            val (nivel, faltantes) = when {
                puntos >= 10 -> 5 to 0
                puntos >= 7 -> 4 to (10 - puntos)
                puntos >= 4 -> 3 to (7 - puntos)
                puntos >= 2 -> 2 to (4 - puntos)
                else -> 1 to (2 - puntos)
            }

            val distancia = if (latUsuario != null && lonUsuario != null) {
                calcularDistanciaMetros(latUsuario, lonUsuario, latProm, lonProm)
            } else {
                null
            }

            val coincideConSede = sedeClases != null &&
                    calcularDistanciaMetros(sedeClases.latitud, sedeClases.longitud, latProm, lonProm) <= 200

            val ultima = grupo.maxByOrNull { maxOf(it.fechaActualizacion, it.fechaCreacion) } ?: grupo.first()

            SantuarioMapaPin(
                id = clave,
                nombre = nombreVisible,
                latitud = latProm,
                longitud = lonProm,
                totalCronicas = grupo.size,
                documentosAdjuntos = docs,
                asignaturas = ramos,
                ultimaCronicaId = ultima.id,
                nivelBastion = nivel,
                puntosBastion = puntos,
                puntosParaSiguienteNivel = faltantes.coerceAtLeast(0),
                esLiderProductividad = false,
                esSedeClases = coincideConSede,
                distanciaAlUsuarioMetros = distancia
            )
        }.sortedWith(
            compareByDescending<SantuarioMapaPin> { it.puntosBastion }
                .thenBy { it.distanciaAlUsuarioMetros ?: Int.MAX_VALUE }
        )

        return preliminares.mapIndexed { idx, pin ->
            if (idx == 0 && pin.totalCronicas >= 1) pin.copy(esLiderProductividad = true) else pin
        }
    }

    fun construirAurasCercanos(
        cercanos: List<Pair<PerfilPublicoUsuario, Int>>,
        nombresEstudiandoAhora: Map<String, String> = emptyMap()
    ): List<AventureroMapaAura> {
        return cercanos.mapNotNull { (perfil, distanciaMetros) ->
            val lat = perfil.latitudAproximada ?: return@mapNotNull null
            val lon = perfil.longitudAproximada ?: return@mapNotNull null
            val claveNombre = perfil.etiquetaPrincipal.trim().lowercase()
            val ramoEnVivo = nombresEstudiandoAhora[claveNombre]
            AventureroMapaAura(
                uid = perfil.uid,
                perfil = perfil,
                latitud = lat,
                longitud = lon,
                distanciaMetros = distanciaMetros,
                esProVisual = perfil.marcoAvatar.soloPro,
                estudiandoAhora = ramoEnVivo != null,
                asignaturaEnVivo = ramoEnVivo.orEmpty()
            )
        }
    }

    fun calcularDistanciaMetros(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Int {
        val radioTierraM = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (radioTierraM * c).roundToInt().coerceAtLeast(0)
    }

    fun formatearDistanciaCorta(metros: Int, esIngles: Boolean): String {
        return when {
            metros < 100 -> if (esIngles) "< 100 m" else "< 100 m"
            metros < 1000 -> "${(metros / 10) * 10} m"
            else -> {
                val km = metros / 1000.0
                String.format(java.util.Locale.US, "%.1f km", km)
            }
        }
    }
}