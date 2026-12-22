package com.jaanfg.lore.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jaanfg.lore.audio.EfectoSonidoLore
import com.jaanfg.lore.audio.LocalLoreFeedback
import com.jaanfg.lore.audio.PatronHapticoLore
import com.jaanfg.lore.screens.BarraProgresoLore
import com.jaanfg.lore.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun TutorialInteractivoDialog(
    yaCompletado: Boolean,
    reducirAnimaciones: Boolean,
    onSaltar: () -> Unit,
    onCompletar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val feedback = LocalLoreFeedback.current
    val scope = rememberCoroutineScope()

    var pasoActual by remember { mutableIntStateOf(0) }
    val totalPasos = 6

    // Estado interactivo de los primeros 3 pasos
    var misionAceptada by remember { mutableStateOf(false) }
    var hpJefe by remember { mutableIntStateOf(100) }
    var lanzandoDado by remember { mutableStateOf(false) }
    var valorDado by remember { mutableIntStateOf(1) }
    var posicionFicha by remember { mutableIntStateOf(0) }
    var dadoCompletado by remember { mutableStateOf(false) }

    val jefeDerrotado = hpJefe <= 0
    val puedeAvanzar = when (pasoActual) {
        0 -> misionAceptada
        1 -> jefeDerrotado
        2 -> dadoCompletado
        else -> true
    }

    Dialog(
        onDismissRequest = onSaltar,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            shape = RoundedCornerShape(LoreRadios.Hero),
            colors = CardDefaults.cardColors(containerColor = colores.superficieElevada),
            border = BorderStroke(bordeDestacado, colores.acentoOro),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colores.primarioSuave,
                        border = BorderStroke(1.dp, colores.primario.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = loreTexto(
                                "Guía Rápida · ${pasoActual + 1}/$totalPasos",
                                "Quick Guide · ${pasoActual + 1}/$totalPasos"
                            ),
                            style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                            fontWeight = FontWeight.ExtraBold,
                            color = colores.primario,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }

                    TextButton(
                        onClick = {
                            feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.LIGERO, 0.55f)
                            onSaltar()
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = loreTexto("Saltar", "Skip"),
                            style = MaterialTheme.typography.labelLarge,
                            color = colores.textoSecundario
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    repeat(totalPasos) { indice ->
                        val activo = indice <= pasoActual
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (activo) colores.acentoOro
                                    else colores.borde.copy(alpha = 0.6f)
                                )
                        )
                    }
                }

                AnimatedContent(
                    targetState = pasoActual,
                    transitionSpec = {
                        if (reducirAnimaciones) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            fadeIn(tween(220)) togetherWith fadeOut(tween(150))
                        }
                    },
                    label = "pasoTutorialContenido"
                ) { paso ->
                    when (paso) {
                        0 -> PasoTutorialMision(
                            misionAceptada = misionAceptada,
                            onAceptar = {
                                misionAceptada = true
                                feedback.feedbackEvento(EfectoSonidoLore.VICTORIA, PatronHapticoLore.EXITO, 0.7f)
                            }
                        )

                        1 -> PasoTutorialBatalla(
                            hpJefe = hpJefe,
                            reducirAnimaciones = reducirAnimaciones,
                            onAtacar = {
                                val nuevoHp = (hpJefe - 50).coerceAtLeast(0)
                                hpJefe = nuevoHp
                                if (nuevoHp == 0) {
                                    feedback.feedbackEvento(EfectoSonidoLore.VICTORIA, PatronHapticoLore.EXITO)
                                } else {
                                    feedback.feedbackEvento(EfectoSonidoLore.GOLPE_JEFE, PatronHapticoLore.IMPACTO)
                                }
                            }
                        )

                        2 -> PasoTutorialTablero(
                            lanzando = lanzandoDado,
                            valorDado = valorDado,
                            posicionFicha = posicionFicha,
                            completado = dadoCompletado,
                            onLanzarPrueba = {
                                if (lanzandoDado || dadoCompletado) return@PasoTutorialTablero
                                scope.launch {
                                    lanzandoDado = true
                                    feedback.feedbackEvento(EfectoSonidoLore.DADO_LANZAR, PatronHapticoLore.LIGERO)
                                    if (!reducirAnimaciones) {
                                        for (cara in listOf(2, 5, 4, 6, 3)) {
                                            valorDado = cara
                                            delay(65L)
                                        }
                                    } else {
                                        valorDado = 3
                                    }
                                    lanzandoDado = false
                                    for (casilla in 1..3) {
                                        if (!reducirAnimaciones) delay(160L)
                                        posicionFicha = casilla
                                        feedback.vibrar(PatronHapticoLore.LIGERO)
                                    }
                                    dadoCompletado = true
                                    feedback.feedbackEvento(EfectoSonidoLore.COFRE_ABRIR, PatronHapticoLore.EXITO, 0.8f)
                                }
                            }
                        )

                        3 -> PasoTutorialGrimorioYOraculo()
                        4 -> PasoTutorialAtlasYGremio()
                        else -> PasoTutorialCierre(yaCompletado = yaCompletado)
                    }
                }

                HorizontalDivider(color = colores.borde.copy(alpha = 0.65f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (pasoActual > 0) {
                        LoreExpressiveTonalButton(
                            texto = loreTexto("Anterior", "Back"),
                            colorFondo = colores.superficieSutil,
                            colorContenido = colores.textoPrincipal,
                            colorBorde = colores.borde.copy(alpha = 0.7f),
                            altura = 46.dp,
                            onClick = {
                                feedback.vibrar(PatronHapticoLore.LIGERO)
                                pasoActual--
                            },
                            modifier = Modifier.weight(0.85f)
                        )
                    }

                    val esUltimoPaso = pasoActual == totalPasos - 1
                    LoreExpressivePrimaryButton(
                        texto = when {
                            !esUltimoPaso -> loreTexto("Siguiente", "Next")
                            yaCompletado -> loreTexto("Terminar", "Finish")
                            else -> loreTexto("Terminar y reclamar", "Finish & Claim")
                        },
                        enabled = puedeAvanzar,
                        colorInicio = if (esUltimoPaso) colores.acentoOro else colores.primarioHero,
                        colorFin = if (esUltimoPaso) LoreOroElectrico else colores.primarioHeroFin,
                        colorContenido = if (esUltimoPaso) colores.sobreAcentoOro else colores.sobrePrimarioHero,
                        colorBordeDestacado = if (esUltimoPaso) null else colores.acentoOro,
                        altura = 46.dp,
                        onClick = {
                            if (!esUltimoPaso) {
                                feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.LIGERO, 0.6f)
                                pasoActual++
                            } else {
                                feedback.feedbackEvento(EfectoSonidoLore.VICTORIA, PatronHapticoLore.EXITO)
                                onCompletar()
                            }
                        },
                        modifier = Modifier.weight(1.25f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PasoTutorialMision(
    misionAceptada: Boolean,
    onAceptar: () -> Unit
) {
    val colores = LocalLoreColors.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        IconoPasoTutorial(LoreIcons.ListadoMisiones, colores.primario, colores.primarioSuave)
        Text(
            text = loreTexto("1. Misiones y Asignaturas", "1. Quests & Subjects"),
            style = MaterialTheme.typography.titleLarge,
            color = colores.textoPrincipal,
            textAlign = TextAlign.Center
        )
        Text(
            text = loreTexto(
                "Registra certámenes y entregas con rango (Bronce, Plata, Oro), escanea tu Syllabus con OCR y usa la Calculadora de Notas (1.0–7.0).",
                "Log exams and assignments by tier, scan your Syllabus with OCR, and use the Grade Calculator."
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = colores.textoSecundario,
            textAlign = TextAlign.Center
        )
        LoreExpressiveCard(
            modifier = Modifier.fillMaxWidth(),
            colorFondo = colores.superficie,
            destacada = misionAceptada,
            colorBordeDestacado = colores.exito
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    LoreDomainBadge(loreTexto("EJEMPLO · ESTUDIO", "SAMPLE · STUDY"), colorFondo = colores.primarioSuave, colorContenido = colores.primario)
                    LoreDomainBadge("+150 XP", colorFondo = colores.acentoOroSuave, colorContenido = colores.textoPrincipal)
                }
                Text(loreTexto("Repasar guía de la semana", "Review weekly study guide"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = colores.textoPrincipal)
                if (misionAceptada) {
                    Surface(shape = RoundedCornerShape(LoreRadios.Campo), color = colores.exitoSuave, border = BorderStroke(1.dp, colores.exito), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(LoreIcons.Completado, null, tint = colores.exito, modifier = Modifier.size(18.dp))
                            Text(loreTexto("¡Misión aceptada! Te avisaremos antes de vencer.", "Quest accepted!"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = colores.exito)
                        }
                    }
                } else {
                    LoreExpressivePrimaryButton(texto = loreTexto("Aceptar misión de prueba", "Accept sample quest"), icono = LoreIcons.Agregar, altura = 44.dp, onClick = onAceptar, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun PasoTutorialBatalla(
    hpJefe: Int,
    reducirAnimaciones: Boolean,
    onAtacar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val derrotado = hpJefe <= 0
    val progresoHp by animateFloatAsState(
        targetValue = (hpJefe / 100f).coerceIn(0f, 1f),
        animationSpec = if (reducirAnimaciones) snap() else tween(280),
        label = "hpTutorialJefe"
    )
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        IconoPasoTutorial(LoreIcons.EspadaRaid, colores.error, colores.errorSuave)
        Text(text = loreTexto("2. Batallas y Escudo Real", "2. Battles & Royal Shield"), style = MaterialTheme.typography.titleLarge, color = colores.textoPrincipal, textAlign = TextAlign.Center)
        Text(
            text = loreTexto(
                "Enfócate con Live Updates en pantalla de bloqueo, apuesta XP, activa Escudo Real (DND) o desafía al jefe con 3 preguntas IA.",
                "Focus with lockscreen Live Updates, wager XP, enable Royal Shield (DND), or challenge with 3 AI questions."
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = colores.textoSecundario,
            textAlign = TextAlign.Center
        )
        LoreExpressiveCard(modifier = Modifier.fillMaxWidth(), destacada = true, colorBordeDestacado = if (derrotado) colores.exito else colores.error) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(loreTexto("Jefe de la Distracción", "Boss of Distraction"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = if (derrotado) colores.exito else colores.error)
                    Text("$hpJefe / 100 HP", style = MaterialTheme.typography.labelLarge.conNumerosTabulares(), color = colores.textoPrincipal)
                }
                BarraProgresoLore(progreso = progresoHp, alto = 11.dp, colorIndicador = if (derrotado) colores.exito else colores.error, colorRiel = colores.errorSuave)
                if (derrotado) {
                    Surface(shape = RoundedCornerShape(LoreRadios.Campo), color = colores.exitoSuave, border = BorderStroke(1.dp, colores.exito), modifier = Modifier.fillMaxWidth()) {
                        Text(loreTexto("¡Jefe derrotado! +150 XP · 1 Llave · Monedas · Dados.", "Boss defeated!"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = colores.exito, textAlign = TextAlign.Center, modifier = Modifier.padding(10.dp))
                    }
                } else {
                    LoreExpressivePrimaryButton(
                        texto = if (hpJefe == 100) loreTexto("Atacar al Jefe (1/2)", "Strike Boss (1/2)") else loreTexto("Golpe final (2/2)", "Final Strike (2/2)"),
                        icono = LoreIcons.Iniciar,
                        colorInicio = colores.error,
                        colorFin = colores.combate,
                        colorContenido = Color.White,
                        colorBordeDestacado = null,
                        altura = 44.dp,
                        onClick = onAtacar,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun PasoTutorialTablero(
    lanzando: Boolean,
    valorDado: Int,
    posicionFicha: Int,
    completado: Boolean,
    onLanzarPrueba: () -> Unit
) {
    val colores = LocalLoreColors.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        IconoPasoTutorial(LoreIcons.Tablero, colores.acentoOro, colores.acentoOroSuave)
        Text(text = loreTexto("3. Tablero Medieval", "3. Medieval Board"), style = MaterialTheme.typography.titleLarge, color = colores.textoPrincipal, textAlign = TextAlign.Center)
        Text(
            text = loreTexto("Avanza por 4 regiones con dados cargados, bifurcaciones, llaves, taberna y Jefes de Ciudadela.", "Advance across 4 regions with loaded dice, forks, keys, taverns, and Citadel Bosses."),
            style = MaterialTheme.typography.bodyMedium,
            color = colores.textoSecundario,
            textAlign = TextAlign.Center
        )
        LoreExpressiveCard(modifier = Modifier.fillMaxWidth(), destacada = completado, colorBordeDestacado = colores.acentoOro) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(loreTexto("Inicio", "Start"), loreTexto("Camino", "Road"), loreTexto("Bosque", "Woods"), loreTexto("Cofre", "Chest")).forEachIndexed { i, txt ->
                        val aqui = posicionFicha == i
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(LoreRadios.Campo))
                                .background(if (aqui) colores.primarioHero else colores.superficieSutil)
                                .border(if (aqui) 2.dp else 1.dp, if (aqui) colores.acentoOro else colores.borde.copy(alpha = 0.7f), RoundedCornerShape(LoreRadios.Campo))
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(txt, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = if (aqui) colores.sobrePrimarioHero else colores.textoPrincipal, maxLines = 1)
                        }
                    }
                }
                if (completado) {
                    Surface(shape = RoundedCornerShape(LoreRadios.Campo), color = colores.acentoOroSuave, border = BorderStroke(1.dp, colores.acentoOro), modifier = Modifier.fillMaxWidth()) {
                        Text(loreTexto("¡Salió un $valorDado! Llegaste al Cofre del Gremio.", "You rolled a $valorDado!"), style = MaterialTheme.typography.labelMedium.conNumerosTabulares(), fontWeight = FontWeight.Bold, color = colores.textoPrincipal, textAlign = TextAlign.Center, modifier = Modifier.padding(10.dp))
                    }
                } else {
                    LoreExpressivePrimaryButton(texto = if (lanzando) loreTexto("Lanzando... ($valorDado)", "Rolling... ($valorDado)") else loreTexto("Lanzar dado de prueba", "Roll practice die"), icono = LoreIcons.Dados, enabled = !lanzando, altura = 44.dp, onClick = onLanzarPrueba, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun PasoTutorialGrimorioYOraculo() {
    val colores = LocalLoreColors.current
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        IconoPasoTutorial(LoreIcons.MagiaIa, colores.oraculoInicio, colores.oraculoSuave)
        Text(text = loreTexto("4. Grimorio y Oráculo IA", "4. Grimoire & AI Oracle"), style = MaterialTheme.typography.titleLarge, color = colores.textoPrincipal, textAlign = TextAlign.Center)
        FilaResumenTutorial(LoreIcons.Grimorio, colores.grimorio, colores.grimorioSuave, loreTexto("Lector PDF/EPUB y OCR", "PDF/EPUB Reader & OCR"), loreTexto("Guarda apuntes, escanea pizarras y conserva tu hoja exacta.", "Save notes, scan whiteboards, and keep your exact page."))
        FilaResumenTutorial(LoreIcons.Libro, colores.primario, colores.primarioSuave, loreTexto("Bibliografía Multi-Fuente", "Multi-Source Search"), loreTexto("Google Books, papers de OpenAlex y EPUBs gratis de Gutendex + Chrome Custom Tabs.", "Google Books, OpenAlex papers, Gutendex EPUBs + Custom Tabs."))
        FilaResumenTutorial(LoreIcons.MagiaIa, colores.oraculoInicio, colores.oraculoSuave, loreTexto("Oráculo IA y Flashcards 3D", "AI Oracle & 3D Flashcards"), loreTexto("Genera misiones guiadas y practica con Duelo Quiz o Flashcards 3D.", "Generate guided quests and practice with Quiz Duel or 3D Flashcards."))
    }
}

@Composable
private fun PasoTutorialAtlasYGremio() {
    val colores = LocalLoreColors.current
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        IconoPasoTutorial(LoreIcons.Ubicacion, colores.grimorio, colores.grimorioSuave)
        Text(text = loreTexto("5. Atlas Vivo y El Gremio", "5. Live Atlas & The Guild"), style = MaterialTheme.typography.titleLarge, color = colores.textoPrincipal, textAlign = TextAlign.Center)
        FilaResumenTutorial(LoreIcons.Ubicacion, colores.grimorio, colores.grimorioSuave, loreTexto("Atlas Vivo (MapLibre)", "Live Atlas (MapLibre)"), loreTexto("Sella asistencia en tu Sede, gana bonos territoriales y explora el Mapa de Calor Pro.", "Stamp campus attendance, earn territory boosts, and use Pro Heatmap."))
        FilaResumenTutorial(LoreIcons.Social, colores.primario, colores.primarioSuave, loreTexto("El Gremio y Co-op", "Guild & Co-op"), loreTexto("Radar de campus, Raids cooperativas, Body Doubling y chats en tiempo real.", "Campus radar, co-op Raids, Body Doubling, and live chats."))
        FilaResumenTutorial(LoreIcons.Trofeo, colores.acentoOro, colores.acentoOroSuave, loreTexto("Reino del Saber y NFC", "Realm of Lore & NFC"), loreTexto("Liga Semanal, Jefe Mundial, Lore Wrapped y rituales NFC / HCE.", "Weekly League, World Boss, Lore Wrapped, and NFC / HCE rituals."))
    }
}

@Composable
private fun PasoTutorialCierre(yaCompletado: Boolean) {
    val colores = LocalLoreColors.current
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IconoPasoTutorial(LoreIcons.Trofeo, colores.acentoOro, colores.acentoOroSuave)
        Text(text = loreTexto("6. Tu Recompensa Inicial", "6. Your Welcome Reward"), style = MaterialTheme.typography.titleLarge, color = colores.textoPrincipal, textAlign = TextAlign.Center)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(LoreRadios.Tarjeta))
                .background(Brush.horizontalGradient(listOf(colores.acentoOroSuave, colores.primarioSuave)))
                .border(1.5.dp, colores.acentoOro, RoundedCornerShape(LoreRadios.Tarjeta))
                .padding(16.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                Text(if (yaCompletado) loreTexto("RECOMPENSA YA RECLAMADA", "REWARD ALREADY CLAIMED") else loreTexto("RECOMPENSA DE BIENVENIDA", "WELCOME REWARD"), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = colores.primario)
                Text(
                    text = if (yaCompletado) loreTexto("Ya desbloqueaste el Trofeo de Bronce \"Tutorial Completado\" y tu Dado de bienvenida.", "Already unlocked.")
                    else loreTexto("Trofeo de Bronce \"Tutorial Completado\" + 1 Dado de bienvenida para el Tablero Medieval.", "Bronze Trophy + 1 Welcome Die."),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = colores.textoPrincipal,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun IconoPasoTutorial(icono: ImageVector, tint: Color, fondo: Color) {
    Box(modifier = Modifier.size(58.dp).clip(CircleShape).background(fondo), contentAlignment = Alignment.Center) {
        Icon(icono, null, tint = tint, modifier = Modifier.size(28.dp))
    }
}

@Composable
private fun FilaResumenTutorial(icono: ImageVector, colorIcono: Color, fondoIcono: Color, titulo: String, detalle: String) {
    val colores = LocalLoreColors.current
    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(LoreRadios.Campo), color = colores.superficie, border = BorderStroke(1.dp, colores.borde.copy(alpha = 0.7f))) {
        Row(modifier = Modifier.padding(11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(shape = CircleShape, color = fondoIcono) { Icon(icono, null, tint = colorIcono, modifier = Modifier.padding(7.dp).size(18.dp)) }
            Column(modifier = Modifier.weight(1f)) {
                Text(titulo, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = colores.textoPrincipal)
                Text(detalle, style = MaterialTheme.typography.bodySmall, color = colores.textoSecundario)
            }
        }
    }
}