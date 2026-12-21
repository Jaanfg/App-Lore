package com.jaanfg.lore.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.drawable.toDrawable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jaanfg.lore.model.AventureroMapaAura
import com.jaanfg.lore.model.MapaCampusHelper
import com.jaanfg.lore.model.SantuarioMapaPin
import com.jaanfg.lore.model.SedeClasesConfig
import com.jaanfg.lore.model.SeleccionMapaReino
import com.jaanfg.lore.ui.theme.LocalLoreColors
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import java.io.File

@Composable
fun MapaCartograficoOsm(
    santuarios: List<SantuarioMapaPin>,
    aventureros: List<AventureroMapaAura>,
    sedeClases: SedeClasesConfig?,
    latUsuario: Double?,
    lonUsuario: Double?,
    mostrarSantuarios: Boolean,
    mostrarRadar: Boolean,
    mostrarCalorPro: Boolean,
    seleccionActual: SeleccionMapaReino?,
    esModoOscuro: Boolean,
    objetivoCamara: Pair<Double, Double>?,
    zoomObjetivo: Double,
    versionCamara: Int,
    onSeleccionarSantuario: (SantuarioMapaPin) -> Unit,
    onSeleccionarAventurero: (AventureroMapaAura) -> Unit,
    onSeleccionarSede: (SedeClasesConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colores = LocalLoreColors.current

    val onSantuarioClick by rememberUpdatedState(onSeleccionarSantuario)
    val onAventureroClick by rememberUpdatedState(onSeleccionarAventurero)
    val onSedeClick by rememberUpdatedState(onSeleccionarSede)

    val colorPrimario = colores.primario.toArgb()
    val colorOro = colores.acentoOro.toArgb()
    val colorExito = colores.exito.toArgb()
    val colorSuperficie = colores.superficie.toArgb()

    val mapView = remember(context) {
        configurarOsmEnCache(context)
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 4.5
            maxZoomLevel = 19.5
            isTilesScaledToDpi = true

            val latIni = objetivoCamara?.first
                ?: latUsuario
                ?: sedeClases?.latitud
                ?: santuarios.firstOrNull()?.latitud
                ?: MapaCampusHelper.LAT_DEFECTO
            val lonIni = objetivoCamara?.second
                ?: lonUsuario
                ?: sedeClases?.longitud
                ?: santuarios.firstOrNull()?.longitud
                ?: MapaCampusHelper.LON_DEFECTO
            controller.setZoom(zoomObjetivo)
            controller.setCenter(GeoPoint(latIni, lonIni))
        }
    }

    var ultimaVersionCamara by remember { mutableIntStateOf(versionCamara) }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onDetach()
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { map ->
            // 1. Estilizado cartográfico en GPU según tema de Lore
            val filtro = if (esModoOscuro) {
                crearFiltroObsidianaArcana()
            } else {
                crearFiltroPergaminoCartografico()
            }
            map.overlayManager.tilesOverlay.setColorFilter(filtro)

            // 2. Movimiento de cámara controlado únicamente cuando cambia versionCamara
            if (versionCamara != ultimaVersionCamara && objetivoCamara != null) {
                ultimaVersionCamara = versionCamara
                map.controller.animateTo(
                    GeoPoint(objetivoCamara.first, objetivoCamara.second),
                    zoomObjetivo,
                    620L
                )
            }

            // 3. Reconstrucción de capas vectoriales
            map.overlays.clear()

            // Capa 1: Zona de Sede de Clases (radio 350 m para Sello de Cátedra)
            if (sedeClases != null && mostrarSantuarios) {
                val centroSede = GeoPoint(sedeClases.latitud, sedeClases.longitud)
                val seleccionada = seleccionActual is SeleccionMapaReino.Sede
                val zonaSede = Polygon(map).apply {
                    points = Polygon.pointsAsCircle(centroSede, sedeClases.radioMetros.toDouble())
                    fillPaint.color = Color(0xFFE8B931)
                        .copy(alpha = if (seleccionada) 0.24f else 0.13f)
                        .toArgb()
                    outlinePaint.color = Color(0xFFE8B931)
                        .copy(alpha = 0.85f)
                        .toArgb()
                    outlinePaint.strokeWidth = if (seleccionada) 4.5f else 3.0f
                }
                map.overlays.add(zonaSede)
            }

            // Capa 2: Auras de privacidad del Radar Vivo (220 m)
            if (mostrarRadar) {
                aventureros.forEach { aura ->
                    val centro = GeoPoint(aura.latitud, aura.longitud)
                    val seleccionado = (seleccionActual as? SeleccionMapaReino.Aventurero)?.aura?.uid == aura.uid
                    val colorBase = if (aura.esProVisual) Color(0xFFE8B931) else Color(0xFF2E8B57)
                    val poligono = Polygon(map).apply {
                        points = Polygon.pointsAsCircle(centro, 220.0)
                        fillPaint.color = colorBase.copy(alpha = if (seleccionado) 0.28f else 0.15f).toArgb()
                        outlinePaint.color = colorBase.copy(alpha = 0.78f).toArgb()
                        outlinePaint.strokeWidth = if (seleccionado) 4.5f else 2.4f
                    }
                    map.overlays.add(poligono)
                }
            }

            // Capa 3: Zonas territoriales de Santuarios + Mapa de Calor Pro
            if (mostrarSantuarios) {
                santuarios.forEach { pin ->
                    val centro = GeoPoint(pin.latitud, pin.longitud)
                    val seleccionado = (seleccionActual as? SeleccionMapaReino.Santuario)?.pin?.id == pin.id
                    if (mostrarCalorPro || pin.usuarioEnTerritorio || pin.esLiderProductividad || seleccionado) {
                        val radio = when {
                            mostrarCalorPro -> (150.0 + pin.nivelBastion * 50.0)
                            pin.usuarioEnTerritorio -> 250.0
                            else -> 145.0
                        }
                        val colorBase = when {
                            mostrarCalorPro && pin.nivelBastion >= 4 -> Color(0xFFFF6D00)
                            pin.usuarioEnTerritorio || pin.esLiderProductividad -> Color(0xFFE8B931)
                            else -> Color(0xFF6C4AE2)
                        }
                        val zona = Polygon(map).apply {
                            points = Polygon.pointsAsCircle(centro, radio)
                            fillPaint.color = colorBase.copy(
                                alpha = if (mostrarCalorPro) 0.26f else if (seleccionado) 0.22f else 0.14f
                            ).toArgb()
                            outlinePaint.color = colorBase.copy(alpha = 0.76f).toArgb()
                            outlinePaint.strokeWidth = if (seleccionado) 4.0f else 2.2f
                        }
                        map.overlays.add(zona)
                    }
                }
            }

            // Capa 4: Mi ubicación actual
            if (latUsuario != null && lonUsuario != null) {
                val marcadorYo = Marker(map).apply {
                    position = GeoPoint(latUsuario, lonUsuario)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    icon = crearDrawableMiUbicacion(context, colorPrimario, colorOro)
                    setInfoWindow(null)
                }
                map.overlays.add(marcadorYo)
            }

            // Capa 5A: Pin de Sede de Clases
            if (sedeClases != null && mostrarSantuarios) {
                val seleccionada = seleccionActual is SeleccionMapaReino.Sede
                val marcadorSede = Marker(map).apply {
                    position = GeoPoint(sedeClases.latitud, sedeClases.longitud)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    icon = crearDrawableSedeClases(
                        context = context,
                        seleccionada = seleccionada,
                        colorOro = colorOro,
                        colorPrimario = colorPrimario
                    )
                    setInfoWindow(null)
                    setOnMarkerClickListener { _, _ ->
                        onSedeClick(sedeClases)
                        true
                    }
                }
                map.overlays.add(marcadorSede)
            }

            // Capa 5B: Pines vectoriales de Bastiones (Santuarios)
            if (mostrarSantuarios) {
                santuarios.forEach { pin ->
                    val seleccionado = (seleccionActual as? SeleccionMapaReino.Santuario)?.pin?.id == pin.id
                    val marcador = Marker(map).apply {
                        position = GeoPoint(pin.latitud, pin.longitud)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        icon = crearDrawableSantuario(
                            context = context,
                            cantidad = pin.totalCronicas,
                            esLider = pin.esLiderProductividad,
                            enTerritorio = pin.usuarioEnTerritorio,
                            seleccionado = seleccionado,
                            colorPrimario = colorPrimario,
                            colorOro = colorOro,
                            colorFondoCentro = colorSuperficie
                        )
                        setInfoWindow(null)
                        setOnMarkerClickListener { _, _ ->
                            onSantuarioClick(pin)
                            true
                        }
                    }
                    map.overlays.add(marcador)
                }
            }

            // Capa 5C: Tokens de Aventureros del Radar Vivo
            if (mostrarRadar) {
                aventureros.forEach { aura ->
                    val seleccionado = (seleccionActual as? SeleccionMapaReino.Aventurero)?.aura?.uid == aura.uid
                    val marcador = Marker(map).apply {
                        position = GeoPoint(aura.latitud, aura.longitud)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = crearDrawableAventurero(
                            context = context,
                            iniciales = aura.perfil.iniciales,
                            esPro = aura.esProVisual,
                            estudiandoAhora = aura.estudiandoAhora,
                            seleccionado = seleccionado,
                            colorExito = colorExito,
                            colorOro = colorOro
                        )
                        setInfoWindow(null)
                        setOnMarkerClickListener { _, _ ->
                            onAventureroClick(aura)
                            true
                        }
                    }
                    map.overlays.add(marcador)
                }
            }

            map.invalidate()
        }
    )
}

