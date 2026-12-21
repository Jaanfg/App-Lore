package com.jaanfg.lore.model

data class RaidCooperativaGremio(
    val id: String = "",
    val titulo: String = "",
    val asignatura: String = "",
    val creadorUid: String = "",
    val creadorNombre: String = "",
    val participantesUids: List<String> = emptyList(),
    val nombresParticipantes: Map<String, String> = emptyMap(),
    val vidaMaxima: Int = 1200,
    val vidaActual: Int = 1200,
    val danoPorUsuario: Map<String, Int> = emptyMap(),
    val recompensaXp: Int = 180,
    val recompensaMonedas: Int = 90,
    val recompensasReclamadasUids: List<String> = emptyList(),
    val creadoEnMs: Long = 0L,
    val expiraEnMs: Long = 0L
) {
    val derrotada: Boolean
        get() = vidaActual <= 0

    val expirada: Boolean
        get() = !derrotada && expiraEnMs > 0L && System.currentTimeMillis() > expiraEnMs

    val progresoVida: Float
        get() = if (vidaMaxima > 0) (vidaActual.toFloat() / vidaMaxima.toFloat()).coerceIn(0f, 1f) else 0f

    val danoTotal: Int
        get() = danoPorUsuario.values.sum()
}

data class MisionGrupalIaGremio(
    val id: String = "",
    val titulo: String = "",
    val descripcion: String = "",
    val asignatura: String = "",
    val dificultad: String = "Plata",
    val creadorUid: String = "",
    val creadorNombre: String = "",
    val miembrosUids: List<String> = emptyList(),
    val completadaPorUids: List<String> = emptyList(),
    val recompensaXp: Int = 200,
    val creadoEnMs: Long = 0L,
    val generadaConIa: Boolean = true
) {
    val progresoGrupo: Float
        get() = if (miembrosUids.isNotEmpty()) {
            (completadaPorUids.size.toFloat() / miembrosUids.size.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    fun yaCompletadaPor(uid: String): Boolean = uid in completadaPorUids
}