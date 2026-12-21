package com.jaanfg.lore.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.jaanfg.lore.audio.EfectoSonidoLore
import com.jaanfg.lore.audio.LocalLoreFeedback
import com.jaanfg.lore.audio.PatronHapticoLore
import com.jaanfg.lore.model.MisionGrupalIaGremio
import com.jaanfg.lore.model.RaidCooperativaGremio
import com.jaanfg.lore.screens.AvatarCircularLore
import com.jaanfg.lore.ui.theme.*

data class CompaneroBodyDoublingUi(
    val uid: String,
    val nombreVisible: String,
    val iniciales: String,
    val asignatura: String,
    val tituloBloque: String
)

@Composable
fun SeccionCooperativoGremio(
    uidPropio: String,
    companerosEnVivo: List<CompaneroBodyDoublingUi>,
    raids: List<RaidCooperativaGremio>,
    misionesGrupales: List<MisionGrupalIaGremio>,
    asignaturasSugeridas: List<String>,
    onUnirmeAlBloque: (CompaneroBodyDoublingUi) -> Unit,
    onCrearRaid: (titulo: String, asignatura: String) -> Unit,
    onAtacarRaid: (RaidCooperativaGremio) -> Unit,
    onReclamarBotinRaid: (RaidCooperativaGremio) -> Unit,
    onCrearMisionGrupal: (titulo: String, descripcion: String, asignatura: String) -> Unit,
    onCompletarMisionGrupal: (MisionGrupalIaGremio) -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val feedback = LocalLoreFeedback.current

    var mostrarDialogoNuevaRaid by remember { mutableStateOf(false) }
    var mostrarDialogoNuevaMisionGrupal by remember { mutableStateOf(false) }

    if (mostrarDialogoNuevaRaid) {
        DialogoCrearCooperativo(
            tituloDialogo = loreTexto("Nueva Raid Cooperativa", "New Co-op Raid"),
            placeholderTitulo = loreTexto("Ej: Asedio a Cálculo II", "E.g. Calculus II Siege"),
            mostrarDescripcion = false,
            asignaturaInicial = asignaturasSugeridas.firstOrNull().orEmpty(),
            onConfirmar = { titulo, _, asignatura ->
                onCrearRaid(titulo, asignatura)
                mostrarDialogoNuevaRaid = false
            },
            onCerrar = { mostrarDialogoNuevaRaid = false }
        )
    }

    if (mostrarDialogoNuevaMisionGrupal) {
        DialogoCrearCooperativo(
            tituloDialogo = loreTexto("Misión Grupal (IA / Equipo)", "Group Quest (AI / Team)"),
            placeholderTitulo = loreTexto("Ej: Resolver guía de ejercicios", "E.g. Solve practice sheet"),
            mostrarDescripcion = true,
            asignaturaInicial = asignaturasSugeridas.firstOrNull().orEmpty(),
            onConfirmar = { titulo, desc, asignatura ->
                onCrearMisionGrupal(titulo, desc, asignatura)
                mostrarDialogoNuevaMisionGrupal = false
            },
            onCerrar = { mostrarDialogoNuevaMisionGrupal = false }
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Presencia en Vivo (Body Doubling) con botón "Unirme al bloque"
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficie),
            border = BorderStroke(
                width = if (companerosEnVivo.isNotEmpty()) bordeDestacado else bordeSutil,
                color = if (companerosEnVivo.isNotEmpty()) colores.exito else colores.borde
            )
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (companerosEnVivo.isNotEmpty()) colores.exito else colores.textoSecundario)
                        )
                        Text(
                            text = loreTexto("Estudiando ahora (Body Doubling)", "Studying Live (Body Doubling)"),
                            style = MaterialTheme.typography.titleSmall,
                            color = colores.textoPrincipal
                        )
                    }
                    Surface(shape = RoundedCornerShape(8.dp), color = colores.exitoSuave) {
                        Text(
                            text = "${companerosEnVivo.size}",
                            style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                            fontWeight = FontWeight.Bold,
                            color = colores.exito,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                if (companerosEnVivo.isEmpty()) {
                    Text(
                        text = loreTexto(
                            "Nadie está en bloque en vivo ahora mismo. Inicia un bloque desde El Reino del Saber para aparecer aquí.",
                            "Nobody is in a live block right now. Start a focus block from Realm of Lore to show up here."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.textoSecundario
                    )
                } else {
                    companerosEnVivo.take(5).forEach { companero ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = colores.superficieSutil,
                            border = BorderStroke(bordeSutil, colores.borde)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AvatarCircularLore(
                                    avatarModel = null,
                                    iniciales = companero.iniciales,
                                    tamano = 36.dp,
                                    colorBorde = colores.exito,
                                    fondoIniciales = colores.exitoSuave,
                                    colorIniciales = colores.exito
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = companero.nombreVisible,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colores.textoPrincipal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = listOf(companero.asignatura, companero.tituloBloque)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" · "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colores.textoSecundario,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Button(
                                    onClick = {
                                        feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.IMPACTO, 0.7f)
                                        onUnirmeAlBloque(companero)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colores.exito,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = loreTexto("Unirme", "Join"),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Raids Cooperativas del Gremio (HP compartido)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficie),
            border = BorderStroke(bordeSutil, colores.borde)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(LoreIcons.EspadaRaid, null, tint = colores.error, modifier = Modifier.size(20.dp))
                        Text(
                            text = loreTexto("Raids Cooperativas", "Co-op Raids"),
                            style = MaterialTheme.typography.titleSmall,
                            color = colores.textoPrincipal
                        )
                    }
                    FilledTonalButton(
                        onClick = { mostrarDialogoNuevaRaid = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(loreTexto("Crear Raid", "New Raid"), style = MaterialTheme.typography.labelSmall)
                    }
                }

                if (raids.isEmpty()) {
                    Text(
                        text = loreTexto(
                            "Crea una Raid compartida con tus amigos del Gremio para derribar un jefe de asignatura entre todos.",
                            "Create a shared Raid with your Guild friends to defeat a subject boss together."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.textoSecundario
                    )
                } else {
                    raids.forEach { raid ->
                        val yaReclamo = uidPropio in raid.recompensasReclamadasUids
                        val miDano = raid.danoPorUsuario[uidPropio] ?: 0
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = colores.superficieSutil,
                            border = BorderStroke(1.dp, if (raid.derrotada) colores.exito else colores.error.copy(alpha = 0.55f))
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = raid.titulo,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colores.textoPrincipal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${raid.asignatura} · ${raid.participantesUids.size} ${loreTexto("héroes", "heroes")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colores.textoSecundario
                                        )
                                    }
                                    Text(
                                        text = "${raid.vidaActual}/${raid.vidaMaxima} HP",
                                        style = MaterialTheme.typography.labelMedium.conNumerosTabulares(),
                                        fontWeight = FontWeight.Bold,
                                        color = if (raid.derrotada) colores.exito else colores.error
                                    )
                                }

                                BarraProgresoCooperativo(
                                    progreso = raid.progresoVida,
                                    alto = 8.dp,
                                    colorIndicador = if (raid.derrotada) colores.exito else colores.error,
                                    colorRiel = colores.errorSuave
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = loreTexto("Tu aporte: $miDano HP", "Your damage: $miDano HP"),
                                        style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                        color = colores.textoSecundario
                                    )
                                    when {
                                        raid.derrotada && !yaReclamo -> {
                                            Button(
                                                onClick = {
                                                    feedback.feedbackEvento(EfectoSonidoLore.COFRE_ABRIR, PatronHapticoLore.EXITO)
                                                    onReclamarBotinRaid(raid)
                                                },
                                                shape = RoundedCornerShape(9.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = colores.acentoOro,
                                                    contentColor = colores.sobreAcentoOro
                                                ),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                                            ) {
                                                Text(loreTexto("Reclamar botín", "Claim loot"), style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                        raid.derrotada && yaReclamo -> {
                                            Text(
                                                text = loreTexto("Botín reclamado", "Loot claimed"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colores.exito
                                            )
                                        }
                                        else -> {
                                            Button(
                                                onClick = {
                                                    feedback.feedbackEvento(EfectoSonidoLore.GOLPE_JEFE, PatronHapticoLore.IMPACTO)
                                                    onAtacarRaid(raid)
                                                },
                                                shape = RoundedCornerShape(9.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = colores.error,
                                                    contentColor = Color.White
                                                ),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp)
                                            ) {
                                                Icon(LoreIcons.EspadaRaid, null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(loreTexto("Atacar", "Strike"), style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Misiones Grupales con IA (opt-in)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficie),
            border = BorderStroke(bordeSutil, colores.borde)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Groups, null, tint = colores.primario, modifier = Modifier.size(20.dp))
                        Text(
                            text = loreTexto("Misiones Grupales", "Group Quests"),
                            style = MaterialTheme.typography.titleSmall,
                            color = colores.textoPrincipal
                        )
                    }
                    FilledTonalButton(
                        onClick = { mostrarDialogoNuevaMisionGrupal = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(loreTexto("Proponer", "Propose"), style = MaterialTheme.typography.labelSmall)
                    }
                }

                if (misionesGrupales.isEmpty()) {
                    Text(
                        text = loreTexto(
                            "Propón una misión compartida para tu grupo de estudio y completen el objetivo juntos.",
                            "Propose a shared quest for your study group and complete the milestone together."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.textoSecundario
                    )
                } else {
                    misionesGrupales.forEach { mision ->
                        val yaComplete = mision.yaCompletadaPor(uidPropio)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = colores.superficieSutil,
                            border = BorderStroke(1.dp, if (yaComplete) colores.exito else colores.borde)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = mision.titulo,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colores.textoPrincipal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${mision.asignatura} · +${mision.recompensaXp} XP",
                                            style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                            color = colores.primario
                                        )
                                    }
                                    Text(
                                        text = "${mision.completadaPorUids.size}/${mision.miembrosUids.size.coerceAtLeast(1)}",
                                        style = MaterialTheme.typography.labelMedium.conNumerosTabulares(),
                                        color = colores.exito
                                    )
                                }

                                if (mision.descripcion.isNotBlank()) {
                                    Text(
                                        text = mision.descripcion,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colores.textoSecundario,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                BarraProgresoCooperativo(
                                    progreso = mision.progresoGrupo,
                                    alto = 6.dp,
                                    colorIndicador = colores.exito,
                                    colorRiel = colores.exitoSuave
                                )

                                if (yaComplete) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, null, tint = colores.exito, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = loreTexto("Completada por ti", "Completed by you"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colores.exito
                                        )
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = {
                                            feedback.feedbackEvento(EfectoSonidoLore.VICTORIA, PatronHapticoLore.EXITO, 0.7f)
                                            onCompletarMisionGrupal(mision)
                                        },
                                        shape = RoundedCornerShape(9.dp),
                                        border = BorderStroke(1.dp, colores.exito),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = loreTexto("Marcar completada (+${mision.recompensaXp} XP)", "Mark completed (+${mision.recompensaXp} XP)"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colores.exito
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DialogoCrearCooperativo(
    tituloDialogo: String,
    placeholderTitulo: String,
    mostrarDescripcion: Boolean,
    asignaturaInicial: String,
    onConfirmar: (titulo: String, descripcion: String, asignatura: String) -> Unit,
    onCerrar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val coloresCampo = coloresCampoCooperativo()
    var titulo by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }
    var asignatura by remember { mutableStateOf(asignaturaInicial) }

    Dialog(onDismissRequest = onCerrar) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficieElevada),
            border = BorderStroke(colores.bordeDestacadoDp.dp, colores.acentoOro)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(tituloDialogo, style = MaterialTheme.typography.titleLarge, color = colores.textoPrincipal)

                OutlinedTextField(
                    value = titulo,
                    onValueChange = { if (it.length <= 70) titulo = it },
                    label = { Text(loreTexto("Título *", "Title *")) },
                    placeholder = { Text(placeholderTitulo) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = coloresCampo,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = asignatura,
                    onValueChange = { if (it.length <= 50) asignatura = it },
                    label = { Text(loreTexto("Asignatura", "Subject")) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = coloresCampo,
                    modifier = Modifier.fillMaxWidth()
                )

                if (mostrarDescripcion) {
                    OutlinedTextField(
                        value = descripcion,
                        onValueChange = { if (it.length <= 160) descripcion = it },
                        label = { Text(loreTexto("Objetivo del equipo (opcional)", "Team goal (optional)")) },
                        maxLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        colors = coloresCampo,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onCerrar) {
                        Text(loreTexto("Cancelar", "Cancel"), color = colores.textoSecundario)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onConfirmar(titulo, descripcion, asignatura) },
                        enabled = titulo.trim().length >= 3,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colores.primarioHero,
                            contentColor = colores.sobrePrimarioHero
                        ),
                        border = BorderStroke(1.dp, colores.acentoOro)
                    ) {
                        Text(loreTexto("Crear", "Create"), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun BarraProgresoCooperativo(
    progreso: Float,
    alto: Dp,
    colorIndicador: Color,
    colorRiel: Color
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(alto)
            .clip(RoundedCornerShape(999.dp))
            .background(colorRiel)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progreso.coerceIn(0f, 1f))
                .fillMaxHeight()
                .clip(RoundedCornerShape(999.dp))
                .background(colorIndicador)
        )
    }
}

@Composable
private fun coloresCampoCooperativo(): TextFieldColors {
    val colores = LocalLoreColors.current
    return OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colores.primario,
        unfocusedBorderColor = colores.borde,
        focusedLabelColor = colores.primario,
        unfocusedLabelColor = colores.textoSecundario,
        focusedTextColor = colores.textoPrincipal,
        unfocusedTextColor = colores.textoPrincipal,
        cursorColor = colores.primario,
        focusedContainerColor = colores.superficieSutil,
        unfocusedContainerColor = colores.superficieSutil
    )
}