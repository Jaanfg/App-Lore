package com.jaanfg.lore.screens

import android.content.pm.ApplicationInfo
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jaanfg.lore.audio.EfectoSonidoLore
import com.jaanfg.lore.audio.LocalLoreFeedback
import com.jaanfg.lore.audio.PatronHapticoLore
import com.jaanfg.lore.data.Item
import com.jaanfg.lore.model.IdiomaLore
import com.jaanfg.lore.ui.theme.*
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

private data class DatosVictoriaJefe(
    val mision: Item,
    val nombreJefe: String,
    val xpBase: Int,
    val bonoApuestaXp: Int,
    val monedas: Int,
    val dados: Int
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
    onPresumirEnGremio: (Item) -> Unit = {},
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
    val context = LocalContext.current
    val esCompilacionDebug = remember(context) {
        (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }
    val view = LocalView.current

    var menuOpcionesAbierto by remember { mutableStateOf(false) }
    var mostrarDialogoEliminar by remember { mutableStateOf(false) }
    var datosVictoriaSheet by remember { mutableStateOf<DatosVictoriaJefe?>(null) }
    var presumidoEnGremio by remember(mision?.id) { mutableStateOf(false) }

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

    val dadosBotin = remember(mision?.dificultad) {
        if (mision?.dificultad?.contains("Oro", ignoreCase = true) == true) 2 else 1
    }

    val opcionesDuracion = remember(esIngles, esCompilacionDebug) {
        buildList {
            if (esCompilacionDebug) {
                add(Triple(if (esIngles) "10 sec" else "10 seg", "Debug", 10))
            }
            add(Triple("15 min", if (esIngles) "Sprint" else "Rápida", 15 * 60))
            add(Triple("25 min", if (esIngles) "Deep" else "Épica", 25 * 60))
            if (!esCompilacionDebug) {
                add(Triple("45 min", if (esIngles) "Legend" else "Leyenda", 45 * 60))
            }
        }
    }

    val duracionInicial = remember(esCompilacionDebug) { if (esCompilacionDebug) 10 else 15 * 60 }
    var duracionSeleccionadaSeg by remember { mutableIntStateOf(duracionInicial) }
    var segundosRestantes by remember { mutableIntStateOf(duracionInicial) }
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
    val monedasBotinActual by rememberUpdatedState(monedasBotin)
    val dadosBotinActual by rememberUpdatedState(dadosBotin)
    val jefeActual by rememberUpdatedState(jefe)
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

    // Mantiene la pantalla encendida solo durante la batalla activa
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

    // Motor de combate: inflige daño continuo, dispara golpes visuales y abre la hoja única de Victoria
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
            feedbackActual.reproducirSonido(EfectoSonidoLore.VICTORIA)
            feedbackActual.vibrarFinTemporizador()
            val nombreJefeActual = if (esInglesActual) jefeActual.nombreEn else jefeActual.nombreEs
            datosVictoriaSheet = DatosVictoriaJefe(
                mision = misionEnCurso,
                nombreJefe = nombreJefeActual,
                xpBase = misionEnCurso.recompensaXp,
                bonoApuestaXp = apuestaActual * 2,
                monedas = monedasBotinActual,
                dados = dadosBotinActual
            )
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

    // Hoja única de Victoria (reemplaza el diálogo redundante de llave y permite presumir en El Gremio)
    datosVictoriaSheet?.let { victoria ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { datosVictoriaSheet = null },
            sheetState = sheetState,
            containerColor = colores.superficieElevada,
            contentColor = colores.textoPrincipal
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(colores.acentoOroSuave),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LoreIcons.Trofeo,
                        contentDescription = loreTexto("Victoria", "Victory"),
                        tint = colores.acentoOro,
                        modifier = Modifier.size(44.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = loreTexto("¡VICTORIA!", "VICTORY!"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = colores.acentoOro
                    )
                    Text(
                        text = loreTexto("${victoria.nombreJefe} derrotado", "${victoria.nombreJefe} defeated"),
                        style = MaterialTheme.typography.headlineSmall,
                        color = colores.textoPrincipal,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = victoria.mision.titulo,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colores.textoSecundario,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Resumen unificado del botín obtenido
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChipBotinVictoria(
                        icono = LoreIcons.Xp,
                        valor = "+${victoria.xpBase + victoria.bonoApuestaXp}",
                        etiqueta = "XP",
                        color = colores.primario,
                        modifier = Modifier.weight(1f)
                    )
                    ChipBotinVictoria(
                        icono = LoreIcons.Llave,
                        valor = "+1",
                        etiqueta = loreTexto("Llave", "Key"),
                        color = colores.acentoOro,
                        modifier = Modifier.weight(1f)
                    )
                    ChipBotinVictoria(
                        icono = LoreIcons.Moneda,
                        valor = "+${victoria.monedas}",
                        etiqueta = loreTexto("Monedas", "Coins"),
                        color = colores.acentoOro,
                        modifier = Modifier.weight(1f)
                    )
                    ChipBotinVictoria(
                        icono = LoreIcons.Dados,
                        valor = "+${victoria.dados}",
                        etiqueta = lorePlural(victoria.dados, "Dado", "Dados", "Die", "Dice"),
                        color = colores.exito,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (victoria.bonoApuestaXp > 0) {
                    Text(
                        text = loreTexto(
                            "Incluye +${victoria.bonoApuestaXp} XP por ganar tu Apuesta de Honor.",
                            "Includes +${victoria.bonoApuestaXp} XP for winning your Honor Wager."
                        ),
                        style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                        color = colores.exito,
                        textAlign = TextAlign.Center
                    )
                }

                OutlinedButton(
                    onClick = {
                        if (!presumidoEnGremio) {
                            presumidoEnGremio = true
                            feedback.feedbackEvento(EfectoSonidoLore.TROFEO, PatronHapticoLore.EXITO, 0.8f)
                            onPresumirEnGremio(victoria.mision)
                        }
                    },
                    enabled = !presumidoEnGremio,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        bordeDestacado,
                        if (presumidoEnGremio) colores.exito else colores.primario
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = if (presumidoEnGremio) LoreIcons.Completado else LoreIcons.Tablon,
                        contentDescription = null,
                        tint = if (presumidoEnGremio) colores.exito else colores.primario,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (presumidoEnGremio) {
                            loreTexto("Publicado en El Gremio", "Shared in The Guild")
                        } else {
                            loreTexto("Presumir en El Gremio", "Brag in The Guild")
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (presumidoEnGremio) colores.exito else colores.primario
                    )
                }

                Button(
                    onClick = {
                        feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.LIGERO, 0.6f)
                        datosVictoriaSheet = null
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colores.primarioHero,
                        contentColor = colores.sobrePrimarioHero
                    ),
                    border = BorderStroke(bordeDestacado, colores.acentoOro),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(
                        text = loreTexto("Guardar botín", "Store loot"),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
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
                                Icon(LoreIcons.Volver, loreTexto("Volver", "Back"), tint = colores.primario)
                            }
                        },
                        title = {
                            Text(
                                text = loreTexto("Detalle de Misión", "Quest Detail"),
                                style = MaterialTheme.typography.titleLarge,
                                color = colores.textoPrincipal
                            )
                        },
                        actions = {
                            if (mision != null) {
                                Box {
                                    IconButton(
                                        onClick = { menuOpcionesAbierto = true },
                                        enabled = !batallaActiva
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MoreVert,
                                            contentDescription = loreTexto("Más opciones", "More options"),
                                            tint = if (batallaActiva) colores.textoSecundario.copy(alpha = 0.4f) else colores.textoPrincipal
                                        )
                                    }

                                    DropdownMenu(
                                        expanded = menuOpcionesAbierto,
                                        onDismissRequest = { menuOpcionesAbierto = false },
                                        containerColor = colores.superficieElevada
                                    ) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = loreTexto("Editar misión", "Edit quest"),
                                                    color = colores.textoPrincipal
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(LoreIcons.Editar, null, tint = colores.primario)
                                            },
                                            onClick = {
                                                menuOpcionesAbierto = false
                                                onEditarMision(mision.id)
                                            }
                                        )

                                        if (!mision.completada) {
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = loreTexto("Completar sin batalla", "Complete without battle"),
                                                        color = colores.textoPrincipal
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(LoreIcons.Completado, null, tint = colores.exito)
                                                },
                                                onClick = {
                                                    menuOpcionesAbierto = false
                                                    feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.EXITO, 0.7f)
                                                    onCompletarSinBatalla(mision)
                                                }
                                            )
                                        } else {
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = loreTexto("Reabrir misión", "Reopen quest"),
                                                        color = colores.textoPrincipal
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(LoreIcons.Reintentar, null, tint = colores.primario)
                                                },
                                                onClick = {
                                                    menuOpcionesAbierto = false
                                                    presumidoEnGremio = false
                                                    onReabrirMision(mision)
                                                }
                                            )
                                        }

                                        HorizontalDivider(color = colores.borde)

                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = loreTexto("Eliminar misión", "Delete quest"),
                                                    color = colores.error
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(LoreIcons.Eliminar, null, tint = colores.error)
                                            },
                                            onClick = {
                                                menuOpcionesAbierto = false
                                                mostrarDialogoEliminar = true
                                            }
                                        )
                                    }
                                }
                            }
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
                            if (mision.descripcion.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(loreTexto("Descripción del encargo:", "Quest description:"), style = MaterialTheme.typography.titleSmall, color = colores.textoPrincipal)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(mision.descripcion, style = MaterialTheme.typography.bodyMedium, color = colores.textoSecundario)
                            }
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
                                            Text(
                                                text = when (faseJefe) {
                                                    3 -> loreTexto("HP del Jefe · Al borde", "Boss HP · Critical")
                                                    2 -> loreTexto("HP del Jefe · Furioso", "Boss HP · Enraged")
                                                    else -> loreTexto("HP del Jefe", "Boss HP")
                                                },
                                                style = MaterialTheme.typography.labelLarge,
                                                color = colores.error
                                            )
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

                                    // Selectores de duración y apuesta (se colapsan al iniciar la batalla)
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
                            // Vista compacta de misión completada (reabrir queda en el menú ⋮)
                            Card(
                                colors = CardDefaults.cardColors(containerColor = colores.exitoSuave),
                                border = BorderStroke(bordeDestacado, colores.exito),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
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
                                                text = if (mision.jefeDerrotado) {
                                                    loreTexto(
                                                        "$nombreJefe derrotado · +${mision.xpOtorgada} XP",
                                                        "$nombreJefe defeated · +${mision.xpOtorgada} XP"
                                                    )
                                                } else {
                                                    loreTexto(
                                                        "Misión completada · +${mision.xpOtorgada} XP",
                                                        "Quest completed · +${mision.xpOtorgada} XP"
                                                    )
                                                },
                                                color = colores.exito,
                                                style = MaterialTheme.typography.titleSmall.conNumerosTabulares()
                                            )
                                            Text(
                                                text = textoConNegrita(
                                                    if (mision.jefeDerrotado) {
                                                        loreTexto(
                                                            "Botín recibido: **1 Llave**, **+$monedasBotin Monedas** y **+$dadosBotin** para el Tablero.",
                                                            "Loot earned: **1 Key**, **+$monedasBotin Coins**, and **+$dadosBotin** for the Board."
                                                        )
                                                    } else {
                                                        loreTexto(
                                                            "Se acreditaron **+${mision.xpOtorgada} XP** y dados para el Tablero.",
                                                            "**+${mision.xpOtorgada} XP** and Board dice credited."
                                                        )
                                                    },
                                                    colores.textoPrincipal
                                                ),
                                                color = colores.textoPrincipal,
                                                style = MaterialTheme.typography.bodySmall.conNumerosTabulares()
                                            )
                                        }
                                    }

                                    if (mision.jefeDerrotado) {
                                        OutlinedButton(
                                            onClick = {
                                                if (!presumidoEnGremio) {
                                                    presumidoEnGremio = true
                                                    feedback.feedbackEvento(EfectoSonidoLore.TROFEO, PatronHapticoLore.EXITO, 0.8f)
                                                    onPresumirEnGremio(mision)
                                                }
                                            },
                                            enabled = !presumidoEnGremio,
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, if (presumidoEnGremio) colores.exito else colores.primario),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(
                                                imageVector = if (presumidoEnGremio) LoreIcons.Completado else LoreIcons.Tablon,
                                                contentDescription = null,
                                                tint = if (presumidoEnGremio) colores.exito else colores.primario,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (presumidoEnGremio) {
                                                    loreTexto("Publicado en El Gremio", "Shared in The Guild")
                                                } else {
                                                    loreTexto("Presumir en El Gremio", "Brag in The Guild")
                                                },
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (presumidoEnGremio) colores.exito else colores.primario
                                            )
                                        }
                                    }
                                }
                            }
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
private fun ChipBotinVictoria(
    icono: ImageVector,
    valor: String,
    etiqueta: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = colores.superficieSutil,
        border = BorderStroke(colores.bordeSutilDp.dp, colores.borde)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(icono, null, tint = color, modifier = Modifier.size(18.dp))
            Text(
                text = valor,
                style = MaterialTheme.typography.titleSmall.conNumerosTabulares(),
                fontWeight = FontWeight.ExtraBold,
                color = colores.textoPrincipal,
                maxLines = 1
            )
            Text(
                text = etiqueta,
                style = MaterialTheme.typography.labelSmall,
                color = colores.textoSecundario,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
            // Cabecera limpia: solo arquetipo (y combo cuando está activo), sin badge duplicado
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

        when (arquetipo) {
            ArquetipoJefe.CABALLERO -> {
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
                val romboArcano = Path().apply {
                    moveTo(cx, cy - h * 0.42f)
                    lineTo(cx + w * 0.14f, cy - h * 0.24f)
                    lineTo(cx, cy - h * 0.06f)
                    lineTo(cx - w * 0.14f, cy - h * 0.24f)
                    close()
                }
                drawPath(romboArcano, color = colorAura.copy(alpha = 0.22f))
                drawPath(romboArcano, color = trazoMetal, style = Stroke(width = 1.6.dp.toPx()))

                val tunica = Path().apply {
                    moveTo(cx - w * 0.34f, cy + h * 0.35f)
                    quadraticTo(cx - w * 0.26f, cy + h * 0.06f, cx, cy + h * 0.05f)
                    quadraticTo(cx + w * 0.26f, cy + h * 0.06f, cx + w * 0.34f, cy + h * 0.35f)
                    close()
                }
                drawPath(tunica, color = armaduraMedia)
                drawPath(tunica, color = trazoMetal, style = Stroke(width = 2.dp.toPx()))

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

                val sombraRostro = Path().apply {
                    moveTo(cx, cy - h * 0.20f)
                    lineTo(cx + w * 0.13f, cy - h * 0.02f)
                    lineTo(cx, cy + h * 0.11f)
                    lineTo(cx - w * 0.13f, cy - h * 0.02f)
                    close()
                }
                drawPath(sombraRostro, color = Color(0xFF070510))

                drawCircle(color = brilloOjos, radius = 3.5.dp.toPx(), center = Offset(cx - w * 0.055f, cy - h * 0.03f))
                drawCircle(color = brilloOjos, radius = 3.5.dp.toPx(), center = Offset(cx + w * 0.055f, cy - h * 0.03f))
                drawCircle(color = trazoMetal, radius = 5.5.dp.toPx(), center = Offset(cx + w * 0.27f, cy - h * 0.14f))
                drawCircle(color = Color.White.copy(alpha = 0.85f), radius = 2.2.dp.toPx(), center = Offset(cx + w * 0.27f, cy - h * 0.14f))
            }

            ArquetipoJefe.BESTIA -> {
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

                drawLine(Color(0xFFF8F4EC), Offset(cx - w * 0.06f, cy + h * 0.15f), Offset(cx - w * 0.04f, cy + h * 0.22f), 2.dp.toPx(), StrokeCap.Round)
                drawLine(Color(0xFFF8F4EC), Offset(cx + w * 0.06f, cy + h * 0.15f), Offset(cx + w * 0.04f, cy + h * 0.22f), 2.dp.toPx(), StrokeCap.Round)
            }
        }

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