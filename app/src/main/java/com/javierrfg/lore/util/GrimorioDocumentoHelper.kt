package com.javierrfg.lore.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.util.Xml
import androidx.core.text.HtmlCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.Closeable
import java.io.File
import java.net.URLDecoder
import java.util.Locale
import java.util.zip.ZipFile

data class DocumentoImportadoGrimorio(
    val rutaLocal: String,
    val nombreVisible: String,
    val tipo: String, // "PDF" o "EPUB"
    val totalUnidades: Int
)

data class CapituloEpub(
    val indice: Int,
    val titulo: String,
    val contenido: String
)

data class LibroEpubCargado(
    val tituloLibro: String,
    val capitulos: List<CapituloEpub>
)

class SesionPdfGrimorio(archivo: File) : Closeable {
    private val mutex = Mutex()
    private val descriptor: ParcelFileDescriptor =
        ParcelFileDescriptor.open(archivo, ParcelFileDescriptor.MODE_READ_ONLY)
    private val renderer: PdfRenderer = PdfRenderer(descriptor)

    val totalPaginas: Int
        get() = renderer.pageCount

    suspend fun renderizarPagina(indice: Int): Bitmap? = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (indice !in 0 until renderer.pageCount) return@withLock null
            renderer.openPage(indice).use { pagina ->
                val anchoBase = pagina.width.coerceAtLeast(1)
                val altoBase = pagina.height.coerceAtLeast(1)
                val escala = minOf(
                    1600f / anchoBase.toFloat(),
                    2400f / altoBase.toFloat()
                ).coerceIn(0.5f, 2.5f)
                val ancho = (anchoBase * escala).toInt().coerceAtLeast(1)
                val alto = (altoBase * escala).toInt().coerceAtLeast(1)

                val bitmap = Bitmap.createBitmap(ancho, alto, Bitmap.Config.ARGB_8888)
                Canvas(bitmap).drawColor(Color.WHITE)
                pagina.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bitmap
            }
        }
    }

    override fun close() {
        runCatching { renderer.close() }
        runCatching { descriptor.close() }
    }
}

object GrimorioDocumentoHelper {

    const val TIPO_PDF = "PDF"
    const val TIPO_EPUB = "EPUB"

    private val REGEX_HEAD = Regex("(?is)<head[^>]*>.*?</head>")
    private val REGEX_STYLE = Regex("(?is)<style[^>]*>.*?</style>")
    private val REGEX_SCRIPT = Regex("(?is)<script[^>]*>.*?</script>")
    private val REGEX_TITLE = Regex("(?is)<title[^>]*>(.*?)</title>")
    private val REGEX_ENCABEZADO = Regex("(?is)<h[1-3][^>]*>(.*?)</h[1-3]>")
    private val REGEX_SALTOS_EXTRA = Regex("\\n{3,}")

