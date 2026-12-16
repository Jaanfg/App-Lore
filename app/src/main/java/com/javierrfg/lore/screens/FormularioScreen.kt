package com.javierrfg.lore.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.javierrfg.lore.data.Item
import com.javierrfg.lore.model.IdiomaLore
import com.javierrfg.lore.ui.theme.*
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

private val LocaleChileFormulario: Locale = Locale.Builder()
    .setLanguage("es")
    .setRegion("CL")
    .build()

private val ZonaChileFormulario: TimeZone = TimeZone.getTimeZone("America/Santiago")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormularioScreen(
    misionAEditar: Item?,
    fechaPreseleccionada: String? = null,
    onGuardarMision: (String, String, String, String, String) -> Unit,
    onVolver: () -> Unit
) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp
    val esIngles = LocalLorePreferencias.current.idioma == IdiomaLore.INGLES
    val esEdicion = misionAEditar != null

    var titulo by remember(misionAEditar) { mutableStateOf(misionAEditar?.titulo ?: "") }
    var asignatura by remember(misionAEditar) { mutableStateOf(misionAEditar?.asignatura ?: "") }
    var dificultad by remember(misionAEditar) {
        mutableStateOf(misionAEditar?.dificultad ?: "Plata (Media)")
    }
    var fechaEntrega by remember(misionAEditar, fechaPreseleccionada) {
        mutableStateOf(misionAEditar?.fechaEntrega ?: fechaPreseleccionada ?: "")
    }
    var descripcion by remember(misionAEditar) { mutableStateOf(misionAEditar?.descripcion ?: "") }
    var mensajeError by remember { mutableStateOf<String?>(null) }
    var mostrarSelectorFecha by remember { mutableStateOf(false) }

    val opcionesDificultad = listOf(
        "Bronce (Fácil)",
        "Plata (Media)",
        "Oro (Difícil)"
    )

    val coloresCampo = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colores.fondo,
        unfocusedContainerColor = colores.fondo,
        focusedBorderColor = colores.primario,
        unfocusedBorderColor = colores.borde,
        focusedLabelColor = colores.primario,
        unfocusedLabelColor = colores.textoSecundario,
        focusedTextColor = colores.textoPrincipal,
        unfocusedTextColor = colores.textoPrincipal,
        focusedPlaceholderColor = colores.textoSecundario,
        unfocusedPlaceholderColor = colores.textoSecundario,
        cursorColor = colores.primario
    )

    if (mostrarSelectorFecha) {
        DialogoSelectorFechaChile(
            fechaInicial = fechaEntrega,
            onConfirmarFecha = { nuevaFecha ->
                fechaEntrega = nuevaFecha
                mensajeError = null
                mostrarSelectorFecha = false
            },
            onCerrar = { mostrarSelectorFecha = false }
        )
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
                                text = if (esEdicion) {
                                    loreTexto("Editar Misión", "Edit Quest")
                                } else {
                                    loreTexto("Crear Nueva Misión", "Create New Quest")
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = colores.textoPrincipal
                            )
                        }
                    )
                    HorizontalDivider(thickness = grosorBorde, color = colores.borde)
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = colores.superficie),
                    border = BorderStroke(grosorBorde, colores.borde)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        OutlinedTextField(
                            value = titulo,
                            onValueChange = {
                                titulo = it
                                mensajeError = null
                            },
                            label = { Text(loreTexto("Título de la misión *", "Quest title *")) },
                            placeholder = {
                                Text(
                                    loreTexto(
                                        "Ej: Evaluación 2 de Apps Móviles",
                                        "E.g.: Mobile Apps Exam 2"
                                    )
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = coloresCampo,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = asignatura,
                            onValueChange = {
                                asignatura = it
                                mensajeError = null
                            },
                            label = { Text(loreTexto("Asignatura *", "Subject *")) },
                            placeholder = {
                                Text(
                                    loreTexto(
                                        "Ej: Programación de Aplicaciones Móviles",
                                        "E.g.: Mobile App Development"
                                    )
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = coloresCampo,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = fechaEntrega,
                                onValueChange = {},
                                readOnly = true,
                                label = {
                                    Text(
                                        loreTexto(
                                            "Fecha límite (dd-m-yyyy) *",
                                            "Due date (dd-m-yyyy) *"
                                        )
                                    )
                                },
                                placeholder = { Text(loreTexto("Ej: 24-11-2026", "E.g.: 24-11-2026")) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = LoreIcons.Calendario,
                                        contentDescription = loreTexto("Seleccionar fecha", "Select date"),
                                        tint = colores.primario
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = coloresCampo,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clickable { mostrarSelectorFecha = true }
                            )
                        }

                        Text(
                            text = loreTexto(
                                "Nivel de dificultad y recompensa:",
                                "Difficulty tier and reward:"
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            color = colores.textoPrincipal
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            opcionesDificultad.forEach { opcion ->
                                val seleccionada = dificultad == opcion
                                val etiquetaCorta = when {
                                    opcion.contains("Oro") -> loreTexto("Oro (500 XP)", "Gold (500 XP)")
                                    opcion.contains("Plata") -> loreTexto("Plata (300 XP)", "Silver (300 XP)")
                                    else -> loreTexto("Bronce (150 XP)", "Bronze (150 XP)")
                                }
                                FilterChip(
                                    selected = seleccionada,
                                    onClick = { dificultad = opcion },
                                    label = {
                                        Text(
                                            text = etiquetaCorta,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = colores.fondo,
                                        labelColor = colores.textoPrincipal,
                                        selectedContainerColor = colores.primario,
                                        selectedLabelColor = colores.sobrePrimario
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = seleccionada,
                                        borderColor = colores.borde,
                                        selectedBorderColor = colores.acentoOro,
                                        borderWidth = grosorBorde,
                                        selectedBorderWidth = grosorBorde
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = descripcion,
                            onValueChange = {
                                descripcion = it
                                mensajeError = null
                            },
                            label = { Text(loreTexto("Descripción del encargo *", "Quest description *")) },
                            placeholder = {
                                Text(
                                    loreTexto(
                                        "Detalla qué debes estudiar, desarrollar o entregar...",
                                        "Describe what you need to study, build, or submit..."
                                    )
                                )
                            },
                            minLines = 3,
                            shape = RoundedCornerShape(12.dp),
                            colors = coloresCampo,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (mensajeError != null) {
                            Surface(
                                color = colores.errorSuave,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(grosorBorde, colores.error),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = LoreIcons.Advertencia,
                                        contentDescription = null,
                                        tint = colores.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = mensajeError ?: "",
                                        color = colores.error,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                when {
                                    titulo.trim().length < 3 -> {
                                        mensajeError = if (esIngles) {
                                            "Title must be at least 3 characters long."
                                        } else {
                                            "El título debe tener al menos 3 caracteres."
                                        }
                                    }
                                    asignatura.trim().length < 3 -> {
                                        mensajeError = if (esIngles) {
                                            "Enter a valid subject (minimum 3 characters)."
                                        } else {
                                            "Ingresa una asignatura válida (mínimo 3 caracteres)."
                                        }
                                    }
                                    fechaEntrega.trim().length < 3 -> {
                                        mensajeError = if (esIngles) {
                                            "Select a due date from the calendar."
                                        } else {
                                            "Selecciona una fecha límite en el calendario."
                                        }
                                    }
                                    descripcion.trim().length < 3 -> {
                                        mensajeError = if (esIngles) {
                                            "Add a description of at least 3 characters."
                                        } else {
                                            "Agrega una descripción de al menos 3 caracteres."
                                        }
                                    }
                                    else -> {
                                        onGuardarMision(
                                            titulo,
                                            asignatura,
                                            dificultad,
                                            descripcion,
                                            fechaEntrega
                                        )
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colores.primario,
                                contentColor = colores.sobrePrimario
                            ),
                            border = BorderStroke(grosorBorde, colores.acentoOro),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Icon(LoreIcons.Guardar, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (esEdicion) {
                                    loreTexto("Guardar Cambios", "Save Changes")
                                } else {
                                    loreTexto("Guardar Misión", "Save Quest")
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DialogoSelectorFechaChile(
    fechaInicial: String,
    onConfirmarFecha: (String) -> Unit,
    onCerrar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp
    val esIngles = LocalLorePreferencias.current.idioma == IdiomaLore.INGLES

    val hoyCal = remember { Calendar.getInstance(ZonaChileFormulario, LocaleChileFormulario) }
    val anioHoy = hoyCal.get(Calendar.YEAR)
    val mesHoy = hoyCal.get(Calendar.MONTH)
    val diaHoy = hoyCal.get(Calendar.DAY_OF_MONTH)
    val fechaHoyTexto = remember {
        String.format(LocaleChileFormulario, "%02d-%d-%04d", diaHoy, mesHoy + 1, anioHoy)
    }

    val partesIniciales = remember(fechaInicial) {
        val partes = fechaInicial.trim().split("-")
        if (partes.size == 3) {
            val d = partes[0].toIntOrNull()
            val m = partes[1].toIntOrNull()
            val a = partes[2].toIntOrNull()
            if (d != null && m != null && a != null && m in 1..12 && d in 1..31 && a >= 2000) {
                Triple(a, m - 1, d)
            } else null
        } else null
    }

    var anioMostrado by remember { mutableStateOf(partesIniciales?.first ?: anioHoy) }
    var mesMostrado by remember { mutableStateOf(partesIniciales?.second ?: mesHoy) }
    var fechaTemp by remember {
        val inicio = partesIniciales?.let { (a, m, d) ->
            String.format(LocaleChileFormulario, "%02d-%d-%04d", d, m + 1, a)
        } ?: fechaHoyTexto
        mutableStateOf(inicio)
    }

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
        val cal = Calendar.getInstance(ZonaChileFormulario, LocaleChileFormulario).apply {
            set(Calendar.YEAR, anioMostrado)
            set(Calendar.MONTH, mesMostrado)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val primerDia = cal.get(Calendar.DAY_OF_WEEK)
        val espaciosIniciales = if (primerDia == Calendar.SUNDAY) 6 else primerDia - Calendar.MONDAY
        val diasEnMes = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        buildList<Int?> {
            repeat(espaciosIniciales) { add(null) }
            for (dia in 1..diasEnMes) add(dia)
            while (size % 7 != 0) add(null)
        }
    }

    val semanas = remember(celdasMes) { celdasMes.chunked(7) }

    Dialog(onDismissRequest = onCerrar) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficie),
            border = BorderStroke(grosorBorde, colores.primario),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = loreTexto("Seleccionar fecha", "Select date"),
                            style = MaterialTheme.typography.labelMedium,
                            color = colores.textoSecundario
                        )
                        Text(
                            text = fechaTemp,
                            style = MaterialTheme.typography.titleLarge,
                            color = colores.primario
                        )
                    }
                    TextButton(
                        onClick = {
                            anioMostrado = anioHoy
                            mesMostrado = mesHoy
                            fechaTemp = fechaHoyTexto
                        }
                    ) {
                        Text(
                            text = loreTexto("Hoy", "Today"),
                            style = MaterialTheme.typography.labelLarge,
                            color = colores.primario
                        )
                    }
                }

                HorizontalDivider(color = colores.borde)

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
                            imageVector = LoreIcons.FlechaIzquierda,
                            contentDescription = loreTexto("Mes anterior", "Previous month"),
                            tint = colores.primario
                        )
                    }

                    Text(
                        text = "${nombresMeses[mesMostrado]} $anioMostrado",
                        style = MaterialTheme.typography.titleMedium,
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
                            imageVector = LoreIcons.FlechaDerecha,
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
                            style = MaterialTheme.typography.labelSmall,
                            color = colores.textoSecundario
                        )
                    }
                }

                semanas.forEach { semana ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        semana.forEach { dia ->
                            if (dia == null) {
                                Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                )
                            } else {
                                val fechaCelda = String.format(
                                    LocaleChileFormulario,
                                    "%02d-%d-%04d",
                                    dia,
                                    mesMostrado + 1,
                                    anioMostrado
                                )
                                val esSeleccionado = fechaCelda == fechaTemp
                                val esHoy = fechaCelda == fechaHoyTexto

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            when {
                                                esSeleccionado -> colores.primario
                                                esHoy -> colores.primarioSuave
                                                else -> Color.Transparent
                                            }
                                        )
                                        .then(
                                            if (esHoy && !esSeleccionado) {
                                                Modifier.border(
                                                    1.dp,
                                                    colores.primario,
                                                    RoundedCornerShape(10.dp)
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clickable { fechaTemp = fechaCelda },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$dia",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (esSeleccionado || esHoy) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = when {
                                            esSeleccionado -> colores.sobrePrimario
                                            esHoy -> colores.primario
                                            else -> colores.textoPrincipal
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onCerrar) {
                        Text(
                            text = loreTexto("Cancelar", "Cancel"),
                            style = MaterialTheme.typography.labelLarge,
                            color = colores.textoSecundario
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onConfirmarFecha(fechaTemp) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colores.primario,
                            contentColor = colores.sobrePrimario
                        )
                    ) {
                        Text(
                            text = loreTexto("Aceptar", "Accept"),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}