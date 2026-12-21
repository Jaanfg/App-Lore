package com.jaanfg.lore.model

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

enum class TemaVisualLore(
    val clave: String,
    val tituloEs: String,
    val tituloEn: String,
    val descripcionEs: String,
    val descripcionEn: String,
    val soloPro: Boolean,
    val colorMuestraFondoHex: Long,
    val colorMuestraAcentoHex: Long
) {
    CLASICO(
        clave = "clasico",
        tituloEs = "Pergamino Real",
        tituloEn = "Royal Parchment",
        descripcionEs = "Paleta clásica de Lore (claro y nocturno).",
        descripcionEn = "Classic Lore palette (light & night).",
        soloPro = false,
        colorMuestraFondoHex = 0xFF4B2E83,
        colorMuestraAcentoHex = 0xFFD49B2A
    ),
    OBSIDIANA_DORADA(
        clave = "obsidiana_dorada",
        tituloEs = "Obsidiana Dorada",
        tituloEn = "Golden Obsidian",
        descripcionEs = "Negro obsidiana y oro antiguo de alto contraste.",
        descripcionEn = "High-contrast obsidian black & antique gold.",
        soloPro = true,
        colorMuestraFondoHex = 0xFF0B0B0E,
        colorMuestraAcentoHex = 0xFFF5C451
    ),
    BOSQUE_ELFICO(
        clave = "bosque_elfico",
        tituloEs = "Bosque Élfico",
        tituloEn = "Elven Forest",
        descripcionEs = "Esmeralda profundo y jade luminoso.",
        descripcionEn = "Deep emerald and luminous jade.",
        soloPro = true,
        colorMuestraFondoHex = 0xFF134230,
        colorMuestraAcentoHex = 0xFF5EEAD4
    );

    companion object {
        fun desdeClave(clave: String?): TemaVisualLore {
            return entries.firstOrNull { it.clave.equals(clave, ignoreCase = true) } ?: CLASICO
        }
    }
}

enum class MarcoAvatarLore(
    val clave: String,
    val tituloEs: String,
    val tituloEn: String,
    val soloPro: Boolean,
    val colorPrimarioHex: Long,
    val colorSecundarioHex: Long
) {
    CLASICO(
        clave = "clasico",
        tituloEs = "Clásico",
        tituloEn = "Classic",
        soloPro = false,
        colorPrimarioHex = 0xFF4B2E83,
        colorSecundarioHex = 0xFFD49B2A
    ),
    CORONA_DORADA(
        clave = "corona_dorada",
        tituloEs = "Corona Dorada",
        tituloEn = "Golden Crown",
        soloPro = true,
        colorPrimarioHex = 0xFFFFD166,
        colorSecundarioHex = 0xFFB87314
    ),
    BOSQUE_RUNICO(
        clave = "bosque_runico",
        tituloEs = "Bosque Rúnico",
        tituloEn = "Runic Forest",
        soloPro = true,
        colorPrimarioHex = 0xFF5EEAD4,
        colorSecundarioHex = 0xFF15803D
    ),
    LLAMA_ARCANA(
        clave = "llama_arcana",
        tituloEs = "Llama Arcana",
        tituloEn = "Arcane Flame",
        soloPro = true,
        colorPrimarioHex = 0xFFFF7043,
        colorSecundarioHex = 0xFF9D4EDD
    );

    companion object {
        fun desdeClave(clave: String?): MarcoAvatarLore {
            return entries.firstOrNull { it.clave.equals(clave, ignoreCase = true) } ?: CLASICO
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
    val idioma: IdiomaLore = IdiomaLore.ESPANOL,
    val temaVisual: TemaVisualLore = TemaVisualLore.CLASICO,
    val marcoAvatar: MarcoAvatarLore = MarcoAvatarLore.CLASICO
)