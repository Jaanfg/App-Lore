package com.jaanfg.lore.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.jaanfg.lore.model.DatosLoreWrapped
import com.jaanfg.lore.model.PaletaLoreWrapped
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object LoreWrappedGenerator {

    private const val ANCHO = 1080
    private const val ALTO = 1920

    suspend fun generarYCompartirWrapped(
        context: Context,
        datos: DatosLoreWrapped,
        paleta: PaletaLoreWrapped = PaletaLoreWrapped.PERGAMINO_CLASICO,
        esPro: Boolean = false
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val paletaEfectiva = if (esPro || !paleta.soloPro) {
                paleta
            } else {
                PaletaLoreWrapped.PERGAMINO_CLASICO
            }
            val bitmap = renderizarTarjeta9x16(
                datos = datos,
                paleta = paletaEfectiva,
                mostrarMarcaDeAgua = !esPro
            )
            val carpeta = File(context.cacheDir, "wrapped").apply { mkdirs() }
            val archivo = File(carpeta, "lore_wrapped_${System.currentTimeMillis()}.png")

            FileOutputStream(archivo).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            bitmap.recycle()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                archivo
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Mi resumen en Lore: Nivel ${datos.nivelActual} · ${datos.xpTotal} XP · Racha de ${datos.rachaDias} días 🔥"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(shareIntent, "Compartir Lore Wrapped").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            withContext(Dispatchers.Main) {
                context.startActivity(chooser)
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "No se pudo generar la tarjeta Lore Wrapped."))
        }
    }

    private fun renderizarTarjeta9x16(
        datos: DatosLoreWrapped,
        paleta: PaletaLoreWrapped,
        mostrarMarcaDeAgua: Boolean
    ): Bitmap {
        val bmp = Bitmap.createBitmap(ANCHO, ALTO, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val colorFondoSup = paleta.fondoSuperiorHex.toInt()
        val colorFondoInf = paleta.fondoInferiorHex.toInt()
        val colorTarjeta = paleta.tarjetaHex.toInt()
        val colorAcento = paleta.acentoHex.toInt()
        val colorTexto = paleta.textoPrincipalHex.toInt()
        val colorTextoSec = paleta.textoSecundarioHex.toInt()

        // 1. Fondo degradado según paleta seleccionada
        val paintFondo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, ANCHO.toFloat(), ALTO.toFloat(),
                intArrayOf(colorFondoSup, colorTarjeta, colorFondoInf),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, ANCHO.toFloat(), ALTO.toFloat(), paintFondo)

        // 2. Marco doble con color de acento
        val paintMarco = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorAcento
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawRoundRect(RectF(42f, 42f, ANCHO - 42f, ALTO - 42f), 46f, 46f, paintMarco)
        paintMarco.strokeWidth = 2f
        paintMarco.alpha = 110
        canvas.drawRoundRect(RectF(62f, 62f, ANCHO - 62f, ALTO - 62f), 38f, 38f, paintMarco)

        // 3. Encabezado LORE WRAPPED
        val paintMarca = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorAcento
            textSize = 44f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.22f
        }
        canvas.drawText("LORE WRAPPED", ANCHO / 2f, 175f, paintMarca)

        val paintSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorTextoSec
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val subEncabezado = if (!mostrarMarcaDeAgua) {
            "${datos.periodoTexto.uppercase()}  ·  ${paleta.tituloEs.uppercase()}"
        } else {
            datos.periodoTexto.uppercase()
        }
        canvas.drawText(subEncabezado, ANCHO / 2f, 228f, paintSub)

        // 4. Tarjeta del Héroe
        val paintCard = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorTarjeta
            style = Paint.Style.FILL
        }
        val paintBordeCard = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorAcento
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val rectHero = RectF(96f, 290f, ANCHO - 96f, 610f)
        canvas.drawRoundRect(rectHero, 36f, 36f, paintCard)
        canvas.drawRoundRect(rectHero, 36f, 36f, paintBordeCard)

        val paintNombre = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorTexto
            textSize = 56f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(datos.nombreHeroe.take(22), ANCHO / 2f, 400f, paintNombre)

        val paintUsuario = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorAcento
            textSize = 34f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val handle = if (datos.nombreUsuario.isNotBlank()) "@${datos.nombreUsuario} · ${datos.tituloHeroe}" else datos.tituloHeroe
        canvas.drawText(handle.take(36), ANCHO / 2f, 462f, paintUsuario)

        val paintDivision = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = datos.division.colorHex.toInt()
            textSize = 36f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("${datos.division.tituloEs.uppercase()}  ·  NIVEL ${datos.nivelActual}", ANCHO / 2f, 548f, paintDivision)

        // 5. Grilla 2x2 de métricas principales
        val metricas = listOf(
            Triple("${datos.xpTotal}", "XP ACUMULADA", colorAcento),
            Triple("${datos.rachaDias}d", "RACHA ACTIVA", Color.parseColor("#FF7043")),
            Triple("${datos.misionesCompletadas}/${datos.totalMisiones}", "MISIONES", Color.parseColor("#5CCB8A")),
            Triple("${datos.jefesDerrotados}", "JEFES VENCIDOS", Color.parseColor("#6BA8E8"))
        )

        val margenX = 96f
        val gap = 32f
        val anchoCaja = (ANCHO - margenX * 2 - gap) / 2f
        val altoCaja = 250f
        val inicioY = 670f

        metricas.forEachIndexed { idx, (valor, etiqueta, colorMetrica) ->
            val col = idx % 2
            val fila = idx / 2
            val left = margenX + col * (anchoCaja + gap)
            val top = inicioY + fila * (altoCaja + gap)
            val rect = RectF(left, top, left + anchoCaja, top + altoCaja)

            canvas.drawRoundRect(rect, 32f, 32f, paintCard)
            val bordeMetrica = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = colorMetrica
                style = Paint.Style.STROKE
                strokeWidth = 3f
                alpha = 185
            }
            canvas.drawRoundRect(rect, 32f, 32f, bordeMetrica)

            val paintValor = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = colorMetrica
                textSize = 72f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val paintEtiqueta = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = colorTextoSec
                textSize = 26f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(valor, rect.centerX(), rect.centerY() + 10f, paintValor)
            canvas.drawText(etiqueta, rect.centerX(), rect.centerY() + 72f, paintEtiqueta)
        }

        // 6. Ramo destacado y trofeos
        val rectPie = RectF(96f, 1240f, ANCHO - 96f, 1570f)
        canvas.drawRoundRect(rectPie, 32f, 32f, paintCard)
        canvas.drawRoundRect(rectPie, 32f, 32f, paintBordeCard)

        val paintLabelPie = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorAcento
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("ASIGNATURA DESTACADA", ANCHO / 2f, 1320f, paintLabelPie)

        val paintRamo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorTexto
            textSize = 46f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(datos.ramoDestacado.ifBlank { "Estudio Constante" }.take(28), ANCHO / 2f, 1395f, paintRamo)

        val paintTrofeos = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorTextoSec
            textSize = 32f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "Trofeos desbloqueados: ${datos.logrosObtenidos} / ${datos.totalLogros}",
            ANCHO / 2f,
            1495f,
            paintTrofeos
        )

        // 7. Marca de agua condicional (solo en plan Gratis) o cierre limpio (Lore Pro)
        if (mostrarMarcaDeAgua) {
            canvas.save()
            canvas.rotate(-24f, ANCHO / 2f, ALTO / 2f)
            val paintDiagonal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = colorTexto
                alpha = 26
                textSize = 112f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                letterSpacing = 0.25f
            }
            canvas.drawText("LORE FREE", ANCHO / 2f, ALTO / 2f + 40f, paintDiagonal)
            canvas.restore()

            val rectWatermark = RectF(210f, 1705f, ANCHO - 210f, 1795f)
            val paintBgWatermark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = colorAcento
                alpha = 38
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(rectWatermark, 26f, 26f, paintBgWatermark)
            canvas.drawRoundRect(rectWatermark, 26f, 26f, paintBordeCard)

            val paintWatermarkTxt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = colorAcento
                textSize = 27f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("Hecho con Lore · Plan Gratis", ANCHO / 2f, 1760f, paintWatermarkTxt)
        } else {
            val paintFooter = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = colorTextoSec
                alpha = 200
                textSize = 26f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                letterSpacing = 0.2f
            }
            canvas.drawText("LORE  ·  EL REINO DEL SABER", ANCHO / 2f, 1775f, paintFooter)
        }

        return bmp
    }
}