package com.jaanfg.lore.screens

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jaanfg.lore.audio.EfectoSonidoLore
import com.jaanfg.lore.audio.LocalLoreFeedback
import com.jaanfg.lore.audio.PatronHapticoLore
import com.jaanfg.lore.model.CatalogoBeneficiosLorePro
import com.jaanfg.lore.model.EstadoSuscripcionLore
import com.jaanfg.lore.model.IdiomaLore
import com.jaanfg.lore.model.PlanLorePro
import com.jaanfg.lore.ui.theme.*
import com.jaanfg.lore.util.OcrEscanerHelper.encontrarActivity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoreProScreen(
    estado: EstadoSuscripcionLore,
    onSuscribirse: (Activity, PlanLorePro) -> Unit,
    onRestaurarCompras: () -> Unit,
    onAlternarSimulacionDebug: (Boolean) -> Unit,
    onLimpiarMensajes: () -> Unit,
    onVolver: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val esIngles = LocalLoreIdioma.current == IdiomaLore.INGLES
    val feedback = LocalLoreFeedback.current
    val context = LocalContext.current

    val esDebug = remember(context) {
        (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }

    var planSeleccionado by remember(estado.planActivo) {
        mutableStateOf(estado.planActivo ?: PlanLorePro.SEMESTRAL)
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
                            IconButton(onClick = {
                                onLimpiarMensajes()
                                onVolver()
                            }) {
                                Icon(LoreIcons.Volver, loreTexto("Volver", "Back"), tint = colores.primario)
                            }
                        },
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WorkspacePremium,
                                    contentDescription = null,
                                    tint = colores.acentoOro,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "Lore Pro",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colores.textoPrincipal
                                )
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
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero Card de Lore Pro
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = colores.primarioHero),
                    border = BorderStroke(bordeDestacado, colores.acentoOro),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(colores.acentoOro.copy(alpha = 0.22f))
                                .border(2.dp, colores.acentoOro, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = colores.acentoOro,
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (estado.esPro) colores.exito.copy(alpha = 0.25f) else colores.acentoOro.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, if (estado.esPro) colores.exito else colores.acentoOro)
                        ) {
                            Text(
                                text = if (estado.esPro) {
                                    val etiquetaPlan = estado.planActivo?.let {
                                        loreTexto(it.tituloEs, it.tituloEn)
                                    } ?: "Lore Pro"
                                    loreTexto("ACTIVO · $etiquetaPlan", "ACTIVE · $etiquetaPlan")
                                } else {
                                    loreTexto("MEMBRESÍA ACADÉMICA", "ACADEMIC MEMBERSHIP")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (estado.esPro) Color.White else colores.acentoOro,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }

                        Text(
                            text = if (estado.esPro) {
                                loreTexto("Tu cuenta tiene Lore Pro activo", "Your account has Lore Pro active")
                            } else {
                                loreTexto("Estudia sin límites con Lore Pro", "Study without limits with Lore Pro")
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            color = colores.sobrePrimarioHero,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = loreTexto(
                                "Desbloquea el Oráculo IA ilimitado, +25% de XP y monedas en batallas y bloques de enfoque, y tu emblema dorado.",
                                "Unlock unlimited AI Oracle queries, +25% XP and coins in battles and focus blocks, plus your golden emblem."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colores.sobrePrimarioHero.copy(alpha = 0.88f),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                if (estado.mensajeFeedback != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = colores.exitoSuave,
                        border = BorderStroke(bordeDestacado, colores.exito)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(LoreIcons.Completado, null, tint = colores.exito, modifier = Modifier.size(18.dp))
                            Text(
                                text = estado.mensajeFeedback,
                                style = MaterialTheme.typography.labelMedium,
                                color = colores.exito,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onLimpiarMensajes, modifier = Modifier.size(24.dp)) {
                                Icon(LoreIcons.Cerrar, null, tint = colores.exito, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                if (estado.mensajeError != null) {
                    AvisoEstadoLore(mensaje = estado.mensajeError, esError = true)
                }

                // Selector de planes (Mensual / Semestral / Anual)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = loreTexto("Elige tu plan", "Choose your plan"),
                        style = MaterialTheme.typography.titleMedium,
                        color = colores.textoPrincipal
                    )

                    PlanLorePro.entries.forEach { plan ->
                        val seleccionado = planSeleccionado == plan
                        val precioMostrado = estado.preciosRealesPlay[plan.productId]
                            ?: if (esIngles) plan.precioReferenciaEn else plan.precioReferenciaEs
                        val etiquetaAhorro = if (esIngles) plan.etiquetaAhorroEn else plan.etiquetaAhorroEs

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    feedback.vibrar(PatronHapticoLore.LIGERO)
                                    planSeleccionado = plan
                                },
                            shape = RoundedCornerShape(16.dp),
                            color = if (seleccionado) colores.primarioSuave else colores.superficie,
                            border = BorderStroke(
                                width = if (seleccionado) bordeDestacado else bordeSutil,
                                color = when {
                                    seleccionado -> colores.acentoOro
                                    plan.destacado -> colores.primario.copy(alpha = 0.55f)
                                    else -> colores.borde
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                RadioButton(
                                    selected = seleccionado,
                                    onClick = {
                                        feedback.vibrar(PatronHapticoLore.LIGERO)
                                        planSeleccionado = plan
                                    },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = colores.primario,
                                        unselectedColor = colores.textoSecundario
                                    )
                                )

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
                                            fontWeight = FontWeight.Bold,
                                            color = colores.textoPrincipal
                                        )
                                        if (etiquetaAhorro.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (plan.destacado) colores.acentoOro else colores.primarioHero
                                            ) {
                                                Text(
                                                    text = etiquetaAhorro,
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
                                    Text(
                                        text = precioMostrado,
                                        style = MaterialTheme.typography.titleSmall.conNumerosTabulares(),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colores.primario
                                    )
                                }
                            }
                        }
                    }
                }

                // Botón principal de suscripción vía Google Play Billing
                if (!estado.esPro || estado.simulacionDebugActiva) {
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
                            .height(54.dp)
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
                            Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = loreTexto(
                                    "Suscribirse · ${planSeleccionado.tituloEs}",
                                    "Subscribe · ${planSeleccionado.tituloEn}"
                                ),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        feedback.vibrar(PatronHapticoLore.LIGERO)
                        onRestaurarCompras()
                    },
                    enabled = !estado.procesandoCompra,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(bordeSutil, colores.borde),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Restore, null, tint = colores.primario, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = loreTexto("Restaurar compras de Google Play", "Restore Google Play purchases"),
                        style = MaterialTheme.typography.labelLarge,
                        color = colores.primario
                    )
                }

                // Comparativa transparente: Gratis vs Lore Pro
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colores.superficie),
                    border = BorderStroke(bordeSutil, colores.borde)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = loreTexto("Comparativa: Gratis vs. Lore Pro", "Comparison: Free vs. Lore Pro"),
                            style = MaterialTheme.typography.titleMedium,
                            color = colores.textoPrincipal
                        )

                        CatalogoBeneficiosLorePro.comparativa.forEachIndexed { idx, beneficio ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = loreTexto(beneficio.tituloEs, beneficio.tituloEn),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colores.textoPrincipal
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp),
                                        color = colores.superficieSutil,
                                        border = BorderStroke(1.dp, colores.borde)
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                            Text(
                                                text = loreTexto("GRATIS", "FREE"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colores.textoSecundario
                                            )
                                            Text(
                                                text = loreTexto(beneficio.detalleFreeEs, beneficio.detalleFreeEn),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colores.textoPrincipal,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp),
                                        color = colores.acentoOroSuave,
                                        border = BorderStroke(1.dp, colores.acentoOro)
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = colores.acentoOro,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "PRO",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = colores.textoPrincipal
                                                )
                                            }
                                            Text(
                                                text = loreTexto(beneficio.detalleProEs, beneficio.detalleProEn),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = colores.textoPrincipal,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            if (idx < CatalogoBeneficiosLorePro.comparativa.lastIndex) {
                                HorizontalDivider(color = colores.borde.copy(alpha = 0.6f))
                            }
                        }
                    }
                }

                // Panel exclusivo de compilación Debug para probar Lore Pro antes de publicar en Play Console
                if (esDebug) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = colores.primarioSuave),
                        border = BorderStroke(bordeDestacado, colores.primario)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f).padding(end = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = loreTexto("Simulador Lore Pro (Solo Debug)", "Lore Pro Simulator (Debug Only)"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colores.primario
                                )
                                Text(
                                    text = loreTexto(
                                        "Permite probar Oráculo ilimitado, bono +25% XP/monedas e insignia dorada antes de publicar en Google Play. Invisible en Release.",
                                        "Lets you test unlimited AI Oracle, +25% XP/coins boost, and gold badge before Play Console release. Hidden in Release builds."
                                    ),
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
                        "La suscripción se gestiona y renueva automáticamente a través de tu cuenta de Google Play. Puedes cancelar o cambiar de plan en cualquier momento desde Google Play → Pagos y suscripciones.",
                        "Subscriptions are billed and auto-renewed through your Google Play account. You can cancel or switch plans anytime in Google Play → Payments & subscriptions."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = colores.textoSecundario,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}