private fun configurarOsmEnCache(context: Context) {
    val appCtx = context.applicationContext
    val config = Configuration.getInstance()
    config.userAgentValue = "${appCtx.packageName}/1.0"
    val baseDir = File(appCtx.cacheDir, "osmdroid").apply { mkdirs() }
    val tilesDir = File(baseDir, "tiles").apply { mkdirs() }
    config.osmdroidBasePath = baseDir
    config.osmdroidTileCache = tilesDir
}

private fun crearFiltroObsidianaArcana(): ColorMatrixColorFilter {
    val rLum = 0.299f
    val gLum = 0.587f
    val bLum = 0.114f
    val matrix = ColorMatrix(
        floatArrayOf(
            -0.72f * rLum, -0.72f * gLum, -0.72f * bLum, 0f, 206f,
            -0.70f * rLum, -0.70f * gLum, -0.70f * bLum, 0f, 199f,
            -0.80f * rLum, -0.80f * gLum, -0.80f * bLum, 0f, 242f,
            0f, 0f, 0f, 1f, 0f
        )
    )
    return ColorMatrixColorFilter(matrix)
}

private fun crearFiltroPergaminoCartografico(): ColorMatrixColorFilter {
    val matrix = ColorMatrix(
        floatArrayOf(
            0.96f, 0.04f, 0.00f, 0f, 7f,
            0.02f, 0.92f, 0.02f, 0f, 3f,
            0.00f, 0.04f, 0.80f, 0f, -6f,
            0f, 0f, 0f, 1f, 0f
        )
    )
    return ColorMatrixColorFilter(matrix)
}

