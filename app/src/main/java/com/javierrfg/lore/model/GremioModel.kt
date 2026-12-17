package com.javierrfg.lore.model

enum class TipoHazana(
    val clave: String,
    val etiquetaEs: String,
    val etiquetaEn: String
) {
    NOTA("nota", "Crónica", "Update"),
    JEFE_MISION("jefe_mision", "Jefe Derrotado", "Boss Defeated"),
    SUBIDA_NIVEL("subida_nivel", "Nuevo Nivel", "Level Up"),
    TROFEO("trofeo", "Trofeo", "Trophy");

    companion object {
        fun desdeClave(clave: String?): TipoHazana {
            return entries.firstOrNull { it.clave == clave } ?: NOTA
        }
    }
}

enum class EstadoSolicitudAmistad(val clave: String) {
    PENDIENTE("pendiente"),
    ACEPTADA("aceptada"),
    RECHAZADA("rechazada");

    companion object {
        fun desdeClave(clave: String?): EstadoSolicitudAmistad {
            return entries.firstOrNull { it.clave == clave } ?: PENDIENTE
        }
    }
}

data class SolicitudAmistad(
    val id: String = "",
    val deUid: String = "",
    val deNombre: String = "",
    val deUsuario: String = "",
    val deFotoUrl: String = "",
    val paraUid: String = "",
    val paraNombre: String = "",
    val paraUsuario: String = "",
    val paraFotoUrl: String = "",
    val estado: EstadoSolicitudAmistad = EstadoSolicitudAmistad.PENDIENTE,
    val creadaEn: Long = 0L,
    val actualizadaEn: Long = 0L
) {
    val inicialesEmisor: String
        get() = calcularIniciales(deNombre, deUsuario)

    val inicialesReceptor: String
        get() = calcularIniciales(paraNombre, paraUsuario)

    private fun calcularIniciales(nombre: String, usuario: String): String {
        val base = nombre.removePrefix("@").trim().ifBlank { usuario.trim() }
        val partes = base.split(" ").filter { it.isNotBlank() }
        return buildString {
            partes.firstOrNull()?.firstOrNull()?.let { append(it.uppercaseChar()) }
            if (partes.size > 1) partes[1].firstOrNull()?.let { append(it.uppercaseChar()) }
        }.ifBlank { "L" }
    }
}

data class HazanaGremio(
    val id: String = "",
    val autorUid: String = "",
    val autorNombre: String = "",
    val autorUsuario: String = "",
    val autorFotoUrl: String = "",
    val tipo: TipoHazana = TipoHazana.NOTA,
    val titulo: String = "",
    val detalle: String = "",
    val creadoEn: Long = 0L,
    val aplausosUids: List<String> = emptyList()
) {
    val inicialesAutor: String
        get() {
            val base = autorNombre.removePrefix("@").trim().ifBlank { autorUsuario.trim() }
            val partes = base.split(" ").filter { it.isNotBlank() }
            return buildString {
                partes.firstOrNull()?.firstOrNull()?.let { append(it.uppercaseChar()) }
                if (partes.size > 1) partes[1].firstOrNull()?.let { append(it.uppercaseChar()) }
            }.ifBlank { "L" }
        }
}

data class ResumenChatGremio(
    val chatId: String = "",
    val participantes: List<String> = emptyList(),
    val ultimoMensaje: String = "",
    val ultimoAutorUid: String = "",
    val ultimaActualizacion: Long = 0L,
    val noLeidosPorUid: Map<String, Int> = emptyMap()
) {
    fun obtenerUidContraparte(uidPropio: String): String {
        return participantes.firstOrNull { it != uidPropio }.orEmpty()
    }

    fun obtenerNoLeidos(uidPropio: String): Int {
        return noLeidosPorUid[uidPropio]?.coerceAtLeast(0) ?: 0
    }
}

data class MensajeChatGremio(
    val id: String = "",
    val autorUid: String = "",
    val autorNombre: String = "",
    val texto: String = "",
    val enviadoEn: Long = 0L
)

object UtilidadesChatGremio {
    fun generarChatId(uidA: String, uidB: String): String {
        return listOf(uidA.trim(), uidB.trim()).sorted().joinToString("_")
    }

    fun generarSolicitudId(deUid: String, paraUid: String): String {
        return "${deUid.trim()}_${paraUid.trim()}"
    }
}