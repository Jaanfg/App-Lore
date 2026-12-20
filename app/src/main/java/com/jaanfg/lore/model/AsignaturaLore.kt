package com.jaanfg.lore.model

import com.google.firebase.firestore.Exclude

data class AsignaturaLore(
    val id: String = "",
    val uidUsuario: String = "",
    val nombre: String = "",
    val codigo: String = "",
    val semestre: String = "",
    val profesor: String = "",
    val colorHex: Long = 0xFF5B3FD9L,
    val estado: String = ESTADO_CURSANDO, // "CURSANDO" o "CURSADA"
    val notaFinal: String = "",
    val syllabusNombre: String = "",
    val syllabusRutaLocal: String = "",
    val creadoEn: Long = 0L,
    val actualizadoEn: Long = 0L
) {
    companion object {
        const val ESTADO_CURSANDO = "CURSANDO"
        const val ESTADO_CURSADA = "CURSADA"
    }

    @get:Exclude
    val estaCursando: Boolean
        get() = estado != ESTADO_CURSADA

    @get:Exclude
    val tieneSyllabus: Boolean
        get() = syllabusNombre.isNotBlank()
}

data class PropuestaMisionSyllabus(
    val idTemporal: String,
    val titulo: String,
    val fechaEntrega: String, // Formato dd-M-yyyy
    val dificultad: String,   // "Bronce (Fácil)", "Plata (Media)", "Oro (Difícil)"
    val descripcion: String,
    val seleccionada: Boolean = true
)

object ColoresAsignatura {
    val paleta: List<Long> = listOf(
        0xFF5B3FD9L, // Púrpura real
        0xFF2463A6L, // Azul zafiro
        0xFF2E7D52L, // Verde bosque
        0xFFC2820AL, // Oro medieval
        0xFFC85312L, // Ámbar cobrizo
        0xFFC62828L, // Carmesí
        0xFF0E7C7BL, // Turquesa oscuro
        0xFF9C276BL  // Borgoña
    )
}