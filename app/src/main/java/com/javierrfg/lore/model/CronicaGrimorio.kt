package com.javierrfg.lore.model

import com.google.firebase.firestore.Exclude

/**
 * Representa un libro devuelto por la API externa de Open Library.
 */
data class LibroReferencia(
    val claveApi: String = "",
    val titulo: String = "",
    val autor: String = "Autor desconocido",
    val anioPublicacion: Int? = null,
    val temaPrincipal: String = "",
    val coverId: Int? = null,
    val iaId: String = "",
    val accesoEbook: String = ""
) {
    @get:Exclude
    val urlPortada: String
        get() = if (coverId != null && coverId > 0) {
            "https://covers.openlibrary.org/b/id/$coverId-M.jpg"
        } else {
            ""
        }

    @get:Exclude
    val esLecturaLibre: Boolean
        get() = accesoEbook.equals("public", ignoreCase = true) && iaId.isNotBlank()

    @get:Exclude
    val esPrestamoWeb: Boolean
        get() = accesoEbook.equals("borrowable", ignoreCase = true) && iaId.isNotBlank()

    @get:Exclude
    val tieneLecturaOnline: Boolean
        get() = esLecturaLibre || esPrestamoWeb

    @get:Exclude
    val urlLecturaOnline: String
        get() = if (tieneLecturaOnline) "https://archive.org/details/$iaId" else ""

    @get:Exclude
    val urlOpenLibrary: String
        get() = if (claveApi.isNotBlank()) {
            val ruta = if (claveApi.startsWith("/")) claveApi else "/$claveApi"
            "https://openlibrary.org$ruta"
        } else {
            ""
        }
}

/**
 * Vincula los datos del estudiante, el libro real obtenido de la API,
 * las coordenadas capturadas con el GPS y el documento PDF/EPUB adjunto.
 */
data class CronicaGrimorio(
    val id: String = "",
    val uidUsuario: String = "",
    val titulo: String = "",
    val asignatura: String = "",
    val notas: String = "",
    val nombreSantuario: String = "",
    // Vínculo con la API externa (Open Library)
    val libroClaveApi: String = "",
    val libroTitulo: String = "",
    val libroAutor: String = "",
    val libroAnio: Int? = null,
    val libroCoverId: Int? = null,
    val libroIaId: String = "",
    val libroAccesoEbook: String = "",
    // Vínculo con el hardware GPS
    val latitud: Double? = null,
    val longitud: Double? = null,
    // Documento local PDF o EPUB y progreso de lectura
    val documentoNombre: String = "",
    val documentoTipo: String = "", // "PDF" o "EPUB"
    val documentoRutaLocal: String = "",
    val progresoLecturaActual: Int = 0, // Índice 0-based (página o capítulo)
    val progresoLecturaTotal: Int = 0,
    // Trazabilidad temporal
    val fechaCreacion: Long = 0L,
    val fechaActualizacion: Long = 0L
) {
    @get:Exclude
    val tieneDocumentoAdjunto: Boolean
        get() = documentoRutaLocal.isNotBlank() && documentoTipo.isNotBlank()

    @get:Exclude
    val tieneUbicacionGps: Boolean
        get() = latitud != null && longitud != null

    @get:Exclude
    val porcentajeLectura: Float
        get() = if (progresoLecturaTotal <= 0) {
            0f
        } else {
            ((progresoLecturaActual + 1).toFloat() / progresoLecturaTotal.toFloat()).coerceIn(0f, 1f)
        }

    @get:Exclude
    val urlOpenLibrary: String
        get() = if (libroClaveApi.isNotBlank()) {
            val ruta = if (libroClaveApi.startsWith("/")) libroClaveApi else "/$libroClaveApi"
            "https://openlibrary.org$ruta"
        } else {
            ""
        }

    @get:Exclude
    val urlPortadaLibro: String
        get() = if (libroCoverId != null && libroCoverId > 0) {
            "https://covers.openlibrary.org/b/id/$libroCoverId-M.jpg"
        } else {
            ""
        }

    @get:Exclude
    val esLecturaLibre: Boolean
        get() = libroAccesoEbook.equals("public", ignoreCase = true) && libroIaId.isNotBlank()

    @get:Exclude
    val esPrestamoWeb: Boolean
        get() = libroAccesoEbook.equals("borrowable", ignoreCase = true) && libroIaId.isNotBlank()

    @get:Exclude
    val tieneLecturaOnline: Boolean
        get() = esLecturaLibre || esPrestamoWeb

    @get:Exclude
    val urlLecturaOnline: String
        get() = if (tieneLecturaOnline) "https://archive.org/details/$libroIaId" else ""
}