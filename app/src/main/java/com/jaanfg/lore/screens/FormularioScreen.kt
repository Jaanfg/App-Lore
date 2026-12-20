package com.jaanfg.lore.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.jaanfg.lore.data.Item
import com.jaanfg.lore.model.IdiomaLore
import com.jaanfg.lore.ui.theme.*
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

private val LocaleChileFormulario: Locale = Locale.Builder()
    .setLanguage("es")
    .setRegion("CL")
    .build()

private val ZonaChileFormulario: TimeZone = TimeZone.getTimeZone("America/Santiago")

private data class OpcionDificultadForm(
    val valor: String,
    val tituloEs: String,
    val tituloEn: String,
    val xpTexto: String
)

private val OpcionesDificultadFormulario = listOf(
    OpcionDificultadForm("Bronce (Fácil)", "Bronce", "Bronze", "+150 XP"),
    OpcionDificultadForm("Plata (Media)", "Plata", "Silver", "+300 XP"),
    OpcionDificultadForm("Oro (Difícil)", "Oro", "Gold", "+500 XP")
)

private val MesesFormularioEs = listOf(
    "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
    "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
)

private val MesesFormularioEn = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December"
)

private val DiasSemanaFormularioEs = listOf("L", "M", "M", "J", "V", "S", "D")
private val DiasSemanaFormularioEn = listOf("M", "T", "W", "T", "F", "S", "S")