    suspend fun importarDocumentoDesdeUri(
        context: Context,
        uid: String,
        uri: Uri
    ): Result<DocumentoImportadoGrimorio> = withContext(Dispatchers.IO) {
        try {
            val nombreOriginal = obtenerNombreArchivo(context, uri)
            val mime = context.contentResolver.getType(uri).orEmpty().lowercase(Locale.ROOT)
            val tipo = detectarTipoDocumento(nombreOriginal, mime)
                ?: return@withContext Result.failure(
                    IllegalArgumentException("Solo se admiten archivos PDF o EPUB.")
                )

            val uidSeguro = uid.ifBlank { "local" }.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val carpeta = File(context.filesDir, "grimorio_docs/$uidSeguro").apply { mkdirs() }
            val extension = if (tipo == TIPO_PDF) "pdf" else "epub"
            val archivoDestino = File(carpeta, "doc_${System.currentTimeMillis()}.$extension")

            val input = context.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(
                    IllegalStateException("No se pudo abrir el archivo seleccionado.")
                )

            input.use { entrada ->
                archivoDestino.outputStream().use { salida ->
                    entrada.copyTo(salida)
                }
            }

            if (!archivoDestino.exists() || archivoDestino.length() == 0L) {
                archivoDestino.delete()
                return@withContext Result.failure(
                    IllegalStateException("El archivo seleccionado está vacío.")
                )
            }

            val totalUnidades = when (tipo) {
                TIPO_PDF -> contarPaginasPdf(archivoDestino)
                TIPO_EPUB -> leerEpub(archivoDestino).getOrNull()?.capitulos?.size ?: 0
                else -> 0
            }

            if (totalUnidades <= 0) {
                archivoDestino.delete()
                return@withContext Result.failure(
                    IllegalStateException(
                        if (tipo == TIPO_PDF) {
                            "No se pudo leer el PDF (puede estar dañado)."
                        } else {
                            "No se pudo leer el contenido del archivo EPUB."
                        }
                    )
                )
            }

            val nombreFinal = nombreOriginal.ifBlank {
                if (tipo == TIPO_PDF) "Documento.pdf" else "Libro.epub"
            }

            Result.success(
                DocumentoImportadoGrimorio(
                    rutaLocal = archivoDestino.absolutePath,
                    nombreVisible = nombreFinal,
                    tipo = tipo,
                    totalUnidades = totalUnidades
                )
            )
        } catch (e: Exception) {
            Result.failure(
                Exception(e.localizedMessage ?: "No se pudo importar el documento.")
            )
        }
    }

    fun existeArchivoLocal(ruta: String): Boolean {
        return ruta.isNotBlank() && File(ruta).exists()
    }

    fun eliminarArchivoLocal(ruta: String) {
        if (ruta.isBlank()) return
        runCatching {
            val archivo = File(ruta)
            if (archivo.exists()) archivo.delete()
        }
    }

    suspend fun abrirSesionPdf(ruta: String): Result<SesionPdfGrimorio> = withContext(Dispatchers.IO) {
        try {
            val archivo = File(ruta)
            if (!archivo.exists()) {
                return@withContext Result.failure(IllegalStateException("El archivo PDF ya no existe en este dispositivo."))
            }
            Result.success(SesionPdfGrimorio(archivo))
        } catch (e: Exception) {
            Result.failure(Exception("No se pudo abrir el PDF: ${e.localizedMessage ?: "archivo no compatible"}"))
        }
    }

