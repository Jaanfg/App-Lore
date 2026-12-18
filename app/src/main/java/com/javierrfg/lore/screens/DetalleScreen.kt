package com.javierrfg.lore.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.javierrfg.lore.audio.EfectoSonidoLore
import com.javierrfg.lore.audio.LocalLoreFeedback
import com.javierrfg.lore.audio.PatronHapticoLore
import com.javierrfg.lore.data.Item
import com.javierrfg.lore.model.IdiomaLore
import com.javierrfg.lore.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

private enum class ArquetipoJefe(val etiquetaEs: String, val etiquetaEn: String) {
    CABALLERO("Caballero Oscuro", "Dark Knight"),
    MAGO("Mago Arcano", "Arcane Mage"),
    BESTIA("Bestia Ancestral", "Ancient Beast")
}

private data class JefeBestiario(
    val nombreEs: String,
    val nombreEn: String,
    val arquetipo: ArquetipoJefe,
    val fraseInicioEs: String,
    val fraseInicioEn: String,
    val fraseFuriosoEs: String,
    val fraseFuriosoEn: String,
    val fraseCriticaEs: String,
    val fraseCriticaEn: String
)

private data class EventoGolpeVisual(
    val id: Int,
    val dano: Int,
    val esCritico: Boolean
)

private val JefesBronce = listOf(
    JefeBestiario(
        nombreEs = "Escudero de Ceniza",
        nombreEn = "Ash Squire",
        arquetipo = ArquetipoJefe.CABALLERO,
        fraseInicioEs = "Alza su escudo oxidado bloqueando tu avance.",
        fraseInicioEn = "Raises its rusted shield to block your path.",
        fraseFuriosoEs = "Su armadura cruje bajo tu constancia.",
        fraseFuriosoEn = "Its armor cracks under your steady focus.",
        fraseCriticaEs = "El Escudero vacila y pierde su postura.",
        fraseCriticaEn = "The Squire staggers and loses its stance."
    ),
    JefeBestiario(
        nombreEs = "Duende de la Distracción",
        nombreEn = "Goblin of Distraction",
        arquetipo = ArquetipoJefe.BESTIA,
        fraseInicioEs = "Susurra excusas para que mires el celular.",
        fraseInicioEn = "Whispers excuses to make you check your phone.",
        fraseFuriosoEs = "Retrocede chillando ante tu concentración.",
        fraseFuriosoEn = "Hisses and recoils from your sharp focus.",
        fraseCriticaEs = "Sus trucos fallan; está a punto de huir.",
        fraseCriticaEn = "Its tricks fail; it is about to flee."
    ),
    JefeBestiario(
        nombreEs = "Aprendiz de Sombras",
        nombreEn = "Shadow Acolyte",
        arquetipo = ArquetipoJefe.MAGO,
        fraseInicioEs = "Invoca neblina mental sobre tus apuntes.",
        fraseInicioEn = "Summons mental fog over your notes.",
        fraseFuriosoEs = "Sus runas parpadean mientras avanzas.",
        fraseFuriosoEn = "Its runes flicker as you press forward.",
        fraseCriticaEs = "Su hechizo se deshace por completo.",
        fraseCriticaEn = "Its spell is unraveling completely."
    ),
    JefeBestiario(
        nombreEs = "Lobo de Bruma",
        nombreEn = "Mist Wolf",
        arquetipo = ArquetipoJefe.BESTIA,
        fraseInicioEs = "Acecha en silencio esperando una pausa.",
        fraseInicioEn = "Stalks silently waiting for a lapse.",
        fraseFuriosoEs = "Gruñe acorralado por tu ritmo firme.",
        fraseFuriosoEn = "Growls cornered by your steady pace.",
        fraseCriticaEs = "El Lobo de Bruma pierde fuerzas.",
        fraseCriticaEn = "The Mist Wolf is losing strength."
    )
)

private val JefesPlata = listOf(
    JefeBestiario(
        nombreEs = "Caballero del Abismo",
        nombreEn = "Abyssal Knight",
        arquetipo = ArquetipoJefe.CABALLERO,
        fraseInicioEs = "Empuña su mandoble oscuro con guardia férrea.",
        fraseInicioEn = "Wields its dark greatsword with an iron guard.",
        fraseFuriosoEs = "¡Tu disciplina abre grietas en su coraza!",
        fraseFuriosoEn = "Your discipline opens cracks in its breastplate!",
        fraseCriticaEs = "El Caballero hinca la rodilla, casi vencido.",
        fraseCriticaEn = "The Knight drops to one knee, nearly defeated."
    ),
    JefeBestiario(
        nombreEs = "Hechicero del Olvido",
        nombreEn = "Sorcerer of Oblivion",
        arquetipo = ArquetipoJefe.MAGO,
        fraseInicioEs = "Intenta borrar de tu memoria lo que estudiaste.",
        fraseInicioEn = "Tries to erase what you studied from memory.",
        fraseFuriosoEs = "Su barrera arcana tiembla con cada minuto.",
        fraseFuriosoEn = "Its arcane barrier shakes with every minute.",
        fraseCriticaEs = "Su báculo se apaga ante tu dominio.",
        fraseCriticaEn = "Its staff dims before your mastery."
    ),
    JefeBestiario(
        nombreEs = "Espectro del Examen",
        nombreEn = "Exam Wraith",
        arquetipo = ArquetipoJefe.MAGO,
        fraseInicioEs = "Flota con un aura helada de presión académica.",
        fraseInicioEn = "Hovers with an icy aura of exam pressure.",
        fraseFuriosoEs = "La claridad de tu mente disipa su niebla.",
        fraseFuriosoEn = "Your mental clarity scatters its mist.",
        fraseCriticaEs = "El Espectro se desvanece en chispas.",
        fraseCriticaEn = "The Wraith dissolves into sparks."
    ),
    JefeBestiario(
        nombreEs = "Gólem de Obsidiana",
        nombreEn = "Obsidian Golem",
        arquetipo = ArquetipoJefe.BESTIA,
        fraseInicioEs = "Un coloso de piedra volcánica cierra el paso.",
        fraseInicioEn = "A volcanic stone colossus blocks the way.",
        fraseFuriosoEs = "Fragmentos de obsidiana caen con cada golpe.",
        fraseFuriosoEn = "Shards of obsidian fall with every strike.",
        fraseCriticaEs = "Su núcleo brillante está expuesto.",
        fraseCriticaEn = "Its glowing core is exposed."
    )
)

