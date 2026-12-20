package com.jaanfg.lore.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.util.LruCache
import android.util.Xml
import androidx.core.text.HtmlCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.Closeable
import java.io.File
import java.io.FileOutputStream
import java.net.URLDecoder
import java.util.Locale
import java.util.zip.ZipFile
import kotlin.math.roundToInt

data class DocumentoImportadoGrimorio(
    val rutaLocal: String,
    val nombreVisible: String,
    val tipo: String, // "PDF" o "EPUB"
    val totalUnidades: Int,
    val tituloSugerido: String = ""
)

data class CapituloEpub(
    val indice: Int,
    val titulo: String,
    val contenido: String
)

data class LibroEpubCargado(
    val tituloLibro: String,
    val autorLibro: String = "",
    val portadaBitmap: Bitmap? = null,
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

    private val cachePortadasLocales = object : LruCache<String, Bitmap>(28) {}

    private val REGEX_HEAD = Regex("(?is)<head[^>]*>.*?</head>")
    private val REGEX_STYLE = Regex("(?is)<style[^>]*>.*?</style>")
    private val REGEX_SCRIPT = Regex("(?is)<script[^>]*>.*?</script>")
    private val REGEX_TITLE = Regex("(?is)<title[^>]*>(.*?)</title>")
    private val REGEX_ENCABEZADO = Regex("(?is)<h[1-3][^>]*>(.*?)</h[1-3]>")
    private val REGEX_IMG_SRC = Regex("(?is)<(?:img|image)[^>]+(?:src|href)\\s*=\\s*[\"']([^\"']+)[\"']")
    private val REGEX_SALTOS_EXTRA = Regex("\\n{3,}")

    private fun archivoPortadaPara(rutaDocumento: String): File = File("$rutaDocumento.cover.jpg")

    suspend fun importarDocumentoDesdeUri(
        context: Context,
        uid: String,
        uri: Uri,
        onProgreso: (Int) -> Unit = {}
    ): Result<DocumentoImportadoGrimorio> = withContext(Dispatchers.IO) {
        var ultimoReportado = -1
        suspend fun reportar(porcentaje: Int) {
            val seguro = porcentaje.coerceIn(0, 100)
            if (seguro != ultimoReportado) {
                ultimoReportado = seguro
                withContext(Dispatchers.Main) { onProgreso(seguro) }
            }
        }

        try {
            reportar(2)
            val infoArchivo = obtenerNombreYTamanoArchivo(context, uri)
            val nombreOriginal = infoArchivo.first
            val tamanoTotalBytes = infoArchivo.second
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

            // Copia por bloques reportando avance real de 5% a 70%
            var bytesCopiados = 0L
            val buffer = ByteArray(16 * 1024)
            input.use { entrada ->
                archivoDestino.outputStream().use { salida ->
                    while (true) {
                        val leidos = entrada.read(buffer)
                        if (leidos == -1) break
                        salida.write(buffer, 0, leidos)
                        bytesCopiados += leidos
                        val avanceCopia = if (tamanoTotalBytes > 0L) {
                            5 + ((bytesCopiados.toFloat() / tamanoTotalBytes.toFloat()) * 65f).roundToInt()
                        } else {
                            (10 + (bytesCopiados / (128 * 1024L)).toInt() * 5).coerceAtMost(68)
                        }
                        reportar(avanceCopia.coerceIn(5, 70))
                    }
                }
            }

            if (!archivoDestino.exists() || archivoDestino.length() == 0L) {
                archivoDestino.delete()
                return@withContext Result.failure(
                    IllegalStateException("El archivo seleccionado está vacío.")
                )
            }

            reportar(74)

            var tituloSugerido = nombreOriginal.substringBeforeLast('.').ifBlank { nombreOriginal }
            val totalUnidades = when (tipo) {
                TIPO_PDF -> {
                    generarYGuardarPortadaPdf(archivoDestino)
                    reportar(88)
                    contarPaginasPdf(archivoDestino)
                }
                TIPO_EPUB -> {
                    val resultadoEpub = leerEpub(archivoDestino) { p ->
                        val escalado = 74 + ((p / 100f) * 24f).roundToInt()
                        onProgreso(escalado.coerceIn(74, 98))
                    }
                    val epub = resultadoEpub.getOrNull()
                    if (epub != null) {
                        if (epub.tituloLibro.isNotBlank()) tituloSugerido = epub.tituloLibro
                        val totalCaracteres = epub.capitulos.sumOf { it.contenido.length }
                        val estimadoHojas = (totalCaracteres / 1100).coerceAtLeast(epub.capitulos.size)
                        estimadoHojas + if (epub.portadaBitmap != null) 1 else 0
                    } else {
                        0
                    }
                }
                else -> 0
            }

            if (totalUnidades <= 0) {
                eliminarArchivoLocal(archivoDestino.absolutePath)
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

            reportar(100)

            Result.success(
                DocumentoImportadoGrimorio(
                    rutaLocal = archivoDestino.absolutePath,
                    nombreVisible = nombreFinal,
                    tipo = tipo,
                    totalUnidades = totalUnidades,
                    tituloSugerido = tituloSugerido
                )
            )
        } catch (e: Exception) {
            Result.failure(
                Exception(e.localizedMessage ?: "No se pudo importar el documento.")
            )
        }
    }

    suspend fun obtenerPortadaDocumento(
        rutaLocal: String,
        tipo: String
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (rutaLocal.isBlank()) return@withContext null
        cachePortadasLocales.get(rutaLocal)?.let { return@withContext it }

        val archivoPortada = archivoPortadaPara(rutaLocal)
        if (archivoPortada.exists() && archivoPortada.length() > 0L) {
            val decodificada = runCatching { BitmapFactory.decodeFile(archivoPortada.absolutePath) }.getOrNull()
            if (decodificada != null) {
                cachePortadasLocales.put(rutaLocal, decodificada)
                return@withContext decodificada
            }
        }

        val archivoDoc = File(rutaLocal)
        if (!archivoDoc.exists()) return@withContext null

        val generada = when (tipo.uppercase(Locale.ROOT)) {
            TIPO_PDF -> generarYGuardarPortadaPdf(archivoDoc)
            TIPO_EPUB -> extraerYGuardarPortadaEpubSolo(archivoDoc)
            else -> null
        }

        if (generada != null) {
            cachePortadasLocales.put(rutaLocal, generada)
        }
        generada
    }

    fun existeArchivoLocal(ruta: String): Boolean {
        return ruta.isNotBlank() && File(ruta).exists()
    }

    fun eliminarArchivoLocal(ruta: String) {
        if (ruta.isBlank()) return
        cachePortadasLocales.remove(ruta)
        runCatching {
            val archivo = File(ruta)
            if (archivo.exists()) archivo.delete()
            val portada = archivoPortadaPara(ruta)
            if (portada.exists()) portada.delete()
        }
    }

    suspend fun abrirSesionPdf(
        ruta: String,
        onProgreso: (Int) -> Unit = {}
    ): Result<SesionPdfGrimorio> = withContext(Dispatchers.IO) {
        try {
            withContext(Dispatchers.Main) { onProgreso(20) }
            val archivo = File(ruta)
            if (!archivo.exists()) {
                return@withContext Result.failure(IllegalStateException("El archivo PDF ya no existe en este dispositivo."))
            }
            withContext(Dispatchers.Main) { onProgreso(60) }
            val sesion = SesionPdfGrimorio(archivo)
            withContext(Dispatchers.Main) { onProgreso(100) }
            Result.success(sesion)
        } catch (e: Exception) {
            Result.failure(Exception("No se pudo abrir el PDF: ${e.localizedMessage ?: "archivo no compatible"}"))
        }
    }

    suspend fun leerEpub(
        archivo: File,
        onProgreso: (Int) -> Unit = {}
    ): Result<LibroEpubCargado> = withContext(Dispatchers.IO) {
        var ultimoReportado = -1
        suspend fun reportar(porcentaje: Int) {
            val seguro = porcentaje.coerceIn(0, 100)
            if (seguro != ultimoReportado) {
                ultimoReportado = seguro
                withContext(Dispatchers.Main) { onProgreso(seguro) }
            }
        }

        try {
            reportar(4)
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
                reportar(12)

                val rutaOpf = obtenerRutaOpfDesdeContainer(zip, mapaEntradas)
                var tituloLibro = archivo.nameWithoutExtension
                var autorLibro = ""
                var rutaPortada: String? = null
                val rutasOrdenadas = mutableListOf<String>()

                if (!rutaOpf.isNullOrBlank()) {
                    val infoOpf = parsearOpf(zip, mapaEntradas, rutaOpf)
                    if (infoOpf.titulo.isNotBlank()) tituloLibro = infoOpf.titulo
                    if (infoOpf.autor.isNotBlank()) autorLibro = infoOpf.autor
                    rutaPortada = infoOpf.rutaPortada
                    rutasOrdenadas.addAll(infoOpf.rutasCapitulos)
                }

                // Respaldo si el spine no entregó capítulos
                if (rutasOrdenadas.isEmpty()) {
                    val htmls = mapaEntradas.keys
                        .filter { ruta ->
                            val lower = ruta.lowercase(Locale.ROOT)
                            lower.endsWith(".xhtml") || lower.endsWith(".html") || lower.endsWith(".htm")
                        }
                        .sorted()
                    rutasOrdenadas.addAll(htmls)
                }

                // Intenta detectar la portada también desde el primer XHTML si no estaba en OPF
                val rutasUnicas = rutasOrdenadas.distinct()
                if (rutaPortada.isNullOrBlank() && rutasUnicas.isNotEmpty()) {
                    rutaPortada = buscarImagenPortadaEnPrimerHtml(zip, mapaEntradas, rutasUnicas.first())
                }

                val portadaBitmap = rutaPortada?.let { ruta ->
                    decodificarYGuardarPortadaDesdeZip(zip, mapaEntradas, ruta, archivo.absolutePath)
                } ?: cachePortadasLocales.get(archivo.absolutePath)
                reportar(20)

                val totalRutas = rutasUnicas.size.coerceAtLeast(1)
                val capitulos = mutableListOf<CapituloEpub>()
                rutasUnicas.forEachIndexed { idx, rutaRelativa ->
                    val nombreReal = resolverEntradaZip(mapaEntradas, rutaRelativa)
                    val entrada = nombreReal?.let { zip.getEntry(it) }
                    if (entrada != null) {
                        val html = zip.getInputStream(entrada).bufferedReader(Charsets.UTF_8).use { it.readText() }
                        val textoLimpio = convertirHtmlATextoPlano(html)
                        if (textoLimpio.isNotBlank()) {
                            val numero = capitulos.size + 1
                            val tituloCap = extraerTituloCapitulo(html)
                                .ifBlank { "Capítulo $numero" }
                            capitulos.add(
                                CapituloEpub(
                                    indice = capitulos.size,
                                    titulo = tituloCap,
                                    contenido = textoLimpio
                                )
                            )
                        }
                    }
                    val avance = 20 + (((idx + 1).toFloat() / totalRutas.toFloat()) * 76f).roundToInt()
                    reportar(avance.coerceIn(20, 96))
                }

                if (capitulos.isEmpty()) {
                    return@withContext Result.failure(
                        IllegalStateException("El EPUB no contiene texto legible.")
                    )
                }

                reportar(100)
                Result.success(
                    LibroEpubCargado(
                        tituloLibro = tituloLibro,
                        autorLibro = autorLibro,
                        portadaBitmap = portadaBitmap,
                        capitulos = capitulos
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(Exception("No se pudo abrir el EPUB: ${e.localizedMessage ?: "formato no compatible"}"))
        }
    }

    private fun generarYGuardarPortadaPdf(archivo: File): Bitmap? {
        return runCatching {
            ParcelFileDescriptor.open(archivo, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (renderer.pageCount <= 0) return@runCatching null
                    renderer.openPage(0).use { pagina ->
                        val anchoBase = pagina.width.coerceAtLeast(1)
                        val altoBase = pagina.height.coerceAtLeast(1)
                        val escala = (420f / anchoBase.toFloat()).coerceIn(0.35f, 1.5f)
                        val ancho = (anchoBase * escala).toInt().coerceAtLeast(1)
                        val alto = (altoBase * escala).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(ancho, alto, Bitmap.Config.ARGB_8888)
                        Canvas(bitmap).drawColor(Color.WHITE)
                        pagina.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        guardarPortadaEnDisco(archivo.absolutePath, bitmap)
                        cachePortadasLocales.put(archivo.absolutePath, bitmap)
                        bitmap
                    }
                }
            }
        }.getOrNull()
    }

    private fun extraerYGuardarPortadaEpubSolo(archivo: File): Bitmap? {
        return runCatching {
            ZipFile(archivo).use { zip ->
                val mapaEntradas = linkedMapOf<String, String>()
                val enumeracion = zip.entries()
                while (enumeracion.hasMoreElements()) {
                    val entrada = enumeracion.nextElement()
                    if (!entrada.isDirectory) {
                        mapaEntradas[normalizarRutaZip(entrada.name)] = entrada.name
                    }
                }
                val rutaOpf = obtenerRutaOpfDesdeContainer(zip, mapaEntradas)
                val infoOpf = rutaOpf?.let { parsearOpf(zip, mapaEntradas, it) }
                val rutaPortada = infoOpf?.rutaPortada
                    ?: infoOpf?.rutasCapitulos?.firstOrNull()?.let { buscarImagenPortadaEnPrimerHtml(zip, mapaEntradas, it) }
                    ?: mapaEntradas.keys.firstOrNull { key ->
                        val l = key.lowercase(Locale.ROOT)
                        (l.contains("cover") || l.contains("portada")) && esRutaImagen(l)
                    }
                rutaPortada?.let { decodificarYGuardarPortadaDesdeZip(zip, mapaEntradas, it, archivo.absolutePath) }
            }
        }.getOrNull()
    }

    private fun decodificarYGuardarPortadaDesdeZip(
        zip: ZipFile,
        mapaEntradas: Map<String, String>,
        rutaImagen: String,
        rutaDocLocal: String
    ): Bitmap? {
        val nombreReal = resolverEntradaZip(mapaEntradas, rutaImagen) ?: return null
        val entrada = zip.getEntry(nombreReal) ?: return null
        return runCatching {
            val bytes = zip.getInputStream(entrada).use { it.readBytes() }
            if (bytes.isEmpty()) return@runCatching null

            val opcionesMedida = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opcionesMedida)
            val maxDim = maxOf(opcionesMedida.outWidth, opcionesMedida.outHeight)
            var sampleSize = 1
            while (maxDim / sampleSize > 900) {
                sampleSize *= 2
            }

            val opcionesFinal = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opcionesFinal) ?: return@runCatching null
            guardarPortadaEnDisco(rutaDocLocal, bitmap)
            cachePortadasLocales.put(rutaDocLocal, bitmap)
            bitmap
        }.getOrNull()
    }

    private fun guardarPortadaEnDisco(rutaDocLocal: String, bitmap: Bitmap) {
        runCatching {
            val destino = archivoPortadaPara(rutaDocLocal)
            FileOutputStream(destino).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
        }
    }

    private fun buscarImagenPortadaEnPrimerHtml(
        zip: ZipFile,
        mapaEntradas: Map<String, String>,
        rutaPrimerHtml: String
    ): String? {
        val nombreReal = resolverEntradaZip(mapaEntradas, rutaPrimerHtml) ?: return null
        val entrada = zip.getEntry(nombreReal) ?: return null
        val html = runCatching {
            zip.getInputStream(entrada).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrNull() ?: return null

        val match = REGEX_IMG_SRC.find(html)?.groupValues?.getOrNull(1) ?: return null
        val dirBase = rutaPrimerHtml.substringBeforeLast('/', "")
        val rutaResuelta = combinarRutaRelativa(dirBase, match.substringBefore('#'))
        return if (esRutaImagen(rutaResuelta.lowercase(Locale.ROOT))) rutaResuelta else null
    }

    private fun esRutaImagen(rutaLower: String): Boolean {
        return rutaLower.endsWith(".jpg") ||
                rutaLower.endsWith(".jpeg") ||
                rutaLower.endsWith(".png") ||
                rutaLower.endsWith(".webp")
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

    private fun obtenerNombreYTamanoArchivo(context: Context, uri: Uri): Pair<String, Long> {
        var nombre = ""
        var tamano = -1L
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val colNombre = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (colNombre >= 0) nombre = cursor.getString(colNombre).orEmpty().trim()
                    val colTamano = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (colTamano >= 0 && !cursor.isNull(colTamano)) {
                        tamano = cursor.getLong(colTamano)
                    }
                }
            }
        }
        val nombreFinal = nombre.ifBlank {
            uri.lastPathSegment?.substringAfterLast('/')?.trim().orEmpty()
        }
        return nombreFinal to tamano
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

    private data class ItemManifestOpf(
        val id: String,
        val href: String,
        val mediaType: String,
        val properties: String
    )

    private data class DatosOpf(
        val titulo: String,
        val autor: String,
        val rutaPortada: String?,
        val rutasCapitulos: List<String>
    )

    private fun parsearOpf(
        zip: ZipFile,
        mapaEntradas: Map<String, String>,
        rutaOpf: String
    ): DatosOpf {
        val nombreRealOpf = resolverEntradaZip(mapaEntradas, rutaOpf)
            ?: return DatosOpf("", "", null, emptyList())
        val entrada = zip.getEntry(nombreRealOpf)
            ?: return DatosOpf("", "", null, emptyList())
        val directorioBase = rutaOpf.substringBeforeLast('/', "")

        var titulo = ""
        var autor = ""
        var metaCoverId = ""
        val manifest = linkedMapOf<String, ItemManifestOpf>()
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
                            tag == "dc:creator" || tag == "creator" -> {
                                if (autor.isBlank()) {
                                    autor = runCatching { parser.nextText().trim() }.getOrDefault("")
                                }
                            }
                            tag == "meta" -> {
                                val nameAttr = parser.getAttributeValue(null, "name").orEmpty()
                                val contentAttr = parser.getAttributeValue(null, "content").orEmpty()
                                if (nameAttr.equals("cover", ignoreCase = true) && contentAttr.isNotBlank()) {
                                    metaCoverId = contentAttr
                                }
                            }
                            tag == "item" -> {
                                val id = parser.getAttributeValue(null, "id").orEmpty()
                                val href = parser.getAttributeValue(null, "href").orEmpty()
                                val mediaType = parser.getAttributeValue(null, "media-type").orEmpty()
                                val properties = parser.getAttributeValue(null, "properties").orEmpty()
                                if (id.isNotBlank() && href.isNotBlank()) {
                                    manifest[id] = ItemManifestOpf(id, href, mediaType, properties)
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

        // Busca la portada en orden de confiabilidad EPUB 3 -> EPUB 2 -> heurística
        val itemPortada = manifest.values.firstOrNull {
            it.properties.contains("cover-image", ignoreCase = true)
        } ?: manifest[metaCoverId]?.takeIf {
            it.mediaType.startsWith("image/", ignoreCase = true) || esRutaImagen(it.href.lowercase(Locale.ROOT))
        } ?: manifest.values.firstOrNull { item ->
            val esImagen = item.mediaType.startsWith("image/", ignoreCase = true) ||
                    esRutaImagen(item.href.lowercase(Locale.ROOT))
            esImagen && (item.id.contains("cover", ignoreCase = true) ||
                    item.href.contains("cover", ignoreCase = true) ||
                    item.href.contains("portada", ignoreCase = true))
        }

        val rutaPortada = itemPortada?.let {
            combinarRutaRelativa(directorioBase, it.href.substringBefore('#'))
        }

        val rutas = spineIds.mapNotNull { id ->
            val item = manifest[id] ?: return@mapNotNull null
            val hrefSinAncla = item.href.substringBefore('#')
            val lower = hrefSinAncla.lowercase(Locale.ROOT)
            val esHtml = item.mediaType.contains("html", ignoreCase = true) ||
                    lower.endsWith(".xhtml") || lower.endsWith(".html") || lower.endsWith(".htm")
            if (!esHtml) return@mapNotNull null
            combinarRutaRelativa(directorioBase, hrefSinAncla)
        }

        return DatosOpf(
            titulo = titulo,
            autor = autor,
            rutaPortada = rutaPortada,
            rutasCapitulos = rutas
        )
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