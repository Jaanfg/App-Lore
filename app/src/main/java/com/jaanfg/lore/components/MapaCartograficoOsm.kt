package com.jaanfg.lore.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jaanfg.lore.model.AventureroMapaAura
import com.jaanfg.lore.model.MapaCampusHelper
import com.jaanfg.lore.model.SantuarioMapaPin
import com.jaanfg.lore.model.SedeClasesConfig
import com.jaanfg.lore.model.SeleccionMapaReino
import com.jaanfg.lore.ui.theme.LocalLoreColors
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.HeatmapLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point
import org.maplibre.geojson.Polygon
import java.util.Locale
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private const val STYLE_CLARO_VECTORIAL = "https://basemaps.cartocdn.com/gl/voyager-gl-style/style.json"
private const val STYLE_OSCURO_VECTORIAL = "https://basemaps.cartocdn.com/gl/dark-matter-gl-style/style.json"

private const val SRC_ZONAS = "lore_src_zonas"
private const val SRC_CALOR_PRO = "lore_src_calor_pro"
private const val SRC_USUARIO = "lore_src_usuario"
private const val SRC_SEDE = "lore_src_sede"
private const val SRC_SANTUARIOS = "lore_src_santuarios"
private const val SRC_AVENTUREROS = "lore_src_aventureros"

private const val LAYER_ZONAS_FILL = "lore_layer_zonas_fill"
private const val LAYER_ZONAS_LINE = "lore_layer_zonas_line"
private const val LAYER_CALOR_PRO = "lore_layer_calor_pro"
private const val LAYER_USUARIO_PIN = "lore_layer_usuario_pin"
private const val LAYER_SEDE_PIN = "lore_layer_sede_pin"
private const val LAYER_SANTUARIOS_PIN = "lore_layer_santuarios_pin"
private const val LAYER_AVENTUREROS_PIN = "lore_layer_aventureros_pin"

