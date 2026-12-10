package com.javierrfg.lore.model

/**
 * Representa un libro real devuelto por la API externa de Open Library.
 */
data class LibroReferencia(
    val claveApi: String = "",
    val titulo: String = "",
    val autor: String = "Autor desconocido",
    val anioPublicacion: Int? = null,
    val temaPrincipal: String = ""
)

/**
 * Vincula los datos del estudiante, el libro real obtenido de la API
 * y las coordenadas capturadas con el GPS.
 */

data class CronicaGrimorio(
    val id: String = "",
    val uidUsuario: String = "",
    val titulo: String = "",
    val asignatura: String = "",
    val notas: String = "",
    val nombreSantuario: String = "",
    // Vinculo con la API externa (Open Library)
    val libroClaveApi: String = "",
    val libroTitulo: String = "",
    val libroAutor: String = "",
    val libroAnio: Int? = null,
    // Vinculo con el hardware GPS
    val latitud: Double? = null,
    val longitud: Double? = null,
    // Trazabilidad temporal
    val fechaCreacion: Long = 0L,
    val fechaActualizacion: Long = 0L
)