package com.jaanfg.lore.data.remote

import android.content.Context
import android.net.Uri
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.jaanfg.lore.BuildConfig
import com.jaanfg.lore.model.FuenteBibliografia
import com.jaanfg.lore.model.LibroReferencia
import com.jaanfg.lore.util.DocumentoImportadoGrimorio
import com.jaanfg.lore.util.GrimorioDocumentoHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/**
 * Cliente unificado de búsqueda bibliográfica (Combo 2):
 * - Google Books (libros ES/EN con portadas nítidas)
 * - OpenAlex (papers académicos + PDFs Open Access)
 * - Gutendex (Project Gutenberg: libros clásicos con descarga directa EPUB)
 *
 * Incluye descarga directa segura al lector local PDF/EPUB de Lore.
 */
object BibliotecaMultiFuenteClient {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", "LoreAndroidApp/1.0 (https://lore.jaanfg.dev; com.jaanfg.lore)")
                    .build()
                chain.proceed(req)
            }
            .build()
    }

    private val downloadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) LoreAndroidApp/1.0")
                    .build()
                chain.proceed(req)
            }
            .build()
    }

    val googleBooksKeyConfigurada: Boolean
        get() = BuildConfig.GOOGLE_BOOKS_API_KEY.isNotBlank()

    val openAlexKeyConfigurada: Boolean
        get() = BuildConfig.OPENALEX_API_KEY.isNotBlank()

    // =========================================================================
    // 1. GOOGLE BOOKS API (Libros universitarios y generales ES / EN)
    // =========================================================================
    suspend fun buscarGoogleBooks(
        consulta: String,
        limite: Int = 10,
        soloEbooksLibres: Boolean = false
    ): List<LibroReferencia> = withContext(Dispatchers.IO) {
        val key = BuildConfig.GOOGLE_BOOKS_API_KEY.trim()
        val qCodificada = URLEncoder.encode(consulta.trim(), "UTF-8")
        val filtroUrl = if (soloEbooksLibres) "&filter=free-ebooks" else ""
        val keyParam = if (key.isNotBlank()) "&key=${URLEncoder.encode(key, "UTF-8")}" else ""
        val url = "https://www.googleapis.com/books/v1/volumes?q=$qCodificada&maxResults=${limite.coerceIn(1, 20)}&printType=books$filtroUrl$keyParam"

        val body = ejecutarGetTexto(url) ?: return@withContext emptyList()
        val raiz = runCatching { JsonParser.parseString(body).asJsonObject }.getOrNull()
            ?: return@withContext emptyList()
        val items = raiz.getAsJsonArray("items") ?: return@withContext emptyList()

        items.mapNotNull { elem ->
            val obj = elem.asJsonObjectOrNull() ?: return@mapNotNull null
            val id = obj.stringO("id")
            val info = obj.getAsJsonObject("volumeInfo") ?: return@mapNotNull null
            val titulo = info.stringO("title")
            if (titulo.isBlank()) return@mapNotNull null

            val autores = info.getAsJsonArray("authors")
                ?.mapNotNull { it.asStringOrNull()?.trim() }
                ?.filter { it.isNotBlank() }
                .orEmpty()
            val autor = autores.take(2).joinToString(", ").ifBlank { "Autor desconocido" }

            val anio = Regex("\\d{4}").find(info.stringO("publishedDate"))?.value?.toIntOrNull()
            val editorial = info.stringO("publisher")
            val tema = info.getAsJsonArray("categories")
                ?.firstOrNull()?.asStringOrNull().orEmpty()

            val imageLinks = info.getAsJsonObject("imageLinks")
            val portadaRaw = imageLinks?.stringO("thumbnail").orEmpty()
                .ifBlank { imageLinks?.stringO("smallThumbnail").orEmpty() }
            val portadaHttps = portadaRaw
                .replace("http://", "https://", ignoreCase = true)
                .replace("&edge=curl", "", ignoreCase = true)

            val accessInfo = obj.getAsJsonObject("accessInfo")
            val webReader = accessInfo?.stringO("webReaderLink").orEmpty()
            val previewLink = info.stringO("previewLink").replace("http://", "https://", ignoreCase = true)
            val infoLink = info.stringO("infoLink").replace("http://", "https://", ignoreCase = true)
            val urlWeb = webReader.ifBlank { previewLink }.ifBlank { infoLink }

            val epubObj = accessInfo?.getAsJsonObject("epub")
            val pdfObj = accessInfo?.getAsJsonObject("pdf")
            val epubDownload = epubObj?.stringO("downloadLink").orEmpty()
            val pdfDownload = pdfObj?.stringO("downloadLink").orEmpty()

            val (urlDescarga, formatoDescarga) = when {
                epubDownload.isNotBlank() && !epubDownload.contains("acs", ignoreCase = true) ->
                    epubDownload.replace("http://", "https://") to GrimorioDocumentoHelper.TIPO_EPUB
                pdfDownload.isNotBlank() && !pdfDownload.contains("acs", ignoreCase = true) ->
                    pdfDownload.replace("http://", "https://") to GrimorioDocumentoHelper.TIPO_PDF
                else -> "" to ""
            }

            LibroReferencia(
                claveApi = "gbooks:$id",
                titulo = titulo,
                autor = autor,
                anioPublicacion = anio,
                temaPrincipal = tema,
                fuente = FuenteBibliografia.GOOGLE_BOOKS.clave,
                urlPortadaDirecta = portadaHttps,
                urlWebDirecta = urlWeb,
                urlDescargaDirecta = urlDescarga,
                formatoDescarga = formatoDescarga,
                editorialORevista = editorial
            )
        }
    }

    // =========================================================================
    // 2. OPENALEX API (Papers académicos, tesis y PDFs Open Access)
    // =========================================================================
    suspend fun buscarOpenAlex(
        consulta: String,
        limite: Int = 10,
        soloPdfAbierto: Boolean = false
    ): List<LibroReferencia> = withContext(Dispatchers.IO) {
        val qCodificada = URLEncoder.encode(consulta.trim(), "UTF-8")
        val key = BuildConfig.OPENALEX_API_KEY.trim()
        val filtroOa = if (soloPdfAbierto) "&filter=is_oa:true" else ""
        val keyParam = if (key.isNotBlank()) "&api_key=${URLEncoder.encode(key, "UTF-8")}" else ""
        val url = "https://api.openalex.org/works?search=$qCodificada&per-page=${limite.coerceIn(1, 20)}$filtroOa&mailto=lore.app@jaanfg.dev$keyParam"

        val body = ejecutarGetTexto(url) ?: return@withContext emptyList()
        val raiz = runCatching { JsonParser.parseString(body).asJsonObject }.getOrNull()
            ?: return@withContext emptyList()
        val results = raiz.getAsJsonArray("results") ?: return@withContext emptyList()

        results.mapNotNull { elem ->
            val obj = elem.asJsonObjectOrNull() ?: return@mapNotNull null
            val id = obj.stringO("id")
            val titulo = obj.stringO("display_name").ifBlank { obj.stringO("title") }
            if (titulo.isBlank()) return@mapNotNull null

            val anio = obj.get("publication_year")?.takeIf { !it.isJsonNull }?.asInt
            val doi = obj.stringO("doi")

            val autores = obj.getAsJsonArray("authorships")
                ?.mapNotNull { authorship ->
                    authorship.asJsonObjectOrNull()
                        ?.getAsJsonObject("author")
                        ?.stringO("display_name")
                        ?.takeIf { it.isNotBlank() }
                }
                .orEmpty()
            val autor = when {
                autores.isEmpty() -> "Autor académico"
                autores.size <= 2 -> autores.joinToString(", ")
                else -> "${autores[0]} et al."
            }

            val bestOa = obj.getAsJsonObject("best_oa_location")
            val primaryLoc = obj.getAsJsonObject("primary_location")
            val openAccess = obj.getAsJsonObject("open_access")

            val revista = primaryLoc?.getAsJsonObject("source")?.stringO("display_name").orEmpty()
                .ifBlank { bestOa?.getAsJsonObject("source")?.stringO("display_name").orEmpty() }

            val pdfUrl = bestOa?.stringO("pdf_url").orEmpty()
                .ifBlank { primaryLoc?.stringO("pdf_url").orEmpty() }
                .ifBlank {
                    openAccess?.stringO("oa_url").orEmpty()
                        .takeIf { it.contains(".pdf", ignoreCase = true) }
                        .orEmpty()
                }
                .replace("http://", "https://", ignoreCase = true)

            val landingUrl = bestOa?.stringO("landing_page_url").orEmpty()
                .ifBlank { primaryLoc?.stringO("landing_page_url").orEmpty() }
                .ifBlank { doi }
                .ifBlank { openAccess?.stringO("oa_url").orEmpty() }
                .ifBlank { id }
                .replace("http://", "https://", ignoreCase = true)

            LibroReferencia(
                claveApi = id.ifBlank { "openalex:${titulo.hashCode()}" },
                titulo = titulo,
                autor = autor,
                anioPublicacion = anio,
                temaPrincipal = revista,
                fuente = FuenteBibliografia.OPENALEX.clave,
                urlPortadaDirecta = "",
                urlWebDirecta = landingUrl,
                urlDescargaDirecta = pdfUrl,
                formatoDescarga = if (pdfUrl.isNotBlank()) GrimorioDocumentoHelper.TIPO_PDF else "",
                editorialORevista = revista
            )
        }
    }

    // =========================================================================
    // 3. GUTENDEX API (Project Gutenberg — EPUBs gratuitos descargables)
    // =========================================================================
    suspend fun buscarGutendex(
        consulta: String,
        limite: Int = 10
    ): List<LibroReferencia> = withContext(Dispatchers.IO) {
        val qCodificada = URLEncoder.encode(consulta.trim(), "UTF-8")
        val url = "https://gutendex.com/books/?search=$qCodificada"

        val body = ejecutarGetTexto(url) ?: return@withContext emptyList()
        val raiz = runCatching { JsonParser.parseString(body).asJsonObject }.getOrNull()
            ?: return@withContext emptyList()
        val results = raiz.getAsJsonArray("results") ?: return@withContext emptyList()

        results.take(limite.coerceIn(1, 20)).mapNotNull { elem ->
            val obj = elem.asJsonObjectOrNull() ?: return@mapNotNull null
            val id = obj.get("id")?.takeIf { !it.isJsonNull }?.asInt ?: return@mapNotNull null
            val titulo = obj.stringO("title")
            if (titulo.isBlank()) return@mapNotNull null

            val autores = obj.getAsJsonArray("authors")
                ?.mapNotNull { autorElem ->
                    val raw = autorElem.asJsonObjectOrNull()?.stringO("name").orEmpty()
                    if (raw.isBlank()) null else normalizarNombreGutenberg(raw)
                }
                .orEmpty()
            val autor = autores.take(2).joinToString(", ").ifBlank { "Dominio público" }

            val formats = obj.getAsJsonObject("formats")
            val portada = buscarFormatoPrefijo(formats, "image/jpeg")
                .ifBlank { buscarFormatoPrefijo(formats, "image/png") }
                .replace("http://", "https://", ignoreCase = true)

            val epubUrl = buscarFormatoPrefijo(formats, "application/epub+zip")
                .replace("http://", "https://", ignoreCase = true)

            val htmlUrl = buscarFormatoPrefijo(formats, "text/html")
                .ifBlank { "https://www.gutenberg.org/ebooks/$id" }
                .replace("http://", "https://", ignoreCase = true)

            val tema = obj.getAsJsonArray("subjects")
                ?.firstOrNull()?.asStringOrNull().orEmpty()

            LibroReferencia(
                claveApi = "gutenberg:$id",
                titulo = titulo,
                autor = autor,
                anioPublicacion = null,
                temaPrincipal = tema,
                fuente = FuenteBibliografia.GUTENDEX.clave,
                urlPortadaDirecta = portada,
                urlWebDirecta = htmlUrl,
                urlDescargaDirecta = epubUrl,
                formatoDescarga = if (epubUrl.isNotBlank()) GrimorioDocumentoHelper.TIPO_EPUB else "",
                editorialORevista = "Project Gutenberg"
            )
        }
    }

    // =========================================================================
    // DESCARGA DIRECTA DE EPUB / PDF AL LECTOR LOCAL DE LORE
    // =========================================================================
    suspend fun descargarEImportarALector(
        context: Context,
        uid: String,
        libro: LibroReferencia,
        onProgreso: (Int) -> Unit = {}
    ): Result<DocumentoImportadoGrimorio> = withContext(Dispatchers.IO) {
        val url = libro.urlDescargaDirecta.trim()
        val formato = libro.formatoDescarga.uppercase(Locale.ROOT)
        if (url.isBlank() || (formato != GrimorioDocumentoHelper.TIPO_PDF && formato != GrimorioDocumentoHelper.TIPO_EPUB)) {
            return@withContext Result.failure(
                Exception("Este recurso no tiene descarga directa PDF/EPUB. Ábrelo en Vista previa.")
            )
        }

        val extension = if (formato == GrimorioDocumentoHelper.TIPO_PDF) "pdf" else "epub"
        val nombreBase = libro.titulo
            .replace(Regex("[^\\p{L}\\p{N}\\s_-]"), "")
            .trim()
            .replace(Regex("\\s+"), "_")
            .take(42)
            .ifBlank { "Documento_Lore" }

        val tempFile = File(context.cacheDir, "${nombreBase}_${System.currentTimeMillis()}.$extension")

        try {
            withContext(Dispatchers.Main) { onProgreso(5) }
            val request = Request.Builder().url(url).get().build()

            downloadClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        Exception("El servidor no permitió la descarga directa (HTTP ${response.code}). Puedes abrirlo en Vista previa.")
                    )
                }

                val contentType = response.header("Content-Type").orEmpty().lowercase(Locale.ROOT)
                if (contentType.contains("text/html")) {
                    return@withContext Result.failure(
                        Exception("Este enlace abre una página web en vez del archivo directo. Usa \"Vista previa\" para leerlo.")
                    )
                }

                val body = response.body
                    ?: return@withContext Result.failure(Exception("Respuesta vacía al descargar el archivo."))

                val totalBytes = body.contentLength()
                var copiados = 0L
                var ultimoPct = 5

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var leidos: Int
                        while (input.read(buffer).also { leidos = it } != -1) {
                            output.write(buffer, 0, leidos)
                            copiados += leidos
                            if (copiados > 45L * 1024L * 1024L) {
                                return@withContext Result.failure(
                                    Exception("El archivo supera los 45 MB permitidos para descarga directa.")
                                )
                            }
                            val pct = if (totalBytes > 0L) {
                                (5 + ((copiados.toFloat() / totalBytes.toFloat()) * 65f).roundToInt()).coerceIn(5, 70)
                            } else {
                                (ultimoPct + 2).coerceAtMost(65)
                            }
                            if (pct != ultimoPct) {
                                ultimoPct = pct
                                withContext(Dispatchers.Main) { onProgreso(pct) }
                            }
                        }
                    }
                }
            }

            // Verifica firma mínima de archivo para descartar páginas HTML encubiertas
            if (!tempFile.exists() || tempFile.length() < 512L) {
                return@withContext Result.failure(
                    Exception("El archivo descargado está incompleto. Ábrelo en Vista previa.")
                )
            }
            val cabecera = ByteArray(4)
            tempFile.inputStream().use { it.read(cabecera) }
            val firmaValida = if (formato == GrimorioDocumentoHelper.TIPO_PDF) {
                cabecera[0] == '%'.code.toByte() &&
                        cabecera[1] == 'P'.code.toByte() &&
                        cabecera[2] == 'D'.code.toByte() &&
                        cabecera[3] == 'F'.code.toByte()
            } else {
                // EPUB es un archivo ZIP ("PK")
                cabecera[0] == 'P'.code.toByte() && cabecera[1] == 'K'.code.toByte()
            }
            if (!firmaValida) {
                return@withContext Result.failure(
                    Exception("El origen devolvió una página web en lugar de un $formato directo. Ábrelo en Vista previa.")
                )
            }

            // Importa mediante el helper oficial del Grimorio (copia segura + portada + conteo de páginas)
            val importado = GrimorioDocumentoHelper.importarDocumentoDesdeUri(
                context = context,
                uid = uid,
                uri = Uri.fromFile(tempFile),
                onProgreso = { pctImport ->
                    val combinado = (70 + (pctImport * 0.30f).roundToInt()).coerceIn(70, 100)
                    onProgreso(combinado)
                }
            )
            importado.map { doc ->
                doc.copy(
                    nombreVisible = "${libro.titulo.take(48)}.$extension",
                    tituloSugerido = libro.titulo
                )
            }
        } catch (e: Exception) {
            Result.failure(
                Exception(e.localizedMessage ?: "No se pudo descargar el archivo al lector.")
            )
        } finally {
            runCatching { if (tempFile.exists()) tempFile.delete() }
        }
    }

    private fun ejecutarGetTexto(url: String): String? {
        return runCatching {
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                resp.body?.string()?.takeIf { it.isNotBlank() }
            }
        }.getOrNull()
    }

    private fun buscarFormatoPrefijo(formats: JsonObject?, prefijo: String): String {
        if (formats == null) return ""
        for ((clave, valor) in formats.entrySet()) {
            if (clave.startsWith(prefijo, ignoreCase = true)) {
                val url = valor.asStringOrNull().orEmpty().trim()
                if (url.startsWith("http", ignoreCase = true) && !url.endsWith(".zip", ignoreCase = true)) {
                    return url
                }
            }
        }
        return ""
    }

    private fun normalizarNombreGutenberg(raw: String): String {
        val partes = raw.split(",").map { it.trim() }.filter { it.isNotBlank() }
        return if (partes.size == 2) "${partes[1]} ${partes[0]}" else raw.trim()
    }

    private fun JsonElement.asJsonObjectOrNull(): JsonObject? =
        if (isJsonObject) asJsonObject else null

    private fun JsonElement.asStringOrNull(): String? =
        if (isJsonPrimitive) runCatching { asString }.getOrNull() else null

    private fun JsonObject.stringO(clave: String): String =
        get(clave)?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString?.trim().orEmpty()
}