private val JefesOro = listOf(
    JefeBestiario(
        nombreEs = "Archimago de la Tormenta",
        nombreEn = "Storm Archmage",
        arquetipo = ArquetipoJefe.MAGO,
        fraseInicioEs = "Desata relámpagos arcanos en la cámara del saber.",
        fraseInicioEn = "Unleashes arcane lightning in the hall of lore.",
        fraseFuriosoEs = "¡Tu enfoque desvía su tormenta y rompe su escudo!",
        fraseFuriosoEn = "Your focus deflects its storm and shatters its ward!",
        fraseCriticaEs = "El Archimago agota sus últimos conjuros.",
        fraseCriticaEn = "The Archmage exhausts its final incantations."
    ),
    JefeBestiario(
        nombreEs = "Dragón de Hierro",
        nombreEn = "Iron Dragon",
        arquetipo = ArquetipoJefe.BESTIA,
        fraseInicioEs = "Despliega sus alas metálicas con un rugido ancestral.",
        fraseInicioEn = "Spreads its iron wings with an ancient roar.",
        fraseFuriosoEs = "Escamas incandescentes saltan ante tu asalto.",
        fraseFuriosoEn = "Glowing scales fly off under your assault.",
        fraseCriticaEs = "El Dragón ruge debilitado: ¡un último esfuerzo!",
        fraseCriticaEn = "The Dragon roars weakly: one final push!"
    ),
    JefeBestiario(
        nombreEs = "Señor del Caos",
        nombreEn = "Overlord of Chaos",
        arquetipo = ArquetipoJefe.CABALLERO,
        fraseInicioEs = "El campeón de la procrastinación reclama tu tiempo.",
        fraseInicioEn = "The champion of procrastination claims your time.",
        fraseFuriosoEs = "Tu voluntad supera su embestida implacable.",
        fraseFuriosoEn = "Your willpower overcomes its relentless charge.",
        fraseCriticaEs = "Su corona oscura se quiebra: ¡victoria a la vista!",
        fraseCriticaEn = "Its dark crown fractures: victory is in sight!"
    ),
    JefeBestiario(
        nombreEs = "Titán del Tiempo",
        nombreEn = "Chrono Titan",
        arquetipo = ArquetipoJefe.CABALLERO,
        fraseInicioEs = "Guardián colosal de las entregas decisivas.",
        fraseInicioEn = "Colossal guardian of decisive deadlines.",
        fraseFuriosoEs = "Cada segundo enfocado debilita su armadura.",
        fraseFuriosoEn = "Every focused second weakens its armor.",
        fraseCriticaEs = "El Titán cede ante tu constancia.",
        fraseCriticaEn = "The Titan yields to your perseverance."
    )
)

private val OpcionesApuesta = listOf(0, 50, 100)

private fun obtenerJefeParaMision(mision: Item?): JefeBestiario {
    if (mision == null) return JefesPlata.first()
    val pool = when {
        mision.dificultad.contains("Oro", ignoreCase = true) -> JefesOro
        mision.dificultad.contains("Plata", ignoreCase = true) -> JefesPlata
        else -> JefesBronce
    }
    return pool[abs(mision.id) % pool.size]
}

