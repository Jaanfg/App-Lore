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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object LoreWrappedGenerator {

    private const val ANCHO = 1080
    private const val ALTO = 1920

    suspend fun generarYCompartirWrapped(
        context: Context,
        datos: DatosLoreWrapped
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val bitmap = renderizarTarjeta9x16(datos)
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

    private fun renderizarTarjeta9x16(datos: DatosLoreWrapped): Bitmap {
        val bmp = Bitmap.createBitmap(ANCHO, ALTO, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // 1. Fondo degradado púrpura noche medieval
        val paintFondo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, ANCHO.toFloat(), ALTO.toFloat(),
                intArrayOf(
                    Color.parseColor("#140E2B"),
                    Color.parseColor("#24174F"),
                    Color.parseColor("#181033")
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, ANCHO.toFloat(), ALTO.toFloat(), paintFondo)

        // 2. Marco doble dorado
        val paintOro = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E8B931")
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawRoundRect(RectF(42f, 42f, ANCHO - 42f, ALTO - 42f), 46f, 46f, paintOro)
        paintOro.strokeWidth = 2f
        paintOro.alpha = 110
        canvas.drawRoundRect(RectF(62f, 62f, ANCHO - 62f, ALTO - 62f), 38f, 38f, paintOro)

        // 3. Encabezado LORE WRAPPED
        val paintMarca = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E8B931")
            textSize = 44f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.22f
        }
        canvas.drawText("LORE WRAPPED", ANCHO / 2f, 175f, paintMarca)

        val paintSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D4CAEC")
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(datos.periodoTexto.uppercase(), ANCHO / 2f, 228f, paintSub)

        // 4. Tarjeta del Héroe
        val paintCard = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2E1F63")
            style = Paint.Style.FILL
        }
        val paintBordeCard = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E8B931")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val rectHero = RectF(96f, 290f, ANCHO - 96f, 610f)
        canvas.drawRoundRect(rectHero, 36f, 36f, paintCard)
        canvas.drawRoundRect(rectHero, 36f, 36f, paintBordeCard)

        val paintNombre = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8F4EC")
            textSize = 56f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(datos.nombreHeroe.take(22), ANCHO / 2f, 400f, paintNombre)

        val paintUsuario = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E8B931")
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
            Triple("${datos.xpTotal}", "XP ACUMULADA", "#E8B931"),
            Triple("${datos.rachaDias}d", "RACHA ACTIVA", "#FF7043"),
            Triple("${datos.misionesCompletadas}/${datos.totalMisiones}", "MISIONES", "#5CCB8A"),
            Triple("${datos.jefesDerrotados}", "JEFES VENCIDOS", "#6BA8E8")
        )

        val margenX = 96f
        val gap = 32f
        val anchoCaja = (ANCHO - margenX * 2 - gap) / 2f
        val altoCaja = 250f
        val inicioY = 670f

        metricas.forEachIndexed { idx, (valor, etiqueta, colorHex) ->
            val col = idx % 2
            val fila = idx / 2
            val left = margenX + col * (anchoCaja + gap)
            val top = inicioY + fila * (altoCaja + gap)
            val rect = RectF(left, top, left + anchoCaja, top + altoCaja)

            canvas.drawRoundRect(rect, 32f, 32f, paintCard)
            val bordeMetrica = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor(colorHex)
                style = Paint.Style.STROKE
                strokeWidth = 3f
                alpha = 180
            }
            canvas.drawRoundRect(rect, 32f, 32f, bordeMetrica)

            val paintValor = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor(colorHex)
                textSize = 72f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val paintEtiqueta = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E3DCF7")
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
            color = Color.parseColor("#E8B931")
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("ASIGNATURA DESTACADA", ANCHO / 2f, 1320f, paintLabelPie)

        val paintRamo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8F4EC")
            textSize = 46f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(datos.ramoDestacado.ifBlank { "Estudio Constante" }.take(28), ANCHO / 2f, 1395f, paintRamo)

        val paintTrofeos = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D4CAEC")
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

        // 7. Firma inferior
        val paintFooter = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B4A8D6")
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Forjado con Lore · El Reino del Saber", ANCHO / 2f, 1785f, paintFooter)

        return bmp
    }
}