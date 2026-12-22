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
        destacadoEs = "Con Lore Pro tienes escáner + OCR ilimitado todo el semestre.",
        destacadoEn = "Lore Pro gives you unlimited OCR scanning all semester."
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
        destacadoEs = "Diseños exclusivos Obsidiana Dorada y Bosque Élfico listos para Stories.",
        destacadoEn = "Exclusive Golden Obsidian and Elven Forest designs ready for Stories."
    ),
    MODO_ESCUDO(
        etiquetaSuperiorEs = "ALTO RENDIMIENTO",
        etiquetaSuperiorEn = "PEAK FOCUS",
        tituloEs = "Bloquea distracciones con Escudo Real",
        tituloEn = "Block distractions with Royal Shield",
        subtituloEs = "Silencia automáticamente notificaciones durante tus sesiones y suma +25% de XP al completar bloques.",
        subtituloEn = "Automatically silence notifications during sessions and earn +25% XP on completion.",
        destacadoEs = "Enfoque profundo con Modo Escudo Real, sonidos ambientales y +25% XP.",
        destacadoEn = "Deep focus with Royal Shield mode, ambient sounds, and +25% XP."
    ),
    ATLAS_PRO(
        etiquetaSuperiorEs = "ATLAS VIVO PRO",
        etiquetaSuperiorEn = "LIVE ATLAS PRO",
        tituloEs = "Domina tu campus con el Atlas Pro",
        tituloEn = "Master your campus with Live Atlas Pro",
        subtituloEs = "Visualiza el Mapa de Calor de tus santuarios de estudio más productivos y protege tu asistencia con 1 Justificativo de Cátedra al mes.",
        subtituloEn = "Unlock the Heatmap of your most productive study sanctuaries and protect attendance with 1 monthly Class Excuse.",
        destacadoEs = "Mapa de Calor de Santuarios + 1 Justificativo de Cátedra mensual incluidos.",
        destacadoEn = "Sanctuary Study Heatmap + 1 monthly Class Excuse included."
    )
}

enum class PaletaLoreWrapped(
    val tituloEs: String,
    val tituloEn: String,
    val soloPro: Boolean,
    val fondoSuperiorHex: Long,
    val fondoInferiorHex: Long,
    val tarjetaHex: Long,
    val acentoHex: Long,
    val textoPrincipalHex: Long,
    val textoSecundarioHex: Long
) {
    PERGAMINO_CLASICO(
        tituloEs = "Clásico Real",
        tituloEn = "Royal Classic",
        soloPro = false,
        fondoSuperiorHex = 0xFF2B1B4D,
        fondoInferiorHex = 0xFF150E28,
        tarjetaHex = 0xFF231640,
        acentoHex = 0xFFE6B34B,
        textoPrincipalHex = 0xFFFFFFFF,
        textoSecundarioHex = 0xFFD2C6E8
    ),
    OBSIDIANA_DORADA(
        tituloEs = "Obsidiana Dorada",
        tituloEn = "Golden Obsidian",
        soloPro = true,
        fondoSuperiorHex = 0xFF121214,
        fondoInferiorHex = 0xFF050507,
        tarjetaHex = 0xFF1B1A1F,
        acentoHex = 0xFFF5C451,
        textoPrincipalHex = 0xFFFFFBF2,
        textoSecundarioHex = 0xFFCBBF9D
    ),
    BOSQUE_ELFICO(
        tituloEs = "Bosque Élfico",
        tituloEn = "Elven Forest",
        soloPro = true,
        fondoSuperiorHex = 0xFF0D281E,
        fondoInferiorHex = 0xFF071510,
        tarjetaHex = 0xFF123528,
        acentoHex = 0xFF5EEAD4,
        textoPrincipalHex = 0xFFF0FDF8,
        textoSecundarioHex = 0xFFA7D7C5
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
        periodoEs = "Facturación cada mes · Cancela cuando quieras",
        periodoEn = "Billed monthly · Cancel anytime",
        precioReferenciaEs = "$2.990 / mes",
        precioReferenciaEn = "USD 2.99 / mo"
    ),
    SEMESTRAL(
        productId = "lore_pro_semestral",
        tituloEs = "Pase Semestral",
        tituloEn = "Semester Pass",
        periodoEs = "Ideal para todo el semestre · $1.665/mes",
        periodoEn = "Covers your whole semester · $1.67/mo",
        precioReferenciaEs = "$9.990 / 6 meses",
        precioReferenciaEn = "USD 9.99 / 6 mo",
        etiquetaAhorroEs = "Ahorra 44%",
        etiquetaAhorroEn = "Save 44%",
        destacado = true
    ),
    ANUAL(
        productId = "lore_pro_anual",
        tituloEs = "Plan Anual",
        tituloEn = "Annual Plan",
        periodoEs = "Acceso completo 12 meses · $1.415/mes",
        periodoEn = "Full access 12 months · $1.42/mo",
        precioReferenciaEs = "$16.990 / año",
        precioReferenciaEn = "USD 16.99 / yr",
        etiquetaAhorroEs = "Mejor valor · -53%",
        etiquetaAhorroEn = "Best value · -53%",
        destacado = false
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
            tituloEs = "Atlas Vivo y Sello de Cátedra",
            tituloEn = "Live Atlas & Class Seal",
            detalleFreeEs = "Santuarios + Radar + Sello",
            detalleFreeEn = "Sanctuaries + Radar + Seal",
            detalleProEs = "Mapa de Calor + 1 Justificativo/mes",
            detalleProEn = "Heatmap + 1 Excuse/month"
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
            tituloEs = "Racha y Protección",
            tituloEn = "Streak & Protection",
            detalleFreeEs = "Escudos con monedas",
            detalleFreeEn = "Shields with coins",
            detalleProEs = "+2 Escudos/mes + Rescate 24 hrs",
            detalleProEn = "+2 Shields/month + 24h Rescue"
        ),
        BeneficioLorePro(
            tituloEs = "Lore Wrapped, Temas y Ambiente",
            tituloEn = "Lore Wrapped, Themes & Audio",
            detalleFreeEs = "Clásico con marca de agua",
            detalleFreeEn = "Classic with watermark",
            detalleProEs = "Sin marca + Temas y Audio Pro",
            detalleProEn = "Clean export + Pro Themes & Audio"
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

    // Programa viral de referidos (+7 días Pro acumulables hasta 30 días)
    val codigoReferidoPropio: String = "",
    val referidoCanjeado: Boolean = false,
    val diasReferidoGanados: Int = 0,
    val procesandoReferido: Boolean = false,

    // Paywall contextual global
    val contextoPaywallActivo: ContextoPaywallPro? = null,

    val mensajeFeedback: String? = null,
    val mensajeError: String? = null
) {
    val planActivo: PlanLorePro?
        get() = PlanLorePro.desdeProductId(planActivoId)

    val esProPorReferido: Boolean
        get() = esPro && origen.equals("REFERIDO", ignoreCase = true)

    val escaneosOcrRestantesMes: Int
        get() = (limiteOcrMensualGratis - escaneosOcrUsadosMes).coerceAtLeast(0)

    val puedeUsarOcr: Boolean
        get() = esPro || escaneosOcrRestantesMes > 0
}