private fun crearDrawableSedeClases(
    context: Context,
    seleccionada: Boolean,
    colorOro: Int,
    colorPrimario: Int
): Drawable {
    val d = context.resources.displayMetrics.density
    val escala = if (seleccionada) 1.15f else 1f
    val w = (48 * d * escala).toInt().coerceAtLeast(36)
    val h = (58 * d * escala).toInt().coerceAtLeast(42)
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = w / 2f
    val cy = w * 0.48f
    val r = w * 0.41f

    val paintSombra = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(85, 0, 0, 0)
    }
    canvas.drawOval(cx - r * 0.52f, h - 7 * d, cx + r * 0.52f, h - 1 * d, paintSombra)

    val escudo = Path().apply {
        moveTo(cx, cy - r)
        lineTo(cx + r * 0.88f, cy - r * 0.45f)
        lineTo(cx + r * 0.72f, cy + r * 0.52f)
        lineTo(cx, h - 4 * d)
        lineTo(cx - r * 0.72f, cy + r * 0.52f)
        lineTo(cx - r * 0.88f, cy - r * 0.45f)
        close()
    }
    val paintFondo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorOro
        style = Paint.Style.FILL
    }
    val paintBorde = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorPrimario
        style = Paint.Style.STROKE
        strokeWidth = 2.6f * d
    }
    canvas.drawPath(escudo, paintFondo)
    canvas.drawPath(escudo, paintBorde)

    val paintCentro = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#1D1538")
    }
    canvas.drawCircle(cx, cy, r * 0.58f, paintCentro)

    val paintLetra = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorOro
        textSize = 13f * d * escala
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
    }
    val yTexto = cy - (paintLetra.descent() + paintLetra.ascent()) / 2f
    canvas.drawText("U", cx, yTexto, paintLetra)

    return bitmap.toDrawable(context.resources)
}

