package com.jaanfg.lore.model

enum class ContextoPaywallPro(
    val etiquetaSuperiorEs: String,
    val etiquetaSuperiorEn: String,
    val tituloEs: String,
    val tituloEn: String,
    val subtituloEs: String,
    val subtituloEn: String,
    val destacadoEs: String,
    val destacadoEn: String
) {
    GENERAL(
        etiquetaSuperiorEs = "MEMBRESÍA LORE PRO",
        etiquetaSuperiorEn = "LORE PRO MEMBERSHIP",
        tituloEs = "Estudia sin límites con Lore Pro",
        tituloEn = "Study without limits with Lore Pro",
        subtituloEs = "Desbloquea escaneos OCR ilimitados, Oráculo IA sin tope diario y +25% de XP y monedas.",
        subtituloEn = "Unlock unlimited OCR scans, unlimited AI Oracle queries, and +25% XP and coins.",
        destacadoEs = "Incluye prueba de 7 días al suscribirte en Google Play (según elegibilidad).",
        destacadoEn = "Includes a 7-day trial on Google Play (subject to eligibility)."
    ),
    LIMITE_OCR(
        etiquetaSuperiorEs = "LÍMITE MENSUAL DE OCR ALCANZADO",
        etiquetaSuperiorEn = "MONTHLY OCR LIMIT REACHED",
        tituloEs = "Escanea todas tus pizarras y guías sin tope",
        tituloEn = "Scan all your whiteboards and handouts freely",
        subtituloEs = "Usaste tus 5 escaneos OCR gratuitos de este mes. Tus PDF y EPUB locales siguen siendo ilimitados.",
        subtituloEn = "You used your 5 free OCR scans this month. Local PDF and EPUB files remain unlimited.",
        destacadoEs = "Con Lore Pro tienes escáner ML Kit + OCR ilimitado todo el semestre.",
        destacadoEn = "Lore Pro gives you unlimited ML Kit OCR scanning all semester."
    ),
    LIMITE_ORACULO_IA(
        etiquetaSuperiorEs = "CUOTA DIARIA DEL ORÁCULO AGOTADA",
        etiquetaSuperiorEn = "DAILY ORACLE QUOTA REACHED",
        tituloEs = "Oráculo IA ilimitado para tus exámenes",
        tituloEn = "Unlimited AI Oracle for your exams",
        subtituloEs = "Completaste tus 3 consultas gratuitas de hoy. Mejora a Lore Pro para generar misiones y duelos sin esperar a mañana.",
        subtituloEn = "You used your 3 free queries today. Upgrade to Lore Pro to generate quests and quiz duels anytime.",
        destacadoEs = "Consultas y Combates de Preguntas IA ilimitados + bono de +25% XP.",
        destacadoEn = "Unlimited AI queries and Quiz Duels + 25% XP bonus."
    ),
    RESCATE_RACHA(
        etiquetaSuperiorEs = "RESCATE DE RACHA · 24 HORAS",
        etiquetaSuperiorEn = "STREAK RESCUE · 24 HOURS",
        tituloEs = "Salva tu racha antes de perderla",
        tituloEn = "Save your streak before it resets",
        subtituloEs = "Activa Lore Pro para proteger tu constancia con escudos automáticos y rescate en ventana de 24 horas.",
        subtituloEn = "Activate Lore Pro to protect your streak with monthly shields and a 24-hour rescue window.",
        destacadoEs = "+2 Escudos de Racha automáticos cada mes + Rescate de Racha.",
        destacadoEn = "+2 automatic Streak Shields every month + Streak Rescue."
    ),
    COSMETICOS_GREMIO(
        etiquetaSuperiorEs = "ESTATUS EN EL GREMIO",
        etiquetaSuperiorEn = "GUILD STATUS",
        tituloEs = "Destaca tu perfil en la Liga y El Gremio",
        tituloEn = "Stand out in the League and Guild",
        subtituloEs = "Equipa la insignia dorada Lore Pro, marcos exclusivos y paletas premium para tu perfil.",
        subtituloEn = "Equip the golden Lore Pro emblem, exclusive frames, and premium themes.",
        destacadoEs = "Emblema dorado visible en Liga Semanal y bono permanente de +25% XP.",
        destacadoEn = "Golden emblem visible in Weekly Leagues plus permanent +25% XP."
    ),
    LORE_WRAPPED(
        etiquetaSuperiorEs = "LORE WRAPPED PRO",
        etiquetaSuperiorEn = "LORE WRAPPED PRO",
        tituloEs = "Comparte tu Wrapped sin marca de agua",
        tituloEn = "Share your Wrapped with no watermark",
        subtituloEs = "Exporta tu tarjeta 9:16 con paletas exclusivas de temporada y sin marca de agua.",
        subtituloEn = "Export your 9:16 card with exclusive seasonal palettes and no watermark.",
        destacadoEs = "Diseños exclusivos Pro listos para Stories y TikTok.",
        destacadoEn = "Exclusive Pro designs ready for Stories and TikTok."
    ),
    MODO_ESCUDO(
        etiquetaSuperiorEs = "ALTO RENDIMIENTO",
        etiquetaSuperiorEn = "PEAK FOCUS",
        tituloEs = "Bloquea distracciones con Escudo Real",
        tituloEn = "Block distractions with Royal Shield",
        subtituloEs = "Silencia automáticamente notificaciones durante tus sesiones y suma +25% de XP al completar bloques.",
        subtituloEn = "Automatically silence notifications during sessions and earn +25% XP on completion.",
        destacadoEs = "Enfoque profundo con Modo Escudo Real y recompensa aumentada.",
        destacadoEn = "Deep focus with Royal Shield mode and boosted rewards."
    )
}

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
        tituloEs = "Pase Semestral",
        tituloEn = "Semester Pass",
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
            tituloEs = "Escáner de Pizarras y Syllabus (OCR)",
            tituloEn = "Whiteboard & Syllabus Scanner (OCR)",
            detalleFreeEs = "5 escaneos al mes",
            detalleFreeEn = "5 scans per month",
            detalleProEs = "Ilimitado",
            detalleProEn = "Unlimited"
        ),
        BeneficioLorePro(
            tituloEs = "Oráculo IA (Misiones y Combate)",
            tituloEn = "AI Oracle (Quests & Quiz Duel)",
            detalleFreeEs = "3 consultas diarias",
            detalleFreeEn = "3 daily queries",
            detalleProEs = "Ilimitado",
            detalleProEn = "Unlimited"
        ),
        BeneficioLorePro(
            tituloEs = "PDF y EPUB locales en Grimorio",
            tituloEn = "Local PDF & EPUB in Grimoire",
            detalleFreeEs = "Ilimitados en tu equipo",
            detalleFreeEn = "Unlimited on device",
            detalleProEs = "Ilimitados + Prioridad IA",
            detalleProEn = "Unlimited + AI Priority"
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
            tituloEs = "Escudos de Racha y Estatus",
            tituloEn = "Streak Shields & Status",
            detalleFreeEs = "Tienda con monedas",
            detalleFreeEn = "Shop with coins",
            detalleProEs = "Emblema dorado Lore Pro",
            detalleProEn = "Gold Lore Pro Emblem"
        )
    )
}

