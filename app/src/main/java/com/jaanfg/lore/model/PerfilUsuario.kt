package com.jaanfg.lore.model

import java.util.Calendar
import java.util.TimeZone

enum class VisibilidadNombre(val clave: String, val es: String, val en: String) {
    SOLO_USUARIO("solo_usuario", "Solo @usuario", "@username only"),
    SOLO_NOMBRE("solo_nombre", "Solo nombre", "First name only"),
    NOMBRE_COMPLETO("nombre_completo", "Nombre completo", "Full name");

    companion object {
        fun desdeClave(clave: String?): VisibilidadNombre {
            return entries.firstOrNull { it.clave == clave } ?: SOLO_NOMBRE
        }
    }
}

/**
 * Control de lo que otros usuarios y amigos pueden ver en tu perfil público.
 * Fecha de nacimiento, correo, monedas, llaves y escudos NUNCA se comparten.
 */
data class PrivacidadPerfil(
    val visibilidadNombre: VisibilidadNombre = VisibilidadNombre.SOLO_NOMBRE,
    val mostrarEdad: Boolean = false,
    val mostrarPais: Boolean = true,
    val mostrarCiudad: Boolean = true,
    val mostrarInstitucion: Boolean = true,
    val mostrarCarrera: Boolean = true,
    val mostrarAsignaturas: Boolean = true,
    val mostrarEstadisticas: Boolean = true,
    val mostrarTrofeos: Boolean = true,
    val compartirProximidadCampus: Boolean = false
)

/**
 * Datos personales completos guardados SOLO en usuarios_privados/{uid}.
 */
data class DatosPrivadosUsuario(
    val nombre: String = "",
    val apellido: String = "",
    val nombreUsuario: String = "",
    val fechaNacimiento: String = "",
    val edad: Int = 0,
    val pais: String = "",
    val ciudad: String = "",
    val carrera: String = "",
    val institucion: String = "",
    val privacidad: PrivacidadPerfil = PrivacidadPerfil()
) {
    val nombreCompleto: String
        get() = listOf(nombre.trim(), apellido.trim())
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { nombreUsuario.trim() }
            .ifBlank { "Aventurero" }

    val nombreSaludo: String
        get() = when (privacidad.visibilidadNombre) {
            VisibilidadNombre.NOMBRE_COMPLETO -> nombreCompleto
            else -> nombre.trim()
                .ifBlank { nombreUsuario.trim() }
                .ifBlank { "Aventurero" }
        }

    fun calcularNombrePublico(): String {
        return when (privacidad.visibilidadNombre) {
            VisibilidadNombre.SOLO_USUARIO -> {
                if (nombreUsuario.isNotBlank()) "@${nombreUsuario.trim()}" else nombre.trim()
            }
            VisibilidadNombre.SOLO_NOMBRE -> {
                nombre.trim().ifBlank { "@${nombreUsuario.trim()}" }
            }
            VisibilidadNombre.NOMBRE_COMPLETO -> {
                listOf(nombre.trim(), apellido.trim())
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                    .ifBlank { "@${nombreUsuario.trim()}" }
            }
        }
    }

    val iniciales: String
        get() {
            val base = nombre.trim().ifBlank { nombreUsuario.trim() }
            val segunda = apellido.trim()
            return buildString {
                if (base.isNotBlank()) append(base.first().uppercaseChar())
                if (segunda.isNotBlank()) append(segunda.first().uppercaseChar())
            }.ifBlank { "L" }
        }
}

data class TrofeoPublico(
    val id: Int = 0,
    val titulo: String = "",
    val rango: String = ""
)

/**
 * Proyección filtrada guardada en usuarios_publicos/{uid}.
 * Contiene únicamente los campos que el dueño autorizó mostrar.
 */
