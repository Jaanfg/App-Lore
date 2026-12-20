package com.jaanfg.lore.model

enum class ProveedorOraculo(
    val tituloEs: String,
    val tituloEn: String,
    val descripcionEs: String,
    val descripcionEn: String
) {
    CLOUD_PROXY(
        tituloEs = "Servidor Lore IA",
        tituloEn = "Lore AI Server",
        descripcionEs = "Usa tu backend seguro en Vercel con respaldo local automático.",
        descripcionEn = "Uses your secure Vercel backend with automatic local fallback."
    ),
    OLLAMA_LOCAL(
        tituloEs = "Ollama (Red local)",
        tituloEn = "Ollama (Local LAN)",
        descripcionEs = "Conecta a un modelo autoalojado en tu PC o servidor privado.",
        descripcionEn = "Connects to a self-hosted model on your PC or private server."
    ),
    SOLO_LOCAL(
        tituloEs = "Motor sin conexión",
        tituloEn = "Offline Engine",
        descripcionEs = "Generación inmediata en tu dispositivo sin usar internet.",
        descripcionEn = "Instant on-device generation with no internet required."
    )
}

data class ConfiguracionOraculo(
    val proveedor: ProveedorOraculo = ProveedorOraculo.CLOUD_PROXY,
    val urlProxy: String = "https://lore-push-api.vercel.app/api/oraculo",
    val urlOllama: String = "http://192.168.1.100:11434/api/chat",
    val modeloOllama: String = "llama3.2:3b"
)

data class ContextoOraculoUsuario(
    val carrera: String = "",
    val nivelActual: Int = 1,
    val asignaturasCursando: List<String> = emptyList(),
    val entregasProximas: List<String> = emptyList(),
    val lugarActual: String = ""
)

data class MisionSugeridaOraculo(
    val idTemporal: String,
    val titulo: String,
    val asignatura: String,
    val dificultad: String,
    val fechaEntrega: String, // dd-M-y
    val descripcion: String,
    val motivoContexto: String = "",
    val seleccionada: Boolean = true
)

data class PreguntaCombateIa(
    val id: String,
    val pregunta: String,
    val opciones: List<String>,
    val indiceCorrecto: Int,
    val explicacion: String
)

data class ResultadoOraculo<T>(
    val datos: T,
    val fuenteUsada: String,
    val usoRespaldoLocal: Boolean = false
)