private const val ICON_MI_UBICACION = "lore_icon_usuario"
private const val ICON_SEDE_NORMAL = "lore_icon_sede_normal"
private const val ICON_SEDE_SEL = "lore_icon_sede_sel"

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

    val santuariosActuales by rememberUpdatedState(santuarios)
    val aventurerosActuales by rememberUpdatedState(aventureros)
    val sedeActual by rememberUpdatedState(sedeClases)

    val colorPrimario = colores.primario.toArgb()
    val colorOro = colores.acentoOro.toArgb()
    val colorExito = colores.exito.toArgb()
    val colorSuperficie = colores.superficie.toArgb()

    val styleUrlObjetivo = if (esModoOscuro) STYLE_OSCURO_VECTORIAL else STYLE_CLARO_VECTORIAL

    var mapaInstancia by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleListo by remember { mutableStateOf<Style?>(null) }
    var styleUrlCargada by remember { mutableStateOf<String?>(null) }
    var ultimaVersionCamara by remember { mutableIntStateOf(versionCamara) }

    val mapView = remember(context) {
        MapLibre.getInstance(context.applicationContext)
        MapView(context).apply {
            onCreate(null)
            getMapAsync { map ->
                map.uiSettings.apply {
                    isCompassEnabled = false
                    isLogoEnabled = false
                    isAttributionEnabled = true
                    isTiltGesturesEnabled = true
                    isRotateGesturesEnabled = true
                }
                map.setMinZoomPreference(4.0)
                map.setMaxZoomPreference(19.5)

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

                val camInicial = CameraPosition.Builder()
                    .target(LatLng(latIni, lonIni))
                    .zoom(zoomObjetivo.coerceIn(4.0, 19.0))
                    .build()
                map.moveCamera(CameraUpdateFactory.newCameraPosition(camInicial))

                map.addOnMapClickListener { latLng ->
                    val screenPt = map.projection.toScreenLocation(latLng)
                    val radioToquePx = 26f * context.resources.displayMetrics.density
                    val area = RectF(
                        screenPt.x - radioToquePx,
                        screenPt.y - radioToquePx,
                        screenPt.x + radioToquePx,
                        screenPt.y + radioToquePx
                    )
                    val tocados = map.queryRenderedFeatures(
                        area,
                        LAYER_SEDE_PIN,
                        LAYER_SANTUARIOS_PIN,
                        LAYER_AVENTUREROS_PIN
                    )
                    val primero = tocados.firstOrNull() ?: return@addOnMapClickListener false
                    val tipo = primero.getStringProperty("tipo").orEmpty()
                    val id = primero.getStringProperty("id").orEmpty()
                    when (tipo) {
                        "sede" -> {
                            sedeActual?.let { onSedeClick(it) }
                            true
                        }
                        "santuario" -> {
                            val pin = santuariosActuales.firstOrNull { it.id == id }
                            if (pin != null) {
                                onSantuarioClick(pin)
                                true
                            } else false
                        }
                        "aventurero" -> {
                            val aura = aventurerosActuales.firstOrNull { it.uid == id }
                            if (aura != null) {
                                onAventureroClick(aura)
                                true
                            } else false
                        }
                        else -> false
                    }
                }

                mapaInstancia = map
            }
        }
    }

    // Ciclo de vida seguro de MapView sincronizado con Compose
    DisposableEffect(lifecycleOwner, mapView) {
        val estadoActual = lifecycleOwner.lifecycle.currentState
        if (estadoActual.isAtLeast(Lifecycle.State.STARTED)) {
            mapView.onStart()
        }
        if (estadoActual.isAtLeast(Lifecycle.State.RESUMED)) {
            mapView.onResume()
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    // Carga o recarga de estilo vectorial (Claro <-> Nocturno)
    LaunchedEffect(mapaInstancia, styleUrlObjetivo) {
        val map = mapaInstancia ?: return@LaunchedEffect
        if (styleUrlCargada == styleUrlObjetivo && styleListo != null) return@LaunchedEffect
        styleListo = null
        map.setStyle(Style.Builder().fromUri(styleUrlObjetivo)) { style ->
            inicializarCapasVectoriales(style)
            styleUrlCargada = styleUrlObjetivo
            styleListo = style
        }
    }

    // Animación de cámara cuando cambia versionCamara
    LaunchedEffect(mapaInstancia, versionCamara, objetivoCamara, zoomObjetivo) {
        val map = mapaInstancia ?: return@LaunchedEffect
        if (versionCamara != ultimaVersionCamara && objetivoCamara != null) {
            ultimaVersionCamara = versionCamara
            val destino = CameraPosition.Builder()
                .target(LatLng(objetivoCamara.first, objetivoCamara.second))
                .zoom(zoomObjetivo.coerceIn(4.0, 19.0))
                .build()
            map.animateCamera(CameraUpdateFactory.newCameraPosition(destino), 620)
        }
    }

    // Actualización reactiva de capas GeoJSON, Heatmap Pro y bitmaps de pines
    LaunchedEffect(
        styleListo,
        santuarios,
        aventureros,
        sedeClases,
        latUsuario,
        lonUsuario,
        mostrarSantuarios,
        mostrarRadar,
        mostrarCalorPro,
        seleccionActual,
        colorPrimario,
        colorOro,
        colorExito,
        colorSuperficie
    ) {
        val style = styleListo ?: return@LaunchedEffect
        if (!style.isFullyLoaded) return@LaunchedEffect

        // 1. Zonas poligonales (Sede + Auras Radar + Territorios Santuarios)
        val featuresZonas = mutableListOf<Feature>()

        if (sedeClases != null && mostrarSantuarios) {
            val seleccionada = seleccionActual is SeleccionMapaReino.Sede
            val poly = crearPoligonoCirculo(
                lat = sedeClases.latitud,
                lon = sedeClases.longitud,
                radioMetros = sedeClases.radioMetros.toDouble()
            )
            featuresZonas.add(
                Feature.fromGeometry(poly).apply {
                    addStringProperty("fillColor", "#E8B931")
                    addNumberProperty("fillOpacity", if (seleccionada) 0.25 else 0.14)
                    addStringProperty("strokeColor", "#E8B931")
                    addNumberProperty("strokeWidth", if (seleccionada) 3.2 else 2.2)
                }
            )
        }

        if (mostrarRadar) {
            aventureros.forEach { aura ->
                val seleccionado = (seleccionActual as? SeleccionMapaReino.Aventurero)?.aura?.uid == aura.uid
                val hex = if (aura.esProVisual) "#E8B931" else "#2E8B57"
                val poly = crearPoligonoCirculo(aura.latitud, aura.longitud, 220.0)
                featuresZonas.add(
                    Feature.fromGeometry(poly).apply {
                        addStringProperty("fillColor", hex)
                        addNumberProperty("fillOpacity", if (seleccionado) 0.28 else 0.15)
                        addStringProperty("strokeColor", hex)
                        addNumberProperty("strokeWidth", if (seleccionado) 3.0 else 1.8)
                    }
                )
            }
        }

        if (mostrarSantuarios) {
            santuarios.forEach { pin ->
                val seleccionado = (seleccionActual as? SeleccionMapaReino.Santuario)?.pin?.id == pin.id
                if (pin.usuarioEnTerritorio || pin.esLiderProductividad || seleccionado) {
                    val radio = if (pin.usuarioEnTerritorio) 250.0 else 145.0
                    val hex = if (pin.usuarioEnTerritorio || pin.esLiderProductividad) "#E8B931" else "#6C4AE2"
                    val poly = crearPoligonoCirculo(pin.latitud, pin.longitud, radio)
                    featuresZonas.add(
                        Feature.fromGeometry(poly).apply {
                            addStringProperty("fillColor", hex)
                            addNumberProperty("fillOpacity", if (seleccionado) 0.24 else 0.15)
                            addStringProperty("strokeColor", hex)
                            addNumberProperty("strokeWidth", if (seleccionado) 3.0 else 1.8)
                        }
                    )
                }
            }
        }

        style.getSourceAs<GeoJsonSource>(SRC_ZONAS)
            ?.setGeoJson(FeatureCollection.fromFeatures(featuresZonas))

        // 2. Mapa de Calor Pro nativo en GPU (HeatmapLayer)
        val featuresCalor = if (mostrarCalorPro && mostrarSantuarios) {
            santuarios.map { pin ->
                val peso = (pin.puntosBastion.toDouble() / 6.0).coerceIn(0.35, 1.8)
                Feature.fromGeometry(Point.fromLngLat(pin.longitud, pin.latitud)).apply {
                    addNumberProperty("weight", peso)
                }
            }
        } else {
            emptyList()
        }
        style.getSourceAs<GeoJsonSource>(SRC_CALOR_PRO)
            ?.setGeoJson(FeatureCollection.fromFeatures(featuresCalor))
        style.getLayer(LAYER_CALOR_PRO)?.setProperties(
            PropertyFactory.visibility(
                if (mostrarCalorPro && mostrarSantuarios) Property.VISIBLE else Property.NONE
            )
        )

        // 3. Mi ubicación actual
        val featuresUsuario = if (latUsuario != null && lonUsuario != null) {
            style.addImage(ICON_MI_UBICACION, crearBitmapMiUbicacion(context, colorPrimario, colorOro))
            listOf(
                Feature.fromGeometry(Point.fromLngLat(lonUsuario, latUsuario)).apply {
                    addStringProperty("iconId", ICON_MI_UBICACION)
                }
            )
        } else {
            emptyList()
        }
        style.getSourceAs<GeoJsonSource>(SRC_USUARIO)
            ?.setGeoJson(FeatureCollection.fromFeatures(featuresUsuario))

        // 4. Pin de Sede de Clases
        val featuresSede = if (sedeClases != null && mostrarSantuarios) {
            val seleccionada = seleccionActual is SeleccionMapaReino.Sede
            val iconId = if (seleccionada) ICON_SEDE_SEL else ICON_SEDE_NORMAL
            style.addImage(
                iconId,
                crearBitmapSedeClases(
                    context = context,
                    seleccionada = seleccionada,
                    colorOro = colorOro,
                    colorPrimario = colorPrimario
                )
            )
            listOf(
                Feature.fromGeometry(Point.fromLngLat(sedeClases.longitud, sedeClases.latitud)).apply {
                    addStringProperty("tipo", "sede")
                    addStringProperty("id", sedeClases.nombre)
                    addStringProperty("iconId", iconId)
                }
            )
        } else {
            emptyList()
        }
        style.getSourceAs<GeoJsonSource>(SRC_SEDE)
            ?.setGeoJson(FeatureCollection.fromFeatures(featuresSede))

        // 5. Pines de Santuarios (Bastiones)
        val featuresSantuarios = if (mostrarSantuarios) {
            santuarios.map { pin ->
                val seleccionado = (seleccionActual as? SeleccionMapaReino.Santuario)?.pin?.id == pin.id
                val iconId = "pin_s_${pin.id.hashCode()}_${pin.totalCronicas}_${pin.esLiderProductividad}_${pin.usuarioEnTerritorio}_$seleccionado"
                style.addImage(
                    iconId,
                    crearBitmapSantuario(
                        context = context,
                        cantidad = pin.totalCronicas,
                        esLider = pin.esLiderProductividad,
                        enTerritorio = pin.usuarioEnTerritorio,
                        seleccionado = seleccionado,
                        colorPrimario = colorPrimario,
                        colorOro = colorOro,
                        colorFondoCentro = colorSuperficie
                    )
                )
                Feature.fromGeometry(Point.fromLngLat(pin.longitud, pin.latitud)).apply {
                    addStringProperty("tipo", "santuario")
                    addStringProperty("id", pin.id)
                    addStringProperty("iconId", iconId)
                }
            }
        } else {
            emptyList()
        }
        style.getSourceAs<GeoJsonSource>(SRC_SANTUARIOS)
            ?.setGeoJson(FeatureCollection.fromFeatures(featuresSantuarios))

        // 6. Tokens de Aventureros del Radar Vivo
        val featuresAventureros = if (mostrarRadar) {
            aventureros.map { aura ->
                val seleccionado = (seleccionActual as? SeleccionMapaReino.Aventurero)?.aura?.uid == aura.uid
                val iconId = "pin_a_${aura.uid.hashCode()}_${aura.esProVisual}_${aura.estudiandoAhora}_$seleccionado"
                style.addImage(
                    iconId,
                    crearBitmapAventurero(
                        context = context,
                        iniciales = aura.perfil.iniciales,
                        esPro = aura.esProVisual,
                        estudiandoAhora = aura.estudiandoAhora,
                        seleccionado = seleccionado,
                        colorExito = colorExito,
                        colorOro = colorOro
                    )
                )
                Feature.fromGeometry(Point.fromLngLat(aura.longitud, aura.latitud)).apply {
                    addStringProperty("tipo", "aventurero")
                    addStringProperty("id", aura.uid)
                    addStringProperty("iconId", iconId)
                }
            }
        } else {
            emptyList()
        }
        style.getSourceAs<GeoJsonSource>(SRC_AVENTUREROS)
            ?.setGeoJson(FeatureCollection.fromFeatures(featuresAventureros))
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier
    )
}

private fun inicializarCapasVectoriales(style: Style) {
    val vacio = FeatureCollection.fromFeatures(emptyList())

    if (style.getSource(SRC_ZONAS) == null) style.addSource(GeoJsonSource(SRC_ZONAS, vacio))
    if (style.getSource(SRC_CALOR_PRO) == null) style.addSource(GeoJsonSource(SRC_CALOR_PRO, vacio))
    if (style.getSource(SRC_USUARIO) == null) style.addSource(GeoJsonSource(SRC_USUARIO, vacio))
    if (style.getSource(SRC_SEDE) == null) style.addSource(GeoJsonSource(SRC_SEDE, vacio))
    if (style.getSource(SRC_SANTUARIOS) == null) style.addSource(GeoJsonSource(SRC_SANTUARIOS, vacio))
    if (style.getSource(SRC_AVENTUREROS) == null) style.addSource(GeoJsonSource(SRC_AVENTUREROS, vacio))

    if (style.getLayer(LAYER_ZONAS_FILL) == null) {
        style.addLayer(
            FillLayer(LAYER_ZONAS_FILL, SRC_ZONAS).withProperties(
                PropertyFactory.fillColor(Expression.get("fillColor")),
                PropertyFactory.fillOpacity(Expression.get("fillOpacity"))
            )
        )
    }

    if (style.getLayer(LAYER_ZONAS_LINE) == null) {
        style.addLayer(
            LineLayer(LAYER_ZONAS_LINE, SRC_ZONAS).withProperties(
                PropertyFactory.lineColor(Expression.get("strokeColor")),
                PropertyFactory.lineWidth(Expression.get("strokeWidth")),
                PropertyFactory.lineOpacity(0.85f)
            )
        )
    }

    if (style.getLayer(LAYER_CALOR_PRO) == null) {
        style.addLayer(
            HeatmapLayer(LAYER_CALOR_PRO, SRC_CALOR_PRO).withProperties(
                PropertyFactory.visibility(Property.NONE),
                PropertyFactory.heatmapWeight(Expression.get("weight")),
                PropertyFactory.heatmapIntensity(
                    Expression.interpolate(
                        Expression.linear(),
                        Expression.zoom(),
                        Expression.stop(9, 0.9f),
                        Expression.stop(16, 1.9f)
                    )
                ),
                PropertyFactory.heatmapRadius(
                    Expression.interpolate(
                        Expression.linear(),
                        Expression.zoom(),
                        Expression.stop(10, 26f),
                        Expression.stop(15, 48f),
                        Expression.stop(18, 72f)
                    )
                ),
                PropertyFactory.heatmapOpacity(0.76f),
                PropertyFactory.heatmapColor(
                    Expression.interpolate(
                        Expression.linear(),
                        Expression.heatmapDensity(),
                        Expression.stop(0.0, Expression.color(android.graphics.Color.argb(0, 0, 0, 0))),
                        Expression.stop(0.25, Expression.color(android.graphics.Color.argb(150, 108, 74, 226))),
                        Expression.stop(0.55, Expression.color(android.graphics.Color.argb(205, 232, 185, 49))),
                        Expression.stop(0.82, Expression.color(android.graphics.Color.argb(230, 255, 109, 0))),
                        Expression.stop(1.0, Expression.color(android.graphics.Color.argb(245, 229, 57, 53)))
                    )
                )
            )
        )
    }

    if (style.getLayer(LAYER_USUARIO_PIN) == null) {
        style.addLayer(
            SymbolLayer(LAYER_USUARIO_PIN, SRC_USUARIO).withProperties(
                PropertyFactory.iconImage(Expression.get("iconId")),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true),
                PropertyFactory.iconAnchor(Property.ICON_ANCHOR_CENTER)
            )
        )
    }

    if (style.getLayer(LAYER_AVENTUREROS_PIN) == null) {
        style.addLayer(
            SymbolLayer(LAYER_AVENTUREROS_PIN, SRC_AVENTUREROS).withProperties(
                PropertyFactory.iconImage(Expression.get("iconId")),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true),
                PropertyFactory.iconAnchor(Property.ICON_ANCHOR_CENTER)
            )
        )
    }

    if (style.getLayer(LAYER_SANTUARIOS_PIN) == null) {
        style.addLayer(
            SymbolLayer(LAYER_SANTUARIOS_PIN, SRC_SANTUARIOS).withProperties(
                PropertyFactory.iconImage(Expression.get("iconId")),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true),
                PropertyFactory.iconAnchor(Property.ICON_ANCHOR_BOTTOM)
            )
        )
    }

    if (style.getLayer(LAYER_SEDE_PIN) == null) {
        style.addLayer(
            SymbolLayer(LAYER_SEDE_PIN, SRC_SEDE).withProperties(
                PropertyFactory.iconImage(Expression.get("iconId")),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true),
                PropertyFactory.iconAnchor(Property.ICON_ANCHOR_BOTTOM)
            )
        )
    }
}

