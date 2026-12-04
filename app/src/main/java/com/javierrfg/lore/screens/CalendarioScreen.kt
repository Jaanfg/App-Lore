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

    val nombresMeses = listOf(
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    )
    val diasSemana = listOf("L", "M", "M", "J", "V", "S", "D")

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
        containerColor = SurfaceBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CardWhite),
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                },
                title = {
                    Text(
                        text = "Calendario de Misiones",
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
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
                            contentDescription = "Ir a hoy",
                            tint = StudyPurplePrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Hoy",
                            color = StudyPurplePrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onCrearMisionEnFecha(fechaSeleccionada) },
                containerColor = StudyAmberAccent,
                contentColor = TextPrimary,
                shape = RoundedCornerShape(16.dp),
                icon = { Icon(Icons.Default.Add, contentDescription = "Agregar misión") },
                text = { Text("Agendar aquí", fontWeight = FontWeight.Bold) }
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
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    border = BorderStroke(1.dp, BorderSubtle),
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
                                    contentDescription = "Mes anterior",
                                    tint = StudyPurplePrimary
                                )
                            }

                            Text(
                                text = "${nombresMeses[mesMostrado]} $anioMostrado",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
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
                                    contentDescription = "Mes siguiente",
                                    tint = StudyPurplePrimary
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
                                    color = TextSecondary
                                )
                            }
                        }

                        HorizontalDivider(color = BorderSubtle)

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
                            LeyendaPunto(color = StudyAmberAccent, texto = "Pendiente")
                            Spacer(modifier = Modifier.width(16.dp))
                            LeyendaPunto(color = StatusSuccess, texto = "Completada")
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
                            text = "${formatearFechaLegibleChile(fechaSeleccionada, nombresMeses)} ($fechaSeleccionada)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = when (misionesDelDia.size) {
                                0 -> "Sin actividades agendadas para este día"
                                1 -> "1 actividad agendada"
                                else -> "${misionesDelDia.size} actividades agendadas"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }

                    OutlinedButton(
                        onClick = { onCrearMisionEnFecha(fechaSeleccionada) },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, StudyPurplePrimary),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = StudyPurplePrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Nueva",
                            color = StudyPurplePrimary,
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
                        colors = CardDefaults.cardColors(containerColor = CardWhite),
                        border = BorderStroke(1.dp, BorderSubtle)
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
                                tint = TextSecondary,
                                modifier = Modifier.size(30.dp)
                            )
                            Text(
                                text = "Día libre de misiones",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "Toca \"Agendar aquí\" para registrar una entrega o examen en esta fecha.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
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
                        onClick = { onSeleccionarMision(mision.id) }
                    )
                }
            }

            if (misionesSinFechaCalendario.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Otras misiones sin fecha de calendario",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextSecondary
                    )
                    Text(
                        text = "Ábrelas y presiona Editar para asignarles una fecha del calendario.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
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
    val fondo = when {
        esSeleccionado -> StudyPurplePrimary
        esHoy -> StudyPurpleSoft
        else -> Color.Transparent
    }
    val colorNumero = when {
        esSeleccionado -> Color.White
        esHoy -> StudyPurplePrimary
        else -> TextPrimary
    }

    Column(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(fondo)
            .then(
                if (esHoy && !esSeleccionado) {
                    Modifier.border(1.5.dp, StudyPurplePrimary, RoundedCornerShape(12.dp))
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
                        .background(if (esSeleccionado) StudyAmberSoft else StudyAmberAccent)
                )
            }
            if (tieneCompletadas) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (esSeleccionado) Color.White else StatusSuccess)
                )
            }
        }
    }
}

@Composable
private fun LeyendaPunto(color: Color, texto: String) {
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
            color = TextSecondary
        )
    }
}

@Composable
private fun TarjetaMisionCalendario(
    mision: Item,
    fechaVisible: String,
    onClick: () -> Unit
) {
    val colorDificultad = when {
        mision.dificultad.contains("Oro", ignoreCase = true) -> RankGold
        mision.dificultad.contains("Plata", ignoreCase = true) -> RankSilver
        else -> RankBronze
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        border = BorderStroke(
            width = 1.dp,
            color = if (mision.completada) StatusSuccess.copy(alpha = 0.5f) else BorderSubtle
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
                tint = if (mision.completada) StatusSuccess else StudyPurplePrimary,
                modifier = Modifier.size(24.dp)
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mision.titulo,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${mision.asignatura} • $fechaVisible",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = colorDificultad.copy(alpha = 0.14f)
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

private fun formatearFechaLegibleChile(fechaStr: String, nombresMeses: List<String>): String {
    val partes = fechaStr.split("-")
    if (partes.size != 3) return fechaStr
    val dia = partes[0].toIntOrNull() ?: return fechaStr
    val mes = partes[1].toIntOrNull() ?: return fechaStr
    val anio = partes[2].toIntOrNull() ?: return fechaStr
    val nombreMes = nombresMeses.getOrNull(mes - 1) ?: return fechaStr
    return "$dia de $nombreMes, $anio"
}