private fun crearDrawableSantuario(
    context: Context,
    cantidad: Int,
    esLider: Boolean,
    enTerritorio: Boolean,
    seleccionado: Boolean,
    colorPrimario: Int,
    colorOro: Int,
    colorFondoCentro: Int
): Drawable {
    val d = context.resources.displayMetrics.density
    val escala = if (seleccionado) 1.16f else 1f
    val w = (46 * d * escala).toInt().coerceAtLeast(32)
    val h = (56 * d * escala).toInt().coerceAtLeast(40)
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val cx = w / 2f
    val cy = w / 2f
    val radioExterno = w * 0.42f

    val paintSombra = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(75, 0, 0, 0)
    }
    canvas.drawOval(
        cx - radioExterno * 0.55f,
        h - 7 * d,
        cx + radioExterno * 0.55f,
        h - 1 * d,
        paintSombra
    )

    val colorExterior = if (esLider || enTerritorio) colorOro else colorPrimario
    val punta = Path().apply {
        moveTo(cx - radioExterno * 0.58f, cy + radioExterno * 0.55f)
        lineTo(cx, h - 4 * d)
        lineTo(cx + radioExterno * 0.58f, cy + radioExterno * 0.55f)
        close()
    }
    val paintExterior = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorExterior
        style = Paint.Style.FILL
    }
    canvas.drawPath(punta, paintExterior)
    canvas.drawCircle(cx, cy, radioExterno, paintExterior)

    val paintBorde = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (esLider || enTerritorio) colorPrimario else colorOro
        style = Paint.Style.STROKE
        strokeWidth = 2.2f * d
    }
    canvas.drawCircle(cx, cy, radioExterno - 1.5f * d, paintBorde)

    val paintNucleo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (seleccionado) colorFondoCentro else android.graphics.Color.parseColor("#1D1538")
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, radioExterno * 0.72f, paintNucleo)

    val texto = if (cantidad > 99) "99" else cantidad.toString()
    val paintTexto = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (seleccionado) colorPrimario else android.graphics.Color.WHITE
        textSize = 13f * d * escala
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
    }
    val yTexto = cy - (paintTexto.descent() + paintTexto.ascent()) / 2f
    canvas.drawText(texto, cx, yTexto, paintTexto)

    if (esLider) {
        val paintCorona = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorOro
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx + radioExterno * 0.68f, cy - radioExterno * 0.68f, 6.2f * d, paintCorona)
    }

    return bitmap.toDrawable(context.resources)
}

private fun crearDrawableAventurero(
    context: Context,
    iniciales: String,
    esPro: Boolean,
    estudiandoAhora: Boolean,
    seleccionado: Boolean,
    colorExito: Int,
    colorOro: Int
): Drawable {
    val d = context.resources.displayMetrics.density
    val escala = if (seleccionado) 1.15f else 1f
    val tam = (44 * d * escala).toInt().coerceAtLeast(34)
    val bitmap = Bitmap.createBitmap(tam, tam, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val cx = tam / 2f
    val cy = tam / 2f
    val radio = tam * 0.37f

    val paintHalo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (esPro) android.graphics.Color.argb(95, 232, 185, 49) else android.graphics.Color.argb(95, 46, 139, 87)
    }
    canvas.drawCircle(cx, cy, tam * 0.47f, paintHalo)

    val paintDisco = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#1D1538")
    }
    canvas.drawCircle(cx, cy, radio, paintDisco)

    val paintAro = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (esPro) colorOro else colorExito
        style = Paint.Style.STROKE
        strokeWidth = 3f * d
    }
    canvas.drawCircle(cx, cy, radio, paintAro)

    val paintTexto = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 12f * d * escala
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
    }
    val yTexto = cy - (paintTexto.descent() + paintTexto.ascent()) / 2f
    canvas.drawText(iniciales.take(2).uppercase(), cx, yTexto, paintTexto)

    if (estudiandoAhora) {
        val paintBordeVivo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
        }
        val paintVivo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#00E676")
        }
        val px = cx + radio * 0.75f
        val py = cy - radio * 0.75f
        canvas.drawCircle(px, py, 6.2f * d, paintBordeVivo)
        canvas.drawCircle(px, py, 4.5f * d, paintVivo)
    }

    return bitmap.toDrawable(context.resources)
}

private fun crearDrawableMiUbicacion(
    context: Context,
    colorPrimario: Int,
    colorOro: Int
): Drawable {
    val d = context.resources.displayMetrics.density
    val tam = (30 * d).toInt().coerceAtLeast(24)
    val bitmap = Bitmap.createBitmap(tam, tam, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = tam / 2f
    val cy = tam / 2f

    val paintPulso = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(90, 232, 185, 49)
    }
    canvas.drawCircle(cx, cy, tam * 0.48f, paintPulso)

    val paintBorde = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
    }
    canvas.drawCircle(cx, cy, tam * 0.30f, paintBorde)

    val paintCentro = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorPrimario
    }
    canvas.drawCircle(cx, cy, tam * 0.21f, paintCentro)

    val paintPunto = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorOro
    }
    canvas.drawCircle(cx, cy, tam * 0.08f, paintPunto)

    return bitmap.toDrawable(context.resources)
}