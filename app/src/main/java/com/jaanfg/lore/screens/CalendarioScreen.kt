package com.jaanfg.lore.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jaanfg.lore.audio.LocalLoreFeedback
import com.jaanfg.lore.audio.PatronHapticoLore
import com.jaanfg.lore.data.Item
import com.jaanfg.lore.model.ColoresAsignatura
import com.jaanfg.lore.model.IdiomaLore
import com.jaanfg.lore.ui.theme.*
import com.jaanfg.lore.viewmodel.AppUiState
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

private val LocaleChileCalendario: Locale = Locale.Builder()
    .setLanguage("es")
    .setRegion("CL")
    .build()

private val ZonaChileCalendario: TimeZone = TimeZone.getTimeZone("America/Santiago")

private val MesesCalendarioEs = listOf(
    "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
    "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
)

private val MesesCalendarioEn = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December"
)

private val DiasSemanaCalendarioEs = listOf("L", "M", "M", "J", "V", "S", "D")
private val DiasSemanaCalendarioEn = listOf("M", "T", "W", "T", "F", "S", "S")

private enum class VistaCalendario {
    MES,
    SEMANA
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarioScreen(
    uiState: AppUiState,
    onSeleccionarMision: (Int) -> Unit,
    onCrearMisionEnFecha: (String) -> Unit,
    onVolver: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val esIngles = LocalLoreIdioma.current == IdiomaLore.INGLES
    val feedback = LocalLoreFeedback.current

    val hoyCalendar = remember { Calendar.getInstance(ZonaChileCalendario, LocaleChileCalendario) }
    val anioHoy = hoyCalendar.get(Calendar.YEAR)
    val mesHoy = hoyCalendar.get(Calendar.MONTH)
    val diaHoy = hoyCalendar.get(Calendar.DAY_OF_MONTH)
    val fechaHoy = remember { formatearFechaChile(anioHoy, mesHoy, diaHoy) }

    var vistaActiva by remember { mutableStateOf(VistaCalendario.MES) }
    var anioMostrado by remember { mutableIntStateOf(anioHoy) }
    var mesMostrado by remember { mutableIntStateOf(mesHoy) }
    var fechaSeleccionada by remember { mutableStateOf(fechaHoy) }

    val misionesPorFecha = remember(uiState.misiones) {
        uiState.misiones
            .mapNotNull { mision ->
                val fechaValida = normalizarFechaChile(mision.fechaEntrega)
                if (fechaValida != null) fechaValida to mision else null
            }
            .groupBy(keySelector = { it.first }, valueTransform = { it.second })
    }

    val misionesSinFechaCalendario = remember(uiState.misiones) {
        uiState.misiones.filter { normalizarFechaChile(it.fechaEntrega) == null }
    }

    // Misiones del mes visible ordenadas cronológicamente (para resumen y bloque de días libres)
    val misionesDelMes = remember(misionesPorFecha, anioMostrado, mesMostrado) {
        val sufijoMes = "-${mesMostrado + 1}-${String.format(LocaleChileCalendario, "%04d", anioMostrado)}"
        misionesPorFecha.entries
            .filter { it.key.endsWith(sufijoMes) }
            .sortedBy { it.key.substringBefore("-").toIntOrNull() ?: 99 }
            .flatMap { it.value }
    }

    val proximasDelMes = remember(misionesDelMes) {
        misionesDelMes.filter { !it.completada }.take(4)
    }

    val misionesDelDia = misionesPorFecha[fechaSeleccionada].orEmpty()

    val nombresMeses = if (esIngles) MesesCalendarioEn else MesesCalendarioEs
    val diasSemana = if (esIngles) DiasSemanaCalendarioEn else DiasSemanaCalendarioEs

    fun sincronizarSeleccionAlCambiarMes(nuevoAnio: Int, nuevoMes: Int) {
        anioMostrado = nuevoAnio
        mesMostrado = nuevoMes
        if (nuevoAnio == anioHoy && nuevoMes == mesHoy) {
            fechaSeleccionada = fechaHoy
            return
        }
        val sufijo = "-${nuevoMes + 1}-${String.format(LocaleChileCalendario, "%04d", nuevoAnio)}"
        val primerDiaConEntrega = misionesPorFecha.keys
            .filter { it.endsWith(sufijo) }
            .minByOrNull { it.substringBefore("-").toIntOrNull() ?: 99 }
        fechaSeleccionada = primerDiaConEntrega ?: formatearFechaChile(nuevoAnio, nuevoMes, 1)
    }

    fun moverSemana(deltaDias: Int) {
        val cal = parsearCalendarChile(fechaSeleccionada) ?: Calendar.getInstance(ZonaChileCalendario, LocaleChileCalendario)
        cal.add(Calendar.DAY_OF_YEAR, deltaDias)
        anioMostrado = cal.get(Calendar.YEAR)
        mesMostrado = cal.get(Calendar.MONTH)
        fechaSeleccionada = formatearFechaChile(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    val celdasMes = remember(anioMostrado, mesMostrado) {
        val cal = Calendar.getInstance(ZonaChileCalendario, LocaleChileCalendario).apply {
            set(Calendar.YEAR, anioMostrado)
            set(Calendar.MONTH, mesMostrado)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val primerDiaSemana = cal.get(Calendar.DAY_OF_WEEK)
        val espaciosIniciales = if (primerDiaSemana == Calendar.SUNDAY) 6 else primerDiaSemana - Calendar.MONDAY
        val diasEnMes = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        buildList<Int?> {
            repeat(espaciosIniciales) { add(null) }
            for (dia in 1..diasEnMes) add(dia)
            while (size % 7 != 0) add(null)
        }
    }

    val semanas = remember(celdasMes) { celdasMes.chunked(7) }

    // Tira semanal (lunes a domingo de la fecha seleccionada)
    val diasTiraSemanal = remember(fechaSeleccionada) {
        val base = parsearCalendarChile(fechaSeleccionada)
            ?: Calendar.getInstance(ZonaChileCalendario, LocaleChileCalendario)
        val diaSemana = base.get(Calendar.DAY_OF_WEEK)
        val retroceso = if (diaSemana == Calendar.SUNDAY) 6 else diaSemana - Calendar.MONDAY
        base.add(Calendar.DAY_OF_YEAR, -retroceso)
        List(7) { offset ->
            val c = (base.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
            Triple(
                c.get(Calendar.YEAR),
                c.get(Calendar.MONTH),
                c.get(Calendar.DAY_OF_MONTH)
            )
        }
    }

    FondoPergaminoLore {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = colores.superficie,
                            titleContentColor = colores.textoPrincipal
                        ),
                        navigationIcon = {
                            IconButton(onClick = onVolver) {
                                Icon(
                                    imageVector = LoreIcons.Volver,
                                    contentDescription = loreTexto("Volver", "Back"),
                                    tint = colores.primario
                                )
                            }
                        },
                        title = {
                            Text(
                                text = loreTexto("Calendario", "Calendar"),
                                style = MaterialTheme.typography.titleLarge,
                                color = colores.textoPrincipal
                            )
                        },
                        actions = {
                            FilledTonalButton(
                                onClick = {
                                    feedback.vibrar(PatronHapticoLore.LIGERO)
                                    anioMostrado = anioHoy
                                    mesMostrado = mesHoy
                                    fechaSeleccionada = fechaHoy
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = colores.primarioSuave,
                                    contentColor = colores.primario
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.padding(end = 8.dp)
                            ) {
                                Icon(
                                    imageVector = LoreIcons.Hoy,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = loreTexto("Hoy", "Today"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    )
                    HorizontalDivider(thickness = bordeSutil, color = colores.borde.copy(alpha = 0.7f))
                }
            },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = { onCrearMisionEnFecha(fechaSeleccionada) },
                    containerColor = colores.acentoOro,
                    contentColor = colores.sobreAcentoOro,
                    shape = CircleShape,
                    icon = {
                        Icon(
                            imageVector = LoreIcons.Agregar,
                            contentDescription = loreTexto("Nueva misión", "New quest")
                        )
                    },
                    text = {
                        Text(
                            text = loreTexto("Agendar", "Schedule"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                )
            }
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(top = 14.dp, bottom = 96.dp)
            ) {
                item {
                    LoreConnectedButtonGroup(
                        opciones = VistaCalendario.entries,
                        seleccionada = vistaActiva,
                        etiqueta = { vista ->
                            when (vista) {
                                VistaCalendario.MES -> if (esIngles) "Month" else "Mes"
                                VistaCalendario.SEMANA -> if (esIngles) "Week" else "Semana"
                            }
                        },
                        onSeleccionar = {
                            feedback.vibrar(PatronHapticoLore.LIGERO)
                            vistaActiva = it
                        },
                        colorActivoFondo = colores.primarioHero,
                        colorActivoTexto = colores.sobrePrimarioHero
                    )
                }

                item {
                    LoreExpressiveCard(
                        modifier = Modifier.fillMaxWidth(),
                        radio = LoreRadios.Hero,
                        colorFondo = colores.superficie,
                        elevacion = 2.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        feedback.vibrar(PatronHapticoLore.LIGERO)
                                        if (vistaActiva == VistaCalendario.SEMANA) {
                                            moverSemana(-7)
                                        } else {
                                            val nuevoMes = if (mesMostrado == 0) 11 else mesMostrado - 1
                                            val nuevoAnio = if (mesMostrado == 0) anioMostrado - 1 else anioMostrado
                                            sincronizarSeleccionAlCambiarMes(nuevoAnio, nuevoMes)
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = LoreIcons.FlechaIzquierda,
                                        contentDescription = loreTexto("Anterior", "Previous"),
                                        tint = colores.primario
                                    )
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${nombresMeses[mesMostrado]} $anioMostrado",
                                        style = MaterialTheme.typography.titleLarge.conNumerosTabulares(),
                                        color = colores.textoPrincipal
                                    )
                                    Text(
                                        text = if (misionesDelMes.isEmpty()) {
                                            loreTexto("Sin entregas este mes", "No deadlines this month")
                                        } else {
                                            lorePlural(
                                                cantidad = misionesDelMes.size,
                                                singularEs = "entrega en ${nombresMeses[mesMostrado]}",
                                                pluralEs = "entregas en ${nombresMeses[mesMostrado]}",
                                                singularEn = "deadline in ${nombresMeses[mesMostrado]}",
                                                pluralEn = "deadlines in ${nombresMeses[mesMostrado]}"
                                            )
                                        },
                                        style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                        color = colores.textoSecundario
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        feedback.vibrar(PatronHapticoLore.LIGERO)
                                        if (vistaActiva == VistaCalendario.SEMANA) {
                                            moverSemana(7)
                                        } else {
                                            val nuevoMes = if (mesMostrado == 11) 0 else mesMostrado + 1
                                            val nuevoAnio = if (mesMostrado == 11) anioMostrado + 1 else anioMostrado
                                            sincronizarSeleccionAlCambiarMes(nuevoAnio, nuevoMes)
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = LoreIcons.FlechaDerecha,
                                        contentDescription = loreTexto("Siguiente", "Next"),
                                        tint = colores.primario
                                    )
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth()) {
                                diasSemana.forEach { inicial ->
                                    Text(
                                        text = inicial,
                                        modifier = Modifier.weight(1f),
                                        textAlign = TextAlign.Center,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colores.textoSecundario
                                    )
                                }
                            }

                            HorizontalDivider(color = colores.borde.copy(alpha = 0.6f))

                            if (vistaActiva == VistaCalendario.SEMANA) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    diasTiraSemanal.forEach { (anio, mes, dia) ->
                                        val fechaCelda = formatearFechaChile(anio, mes, dia)
                                        val misionesCelda = misionesPorFecha[fechaCelda].orEmpty()
                                        CeldaDiaCalendario(
                                            dia = dia,
                                            esSeleccionado = fechaCelda == fechaSeleccionada,
                                            esHoy = fechaCelda == fechaHoy,
                                            misionesCelda = misionesCelda,
                                            onClick = {
                                                anioMostrado = anio
                                                mesMostrado = mes
                                                fechaSeleccionada = fechaCelda
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            } else {
                                semanas.forEach { semana ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        semana.forEach { dia ->
                                            if (dia == null) {
                                                Spacer(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                )
                                            } else {
                                                val fechaCelda = formatearFechaChile(anioMostrado, mesMostrado, dia)
                                                val misionesCelda = misionesPorFecha[fechaCelda].orEmpty()
                                                CeldaDiaCalendario(
                                                    dia = dia,
                                                    esSeleccionado = fechaCelda == fechaSeleccionada,
                                                    esHoy = fechaCelda == fechaHoy,
                                                    misionesCelda = misionesCelda,
                                                    onClick = { fechaSeleccionada = fechaCelda },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LeyendaPunto(
                                    color = colores.rachaLlama,
                                    texto = loreTexto("Carga alta", "Heavy day")
                                )
                                LeyendaPunto(
                                    color = colores.acentoOro,
                                    texto = loreTexto("Entrega", "Due")
                                )
                                LeyendaPunto(
                                    color = colores.exito,
                                    texto = loreTexto("Lista", "Done")
                                )
                            }
                        }
                    }
                }

                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = formatearFechaLegibleChile(fechaSeleccionada, nombresMeses, esIngles),
                            style = MaterialTheme.typography.titleMedium.conNumerosTabulares(),
                            color = colores.textoPrincipal
                        )
                        val resumenDia = if (misionesDelDia.isEmpty()) {
                            loreTexto(
                                "Día libre de entregas",
                                "No deadlines for this day"
                            )
                        } else {
                            lorePlural(
                                cantidad = misionesDelDia.size,
                                singularEs = "entrega agendada",
                                pluralEs = "entregas agendadas",
                                singularEn = "deadline scheduled",
                                pluralEn = "deadlines scheduled"
                            )
                        }
                        Text(
                            text = resumenDia,
                            style = MaterialTheme.typography.bodySmall.conNumerosTabulares(),
                            color = colores.textoSecundario
                        )
                    }
                }

                if (misionesDelDia.isEmpty()) {
                    item {
                        val interaccion = remember { MutableInteractionSource() }
                        LoreExpressiveCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .loreSpringPress(interaccion, escalaPresionado = 0.98f)
                                .clip(RoundedCornerShape(LoreRadios.Tarjeta))
                                .clickable(
                                    interactionSource = interaccion,
                                    indication = ripple(),
                                    onClick = { onCrearMisionEnFecha(fechaSeleccionada) }
                                ),
                            colorFondo = colores.superficie
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(shape = CircleShape, color = colores.primarioSuave) {
                                    Icon(
                                        imageVector = LoreIcons.Evento,
                                        contentDescription = null,
                                        tint = colores.primario,
                                        modifier = Modifier.padding(9.dp).size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = loreTexto("Día libre", "Free day"),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colores.textoPrincipal
                                    )
                                    Text(
                                        text = loreTexto("Toca para agendar una entrega en esta fecha", "Tap to schedule a deadline on this date"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colores.textoSecundario
                                    )
                                }
                                Icon(
                                    imageVector = LoreIcons.Agregar,
                                    contentDescription = null,
                                    tint = colores.primario
                                )
                            }
                        }
                    }

                    // Bloque inteligente: Próximas entregas del mes para no dejar espacio vacío
                    if (proximasDelMes.isNotEmpty()) {
                        item {
                            Text(
                                text = loreTexto(
                                    "Próximas entregas en ${nombresMeses[mesMostrado]}",
                                    "Upcoming in ${nombresMeses[mesMostrado]}"
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                color = colores.textoPrincipal,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(proximasDelMes, key = { "prox_${it.id}" }) { mision ->
                            TarjetaMisionCalendario(
                                mision = mision,
                                fechaVisible = normalizarFechaChile(mision.fechaEntrega) ?: mision.fechaEntrega,
                                onClick = { onSeleccionarMision(mision.id) }
                            )
                        }
                    }
                } else {
                    items(misionesDelDia, key = { it.id }) { mision ->
                        TarjetaMisionCalendario(
                            mision = mision,
                            fechaVisible = normalizarFechaChile(mision.fechaEntrega) ?: mision.fechaEntrega,
                            onClick = { onSeleccionarMision(mision.id) }
                        )
                    }
                }

                if (misionesSinFechaCalendario.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = loreTexto(
                                "Misiones sin fecha asignada",
                                "Quests without a date"
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            color = colores.textoSecundario
                        )
                    }

                    items(misionesSinFechaCalendario, key = { "sin_fecha_${it.id}" }) { mision ->
                        TarjetaMisionCalendario(
                            mision = mision,
                            fechaVisible = mision.fechaEntrega,
                            onClick = { onSeleccionarMision(mision.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CeldaDiaCalendario(
    dia: Int,
    esSeleccionado: Boolean,
    esHoy: Boolean,
    misionesCelda: List<Item>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    val pendientes = misionesCelda.filter { !it.completada }
    val esCargaAlta = pendientes.size >= 2 || pendientes.any { it.dificultad.contains("Oro", ignoreCase = true) }

    val fondo = when {
        esSeleccionado -> colores.primarioHero
        esCargaAlta -> colores.rachaLlamaSuave
        esHoy -> colores.primarioSuave
        else -> Color.Transparent
    }
    val colorNumero = when {
        esSeleccionado -> colores.sobrePrimarioHero
        esCargaAlta -> colores.rachaLlama
        esHoy -> colores.primario
        else -> colores.textoPrincipal
    }

    val puntosColor = remember(misionesCelda, esSeleccionado) {
        misionesCelda.take(3).map { m ->
            when {
                m.completada -> if (esSeleccionado) colores.sobrePrimarioHero else colores.exito
                else -> colorPorAsignaturaHash(m.asignatura, colores.acentoOro)
            }
        }
    }

    Column(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(fondo)
            .then(
                when {
                    esSeleccionado -> Modifier.border(
                        1.4.dp,
                        colores.acentoOro,
                        RoundedCornerShape(14.dp)
                    )
                    esHoy -> Modifier.border(
                        1.5.dp,
                        colores.primario,
                        RoundedCornerShape(14.dp)
                    )
                    esCargaAlta -> Modifier.border(
                        1.dp,
                        colores.rachaLlama.copy(alpha = 0.45f),
                        RoundedCornerShape(14.dp)
                    )
                    else -> Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "$dia",
            style = MaterialTheme.typography.bodyMedium.conNumerosTabulares(),
            fontWeight = if (esSeleccionado || esHoy || esCargaAlta) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = colorNumero
        )

        Spacer(modifier = Modifier.height(3.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            puntosColor.forEach { punto ->
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(punto)
                )
            }
        }
    }
}

private fun colorPorAsignaturaHash(asignatura: String, fallback: Color): Color {
    val limpio = asignatura.trim().lowercase()
    if (limpio.isBlank() || ColoresAsignatura.paleta.isEmpty()) return fallback
    val idx = abs(limpio.hashCode()) % ColoresAsignatura.paleta.size
    return Color(ColoresAsignatura.paleta[idx])
}

@Composable
private fun LeyendaPunto(color: Color, texto: String) {
    val colores = LocalLoreColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = texto,
            style = MaterialTheme.typography.labelSmall,
            color = colores.textoSecundario
        )
    }
}

@Composable
private fun TarjetaMisionCalendario(
    mision: Item,
    fechaVisible: String,
    onClick: () -> Unit
) {
    val colores = LocalLoreColors.current
    val interaccion = remember { MutableInteractionSource() }
    val colorRamo = colorPorAsignaturaHash(mision.asignatura, colores.primario)

    val colorDificultad = when {
        mision.dificultad.contains("Oro", ignoreCase = true) -> colores.rangoOro
        mision.dificultad.contains("Plata", ignoreCase = true) -> colores.rangoPlata
        else -> colores.rangoBronce
    }

    LoreExpressiveCard(
        modifier = Modifier
            .fillMaxWidth()
            .loreSpringPress(interaccion, escalaPresionado = 0.98f)
            .clip(RoundedCornerShape(LoreRadios.Tarjeta))
            .clickable(interactionSource = interaccion, indication = ripple(), onClick = onClick),
        destacada = mision.completada,
        colorBordeDestacado = colores.exito
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(38.dp)
                    .clip(CircleShape)
                    .background(if (mision.completada) colores.exito else colorRamo)
            )

            Icon(
                imageVector = if (mision.completada) LoreIcons.Completado else LoreIcons.Reloj,
                contentDescription = null,
                tint = if (mision.completada) colores.exito else colorRamo,
                modifier = Modifier.size(22.dp)
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mision.titulo,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = colores.textoPrincipal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${mision.asignatura} • $fechaVisible",
                    style = MaterialTheme.typography.bodySmall.conNumerosTabulares(),
                    color = colores.textoSecundario,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = CircleShape,
                color = colorDificultad.copy(alpha = 0.16f)
            ) {
                Text(
                    text = "+${mision.recompensaXp} XP",
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                    fontWeight = FontWeight.ExtraBold,
                    color = colorDificultad
                )
            }
        }
    }
}

private fun formatearFechaChile(anio: Int, mesCeroBase: Int, dia: Int): String {
    return String.format(LocaleChileCalendario, "%02d-%d-%04d", dia, mesCeroBase + 1, anio)
}

private fun parsearCalendarChile(fechaStr: String): Calendar? {
    val partes = fechaStr.trim().split("-")
    if (partes.size != 3) return null
    val dia = partes[0].toIntOrNull() ?: return null
    val mes = partes[1].toIntOrNull() ?: return null
    val anio = partes[2].toIntOrNull() ?: return null
    if (mes !in 1..12 || dia !in 1..31) return null
    return Calendar.getInstance(ZonaChileCalendario, LocaleChileCalendario).apply {
        set(Calendar.YEAR, anio)
        set(Calendar.MONTH, mes - 1)
        set(Calendar.DAY_OF_MONTH, dia)
    }
}

private fun normalizarFechaChile(fechaTexto: String): String? {
    val partes = fechaTexto.trim().split("-")
    if (partes.size != 3) return null
    if (partes[0].length in 1..2 && partes[1].length in 1..2 && partes[2].length == 4) {
        val dia = partes[0].toIntOrNull() ?: return null
        val mes = partes[1].toIntOrNull() ?: return null
        val anio = partes[2].toIntOrNull() ?: return null
        if (mes !in 1..12 || dia !in 1..31) return null
        return String.format(LocaleChileCalendario, "%02d-%d-%04d", dia, mes, anio)
    }
    return null
}

private fun formatearFechaLegibleChile(
    fechaStr: String,
    nombresMeses: List<String>,
    esIngles: Boolean
): String {
    val partes = fechaStr.split("-")
    if (partes.size != 3) return fechaStr
    val dia = partes[0].toIntOrNull() ?: return fechaStr
    val mes = partes[1].toIntOrNull() ?: return fechaStr
    val anio = partes[2].toIntOrNull() ?: return fechaStr
    val nombreMes = nombresMeses.getOrNull(mes - 1) ?: return fechaStr
    return if (esIngles) "$nombreMes $dia, $anio" else "$dia de $nombreMes, $anio"
}