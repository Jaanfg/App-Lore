package com.jaanfg.lore.components

import android.app.Activity
import android.content.pm.ApplicationInfo
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jaanfg.lore.audio.EfectoSonidoLore
import com.jaanfg.lore.audio.LocalLoreFeedback
import com.jaanfg.lore.audio.PatronHapticoLore
import com.jaanfg.lore.model.ContextoPaywallPro
import com.jaanfg.lore.model.EstadoSuscripcionLore
import com.jaanfg.lore.model.IdiomaLore
import com.jaanfg.lore.model.PlanLorePro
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
        containerColor = colores.superficieElevada,
        contentColor = colores.textoPrincipal
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Cabecera contextual
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colores.acentoOroSuave,
                    border = BorderStroke(1.dp, colores.acentoOro)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = colores.acentoOro,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = loreTexto(contexto.etiquetaSuperiorEs, contexto.etiquetaSuperiorEn),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = colores.textoPrincipal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(onClick = onCerrar, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = LoreIcons.Cerrar,
                        contentDescription = loreTexto("Cerrar", "Close"),
                        tint = colores.textoSecundario
                    )
                }
            }

            // Tarjeta hero del beneficio principal del contexto
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = colores.primarioHero),
                border = BorderStroke(bordeDestacado, colores.acentoOro)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = loreTexto(contexto.tituloEs, contexto.tituloEn),
                        style = MaterialTheme.typography.titleLarge,
                        color = colores.sobrePrimarioHero
                    )
                    Text(
                        text = loreTexto(contexto.subtituloEs, contexto.subtituloEn),
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.sobrePrimarioHero.copy(alpha = 0.88f)
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colores.acentoOro.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, colores.acentoOro.copy(alpha = 0.75f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = colores.acentoOro,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = loreTexto(contexto.destacadoEs, contexto.destacadoEn),
                                style = MaterialTheme.typography.labelMedium,
                                color = colores.sobrePrimarioHero
                            )
                        }
                    }
                }
            }

            if (estado.mensajeError != null) {
                AvisoEstadoLore(mensaje = estado.mensajeError, esError = true)
            }

            // Selector compacto de los 3 planes
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PlanLorePro.entries.forEach { plan ->
                    val seleccionado = planSeleccionado == plan
                    val precio = estado.preciosRealesPlay[plan.productId]
                        ?: if (esIngles) plan.precioReferenciaEn else plan.precioReferenciaEs
                    val badgeAhorro = if (esIngles) plan.etiquetaAhorroEn else plan.etiquetaAhorroEs

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                feedback.vibrar(PatronHapticoLore.LIGERO)
                                planSeleccionado = plan
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = if (seleccionado) colores.primarioSuave else colores.superficie,
                        border = BorderStroke(
                            width = if (seleccionado) bordeDestacado else bordeSutil,
                            color = if (seleccionado) colores.acentoOro else colores.borde
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(if (seleccionado) colores.acentoOro else colores.superficieSutil)
                                    .border(
                                        width = 1.5.dp,
                                        color = if (seleccionado) colores.acentoOro else colores.borde,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (seleccionado) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(colores.sobreAcentoOro)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = loreTexto(plan.tituloEs, plan.tituloEn),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colores.textoPrincipal
                                    )
                                    if (badgeAhorro.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (plan.destacado) colores.acentoOro else colores.primarioHero
                                        ) {
                                            Text(
                                                text = badgeAhorro,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (plan.destacado) colores.sobreAcentoOro else colores.sobrePrimarioHero,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = loreTexto(plan.periodoEs, plan.periodoEn),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colores.textoSecundario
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

            // Botón principal de compra
            Button(
                onClick = {
                    val activity = context.encontrarActivity()
                    if (activity != null) {
                        feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.IMPACTO, 0.7f)
                        onSuscribirse(activity, planSeleccionado)
                    }
                },
                enabled = !estado.procesandoCompra,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colores.acentoOro,
                    contentColor = colores.sobreAcentoOro
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (estado.procesandoCompra) {
                    CircularProgressIndicator(
                        color = colores.sobreAcentoOro,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = loreTexto("Conectando con Google Play...", "Connecting to Google Play..."),
                        style = MaterialTheme.typography.labelLarge
                    )
                } else {
                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(19.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = loreTexto(
                            "Activar ${planSeleccionado.tituloEs}",
                            "Activate ${planSeleccionado.tituloEn}"
                        ),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            // Acciones secundarias: Restaurar + Ver comparativa completa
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

            // Simulador rápido exclusivo en compilaciones Debug
            if (esDebug) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = colores.primarioSuave,
                    border = BorderStroke(1.dp, colores.primario)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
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

            Text(
                text = loreTexto(
                    "Cobro y renovación gestionados por Google Play. Cancela cuando quieras desde Pagos y suscripciones.",
                    "Billing and renewal managed by Google Play. Cancel anytime in Payments & subscriptions."
                ),
                style = MaterialTheme.typography.labelSmall,
                color = colores.textoSecundario,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}