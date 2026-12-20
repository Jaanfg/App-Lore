package com.jaanfg.lore.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

object OcrEscanerHelper {

    private val REGEX_SALTOS_EXTRA = Regex("\\n{3,}")

    tailrec fun Context.encontrarActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.encontrarActivity()
        else -> null
    }

    fun crearOpcionesEscaner(maxPaginas: Int = 10): GmsDocumentScannerOptions {
        return GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(true)
            .setPageLimit(maxPaginas.coerceIn(1, 20))
            .setResultFormats(
                GmsDocumentScannerOptions.RESULT_FORMAT_JPEG,
                GmsDocumentScannerOptions.RESULT_FORMAT_PDF
            )
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .build()
    }

    suspend fun extraerTextoDeImagenes(
        context: Context,
        uris: List<Uri>,
        onProgreso: (Int) -> Unit = {}
    ): Result<String> = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("No se capturaron páginas para leer."))
        }

        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            val fragmentos = mutableListOf<String>()
            val total = uris.size

            withContext(Dispatchers.Main) { onProgreso(5) }

            uris.forEachIndexed { idx, uri ->
                val imagen = InputImage.fromFilePath(context, uri)
                val resultado = recognizer.process(imagen).await()
                val textoPagina = limpiarTextoOcr(resultado.text)
                if (textoPagina.isNotBlank()) {
                    fragmentos.add(textoPagina)
                }
                val avance = 5 + (((idx + 1).toFloat() / total.toFloat()) * 95f).roundToInt()
                withContext(Dispatchers.Main) { onProgreso(avance.coerceIn(5, 100)) }
            }

            val combinado = fragmentos.joinToString("\n\n").trim()
            Result.success(combinado)
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "No se pudo reconocer el texto de las imágenes."))
        } finally {
            runCatching { recognizer.close() }
        }
    }

    suspend fun extraerTextoDePdfEscaneado(
        archivoPdf: File,
        maxPaginas: Int = 12,
        onProgreso: (Int) -> Unit = {}
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!archivoPdf.exists()) {
            return@withContext Result.failure(IllegalStateException("El archivo PDF no existe."))
        }

        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            val fragmentos = mutableListOf<String>()

            ParcelFileDescriptor.open(archivoPdf, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val paginasAProcesar = renderer.pageCount.coerceAtMost(maxPaginas)
                    if (paginasAProcesar <= 0) {
                        return@withContext Result.success("")
                    }

                    for (i in 0 until paginasAProcesar) {
                        val bitmap = renderer.openPage(i).use { pagina ->
                            val anchoBase = pagina.width.coerceAtLeast(1)
                            val altoBase = pagina.height.coerceAtLeast(1)
                            val escala = minOf(
                                1500f / anchoBase.toFloat(),
                                2100f / altoBase.toFloat()
                            ).coerceIn(0.6f, 2.0f)
                            val ancho = (anchoBase * escala).toInt().coerceAtLeast(1)
                            val alto = (altoBase * escala).toInt().coerceAtLeast(1)

                            Bitmap.createBitmap(ancho, alto, Bitmap.Config.ARGB_8888).also { bmp ->
                                Canvas(bmp).drawColor(Color.WHITE)
                                pagina.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            }
                        }

                        try {
                            val imagen = InputImage.fromBitmap(bitmap, 0)
                            val resultado = recognizer.process(imagen).await()
                            val textoPagina = limpiarTextoOcr(resultado.text)
                            if (textoPagina.isNotBlank()) {
                                fragmentos.add(textoPagina)
                            }
                        } finally {
                            bitmap.recycle()
                        }

                        val avance = (((i + 1).toFloat() / paginasAProcesar.toFloat()) * 100f).roundToInt()
                        withContext(Dispatchers.Main) { onProgreso(avance.coerceIn(1, 100)) }
                    }
                }
            }

            Result.success(fragmentos.joinToString("\n\n").trim())
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "No se pudo aplicar OCR al PDF escaneado."))
        } finally {
            runCatching { recognizer.close() }
        }
    }

    private fun limpiarTextoOcr(crudo: String): String {
        return crudo
            .replace("\r\n", "\n")
            .lines()
            .joinToString("\n") { it.trimEnd() }
            .replace(REGEX_SALTOS_EXTRA, "\n\n")
            .trim()
    }
}