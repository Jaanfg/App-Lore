package com.jaanfg.lore.model

import com.google.firebase.firestore.Exclude

enum class FiltroBibliografia(
    val etiquetaEs: String,
    val etiquetaEn: String
) {
    TODO("Todo", "All"),
    LIBROS("Libros", "Books"),
    PAPERS("Papers", "Papers"),
    EPUB_GRATIS("EPUB gratis", "Free EPUB")
}

enum class FuenteBibliografia(
    val clave: String,
    val etiquetaEs: String,
    val etiquetaEn: String
) {
    GOOGLE_BOOKS("GOOGLE_BOOKS", "Google Books", "Google Books"),
    OPENALEX("OPENALEX", "Paper · OpenAlex", "Paper · OpenAlex"),
    GUTENDEX("GUTENDEX", "EPUB gratis", "Free EPUB"),
    OPEN_LIBRARY("OPEN_LIBRARY", "Open Library", "Open Library");

    companion object {
        fun desdeClave(clave: String): FuenteBibliografia {
            return entries.firstOrNull { it.clave.equals(clave, ignoreCase = true) }
                ?: OPEN_LIBRARY
        }
    }
}

/**
 * Representa un libro, paper académico o EPUB gratuito devuelto por el buscador multi-fuente
 * (Google Books, OpenAlex, Gutendex y respaldo Open Library).
 */
data class LibroReferencia(
    val claveApi: String = "",
    val titulo: String = "",
    val autor: String = "Autor desconocido",
    val anioPublicacion: Int? = null,
    val temaPrincipal: String = "",
    val coverId: Int? = null,
    val iaId: String = "",
    val accesoEbook: String = "",
    // Campos multi-fuente (Combo 2)
    val fuente: String = FuenteBibliografia.OPEN_LIBRARY.clave,
    val urlPortadaDirecta: String = "",
    val urlWebDirecta: String = "",
    val urlDescargaDirecta: String = "",
    val formatoDescarga: String = "", // "EPUB" o "PDF"
    val editorialORevista: String = ""
) {
    @get:Exclude
    val fuenteEnum: FuenteBibliografia
        get() = FuenteBibliografia.desdeClave(fuente)

    @get:Exclude
    val urlPortada: String
        get() = when {
            urlPortadaDirecta.isNotBlank() -> urlPortadaDirecta
            coverId != null && coverId > 0 -> "https://covers.openlibrary.org/b/id/$coverId-M.jpg"
            else -> ""
        }

    @get:Exclude
    val tieneDescargaDirecta: Boolean
        get() = urlDescargaDirecta.isNotBlank() && formatoDescarga.isNotBlank()

    @get:Exclude
    val esLecturaLibre: Boolean
        get() = tieneDescargaDirecta ||
                (accesoEbook.equals("public", ignoreCase = true) && iaId.isNotBlank())

    @get:Exclude
    val esPrestamoWeb: Boolean
        get() = accesoEbook.equals("borrowable", ignoreCase = true) && iaId.isNotBlank()

    @get:Exclude
    val tieneLecturaOnline: Boolean
        get() = esLecturaLibre || esPrestamoWeb || urlWebDirecta.isNotBlank()

    @get:Exclude
    val urlLecturaOnline: String
        get() = when {
            urlWebDirecta.isNotBlank() -> urlWebDirecta
            (esLecturaLibre || esPrestamoWeb) && iaId.isNotBlank() -> "https://archive.org/details/$iaId"
            else -> ""
        }

    @get:Exclude
    val urlOpenLibrary: String
        get() = when {
            urlWebDirecta.isNotBlank() -> urlWebDirecta
            claveApi.startsWith("http", ignoreCase = true) -> claveApi
            claveApi.isNotBlank() -> {
                val ruta = if (claveApi.startsWith("/")) claveApi else "/$claveApi"
                "https://openlibrary.org$ruta"
            }
            else -> ""
        }

    @get:Exclude
    val urlVistaWeb: String
        get() = urlWebDirecta
            .ifBlank { urlLecturaOnline }
            .ifBlank { urlOpenLibrary }
}

/**
 * Vincula los datos del estudiante, la referencia bibliográfica (Google Books / OpenAlex /
 * Gutendex / Open Library), las coordenadas GPS y el documento PDF/EPUB adjunto.
 */
data class CronicaGrimorio(
    val id: String = "",
    val uidUsuario: String = "",
    val titulo: String = "",
    val asignatura: String = "",
    val notas: String = "",
    val nombreSantuario: String = "",
    // Vínculo con APIs bibliográficas
    val libroClaveApi: String = "",
    val libroTitulo: String = "",
    val libroAutor: String = "",
    val libroAnio: Int? = null,
    val libroCoverId: Int? = null,
    val libroIaId: String = "",
    val libroAccesoEbook: String = "",
    val libroFuente: String = "",
    val libroUrlPortada: String = "",
    val libroUrlWeb: String = "",
    val libroUrlDescarga: String = "",
    val libroFormatoDescarga: String = "",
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
    val fuenteLibroEnum: FuenteBibliografia
        get() = FuenteBibliografia.desdeClave(libroFuente)

    @get:Exclude
    val porcentajeLectura: Float
        get() = if (progresoLecturaTotal <= 0) {
            0f
        } else {
            ((progresoLecturaActual + 1).toFloat() / progresoLecturaTotal.toFloat()).coerceIn(0f, 1f)
        }

    @get:Exclude
    val urlOpenLibrary: String
        get() = when {
            libroUrlWeb.isNotBlank() -> libroUrlWeb
            libroClaveApi.startsWith("http", ignoreCase = true) -> libroClaveApi
            libroClaveApi.isNotBlank() -> {
                val ruta = if (libroClaveApi.startsWith("/")) libroClaveApi else "/$libroClaveApi"
                "https://openlibrary.org$ruta"
            }
            else -> ""
        }

    @get:Exclude
    val urlPortadaLibro: String
        get() = when {
            libroUrlPortada.isNotBlank() -> libroUrlPortada
            libroCoverId != null && libroCoverId > 0 -> "https://covers.openlibrary.org/b/id/$libroCoverId-M.jpg"
            else -> ""
        }

    @get:Exclude
    val esLecturaLibre: Boolean
        get() = libroUrlDescarga.isNotBlank() ||
                (libroAccesoEbook.equals("public", ignoreCase = true) && libroIaId.isNotBlank())

    @get:Exclude
    val esPrestamoWeb: Boolean
        get() = libroAccesoEbook.equals("borrowable", ignoreCase = true) && libroIaId.isNotBlank()

    @get:Exclude
    val tieneLecturaOnline: Boolean
        get() = esLecturaLibre || esPrestamoWeb || libroUrlWeb.isNotBlank()

    @get:Exclude
    val urlLecturaOnline: String
        get() = when {
            libroUrlWeb.isNotBlank() -> libroUrlWeb
            (esLecturaLibre || esPrestamoWeb) && libroIaId.isNotBlank() -> "https://archive.org/details/$libroIaId"
            else -> ""
        }
}