package com.javierrfg.lore.model

enum class IdiomaLore(
    val codigo: String,
    val etiquetaNativa: String
) {
    ESPANOL("es", "Español"),
    INGLES("en", "English");

    companion object {
        fun desdeCodigo(codigo: String?): IdiomaLore {
            return entries.firstOrNull { it.codigo.equals(codigo, ignoreCase = true) } ?: ESPANOL
        }
    }
}

enum class EscalaTextoLore(
    val clave: String,
    val factor: Float,
    val etiquetaEs: String,
    val etiquetaEn: String
) {
    NORMAL("normal", 1.0f, "Normal (100%)", "Normal (100%)"),
    GRANDE("grande", 1.15f, "Grande (115%)", "Large (115%)"),
    MUY_GRANDE("muy_grande", 1.30f, "Muy grande (130%)", "Extra large (130%)");

    fun etiqueta(idioma: IdiomaLore): String {
        return if (idioma == IdiomaLore.INGLES) etiquetaEn else etiquetaEs
    }

    companion object {
        fun desdeClave(clave: String?): EscalaTextoLore {
            return entries.firstOrNull { it.clave.equals(clave, ignoreCase = true) } ?: NORMAL
        }
    }
}

data class PreferenciasLore(
    val modoNocturno: Boolean = false,
    val altoContraste: Boolean = false,
    val reducirAnimaciones: Boolean = false,
    val sonidosActivos: Boolean = true,
    val vibracionActiva: Boolean = true,
    val escalaTexto: EscalaTextoLore = EscalaTextoLore.NORMAL,
    val idioma: IdiomaLore = IdiomaLore.ESPANOL
)