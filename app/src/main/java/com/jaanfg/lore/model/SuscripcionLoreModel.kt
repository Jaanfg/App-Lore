package com.jaanfg.lore.model

enum class PlanLorePro(
    val productId: String,
    val tituloEs: String,
    val tituloEn: String,
    val periodoEs: String,
    val periodoEn: String,
    val precioReferenciaEs: String,
    val precioReferenciaEn: String,
    val etiquetaAhorroEs: String = "",
    val etiquetaAhorroEn: String = "",
    val destacado: Boolean = false
) {
    MENSUAL(
        productId = "lore_pro_mensual",
        tituloEs = "Plan Mensual",
        tituloEn = "Monthly Plan",
        periodoEs = "Facturación cada mes",
        periodoEn = "Billed monthly",
        precioReferenciaEs = "$2.990 CLP / mes",
        precioReferenciaEn = "$2.99 / mo"
    ),
    SEMESTRAL(
        productId = "lore_pro_semestral",
        tituloEs = "Plan Semestral",
        tituloEn = "Semester Plan",
        periodoEs = "Ideal para todo el semestre (6 meses)",
        periodoEn = "Covers your whole semester (6 months)",
        precioReferenciaEs = "$12.990 CLP / 6 meses",
        precioReferenciaEn = "$12.99 / 6 mo",
        etiquetaAhorroEs = "RECOMENDADO · -28%",
        etiquetaAhorroEn = "BEST VALUE · -28%",
        destacado = true
    ),
    ANUAL(
        productId = "lore_pro_anual",
        tituloEs = "Plan Anual",
        tituloEn = "Annual Plan",
        periodoEs = "Acceso completo los 12 meses",
        periodoEn = "Full access for 12 months",
        precioReferenciaEs = "$21.990 CLP / año",
        precioReferenciaEn = "$21.99 / yr",
        etiquetaAhorroEs = "MÁXIMO AHORRO · -39%",
        etiquetaAhorroEn = "MAX SAVINGS · -39%"
    );

    companion object {
        val todosLosProductIds: List<String> = entries.map { it.productId }

        fun desdeProductId(id: String): PlanLorePro? =
            entries.firstOrNull { it.productId.equals(id, ignoreCase = true) }
    }
}

data class BeneficioLorePro(
    val tituloEs: String,
    val tituloEn: String,
    val detalleFreeEs: String,
    val detalleFreeEn: String,
    val detalleProEs: String,
    val detalleProEn: String
)

object CatalogoBeneficiosLorePro {
    val comparativa: List<BeneficioLorePro> = listOf(
        BeneficioLorePro(
            tituloEs = "Oráculo IA (Misiones y Combate)",
            tituloEn = "AI Oracle (Quests & Quiz Duel)",
            detalleFreeEs = "3 consultas diarias",
            detalleFreeEn = "3 daily queries",
            detalleProEs = "Ilimitado",
            detalleProEn = "Unlimited"
        ),
        BeneficioLorePro(
            tituloEs = "Escudos de Racha",
            tituloEn = "Streak Shields",
            detalleFreeEs = "Solo con monedas o cofres",
            detalleFreeEn = "Coins or chests only",
            detalleProEs = "+2 Escudos cada mes",
            detalleProEn = "+2 Shields monthly"
        ),
        BeneficioLorePro(
            tituloEs = "Bono de XP y Monedas",
            tituloEn = "XP & Coins Boost",
            detalleFreeEs = "Estándar (1x)",
            detalleFreeEn = "Standard (1x)",
            detalleProEs = "+25% en Jefes y Enfoque",
            detalleProEn = "+25% on Bosses & Focus"
        ),
        BeneficioLorePro(
            tituloEs = "Grimorio, Lector EPUB y OCR",
            tituloEn = "Grimoire, EPUB Reader & OCR",
            detalleFreeEs = "Incluido",
            detalleFreeEn = "Included",
            detalleProEs = "Incluido + Prioridad IA",
            detalleProEn = "Included + AI Priority"
        ),
        BeneficioLorePro(
            tituloEs = "Insignia Dorada en Liga y Gremio",
            tituloEn = "Gold Badge in League & Guild",
            detalleFreeEs = "No incluida",
            detalleFreeEn = "Not included",
            detalleProEs = "Emblema Lore Pro",
            detalleProEn = "Lore Pro Emblem"
        )
    )
}

data class EstadoSuscripcionLore(
    val esPro: Boolean = false,
    val planActivoId: String = "",
    val origen: String = "FREE", // "FREE", "GOOGLE_PLAY", "DEBUG_SIMULADO"
    val actualizadoEnMs: Long = 0L,
    val conectadoPlayBilling: Boolean = false,
    val cargandoProductos: Boolean = false,
    val procesandoCompra: Boolean = false,
    val preciosRealesPlay: Map<String, String> = emptyMap(),
    val simulacionDebugActiva: Boolean = false,
    val mensajeFeedback: String? = null,
    val mensajeError: String? = null
) {
    val planActivo: PlanLorePro?
        get() = PlanLorePro.desdeProductId(planActivoId)
}