data class PerfilPublicoUsuario(
    val uid: String = "",
    val nombreVisible: String = "",
    val nombreUsuario: String = "",
    val fotoUrl: String = "",
    val edadVisible: Int? = null,
    val pais: String = "",
    val ciudad: String = "",
    val carrera: String = "",
    val institucion: String = "",
    val mostrarEstadisticas: Boolean = true,
    val nivelActual: Int = 0,
    val xpTotal: Int = 0,
    val tituloHeroe: String = "",
    val rachaDias: Int = 0,
    val misionesCompletadas: Int = 0,
    val totalMisiones: Int = 0,
    val asignaturas: List<String> = emptyList(),
    val trofeosObtenidos: List<TrofeoPublico> = emptyList(),
    val amigosUids: List<String> = emptyList(),
    val latitudAproximada: Double? = null,
    val longitudAproximada: Double? = null,
    val ubicacionActualizadaEn: Long = 0L,
    val marcoAvatarClave: String = ""
) {
    val etiquetaPrincipal: String
        get() = nombreVisible.trim()
            .ifBlank { if (nombreUsuario.isNotBlank()) "@$nombreUsuario" else "Aventurero" }

    val iniciales: String
        get() {
            val limpio = nombreVisible.removePrefix("@").trim()
                .ifBlank { nombreUsuario.trim() }
            val partes = limpio.split(" ").filter { it.isNotBlank() }
            return buildString {
                partes.firstOrNull()?.firstOrNull()?.let { append(it.uppercaseChar()) }
                if (partes.size > 1) {
                    partes[1].firstOrNull()?.let { append(it.uppercaseChar()) }
                }
            }.ifBlank { "L" }
        }

    val marcoAvatar: MarcoAvatarLore
        get() = MarcoAvatarLore.desdeClave(marcoAvatarClave)
}

data class UsuarioCercanoGremio(
    val perfil: PerfilPublicoUsuario,
    val distanciaMetros: Int
)

data class DatosRegistroLore(
    val nombreUsuario: String = "",
    val nombre: String = "",
    val apellido: String = "",
    val fechaNacimiento: String = "",
    val edad: Int = 0,
    val pais: String = "",
    val ciudad: String = "",
    val carrera: String = "",
    val institucion: String = "",
    val privacidad: PrivacidadPerfil = PrivacidadPerfil()
)

data class OfertaTiendaGremio(
    val id: String,
    val nombreEs: String,
    val nombreEn: String,
    val detalleEs: String,
    val detalleEn: String,
    val costo: Int,
    val escudosBonus: Int = 0,
    val llavesBonus: Int = 0,
    val xpBonus: Int = 0,
    val tituloDesbloqueado: String? = null
)

/**
 * Rota automáticamente 3 ofertas de la Tienda del Gremio cada 2 días.
 */
object CatalogoTiendaGremio {

    private val zonaChile: TimeZone = TimeZone.getTimeZone("America/Santiago")
    private const val MS_POR_DIA = 24L * 60L * 60L * 1000L
    private const val DIAS_POR_CICLO = 2L

    private val grupoDefensa = listOf(
        OfertaTiendaGremio(
            id = "escudo_racha",
            nombreEs = "Escudo de Racha",
            nombreEn = "Streak Shield",
            detalleEs = "Respalda tu racha de días consecutivos (+1 Escudo)",
            detalleEn = "Protects your consecutive day streak (+1 Shield)",
            costo = 350,
            escudosBonus = 1
        ),
        OfertaTiendaGremio(
            id = "amuleto_continuidad",
            nombreEs = "Amuleto de Continuidad",
            nombreEn = "Continuity Amulet",
            detalleEs = "Otorga +1 Escudo de Racha y +60 XP extra",
            detalleEn = "Grants +1 Streak Shield and +60 bonus XP",
            costo = 420,
            escudosBonus = 1,
            xpBonus = 60
        ),
        OfertaTiendaGremio(
            id = "sello_guardian",
            nombreEs = "Sello del Guardián",
            nombreEn = "Guardian's Seal",
            detalleEs = "Paquete defensivo con +2 Escudos de Racha",
            detalleEn = "Defensive pack with +2 Streak Shields",
            costo = 620,
            escudosBonus = 2
        )
    )