@Suppress("UNUSED_PARAMETER")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetalleScreen(
    itemId: Int,
    mision: Item?,
    xpDisponibleUsuario: Int,
    onVictoriaJefe: (Item, Int) -> Unit,
    onApuestaPerdida: (Int) -> Unit,
    onCompletarSinBatalla: (Item) -> Unit,
    onReabrirMision: (Item) -> Unit,
    onEditarMision: (Int) -> Unit,
    onEliminarMision: (Item) -> Unit,
    onVolver: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val esIngles = LocalLoreIdioma.current == IdiomaLore.INGLES
    val esInglesActual by rememberUpdatedState(esIngles)
    val reducirAnimaciones = LocalLorePreferencias.current.reducirAnimaciones
    val feedback = LocalLoreFeedback.current
    val feedbackActual by rememberUpdatedState(feedback)
    val view = LocalView.current

    var mostrarDialogoEliminar by remember { mutableStateOf(false) }

    val jefe = remember(mision?.id, mision?.dificultad) { obtenerJefeParaMision(mision) }
    val colorRangoJefe = when {
        mision?.dificultad?.contains("Oro", ignoreCase = true) == true -> colores.rangoOro
        mision?.dificultad?.contains("Plata", ignoreCase = true) == true -> colores.rangoPlata
        else -> colores.rangoBronce
    }

    val hpMaximo = remember(mision?.dificultad) {
        when {
            mision?.dificultad?.contains("Oro", ignoreCase = true) == true -> 300
            mision?.dificultad?.contains("Plata", ignoreCase = true) == true -> 200
            else -> 100
        }
    }

    val monedasBotin = remember(mision?.dificultad) {
        when {
            mision?.dificultad?.contains("Oro", ignoreCase = true) == true -> 100
            mision?.dificultad?.contains("Plata", ignoreCase = true) == true -> 60
            else -> 30
        }
    }

    val opcionesDuracion = remember(esIngles) {
        listOf(
            Triple(if (esIngles) "10 sec" else "10 seg", "Demo", 10),
            Triple("15 min", if (esIngles) "Sprint" else "Rápida", 15 * 60),
            Triple("25 min", if (esIngles) "Deep" else "Épica", 25 * 60)
        )
    }

    var duracionSeleccionadaSeg by remember { mutableIntStateOf(10) }
    var segundosRestantes by remember { mutableIntStateOf(10) }
    var hpActual by remember(hpMaximo) { mutableIntStateOf(hpMaximo) }
    var apuestaSeleccionada by remember { mutableIntStateOf(0) }
    var batallaActiva by remember { mutableStateOf(false) }
    var comboActual by remember { mutableIntStateOf(0) }
    var eventoGolpe by remember { mutableStateOf<EventoGolpeVisual?>(null) }
    var mensajeContraataque by remember { mutableStateOf<String?>(null) }
    var ultimoMensajeContraataque by remember { mutableStateOf("") }

    val misionActual by rememberUpdatedState(mision)
    val hpMaximoActual by rememberUpdatedState(hpMaximo)
    val duracionActual by rememberUpdatedState(duracionSeleccionadaSeg)
    val apuestaActual by rememberUpdatedState(apuestaSeleccionada)
    val onVictoriaActual by rememberUpdatedState(onVictoriaJefe)
    val onApuestaPerdidaActual by rememberUpdatedState(onApuestaPerdida)

    val sacudidaArenaX = remember { Animatable(0f) }
    val golpeBossX = remember { Animatable(0f) }
    val destelloImpacto = remember { Animatable(0f) }
    val progresoDanoFlotante = remember { Animatable(1f) }

    val progresoHpObjetivo = (hpActual.toFloat() / hpMaximo.toFloat()).coerceIn(0f, 1f)
    val progresoHpAnimado by animateFloatAsState(
        targetValue = progresoHpObjetivo,
        animationSpec = if (reducirAnimaciones) snap() else tween(450, easing = FastOutSlowInEasing),
        label = "progresoHpJefe"
    )

    val faseJefe = when {
        hpActual <= 0 -> 0
        progresoHpObjetivo <= 0.25f -> 3
        progresoHpObjetivo <= 0.60f -> 2
        else -> 1
    }

    val colorBordeArena by animateColorAsState(
        targetValue = when {
            mensajeContraataque != null -> colores.error
            batallaActiva && faseJefe == 3 -> colores.error
            batallaActiva -> colores.acentoOro
            else -> colores.borde
        },
        animationSpec = if (reducirAnimaciones) snap() else tween(280),
        label = "colorBordeArena"
    )

    val interaccionBatalla = remember { MutableInteractionSource() }
    val batallaPresionada by interaccionBatalla.collectIsPressedAsState()
    val escalaBtnBatalla by animateFloatAsState(
        targetValue = if (batallaPresionada && !reducirAnimaciones) 0.96f else 1f,
        animationSpec = if (reducirAnimaciones) snap() else spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "escalaBtnBatalla"
    )

    // Mantiene la pantalla encendida solo durante la batalla activa para evitar castigos por bloqueo automático
    DisposableEffect(view, batallaActiva) {
        view.keepScreenOn = batallaActiva
        onDispose {
            view.keepScreenOn = false
        }
    }

    // Animación de impacto cada vez que el héroe golpea al jefe
    LaunchedEffect(eventoGolpe?.id, reducirAnimaciones) {
        val golpe = eventoGolpe ?: return@LaunchedEffect
        if (reducirAnimaciones) {
            golpeBossX.snapTo(0f)
            destelloImpacto.snapTo(0f)
            progresoDanoFlotante.snapTo(0f)
            delay(850L)
            progresoDanoFlotante.snapTo(1f)
        } else {
            launch {
                val amplitud = if (golpe.esCritico) 9f else 5f
                golpeBossX.snapTo(0f)
                golpeBossX.animateTo(amplitud, tween(45))
                golpeBossX.animateTo(-amplitud, tween(45))
                golpeBossX.animateTo(0f, tween(70))
            }
            launch {
                destelloImpacto.snapTo(if (golpe.esCritico) 1f else 0.72f)
                destelloImpacto.animateTo(0f, tween(260))
            }
            launch {
                progresoDanoFlotante.snapTo(0f)
                progresoDanoFlotante.animateTo(1f, tween(950, easing = FastOutSlowInEasing))
            }
        }
    }

    // Sacudida de la arena en contraataque
    LaunchedEffect(mensajeContraataque, reducirAnimaciones) {
        if (mensajeContraataque != null) {
            ultimoMensajeContraataque = mensajeContraataque ?: ""
            if (!reducirAnimaciones) {
                repeat(3) {
                    sacudidaArenaX.animateTo(8f, animationSpec = tween(55))
                    sacudidaArenaX.animateTo(-8f, animationSpec = tween(55))
                }
                sacudidaArenaX.animateTo(0f, animationSpec = tween(50))
            } else {
                sacudidaArenaX.snapTo(0f)
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE && batallaActiva) {
                batallaActiva = false
                comboActual = 0
                feedbackActual.feedbackEvento(EfectoSonidoLore.DERROTA, PatronHapticoLore.ERROR)

                val maxHp = hpMaximoActual
                val recuperacion = (maxHp * 0.25f).toInt()
                hpActual = (hpActual + recuperacion).coerceAtMost(maxHp)
                segundosRestantes = ((hpActual.toFloat() / maxHp.toFloat()) * duracionActual)
                    .toInt()
                    .coerceAtLeast(1)

                if (apuestaActual > 0) {
                    val montoPerdido = apuestaActual
                    apuestaSeleccionada = 0
                    onApuestaPerdidaActual(montoPerdido)
                    mensajeContraataque = if (esInglesActual) {
                        "You left the app. The boss counterattacked, recovering +$recuperacion HP, and you lost your $montoPerdido XP wager."
                    } else {
                        "Saliste de la aplicación. El jefe contraatacó recuperando +$recuperacion HP y perdiste tu apuesta de $montoPerdido XP."
                    }
                } else {
                    mensajeContraataque = if (esInglesActual) {
                        "You left the app. The boss counterattacked and recovered +$recuperacion HP."
                    } else {
                        "Saliste de la aplicación. El jefe contraatacó y recuperó +$recuperacion HP."
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Motor de combate: inflige daño continuo, dispara golpes visuales y vibra al llegar a 00:00
    LaunchedEffect(batallaActiva) {
        var ticks = 0
        var contadorGolpes = 0
        val cadenciaGolpe = if (duracionActual <= 30) 2 else 4
        var hpAntesDelBloque = hpActual

        while (batallaActiva && segundosRestantes > 0) {
            delay(1000L)
            ticks++
            segundosRestantes--
            val nuevoHp = ((segundosRestantes.toFloat() / duracionActual.toFloat()) * hpMaximoActual)
                .toInt()
                .coerceAtLeast(0)
            hpActual = nuevoHp

            if (ticks % cadenciaGolpe == 0 || nuevoHp == 0) {
                val danoMostrado = (hpAntesDelBloque - nuevoHp).coerceAtLeast(1)
                hpAntesDelBloque = nuevoHp
                contadorGolpes++
                comboActual++
                val esCritico = contadorGolpes % 3 == 0 || nuevoHp == 0
                eventoGolpe = EventoGolpeVisual(
                    id = contadorGolpes,
                    dano = danoMostrado,
                    esCritico = esCritico
                )
                if (nuevoHp > 0 && esCritico) {
                    feedbackActual.vibrar(PatronHapticoLore.LIGERO)
                }
            }
        }

        val misionEnCurso = misionActual
        if (batallaActiva && segundosRestantes == 0 && misionEnCurso != null && !misionEnCurso.completada) {
            batallaActiva = false
            hpActual = 0
            feedbackActual.reproducirSonido(EfectoSonidoLore.GOLPE_JEFE)
            feedbackActual.vibrarFinTemporizador()
            onVictoriaActual(misionEnCurso, apuestaActual)
        }
    }

    if (mostrarDialogoEliminar && mision != null) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoEliminar = false },
            containerColor = colores.superficieElevada,
            titleContentColor = colores.textoPrincipal,
            textContentColor = colores.textoSecundario,
            icon = { Icon(LoreIcons.Eliminar, null, tint = colores.error) },
            title = { Text(loreTexto("Eliminar Misión", "Delete Quest"), style = MaterialTheme.typography.titleLarge, color = colores.textoPrincipal) },
            text = {
                Text(
                    text = textoConNegrita(
                        loreTexto(
                            "¿Seguro que deseas eliminar **\"${mision.titulo}\"**? Esta acción no se puede deshacer.",
                            "Are you sure you want to delete **\"${mision.titulo}\"**? This action cannot be undone."
                        ),
                        colores.textoPrincipal
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colores.textoSecundario
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        mostrarDialogoEliminar = false
                        feedback.vibrar(PatronHapticoLore.ERROR)
                        onEliminarMision(mision)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colores.error,
                        contentColor = Color.White
                    )
                ) {
                    Text(loreTexto("Eliminar", "Delete"), style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { mostrarDialogoEliminar = false },
                    border = BorderStroke(bordeSutil, colores.borde)
                ) {
                    Text(loreTexto("Cancelar", "Cancel"), style = MaterialTheme.typography.labelLarge, color = colores.textoPrincipal)
                }
            }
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
                                Icon(LoreIcons.Volver, loreTexto("Volver", "Back"), tint = colores.primario)
                            }
                        },
                        title = {
                            Text(
                                text = loreTexto("Detalle de Misión", "Quest Detail"),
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
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (mision != null) {
                    // Ficha de la misión
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = colores.superficie),
                        border = BorderStroke(bordeSutil, colores.borde),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colores.primarioSuave,
                                    modifier = Modifier.weight(1f, fill = false)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(LoreIcons.Asignatura, null, tint = colores.primario, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = mision.asignatura.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colores.primario,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colores.acentoOroSuave,
                                    border = BorderStroke(1.dp, colores.acentoOro.copy(alpha = 0.6f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(LoreIcons.Xp, null, tint = colores.acentoOro, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = "+${mision.recompensaXp} XP",
                                            style = MaterialTheme.typography.labelMedium.conNumerosTabulares(),
                                            color = colores.textoPrincipal
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Text(mision.titulo, style = MaterialTheme.typography.headlineSmall, color = colores.textoPrincipal)
                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = colores.borde)
                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = textoConNegrita(
                                    loreTexto("**Dificultad:** ${mision.dificultad}", "**Difficulty:** ${mision.dificultad}"),
                                    colores.textoPrincipal
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colores.textoSecundario
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = textoConNegrita(
                                    loreTexto("**Fecha límite:** ${mision.fechaEntrega}", "**Due date:** ${mision.fechaEntrega}"),
                                    colores.textoPrincipal
                                ),
                                style = MaterialTheme.typography.bodyMedium.conNumerosTabulares(),
                                color = colores.textoSecundario
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = textoConNegrita(
                                    if (mision.completada) loreTexto("**Estado:** Completada", "**Status:** Completed")
                                    else loreTexto("**Estado:** Pendiente", "**Status:** Pending"),
                                    colores.textoPrincipal
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (mision.completada) colores.exito else colores.primario
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(loreTexto("Descripción del encargo:", "Quest description:"), style = MaterialTheme.typography.titleSmall, color = colores.textoPrincipal)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(mision.descripcion, style = MaterialTheme.typography.bodyMedium, color = colores.textoSecundario)
                        }
                    }

                    AnimatedContent(
                        targetState = mision.completada,
                        transitionSpec = {
                            if (reducirAnimaciones) EnterTransition.None togetherWith ExitTransition.None
                            else fadeIn(tween(260)) togetherWith fadeOut(tween(180))
                        },
                        label = "estadoMisionDetalle"
                    ) { estaCompletada ->
                        if (!estaCompletada) {
                            // Arena RPG contra el Jefe del Bestiario
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .offset(x = sacudidaArenaX.value.dp),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = colores.superficie),
                                border = BorderStroke(if (batallaActiva) bordeDestacado else bordeSutil, colorBordeArena),
                                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // Escenario visual del Jefe del Bestiario
                                    EscenarioJefeBestiario(
                                        jefe = jefe,
                                        colorRango = colorRangoJefe,
                                        faseJefe = faseJefe,
                                        batallaActiva = batallaActiva,
                                        comboActual = comboActual,
                                        reducirAnimaciones = reducirAnimaciones,
                                        desplazamientoGolpeX = golpeBossX.value,
                                        intensidadDestello = destelloImpacto.value,
                                        eventoGolpe = eventoGolpe,
                                        progresoDanoFlotante = progresoDanoFlotante.value
                                    )

                                    // Barra de vida y crónica de combate
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = loreTexto("HP del Jefe", "Boss HP"),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = colores.error
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = when (faseJefe) {
                                                        3 -> colores.errorSuave
                                                        2 -> colores.acentoOroSuave
                                                        else -> colores.primarioSuave
                                                    }
                                                ) {
                                                    Text(
                                                        text = when (faseJefe) {
                                                            3 -> loreTexto("AL BORDE", "CRITICAL")
                                                            2 -> loreTexto("FURIOSO", "ENRAGED")
                                                            else -> loreTexto("EN GUARDIA", "GUARDING")
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = when (faseJefe) {
                                                            3 -> colores.error
                                                            2 -> colores.textoPrincipal
                                                            else -> colores.primario
                                                        },
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "$hpActual / $hpMaximo HP",
                                                style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                                                color = colores.textoPrincipal
                                            )
                                        }

                                        BarraProgresoLore(
                                            progreso = progresoHpAnimado,
                                            alto = 13.dp,
                                            colorIndicador = if (faseJefe == 3) colores.acentoOro else colores.error,
                                            colorRiel = colores.errorSuave
                                        )

                                        val fraseJefe = when (faseJefe) {
                                            3 -> loreTexto(jefe.fraseCriticaEs, jefe.fraseCriticaEn)
                                            2 -> loreTexto(jefe.fraseFuriosoEs, jefe.fraseFuriosoEn)
                                            else -> loreTexto(jefe.fraseInicioEs, jefe.fraseInicioEn)
                                        }
                                        Text(
                                            text = fraseJefe,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colores.textoSecundario
                                        )
                                    }

                                    // Cronómetro de enfoque + Botín
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        color = colores.superficieSutil,
                                        border = BorderStroke(bordeSutil, colores.borde)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(
                                                    text = if (batallaActiva) {
                                                        loreTexto("Tiempo de enfoque activo", "Active focus time")
                                                    } else {
                                                        loreTexto("Tiempo de combate", "Battle duration")
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colores.textoSecundario
                                                )
                                                val minutos = segundosRestantes / 60
                                                val segs = segundosRestantes % 60
                                                Text(
                                                    text = String.format(Locale.getDefault(), "%02d:%02d", minutos, segs),
                                                    style = MaterialTheme.typography.headlineMedium.conNumerosTabulares(),
                                                    color = if (batallaActiva) colores.acentoOro else colores.primario
                                                )
                                            }

                                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Text(
                                                    text = loreTexto("Botín por victoria", "Victory loot"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colores.textoSecundario
                                                )
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Icon(LoreIcons.Llave, null, tint = colores.acentoOro, modifier = Modifier.size(14.dp))
                                                        Text("1", style = MaterialTheme.typography.labelMedium.conNumerosTabulares(), color = colores.textoPrincipal)
                                                    }
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Icon(LoreIcons.Moneda, null, tint = colores.acentoOro, modifier = Modifier.size(14.dp))
                                                        Text("+$monedasBotin", style = MaterialTheme.typography.labelMedium.conNumerosTabulares(), color = colores.textoPrincipal)
                                                    }
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Icon(LoreIcons.Xp, null, tint = colores.primario, modifier = Modifier.size(14.dp))
                                                        Text("+${mision.recompensaXp}", style = MaterialTheme.typography.labelMedium.conNumerosTabulares(), color = colores.textoPrincipal)
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Modo Arena Enfocada: los selectores se colapsan suavemente al iniciar la batalla
                                    AnimatedVisibility(
                                        visible = !batallaActiva,
                                        enter = if (reducirAnimaciones) EnterTransition.None else fadeIn(tween(200)) + expandVertically(tween(220)),
                                        exit = if (reducirAnimaciones) ExitTransition.None else fadeOut(tween(160)) + shrinkVertically(tween(180))
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Text(
                                                text = loreTexto("Duración de la sesión:", "Session duration:"),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colores.textoPrincipal
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                opcionesDuracion.forEach { (tituloCorto, subtitulo, segundos) ->
                                                    val seleccionada = duracionSeleccionadaSeg == segundos
                                                    TarjetaSelectorArena(
                                                        titulo = tituloCorto,
                                                        subtitulo = subtitulo,
                                                        seleccionada = seleccionada,
                                                        habilitada = true,
                                                        colorSeleccion = colores.primarioHero,
                                                        colorTextoSeleccion = colores.sobrePrimarioHero,
                                                        colorBordeSeleccion = colores.acentoOro,
                                                        onClick = {
                                                            duracionSeleccionadaSeg = segundos
                                                            segundosRestantes = segundos
                                                            hpActual = hpMaximo
                                                            comboActual = 0
                                                            eventoGolpe = null
                                                            mensajeContraataque = null
                                                            feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.LIGERO, 0.55f)
                                                        },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(LoreIcons.Xp, null, tint = colores.acentoOro, modifier = Modifier.size(17.dp))
                                                Text(
                                                    text = loreTexto(
                                                        "Apuesta de Honor (gana el doble o piérdelo al salir):",
                                                        "Honor Wager (win double or lose it if you leave):"
                                                    ),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = colores.textoPrincipal
                                                )
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                OpcionesApuesta.forEach { monto ->
                                                    val puedeApostar = monto == 0 || xpDisponibleUsuario >= monto
                                                    val seleccionada = apuestaSeleccionada == monto
                                                    TarjetaSelectorArena(
                                                        titulo = if (monto == 0) loreTexto("Ninguna", "None") else "$monto XP",
                                                        subtitulo = if (monto == 0) loreTexto("Sin riesgo", "No risk") else "+${monto * 2} XP",
                                                        seleccionada = seleccionada,
                                                        habilitada = puedeApostar,
                                                        colorSeleccion = colores.acentoOro,
                                                        colorTextoSeleccion = colores.sobreAcentoOro,
                                                        colorBordeSeleccion = colores.primario,
                                                        onClick = {
                                                            apuestaSeleccionada = monto
                                                            feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.LIGERO, 0.55f)
                                                        },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }

                                            if (xpDisponibleUsuario < 50) {
                                                Text(
                                                    text = loreTexto(
                                                        "Tienes $xpDisponibleUsuario XP. Completa una misión para desbloquear apuestas de 50 o 100 XP.",
                                                        "You have $xpDisponibleUsuario XP. Complete a quest to unlock 50 or 100 XP wagers."
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                                    color = colores.textoSecundario
                                                )
                                            }
                                        }
                                    }

                                    AnimatedVisibility(
                                        visible = mensajeContraataque != null,
                                        enter = if (reducirAnimaciones) EnterTransition.None else fadeIn(tween(200)) + expandVertically(tween(220)),
                                        exit = if (reducirAnimaciones) ExitTransition.None else fadeOut(tween(160)) + shrinkVertically(tween(180))
                                    ) {
                                        AvisoEstadoLore(
                                            mensaje = mensajeContraataque ?: ultimoMensajeContraataque,
                                            esError = true
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                val vaAIniciar = !batallaActiva
                                                mensajeContraataque = null
                                                batallaActiva = vaAIniciar
                                                if (!vaAIniciar) comboActual = 0
                                                if (vaAIniciar) {
                                                    feedback.feedbackEvento(EfectoSonidoLore.GOLPE_JEFE, PatronHapticoLore.IMPACTO, 0.7f)
                                                } else {
                                                    feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.LIGERO, 0.6f)
                                                }
                                            },
                                            interactionSource = interaccionBatalla,
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (batallaActiva) colores.acentoOro else colores.primarioHero,
                                                contentColor = if (batallaActiva) colores.sobreAcentoOro else colores.sobrePrimarioHero
                                            ),
                                            border = BorderStroke(
                                                bordeDestacado,
                                                if (batallaActiva) colores.primario else colores.acentoOro
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(50.dp)
                                                .scale(escalaBtnBatalla)
                                        ) {
                                            Icon(if (batallaActiva) LoreIcons.Pausar else LoreIcons.EspadaRaid, null)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (batallaActiva) {
                                                    loreTexto("Pausar Batalla", "Pause Battle")
                                                } else {
                                                    loreTexto("Iniciar Batalla", "Start Battle")
                                                },
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                batallaActiva = false
                                                comboActual = 0
                                                eventoGolpe = null
                                                mensajeContraataque = null
                                                segundosRestantes = duracionSeleccionadaSeg
                                                hpActual = hpMaximo
                                                feedback.vibrar(PatronHapticoLore.LIGERO)
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(bordeSutil, colores.borde),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = colores.superficieSutil,
                                                contentColor = colores.primario
                                            ),
                                            modifier = Modifier.height(50.dp)
                                        ) {
                                            Icon(LoreIcons.Reintentar, loreTexto("Reiniciar", "Reset"))
                                        }
                                    }
                                }
                            }
                        } else {
                            // Vista de misión completada (Jefe derrotado)
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = colores.exitoSuave),
                                    border = BorderStroke(bordeDestacado, colores.exito),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(CircleShape)
                                                .background(colores.exito.copy(alpha = 0.2f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(LoreIcons.Trofeo, null, tint = colores.exito, modifier = Modifier.size(26.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            val nombreJefe = loreTexto(jefe.nombreEs, jefe.nombreEn)
                                            Text(
                                                text = loreTexto(
                                                    "$nombreJefe derrotado · +${mision.xpOtorgada} XP",
                                                    "$nombreJefe defeated · +${mision.xpOtorgada} XP"
                                                ),
                                                color = colores.exito,
                                                style = MaterialTheme.typography.titleSmall.conNumerosTabulares()
                                            )
                                            Text(
                                                text = textoConNegrita(
                                                    if (mision.jefeDerrotado) {
                                                        loreTexto(
                                                            "Botín recibido: **1 Llave de Cofre** y **+$monedasBotin Monedas**. Abre tu cofre en el Santuario del Héroe.",
                                                            "Loot received: **1 Chest Key** and **+$monedasBotin Coins**. Open your chest in the Hero's Sanctuary."
                                                        )
                                                    } else {
                                                        loreTexto(
                                                            "Misión completada con **+${mision.xpOtorgada} XP** acreditados.",
                                                            "Quest completed with **+${mision.xpOtorgada} XP** awarded."
                                                        )
                                                    },
                                                    colores.textoPrincipal
                                                ),
                                                color = colores.textoPrincipal,
                                                style = MaterialTheme.typography.bodySmall.conNumerosTabulares()
                                            )
                                        }
                                    }
                                }

                                OutlinedButton(
                                    onClick = { onReabrirMision(mision) },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(bordeSutil, colores.borde),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = colores.superficie,
                                        contentColor = colores.textoPrincipal
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Icon(LoreIcons.Reintentar, null, tint = colores.primario, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(loreTexto("Reabrir y volver a combatir", "Reopen and battle again"), style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }

                    // Acciones de edición y eliminación
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onEditarMision(mision.id) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = colores.superficie),
                            border = BorderStroke(bordeDestacado, colores.primario),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(LoreIcons.Editar, null, tint = colores.primario)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(loreTexto("Editar", "Edit"), style = MaterialTheme.typography.labelLarge, color = colores.primario)
                        }

                        OutlinedButton(
                            onClick = { mostrarDialogoEliminar = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = colores.superficie),
                            border = BorderStroke(bordeDestacado, colores.error),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(LoreIcons.Eliminar, null, tint = colores.error)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(loreTexto("Eliminar", "Delete"), style = MaterialTheme.typography.labelLarge, color = colores.error)
                        }
                    }
                } else {
                    Text(
                        text = loreTexto("No se encontró la misión solicitada.", "The requested quest was not found."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colores.textoSecundario
                    )
                }
            }
        }
    }
}