data class EstadoSuscripcionLore(
    val esPro: Boolean = false,
    val planActivoId: String = "",
    val origen: String = "FREE", // "FREE", "GOOGLE_PLAY", "REFERIDO", "DEBUG_SIMULADO"
    val expiraEnMs: Long = 0L,
    val actualizadoEnMs: Long = 0L,
    val validadoEnServidor: Boolean = false,
    val conectadoPlayBilling: Boolean = false,
    val cargandoProductos: Boolean = false,
    val procesandoCompra: Boolean = false,
    val preciosRealesPlay: Map<String, String> = emptyMap(),
    val simulacionDebugActiva: Boolean = false,

    // Cuota mensual OCR (Opción A: 5/mes Gratis, ilimitado en Pro)
    val escaneosOcrUsadosMes: Int = 0,
    val limiteOcrMensualGratis: Int = 5,

    // Paywall contextual global
    val contextoPaywallActivo: ContextoPaywallPro? = null,

    val mensajeFeedback: String? = null,
    val mensajeError: String? = null
) {
    val planActivo: PlanLorePro?
        get() = PlanLorePro.desdeProductId(planActivoId)

    val escaneosOcrRestantesMes: Int
        get() = (limiteOcrMensualGratis - escaneosOcrUsadosMes).coerceAtLeast(0)

    val puedeUsarOcr: Boolean
        get() = esPro || escaneosOcrRestantesMes > 0
}