    private val grupoBotin = listOf(
        OfertaTiendaGremio(
            id = "llave_maestra",
            nombreEs = "Llave del Gremio",
            nombreEn = "Guild Key",
            detalleEs = "Añade +1 Llave para abrir el Cofre del Gremio",
            detalleEn = "Adds +1 Key to open the Guild Chest",
            costo = 280,
            llavesBonus = 1
        ),
        OfertaTiendaGremio(
            id = "pergamino_sabiduria",
            nombreEs = "Pergamino de Sabiduría",
            nombreEn = "Scroll of Wisdom",
            detalleEs = "Acredita +180 XP inmediatos a tu progreso",
            detalleEn = "Awards +180 instant XP to your progress",
            costo = 260,
            xpBonus = 180
        ),
        OfertaTiendaGremio(
            id = "reliquia_explorador",
            nombreEs = "Reliquia del Explorador",
            nombreEn = "Explorer's Relic",
            detalleEs = "Entrega +1 Llave de Cofre y +120 XP extra",
            detalleEn = "Grants +1 Chest Key and +120 bonus XP",
            costo = 450,
            llavesBonus = 1,
            xpBonus = 120
        )
    )

    private val grupoTitulos = listOf(
        OfertaTiendaGremio(
            id = "titulo_maestro_gremio",
            nombreEs = "Título: Maestro del Gremio",
            nombreEn = "Title: Guild Master",
            detalleEs = "Equipa rango de élite en tu perfil",
            detalleEn = "Equip an elite rank on your profile",
            costo = 600,
            tituloDesbloqueado = "Maestro del Gremio"
        ),
        OfertaTiendaGremio(
            id = "titulo_sabio_pergamino",
            nombreEs = "Título: Sabio del Pergamino",
            nombreEn = "Title: Sage of the Scroll",
            detalleEs = "Equipa el título de erudito en tu perfil",
            detalleEn = "Equip the scholar title on your profile",
            costo = 550,
            tituloDesbloqueado = "Sabio del Pergamino"
        ),
        OfertaTiendaGremio(
            id = "titulo_leyenda_academica",
            nombreEs = "Título: Leyenda Académica",
            nombreEn = "Title: Academic Legend",
            detalleEs = "Equipa el rango legendario de Lore",
            detalleEn = "Equip Lore's legendary rank",
            costo = 700,
            tituloDesbloqueado = "Leyenda Académica"
        )
    )

    fun obtenerOfertasActuales(ahoraMs: Long = System.currentTimeMillis()): List<OfertaTiendaGremio> {
        val offset = zonaChile.getOffset(ahoraMs)
        val diaLocal = (ahoraMs + offset) / MS_POR_DIA
        val ciclo = (diaLocal / DIAS_POR_CICLO).toInt().coerceAtLeast(0)

        return listOf(
            grupoDefensa[ciclo % grupoDefensa.size],
            grupoBotin[ciclo % grupoBotin.size],
            grupoTitulos[ciclo % grupoTitulos.size]
        )
    }

    fun textoRenovacion(esIngles: Boolean, ahoraMs: Long = System.currentTimeMillis()): String {
        val offset = zonaChile.getOffset(ahoraMs)
        val tiempoLocal = ahoraMs + offset
        val cicloMs = DIAS_POR_CICLO * MS_POR_DIA
        val restanteMs = (cicloMs - (tiempoLocal % cicloMs)).coerceAtLeast(60_000L)
        val horasTotales = restanteMs / (60L * 60L * 1000L)
        val dias = horasTotales / 24L
        val horas = horasTotales % 24L

        return if (esIngles) {
            if (dias > 0) "Refreshes in ${dias}d${horas}h" else "Refreshes in ${horas}h"
        } else {
            if (dias > 0) "Se renueva en ${dias}d${horas}h" else "Se renueva en ${horas}h"
        }
    }

    fun calcularEdadDesdeFecha(fechaTexto: String): Int? {
        val partes = fechaTexto.trim().split("-", "/")
        if (partes.size != 3) return null
        val dia = partes[0].toIntOrNull() ?: return null
        val mes = partes[1].toIntOrNull() ?: return null
        val anio = partes[2].toIntOrNull() ?: return null
        if (mes !in 1..12 || dia !in 1..31 || anio < 1920) return null

        val hoy = Calendar.getInstance(zonaChile)
        val anioHoy = hoy.get(Calendar.YEAR)
        val mesHoy = hoy.get(Calendar.MONTH) + 1
        val diaHoy = hoy.get(Calendar.DAY_OF_MONTH)
        if (anio > anioHoy) return null

        var edad = anioHoy - anio
        if (mesHoy < mes || (mesHoy == mes && diaHoy < dia)) {
            edad--
        }
        return edad.takeIf { it in 5..110 }
    }
}