private fun crearPoligonoCirculo(
    lat: Double,
    lon: Double,
    radioMetros: Double,
    pasos: Int = 40
): Polygon {
    val radioTierra = 6_371_000.0
    val latRad = Math.toRadians(lat)
    val lonRad = Math.toRadians(lon)
    val dRad = radioMetros / radioTierra
    val puntos = ArrayList<Point>(pasos + 1)

    for (i in 0..pasos) {
        val angulo = 2.0 * Math.PI * i / pasos
        val sinLat = sin(latRad) * cos(dRad) + cos(latRad) * sin(dRad) * cos(angulo)
        val pLat = asin(sinLat.coerceIn(-1.0, 1.0))
        val pLon = lonRad + atan2(
            sin(angulo) * sin(dRad) * cos(latRad),
            cos(dRad) - sin(latRad) * sin(pLat)
        )
        puntos.add(Point.fromLngLat(Math.toDegrees(pLon), Math.toDegrees(pLat)))
    }
    return Polygon.fromLngLats(listOf(puntos))
}

private fun crearBitmapSedeClases(
    context: Context,
    seleccionada: Boolean,
    colorOro: Int,
    colorPrimario: Int
): Bitmap {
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

    return bitmap
}

private fun crearBitmapSantuario(
    context: Context,
    cantidad: Int,
    esLider: Boolean,
    enTerritorio: Boolean,
    seleccionado: Boolean,
    colorPrimario: Int,
    colorOro: Int,
    colorFondoCentro: Int
): Bitmap {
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

    return bitmap
}

private fun crearBitmapAventurero(
    context: Context,
    iniciales: String,
    esPro: Boolean,
    estudiandoAhora: Boolean,
    seleccionado: Boolean,
    colorExito: Int,
    colorOro: Int
): Bitmap {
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
    canvas.drawText(iniciales.take(2).uppercase(Locale.ROOT), cx, yTexto, paintTexto)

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

    return bitmap
}

private fun crearBitmapMiUbicacion(
    context: Context,
    colorPrimario: Int,
    colorOro: Int
): Bitmap {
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

    return bitmap
}