@Composable
private fun EscenarioJefeBestiario(
    jefe: JefeBestiario,
    colorRango: Color,
    faseJefe: Int,
    batallaActiva: Boolean,
    comboActual: Int,
    reducirAnimaciones: Boolean,
    desplazamientoGolpeX: Float,
    intensidadDestello: Float,
    eventoGolpe: EventoGolpeVisual?,
    progresoDanoFlotante: Float
) {
    val colores = LocalLoreColors.current
    val colorAura = when (faseJefe) {
        3 -> Color(0xFFFF5252)
        2 -> Color(0xFFFFB74D)
        else -> colorRango
    }

    val flotacionY = if (batallaActiva && !reducirAnimaciones) {
        val transicion = rememberInfiniteTransition(label = "flotacionJefe")
        transicion.animateFloat(
            initialValue = -4f,
            targetValue = 4f,
            animationSpec = infiniteRepeatable(tween(1150, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "offsetYFlotacionJefe"
        ).value
    } else {
        0f
    }

    val escalaPulso = if (batallaActiva && !reducirAnimaciones) {
        val transicion = rememberInfiniteTransition(label = "pulsoAuraJefe")
        transicion.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.05f,
            animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
            label = "escalaAuraJefe"
        ).value
    } else {
        1f
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF17112E),
                        Color(0xFF24194A),
                        Color(0xFF141026)
                    )
                )
            )
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colorAura.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, colorAura.copy(alpha = 0.7f))
                ) {
                    Text(
                        text = loreTexto(jefe.arquetipo.etiquetaEs, jefe.arquetipo.etiquetaEn).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFF8F4EC),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                if (comboActual > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colores.acentoOro.copy(alpha = 0.24f),
                        border = BorderStroke(1.dp, colores.acentoOro)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(LoreIcons.Racha, null, tint = colores.acentoOro, modifier = Modifier.size(13.dp))
                            Text(
                                text = "COMBO x$comboActual",
                                style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                color = colores.acentoOro
                            )
                        }
                    }
                } else {
                    Text(
                        text = loreTexto("JEFE DEL BESTIARIO", "BESTIARY BOSS"),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFD0C8E8)
                    )
                }
            }

            // Personaje visible del bestiario + número de daño flotante
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp),
                contentAlignment = Alignment.Center
            ) {
                RetratoJefeCanvas(
                    arquetipo = jefe.arquetipo,
                    colorAura = colorAura,
                    colorMetal = colorRango,
                    escalaAura = escalaPulso,
                    intensidadDestello = intensidadDestello,
                    modifier = Modifier
                        .size(128.dp)
                        .graphicsLayer {
                            translationX = desplazamientoGolpeX.dp.toPx()
                            translationY = flotacionY.dp.toPx()
                        }
                )

                if (eventoGolpe != null && progresoDanoFlotante < 0.99f) {
                    val alphaDano = (1f - progresoDanoFlotante).coerceIn(0f, 1f)
                    val offsetDanoY = (-10f - progresoDanoFlotante * 36f)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (eventoGolpe.esCritico) Color(0xFFFFB300) else Color(0xFFE53935),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 10.dp, top = 8.dp)
                            .graphicsLayer {
                                alpha = alphaDano
                                translationY = offsetDanoY.dp.toPx()
                                scaleX = if (eventoGolpe.esCritico) 1.08f else 1f
                                scaleY = if (eventoGolpe.esCritico) 1.08f else 1f
                            }
                    ) {
                        Text(
                            text = if (eventoGolpe.esCritico) {
                                loreTexto("¡CRÍTICO! -${eventoGolpe.dano}", "CRIT! -${eventoGolpe.dano}")
                            } else {
                                "-${eventoGolpe.dano} HP"
                            },
                            style = MaterialTheme.typography.labelMedium.conNumerosTabulares(),
                            fontWeight = FontWeight.ExtraBold,
                            color = if (eventoGolpe.esCritico) Color(0xFF1B1E36) else Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Text(
                text = loreTexto(jefe.nombreEs, jefe.nombreEn),
                style = MaterialTheme.typography.titleLarge,
                color = Color(0xFFF8F4EC),
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Ilustración vectorial RPG para cada arquetipo del Bestiario (Caballero, Mago Oscuro y Bestia).
 */
@Composable
private fun RetratoJefeCanvas(
    arquetipo: ArquetipoJefe,
    colorAura: Color,
    colorMetal: Color,
    escalaAura: Float,
    intensidadDestello: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        // 1. Aura radial mística detrás del jefe
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    colorAura.copy(alpha = 0.50f),
                    colorAura.copy(alpha = 0.14f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = (w * 0.48f) * escalaAura
            ),
            radius = (w * 0.48f) * escalaAura,
            center = Offset(cx, cy)
        )

        // 2. Anillo arcano / escudo de fondo
        val radioAnillo = w * 0.40f
        drawCircle(
            color = colorAura.copy(alpha = 0.42f),
            radius = radioAnillo,
            center = Offset(cx, cy),
            style = Stroke(width = 2.dp.toPx())
        )
        drawCircle(
            color = Color(0xFF0E0A1D).copy(alpha = 0.72f),
            radius = radioAnillo - 3.dp.toPx(),
            center = Offset(cx, cy)
        )

        val siluetaOscura = Color(0xFF1B1633)
        val armaduraMedia = Color(0xFF332A57)
        val trazoMetal = colorMetal
        val brilloOjos = if (intensidadDestello > 0.2f) Color.White else colorAura

        // 3. Dibujo específico del arquetipo
        when (arquetipo) {
            ArquetipoJefe.CABALLERO -> {
                // Hojas cruzadas detrás de los hombros
                drawLine(
                    color = trazoMetal.copy(alpha = 0.85f),
                    start = Offset(cx - w * 0.30f, cy - h * 0.30f),
                    end = Offset(cx + w * 0.26f, cy + h * 0.26f),
                    strokeWidth = 3.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = trazoMetal.copy(alpha = 0.85f),
                    start = Offset(cx + w * 0.30f, cy - h * 0.30f),
                    end = Offset(cx - w * 0.26f, cy + h * 0.26f),
                    strokeWidth = 3.5.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Hombreras y coraza
                val coraza = Path().apply {
                    moveTo(cx - w * 0.34f, cy + h * 0.34f)
                    lineTo(cx - w * 0.30f, cy + h * 0.12f)
                    lineTo(cx - w * 0.15f, cy + h * 0.06f)
                    lineTo(cx + w * 0.15f, cy + h * 0.06f)
                    lineTo(cx + w * 0.30f, cy + h * 0.12f)
                    lineTo(cx + w * 0.34f, cy + h * 0.34f)
                    close()
                }
                drawPath(coraza, color = armaduraMedia)
                drawPath(coraza, color = trazoMetal, style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round))

                // Cuernos laterales del yelmo
                val cuernoIzq = Path().apply {
                    moveTo(cx - w * 0.16f, cy - h * 0.16f)
                    quadraticTo(cx - w * 0.33f, cy - h * 0.22f, cx - w * 0.28f, cy - h * 0.38f)
                    quadraticTo(cx - w * 0.20f, cy - h * 0.24f, cx - w * 0.10f, cy - h * 0.22f)
                    close()
                }
                val cuernoDer = Path().apply {
                    moveTo(cx + w * 0.16f, cy - h * 0.16f)
                    quadraticTo(cx + w * 0.33f, cy - h * 0.22f, cx + w * 0.28f, cy - h * 0.38f)
                    quadraticTo(cx + w * 0.20f, cy - h * 0.24f, cx + w * 0.10f, cy - h * 0.22f)
                    close()
                }
                drawPath(cuernoIzq, color = trazoMetal)
                drawPath(cuernoDer, color = trazoMetal)

                // Yelmo medieval
                val yelmo = Path().apply {
                    moveTo(cx, cy - h * 0.32f)
                    lineTo(cx + w * 0.18f, cy - h * 0.16f)
                    lineTo(cx + w * 0.16f, cy + h * 0.07f)
                    lineTo(cx, cy + h * 0.15f)
                    lineTo(cx - w * 0.16f, cy + h * 0.07f)
                    lineTo(cx - w * 0.18f, cy - h * 0.16f)
                    close()
                }
                drawPath(yelmo, color = siluetaOscura)
                drawPath(yelmo, color = trazoMetal, style = Stroke(width = 2.2.dp.toPx(), join = StrokeJoin.Round))

                // Visor en T + ojos encendidos
                drawRect(
                    color = Color(0xFF070510),
                    topLeft = Offset(cx - w * 0.12f, cy - h * 0.08f),
                    size = Size(w * 0.24f, h * 0.07f)
                )
                drawRect(
                    color = Color(0xFF070510),
                    topLeft = Offset(cx - w * 0.025f, cy - h * 0.06f),
                    size = Size(w * 0.05f, h * 0.16f)
                )
                drawCircle(color = brilloOjos, radius = 3.2.dp.toPx(), center = Offset(cx - w * 0.065f, cy - h * 0.045f))
                drawCircle(color = brilloOjos, radius = 3.2.dp.toPx(), center = Offset(cx + w * 0.065f, cy - h * 0.045f))
            }

            ArquetipoJefe.MAGO -> {
                // Halo rúnico flotante detrás de la capucha
                val romboArcano = Path().apply {
                    moveTo(cx, cy - h * 0.42f)
                    lineTo(cx + w * 0.14f, cy - h * 0.24f)
                    lineTo(cx, cy - h * 0.06f)
                    lineTo(cx - w * 0.14f, cy - h * 0.24f)
                    close()
                }
                drawPath(romboArcano, color = colorAura.copy(alpha = 0.22f))
                drawPath(romboArcano, color = trazoMetal, style = Stroke(width = 1.6.dp.toPx()))

                // Túnica y hombros
                val tunica = Path().apply {
                    moveTo(cx - w * 0.34f, cy + h * 0.35f)
                    quadraticTo(cx - w * 0.26f, cy + h * 0.06f, cx, cy + h * 0.05f)
                    quadraticTo(cx + w * 0.26f, cy + h * 0.06f, cx + w * 0.34f, cy + h * 0.35f)
                    close()
                }
                drawPath(tunica, color = armaduraMedia)
                drawPath(tunica, color = trazoMetal, style = Stroke(width = 2.dp.toPx()))

                // Capucha puntiaguda de mago oscuro
                val capucha = Path().apply {
                    moveTo(cx, cy - h * 0.38f)
                    quadraticTo(cx + w * 0.24f, cy - h * 0.18f, cx + w * 0.22f, cy + h * 0.11f)
                    lineTo(cx, cy + h * 0.16f)
                    lineTo(cx - w * 0.22f, cy + h * 0.11f)
                    quadraticTo(cx - w * 0.24f, cy - h * 0.18f, cx, cy - h * 0.38f)
                    close()
                }
                drawPath(capucha, color = siluetaOscura)
                drawPath(capucha, color = trazoMetal, style = Stroke(width = 2.2.dp.toPx(), join = StrokeJoin.Round))

                // Rostro sombreado interior
                val sombraRostro = Path().apply {
                    moveTo(cx, cy - h * 0.20f)
                    lineTo(cx + w * 0.13f, cy - h * 0.02f)
                    lineTo(cx, cy + h * 0.11f)
                    lineTo(cx - w * 0.13f, cy - h * 0.02f)
                    close()
                }
                drawPath(sombraRostro, color = Color(0xFF070510))

                // Ojos arcanos luminosos + orbe flotante
                drawCircle(color = brilloOjos, radius = 3.5.dp.toPx(), center = Offset(cx - w * 0.055f, cy - h * 0.03f))
                drawCircle(color = brilloOjos, radius = 3.5.dp.toPx(), center = Offset(cx + w * 0.055f, cy - h * 0.03f))
                drawCircle(color = trazoMetal, radius = 5.5.dp.toPx(), center = Offset(cx + w * 0.27f, cy - h * 0.14f))
                drawCircle(color = Color.White.copy(alpha = 0.85f), radius = 2.2.dp.toPx(), center = Offset(cx + w * 0.27f, cy - h * 0.14f))
            }

            ArquetipoJefe.BESTIA -> {
                // Alas dracónicas desplegadas
                val alaIzq = Path().apply {
                    moveTo(cx - w * 0.10f, cy + h * 0.06f)
                    lineTo(cx - w * 0.42f, cy - h * 0.20f)
                    lineTo(cx - w * 0.34f, cy + h * 0.12f)
                    lineTo(cx - w * 0.20f, cy + h * 0.18f)
                    close()
                }
                val alaDer = Path().apply {
                    moveTo(cx + w * 0.10f, cy + h * 0.06f)
                    lineTo(cx + w * 0.42f, cy - h * 0.20f)
                    lineTo(cx + w * 0.34f, cy + h * 0.12f)
                    lineTo(cx + w * 0.20f, cy + h * 0.18f)
                    close()
                }
                drawPath(alaIzq, color = armaduraMedia)
                drawPath(alaDer, color = armaduraMedia)
                drawPath(alaIzq, color = trazoMetal, style = Stroke(width = 1.8.dp.toPx(), join = StrokeJoin.Round))
                drawPath(alaDer, color = trazoMetal, style = Stroke(width = 1.8.dp.toPx(), join = StrokeJoin.Round))

                // Cuernos largos de dragón / bestia
                val cuernoIzq = Path().apply {
                    moveTo(cx - w * 0.12f, cy - h * 0.14f)
                    lineTo(cx - w * 0.26f, cy - h * 0.40f)
                    lineTo(cx - w * 0.04f, cy - h * 0.20f)
                    close()
                }
                val cuernoDer = Path().apply {
                    moveTo(cx + w * 0.12f, cy - h * 0.14f)
                    lineTo(cx + w * 0.26f, cy - h * 0.40f)
                    lineTo(cx + w * 0.04f, cy - h * 0.20f)
                    close()
                }
                drawPath(cuernoIzq, color = trazoMetal)
                drawPath(cuernoDer, color = trazoMetal)

                // Cabeza y mandíbula de bestia
                val cabeza = Path().apply {
                    moveTo(cx, cy - h * 0.24f)
                    lineTo(cx + w * 0.20f, cy - h * 0.08f)
                    lineTo(cx + w * 0.14f, cy + h * 0.16f)
                    lineTo(cx, cy + h * 0.28f)
                    lineTo(cx - w * 0.14f, cy + h * 0.16f)
                    lineTo(cx - w * 0.20f, cy - h * 0.08f)
                    close()
                }
                drawPath(cabeza, color = siluetaOscura)
                drawPath(cabeza, color = trazoMetal, style = Stroke(width = 2.2.dp.toPx(), join = StrokeJoin.Round))

                // Ojos rasgados de depredador + colmillos
                val ojoIzq = Path().apply {
                    moveTo(cx - w * 0.12f, cy - h * 0.05f)
                    lineTo(cx - w * 0.03f, cy - h * 0.01f)
                    lineTo(cx - w * 0.10f, cy + h * 0.02f)
                    close()
                }
                val ojoDer = Path().apply {
                    moveTo(cx + w * 0.12f, cy - h * 0.05f)
                    lineTo(cx + w * 0.03f, cy - h * 0.01f)
                    lineTo(cx + w * 0.10f, cy + h * 0.02f)
                    close()
                }
                drawPath(ojoIzq, color = brilloOjos)
                drawPath(ojoDer, color = brilloOjos)

                // Colmillos
                drawLine(Color(0xFFF8F4EC), Offset(cx - w * 0.06f, cy + h * 0.15f), Offset(cx - w * 0.04f, cy + h * 0.22f), 2.dp.toPx(), StrokeCap.Round)
                drawLine(Color(0xFFF8F4EC), Offset(cx + w * 0.06f, cy + h * 0.15f), Offset(cx + w * 0.04f, cy + h * 0.22f), 2.dp.toPx(), StrokeCap.Round)
            }
        }

        // 4. Tajo luminoso de impacto al recibir daño
        if (intensidadDestello > 0.02f) {
            drawLine(
                color = Color.White.copy(alpha = intensidadDestello),
                start = Offset(w * 0.18f, h * 0.78f),
                end = Offset(w * 0.84f, h * 0.18f),
                strokeWidth = 4.5.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = colorAura.copy(alpha = intensidadDestello * 0.8f),
                start = Offset(w * 0.22f, h * 0.82f),
                end = Offset(w * 0.86f, h * 0.24f),
                strokeWidth = 8.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun TarjetaSelectorArena(
    titulo: String,
    subtitulo: String,
    seleccionada: Boolean,
    habilitada: Boolean,
    colorSeleccion: Color,
    colorTextoSeleccion: Color,
    colorBordeSeleccion: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    val fondo = when {
        !habilitada -> colores.superficieSutil.copy(alpha = 0.6f)
        seleccionada -> colorSeleccion
        else -> colores.superficieSutil
    }
    val borde = when {
        !habilitada -> colores.borde.copy(alpha = 0.45f)
        seleccionada -> colorBordeSeleccion
        else -> colores.borde
    }
    val colorTitulo = when {
        !habilitada -> colores.textoSecundario.copy(alpha = 0.5f)
        seleccionada -> colorTextoSeleccion
        else -> colores.textoPrincipal
    }
    val colorSub = when {
        !habilitada -> colores.textoSecundario.copy(alpha = 0.4f)
        seleccionada -> colorTextoSeleccion.copy(alpha = 0.85f)
        else -> colores.textoSecundario
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = habilitada, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = fondo,
        border = BorderStroke(
            width = if (seleccionada) colores.bordeDestacadoDp.dp else colores.bordeSutilDp.dp,
            color = borde
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                color = colorTitulo,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitulo,
                style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                color = colorSub,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}