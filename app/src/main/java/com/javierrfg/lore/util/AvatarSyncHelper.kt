package com.javierrfg.lore.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.min

object AvatarSyncHelper {

    private const val PREFIJO_DATA_URI = "data:image/jpeg;base64,"
    private const val TAMANO_AVATAR_PX = 256
    private const val MAX_BYTES_JPEG = 45_000

    private val cacheBitmaps = LruCache<String, Bitmap>(32)

    fun resolverModeloAvatar(avatarModel: Any?): Any? {
        return when (avatarModel) {
            is String -> {
                val limpio = avatarModel.trim()
                when {
                    limpio.isBlank() -> null
                    limpio.startsWith("data:image", ignoreCase = true) -> decodificarDataUriABitmap(limpio)
                    limpio.startsWith("/") -> File(limpio).takeIf { it.exists() }
                    else -> limpio // Foto de cuenta Google (https://...)
                }
            }
            else -> avatarModel
        }
    }

    private fun decodificarDataUriABitmap(dataUri: String): Bitmap? {
        val clave = "${dataUri.hashCode()}_${dataUri.length}"
        cacheBitmaps.get(clave)?.let { return it }

        val bitmap = runCatching {
            val indiceComa = dataUri.indexOf(',')
            if (indiceComa < 0) return null
            val base64 = dataUri.substring(indiceComa + 1)
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()

        if (bitmap != null) {
            cacheBitmaps.put(clave, bitmap)
        }
        return bitmap
    }

    suspend fun comprimirUriADataUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        var bitmapDecodificado: Bitmap? = null
        var bitmapRotado: Bitmap? = null
        var bitmapCuadrado: Bitmap? = null
        var bitmapFinal: Bitmap? = null

        try {
            val opcionesBounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opcionesBounds)
            } ?: return@withContext null

            if (opcionesBounds.outWidth <= 0 || opcionesBounds.outHeight <= 0) return@withContext null

            val sampleSize = calcularInSampleSize(
                ancho = opcionesBounds.outWidth,
                alto = opcionesBounds.outHeight,
                objetivo = TAMANO_AVATAR_PX * 2
            )

            val opcionesDecode = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            bitmapDecodificado = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opcionesDecode)
            } ?: return@withContext null

            val grados = obtenerRotacionExif(context, uri)
            bitmapRotado = if (grados != 0f) {
                val matriz = Matrix().apply { postRotate(grados) }
                Bitmap.createBitmap(
                    bitmapDecodificado,
                    0,
                    0,
                    bitmapDecodificado.width,
                    bitmapDecodificado.height,
                    matriz,
                    true
                )
            } else {
                bitmapDecodificado
            }

            val lado = min(bitmapRotado.width, bitmapRotado.height)
            val offsetX = (bitmapRotado.width - lado) / 2
            val offsetY = (bitmapRotado.height - lado) / 2
            bitmapCuadrado = Bitmap.createBitmap(bitmapRotado, offsetX, offsetY, lado, lado)

            bitmapFinal = if (lado != TAMANO_AVATAR_PX) {
                Bitmap.createScaledBitmap(bitmapCuadrado, TAMANO_AVATAR_PX, TAMANO_AVATAR_PX, true)
            } else {
                bitmapCuadrado
            }

            val salida = ByteArrayOutputStream()
            var calidad = 82
            do {
                salida.reset()
                bitmapFinal.compress(Bitmap.CompressFormat.JPEG, calidad, salida)
                calidad -= 10
            } while (salida.size() > MAX_BYTES_JPEG && calidad >= 42)

            val bytes = salida.toByteArray()
            if (bytes.isEmpty()) return@withContext null

            val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            "$PREFIJO_DATA_URI$base64"
        } catch (_: Exception) {
            null
        } finally {
            if (bitmapFinal != null && bitmapFinal !== bitmapCuadrado) bitmapFinal.recycle()
            if (bitmapCuadrado != null && bitmapCuadrado !== bitmapRotado) bitmapCuadrado.recycle()
            if (bitmapRotado != null && bitmapRotado !== bitmapDecodificado) bitmapRotado.recycle()
            bitmapDecodificado?.recycle()
        }
    }

    private fun calcularInSampleSize(ancho: Int, alto: Int, objetivo: Int): Int {
        var sample = 1
        while ((ancho / sample) >= objetivo * 2 && (alto / sample) >= objetivo * 2) {
            sample *= 2
        }
        return sample
    }

    private fun obtenerRotacionExif(context: Context, uri: Uri): Float {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return 0f
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                when (ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)
    }
}