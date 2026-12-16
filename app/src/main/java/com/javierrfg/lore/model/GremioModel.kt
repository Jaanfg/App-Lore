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
    val ultimaActualizacion: Long = 0L
) {
    fun obtenerUidContraparte(uidPropio: String): String {
        return participantes.firstOrNull { it != uidPropio }.orEmpty()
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
}