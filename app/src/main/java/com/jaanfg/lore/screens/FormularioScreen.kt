package com.jaanfg.lore.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.jaanfg.lore.audio.EfectoSonidoLore
import com.jaanfg.lore.audio.LocalLoreFeedback
import com.jaanfg.lore.audio.PatronHapticoLore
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

private enum class TipoEntregaRapida(
    val es: String,
    val en: String,
    val dificultadSugerida: String
) {
    CERTAMEN("Certamen / Solemne", "Midterm / Exam", "Oro (Difícil)"),
    CONTROL("Control / Quiz", "Quiz", "Plata (Media)"),
    LABORATORIO("Laboratorio", "Lab", "Plata (Media)"),
    INFORME("Informe / Proyecto", "Report / Project", "Oro (Difícil)"),
    ESTUDIO("Estudio / Guía", "Study / Guide", "Bronce (Fácil)")
}

private enum class AccesoRapidoFecha(val es: String, val en: String, val diasExtra: Int) {
    HOY("Hoy", "Today", 0),
    MANANA("Mañana", "Tomorrow", 1),
    SEMANA("+7 días", "+7 days", 7)
}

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
    val esIngles = LocalLoreIdioma.current == IdiomaLore.INGLES
    val feedback = LocalLoreFeedback.current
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
    var tipoEntrega by remember(misionAEditar) { mutableStateOf<TipoEntregaRapida?>(null) }
    var ponderacionTexto by remember(misionAEditar) { mutableStateOf("") }
    var fechaEntrega by remember(misionAEditar, fechaPreseleccionada) {
        mutableStateOf(misionAEditar?.fechaEntrega ?: fechaPreseleccionada ?: fechaHoy)
    }
    var descripcion by remember(misionAEditar) { mutableStateOf(misionAEditar?.descripcion ?: "") }
    var mensajeError by remember { mutableStateOf<String?>(null) }
    var mostrarSelectorFecha by remember { mutableStateOf(false) }

    val accesoFechaSeleccionado = remember(fechaEntrega, fechaHoy, fechaManana, fechaProximaSemana) {
        when (fechaEntrega) {
            fechaHoy -> AccesoRapidoFecha.HOY
            fechaManana -> AccesoRapidoFecha.MANANA
            fechaProximaSemana -> AccesoRapidoFecha.SEMANA
            else -> null
        }
    }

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
                                    loreTexto("Nueva Misión", "New Quest")
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = colores.textoPrincipal
                            )
                        }
                    )
                    HorizontalDivider(thickness = bordeSutil, color = colores.borde.copy(alpha = 0.7f))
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
                LoreExpressiveCard(
                    modifier = Modifier.fillMaxWidth(),
                    radio = LoreRadios.Hero,
                    colorFondo = colores.superficie,
                    elevacion = 2.dp
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Chips rápidos de tipo de entrega (auto-sugieren dificultad)
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text(
                                text = loreTexto("Tipo de entrega (auto-sugiere XP):", "Evaluation type (auto-suggests XP):"),
                                style = MaterialTheme.typography.labelMedium,
                                color = colores.textoSecundario
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(TipoEntregaRapida.entries, key = { it.name }) { tipo ->
                                    val activo = tipoEntrega == tipo
                                    FilterChip(
                                        selected = activo,
                                        onClick = {
                                            feedback.vibrar(PatronHapticoLore.LIGERO)
                                            if (activo) {
                                                tipoEntrega = null
                                            } else {
                                                tipoEntrega = tipo
                                                dificultad = tipo.dificultadSugerida
                                            }
                                        },
                                        shape = CircleShape,
                                        label = {
                                            Text(
                                                text = loreTexto(tipo.es, tipo.en),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (activo) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = colores.superficieSutil,
                                            labelColor = colores.textoPrincipal,
                                            selectedContainerColor = colores.primarioSuave,
                                            selectedLabelColor = colores.primario
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = activo,
                                            borderColor = colores.borde.copy(alpha = 0.65f),
                                            selectedBorderColor = colores.primario,
                                            borderWidth = bordeSutil,
                                            selectedBorderWidth = 1.5.dp
                                        )
                                    )
                                }
                            }
                        }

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
                                        "Ej: Certamen 2 de Bases de Datos",
                                        "E.g.: Databases Midterm 2"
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
                            shape = RoundedCornerShape(LoreRadios.Campo),
                            colors = loreTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Asignatura + chips rápidos de ramos cursando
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
                                            "Ej: Cálculo II, Anatomía, Derecho...",
                                            "E.g.: Calculus II, Anatomy, Law..."
                                        )
                                    )
                                },
                                leadingIcon = { Icon(LoreIcons.Asignatura, null, tint = colores.primario) },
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
                                shape = RoundedCornerShape(LoreRadios.Campo),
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
                                                feedback.vibrar(PatronHapticoLore.LIGERO)
                                                asignatura = ramo
                                                mensajeError = null
                                            },
                                            shape = CircleShape,
                                            label = {
                                                Text(
                                                    text = ramo,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (seleccionado) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                containerColor = colores.grimorioSuave.copy(alpha = 0.65f),
                                                labelColor = colores.textoPrincipal,
                                                selectedContainerColor = colores.grimorio,
                                                selectedLabelColor = Color.White
                                            ),
                                            border = FilterChipDefaults.filterChipBorder(
                                                enabled = true,
                                                selected = seleccionado,
                                                borderColor = colores.grimorio.copy(alpha = 0.35f),
                                                selectedBorderColor = colores.grimorio,
                                                borderWidth = 1.dp,
                                                selectedBorderWidth = 1.5.dp
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        // Fecha límite + Ponderación % (opcional)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(modifier = Modifier.weight(1.45f)) {
                                    OutlinedTextField(
                                        value = fechaEntrega,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text(loreTexto("Fecha límite *", "Due date *")) },
                                        placeholder = { Text(loreTexto("Elegir fecha", "Pick date")) },
                                        trailingIcon = {
                                            Icon(
                                                imageVector = LoreIcons.Calendario,
                                                contentDescription = loreTexto("Seleccionar fecha", "Select date"),
                                                tint = colores.primario
                                            )
                                        },
                                        textStyle = MaterialTheme.typography.bodyMedium.conNumerosTabulares(),
                                        singleLine = true,
                                        shape = RoundedCornerShape(LoreRadios.Campo),
                                        colors = loreTextFieldColors(),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .clip(RoundedCornerShape(LoreRadios.Campo))
                                            .clickable {
                                                focusManager.clearFocus()
                                                mostrarSelectorFecha = true
                                            }
                                    )
                                }

                                OutlinedTextField(
                                    value = ponderacionTexto,
                                    onValueChange = { entrada ->
                                        val limpio = entrada.filter { it.isDigit() }.take(3)
                                        val num = limpio.toIntOrNull()
                                        if (limpio.isEmpty() || (num != null && num in 0..100)) {
                                            ponderacionTexto = limpio
                                        }
                                    },
                                    label = { Text(loreTexto("Peso %", "Weight %")) },
                                    placeholder = { Text("25") },
                                    suffix = { Text("%", color = colores.textoSecundario) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Next
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                    ),
                                    shape = RoundedCornerShape(LoreRadios.Campo),
                                    colors = loreTextFieldColors(),
                                    modifier = Modifier.weight(0.78f)
                                )
                            }

                            LoreConnectedButtonGroup(
                                opciones = AccesoRapidoFecha.entries,
                                seleccionada = accesoFechaSeleccionado,
                                etiqueta = { opcion ->
                                    opcion?.let { if (esIngles) it.en else it.es }.orEmpty()
                                },
                                onSeleccionar = { opcion ->
                                    if (opcion != null) {
                                        focusManager.clearFocus()
                                        feedback.vibrar(PatronHapticoLore.LIGERO)
                                        fechaEntrega = when (opcion) {
                                            AccesoRapidoFecha.HOY -> fechaHoy
                                            AccesoRapidoFecha.MANANA -> fechaManana
                                            AccesoRapidoFecha.SEMANA -> fechaProximaSemana
                                        }
                                        mensajeError = null
                                    }
                                },
                                colorActivoFondo = colores.primarioHero,
                                colorActivoTexto = colores.sobrePrimarioHero
                            )
                        }

                        // Nivel de dificultad metálico M3 Expressive
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = loreTexto(
                                    "Rango de dificultad y XP:",
                                    "Difficulty tier & XP:"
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
                                    val interaccion = remember { MutableInteractionSource() }
                                    val colorMetal = when {
                                        opcion.valor.contains("Oro", ignoreCase = true) -> colores.rangoOro
                                        opcion.valor.contains("Plata", ignoreCase = true) -> colores.rangoPlata
                                        else -> colores.rangoBronce
                                    }

                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .loreSpringPress(interaccion, escalaPresionado = 0.96f)
                                            .clip(RoundedCornerShape(LoreRadios.Campo))
                                            .clickable(
                                                interactionSource = interaccion,
                                                indication = ripple(),
                                                onClick = {
                                                    focusManager.clearFocus()
                                                    feedback.vibrar(PatronHapticoLore.LIGERO)
                                                    dificultad = opcion.valor
                                                }
                                            ),
                                        shape = RoundedCornerShape(LoreRadios.Campo),
                                        color = if (seleccionada) colorMetal.copy(alpha = 0.18f) else colores.superficieSutil,
                                        border = BorderStroke(
                                            width = if (seleccionada) 2.dp else bordeSutil,
                                            color = if (seleccionada) colorMetal else colores.borde.copy(alpha = 0.65f)
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 6.dp, vertical = 11.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = LoreIcons.Trofeo,
                                                contentDescription = null,
                                                tint = colorMetal,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = loreTexto(opcion.tituloEs, opcion.tituloEn),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = colores.textoPrincipal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = opcion.xpTexto,
                                                style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                                fontWeight = FontWeight.ExtraBold,
                                                color = colorMetal,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Descripción OPCIONAL (cero fricción)
                        OutlinedTextField(
                            value = descripcion,
                            onValueChange = {
                                descripcion = it
                                mensajeError = null
                            },
                            label = { Text(loreTexto("Notas o temas (opcional)", "Notes or topics (optional)")) },
                            placeholder = {
                                Text(
                                    loreTexto(
                                        "Ej: Capítulos 3 y 4, llevar calculadora...",
                                        "E.g.: Chapters 3 & 4, bring calculator..."
                                    )
                                )
                            },
                            minLines = 2,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences
                            ),
                            shape = RoundedCornerShape(LoreRadios.Campo),
                            colors = loreTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (mensajeError != null) {
                            AvisoEstadoLore(mensaje = mensajeError!!, esError = true)
                        }

                        LoreExpressivePrimaryButton(
                            texto = if (esEdicion) {
                                loreTexto("Guardar Cambios", "Save Changes")
                            } else {
                                loreTexto("Guardar Misión", "Save Quest")
                            },
                            icono = LoreIcons.Guardar,
                            onClick = {
                                focusManager.clearFocus()
                                when {
                                    titulo.trim().length < 2 -> {
                                        mensajeError = if (esIngles) {
                                            "Enter a title (at least 2 characters)."
                                        } else {
                                            "Ingresa un título de al menos 2 caracteres."
                                        }
                                    }
                                    asignatura.trim().length < 2 -> {
                                        mensajeError = if (esIngles) {
                                            "Enter a subject name."
                                        } else {
                                            "Ingresa una asignatura."
                                        }
                                    }
                                    fechaEntrega.trim().length < 6 -> {
                                        mensajeError = if (esIngles) {
                                            "Select a due date from the calendar."
                                        } else {
                                            "Selecciona una fecha límite."
                                        }
                                    }
                                    else -> {
                                        feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.EXITO, 0.65f)
                                        val prefijos = buildList {
                                            tipoEntrega?.let { add(if (esIngles) it.en else it.es) }
                                            ponderacionTexto.toIntOrNull()?.takeIf { it > 0 }?.let {
                                                add(if (esIngles) "Weight: $it%" else "Ponderación: $it%")
                                            }
                                        }
                                        val notasLimpias = descripcion.trim()
                                        val descripcionFinal = when {
                                            prefijos.isNotEmpty() && notasLimpias.isNotBlank() ->
                                                "${prefijos.joinToString(" · ")}\n$notasLimpias"
                                            prefijos.isNotEmpty() ->
                                                prefijos.joinToString(" · ")
                                            notasLimpias.isNotBlank() -> notasLimpias
                                            else -> if (esIngles) "Quest for ${asignatura.trim()}" else "Entrega de ${asignatura.trim()}"
                                        }
                                        onGuardarMision(
                                            titulo.trim(),
                                            asignatura.trim(),
                                            dificultad,
                                            descripcionFinal,
                                            fechaEntrega.trim()
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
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
            shape = RoundedCornerShape(LoreRadios.Hero),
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

                HorizontalDivider(color = colores.borde.copy(alpha = 0.7f))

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
                                        .clip(CircleShape)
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
                                                    1.2.dp,
                                                    colores.acentoOro,
                                                    CircleShape
                                                )
                                                esHoy -> Modifier.border(
                                                    1.2.dp,
                                                    colores.primario,
                                                    CircleShape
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
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onCerrar) {
                        Text(
                            text = loreTexto("Cancelar", "Cancel"),
                            style = MaterialTheme.typography.labelLarge,
                            color = colores.textoSecundario
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    LoreExpressivePrimaryButton(
                        texto = loreTexto("Aceptar", "Accept"),
                        altura = 44.dp,
                        onClick = { onConfirmarFecha(fechaTemp) }
                    )
                }
            }
        }
    }
}