private fun calcularFechaRelativaChile(diasExtra: Int): String {
    val cal = Calendar.getInstance(ZonaChileFormulario, LocaleChileFormulario).apply {
        add(Calendar.DAY_OF_YEAR, diasExtra)
    }
    return String.format(
        LocaleChileFormulario,
        "%02d-%d-%04d",
        cal.get(Calendar.DAY_OF_MONTH),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.YEAR)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormularioScreen(
    misionAEditar: Item?,
    fechaPreseleccionada: String? = null,
    asignaturasCursando: List<String> = emptyList(),
    onGuardarMision: (String, String, String, String, String) -> Unit,
    onVolver: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val esIngles = LocalLoreIdioma.current == IdiomaLore.INGLES
    val focusManager = LocalFocusManager.current
    val esEdicion = misionAEditar != null

    val fechaHoy = remember { calcularFechaRelativaChile(0) }
    val fechaManana = remember { calcularFechaRelativaChile(1) }
    val fechaProximaSemana = remember { calcularFechaRelativaChile(7) }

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
                    HorizontalDivider(thickness = bordeSutil, color = colores.borde)
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = colores.superficie),
                    border = BorderStroke(bordeSutil, colores.borde),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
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
                                        "Ej: Certamen 2, Ensayo o Exposición",
                                        "E.g.: Midterm Exam, Essay, or Presentation"
                                    )
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            ),
                            shape = RoundedCornerShape(12.dp),
                            colors = loreTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                            "Ej: Anatomía, Derecho, Cálculo, Historia...",
                                            "E.g.: Anatomy, Law, Calculus, History..."
                                        )
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Next
                                ),
                                keyboardActions = KeyboardActions(
                                    onNext = {
                                        focusManager.clearFocus()
                                        mostrarSelectorFecha = true
                                    }
                                ),
                                shape = RoundedCornerShape(12.dp),
                                colors = loreTextFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (asignaturasCursando.isNotEmpty()) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(asignaturasCursando, key = { it }) { ramo ->
                                        val seleccionado = asignatura.trim().equals(ramo.trim(), ignoreCase = true)
                                        FilterChip(
                                            selected = seleccionado,
                                            onClick = {
                                                asignatura = ramo
                                                mensajeError = null
                                            },
                                            label = {
                                                Text(
                                                    text = ramo,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                containerColor = colores.superficieSutil,
                                                labelColor = colores.textoPrincipal,
                                                selectedContainerColor = colores.primarioHero,
                                                selectedLabelColor = colores.sobrePrimarioHero
                                            ),
                                            border = FilterChipDefaults.filterChipBorder(
                                                enabled = true,
                                                selected = seleccionado,
                                                borderColor = colores.borde,
                                                selectedBorderColor = colores.acentoOro,
                                                borderWidth = bordeSutil,
                                                selectedBorderWidth = bordeDestacado
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = fechaEntrega,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = {
                                        Text(loreTexto("Fecha límite *", "Due date *"))
                                    },
                                    placeholder = { Text(loreTexto("Seleccionar fecha", "Select date")) },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = LoreIcons.Calendario,
                                            contentDescription = loreTexto("Seleccionar fecha", "Select date"),
                                            tint = colores.primario
                                        )
                                    },
                                    textStyle = MaterialTheme.typography.bodyLarge.conNumerosTabulares(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = loreTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            focusManager.clearFocus()
                                            mostrarSelectorFecha = true
                                        }
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    Triple(loreTexto("Hoy", "Today"), fechaHoy, 0),
                                    Triple(loreTexto("Mañana", "Tomorrow"), fechaManana, 1),
                                    Triple(loreTexto("+7 días", "+7 days"), fechaProximaSemana, 7)
                                ).forEach { (etiqueta, fechaValor, _) ->
                                    val seleccionada = fechaEntrega == fechaValor
                                    FilterChip(
                                        selected = seleccionada,
                                        onClick = {
                                            focusManager.clearFocus()
                                            fechaEntrega = fechaValor
                                            mensajeError = null
                                        },
                                        label = {
                                            Text(
                                                text = etiqueta,
                                                style = MaterialTheme.typography.labelSmall,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = colores.superficieSutil,
                                            labelColor = colores.textoPrincipal,
                                            selectedContainerColor = colores.primarioHero,
                                            selectedLabelColor = colores.sobrePrimarioHero
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = seleccionada,
                                            borderColor = colores.borde,
                                            selectedBorderColor = colores.acentoOro,
                                            borderWidth = bordeSutil,
                                            selectedBorderWidth = bordeDestacado
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                OpcionesDificultadFormulario.forEach { opcion ->
                                    val seleccionada = dificultad == opcion.valor
                                    val colorMetal = when {
                                        opcion.valor.contains("Oro", ignoreCase = true) -> colores.rangoOro
                                        opcion.valor.contains("Plata", ignoreCase = true) -> colores.rangoPlata
                                        else -> colores.rangoBronce
                                    }

                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                focusManager.clearFocus()
                                                dificultad = opcion.valor
                                            },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (seleccionada) colores.primarioHero else colores.superficieSutil,
                                        border = BorderStroke(
                                            width = if (seleccionada) bordeDestacado else bordeSutil,
                                            color = if (seleccionada) colores.acentoOro else colores.borde
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 6.dp, vertical = 10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = loreTexto(opcion.tituloEs, opcion.tituloEn),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (seleccionada) colores.sobrePrimarioHero else colores.textoPrincipal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = opcion.xpTexto,
                                                style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (seleccionada) colores.acentoOro else colorMetal,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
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
                                        "Detalla los temas a estudiar, leer o entregar...",
                                        "Describe the topics to study, read, or submit..."
                                    )
                                )
                            },
                            minLines = 3,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences
                            ),
                            shape = RoundedCornerShape(12.dp),
                            colors = loreTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (mensajeError != null) {
                            AvisoEstadoLore(mensaje = mensajeError!!, esError = true)
                        }

                        Button(
                            onClick = {
                                focusManager.clearFocus()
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
                                containerColor = colores.primarioHero,
                                contentColor = colores.sobrePrimarioHero
                            ),
                            border = BorderStroke(bordeDestacado, colores.acentoOro),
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
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val esIngles = LocalLoreIdioma.current == IdiomaLore.INGLES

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

    var anioMostrado by remember { mutableIntStateOf(partesIniciales?.first ?: anioHoy) }
    var mesMostrado by remember { mutableIntStateOf(partesIniciales?.second ?: mesHoy) }
    var fechaTemp by remember {
        val inicio = partesIniciales?.let { (a, m, d) ->
            String.format(LocaleChileFormulario, "%02d-%d-%04d", d, m + 1, a)
        } ?: fechaHoyTexto
        mutableStateOf(inicio)
    }

    val nombresMeses = if (esIngles) MesesFormularioEn else MesesFormularioEs
    val diasSemana = if (esIngles) DiasSemanaFormularioEn else DiasSemanaFormularioEs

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
            colors = CardDefaults.cardColors(containerColor = colores.superficieElevada),
            border = BorderStroke(bordeDestacado, colores.primario),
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
                            style = MaterialTheme.typography.titleLarge.conNumerosTabulares(),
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
                        style = MaterialTheme.typography.titleMedium.conNumerosTabulares(),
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
                                                esSeleccionado -> colores.primarioHero
                                                esHoy -> colores.primarioSuave
                                                else -> Color.Transparent
                                            }
                                        )
                                        .then(
                                            when {
                                                esSeleccionado -> Modifier.border(
                                                    1.dp,
                                                    colores.acentoOro,
                                                    RoundedCornerShape(10.dp)
                                                )
                                                esHoy -> Modifier.border(
                                                    1.dp,
                                                    colores.primario,
                                                    RoundedCornerShape(10.dp)
                                                )
                                                else -> Modifier
                                            }
                                        )
                                        .clickable { fechaTemp = fechaCelda },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$dia",
                                        style = MaterialTheme.typography.bodyMedium.conNumerosTabulares(),
                                        fontWeight = if (esSeleccionado || esHoy) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = when {
                                            esSeleccionado -> colores.sobrePrimarioHero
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
                            containerColor = colores.primarioHero,
                            contentColor = colores.sobrePrimarioHero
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