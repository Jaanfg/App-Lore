package com.javierrfg.lore.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Today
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
import com.javierrfg.lore.data.Item
import com.javierrfg.lore.model.IdiomaLore
import com.javierrfg.lore.ui.theme.*
import com.javierrfg.lore.viewmodel.AppUiState
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

private val LocaleChileCalendario: Locale = Locale.Builder()
    .setLanguage("es")
    .setRegion("CL")
    .build()

private val ZonaChileCalendario: TimeZone = TimeZone.getTimeZone("America/Santiago")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarioScreen(
    uiState: AppUiState,
    onSeleccionarMision: (Int) -> Unit,
    onCrearMisionEnFecha: (String) -> Unit,
    onVolver: () -> Unit
) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp
    val esNocturno = LocalLorePreferencias.current.modoNocturno
    val esIngles = LocalLorePreferencias.current.idioma == IdiomaLore.INGLES

    val hoyCalendar = remember { Calendar.getInstance(ZonaChileCalendario, LocaleChileCalendario) }
    val anioHoy = hoyCalendar.get(Calendar.YEAR)
    val mesHoy = hoyCalendar.get(Calendar.MONTH)
    val diaHoy = hoyCalendar.get(Calendar.DAY_OF_MONTH)
    val fechaHoy = remember { formatearFechaChile(anioHoy, mesHoy, diaHoy) }

    var anioMostrado by remember { mutableStateOf(anioHoy) }
    var mesMostrado by remember { mutableStateOf(mesHoy) }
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

    val misionesDelDia = misionesPorFecha[fechaSeleccionada].orEmpty()

    val nombresMeses = if (esIngles) {
        listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )
    } else {
        listOf(
            "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
            "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
        )
    }
    val diasSemana = if (esIngles) {
        listOf("M", "T", "W", "T", "F", "S", "S")
    } else {
        listOf("L", "M", "M", "J", "V", "S", "D")
    }

    val celdasMes = remember(anioMostrado, mesMostrado) {
        val cal = Calendar.getInstance(ZonaChileCalendario, LocaleChileCalendario).apply {
            set(Calendar.YEAR, anioMostrado)
            set(Calendar.MONTH, mesMostrado)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val primerDiaSemana = cal.get(Calendar.DAY_OF_WEEK)
        val espaciosIniciales = if (primerDiaSemana == Calendar.SUNDAY) {
            6
        } else {
            primerDiaSemana - Calendar.MONDAY
        }
        val diasEnMes = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        buildList<Int?> {
            repeat(espaciosIniciales) { add(null) }
            for (dia in 1..diasEnMes) {
                add(dia)
            }
            while (size % 7 != 0) {
                add(null)
            }
        }
    }

    val semanas = remember(celdasMes) { celdasMes.chunked(7) }

    Scaffold(
        containerColor = colores.fondo,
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
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = loreTexto("Volver", "Back"),
                                tint = colores.primario
                            )
                        }
                    },
                    title = {
                        Text(
                            text = loreTexto("Calendario de Misiones", "Quests Calendar"),
                            fontWeight = FontWeight.ExtraBold,
                            color = colores.textoPrincipal
                        )
                    },
                    actions = {
                        TextButton(
                            onClick = {
                                anioMostrado = anioHoy
                                mesMostrado = mesHoy
                                fechaSeleccionada = fechaHoy
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Today,
                                contentDescription = loreTexto("Ir a hoy", "Go to today"),
                                tint = colores.primario,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = loreTexto("Hoy", "Today"),
                                color = colores.primario,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                )
                HorizontalDivider(thickness = grosorBorde, color = colores.borde)
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onCrearMisionEnFecha(fechaSeleccionada) },
                containerColor = colores.acentoOro,
                contentColor = colores.sobreAcentoOro,
                shape = RoundedCornerShape(16.dp),
                icon = {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = loreTexto("Agregar misión", "Add quest")
                    )
                },
                text = {
                    Text(
                        text = loreTexto("Agendar aquí", "Schedule here"),
                        fontWeight = FontWeight.Bold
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
            contentPadding = PaddingValues(top = 14.dp, bottom = 92.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = colores.superficie),
                    border = BorderStroke(grosorBorde, colores.borde),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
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
                                    if (mesMostrado == 0) {
                                        mesMostrado = 11
                                        anioMostrado--
                                    } else {
                                        mesMostrado--
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ChevronLeft,
                                    contentDescription = loreTexto("Mes anterior", "Previous month"),
                                    tint = colores.primario
                                )
                            }

                            Text(
                                text = "${nombresMeses[mesMostrado]} $anioMostrado",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = colores.textoPrincipal
                            )

                            IconButton(
                                onClick = {
                                    if (mesMostrado == 11) {
                                        mesMostrado = 0
                                        anioMostrado++
                                    } else {
                                        mesMostrado++
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = loreTexto("Mes siguiente", "Next month"),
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
                                    fontWeight = FontWeight.Bold,
                                    color = colores.textoSecundario
                                )
                            }
                        }

                        HorizontalDivider(color = colores.borde)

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
                                                .height(46.dp)
                                        )
                                    } else {
                                        val fechaCelda = formatearFechaChile(anioMostrado, mesMostrado, dia)
                                        val misionesCelda = misionesPorFecha[fechaCelda].orEmpty()
                                        val tienePendientes = misionesCelda.any { !it.completada }
                                        val tieneCompletadas = misionesCelda.any { it.completada }
                                        val esSeleccionado = fechaCelda == fechaSeleccionada
                                        val esHoy = fechaCelda == fechaHoy

                                        CeldaDiaCalendario(
                                            dia = dia,
                                            esSeleccionado = esSeleccionado,
                                            esHoy = esHoy,
                                            tienePendientes = tienePendientes,
                                            tieneCompletadas = tieneCompletadas,
                                            onClick = { fechaSeleccionada = fechaCelda },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LeyendaPunto(
                                color = colores.acentoOro,
                                texto = loreTexto("Pendiente", "Pending")
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            LeyendaPunto(
                                color = colores.exito,
                                texto = loreTexto("Completada", "Completed")
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${formatearFechaLegibleChile(fechaSeleccionada, nombresMeses, esIngles)} ($fechaSeleccionada)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = colores.textoPrincipal
                        )
                        Text(
                            text = when (misionesDelDia.size) {
                                0 -> loreTexto(
                                    "Sin actividades agendadas para este día",
                                    "No activities scheduled for this day"
                                )
                                1 -> loreTexto("1 actividad agendada", "1 activity scheduled")
                                else -> loreTexto(
                                    "${misionesDelDia.size} actividades agendadas",
                                    "${misionesDelDia.size} activities scheduled"
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colores.textoSecundario
                        )
                    }

                    OutlinedButton(
                        onClick = { onCrearMisionEnFecha(fechaSeleccionada) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = colores.superficie
                        ),
                        border = BorderStroke(grosorBorde, colores.primario),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = colores.primario,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = loreTexto("Nueva", "New"),
                            color = colores.primario,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (misionesDelDia.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = colores.superficie),
                        border = BorderStroke(grosorBorde, colores.borde)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Event,
                                contentDescription = null,
                                tint = colores.textoSecundario,
                                modifier = Modifier.size(30.dp)
                            )
                            Text(
                                text = loreTexto("Día libre de misiones", "Quest-free day"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colores.textoPrincipal
                            )
                            Text(
                                text = loreTexto(
                                    "Toca \"Agendar aquí\" para registrar una entrega o examen en esta fecha.",
                                    "Tap \"Schedule here\" to add an assignment or exam on this date."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = colores.textoSecundario,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(misionesDelDia, key = { it.id }) { mision ->
                    TarjetaMisionCalendario(
                        mision = mision,
                        fechaVisible = normalizarFechaChile(mision.fechaEntrega) ?: mision.fechaEntrega,
                        esNocturno = esNocturno,
                        onClick = { onSeleccionarMision(mision.id) }
                    )
                }
            }

            if (misionesSinFechaCalendario.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = loreTexto(
                            "Otras misiones sin fecha de calendario",
                            "Other quests without a calendar date"
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colores.textoSecundario
                    )
                    Text(
                        text = loreTexto(
                            "Ábrelas y presiona Editar para asignarles una fecha del calendario.",
                            "Open them and tap Edit to assign a calendar date."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.textoSecundario
                    )
                }

                items(misionesSinFechaCalendario, key = { "sin_fecha_${it.id}" }) { mision ->
                    TarjetaMisionCalendario(
                        mision = mision,
                        fechaVisible = mision.fechaEntrega,
                        esNocturno = esNocturno,
                        onClick = { onSeleccionarMision(mision.id) }
                    )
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
    tienePendientes: Boolean,
    tieneCompletadas: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    val fondo = when {
        esSeleccionado -> colores.primario
        esHoy -> colores.primarioSuave
        else -> Color.Transparent
    }
    val colorNumero = when {
        esSeleccionado -> colores.sobrePrimario
        esHoy -> colores.primario
        else -> colores.textoPrincipal
    }

    Column(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(fondo)
            .then(
                if (esHoy && !esSeleccionado) {
                    Modifier.border(1.5.dp, colores.primario, RoundedCornerShape(12.dp))
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "$dia",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (esSeleccionado || esHoy) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = colorNumero
        )

        Spacer(modifier = Modifier.height(3.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            if (tienePendientes) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (esSeleccionado) colores.acentoOroSuave else colores.acentoOro)
                )
            }
            if (tieneCompletadas) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (esSeleccionado) colores.sobrePrimario else colores.exito)
                )
            }
        }
    }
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
    esNocturno: Boolean,
    onClick: () -> Unit
) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp

    val colorDificultad = when {
        mision.dificultad.contains("Oro", ignoreCase = true) -> colores.acentoOro
        mision.dificultad.contains("Plata", ignoreCase = true) -> {
            if (esNocturno) Color(0xFFCBD5E1) else RankSilver
        }
        else -> {
            if (esNocturno) Color(0xFFE09F5A) else RankBronze
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = colores.superficie),
        border = BorderStroke(
            width = grosorBorde,
            color = if (mision.completada) colores.exito else colores.borde
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (mision.completada) Icons.Default.CheckCircle else Icons.Default.Schedule,
                contentDescription = null,
                tint = if (mision.completada) colores.exito else colores.primario,
                modifier = Modifier.size(24.dp)
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mision.titulo,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colores.textoPrincipal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${mision.asignatura} • $fechaVisible",
                    style = MaterialTheme.typography.bodySmall,
                    color = colores.textoSecundario,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = colorDificultad.copy(alpha = 0.16f)
            ) {
                Text(
                    text = "+${mision.recompensaXp} XP",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = colorDificultad,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

private fun formatearFechaChile(anio: Int, mesCeroBase: Int, dia: Int): String {
    return String.format(LocaleChileCalendario, "%02d-%d-%04d", dia, mesCeroBase + 1, anio)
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