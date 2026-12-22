package com.jaanfg.lore.components

import android.app.Activity
import android.content.pm.ApplicationInfo
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jaanfg.lore.audio.EfectoSonidoLore
import com.jaanfg.lore.audio.LocalLoreFeedback
import com.jaanfg.lore.audio.PatronHapticoLore
import com.jaanfg.lore.model.ContextoPaywallPro
import com.jaanfg.lore.model.EstadoSuscripcionLore
import com.jaanfg.lore.model.IdiomaLore
import com.jaanfg.lore.model.PlanLorePro
import com.jaanfg.lore.screens.AvisoEstadoLore
import com.jaanfg.lore.ui.theme.*
import com.jaanfg.lore.util.OcrEscanerHelper.encontrarActivity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaywallProSheet(
    contexto: ContextoPaywallPro,
    estado: EstadoSuscripcionLore,
    onSuscribirse: (Activity, PlanLorePro) -> Unit,
    onRestaurarCompras: () -> Unit,
    onVerPantallaCompleta: () -> Unit,
    onAlternarSimulacionDebug: (Boolean) -> Unit,
    onCerrar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val esIngles = LocalLoreIdioma.current == IdiomaLore.INGLES
    val feedback = LocalLoreFeedback.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val esDebug = remember(context) {
        (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }

    var planSeleccionado by remember(estado.planActivo) {
        mutableStateOf(estado.planActivo ?: PlanLorePro.SEMESTRAL)
    }

    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = LoreRadios.Hero, topEnd = LoreRadios.Hero),
        containerColor = colores.superficieElevada,
        contentColor = colores.textoPrincipal
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LoreDomainBadge(
                    texto = loreTexto(contexto.etiquetaSuperiorEs, contexto.etiquetaSuperiorEn),
                    icono = Icons.Rounded.WorkspacePremium,
                    colorFondo = colores.acentoOroSuave,
                    colorContenido = colores.textoPrincipal,
                    colorBorde = colores.acentoOro.copy(alpha = 0.75f),
                    modifier = Modifier.weight(1f, fill = false)
                )

                FilledTonalIconButton(
                    onClick = onCerrar,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = colores.superficieSutil,
                        contentColor = colores.textoSecundario
                    ),
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = LoreIcons.Cerrar,
                        contentDescription = loreTexto("Cerrar", "Close"),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Hero Expressive con degradado de dominio
            val heroStart = when (contexto) {
                ContextoPaywallPro.ATLAS_PRO -> colores.grimorio
                ContextoPaywallPro.LIMITE_ORACULO_IA -> colores.oraculoInicio
                ContextoPaywallPro.RESCATE_RACHA -> colores.rachaLlama
                else -> colores.primarioHero
            }
            val heroEnd = when (contexto) {
                ContextoPaywallPro.ATLAS_PRO -> colores.primarioHeroFin
                ContextoPaywallPro.LIMITE_ORACULO_IA -> colores.primarioHeroFin
                ContextoPaywallPro.RESCATE_RACHA -> colores.primarioHeroFin
                else -> colores.primarioHeroFin
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(LoreRadios.Hero))
                    .background(Brush.linearGradient(listOf(heroStart, heroEnd)))
                    .border(
                        width = bordeDestacado,
                        color = colores.acentoOro.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(LoreRadios.Hero)
                    )
                    .padding(18.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = loreTexto(contexto.tituloEs, contexto.tituloEn),
                        style = MaterialTheme.typography.headlineSmall,
                        color = colores.sobrePrimarioHero
                    )
                    Text(
                        text = loreTexto(contexto.subtituloEs, contexto.subtituloEn),
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.sobrePrimarioHero.copy(alpha = 0.90f)
                    )
                    Surface(
                        shape = RoundedCornerShape(LoreRadios.Campo),
                        color = colores.acentoOro.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, colores.acentoOro.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = colores.acentoOro,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = loreTexto(contexto.destacadoEs, contexto.destacadoEn),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = colores.sobrePrimarioHero
                            )
                        }
                    }
                }
            }

            if (estado.mensajeError != null) {
                AvisoEstadoLore(mensaje = estado.mensajeError, esError = true)
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PlanLorePro.entries.forEach { plan ->
                    val seleccionado = planSeleccionado == plan
                    val precio = estado.preciosRealesPlay[plan.productId]
                        ?: if (esIngles) plan.precioReferenciaEn else plan.precioReferenciaEs
                    val badgeAhorro = if (esIngles) plan.etiquetaAhorroEn else plan.etiquetaAhorroEs
                    val interaccion = remember { MutableInteractionSource() }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .loreSpringPress(interaccion, escalaPresionado = 0.98f)
                            .clip(RoundedCornerShape(LoreRadios.Tarjeta))
                            .clickable(
                                interactionSource = interaccion,
                                indication = ripple(),
                                onClick = {
                                    feedback.vibrar(PatronHapticoLore.LIGERO)
                                    planSeleccionado = plan
                                }
                            ),
                        shape = RoundedCornerShape(LoreRadios.Tarjeta),
                        color = if (seleccionado) colores.primarioSuave else colores.superficie,
                        border = BorderStroke(
                            width = if (seleccionado) 2.dp else bordeSutil,
                            color = if (seleccionado) colores.acentoOro else colores.borde.copy(alpha = 0.7f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(if (seleccionado) colores.acentoOro else colores.superficieSutil)
                                    .border(
                                        width = 1.6.dp,
                                        color = if (seleccionado) colores.acentoOro else colores.borde,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (seleccionado) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(colores.sobreAcentoOro)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = loreTexto(plan.tituloEs, plan.tituloEn),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colores.textoPrincipal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (badgeAhorro.isNotBlank()) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (plan.destacado) colores.acentoOro else colores.primarioHero
                                        ) {
                                            Text(
                                                text = badgeAhorro,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (plan.destacado) colores.sobreAcentoOro else colores.sobrePrimarioHero,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = loreTexto(plan.periodoEs, plan.periodoEn),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colores.textoSecundario,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Text(
                                text = precio,
                                style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                                fontWeight = FontWeight.ExtraBold,
                                color = colores.primario
                            )
                        }
                    }
                }
            }

            LoreExpressivePrimaryButton(
                texto = if (estado.procesandoCompra) {
                    loreTexto("Conectando con Google Play...", "Connecting to Google Play...")
                } else {
                    loreTexto(
                        "Activar ${planSeleccionado.tituloEs}",
                        "Activate ${planSeleccionado.tituloEn}"
                    )
                },
                icono = Icons.Rounded.AutoAwesome,
                enabled = !estado.procesandoCompra,
                cargando = estado.procesandoCompra,
                colorInicio = colores.acentoOro,
                colorFin = LoreOroElectrico,
                colorContenido = colores.sobreAcentoOro,
                colorBordeDestacado = null,
                onClick = {
                    val activity = context.encontrarActivity()
                    if (activity != null) {
                        feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.IMPACTO, 0.7f)
                        onSuscribirse(activity, planSeleccionado)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        feedback.vibrar(PatronHapticoLore.LIGERO)
                        onRestaurarCompras()
                    },
                    enabled = !estado.procesandoCompra
                ) {
                    Icon(Icons.Rounded.Restore, null, tint = colores.primario, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = loreTexto("Restaurar compras", "Restore purchases"),
                        style = MaterialTheme.typography.labelMedium,
                        color = colores.primario
                    )
                }

                TextButton(
                    onClick = {
                        onCerrar()
                        onVerPantallaCompleta()
                    }
                ) {
                    Text(
                        text = loreTexto("Ver todos los beneficios", "See all benefits"),
                        style = MaterialTheme.typography.labelMedium,
                        color = colores.primario
                    )
                }
            }

            if (esDebug) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(LoreRadios.Campo),
                    color = colores.primarioSuave,
                    border = BorderStroke(1.dp, colores.primario.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = loreTexto("Simular Lore Pro (Debug)", "Simulate Lore Pro (Debug)"),
                                style = MaterialTheme.typography.labelLarge,
                                color = colores.primario
                            )
                            Text(
                                text = loreTexto("Desbloquea el límite al instante para probar.", "Instantly unlock limits for testing."),
                                style = MaterialTheme.typography.labelSmall,
                                color = colores.textoSecundario
                            )
                        }
                        Switch(
                            checked = estado.simulacionDebugActiva,
                            onCheckedChange = onAlternarSimulacionDebug
                        )
                    }
                }
            }
        }
    }
}