    suspend fun leerEpub(archivo: File): Result<LibroEpubCargado> = withContext(Dispatchers.IO) {
        try {
            if (!archivo.exists()) {
                return@withContext Result.failure(IllegalStateException("El archivo EPUB ya no existe en este dispositivo."))
            }

            ZipFile(archivo).use { zip ->
                val mapaEntradas = linkedMapOf<String, String>()
                val enumeracion = zip.entries()
                while (enumeracion.hasMoreElements()) {
                    val entrada = enumeracion.nextElement()
                    if (!entrada.isDirectory) {
                        val normalizada = normalizarRutaZip(entrada.name)
                        mapaEntradas[normalizada] = entrada.name
                    }
                }

                val rutaOpf = obtenerRutaOpfDesdeContainer(zip, mapaEntradas)
                var tituloLibro = archivo.nameWithoutExtension
                val rutasOrdenadas = mutableListOf<String>()

                if (!rutaOpf.isNullOrBlank()) {
                    val infoOpf = parsearOpf(zip, mapaEntradas, rutaOpf)
                    if (infoOpf.titulo.isNotBlank()) tituloLibro = infoOpf.titulo
                    rutasOrdenadas.addAll(infoOpf.rutasCapitulos)
                }

                // Respaldo
                if (rutasOrdenadas.isEmpty()) {
                    val htmls = mapaEntradas.keys
                        .filter { ruta ->
                            val lower = ruta.lowercase(Locale.ROOT)
                            lower.endsWith(".xhtml") || lower.endsWith(".html") || lower.endsWith(".htm")
                        }
                        .sorted()
                    rutasOrdenadas.addAll(htmls)
                }

                val capitulos = mutableListOf<CapituloEpub>()
                rutasOrdenadas.distinct().forEach { rutaRelativa ->
                    val nombreReal = resolverEntradaZip(mapaEntradas, rutaRelativa) ?: return@forEach
                    val entrada = zip.getEntry(nombreReal) ?: return@forEach
                    val html = zip.getInputStream(entrada).bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val textoLimpio = convertirHtmlATextoPlano(html)
                    if (textoLimpio.isNotBlank()) {
                        val numero = capitulos.size + 1
                        val tituloCap = extraerTituloCapitulo(html)
                            .ifBlank { "Sección $numero" }
                        capitulos.add(
                            CapituloEpub(
                                indice = capitulos.size,
                                titulo = tituloCap,
                                contenido = textoLimpio
                            )
                        )
                    }
                }

                if (capitulos.isEmpty()) {
                    return@withContext Result.failure(
                        IllegalStateException("El EPUB no contiene texto legible (o solo contener imágenes).")
                    )
                }

                Result.success(
                    LibroEpubCargado(
                        tituloLibro = tituloLibro,
                        capitulos = capitulos
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(Exception("No se pudo abrir el EPUB: ${e.localizedMessage ?: "formato no compatible"}"))
        }
    }

    private fun contarPaginasPdf(archivo: File): Int {
        return runCatching {
            ParcelFileDescriptor.open(archivo, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer -> renderer.pageCount }
            }
        }.getOrDefault(0)
    }

    private fun detectarTipoDocumento(nombre: String, mime: String): String? {
        val nombreLower = nombre.lowercase(Locale.ROOT)
        return when {
            mime == "application/pdf" || nombreLower.endsWith(".pdf") -> TIPO_PDF
            mime == "application/epub+zip" || mime.contains("epub") || nombreLower.endsWith(".epub") -> TIPO_EPUB
            else -> null
        }
    }

    private fun obtenerNombreArchivo(context: Context, uri: Uri): String {
        val desdeCursor = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val col = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (col >= 0) cursor.getString(col) else null
                } else {
                    null
                }
            }
        }.getOrNull()

