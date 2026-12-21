package com.jaanfg.lore.model

enum class DivisionLiga(
    val tituloEs: String,
    val tituloEn: String,
    val colorHex: Long
) {
    BRONCE("Liga Bronce", "Bronze League", 0xFFCD7F32L),
    PLATA("Liga Plata", "Silver League", 0xFF9EA7B8L),
    ORO("Liga Oro", "Gold League", 0xFFE8B931L),
    OBSIDIANA("Liga Obsidiana", "Obsidian League", 0xFF7E57C2L),
    LEYENDA("Liga Leyenda", "Legend League", 0xFFE53935L);

    companion object {
        fun desdeXp(xpTotal: Int): DivisionLiga = when {
            xpTotal >= 5000 -> LEYENDA
            xpTotal >= 2500 -> OBSIDIANA
            xpTotal >= 1200 -> ORO
            xpTotal >= 500 -> PLATA
            else -> BRONCE
        }

        fun desdeXpSemanal(xpSemanal: Int): DivisionLiga = when {
            xpSemanal >= 1500 -> LEYENDA
            xpSemanal >= 900 -> OBSIDIANA
            xpSemanal >= 500 -> ORO
            xpSemanal >= 200 -> PLATA
            else -> BRONCE
        }
    }
}

data class ParticipanteLiga(
    val uid: String,
    val nombreVisible: String,
    val nombreUsuario: String,
    val fotoUrl: String,
    val iniciales: String,
    val nivel: Int,
    val xpTotal: Int,
    val rachaDias: Int,
    val esUsuarioPropio: Boolean,
    val toqueEnviadoHoy: Boolean = false,
    val xpSemanal: Int = 0
)

data class JefeMundialEstado(
    val idSemana: String = "",
    val nombre: String = "Coloso del Semestre",
    val titulo: String = "Guardián Cooperativo del Reino",
    val vidaMaxima: Int = 5000,
    val vidaActual: Int = 5000,
    val ataquesTotales: Int = 0,
    val danoPorUsuario: Map<String, Int> = emptyMap(),
    val nombresParticipantes: Map<String, String> = emptyMap(),
    val recompensasReclamadasUids: List<String> = emptyList(),
    val actualizadoEn: Long = 0L
) {
    val derrotado: Boolean
        get() = vidaActual <= 0

    val progresoVida: Float
        get() = if (vidaMaxima > 0) (vidaActual.toFloat() / vidaMaxima.toFloat()).coerceIn(0f, 1f) else 0f
}

data class DatosLoreWrapped(
    val nombreHeroe: String,
    val nombreUsuario: String,
    val tituloHeroe: String,
    val division: DivisionLiga,
    val nivelActual: Int,
    val xpTotal: Int,
    val rachaDias: Int,
    val misionesCompletadas: Int,
    val totalMisiones: Int,
    val jefesDerrotados: Int,
    val logrosObtenidos: Int,
    val totalLogros: Int,
    val ramoDestacado: String,
    val periodoTexto: String
)