        return desdeCursor?.trim()?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.trim().orEmpty()
    }

    private fun obtenerRutaOpfDesdeContainer(
        zip: ZipFile,
        mapaEntradas: Map<String, String>
    ): String? {
        val nombreContainer = resolverEntradaZip(mapaEntradas, "META-INF/container.xml")
            ?: return mapaEntradas.keys.firstOrNull { it.endsWith(".opf", ignoreCase = true) }

        val entrada = zip.getEntry(nombreContainer) ?: return null
        return runCatching {
            zip.getInputStream(entrada).use { stream ->
                val parser = Xml.newPullParser()
                parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                parser.setInput(stream, null)
                var evento = parser.eventType
                while (evento != XmlPullParser.END_DOCUMENT) {
                    if (evento == XmlPullParser.START_TAG && parser.name.equals("rootfile", ignoreCase = true)) {
                        val fullPath = parser.getAttributeValue(null, "full-path")
                        if (!fullPath.isNullOrBlank()) return@runCatching normalizarRutaZip(fullPath)
                    }
                    evento = parser.next()
                }
                null
            }
        }.getOrNull() ?: mapaEntradas.keys.firstOrNull { it.endsWith(".opf", ignoreCase = true) }
    }

    private data class DatosOpf(
        val titulo: String,
        val rutasCapitulos: List<String>
    )

    private fun parsearOpf(
        zip: ZipFile,
        mapaEntradas: Map<String, String>,
        rutaOpf: String
    ): DatosOpf {
        val nombreRealOpf = resolverEntradaZip(mapaEntradas, rutaOpf) ?: return DatosOpf("", emptyList())
        val entrada = zip.getEntry(nombreRealOpf) ?: return DatosOpf("", emptyList())
        val directorioBase = rutaOpf.substringBeforeLast('/', "")

        var titulo = ""
        val manifest = linkedMapOf<String, Pair<String, String>>() // id -> (href, mediaType)
        val spineIds = mutableListOf<String>()

        runCatching {
            zip.getInputStream(entrada).use { stream ->
                val parser = Xml.newPullParser()
                parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                parser.setInput(stream, null)
                var evento = parser.eventType
                while (evento != XmlPullParser.END_DOCUMENT) {
                    if (evento == XmlPullParser.START_TAG) {
                        val tag = parser.name.lowercase(Locale.ROOT)
                        when {
                            tag == "dc:title" || tag == "title" -> {
                                if (titulo.isBlank()) {
                                    titulo = runCatching { parser.nextText().trim() }.getOrDefault("")
                                }
                            }
                            tag == "item" -> {
                                val id = parser.getAttributeValue(null, "id").orEmpty()
                                val href = parser.getAttributeValue(null, "href").orEmpty()
                                val mediaType = parser.getAttributeValue(null, "media-type").orEmpty()
                                if (id.isNotBlank() && href.isNotBlank()) {
                                    manifest[id] = href to mediaType
                                }
                            }
                            tag == "itemref" -> {
                                val idref = parser.getAttributeValue(null, "idref").orEmpty()
                                if (idref.isNotBlank()) spineIds.add(idref)
                            }
                        }
                    }
                    evento = parser.next()
                }
            }
        }

        val rutas = spineIds.mapNotNull { id ->
            val (href, mediaType) = manifest[id] ?: return@mapNotNull null
            val hrefSinAncla = href.substringBefore('#')
            val lower = hrefSinAncla.lowercase(Locale.ROOT)
            val esHtml = mediaType.contains("html", ignoreCase = true) ||
                    lower.endsWith(".xhtml") || lower.endsWith(".html") || lower.endsWith(".htm")
            if (!esHtml) return@mapNotNull null
            combinarRutaRelativa(directorioBase, hrefSinAncla)
        }

        return DatosOpf(titulo = titulo, rutasCapitulos = rutas)
    }

    private fun combinarRutaRelativa(baseDir: String, href: String): String {
        val decodificada = runCatching { URLDecoder.decode(href, "UTF-8") }.getOrDefault(href)
        val combinada = if (baseDir.isBlank()) decodificada else "$baseDir/$decodificada"
        return normalizarRutaZip(combinada)
    }

    private fun normalizarRutaZip(ruta: String): String {
        val segmentos = mutableListOf<String>()
        ruta.replace('\\', '/').split('/').forEach { parte ->
            when (parte) {
                "", "." -> Unit
                ".." -> if (segmentos.isNotEmpty()) segmentos.removeAt(segmentos.lastIndex)
                else -> segmentos.add(parte)
            }
        }
        return segmentos.joinToString("/")
    }

    private fun resolverEntradaZip(mapaEntradas: Map<String, String>, rutaObjetivo: String): String? {
        val normalizada = normalizarRutaZip(rutaObjetivo)
        mapaEntradas[normalizada]?.let { return it }
        return mapaEntradas.entries.firstOrNull { it.key.equals(normalizada, ignoreCase = true) }?.value
    }

    private fun extraerTituloCapitulo(html: String): String {
        val bruto = REGEX_ENCABEZADO.find(html)?.groupValues?.getOrNull(1)
            ?: REGEX_TITLE.find(html)?.groupValues?.getOrNull(1)
            ?: return ""
        val limpio = HtmlCompat.fromHtml(bruto, HtmlCompat.FROM_HTML_MODE_LEGACY)
            .toString()
            .replace(Regex("\\s+"), " ")
            .trim()
        return limpio.take(70)
    }

    private fun convertirHtmlATextoPlano(html: String): String {
        val sinCabecera = html
            .replace(REGEX_HEAD, "")
            .replace(REGEX_STYLE, "")
            .replace(REGEX_SCRIPT, "")

        val texto = HtmlCompat.fromHtml(sinCabecera, HtmlCompat.FROM_HTML_MODE_LEGACY)
            .toString()
            .replace('\u00A0', ' ')
            .replace('\uFFFC', ' ')
            .lines()
            .joinToString("\n") { it.trimEnd() }
            .replace(REGEX_SALTOS_EXTRA, "\n\n")
            .trim()

        return texto
    }
}